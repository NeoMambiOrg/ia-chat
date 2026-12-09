#!/usr/bin/env python3
"""Copy the third-party notices that ship inside the LiteRT-LM binaries into
the app's Compose resources, so Ajustes -> Licencias de codigo abierto can show
them offline.

Usage (after bumping LiteRT-LM):
  python3 -I scripts/update_litert_lm_notices.py \
      --aar ~/.gradle/caches/.../litertlm-android-<v>.aar \
      --ios-framework <DerivedData>/SourcePackages/artifacts/litert-lm/CLiteRTLM/CLiteRTLM.xcframework/ios-arm64/CLiteRTLM.framework \
      --version <v>

Android notice: LICENSE + THIRD_PARTY_NOTICE.txt from the root of the AAR.
iOS notice: LICENSE + every page listed in third_party_licenses.bundle/
oss_licenses_index.txt, converted from HTML to plain text.
"""
import argparse
import html
import os
import re
import sys
import zipfile

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, "composeApp", "src")
OUT_NAME = os.path.join("composeResources", "files", "licenses", "litert_lm_notice.txt")
RULE = "=" * 72


def header(platform, version, source, how="Copied unmodified"):
    return (
        f"LiteRT-LM {version} ({platform}) - licence and third-party notices\n"
        f"{how} from {source} as distributed by the LiteRT-LM project\n"
        "(https://github.com/google-ai-edge/LiteRT-LM).\n\n"
    )


def android(aar, version):
    with zipfile.ZipFile(aar) as z:
        lic = z.read("LICENSE").decode("utf-8")
        notice = z.read("THIRD_PARTY_NOTICE.txt").decode("utf-8")
    return (header("Android", version, f"litertlm-android-{version}.aar")
            + f"{RULE}\nLiteRT-LM\n{RULE}\n{lic}\n\n{RULE}\nTHIRD_PARTY_NOTICE.txt\n{RULE}\n{notice}")


def html_to_text(raw):
    m = re.search(r"<pre>(.*)</pre>", raw, re.S)
    body = m.group(1) if m else re.sub(r"<[^>]+>", "", raw)
    return html.unescape(re.sub(r"<[^>]+>", "", body)).strip("\n")


def ios(fw, version):
    bundle = os.path.join(fw, "third_party_licenses.bundle")
    parts = [header("iOS", version, "CLiteRTLM.xcframework (LICENSE and third_party_licenses.bundle)",
                    how="Converted from HTML to plain text, wording unchanged,")]
    with open(os.path.join(fw, "LICENSE"), encoding="utf-8") as f:
        parts.append(f"{RULE}\nLiteRT-LM\n{RULE}\n{f.read()}\n")
    with open(os.path.join(bundle, "oss_licenses_index.txt"), encoding="utf-8") as f:
        index = [line.rstrip("\n").split("/", 1) for line in f if "/" in line]
    for file_name, title in index:
        with open(os.path.join(bundle, file_name), encoding="utf-8") as f:
            parts.append(f"{RULE}\n{title}\n{RULE}\n{html_to_text(f.read())}\n")
    return "\n".join(parts)


def write(source_set, text):
    path = os.path.join(RES, source_set, OUT_NAME)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        f.write(text)
    print(f"wrote {os.path.relpath(path, ROOT)} ({len(text.encode())} bytes)")


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--aar")
    ap.add_argument("--ios-framework")
    ap.add_argument("--version", required=True)
    a = ap.parse_args()
    if not a.aar and not a.ios_framework:
        sys.exit("give --aar and/or --ios-framework")
    if a.aar:
        write("androidMain", android(a.aar, a.version))
    if a.ios_framework:
        write("iosMain", ios(a.ios_framework, a.version))


if __name__ == "__main__":
    main()
