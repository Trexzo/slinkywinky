#!/usr/bin/env python3
"""R432: verify original-candidate native hook pointer table, without running it.

The named source is an independent reconstruction: symbol names are not
original binary debug symbols and do not authenticate a live JVM hook.
"""
import argparse
import hashlib
import json
from pathlib import Path
import struct
import zipfile

IMAGE_BASE = 0x180000000
RDATA_SHA = '61eaa6bad74fd5cf0d374198506ec4f87fa042b5cf673e37ae01e87eb336706a'
RDATA_SIZE = 1727316
TABLE_OFFSET = 0x2b8
TABLE_RVA = 0x13e2b8
END_MARKER = b'Failed to load profile'
HOOKS = (
    (0x7410, 'hook_get_mouse_over'),
    (0x76a0, 'hook_is_display_active_prerender'),
    (0x76f0, 'hook_update_display'),
    (0x7c20, 'hook_post_world_clear_1_7'),
    (0x7c30, 'hook_post_world_clear_1_8'),
    (0x7c40, 'hook_click_mouse'),
    (0x7d70, 'hook_right_click_mouse'),
    (0x7eb0, 'hook_orient_camera'),
    (0x7f70, 'hook_update_active_render_info'),
    (0x8060, 'hook_set_render_x'),
    (0x80c0, 'hook_set_render_y'),
    (0x8120, 'hook_update_entities'),
    (0x8320, 'hook_can_render_name'),
    (0x8350, 'hook_render_player'),
    (0x83b0, 'hook_unload_chunk'),
    (0x8460, 'hook_set_block_1_7'),
    (0x8540, 'hook_set_block_1_8'),
    (0x8610, 'hook_invalidate_chunk'),
    (0x86e0, 'hook_should_clip_ledge'),
    (0x8770, 'hook_move_flying'),
    (0x8980, 'hook_send_packet_1_7'),
    (0x89d0, 'hook_send_packet_1_8'),
    (0x8a20, 'hook_update_controller'),
)

def require(value, message):
    if not value:
        raise ValueError('R432 native hook table refused: ' + message)

def verify(rdata, names, exact=True):
    require(len(rdata) == RDATA_SIZE, 'rdata length')
    if exact:
        require(hashlib.sha256(rdata).hexdigest() == RDATA_SHA, 'rdata hash')
    require(TABLE_RVA - 0x13e000 == TABLE_OFFSET, 'table RVA')
    require(len(HOOKS) == 23 and HOOKS[11] == (0x8120, 'hook_update_entities'),
            'hook inventory cardinality or event hook index')
    require(rdata[TABLE_OFFSET + 8 * len(HOOKS):
                  TABLE_OFFSET + 8 * len(HOOKS) + len(END_MARKER)] == END_MARKER,
            '23-pointer table boundary')
    for i, (rva, canonical) in enumerate(HOOKS):
        found = struct.unpack_from('<Q', rdata, TABLE_OFFSET + i * 8)[0]
        require(found == IMAGE_BASE + rva, 'native pointer index %d' % i)
        require(names.get('fn_%x' % rva) == canonical,
                'named source mismatch for hook index %d' % i)
    return {
        'original_candidate_rdata_sha256': RDATA_SHA,
        'pointer_table_rva': '0x%x' % TABLE_RVA,
        'native_hook_pointer_count': len(HOOKS),
        'update_entities_hook_index_zero_based': 11,
        'update_entities_hook_rva': '0x8120',
        'all_23_hook_pointers_match_named_reconstructed_source': True,
        'original_java_hook_installation_observed': False,
        'live_minecraft_dispatch_proven': False,
    }

def synthetic():
    buffer = bytearray(RDATA_SIZE)
    for i, (rva, _) in enumerate(HOOKS):
        struct.pack_into('<Q', buffer, TABLE_OFFSET + i * 8, IMAGE_BASE + rva)
    end = TABLE_OFFSET + 8 * len(HOOKS)
    buffer[end:end + len(END_MARKER)] = END_MARKER
    return buffer, {'fn_%x' % rva: name for rva, name in HOOKS}

def selftest():
    data, names = synthetic()
    require(verify(data, names, exact=False)['native_hook_pointer_count'] == 23,
            'synthetic baseline')
    controls = 0
    def reject(blob, symbols, exact=False):
        nonlocal controls
        try:
            verify(blob, symbols, exact=exact)
        except ValueError:
            controls += 1
        else:
            raise AssertionError('forged native hook source accepted')
    for i in range(len(HOOKS)):
        changed = bytearray(data)
        changed[TABLE_OFFSET + 8 * i] ^= 0x40
        reject(changed, names)
    for rva, _ in HOOKS:
        changed = dict(names)
        changed['fn_%x' % rva] = 'forged_hook'
        reject(data, changed)
    changed = bytearray(data)
    changed[TABLE_OFFSET + 8 * len(HOOKS)] ^= 0x40
    reject(changed, names)
    reject(data[:-1], names)
    reject(data, names, exact=True)
    print('R432_NATIVE_HOOK_TABLE_%d_NEGATIVE_CONTROLS_PASS' % controls)

def verify_archives(original, reconstruction):
    with zipfile.ZipFile(original) as binary, zipfile.ZipFile(reconstruction) as named:
        rdata = binary.read('decrypted files/slinky2.decrypted/rdata.bin')
        symbols = json.loads(named.read('OpenSlinky-main/docs/symbol-map.json'))
    print(json.dumps(verify(rdata, symbols), indent=2, sort_keys=True))
    print('R432_ORIGINAL_CANDIDATE_NATIVE_HOOK_POINTER_TABLE_STATIC_PASS')

if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    mode = parser.add_mutually_exclusive_group(required=True)
    mode.add_argument('--selftest', action='store_true')
    mode.add_argument('--decrypted-archive', type=Path)
    parser.add_argument('--named-source-archive', type=Path)
    args = parser.parse_args()
    if args.selftest:
        selftest()
    else:
        require(args.named_source_archive is not None, 'named source archive required')
        verify_archives(args.decrypted_archive, args.named_source_archive)
