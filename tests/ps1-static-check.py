#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-3.0-only
"""Offline static checks for tools/setup-windows.ps1 (PowerShell 5.1 compatible, 6 languages).

There is no pwsh in the build sandbox, so this script tokenizes the PowerShell source (comments
and quoted strings removed), checks bracket balance and PowerShell-7-only syntax, parses the
6-language message table and verifies the required switches, URLs, API paths, the PASS / FAIL /
SKIP / UNKNOWN summary table, Google Play opening and the PadFont safety boundary.
Exit code 0 = every check passed.
"""
import io
import re
import sys

PATH = sys.argv[1] if len(sys.argv) > 1 else "tools/setup-windows.ps1"
LANGS = ["ko", "en", "zh", "ja", "ru", "th"]
checks = []


def ck(ok, label):
    checks.append((bool(ok), label))


def tokenize(text):
    """Returns (code, codeq, strings, error).

    code  = comments and quoted strings blanked out (for syntax / bracket checks)
    codeq = comments blanked out, quoted strings kept (for literal checks)
    """
    out = []
    codeq = []
    strings = []
    i, n = 0, len(text)
    while i < n:
        c = text[i]
        if text.startswith("<#", i):
            j = text.find("#>", i + 2)
            if j < 0:
                return None, None, None, "unterminated block comment"
            out.append("\n" * text.count("\n", i, j + 2))
            codeq.append("\n" * text.count("\n", i, j + 2))
            i = j + 2
            continue
        if c == "#":
            j = text.find("\n", i)
            if j < 0:
                j = n
            codeq.append("\n")
            i = j
            continue
        if c == "'":
            j = i + 1
            buf = []
            while j < n:
                if text[j] == "'":
                    if j + 1 < n and text[j + 1] == "'":
                        buf.append("'")
                        j += 2
                        continue
                    break
                buf.append(text[j])
                j += 1
            if j >= n:
                return None, None, None, "unterminated single-quoted string"
            strings.append("".join(buf))
            out.append(" ")
            codeq.append(text[i : j + 1])
            i = j + 1
            continue
        if c == '"':
            j = i + 1
            buf = []
            while j < n:
                if text[j] == "`" and j + 1 < n:
                    nxt = text[j + 1]
                    buf.append({"n": "\n", "t": "\t", "r": "\r"}.get(nxt, nxt))
                    j += 2
                    continue
                if text[j] == '"':
                    if j + 1 < n and text[j + 1] == '"':
                        buf.append('"')
                        j += 2
                        continue
                    break
                buf.append(text[j])
                j += 1
            if j >= n:
                return None, None, None, "unterminated double-quoted string"
            strings.append("".join(buf))
            out.append(" ")
            codeq.append(text[i : j + 1])
            i = j + 1
            continue
        out.append(c)
        codeq.append(c)
        i += 1
    return "".join(out), "".join(codeq), strings, None


def brackets_balanced(code):
    pairs = {"(": ")", "{": "}", "[": "]"}
    closing = {v: k for k, v in pairs.items()}
    stack = []
    for ch in code:
        if ch in pairs:
            stack.append(ch)
        elif ch in closing:
            if not stack or stack[-1] != closing[ch]:
                return False
            stack.pop()
    return not stack


def placeholders(s):
    return sorted(set(re.findall(r"\{(\d+)\}", s)))


raw = io.open(PATH, "rb").read()
# No UTF-8 BOM: every documented command is `irm <raw url> | iex`. Invoke-RestMethod keeps a
# leading BOM as U+FEFF at index 0 of the string, and Invoke-Expression then fails to parse the
# script ("Unexpected token" / "Unexpected attribute 'CmdletBinding'"). raw.githubusercontent.com
# serves text/plain; charset=utf-8, so non-ASCII text decodes correctly without a BOM.
ck(not raw.startswith(b"\xef\xbb\xbf"), "no UTF-8 BOM (a leading U+FEFF breaks irm <url> | iex)")
ck(raw.startswith(b"<#"), "starts directly with the comment-based help block")
try:
    text = raw.decode("utf-8")
    decoded = True
except UnicodeDecodeError:
    text = ""
    decoded = False
ck(decoded, "decodes as UTF-8")
ck("\n" in text, "has line breaks")
# PowerShell (5.1 and later) treats Unicode curly quotes as string delimiters: a “/” (U+201C/
# U+201D) inside a "..." string closes it and raises ParserError at that token (and ‘/’/‚/‛ inside
# '...' do the same). Keep every string delimiter ASCII so irm <raw url> | iex parses.
SMART_QUOTES = {0x2018, 0x2019, 0x201A, 0x201B, 0x201C, 0x201D, 0x201E, 0x201F, 0xFF02, 0xFF07}
smart_hits = [(n, ch) for n, line in enumerate(text.split("\n"), 1) for ch in line if ord(ch) in SMART_QUOTES]
ck(not smart_hits,
   "no Unicode curly quotes (U+2018-U+201F, U+FF02, U+FF07: PowerShell treats them as string delimiters)"
   + ("" if not smart_hits else " lines=" + str(sorted(set(n for n, _ in smart_hits))[:10])))

code, codeq, strings, err = tokenize(text)
ck(err is None, "quotes/comments tokenize cleanly" + ("" if err is None else " (" + str(err) + ")"))
if err is not None:
    code, codeq, strings = "", "", []
all_strings = "\n".join(strings)

ck(brackets_balanced(code), "brackets (), {}, [] are balanced")
ck("`" not in code, "backticks appear only inside quoted strings")
ck("PowerShell 5.1" in text, "header documents PowerShell 5.1+")
ck("#requires" not in code, "no #requires statement (iex \"& { $(irm <url>) } -Lang ko\" wraps the script in a scriptblock where #requires is invalid)")
ck(re.search(r"\[CmdletBinding\(\)\]\s*\n\s*param\(\$\n", code) is not None or re.search(r"\[CmdletBinding\(\)\]\s*\n\s*param\(", code) is not None, "param block after CmdletBinding")
ck(re.search(r"^\s*\[CmdletBinding\(\)\]\s*\n\s*param\(", code) is not None,
   "param() block comes first (after #requires + comment help)")
ck(re.search(r"& \{", code) is not None, "body runs inside & { } so session variables do not leak")

# ---- PowerShell 7 only syntax / behavior that must stay out of a 5.1 script ----
for bad, label in [
    (r"\?\?", "no null-coalescing operator ??"),
    (r"(?<!\|)\|\|(?!\|)", "no || chain operator (PowerShell 7 only)"),
    (r"&&", "no && chain operator (PowerShell 7 only)"),
    (r"-SkipCertificateCheck", "no -SkipCertificateCheck (PowerShell 7 only)"),
    (r"-AsHashtable", "no -AsHashtable (PowerShell 7 only)"),
    (r"-Parallel\b", "no -Parallel (PowerShell 7 only)"),
    (r"Set-ExecutionPolicy", "never changes the ExecutionPolicy"),
    (r"RunAsAdministrator", "does not require administrator rights"),
    (r"Invoke-Expression", "does not use Invoke-Expression internally"),
]:
    ck(re.search(bad, code) is None, label)

exits = re.findall(r"(?m)^\s*exit\b|\s;exit\b|\bexit\s+\d+", code)
ck(not exits, "no exit statement (iex must not close the user's window)")

# ---- Parameters ----
for sw in ["InstallPadCTS", "SkipKernelSU", "SkipShizuku", "SkipShark", "IncludeShark", "UsePlayStore", "DryRun"]:
    ck(re.search(r"\[switch\]\$" + sw + r"\b", code) is not None, "switch -" + sw)
ck(re.search(r"\[string\]\$Lang\s*=\s*'auto'", codeq) is not None, "string parameter -Lang (default auto)")

# ---- 6-language message table ----
m = re.search(r"\$TXT = @\{\n(.*?)\n    \}\n", text, re.S)
ck(m is not None, "$TXT message table exists")
tables = {}
if m:
    body = m.group(1)
    for lang in LANGS:
        mm = re.search(r"(?ms)^        " + lang + r" = @\{\n(.*?)^        \}", body)
        if not mm:
            ck(False, "table section for " + lang)
            tables[lang] = {}
            continue
        rows = dict(re.findall(r"(?m)^\s+'([a-z0-9_]+)' = \"(.*)\"\s*$", mm.group(1)))
        tables[lang] = rows
        ck(len(rows) > 0, "table section for %s (%d keys)" % (lang, len(rows)))
key_sets = [set(tables[l].keys()) for l in LANGS if tables[l]]
ck(len(key_sets) == 6 and all(k == key_sets[0] for k in key_sets), "all 6 languages define the same keys")
if key_sets:
    en_keys = set(tables["en"].keys())
    ck(len(en_keys) >= 60, "message table has a full set of keys (%d keys)" % len(en_keys))
    # every key used via T 'key' exists in every language table
    used = set(re.findall(r"\bT '([a-z0-9_]+)'", text))
    ck(len(used) >= 50, "many localized messages are emitted (%d T calls)" % len(used))
    missing = sorted(k for k in used if k not in en_keys)
    ck(not missing, "every T 'key' exists in the table" + ("" if not missing else " missing=" + str(missing)))
    # placeholders {0}/{1} match the English row
    bad_ph = []
    for lang in LANGS:
        for k, v in tables[lang].items():
            if placeholders(v) != placeholders(tables["en"].get(k, "")):
                bad_ph.append(lang + ":" + k)
    ck(not bad_ph, "placeholders match across the 6 languages" + ("" if not bad_ph else " bad=" + str(bad_ph[:5])))
    # non-empty in every language
    empty = [l + ":" + k for l in LANGS for k, v in tables[l].items() if not v.strip()]
    ck(not empty, "no empty message strings" + ("" if not empty else " empty=" + str(empty[:5])))
    # real translations: these keys differ between ko, en, zh, ja, ru, th
    for k in ["banner_title", "head_summary", "table_allok", "item_device", "detail_not_installed",
              "next_3", "tip_scope", "note_unauthorized", "err_no_release"]:
        vals = [tables[l].get(k, "") for l in LANGS]
        ck(len(set(vals)) == 6, "6 distinct translations for " + k)
    ck(tables["ko"].get("banner_title", "").startswith("PadFont"), "ko banner_title")
    ck(tables["en"].get("head_summary") == "Setup summary", "en head_summary")
    ck("safecenter_system_optimization" in tables["en"].get("tip_scope", ""), "tip_scope names safecenter_system_optimization")
    ck("Breeno" in tables["en"].get("tip_scope", ""), "tip_scope names Breeno")
    ck(tables["en"].get("item_shark", "") == "Shark-en v2.6.1", "item_shark names the pinned Shark-en v2.6.1")
    ck(all("Shark-en v2.6.1" in tables[l].get("banner_sub", "") for l in LANGS),
       "banner_sub names Shark-en v2.6.1 in all 6 languages")
    ck(all(tables[l].get("note_coloros_pass", "") for l in LANGS),
       "ColorOS security warning / slide verification notice exists in all 6 languages")
    ck(len(set(tables[l].get("note_coloros_pass", "") for l in LANGS)) == 6,
       "note_coloros_pass has 6 distinct translations")
    ck("PASS" in tables["en"].get("table_somefailed", "") or "FAIL" in tables["en"].get("table_somefailed", ""),
       "table_somefailed refers to PASS/FAIL tokens")

# ---- Language detection / selection ----
ck("Get-UICulture" in code and "TwoLetterISOLanguageName" in code, "auto-detects the PC UI language (Get-UICulture)")
for frag in ["PSUICulture", "PSCulture", "'^ko'", "'^en'", "'^zh'", "'^ja'", "'^ru'", "'^th'", "return 'en'"]:
    ck(frag in codeq, "language resolution piece: " + frag)
ck(re.search(r"function Resolve-Lang\(", code) is not None, "Resolve-Lang helper")
ck("banner_lang_auto" in codeq and "banner_lang_forced" in codeq, "announces the chosen language")
ck("requestedLang -ne 'auto'" in code or "$requestedLang" in code, "-Lang overrides auto detection")

# ---- Core behavior ----
ck("$ErrorActionPreference = 'Stop'" in text, "stops on errors")
ck("Tls12" in code, "enables TLS 1.2 for Windows PowerShell 5.1")
ck("$ProgressPreference = 'SilentlyContinue'" in text, "silences the slow download progress bar")
ck("api.github.com" in all_strings, "uses the GitHub REST API")
ck("/releases/tags/" in all_strings, "resolves releases by tag")
ck("releases/latest" in all_strings, "resolves latest stable releases")
ck("releases?per_page=10" in all_strings, "lists releases (prerelease-inclusive) for PadFont/PadCTS, newest first")
ck("Sort-Object -Property published_at -Descending" in codeq, "sorts the release list by published_at (GitHub's list order is not chronological)")
ck("Invoke-AdbCapture" in code and code.count("2>&1") == 1,
   "every adb call goes through Invoke-AdbCapture (single 2>&1 inside the helper)")
ck("$ErrorActionPreference = 'Continue'" in text,
   "relaxes ErrorActionPreference around native adb calls (PowerShell 5.1 stderr + 2>&1 would otherwise terminate)")
ck("ErrorRecord" in code, "flattens ErrorRecord stderr lines back to plain text")
ck("$rel.draft" in codeq, "skips draft releases")
ck("tiann/KernelSU" in codeq and "v3.3.1" in codeq, "KernelSU is pinned to v3.3.1")
ck("Repo = 'kpgc10kai/Shark-en'; Tag = 'v2.6.1'" in codeq,
   "Shark-en is pinned to the v2.6.1 tag (DCInside guide version, not the newer 2.6.10 APK)")
ck("Manual = 'https://github.com/kpgc10kai/Shark-en/releases/tag/v2.6.1'" in codeq,
   "Shark-en manual fallback link points at the v2.6.1 release page")
ck("github.com/kpgc10kai/Shark-en/releases/latest" not in codeq,
   "no drifting Shark-en /releases/latest link remains")
ck("Write-Note (T 'note_coloros_pass')" in codeq,
   "prints the ColorOS security warning / slide verification note before adb install")
for repo in ["RikkaApps/Shizuku", "kpgc10kai/Shark-en", "WaraGe/PadFont", "WaraGe/PadCTS"]:
    ck(repo in codeq, "repo " + repo)
for pkg in ["me.weishu.kernelsu", "moe.shizuku.privileged.api", "com.shark.kty", "dev.warage.padfont", "dev.warage.padcts"]:
    ck(pkg in codeq, "package name " + pkg)
ck("https://dl.google.com/android/repository/platform-tools-latest-windows.zip" in codeq,
   "Google official platform-tools zip URL")
ck(("Invoke-RestMethod" in code or "Invoke-WebRequest" in code) and "-Headers" in code and "-UseBasicParsing" in code,
   "API calls send headers + -UseBasicParsing")
ck("User-Agent" in codeq, "API requests send a User-Agent (GitHub requires it)")
ck("Invoke-WebRequest" in code and "-OutFile" in code, "downloads files with Invoke-WebRequest")
ck("Expand-Archive" in code and "-LiteralPath" in code and "-DestinationPath" in code,
   "extracts platform-tools with Expand-Archive")
ck("LOCALAPPDATA" in code and "PadTools" in codeq, "installs platform-tools under LOCALAPPDATA\\PadTools")
ck(("'-s', $serial, 'install', '-r'" in codeq) and ("@('-s', $serial, 'install', '-r', $file)" in codeq),
   "installs APKs with adb -s <serial> install -r")
ck("Wait-ForDevice" in code and "Start-Sleep" in code, "waits for the device in a polling loop")
ck("unauthorized" in codeq, "explains the unauthorized USB-debugging popup")
wait_fn = code[code.find("function Wait-ForDevice"):code.find("function Get-PackageList")]
wait_q = codeq[codeq.find("function Wait-ForDevice"):codeq.find("function Get-PackageList")]
ck("offline" in codeq and "note_offline" in wait_q, "warns once when the device is offline")
ck("$authorized.Count -gt 1" in wait_fn and "note_multiple" in wait_q,
   "notes multiple authorized devices and installs on the first (every adb call uses -s)")
ck("$authorized += $Matches[1]" in wait_fn, "collects every authorized device from adb devices")
ck("note_offline" in codeq and "note_multiple" in codeq, "offline/multiple-device messages exist")
ck(r"$_.name -match '\.apk$' -and $_.name -notmatch '(?i)unsigned'" in codeq or
   ("notmatch '(?i)unsigned'" in codeq and "match '\\.apk$'" in codeq),
   "Find-ApkAsset matches an exact .apk name and skips *unsigned* assets")
ck("INSTALL_FAILED_UPDATE_INCOMPATIBLE" in codeq, "handles INSTALL_FAILED_UPDATE_INCOMPATIBLE")
ck("adb uninstall" in codeq, "tells how to remove a signature-conflicting app")
ck("DryRun" in code and "dryrun_skip" in codeq, "-DryRun skips device checks")
dry_idx = code.find("if ($DryRun)")
adb_idx = code.find("$adb = Find-Adb")
ck(dry_idx >= 0 and adb_idx >= 0 and dry_idx < adb_idx, "-DryRun exits before any adb/download work")
ck("finally" in code and "Remove-Item" in code and "-Recurse" in code,
   "temporary folder is removed in a finally block")
ck("$TempDir" in code and "[Guid]::NewGuid()" in codeq, "uses a unique temporary folder")
ck("throw " in code, "throws on unrecoverable errors (instead of exiting the session)")

# ---- Summary table: PASS / FAIL / SKIP / UNKNOWN ----
for tok in ["'PASS'", "'FAIL'", "'SKIP'", "'UNKNOWN'"]:
    ck(tok in codeq, "summary status token " + tok)
ck("function Add-Row(" in code and "$rows = New-Object System.Collections.ArrayList" in code,
   "collects summary rows")
ck("head_summary" in codeq and "head_check" in codeq, "prints a final check + summary")
ck("item_adb" in codeq and "item_device" in codeq and "item_kernelsu" in codeq and "item_shizuku" in codeq
   and "item_shark" in codeq and "item_padfont" in codeq and "item_padcts" in codeq,
   "summary covers adb, device, KernelSU, Shizuku, Shark-en, PadFont and PadCTS")
ck("Get-PackageList" in code and (("pm list packages" in codeq) or ("'pm', 'list', 'packages'" in codeq)), "reads installed packages from the tablet")
ck((("dumpsys package" in codeq) or ("'dumpsys', 'package'" in codeq)) and "versionName=" in codeq, "reads versionName to verify KernelSU v3.3.1")
ck("detail_kernelsu_wrong" in codeq and r"3\.3\.1(?![0-9])" in codeq, "flags a KernelSU version other than v3.3.1 (not inside 3.3.10)")
ck('PASS ' in codeq and '$nPass' in codeq and '$nFail' in codeq and '$nSkip' in codeq and '$nUnk' in codeq, "prints PASS/FAIL/SKIP/UNKNOWN counts")
ck("table_allok" in codeq and "table_somefailed" in codeq, "prints an all-pass / needs-attention message")

# ---- Google Play opening ----
ck("market://details?id=" in codeq, "uses the Play Store market://details?id= URI")
ck("com.android.vending" in codeq, "targets the Google Play package com.android.vending")
ck(("-a android.intent.action.VIEW" in codeq) or ("'am', 'start', '-a', 'android.intent.action.VIEW'" in codeq), "opens via am start -a android.intent.action.VIEW")
ck(("-p com.android.vending" in codeq) or ("'-p', 'com.android.vending'" in codeq), "pins -p com.android.vending")
ck("Open-PlayStoreOnTablet" in code and "Test-PlayStorePresent" in code, "Play Store open + presence helpers")
open_fn = codeq[codeq.find("function Open-PlayStoreOnTablet"):codeq.find("function Add-Row")]
# adb single-quotes every adb-shell argument for the device shell (AOSP adb_utils.cpp escape_arg).
# Quoting the URI ourselves ("market://..." passed with literal " characters) only worked because
# Windows PowerShell 5.1 let the CRT strip them; PowerShell 7.3+ (Standard/Windows argument
# passing) keeps the quotes as part of the argument, so `am start -d` gets a broken URI and the
# Play page never opens.
ck("'-d', ('market://details?id=' + $Package)" in open_fn and "market://details?id=' + $Package + '" not in codeq,
   "passes the bare market:// URI to adb (no embedded quotes: PowerShell 7.3+ keeps them as literal characters)")
ck("note_playstore_fallback" in codeq and "note_playstore_noapp" in codeq, "falls back to Play Store when Shizuku install fails")
ck("UsePlayStore" in code and "note_playstore_choice" in codeq, "-UsePlayStore chooses Play Store instead of the APK")

# ---- PadFont safety boundary: never touch Breeno / assistant / safecenter / settings ----
for bad, label in [
    (r"settings\s+(put|delete)\b", "never runs Android settings put/delete"),
    (r"\bpm\s+(disable|enable|disable-user|hide|unhide)\b", "never disables/enables packages"),
    (r"\bpm\s+uninstall\b", "never uninstalls packages automatically"),
    (r"\bassistant\b", "code never changes the default assistant"),
    (r"safecenter_system_optimization", "code never edits safecenter_system_optimization"),
]:
    ck(re.search(bad, code) is None, label)
ck("safecenter_system_optimization" in codeq and "Breeno" in codeq,
   "the localized text states that PadFont never touches Breeno/assistant/safecenter")

# ---- Functions: every helper is defined ----
defined = set(re.findall(r"(?m)^\s*function\s+([A-Za-z][A-Za-z0-9-]*)", text))
for fn in [
    "Resolve-Lang", "Write-Head", "Write-Step", "Write-Ok", "Write-Note", "Write-Bad",
    "Invoke-AdbCapture", "Invoke-GitHubApi", "Find-ApkAsset", "Get-ReleaseForTarget", "Get-UserRootDir",
    "Find-Adb", "Install-PlatformTools", "Wait-ForDevice", "Get-PackageList",
    "Get-PackageVersionName", "Test-PlayStorePresent", "Open-PlayStoreOnTablet", "Add-Row", "T",
]:
    ck(fn in defined, "helper function defined: " + fn)
used_fn = set(
    re.findall(
        r"\b(Write-(?!Host\b)[A-Za-z]+|Invoke-AdbCapture|Invoke-GitHubApi|Find-ApkAsset|Get-ReleaseForTarget|Get-UserRootDir"
        r"|Find-Adb|Install-PlatformTools|Wait-ForDevice|Get-PackageList|Get-PackageVersionName"
        r"|Test-PlayStorePresent|Open-PlayStoreOnTablet|Add-Row|Resolve-Lang)\b",
        code,
    )
)
ck(used_fn.issubset(defined),
   "all helper functions called are defined" + ("" if used_fn.issubset(defined) else " missing=" + str(sorted(used_fn - defined))))

# ---- Release selection simulated on the real GitHub API responses ----
# There is no PowerShell runtime in this sandbox, so the selection code is verified twice:
#  1) structurally, from the tokenized source (the exact filters and sort properties), and
#  2) behaviorally, by a line-for-line Python port of Find-ApkAsset / Get-ReleaseForTarget run
#     against snapshots of the real api.github.com responses (tests/fixtures/github).
import json
import os

repo_root = os.path.dirname(os.path.dirname(os.path.abspath(PATH)))
fx_dir = os.path.join(repo_root, "tests", "fixtures", "github")


def load_fixture(name):
    with io.open(os.path.join(fx_dir, name), encoding="utf-8") as fh:
        return json.load(fh)


# 1) the PowerShell source contains the same rules the simulation below applies
find_fn = codeq[codeq.find("function Find-ApkAsset"):codeq.find("function Get-ReleaseForTarget")]
ck("-match '\\.apk$'" in find_fn and "-notmatch '(?i)unsigned'" in find_fn,
   "Find-ApkAsset takes exact .apk assets only and never an unsigned build")
get_fn = codeq[codeq.find("function Get-ReleaseForTarget"):codeq.find("function Get-UserRootDir")]
ck("$Target.Tag -ne ''" in get_fn and "/releases/tags/" in get_fn, "tag targets use /releases/tags/<tag>")
ck("$Target.IncludePrerelease" in get_fn and "releases?per_page=10" in get_fn
   and "Sort-Object -Property published_at -Descending" in get_fn
   and "$rel.draft" in get_fn and "Find-ApkAsset $rel" in get_fn,
   "prerelease-inclusive targets list 10 releases, sort by published_at desc, skip drafts, need an APK")
ck("releases/latest" in get_fn, "unpinned stable targets (Shizuku) use /releases/latest")

# 2) Python port of the two PowerShell helpers (same conditions, same order)
def ps_find_apk_asset(release):
    if not release:
        return None
    apks = [a for a in (release.get("assets") or [])
            if re.search(r"\.apk$", a.get("name") or "", re.I)
            and not re.search(r"unsigned", a.get("name") or "", re.I)]
    return apks[0] if apks else None


def ps_get_release_for_target(target, api):
    if target.get("tag"):
        return api["/repos/%s/releases/tags/%s" % (target["repo"], target["tag"])]
    if target.get("include_prerelease"):
        rels = sorted(api["/repos/%s/releases?per_page=10" % target["repo"]],
                      key=lambda r: r.get("published_at") or "", reverse=True)
        for rel in rels:
            if rel.get("draft"):
                continue
            if ps_find_apk_asset(rel) is not None:
                return rel
        return None
    return api["/repos/%s/releases/latest" % target["repo"]]


def ps_plan(api):
    targets = [
        {"slot": "KernelSU", "repo": "tiann/KernelSU", "tag": "v3.3.1", "include_prerelease": False},
        {"slot": "Shizuku", "repo": "RikkaApps/Shizuku", "tag": "", "include_prerelease": False},
        {"slot": "Shark-en", "repo": "kpgc10kai/Shark-en", "tag": "v2.6.1", "include_prerelease": False},
        {"slot": "PadFont", "repo": "WaraGe/PadFont", "tag": "", "include_prerelease": True},
        {"slot": "PadCTS", "repo": "WaraGe/PadCTS", "tag": "", "include_prerelease": True},
    ]
    out = {}
    for t in targets:
        rel = ps_get_release_for_target(t, api)
        apk = ps_find_apk_asset(rel) if rel else None
        out[t["slot"]] = (rel.get("tag_name") if rel else None, apk.get("name") if apk else None,
                          apk.get("browser_download_url") if apk else None)
    return out


api = {
    "/repos/tiann/KernelSU/releases/tags/v3.3.1": load_fixture("kernelsu-v3.3.1.json"),
    "/repos/RikkaApps/Shizuku/releases/latest": load_fixture("shizuku-latest.json"),
    "/repos/kpgc10kai/Shark-en/releases/tags/v2.6.1": load_fixture("shark-en-v2.6.1.json"),
    "/repos/kpgc10kai/Shark-en/releases?per_page=10": load_fixture("shark-en-list.json"),
    "/repos/WaraGe/PadFont/releases?per_page=10": load_fixture("padfont-list.json"),
    "/repos/WaraGe/PadCTS/releases?per_page=10": load_fixture("padcts-list.json"),
}
plan = ps_plan(api)
ck(plan["KernelSU"] == ("v3.3.1", "KernelSU_v3.3.1_32680-release.apk",
                        "https://github.com/tiann/KernelSU/releases/download/v3.3.1/KernelSU_v3.3.1_32680-release.apk"),
   "real API: KernelSU v3.3.1 tag -> KernelSU_v3.3.1_32680-release.apk (not ksud/ksuinit/lkm)")
ck(plan["Shizuku"] == ("v13.6.0", "shizuku-v13.6.0.r1086.2650830c-release.apk",
                       "https://github.com/RikkaApps/Shizuku/releases/download/v13.6.0/shizuku-v13.6.0.r1086.2650830c-release.apk"),
   "real API: Shizuku /releases/latest -> shizuku-v13.6.0.r1086.2650830c-release.apk")
ck(plan["Shark-en"] == ("v2.6.1", "Shark-en_2.6.1.apk",
                        "https://github.com/kpgc10kai/Shark-en/releases/download/v2.6.1/Shark-en_2.6.1.apk"),
   "real API: Shark-en /releases/tags/v2.6.1 -> Shark-en_2.6.1.apk (pinned, never the 2.6.10 APK)")
ck(api["/repos/kpgc10kai/Shark-en/releases/tags/v2.6.1"]["assets"][0]["size"] == 23371733,
   "real API: Shark-en v2.6.1 asset size is 23,371,733 bytes")
shark_fixture = api["/repos/kpgc10kai/Shark-en/releases?per_page=10"]
ck(any(r.get("prerelease") and r.get("tag_name") == "exp-20625-90" for r in shark_fixture),
   "real API: the Shark-en list does start with the experimental exp-20625-90 preview")
ck(any(r.get("tag_name") == "Shark-en_2.6.10" and not r.get("prerelease") for r in shark_fixture),
   "real API: Shark-en had moved on to 2.6.10 (why the tag pin to v2.6.1 is required)")
# The same list handled with the PadCTS rule (stable first, newest published_at, then prerelease):
def stable_first(releases):
    usable = [r for r in releases if r and not r.get("draft") and r.get("assets")]
    ordered = sorted([r for r in usable if not r.get("prerelease")],
                     key=lambda r: r.get("published_at") or "", reverse=True)
    ordered += sorted([r for r in usable if r.get("prerelease")],
                      key=lambda r: r.get("published_at") or "", reverse=True)
    for r in ordered:
        apk = ps_find_apk_asset(r)
        if apk:
            return r.get("tag_name"), apk.get("name")
    return None


ck(stable_first(shark_fixture) == ("Shark-en_2.6.10", "Shark-en_2.6.10.apk"),
   "real API: if Shark-en were unpinned the stable-first list rule would pick 2.6.10 (the tablet-stuck APK)")
newest_padfont = max([r for r in api["/repos/WaraGe/PadFont/releases?per_page=10"]
                      if not r.get("draft")], key=lambda r: r.get("published_at") or "")
ck(plan["PadFont"] == (newest_padfont["tag_name"], "PadFont-%s.apk" % newest_padfont["tag_name"].lstrip("v"),
                       newest_padfont["assets"][0]["browser_download_url"]) and plan["PadFont"][0] == "v0.2.5",
   "real API: PadFont list (all prereleases) -> newest published_at = v0.2.5 / PadFont-0.2.5.apk")
newest_padcts = max([r for r in api["/repos/WaraGe/PadCTS/releases?per_page=10"]
                     if not r.get("draft")], key=lambda r: r.get("published_at") or "")
ck(plan["PadCTS"] == (newest_padcts["tag_name"], "PadCTS-%s.apk" % newest_padcts["tag_name"].lstrip("v"),
                      newest_padcts["assets"][0]["browser_download_url"]) and plan["PadCTS"][0] == "v0.2.10",
   "real API: PadCTS list (all prereleases) -> newest published_at = v0.2.10 / PadCTS-0.2.10.apk")
# Shuffled order must not change the result (GitHub does not guarantee chronological order).
api_shuffled = dict(api)
api_shuffled["/repos/WaraGe/PadFont/releases?per_page=10"] = list(reversed(api["/repos/WaraGe/PadFont/releases?per_page=10"]))
ck(ps_plan(api_shuffled)["PadFont"][0] == "v0.2.5" and ps_plan(api_shuffled)["PadCTS"][0] == "v0.2.10",
   "reversed API list order still picks v0.2.5 / v0.2.10 (sorted by published_at)")
# Synthetic edge cases: draft skipped, unsigned skipped, .apk.sha256 never matched.
synth = [
    {"tag_name": "v9-draft", "draft": True, "prerelease": False, "published_at": "2099-01-01T00:00:00Z",
     "assets": [{"name": "PadFont-9.apk", "browser_download_url": "u-draft"}]},
    {"tag_name": "v8-unsigned", "draft": False, "prerelease": True, "published_at": "2098-01-01T00:00:00Z",
     "assets": [{"name": "PadFont-8-unsigned.apk", "browser_download_url": "u-unsigned"},
                {"name": "PadFont-8.apk.sha256", "browser_download_url": "u-sha"}]},
    {"tag_name": "v7", "draft": False, "prerelease": True, "published_at": "2026-01-01T00:00:00Z",
     "assets": [{"name": "PadFont-7.apk.sha256", "browser_download_url": "u-sha7"},
                {"name": "PadFont-7.apk", "browser_download_url": "u-7"}]},
]
api_synth = dict(api)
api_synth["/repos/WaraGe/PadFont/releases?per_page=10"] = synth
ck(ps_plan(api_synth)["PadFont"] == ("v7", "PadFont-7.apk", "u-7"),
   "synthetic: draft and unsigned-only releases are skipped; .apk.sha256 is not an APK")
ck(ps_find_apk_asset({"assets": [{"name": "app-UNSIGNED.apk", "browser_download_url": "x"}]}) is None,
   "synthetic: unsigned check is case-insensitive")

# ---- No external/unsafe targets ----
hosts = set(re.findall(r"https://([A-Za-z0-9.-]+)", text))
allowed = {"raw.githubusercontent.com", "github.com", "api.github.com", "dl.google.com", "play.google.com"}
ck(hosts.issubset(allowed), "only official https hosts referenced: " + str(sorted(hosts)))
ck(not re.search(r"http://", text), "no plain http:// URLs")

fails = [label for ok, label in checks if not ok]
for ok, label in checks:
    print(("  ok: " if ok else "  FAIL: ") + label)
if fails:
    print("FAIL: PowerShell static checks (%d failed)" % len(fails), file=sys.stderr)
    sys.exit(1)
print("PASS: PowerShell static checks (%d checks)" % len(checks))
