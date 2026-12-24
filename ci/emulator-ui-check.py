#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-3.0-only
"""Checks an Android `uiautomator dump` window XML for PadFont's emulator smoke test.

Usage:
  emulator-ui-check.py require <window.xml> <text> [<text> ...]
      Exit 0 when every given text (or content-desc) appears somewhere in the UI hierarchy.
  emulator-ui-check.py center-desc <window.xml> <content-desc>
      Print "x y" (the center of the first node with that content-desc) for `adb shell input tap`.
  emulator-ui-check.py center-text <window.xml> <text>
      Print "x y" (the center of the first node whose text contains <text>) for `adb shell input tap`.
"""
import sys
import xml.etree.ElementTree as ET


def load(path):
    return ET.parse(path).getroot()


def nodes(root):
    return list(root.iter("node"))


def has_text(root, needle):
    for n in nodes(root):
        if needle in (n.get("text") or "") or needle in (n.get("content-desc") or ""):
            return True
    return False


def center_bounds(node):
    bounds = node.get("bounds") or ""
    # uiautomator bounds look like "[x1,y1][x2,y2]"
    parts = bounds.replace("][", ",").strip("[]").split(",")
    if len(parts) != 4:
        return None
    try:
        x1, y1, x2, y2 = (int(p) for p in parts)
    except ValueError:
        return None
    return (x1 + x2) // 2, (y1 + y2) // 2


def center_of(root, desc):
    for n in nodes(root):
        if (n.get("content-desc") or "") == desc:
            pos = center_bounds(n)
            if pos is not None:
                return pos
    return None


def center_of_text(root, text):
    for n in nodes(root):
        if text in (n.get("text") or ""):
            pos = center_bounds(n)
            if pos is not None:
                return pos
    return None


def main(argv):
    if len(argv) < 3:
        print(__doc__ or "usage: emulator-ui-check.py <command> <window.xml> ...", file=sys.stderr)
        return 2
    cmd = argv[1]
    root = load(argv[2])
    if cmd == "require":
        wanted = argv[3:]
        missing = [w for w in wanted if not has_text(root, w)]
        if missing:
            print("missing UI text: " + ", ".join(missing))
            return 1
        print("UI text present: " + ", ".join(wanted))
        return 0
    if cmd == "center-desc":
        if len(argv) < 4:
            print("center-desc needs a content-desc", file=sys.stderr)
            return 2
        pos = center_of(root, argv[3])
        if pos is None:
            print("no node with content-desc: " + argv[3], file=sys.stderr)
            return 1
        print("%d %d" % pos)
        return 0
    if cmd == "center-text":
        if len(argv) < 4:
            print("center-text needs a text", file=sys.stderr)
            return 2
        pos = center_of_text(root, argv[3])
        if pos is None:
            print("no node with text: " + argv[3], file=sys.stderr)
            return 1
        print("%d %d" % pos)
        return 0
    print("unknown command: " + cmd, file=sys.stderr)
    return 2


if __name__ == "__main__":
    sys.exit(main(sys.argv))
