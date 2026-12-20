#!/usr/bin/env python3
# SPDX-License-Identifier: Apache-2.0
"""Find literal JVM type references in copied and nested mod archives.

Scans raw class bytes for the internal or dotted class name, including
descriptors, signatures, annotations and literal reflection. Positive results
need bytecode review. Constructed names and transformed classes can be missed.
"""
import argparse
from io import BytesIO
from pathlib import Path
import zipfile


def scan(src, label, names):
    archives = 1
    classes = 0
    with zipfile.ZipFile(src) as jar:
        for info in jar.infolist():
            name = info.filename
            if name.endswith(".jar"):
                a, c = scan(BytesIO(jar.read(info)), label + "!" + name, names)
                archives += a
                classes += c
            elif name.endswith(".class"):
                classes += 1
                data = jar.read(info)
                for target, literals in names.items():
                    if any(literal in data for literal in literals):
                        print(target, label, name, sep="\t")
    return archives, classes


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("mods", type=Path)
    parser.add_argument("types", nargs="+")
    args = parser.parse_args()
    names = {s: (s.replace(".", "/").encode(), s.replace("/", ".").encode()) for s in args.types}
    jars = sorted(p for p in args.mods.glob("*.jar") if p.name != "probe.jar")
    if not jars:
        parser.error("Expected an isolated mod directory")
    results = [scan(p, p.name, names) for p in jars]
    print(len(jars), "top-level JARs,", sum(a for a, _ in results), "archives,",
          sum(c for _, c in results), "classes")


if __name__ == "__main__":
    main()
