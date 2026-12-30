#!/usr/bin/env python3
# SPDX-License-Identifier: Apache-2.0
"""Package only verified production binaries, installation material and local overlay tools."""
import argparse
from base64 import b64encode
from hashlib import sha256
from io import BytesIO
import json
import struct
from pathlib import Path
import subprocess
import sys
from zipfile import ZipFile, ZipInfo, ZIP_DEFLATED

from assemble_renderer import assemble, digest, library

ROOT = Path(__file__).resolve().parents[2]
TOOLS = ROOT / "tools/backport"


def check(ok, message):
    if not ok:
        raise SystemExit(message)


def check_jar(path, mod, source):
    with ZipFile(path) as jar:
        names = set(jar.namelist())
        check(len(names) == len(jar.namelist()) and jar.testzip() is None, f"Damaged JAR {path}")
        meta = json.loads(jar.read("fabric.mod.json"))
        check(meta["id"] == mod and meta["environment"] == "client"
              and meta["depends"]["minecraft"] == "1.20.1", f"Wrong Fabric target in {path}")
        for name in names:
            check(not name.startswith(("probe/", "saves/", "config/", "logs/", "net/minecraft/"))
                  and not name.endswith((".log", ".java", "Checks.class", "Smoke.class", ".jfr")),
                  f"Unexpected development content {name}")
        if source:
            check(meta == json.loads((source / "fabric.mod.json").read_bytes()), f"Wrong metadata {mod}")
            allowed = {"META-INF/MANIFEST.MF", "LICENSE", "NOTICE", "fabric.mod.json", *meta["mixins"]}
            namespace = "mcopt/compat/" + mod.removeprefix("mcopt-metal-") + "/"
            for name in names - allowed:
                check(name.endswith("/") or (name.startswith(namespace) and name.endswith(".class")
                      and jar.read(name)[:8] == bytes.fromhex("cafebabe0000003d")), f"Unexpected adapter entry {name}")
            for filename in meta["mixins"]:
                config = json.loads(jar.read(filename))
                check(config == json.loads((source / filename).read_bytes()), f"Changed config {filename}")
                for cls in config.get("client", []) + config.get("mixins", []):
                    check((config["package"] + "." + cls).replace(".", "/") + ".class" in names,
                          f"Missing {cls} in {mod}")
                if "plugin" in config:
                    check(config["plugin"].replace(".", "/") + ".class" in names, f"Missing plug-in {mod}")


def encoded(data):
    return b64encode(data).decode("ascii")


def layout(raw):
    # Retain only ZIP framing. No compressed file contents go into the recipe.
    entries, end = [], 0
    with ZipFile(BytesIO(raw)) as jar:
        for info in sorted(jar.infolist(), key=lambda item: item.header_offset):
            offset = info.header_offset
            check(info.compress_type in (0, 8) and end <= offset, "Unsupported ZIP layout")
            start = offset + 30 + sum(struct.unpack_from("<HH", raw, offset + 26))
            entries.append((info.filename, info.compress_type, encoded(raw[end:start])))
            end = start + info.compress_size
    return dict(entries=entries, directory=encoded(raw[end:]), sha256=digest(raw))


def split_renderer(renderer, libraries):
    raw = renderer.read_bytes()
    core = BytesIO()
    excluded = {}
    with ZipFile(BytesIO(raw)) as jar, ZipFile(core, "w", ZIP_DEFLATED) as output:
        for name in jar.namelist():
            if name.startswith("META-INF/jars/") and name.endswith(".jar"):
                data = jar.read(name)
                with ZipFile(BytesIO(data)) as nested:
                    info = dict(file=Path(name).name, layout=layout(data),
                                metadata=encoded(nested.read("fabric.mod.json")))
            elif name.startswith("macos/arm64/org/lwjgl/") and name.endswith(".dylib"):
                info = dict(file=f"lwjgl-{Path(name).parent.name}-3.3.1-natives-macos-arm64.jar")
            else:
                check(not name.endswith((".jar", ".so", ".dll", ".dylib")) or
                      name == "natives/libmcmetal.dylib", "Unexpected binary " + name)
                output.writestr(ZipInfo(name), jar.read(name), compress_type=ZIP_DEFLATED)
                continue
            info["sha256"] = digest(library(libraries, info["file"]))
            excluded[name] = info
    check(len(excluded) == 4, "Expected the four LWJGL components")
    recipe = dict(name=renderer.name, core=digest(core.getvalue()), renderer=layout(raw), libraries=excluded)
    check(assemble(recipe, core.getvalue(), libraries) == raw, "Local assembly changed renderer")
    return {"renderer/core/" + renderer.name: core.getvalue(),
            "renderer/layout.json": json.dumps(recipe, separators=(",", ":")).encode(),
            "renderer/SHA256SUMS": f"{digest(raw)}  {renderer.name}\n".encode()}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--build-dir", type=Path, default=ROOT / "metal/build")
    parser.add_argument("--tested-mods", type=Path, required=True, help="Isolated production mods directory")
    parser.add_argument("--manifest", type=Path, required=True, help="Reviewed compatibility Markdown")
    parser.add_argument("--libraries", type=Path, default=ROOT / ".gradle/backport-gradle/caches/modules-2/files-2.1/org.lwjgl")
    parser.add_argument("--rc2-preview", action="store_true", help="Include the RC2 investigation and mark as pre-release")
    parser.add_argument("output", type=Path)
    args = parser.parse_args()
    # Record the packaging checkpoint. Equality with the actually launched binaries
    # is checked separately below. Never infer binary provenance from HEAD alone.
    dirty = subprocess.check_output(["git", "status", "--porcelain", "--untracked-files=no"], cwd=ROOT)
    check(not dirty, "Commit tracked source and documentation changes before packaging")
    revision = subprocess.check_output(["git", "rev-parse", "--verify", "HEAD"], cwd=ROOT)
    files = {"INSTALL.md": ROOT / "docs/FABRIC_1_20_1.md", "COMPATIBILITY.md": args.manifest,
             "PROFILE.md": ROOT / "docs/FABRIC_1_20_1_PROFILE.md",
             "READINESS.md": ROOT / "docs/FABRIC_1_20_1_READINESS.md",
             "CHANGELOG.md": ROOT / "docs/FABRIC_1_20_1_CHANGELOG.md",
             "GL_AUDIT.md": ROOT / "docs/FABRIC_1_20_1_GL_AUDIT.md",
             "PARITY.md": ROOT / "docs/FABRIC_1_20_1_PARITY.md",
             "BENCHMARKS.md": ROOT / "docs/FABRIC_1_20_1_BENCHMARKS.md",
             "LICENSE": ROOT / "LICENSE", "NOTICE": ROOT / "NOTICE"}
    if args.rc2_preview:
        files["RC2.md"] = ROOT / "docs/FABRIC_1_20_1_RC2.md"
    for path in (ROOT / "LICENSES").glob("*.txt"):
        files["LICENSES/" + path.name] = path
    for name in ("assemble_renderer.py", "prepare-copycats.py", "prepare-low-fire.py"):
        files["tools/" + name] = TOOLS / name
    libs = args.build_dir / "libs"
    renderer, = (p for p in libs.glob("metal-*+mc1.20.1*.jar") if not p.name.endswith("-sources.jar"))
    subprocess.run([sys.executable, TOOLS / "verify-artifacts.py", "--build-dir", args.build_dir,
                    "--jar", renderer], check=True)
    for suffix, folder in (("", None), ("-axiom", "axiom"), ("-hud", "hud"), ("-maps", "xaero")):
        mod = "mcopt-metal" + suffix
        if folder:
            binary, = libs.glob(mod + "-*.jar")
        else:
            binary = renderer
        check_jar(binary, mod, TOOLS / folder if folder else None)
        check(binary.read_bytes() == (args.tested_mods / binary.name).read_bytes(),
              f"JAR differs from isolated production copy {binary.name}")
        with ZipFile(binary) as jar:
            version = json.loads(jar.read("fabric.mod.json"))["version"]
        record = f"| {mod} | {version} | {digest(binary.read_bytes())} |"
        check(args.manifest.read_text().splitlines().count(record) == 1, f"Stale manifest for {mod}")
        if folder:
            files["adapters/" + binary.name] = binary
    # Compare the complete isolated runtime to the inventory, omitting only the private probe.
    hashes = args.manifest.read_text().split("## Isolated runtime hashes", 1)[1].split("## ZIP hashes", 1)[0]
    expected = sorted(line for line in hashes.splitlines() if line.startswith("| ") and "SHA-256" not in line)
    actual = []
    for binary in args.tested_mods.glob("*.jar"):
        with ZipFile(binary) as jar:
            meta = json.loads(jar.read("fabric.mod.json"), strict=False)
        if meta["id"] == "metal-test-probe" and binary.name == "probe.jar":
            continue
        actual.append(f'| {meta["id"]} | {meta["version"]} | {digest(binary.read_bytes())} |')
    check(sorted(actual) == expected, "Isolated runtime does not match the manifest")
    payload = {name: path.read_bytes() for name, path in sorted(files.items())}
    if args.rc2_preview:
        preview = (b"**RC2 development preview.** See RC2.md for measurements and unresolved visual reports. "
                   b"RC1 acceptance applies only to RC1. Use a separate disposable instance.\n\n")
        for page in ("INSTALL.md", "READINESS.md", "CHANGELOG.md", "BENCHMARKS.md", "PARITY.md"):
            payload[page] = preview + payload[page]
    payload.update(split_renderer(renderer, args.libraries))
    payload["REVISION.txt"] = revision
    for name, data in payload.items():
        if name.endswith((".md", ".txt", ".py")):
            check(b"/Users/" not in data, "Private path in " + name)
    payload["SHA256SUMS"] = "".join(f"{sha256(data).hexdigest()}  {name}\n"
                                     for name, data in payload.items()).encode()
    args.output.parent.mkdir(parents=True, exist_ok=True)
    with ZipFile(args.output, "x") as archive:
        for name, data in payload.items():
            archive.writestr(ZipInfo(name), data, compress_type=ZIP_DEFLATED)
    with ZipFile(args.output) as archive:
        check(archive.testzip() is None and {name: archive.read(name) for name in archive.namelist()} == payload,
              "Bundle verification failed")
    print(sha256(args.output.read_bytes()).hexdigest(), args.output)


if __name__ == "__main__":
    main()
