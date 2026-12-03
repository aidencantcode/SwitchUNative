# SwitchUNative changelog

Each release is named after the Peanuts Native version it is built on: SwitchUNative 0.1.10 is
[Peanuts Native 0.1.10](https://github.com/igawa6/peanuts-native/releases/tag/v0.1.10-1) with SwitchUNative's own changes, below.
Everything Peanuts Native changed is in its own release notes.

## 0.1.10, build 3

### New games
- **Borderlands 3** (update 1.0.3 and its six add-ons): a new profile. Plays on an AYN Odin 3 at 60 fps (GPU about 11 ms) with sharp textures, the right
  lighting and the landscape drawn; the add-ons' stories are offered. Its Oodle-compressed shaders are decoded on the PC with the open-source ooz decoder.

### Fixes
- **Black lighting in some games**: a cube texture viewed as one cube read as nothing (NVN counts cubes, Vulkan faces); now it reads the whole cube.
- `nn::vi::OpenDisplay` by name no longer crashes.
- **Games made of several programs** (a menu that starts the game as another program): the launcher starts the program the game asks for, with its parameter.

### On hold
- Assassin's Creed The Rebel Collection: Black Flag plays, Rogue draws nothing; set aside for now.

## 0.1.10, build 2

### New games
- **The Elder Scrolls V: Skyrim**: a new profile, and a reader for Bethesda's `.bsa` archives and the `.fxp` shader package (23,133 shaders). Plays on an
  AYN Odin 3: the Bethesda logo, the menu, and the opening cart ride into character creation at a steady 60 fps. Up to **120 fps, experimental**: above 60
  the frame rate cap reads Experimental, with a warning that the game's physics may misbehave. Performance still feels a bit uneven in play; to be looked at.
  What it took: a 50 GB address region for its allocator; GPU timer reports written as the GPU writes them (the logo movie waited on them for good, a
  black screen); and three programs in the game's code the shader split had missed.

### Under the hood
- Frame rate cap: a game's profile can carry its own warning for caps above 60 (`fps_high_note`), shown in Game settings and the in-game panel.
- Thread dumps show where a thread polling with sleeps is in the game's code (it found Skyrim's hang).

## 0.1.10 (first public release)

### New games
- **Assassin's Creed The Rebel Collection** (Black Flag and Rogue): a new profile, and a reader for AnvilNext's `.forge` archives so all 147,601 of its
  shaders split. Up to 120 fps. Not run on a device yet.
- **Metroid Prime 4: Beyond**: a new profile (Retro's engine, as Metroid Prime Remastered), 248,405 shaders. Plays on an AYN Odin 3: the opening
  cinematic at a locked 60 fps, and every effect in play drawn as it should be. A crash now and then 30–40 s into a load (the game's GPU timer
  queries ran out while shaders compiled) is fixed by a 5-instruction patch of the game's code. Capped at 60: the game steps once a frame, so 120 ran it twice as fast.
- **Disco Elysium - The Final Cut**: boots to its menu, up to 120 fps.
- **Little Nightmares III**: boots to its title screen, up to 120 fps.
- **The Wolf Among Us Remastered** and **80's OVERDRIVE**, as before; up to 120 fps for The Wolf Among Us.

### Adding a game
- A **+** on Home's dock opens the installer: pick the game, its update and its DLC (NSP, NSZ, XCI, XCZ or .nup). There is one games folder, and each
  game is built into a folder named after it.
- **Version check**: the installer shows the version of your files beside the version the game was tested with (for example `1.0.3 · v196608`
  against `1.0.1 · v65536`), in red on a mismatch: VERSION MISMATCH (a newer or older update), UPDATE NEEDED, or REGION MISMATCH (another
  release's title ID). **Build anyway** builds an untested version after a warning that the game may not start or may crash.
- **Progress on Home**: a rainbow ring fills round the game's tile as it builds; its art is black and white until it is installed and takes its colour
  as the build goes on. When it is done, the rainbow runs round the screen's edge with a chime and a notification.

### The look
- **Glass**: every panel is a slab of glass that bends what is behind it, with coloured fringes at its edges and a Fresnel rim (a port of
  ybouane/liquidglass's shader). Studio › Glass: **Glass**, **Tint** (a light frosted colour, cheaper) or **Solid colour**, and sliders for
  **Roughness** (clear to matte), **Refraction**, **Edge light** (the rim's white line) and **Rainbow edges** (red and blue split at the rim, as
  a lens does).
- **Home**: the user chip, the clock, the dock and the games' pane are all glass, and the glass bends the hero art. Tap **SwitchU** for the version,
  with the rainbow and a chime.
- **Selection highlight** (Studio › Colours): a ring of glass in the accent, a turning gradient (the default), the rainbow or your own colour;
  thin to extra thick; glow off, soft or strong; or a plain line. One highlight follows the controller everywhere, Peanuts' own pages included.
- The colour wheel works with a controller (left and right: hue; up and down: colour; L and R: brightness).
- Peanuts Native's Settings, a game's settings and Builds in SwitchUNative's glass and colours (Studio › Games and saves, on by default).

### Speed
- The Store and every page over Home run at the display's rate: Home under a page is one soft still picture instead of a live blur (on an Odin 3
  the Store went from 16 to 30 fps to 120 fps), and glass that is scrolled away or covered is not drawn again.
- Store info and pictures are kept in **SwitchUNative/Data** (game info, your art picks) and **SwitchUNative/Cache** (downloaded pictures and
  ready-made thumbnails), so the Store opens without the network and without decoding big pictures again. Studio › Art sources shows the cache's
  size and clears it. Art that arrives later replaces only the pictures it concerns; the page is no longer made again.

### Games and saves
- Saves live in `SwitchUNative/Saves/<game name>`, and games in `SwitchUNative/Games/<game name>`; Settings moves them and keeps a record of
  every move, so a future version can do the same.

### Store and art
- A store page for every game: description, screenshots, hero art and logo (Nlib/TitleDB by title ID; SteamGridDB and TheGamesDB with your own
  free API keys, entered in Studio › Art sources). Change any game's icon, hero or logo, or import your own.

### Fixes
- Fast moves along the shelf no longer leave the hero art blank.
- The dock's highlight is no longer cut off; the app is full screen.
