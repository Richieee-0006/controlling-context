#!/usr/bin/env bash
# Usage: hook/install-to-store.sh [target-dir]   (default: repo root = Forge 1.20.1)
# Copies the built jar of a target into the store and registers it in store/index.json,
# which the Prism hook reads. The target dir must contain target.json and gradle.properties.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
TARGET="$(cd "${1:-$ROOT}" && pwd)"
exec python3 -I - "$ROOT" "$TARGET" <<'PY'
import json, os, re, shutil, sys
root, target = sys.argv[1:3]
store = os.path.expanduser(os.environ.get("CTRLCONTEXT_STORE", "~/.local/share/controlling-context"))
meta = json.load(open(os.path.join(target, "target.json")))
props = dict(l.strip().split("=", 1) for l in open(os.path.join(target, "gradle.properties")) if re.match(r"\w+=", l))
ver = props["mod_version"]
jar = os.path.join(target, "build", "libs", f"ctrlcontext-{ver}.jar")
name = f"ctrlcontext-{ver}+{meta['id']}.jar"
os.makedirs(store, exist_ok=True)
shutil.copyfile(jar, os.path.join(store, name))
idx_path = os.path.join(store, "index.json")
idx = json.load(open(idx_path)) if os.path.exists(idx_path) else []
idx = [e for e in idx if e["id"] != meta["id"]]
idx.append({"id": meta["id"], "file": name, "version": ver, "loader": meta["loader"],
            "mc_min": meta["mc_min"], "mc_max": meta["mc_max"], "tested": meta.get("tested", [])})
json.dump(sorted(idx, key=lambda e: e["id"]), open(idx_path, "w"), indent=2)
shutil.copyfile(os.path.join(root, "hook", "prism-install-ctrlcontext.py"), os.path.join(store, "prism-install-ctrlcontext.py"))
os.chmod(os.path.join(store, "prism-install-ctrlcontext.py"), 0o755)
print("stored", name, "->", meta["loader"], meta["mc_min"], "..", meta["mc_max"])
PY
