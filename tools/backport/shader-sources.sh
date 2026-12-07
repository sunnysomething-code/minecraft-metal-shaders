#!/usr/bin/env bash
# SPDX-License-Identifier: Apache-2.0
# Assemble a reference set using the pinned upstream release until the target renderer can assemble its own.
set -euo pipefail
root=$(cd "$(dirname "$0")/../.." && pwd)
dest=$1
mkdir -p "$dest/classes" "$dest/metal"
baseline=${2:-$dest/upstream.jar}
if [[ ! -f "$baseline" ]]; then
	curl --fail --location --retry 3 --output "$baseline" https://github.com/GaelQuinta/minecraft-metal-shaders/releases/download/v2.0.1-alpha/metal-shaders-2.0.1-alpha.jar
fi
python3 - "$baseline" <<'PY'
import hashlib, pathlib, sys
if hashlib.sha256(pathlib.Path(sys.argv[1]).read_bytes()).hexdigest() != 'e0c7c14faba7249dfe902daecbc1507b6cb3ac1ec3b80fd9d6ae05cebfd69cb3':
    sys.exit("Incorrect upstream shader reference JAR")
PY
javac -cp "$baseline" -d "$dest/classes" "$root/tools/shade/ShadeMslDump.java"
java -Dmcopt.shade=true -Dmcopt.shade.glossy=true -cp "$dest/classes:$root/metal/src/main/resources:$baseline" ShadeMslDump "$dest/metal"
test -s "$dest/metal/dh_terrain_water.fs.metal"
test -s "$dest/metal/post.metal"
