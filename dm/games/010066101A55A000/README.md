# Little Nightmares III (`010066101A55A000`)

Supermassive Games' horror adventure, published by Bandai Namco, on Unreal Engine 4 for the Switch, SDK 19.3.3, with Wwise. 64-bit; modules `main`, `subsdk0` (NintendoSDK_movie) and `sdk`. A profile of SwitchUNative's own: neither Peanuts Native nor Banana Native has one for this title.

**Status (current): boots to the title screen on Android.** On an AYN Odin 3 (Qualcomm 800.72), packed on the PC and copied to the phone, it reaches the title screen at about 100 fps with the cap at 120 (display pacing; GPU 5.7 ms a frame), 1.7 GB, 157 graphics and 20 compute pipelines, none failed. Gameplay, game speed at 120 and audio are not checked yet.

## Builds

| Version | Module | Build ID |
|---|---|---|
| update v65536 | `main` | `338c569a607b7c30c8b0f6594685917c` |
| update v65536 | `subsdk0` | `385e6321fcbcb9d62f71073f66405a6a` |
| update v65536 | `sdk` | `a65883c2863f42f93e0f43f2d7aba0e8` |

The base game alone (v0) is not in the profile.

## Files and shaders

- RomFS (update v65536, merged): 1,947 files, 6.95 GiB. One pak, `SMG031MP/Content/Paks/SMG031MP-Switch.pak` (1.7 GB), with IoStore containers (`.ucas`, `.utoc`). The pak's index is encrypted: its AES key is in `main`, found by `uepak.py`, read through `_nxaes` (Peanuts' builder makes it off the Mac).
- The shaders are in two shader code archives (`ShaderArchive-Global-SF_GLSL_SWITCH`, 1,733 shaders; `ShaderArchive-SMG031MP-SF_GLSL_SWITCH`, 30,808), LZ4-compressed, so `ue_ondevice.decode` decodes them without the game's Oodle or a host.
- The split finds 31,607 shaders: 6,744 vertex, 23,807 pixel, 977 compute and 79 geometry. The vertex shaders are paired as separable ones, each with a cover of 1 pixel shader. One record the raw scan of the pak found is left out (its code area holds the control magic; it is not one of the archives' shaders).
- The Android pack: 61,981 SPIR-V modules, every one valid for Vulkan 1.3; the shader library is 609 MB (717.5 MiB pack).

## Frame rate

Display pacing, as Peanuts' other Unreal Engine 4 profiles: the frame rate menu offers every cap from 20 to 120 (120 on a 120 Hz display), 60 by default. Unreal steps its game by measured time; the speed at 120 in play is not measured yet.

## What it needs

| Setting | Where | Why |
|---|---|---|
| `mem_reserve 0x1028000000`, `mem_alias 0x1000000000` | `game.tsv` | Unreal: `nninitStartup` reserves a 62 GB address region; the survey's guess, not measured |
| `sys_resource 0x5000000` | `game.tsv` | the NPDM's 80 MB of system resource |
| `shader_groups ShaderArchive-Global-=global ShaderArchive-=game` | `game.tsv` | the two shader code archives, as Peanuts' other Unreal profiles |

## Open

- The first run on a device: boot, memory, Wwise, the game's pacing and a 120 fps cap.
- The base game v0.

In SwitchUNative's game list (`peanuts/release-titles.txt`, so in the default APK), with no readiness row. <!-- SWITCHU -->
