#!/usr/bin/env python3
"""Renders the same course lines with several voices so they can be compared by ear.

    python3 lab.py                 # every engine that is reachable or has a key
    python3 lab.py gemini azure    # only these engines

Free engines: VOICEVOX (127.0.0.1:50021) and AivisSpeech (127.0.0.1:10101), both in Docker, and
Kokoro for English (kokoro_en.py, run separately). Cloud engines read their keys from
~/.config/renshuu-islands/keys.env; a key is sent only in a request header to its own provider and
is never printed. Requests mirror the Android app's (core/providers/*.kt) so a working sample here
also shows that the app's request shape works.

Output goes to $VOICE_LAB_OUT (default tools/voice-lab/out/, ignored by Git):
samples/<voice>/<line>-<lang>.mp3 (loudness-normalised so voices compare fairly), results.json and
index.html. Generated audio is never committed: several voices have their own licence terms.
KanaPanel's voice server is used only when KANAPANEL_TTS_URL is set in the keys file; its key is on
the Gemini free tier (3 requests a minute, 10 a day), so it is for a handful of samples only.
"""
import base64, html, io, json, os, subprocess, sys, time, urllib.error, urllib.parse, urllib.request, wave
from pathlib import Path

HERE = Path(__file__).resolve().parent
LINES = json.loads((HERE / "lines.json").read_text())
OUT_DIR = Path(os.environ.get("VOICE_LAB_OUT", HERE / "out")).expanduser().resolve()
OUT = OUT_DIR / "samples"
KEYS_FILE = Path.home() / ".config/renshuu-islands/keys.env"
UA = {"User-Agent": "renshuu-voice-lab/1"}
JA_STYLE = "clear natural standard Japanese with Tokyo pronunciation"
EN_STYLE = "clear natural British English"


def keys():
    k = {}
    if KEYS_FILE.exists():
        for line in KEYS_FILE.read_text().splitlines():
            if "=" in line and not line.lstrip().startswith("#"):
                name, _, value = line.partition("=")
                if value.strip():
                    k[name.strip()] = value.strip()
    return k


def call(method, url, headers=None, body=None, timeout=120):
    data = body if isinstance(body, (bytes, type(None))) else json.dumps(body).encode()
    h = dict(UA, **(headers or {}))
    if body is not None and not isinstance(body, bytes):
        h.setdefault("Content-Type", "application/json")
    req = urllib.request.Request(url, data=data, method=method, headers=h)
    try:
        with urllib.request.urlopen(req, timeout=timeout) as r:
            return r.read(), r.headers.get("Content-Type", "")
    except urllib.error.HTTPError as e:
        detail = e.read()[:300].decode("utf-8", "replace")
        raise RuntimeError(f"HTTP {e.code}: {detail}") from None


def pcm_to_wav(pcm, rate=24000):
    buf = io.BytesIO()
    with wave.open(buf, "wb") as w:
        w.setnchannels(1); w.setsampwidth(2); w.setframerate(rate); w.writeframes(pcm)
    return buf.getvalue()


def save(voice_slug, line_id, lang, audio):
    d = OUT / voice_slug
    d.mkdir(parents=True, exist_ok=True)
    dst = d / f"{line_id}-{lang}.mp3"
    subprocess.run(["ffmpeg", "-v", "error", "-y", "-i", "pipe:0", "-af", "loudnorm=I=-16:TP=-1.5:LRA=11",
                    "-ar", "44100", "-ac", "1", "-b:a", "128k", str(dst)], input=audio, check=True)
    return dst


# ---------- free, local (VOICEVOX-compatible API) ----------

def local_engine(base, wanted, limit):
    try:
        speakers = json.loads(call("GET", f"{base}/speakers", timeout=10)[0])
    except Exception:
        return []
    styles = []
    for sp in speakers:
        for st in sp["styles"]:
            styles.append((sp["name"], st["name"], st["id"]))
    chosen = [s for w in wanted for s in styles if (s[0], s[1]) == w] or styles[:limit]
    return chosen[:limit]


def local_say(base, style_id, text):
    q = urllib.parse.urlencode({"text": text, "speaker": style_id})
    query = json.loads(call("POST", f"{base}/audio_query?{q}", body=b"")[0])
    wav, _ = call("POST", f"{base}/synthesis?speaker={style_id}", body=query)
    return wav


# ---------- cloud ----------

def gemini_models(key):
    names = []
    url = "https://generativelanguage.googleapis.com/v1beta/models?pageSize=1000"
    for m in json.loads(call("GET", url, {"x-goog-api-key": key})[0]).get("models", []):
        if "tts" in m["name"]:
            names.append(m["name"].removeprefix("models/"))
    return names


def gemini_say(key, model, voice, text, lang):
    style = JA_STYLE if lang == "ja" else EN_STYLE
    base = "https://generativelanguage.googleapis.com/v1beta"
    if model.startswith(("gemini-2.5", "gemini-3.1")):  # generateContent, as GeminiTts.isLegacy
        body = {"contents": [{"parts": [{"text": f"Read the following text in {style}. Speak only the text: {text}"}]}],
                "generationConfig": {"responseModalities": ["AUDIO"],
                                     "speechConfig": {"voiceConfig": {"prebuiltVoiceConfig": {"voiceName": voice}}}}}
        data = json.loads(call("POST", f"{base}/models/{model}:generateContent", {"x-goog-api-key": key}, body)[0])
        part = next(p["inlineData"] for c in data["candidates"] for p in c["content"]["parts"] if "inlineData" in p)
        raw = base64.b64decode(part["data"])
        mime = part.get("mimeType", "audio/l16;rate=24000").lower()
        rate = int(mime.split("rate=")[1].split(";")[0]) if "rate=" in mime else 24000
        return raw if "wav" in mime else pcm_to_wav(raw, rate)
    body = {"model": model, "store": False,
            "input": [{"type": "user_input", "content": [{"type": "text", "text": text, "annotations": [
                {"type": "speech_metadata", "style": f"Use {style}. Read the text exactly; do not translate it."}]}]}],
            "response_format": {"type": "audio", "mime_type": "audio/wav"},
            "generation_config": {"speech_config": [{"voice": voice}]}}
    data = json.loads(call("POST", f"{base}/interactions", {"x-goog-api-key": key, "Api-Revision": "2026-05-20"}, body)[0])
    parts = [c for s in data.get("steps", []) if s.get("type") == "model_output" for c in s.get("content", []) if c.get("type") == "audio"]
    part = parts[-1]
    raw = base64.b64decode(part["data"])
    mime = part.get("mime_type", "audio/wav").lower()
    return raw if "wav" in mime else pcm_to_wav(raw, part.get("sample_rate", 24000))


def kanapanel_say(url, voice, text):
    audio, ctype = call("POST", url, body={"text": text, "voice": voice, "kind": "sentence"})
    if "audio/" not in ctype:
        raise RuntimeError(f"no audio ({ctype}): {audio[:200]!r}")
    time.sleep(1)
    return audio


def azure_say(key, region, voice, text, lang):
    xml_lang = "ja-JP" if lang == "ja" else "en-GB"
    ssml = (f"<speak version='1.0' xml:lang='{xml_lang}'><voice name='{voice}'>{html.escape(text)}</voice></speak>").encode()
    wav, _ = call("POST", f"https://{region}.tts.speech.microsoft.com/cognitiveservices/v1",
                  {"Ocp-Apim-Subscription-Key": key, "Content-Type": "application/ssml+xml",
                   "X-Microsoft-OutputFormat": "riff-24khz-16bit-mono-pcm"}, ssml)
    return wav


def openai_say(key, voice, text, lang):
    style = JA_STYLE if lang == "ja" else EN_STYLE
    pcm, _ = call("POST", "https://api.openai.com/v1/audio/speech", {"Authorization": f"Bearer {key}"},
                  {"model": "gpt-4o-mini-tts", "voice": voice, "input": text, "response_format": "pcm",
                   "instructions": f"Speak in {style}. Read the text exactly; do not translate it."})
    return pcm_to_wav(pcm)


def eleven_voices(key, limit):
    data = json.loads(call("GET", "https://api.elevenlabs.io/v1/voices", {"xi-api-key": key})[0])
    return [(v["name"], v["voice_id"]) for v in data.get("voices", [])][:limit]


def eleven_say(key, voice_id, text, lang):
    mp3, _ = call("POST", f"https://api.elevenlabs.io/v1/text-to-speech/{voice_id}?output_format=mp3_44100_128",
                  {"xi-api-key": key}, {"text": text, "model_id": "eleven_multilingual_v2"})
    return mp3


# ---------- run ----------

def plan(k, only):
    """(slug, label, engine, note, langs, say(text, lang) -> audio bytes)"""
    voices = []
    use = lambda name: not only or name in only
    if use("voicevox"):
        base = "http://127.0.0.1:50021"
        wanted = [("No.7", "ノーマル"), ("青山龍星", "ノーマル"), ("冥鳴ひまり", "ノーマル"), ("ずんだもん", "ノーマル")]
        for sp, st, sid in local_engine(base, wanted, 4):
            voices.append((f"voicevox-{sid}", f"{sp} ({st})", "VOICEVOX", "Free, runs on this PC. Each voice has its own terms; most need a credit line.",
                           ["ja"], lambda t, l, sid=sid: local_say(base, sid, t)))
    if use("aivis"):
        base = "http://127.0.0.1:10101"
        for sp, st, sid in local_engine(base, [("まお", "ノーマル"), ("まお", "おちつき"), ("コハク", "ノーマル")], 3):
            voices.append((f"aivis-{sid}", f"{sp} ({st})", "AivisSpeech", "Free, runs on this PC. Check the model's licence.",
                           ["ja"], lambda t, l, sid=sid: local_say(base, sid, t)))
    if use("kanapanel") and "KANAPANEL_TTS_URL" in k:
        url = k["KANAPANEL_TTS_URL"]
        for v in ["Kore", "Zephyr", "Puck", "Charon", "Fenrir"]:
            voices.append((f"kanapanel-{v.lower()}", v, "KanaPanel server (gemini-3.8-flash-lite-tts)",
                           "Your KanaPanel deployment: Gemini on its key, manga-dialogue style prompt. Japanese only.",
                           ["ja"], lambda t, l, v=v: kanapanel_say(url, v, t)))
    if use("gemini") and "GEMINI_API_KEY" in k:
        key = k["GEMINI_API_KEY"]
        models = gemini_models(key)
        print("Gemini speech models:", ", ".join(models) or "none listed")
        model = "gemini-3.8-flash-tts" if "gemini-3.8-flash-tts" in models or not models else sorted(models)[-1]
        for v in ["Kore", "Zephyr", "Puck", "Charon", "Fenrir", "Aoede", "Leda"]:
            voices.append((f"gemini-{v.lower()}", f"{v}", f"Gemini ({model})", "Cloud, your key. The voices KanaPanel uses.",
                           ["ja", "en"] if v in ("Kore", "Puck") else ["ja"],
                           lambda t, l, v=v: gemini_say(key, model, v, t, l)))
    if use("azure") and "AZURE_SPEECH_KEY" in k:
        key, region = k["AZURE_SPEECH_KEY"], k.get("AZURE_SPEECH_REGION", "japaneast")
        for v, langs in [("ja-JP-NanamiNeural", ["ja"]), ("ja-JP-KeitaNeural", ["ja"]), ("ja-JP-MasaruMultilingualNeural", ["ja"]),
                         ("en-GB-SoniaNeural", ["en"]), ("en-GB-RyanNeural", ["en"])]:
            voices.append((f"azure-{v.lower()}", v.split("-")[2].replace("Neural", ""), "Azure Speech", "Cloud, your key. Free tier 0.5 M characters a month.",
                           langs, lambda t, l, v=v: azure_say(key, region, v, t, l)))
    if use("openai") and "OPENAI_API_KEY" in k:
        key = k["OPENAI_API_KEY"]
        for v in ["coral", "nova", "ash"]:
            voices.append((f"openai-{v}", v, "OpenAI gpt-4o-mini-tts", "Cloud, your key.", ["ja", "en"] if v == "coral" else ["ja"],
                           lambda t, l, v=v: openai_say(key, v, t, l)))
    if use("eleven") and "ELEVENLABS_API_KEY" in k:
        key = k["ELEVENLABS_API_KEY"]
        for name, vid in eleven_voices(key, 2):
            voices.append((f"eleven-{vid[:8]}", name, "ElevenLabs Multilingual v2", "Cloud, your key. Uses plan credits.", ["ja", "en"],
                           lambda t, l, vid=vid: eleven_say(key, vid, t, l)))
    return voices


def main():
    only = set(sys.argv[1:])
    results_path = OUT_DIR / "results.json"
    results = json.loads(results_path.read_text()) if results_path.exists() else {}
    for slug, label, engine, note, langs, say in plan(keys(), only):
        entry = results.setdefault(slug, {"label": label, "engine": engine, "note": note, "clips": {}, "errors": {}})
        entry.update(label=label, engine=engine, note=note)
        for line in LINES:
            for lang in langs:
                clip = f"{line['id']}-{lang}"
                if clip in entry["clips"] and (OUT_DIR / entry["clips"][clip]["path"]).exists():
                    continue
                t0 = time.time()
                try:
                    dst = save(slug, line["id"], lang, say(line[lang], lang))
                    entry["clips"][clip] = {"path": str(dst.relative_to(OUT_DIR)), "seconds": round(time.time() - t0, 1)}
                    entry["errors"].pop(clip, None)
                    print(f"ok   {slug:34} {clip}")
                except Exception as e:
                    entry["errors"][clip] = str(e)[:300]
                    print(f"FAIL {slug:34} {clip}: {str(e)[:160]}")
        results_path.write_text(json.dumps(results, ensure_ascii=False, indent=1))
    write_page(results)


def write_page(results):
    esc = html.escape
    rows = []
    for line in LINES:
        for lang in ("ja", "en"):
            cells = []
            for slug, r in results.items():
                c = r["clips"].get(f"{line['id']}-{lang}")
                if c:
                    cells.append(f"<div class=v><b>{esc(r['label'])}</b> <span>{esc(r['engine'])}</span>"
                                 f"<audio controls preload=none src='{esc(c['path'])}'></audio></div>")
            if not cells:
                continue
            head = (f"<h3>{esc(line['level'])} · {esc(line['ja'])}</h3><p class=k>{esc(line['kana'])}</p>" if lang == "ja"
                    else f"<h3>English · {esc(line['en'])}</h3>")
            rows.append(f"<section>{head}<div class=grid>{''.join(cells)}</div></section>")
    notes = "".join(f"<li><b>{esc(r['label'])}</b> ({esc(r['engine'])}): {esc(r['note'])}"
                    + (f" <i>{len(r['errors'])} failed: {esc(next(iter(r['errors'].values())))}</i>" if r["errors"] else "") + "</li>"
                    for r in results.values())
    (OUT_DIR / "index.html").write_text(f"""<!doctype html><meta charset=utf-8><title>Renshuu Islands voice comparison</title>
<style>body{{font:16px system-ui;background:#10161c;color:#e8eef2;max-width:1100px;margin:auto;padding:20px}}
h3{{margin:28px 0 2px;font-weight:600}} .k{{color:#9fb3c0;margin:0 0 10px}} .grid{{display:grid;grid-template-columns:repeat(auto-fill,minmax(250px,1fr));gap:10px}}
.v{{background:#1b252e;border-radius:10px;padding:10px}} .v span{{color:#9fb3c0;font-size:13px}} audio{{width:100%;margin-top:6px}} li{{margin:4px 0}} i{{color:#e0b35a}}</style>
<h1>Voice comparison</h1><p>Same course lines, loudness-matched. The kana line shows the intended reading, so listen for misread kanji (for example 何 and 名簿).</p>
{''.join(rows)}<h2>Voices</h2><ul>{notes}</ul>""")
    print("page:", OUT_DIR / "index.html")


if __name__ == "__main__":
    main()
