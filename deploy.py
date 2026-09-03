from __future__ import annotations

from datetime import datetime
from pathlib import Path
import hashlib
import json
import os
import shutil
import tempfile


PROJECT = Path(__file__).resolve().parent
VERSION = "0.1.25-local"
SHORT_VERSION = VERSION.removesuffix("-local")
SOURCE = PROJECT / "build" / "libs" / f"plaincraft-hyperspeed-lod-cruise-{VERSION}.jar"
TARGET_NAME = f"[极速飞行]plaincraft-hyperspeed-lod-cruise-{VERSION}.jar"
ROOT = Path(r"D:\minecraft\修补mod")
ACTIVE_MODS = Path(r"D:\minecraft\Plain Craft Launcher 2\.minecraft\versions\【云游四海】WAYFARING\mods")
UPDATE_RELEASE = ROOT / "1.6.05后续更新" / "极速飞行LOD巡航"
RELEASE_DIRS = [
    ROOT / "包含所有前置-CAIMEO自己写的mod" / "极速飞行LOD巡航",
    ROOT / "不包含前置-CAIMEO自己写的mod" / "极速飞行LOD巡航",
    UPDATE_RELEASE,
    ROOT / "1.6-RC1 构建产物" / "极速飞行LOD巡航",
]
BACKUP_DIRS = [
    ROOT / "回滚备份" / "极速飞行LOD巡航",
    ROOT / "1.6-RC1 构建产物" / "历史备份" / "极速飞行LOD巡航",
]


def sha256(path: Path) -> str:
    digest = hashlib.sha256()
    with path.open("rb") as stream:
        for block in iter(lambda: stream.read(1024 * 1024), b""):
            digest.update(block)
    return digest.hexdigest().upper()


def atomic_copy(source: Path, target: Path) -> None:
    target.parent.mkdir(parents=True, exist_ok=True)
    with tempfile.NamedTemporaryFile(delete=False, dir=target.parent, suffix=".tmp") as temporary:
        temporary_path = Path(temporary.name)
    try:
        shutil.copy2(source, temporary_path)
        os.replace(temporary_path, target)
    finally:
        temporary_path.unlink(missing_ok=True)


def find_one(pattern: str) -> Path:
    matches = list(ACTIVE_MODS.glob(pattern))
    if len(matches) != 1:
        raise RuntimeError(f"Expected one runtime dependency for {pattern}, found {matches}")
    return matches[0]


def find_wing_runtime() -> Path:
    matches = [
        path
        for pattern in ("WingsAC-*.jar", "FantasticWings-*.jar")
        for path in ACTIVE_MODS.glob(pattern)
        if not path.name.endswith("-sources.jar")
    ]
    unique = sorted(set(matches))
    if len(unique) != 1:
        raise RuntimeError(
            "Expected exactly one Wings: AC or Fantastic Wings runtime jar; "
            f"found {unique}"
        )
    return unique[0]


if not SOURCE.is_file():
    raise RuntimeError(f"Missing build artifact: {SOURCE}")

destinations = [ACTIVE_MODS / TARGET_NAME]
for directory in RELEASE_DIRS:
    destinations.append(directory / TARGET_NAME)

backup_stamp = datetime.now().strftime("%Y%m%d-%H%M%S")
existing_jars = sorted({
    old_jar
    for directory in [ACTIVE_MODS, *RELEASE_DIRS]
    for old_jar in directory.glob("[[]极速飞行]plaincraft-hyperspeed-lod-cruise-*.jar")
})
for old_jar in existing_jars:
    for backup_dir in BACKUP_DIRS:
        atomic_copy(old_jar, backup_dir / f"{backup_stamp}-{old_jar.parent.name}-{old_jar.name}")

for directory in [ACTIVE_MODS, *RELEASE_DIRS]:
    for old_jar in directory.glob("[[]极速飞行]plaincraft-hyperspeed-lod-cruise-*.jar"):
        if old_jar.name != TARGET_NAME:
            old_jar.unlink()

for destination in destinations:
    atomic_copy(SOURCE, destination)

atomic_copy(PROJECT / "README.md", UPDATE_RELEASE / "使用说明.md")
atomic_copy(PROJECT / "config-example.json", UPDATE_RELEASE / "配置示例.json")

source_hash = sha256(SOURCE)
for destination in destinations:
    if sha256(destination) != source_hash:
        raise RuntimeError(f"Hash mismatch: {destination}")

dependency_paths = [
    find_wing_runtime(),
    find_one("vss-1.0.0+mc1.21.1.jar"),
    find_one("vss-performance-patch-*.jar"),
]
report = {
    "version": VERSION,
    "builtAt": datetime.now().astimezone().isoformat(),
    "source": str(SOURCE),
    "sha256": source_hash,
    "destinations": [str(path) for path in destinations],
    "dependencies": {
        path.name: sha256(path)
        for path in dependency_paths
    },
}
report_path = ROOT / "1.6.05后续更新" / f"deployment-hyperspeed-lod-cruise-{SHORT_VERSION}.json"
report_path.parent.mkdir(parents=True, exist_ok=True)
report_path.write_text(json.dumps(report, ensure_ascii=False, indent=2), encoding="utf-8")
print(report_path)
print(source_hash)
