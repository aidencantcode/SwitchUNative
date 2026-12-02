# The Elder Scrolls V: Skyrim (`01000A10041EA000`)

Bethesda's open-world role-playing game on its Creation Engine (as Skyrim Special Edition), for the Switch: SDK 14.3, NVN, Havok. Modules `main` and `sdk`.
Update v327680 is a whole snapshot of the game (12.4 GiB, 189 files): the base game is not needed beside it. A profile of SwitchUNative's own: neither
Peanuts Native nor Banana Native has one for this title.

**Status (current): not run on a device yet.** The profile, the shader split and the frame rate rows are made; the pack and the first run on an AYN Odin 3
come next.

## Builds

| Version | Module | Build ID |
|---|---|---|
| update v327680 | `main` | `4f7995092faa5dc083bca44d87dca93e` |
| update v327680 | `sdk` | `2aef2cffb104ee7c9e212fd2f4c731e9` |

## Files and shaders

- The data is in Bethesda's archives (`Data/*.bsa`, version 105 as Special Edition's): textures, meshes, sounds, voices, and the Creation Club content
  (`cc*.bsa` with their `.esl` / `.esm`). `dm/gfx/tools/bsa.py` reads them.
- The shaders are in `Data/Skyrim - Shaders.bsa`: one file, `shadersfx/shaders011.fxp` (116 MB, stored), NVN programs laid out raw, each a 0x880-byte
  control section followed by its code area (+0x704 its length). `shader_split.py` reads the `.fxp` in the archive (`bsa_shaders`, `fxp_shaders`) and
  leaves the other archives unscanned.
- The split finds 23,129 shaders (3,462 vertex, 19,648 pixel, 19 compute): 23,080 from the package, 49 from `main`.

## Frame rate

Display pacing, caps from 20 to 60, 60 by default (the Switch version runs at 30). The engine steps by measured time, as on PC; above 60 its physics are
known to misbehave, so the top is 60. Not measured on a device yet.
