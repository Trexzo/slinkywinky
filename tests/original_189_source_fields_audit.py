#!/usr/bin/env python3
"""R357: verify source-candidate obfuscated fields in hash-pinned Mojang 1.8.9.

Read-only classfile metadata only. Never exports or writes original JAR bytes.
"""
import hashlib
import pathlib
import struct
import zipfile

MOJANG_189_SHA1 = "3870888a6c3d349d3771a3e9d16c9bf5e076b908"
MOJANG_189_SIZE = 8461484
# Original candidate ptr_to_str_sv / ptr_to_str_bll, variant=1.
# Only these NAME+TYPE facts are admitted, not source module behavior.
EXPECTED = {
    "pk": {"W": "I"},                    # Entity ticksExisted original JNI variant 1
    "pr": {"bl": "I", "av": "I"},        # lastAttackerTime + maxHurtTime (No Hurt Cam)
    "bex": {"c": "D", "d": "D", "e": "D"}, # EntityOtherPlayerMP xyz
    "ip": {"g": "Z", "a": "D", "b": "D", "c": "D"}, # original C03PacketPlayer
    "bcy": {"c": "Lek;"},              # original NetHandlerPlayClient.netManager
    "is": {"b": "Lis$a;"},               # 1.8.9 C0B EntityAction's enum field
}


def class_members(raw, include_class_flags=False):
    """Minimal bounds-checked JVM ClassFile metadata decoder; no bytecode."""
    data = memoryview(raw)
    offset = 0

    def take(n):
        nonlocal offset
        if n < 0 or offset + n > len(data):
            raise ValueError("Truncated or oversized Java class metadata")
        out = data[offset:offset + n]
        offset += n
        return out

    def u1():
        return take(1)[0]

    def u2():
        return struct.unpack(">H", take(2))[0]

    def u4():
        return struct.unpack(">I", take(4))[0]

    if u4() != 0xCAFEBABE:
        raise ValueError("Not a classfile")
    u2()  # minor
    major = u2()
    if major < 45 or major > 52:
        raise ValueError("Unexpected classfile version")
    count = u2()
    if count < 5 or count > 65535:
        raise ValueError("Bad class constant pool")
    cp = [None] * count
    i = 1
    while i < count:
        tag = u1()
        if tag == 1:  # CONSTANT_Utf8 (modified UTF8; names are ASCII)
            size = u2()
            cp[i] = ("utf8", bytes(take(size)).decode("utf-8", "replace"))
        elif tag in (3, 4):  # Integer, Float
            take(4)
        elif tag in (5, 6):  # Long, Double; occupies two slots
            take(8)
            i += 1
        elif tag == 7:  # Class
            cp[i] = ("class", u2())
        elif tag in (8, 16, 19, 20):  # String/MethodType/Module/Package
            take(2)
        elif tag in (9, 10, 11, 12, 17, 18):
            take(4)
        elif tag == 15:
            take(3)
        else:
            raise ValueError("Unsupported JVM constant pool tag")
        i += 1

    def utf8(index):
        if index <= 0 or index >= count or cp[index] is None or cp[index][0] != "utf8":
            raise ValueError("Untrusted class UTF8 index")
        return cp[index][1]

    class_flags = u2()
    owner = u2()
    u2()  # super
    if owner <= 0 or owner >= count or cp[owner] is None or cp[owner][0] != "class":
        raise ValueError("Invalid this_class")
    class_name = utf8(cp[owner][1])
    for _ in range(u2()):  # interfaces
        u2()
    fields = {}
    for _ in range(u2()):
        u2()  # access flags
        name = utf8(u2())
        descriptor = utf8(u2())
        if name in fields:
            raise ValueError("Duplicate Java class field")
        fields[name] = descriptor
        for _ in range(u2()):  # field attributes
            u2()  # name index
            take(u4())
    # The original private-field audit parsed only field_info. R361 also
    # verifies the exact vanilla clickMouse method inside the same validated
    # ClassFile. Parse all method_info entries with attribute bounds checks.
    methods = {}
    for _ in range(u2()):
        flags = u2()
        name = utf8(u2())
        descriptor = utf8(u2())
        code = False
        for _ in range(u2()):
            attribute_name = utf8(u2())
            payload = bytes(take(u4()))
            if attribute_name == "Code":
                if code or len(payload) < 12:
                    raise ValueError("Invalid/duplicate JVM Code attribute")
                bytecode_length = struct.unpack_from(">I", payload, 4)[0]
                if bytecode_length == 0 or 8 + bytecode_length + 4 > len(payload):
                    raise ValueError("Truncated JVM Code body")
                code = True
        key = (name, descriptor)
        if key in methods:
            raise ValueError("Duplicate original JVM method")
        methods[key] = (flags, code)
    for _ in range(u2()):  # class attributes
        u2()
        take(u4())
    if offset != len(data):
        raise ValueError("Unexpected trailing class bytes")
    if include_class_flags:
        return class_name, fields, methods, class_flags
    return class_name, fields, methods


def class_fields(raw):
    name, fields, _ = class_members(raw)
    return name, fields


def audit_original_item_use(read_class):
    """R520: SHA-pinned Mojang 1.8.9 original item-use method/field.

    The official MCP 1.8.9 joined.srg maps wn.bS()Z to
    EntityPlayer.func_71039_bw / isUsingItem, and wn.g:Lzx; to
    EntityPlayer.field_71074_e / itemInUse. Source metadata only.
    """
    player, fields, methods = class_members(read_class("wn.class"))
    if player != "wn" or fields.get("g") != "Lzx;":
        raise ValueError("R520 original EntityPlayer item-use field denied")
    key = methods.get(("bS", "()Z"))
    if key is None or not key[1] or not (key[0] & 0x0001) or (
        key[0] & (0x0008 | 0x0100 | 0x0400)
    ):
        raise ValueError("R520 original EntityPlayer isUsingItem method denied")
    item, _, _ = class_members(read_class("zx.class"))
    if item != "zx":
        raise ValueError("R520 original ItemStack class denied")


def audit_original_sprint_key(read_class):
    """R519: exact authentic Mojang vanilla Sprint binding fields.

    Class metadata only. An original keybinding pressed memory bit is
    NOT physical keypress provenance and never becomes action authority.
    """
    for owner, required in {
        "ave": {"t": "Lavh;"},
        "avh": {"ae": "Lavb;"},
        "avb": {"h": "Z", "d": "Ljava/lang/String;"},
    }.items():
        name, fields, _ = class_members(read_class(owner + ".class"))
        if name != owner:
            raise ValueError("R519 original Sprint key owner mismatch: " + owner)
        for field, descriptor in required.items():
            if fields.get(field) != descriptor:
                raise ValueError(
                    "R519 original Sprint key field mismatch: " +
                    owner + "." + field
                )


def audit_original_sprint_movement(read_class):
    """R518: original SHA-pinned player movement input field descriptors.

    These are the ACTUAL obfuscated vanilla 1.8.9 class members,
    not deobfuscated names and not a gameplay-writing permission.
    """
    for owner, required in {
        "bew": {"b": "Lbeu;"},
        "beu": {"a": "F", "b": "F"},
    }.items():
        name, fields, _ = class_members(read_class(owner + ".class"))
        if name != owner:
            raise ValueError("R518 original player/input owner mismatch: " + owner)
        for field, descriptor in required.items():
            if fields.get(field) != descriptor:
                raise ValueError(
                    "R518 original movement field mismatch: " + owner + "." + field
                )


def audit_original_combat_packets(read_class):
    """Private JNI 1.8.9 source event3: C02=in, C0B=is, enum=is$a."""
    for expected in ("in", "is", "is$a"):
        owner, _, _=class_members(read_class(expected+".class"))
        if owner!=expected:
            raise ValueError("Untrusted original combat packet class: "+expected)
    owner, fields, _=class_members(read_class("is.class"))
    if fields.get("b")!="Lis$a;":
        raise ValueError("Untrusted C0BPacketEntityAction enum field mapping")


def audit_original_left_click_counter(read_class):
    """R1083: independently pin original vanilla 1.8.9 No Hit Delay input.

    First-party classfile metadata only, following the *full* official Mojang
    client JAR size+SHA1 check. This does not authorize a click, JNI policy,
    source event14 callback, screen, action, or client-runtime modification.

    Exact official 1.8.9 mappings: Minecraft ave.ag:I,
    field_71429_W / leftClickCounter. Never accept MCP/SRG synonyms as
    runtime field names in the obfuscated standalone client.
    """
    owner, fields, methods = class_members(read_class("ave.class"))
    if owner != "ave" or any(fields.get(k) != v for k,v in {
        "ag": "I", "f": "Lbdb;", "h": "Lbew;", "m": "Laxu;"
    }.items()):
        raise ValueError("R1083 original left click field or owner drift")
    getter = methods.get(("A","()Lave;"))
    if getter is None or not getter[1] or (
        getter[0] & (0x0001 | 0x0008)) != (0x0001 | 0x0008) or (
        getter[0] & (0x0100 | 0x0400)):
        raise ValueError("R1083 original singleton accessor not executable")
    for action in ("s","aw"):
        method=methods.get((action,"()V"))
        if method is None or not method[1] or (
            method[0] & (0x0008 | 0x0100 | 0x0400)):
            raise ValueError("R1083 original tick/click callback shape drift")
    for name in ("bdb","bew","axu"):
        actual,_,_=class_members(read_class(name+".class"))
        if actual!=name:
            raise ValueError("R1083 original source class owner drift: "+name)


def audit_original_attack_method(read_class):
    """Original JNI table variant 1: Minecraft=ave, clickMouse=aw()V."""
    name, _, methods = class_members(read_class("ave.class"))
    if name != "ave":
        raise ValueError("Wrong original Minecraft owner for clickMouse")
    # Require both original vanilla tick and source candidate clickMouse
    # shapes. Mere source mapping names are insufficient.
    for method in ("s", "aw"):
        member = methods.get((method, "()V"))
        if member is None or member[0] & (0x0008 | 0x0100 | 0x0400) or not member[1]:
            raise ValueError("Missing or non-instance original ave." + method + "()V")



def audit_original_gui_screen_open(read_class):
    """R485: only static, SHA-parented evidence for an owned GuiScreen route.

    This does NOT call displayGuiScreen, capture a click, or establish that a
    future injected screen is currently owned by the original game thread.
    """
    owner, fields, methods = class_members(read_class("ave.class"))
    if owner != "ave" or fields.get("m") != "Laxu;":
        raise ValueError("Original vanilla active GuiScreen owner/field mismatch")
    for name, descriptor in (("A", "()Lave;"), ("a", "(Laxu;)V")):
        entry = methods.get((name, descriptor))
        if entry is None or not entry[1] or not (entry[0] & 0x0001):
            raise ValueError("Original vanilla GuiScreen entrypoint denied: " + name)
    # A() is a public STATIC singleton getter, whereas a(Laxu;)V must
    # be a public, nonstatic, executable instance method.
    getter = methods[("A", "()Lave;")][0]
    opener = methods[("a", "(Laxu;)V")][0]
    if (getter & 0x0008) == 0 or (getter & (0x0100 | 0x0400)) or (
        opener & (0x0008 | 0x0100 | 0x0400)):
        raise ValueError("Original vanilla GuiScreen method modifiers changed")
    screen, _, _ = class_members(read_class("axu.class"))
    if screen != "axu":
        raise ValueError("Original vanilla GuiScreen class owner mismatch")




def describe_original_gui_input_methods(read_class):
    """R490: method DESCRIPTOR inventory, never event ownership proof.

    The obfuscated names are intentionally discovered from the SHA-pinned
    original axu ClassFile rather than inferred from Forge/SRG aliases.
    Descriptor matches may be helpers; they are NOT semantic proof that
    overriding them dispatches hardware keyboard or mouse events.
    """
    owner, _, methods = class_members(read_class("axu.class"))
    if owner != "axu":
        raise ValueError("Original GuiScreen callback owner mismatch")
    descriptors = {
        "draw": "(IIF)V",
        "mouse": "(III)V",
        "keyboard": "(CI)V",
    }
    out = {}
    for family, descriptor in descriptors.items():
        candidates = sorted(name for (name, signature), (flags, code)
            in methods.items() if signature == descriptor and code and
            # Must be genuinely override-eligible across a first-party
            # Java 8 subclass boundary, not a private/final helper.
            (flags & (0x0001 | 0x0004)) and
            not (flags & (0x0002 | 0x0008 | 0x0010 | 0x0100 | 0x0400)))
        if not candidates or len(candidates) > 16:
            raise ValueError("Original GuiScreen candidate inventory invalid: " + family)
        out[family] = tuple(candidates)
    return out


def audit_pinned_gui_candidate_names(read_class):
    """R493: exact R490 source receipt, WITHOUT guessing event semantics."""
    observed = describe_original_gui_input_methods(read_class)
    expected = {"draw": ("a",), "mouse": ("a", "b"),
                "keyboard": ("a",)}
    if observed != expected:
        raise ValueError("Original axu callback candidates changed: " +
                         repr(observed))
    return observed


def audit_original_gui_subclass_abi(read_class):
    """R501: authentic first-party default-constructor/subclass prerequisites.

    This proves only original bytecode shape, never loaded-class provenance,
    a working first-party classloader definition, virtual execution or input.
    """
    raw = read_class("axu.class")
    owner, _, methods, flags = class_members(raw, include_class_flags=True)
    # Exact original Mojang 1.8.9 classfile: 0x0421 = public,
    # ACC_SUPER, ACC_ABSTRACT. Abstract base classes are legal
    # superclasses for concrete subclasses if NO abstract members remain.
    if owner != "axu" or flags != 0x0421:
        raise ValueError("Original axu source class modifier contract changed")
    abstract_members = [key for key, (access, _) in methods.items()
                        if access & 0x0400]
    if abstract_members:
        raise ValueError("New abstract GuiScreen methods require implementation")
    entry = methods.get(("<init>", "()V"))
    if entry is None or not entry[1] or not (entry[0] & (0x0001 | 0x0004)) or (
            entry[0] & (0x0002 | 0x0008 | 0x0100 | 0x0400)):
        raise ValueError("Original axu default constructor is not accessible")
    expected = (("a", "(IIF)V"), ("a", "(III)V"),
                ("b", "(III)V"), ("a", "(CI)V"))
    for name, descriptor in expected:
        value = methods.get((name, descriptor))
        if value is None or not value[1] or not (
                value[0] & (0x0001 | 0x0004)) or (
                value[0] & (0x0002 | 0x0008 | 0x0010 | 0x0100 | 0x0400)):
            raise ValueError("Original GuiScreen override ABI changed: " +
                             name + descriptor)
    return {
        "screen_sha256": hashlib.sha256(raw).hexdigest(),
        "class_flags": flags,
        "constructor_flags": entry[0],
        "virtual_methods": 4,
    }


def audit_original_active_manager(read_class):
    """Minecraft.getNetHandler -> NetHandlerPlayClient.netManager, variant=1."""
    name, _, methods=class_members(read_class("ave.class"))
    if name!="ave":
        raise ValueError("Wrong original Minecraft owner")
    entry=methods.get(("u", "()Lbcy;"))
    if entry is None or entry[0] & (0x0008 | 0x0100 | 0x0400) or not entry[1]:
        raise ValueError("Original getNetHandler method mapping mismatch")
    handler,fields,_=class_members(read_class("bcy.class"))
    if handler!="bcy" or fields.get("c")!="Lek;":
        raise ValueError("Original NetHandlerPlayClient.netManager mismatch")
    network,_,_=class_members(read_class("ek.class"))
    if network!="ek":
        raise ValueError("Original NetworkManager owner mismatch")


def audit_original_network_send(read_class):
    """Private JNI variant=1: NetworkManager ek.a(Lff;)V, Packet=ff."""
    raw=read_class("ek.class")
    name, _, methods = class_members(raw)
    if name != "ek":
        raise ValueError("Unexpected original 1.8.9 NetworkManager owner")
    entry = methods.get(("a", "(Lff;)V"))
    if entry is None or entry[0] & (0x0008 | 0x0100 | 0x0400) or not entry[1]:
        raise ValueError("Original NetworkManager sendPacket entrypoint mismatch")
    packet_name, _, _ = class_members(read_class("ff.class"))
    if packet_name != "ff":
        raise ValueError("Original 1.8.9 Packet owner mismatch")
    # SHA-256 of only an already identity-checked, official-file-bounded
    # class. Never prints or exports actual class bytes.
    return hashlib.sha256(raw).hexdigest()


def audit_entries(read_class):
    """Read only two exact owner classes, reject missing/wrong field types."""
    for owner, required in EXPECTED.items():
        name, fields = class_fields(read_class(owner + ".class"))
        if name != owner:
            raise ValueError("Unexpected source class owner: " + owner)
        for field, descriptor in required.items():
            if fields.get(field) != descriptor:
                raise ValueError(
                    "Original Mojang private field mismatch: " + owner + "." + field
                )


def audit_official_source_fields(client_jar):
    path = pathlib.Path(client_jar)
    if path.stat().st_size != MOJANG_189_SIZE:
        raise ValueError("Wrong official game JAR length")
    sha = hashlib.sha1()
    with path.open("rb") as stream:
        for chunk in iter(lambda: stream.read(65536), b""):
            sha.update(chunk)
    if sha.hexdigest() != MOJANG_189_SHA1:
        raise ValueError("Wrong original Mojang 1.8.9 SHA-1")
    with zipfile.ZipFile(path, "r") as game:
        audit_entries(game.read)
        audit_original_attack_method(game.read)
        audit_original_left_click_counter(game.read)
        audit_original_gui_screen_open(game.read)
        original_gui_candidates=audit_pinned_gui_candidate_names(game.read)
        subclass_abi=audit_original_gui_subclass_abi(game.read)
        network_sha256=audit_original_network_send(game.read)
        audit_original_active_manager(game.read)
        audit_original_combat_packets(game.read)
        audit_original_sprint_movement(game.read)
        audit_original_sprint_key(game.read)
        audit_original_item_use(game.read)
    print("R1083_ORIGINAL_189_LEFT_CLICK_COUNTER_STATIC_PASS "
          "owner=ave field=ag:I srg=field_71429_W "
          "method=aw()V originalTick=s()V "
          "jarSha1=verified nativeEvent14=UNVERIFIED "
          "originalAction=OFF gameWrites=0")
    print("R520_ORIGINAL_189_ITEM_USE_STATIC_PASS "
          "owner=wn method=bS()Z mcp=isUsingItem "
          "field=wn.g:Lzx; item=zx originalJarSha1=verified "
          "liveOwner=unverified physicalInputOwned=unknown gameWrites=0")
    print("R519_ORIGINAL_189_SPRINT_KEY_FIELDS_STATIC_PASS "
          "owner=ave.t:Lavh; options=avh.ae:Lavb; "
          "pressed=avb.h:Z label=avb.d:Ljava/lang/String; "
          "jarSha1=verified physicalKey=unknown itemUse=unknown "
          "gameplayWrites=0")
    print("R518_ORIGINAL_189_MOVEMENT_FIELDS_STATIC_PASS "
          "player=bew input=bew.b:Lbeu; strafe=beu.a:F "
          "forward=beu.b:F originalJarSha1=verified "
          "runtimeOwnership=unverified key=unknown itemUse=unknown")
    print("R501_ORIGINAL_189_GUISCREEN_SUBCLASS_ABI_PASS "
          "owner=axu ctor=()V callbacks=4 classFlags=" +
          str(subclass_abi["class_flags"]) + " ctorFlags=" +
          str(subclass_abi["constructor_flags"]) + " source=official-jar "
          "runtimeDefinition=unverified")
    print("R501_ORIGINAL_189_AXU_CLASS_SHA256=" +
          subclass_abi["screen_sha256"])
    print("R493_ORIGINAL_AXU_FOUR_CALLBACK_CANDIDATES_STATIC_PASS "
          "draw=a(IIF)V mouseCandidates=a,b(III)V keyboard=a(CI)V "
          "semantics=unverified source=official-jar")
    print("R490_ORIGINAL_AXU_GUI_INPUT_SIGNATURES_STATIC_PASS "
          "draw=" + ",".join(original_gui_candidates["draw"]) +
          " mouse=" + ",".join(original_gui_candidates["mouse"]) +
          " keyboard=" + ",".join(original_gui_candidates["keyboard"]) +
          " source=official-jar semanticOwner=unverified")
    print("R485_ORIGINAL_189_GUI_SCREEN_OPEN_STATIC_PASS "
          "owner=ave method=a(Laxu;)V getter=A()Lave; current=m:Laxu; "
          "physicalInput=unverified runtimeOwnership=unverified")
    print("R369_ORIGINAL_189_COMBAT_PACKET_STATIC_PASS "
          "attack=in action=is actionField=is.b:Lis$a; sourceStopOrdinal=4")
    print("R368_ORIGINAL_189_ACTIVE_NETWORK_MANAGER_STATIC_PASS "
          "owner=ave method=u()Lbcy; handler=bcy.c:Lek;")
    print("R365_ORIGINAL_189_NETWORK_MANAGER_CLASS_SHA256="+network_sha256)
    print("R365_ORIGINAL_189_MOVEMENT_PACKET_FIELDS_STATIC_PASS "
          "owner=ip moving=g:Z position=a,b,c:D")
    print("R364_ORIGINAL_189_NETWORK_SEND_METHOD_STATIC_PASS "
          "owner=ek method=a descriptor=(Lff;)V packetClass=ff")
    print("R361_ORIGINAL_189_ATTACK_METHOD_STATIC_PASS "
          "owner=ave method=aw descriptor=()V originalTick=s()V")
    print("R357_ORIGINAL_189_PRIVATE_FIELDS_STATIC_PASS "
          "Entity=pk.W:I EntityLivingBase=pr.bl:I OtherPlayerMP=bex.cde:D")
    print("R469_ORIGINAL_189_NO_HURT_CAM_FIELD_STATIC_PASS "
          "owner=pr field=av:I srg=field_70738_aO")
    print("R357_NO_GAME_PROCESS_NO_JAR_OR_CLASS_EXPORT")
