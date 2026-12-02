# Assassin's Creed The Rebel Collection (`010044700DEB0000`)

Ubisoft's two-game collection, Assassin's Creed IV: Black Flag and Assassin's Creed Rogue, on AnvilNext for the Switch, SDK 8. Modules `main` and
`sdk`. Black Flag is in the base game's RomFS; Rogue comes as add-on content (`010044700DEB1001`, its own `.forge` archives) and a second add-on
holds videos (`010044700DEB1009`). A profile of SwitchUNative's own: neither Peanuts Native nor Banana Native has one for this title.

**Status (current): not run on a device yet.** The profile, the shader split and the frame rate rows are made; the pack and the first run on an AYN
Odin 3 come next.

## Builds

| Version | Module | Build ID |
|---|---|---|
| base v0 (1.0.0) | `main` | `85f5d5ab6187f60289071e09d41163e2` |
| base v0 (1.0.0) | `sdk` | `3ae34e689d7a35f13cbf42bfd672af8b` |

## Files and shaders

- The data is in AnvilNext's `.forge` archives (`scimitar`, version 27): `DataNX.forge` and one per area. Their files are compressed blocks of LZO1X
  chunks; Black Flag's blocks are version 1 (u16 chunk sizes, 32 KB chunks), Rogue's version 2 (u32 sizes, 256 KB chunks).
  `dm/gfx/tools/forge.py` reads both; `shader_split.py` decodes only the blocks that hold an NVN shader file (BNSH) and scans them.
- The game's tools fill the last four bytes of each BNSH signature; the reader makes them the standard zeros so the BNSH reader takes them.
- The split finds 147,601 shaders (93,390 vertex, 54,211 pixel): Rogue 114,454, Black Flag 32,821, `main` 326. `shader_groups` names them
  `rogue` (`/aoc/`) and `blackflag` (`/DataNX`).

## Frame rate

Display pacing: every cap from 20 to 120, 60 by default (the Switch version runs at 30). AnvilNext steps by frame time, as on PC where both games
run unlocked; the speed at 60 and 120 in play is not measured yet.
