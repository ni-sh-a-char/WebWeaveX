#!/usr/bin/env python3
"""Validate Java parity manifest against Java source tree and parity matrix."""

from __future__ import annotations

import json
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
MANIFEST_PATH = ROOT / "PARITY_MANIFEST.json"
MATRIX_PATH = ROOT / "java" / "JAVA_PARITY_MATRIX.md"
JAVA_SRC = ROOT / "java" / "src" / "main" / "java" / "io" / "webweavex"


def main() -> int:
    if not MANIFEST_PATH.is_file():
        print(f"MISSING manifest: {MANIFEST_PATH}", file=sys.stderr)
        return 1
    if not MATRIX_PATH.is_file():
        print(f"MISSING parity matrix: {MATRIX_PATH}", file=sys.stderr)
        return 1

    manifest = json.loads(MANIFEST_PATH.read_text(encoding="utf-8"))
    apis = manifest.get("apis", [])
    if len(apis) < 110:
        print(f"Expected >= 110 manifest APIs, found {len(apis)}", file=sys.stderr)
        return 1

    class_sources: dict[str, str] = {}
    for jf in JAVA_SRC.rglob("*.java"):
        rel = jf.relative_to(JAVA_SRC).as_posix().removesuffix(".java").replace("/", ".")
        fqcn = f"io.webweavex.{rel}"
        class_sources[fqcn] = jf.read_text(encoding="utf-8", errors="ignore")

    missing = []
    for entry in apis:
        cls = entry.get("java_class", "")
        method = entry.get("java_method", "")
        src = class_sources.get(cls)
        if not src or not re.search(rf"\b{re.escape(method)}\s*\(", src):
            missing.append(f"{cls}#{method}")

    if missing:
        print(f"Manifest drift: {len(missing)} missing methods: {missing[:10]}", file=sys.stderr)
        return 1

    matrix_text = MATRIX_PATH.read_text(encoding="utf-8")
    proven_count = matrix_text.count("Implemented (parity-proven)")
    if proven_count < 110:
        print(f"Parity matrix proven count {proven_count} < 110", file=sys.stderr)
        return 1

    print(
        f"Manifest validation PASS: {len(apis)} APIs verified against source, "
        f"{proven_count} parity-proven entries in JAVA_PARITY_MATRIX.md."
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
