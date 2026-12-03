# Borderlands 3 (`01009970122E4000`)

Gearbox's looter shooter on Unreal Engine 4 (Havok, Wwise), for the Switch: SDK 16.2.3, NVN. Modules `main` and `sdk`. Update 1.0.3 (v196608) and six
add-ons (`01009970122E5002`–`5005`, `500B`, `500C`: Moxxi's Heist of the Handsome Jackpot, Guns, Love, and Tentacles, Bounty of Blood, Psycho Krieg and the
Fantastic Fustercluck, Designer's Cut, Director's Cut). A profile of SwitchUNative's own: neither Peanuts Native nor Banana Native has one for this title.

**Status (current): plays, looks right (2026-12-03).** On an AYN Odin 3 (Turnip) it boots through the Gearbox logo to its title screen and menus at 60 fps (GPU 7–13 ms),
offers the add-ons' stories, and a game runs in the Droughts (GPU about 11 ms; 82–88 fps with a 120 cap). The first start prepares the driver's 22,572 shader
parts (about 2 minutes).

- **Fixed: the landscape** (black with purple streaks in the menu scene, flat white sand in play, a magenta patch at the title): `sparse_plain_all on`, the
  heightmaps and layer arrays UE4 streams into SPARSE plain-pool textures followed by the host (docs/reference/rendering.md, found on this game).
- **Fixed: blurry textures and flat lighting**: Unreal's streaming pool (200, then 325 MB, the Switch's budget) dropped the top mips and lightmaps of what was
  in view; `ue_texture_pool 1000` raises it (the log's `r.Streaming.PoolSize 200 → 1000 MB`). Signs, Claptrap and the sand are sharp in the Droughts.

## Builds

| Version | Module | Build ID |
|---|---|---|
| update v196608 (1.0.3) | `main` | `ae2768797e3337ee209d7eab9574d475` |
| update v196608 (1.0.3) | `sdk` | `835c229763ce5c1816a70f875bd70ccd` |

## Files and shaders

- 85 Unreal paks (`OakGame/Content/Paks/pakchunk*-Switch.pak`, Oodle-compressed) in the update, and one pak per add-on (version 6, no shader code archives).
- The shaders are in the paks' shader code archives. On a PC the split decodes the Oodle streams with the open-source ooz worker (`DM_OODLE_OOZ`,
  `dm/third_party/ooz`; `unoodle` built with its `build.sh`), not the game's own decoder, which only the Mac host or the phone run. The split takes ooz only
  with a `shader_map.tsv` in the profile, so the survey's provisional one was kept for the first split. 66,477 shaders (22,572 vertex, 43,371 pixel,
  531 compute, 3 geometry); 10 map textures and meshes in `pakchunk1` failed to decode (no shaders in them). Every key the game asked for in the menus and
  the first area was in the library, so ooz's output is the game's.

## Frame rate

Display pacing, every cap from 20 to 120, 60 by default (Unreal steps by measured time).
