# Metroid Prime 4: Beyond (`010019A01E2F2000`)

Retro Studios' first-person adventure for the Switch, SDK 19, on the engine of Metroid Prime Remastered. Modules `main`, `subsdk0`
(NintendoSDK_movie) and `sdk`. A profile of SwitchUNative's own: neither Peanuts Native nor Banana Native has one for this title.

**Status (current): plays on Android (2026-12-03): the opening cinematic at a locked 60 fps, and in play every effect draws as it should (the owner's
run).** On an AYN Odin 3 (Turnip Gen8 V39), packed on the PC
and copied to the phone, it boots through its logo movie and a loading screen to the opening cinematic at a locked 60 fps (1 % low 59, 16.5 ms
frames), 2.6 GB. The first run skipped the pipeline prewarm (Play anyway: 124,180 pipelines, about 2.5 hours on Turnip), so a new scene compiles
its pipelines as it first shows. In play the graphics and every effect draw correctly; long play, audio and later areas are not checked yet.

The game asks for a texture builder's swizzle back (`nvnTextureBuilderGetSwizzle`), which Peanuts Native's NVN layer does not implement (a `[RED]` line
each time; the outputs stay as the game left them). It stays that way on purpose: with Banana Native's implementation (identity R G B A when unset)
the game crashed twice in a row about 30 s into loading, at `main+0x11204c`, a stack pop with an empty stack in a time-sliced queue (`main+0x1121d0`);
without it, the same start ran on and the owner's first session played into gameplay (2026-12-03).

## Builds

| Version | Module | Build ID |
|---|---|---|
| base v0 (1.0.0) | `main` | `e860cbed57b09346c2cb2130c483bb13` |
| base v0 (1.0.0) | `subsdk0` | `ca7f78a09c547c54beac3a33ed6bf364` |
| base v0 (1.0.0) | `sdk` | `7bba185a35ee9b4d0af66a4df910a823` |

## Files and shaders

- RomFS: 443 files, 25.4 GiB, RFRM paks laid out as Metroid Prime Remastered's (`MaterialArchive.arc`, `Preload/DuplicateData.pak`, `Worlds/`,
  `UI/`), which `shader_split.py` already reads.
- The Android pack: 315,687 SPIR-V modules, every one valid for Vulkan 1.3; the shader library is 4,015 MB (3,877 MiB pack).
- The split finds 248,405 shaders (124,200 vertex, 124,180 pixel, 19 geometry, 6 compute), each pixel shader paired with its vertex shader:
  `worlds` 125,870, `preload` 118,994, `ui` 96, other 3,445.

## Movies

`avc_reorder 1`, as Metroid Prime Remastered (the same movie player): its H.264 movies reorder by one picture on Qualcomm's decoder. Checked on the
Odin 3: the logo movie and the opening cinematic play cleanly.

## Frame rate

Display pacing, caps from 20 to 60, 60 by default (the Switch 1 version's rate). Not above 60: the game steps once a frame rather than by time, so at a
cap of 120 on the Odin 3 it ran twice as fast. 120 fps needs a patch of its frame step (as Metroid Dread's `fps_plan`); none is reviewed yet.
