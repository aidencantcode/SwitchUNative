# Dying Light Platinum Edition (01008C8012920000) <!-- SWITCHU -->

Chrome Engine 6 (Techland), NintendoSDK 12.3, NVN. Update v327680 (1.0.5). The main build is 8c93b930348c9787.

## Status

**Plays.** On an AYN Odin 3 (Turnip) the intro movies, the menus, the opening cinematic and the Tower render right. Checkpoint saves load from Continue. It holds 60 fps by default (60.6 measured in the Tower, GPU 5.5 to 8 ms a frame). The game's own rate is 30, and every cap from 20 to 120 is offered (display pacing). At a 120 cap the Odin reaches 64 to 88 fps, with the CPU held at 1.79 / 1.96 GHz by its performance mode.

## What it needed

- **Address space** (`mem_alias 0x3c0000000`): the engine reserves a 12 GB region in its static constructors (`main+0x730348`) and maps up to 8 GB of it at start. With the provisional 4.4 GB alias region it stopped in `nninitStartup` with `Allocation error encountered: 1 (VIRTUAL_MEMORY_ALLOCERROR_OUT_OF_PHYSICAL_MEMORY)`.
- **Friends** (`hle_friends.c`): the game asks for the account-ID overload of `nn::friends::GetFriendList` while starting (`main+0x1e1ce94`). Without a hook the SDK connected to `friend:u` itself, which the host does not serve, and aborted with Result 0xe15. The hook returns an empty list.
- **Movies** (`hle_movie.c`): the engine's video thread (`main+0x91188`) points the output `movie::Buffer` at its own frame memory with a capacity of 8, then copies the planes out of that memory into three linear R8 textures. The SDK's CPU mode (`DecoderImpl::GetOutputBuffer`, `subsdk0+0x11c320`) writes the frame to `Buffer::Base()` without checking the capacity, and the engine relies on that. The host refused the frame, then lent one of its own; either way the engine copied its untouched memory, and every movie drew one flat colour. The host now writes the frame into the client's memory, as the SDK does, and lends a frame only to a buffer with none.
- **Dual-source blending:** `dual_want.tsv` lists the 83 pixel shaders that write exactly colours 0 and 1 (a superset; Android has no `DM_NVN_DUAL_WANT`). Without them the log had `[RED] vk: a SRC1 blend factor with no dual-source module`, the second source read as zero, and the 3D scenes lost their lighting (the Tower room near-black, the menu character a silhouette).
- **Frame rate** (`fps_limit 60`, `fps_limit_present 1`, `fps_limit_max 120`): the game presents at interval 2 and steps its logic by the time between frames. masagrator's [FPSLocker-Warehouse](https://github.com/masagrator/FPSLocker-Warehouse) patch for this build (`SaltySD/plugins/FPSLocker/patches/01008C8012920000/8C93B930348C9787.yaml`) assumes the same: it changes no frame limit, only dynamic resolution's timings and the dynamic GPU clocks. Display pacing with the host's frame limit does the rest.

## Open

- The Warehouse's dynamic-resolution timings are not taken. The game keeps its 30 fps targets, so it never lowers its resolution at a higher cap. The rows need an auxiliary data page (`fpslocker_plan` with relocations).
- `[RED] nvnDeviceGetInteger unknown item 0x61` at boot, and one `color clear of target 0, which is not bound`. Neither has a visible effect so far.
- Tested as far as the Tower's first room.
