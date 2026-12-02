# Metroid Prime 4: Beyond (010019A01E2F2000): the rewriter's patches of this game's own builds (SwitchUNative). dm/tools/patch_nso.py loads every profile's patches.py and
# applies those of a module's NSO build ID; CUTS as described there ("Registered patches")
CUTS = {
  # 1.0.0 (v0) main: the GPU timer queries' pool. Each frame main+0x111fa0 files the frame's query (current, [x19+0xb8]) with those in flight ([x19+0x88], count
  # [x19+0x80]), lets main+0x1121d0 return the ones the GPU has finished to the free pool ([x19+0x50], count [x19+0x48], three of them), then pops a free one as
  # the next current. On the Switch the GPU is a frame or two behind and the pool never runs dry; behind a long load, with shaders compiling as they come, the
  # replay can be further behind, the pop runs on an empty pool, writes its slot over the count, and the next read crashes (SEGV at main+0x11204c, 30-40 s into
  # a load on an Odin 3, 2026-12-03). The pop now leaves the function when the pool is empty (cbz w8 to the epilogue at main+0x11214c, in place of add x9; the
  # pop's three instructions move down a word into the compiler's padding nop): no current query that frame, which the next frame's filing already allows
  # (cbz x8 at main+0x111fc8), and the pool refills as the GPU catches up
  'e860cbed57b09346c2cb2130c483bb13': [
    (0x112018, '69420191', 'a8090034', 'GPU query pool pop: add x9, x19, #0x50 -> cbz w8, main+0x11214c (empty pool: leave)'),
    (0x11201c, '2a11088b', '69420191', 'GPU query pool pop: add x10, x9, x8, lsl #4 -> add x9, x19, #0x50 (moved down a word)'),
    (0x112020, '48017fa9', '2a11088b', 'GPU query pool pop: ldp x8, x0, [x10, #-0x10] -> add x10, x9, x8, lsl #4 (moved)'),
    (0x112024, '5f513fa9', '48017fa9', 'GPU query pool pop: stp xzr, x20, [x10, #-0x10] -> ldp x8, x0, [x10, #-0x10] (moved)'),
    (0x112028, '1f2003d5', '5f513fa9', 'GPU query pool pop: padding nop -> stp xzr, x20, [x10, #-0x10] (moved)'),
  ],
}

# How general each patch is and could be (dm/tools/docs_patches.py "Binding", listed in docs/agents/game-patches.md)
BINDING = [
    {'what': 'GPU timer query pool: no pop from an empty pool', 'now': 'build', 'goal': 'game', 'purpose': 'stability',
     'why': "the engine's frame timer queries outrun the GPU replay during long loads; a function-matched rule could carry it over the game's updates"},
]
