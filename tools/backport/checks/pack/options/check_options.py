#!/usr/bin/env python3
# SPDX-License-Identifier: Apache-2.0
"""Java 17, remapped renderer only, no Minecraft client or personal config."""
import argparse
import os
from pathlib import Path
import subprocess
import tempfile

parser = argparse.ArgumentParser()
parser.add_argument("jdk_bin", type=Path)
parser.add_argument("renderer", type=Path)
args = parser.parse_args()
jdk = args.jdk_bin.resolve()
jar = args.renderer.resolve(strict=True)
source = Path(__file__).resolve().with_name("OptionChecks.java")
with tempfile.TemporaryDirectory(prefix="shade-options-") as tmp:
    root = Path(tmp)
    (root / ".option-test").touch()
    (root / "config").mkdir()
    (root / "config/mcopt.properties").write_text("profile=none\nmcopt.shade.preset=performance\n")
    subprocess.run([jdk / "javac", "-J-Xmx96m", "-J-XX:ActiveProcessorCount=2", "-proc:none",
                    "-cp", jar, "-d", tmp, source], cwd=tmp, check=True)
    for i in range(5):
        result = subprocess.run([jdk / "java", "-Xmx96m", "-XX:ActiveProcessorCount=2", "-Dmcopt.shade=true",
                                 "-cp", tmp + os.pathsep + str(jar), "mcopt.metal.shade.OptionChecks",
                                 str(i % 4), "verify" if i == 4 else "set"],
                                cwd=tmp, stdout=subprocess.PIPE, text=True, check=True)
        for line in result.stdout.splitlines():
            if line.startswith("Checked "):
                print(line)
    print("Four fresh JVM transitions passed")
