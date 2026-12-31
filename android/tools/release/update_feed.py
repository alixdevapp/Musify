"""Writes update.json, which tells installed apps about a new version, beside the APKs of a release.

Every release on GitHub needs a higher number in app/src/main/assets/musify-release, the tag v<number>,
the APKs and this file. Installed apps read it from the release that GitHub marks as the latest.

Run from android/:  python tools/release/update_feed.py ../out-share/musify-phone-arm64.apk
"""
import hashlib, json, os, re, sys

REPOSITORY = "https://github.com/alixdevapp/Musify"


def main(apks):
    with open("app/src/main/assets/musify-release", encoding="utf-8") as f:
        version = f.read().strip()
    if not re.fullmatch(r"\d+(\.\d+){1,3}", version):
        sys.exit(f"musify-release holds no version number: '{version}'")
    downloads, sums = {}, {}
    for apk in apks:
        name = os.path.basename(apk)
        build = name.removeprefix("musify-").removesuffix(".apk")
        if build not in ("phone-arm64", "phone-armv7", "tv-arm64", "tv-armv7"):
            sys.exit(f"{name}: expected musify-<phone|tv>-<arm64|armv7>.apk")
        downloads[build] = f"{REPOSITORY}/releases/download/v{version}/{name}"
        with open(apk, "rb") as f:
            sums[build] = hashlib.sha256(f.read()).hexdigest()
    target = os.path.join(os.path.dirname(apks[0]), "update.json")
    with open(target, "w", encoding="utf-8") as f:
        json.dump({"version": version, "downloads": downloads, "sums": sums}, f, indent=2)
    print(target)


if __name__ == "__main__":
    main(sys.argv[1:] or sys.exit(__doc__))
