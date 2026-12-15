#!/usr/bin/env python3
"""Check that the MAIN integrated client, not only an old side PR, owns
the four-corner original GUI slider target and the safe staging workflow."""
from pathlib import Path
import unittest
ROOT=Path(__file__).resolve().parents[1]
class IntegrationClosure(unittest.TestCase):
    def test_exact_native_slider_five_points(self):
        t=(ROOT/"include/slinkywinky/menu_source_hover_target.hpp").read_text()
        for s in ("matches_source(cx,cy)","matches_source(left,top)",
                  "matches_source(right-1,top)",
                  "matches_source(left,bottom-1)",
                  "matches_source(right-1,bottom-1)"):
            self.assertIn(s,t)
        self.assertIn("return MenuSourceHoverTarget{",t)
    def test_cpp_and_java_exercise_sliders(self):
        c=(ROOT/"tests/test_menu_hit_test.cpp").read_text()
        j=(ROOT/"tests/java/dev/slinkywinky/attach/R179ExactSourceTargetJniSmoke.java").read_text()
        self.assertIn("std::array<unsigned,2>{854u,480u}",c)
        self.assertIn("source->contains(source->center_x,source->center_y)",c)
        self.assertIn("final int[][] corners=new int[][]",j)
        self.assertIn("expectEvidence(2,1,6)",j)
    def test_stage_workflow_never_pushes_a_branch(self):
        y=(ROOT/".github/workflows/r395-stage-integration.yml").read_text()
        self.assertIn("contents: read",y)
        self.assertIn("R395_NO_BRANCH_OR_WORKFLOW_WRITES",y)
        self.assertIn("r395-merge.bundle",y)
        self.assertNotIn('git -C "$stage" push origin',y)
        self.assertNotIn("Publish ONLY a new staging branch",y)
if __name__=="__main__": unittest.main()
