#!/usr/bin/env python3
"""Read-only static event-18 dispatcher check for a user-owned candidate DLL.
No original binary is loaded, run, injected, or redistributed.
"""
import argparse
import hashlib
import json
from pathlib import Path
import struct
import zipfile

TEXT_SHA = "35165183210c4f50cde535dc98b806b29ed7efd8fb3da3822f416915559302af"
DATA_SHA = "8aee98d473f5092686ea3ed080828bbb02500e4bbd8d89130a3ce7751176dea5"
TEXT_RVA, DATA_RVA = 0x1000, 0x2e5000
MODULE_RVA, IMAGE_BASE = 0x2f3860, 0x180000000
EVENT_ID, EVENT_BASE, EVENT_STRIDE = 18, 0x48, 0x10
CALLBACK_RVA = 0x44940
SLOT_OFFSET = EVENT_BASE + EVENT_ID * EVENT_STRIDE

# Short instruction anchors disassembled from the exact candidate section.
ANCHORS = {
    0x2808e: bytes.fromhex("8b5110"),
    0x28091: bytes.fromhex("48c1e204"),
    0x280a4: bytes.fromhex("48837c114800"),
    0x2848c: bytes.fromhex("8b02"),
    0x2848e: bytes.fromhex("488bbcc110020000"),
    0x284b0: bytes.fromhex("4889f1"),
    0x284b3: bytes.fromhex("ffd0"),
    0x286ab: bytes.fromhex("4883f91b"),
    0x286be: bytes.fromhex("49c1e204"),
    0x286f0: bytes.fromhex("41807b1401"),
    0x286f7: bytes.fromhex("4f8b541348"),
    0x28737: bytes.fromhex("4f8b741648"),
    0x2894b: bytes.fromhex("4883f91b"),
    0x2895e: bytes.fromhex("49c1e004"),
    0x28995: bytes.fromhex("4f8b440148"),
    0x28920: bytes.fromhex("4889f9"),
    0x28923: bytes.fromhex("ffd0"),
    0x8201: bytes.fromhex("c745b010000000"),  # original event 16 producer
    0x8221: bytes.fromhex("e85a020200"),      # generic dispatch event 16
    0x8229: bytes.fromhex("e892180200"),      # intervening stage
    0x822e: bytes.fromhex("c745b011000000"),  # original event 17 producer
    0x823b: bytes.fromhex("e840020200"),      # generic dispatch event 17
    0x824b: bytes.fromhex("e870c60100"),      # native stage before event 18
    0x8250: bytes.fromhex("c745b012000000"),  # original event 18 producer
    0x825d: bytes.fromhex("e81e020200"),      # generic dispatch event 18
}

def require(ok, reason):
    if not ok:
        raise ValueError("R423 candidate dispatcher refused: " + reason)

def verify(text, data, exact=True):
    require(SLOT_OFFSET == 0x168, "event 18 slot arithmetic changed")
    require(len(text) == 0x13c346 and len(data) == 0x21608,
            "decrypted section lengths changed")
    if exact:
        require(hashlib.sha256(text).hexdigest() == TEXT_SHA,
                "original candidate .text SHA changed")
        require(hashlib.sha256(data).hexdigest() == DATA_SHA,
                "original candidate .data SHA changed")
    for rva, opcode in ANCHORS.items():
        at = rva - TEXT_RVA
        require(text[at:at+len(opcode)] == opcode,
                "native dispatcher opcode drift at " + hex(rva))
    desc = MODULE_RVA - DATA_RVA
    require(struct.unpack_from("<Q", data, desc)[0] == IMAGE_BASE + 0x154c76,
            "Anti Debuff descriptor name pointer changed")
    require(data[desc+0x10] == 2, "Anti Debuff category changed")
    require(struct.unpack_from("<Q", data, desc+SLOT_OFFSET)[0]
            == IMAGE_BASE + CALLBACK_RVA,
            "event18 native Anti Debuff callback pointer missing")
    require(struct.unpack_from("<Q", data, desc+SLOT_OFFSET-8)[0] == 0 and
            struct.unpack_from("<Q", data, desc+SLOT_OFFSET+8)[0] == 0,
            "adjacent event18 descriptor slot changed")
    return {
        "event_id": EVENT_ID,
        "descriptor_rva": hex(MODULE_RVA),
        "event_callback_field_offset": hex(SLOT_OFFSET),
        "native_callback_rva": hex(CALLBACK_RVA),
        "event_id_indexed_invocation_rva": hex(0x28480),
        "event_indexed_callback_collection_rva": hex(0x285d0),
        "candidate_text_sha256": TEXT_SHA,
        "candidate_data_sha256": DATA_SHA,
        "source_binary_static_routing_verified": True,
        "candidate_native_event_16_17_18_producer_sequence_verified": True,
        "candidate_event18_producer_rva": hex(0x8250),
        "candidate_event18_dispatch_call_rva": hex(0x825d),
        "original_java_event18_producer_and_tick_phase_verified": False,
        "standalone_injector_verified": False,
    }

def selftest():
    text = bytearray(0x13c346)
    data = bytearray(0x21608)
    for addr, op in ANCHORS.items():
        text[addr-TEXT_RVA:addr-TEXT_RVA+len(op)] = op
    at = MODULE_RVA-DATA_RVA
    struct.pack_into("<Q", data, at, IMAGE_BASE+0x154c76)
    data[at+0x10] = 2
    struct.pack_into("<Q", data, at+SLOT_OFFSET, IMAGE_BASE+CALLBACK_RVA)
    require(verify(text, data, exact=False)["source_binary_static_routing_verified"],
            "synthetic fixture rejected")
    controls = 0
    for addr in ANCHORS:
        changed = bytearray(text)
        changed[addr-TEXT_RVA] ^= 0x40
        try: verify(changed, data, exact=False)
        except ValueError: controls += 1
        else: raise AssertionError("altered opcode accepted at "+hex(addr))
    for offset in (0, 0x10, SLOT_OFFSET, SLOT_OFFSET-8, SLOT_OFFSET+8):
        changed = bytearray(data)
        changed[at+offset] ^= 0x40
        try: verify(text, changed, exact=False)
        except ValueError: controls += 1
        else: raise AssertionError("altered descriptor accepted at "+hex(offset))
    for t, d in ((text[:-1], data), (text, data[:-1])):
        try: verify(t, d, exact=False)
        except ValueError: controls += 1
        else: raise AssertionError("truncated section accepted")
    try: verify(text, data, exact=True)
    except ValueError: controls += 1
    else: raise AssertionError("synthetic section accepted as original")
    print("R423_NATIVE_DISPATCH_PARSER_"+str(controls)+"_NEGATIVE_CONTROLS_PASS")

if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    args = parser.add_mutually_exclusive_group(required=True)
    args.add_argument("--archive", type=Path)
    args.add_argument("--selftest", action="store_true")
    parsed = parser.parse_args()
    if parsed.selftest:
        selftest()
    else:
        with zipfile.ZipFile(parsed.archive) as z:
            code = z.read("decrypted files/slinky2.decrypted/text.bin")
            data = z.read("decrypted files/slinky2.decrypted/data.bin")
        print(json.dumps(verify(code, data), indent=2, sort_keys=True))
        print("R423_CANDIDATE_EVENT18_NATIVE_DISPATCH_STATIC_PASS")
