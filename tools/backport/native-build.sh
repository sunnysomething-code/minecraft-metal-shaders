#!/usr/bin/env bash
# SPDX-License-Identifier: Apache-2.0
set -euo pipefail
if [[ $(uname -s) != Darwin || $(uname -m) != arm64 ]]; then
	echo 'libmcmetal requires an Apple Silicon macOS host with the Metal SDK.' >&2
	exit 1
fi
root=$(cd "$(dirname "$0")/../.." && pwd)
sources=$1
headers=$2
output=$3
jdk=$4
sdk=$(xcrun --sdk macosx --show-sdk-path)
compiler=$(xcrun --sdk macosx --find clang)
mkdir -p "$(dirname "$output")"
"$compiler" -arch arm64 -isysroot "$sdk" -mmacosx-version-min=15.0 -O2 -fno-objc-arc -Wall \
	-Werror=implicit-function-declaration -dynamiclib -install_name @rpath/libmcmetal.dylib \
	-I"$root/metal/src/main/native" -I"$headers" -I"$jdk/include" -I"$jdk/include/darwin" \
	"$sources"/*.m "$sources"/*.c -framework AppKit -framework CoreGraphics -framework CoreVideo \
	-framework Foundation -framework Metal -framework QuartzCore -o "$output"
[[ $(xcrun lipo -archs "$output") == arm64 ]]
