# The Wolf Among Us Remastered (`0100E000276F6000`)

Telltale's remaster of its 2013 episodic adventure, on Telltale Tool for the Switch (`NSX.18.3.6984`), SDK 22.2.5, sound through FMOD. 64-bit; modules `main`, `subsdk0` (NintendoSDK_movie) and `sdk`. A profile of SwitchUNative's own: neither Peanuts Native nor Banana Native has one for this title.

**Status (current): bring-up.** The shader split reads every shader; not yet run on a device.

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

- First boot on a device.
- Update 1.0.1 (v65536).
- Memory layout: the survey's guess, not measured.
- Real vertex and pixel pairs from the pack's program table.

In SwitchUNative's game list (`peanuts/release-titles.txt`, so in the default APK), with no readiness row. <!-- SWITCHU -->
