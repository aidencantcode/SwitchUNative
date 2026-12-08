# Sniper Elite 4 (`010007B010FCC000`) <!-- SWITCHU -->

Rebellion's Asura engine, NintendoSDK 10, NVN. The update v196608 (1.3) holds the whole game; the 13 add-ons import with it. A profile of SwitchUNative's own: Peanuts Native has none for this title.

## Status

**Plays.** On an AYN Odin 3 (Adreno 830, Turnip Gen8) the main menu, the shooting ranges and the campaign render as on the Switch, at 90 to 110 fps with a 120 cap (display pacing, every cap from 20 to 120; 60 by default).

## Builds

| Version | Module | Build ID |
|---|---|---|
| update v196608 (1.3) | `main` | `4eea2970df38ece1cb72df182c8cc474` |
| update v196608 (1.3) | `subsdk1` | `2c35246689bc9c3d21b19cebedd74646` |
| update v196608 (1.3) | `sdk` | `204eaef83fe5e5617d0787c8ef01a080` |

`subsdk0` (GLSLC) is not loaded: the host supplies what main takes from it.

## What it needed

| Change | Where | Why |
|---|---|---|
| `DM_NVN_CMD_OVERFLOW_HOST` (profile `option`, on by default through `recommend`) | `dm/gfx/nvn/hle_nvn.c` `cmd_alloc_keep` | The game records its G-buffer pass setup (four colour targets and the depth target) once at load into a 1 KB slot sized for the Switch's command encoding, and submits that handle every frame. The host's records are larger, so the render-target record overflowed; the game's memory callback answered with memory from its per-frame command ring, the slot's JUMP led there, and a few frames later the ring was recorded over. From then on the geometry drew depth only, and the deferred lighting read a G-buffer left from the first frames: smeared surfaces, flat grey walls, a slab in the sky. With the switch, a recording that outgrows its memory continues in a host segment, reclaimed when the game hands the slot's memory out again (13 segments, 3.3 MB, steady). |
| Vertex streams repacked (`DM_VK_VB_REPACK`, on by default for every game; `=0` turns it off) | `dm/gfx/vk_android/vka_draw.c` (`RP`, `vin_build`, `vin_bind`) | The terrain and foliage streams have an 18-byte stride (an RGB16 position, then RGBA16F at offset 6). A stream whose stride or an attribute offset is not a multiple of 4 is copied with each attribute at an aligned offset; without it the foliage flickered on the Adreno 830. |
| `pso_async=off` (`recommend`) | `game.tsv` | Draws skipped while their pipelines built in the background (about 28,000 on a cold start) left the front end's lighting black and blown out for good. |
| `mem_used 0x8000000` | `game.tsv` | 124 MB of modules is more than the provisional used-memory report; the game's heap request failed without it. |

## Files and shaders

- Textures stream from `envs/blobs/install_blob.pc_textures` and `SP_blob.pc_textures` (the update's RomFS); 128×128 placeholders until the full mips arrive are the game's own behaviour.
- The shader split reads the Asura shader packages; the pack's SPIR-V modules all pass `spirv-val` for Vulkan 1.3.

## Open

- A full campaign mission and the co-op/multiplayer menus (offline) are not checked yet.
