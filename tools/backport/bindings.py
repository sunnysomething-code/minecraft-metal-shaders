#!/usr/bin/env python3
# SPDX-License-Identifier: Apache-2.0
"""Generate typed Java 17 JNI entry points in the translation units which define the original Metal ABI."""
import argparse
from collections import defaultdict
from pathlib import Path
import re

ROOT = Path(__file__).resolve().parents[2]
MAIN = ROOT / "metal/src/main"
PACKAGE = "mcopt.metal.bindings"
CLASS = "MetalCalls"
SCALARS = {
    "void": "void", "int": "int", "unsigned": "int", "uint32_t": "int", "int32_t": "int",
    "uint64_t": "long", "int64_t": "long", "long": "long", "long long": "long",
    "float": "float", "double": "double",
}
# Only the straight C ABI exported to Java is accepted. A new struct, vector or calling convention needs review.
DEFINITION = re.compile(r"^([\w][\w <>*]*?)(\bmc\w+)\s*\(([^();{}]*)\)\s*\{", re.MULTILINE)


def abi_type(spelling):
    if "*" in spelling or spelling == "id" or spelling.startswith("id<"):
        return "long"
    if spelling not in SCALARS:
        raise ValueError(f"Unsupported C ABI type {spelling!r}")
    return SCALARS[spelling]


def usage():
    handles = {}
    direct = set()
    for source in sorted((MAIN / "java").rglob("*.java")):
        code = source.read_text()
        direct.update(re.findall(r"\bMetalCalls\.(mc\w+)\(", code))
        for name, types in re.findall(r'\bbind\("(mc\w+)"\s*,([^)]*)\)', code):
            signature = tuple(t.strip().removesuffix(".class") for t in types.split(","))
            if handles.setdefault(name, signature) != signature:
                raise ValueError(f"Conflicting calls to {name} in {source}")
    return handles, direct


def parameter(text):
    match = re.fullmatch(r"(.+?)(\b\w+)", text.strip())
    if not match:
        raise ValueError(f"Missing C parameter name in {text!r}")
    return match[1].strip(), match[2]


def generate(out):
    handles, direct = usage()
    required = direct | handles.keys()
    methods = {}
    wrappers = defaultdict(list)
    for source in sorted((MAIN / "native").iterdir()):
        if source.suffix not in (".c", ".m"):
            continue
        # Preserve strings when removing comments (mcmetal embeds MSL source as C strings).
        code = re.sub(r'"(?:\\.|[^"\\])*"|/\*.*?\*/|//[^\n]*', lambda m: m[0] if m[0][0] == '"' else " ", source.read_text(), flags=re.S)
        for result, name, args in DEFINITION.findall(code):
            if name not in required:
                continue
            result = result.strip()
            params = [] if args.strip() in ("", "void") else [parameter(p) for p in args.split(",")]
            signature = tuple(abi_type(t) for t in [result, *(t for t, _ in params)])
            if name in methods or (name in handles and handles[name] != signature):
                raise ValueError(f"{source.name}: {name} has {signature}, Java declares {handles.get(name)}")
            # Prefix C parameter names to avoid reserved Java words and JNI's implicit class/env arguments.
            jargs = ", ".join(f"{abi_type(t)} p_{n}" for t, n in params)
            methods[name] = f"\tpublic static native {signature[0]} {name}({jargs});"
            entry = f"Java_{PACKAGE.replace('.', '_')}_{CLASS}_{name.replace('_', '_1')}"
            cargs = "".join(f", j{abi_type(t)} p_{n}" for t, n in params)
            # jlong carries both 64-bit scalars and opaque native addresses on Darwin arm64.
            args = ", ".join(f"({t})p_{n}" for t, n in params)
            returns = "void" if result == "void" else "j" + signature[0]
            prefix = "" if returns == "void" else f"return ({returns})"
            wrappers[source].append(f"JNIEXPORT {returns} JNICALL {entry}(JNIEnv *env, jclass cls{cargs}) {{\n\t{prefix}{name}({args});\n}}\n")
    missing = required - methods.keys()
    if missing or not methods:
        raise ValueError(f"Missing native definitions: {sorted(missing)}")
    java = out / "java" / Path(*PACKAGE.split(".")) / (CLASS + ".java")
    java.parent.mkdir(parents=True, exist_ok=True)
    java.write_text(f"// Generated from the original native definitions. SPDX-License-Identifier: Apache-2.0\npackage {PACKAGE};\n\npublic final class {CLASS} {{\n\tprivate {CLASS}() {{}}\n\tstatic {{ MetalLibrary.load(); }}\n" + "\n".join(methods[k] for k in sorted(methods)) + "\n}\n")
    native = out / "native"
    native.mkdir(parents=True, exist_ok=True)
    for source in sorted((MAIN / "native").iterdir()):
        if source.suffix in (".m", ".c"):
            # Include the javac -h prototypes and each real definition in the same compilation unit.
            text = f'#include "{source.name}"\n'
            if wrappers[source]:
                text += '#include "mcopt_metal_bindings_MetalCalls.h"\n\n' + "\n".join(wrappers[source])
            (native / ("jni_" + source.name)).write_text(text)
    print(f"Verified and generated {len(methods)} Java/native signatures.")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("output", type=Path)
    generate(parser.parse_args().output)
