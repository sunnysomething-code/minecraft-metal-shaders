#!/usr/bin/env python3
# SPDX-License-Identifier: Apache-2.0
"""Verify native JNI exports and compare the production artifact to source and its compiled ARM64 library."""
import argparse
from collections import Counter
import json
from pathlib import Path
import re
import struct
import subprocess
import zipfile

ROOT = Path(__file__).resolve().parents[2]
BASE = ROOT / "metal"
LIB = BASE / "build/natives/natives/libmcmetal.dylib"
HEADER = BASE / "build/generated/jni-headers/mcopt_metal_bindings_MetalCalls.h"


def require(condition, message):
    if not condition:
        raise SystemExit(message)


def native():
    arch = subprocess.check_output(["xcrun", "lipo", "-archs", LIB], text=True).strip()
    require(arch == "arm64", f"Unexpected native architectures {arch}")
    expected = set(re.findall(r"JNICALL (Java_\w+)", HEADER.read_text()))
    symbols = subprocess.check_output(["xcrun", "nm", "-gUj", LIB], text=True)
    exported = {s[1:] for s in symbols.splitlines() if s.startswith("_Java_mcopt_metal_bindings_")}
    require(expected and expected == exported, f"JNI missing={expected - exported}, extra={exported - expected}")
    print(f"Verified ARM64 library and {len(expected)} matching JNI exports")


def artifact(path):
    with zipfile.ZipFile(path) as jar:
        require(jar.testzip() is None, "Invalid JAR CRC")
        names = set(jar.namelist())
        require(all(count == 1 for count in Counter(jar.namelist()).values()), "Duplicate JAR entries")
        require(jar.read("natives/libmcmetal.dylib") == LIB.read_bytes(), "Packaged native backend differs from verified dylib")
        metadata = json.loads(jar.read("fabric.mod.json"))
        require(metadata["id"] == "mcopt-metal" and metadata["environment"] == "client" and metadata["depends"]["minecraft"] == "1.20.1"
                and metadata["depends"]["java"] == ">=17", "Incorrect Fabric target")
        for entries in metadata["entrypoints"].values():
            for entry in entries:
                require(entry.replace(".", "/") + ".class" in names, f"Missing entry point {entry}")
        for config in metadata["mixins"]:
            mixin = json.loads(jar.read(config))
            for name in mixin.get("client", []) + mixin.get("mixins", []):
                require((mixin["package"] + "." + name).replace(".", "/") + ".class" in names, f"Missing mixin {name}")
            if "plugin" in mixin:
                require(mixin["plugin"].replace(".", "/") + ".class" in names, f"Missing plugin for {config}")
        for source in (BASE / "src/main/resources").rglob("*"):
            if source.is_file() and source.name != "fabric.mod.json" and not source.name.endswith(".mixins.json"):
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
    args = parser.parse_args()
    native()
    if args.jar:
        artifact(args.jar)
