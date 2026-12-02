"""SWITCHU(upstream-candidate): Telltale Tool's archives (.ttarch2) and effect packs (.t3fxpack), for shader_split.py.

The Wolf Among Us Remastered (0100E000276F6000, Telltale Tool for the Switch, SDK 22) keeps its RomFS in .ttarch2 archives; every NVN shader is in one effect pack,
Fables_nx_base_Shaders.t3fxpack, the only member of Fables_nx_base_Shaders.ttarch2.

An archive is a byte stream behind a 12-byte header:
  'NCTT', u64 length                     the stream stored as it is
  'ZCTT', u32 chunk size, u32 count      the stream in chunks of chunk size (the last one shorter), each raw deflate (or zlib), followed by count + 1 u64 offsets
                                         from the 'ZCTT': chunk i is [offset i, offset i + 1), offset 0 is the end of the table
  'ECTT'                                 the same chunks enciphered: not read
The stream is a TTA4 archive: '4ATT' (the tag's bytes reversed, as Telltale writes them), u32 name table length, u32 count, count entries {u64 name CRC64, u64 offset, u32 length, u32 0, u16 name block,
u16 name offset} (28 bytes), the name table (NUL-terminated names, the block in units of 0x10000), then the members' data, each at its offset from the end of
the name table. A member can itself be a ZCTT stream (the effect pack is).

An effect pack: u32 0x844FF3C8, u32 version (218), u32 program count, u32 shader count, u32 the first shader's offset, 24 bytes, then one 32-byte record per
shader {u32 offset, u32 length, 24 bytes} (the third word is 0, 1 or 3, but not the stage: 557 shaders' control sections say otherwise). The shaders follow one another from the first shader's offset; each holds
a small header, its code area, then its control section, which ends the shader. The programs (vertex and pixel shader pairs, between the records and the
first shader) are not read: shader_split.py pairs the shaders as separable ones.
"""
import struct, zlib


class Error(Exception):
    pass


class Stream:
    """An archive's byte stream: read(offset, length) → bytes. pread(offset, length) reads the file; the stream's header is at `at`, the file ends at `end`."""

    def __init__(self, pread, at, end, where):
        self.pread, self.where, self.cache = pread, where, {}
        tag = pread(at, 4)
        if tag == b'NCTT':
            (self.size,) = struct.unpack('<Q', pread(at + 4, 8))
            self.base, self.chunks = at + 12, None
            if self.base + self.size > end: raise Error(f'{where}: NCTT stream of {self.size:#x} bytes runs past the file ({end:#x})')
        elif tag == b'ZCTT':
            self.csz, n = struct.unpack('<II', pread(at + 4, 8))
            if not 0x400 <= self.csz <= 1 << 24 or not 0 < n <= (end - at) // 2: raise Error(f'{where}: ZCTT with chunk size {self.csz:#x} and {n} chunks')
            offs = struct.unpack(f'<{n + 1}Q', pread(at + 12, 8 * (n + 1)))
            if offs[0] != 12 + 8 * (n + 1) or any(b < a for a, b in zip(offs, offs[1:])) or at + offs[-1] > end:
                raise Error(f'{where}: ZCTT chunk offsets are not in order inside the file')
            self.chunks = [(at + a, b - a) for a, b in zip(offs, offs[1:])]
            self.size = n * self.csz   # at most: the last chunk can be shorter
        elif tag == b'ECTT':
            raise Error(f'{where}: an enciphered archive (ECTT): not read')
        else:
            raise Error(f'{where}: {tag!r} is not a Telltale archive stream (NCTT, ZCTT)')

    def chunk(self, i):
        if i in self.cache: return self.cache[i]
        if i >= len(self.chunks): raise Error(f'{self.where}: read past the last of {len(self.chunks)} chunks')
        a, n = self.chunks[i]
        c = self.pread(a, n)
        for wbits in (-15, 15):
            try:
                out = zlib.decompress(c, wbits); break
            except zlib.error:
                pass
        else:
            raise Error(f'{self.where}: chunk {i} ({n} bytes at {a:#x}) is neither raw deflate nor zlib')
        if len(out) != self.csz and i + 1 < len(self.chunks): raise Error(f'{self.where}: chunk {i} decodes to {len(out)} bytes, not {self.csz}')
        if len(self.cache) > 8: self.cache.clear()
        self.cache[i] = out
        return out

    def read(self, o, n):
        if self.chunks is None:
            if o + n > self.size: raise Error(f'{self.where}: read of {n:#x} bytes at {o:#x} past the stream ({self.size:#x})')
            return self.pread(self.base + o, n)
        out = bytearray()
        while n:
            i, r = divmod(o, self.csz)
            take = self.chunk(i)[r:r + n]
            if not take: raise Error(f'{self.where}: read past the stream\'s end at {o:#x}')
            out += take; o += len(take); n -= len(take)
        return bytes(out)


def bytes_pread(d):
    return lambda o, n: d[o:o + n]


def members(s, where):
    """A TTA4 archive's members: [(name, offset in the stream, length)]"""
    h = s.read(0, 12)
    if h[:4] != b'4ATT': raise Error(f'{where}: a {h[3::-1]!r} archive: only TTA4 is read')
    names_len, count = struct.unpack_from('<II', h, 4)
    if count > 1 << 20 or names_len > 1 << 28: raise Error(f'{where}: TTA4 with {count} members and a {names_len:#x}-byte name table')
    tab = s.read(12, 28 * count)
    names = s.read(12 + 28 * count, names_len)
    data = 12 + 28 * count + names_len
    out = []
    for i in range(count):
        _crc, off, n, _z, block, at = struct.unpack_from('<QQIIHH', tab, 28 * i)
        p = block * 0x10000 + at
        e = names.find(b'\0', p)
        if not 0 <= p < len(names) or e < 0: raise Error(f'{where}: member {i}\'s name at {p:#x} is outside the name table')
        out.append((names[p:e].decode('utf-8', 'replace'), data + off, n))
    return out


def member(s, off, n, where):
    """A member's bytes, its own ZCTT stream decoded"""
    d = s.read(off, n)
    if d[:4] == b'ZCTT':
        z = Stream(bytes_pread(d), 0, len(d), where)
        d = b''.join(z.chunk(i) for i in range(len(z.chunks)))
    return d


T3FX = 0x844FF3C8


def t3fxpack_shaders(d, where):
    """An effect pack's shaders: [(index, the shader's bytes)]"""
    if len(d) < 0x2c: raise Error(f'{where}: {len(d)} bytes: too short for an effect pack')
    magic, version, _programs, count, first = struct.unpack_from('<5I', d, 0)
    if magic != T3FX: raise Error(f'{where}: magic {magic:#x}: not an effect pack')
    if 0x2c + 0x20 * count > first or first > len(d): raise Error(f'{where}: version {version}: {count} records do not end before the first shader at {first:#x}')
    out, at = [], first
    for i in range(count):
        o, n = struct.unpack_from('<2I', d, 0x2c + 0x20 * i)
        if o != at or o + n > len(d): raise Error(f'{where}: version {version}: shader {i} at {o:#x} ({n} bytes) does not follow the one before it (expected {at:#x})')
        out.append((i, d[o:o + n])); at = o + n
    return out
