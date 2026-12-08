# DREDGE (`01008CD0172D6000`)

Black Salt Games' fishing adventure, on Unity 2021.3.5f1 (IL2CPP) for the Switch, SDK 14.3. 64-bit; modules `main`, `subsdk0` (NintendoSDK_movie) and `sdk`. A profile of SwitchUNative's own: neither Peanuts Native nor Banana Native has one for this title.

**Status (current): bring-up.** The pack builds from the base, update v786432 (1.5.3) and the four add-ons. On an AYN Odin 3 (Turnip) it boots and plays at caps of 60 and 120 (2026-12-07); the fixed time step cut below is packed but not yet checked in game.

## Builds

| Version | Module | Build ID |
|---|---|---|
| update v786432 (1.5.3) | `main` | `f716d367a6d7f5ba674ac0fa4f7194f5` |
| update v786432 (1.5.3) | `subsdk0` | `c781dd63daf0ddcdb9975da50a198f93` |
| update v786432 (1.5.3) | `sdk` | `2aef2cffb104ee7c9e212fd2f4c731e9` |

The update is standalone (it holds the whole game). The base game alone (v0) is not in the profile.

## Files and shaders

- RomFS (update v786432): 136 files, 633 MB; Unity's `Data/` (`globalgamemanagers`, `level0`, `resources.assets`, `sharedassets0`) and Addressables bundles in `Data/StreamingAssets/aa/Switch/`.
- The four add-ons (`01008CD0172D7001` Custom Rod, `7002` Blackstone Key, `7003` The Pale Reach, `7004` The Iron Rig) are 1 KB each: entitlements only, their content is in the update.
- The split finds 7,853 shaders: 3,896 vertex, 3,900 pixel, 56 compute and 1 geometry, from Unity's Shader objects (7,842) and `main` (11, Unity's player), with no `[RED]` line. 3 vertex shaders are paired with a cover of 2 pixel shaders.
- The Android pack: 8,762 SPIR-V modules, every one valid for Vulkan 1.3; the shader library is 31.9 MB.

## Found on this game

- `main+0x1c4a08` is an IL2CPP virtual call's thunk with no frame: `ldr x18,[x0]` (the class), the slot's vtable entry `ldp x18,x17,[x17,#0x138]` (method pointer and MethodInfo), argument moves, `br x18`, then `udf #0`. The rewriter refused it as an unknown jump table (`jump table 1c4a08`) until it took Banana Native v0.3.43's `tail_call_padded` rule (`dm/tools/patch_nso.py`): an unframed, straight-line thunk whose `br x18` is followed only by NOP or zero trap padding.

- **Resolution scale:** at 1.25x (`DM_RES_SCALE`, the player's Settings default) the dark geometry and the intro's black turn red; at 1x it is right. The game always starts at 1x and has no Resolution scale row (`ResScale.UNSCALED`).
- **Motion at 30 Hz:** at 60 and 120 fps the boat and the camera moved on every second or fourth frame while the water animated on every one. A screen recording at 60 fps with the camera turning showed picture changes alternating ~8 and ~0.2 (mean grey level) frame to frame. `GameManager.Awake` (`main+0x18df860`) sets `Time.fixedDeltaTime` to 1/30, and the boat and camera follow the physics step. `patches.py` cuts it to 1/120, one step a frame at 120 and two at 60; Unity scales its physics by the step, so the speed stays the same. Not yet checked in game.

## What it needs

| Setting | Where | Why |
|---|---|---|
| `mem_reserve 0x428000000`, `mem_alias 0x400000000` | `game.tsv` | a 16 GB alias region, as the other Unity 2020-2022 profiles that outgrew the iPhone-sized 4.38 GB one (Disco Elysium needed 64 GB) |
| `mem_stack 0x10000000`, `app_pool 0xCD500000`, `sys_resource 0x1000000` | `game.tsv` | the survey's guess |
| `modules main subsdk0 sdk` | `game.tsv` | `main` imports from NintendoSDK_movie |
| `present_interval display`, `fps_limit 60`, `fps_limit_max 120` | `game.tsv` | display pacing, every cap from 20 to 120 |

## Open

- The fixed time step cut in game: the camera-turn recording again, and the game's speed (a timed boat run at 60 and 120).
- Audio and the add-ons owned in game.

In SwitchUNative's game list (`peanuts/release-titles.txt`, so in the default APK), with no readiness row. <!-- SWITCHU -->
