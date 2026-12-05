# R432 — exact candidate 23-hook native pointer inventory

This is **read-only static analysis** of the user-owned candidate and the
separately authored reconstructed C++ symbol map. Nothing from either private
archive is committed.

## Verified section identity

The \`slinky2.decrypted.json\` manifest gives \`.rdata\` section RVA
\`0x13E000\`; its section SHA256 is
\`61eaa6bad74fd5cf0d374198506ec4f87fa042b5cf673e37ae01e87eb336706a\`.
At offset \`0x2B8\` (RVA \`0x13E2B8\`) are 23 contiguous 64-bit absolute
function pointers. Each points to \`0x180000000 + <hook RVA>\`. The next bytes
start the unrelated string \`Failed to load profile\`, establishing the table's
end in this exact sample.

| # | Pointer target RVA | Named-source mapping |
| ---: | --- | --- |
| 1 | 0x7410 | hook_get_mouse_over |
| 2 | 0x76A0 | hook_is_display_active_prerender |
| 3 | 0x76F0 | hook_update_display |
| 4 | 0x7C20 | hook_post_world_clear_1_7 |
| 5 | 0x7C30 | hook_post_world_clear_1_8 |
| 6 | 0x7C40 | hook_click_mouse |
| 7 | 0x7D70 | hook_right_click_mouse |
| 8 | 0x7EB0 | hook_orient_camera |
| 9 | 0x7F70 | hook_update_active_render_info |
| 10 | 0x8060 | hook_set_render_x |
| 11 | 0x80C0 | hook_set_render_y |
| 12 | **0x8120** | **hook_update_entities** |
| 13 | 0x8320 | hook_can_render_name |
| 14 | 0x8350 | hook_render_player |
| 15 | 0x83B0 | hook_unload_chunk |
| 16 | 0x8460 | hook_set_block_1_7 |
| 17 | 0x8540 | hook_set_block_1_8 |
| 18 | 0x8610 | hook_invalidate_chunk |
| 19 | 0x86E0 | hook_should_clip_ledge |
| 20 | 0x8770 | hook_move_flying |
| 21 | 0x8980 | hook_send_packet_1_7 |
| 22 | 0x89D0 | hook_send_packet_1_8 |
| 23 | 0x8A20 | hook_update_controller |

The names come from \`c++_possibly_OpenSlinky-main.zip\`,
\`OpenSlinky-main/docs/symbol-map.json\`, **not** from debug symbols embedded
in the original candidate. Entry 12 points to the exact original candidate
\`hook_update_entities\` that R431 proved dispatched native events 16/17
before the world-update helper and event 18 after it.

## Reproduction and boundaries

Asset-free CI:

    python3 tools/verify_r432_native_hook_table.py --selftest

Private read-only reproduction:

    python3 tools/verify_r432_native_hook_table.py \
      --decrypted-archive "decrypted files.zip" \
      --named-source-archive "c++_possibly_OpenSlinky-main.zip"

The exact private archives passed local verification and 49 independent
pointer, symbol, length and provenance mutations were rejected. Both
\`original_java_hook_installation_observed\` and
\`live_minecraft_dispatch_proven\` remain false. A native pointer table does
not independently prove Java class transformation or correct JVM/thread
installation in an actual standalone session.
