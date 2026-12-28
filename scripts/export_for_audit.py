#!/usr/bin/env python3
"""
Exports clean source code for AI auditing or backup:
1. pblocker_source_only.zip  (clean source tree, zero build/class artifacts)
2. pblocker_audit_bundle.md  (single readable file optimized for AI context limits)
"""
import os
import zipfile
from pathlib import Path

ROOT = Path(".").resolve()
OUT_MD = ROOT / "pblocker_audit_bundle.md"
OUT_ZIP = ROOT / "pblocker_source_only.zip"

EXCLUDE_DIRS = {
    "build", ".gradle", ".idea", ".git", ".cxx", "captures",
    "__pycache__", "node_modules", ".kotlin"
}
EXCLUDE_FILES = {
    "local.properties", "pblocker_audit_bundle.md", "pblocker_source_only.zip"
}
EXCLUDE_EXTS = {
    ".class", ".dex", ".apk", ".aab", ".ap_", ".jar", ".so",
    ".bak", ".jks", ".keystore", ".iml", ".png", ".webp", ".jpg"
}
TEXT_EXTS = {
    ".kt", ".java", ".kts", ".toml", ".xml", ".pro",
    ".properties", ".py", ".sh", ".md", ".txt", ".json"
}

def collect_clean_files():
    files = []
    for dirpath, dirnames, filenames in os.walk(ROOT):
        dirnames[:] = sorted(d for d in dirnames if d not in EXCLUDE_DIRS)
        for fname in sorted(filenames):
            if fname in EXCLUDE_FILES:
                continue
            fpath = Path(dirpath) / fname
            if fpath.suffix.lower() in EXCLUDE_EXTS:
                continue
            files.append(fpath.relative_to(ROOT))
    return sorted(files)

def main():
    files = collect_clean_files()

    # 1. Create clean ZIP
    with zipfile.ZipFile(OUT_ZIP, "w", compression=zipfile.ZIP_DEFLATED) as zf:
        for rel in files:
            zf.write(ROOT / rel, arcname=str(rel))

    # 2. Create AI-optimized single Markdown bundle
    parts = [
        "# PBlocker Android Project — Clean Source Audit Bundle\n",
        f"Total source/config files: {len(files)}\n\n",
        "## Project File Tree\n```text\n"
    ]
    parts.extend(f"{rel}\n" for rel in files)
    parts.append("```\n\n## Source Files\n")

    for rel in files:
        fpath = ROOT / rel
        if fpath.suffix.lower() not in TEXT_EXTS:
            continue
        text = fpath.read_text(encoding="utf-8", errors="replace")
        lang = fpath.suffix.lstrip(".")
        if lang == "kts":
            lang = "kotlin"
        elif lang == "pro":
            lang = "proguard"

        # Trim huge blocklist raw file to prevent blowing up AI context window
        if rel.as_posix().endswith("starter_domains.txt"):
            lines = text.splitlines()
            if len(lines) > 40:
                sample = "\n".join(lines[:20] + [f"... ({len(lines) - 30} more domains omitted) ..."] + lines[-10:])
                text = sample

        parts.append(f"\n### `{rel}`\n```{lang}\n{text.rstrip()}\n```\n")

    OUT_MD.write_text("".join(parts), encoding="utf-8")

    print(f"Exported {len(files)} clean files.")
    print(f"  AI Bundle : {OUT_MD.name} ({OUT_MD.stat().st_size / 1024:.1f} KB)")
    print(f"  Clean ZIP : {OUT_ZIP.name} ({OUT_ZIP.stat().st_size / 1024:.1f} KB)")

if __name__ == "__main__":
    main()
