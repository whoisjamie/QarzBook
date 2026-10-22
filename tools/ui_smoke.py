#!/usr/bin/env python3
"""Small helper for the manual UI smoke test: dump the screen and tap a text."""
import re
import subprocess
import sys
import time

ADB = "/Users/jamshidbekboynazarov/MySpace/AndroidServices/platform-tools/adb"
ADB = "/Users/jamshidbekboynazarov/Library/Android/sdk/platform-tools/adb"


def adb(*args, timeout=120):
    return subprocess.run([ADB, *args], capture_output=True, text=True, timeout=timeout).stdout


def dump():
    # Remove the old file first, otherwise a failed dump silently returns stale content.
    adb("shell", "rm", "-f", "/sdcard/ui.xml")
    out = adb("shell", "uiautomator", "dump", "/sdcard/ui.xml")
    if "dumped to" not in out:
        time.sleep(1.0)
        out = adb("shell", "uiautomator", "dump", "/sdcard/ui.xml")
    return adb("shell", "cat", "/sdcard/ui.xml")


def nodes(xml):
    out = []
    for m in re.finditer(r'<node[^>]*>', xml):
        tag = m.group(0)
        text = re.search(r'text="([^"]*)"', tag)
        desc = re.search(r'content-desc="([^"]*)"', tag)
        bounds = re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', tag)
        clickable = 'clickable="true"' in tag
        label = (text.group(1) if text else "") or (desc.group(1) if desc else "")
        if not label.strip():
            continue
        x1, y1, x2, y2 = (int(v) for v in bounds.groups()) if bounds else (0, 0, 0, 0)
        out.append({"label": label, "bounds": (x1, y1, x2, y2), "clickable": clickable})
    return out


def find(label, exact=False):
    for node in nodes(dump()):
        if (node["label"] == label) if exact else (label.lower() in node["label"].lower()):
            return node
    return None


def tap(label, exact=False, wait=1.2):
    node = find(label, exact)
    if node is None:
        print(f"NOT FOUND: {label}")
        print([n["label"] for n in nodes(dump())])
        return False
    x1, y1, x2, y2 = node["bounds"]
    x, y = (x1 + x2) // 2, (y1 + y2) // 2
    adb("shell", "input", "tap", str(x), str(y))
    time.sleep(wait)
    print(f"TAP: {node['label']!r} at {x},{y}")
    return True


def texts():
    return [n["label"] for n in nodes(dump())]


if __name__ == "__main__":
    command = sys.argv[1]
    if command == "dump":
        print("\n".join(texts()))
    elif command == "tap":
        ok = tap(sys.argv[2], exact=(len(sys.argv) > 3 and sys.argv[3] == "exact"))
        if not ok:
            sys.exit(1)
    elif command == "wait":
        time.sleep(float(sys.argv[2]))
    elif command == "type":
        adb("shell", "input", "text", sys.argv[2])
    elif command == "back":
        adb("shell", "input", "keyevent", "4")
