#!/usr/bin/env python3
# SPDX-License-Identifier: Apache-2.0
"""Package only verified production binaries, installation material and local overlay tools."""
import argparse
from hashlib import sha256
import json
from pathlib import Path
import subprocess
import sys
from zipfile import ZipFile, ZipInfo, ZIP_DEFLATED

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


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--build-dir", type=Path, default=ROOT / "metal/build")
    parser.add_argument("--tested-mods", type=Path, required=True, help="Isolated production mods directory")
    parser.add_argument("--manifest", type=Path, required=True, help="Reviewed compatibility Markdown")
    parser.add_argument("output", type=Path)
    args = parser.parse_args()
    # Record the packaging checkpoint. Equality with the actually launched binaries
    # is checked separately below. Never infer binary provenance from HEAD alone.
    dirty = subprocess.check_output(["git", "status", "--porcelain", "--untracked-files=no"], cwd=ROOT)
    check(not dirty, "Commit tracked source and documentation changes before packaging")
    revision = subprocess.check_output(["git", "rev-parse", "--verify", "HEAD"], cwd=ROOT)
    files = {"INSTALL.md": ROOT / "docs/FABRIC_1_20_1.md", "COMPATIBILITY.md": args.manifest,
             "READINESS.md": ROOT / "docs/FABRIC_1_20_1_READINESS.md",
             "CHANGELOG.md": ROOT / "docs/FABRIC_1_20_1_CHANGELOG.md",
             "GL_AUDIT.md": ROOT / "docs/FABRIC_1_20_1_GL_AUDIT.md",
             "PARITY.md": ROOT / "docs/FABRIC_1_20_1_PARITY.md",
             "BENCHMARKS.md": ROOT / "docs/FABRIC_1_20_1_BENCHMARKS.md",
             "LICENSE": ROOT / "LICENSE", "NOTICE": ROOT / "NOTICE"}
    for path in (ROOT / "LICENSES").glob("*.txt"):
        files["LICENSES/" + path.name] = path
    for name in ("prepare-copycats.py", "prepare-low-fire.py"):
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
        files[("adapters/" if folder else "renderer/") + binary.name] = binary
    payload = {name: path.read_bytes() for name, path in sorted(files.items())}
    payload["REVISION.txt"] = revision
    check(b"/Users/" not in payload["COMPATIBILITY.md"], "Remove private paths before packaging")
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
