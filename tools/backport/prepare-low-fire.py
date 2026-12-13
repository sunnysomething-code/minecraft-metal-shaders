#!/usr/bin/env python3
# SPDX-License-Identifier: Apache-2.0
"""Build a local strict-JSON overlay for the supplied Low Fire pack. Never rewrite the input ZIP."""
import argparse
import json
from pathlib import Path
import zipfile

def overlay(source):
    files = {}
    with zipfile.ZipFile(source) as archive:
        for name in archive.namelist():
            if not name.startswith("assets/minecraft/models/block/") or not name.endswith(".json"):
                continue
            raw = archive.read(name).decode("utf-8-sig").strip()
            model, end = json.JSONDecoder().raw_decode(raw)
            tail = raw[end:].strip()
            if not tail:
                continue
            comments = [line.strip() for line in tail.splitlines() if line.strip()]
            if (not all(line.startswith("//") for line in comments)
                    or "Oculie" not in tail or "CC BY 4.0" not in tail
                    or not name.split("/")[-1].startswith(("fire_", "soul_fire_"))
                    or not isinstance(model, dict) or "__comment" in model):
                raise ValueError(f"Unexpected model or footer in {name}")
            # Preserve the complete original attribution and permission statement in every changed model.
            files[name] = dict(model, __comment=tail)
    if len(files) != 8:
        raise ValueError(f"Expected the tested eight model footers, found {len(files)}")
    files["pack.mcmeta"] = {"pack": {"pack_format": 15, "description":
        "Low Fire by Oculie (CC BY 4.0) | JSON footer conversion for Minecraft 1.20.1"}}
    return files

def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("source", type=Path)
    parser.add_argument("output", type=Path, help="New overlay ZIP, load above Low Fire")
    args = parser.parse_args()
    data = overlay(args.source)
    with zipfile.ZipFile(args.output, "x") as out:
        for path, model in sorted(data.items()):
            out.writestr(zipfile.ZipInfo(path), json.dumps(model, indent=2) + "\n")
    print("Converted 8 Low Fire model footers, retaining attribution and license.")

if __name__ == "__main__":
    main()
