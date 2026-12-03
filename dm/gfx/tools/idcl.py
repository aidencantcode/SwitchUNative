"""SWITCHU(upstream-candidate): id Tech 7's resource containers (.resources, 'IDCL' version 12), for shader_split.py.

DOOM Eternal (0100B1A00D8CE000, id Tech 7 for the Switch, SDK 12) keeps its RomFS in .resources containers and .streamdb streams. Its NVN programs are the
renderProgResource entries of three containers: base/gameresources.resources and the update's gameresources_patch1 / _patch2 (6,008 entries in 1.15).
Each entry, decoded, is a table of the program's parameters followed by its GLSLC outputs, which shader_split.py finds as in any blob.

A container: 'IDCL', u32 version (12), …, at 0x20 u32 entry count, u32 dependency count, u32 dependency index count, u32 string index count; at 0x40
u64 the string table's offset, at 0x50 the entries' offset, 0x58 the dependencies' offset, 0x60 the dependency indices' offset, 0x68 the data's offset.
The string table: u64 count, count u64 offsets (from the end of the offsets), the NUL-terminated strings. After the dependency indices (u32 each) come the
string indices (u64 each): an entry's type and name are the strings at string indices [i] and [i + 1], i its u64 at +0x20.
An entry is 0x90 bytes: +0x20 string index, +0x38 data offset, +0x40 stored size, +0x48 size, +0x68 version, +0x70 compression (0 stored, 2 Oodle Kraken).
.streamdb streams start with STREAMDB and hold streamed textures and meshes (no shaders).
"""
import struct

MAGIC = b'IDCL'
STREAMDB = bytes.fromhex('50a5c2292ef3c761')
RENDER_PROG = 'renderProgResource'
ENTRY = 0x90


class Error(Exception):
    pass


def entries(path):
    """→ [(index, type, name, data offset, stored size, size, compression), …] of a container"""
    with open(path, 'rb') as f:
        h = f.read(0x70)
        if h[:4] != MAGIC: raise Error(f'{path}: not an IDCL container')
        if struct.unpack_from('<I', h, 4)[0] != 12: raise Error(f'{path}: IDCL version {struct.unpack_from("<I", h, 4)[0]}, only 12 (DOOM Eternal) is read')
        nent, _, ndepidx, nstridx = struct.unpack_from('<4I', h, 0x20)
        names_off, = struct.unpack_from('<Q', h, 0x40)
        ent_off, deps_off, depidx_off = struct.unpack_from('<3Q', h, 0x50)
        f.seek(names_off); n, = struct.unpack('<Q', f.read(8))
        offs = struct.unpack(f'<{n}Q', f.read(8 * n)); base = f.tell()
        blob = f.read(deps_off - base)
        f.seek(depidx_off + 4 * ndepidx); stridx = struct.unpack(f'<{nstridx}Q', f.read(8 * nstridx))
        f.seek(ent_off); raw = f.read(ENTRY * nent)
    if len(raw) != ENTRY * nent or len(stridx) != nstridx: raise Error(f'{path}: truncated')

    def string(k):
        o = offs[stridx[k]]; e = blob.index(b'\0', o)
        return blob[o:e].decode('utf-8', 'replace')
    out = []
    for i in range(nent):
        e = raw[i * ENTRY:(i + 1) * ENTRY]
        si, = struct.unpack_from('<q', e, 0x20)
        off, stored, size = struct.unpack_from('<qqq', e, 0x38)
        out.append((i, string(si), string(si + 1), off, stored, size, e[0x70]))
    return out


def read(f, off, stored, size, comp, oodle, where):
    """An entry's data: stored, or Oodle Kraken (compression 2) through oodle(stored bytes, size) → bytes or None"""
    f.seek(off); d = f.read(stored)
    if len(d) != stored: raise Error(f'{where}: data past the end of the container')
    if comp == 0: return d
    if comp != 2: raise Error(f'{where}: compression {comp} is not read')
    u = oodle(d, size)
    if u is None or len(u) != size: raise Error(f'{where}: Oodle stream not decoded')
    return u
