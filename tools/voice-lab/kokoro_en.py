"""Kokoro (Apache-2.0, runs on this PC) for the English lines. Run with:

    uv run --python 3.12 --with kokoro-onnx --with soundfile python kokoro_en.py
"""
import io, json, time
from pathlib import Path

import soundfile as sf
from kokoro_onnx import Kokoro

import lab

MODEL = Path.home() / ".local/opt/kokoro-onnx"
VOICES = [("bf_emma", "Emma", "en-gb"), ("bf_isabella", "Isabella", "en-gb"), ("bm_george", "George", "en-gb"), ("af_heart", "Heart", "en-us")]


def main():
    k = Kokoro(str(MODEL / "kokoro-v1.0.onnx"), str(MODEL / "voices-v1.0.bin"))
    path = lab.OUT_DIR / "results.json"
    results = json.loads(path.read_text()) if path.exists() else {}
    for vid, name, lang in VOICES:
        slug = f"kokoro-{vid}"
        entry = results.setdefault(slug, {"clips": {}, "errors": {}})
        entry.update(label=name, engine=f"Kokoro ({lang})", note="Free, Apache-2.0, runs on this PC (English only here).")
        for line in lab.LINES:
            t0 = time.time()
            samples, rate = k.create(line["en"], voice=vid, speed=1.0, lang=lang)
            buf = io.BytesIO()
            sf.write(buf, samples, rate, format="WAV")
            dst = lab.save(slug, line["id"], "en", buf.getvalue())
            entry["clips"][f"{line['id']}-en"] = {"path": str(dst.relative_to(lab.OUT_DIR)), "seconds": round(time.time() - t0, 1)}
            print(f"ok   {slug:34} {line['id']}-en")
    path.write_text(json.dumps(results, ensure_ascii=False, indent=1))
    lab.write_page(results)


if __name__ == "__main__":
    main()
