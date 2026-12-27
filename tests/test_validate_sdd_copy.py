"""The repository copy of validate_sdd.py must equal the template's copy (adr-022)."""

import os
import unittest

from fixtures import ROOT


def read_normalized(*parts):
    with open(os.path.join(ROOT, *parts), encoding="utf-8", newline="") as handle:
        return handle.read().replace("\r\n", "\n")


class ValidateSddCopyTest(unittest.TestCase):
    def test_scripts_copy_equals_the_skill_copy(self):
        self.assertEqual(
            read_normalized("scripts", "validate_sdd.py"),
            read_normalized("skills", "sdd-init", "scripts", "validate_sdd.py"),
        )


if __name__ == "__main__":
    unittest.main()
