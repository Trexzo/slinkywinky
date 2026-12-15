"""R658: executable negative CMake build-order source tests."""
import sys
import unittest
from pathlib import Path
sys.path.insert(0,str(Path(__file__).resolve().parents[1]/"tools"))
import audit_r658_java8_jni_dependency_order as mod

SOURCE=(Path(__file__).resolve().parents[1]/"CMakeLists.txt").read_text(
    encoding="utf-8")
class Java8JniBuildOrder(unittest.TestCase):
    def assertDenied(self,value):
        report=mod.audit(value)
        self.assertEqual(report["status"],"FAIL",report)
    def test_exact_good_native_wrapper_precedes_all_its_smokes(self):
        report=mod.audit(SOURCE)
        self.assertEqual(report["status"],"PASS",report)
        self.assertFalse(report["original_game_client_verified"])
    def test_move_r622_to_pure_source_compile_is_forbidden(self):
        p=mod.DEPENDENT[0]
        anchor="# R540: compile the full first-party SprintObservationProbe JNI"
        src=SOURCE.replace('"${CMAKE_CURRENT_SOURCE_DIR}/'+p+'"',"")
        self.assertIn(anchor,src)
        self.assertDenied(src.replace(anchor,
            '"${CMAKE_CURRENT_SOURCE_DIR}/'+p+'"\n'+anchor,1))
    def test_move_r653_to_pure_source_compile_is_forbidden(self):
        p=mod.DEPENDENT[1]
        anchor="# R540: compile the full first-party SprintObservationProbe JNI"
        src=SOURCE.replace('"${CMAKE_CURRENT_SOURCE_DIR}/'+p+'"',"")
        self.assertDenied(src.replace(anchor,
            '"${CMAKE_CURRENT_SOURCE_DIR}/'+p+'"\n'+anchor,1))
    def test_missing_firstparty_native_wrapper_is_forbidden(self):
        self.assertDenied(SOURCE.replace(
            '"${CMAKE_CURRENT_SOURCE_DIR}/'+mod.WRAPPER+'"',
            '"${CMAKE_CURRENT_SOURCE_DIR}/java/dev/slinkywinky/FakeJNI.java"',1))
    def test_missing_standalone_java8_sprint_action_is_forbidden(self):
        self.assertDenied(SOURCE.replace(
            '"${CMAKE_CURRENT_SOURCE_DIR}/java/dev/slinkywinky/R642OwnedSprintActions.java"',
            '"${CMAKE_CURRENT_SOURCE_DIR}/java/dev/slinkywinky/MissingAction.java"',1))
    def test_missing_actual_jni_port_ctest_is_forbidden(self):
        self.assertDenied(SOURCE.replace(
            'add_test(NAME r653_java8_real_cpp_sprint_native_game_port',
            'add_test(NAME absent_r653_jni_test',1))
    def test_missing_real_cxx_sprint_probe_is_forbidden(self):
        self.assertDenied(SOURCE.replace(
            'add_test(NAME r622_java8_real_cpp_sprint_readonly_jni_policy',
            'add_test(NAME absent_r622_jni_test',1))
if __name__=="__main__":unittest.main()
