#!/usr/bin/env python3
# SPDX-License-Identifier: Apache-2.0
"""Restore the exact tested Fabric JAR offline using four local Maven artifacts."""
import argparse
from base64 import b64decode
from hashlib import sha256
from io import BytesIO
import json
from pathlib import Path
from zipfile import ZipFile
import zlib


def require(condition, reason):
    if not condition:
        raise SystemExit(reason)


def digest(data):
    return sha256(data).hexdigest()


def library(root, name, expected=None):
    # Accept a flat directory or the org.lwjgl subtree of a Gradle cache.
    module = name.split("-3.3.1")[0]
    require(module in ("lwjgl-shaderc", "lwjgl-spvc") and
            name in (module + "-3.3.1.jar", module + "-3.3.1-natives-macos-arm64.jar"),
            "Unexpected library name")
    paths = [root / name, *sorted((root / module / "3.3.1").glob("*/" + name))]
    for path in paths:
        if path.is_file():
            data = path.read_bytes()
            if expected is None or digest(data) == expected:
                return data
    raise SystemExit("Missing or mismatched local library " + name)


def restore(layout, read):
    # Match Java's ZIP headers, data descriptors, ordering and directory exactly.
    output = BytesIO()
    for name, method, header in layout["entries"]:
        output.write(b64decode(header))
        data = read(name)
        output.write(zlib.compress(data, 6)[2:-4] if method == 8 else data)
    output.write(b64decode(layout["directory"]))
    result = output.getvalue()
    require(digest(result) == layout["sha256"],
            "JAR checksum mismatch. Check the core, LWJGL artifacts and zlib version.")
    return result


def assemble(recipe, core, root):
    require(digest(core) == recipe["core"], "Wrong renderer core")
    additions = {}
    for target, item in recipe["libraries"].items():
        data = library(root, item["file"], item["sha256"])
        with ZipFile(BytesIO(data)) as source:
            if target.endswith(".dylib"):
                additions[target] = source.read(target)
            else:
                def read(name):
                    if name == "fabric.mod.json":
                        return b64decode(item["metadata"])
                    return source.read(name)
                additions[target] = restore(item["layout"], read)
    with ZipFile(BytesIO(core)) as source:
        return restore(recipe["renderer"], lambda name: additions[name] if name in additions else source.read(name))


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("libraries", type=Path, help="Local directory with LWJGL 3.3.1 artifacts")
    args = parser.parse_args()
    base = Path(__file__).resolve().parents[1] / "renderer"
    recipe = json.loads((base / "layout.json").read_bytes())
    name = recipe["name"]
    require(Path(name).name == name and name.endswith(".jar"), "Bad renderer name")
    data = assemble(recipe, (base / "core" / name).read_bytes(), args.libraries)
    output = base / name
    if output.exists():
        require(output.read_bytes() == data, "Different output exists. Use a fresh extraction.")
    else:
        with output.open("xb") as stream:
            stream.write(data)
    require(output.read_bytes() == data, "Output verification failed")
    print(digest(data), output)


if __name__ == "__main__":
    main()
