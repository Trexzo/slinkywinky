#!/usr/bin/env python3
"""R433: verify candidate event-13 rotation phase after event 18 (static)."""
import argparse
import json
from pathlib import Path
import struct
import verify_r431_world_tick_event_phases as r431

# Exact candidate disassembly. A handled event-13 branch skips its dispatch
# and carries zero flags to the subsequent player-rotation application.
ANCHORS = {
    0x8262: bytes.fromhex('e8191d0200'),
    0x826b: bytes.fromhex('e8201d0200'),
    0x827c: bytes.fromhex('e8efae0100'),
    0x828b: bytes.fromhex('ba0d000000'),
    0x8290: bytes.fromhex('e83b020200'),
    0x8295: bytes.fromhex('84c0'),
    0x8297: bytes.fromhex('740a'),
    0x82a1: bytes.fromhex('eb47'),
    0x82be: bytes.fromhex('c745000d000000'),
    0x82d3: bytes.fromhex('e8a8010200'),
    0x82f3: bytes.fromhex('e8981a0200'),
    0x8305: bytes.fromhex('e846160200'),
}
CALLS = {0x8262:0x29f80, 0x826b:0x29f90, 0x827c:0x23170,
         0x8290:0x284d0, 0x82d3:0x28480,
         0x82f3:0x29d90, 0x8305:0x29950}
NAMED = {'fn_29f80':'is_silent_rotation_active',
         'fn_29f90':'get_silent_rotation',
         'fn_23170':'get_entity_rotation',
         'fn_284d0':'is_event_handled',
         'fn_29d90':'apply_player_rotation',
         'fn_29950':'set_rotation_active'}
TOKENS = (
    'Rot rotation = is_silent_rotation_active() ? get_silent_rotation() :',
    'get_entity_rotation(&jvm, player);',
    'if (is_event_handled(java_natives_world_module_manager, 0xd)) {',
    'm.type = 0xd;',
    'dispatch_event(java_natives_world_module_manager, (Event *)&m);',
    'apply_player_rotation(&ctx, a, b, d, rotation);',
    'set_rotation_active(&jvm, player, true);',
)

def check(ok, reason):
    if not ok:
        raise ValueError('R433 post-world rotation phase refused: '+reason)

def method_body(source):
    start=source.find(r431.SRC_START)
    check(start>=0, 'named world hook missing')
    opening=source.find('{',start)
    check(opening>=0, 'named world hook body missing')
    depth=0
    for pos in range(opening,len(source)):
        if source[pos]=='{':
            depth+=1
        elif source[pos]=='}':
            depth-=1
            if depth==0:
                return source[opening+1:pos]
    raise ValueError('R433 unclosed world hook body')

def verify(text, symbols, cpp, exact=True):
    r431.verify(text,symbols,cpp,exact=exact)
    for rva,opcodes in ANCHORS.items():
        off=rva-r431.TEXT_BASE
        check(text[off:off+len(opcodes)]==opcodes,'native opcode '+hex(rva))
    for rva,target in CALLS.items():
        off=rva-r431.TEXT_BASE
        found=rva+5+struct.unpack_from('<i',text,off+1)[0]
        check(text[off]==0xe8 and found==target,'native call target '+hex(rva))
    check(0x8297+2+struct.unpack_from('<b',text,0x8297-r431.TEXT_BASE+1)[0] == 0x82a3,
          'conditional rotation branch target')
    check(0x82a1+2+struct.unpack_from('<b',text,0x82a1-r431.TEXT_BASE+1)[0] == 0x82ea,
          'handled rotation branch must skip event13')
    for key, name in NAMED.items():
        check(symbols.get(key)==name,'source identity '+key)
    body=method_body(cpp)
    pos=body.find('e.type = 0x12;')
    check(pos>=0,'event18 source missing')
    for token in TOKENS:
        found=body.find(token,pos)
        check(found>=0,'rotation source phase token '+token)
        pos=found+len(token)
    check(body.count('m.type = 0xd;')==1 and
          body.count('apply_player_rotation(&ctx, a, b, d, rotation);')==1,
          'source event13 or rotation duplicated')
    return {
        'candidate_event13_gate_rva':'0x8290',
        'candidate_event13_dispatch_rva':'0x82d3',
        'candidate_rotation_apply_rva':'0x82f3',
        'candidate_rotation_active_write_rva':'0x8305',
        'original_event13_dispatch_is_conditional':True,
        'original_handled_branch_skips_event13':True,
        'original_event13_phase_follows_event18':True,
        'named_source_matches_conditional_rotation_sequence':True,
        'live_original_runtime_phase_verified':False,
    }

def synthetic():
    text, names, source=r431.synthetic()
    for rva,data in ANCHORS.items():
        off=rva-r431.TEXT_BASE
        text[off:off+len(data)]=data
    names.update(NAMED)
    # R431's minimal synthetic fixture needs a completed exception
    # branch and a conditional event13 source branch before our body
    # boundary check can identify the enclosing hook braces.
    source=source.replace('e.type = 0x12;', '}\ne.type = 0x12;',1)
    suffix='\n'.join(TOKENS[:3])+'\n} else {\n'+\
           '\n'.join(TOKENS[3:5])+'\n}\n'+\
           '\n'.join(TOKENS[5:])
    source=source.replace(
        '\n}\n'+r431.SRC_END,
        '\n'+suffix+'\n}\n'+r431.SRC_END,1)
    return text,names,source

def selftest():
    text,names,source=synthetic()
    check(verify(text,names,source,exact=False)['original_event13_dispatch_is_conditional'],
          'synthetic baseline')
    failures=0
    def reject(t,n,s,exact=False):
        nonlocal failures
        try:verify(t,n,s,exact=exact)
        except ValueError:failures+=1
        else:raise AssertionError('forged post-event18 phase accepted')
    for rva in ANCHORS:
        mutated=bytearray(text)
        mutated[rva-r431.TEXT_BASE] ^= 0x40
        reject(mutated,names,source)
    for key in NAMED:
        mutated=dict(names)
        mutated[key]='forged'
        reject(text,mutated,source)
    for token in TOKENS:
        reject(text,names,source.replace(token,'FORGED',1))
    reject(text,names,source+'\n'+source)
    shifted=source.replace('\n'+TOKENS[0], '\n}\n'+TOKENS[0],1)
    reject(text,names,shifted)  # source markers outside hook are invalid
    reject(text[:-1],names,source)
    reject(text,names,source,exact=True)
    print('R433_EVENT13_ROTATION_PHASE_%d_NEGATIVE_CONTROLS_PASS' % failures)

def original(original_zip,source_zip):
    with r431.read_checked_zip(original_zip,r431.ORIGINAL_ZIP_SHA) as z, \
         r431.read_checked_zip(source_zip,r431.SOURCE_ZIP_SHA) as src:
        text=z.read('decrypted files/slinky2.decrypted/text.bin')
        names=json.loads(src.read('OpenSlinky-main/docs/symbol-map.json'))
        cpp=src.read('OpenSlinky-main/src/engine/base/java_natives_world.cpp').decode('utf-8')
    print(json.dumps(verify(text,names,cpp),sort_keys=True,indent=2))
    print('R433_EVENT13_POST_WORLD_ROTATION_STATIC_PASS')

if __name__ == '__main__':
    cli=argparse.ArgumentParser(description=__doc__)
    group=cli.add_mutually_exclusive_group(required=True)
    group.add_argument('--selftest',action='store_true')
    group.add_argument('--decrypted-archive',type=Path)
    cli.add_argument('--named-source-archive',type=Path)
    args=cli.parse_args()
    if args.selftest:
        selftest()
    else:
        check(args.named_source_archive is not None,'named archive required')
        original(args.decrypted_archive,args.named_source_archive)
