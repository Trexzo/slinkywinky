"""R357 synthetic ClassFile negative controls (no Minecraft binaries)."""
import struct
import unittest

from original_189_source_fields_audit import (
    audit_entries, audit_original_attack_method, audit_original_network_send,
    audit_original_active_manager, audit_original_combat_packets,
    audit_original_gui_screen_open, describe_original_gui_input_methods,
    audit_pinned_gui_candidate_names,
    audit_original_gui_subclass_abi,
    audit_original_sprint_movement,
    audit_original_sprint_key,
    audit_original_item_use,
    audit_original_left_click_counter,
    class_fields
)


def u2(n):
    return struct.pack(">H", n)


def sample_class(owner, fields, methods=(), method_flags=None,
                 class_flags=0x0021):
    pool = []
    def utf8(s):
        encoded = s.encode("ascii")
        pool.append(bytes([1]) + u2(len(encoded)) + encoded)
        return len(pool)
    def owner_class(name):
        idx = utf8(name)
        pool.append(bytes([7]) + u2(idx))
        return len(pool)
    this = owner_class(owner)
    parent = owner_class("java/lang/Object")
    field_indices = [(utf8(name), utf8(desc)) for name, desc in fields]
    method_indices = [(utf8(name), utf8(desc)) for name, desc in methods]
    code_name = utf8("Code") if methods else 0
    # JVM ClassFile v52, minimal executable method bodies, no native bytes.
    out = bytearray(struct.pack(">IHHH", 0xCAFEBABE, 0, 52, len(pool) + 1))
    out += b"".join(pool)
    out += u2(class_flags) + u2(this) + u2(parent)
    out += u2(0) + u2(len(field_indices))
    for name_idx, desc_idx in field_indices:
        out += u2(0x0002) + u2(name_idx) + u2(desc_idx) + u2(0)
    out += u2(len(method_indices))
    for (name_idx, desc_idx), method in zip(method_indices, methods):
        # Java access modifiers are overridable only in synthetic negatives.
        flags = (method_flags or {}).get(method, 1)
        out += u2(flags) + u2(name_idx) + u2(desc_idx) + u2(1)
        payload = u2(0) + u2(1) + struct.pack(">I", 1) + bytes([0xB1]) + u2(0) + u2(0)
        out += u2(code_name) + struct.pack(">I", len(payload)) + payload
    out += u2(0)
    return bytes(out)


class SourceFieldAuditTest(unittest.TestCase):
    def setUp(self):
        self.items = {
            "pk.class": sample_class("pk", [("W", "I")]),
            "pr.class": sample_class("pr", [("bl", "I"), ("av", "I")]),
            "bex.class": sample_class(
                "bex", [("c", "D"), ("d", "D"), ("e", "D")]
            ),
            "ip.class": sample_class(
                "ip", [("g", "Z"), ("a", "D"), ("b", "D"), ("c", "D")]
            ),
            "bcy.class": sample_class("bcy", [("c", "Lek;")]),
            "in.class": sample_class("in", []),
            "is.class": sample_class("is", [("b", "Lis$a;")]),
            "is$a.class": sample_class("is$a", []),
        }

    def _r520_item_use_fixture(self):
        self.items["wn.class"]=sample_class(
            "wn",[("g","Lzx;")],[("bS","()Z")])
        self.items["zx.class"]=sample_class("zx",[])

    def test_r520_actual_original_item_method_passes(self):
        self._r520_item_use_fixture()
        audit_original_item_use(self.items.__getitem__)

    def test_r520_fake_entity_player_owner_denied(self):
        self._r520_item_use_fixture()
        self.items["wn.class"]=sample_class(
            "not-wn",[("g","Lzx;")],[("bS","()Z")])
        with self.assertRaises(ValueError):
            audit_original_item_use(self.items.__getitem__)

    def test_r520_wrong_item_field_descriptor_denied(self):
        self._r520_item_use_fixture()
        self.items["wn.class"]=sample_class(
            "wn",[("g","Ljava/lang/Object;")],[("bS","()Z")])
        with self.assertRaises(ValueError):
            audit_original_item_use(self.items.__getitem__)

    def test_r520_wrong_item_method_descriptor_denied(self):
        self._r520_item_use_fixture()
        self.items["wn.class"]=sample_class(
            "wn",[("g","Lzx;")],[("bS","()V")])
        with self.assertRaises(ValueError):
            audit_original_item_use(self.items.__getitem__)

    def test_r520_static_item_method_denied(self):
        self._r520_item_use_fixture()
        self.items["wn.class"]=sample_class(
            "wn",[("g","Lzx;")],[("bS","()Z")],
            method_flags={("bS","()Z"):9})
        with self.assertRaises(ValueError):
            audit_original_item_use(self.items.__getitem__)

    def test_r520_fake_item_stack_class_denied(self):
        self._r520_item_use_fixture()
        self.items["zx.class"]=sample_class("not-zx",[])
        with self.assertRaises(ValueError):
            audit_original_item_use(self.items.__getitem__)

    def _r519_sprint_binding_fixture(self):
        self.items["ave.class"]=sample_class(
            "ave",[("t","Lavh;")])
        self.items["avh.class"]=sample_class(
            "avh",[("ae","Lavb;")])
        self.items["avb.class"]=sample_class(
            "avb",[("h","Z"),("d","Ljava/lang/String;")])

    def test_r519_sprint_key_shape_passes(self):
        self._r519_sprint_binding_fixture()
        audit_original_sprint_key(self.items.__getitem__)

    def test_r519_sprint_key_wrong_owner_denied(self):
        self._r519_sprint_binding_fixture()
        self.items["avh.class"]=sample_class(
            "fake-options",[("ae","Lavb;")])
        with self.assertRaises(ValueError):
            audit_original_sprint_key(self.items.__getitem__)

    def test_r519_sprint_key_wrong_game_descriptor_denied(self):
        self._r519_sprint_binding_fixture()
        self.items["ave.class"]=sample_class(
            "ave",[("t","Ljava/lang/Object;")])
        with self.assertRaises(ValueError):
            audit_original_sprint_key(self.items.__getitem__)

    def test_r519_sprint_key_wrong_binding_descriptor_denied(self):
        self._r519_sprint_binding_fixture()
        self.items["avh.class"]=sample_class(
            "avh",[("ae","Lother;")])
        with self.assertRaises(ValueError):
            audit_original_sprint_key(self.items.__getitem__)

    def test_r519_sprint_key_wrong_pressed_type_denied(self):
        self._r519_sprint_binding_fixture()
        self.items["avb.class"]=sample_class(
            "avb",[("h","I"),("d","Ljava/lang/String;")])
        with self.assertRaises(ValueError):
            audit_original_sprint_key(self.items.__getitem__)

    def test_r519_sprint_key_no_identity_label_denied(self):
        self._r519_sprint_binding_fixture()
        self.items["avb.class"]=sample_class(
            "avb",[("h","Z")])
        with self.assertRaises(ValueError):
            audit_original_sprint_key(self.items.__getitem__)

    def test_r518_original_movement_shape_passes(self):
        self.items["bew.class"]=sample_class(
            "bew",[("b","Lbeu;")])
        self.items["beu.class"]=sample_class(
            "beu",[("a","F"),("b","F")])
        audit_original_sprint_movement(self.items.__getitem__)

    def test_r518_movement_wrong_owner_refused(self):
        self.items["bew.class"]=sample_class(
            "not-bew",[("b","Lbeu;")])
        self.items["beu.class"]=sample_class(
            "beu",[("a","F"),("b","F")])
        with self.assertRaises(ValueError):
            audit_original_sprint_movement(self.items.__getitem__)

    def test_r518_movement_wrong_player_descriptor_refused(self):
        self.items["bew.class"]=sample_class(
            "bew",[("b","Ljava/lang/Object;")])
        self.items["beu.class"]=sample_class(
            "beu",[("a","F"),("b","F")])
        with self.assertRaises(ValueError):
            audit_original_sprint_movement(self.items.__getitem__)

    def test_r518_movement_wrong_float_descriptor_refused(self):
        self.items["bew.class"]=sample_class(
            "bew",[("b","Lbeu;")])
        self.items["beu.class"]=sample_class(
            "beu",[("a","F"),("b","D")])
        with self.assertRaises(ValueError):
            audit_original_sprint_movement(self.items.__getitem__)

    def test_r518_movement_missing_field_refused(self):
        self.items["bew.class"]=sample_class(
            "bew",[("b","Lbeu;")])
        self.items["beu.class"]=sample_class(
            "beu",[("a","F")])
        with self.assertRaises(ValueError):
            audit_original_sprint_movement(self.items.__getitem__)

    def test_original_combat_packet_classes(self):
        audit_original_combat_packets(self.items.__getitem__)

    def test_original_wrong_use_entity_class(self):
        self.items["in.class"]=sample_class("im", [])
        with self.assertRaises(ValueError):
            audit_original_combat_packets(self.items.__getitem__)

    def test_original_wrong_entity_action_enum_descriptor(self):
        self.items["is.class"]=sample_class("is",[("b","I")])
        with self.assertRaises(ValueError):
            audit_original_combat_packets(self.items.__getitem__)

    def test_original_missing_entity_action_enum(self):
        del self.items["is$a.class"]
        with self.assertRaises(KeyError):
            audit_original_combat_packets(self.items.__getitem__)


    def test_original_gui_screen_open_static_mapping(self):
        self.items["ave.class"] = sample_class(
            "ave", [("m", "Laxu;")],
            [("A", "()Lave;"), ("a", "(Laxu;)V")],
            method_flags={("A", "()Lave;"): 9})
        self.items["axu.class"] = sample_class("axu", [])
        # The fixture classfile builder emits public *instance* methods.
        # Its getter must be STATIC like the independently audited A().
        audit_original_gui_screen_open(self.items.__getitem__)

    def test_original_gui_screen_missing_opener_denied(self):
        self.items["ave.class"] = sample_class(
            "ave", [("m", "Laxu;")], [("A", "()Lave;")])
        self.items["axu.class"] = sample_class("axu", [])
        with self.assertRaises(ValueError):
            audit_original_gui_screen_open(self.items.__getitem__)

    def test_original_gui_screen_wrong_field_denied(self):
        self.items["ave.class"] = sample_class(
            "ave", [("m", "Laxy;")],
            [("A", "()Lave;"), ("a", "(Laxu;)V")],
            method_flags={("A", "()Lave;"): 9})
        self.items["axu.class"] = sample_class("axu", [])
        with self.assertRaises(ValueError):
            audit_original_gui_screen_open(self.items.__getitem__)

    def test_original_gui_screen_wrong_opener_descriptor_denied(self):
        self.items["ave.class"] = sample_class(
            "ave", [("m", "Laxu;")],
            [("A", "()Lave;"), ("a", "(Laxu;)Z")],
            method_flags={("A", "()Lave;"): 9})
        self.items["axu.class"] = sample_class("axu", [])
        with self.assertRaises(ValueError):
            audit_original_gui_screen_open(self.items.__getitem__)

    def test_original_gui_screen_wrong_getter_owner_denied(self):
        self.items["ave.class"] = sample_class(
            "not-ave", [("m", "Laxu;")],
            [("A", "()Lave;"), ("a", "(Laxu;)V")],
            method_flags={("A", "()Lave;"): 9})
        self.items["axu.class"] = sample_class("axu", [])
        with self.assertRaises(ValueError):
            audit_original_gui_screen_open(self.items.__getitem__)

    def test_original_gui_screen_wrong_getter_flags_denied(self):
        self.items["ave.class"] = sample_class(
            "ave", [("m", "Laxu;")],
            [("A", "()Lave;"), ("a", "(Laxu;)V")])
        self.items["axu.class"] = sample_class("axu", [])
        # Public instance A() is not an authoritative Minecraft singleton.
        with self.assertRaises(ValueError):
            audit_original_gui_screen_open(self.items.__getitem__)

    def test_original_gui_screen_static_opener_denied(self):
        self.items["ave.class"] = sample_class(
            "ave", [("m", "Laxu;")],
            [("A", "()Lave;"), ("a", "(Laxu;)V")],
            method_flags={("A", "()Lave;"): 9, ("a", "(Laxu;)V"): 9})
        self.items["axu.class"] = sample_class("axu", [])
        with self.assertRaises(ValueError):
            audit_original_gui_screen_open(self.items.__getitem__)

    def test_original_gui_screen_wrong_screen_class_denied(self):
        self.items["ave.class"] = sample_class(
            "ave", [("m", "Laxu;")],
            [("A", "()Lave;"), ("a", "(Laxu;)V")],
            method_flags={("A", "()Lave;"): 9})
        self.items["axu.class"] = sample_class("non-axu", [])
        with self.assertRaises(ValueError):
            audit_original_gui_screen_open(self.items.__getitem__)



    def _r501_screen(self, ctor=("<init>", "()V"),
                     ctor_flags=1, class_flags=0x0421, method_flags=None):
        methods = [ctor, ("a", "(IIF)V"), ("a", "(III)V"),
                   ("b", "(III)V"), ("a", "(CI)V")]
        access = dict(method_flags or {})
        access[ctor] = ctor_flags
        self.items["axu.class"] = sample_class(
            "axu", [], methods, method_flags=access,
            class_flags=class_flags)

    def test_original_gui_subclass_default_constructor_admitted(self):
        self._r501_screen()
        actual = audit_original_gui_subclass_abi(self.items.__getitem__)
        self.assertEqual(actual["virtual_methods"], 4)
        self.assertEqual(actual["constructor_flags"], 1)
        self.assertEqual(len(actual["screen_sha256"]), 64)

    def test_original_gui_subclass_missing_noarg_constructor_denied(self):
        self._r501_screen(ctor=("<init>", "(I)V"))
        with self.assertRaises(ValueError):
            audit_original_gui_subclass_abi(self.items.__getitem__)

    def test_original_gui_subclass_private_constructor_denied(self):
        self._r501_screen(ctor_flags=2)
        with self.assertRaises(ValueError):
            audit_original_gui_subclass_abi(self.items.__getitem__)

    def test_original_gui_subclass_wrong_modifier_owner_denied(self):
        for class_flags in (0x0031, 0x0021, 0x0221):
            with self.subTest(class_flags=class_flags):
                self._r501_screen(class_flags=class_flags)
                with self.assertRaises(ValueError):
                    audit_original_gui_subclass_abi(self.items.__getitem__)

    def test_original_gui_subclass_unimplemented_abstract_method_denied(self):
        self.items["axu.class"] = sample_class(
            "axu", [],
            [("<init>", "()V"), ("a", "(IIF)V"), ("a", "(III)V"),
             ("b", "(III)V"), ("a", "(CI)V"), ("missing", "()V")],
            method_flags={("missing", "()V"): 0x0401},
            class_flags=0x0421)
        with self.assertRaises(ValueError):
            audit_original_gui_subclass_abi(self.items.__getitem__)

    def test_original_gui_subclass_final_input_method_denied(self):
        self._r501_screen(method_flags={("b", "(III)V"): 0x0011})
        with self.assertRaises(ValueError):
            audit_original_gui_subclass_abi(self.items.__getitem__)

    def test_original_gui_subclass_wrong_owner_denied(self):
        self._r501_screen()
        self.items["axu.class"] = sample_class(
            "not-axu", [], [("<init>", "()V"),
            ("a", "(IIF)V"), ("a", "(III)V"),
            ("b", "(III)V"), ("a", "(CI)V")])
        with self.assertRaises(ValueError):
            audit_original_gui_subclass_abi(self.items.__getitem__)

    def test_original_gui_input_callback_descriptors_inventory(self):
        self.items["axu.class"] = sample_class(
            "axu", [], [("a", "(IIF)V"), ("b", "(III)V"), ("c", "(CI)V")])
        self.assertEqual(
            describe_original_gui_input_methods(self.items.__getitem__),
            {"draw": ("a",), "mouse": ("b",), "keyboard": ("c",)}
        )

    def test_original_gui_input_no_mouse_candidate_denied(self):
        self.items["axu.class"] = sample_class(
            "axu", [], [("a", "(IIF)V"), ("c", "(CI)V")])
        with self.assertRaises(ValueError):
            describe_original_gui_input_methods(self.items.__getitem__)

    def test_original_gui_input_no_keyboard_candidate_denied(self):
        self.items["axu.class"] = sample_class(
            "axu", [], [("a", "(IIF)V"), ("b", "(III)V")])
        with self.assertRaises(ValueError):
            describe_original_gui_input_methods(self.items.__getitem__)

    def test_original_gui_input_no_draw_candidate_denied(self):
        self.items["axu.class"] = sample_class(
            "axu", [], [("b", "(III)V"), ("c", "(CI)V")])
        with self.assertRaises(ValueError):
            describe_original_gui_input_methods(self.items.__getitem__)

    def test_original_gui_input_static_only_candidate_denied(self):
        self.items["axu.class"] = sample_class(
            "axu", [], [("a", "(IIF)V"), ("b", "(III)V"), ("c", "(CI)V")],
            method_flags={("c", "(CI)V"): 9})
        with self.assertRaises(ValueError):
            describe_original_gui_input_methods(self.items.__getitem__)

    def test_original_gui_input_final_only_candidate_denied(self):
        self.items["axu.class"] = sample_class(
            "axu", [], [("a", "(IIF)V"), ("b", "(III)V"), ("c", "(CI)V")],
            method_flags={("c", "(CI)V"): 0x0011})
        with self.assertRaises(ValueError):
            describe_original_gui_input_methods(self.items.__getitem__)

    def test_original_gui_input_private_only_candidate_denied(self):
        self.items["axu.class"] = sample_class(
            "axu", [], [("a", "(IIF)V"), ("b", "(III)V"), ("c", "(CI)V")],
            method_flags={("c", "(CI)V"): 0x0002})
        with self.assertRaises(ValueError):
            describe_original_gui_input_methods(self.items.__getitem__)

    def test_original_gui_input_package_private_only_denied(self):
        self.items["axu.class"] = sample_class(
            "axu", [], [("a", "(IIF)V"), ("b", "(III)V"), ("c", "(CI)V")],
            method_flags={("c", "(CI)V"): 0x0000})
        with self.assertRaises(ValueError):
            describe_original_gui_input_methods(self.items.__getitem__)

    def test_original_gui_input_wrong_owner_denied(self):
        self.items["axu.class"] = sample_class(
            "not-axu", [], [("a", "(IIF)V"), ("b", "(III)V"), ("c", "(CI)V")])
        with self.assertRaises(ValueError):
            describe_original_gui_input_methods(self.items.__getitem__)

    def test_original_gui_input_candidate_order_independent(self):
        self.items["axu.class"] = sample_class(
            "axu", [], [("z", "(III)V"), ("a", "(IIF)V"),
                        ("c", "(CI)V"), ("b", "(III)V")])
        actual = describe_original_gui_input_methods(self.items.__getitem__)
        self.assertEqual(actual["mouse"], ("b", "z"))

    def test_exact_original_gui_callback_source_candidates(self):
        self.items["axu.class"] = sample_class(
            "axu", [],
            [("a", "(IIF)V"), ("a", "(III)V"),
             ("b", "(III)V"), ("a", "(CI)V")])
        self.assertEqual(audit_pinned_gui_candidate_names(
            self.items.__getitem__), {
                "draw": ("a",), "mouse": ("a", "b"),
                "keyboard": ("a",)})

    def test_original_gui_mouse_second_candidate_missing_denied(self):
        self.items["axu.class"] = sample_class(
            "axu", [],
            [("a", "(IIF)V"), ("a", "(III)V"), ("a", "(CI)V")])
        with self.assertRaises(ValueError):
            audit_pinned_gui_candidate_names(self.items.__getitem__)

    def test_original_gui_unexpected_third_mouse_candidate_denied(self):
        self.items["axu.class"] = sample_class(
            "axu", [],
            [("a", "(IIF)V"), ("a", "(III)V"),
             ("b", "(III)V"), ("z", "(III)V"), ("a", "(CI)V")])
        with self.assertRaises(ValueError):
            audit_pinned_gui_candidate_names(self.items.__getitem__)

    def test_original_active_network_manager(self):
        self.items["ave.class"] = sample_class("ave", [], [("u", "()Lbcy;")])
        self.items["ek.class"] = sample_class("ek", [])
        audit_original_active_manager(self.items.__getitem__)

    def test_original_wrong_network_manager_accessor(self):
        self.items["ave.class"] = sample_class("ave", [], [("u", "()Lbjb;")])
        self.items["ek.class"] = sample_class("ek", [])
        with self.assertRaises(ValueError):
            audit_original_active_manager(self.items.__getitem__)

    def test_original_wrong_nethandler_manager_field(self):
        self.items["ave.class"] = sample_class("ave", [], [("u", "()Lbcy;")])
        self.items["bcy.class"] = sample_class("bcy", [("c", "Lej;")])
        self.items["ek.class"] = sample_class("ek", [])
        with self.assertRaises(ValueError):
            audit_original_active_manager(self.items.__getitem__)

    def test_original_network_send_mapping(self):
        self.items["ek.class"] = sample_class("ek", [], [("a", "(Lff;)V")])
        self.items["ff.class"] = sample_class("ff", [])
        sha=audit_original_network_send(self.items.__getitem__)
        self.assertEqual(len(sha),64)
        self.assertTrue(all(c in "0123456789abcdef" for c in sha))

    def test_original_network_send_wrong_packet_signature(self):
        self.items["ek.class"] = sample_class("ek", [], [("a", "(Lft;)V")])
        self.items["ff.class"] = sample_class("ff", [])
        with self.assertRaises(ValueError):
            audit_original_network_send(self.items.__getitem__)

    def test_original_network_send_wrong_class_owner(self):
        self.items["ek.class"] = sample_class("ej", [], [("a", "(Lff;)V")])
        self.items["ff.class"] = sample_class("ff", [])
        with self.assertRaises(ValueError):
            audit_original_network_send(self.items.__getitem__)

    def test_original_network_send_wrong_packet_class(self):
        self.items["ek.class"] = sample_class("ek", [], [("a", "(Lff;)V")])
        self.items["ff.class"] = sample_class("ft", [])
        with self.assertRaises(ValueError):
            audit_original_network_send(self.items.__getitem__)

    def _r1083_left_click_fixture(self):
        self.items["ave.class"]=sample_class(
            "ave",[("ag","I"),("f","Lbdb;"),("h","Lbew;"),("m","Laxu;")],
            [("A","()Lave;"),("s","()V"),("aw","()V")],
            method_flags={("A","()Lave;"):0x0009})
        for owner in ("bdb","bew","axu"):
            self.items[owner+".class"]=sample_class(owner,[])

    def test_r1083_pinned_original_left_click_shape(self):
        self._r1083_left_click_fixture()
        audit_original_left_click_counter(self.items.__getitem__)

    def test_r1083_wrong_counter_descriptor_denied(self):
        self._r1083_left_click_fixture()
        self.items["ave.class"]=sample_class(
            "ave",[("ag","J"),("f","Lbdb;"),("h","Lbew;"),("m","Laxu;")],
            [("A","()Lave;"),("s","()V"),("aw","()V")],
            method_flags={("A","()Lave;"):9})
        with self.assertRaises(ValueError):
            audit_original_left_click_counter(self.items.__getitem__)

    def test_r1083_missing_counter_denied(self):
        self._r1083_left_click_fixture()
        self.items["ave.class"]=sample_class(
            "ave",[("f","Lbdb;"),("h","Lbew;"),("m","Laxu;")],
            [("A","()Lave;"),("s","()V"),("aw","()V")],
            method_flags={("A","()Lave;"):9})
        with self.assertRaises(ValueError):
            audit_original_left_click_counter(self.items.__getitem__)

    def test_r1083_wrong_vanilla_world_owner_denied(self):
        self._r1083_left_click_fixture()
        self.items["bdb.class"]=sample_class("fakeWorld",[])
        with self.assertRaises(ValueError):
            audit_original_left_click_counter(self.items.__getitem__)

    def test_r1083_mcp_field_alias_cannot_replace_obfuscated(self):
        self._r1083_left_click_fixture()
        self.items["ave.class"]=sample_class(
            "ave",[("leftClickCounter","I"),("f","Lbdb;"),
                   ("h","Lbew;"),("m","Laxu;")],
            [("A","()Lave;"),("s","()V"),("aw","()V")],
            method_flags={("A","()Lave;"):9})
        with self.assertRaises(ValueError):
            audit_original_left_click_counter(self.items.__getitem__)

    def test_r1083_wrong_original_tick_denied(self):
        self._r1083_left_click_fixture()
        self.items["ave.class"]=sample_class(
            "ave",[("ag","I"),("f","Lbdb;"),("h","Lbew;"),("m","Laxu;")],
            [("A","()Lave;"),("badTick","()V"),("aw","()V")],
            method_flags={("A","()Lave;"):9})
        with self.assertRaises(ValueError):
            audit_original_left_click_counter(self.items.__getitem__)

    def test_r1083_nonstatic_original_singleton_denied(self):
        self._r1083_left_click_fixture()
        self.items["ave.class"]=sample_class(
            "ave",[("ag","I"),("f","Lbdb;"),("h","Lbew;"),("m","Laxu;")],
            [("A","()Lave;"),("s","()V"),("aw","()V")])
        with self.assertRaises(ValueError):
            audit_original_left_click_counter(self.items.__getitem__)

    def test_original_click_mouse_mapping(self):
        self.items["ave.class"] = sample_class("ave", [], [("s", "()V"), ("aw", "()V")])
        audit_original_attack_method(self.items.__getitem__)

    def test_wrong_click_mapping_rejected(self):
        self.items["ave.class"] = sample_class("ave", [], [("s", "()V"), ("al", "()V")])
        with self.assertRaises(ValueError):
            audit_original_attack_method(self.items.__getitem__)

    def test_wrong_click_descriptor_rejected(self):
        self.items["ave.class"] = sample_class("ave", [], [("s", "()V"), ("aw", "(I)V")])
        with self.assertRaises(ValueError):
            audit_original_attack_method(self.items.__getitem__)

    def test_missing_original_tick_rejected(self):
        self.items["ave.class"] = sample_class("ave", [], [("aw", "()V")])
        with self.assertRaises(ValueError):
            audit_original_attack_method(self.items.__getitem__)

    def test_wrong_click_owner_rejected(self):
        self.items["ave.class"] = sample_class("client", [], [("s", "()V"), ("aw", "()V")])
        with self.assertRaises(ValueError):
            audit_original_attack_method(self.items.__getitem__)

    def test_exact_obfuscated_owners_and_types(self):
        audit_entries(self.items.__getitem__)

    def test_original_no_hurt_cam_wrong_field_type(self):
        self.items["pr.class"] = sample_class(
            "pr", [("bl", "I"), ("av", "J")])
        with self.assertRaises(ValueError):
            audit_entries(self.items.__getitem__)

    def test_original_no_hurt_cam_missing_field(self):
        self.items["pr.class"] = sample_class("pr", [("bl", "I")])
        with self.assertRaises(ValueError):
            audit_entries(self.items.__getitem__)

    def test_original_movement_packet_moving_type_rejected(self):
        self.items["ip.class"] = sample_class(
            "ip", [("g", "I"), ("a", "D"), ("b", "D"), ("c", "D")]
        )
        with self.assertRaises(ValueError):
            audit_entries(self.items.__getitem__)

    def test_original_movement_packet_position_type_rejected(self):
        self.items["ip.class"] = sample_class(
            "ip", [("g", "Z"), ("a", "D"), ("b", "D"), ("c", "F")]
        )
        with self.assertRaises(ValueError):
            audit_entries(self.items.__getitem__)

    def test_original_entity_tick_type_rejected(self):
        self.items["pk.class"] = sample_class("pk", [("W", "J")])
        with self.assertRaises(ValueError):
            audit_entries(self.items.__getitem__)

    def test_original_entity_tick_missing_rejected(self):
        self.items["pk.class"] = sample_class("pk", [("S", "I")])
        with self.assertRaises(ValueError):
            audit_entries(self.items.__getitem__)

    def test_wrong_primitive_type_rejected(self):
        self.items["bex.class"] = sample_class(
            "bex", [("c", "F"), ("d", "D"), ("e", "D")]
        )
        with self.assertRaises(ValueError):
            audit_entries(self.items.__getitem__)

    def test_wrong_class_owner_rejected(self):
        self.items["pr.class"] = sample_class("sv", [("bl", "I")])
        with self.assertRaises(ValueError):
            audit_entries(self.items.__getitem__)

    def test_missing_field_rejected(self):
        self.items["pr.class"] = sample_class("pr", [("other", "I")])
        with self.assertRaises(ValueError):
            audit_entries(self.items.__getitem__)

    def test_duplicate_field_rejected(self):
        with self.assertRaises(ValueError):
            class_fields(sample_class("pr", [("bl", "I"), ("bl", "I")]))

    def test_truncated_or_nonclass_refused(self):
        for raw in [b"", b"notaclass", self.items["pr.class"][:-5]]:
            with self.subTest(length=len(raw)), self.assertRaises(ValueError):
                class_fields(raw)


if __name__ == "__main__":
    unittest.main()
