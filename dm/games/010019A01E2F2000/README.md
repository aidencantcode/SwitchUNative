# Metroid Prime 4: Beyond (`010019A01E2F2000`)

Retro Studios' first-person adventure for the Switch, SDK 19, on the engine of Metroid Prime Remastered. Modules `main`, `subsdk0`
(NintendoSDK_movie) and `sdk`. A profile of SwitchUNative's own: neither Peanuts Native nor Banana Native has one for this title.

**Status (current): not run on a device yet.** The profile, the shader split and the frame rate rows are made; the pack and the first run on an AYN
Odin 3 come next.

## Builds

| Version | Module | Build ID |
|---|---|---|
| base v0 (1.0.0) | `main` | `e860cbed57b09346c2cb2130c483bb13` |
| base v0 (1.0.0) | `subsdk0` | `ca7f78a09c547c54beac3a33ed6bf364` |
| base v0 (1.0.0) | `sdk` | `7bba185a35ee9b4d0af66a4df910a823` |

## Files and shaders

- RomFS: 443 files, 25.4 GiB, RFRM paks laid out as Metroid Prime Remastered's (`MaterialArchive.arc`, `Preload/DuplicateData.pak`, `Worlds/`,
  `UI/`), which `shader_split.py` already reads.
- The split finds 248,405 shaders (124,200 vertex, 124,180 pixel, 19 geometry, 6 compute), each pixel shader paired with its vertex shader:
  `worlds` 125,870, `preload` 118,994, `ui` 96, other 3,445.

## Movies

`avc_reorder 1`, as Metroid Prime Remastered (the same movie player): its H.264 movies reorder by one picture on Qualcomm's decoder. Not checked on
this game yet.

## Frame rate

Display pacing: every cap from 20 to 120, 60 by default (the Switch 1 version's rate). Not measured on a device yet.
