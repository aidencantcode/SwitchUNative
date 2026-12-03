#!/usr/bin/env python3
"""SWITCHU(upstream-candidate): id Tech 7's container reader (dm/gfx/tools/idcl.py) on a synthetic IDCL version 12 container: the string table, the string
indices behind the dependency indices, the entries' type, name, offsets and compression. DOOM Eternal's 6,008 renderProgResource entries splitting into
8,409 shaders is the check of the real layout; this keeps the offsets from drifting without the game's files."""
import os, struct, sys, tempfile, unittest
sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..', 'gfx', 'tools'))
import idcl


def container(rows, ndepidx=3):
    """rows: [(type, name, data bytes, compression, size)] → the container's bytes"""
    strings = []
    def sid(s):
        if s not in strings: strings.append(s)
        return strings.index(s)
    stridx = []
    for t, n, *_ in rows: stridx += [sid(t), sid(n)]
    blob, offs = b'', []
    for s in strings: offs.append(len(blob)); blob += s.encode() + b'\0'
    names = struct.pack('<Q', len(strings)) + struct.pack(f'<{len(offs)}Q', *offs) + blob
    ent_off = 0x7C
    names_off = ent_off + idcl.ENTRY * len(rows)
    deps_off = names_off + len(names)
    depidx_off = deps_off   # no dependencies
    stridx_off = depidx_off + 4 * ndepidx
    data_off = stridx_off + 8 * len(stridx)
    h = bytearray(0x7C)
    h[:4] = idcl.MAGIC; struct.pack_into('<I', h, 4, 12)
    struct.pack_into('<4I', h, 0x20, len(rows), 0, ndepidx, len(stridx))
    struct.pack_into('<Q', h, 0x40, names_off)
    struct.pack_into('<4Q', h, 0x50, ent_off, deps_off, depidx_off, data_off)
    ents, data, at = b'', b'', data_off
    for k, (t, n, d, comp, size) in enumerate(rows):
        e = bytearray(idcl.ENTRY)
        struct.pack_into('<q', e, 0x20, 2 * k)
        struct.pack_into('<qqq', e, 0x38, at, len(d), size)
        e[0x70] = comp
        ents += bytes(e); data += d; at += len(d)
    return bytes(h) + ents + names + b'\xee' * (4 * ndepidx) + struct.pack(f'<{len(stridx)}Q', *stridx) + data


class IdclTest(unittest.TestCase):
    def setUp(self):
        self.rows = [('image', 'art/a.tga', b'pixels', 0, 6), (idcl.RENDER_PROG, 'pickup$permutation=rpf_skin', b'ZZZ', 2, 9),
                     (idcl.RENDER_PROG, 'editordrawing', b'plain', 0, 5)]
        fd, self.path = tempfile.mkstemp(suffix='.resources'); os.close(fd)
        with open(self.path, 'wb') as f: f.write(container(self.rows))

    def tearDown(self): os.unlink(self.path)

    def test_entries(self):
        es = idcl.entries(self.path)
        self.assertEqual([(e[1], e[2], e[4], e[5], e[6]) for e in es], [(t, n, len(d), s, c) for t, n, d, c, s in self.rows])
        self.assertEqual([e[0] for e in es], [0, 1, 2])

    def test_read(self):
        es = idcl.entries(self.path)
        seen = []
        def oodle(d, n): seen.append((d, n)); return b'decoded!!'
        with open(self.path, 'rb') as f:
            self.assertEqual(idcl.read(f, *es[2][3:7], oodle, 'x'), b'plain')
            self.assertEqual(idcl.read(f, *es[1][3:7], oodle, 'x'), b'decoded!!')
            self.assertEqual(seen, [(b'ZZZ', 9)])
            with self.assertRaises(idcl.Error): idcl.read(f, *es[1][3:7], lambda d, n: None, 'x')
            with self.assertRaises(idcl.Error): idcl.read(f, es[1][3], es[1][4], es[1][5], 3, oodle, 'x')

    def test_not_idcl(self):
        with open(self.path, 'r+b') as f: f.write(b'NOPE')
        with self.assertRaises(idcl.Error): idcl.entries(self.path)


if __name__ == '__main__':
    unittest.main()
