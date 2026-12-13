#!/usr/bin/env python3
# SPDX-License-Identifier: Apache-2.0
"""Create an optional 1.20.1 advancement-only data pack from a local Copycats 3.0.10 JAR."""
import argparse
import json
from pathlib import Path
import re
import zipfile


def convert(jar):
    files = {}
    redirected = 0
    prefix = "data/copycats/advancements/recipes/crafting/"
    for name in jar.namelist():
        if not name.startswith(prefix) or not name.endswith(".json"):
            continue
        stem = name[len(prefix):-5]
        if not re.fullmatch(r"[a-z0-9_]+", stem) or name in files:
            raise ValueError(f"Unexpected path {name}")
        wrapper = json.loads(jar.read(name))
        if set(wrapper) != {"advancements"}:
            raise ValueError(f"Unknown format in {name}")
        entry, = wrapper["advancements"]
        body = entry["advancement"]
        conditions = entry["fabric:load_conditions"]
        recipe = json.loads(jar.read(name.replace("/advancements/", "/")))
        branch, = recipe["recipes"]
        if (set(entry) != {"advancement", "fabric:load_conditions"}
                or "fabric:load_conditions" in body or not conditions
                or recipe["type"] != "porting_lib:conditional"
                or branch["fabric:load_conditions"] != conditions
                or any(c["condition"] != "copycats:feature_enabled" for c in conditions)):
            raise ValueError(f"Refusing to change conditional logic for {name}")
        # Porting Lib registers the recipe under its file path, regardless of crafting type.
        target = "copycats:crafting/" + stem
        original, = body["rewards"]["recipes"]
        criterion = body["criteria"]["has_the_recipe"]
        if (original not in (target, "copycats:stonecutting/" + stem)
                or criterion["trigger"] != "minecraft:recipe_unlocked"
                or criterion["conditions"]["recipe"] != original):
            raise ValueError(f"Unexpected unlock criterion in {name}")
        if original != target:
            if branch["recipe"]["type"] != "minecraft:stonecutting":
                raise ValueError(f"Unexpected recipe type in {name}")
            redirected += 1
            criterion["conditions"]["recipe"] = target
            body["rewards"]["recipes"] = [target]
        # Fabric's JSON loader evaluates conditions on the root object.
        files[name] = {"fabric:load_conditions": conditions, **body}
    if (len(files), redirected) != (68, 39):
        raise ValueError("Expected the 68 wrapped advancements and 39 stale IDs in Copycats 3.0.10")
    return files


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("source", type=Path)
    parser.add_argument("output", type=Path, help="New local data pack ZIP")
    args = parser.parse_args()
    with zipfile.ZipFile(args.source) as jar:
        files = convert(jar)
    files["pack.mcmeta"] = {"pack": {"pack_format": 15, "description":
        "Copycats 3.0.10 recipe advancement compatibility for Fabric 1.20.1"}}
    with zipfile.ZipFile(args.output, "x") as out:
        for path, data in sorted(files.items()):
            out.writestr(zipfile.ZipInfo(path), json.dumps(data, indent=2) + "\n")
    print("Prepared 68 conditional recipe advancements, corrected 39 recipe IDs.")


if __name__ == "__main__":
    main()
