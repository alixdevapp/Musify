"""Renames Spotishit to Musify everywhere in this copy, except where the old name must stay.

Musify is a modified version of Spotishit (AGPL-3.0). What keeps the old name:
  - copyright headers, licence files and NOTICE.md, which the licence protects;
  - web addresses of the original project, such as its extension store;
  - what extensions rely on: the plugin API library and the keys, actions and link of extensions;
  - what other Spotishit programs rely on: the link with its extension on a computer, and the
    invitations of "Listen together".
Run it again after merging a newer Spotishit release.

Run from android/:  python tools/brand/rename_app.py
"""
import os, re, subprocess

KEEP = re.compile(r"""(?x)
    (?:/\*|<!--)(?:(?!\*/|-->).)*?open\ music\ player\ framework(?:(?!\*/|-->).)*?(?:\*/|-->)   # header
  | (?:^\#[^\n]*\n)*^\#[^\n]*open\ music\ player\ framework[^\n]*\n(?:^\#[^\n]*\n)*             # header
  | (?:^//[^\n]*\n)*^//[^\n]*open\ music\ player\ framework[^\n]*\n(?:^//[^\n]*\n)*             # header
  | ^[^\n]*Copyright\ \(C\)[^\n]*
  | https?://[^\s"'<>)]+
  | ^\ \ "Based\ on\ Spotishit[^\n]*
  | (?:Based\ on|modified\ version\ of|Basé\ sur)\ Spotishit
  | com\.music\.spotishit\.(?:action|plugin|permission)\.[\w.]+
  | spotishit\.(?:auth|host|plugin)\.\w+
  | spotishit-plugin-api | \w*SpotishitPluginService | \bISpotishitPlugin | \bSpotishitDangerousHost\b
  | \bspotishitTrackId | getSpotishitTrackId
  | spotishit://extension | vnd\.spotishit\.extension
  | "spotishit"\ android:host="extension"
  | "spotishit",\ ignoreCase\ =\ true\)\ &&\s+data\.host\.equals\("extension"
  | spotishit-link-                                                     # the link with a computer
  | spotishit:(?:downloaded|drive|cached|dj|smart-) | SMART_ADDRESS\ =\ "spotishit:" | startsWith\("spotishit:"\)
  | (?i:spotishit://pc-link) | spotishit://join | "spotishit"\ android:host="(?:pc-link|join)"
  | "spotishit",\ ignoreCase\ =\ true\)\ \|\|\ !uri\.host\.equals\("pc-link"
  | ^\ \ "Open\ Spotishit\ on\ your\ computer[^\n]* | Open\ Spotishit\ on\ your\ computer
  | /spotishit/join | scheme\ ==\ "spotishit"                            # invitations of Listen together
  | Spotishit-Extension(?:Host|Store) | "spotishit-"\ \+\ BuildConfig
""", re.S | re.M)
WORDS = [("com.music.spotishit", "app.musify.player"), ("Spotishit", "Musify"), ("spotishit", "musify"), ("SPOTISHIT", "MUSIFY")]
SKIP = ("LICENSE", "NOTICE.md", "README.md", "licenses/", "docs/legal/", "server/", "android/app/src/main/cpp/",
        "android/libs/", "android/tools/brand/", "android/tools/ffmpeg/")
TEXT = (".kt", ".kts", ".java", ".xml", ".json", ".js", ".html", ".css", ".txt", ".pro", ".properties", ".py", ".md",
        ".toml", ".yml", ".mjs", ".rs", ".proto", ".h", ".cc", ".cmd", "-release", "-NOTICE")


def new_name(text):
    for old, new in WORDS:
        text = text.replace(old, new)
    return text


def rename(text):
    out, at = [], 0
    for m in KEEP.finditer(text):
        out += [new_name(text[at:m.start()]), m.group(0)]
        at = m.end()
    return "".join(out + [new_name(text[at:])])


def main():
    os.chdir(subprocess.run(["git", "rev-parse", "--show-toplevel"], capture_output=True, text=True, check=True).stdout.strip())
    files = subprocess.run(["git", "ls-files"], capture_output=True, text=True, check=True).stdout.split("\n")
    for path in filter(None, files):
        if path.startswith(SKIP) or not os.path.isfile(path):
            continue
        if path.endswith(TEXT):
            with open(path, encoding="utf-8", newline="") as f:
                old = f.read()
            new = rename(old)
            if new != old:
                with open(path, "w", encoding="utf-8", newline="") as f:
                    f.write(new)
        folder, name = os.path.split(path)
        if new_name(name) != name:
            os.rename(path, os.path.join(folder, new_name(name)))


if __name__ == "__main__":
    main()
