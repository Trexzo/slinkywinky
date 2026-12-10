"""R1230 original No Hurt Cam action/stop cross-file source contracts.

A long, real render-thread-only action must be cancellable without an
external process writing or falsely acknowledging the old player field.
"""
from pathlib import Path
import unittest
BASE=Path(__file__).resolve().parents[1]
P={
"trial":"loader/java/dev/slinkywinky/instrument/OriginalNoHurtCam189RenderTrial.java",
"txn":"loader/java/dev/slinkywinky/instrument/OriginalNoHurtCam189RenderTransaction.java",
"probe":"loader/java/dev/slinkywinky/instrument/InstrumentationProbe.java",
"attach":"loader/java/dev/slinkywinky/attach/AttachMain.java",
"loader":"src/windows_loader.cpp",
"fixture":"tests/java/dev/slinkywinky/instrument/R482OriginalEightFrameSmoke.java",
"ci":".github/workflows/native-attach.yml",
}
REQUIRED={
"trial":(
    'frameLimit!=36000','public static boolean requestExternalStop()',
    'session.requestExternalStop()',
    'requestedExternalStop=true;',
    'OriginalNoHurtCam189RenderHooks.requestStop();',
    'R1231_ORIGINAL_LONG_SESSION_STOP_RESTORED_PASS',
    'trial.await(frameLimit==36000?3600L:12L)',
    'frameLimit==36000',
    'R1230_ORIGINAL_NO_HURT_CAM_LONG_SESSION_ACTION_PASS'),
"txn":('maxFrames>36000','actions.close(restoration,generation,true)'),
"probe":('minecraft-render-no-hurt-cam-stop-r1230',
         'OriginalNoHurtCam189RenderTrial.requestExternalStop()',
         'minecraft-render-no-hurt-cam-action-session-r1230',
         'OriginalNoHurtCam189RenderTrial.start(instrumentation,36000)'),
"attach":('--no-hurt-cam-render-action=36000','--no-hurt-cam-render-stop',
          'SLINKYWINKY_NO_HURT_CAM_LONG_SESSION',
          'R1230_ORIGINAL_RENDER_STOP_SENT',
          'restore=NOT_ACKNOWLEDGED_BY_ATTACH'),
"loader":('--no-hurt-cam-render-action=36000',
           '--no-hurt-cam-render-stop',
           'no_hurt_cam_long || no_hurt_cam_stop'),
"fixture":('R1230_LONG_ORIGINAL_RENDER_STOP_JAVA8_PASS',
            'InstrumentationProbe.agentmain(',
            'duplicateStopDenied=true;',
            'field()==NoHurtCamFieldActions.SENTINEL',
            'frame();','restored && field()==7'),
"ci":('test_r1230_original_no_hurt_session.py',)
}
def audit(source):
    errors=[]
    for key,needles in REQUIRED.items():
        errors += [key+": "+n for n in needles if n not in source[key]]
    if ('port.writeMaxHurtTime(' in source['trial'] or
        'port.writeMaxHurtTime(' in source['probe']):
        errors.append('foreign-render original field write')
    if 'restore=VERIFIED_BY_ATTACH' in source['attach']:
        errors.append('unearned stop acknowledgment')
    return errors
class OriginalNoHurtLongSession(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.good={k:(BASE/p).read_text(encoding="utf-8") for k,p in P.items()}
    def test_current_source(self):
        self.assertEqual(audit(self.good),[])
    def mutate(self,key,needle):
        self.assertIn(needle,self.good[key])
        changed=dict(self.good)
        changed[key]=changed[key].replace(needle,'R1230_REMOVED',1)
        self.assertNotEqual(audit(changed),[])
    def test_external_request_only(self):
        self.mutate('trial','OriginalNoHurtCam189RenderHooks.requestStop();')
    def test_long_frame_limit(self):
        self.mutate('txn','maxFrames>36000')
    def test_operator_explicit_opt_in(self):
        self.mutate('attach','SLINKYWINKY_NO_HURT_CAM_LONG_SESSION')
    def test_owning_jvm_accepted_stop(self):
        self.mutate('probe','OriginalNoHurtCam189RenderTrial.requestExternalStop()')
    def test_stop_not_claimed_restored(self):
        self.mutate('attach','restore=NOT_ACKNOWLEDGED_BY_ATTACH')
    def test_owner_restores_after_stop(self):
        self.mutate('fixture','restored && field()==7')
    def test_duplicate_stop_denied(self):
        self.mutate('fixture','duplicateStopDenied=true;')
    def test_stop_completion_ack_from_owner_only(self):
        self.mutate('trial','R1231_ORIGINAL_LONG_SESSION_STOP_RESTORED_PASS')
    def test_windows_loader_route(self):
        self.mutate('loader','no_hurt_cam_long || no_hurt_cam_stop')
if __name__=="__main__":unittest.main()
