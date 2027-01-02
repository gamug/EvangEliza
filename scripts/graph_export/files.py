"""Small file helpers of the exporter: atomic writes, hashes, and the JSON lines of the work files."""

import hashlib
import json
import os
import shutil


def clean(text):
    """The text with control characters written as escapes, so that an IRI from an input cannot drive a terminal."""
    return "".join(c if c.isprintable() or c == " " else f"\\u{ord(c):04x}" for c in str(text))


def publish(temp, final):
    """Move a finished temporary file over its final name in one step."""
    os.replace(temp, final)


def atomic_write(path, data):
    """Write bytes to a temporary file in the same folder, then rename it over `path`."""
    os.makedirs(os.path.dirname(path), exist_ok=True)
    temp = f"{path}.tmp"
    with open(temp, "wb") as file:
        file.write(data)
    publish(temp, path)


def sha256_bytes(data):
    return hashlib.sha256(data).hexdigest()


def sha256_file(path):
    """SHA-256 of the file as it is on disk."""
    digest = hashlib.sha256()
    with open(path, "rb") as file:
        for chunk in iter(lambda: file.read(1 << 20), b""):
            digest.update(chunk)
    return digest.hexdigest()


def sha256_text_file(path):
    """SHA-256 of a text file with every line end read as LF, so that a checkout with CRLF gives the same hash."""
    with open(path, "rb") as file:
        data = file.read()
    return sha256_bytes(data.replace(b"\r\n", b"\n").replace(b"\r", b"\n"))


def dump_rows(rows):
    """The bytes of a work file: one JSON array per row, compact, UTF-8, LF line ends."""
    return b"".join(json.dumps(row, ensure_ascii=False, separators=(",", ":")).encode("utf-8") + b"\n" for row in rows)


def load_rows(path):
    with open(path, "rb") as file:
        return [json.loads(line) for line in file.read().decode("utf-8").split("\n") if line]


def read_lines(path):
    """The non-empty lines of a UTF-8 text file. Only LF and CRLF end a line, so a text may hold U+2028."""
    with open(path, "rb") as file:
        text = file.read().decode("utf-8").replace("\r\n", "\n")
    return [line for line in text.split("\n") if line.strip()]


def remove_tree(path):
    shutil.rmtree(path, ignore_errors=True)


def remove_file(path):
    try:
        os.remove(path)
    except FileNotFoundError:
        pass
