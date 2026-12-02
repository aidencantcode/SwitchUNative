# The Elder Scrolls V: Skyrim (`01000A10041EA000`)

Bethesda's open-world role-playing game on its Creation Engine (as Skyrim Special Edition), for the Switch: SDK 14.3, NVN, Havok. Modules `main` and `sdk`.
Update v327680 is a whole snapshot of the game (12.4 GiB, 189 files): the base game is not needed beside it. A profile of SwitchUNative's own: neither
Peanuts Native nor Banana Native has one for this title.

**Status (current): playable start (2026-12-03).** On an AYN Odin 3 (Turnip) it plays the Bethesda logo, reaches its title screen and menu, and a new game
runs the opening cart ride into character creation at a steady 60 fps (GPU 8.2 ms a frame in the cart, 5.2 ms in character creation). 120 fps runs too
(experimental, see Frame rate). Not played past character creation yet.

- **Next: performance.** Played by hand it feels a bit clunky (2026-12-03), though the overlay held 60 in the opening. Still to measure: frame-time spikes
  (pipelines made on first sight, the asynchronous threads), streaming hitches as cells load, and the CPU side (main thread, job threads) in the open world.

- **Fixed:** the game called `_Exit` in its first second with the survey's 4.38 GB alias region: its allocator takes 2 GB address regions one after another
  (`malloc` at `main+0xacf078`, then `_Exit` → `ExitProcess`, which returns on the host, → `nn::diag` abort at `sdk+0x8da18`). A 50 GB alias region
  (`mem_alias 0xC80000000`, `mem_reserve 0xCA8000000`, as The Witcher 3's) lets it go on.
- **Fixed:** a black screen for good, every thread waiting: `MoviePlayer` (the Bethesda logo movie) polls a GPU timer report's first word with `SleepThread`
  until it reads 0 before freeing the report (`main+0xbffd60`, called from `main+0xbf6ee0` for each of a list of begin / end pairs), and the job list and
  main thread wait on the movie. The GPU writes 0 there for a timestamp report, the host wrote the time unless `render_cond` is on; `render_cond on` in the
  profile. Found with the thread dump (`ctl.txt` `dump`), which now gives the guest stack of a thread sleeping in `SleepThread` too (`hle_thread.c`).
- **Fixed:** three programs the game asks for at its start were not in the library: `c654c9273c80debb` and `8f865c34471ac9d7` (control sections at
  `main+0x20dfcf0` and `+0x20e06d1`, unaligned, each code area right at its end, unpadded; and the Big Ant reader claimed those control sections with other
  programs' code areas), and `a76fe13a8630d619`, a headerless compute shader (control `main+0x20cfa60`, code area 0x200 bytes at `+0x848`) whose three
  neighbours all passed the length check. `raw_shaders` now tries the unpadded end, leaves Big Ant's reader out of `main`, and settles such a compute shader
  by the layout every other program of the file has (50 of 50 at their control section's end). Found with `DM_NVN_SHDUMP`.

## Builds

| Version | Module | Build ID |
|---|---|---|
| update v327680 | `main` | `4f7995092faa5dc083bca44d87dca93e` |
| update v327680 | `sdk` | `2aef2cffb104ee7c9e212fd2f4c731e9` |

## Files and shaders

- The data is in Bethesda's archives (`Data/*.bsa`, version 105 as Special Edition's): textures, meshes, sounds, voices, and the Creation Club content
  (`cc*.bsa` with their `.esl` / `.esm`). `dm/gfx/tools/bsa.py` reads them.
- The shaders are in `Data/Skyrim - Shaders.bsa`: one file, `shadersfx/shaders011.fxp` (116 MB, stored), NVN programs laid out raw, each a 0x880-byte
  control section followed by its code area (+0x704 its length). `shader_split.py` reads the `.fxp` in the archive (`bsa_shaders`, `fxp_shaders`) and
  leaves the other archives unscanned.
- `main` holds 53 more programs laid out raw, back to back (`raw_shaders`).

## Frame rate

Display pacing, 60 by default (the Switch version runs at 30); caps up to 120 (`fps_limit_max 120`). The engine steps by measured time, as on PC, so the game
keeps its speed at any cap. Above 60 the cap reads Experimental and `fps_high_note` warns that the physics may misbehave (on PC, Havok is known to above 60).
120 fps ran in the opening on an Odin 3 with no problem seen (2026-12-03).
