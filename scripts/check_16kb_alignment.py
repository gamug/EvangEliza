#!/usr/bin/env python3
"""Check that a debug APK is ready for 16 KB page size devices.

Runs two independent checks and always runs both:
  1. zipalign -c -P 16 -v 4 <apk> (Android build-tools).
  2. An ELF check: every lib/<abi>/*.so in the APK, for all ABIs, must have a
     PT_LOAD p_align of at least 16384.

Exit codes: 0 both pass, 1 a check failed or no .so was found, 2 setup error.
"""

import argparse
import hashlib
import os
import re
import struct
import subprocess
import sys
import zipfile
from dataclasses import dataclass, field

BUILD_TOOLS_VERSION = "36.0.0"
REQUIRED_ALIGN = 16384
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
DEFAULT_APK = os.path.join(ROOT, "app", "build", "outputs", "apk", "debug", "app-debug.apk")
LIB_ENTRY = re.compile(r"^lib/([^/]+)/[^/]+\.so$")
ZIPALIGN_TIMEOUT = 300
PT_LOAD = 1
ELF_MAGIC = b"\x7fELF"
EI_CLASS, EI_DATA = 4, 5
ELFCLASS32, ELFCLASS64 = 1, 2
ELFDATA2LSB, ELFDATA2MSB = 1, 2
PN_XNUM = 0xFFFF
# (header format, e_phoff/e_phentsize/e_phnum offset format, program header format with p_align)
ELF_LAYOUT = {
    ELFCLASS32: {"phoff": (28, "I"), "phentsize": (42, "H"), "phnum": (44, "H"),
                 "phdr": "IIIIIIII", "align": 7},
    ELFCLASS64: {"phoff": (32, "Q"), "phentsize": (54, "H"), "phnum": (56, "H"),
                 "phdr": "IIQQQQQQ", "align": 7},
}
ELF_HEADER_SIZE = {ELFCLASS32: 52, ELFCLASS64: 64}


class ElfError(Exception):
    """The data is not an ELF file this check can read."""


def load_alignments(data):
    """Return the p_align of every PT_LOAD segment of an ELF image."""
    if len(data) < 6 or data[:4] != ELF_MAGIC:
        raise ElfError("not an ELF file")
    elf_class, elf_data = data[EI_CLASS], data[EI_DATA]
    if elf_class not in ELF_LAYOUT or elf_data not in (ELFDATA2LSB, ELFDATA2MSB):
        raise ElfError("unsupported ELF class or byte order")
    layout = ELF_LAYOUT[elf_class]
    order = "<" if elf_data == ELFDATA2LSB else ">"
    if len(data) < ELF_HEADER_SIZE[elf_class]:
        raise ElfError("truncated ELF header")

    def field_at(key):
        offset, code = layout[key]
        return struct.unpack_from(order + code, data, offset)[0]

    phoff, phentsize, phnum = field_at("phoff"), field_at("phentsize"), field_at("phnum")
    if phnum == 0:
        raise ElfError("no program headers (e_phnum is 0)")
    if phnum == PN_XNUM:
        raise ElfError("e_phnum is 0xFFFF (extended numbering) and is not supported")
    phdr = struct.Struct(order + layout["phdr"])
    if phentsize < phdr.size:
        raise ElfError("program header entry size is too small")
    if phoff + phnum * phentsize > len(data):
        raise ElfError("truncated program header table")
    alignments = []
    for index in range(phnum):
        fields = phdr.unpack_from(data, phoff + index * phentsize)
        if fields[0] == PT_LOAD:
            alignments.append(fields[layout["align"]])
    if not alignments:
        raise ElfError("no PT_LOAD segment")
    return alignments


@dataclass
class LibraryResult:
    name: str
    abi: str
    sha256: str
    alignments: list = field(default_factory=list)
    error: str = ""

    @property
    def aligned(self):
        return not self.error and len(self.alignments) >= 1 and min(self.alignments) >= REQUIRED_ALIGN


def check_apk_libraries(apk):
    """Check every lib/<abi>/*.so entry of the APK, for all ABIs."""
    results = []
    with zipfile.ZipFile(apk) as archive:
        for info in sorted(archive.infolist(), key=lambda item: item.filename):
            match = LIB_ENTRY.match(info.filename)
            if not match:
                continue
            data = archive.read(info.filename)
            result = LibraryResult(
                name=info.filename, abi=match.group(1), sha256=hashlib.sha256(data).hexdigest()
            )
            try:
                result.alignments = load_alignments(data)
            except ElfError as error:
                result.error = str(error)
            results.append(result)
    return results


def sha256_file(path):
    digest = hashlib.sha256()
    with open(path, "rb") as f:
        for chunk in iter(lambda: f.read(1 << 20), b""):
            digest.update(chunk)
    return digest.hexdigest()


def find_sdk(root, environ):
    """The SDK folder from local.properties sdk.dir first, then ANDROID_HOME, else None."""
    properties = os.path.join(root, "local.properties")
    if os.path.isfile(properties):
        with open(properties, "r", encoding="utf-8") as f:
            for line in f:
                key, separator, raw = line.strip().partition("=")
                if separator and key.strip() == "sdk.dir" and raw.strip():
                    return re.sub(r"\\(.)", r"\1", raw.strip())
    return environ.get("ANDROID_HOME") or None


def zipalign_path(sdk, version):
    name = "zipalign.exe" if os.name == "nt" else "zipalign"
    return os.path.join(sdk, "build-tools", version, name)


def run_zipalign(zipalign, apk):
    """Run zipalign in check mode; return True when it passes. Raises on timeout or OS error."""
    completed = subprocess.run(
        [zipalign, "-c", "-P", "16", "-v", "4", apk],
        capture_output=True, text=True, timeout=ZIPALIGN_TIMEOUT,
    )
    if completed.stdout:
        print(completed.stdout, end="" if completed.stdout.endswith("\n") else "\n")
    if completed.stderr:
        print(completed.stderr, end="" if completed.stderr.endswith("\n") else "\n")
    return completed.returncode == 0


def parse_args(argv):
    parser = argparse.ArgumentParser(description="Check a debug APK for 16 KB page size support.")
    parser.add_argument("apk", nargs="?", default=DEFAULT_APK, help="APK path (default: debug APK)")
    parser.add_argument("--build-tools", default=BUILD_TOOLS_VERSION, metavar="VERSION",
                        help="build-tools version that provides zipalign")
    return parser.parse_args(argv)


def describe(result):
    if result.error:
        status, align = "ERROR", result.error
    else:
        status = "ALIGNED" if result.aligned else "UNALIGNED"
        align = min(result.alignments)
    return f"{status}  {result.name}  abi={result.abi}  p_align={align}  sha256={result.sha256}"


def main(argv=None):
    args = parse_args(argv)
    apk, version = args.apk, args.build_tools
    if not os.path.isfile(apk):
        print(f"FAILED: APK not found at {apk}")
        print("Fix: run ./gradlew assembleDebug")
        return 2
    sdk = find_sdk(ROOT, os.environ)
    if not sdk:
        print("MISSING: the Android SDK location")
        print("Fix: set ANDROID_HOME to the SDK folder, or add sdk.dir to local.properties")
        return 2
    zipalign = zipalign_path(sdk, version)
    if not os.path.isfile(zipalign):
        print(f"MISSING: zipalign at {zipalign}")
        print(f"Fix: install build-tools;{version} with the Android SDK Manager")
        return 2

    print(f"APK sha256 {sha256_file(apk)}  {apk}")
    try:
        zipalign_ok = run_zipalign(zipalign, apk)
    except (subprocess.TimeoutExpired, OSError) as error:
        print(f"FAILED: zipalign did not run: {error}")
        return 2
    try:
        results = check_apk_libraries(apk)
    except (zipfile.BadZipFile, OSError) as error:
        print(f"FAILED: cannot read the APK: {error}")
        return 2
    for result in results:
        print(describe(result))
    aligned = sum(1 for result in results if result.aligned)
    elf_ok = bool(results) and aligned == len(results)
    if not results:
        print("FAILED: no lib/<abi>/*.so found in the APK")
    print(f"zipalign: {'PASS' if zipalign_ok else 'FAIL'}")
    print(f"ELF: {'PASS' if elf_ok else 'FAIL'} ({aligned} of {len(results)} aligned)")
    return 0 if zipalign_ok and elf_ok else 1


if __name__ == "__main__":
    sys.exit(main())
