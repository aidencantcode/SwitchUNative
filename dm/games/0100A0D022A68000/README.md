# DELTARUNE (`0100A0D022A68000`) <!-- SWITCHU -->

Toby Fox's DELTARUNE on the GameMaker runner, NintendoSDK 18, OpenGL (EGL and GLSL compiled during play, like [Undertale](../010080B00AD66000/README.md)). Update v655360 (1.10, chapters 1 to 5).

## Status

**Plays** at 30 fps (the runner paces itself, so the profile has no host frame-rate rows) on an AYN Odin 3. The chapter select works.

## Builds

| Version | Module | Build ID |
|---|---|---|
| update v655360 (1.10) | `main` | `27a83c7e55be239da706e41f22243e1d` |
| update v655360 (1.10) | `subsdk1` | `cfeb514376f363f970c1e485bfdc4347` |
| update v655360 (1.10) | `sdk` | `0785952c211487ef6e781f54433f023b` |

`subsdk0` (NintendoSDK_OpenGL) is not loaded: the host supplies EGL and OpenGL in its place (the OpenGL front from Peanuts Native PRs #1202, #995 and #1204, as Undertale).

## What it needed

- **Chapter switching:** the chapter select restarts the game with the chapter as its launch parameter through `nn::oe::RestartProgram`. `hle_oe.c` hooks it and the launcher starts the game again with that parameter (`exec_program on` in `game.tsv`).
- No NVN shaders: the split finds none, and the shader tables have only their headers.

## Open

- A full chapter playthrough and saving across a restart are not checked yet.
