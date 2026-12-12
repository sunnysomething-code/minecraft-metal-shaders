#!/usr/bin/env python3
# SPDX-License-Identifier: Apache-2.0
"""Verify native JNI exports and compare the production artifact to source and its compiled ARM64 library."""
import argparse
from collections import Counter
import json
import os
from pathlib import Path
import re
import struct
import subprocess
import zipfile

ROOT = Path(__file__).resolve().parents[2]
BASE = ROOT / "metal"


def require(condition, message):
    if not condition:
        raise SystemExit(message)


def native(library, header):
    arch = subprocess.check_output(["xcrun", "lipo", "-archs", library], text=True).strip()
    require(arch == "arm64", f"Unexpected native architectures {arch}")
    expected = set(re.findall(r"JNICALL (Java_\w+)", header.read_text()))
    symbols = subprocess.check_output(["xcrun", "nm", "-gUj", library], text=True)
    exported = {s[1:] for s in symbols.splitlines() if s.startswith("_Java_mcopt_metal_bindings_")}
    require(expected and expected == exported, f"JNI missing={expected - exported}, extra={exported - expected}")
    print(f"Verified ARM64 library and {len(expected)} matching JNI exports")


def verify_widener(source, packaged, mappings):
    if mappings is None:
        homes = [ROOT / ".gradle/backport-gradle", Path(os.getenv("GRADLE_USER_HOME", Path.home() / ".gradle"))]
        for home in homes:
            candidates = list((home / "caches/fabric-loom/1.20.1").glob("*/mappings.tiny"))
            if candidates:
                require(len(candidates) == 1, "Ambiguous Loom mappings, specify --mappings")
                mappings = candidates[0]
                break
    require(mappings is not None, "Supply --mappings with Loom's 1.20.1 Tiny v2 file")
    lines = mappings.read_text().splitlines()
    require(lines[0].split() == ["tiny", "2", "0", "official", "intermediary", "named"], "Unexpected Tiny namespaces")
    named, intermediary = {}, {}
    for line in lines:
        if line.startswith("c\t"):
            _, original, mapped, name = line.split("\t")
            named[original] = name
            intermediary[name] = mapped

    def descriptor(desc, classes):
        return re.sub(r"L([^;]+);", lambda m: "L" + classes.get(m[1], m[1]) + ";", desc)

    def entries(content):
        return [tuple(row.split()) for line in content.splitlines() if (row := line.partition("#")[0].strip())]

    rules, actual = entries(source.read_text()), entries(packaged.decode())
    require(rules.pop(0) == ("accessWidener", "v2", "named") and
            actual.pop(0) == ("accessWidener", "v2", "intermediary"), "Invalid access widener namespace")
    owners = {rule[2] for rule in rules}
    members = {}
    for line in lines:
        if line.startswith("c\t"):
            owner = line.split("\t")[-1]
        elif line.startswith(("\tf\t", "\tm\t")) and owner in owners:
            _, kind, desc, _, mapped, name = line.split("\t")
            members[owner, kind, name, descriptor(desc, named)] = mapped
    expected = []
    for access, kind, owner, *member in rules:
        converted = (access, kind, intermediary[owner])
        if member:
            name, desc = member
            converted += (members[owner, kind[0], name, desc], descriptor(desc, intermediary))
        expected.append(converted)
    require(Counter(actual) == Counter(expected), f"Access widener mismatch: {Counter(expected) - Counter(actual)}, {Counter(actual) - Counter(expected)}")
    print(f"Verified {len(expected)} remapped access rules")


def artifact(path, mappings, library):
    with zipfile.ZipFile(path) as jar:
        require(jar.testzip() is None, "Invalid JAR CRC")
        names = set(jar.namelist())
        require(all(count == 1 for count in Counter(jar.namelist()).values()), "Duplicate JAR entries")
        copies = [name for name in names if re.search(r" [0-9]+\.[^./]+$", name)]
        require(not copies, f"Unexpected numbered copies in JAR: {copies[:5]}")
        require(jar.read("natives/libmcmetal.dylib") == library.read_bytes(), "Packaged native backend differs from verified dylib")
        metadata = json.loads(jar.read("fabric.mod.json"))
        resources = BASE / "src/main/resources"
        source_metadata = json.loads((resources / "fabric.mod.json").read_text())
        for key in ("accessWidener", "mixins", "entrypoints", "breaks", "depends"):
            require(metadata[key] == source_metadata[key], f"Changed Fabric metadata {key}")
        widener = metadata["accessWidener"]
        verify_widener(resources / widener, jar.read(widener), mappings)
        nested = {entry["file"] for entry in metadata["jars"]}
        require(nested == {f"META-INF/jars/lwjgl-{name}-3.3.1.jar" for name in ("shaderc", "spvc")} and nested <= names,
                "Missing or unexpected LWJGL libraries")
        for name in ("shaderc/libshaderc", "spvc/libspirv-cross"):
            require(f"macos/arm64/org/lwjgl/{name}.dylib" in names, f"Missing ARM64 native {name}")
        require(metadata["id"] == "mcopt-metal" and metadata["environment"] == "client" and metadata["depends"]["minecraft"] == "1.20.1"
                and metadata["depends"]["java"] == ">=17", "Incorrect Fabric target")
        for entries in metadata["entrypoints"].values():
            for entry in entries:
                require(entry.replace(".", "/") + ".class" in names, f"Missing entry point {entry}")
        for config in metadata["mixins"]:
            mixin = json.loads(jar.read(config))
            require(mixin == json.loads((resources / config).read_text()), f"Changed mixin config {config}")
            for name in mixin.get("client", []) + mixin.get("mixins", []):
                require((mixin["package"] + "." + name).replace(".", "/") + ".class" in names, f"Missing mixin {name}")
            if "plugin" in mixin:
                require(mixin["plugin"].replace(".", "/") + ".class" in names, f"Missing plugin for {config}")
        for source in (BASE / "src/main/resources").rglob("*"):
            if source.is_file() and source.name not in ("fabric.mod.json", widener) and not source.name.endswith(".mixins.json"):
                require(jar.read(source.relative_to(BASE / "src/main/resources").as_posix()) == source.read_bytes(), str(source))
        for legal in [ROOT / "LICENSE", ROOT / "NOTICE", *(ROOT / "LICENSES").rglob("*")]:
            if legal.is_file():
                require(jar.read(legal.relative_to(ROOT).as_posix()) == legal.read_bytes(), str(legal))
        for name in names:
            require(not name.startswith(("net/minecraft/", "com/seibel/distanthorizons/", "com/mojang/blaze3d/")), f"Bundled dependency {name}")
            if name.startswith("mcopt/") and name.endswith(".class"):
                require(struct.unpack_from(">H", jar.read(name), 6)[0] == 61, f"Not a Java 17 class: {name}")
        window = jar.read("mcopt/metal/mixin/GlfwWindowMixin.class")
        require(b"net/minecraft/class_1041" in window, "Expected Fabric intermediary Window target")
    print(f"Verified production mod {path}")


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("--jar", type=Path)
    parser.add_argument("--mappings", type=Path)
    parser.add_argument("--build-dir", type=Path, default=BASE / "build",
                        help="Gradle output containing the native backend and generated JNI headers")
    args = parser.parse_args()
    library = args.build_dir / "natives/natives/libmcmetal.dylib"
    native(library, args.build_dir / "generated/jni-headers/mcopt_metal_bindings_MetalCalls.h")
    if args.jar:
        artifact(args.jar, args.mappings, library)
