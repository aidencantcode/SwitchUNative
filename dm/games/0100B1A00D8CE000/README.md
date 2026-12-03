# DOOM Eternal (`0100B1A00D8CE000`)

id Software's shooter on id Tech 7 (ported by Panic Button), for the Switch: SDK 12.3.1, NVN, Havok, Wwise. Modules `main` and `sdk`, and one NRO (`nro/Party.nro`).
Update 1.15 (v983040). No add-ons in this profile (The Ancient Gods parts are separate titles). A profile of SwitchUNative's own: Peanuts Native has none for this title.

**Status (current): packed, not yet run (2026-12-03).** A provisional profile from the survey; the first start on a device is next.

## Builds

| Version | Module | Build ID |
|---|---|---|
| update v983040 (1.15) | `main` | `3aaa4d3e5a1a0f88aebdb473568ed36d` |
| update v983040 (1.15) | `sdk` | `2217a4a3c1f3c883278de72f8b008224` |

## Files and shaders

- The RomFS is id Tech 7's: 96 `.resources` containers ('IDCL' version 12) and 28 `.streamdb` streams under `base/` (33 GB with the videos and sound banks).
- The shaders are the `renderProgResource` entries of three containers, `base/gameresources.resources` and the update's `gameresources_patch1` and `_patch2`
  (6,008 entries, Oodle Kraken). Each entry, decoded, is the program's parameter table followed by its GLSLC outputs. The split reads them with
  `dm/gfx/tools/idcl.py` (`idcl_jobs` / `idcl_shaders` in `shader_split.py`), decoding with the open-source ooz worker on a PC (`DM_OODLE_OOZ`), and skips the
  other containers and the streams, which hold no shaders. The split takes ooz only with a `shader_map.tsv` in the profile, so the survey's provisional one
  was kept for the first split. 8,409 shaders (3,914 vertex, 3,798 pixel, 495 compute, 202 geometry).

## Frame rate

Display pacing, every cap from 20 to 120, 60 by default (provisional: the Switch release targets 30; to be checked on the device).
