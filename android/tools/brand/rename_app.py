"""Puts the Musicfy name into the texts that people see.

Musicfy is a modified version of Spotishit (AGPL-3.0). Comments, copyright headers, licence files,
class names, preference names and link schemes keep the original name on purpose: only string
literals, string resources and the language tables change. It can be run again after merging a
newer Spotishit release.

Run from android/:  python tools/brand/rename_app.py
"""
import re, subprocess, sys

OLD, NEW = "Spotishit", "Musicfy"
OLD_ID, NEW_ID = "com.music.spotishit", "app.musicfy.player"
# "Based on Spotishit" and its translation credit the original and stay.
WORD = re.compile(r"(?<!Based on )(?<!Basé sur )(?<![A-Za-z0-9_@$])Spotishit(?![A-Za-z0-9_-])")
TOKEN = re.compile(r'//[^\n]*|/\*.*?\*/|"""(?:.*?)"""|"(?:\\.|[^"\\\n])*"|\'(?:\\.|[^\'\\\n])\'', re.S)
# JavaScript in these files calls the bridge object by its name.
BRIDGE = re.compile(r"(window\.|typeof |^\"|[^\w ])Spotishit(\.|\"|\))")


def word(text):
    return WORD.sub(NEW, text)


def code(text, bridge):
    def one(m):
        t = m.group(0)
        if t.startswith(("//", "/*")) or (bridge and BRIDGE.search(t)):
            return t
        return word(t)
    return TOKEN.sub(one, text)


def main():
    files = subprocess.run(["git", "ls-files", "app", "wear", "spotify", "innertube", "http", "../modules"],
                           capture_output=True, text=True, check=True).stdout.split("\n")
    for path in filter(None, files):
        if not path.endswith((".kt", ".java", ".xml", ".json", ".kts")):
            continue
        with open(path, encoding="utf-8", newline="") as f:
            old = f.read()
        new = old.replace(OLD_ID, NEW_ID)
        if path.endswith((".kt", ".java")):
            new = code(new, "/lyrics/" in path)
        elif path.endswith(".xml") and "/res/" in path:
            new = re.sub(r"<!--.*?-->|>[^<]+<", lambda m: m.group(0) if m.group(0).startswith("<!--") else word(m.group(0)), new, flags=re.S)
        elif "/assets/lang/" in path:
            new = word(new)
        if new != old:
            with open(path, "w", encoding="utf-8", newline="") as f:
                f.write(new)


if __name__ == "__main__":
    main()
