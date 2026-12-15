#!/usr/bin/env python3
"""R1187 fail closed on invalid unquoted colon in native workflow step names.

This is a deliberately narrow syntax regression gate, NOT a full
GitHub Actions YAML or runtime validator.
"""
from pathlib import Path
import re
import unittest

ROOT=Path(__file__).resolve().parents[1]
TARGET=ROOT/".github/workflows/native-attach.yml"
NAME=re.compile(r"^\s*-\s+name:\s*(.*?)\s*$")

def invalid_step_names(text):
    errors=[]
    for number,line in enumerate(text.splitlines(),1):
        m=NAME.match(line)
        if not m:
            continue
        value=m.group(1).strip()
        if not value:
            errors.append((number,"empty name"))
        elif value[0] in ('"',"'"):
            if not (len(value)>=2 and value[-1]==value[0]):
                errors.append((number,"unbalanced quoted name"))
        elif re.search(r":\s",value):
            errors.append((number,"unquoted colon in YAML name"))
    return errors

class R1187NativeWorkflowNameContract(unittest.TestCase):
    def test_exact_native_workflow_step_names(self):
        contents=TARGET.read_text(encoding="utf-8")
        self.assertEqual(invalid_step_names(contents),[])
        self.assertIn(
            "- name: 'R583 source observation: renderer + player effects read-only'",
            contents)
        self.assertIn("  standalone-native-loader:",contents)
        self.assertIn("    runs-on: windows-latest",contents)
    def test_previous_pre_job_failure_is_rejected(self):
        old="- name: R583 source observation: renderer + player effects read-only"
        self.assertEqual(invalid_step_names(old),
                         [(1,"unquoted colon in YAML name")])
    def test_quoted_step_is_accepted(self):
        for quote in ("'",'"'):
            value="- name: "+quote+(
                "R583 source observation: renderer + player effects read-only"
            )+quote
            self.assertEqual(invalid_step_names(value),[])
    def test_other_name_without_embedded_colon(self):
        self.assertEqual(invalid_step_names(
            "- name: Build native loader and JVMTI DLL"),[])
    def test_unbalanced_quote_denied(self):
        self.assertTrue(invalid_step_names("- name: 'broken name: here"))
    def test_no_false_success_for_empty_name(self):
        self.assertTrue(invalid_step_names("- name:    "))

if __name__=="__main__":
    unittest.main()
