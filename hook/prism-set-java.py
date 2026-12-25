#!/usr/bin/env python3
"""Point Prism Forge/NeoForge instances at the system OpenJDK (bundled zlib).

Prism's own Mojang JREs link the system libz; with zlib-ng the Forge installer's slim/extra jars get
different bytes and fail the hash check. Run with Prism CLOSED (it rewrites instance.cfg on exit).
Usage: prism-set-java.py [--apply]   (default: dry run)
"""
import json, os, re, subprocess, sys

ROOT = os.path.expanduser("~/.local/share/PrismLauncher/instances")
# Arch-style layout; adjust for your distro. Versions are read from the binaries.
JAVA_HOME = {v: f"/usr/lib/jvm/java-{v}-openjdk/bin/java" for v in (17, 21, 25)}


def java_version(path: str) -> str:
    out = subprocess.run([path, "-version"], capture_output=True, text=True).stderr
    m = re.search(r'version "([^"]+)"', out)
    if not m:
        raise SystemExit(f"cannot read the version of {path}")
    return m.group(1)


def wanted(mc: str):
    v = tuple(int(x) for x in re.findall(r"\d+", mc))
    if v >= (26,):
        return 25
    if v >= (1, 20, 5):
        return 21
    if v >= (1, 17):
        return 17
    return None  # 1.16 and older: no installer processors, legacy Java


def main(apply: bool) -> None:
    for name in sorted(os.listdir(ROOT)):
        pack, cfg = os.path.join(ROOT, name, "mmc-pack.json"), os.path.join(ROOT, name, "instance.cfg")
        if not (os.path.isfile(pack) and os.path.isfile(cfg)):
            continue
        comps = {c["uid"]: c.get("version", "") for c in json.load(open(pack))["components"]}
        if not ({"net.minecraftforge", "net.neoforged"} & comps.keys()):
            continue
        ver = wanted(comps.get("net.minecraft", "0"))
        if ver is None:
            print(f"skip   {name} (mc {comps.get('net.minecraft')})")
            continue
        path = JAVA_HOME[ver]
        if not os.path.exists(path):
            print(f"skip   {name}: {path} not installed")
            continue
        jv = java_version(path)
        lines = open(cfg, encoding="utf-8").read().splitlines()
        want = {"OverrideJavaLocation": "true", "JavaPath": path, "JavaVersion": jv}
        out, seen = [], set()
        for l in lines:
            k = l.split("=", 1)[0]
            if k == "JavaSignature":
                continue  # forces Prism to re-detect the Java
            if k in want:
                out.append(f"{k}={want[k]}")
                seen.add(k)
            else:
                out.append(l)
        for k, v in want.items():
            if k not in seen:
                idx = next((i for i, l in enumerate(out) if l.startswith("[General]")), -1)
                out.insert(idx + 1, f"{k}={v}")
        print(f"{'set  ' if apply else 'would'} {name}: java {ver} (mc {comps['net.minecraft']})")
        if apply:
            with open(cfg, "w", encoding="utf-8") as f:
                f.write("\n".join(out) + "\n")


if __name__ == "__main__":
    main("--apply" in sys.argv)
