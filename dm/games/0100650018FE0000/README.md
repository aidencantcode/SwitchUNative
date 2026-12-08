# Kingdom Come: Deliverance Royal Edition (0100650018FE0000) <!-- SWITCHU -->

CryEngine (Warhorse's branch), NintendoSDK 14.3, NVN, Wwise and FMOD. Update v131072 (1.9.6H) is standalone: its RomFS (14 GB) is the whole game.

## Status

**Plays.** On an AYN Odin 3 (Turnip) it renders right at 66 to 67 fps (1% low 61) with a 90 cap; 60 by default, every cap from 20 to 120 (display pacing).

## What it needed

- **Local sockets** (`DM_SOCK_LOOPBACK`, a profile `option`, on through `recommend`): CryEngine makes a UDP pair on 127.0.0.1 at boot (`main+0x17116b4`). With every socket call failing offline, its caller released a pointer it never set (`main+0x1705730`) and the game crashed in `nnMain`. The host now serves datagram sockets on 127.0.0.1 inside the process, as Horizon does with no network (`hle_net.c`, `dm_lo_*`). Nothing reaches the network.
- **Dual-source blending:** `dual_want.tsv` lists the 67 pixel shaders a pipeline blends with their output 1 as the second source (every pixel shader writing exactly colours 0 and 1).
- **Frame rate:** the game held 45 fps whatever the cap. The limit was the render thread's present delay (`main+0x5704028`, 0.66 / fps seconds: 22 ms), not the CPU. The `fpslocker` and `fpslocker_plan` rows come from masagrator's [FPSLocker-Warehouse](https://github.com/masagrator/FPSLocker-Warehouse) (`SaltySD/plugins/FPSLocker/patches/0100650018FE0000/7A450848CFDEC18E.yaml`), with thanks: they scale `sys_MaxFPS`, that delay and dynamic resolution's five frame-time targets to the cap, and stop the dynamic-resolution update from writing the targets back.

## Open

- A bright flash on the first load (probably eye adaptation).
- PC-only post effects (`r_FogShadows`, `r_ssdo*`, `r_Sunshafts`, `r_HDRBloom`, `r_Flares`) turned on through `user.cfg` turn the scene into flat fog: probably shader variants the Switch build never shipped. A `user.cfg` with longer view distances, more grass and better shadow cascades works and reduces pop-in.

## Shaders

The game's NVN shaders are in CryEngine shader caches, not in main: `engine/shadercache.pak` and `engine/shadercachestartup.pak`.
These are stored zips holding `shaders/cache/nx/cg{v,p,c}shaders/*.fxcb`.
Each `.fxcb` is a CResFile laid out as follows:
- The header is `CPCK`, then version 10 (LZSS), the entry count and the directory offset.
- Each 12-byte directory entry is {name CRC, u24 length + u8 flags, offset}.
- Flag 0x20 marks the cache's token table. Flag 0x80 marks a compressed entry: a u32 decoded length, then Okumura LZSS with a 4096-byte ring filled with spaces and started at 4078.
- A shader entry is a header, the code area, then the control section; the code area is the control's +0x704 bytes right before it.

`shader_split.py` reads them in `cpck_shaders`: 3,684 entries, 2,991 keys (1,503 vertex, 1,498 pixel, 8 compute, plus 20 in main). They pair as single-stage programs.

The ring's spaces are read. Control `+0xc` is 0x120 in all 2,113 entries the fill does not change; 1,545 others take that byte from the ring, and a ring of zeros gives them 0x100.
With spaces, all 2,991 keys match the JP map of [mdrehanmehndi/KCD](https://github.com/mdrehanmehndi/KCD), whose JP release runs this same main.

`engine/shaders.pak` (and the `localization/*_xml.pak` files) use zip method 15 with version 6.4, which Python's zipfile does not read. They hold shader source text and strings only, and are scanned as one file each.

## Memory

`mem_reserve 0x400000000` and `mem_alias 0x3c0000000` come from [mdrehanmehndi/KCD](https://github.com/mdrehanmehndi/KCD), an nx2arm fork under GPL-3.0.
Its JP profile 010021601C496000 runs this same main (7a450848…) on an Adreno 750 with Turnip. The provisional sizes covered only the 5 GB block main asks for.

## Notes from mdrehanmehndi/KCD, not taken yet

- They cap the game at 30 fps through `user.cfg` (`sys_MaxFPS = 30`, `r_VSync = 0`).
- They turn off dynamic resolution (`r_DynamicResolution = 0`), depth of field, motion blur, HDR bloom, fog shadows, sun shafts and flares.
- They shorten view distances and shadow cascades (`e_ViewDistRatio 35`, `e_GsmLodsNum 3`, `e_GsmRange 3.5`) to avoid a 2,200-draw stall.
- They set `r_ShadersAllowCompilation = 0`.

Their Vulkan switches (DM_VK_FRONT, DM_VK_MT_REPLAY, …) belong to their host and have no counterpart here.
