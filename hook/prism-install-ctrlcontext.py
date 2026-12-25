#!/usr/bin/env python3
"""Prism Launcher pre-launch hook: install the Controlling Context addon next to Controlling.

Prism exports INST_DIR and INST_MC_DIR to the pre-launch command. If the instance's mods
folder contains a Controlling jar and the store has a matching addon build (same Minecraft
version and loader), the addon is copied to mods/ctrlcontext-addon.jar. It never deletes
anything and never fails the launch: every problem is logged and the script exits 0.
"""
import hashlib
import json
import os
import re
import shutil
import sys
import time

STORE = os.path.expanduser(os.environ.get("CTRLCONTEXT_STORE", "~/.local/share/controlling-context"))
LOG = os.path.join(STORE, "hook.log")
TARGET_NAME = "ctrlcontext-addon.jar"
LOADERS = {
    "net.minecraftforge": "forge",
    "net.neoforged": "neoforge",
    "net.fabricmc.fabric-loader": "fabric",
    "org.quiltmc.quilt-loader": "quilt",
}


def log(msg: str) -> None:
    try:
        os.makedirs(STORE, exist_ok=True)
        with open(LOG, "a", encoding="utf-8") as f:
            f.write(f"{time.strftime('%F %T')} [{os.environ.get('INST_NAME', '?')}] {msg}\n")
    except OSError:
        pass


def sha(path: str) -> str:
    h = hashlib.sha256()
    with open(path, "rb") as f:
        for chunk in iter(lambda: f.read(1 << 16), b""):
            h.update(chunk)
    return h.hexdigest()


def parse_version(name: str):
    return tuple(int(x) for x in re.findall(r"\d+", name.split("+")[0]))


def main() -> None:
    inst_dir = os.environ.get("INST_DIR")
    mc_dir = os.environ.get("INST_MC_DIR")
    if not inst_dir or not mc_dir:
        return
    mods = os.path.join(mc_dir, "mods")
    if not os.path.isdir(mods):
        return
    if not any(re.match(r"controlling", n, re.I) and n.endswith(".jar") for n in os.listdir(mods)):
        return

    try:
        with open(os.path.join(inst_dir, "mmc-pack.json"), encoding="utf-8") as f:
            comps = {c["uid"]: c.get("version", "") for c in json.load(f)["components"]}
    except (OSError, ValueError, KeyError):
        log("cannot read mmc-pack.json, skipping")
        return
    mc = comps.get("net.minecraft", "")
    loaders = [v for k, v in LOADERS.items() if k in comps]
    if not mc or not loaders:
        log(f"unknown mc/loader ({mc!r}, {loaders}), skipping")
        return

    best = None
    for name in os.listdir(STORE) if os.path.isdir(STORE) else []:
        m = re.fullmatch(r"ctrlcontext-(.+)\+mc(.+)-(\w+)\.jar", name)
        if m and m.group(2) == mc and m.group(3) in loaders:
            if best is None or parse_version(m.group(1)) > parse_version(best[0]):
                best = (m.group(1), name)
    if best is None:
        log(f"Controlling present but no addon build for mc {mc} / {loaders}")
        return

    src = os.path.join(STORE, best[1])
    dst = os.path.join(mods, TARGET_NAME)
    if os.path.exists(dst) and sha(src) == sha(dst):
        return
    shutil.copyfile(src, dst)
    log(f"installed {best[1]} -> {dst}")


if __name__ == "__main__":
    try:
        main()
    except Exception as e:  # never break a game launch
        log(f"error: {e!r}")
    sys.exit(0)
