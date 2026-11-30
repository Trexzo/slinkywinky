#!/usr/bin/env python3
"""R395: explicit, fail-closed eight-conflict semantic merger.

Run only in a disposable Git worktree after a real three-way merge. No Git
commands, no branch writes; nonconflicting content is retained by Git.
"""
import argparse
import hashlib
from pathlib import Path
import re
import sys

COUNTS={
".github/workflows/original-189-audit.yml":2,
"CMakeLists.txt":6,
"include/slinkywinky/menu.hpp":1,
"loader/java/dev/slinkywinky/instrument/InstrumentationProbe.java":1,
"loader/java/dev/slinkywinky/instrument/ObservedState.java":2,
"src/menu.cpp":1,
"tests/java/dev/slinkywinky/attach/MouseQueueOwnerSmoke.java":2,
"tests/official_189_render_audit.py":1
}
# SHA256 pairs: R394 attested :2/gameplay and :3/GUI blobs at pinned tips.
SOURCES={
".github/workflows/original-189-audit.yml":("834019713fa328db6602a30eedde9e549a5fcfa16e0347b75a5e4394ec31a84a","52f53a6c24e2322984f624f96daab8b98918f8303fd819112d5e7e30450cec84"),
"CMakeLists.txt":("72233f5a90cc5b9268301a84bf77d970ac0b68caccd900fe57843a6a6acac065","ec24fb51ab7b2a66a30d1776828f4ca30211e59f5a02ad45fb592d217c015900"),
"include/slinkywinky/menu.hpp":("e3afec1c7ddcaee807a1bd86c70831f52272ed7c00dc6eb397269ff8c832235f","c40af2944204790a2109f35251822d3d4d612af02925dc5c601869fddbe65373"),
"loader/java/dev/slinkywinky/instrument/InstrumentationProbe.java":("46a1b853cdc4919784e78c8799d32efac01d7431ffab02fb7e44edab4ee85d1b","94f3f49a93381f714c762a5c4d9efe43108168fffcc2e2fce047eaf647f22385"),
"loader/java/dev/slinkywinky/instrument/ObservedState.java":("5b7d65db3cf6f95a3e06dd2230e8b166f651c33a2d8c6abe9cd70e28ac37f421","4b9cbd110546c15e3a1231ec7344c7aba86879b511d7f92f28b8a4ab140f2dff"),
"src/menu.cpp":("96aa4967b01480522036cd2f454ee3417a543e1a10e1e8fe8ea29ed00cb49073","d1e92272a7cb3922edfe78896a99ec7e6ae12784f2bd4cd93ff9d07ad951ddb7"),
"tests/java/dev/slinkywinky/attach/MouseQueueOwnerSmoke.java":("d573748af24493be8fba4a4492e3736da94b5abf05157b6e6a14a553c0ef9711","fbfc9b81172e2a499ba76360b3137336f0aceafa4e57c65b68a26435000a3f65"),
"tests/official_189_render_audit.py":("0d427cc6082b150dc47e9dccae04208386b4518a65ea89236acd1c61ea63dd66","365dd611047860983d5f6c6c1a3d777711b5d32c606f60a79e68e7a37e9e3fdc")
}
PATTERN=re.compile(r"^<<<<<<< HEAD\n(.*?)^=======\n(.*?)^>>>>>>> [0-9a-f]{40}\n",re.M|re.S)

def require(condition,reason):
    if not condition: raise ValueError("R395 refused: "+reason)

def one(text,old,new):
    require(text.count(old)==1,"nonunique source anchor "+repr(old[:100]))
    return text.replace(old,new)

def resolve_hunk(path,index,ours,gui):
    if path==".github/workflows/original-189-audit.yml":
        require("      - 'tests/" in ours and "      - 'tests/" in gui,"audit path arrays")
        return ours+gui
    if path=="CMakeLists.txt":
        if index==0:
            require("src/menu_preview_document.cpp" in ours and "src/gui_module_control_handoff.cpp" in gui,"core source list")
            return one(ours,"src/menu.cpp","src/module_arraylist.cpp src/gui_module_control_handoff.cpp src/menu.cpp")
        if index==2:
            require(ours.rstrip().endswith('tests/r289_roster_world_receipt.py"') and gui.rstrip().endswith('tests/r218_forge_focus_cancel_receipt.py"'),"incomplete CTest definitions")
            # The next common line closes the final GUI add_test; close R289 here.
            return ours+"        --selftest)\n"+gui
        require("add_" in ours or "CURRENT_SOURCE_DIR" in ours,"unexpected CMake diff")
        return ours+gui
    if path=="include/slinkywinky/menu.hpp":
        require("restore_local_preview(" in ours and "~MenuState()" in gui,"menu declarations")
        # PR1's explicitly declared destructor suppresses implicit C++17
        # noexcept move generation. PR2's preview publication requires an
        # atomic noexcept move assignment; retain normal copy operations.
        gui=one(gui,"    ~MenuState() noexcept;\n",
            "    MenuState() = default;\n"
            "    MenuState(const MenuState&) = default;\n"
            "    MenuState& operator=(const MenuState&) = default;\n"
            "    MenuState(MenuState&&) noexcept = default;\n"
            "    MenuState& operator=(MenuState&&) noexcept = default;\n"
            "    ~MenuState() noexcept;\n")
        return ours+gui
    if path.endswith("InstrumentationProbe.java"):
        require("r358SourceReadOnly" in ours and "R258Event8ReadOnlyObservation" in gui,"original tick source")
        boundary="        catch (Throwable failure) {\n"
        require(ours.count(boundary)==1 and gui.count(boundary)==1,"tick error boundary")
        return one(ours,boundary,gui.split(boundary)[0]+boundary)
    if path.endswith("ObservedState.java"):
        if index==0:
            require("this.source=source;this.combatClock=clock;" in ours and "sprintKnown" in gui,"mixed Frame source")
            out=one(ours,"        public final Vanilla189CombatClock.Sample combatClock;\n",
                "        public final Vanilla189CombatClock.Sample combatClock;\n"
                "        public final boolean sprintKnown,sprinting,lastAttackerTimeKnown;\n"
                "        public final int lastAttackerTime;\n")
            old="""        Frame(long t,long g,long worldId,long playerId,int f,double[] p,float[] a,
              Vanilla189SourceEvidence.Sample source,
              Vanilla189CombatClock.Sample clock){
            timeMs=t;generation=g;worldToken=worldId;playerToken=playerId;
            flags=f;xyz=p;angles=a;
            this.source=source;this.combatClock=clock;
        }
"""
            new="""        Frame(long t,long g,long worldId,long playerId,int f,double[] p,float[] a,
              Vanilla189SourceEvidence.Sample source,
              Vanilla189CombatClock.Sample clock){
            this(t,g,worldId,playerId,f,p,a,source,clock,false,false,false,0);
        }
        Frame(long t,long g,int f,double[] p,float[] a) {
            this(t,g,0,0,f,p,a,null,null,false,false,false,0);
        }
        Frame(long t,long g,int f,double[] p,float[] a,
              boolean sprintAvailable,boolean sprint,
              boolean timeAvailable,int lastTime) {
            this(t,g,0,0,f,p,a,null,null,sprintAvailable,sprint,timeAvailable,lastTime);
        }
        Frame(long t,long g,long worldId,long playerId,int f,double[] p,float[] a,
              Vanilla189SourceEvidence.Sample source,
              Vanilla189CombatClock.Sample clock,
              boolean sprintAvailable,boolean sprint,
              boolean timeAvailable,int lastTime){
            timeMs=t;generation=g;worldToken=worldId;playerToken=playerId;
            flags=f;xyz=p;angles=a;
            this.source=source;this.combatClock=clock;
            sprintKnown=sprintAvailable;sprinting=sprint;
            lastAttackerTimeKnown=timeAvailable;lastAttackerTime=lastTime;
        }
"""
            return one(out,old,new)
        require("originalSource,originalClock" in ours and "attackerTimeAvailable,attackerTime" in gui,"Frame return")
        return one(ours,"flags,xyz,camera,originalSource,originalClock);",
            "flags,xyz,camera,originalSource,originalClock,\n"
            "                         sprintAvailable,sprint,attackerTimeAvailable,attackerTime);")
    if path=="src/menu.cpp":
        require("dropdown_preview_.reset()" in ours and "modal_input_owned()" in gui,"menu gesture gate")
        return """    // R395: retain preview state and exclusive GUI modal ownership.
    if(static_cast<unsigned>(tab)>static_cast<unsigned>(MenuTab::Profiles) ||
       tab==MenuTab::Count || tab==MenuTab::Unload ||
       modal_input_owned())return false;
    dropdown_preview_.reset();
"""
    if path.endswith("MouseQueueOwnerSmoke.java"):
        if index==0:
            require("foregroundPoll()" in ours and "MouseQueueOwner.next()" in gui,"modal test")
            return ours
        require("Invalid code arm refused" in gui and "beforeOutside" in gui,"R239 mouse quarantine")
        return gui
    if path=="tests/official_189_render_audit.py":
        require("audit_official_source_fields(destination)" in ours and "R259 full JDK javap required" in gui,"original 1.8.9 binary audit")
        return ours+gui
    raise AssertionError("Unexpected conflict path "+path)

def resolve(path,content):
    matches=list(PATTERN.finditer(content))
    require(len(matches)==COUNTS[path],"conflict count "+path)
    output=content
    for i in reversed(range(len(matches))):
        m=matches[i]
        value=resolve_hunk(path,i,*m.groups())
        require(value.endswith("\n"),"line boundary "+path)
        output=output[:m.start()]+value+output[m.end():]
    require("<<<<<<<" not in output and ">>>>>>>" not in output,"residual conflict marker "+path)
    return output

def main():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--root",type=Path,required=True)
    parser.add_argument("--artifact",action="store_true",help="read *.conflict and write *.resolved instead")
    args=parser.parse_args()
    root=args.root.resolve()
    for path in COUNTS:
        suffix=".conflict" if args.artifact else ""
        target=root/(path+suffix)
        require(target.is_file(),"missing conflict file "+str(target))
        raw=target.read_bytes()
        text=raw.decode("utf-8")
        require(text.count("<<<<<<< HEAD")==COUNTS[path],"nonmatching merge provenance "+path)
        output=resolve(path,text)
        dest=root/(path+".resolved") if args.artifact else target
        dest.write_text(output,encoding="utf-8",newline="")
        print("R395_RESOLVED path="+path+" hunks="+str(COUNTS[path])+
              " sha256="+hashlib.sha256(dest.read_bytes()).hexdigest())
    print("R395_ALL_EIGHT_SEMANTIC_CONFLICT_FILES_RESOLVED")

if __name__=="__main__":
    try: main()
    except (OSError,ValueError) as e:
        print("R395_REFUSED: "+str(e),file=sys.stderr)
        sys.exit(1)
