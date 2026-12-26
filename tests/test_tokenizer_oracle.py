"""Regression tests for scripts/tokenizer_oracle.py. They run without the tokenizers package."""

import ast
import contextlib
import hashlib
import io
import json
import os
import re
import sys
import tempfile
import types
import unittest
from unittest import mock

from fixtures import ROOT

sys.path.insert(0, os.path.join(ROOT, "scripts"))

import tokenizer_oracle as oracle  # noqa: E402

SCRIPT = os.path.join(ROOT, "scripts", "tokenizer_oracle.py")
E5_INPUT = os.path.join(ROOT, "core", "src", "main", "kotlin", "io", "github", "gamug",
                        "evangeliza", "core", "tokenizer", "E5Input.kt")
FIXTURE = os.path.join(ROOT, "core", "src", "test", "resources", "tokenizer")
PREAMBLE = '"Reina Valera 1858 NT"\n\n\n"This Bible is in the Public Domain."\n\n'
HEADER = '"Verse ID","Book Name","Book Number",Chapter,Verse,Text\n'


def run_main(argv):
    out = io.StringIO()
    with contextlib.redirect_stdout(out):
        code = oracle.main(argv)
    return code, out.getvalue()


class FakeEncoding:
    def __init__(self, ids):
        self.ids = ids


class FakeTokenizer:
    """Encodes every character as its code point between the IDs 0 and 2."""

    def __init__(self, max_length=None):
        self.max_length = max_length

    def encode(self, text, add_special_tokens=True):
        ids = [0] + [ord(char) for char in text] + [2]
        if self.max_length is not None and len(ids) > self.max_length:
            ids = ids[:self.max_length - 1] + [2]
        return FakeEncoding(ids)


def fake_oracle(max_length=20):
    base = {"tokenizers_version": "0.23.3", "max_length": max_length}
    return oracle.Oracle(FakeTokenizer(max_length), FakeTokenizer(), max_length, base)


class StubPatches(contextlib.ExitStack):
    def __init__(self, max_length=20):
        super().__init__()
        self.fake = fake_oracle(max_length)

    def __enter__(self):
        super().__enter__()
        self.enter_context(mock.patch.object(oracle, "load_tokenizers_module"))
        self.enter_context(mock.patch.object(oracle, "load_tokenizer", return_value=self.fake))
        return self


class ImportIsolationTest(unittest.TestCase):
    def test_no_module_level_tokenizers_import(self):
        with open(SCRIPT, encoding="utf-8") as f:
            tree = ast.parse(f.read())
        for node in tree.body:
            names = []
            if isinstance(node, ast.Import):
                names = [alias.name for alias in node.names]
            elif isinstance(node, ast.ImportFrom):
                names = [node.module or ""]
            for name in names:
                self.assertNotEqual(name.split(".")[0], "tokenizers")

    def test_import_is_only_inside_a_function(self):
        with open(SCRIPT, encoding="utf-8") as f:
            self.assertEqual(f.read().count('import_module("tokenizers")'), 1)


class MissingPackageTest(unittest.TestCase):
    def test_missing_package_exits_2_with_the_fix(self):
        with mock.patch("importlib.import_module", side_effect=ModuleNotFoundError("tokenizers")):
            code, output = run_main(["fixture", "--check"])
        self.assertEqual(code, 2)
        self.assertIn("MISSING:", output)
        self.assertIn("tokenizers==0.23.3", output)

    def test_wrong_version_exits_2(self):
        fake = types.SimpleNamespace(__version__="0.22.0")
        with mock.patch("importlib.import_module", return_value=fake):
            code, output = run_main(["fixture", "--check"])
        self.assertEqual(code, 2)
        self.assertIn("FAILED: tokenizers 0.22.0 is installed; the oracle is pinned to 0.23.3",
                      output)

    def test_pinned_version_is_returned(self):
        fake = types.SimpleNamespace(__version__=oracle.PINNED_TOKENIZERS_VERSION)
        with mock.patch("importlib.import_module", return_value=fake):
            self.assertIs(oracle.load_tokenizers_module(), fake)


class ReadLinesTest(unittest.TestCase):
    def test_valid_lines(self):
        self.assertEqual(oracle.read_lines("uno\ndós\n".encode("utf-8")), ["uno", "dós"])

    def test_no_final_newline(self):
        self.assertEqual(oracle.read_lines(b"uno\ndos"), ["uno", "dos"])

    def test_empty_input_has_no_lines(self):
        self.assertEqual(oracle.read_lines(b""), [])

    def test_crlf_is_rejected(self):
        with self.assertRaises(oracle.OracleError):
            oracle.read_lines(b"uno\r\ndos\n")

    def test_bom_is_rejected(self):
        with self.assertRaises(oracle.OracleError):
            oracle.read_lines(b"\xef\xbb\xbfuno\n")

    def test_empty_line_names_its_number(self):
        with self.assertRaises(oracle.OracleError) as raised:
            oracle.read_lines(b"uno\n\ntres\n")
        self.assertIn("line 2", str(raised.exception))

    def test_invalid_utf8_is_rejected(self):
        with self.assertRaises(oracle.OracleError):
            oracle.read_lines(b"uno\xff\n")


class PrefixTest(unittest.TestCase):
    def test_constants_match_the_kotlin_source(self):
        with open(E5_INPUT, encoding="utf-8") as f:
            source = f.read()
        query = re.search(r'const val QUERY_PREFIX = "([^"]*)"', source)
        passage = re.search(r'const val PASSAGE_PREFIX = "([^"]*)"', source)
        self.assertEqual(oracle.QUERY_PREFIX, query.group(1))
        self.assertEqual(oracle.PASSAGE_PREFIX, passage.group(1))

    def test_apply_prefix(self):
        self.assertEqual(oracle.apply_prefix("hola", "query: "), "query: hola")
        self.assertEqual(oracle.prefix_for("none"), "")
        self.assertEqual(oracle.prefix_for("query"), "query: ")
        self.assertEqual(oracle.prefix_for("passage"), "passage: ")


class FormatTest(unittest.TestCase):
    def test_compact_ids(self):
        self.assertEqual(oracle.format_ids([0, 1234, 5, 2]), "[0,1234,5,2]")

    def test_rejects_bool_negative_and_non_int(self):
        for bad in (True, -1, 1.5, "3"):
            with self.assertRaises(ValueError):
                oracle.format_ids([0, bad])

    def test_corpus_line_shapes(self):
        self.assertEqual(oracle.format_corpus_line("verse_id", 7, [0, 2]),
                         '{"verse_id":7,"ids":[0,2]}')
        self.assertEqual(oracle.format_corpus_line("line", 1, [0, 9, 2]),
                         '{"line":1,"ids":[0,9,2]}')

    def test_corpus_line_rejects_a_bad_number(self):
        with self.assertRaises(ValueError):
            oracle.format_corpus_line("line", -1, [0])

    def test_to_bytes_uses_lf(self):
        self.assertEqual(oracle.to_bytes(["a", "b"]), b"a\nb\n")
        self.assertEqual(oracle.to_bytes([]), b"")


class MaxLengthTest(unittest.TestCase):
    def test_valid(self):
        self.assertEqual(oracle.read_max_length({"model_max_length": 512},
                                                {"max_position_embeddings": 512}), 512)

    def test_missing(self):
        with self.assertRaises(oracle.OracleError):
            oracle.read_max_length({}, {"max_position_embeddings": 512})

    def test_not_an_int(self):
        for bad in ("512", 512.0, True, 0, -3):
            with self.assertRaises(oracle.OracleError):
                oracle.read_max_length({"model_max_length": bad}, {"max_position_embeddings": 512})

    def test_sentinel_above_the_model_limit(self):
        with self.assertRaises(oracle.OracleError) as raised:
            oracle.read_max_length({"model_max_length": int(1e30)},
                                   {"max_position_embeddings": 512})
        self.assertIn("Design", str(raised.exception))

    def test_bad_model_limit(self):
        with self.assertRaises(oracle.OracleError):
            oracle.read_max_length({"model_max_length": 512}, {})


class VerifyFilesTest(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.addCleanup(self.tmp.cleanup)
        self.data = b"hello"
        self.digest = hashlib.sha256(self.data).hexdigest()
        self.required = {"a.json": (len(self.data), self.digest)}

    def write(self, data):
        with open(os.path.join(self.tmp.name, "a.json"), "wb") as f:
            f.write(data)

    def test_ok(self):
        self.write(self.data)
        with mock.patch.dict(oracle.REQUIRED_FILES, self.required, clear=True):
            self.assertEqual(oracle.verify_files(self.tmp.name, oracle.REQUIRED_FILES), [])

    def test_missing_file(self):
        problems = oracle.verify_files(self.tmp.name, self.required)
        self.assertEqual(len(problems), 1)
        self.assertIn("missing", problems[0])

    def test_wrong_size(self):
        self.write(b"hello!")
        self.assertIn("size", oracle.verify_files(self.tmp.name, self.required)[0])

    def test_wrong_hash(self):
        self.write(b"HELLO")
        self.assertIn("sha256", oracle.verify_files(self.tmp.name, self.required)[0])

    def test_real_required_files_cover_the_four_tokenizer_files(self):
        self.assertEqual(sorted(oracle.REQUIRED_FILES),
                         ["config.json", "special_tokens_map.json", "tokenizer.json",
                          "tokenizer_config.json"])

    def test_real_required_files_are_pinned_to_adr_020(self):
        self.assertEqual(oracle.REQUIRED_FILES, {
            "tokenizer.json": (
                17082660, "62c24cdc13d4c9952d63718d6c9fa4c287974249e16b7ade6d5a85e7bbb75626"),
            "tokenizer_config.json": (
                418, "efb5c0d09722e5fe59a462cd2a9976ee216d55b037597d997cd3fe833216da15"),
            "config.json": (
                686, "4c27930e59106027abab56f7531c1fa6b14bbf31e8229ec36d68affa4e869bcd"),
            "special_tokens_map.json": (
                280, "06e405a36dfe4b9604f484f6a1e619af1a7f7d09e34a8555eb0b77b66318067f"),
        })

    def test_default_model_dir_is_the_base_folder(self):
        self.assertEqual(os.path.basename(oracle.DEFAULT_MODEL_DIR), "multilingual-e5-base")


class ParseBibleCsvTest(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.addCleanup(self.tmp.cleanup)

    def parse(self, text, bom=False):
        path = os.path.join(self.tmp.name, "v.csv")
        with open(path, "wb") as f:
            f.write((b"\xef\xbb\xbf" if bom else b"") + text.encode("utf-8"))
        return oracle.parse_bible_csv(path)

    def test_real_shape(self):
        rows = PREAMBLE + HEADER + '1,Mateo,40,1,1,"Uno, dos ""tres""."\n2,Mateo,40,1,2,"Dós"\n'
        self.assertEqual(self.parse(rows), [(1, 'Uno, dos "tres".'), (2, "Dós")])

    def test_bom(self):
        self.assertEqual(self.parse(HEADER + '1,Mateo,40,1,1,"Uno"\n', bom=True), [(1, "Uno")])

    def test_missing_header(self):
        with self.assertRaises(oracle.OracleError) as raised:
            self.parse(PREAMBLE)
        self.assertIn("header", str(raised.exception))

    def test_data_before_the_header(self):
        with self.assertRaises(oracle.OracleError) as raised:
            self.parse('1,Mateo,40,1,1,"Uno"\n' + HEADER)
        self.assertIn(":1", str(raised.exception))

    def test_wrong_column_count_names_the_line(self):
        with self.assertRaises(oracle.OracleError) as raised:
            self.parse(HEADER + '1,Mateo,40,1,"Uno"\n')
        self.assertIn("v.csv:2", str(raised.exception))

    def test_duplicate_id(self):
        with self.assertRaises(oracle.OracleError) as raised:
            self.parse(HEADER + '1,Mateo,40,1,1,"Uno"\n1,Mateo,40,1,2,"Dos"\n')
        self.assertIn("duplicate", str(raised.exception))

    def test_non_digit_id(self):
        with self.assertRaises(oracle.OracleError):
            self.parse(HEADER + 'x1,Mateo,40,1,1,"Uno"\n')

    def test_empty_text(self):
        with self.assertRaises(oracle.OracleError):
            self.parse(HEADER + '1,Mateo,40,1,1,""\n')

    def test_invalid_utf8(self):
        path = os.path.join(self.tmp.name, "bad.csv")
        with open(path, "wb") as f:
            f.write(b"\xff\xfe")
        with self.assertRaises(oracle.OracleError):
            oracle.parse_bible_csv(path)


class ConfigureTest(unittest.TestCase):
    def test_explicit_settings(self):
        tokenizer = mock.Mock()
        oracle.configure(tokenizer, 512)
        tokenizer.no_padding.assert_called_once_with()
        tokenizer.enable_truncation.assert_called_once_with(
            max_length=512, stride=0, strategy="longest_first", direction="right")


class HelpersTest(unittest.TestCase):
    def test_find_truncated(self):
        self.assertEqual(oracle.find_truncated([3, 20, 12, 13], 12), [(2, 20), (4, 13)])

    def test_shared_special_ids(self):
        self.assertEqual(oracle.shared_special_ids([[0, 5, 2], [0, 2]]), (0, 2))

    def test_shared_special_ids_rejects_a_varying_template(self):
        with self.assertRaises(oracle.OracleError) as raised:
            oracle.shared_special_ids([[0, 5, 2], [0, 5, 3]])
        self.assertIn("post-processor", str(raised.exception))

    def test_shared_special_ids_rejects_no_lines(self):
        with self.assertRaises(oracle.OracleError):
            oracle.shared_special_ids([])

    def test_read_special_tokens(self):
        tokens = oracle.read_special_tokens({"a": "<s>", "b": {"content": "<mask>"}, "c": 3})
        self.assertEqual(tokens, {"a": "<s>", "b": "<mask>"})

    def test_build_manifest_is_deterministic(self):
        manifest = oracle.build_manifest({"x": 1}, 0, 2, "abc", 3, [(3, 20)])
        self.assertEqual(manifest["truncated_lines"], [3])
        self.assertEqual(manifest["untruncated_lengths"], {"3": 20})
        data = oracle.manifest_bytes(manifest)
        self.assertTrue(data.endswith(b"}\n"))
        self.assertEqual(data, oracle.manifest_bytes(dict(reversed(list(manifest.items())))))

    def test_encode_all(self):
        self.assertEqual(oracle.encode_all(FakeTokenizer(), ["a"]), [[0, 97, 2]])


class MainEncodeTest(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.addCleanup(self.tmp.cleanup)
        self.src = os.path.join(self.tmp.name, "in.txt")
        with open(self.src, "wb") as f:
            f.write("ab\nñ\n".encode("utf-8"))

    def encode(self, name, *extra):
        out = os.path.join(self.tmp.name, name)
        with StubPatches():
            code, _ = run_main(["encode", "--input", self.src, "--output", out, *extra])
        self.assertEqual(code, 0)
        with open(out, "rb") as f:
            return f.read()

    def test_lines_and_lf(self):
        self.assertEqual(self.encode("o.jsonl"), b"[0,97,98,2]\n[0,241,2]\n")

    def test_prefix(self):
        self.assertEqual(self.encode("p.jsonl", "--prefix", "query").split(b"\n")[0],
                         ("[0," + ",".join(str(ord(c)) for c in "query: ab") + ",2]").encode())

    def test_two_runs_are_identical(self):
        self.assertEqual(self.encode("a.jsonl"), self.encode("b.jsonl"))

    def test_bad_input_exits_2(self):
        with open(self.src, "wb") as f:
            f.write(b"ab\r\n")
        with StubPatches():
            code, output = run_main(["encode", "--input", self.src,
                                     "--output", os.path.join(self.tmp.name, "o")])
        self.assertEqual(code, 2)
        self.assertIn("FAILED:", output)

    def test_missing_input_exits_2(self):
        with StubPatches():
            code, _ = run_main(["encode", "--input", os.path.join(self.tmp.name, "none"),
                                "--output", os.path.join(self.tmp.name, "o")])
        self.assertEqual(code, 2)

    def test_stdin_and_stdout(self):
        stdin = types.SimpleNamespace(buffer=io.BytesIO(b"ab\n"))
        stdout = types.SimpleNamespace(buffer=io.BytesIO())
        with StubPatches(), mock.patch.object(sys, "stdin", stdin), \
                mock.patch.object(sys, "stdout", stdout):
            code = oracle.main(["encode"])
        self.assertEqual(code, 0)
        self.assertEqual(stdout.buffer.getvalue(), b"[0,97,98,2]\n")

    def test_setup_error_exits_2(self):
        with mock.patch.object(oracle, "load_tokenizers_module",
                               side_effect=oracle.OracleError("MISSING: x")):
            code, output = run_main(["encode", "--input", self.src])
        self.assertEqual(code, 2)
        self.assertIn("MISSING: x", output)


class LoadTokenizerTest(unittest.TestCase):
    def test_model_file_mismatch_exits_2(self):
        with tempfile.TemporaryDirectory() as empty:
            module = types.SimpleNamespace(__version__="0.23.3")
            with mock.patch.object(oracle, "load_tokenizers_module", return_value=module):
                code, output = run_main(["--model-dir", empty, "encode", "--input", "x"])
        self.assertEqual(code, 2)
        self.assertIn("FAILED:", output)
        self.assertIn("Fix: download again per docs/ENVIRONMENT.md", output)

    def test_load_tokenizer_names_adr_020_on_a_mismatch(self):
        with tempfile.TemporaryDirectory() as folder:
            with open(os.path.join(folder, "a.json"), "wb") as f:
                f.write(b"hello")
            wrong = {"a.json": (5, hashlib.sha256(b"other").hexdigest())}
            module = types.SimpleNamespace(__version__="0.23.3")
            with mock.patch.dict(oracle.REQUIRED_FILES, wrong, clear=True):
                with self.assertRaises(oracle.OracleError) as raised:
                    oracle.load_tokenizer(module, folder)
        self.assertIn("do not match adr-020", str(raised.exception))

    def test_builds_both_tokenizers_from_the_files(self):
        with tempfile.TemporaryDirectory() as folder:
            files = {
                "tokenizer.json": b"{}",
                "tokenizer_config.json": b'{"model_max_length": 8}',
                "config.json": b'{"max_position_embeddings": 8}',
                "special_tokens_map.json": b'{"bos_token": "<s>"}',
            }
            required = {}
            for name, data in files.items():
                with open(os.path.join(folder, name), "wb") as f:
                    f.write(data)
                required[name] = (len(data), hashlib.sha256(data).hexdigest())
            made = []

            def from_file(path):
                tokenizer = mock.Mock(truncation=None, padding=None)
                tokenizer.token_to_id.return_value = 0
                made.append(tokenizer)
                return tokenizer

            module = types.SimpleNamespace(__version__="0.23.3",
                                           Tokenizer=types.SimpleNamespace(from_file=from_file))
            with mock.patch.dict(oracle.REQUIRED_FILES, required, clear=True):
                result = oracle.load_tokenizer(module, folder)
        self.assertEqual(result.max_length, 8)
        self.assertEqual(len(made), 2)
        made[1].no_truncation.assert_called_once_with()
        made[0].enable_truncation.assert_called_once()
        self.assertEqual(result.manifest_base["special_tokens"],
                         {"bos_token": {"token": "<s>", "id": 0}})


class FixtureModeTest(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.addCleanup(self.tmp.cleanup)
        patch = mock.patch.object(oracle, "FIXTURE_DIR", self.tmp.name)
        patch.start()
        self.addCleanup(patch.stop)
        self.write("input.txt", "passage: corto\n" + "passage: " + "x" * 30 + "\n")

    def write(self, name, text):
        with open(os.path.join(self.tmp.name, name), "wb") as f:
            f.write(text.encode("utf-8"))

    def read(self, name):
        with open(os.path.join(self.tmp.name, name), "rb") as f:
            return f.read()

    def fixture(self, *extra):
        with StubPatches():
            return run_main(["fixture", *extra])[0]

    def test_generate_writes_both_files_with_lf(self):
        self.assertEqual(self.fixture(), 0)
        expected = self.read("expected.jsonl")
        self.assertEqual(expected.count(b"\n"), 2)
        self.assertNotIn(b"\r", expected)
        manifest = json.loads(self.read("manifest.json"))
        self.assertEqual(manifest["truncated_lines"], [2])
        self.assertEqual(manifest["bos_id"], 0)
        self.assertEqual(manifest["eos_id"], 2)
        self.assertEqual(manifest["input_sha256"],
                         hashlib.sha256(self.read("input.txt")).hexdigest())
        self.assertTrue(self.read("manifest.json").endswith(b"\n"))

    def test_two_runs_are_identical(self):
        self.fixture()
        first = (self.read("expected.jsonl"), self.read("manifest.json"))
        self.fixture()
        self.assertEqual(first, (self.read("expected.jsonl"), self.read("manifest.json")))

    def test_check_passes_when_equal(self):
        self.fixture()
        self.assertEqual(self.fixture("--check"), 0)

    def test_check_fails_on_a_changed_byte(self):
        self.fixture()
        self.write("expected.jsonl", self.read("expected.jsonl").decode().replace("[0", "[1", 1))
        self.assertEqual(self.fixture("--check"), 1)

    def test_check_fails_when_a_file_is_missing(self):
        self.assertEqual(self.fixture("--check"), 1)

    def test_check_writes_nothing(self):
        self.fixture("--check")
        self.assertFalse(os.path.exists(os.path.join(self.tmp.name, "expected.jsonl")))

    def test_no_truncated_line_exits_1(self):
        self.write("input.txt", "passage: corto\n")
        self.assertEqual(self.fixture(), 1)
        self.assertFalse(os.path.exists(os.path.join(self.tmp.name, "expected.jsonl")))

    def test_varying_template_exits_2(self):
        class Odd(FakeTokenizer):
            def encode(self, text, add_special_tokens=True):
                ids = super().encode(text).ids
                return FakeEncoding(ids[:-1] + [3] if "x" in text else ids)

        with StubPatches() as stubs:
            stubs.fake.tokenizer = Odd(20)
            code, output = run_main(["fixture"])
        self.assertEqual(code, 2)
        self.assertIn("post-processor", output)


class CorpusModeTest(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.addCleanup(self.tmp.cleanup)
        self.bible = os.path.join(self.tmp.name, "bible")
        self.out = os.path.join(self.tmp.name, "out")
        os.makedirs(self.bible)
        for name, rows in (("b_two.csv", '5,Gn,1,1,1,"Dos"\n'),
                           ("a_one.csv", '1,Mt,40,1,1,"Uno"\n2,Mt,40,1,2,"Dós"\n')):
            with open(os.path.join(self.bible, name), "wb") as f:
                f.write((PREAMBLE + HEADER + rows).encode("utf-8"))
        self.queries = os.path.join(self.tmp.name, "q.txt")
        with open(self.queries, "wb") as f:
            f.write(b"hola\nadios\n")

    def corpus(self, *extra):
        with StubPatches():
            return run_main(["corpus", "--bible-dir", self.bible, "--out-dir", self.out, *extra])

    def read(self, name):
        with open(os.path.join(self.out, name), "rb") as f:
            return f.read()

    def test_files_and_line_shape(self):
        code, output = self.corpus("--queries", self.queries)
        self.assertEqual(code, 0)
        self.assertIn("a_one.jsonl: 2 lines", output)
        first = self.read("a_one.jsonl").decode().split("\n")
        self.assertEqual(len(first), 3)
        shape = re.compile(r'^\{"verse_id":\d+,"ids":\[\d+(,\d+)*\]\}$')
        self.assertTrue(all(shape.match(line) for line in first[:2]))
        self.assertTrue(first[0].startswith('{"verse_id":1,"ids":[0,' + str(ord("p"))))
        queries = self.read("queries.jsonl").decode().split("\n")
        self.assertTrue(queries[0].startswith('{"line":1,"ids":[0,' + str(ord("q"))))
        manifest = json.loads(self.read("manifest.json"))
        self.assertEqual(manifest["files"]["b_two.jsonl"]["rows"], 1)
        self.assertEqual(manifest["files"]["queries.jsonl"]["rows"], 2)
        one_csv = (PREAMBLE + HEADER + '1,Mt,40,1,1,"Uno"\n2,Mt,40,1,2,"Dós"\n').encode("utf-8")
        one = manifest["files"]["a_one.jsonl"]
        self.assertEqual(one["input_sha256"], hashlib.sha256(one_csv).hexdigest())
        self.assertEqual(one["texts_sha256"],
                         hashlib.sha256("Uno\nDós\n".encode("utf-8")).hexdigest())
        self.assertEqual(one["source"], "a_one.csv")
        queries_entry = manifest["files"]["queries.jsonl"]
        self.assertEqual(queries_entry["input_sha256"], hashlib.sha256(b"hola\nadios\n").hexdigest())
        self.assertNotIn("texts_sha256", queries_entry)

    def test_two_runs_are_identical(self):
        self.corpus("--queries", self.queries)
        first = [self.read(name) for name in ("a_one.jsonl", "b_two.jsonl", "manifest.json")]
        self.corpus("--queries", self.queries)
        self.assertEqual(first,
                         [self.read(name) for name in ("a_one.jsonl", "b_two.jsonl",
                                                       "manifest.json")])

    def test_without_queries(self):
        self.assertEqual(self.corpus()[0], 0)
        self.assertFalse(os.path.exists(os.path.join(self.out, "queries.jsonl")))

    def test_no_csv_exits_2(self):
        empty = os.path.join(self.tmp.name, "empty")
        os.makedirs(empty)
        with StubPatches():
            code, _ = run_main(["corpus", "--bible-dir", empty, "--out-dir", self.out])
        self.assertEqual(code, 2)

    def test_bad_csv_exits_2(self):
        with open(os.path.join(self.bible, "c_bad.csv"), "wb") as f:
            f.write((HEADER + "x,Mt,40,1,1,Uno\n").encode("utf-8"))
        self.assertEqual(self.corpus()[0], 2)


class CsvCasesFixtureTest(unittest.TestCase):
    """The hand-made CSV cases that the Kotlin BibleCsvTest also reads: both parsers must agree."""

    def test_parser_gives_the_committed_expected_verses(self):
        verses = oracle.parse_bible_csv(os.path.join(FIXTURE, "csv-cases.csv"))
        with open(os.path.join(FIXTURE, "csv-cases-expected.jsonl"), "rb") as f:
            lines = f.read().decode("utf-8").split("\n")
        self.assertEqual(lines.pop(), "")
        expected = [json.loads(line) for line in lines]
        self.assertEqual(verses, [(item["verse_id"], item["text"]) for item in expected])
        self.assertGreaterEqual(len(expected), 8)


class CommittedFixtureTest(unittest.TestCase):
    """Reads the real committed files; a missing file fails the test."""

    @classmethod
    def setUpClass(cls):
        def read(name):
            with open(os.path.join(FIXTURE, name), "rb") as f:
                return f.read()

        cls.input_bytes = read("input.txt")
        cls.expected = read("expected.jsonl")
        cls.manifest = json.loads(read("manifest.json").decode("utf-8"))
        cls.lines = cls.input_bytes.decode("utf-8").split("\n")[:-1]
        cls.ids = [json.loads(line) for line in cls.expected.decode("utf-8").split("\n")[:-1]]

    def test_input_is_clean_utf8_lf(self):
        self.assertFalse(self.input_bytes.startswith(b"\xef\xbb\xbf"))
        self.assertNotIn(b"\r", self.input_bytes)
        self.assertTrue(self.input_bytes.endswith(b"\n"))
        self.assertEqual(oracle.read_lines(self.input_bytes), self.lines)
        self.assertTrue(all(line == line.rstrip() for line in self.lines))

    def test_expected_shape_and_count(self):
        shape = re.compile(r"^\[(0|[1-9]\d*)(,(0|[1-9]\d*))*\]$")
        raw = self.expected.decode("utf-8").split("\n")[:-1]
        self.assertEqual(len(raw), len(self.lines))
        self.assertTrue(all(shape.match(line) for line in raw))
        self.assertNotIn(b"\r", self.expected)

    def test_manifest_matches_input(self):
        self.assertEqual(self.manifest["input_sha256"],
                         hashlib.sha256(self.input_bytes).hexdigest())
        self.assertEqual(self.manifest["lines"], len(self.lines))
        self.assertEqual(self.manifest["tokenizers_version"], oracle.PINNED_TOKENIZERS_VERSION)

    def test_special_ids(self):
        for ids in self.ids:
            self.assertEqual(ids[0], self.manifest["bos_id"])
            self.assertEqual(ids[-1], self.manifest["eos_id"])

    def test_truncated_lines_have_exactly_max_length(self):
        truncated = self.manifest["truncated_lines"]
        self.assertTrue(truncated)
        for number in truncated:
            self.assertEqual(len(self.ids[number - 1]), self.manifest["max_length"])
            self.assertGreater(self.manifest["untruncated_lengths"][str(number)],
                               self.manifest["max_length"])
        for number, ids in enumerate(self.ids, start=1):
            if number not in truncated:
                self.assertLessEqual(len(ids), self.manifest["max_length"])

    def test_coverage(self):
        lines = self.lines

        def any_line(predicate):
            return any(predicate(line) for line in lines)

        self.assertTrue(any_line(lambda line: line.startswith("query: ")))
        self.assertTrue(any_line(lambda line: line.startswith("passage: ")))
        self.assertTrue(any_line(lambda line: not line.startswith(("query: ", "passage: "))))
        self.assertTrue(any_line(lambda line: "ñ" in line))
        self.assertTrue(any_line(lambda line: re.search("[áéíóúÁÉÍÓÚ]", line)))
        self.assertTrue(any_line(lambda line: re.search(r"\d", line)))
        self.assertTrue(any_line(lambda line: "¿" in line))
        self.assertTrue(any_line(lambda line: "[" in line))
        self.assertTrue(any_line(lambda line: "Jesu-Cristo" in line))
        self.assertTrue(any_line(lambda line: " á " in line))


if __name__ == "__main__":
    unittest.main()
