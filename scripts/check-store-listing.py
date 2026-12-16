"""Validate the local listing and the two sets of in-game captures."""
import json
import struct
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
KIT = ROOT / "docs/store-kit"
SHOTS = KIT / "screenshots"


def check_png(path, expected):
    with path.open("rb") as stream:
        header = stream.read(24)
    if header[:8] != bytes.fromhex("89504e470d0a1a0a") or header[12:16] != b"IHDR":
        raise ValueError(f"{path} is not a PNG")
    actual = struct.unpack(">II", header[16:24])
    if actual != expected:
        raise ValueError(f"{path} has size {actual}, expected {expected}")


def main():
    listing = json.loads((KIT / "listing-draft.json").read_text(encoding="utf-8"))
    for locale in listing["languages"]:
        folder = KIT / "metadata" / locale
        for name, limit in (("title", 30), ("short-description", 80), ("full-description", 4000)):
            path = folder / (name + ".txt")
            text = path.read_text(encoding="utf-8").strip()
            if not text or len(text) > limit or "\ufffd" in text:
                raise ValueError(f"Check {path} ({len(text)} characters, limit {limit})")
        language = locale.split("-")[0]
        for page in (ROOT / f"docs/site/privacy-{language}.html",
                     ROOT / f"src/app/src/main/assets/privacy/{language}.txt"):
            if not page.read_text(encoding="utf-8").strip():
                raise ValueError(f"Empty policy: {page}")
    check_png(SHOTS / "assets/icon-512.png", (512, 512))
    check_png(SHOTS / "assets/feature-1024x500.png", (1024, 500))
    scenes = ("menu", "arcade", "solar", "pilot", "galaxy", "orbit", "life", "moon")
    for locale in ("en", "ru"):
        for index, scene in enumerate(scenes, 1):
            check_png(SHOTS / locale / f"{index:02}-{scene}.png", (1080, 2340))
    print(f"Checked {len(listing['languages'])} listings, local policies, 2 assets and {2*len(scenes)} captures")


if __name__ == "__main__":
    main()
