"""Inspect the pinned, locally supplied Mellow ZIP. No extraction or asset export."""
import hashlib
import json
import posixpath
import re
import sys
import zipfile
from pathlib import Path

DIGEST = "b46c5460cae9afe4d5b68bf6ac398661c01278d1c50b99070931f1477ecf8899"
INCLUDE = re.compile(r'^\s*#\s*include\s+"([^"]+)"', re.M)
BUILTIN = re.compile(r'\b(?:gl_(?:Vertex|Color|Normal|NormalMatrix|ModelView\w*|Projection\w*|'
                     r'TextureMatrix|MultiTexCoord\d+|FragData|FragColor|FragDepth)|ftransform)\b')
SAMPLER = re.compile(r'\b(?:dhDepthTex\d+|depthtex\d+|shadowtex\d+|colortex\d+|gaux\d+)\b')
ROUTING = re.compile(r'\b(DRAWBUFFERS|RENDERTARGETS):\s*([0-9, ]+)')


def inspect(archive, entry):
    # Visit each source once. Collect both sides of conditional directives.
    seen, pending, missing, code = set(), [entry], set(), []
    while pending:
        path = pending.pop()
        if path in seen:
            continue
        seen.add(path)
        try:
            src = archive.read(path).decode("utf-8-sig")
        except KeyError:
            missing.add(path)
            continue
        routes = sorted({name + ":" + value.strip() for name, value in ROUTING.findall(src)})
        clean = re.sub(r'/\*.*?\*/|//[^\n]*', ' ', src, flags=re.S)
        code.append((clean, routes))
        for inc in INCLUDE.findall(clean):
            base = "shaders" if inc.startswith("/") else posixpath.dirname(path)
            pending.append(posixpath.normpath(posixpath.join(base, inc.lstrip("/"))))
    combined = "\n".join(src for src, _ in code)
    return dict(sources=len(code), missing=sorted(missing),
                legacy=sorted(set(BUILTIN.findall(combined))),
                references=sorted(set(SAMPLER.findall(combined))),
                outputs=sorted({r for _, routes in code for r in routes}))


def main(path):
    with path.open("rb") as stream:
        digest = hashlib.sha256()
        for block in iter(lambda: stream.read(1 << 18), b""):
            digest.update(block)
        if digest.hexdigest() != DIGEST:
            raise SystemExit("Expected the pinned Mellow 3.5 input. See the feasibility report.")
    with zipfile.ZipFile(path) as archive:
        entries = sorted(p for p in archive.namelist()
                         if re.fullmatch(r'shaders/world0/[^/]+\.(?:vsh|fsh|gsh|csh|tcs|tes)', p))
        print(json.dumps({"sha256": DIGEST, "scope": "static union before option preprocessing",
                          "stages": {p.split("/")[-1]: inspect(archive, p) for p in entries}},
                         indent=2, sort_keys=True))


if __name__ == "__main__":
    if len(sys.argv) != 2:
        raise SystemExit("Pass the local Mellow 3.5 ZIP as the only argument")
    main(Path(sys.argv[1]))
