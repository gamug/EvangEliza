"""Local edits to the shipped template must survive a template update (adr-022)."""

import os
import unittest

from fixtures import ROOT

CONSTITUTION = os.path.join(ROOT, "skills", "sdd-init", "memory", "constitution.md")
LOCAL_PLACEHOLDERS = ("{{project.shared_source_dir}}", "{{project.shared_tests_dir}}")


def missing_placeholders(text):
    return [name for name in LOCAL_PLACEHOLDERS if name not in text]


class LocalTemplateEditsTest(unittest.TestCase):
    def test_constitution_template_keeps_the_shared_dir_placeholders(self):
        with open(CONSTITUTION, encoding="utf-8") as handle:
            self.assertEqual(missing_placeholders(handle.read()), [])

    def test_the_check_detects_a_template_line_without_the_placeholders(self):
        line = "- Source: `{{project.source_dir}}/`; tests: `{{project.tests_dir}}/`"
        self.assertEqual(missing_placeholders(line), list(LOCAL_PLACEHOLDERS))


if __name__ == "__main__":
    unittest.main()
