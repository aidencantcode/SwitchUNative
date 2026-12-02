# The Wolf Among Us Remastered (`0100E000276F6000`)

Telltale's remaster of its 2013 episodic adventure, on Telltale Tool for the Switch (`NSX.18.3.6984`), SDK 22.2.5, sound through FMOD. 64-bit; modules `main`, `subsdk0` (NintendoSDK_movie) and `sdk`. A profile of SwitchUNative's own: neither Peanuts Native nor Banana Native has one for this title.

**Status (current): boots and plays on Android.** On an AYN Odin 3 it reaches the title screen, the Telltale account prompt, and the opening of Episode 1 (the title cards and the first 3D scene), at 60 fps at the game's own pacing and 121 fps with display pacing at 120, on Qualcomm's driver. Turnip is not tried yet.

## Tested on

AYN Odin 3: Snapdragon 8 Elite (Adreno 830), 16 GB, Android 15, its 120 Hz panel mode, Qualcomm 800.72 (Driver Build 3967b80d3b). Base game 1.0.0 in every run.

| Run | What was played | Frame rate | Memory (the overlay's GAME) |
|---|---|---|---|
| The game's own pacing (interval 1 on the host's 60 Hz tick) | title, a new game, the opening cards and the first scene (about 3 min) | 60.7 fps; GPU 0.6 to 5 ms a frame | 1.6 GB |
| Display pacing, `DM_PRESENT_HZ=120`, `DM_FPS_LIMIT=120` | title, the Telltale account prompt, the opening cards (about 1.5 min) | 121 fps (8.2 ms frames, 1 % low 114 to 117); GPU 0.6 to 4 ms | 1.5 GB |

## Frame rate

The game presents at interval 1 on a window the host runs at a fixed 60 Hz, so at its own pacing it holds 60 fps. `main` has no frame limiter or frame step that the host writes (the log says `present cap 60 fps not applied`). The game steps by measured time: `main` reads the system tick every frame, and Telltale's `DbgSetFixedTimeStep` (a Lua function) is a debug switch. Screenshots taken every 5 s from pressing A on the title screen show the opening's title cards on the same timeline at 60 and at 120: the paragraphs of the Fabletown card appear 10 s and then 5 s apart in both runs. So the profile uses display pacing (`present_interval display`, `fps_limit 60`, `fps_limit_max 120`), and the frame rate menu offers every cap from 20 to 120 (120 only on a 120 Hz display). Game speed in a scene with free movement and in the choice timers is not measured yet.

## Builds

| Version | Module | Build ID |
|---|---|---|
| 1.0.0 (v0, base) | `main` | `db4bdcde753000a91639f5c2fc36cf75` |
| 1.0.0 (v0, base) | `subsdk0` | `bd9af3397f38608dba3f01510fd206e8` |
| 1.0.0 (v0, base) | `sdk` | `b33804825108340e4cad9d080a636a3f` |

Update 1.0.1 (v65536) is not in the profile yet.

## What it needs

The profile started as the survey's provisional one ([`game.tsv`](game.tsv)):

| Setting | Where | Why |
|---|---|---|
| `mem_reserve 0x100000000`, `mem_alias 0x10000000`, `mem_stack 0x10000000`, `app_pool 0xCD500000` | `game.tsv` | the survey's guess; not measured for this game |
| `sys_resource 0x0` | `game.tsv` | the NPDM declares no system resource: `IsVirtualAddressMemoryEnabled` is false, as on Horizon |
| `mem_used 0x6400000` | `game.tsv` | `main` (48 MB with its bss), `sdk` (12 MB) and `subsdk0` (6 MB) are larger than the default 64 MB of used memory |
| `modules main subsdk0 sdk` | `game.tsv` | `main` imports from NintendoSDK_movie; `subsdk1` (GLSLC) is linked but `main` imports nothing from it, so it is not loaded |
| `shader_groups /Fables_nx_base_Shaders=shaders` | `game.tsv` | every shader is in that archive's effect pack |

## Files and shaders

- RomFS: 89 files, 9.04 GB. There are 61 Telltale archives (`.ttarch2`, 43 deflated in 64 KiB chunks (`ZCTT`), 18 stored (`NCTT`), all `TTA4`) with about 186,000 members, plus 5 `.mp4` videos, the archives' Lua set descriptions and `nx_refables_shaders.txt`. That last file is a 14.8 MB shader build log that shipped with the game; the game does not read it.
- All shaders are in `Fables_nx_base_Shaders.ttarch2`, whose one member, `Fables_nx_base_Shaders.t3fxpack`, is itself a deflated stream: 22.7 MB decoded. Its header names 15,321 programs and 4,761 shaders, and it holds one record per shader. Each shader is a short header, its code area and its control section. The format is described in [`dm/gfx/tools/telltale.py`](../../gfx/tools/telltale.py); `shader_split.py` `telltale_shaders` reads it.
- The split finds 4,761 shaders, every one in the pack: 754 vertex, 3,984 pixel and 23 compute, with no `[RED]` line, in 2 s. The pack's programs, which pair the shaders, are not read yet. Its vertex shaders are paired as separable ones, each with a cover of 2 pixel shaders.
- The third word of a shader's record is 0, 1 or 3, but it is not the stage: for 557 shaders the control section says otherwise, in swapped pairs.

## Rewrite census

From the survey, before any rewrite:

- `main`: 3,331,996 instructions, 168 undecodable, 8,094 `x18` uses.
- `sdk`: 1,726,442 instructions, 2 undecodable, 17,747 `x18` uses.
- `subsdk0`: 883,241 instructions, 3 undecodable, 9,460 `x18` uses.

## Open

- A full episode; Turnip; game speed at 120 in free movement and in timed choices.
- Update 1.0.1 (v65536).
- Memory layout: the survey's guess, not measured.
- Real vertex and pixel pairs from the pack's program table.

In SwitchUNative's game list (`peanuts/release-titles.txt`, so in the default APK), with no readiness row. <!-- SWITCHU -->
