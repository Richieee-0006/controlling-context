#!/usr/bin/env python3
"""Prism Launcher pre-launch hook: install the Controlling Context addon next to Controlling.

Prism exports INST_DIR and INST_MC_DIR to the pre-launch command. If the instance's mods
folder contains Controlling (any version, found by file name or by its classes), the hook
picks the addon build whose Minecraft range and loader fit the instance (store/index.json)
and copies it to mods/ctrlcontext-addon.jar. It never deletes anything and never fails the
launch: every problem is logged and the script exits 0.
"""
import hashlib
import json
import os
import re
import shutil
import sys
import time
import zipfile

STORE = os.path.expanduser(os.environ.get("CTRLCONTEXT_STORE", "~/.local/share/controlling-context"))
LOG = os.path.join(STORE, "hook.log")
TARGET_NAME = "ctrlcontext-addon.jar"
LOADERS = {
    "net.minecraftforge": "forge",
    "net.neoforged": "neoforge",
    "net.fabricmc.fabric-loader": "fabric",
    "org.quiltmc.quilt-loader": "quilt",
}
MARKER = "com/blamejared/controlling/client/NewKeyBindsScreen.class"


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


def vtuple(v: str):
    return tuple(int(x) for x in re.findall(r"\d+", v.split("-")[0]))


def find_controlling(mods: str):
    """Return the file name of the Controlling jar, or None. Name first, then class scan."""
    jars = [n for n in os.listdir(mods) if n.endswith(".jar") and n != TARGET_NAME]
    for n in jars:
        if re.match(r"controlling", n, re.I):
            return n
    for n in jars:  # renamed jar: look for the Controlling classes
        try:
            with zipfile.ZipFile(os.path.join(mods, n)) as z:
                z.getinfo(MARKER)
                return n
        except (KeyError, zipfile.BadZipFile, OSError):
            continue
    return None


def pick(index, mc: str, loaders):
    mcv = vtuple(mc)
    fits = [e for e in index
            if e["loader"] in loaders and vtuple(e["mc_min"]) <= mcv <= vtuple(e["mc_max"])
            and os.path.isfile(os.path.join(STORE, e["file"]))]
    if not fits:
        return None
    fits.sort(key=lambda e: (mc in e.get("tested", []), vtuple(e["version"])), reverse=True)
    return fits[0]


def main() -> None:
    inst_dir = os.environ.get("INST_DIR")
    mc_dir = os.environ.get("INST_MC_DIR")
    if not inst_dir or not mc_dir:
        return
    mods = os.path.join(mc_dir, "mods")
    if not os.path.isdir(mods):
        return
    ctrl = find_controlling(mods)
    if ctrl is None:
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
    if all(l in ("fabric", "quilt") for l in loaders):
        log(f"{ctrl}: {loaders[0]} has no key conflict contexts, nothing to add")
        return

    try:
        with open(os.path.join(STORE, "index.json"), encoding="utf-8") as f:
            index = json.load(f)
    except (OSError, ValueError):
        log("store/index.json missing or unreadable")
        return
    entry = pick(index, mc, loaders)
    if entry is None:
        log(f"{ctrl}: no addon build for mc {mc} / {loaders}. Build one: build-target.sh (see README)")
        return

    src = os.path.join(STORE, entry["file"])
    dst = os.path.join(mods, TARGET_NAME)
    if os.path.exists(dst) and sha(src) == sha(dst):
        return
    shutil.copyfile(src, dst)
    note = "" if mc in entry.get("tested", []) else " (UNTESTED on this exact version)"
    log(f"{ctrl}: installed {entry['file']}{note} -> {dst}")


if __name__ == "__main__":
    try:
        main()
    except Exception as e:  # never break a game launch
        log(f"error: {e!r}")
    sys.exit(0)
