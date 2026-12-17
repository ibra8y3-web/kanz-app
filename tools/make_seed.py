#!/usr/bin/env python3
"""Build the catalog seed that ships inside the APK.

The published catalog.json.gz is 8.98 MB, and 34.5 MB of its 36.7 MB of JSON is
the version history: 144,320 rows, each with a 32-byte SHA-256 that does not
compress. Shipping all of it costs the APK ~9 MB, which is too much on mobile
data. This keeps every app, every name, description, category, licence, icon
flag and the newest KEEP versions of each app, and drops the older rows. The
count and the list are complete; older versions arrive with the first catalog
update.

    python3 tools/make_seed.py catalog.json.gz android/app/assets/catalog.json.gz
"""
import gzip
import json
import sys

KEEP = 5


def main(src, dst):
    with gzip.open(src, "rb") as f:
        d = json.load(f)
    out = {"fmt": d.get("fmt", 1), "rev": d["rev"], "gen": d.get("gen", ""), "count": d.get("count", len(d["apps"])), "apps": []}
    kept = total = 0
    for a in d["apps"]:
        b = {k: v for k, v in a.items() if k != "v"}
        vs = a.get("v") or []
        total += len(vs)
        b["v"] = vs[:KEEP]
        kept += len(b["v"])
        out["apps"].append(b)
    raw = json.dumps(out, ensure_ascii=False, separators=(",", ":")).encode()
    gz = gzip.compress(raw, 9)
    with open(dst, "wb") as f:
        f.write(gz)
    print(f"apps {len(out['apps'])}, versions {kept}/{total}, raw {len(raw)/1e6:.2f} MB, gz {len(gz)/1e6:.2f} MB, rev {out['rev']}")


if __name__ == "__main__":
    main(sys.argv[1], sys.argv[2])
