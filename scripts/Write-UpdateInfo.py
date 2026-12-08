"""Generate info.txt after uploading the corresponding signed release APK."""
import argparse
import hashlib
import json
from pathlib import Path

parser = argparse.ArgumentParser()
parser.add_argument("--apk", type=Path, required=True)
parser.add_argument("--code", type=int, required=True)
parser.add_argument("--version", required=True)
parser.add_argument("--tag", required=True)
parser.add_argument("--changelog", type=Path, required=True, help="UTF-8 text: one change per line")
args = parser.parse_args()
manifest = {
    "versionCode": args.code,
    "versionName": args.version,
    "apkUrl": f"https://github.com/ewnry/svc/releases/download/{args.tag}/{args.apk.name}",
    "sha256": hashlib.sha256(args.apk.read_bytes()).hexdigest(),
    "size": args.apk.stat().st_size,
    "changelog": [line.strip().removeprefix("- ") for line in args.changelog.read_text(encoding="utf-8-sig").splitlines() if line.strip()],
}
Path(__file__).resolve().parents[1].joinpath("info.txt").write_text(json.dumps(manifest, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
