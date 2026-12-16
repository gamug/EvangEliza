#!/usr/bin/env python3
"""Tokenizer oracle: reference token IDs from the pinned multilingual-e5-small tokenizer files.

Developer machine only (adr-005, adr-014). It needs the Python package tokenizers, pinned to
0.23.3, and never runs in CI or in the Git hooks. The package is imported only inside main.

Commands (the global option --model-dir goes before the command):
  encode  Read text lines, write one JSON array of token IDs per line.
  fixture Regenerate (or with --check, verify) the committed fixture of core/src/test/resources.
  corpus  Encode every verse of every CSV in the bible folder into a git-ignored folder.

Exit codes: 0 ok, 1 a check differs or no fixture line is truncated, 2 setup or input error.
"""

import argparse
import csv
import hashlib
import importlib
import io
import json
import os
import re
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
DEFAULT_MODEL_DIR = os.path.join(ROOT, "models", "multilingual-e5-small")
FIXTURE_DIR = os.path.join(ROOT, "core", "src", "test", "resources", "tokenizer")
DEFAULT_BIBLE_DIR = os.path.join(ROOT, "bible")
DEFAULT_OUT_DIR = os.path.join(ROOT, "tokenizer-oracle")
PINNED_TOKENIZERS_VERSION = "0.23.3"
QUERY_PREFIX = "query: "
PASSAGE_PREFIX = "passage: "
# name: (size in bytes, SHA-256), pinned in adr-012.
REQUIRED_FILES = {
    "tokenizer.json": (
        17082821, "6710678b12670bc442b99edc952c4d996ae309a7020c1fa0096dd245c2faf790"),
    "tokenizer_config.json": (
        1172, "abb78061a3b9cc3aa7623520f08cc4c2d10942ca1531bdf8f303937b2e7a3b56"),
    "config.json": (
        681, "c1f0a8bd380f3e760f49f1a5afc96bd19e1fa33327d993e78dedfdd4d2fce291"),
    "special_tokens_map.json": (
        280, "06e405a36dfe4b9604f484f6a1e619af1a7f7d09e34a8555eb0b77b66318067f"),
}
CSV_HEADER = ("Verse ID", "Book Name", "Book Number", "Chapter", "Verse", "Text")
TRUNCATION_STRATEGY = "longest_first"
TRUNCATION_DIRECTION = "right"
TRUNCATION_STRIDE = 0
BOM = b"\xef\xbb\xbf"
FIX_DOWNLOAD = "Fix: download again per docs/ENVIRONMENT.md (section Tokenizer oracle)"


class OracleError(Exception):
    """A setup or input error; the message is printed and the exit code is 2."""


class Oracle:
    """The configured tokenizers and the manifest fields that describe their setup."""

    def __init__(self, tokenizer, full_tokenizer, max_length, manifest_base):
        self.tokenizer = tokenizer
        self.full_tokenizer = full_tokenizer
        self.max_length = max_length
        self.manifest_base = manifest_base


def sha256_bytes(data):
    return hashlib.sha256(data).hexdigest()


def sha256_file(path):
    digest = hashlib.sha256()
    with open(path, "rb") as f:
        for chunk in iter(lambda: f.read(1 << 20), b""):
            digest.update(chunk)
    return digest.hexdigest()


def read_lines(data):
    """Split strict UTF-8 bytes into lines; reject a BOM, any CR and empty lines."""
    if data.startswith(BOM):
        raise OracleError("FAILED: the input starts with a byte order mark")
    if b"\r" in data:
        raise OracleError("FAILED: the input contains a carriage return; use LF line endings")
    try:
        text = data.decode("utf-8", errors="strict")
    except UnicodeDecodeError as error:
        raise OracleError(f"FAILED: the input is not valid UTF-8: {error}") from error
    if not text:
        return []
    lines = text.split("\n")
    if lines[-1] == "":
        lines.pop()
    for number, line in enumerate(lines, start=1):
        if line == "":
            raise OracleError(f"FAILED: line {number} of the input is empty")
    return lines


def apply_prefix(text, prefix):
    return prefix + text


def prefix_for(name):
    return {"none": "", "query": QUERY_PREFIX, "passage": PASSAGE_PREFIX}[name]


def format_ids(ids):
    """One compact JSON array; rejects booleans, non-integers and negative IDs."""
    for value in ids:
        if isinstance(value, bool) or not isinstance(value, int) or value < 0:
            raise ValueError(f"invalid token id: {value!r}")
    return "[" + ",".join(str(value) for value in ids) + "]"


def format_corpus_line(key, number, ids):
    """A fixed-shape line {"<key>":<n>,"ids":[...]} that a regex can parse."""
    if isinstance(number, bool) or not isinstance(number, int) or number < 0:
        raise ValueError(f"invalid {key}: {number!r}")
    return '{"' + key + '":' + str(number) + ',"ids":' + format_ids(ids) + "}"


def to_bytes(lines):
    """LF-terminated UTF-8 bytes for the lines (empty for no lines)."""
    return "".join(line + "\n" for line in lines).encode("utf-8")


def read_max_length(tokenizer_config, config):
    """The model_max_length from the tokenizer config, checked against the model config."""
    value = tokenizer_config.get("model_max_length")
    if isinstance(value, bool) or not isinstance(value, int) or value <= 0:
        raise OracleError(
            f"FAILED: model_max_length is {value!r}, not a positive integer. "
            "Stop and report back to Design.")
    limit = config.get("max_position_embeddings")
    if isinstance(limit, bool) or not isinstance(limit, int) or limit <= 0:
        raise OracleError(
            f"FAILED: max_position_embeddings is {limit!r}, not a positive integer. "
            "Stop and report back to Design.")
    if value > limit:
        raise OracleError(
            f"FAILED: model_max_length {value} is above max_position_embeddings {limit}. "
            "Stop and report back to Design.")
    return value


def verify_files(model_dir, required):
    """Return one message per missing file, wrong size or wrong SHA-256."""
    problems = []
    for name in sorted(required):
        size, digest = required[name]
        path = os.path.join(model_dir, name)
        if not os.path.isfile(path):
            problems.append(f"{name}: missing at {path}")
            continue
        actual_size = os.path.getsize(path)
        if actual_size != size:
            problems.append(f"{name}: size {actual_size}, expected {size}")
            continue
        actual = sha256_file(path)
        if actual != digest:
            problems.append(f"{name}: sha256 {actual}, expected {digest}")
    return problems


def parse_bible_csv(path):
    """Return (verse id, text) for every verse row of a bible CSV, in file order."""
    with open(path, "rb") as f:
        data = f.read()
    if data.startswith(BOM):
        data = data[len(BOM):]
    try:
        text = data.decode("utf-8", errors="strict")
    except UnicodeDecodeError as error:
        raise OracleError(f"FAILED: {path} is not valid UTF-8: {error}") from error
    verses = []
    seen = set()
    header_found = False
    rows = csv.reader(io.StringIO(text, newline=""))
    for row in rows:
        where = f"{path}:{rows.line_num}"
        if not header_found:
            if tuple(row) == CSV_HEADER:
                header_found = True
            elif len(row) > 1:
                raise OracleError(f"FAILED: {where}: expected the header row before verses")
            continue
        if len(row) != len(CSV_HEADER):
            raise OracleError(
                f"FAILED: {where}: expected {len(CSV_HEADER)} fields, found {len(row)}")
        if not re.fullmatch(r"[0-9]+", row[0]):
            raise OracleError(f"FAILED: {where}: Verse ID {row[0]!r} is not digits only")
        verse_id = int(row[0])
        if verse_id in seen:
            raise OracleError(f"FAILED: {where}: duplicate Verse ID {verse_id}")
        if row[5] == "":
            raise OracleError(f"FAILED: {where}: empty Text")
        seen.add(verse_id)
        verses.append((verse_id, row[5]))
    if not header_found:
        raise OracleError(f"FAILED: {path}: the header row {list(CSV_HEADER)} was not found")
    return verses


def configure(tokenizer, max_length):
    """Set padding and truncation explicitly; nothing is inherited from tokenizer.json."""
    tokenizer.no_padding()
    tokenizer.enable_truncation(
        max_length=max_length,
        stride=TRUNCATION_STRIDE,
        strategy=TRUNCATION_STRATEGY,
        direction=TRUNCATION_DIRECTION,
    )
    return tokenizer


def encode_all(tokenizer, texts):
    """Token IDs of each text, with special tokens, text passed verbatim."""
    return [list(tokenizer.encode(text).ids) for text in texts]


def find_truncated(full_lengths, max_length):
    """(1-based line, untruncated length) of every line longer than max_length."""
    return [(number, length) for number, length in enumerate(full_lengths, start=1)
            if length > max_length]


def shared_special_ids(all_ids):
    """The first and last ID shared by every encoded line, else an OracleError."""
    if not all_ids:
        raise OracleError("FAILED: no lines to encode")
    bos, eos = all_ids[0][0], all_ids[0][-1]
    for ids in all_ids:
        if ids[0] != bos or ids[-1] != eos:
            raise OracleError("FAILED: the post-processor is not a fixed template. "
                              "Stop and report back to Design.")
    return bos, eos


def build_manifest(base, bos, eos, input_sha256, lines, truncated):
    manifest = dict(base)
    manifest.update({
        "bos_id": bos,
        "eos_id": eos,
        "input_sha256": input_sha256,
        "lines": lines,
        "truncated_lines": [number for number, _ in truncated],
        "untruncated_lengths": {str(number): length for number, length in truncated},
    })
    return manifest


def manifest_bytes(manifest):
    return (json.dumps(manifest, sort_keys=True, indent=2, ensure_ascii=False) + "\n").encode("utf-8")


def read_special_tokens(special_map):
    """name -> token string from special_tokens_map.json (a string or an object with content)."""
    tokens = {}
    for name in sorted(special_map):
        value = special_map[name]
        if isinstance(value, dict):
            value = value.get("content")
        if isinstance(value, str):
            tokens[name] = value
    return tokens


def load_tokenizers_module():
    """Import tokenizers on demand and check the pinned version."""
    try:
        module = importlib.import_module("tokenizers")
    except ImportError as error:
        raise OracleError(
            "MISSING: the Python package tokenizers (tokenizer oracle, adr-005, "
            "developer machine only)\n"
            f"Fix: python -m pip install tokenizers=={PINNED_TOKENIZERS_VERSION}  "
            "(see docs/ENVIRONMENT.md, Tokenizer oracle)") from error
    version = getattr(module, "__version__", None)
    if version != PINNED_TOKENIZERS_VERSION:
        raise OracleError(f"FAILED: tokenizers {version} is installed; "
                          f"the oracle is pinned to {PINNED_TOKENIZERS_VERSION}\n"
                          f"Fix: python -m pip install tokenizers=={PINNED_TOKENIZERS_VERSION}")
    return module


def load_json(path):
    try:
        with open(path, "r", encoding="utf-8") as f:
            return json.load(f)
    except (OSError, ValueError) as error:
        raise OracleError(f"FAILED: cannot read {path}: {error}") from error


def load_tokenizer(module, model_dir):
    """Verify the model files, then build the truncating and the untruncated tokenizers."""
    problems = verify_files(model_dir, REQUIRED_FILES)
    if problems:
        message = "FAILED: the tokenizer files do not match adr-012:\n"
        message += "\n".join(f"  {problem}" for problem in problems)
        raise OracleError(message + "\n" + FIX_DOWNLOAD)
    max_length = read_max_length(load_json(os.path.join(model_dir, "tokenizer_config.json")),
                                 load_json(os.path.join(model_dir, "config.json")))
    tokenizer_path = os.path.join(model_dir, "tokenizer.json")
    tokenizer = module.Tokenizer.from_file(tokenizer_path)
    full = module.Tokenizer.from_file(tokenizer_path)
    original_truncation, original_padding = tokenizer.truncation, tokenizer.padding
    configure(tokenizer, max_length)
    full.no_padding()
    full.no_truncation()
    special = read_special_tokens(load_json(os.path.join(model_dir, "special_tokens_map.json")))
    base = {
        "tokenizers_version": module.__version__,
        # A list of file and sha256 pairs: a mapping keyed by token-named files trips the gitleaks generic-api-key rule.
        "model_files": [{"file": name, "sha256": REQUIRED_FILES[name][1]} for name in sorted(REQUIRED_FILES)],
        "max_length": max_length,
        "add_special_tokens": True,
        "padding": "none",
        "truncation": {"strategy": TRUNCATION_STRATEGY, "direction": TRUNCATION_DIRECTION,
                       "stride": TRUNCATION_STRIDE},
        "tokenizer_json_truncation": original_truncation,
        "tokenizer_json_padding": original_padding,
        "special_tokens": {name: {"token": token, "id": tokenizer.token_to_id(token)}
                           for name, token in special.items()},
    }
    return Oracle(tokenizer, full, max_length, base)


def read_file(path):
    try:
        with open(path, "rb") as f:
            return f.read()
    except OSError as error:
        raise OracleError(f"FAILED: cannot read {path}: {error}") from error


def write_file(path, data):
    try:
        os.makedirs(os.path.dirname(os.path.abspath(path)), exist_ok=True)
        with open(path, "wb") as f:
            f.write(data)
    except OSError as error:
        raise OracleError(f"FAILED: cannot write {path}: {error}") from error


def run_encode(oracle, args):
    data = sys.stdin.buffer.read() if args.input == "-" else read_file(args.input)
    prefix = prefix_for(args.prefix)
    texts = [apply_prefix(line, prefix) for line in read_lines(data)]
    out = to_bytes(format_ids(ids) for ids in encode_all(oracle.tokenizer, texts))
    if args.output == "-":
        sys.stdout.buffer.write(out)
        sys.stdout.buffer.flush()
    else:
        write_file(args.output, out)
    return 0


def run_fixture(oracle, args):
    input_data = read_file(os.path.join(FIXTURE_DIR, "input.txt"))
    texts = read_lines(input_data)
    all_ids = encode_all(oracle.tokenizer, texts)
    bos, eos = shared_special_ids(all_ids)
    full_lengths = [len(ids) for ids in encode_all(oracle.full_tokenizer, texts)]
    truncated = find_truncated(full_lengths, oracle.max_length)
    if not truncated:
        print(f"FAILED: no fixture line is longer than {oracle.max_length} tokens")
        return 1
    manifest = build_manifest(oracle.manifest_base, bos, eos, sha256_bytes(input_data),
                              len(texts), truncated)
    outputs = {
        "expected.jsonl": to_bytes(format_ids(ids) for ids in all_ids),
        "manifest.json": manifest_bytes(manifest),
    }
    if args.check:
        differs = False
        for name, data in outputs.items():
            path = os.path.join(FIXTURE_DIR, name)
            if not os.path.isfile(path) or read_file(path) != data:
                print(f"FAILED: {name} differs from the regenerated output")
                differs = True
        if differs:
            print("Fix: run scripts/tokenizer_oracle.py fixture and review the change")
            return 1
        print(f"OK: the fixture matches ({len(texts)} lines, {len(truncated)} truncated)")
        return 0
    for name, data in outputs.items():
        write_file(os.path.join(FIXTURE_DIR, name), data)
    print(f"Wrote expected.jsonl and manifest.json ({len(texts)} lines, "
          f"truncated lines {[number for number, _ in truncated]})")
    return 0


def run_corpus(oracle, args):
    sources = sorted(name for name in os.listdir(args.bible_dir) if name.lower().endswith(".csv"))
    if not sources:
        raise OracleError(f"FAILED: no CSV file in {args.bible_dir}")
    files = {}
    all_ids = []
    outputs = {}
    for name in sources:
        csv_path = os.path.join(args.bible_dir, name)
        verses = parse_bible_csv(csv_path)
        texts = [apply_prefix(text, PASSAGE_PREFIX) for _, text in verses]
        ids = encode_all(oracle.tokenizer, texts)
        all_ids.extend(ids)
        stem = os.path.splitext(name)[0]
        out = to_bytes(format_corpus_line("verse_id", verse_id, one)
                       for (verse_id, _), one in zip(verses, ids))
        outputs[stem + ".jsonl"] = out
        # input_sha256: the CSV bytes; texts_sha256: the texts without prefix, each followed by LF.
        # The Kotlin parity test recomputes both, so a different CSV reading fails there.
        files[stem + ".jsonl"] = {"rows": len(verses), "sha256": sha256_bytes(out),
                                  "source": name, "input_sha256": sha256_file(csv_path),
                                  "texts_sha256": sha256_bytes(to_bytes(text for _, text in verses))}
    if args.queries:
        query_data = read_file(args.queries)
        queries = read_lines(query_data)
        ids = encode_all(oracle.tokenizer, [apply_prefix(line, QUERY_PREFIX) for line in queries])
        all_ids.extend(ids)
        out = to_bytes(format_corpus_line("line", number, one)
                       for number, one in enumerate(ids, start=1))
        outputs["queries.jsonl"] = out
        files["queries.jsonl"] = {"rows": len(queries), "sha256": sha256_bytes(out),
                                  "source": os.path.basename(args.queries),
                                  "input_sha256": sha256_bytes(query_data)}
    bos, eos = shared_special_ids(all_ids)
    manifest = dict(oracle.manifest_base)
    manifest.update({"bos_id": bos, "eos_id": eos, "files": files})
    outputs["manifest.json"] = manifest_bytes(manifest)
    for name, data in outputs.items():
        write_file(os.path.join(args.out_dir, name), data)
    for name in sorted(files):
        print(f"{name}: {files[name]['rows']} lines, sha256 {files[name]['sha256']}")
    print(f"manifest.json sha256 {sha256_bytes(outputs['manifest.json'])}")
    return 0


def parse_args(argv):
    parser = argparse.ArgumentParser(description="Reference token IDs from the pinned "
                                     "multilingual-e5-small tokenizer (developer machine only).")
    parser.add_argument("--model-dir", default=DEFAULT_MODEL_DIR, metavar="DIR",
                        help="folder with the pinned tokenizer files")
    commands = parser.add_subparsers(dest="command", required=True)
    encode = commands.add_parser("encode", help="encode text lines")
    encode.add_argument("--input", default="-", metavar="FILE", help="input file, - for stdin")
    encode.add_argument("--output", default="-", metavar="FILE", help="output file, - for stdout")
    encode.add_argument("--prefix", choices=("none", "query", "passage"), default="none")
    fixture = commands.add_parser("fixture", help="regenerate or check the committed fixture")
    fixture.add_argument("--check", action="store_true", help="write nothing, compare only")
    corpus = commands.add_parser("corpus", help="encode every verse of the bible CSV files")
    corpus.add_argument("--bible-dir", default=DEFAULT_BIBLE_DIR, metavar="DIR")
    corpus.add_argument("--out-dir", default=DEFAULT_OUT_DIR, metavar="DIR")
    corpus.add_argument("--queries", default=None, metavar="FILE",
                        help="text file with one query per line")
    return parser.parse_args(argv)


def main(argv=None):
    args = parse_args(argv)
    try:
        module = load_tokenizers_module()
        oracle = load_tokenizer(module, args.model_dir)
        runner = {"encode": run_encode, "fixture": run_fixture, "corpus": run_corpus}
        return runner[args.command](oracle, args)
    except OracleError as error:
        print(error)
        return 2


if __name__ == "__main__":
    sys.exit(main())
