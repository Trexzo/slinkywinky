#!/usr/bin/env python3
"""R422 read-only provenance verifier for the user-supplied Slinky archives.

Usage:
  python verify_r422_original_anti_debuff.py 'decrypted files.zip' \
      'OpenSlinky-main.zip' 'slinky-main.zip'

Never loads/injects/executes the archived DLL or its scripts. The source archives
are UNTRUSTED CANDIDATES, not independently authenticated official releases.
"""
import argparse
import hashlib
import json
from pathlib import Path
import re
import struct
import zipfile

PACKED_SHA = '0809dc167275816e803362318b8679ea0be393f1b39cc94f90c68722544cd441'
TEXT_SHA = '35165183210c4f50cde535dc98b806b29ed7efd8fb3da3822f416915559302af'
RDATA_SHA = '61eaa6bad74fd5cf0d374198506ec4f87fa042b5cf673e37ae01e87eb336706a'
CALLBACK_SHA = '987cdc72e43ad6e046e8e9db32f6a0a4a63baa9bcecbe47a200b796a09860ae9'
MODULE_RVA = 0x2F3860
CALLBACK_RVA = 0x44940
CALLBACK_OFFSET = 0x168
CALLBACK_LENGTH = 0x7C
JVM_IMAGE_BASE = 0x180000000


def require(condition, what):
    if not condition:
        raise ValueError('R422 candidate source refused: ' + what)


def digest(data):
    return hashlib.sha256(data).hexdigest()


def pe_sections(blob):
    require(blob[:2] == b'MZ', 'missing DOS signature')
    pe = struct.unpack_from('<I', blob, 0x3C)[0]
    require(blob[pe:pe+4] == b'PE\x00\x00', 'missing PE signature')
    number, opt_size = struct.unpack_from('<HH', blob, pe+6)[0], struct.unpack_from('<H', blob, pe+20)[0]
    opt = pe+24
    require(struct.unpack_from('<H', blob, opt)[0] == 0x20B, 'not x64 PE32+')
    base = struct.unpack_from('<Q', blob, opt+24)[0]
    require(number > 0 and number <= 16 and base == JVM_IMAGE_BASE, 'PE image base/sections changed')
    result = {}
    for i in range(number):
        at = opt+opt_size+40*i
        name = blob[at:at+8].split(b'\x00',1)[0].decode('ascii','strict')
        vsize,rva,rawlen,raw = struct.unpack_from('<IIII', blob, at+8)
        require(raw+rawlen<=len(blob), 'PE section extends past file')
        result[name] = (rva,vsize,raw,rawlen)
    require('.text' in result and '.rdata' in result and '.data' in result,
            'missing PE sections')
    return result


def rva_slice(blob, sections, at, n):
    require(n >= 0 and n <= 0x2000000, 'unbounded RVA access')
    for name,(rva,vsize,raw,rawlen) in sections.items():
        if rva <= at and at+n <= rva+rawlen:
            return blob[raw+at-rva:raw+at-rva+n]
    raise ValueError('R422 candidate RVA not file-backed: ' + hex(at))


def u64_at(blob,sections,rva):
    return struct.unpack('<Q',rva_slice(blob,sections,rva,8))[0]


def c_string(blob, sections, addr):
    rel = addr-JVM_IMAGE_BASE
    require(rel>0,'non-image string pointer')
    raw=rva_slice(blob,sections,rel,80)
    return raw.split(b'\x00',1)[0].decode('ascii')


def rel32_target(code,rva,at,op):
    idx=at-rva
    require(idx>=0 and idx+5 <=len(code) and code[idx]==op,
            'original callback transfer opcode changed')
    displacement=struct.unpack_from('<i',code,idx+1)[0]
    return at+5+displacement


def rip_cmp_target(code,rva,at):
    idx=at-rva
    require(idx>=0 and idx+7<=len(code) and
            code[idx:idx+2]==b'\x80\x3d' and code[idx+6]==1,
            'expected native enabled setting comparison absent')
    displacement=struct.unpack_from('<i',code,idx+2)[0]
    return at+7+displacement


def verify_callback(code):
    require(len(code)==CALLBACK_LENGTH and digest(code)==CALLBACK_SHA,
            'callback bytes/length different from original candidate')
    require(rip_cmp_target(code,CALLBACK_RVA,0x4494F)==0x2F3A88,
            'blindness setting reference changed')
    require(rip_cmp_target(code,CALLBACK_RVA,0x44987)==0x2F3AA8,
            'nausea setting reference changed')
    transfers={0x44960:(0xE8,0x27960),0x4496F:(0xE8,0x23C10),
               0x44982:(0xE8,0x279C0),0x4499A:(0xE8,0x23E60),
               0x449AF:(0xE9,0x23E90)}
    for at,(op,target) in transfers.items():
        require(rel32_target(code,CALLBACK_RVA,at,op)==target,
                'original callback transfer target changed at '+hex(at))


def verify(decrypted,old_java,candidate_cpp):
    with zipfile.ZipFile(decrypted) as packed:
        dll=packed.read('decrypted files/slinky.dll')
        text=packed.read('decrypted files/slinky2.decrypted/text.bin')
        rdata=packed.read('decrypted files/slinky2.decrypted/rdata.bin')
        require(digest(dll)==PACKED_SHA, 'decrypted candidate DLL hash changed')
        require(digest(text)==TEXT_SHA, 'decrypted text SHA changed')
        require(digest(rdata)==RDATA_SHA, 'decrypted rdata SHA changed')
        sections=pe_sections(dll)
        t=sections['.text']; rd=sections['.rdata']
        require(rva_slice(dll,sections,t[0],len(text))==text,
                'raw PE text differs from decrypted text')
        require(rva_slice(dll,sections,rd[0],len(rdata))==rdata,
                'raw PE rdata differs from decrypted rdata')
        name=c_string(dll,sections,u64_at(dll,sections,MODULE_RVA))
        description=c_string(dll,sections,u64_at(dll,sections,MODULE_RVA+8))
        require(name=='Anti Debuff' and description=='Removes negative visual effects.',
                'module descriptor identity changed')
        require(rva_slice(dll,sections,MODULE_RVA+16,1)==b'\x02',
                'module Visual category changed')
        callback_ptr=u64_at(dll,sections,MODULE_RVA+CALLBACK_OFFSET)
        require(callback_ptr==JVM_IMAGE_BASE+CALLBACK_RVA,
                'module descriptor no longer points to candidate native callback')
        callback=rva_slice(dll,sections,CALLBACK_RVA,CALLBACK_LENGTH)
        require(callback==text[CALLBACK_RVA-t[0]:CALLBACK_RVA-t[0]+CALLBACK_LENGTH],
                'native callback bytes not in extracted text')
        verify_callback(callback)
        require(rva_slice(dll,sections,0x2F3A88,1)==b'\x01' and
                rva_slice(dll,sections,0x2F3AA8,1)==b'\x01',
                'anti debuff candidate default settings differ')
    with zipfile.ZipFile(old_java) as old:
        hook=old.read('OpenSlinky-main/SlinkyClient/src/main/java/dev/slinky/client/hook/GameHooks.java').decode()
        module=old.read('OpenSlinky-main/SlinkyClient/src/main/java/dev/slinky/module/render/AntiDebuffModule.java').decode()
        require(re.search(r'afterEntities\s*\(\s*World\s+\w+\s*\)',hook) and
                re.search(r'dispatch\(new\s+SemanticEvent\(18\)\)',hook),
                'derivative Java hook does not dispatch semantic event18')
        require('return type == 18;' in module and 'MinecraftFields.setPotionDuration(effect, 0)' in module and
                'timeInPortal = 0.0F' in module and 'prevTimeInPortal = 0.0F' in module,
                'derivative module event18/potion logic differs')
    with zipfile.ZipFile(candidate_cpp) as newer:
        symbols=json.loads(newer.read('slinky-main/docs/symbol-map.json'))
        # The C++ symbol map contains labels for the native RVA; it is a
        # secondary hypothesis, independently grounded by the PE checks.
        require(symbols.get('logic_44940')=='anti_debuff_on_late_tick',
                'secondary native RVA symbol map differs')
        source=newer.read('slinky-main/src/logic/visual/anti_debuff.cpp').decode()
        require('anti_debuff_on_late_tick' in source and
                'java_set_entity_player_sp_time_in_portal' in source,
                'secondary late tick candidate missing')
    return {
        'candidate_dll_sha256':PACKED_SHA,
        'original_candidate_descriptor_rva':hex(MODULE_RVA),
        'descriptor_callback_field_offset':hex(CALLBACK_OFFSET),
        'native_callback_rva':hex(CALLBACK_RVA),
        'native_callback_sha256':CALLBACK_SHA,
        'native_settings_rvas':[hex(0x2F3A88),hex(0x2F3AA8)],
        'native_callback_pointer_and_code_verified':True,
        'derivative_java_after_entities_event18_verified':True,
        'original_runtime_event18_dispatcher_authenticated':False,
        'standalone_injector_authenticated':False,
        'official_release_provenance_authenticated':False,
    }


def selftest():
    # The binary comparison code also has negative controls: corrupting
    # any RVA, branch or setting must fail BEFORE accepting source provenance.
    fake=bytearray(0x7C)
    for case in range(5):
        malformed=bytearray(fake)
        malformed[case]^=0x5A
        try:verify_callback(bytes(malformed))
        except ValueError:pass
        else:raise AssertionError('R422 forged callback accepted')
    try:rip_cmp_target(b'\x90'*0x7C,CALLBACK_RVA,0x4494F)
    except ValueError:pass
    else:raise AssertionError('R422 forged enabled branch accepted')
    try:rel32_target(b'\x90'*0x7C,CALLBACK_RVA,0x44960,0xE8)
    except ValueError:pass
    else:raise AssertionError('R422 forged native call accepted')
    print('R422_STATIC_PROVENANCE_PARSER_7_NEGATIVE_CONTROLS_PASS')

if __name__=='__main__':
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('decrypted',type=Path,nargs='?')
    parser.add_argument('old_java',type=Path,nargs='?')
    parser.add_argument('candidate_cpp',type=Path,nargs='?')
    parser.add_argument('--selftest',action='store_true')
    args=parser.parse_args()
    if args.selftest:
        selftest()
    else:
        if not (args.decrypted and args.old_java and args.candidate_cpp):
            parser.error('provide all three source ZIP archives')
        print(json.dumps(verify(args.decrypted,args.old_java,args.candidate_cpp),indent=2,sort_keys=True))
        print('R422_CANDIDATE_NATIVE_ANTI_DEBUFF_STATIC_PROVENANCE_PASS')