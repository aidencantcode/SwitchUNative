# Disco Elysium - The Final Cut (`01006C5015E84000`)

ZA/UM's role-playing game, on Unity 2020.3.12f1 (IL2CPP) for the Switch, SDK 11. 64-bit; modules `main`, `subsdk0` (NintendoSDK_movie) and `sdk`, and one NRO plugin it loads at run time (`Plugins/AmplifyTextureNative.nro`, Amplify Texture's virtual texturing). A profile of SwitchUNative's own: neither Peanuts Native nor Banana Native has one for this title.

**Status (current): boots to the main menu on Android.** Built on the phone by SwitchUNative's installer from the base and update v851968 (1 min 45 s on an AYN Odin 3); on Qualcomm's driver it reaches the main menu at the game's own 30 fps, 2.5 GB, with 2,390 graphics pipelines and none failed. Gameplay, the Amplify Texture NRO in play, and audio are not checked yet.

## Builds

| Version | Module | Build ID |
|---|---|---|
| update v851968 | `main` | `7c463c12553bab2d98dd6d579d60af07` |
| update v851968 | `subsdk0` | `cc5159d2f4b4d255a387f1411abb5807` |
| update v851968 | `sdk` | `5bb30f7980902b19b8babdc891061ef2` |

The base game alone (v0) is not in the profile.

## Files and shaders

- RomFS (update v851968, merged): 2,132 files, 6.67 GiB; Unity's `Data/` (bundles, `data.unity3d`, `sharedassets*`), Amplify Texture's `.vtc2_nx` tiles, and `Plugins/`.
- The split finds 6,183 shaders: 3,061 vertex, 3,065 pixel, 56 compute and 1 geometry, from Unity's Shader objects (6,172) and `main` (11, Unity's player), with no `[RED]` line. 3 vertex shaders are paired with a cover of 2 pixel shaders.
- The Android pack: 6,608 SPIR-V modules, every one valid for Vulkan 1.3; the shader library is 25.1 MB.

## Frame rate

The game presents at interval 2 (30 fps). With display pacing and the guest's vsync event at the display's rate (what the launcher does for a profile with `fps_limit_max 120`), its main menu renders at 120 fps (8.3 ms frames) on an AYN Odin 3, 60 at a 60 cap. The profile's default is 60, with every cap from 20 to 120. Unity steps by `Time.deltaTime`; the speed at 120 in play is not measured yet.

## What it needs

| Setting | Where | Why |
|---|---|---|
| `mem_reserve 0x140000000`, `mem_alias 0x118000000`, `mem_stack 0x10000000`, `app_pool 0xCD500000`, `sys_resource 0x1000000` | `game.tsv` | the survey's guess; not measured |
| `modules main subsdk0 sdk` | `game.tsv` | `main` imports from NintendoSDK_movie |
| `shader_groups /Data/=data /Plugins/=plugins /.nrr/=nrr` | `game.tsv` | Unity's data and bundles, and the plugin's NRO |

## Open

- The first run on a device: boot, memory, the Amplify Texture NRO, audio.
- Game speed and a 120 fps cap.
- The base game v0.

In SwitchUNative's game list (`peanuts/release-titles.txt`, so in the default APK), with no readiness row. <!-- SWITCHU -->
