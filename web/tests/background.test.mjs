import test from 'node:test';
import assert from 'node:assert/strict';
import vm from 'node:vm';
import { readFile } from 'node:fs/promises';

const source = await readFile(new URL('../src/background.js', import.meta.url), 'utf8');
const turns = () => new Promise(resolve => setImmediate(resolve));
const clip = (seconds = 1, options = {}) => new Blob([JSON.stringify({ seconds, rate: 24000, values: [0.5], ...options })], { type: 'audio/wav' });
const segment = (text = 'こんにちは。', options = {}) => ({ text, lang: 'ja-JP', gapAfterMs: 0, cue: { sentenceId: 's1', index: 0, kind: 'shadow', phase: 'answer', rep: 0 }, ...options });

class FakeElement extends EventTarget {
  constructor(tag, document) { super(); this.tagName = tag.toUpperCase(); this.document = document; this.attributes = new Map(); this.children = []; this.parentNode = null; this.hidden = false; this.textContent = ''; }
  setAttribute(key, value) { this.attributes.set(key, String(value)); }
  getAttribute(key) { return this.attributes.has(key) ? this.attributes.get(key) : null; }
  removeAttribute(key) { this.attributes.delete(key); }
  append(...children) { children.forEach(child => this.appendChild(child)); }
  appendChild(child) { this.children.push(child); child.parentNode = this; return child; }
  remove() { if (this.parentNode) this.parentNode.children = this.parentNode.children.filter(child => child !== this); this.parentNode = null; }
  click() { this.document.clicks.push(this); this.dispatchEvent(new Event('click')); }
}
class FakeAudio extends FakeElement {
  constructor(document) { super('audio', document); this.currentTime = 0; this.playbackRate = 1; this.defaultPlaybackRate = 1; this.preservesPitch = false; this.paused = true; this.ended = false; this.ranges = []; this.playCalls = 0; }
  set src(value) { this.setAttribute('src', value); }
  get src() { return this.getAttribute('src') || ''; }
  get played() { const ranges = this.ranges.map(range => [...range]); return { length: ranges.length, start: i => ranges[i][0], end: i => ranges[i][1] }; }
  load() {
    this.currentTime = 0; this.ended = false; this.ranges = [];
    const src = this.src;
    if (src) queueMicrotask(() => { if (this.src === src) this.dispatchEvent(new Event('loadedmetadata')); });
  }
  play() {
    this.playCalls++;
    if (this.rejectPlay) return Promise.reject(this.rejectPlay);
    this.paused = false; this.ended = false;
    this.dispatchEvent(new Event('play')); this.dispatchEvent(new Event('playing')); return Promise.resolve();
  }
  pause() {
    if (this.paused) return;
    this.paused = true; queueMicrotask(() => this.dispatchEvent(new Event('pause')));
  }
}
class FakeDocument extends EventTarget {
  constructor() { super(); this.hidden = false; this.clicks = []; this.body = new FakeElement('body', this); this.created = []; }
  createElement(tag) { const element = tag === 'audio' ? new FakeAudio(this) : new FakeElement(tag, this); this.created.push(element); return element; }
}
class FakeDecoder {
  constructor(channels, length, rate) { this.sampleRate = rate; }
  decodeAudioData(bytes, success, failure) {
    const result = Promise.resolve().then(() => {
      const data = JSON.parse(new TextDecoder().decode(bytes));
      if (data.fail) throw new Error('Bad codec');
      const length = Math.round(data.seconds * data.rate);
      return { length, sampleRate: data.rate, numberOfChannels: data.values.length,
        getChannelData: channel => new Float32Array(length).fill(data.values[channel]) };
    });
    result.then(success, failure); return result;
  }
}
function fixture(options = {}) {
  const document = new FakeDocument(), urls = new Map(), revoked = [], calls = [], states = [], cues = [], heard = [];
  const settings = { provider: options.provider || 'gemini', geminiKey: 'test-only-key', geminiVoice: 'Kore' };
  let serial = 0;
  const session = { handlers: new Map(), metadata: null, playbackState: 'none', positions: [],
    setActionHandler(action, callback) { this.handlers.set(action, callback); },
    setPositionState(value) { this.positions.push(value); } };
  const window = { document, navigator: options.mediaSession === false ? {} : { mediaSession: session },
    OfflineAudioContext: options.decoder === false ? undefined : FakeDecoder,
    MediaMetadata: class { constructor(value) { Object.assign(this, value); } },
    URL: { createObjectURL(blob) { const url = 'blob:lesson-' + (++serial); urls.set(url, blob); return url; }, revokeObjectURL(url) { revoked.push(url); urls.delete(url); } } };
  vm.runInNewContext(source, { window, DOMException, AbortController, Blob, Uint8Array, DataView, setTimeout, console });
  const engine = { async audioBlob(text, snapshot, signal, speechOptions) {
    calls.push({ text, snapshot, signal, options: speechOptions });
    return options.audioBlob ? options.audioBlob(text, snapshot, signal, speechOptions) : { blob: clip() };
  } };
  const player = new window.RIBackgroundPlayer({ engine, getSettings: () => settings,
    onState: state => states.push(state), onCue: cue => cues.push(cue), onHeard: cue => heard.push(cue) });
  return { player, document, window, urls, revoked, calls, states, cues, heard, settings, session };
}

test('prepares one real mono WAV, deduplicates speech, and bakes speed-adjusted silence', async () => {
  const f = fixture({ audioBlob: async () => ({ blob: clip(0.25, { values: [0.6, 0.2], rate: 48000 }) }) });
  const nativeAudio = f.player.audio;
  const state = await f.player.prepare([
    segment('same', { gapAfterMs: 1000 }),
    segment('same'),
    segment('same', { lang: 'en-GB' })
  ], { title: 'Morning practice', speed: 0.8, loop: true });
  assert.equal(f.calls.length, 2, 'same text in another language is a separate clip');
  assert.equal(f.calls[0].options.lang, 'ja-JP');
  assert.equal(f.calls[1].options.lang, 'en-GB');
  assert.equal(state.status, 'ready'); assert.equal(state.progress, 2); assert.equal(state.total, 2);
  assert.equal(state.duration, 1.55); assert.equal(state.playbackDuration, 1.55 / 0.8);
  assert.equal(f.player.audio, nativeAudio); assert.equal(f.document.created.filter(e => e.tagName === 'AUDIO').length, 1);
  assert.equal(f.player.audio.playCalls, 0, 'preparation must not consume a user activation with autoplay');
  assert.equal(f.player.audio.loop, true); assert.equal(f.player.audio.preservesPitch, true); assert.equal(f.player.audio.playbackRate, 0.8);
  assert.equal(f.player.dock.parentNode, f.document.body);
  const wav = await f.urls.get(f.player.audio.src).arrayBuffer(), view = new DataView(wav);
  assert.equal(new TextDecoder().decode(wav.slice(0, 4)), 'RIFF');
  assert.equal(new TextDecoder().decode(wav.slice(8, 12)), 'WAVE');
  assert.equal(view.getUint16(22, true), 1); assert.equal(view.getUint32(24, true), 24000); assert.equal(view.getUint16(34, true), 16);
  assert.equal(view.getUint32(40, true), 1.55 * 24000 * 2);
  assert.equal(view.getInt16(44, true), 13107, 'stereo downmix is clipped PCM16, little endian');
  assert.equal(view.getInt16(44 + 6000 * 2, true), 0, 'pause follows the entire speech span');
  assert.equal(view.getInt16(44 + (6000 + 19200) * 2, true), 13107, 'one second audible gap is encoded as 0.8 media seconds');
  assert.equal(f.player.cues[1].type, 'gap'); assert.equal(f.player.cues[1].phase, 'gap');
  assert.equal(f.player.cues[1].sourcePhase, 'answer'); assert.equal(f.player.cues[1].duration, 0.8);
});

test('real native events drive state; visibility hiding does not pause or change the source', async () => {
  const f = fixture(); await f.player.prepare([segment()]); const url = f.player.audio.src;
  const playing = f.player.play(); assert.equal(f.player.audio.playCalls, 1, 'play() reaches the native element synchronously'); await playing;
  assert.equal(f.player.state.status, 'playing'); assert.equal(f.session.playbackState, 'playing');
  f.document.hidden = true; f.document.dispatchEvent(new Event('visibilitychange'));
  assert.equal(f.player.audio.paused, false); assert.equal(f.player.audio.src, url); assert.equal(f.player.state.status, 'playing');
  f.player.pause(); await turns(); assert.equal(f.player.state.status, 'paused');
  f.player.audio.ended = true; f.player.audio.currentTime = 1; f.player.audio.dispatchEvent(new Event('ended'));
  assert.equal(f.player.state.status, 'ended');
  await f.player.play(); assert.equal(f.player.audio.currentTime, 0); assert.equal(f.player.state.status, 'playing');
});

test('onHeard requires full native played coverage and never counts a seek skip or loop twice', async () => {
  const f = fixture();
  await f.player.prepare([segment('first', { gapAfterMs: 1000, cue: { sentenceId: 'first', phase: 'answer', rep: 0 } }),
    segment('second', { cue: { sentenceId: 'second', phase: 'answer', rep: 0 } })], { loop: true });
  f.player.seek(3); f.player.audio.ranges = [[2, 3]]; f.player.audio.dispatchEvent(new Event('timeupdate'));
  assert.deepEqual(f.heard.map(c => c.sentenceId), ['second']);
  f.player.audio.dispatchEvent(new Event('ended')); f.player.audio.dispatchEvent(new Event('timeupdate'));
  assert.equal(f.heard.length, 1, 'events and repeated loops do not inflate the same prepared segment');
  f.player.audio.ranges = [[0, 0.4], [0.5, 1], [2, 3]]; f.document.hidden = false; f.document.dispatchEvent(new Event('visibilitychange'));
  assert.equal(f.heard.length, 1, 'a missing part within a sentence prevents credit');
  f.player.audio.ranges = [[0, 0.4], [0.4, 1], [2, 3]]; f.document.dispatchEvent(new Event('visibilitychange'));
  assert.deepEqual(f.heard.map(c => c.sentenceId), ['second', 'first']);
  assert.equal(f.heard.every(c => c.type === 'speech'), true);
  f.player.audio.currentTime = 1.5; f.player.audio.dispatchEvent(new Event('timeupdate'));
  assert.equal(f.cues.at(-1).type, 'gap'); assert.equal(f.cues.at(-1).sentenceId, 'first');
});

test('settings snapshot is stable, superseded preparation aborts, and stale provider completion cannot win', async () => {
  let releaseFirst;
  const blocked = new Promise(resolve => { releaseFirst = resolve; });
  const f = fixture({ audioBlob: async text => text === 'old' ? blocked : { blob: clip(0.25) } });
  const old = f.player.prepare([segment('old')], { title: 'Old lesson' });
  const oldRejected = assert.rejects(old, error => error.name === 'AbortError');
  await turns(); assert.equal(f.calls.length, 1);
  f.settings.geminiVoice = 'Puck';
  await f.player.prepare([segment('new')], { title: 'New lesson' }); await oldRejected;
  assert.equal(f.calls[0].snapshot.geminiVoice, 'Kore'); assert.equal(f.calls[1].snapshot.geminiVoice, 'Puck');
  releaseFirst({ blob: clip() }); await turns();
  assert.equal(f.player.state.title, 'New lesson'); assert.equal(f.player.state.status, 'ready'); assert.equal(f.urls.size, 1);
});

test('external abort settles an uncooperative generation promptly; clear releases the prepared URL', async () => {
  const f = fixture({ audioBlob: () => new Promise(() => {}) }), controller = new AbortController();
  const preparing = f.player.prepare([segment()], { signal: controller.signal });
  const rejection = assert.rejects(preparing, error => error.name === 'AbortError');
  controller.abort(); await rejection; assert.equal(f.player.state.status, 'idle'); assert.equal(f.player.dock.hidden, true);
  const ready = fixture(); await ready.player.prepare([segment()]); const url = ready.player.audio.src;
  ready.player.clear(); assert.equal(ready.urls.size, 0); assert.deepEqual(ready.revoked, [url]);
  assert.equal(ready.player.state.ready, false); assert.equal(ready.player.dock.hidden, true); assert.equal(ready.player.audio.src, '');
});

test('stop retains the prepared download, resets the position, and queued pause cannot replace ready', async () => {
  const f = fixture(); await f.player.prepare([segment()], { title: 'Daily / routine', speed: 0.9 }); await f.player.play();
  const url = f.player.audio.src; f.player.audio.currentTime = 0.4;
  f.player.stop(); await turns();
  assert.equal(f.player.audio.src, url); assert.equal(f.player.state.status, 'ready'); assert.equal(f.player.audio.currentTime, 0);
  const count = f.calls.length, name = f.player.download();
  assert.equal(name, 'daily-routine-0p9x.wav'); assert.equal(f.document.clicks.at(-1).href, url);
  assert.equal(f.calls.length, count); assert.equal(f.urls.size, 1, 'downloading must not revoke the active media URL');
});

test('unsupported device, local English, invalid input, and excessive batch fail before synthesis', async () => {
  for (const config of [
    { provider: 'browser', segments: [segment()], match: /Device speech/ },
    { provider: 'voicevox', segments: [segment(), segment('English', { lang: 'en-GB' })], match: /supports English/ },
    { segments: [segment('', {})], match: /no speech text/ },
    { segments: Array.from({ length: 257 }, () => segment()), match: /256/ },
    { segments: Array.from({ length: 97 }, (_, index) => segment('Unique ' + index)), match: /96/ },
    { segments: [segment('Hi', { gapAfterMs: 31000 })], match: /30 seconds/ },
    { segments: Array.from({ length: 31 }, () => segment('Hi', { gapAfterMs: 30000 })), match: /15 minutes/ }
  ]) {
    const f = fixture(config); await assert.rejects(f.player.prepare(config.segments), config.match);
    assert.equal(f.calls.length, 0); assert.equal(f.player.state.status, 'error'); assert.equal(f.player.state.ready, false);
  }
});

test('actual listening duration, individual clip duration, decode and byte limits reject safely', async () => {
  const longLesson = fixture({ audioBlob: async () => ({ blob: clip(60) }) });
  await assert.rejects(longLesson.player.prepare(Array.from({ length: 16 }, () => segment()), { speed: 1 }), /15 minutes/);
  assert.equal(longLesson.calls.length, 1, 'projected repeat duration is checked after decoding one unique clip');
  const longClip = fixture({ audioBlob: async () => ({ blob: clip(91) }) });
  await assert.rejects(longClip.player.prepare([segment()]), /90 seconds/);
  const badClip = fixture({ audioBlob: async () => ({ blob: clip(1, { fail: true }) }) });
  await assert.rejects(badClip.player.prepare([segment()]), /decoded/);
  const hugeClip = fixture({ audioBlob: async () => ({ blob: { size: 13 * 1024 * 1024, arrayBuffer() { throw new Error('must not allocate'); } } }) });
  await assert.rejects(hugeClip.player.prepare([segment()]), /too large/);
  const noDecoder = fixture({ decoder: false }); await assert.rejects(noDecoder.player.prepare([segment()]), /Web Audio/);
  assert.equal(noDecoder.calls.length, 0);
});

test('MediaSession controls seek actual cue boundaries; unsupported session is harmless', async () => {
  const f = fixture({ audioBlob: async () => ({ blob: clip(0.25) }) });
  await f.player.prepare([segment('a', { gapAfterMs: 250 }), segment('b', { gapAfterMs: 250 }), segment('c')], { title: 'Test lesson' });
  assert.equal(f.session.metadata.title, 'Test lesson');
  f.session.handlers.get('nexttrack')(); assert.equal(f.player.audio.currentTime, 0.5);
  f.session.handlers.get('nexttrack')(); assert.equal(f.player.audio.currentTime, 1);
  f.session.handlers.get('previoustrack')(); assert.equal(f.player.audio.currentTime, 0.5, 'previous moves exactly one short cue');
  f.session.handlers.get('seekto')({ seekTime: 99 }); assert.equal(f.player.audio.currentTime, 1.25);
  f.session.handlers.get('seekbackward')({ seekOffset: 99 }); assert.equal(f.player.audio.currentTime, 0);
  f.player.clear(); assert.equal(f.session.metadata, null); assert.equal(f.session.handlers.get('play'), null);
  const noSession = fixture({ mediaSession: false }); await noSession.player.prepare([segment()]); await noSession.player.play();
  assert.equal(noSession.player.state.status, 'playing');
});

test('native play denial is reported honestly and retains a usable download', async () => {
  const f = fixture(); await f.player.prepare([segment()]);
  f.player.audio.rejectPlay = new DOMException('Autoplay denied', 'NotAllowedError');
  await assert.rejects(f.player.play(), /Tap Play/);
  assert.equal(f.player.state.status, 'error'); assert.equal(f.player.state.ready, true); assert.equal(f.player.audio.paused, true);
  assert.match(f.player.download(), /\.wav$/);
});

test('visible title strips kanji while hidden standard speech is passed intact to the engine', async () => {
  const f = fixture(); await f.player.prepare([segment('毎朝七時に起きます。')], { title: 'Morning 朝 practice' });
  assert.equal(f.calls[0].text, '毎朝七時に起きます。');
  assert.equal(f.player.titleElement.textContent, 'Morning practice');
  assert.equal(/\p{Script=Han}/u.test(f.player.statusElement.textContent), false);
});
