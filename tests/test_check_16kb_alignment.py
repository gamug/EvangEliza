"""Regression tests for scripts/check_16kb_alignment.py, with in-memory ELF and APK fixtures."""

import contextlib
import hashlib
import io
import os
import shutil
import struct
import subprocess
import sys
import tempfile
import unittest
import zipfile
from unittest import mock

from fixtures import ROOT

sys.path.insert(0, os.path.join(ROOT, "scripts"))

import check_16kb_alignment as check  # noqa: E402

PT_LOAD, PT_NOTE = 1, 4
ALIGNED, SMALL = 16384, 4096


def elf(aligns, bits=64, order="<", types=None, phnum=None):
    """A minimal ELF image whose program headers carry the given PT_LOAD p_align values."""
    types = types or [PT_LOAD] * len(aligns)
    count = len(aligns) if phnum is None else phnum
    if bits == 64:
        ehsize, phentsize, phoff = 64, 56, 64
        header = struct.pack(order + "HHIQQQIHHHHHH", 3, 183, 1, 0, phoff, 0, 0, ehsize,
                             phentsize, count, 64, 0, 0)
        phdrs = [struct.pack(order + "IIQQQQQQ", t, 5, 0, 0, 0, 0, 0, a)
                 for t, a in zip(types, aligns)]
    else:
        ehsize, phentsize, phoff = 52, 32, 52
        header = struct.pack(order + "HHIIIIIHHHHHH", 3, 40, 1, 0, phoff, 0, 0, ehsize,
                             phentsize, count, 40, 0, 0)
        phdrs = [struct.pack(order + "IIIIIIII", t, 0, 0, 0, 0, 0, 5, a)
                 for t, a in zip(types, aligns)]
    ident = b"\x7fELF" + bytes([2 if bits == 64 else 1, 1 if order == "<" else 2, 1]) + bytes(9)
    return ident + header + b"".join(phdrs)


def make_apk(directory, entries, name="app-debug.apk"):
    path = os.path.join(directory, name)
    with zipfile.ZipFile(path, "w") as archive:
        for entry, data in entries.items():
            archive.writestr(entry, data)
    return path


class LoadAlignmentsTest(unittest.TestCase):
    def test_64_bit_little_endian_aligned(self):
        self.assertEqual(check.load_alignments(elf([ALIGNED, ALIGNED])), [ALIGNED, ALIGNED])

    def test_64_bit_with_a_4096_segment(self):
        self.assertEqual(check.load_alignments(elf([ALIGNED, SMALL])), [ALIGNED, SMALL])

    def test_32_bit_little_endian(self):
        self.assertEqual(check.load_alignments(elf([ALIGNED], bits=32)), [ALIGNED])
        self.assertEqual(check.load_alignments(elf([SMALL], bits=32)), [SMALL])

    def test_64_bit_big_endian(self):
        self.assertEqual(check.load_alignments(elf([ALIGNED], order=">")), [ALIGNED])

    def test_non_load_segments_are_ignored(self):
        data = elf([SMALL, ALIGNED], types=[PT_NOTE, PT_LOAD])
        self.assertEqual(check.load_alignments(data), [ALIGNED])

    def test_not_elf(self):
        with self.assertRaisesRegex(check.ElfError, "not an ELF"):
            check.load_alignments(b"PK\x03\x04 not an elf")

    def test_truncated_header(self):
        with self.assertRaisesRegex(check.ElfError, "truncated"):
            check.load_alignments(elf([ALIGNED])[:20])

    def test_truncated_program_headers(self):
        with self.assertRaisesRegex(check.ElfError, "truncated"):
            check.load_alignments(elf([ALIGNED, ALIGNED])[:-10])

    def test_zero_program_headers(self):
        with self.assertRaisesRegex(check.ElfError, "e_phnum"):
            check.load_alignments(elf([], phnum=0))

    def test_extended_program_header_count(self):
        with self.assertRaisesRegex(check.ElfError, "0xFFFF"):
            check.load_alignments(elf([ALIGNED], phnum=0xFFFF))

    def test_no_load_segment(self):
        with self.assertRaisesRegex(check.ElfError, "PT_LOAD"):
            check.load_alignments(elf([ALIGNED], types=[PT_NOTE]))


class LibraryResultTest(unittest.TestCase):
    def test_aligned_rules(self):
        self.assertTrue(check.LibraryResult("a", "x", "h", [ALIGNED, 65536]).aligned)
        self.assertFalse(check.LibraryResult("a", "x", "h", [ALIGNED, SMALL]).aligned)
        self.assertFalse(check.LibraryResult("a", "x", "h", []).aligned)
        self.assertFalse(check.LibraryResult("a", "x", "h", [ALIGNED], "boom").aligned)


class CheckApkLibrariesTest(unittest.TestCase):
    def setUp(self):
        self.dir = tempfile.mkdtemp(prefix="apk-test-")
        self.addCleanup(shutil.rmtree, self.dir, True)

    def test_every_abi_is_checked_and_other_entries_ignored(self):
        good, bad = elf([ALIGNED]), elf([SMALL])
        apk = make_apk(self.dir, {
            "lib/arm64-v8a/libgood.so": good,
            "lib/x86_64/libbad.so": bad,
            "classes.dex": b"dex",
            "assets/x.so": bad,
            "lib/arm64-v8a/nested/libdeep.so": bad,
        })
        results = check.check_apk_libraries(apk)
        self.assertEqual([r.name for r in results],
                         ["lib/arm64-v8a/libgood.so", "lib/x86_64/libbad.so"])
        self.assertEqual([r.abi for r in results], ["arm64-v8a", "x86_64"])
        self.assertEqual([r.aligned for r in results], [True, False])
        self.assertEqual(results[0].sha256, hashlib.sha256(good).hexdigest())

    def test_a_broken_library_is_reported_as_an_error(self):
        apk = make_apk(self.dir, {"lib/arm64-v8a/libjunk.so": b"junk"})
        (result,) = check.check_apk_libraries(apk)
        self.assertFalse(result.aligned)
        self.assertIn("not an ELF", result.error)


class FindSdkTest(unittest.TestCase):
    def setUp(self):
        self.dir = tempfile.mkdtemp(prefix="sdk-test-")
        self.addCleanup(shutil.rmtree, self.dir, True)

    def properties(self, text):
        with open(os.path.join(self.dir, "local.properties"), "w", encoding="utf-8") as f:
            f.write(text)

    def test_local_properties_wins(self):
        self.properties("sdk.dir=/opt/from-properties\n")
        self.assertEqual(check.find_sdk(self.dir, {"ANDROID_HOME": "/opt/env"}),
                         "/opt/from-properties")

    def test_escaped_windows_path(self):
        self.properties("sdk.dir=D\\:\\\\Android\\\\Sdk\n")
        self.assertEqual(check.find_sdk(self.dir, {}), "D:\\Android\\Sdk")

    def test_android_home(self):
        self.assertEqual(check.find_sdk(self.dir, {"ANDROID_HOME": "/opt/env"}), "/opt/env")

    def test_properties_without_sdk_dir_falls_back_to_android_home(self):
        self.properties("other=1\n")
        self.assertEqual(check.find_sdk(self.dir, {"ANDROID_HOME": "/opt/env"}), "/opt/env")

    def test_none(self):
        self.assertIsNone(check.find_sdk(self.dir, {}))


class ZipalignPathTest(unittest.TestCase):
    def test_posix(self):
        with mock.patch.object(check.os, "name", "posix"):
            self.assertEqual(check.zipalign_path("/sdk", "36.0.0"),
                             os.path.join("/sdk", "build-tools", "36.0.0", "zipalign"))

    def test_windows_adds_exe(self):
        with mock.patch.object(check.os, "name", "nt"):
            self.assertTrue(check.zipalign_path("/sdk", "36.0.0").endswith("zipalign.exe"))


class MainTest(unittest.TestCase):
    def setUp(self):
        self.dir = tempfile.mkdtemp(prefix="main-test-")
        self.addCleanup(shutil.rmtree, self.dir, True)
        self.sdk = os.path.join(self.dir, "sdk")
        self.zipalign = check.zipalign_path(self.sdk, check.BUILD_TOOLS_VERSION)
        os.makedirs(os.path.dirname(self.zipalign))
        open(self.zipalign, "w").close()
        self.apk = make_apk(self.dir, {"lib/arm64-v8a/libgood.so": elf([ALIGNED])})

    def run_main(self, *args, sdk="default", returncode=0, side_effect=None):
        sdk = self.sdk if sdk == "default" else sdk
        completed = subprocess.CompletedProcess([], returncode, stdout="zip out\n", stderr="")
        out = io.StringIO()
        with mock.patch.object(check, "find_sdk", return_value=sdk), \
                mock.patch.object(check.subprocess, "run", return_value=completed,
                                  side_effect=side_effect) as run, \
                contextlib.redirect_stdout(out):
            code = check.main(list(args))
        return code, out.getvalue(), run

    def test_pass(self):
        code, out, run = self.run_main(self.apk)
        self.assertEqual(code, 0)
        run.assert_called_once()
        self.assertEqual(run.call_args.args[0],
                         [self.zipalign, "-c", "-P", "16", "-v", "4", self.apk])
        self.assertEqual(run.call_args.kwargs,
                         {"capture_output": True, "text": True, "timeout": 300})
        self.assertIn("APK sha256 ", out)
        self.assertIn("ALIGNED  lib/arm64-v8a/libgood.so  abi=arm64-v8a  p_align=16384", out)
        self.assertIn("zipalign: PASS", out)
        self.assertIn("ELF: PASS (1 of 1 aligned)", out)

    def test_zipalign_failure_still_runs_the_elf_check(self):
        code, out, _ = self.run_main(self.apk, returncode=1)
        self.assertEqual(code, 1)
        self.assertIn("zipalign: FAIL", out)
        self.assertIn("ELF: PASS", out)

    def test_unaligned_library(self):
        apk = make_apk(self.dir, {"lib/x86_64/libbad.so": elf([SMALL])}, "bad.apk")
        code, out, _ = self.run_main(apk)
        self.assertEqual(code, 1)
        self.assertIn("UNALIGNED  lib/x86_64/libbad.so  abi=x86_64  p_align=4096", out)
        self.assertIn("zipalign: PASS", out)
        self.assertIn("ELF: FAIL (0 of 1 aligned)", out)

    def test_no_libraries(self):
        apk = make_apk(self.dir, {"classes.dex": b"dex"}, "empty.apk")
        code, out, _ = self.run_main(apk)
        self.assertEqual(code, 1)
        self.assertIn("ELF: FAIL (0 of 0 aligned)", out)

    def test_missing_apk(self):
        missing = os.path.join(self.dir, "nope.apk")
        code, out, run = self.run_main(missing)
        self.assertEqual(code, 2)
        self.assertIn(f"FAILED: APK not found at {missing}", out)
        self.assertIn("Fix: run ./gradlew assembleDebug", out)
        run.assert_not_called()

    def test_no_sdk(self):
        code, out, run = self.run_main(self.apk, sdk=None)
        self.assertEqual(code, 2)
        self.assertIn("MISSING", out)
        self.assertIn("ANDROID_HOME", out)
        self.assertIn("sdk.dir", out)
        run.assert_not_called()

    def test_no_zipalign(self):
        os.remove(self.zipalign)
        code, out, run = self.run_main(self.apk)
        self.assertEqual(code, 2)
        self.assertIn("Fix: install build-tools;36.0.0", out)
        run.assert_not_called()

    def test_timeout(self):
        error = subprocess.TimeoutExpired(self.zipalign, 300)
        code, out, _ = self.run_main(self.apk, side_effect=error)
        self.assertEqual(code, 2)
        self.assertIn("FAILED", out)

    def test_build_tools_option(self):
        code, out, _ = self.run_main(self.apk, "--build-tools", "35.0.0")
        self.assertEqual(code, 2)
        self.assertIn("build-tools;35.0.0", out)


if __name__ == "__main__":
    unittest.main()
