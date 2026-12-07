#!/usr/bin/env bash
# SPDX-License-Identifier: Apache-2.0
set -euo pipefail
sources=$1
output=$2
count=0
while IFS= read -r -d '' shader; do
	relative=${shader#"$sources"/}
	air="$output/$relative.air"
	mkdir -p "$(dirname "$air")"
	xcrun --sdk macosx metal -c "$shader" -o "$air"
	# Each variant may legitimately export the same stage names under different defines.
	xcrun --sdk macosx metallib "$air" -o "$output/$relative.metallib"
	count=$((count + 1))
done < <(find "$sources" -type f -name '*.metal' -print0)
test "$count" -gt 0
echo "Compiled and linked $count Metal shader variants."
