# Assassin's Creed The Rebel Collection (`010044700DEB0000`)

Ubisoft's two-game collection, Assassin's Creed IV: Black Flag and Assassin's Creed Rogue, on AnvilNext for the Switch, SDK 8. Modules `main` and
`sdk`. Black Flag is in the base game's RomFS; Rogue comes as add-on content (`010044700DEB1001`, its own `.forge` archives) and a second add-on
holds videos (`010044700DEB1009`). A profile of SwitchUNative's own: neither Peanuts Native nor Banana Native has one for this title.

**Status (current): on hold (2026-12-03), at the user's choice; taken off the Odin.** Black Flag plays on an AYN Odin 3 (60 fps, GPU 4–8 ms); Rogue
starts but draws nothing. To resume, the open items:

- **Rogue draws nothing** (program 1, `010044700DEB0001`, started by the menu): not looked at yet.
- **Objects pop in** in Black Flag; not looked at yet (AnvilNext culls and picks detail partly from GPU queries).
- **Shadows**: the night storm of the opening looked flat; a 1-second `DM_VK_RT_LOG` sweep of the usual sizes found only the 1920x1080 scene passes and no
  square shadow pass. The daylight island looked right (lit, shaded, ambient occlusion). Check for cast shadows in daylight first.

How it was brought up:

- **Two programs.** Program 0 (this title) is the collection's menu and Black Flag; program 1 (`010044700DEB0001`, 859 MB, its own profile) is Rogue. The
  menu runs `nn::oe::ExecuteProgram(0 or 1, "/launcher:off /gamesoundlanguage:en /gamemenulanguage:en /gamerewardsPurchased:0")`. With `exec_program on`
  the host writes the request and exits, and the launcher starts that program with the parameter (`ExecProgram.java`, `hle_oe.c`): Black Flag restarts
  program 0 without its menu. Program 1 is imported alone (`NX_PROGRAM_INDEX=1 nximport_cli nup …`, base and both add-ons) into a `.nup` named
  `[010044700DEB0001]` beside the game's; its pack (`<title>-work/android-pack`, `application 010044700DEB0000` for the save) reuses this title's
  shader library (the same tables, `shader_map.tsv.conflicts.tsv` included, or the inputs digest differs).
- **Memory.** Both programs size their heap as total − used: `mem_used` 108 MB here (modules 106 MB), 116 MB for program 1 (114 MB); without it
  `nninitStartup` aborted (`Break` at `sdk+0x389994`).
- **`nn::vi::OpenDisplay(Display**, const char*)`** ("Default") is hooked (`hle_vi.c`); the SDK's version read the vi service object the host never made.
- **Black characters and objects**: the 64x64 lighting probe, a 6-layer 2D array viewed as one cube (`layers 0+1`), read as unbound (`has no view of shape
  0x3`). `DM_VK_CUBE_VIEW_FIX` (now on by default) makes it the whole cube. `DM_VK_OCCLUSION=0` changed nothing.
- On the PC the packs and shader libraries are kept in the work folders; the `.nup` files and extracts were deleted (made again from the NSPs in minutes).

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
