"""Tests for the store screenshot helpers. Run: python3 android/tools/test_store_shots.py"""
import os
import pathlib
import struct
import sys
import tempfile
import unittest
import zlib

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parent))
import store_shots  # noqa: E402


def blank_png(path, w, h):
    raw = b"".join(b"\x00" + b"\x00\x00\x00" * w for _ in range(h))
    def chunk(kind, data):
        return struct.pack(">I", len(data)) + kind + data + struct.pack(">I", zlib.crc32(kind + data))
    with open(path, "wb") as f:
        f.write(b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", w, h, 8, 2, 0, 0, 0))
                + chunk(b"IDAT", zlib.compress(raw)) + chunk(b"IEND", b""))


class LetterboxTest(unittest.TestCase):
    def test_exact_size_needs_no_crop(self):
        self.assertIsNone(store_shots.letterbox((1080, 2160), (1080, 2160)))

    def test_taller_capture_crops_the_centred_screen(self):
        self.assertEqual(store_shots.letterbox((1080, 2340), (1080, 2160)), (0, 90, 1080, 2250))

    def test_other_sizes_are_not_guessed(self):
        self.assertIsNone(store_shots.letterbox((1440, 3120), (1080, 2160)))
        self.assertIsNone(store_shots.letterbox((1080, 1920), (1080, 2160)))
        self.assertIsNone(store_shots.letterbox(None, (1080, 2160)))


class PngSizeTest(unittest.TestCase):
    def test_reads_the_header(self):
        with tempfile.TemporaryDirectory() as d:
            p = os.path.join(d, "a.png")
            blank_png(p, 12, 30)
            self.assertEqual(store_shots.png_size(p), (12, 30))

    def test_rejects_non_png(self):
        with tempfile.TemporaryDirectory() as d:
            p = os.path.join(d, "a.png")
            with open(p, "wb") as f:
                f.write(b"not a png at all, no header here")
            self.assertIsNone(store_shots.png_size(p))

    @unittest.skipUnless(__import__("importlib.util").util.find_spec("PIL"), "Pillow not installed")
    def test_crop_keeps_the_box(self):
        with tempfile.TemporaryDirectory() as d:
            p = os.path.join(d, "a.png")
            blank_png(p, 12, 30)
            store_shots.crop(p, store_shots.letterbox((12, 30), (12, 20)))
            self.assertEqual(store_shots.png_size(p), (12, 20))


if __name__ == "__main__":
    unittest.main()
