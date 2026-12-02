# SWITCHU(upstream-candidate): Bethesda's archives (.bsa, "BSA\0" version 104 / 105), as the Switch's The Elder Scrolls V: Skyrim stores its data, read for its shaders.
#
#   - Header (36 bytes): 'BSA\0', u32 version (105 Special Edition, 104 Legendary), u32 header size, u32 archive flags (1 folder names, 2 file names,
#     4 compressed by default, 0x100 file names embedded before each file's data), u32 folders, u32 files, u32 folder names' length, u32 file names'
#     length, u16 file flags.
#   - Folder records (version 105: u64 hash, u32 file count, u32 padding, u64 offset; 104: u64, u32, u32), then per folder its name (a length byte,
#     the name with its NUL) and its file records (u64 hash, u32 size, u32 offset; size bit 30 flips the default compression), then the file names.
#   - A compressed file is a u32 original size and an LZ4 frame (105) or a zlib stream (104).
# The Switch's Skyrim keeps its shaders in "Skyrim - Shaders.bsa": one file, shadersfx/shaders011.fxp, stored (see shader_split.py fxp_shaders).
import struct, sys, zlib

MAGIC = b'BSA\0'


class Error(Exception): pass


def entries(d):
    """(folder/name, offset, size, compressed) of each file in the archive bytes d"""
    if d[:4] != MAGIC: raise Error('not a BSA archive')
    ver, off, aflags, nfold, nfile, _fl, filelen = struct.unpack_from('<7I', d, 4)
    if ver not in (104, 105): raise Error(f'BSA version {ver}, not 104 or 105')
    rec = 24 if ver == 105 else 16
    folders = [struct.unpack_from('<QI', d, off + rec * i)[1] for i in range(nfold)]
    pos = off + rec * nfold
    files = []
    for count in folders:
        name = ''
        if aflags & 1:
            n = d[pos]; name = d[pos + 1:pos + n].decode('latin1').rstrip('\0'); pos += 1 + n
        for _ in range(count):
            _h, size, foff = struct.unpack_from('<QII', d, pos); pos += 16
            files.append([name, size, foff])
    names = d[pos:pos + filelen].split(b'\0') if aflags & 2 else []
    out = []
    for i, (folder, size, foff) in enumerate(files):
        fname = names[i].decode('latin1') if i < len(names) else f'#{i}'
        comp = bool(aflags & 4) ^ bool(size & 0x40000000); size &= 0x3FFFFFFF
        if aflags & 0x100:   # the full path again before the data
            n = d[foff]; foff += 1 + n; size -= 1 + n
        if foff + size > len(d): raise Error(f'{folder}/{fname} runs past the end of the archive')
        out.append((f'{folder}/{fname}', foff, size, comp, ver))
    return out


def data(d, e):
    """A file's bytes, decompressed when it is stored compressed"""
    _name, foff, size, comp, ver = e
    if not comp: return d[foff:foff + size]
    raw = struct.unpack_from('<I', d, foff)[0]; blob = d[foff + 4:foff + size]
    if ver == 105:
        import lz4.frame
        out = lz4.frame.decompress(blob)
    else:
        out = zlib.decompress(blob)
    if len(out) != raw: raise Error(f'{_name}: {len(out)} bytes decompressed, {raw} expected')
    return out


if __name__ == '__main__':   # bsa.py <file.bsa>: what it holds
    d = open(sys.argv[1], 'rb').read()
    for e in entries(d): print(f'{e[0]}  {e[2]} bytes{" (compressed)" if e[3] else ""}')
