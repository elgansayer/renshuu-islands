import test from 'node:test';
import assert from 'node:assert/strict';
import { readFile } from 'node:fs/promises';
import vm from 'node:vm';

const source = await readFile(new URL('../src/engine.js', import.meta.url), 'utf8');

class Clock {
  now = 0;
  next = 1;
  tasks = new Map();
  setTimeout(fn, delay = 0) {
    const id = this.next++;
    this.tasks.set(id, { at: this.now + delay, fn });
    return id;
  }
  clearTimeout(id) { this.tasks.delete(id); }
  advance(ms) {
    const end = this.now + ms;
    for (let count = 0; count < 1000; count++) {
      const entry = [...this.tasks].filter(([, task]) => task.at <= end).sort((a, b) => a[1].at - b[1].at)[0];
      if (!entry) { this.now = end; return; }
      const [id, task] = entry;
      this.tasks.delete(id);
      this.now = task.at;
      task.fn();
    }
    throw new Error('Timer loop did not settle.');
  }
}
class Visibility {
  hidden = false;
  listeners = new Map();
  addEventListener(type, fn) {
    if (!this.listeners.has(type)) this.listeners.set(type, new Set());
    this.listeners.get(type).add(fn);
  }
  removeEventListener(type, fn) { this.listeners.get(type)?.delete(fn); }
  setHidden(hidden) {
    this.hidden = hidden;
    for (const fn of [...(this.listeners.get('visibilitychange') || [])]) fn();
  }
  count() { return [...this.listeners.values()].reduce((sum, set) => sum + set.size, 0); }
}
function fixtureResponse(url) {
  if (url.includes('/interactions')) return Response.json({ steps: [{
    type: 'model_output', content: [{ type: 'audio', mime_type: 'audio/wav', data: 'UklGRgAAAAA=' }],
  }] });
  if (url.includes(':generateContent')) return Response.json({ candidates: [{ content: {
    parts: [{ inlineData: { mimeType: 'audio/l16;rate=24000', data: 'AAABAA==' } }],
  } }] });
  return new Response(new Uint8Array([82, 73, 70, 70, 1, 2]), { headers: { 'Content-Type': 'audio/mpeg' } });
}
function runtime(settings = {}, fetchOverride) {
  const clock = new Clock(), document = new Visibility();
  const requests = [], utterances = [], media = [], revoked = [], statuses = [];
  let cancelCount = 0, urlCount = 0;
  class Utterance { constructor(text) { this.text = text; } }
  class FakeAudio {
    constructor(url) { this.src = url; this.paused = true; media.push(this); }
    play() { this.paused = false; return Promise.resolve(); }
    pause() { this.paused = true; }
    removeAttribute(name) { if (name === 'src') this.src = ''; }
    load() {}
  }
  class TestURL extends URL {
    static createObjectURL() { return 'blob:test-' + ++urlCount; }
    static revokeObjectURL(url) { revoked.push(url); }
  }
  const window = {
    document,
    performance: { now: () => clock.now },
    navigator: { onLine: true },
    SpeechSynthesisUtterance: Utterance,
    speechSynthesis: {
      getVoices: () => [
        { name: 'Device Japanese', lang: 'ja-JP', voiceURI: 'jp', localService: true },
        { name: 'Device English', lang: 'en-GB', voiceURI: 'en', localService: true },
      ],
      speak: utterance => { utterances.push(utterance); },
      resume() {},
      cancel() { cancelCount++; },
    },
  };
  const context = vm.createContext({
    window, console, Blob, Response, DOMException, AbortController,
    Uint8Array, ArrayBuffer, DataView, atob, URL: TestURL, Audio: FakeAudio,
    setTimeout: clock.setTimeout.bind(clock), clearTimeout: clock.clearTimeout.bind(clock),
    fetch: async (url, init) => {
      requests.push({ url, init });
      return fetchOverride ? fetchOverride(url, init) : fixtureResponse(url);
    },
  });
  vm.runInContext(source, context);
  const engine = new window.RIEngine({ getSettings: () => settings, onStatus: status => statuses.push(status) });
  const cache = new Map(), keysRead = [];
  engine.cacheGet = async key => { keysRead.push(key); return cache.get(key) || null; };
  engine.cachePut = async (key, blob) => { cache.set(key, blob); return true; };
  return { engine, window, clock, document, requests, utterances, media, revoked, statuses, cache, keysRead, get cancelCount() { return cancelCount; } };
}
const signal = () => new AbortController().signal;

test('Japanese v2 cache entries remain usable without keys or network', async () => {
  const s = { provider: 'azure', azureRegion: 'japaneast', azureVoice: 'ja-JP-NanamiNeural' };
  const r = runtime(s);
  const text = '毎朝七時に起きます。';
  const key = JSON.stringify(['ri-audio-v2', 'azure', 'https://japaneast.tts.speech.microsoft.com/cognitiveservices/v1', 'neural', 'ja-JP-NanamiNeural', text]);
  const clip = new Blob(['cached'], { type: 'audio/mpeg' });
  r.cache.set(key, clip);
  const actual = await r.engine.audioBlob(text, s, signal());
  assert.equal(actual.blob, clip);
  assert.equal(actual.cached, true);
  assert.equal(actual.lang, 'ja-JP');
  assert.deepEqual(r.keysRead, [key]);
  assert.equal(r.requests.length, 0);
  assert.equal(r.utterances.length, 0);
});

test('English Azure uses English SSML, a real English voice, and a separate language cache key', async () => {
  const s = { provider: 'azure', azureKey: 'fixture', azureVoice: 'ja-JP-NanamiNeural' }, r = runtime(s);
  const gb = await r.engine.audioBlob('Tea & coffee.', s, signal(), { lang: 'en-GB' });
  assert.equal(gb.lang, 'en-GB');
  assert.match(r.requests[0].init.body, /xml:lang="en-GB"/);
  assert.match(r.requests[0].init.body, /name="en-GB-SoniaNeural"/);
  assert.match(r.requests[0].init.body, /Tea &amp; coffee/);
  assert.ok(!r.requests[0].init.body.includes('Nanami'));
  assert.ok(r.keysRead[0].includes('"en-GB-SoniaNeural","en-GB"'));
  const cached = await r.engine.audioBlob('Tea & coffee.', { ...s, azureKey: '' }, signal(), { lang: 'en-GB' });
  assert.equal(cached.cached, true);
  assert.equal(r.requests.length, 1);
  await r.engine.audioBlob('Tea & coffee.', s, signal(), { lang: 'en-US' });
  assert.match(r.requests[1].init.body, /name="en-US-JennyNeural"/);
  assert.match(r.requests[1].init.body, /xml:lang="en-US"/);
  assert.notEqual(r.keysRead[0], r.keysRead[2]);
});

test('Explicit English voice choice is represented in both request and cache', async () => {
  const s = { provider: 'azure', azureKey: 'fixture', azureEnglishVoice: 'en-GB-RyanNeural' }, r = runtime(s);
  await r.engine.audioBlob('I work from home.', s, signal(), { lang: 'en-GB' });
  assert.match(r.requests[0].init.body, /en-GB-RyanNeural/);
  assert.ok(r.keysRead[0].includes('en-GB-RyanNeural'));
  await assert.rejects(() => r.engine.audioBlob('Hello.', { ...s, azureEnglishVoice: 'ja-JP-NanamiNeural' }, signal(), { lang: 'en-GB' }), /English Azure voice/);
  assert.equal(r.requests.length, 1);
});

test('Gemini English and Japanese have distinct prompts/cache, and English honors its voice', async () => {
  const s = { provider: 'gemini', geminiKey: 'fixture', geminiVoice: 'Kore', geminiEnglishVoice: 'Puck' }, r = runtime(s);
  await r.engine.audioBlob('OK', s, signal());
  await r.engine.audioBlob('OK', s, signal(), { lang: 'en-GB' });
  const jp = JSON.parse(r.requests[0].init.body), en = JSON.parse(r.requests[1].init.body);
  assert.match(jp.input[0].content[0].annotations[0].style, /Japanese/);
  assert.match(en.input[0].content[0].annotations[0].style, /British English/);
  assert.equal(en.generation_config.speech_config[0].voice, 'Puck');
  assert.equal(en.input[0].content[0].text, 'OK');
  assert.equal(en.store, false);
  assert.ok(r.keysRead[0].startsWith('["ri-audio-v2"'));
  assert.ok(r.keysRead[1].includes('"Puck","en-GB"'));
  assert.notEqual(r.keysRead[0], r.keysRead[1]);
});

test('Legacy Gemini PCM English requests retain WAV conversion', async () => {
  const s = { provider: 'gemini', geminiKey: 'fixture', geminiModel: 'gemini-2.5-pro-preview-tts' }, r = runtime(s);
  const clip = await r.engine.audioBlob('Good morning.', s, signal(), { lang: 'en-US' });
  const body = JSON.parse(r.requests[0].init.body);
  assert.match(body.contents[0].parts[0].text, /American English/);
  assert.equal(clip.blob.type, 'audio/wav');
  const header = new DataView(await clip.blob.arrayBuffer());
  assert.equal(header.getUint32(24, true), 24000);
  assert.equal(header.getUint32(40, true), 4);
});

test('OpenAI English requests use English instructions and selected English voice', async () => {
  const s = { provider: 'openai', openaiKey: 'fixture', openaiVoice: 'coral', openaiEnglishVoice: 'sage' }, r = runtime(s);
  await r.engine.audioBlob('I drink coffee at home.', s, signal(), { lang: 'en-GB' });
  const body = JSON.parse(r.requests[0].init.body);
  assert.equal(body.input, 'I drink coffee at home.');
  assert.equal(body.voice, 'sage');
  assert.match(body.instructions, /British English/);
  assert.ok(!body.instructions.includes('Japanese'));
  assert.ok(r.keysRead[0].includes('"sage","en-GB"'));
});

test('ElevenLabs keeps Japanese v2 and explicitly requests English on a supported model', async () => {
  const s = { provider: 'eleven', elevenKey: 'fixture', elevenVoiceId: 'native-jp', elevenEnglishVoiceId: 'native-en' }, r = runtime(s);
  await r.engine.audioBlob('おはよう。', s, signal());
  await r.engine.audioBlob('Good morning.', s, signal(), { lang: 'en-GB' });
  const jp = JSON.parse(r.requests[0].init.body), en = JSON.parse(r.requests[1].init.body);
  assert.equal(jp.model_id, 'eleven_multilingual_v2');
  assert.equal('language_code' in jp, false);
  assert.equal(en.model_id, 'eleven_flash_v2_5');
  assert.equal(en.language_code, 'en');
  assert.equal(en.apply_text_normalization, 'on');
  assert.match(r.requests[1].url, /native-en/);
  assert.ok(r.keysRead[1].includes('"native-en","en-GB"'));
});

test('Local Japanese-only providers reject English before speaker discovery or speech fallback', async () => {
  for (const provider of ['aivis', 'voicevox']) {
    const s = { provider }, r = runtime(s);
    await assert.rejects(() => r.engine.audioBlob('Hello.', s, signal(), { lang: 'en-GB' }), /Japanese-only prepared sessions/);
    assert.equal(r.requests.length, 0);
    assert.equal(r.utterances.length, 0);
    assert.equal(r.keysRead.length, 0);
  }
});

test('Prepared clips never silently fall back on missing keys, unsupported languages, or provider failure', async () => {
  const s = { provider: 'gemini' }, r = runtime(s);
  await assert.rejects(() => r.engine.audioBlob('Hello.', s, signal(), { lang: 'en-GB' }), /API key/);
  await assert.rejects(() => r.engine.audioBlob('Bonjour.', s, signal(), { lang: 'fr-FR' }), /Japanese and English only/);
  await assert.rejects(() => r.engine.audioBlob('Hello.', { provider: 'browser' }, signal(), { lang: 'en-GB' }), /cannot be cached/);
  assert.equal(r.requests.length, 0);
  assert.equal(r.utterances.length, 0);
  const denied = runtime({ provider: 'openai', openaiKey: 'fixture' }, () => new Response('private provider error body', { status: 401 }));
  await assert.rejects(() => denied.engine.audioBlob('Hello.', { provider: 'openai', openaiKey: 'fixture' }, signal(), { lang: 'en-GB' }), /rejected the API key/);
  assert.equal(denied.utterances.length, 0);
  assert.ok(denied.statuses.every(value => !value.includes('private provider error body')));
});

test('Abort during English audio download settles without caching or device fallback', async () => {
  const ctrl = new AbortController();
  const s = { provider: 'openai', openaiKey: 'fixture' };
  const r = runtime(s, (url, init) => new Promise((resolve, reject) => {
    init.signal.addEventListener('abort', () => reject(new DOMException('Canceled', 'AbortError')), { once: true });
  }));
  const pending = r.engine.audioBlob('Hello.', s, ctrl.signal, { lang: 'en-GB' });
  await Promise.resolve(); await Promise.resolve(); await Promise.resolve();
  ctrl.abort();
  await assert.rejects(() => pending, error => error.name === 'AbortError');
  assert.equal(r.cache.size, 0);
  assert.equal(r.utterances.length, 0);
  assert.equal(r.clock.tasks.size, 0);
});

test('Device speech watchdog excludes hidden time and never repeats the utterance on return', async () => {
  const r = runtime({ provider: 'browser' });
  const pending = r.engine.browserSpeak('こんにちは。', 'ja-JP', 1, signal(), {});
  let done = false;
  pending.then(() => { done = true; }, () => { done = true; });
  assert.equal(r.utterances.length, 1);
  r.clock.advance(5000);
  r.document.setHidden(true);
  r.clock.advance(600000);
  await Promise.resolve();
  assert.equal(done, false);
  assert.equal(r.cancelCount, 0);
  r.document.setHidden(false);
  assert.equal(r.utterances.length, 1);
  r.clock.advance(6999);
  await Promise.resolve();
  assert.equal(done, false);
  r.utterances[0].onend();
  await pending;
  assert.equal(r.document.count(), 0);
  assert.equal(r.clock.tasks.size, 0);
});

test('Visible speech failure still has a finite watchdog and removes listeners', async () => {
  const r = runtime({ provider: 'browser' });
  const pending = r.engine.browserSpeak('こんにちは。', 'ja-JP', 1, signal(), {});
  const rejected = assert.rejects(() => pending, /Device speech did not finish/);
  r.clock.advance(12000);
  await rejected;
  assert.equal(r.cancelCount, 1);
  assert.equal(r.utterances.length, 1);
  assert.equal(r.document.count(), 0);
  assert.equal(r.clock.tasks.size, 0);
});

test('Audio watchdog excludes hidden time, and successful completion releases its listener and URL', async () => {
  const r = runtime();
  const pending = r.engine.playBlob(new Blob(['fixture']), 1, signal());
  let done = false;
  pending.then(() => { done = true; }, () => { done = true; });
  r.clock.advance(1000);
  r.document.setHidden(true);
  r.clock.advance(600000);
  await Promise.resolve();
  assert.equal(done, false);
  assert.equal(r.media[0].paused, false);
  r.document.setHidden(false);
  assert.equal(r.media.length, 1);
  r.media[0].onended();
  await pending;
  assert.deepEqual(r.revoked, ['blob:test-1']);
  assert.equal(r.document.count(), 0);
  assert.equal(r.clock.tasks.size, 0);
});

test('Stop while hidden cancels existing device speech and cleans up without replaying', async () => {
  const r = runtime({ provider: 'browser' });
  const pending = r.engine.speak('こんにちは。');
  r.document.setHidden(true);
  r.engine.stop();
  assert.equal((await pending).canceled, true);
  r.document.setHidden(false);
  assert.equal(r.utterances.length, 1);
  assert.equal(r.document.count(), 0);
  assert.equal(r.clock.tasks.size, 0);
});
