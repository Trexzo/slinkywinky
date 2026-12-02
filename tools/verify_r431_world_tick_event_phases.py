#!/usr/bin/env python3
"""Read-only static check: native world-tick phases vs named source.

The encrypted/original DLL is never executed, loaded, or redistributed.
A cleaned C++ source archive supplies semantic names; original section bytes
supply native ordering. These are different evidence levels.
"""
import argparse
import hashlib
import json
from pathlib import Path
import struct
import zipfile

ORIGINAL_ZIP_SHA = "326efa346905370ed1815aba2247d35666008346dd6858262c38070d0f42aea4"
SOURCE_ZIP_SHA = "c06b4c6033e2d19de86bad8f19127b0a3a68cfc496130233ebc9ff29f4540915"
TEXT_SHA = "35165183210c4f50cde535dc98b806b29ed7efd8fb3da3822f416915559302af"
TEXT_BASE, TEXT_LENGTH = 0x1000, 0x13c346
ANCHORS = {
    0x8120: bytes.fromhex("554156565753"),
    0x8201: bytes.fromhex("c745b010000000"),
    0x8221: bytes.fromhex("e85a020200"),
    0x8229: bytes.fromhex("e892180200"),
    0x822e: bytes.fromhex("c745b011000000"),
    0x823b: bytes.fromhex("e840020200"),
    0x824b: bytes.fromhex("e870c60100"),
    0x8250: bytes.fromhex("c745b012000000"),
    0x825d: bytes.fromhex("e81e020200"),
}
CALLS = {0x8221: 0x28480, 0x8229: 0x29ac0, 0x823b: 0x28480,
         0x824b: 0x248c0, 0x825d: 0x28480}
# The original instructions from update_entities call through event 18:
# immediate event-ID assignment and dispatch, with no exception gate between.
POST_UPDATE = bytes.fromhex("e870c60100c745b0120000004889d94c89f2e81e020200")
SYMBOLS = {
    "fn_8120": "hook_update_entities",
    "fn_248c0": "update_entities",
    "fn_28480": "dispatch_event",
    "fn_29ac0": "request_rotation_reset_if_flagged",
}
SRC_START = 'extern "C" void hook_update_entities('
SRC_END = 'FN(void, set_motion,'
DISPATCH = 'dispatch_event(java_natives_world_module_manager, (Event *)&e);'
ORDER = ("e.type = 0x10;", DISPATCH, "request_rotation_reset_if_flagged(&ctx);",
         "e.type = 0x11;", "update_entities(&jvm, ctx.world);",
         "if ((*env)->ExceptionCheck(env)) {", "e.type = 0x12;")

def require(ok, what):
    if not ok:
        raise ValueError("R431 world-tick phase refused: " + what)

def source_body(source):
    start = source.find(SRC_START)
    require(start >= 0 and source.find(SRC_START, start + len(SRC_START)) < 0,
            "missing or duplicated named-source function")
    end = source.find(SRC_END, start)
    require(end > start, "named-source function boundary")
    return source[start:end]

def verify(text, symbols, cpp, exact=True):
    require(len(text) == TEXT_LENGTH, "original text section length")
    if exact:
        require(hashlib.sha256(text).hexdigest() == TEXT_SHA,
                "original text section hash")
    for addr, code in ANCHORS.items():
        off = addr - TEXT_BASE
        require(text[off:off+len(code)] == code,
                "native opcode " + hex(addr))
    for addr, target in CALLS.items():
        off = addr - TEXT_BASE
        require(text[off] == 0xe8 and
                addr + 5 + struct.unpack_from("<i", text, off + 1)[0] == target,
                "direct relative-call target " + hex(addr))
    require(text[0x824b-TEXT_BASE:0x8262-TEXT_BASE] == POST_UPDATE,
            "post-world-update instruction continuity")
    for key, name in SYMBOLS.items():
        require(symbols.get(key) == name,
                "source-derived function identity " + key)
    body = source_body(cpp)
    pos = 0
    for token in ORDER:
        found = body.find(token, pos)
        require(found >= 0, "source phase token " + token)
        pos = found + len(token)
    require(all(body.count("e.type = " + x + ";") == 1
                for x in ("0x10", "0x11", "0x12")),
            "source event duplication")
    require(body.count(DISPATCH) == 3, "source dispatcher count")
    return {
        "original_candidate_text_sha256": TEXT_SHA,
        "named_0x8120_entrypoint": "hook_update_entities",
        "event16_dispatch_rva": "0x8221",
        "event17_dispatch_rva": "0x823b",
        "world_update_helper_call_rva": "0x824b",
        "world_update_helper_rva": "0x248c0",
        "event18_dispatch_rva": "0x825d",
        "original_candidate_native_phase_order_verified": True,
        "named_source_maps_helper_to_update_entities": True,
        "named_reconstructed_cpp_has_extra_pre_event18_jni_exception_gate": True,
        "original_candidate_has_that_intermediate_gate": False,
        "live_original_minecraft_hook_verified": False,
        "original_standalone_runtime_verified": False,
    }

def synthetic():
    text = bytearray(TEXT_LENGTH)
    for addr, op in ANCHORS.items():
        text[addr-TEXT_BASE:addr-TEXT_BASE+len(op)] = op
    text[0x824b-TEXT_BASE:0x8262-TEXT_BASE] = POST_UPDATE
    src = 'extern "C" void hook_update_entities(JNIEnv* env) {\n' + '\n'.join((
        ORDER[0], DISPATCH, ORDER[2], ORDER[3], DISPATCH,
        ORDER[4], ORDER[5], ORDER[6], DISPATCH
    )) + '\n}\nFN(void, set_motion, ());\n'
    return text, dict(SYMBOLS), src

def selftest():
    text, names, source = synthetic()
    require(verify(text, names, source, exact=False)[
        "original_candidate_native_phase_order_verified"], "baseline")
    negatives = 0
    def reject(t, n, s):
        nonlocal negatives
        try:
            verify(t, n, s, exact=False)
        except ValueError:
            negatives += 1
        else:
            raise AssertionError("forged native-phase evidence accepted")
    for addr in ANCHORS:
        changed = bytearray(text)
        changed[addr-TEXT_BASE] ^= 0x40
        reject(changed, names, source)
    changed = bytearray(text)
    changed[0x8259-TEXT_BASE] ^= 0x10
    reject(changed, names, source)
    for key in SYMBOLS:
        wrong = dict(names)
        wrong[key] = "forged_name"
        reject(text, wrong, source)
    for token in ORDER:
        reject(text, names, source.replace(token, "FORGED", 1))
    reject(text, names, source.replace(SRC_START, "void renamed(", 1))
    reject(text, names, source.replace(SRC_END, "FN(void, replaced,", 1))
    reject(text, names, source + source)
    reject(text[:-1], names, source)
    try:
        verify(text, names, source, exact=True)
    except ValueError:
        negatives += 1
    else:
        raise AssertionError("synthetic section accepted as real binary")
    print("R431_WORLD_TICK_PHASE_%d_NEGATIVE_CONTROLS_PASS" % negatives)

def read_checked_zip(path, sha):
    require(hashlib.sha256(path.read_bytes()).hexdigest() == sha,
            "private reference archive changed")
    return zipfile.ZipFile(path)

def verify_archives(original, reconstruction):
    with read_checked_zip(original, ORIGINAL_ZIP_SHA) as z, \
         read_checked_zip(reconstruction, SOURCE_ZIP_SHA) as src:
        text = z.read("decrypted files/slinky2.decrypted/text.bin")
        symbols = json.loads(src.read("OpenSlinky-main/docs/symbol-map.json"))
        source = src.read(
            "OpenSlinky-main/src/engine/base/java_natives_world.cpp"
        ).decode("utf-8")
    print(json.dumps(verify(text, symbols, source),
                     indent=2, sort_keys=True))
    print("R431_CANDIDATE_NATIVE_WORLD_TICK_STATIC_PASS")

if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    mode = parser.add_mutually_exclusive_group(required=True)
    mode.add_argument("--selftest", action="store_true")
    mode.add_argument("--decrypted-archive", type=Path)
    parser.add_argument("--named-source-archive", type=Path)
    args = parser.parse_args()
    if args.selftest:
        require(args.named_source_archive is None, "unexpected archive in selftest")
        selftest()
    else:
        require(args.named_source_archive is not None, "source archive required")
        verify_archives(args.decrypted_archive, args.named_source_archive)
