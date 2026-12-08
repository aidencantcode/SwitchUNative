# DREDGE (01008CD0172D6000): the rewriter's patches of this game's own builds. dm/tools/patch_nso.py loads every profile's patches.py and applies those of a module's NSO build ID;
# CUTS as described there ("Registered patches"). SWITCHU: a profile of SwitchUNative's own
CUTS = {
  # DREDGE 1.5.3 (v786432) main: GameManager.Awake (main+0x18df860, Il2CppDumper) sets Time.fixedDeltaTime to 1/30 (mov w8, #0x8889; movk w8, #0x3d08, lsl #16;
  # fmov s0, w8; bl Time.set_fixedDeltaTime at main+0x18dfa5c), the Switch's frame rate. The boat and the camera follow the physics step, so at 60 or 120 fps they moved
  # every second or fourth frame while the water's shader animated on every one: a screen recording on an AYN Odin 3 at 60 fps, the camera turning, showed picture
  # changes alternating ~8 and ~0.2 (mean grey level) frame to frame (2026-12-07). 1/120 (0x3c088889) gives one step a frame at a 120 cap, two at 60. Unity scales its
  # physics by the step, so the game's speed stays the same
  'f716d367a6d7f5ba674ac0fa4f7194f5': [
    (0x18dfa50, '08a1a772', '0881a772', 'Time.fixedDeltaTime 1/30 → 1/120 (movk w8, #0x3d08 → #0x3c08): the boat and camera move every frame up to 120 fps'),
  ],
}

# How general each patch is and could be (dm/tools/docs_patches.py "Binding", listed in docs/agents/game-patches.md)
BINDING = [
    {'what': 'Unity fixed time step 1/120 (DREDGE GameManager.Awake)', 'now': 'build', 'goal': 'game', 'purpose': 'frame rate',
     'checked': 'disassembled on 1.5.3 main; the only direct call of Time.set_fixedDeltaTime in main',
     'why': 'one build on hand; a later build would need its own offset or a MATCH_CUTS entry for GameManager.Awake'},
]
