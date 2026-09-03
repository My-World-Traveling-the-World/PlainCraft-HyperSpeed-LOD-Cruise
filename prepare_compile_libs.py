from __future__ import annotations

from pathlib import Path
import os
import tempfile
import zipfile


PROJECT = Path(__file__).resolve().parent
MODS = Path(r"D:\minecraft\Plain Craft Launcher 2\.minecraft\versions\【云游四海】WAYFARING\mods")
OUTPUT = PROJECT / "compile-libs"


def find_one(pattern: str) -> Path:
    matches = list(MODS.glob(pattern))
    if len(matches) != 1:
        raise RuntimeError(f"Expected one {pattern}, found {matches}")
    return matches[0]


def rewrite_manifest(source: Path, target: Path) -> None:
    target.parent.mkdir(parents=True, exist_ok=True)
    with zipfile.ZipFile(source) as source_zip:
        manifest = source_zip.read("META-INF/MANIFEST.MF").decode("utf-8")
        lines = []
        for line in manifest.splitlines():
            if line.startswith("Fabric-Loom-Version:"):
                line = "Fabric-Loom-Version: 1.16.3"
            elif line.startswith("Fabric-Gradle-Version:"):
                line = "Fabric-Gradle-Version: 9.4.1"
            lines.append(line)
        rewritten = ("\r\n".join(lines) + "\r\n").encode("utf-8")
        with tempfile.NamedTemporaryFile(delete=False, dir=target.parent, suffix=".jar") as temporary:
            temporary_path = Path(temporary.name)
        try:
            with zipfile.ZipFile(temporary_path, "w", zipfile.ZIP_DEFLATED, compresslevel=9) as target_zip:
                for entry in source_zip.infolist():
                    if entry.filename == "META-INF/MANIFEST.MF":
                        target_zip.writestr(entry, rewritten)
                    else:
                        target_zip.writestr(entry, source_zip.read(entry.filename))
            os.replace(temporary_path, target)
        finally:
            temporary_path.unlink(missing_ok=True)


rewrite_manifest(
    find_one("vss-performance-patch-*.jar"),
    OUTPUT / "vss-performance-patch-compile.jar",
)
print(OUTPUT)
