import {courseScript,paperScript} from '../curriculum.mjs';
import test from 'node:test';
import assert from 'node:assert/strict';
import { readFile } from 'node:fs/promises';
import vm from 'node:vm';

// These are integration tests of the real application handlers and persistence
// logic. DOM, media, and timers are small fixtures; no browser or network is used.
const sources = await Promise.all(['data', 'atlas','dictionary','exam','builder', 'pack', 'journey', 'art', 'characters', 'kanji', 'walk', 'progress', 'app'].map(async name =>
  [name, await readFile(new URL(`../src/${name}.js`, import.meta.url), 'utf8')]
));
const source = Object.fromEntries(sources);
source.book=courseScript();
source.papers=paperScript();
const KEY = 'renshuu-islands-v1';
const DAY = 86400000;

class Events {
  listeners = new Map();
  addEventListener(type, fn) { if (!this.listeners.has(type)) this.listeners.set(type, new Set()); this.listeners.get(type).add(fn); }
  removeEventListener(type, fn) { this.listeners.get(type)?.delete(fn); }
  emit(type, event = {}) { return Promise.all([...(this.listeners.get(type) || [])].map(fn => fn(event))); }
}
class Classes {
  values = new Set();
  add(...names) { names.forEach(n => this.values.add(n)); }
  remove(...names) { names.forEach(n => this.values.delete(n)); }
  contains(name) { return this.values.has(name); }
  toggle(name, on = !this.values.has(name)) { on ? this.values.add(name) : this.values.delete(name); return on; }
}
class Element extends Events {
  constructor(document, tag = 'div') {
    super(); this.document = document; this.tagName = tag.toUpperCase();
    this.dataset = {}; this.style = { setProperty(name, value) { this[name] = value; } };
    this.classList = new Classes(); this.innerHTML = ''; this.textContent = ''; this.value = '';
    this.disabled = false; this.checked = false; this.scrollTop = 0; this.attributes = new Map(); this.children = [];
  }
  setAttribute(name, value) { this.attributes.set(name, String(value)); }
  getAttribute(name) { return this.attributes.get(name) ?? null; }
  removeAttribute(name) { this.attributes.delete(name); }
  append(...nodes) { this.children.push(...nodes); }
  appendChild(node) { this.children.push(node); return node; }
  remove() {}
  focus() { this.document.activeElement = this; }
  contains(node) { return this === node || this.children.includes(node); }
  querySelector() { return null; }
  querySelectorAll() { return []; }
  matches(selector) {
    if (selector.includes('data-dismiss')) return this.dataset.dismiss === 'true';
    return selector.split(',').some(s => s.trim().toUpperCase() === this.tagName);
  }
  closest(selector) {
    if (selector === '[data-action]' && this.dataset.action) return this;
    if (selector === 'button' && this.tagName === 'BUTTON') return this;
    return null;
  }
  click() { this.document.clicked.push(this); }
}
class Document extends Events {
  hidden = false;
  nodes = new Map();
  created = [];
  clicked = [];
  constructor() { super(); this.body = new Element(this, 'body'); this.documentElement = new Element(this, 'html'); this.activeElement = this.body; }
  querySelector(selector) {
    if (!this.nodes.has(selector)) this.nodes.set(selector, new Element(this));
    return this.nodes.get(selector);
  }
  querySelectorAll(selector) { return selector.split(',').map(s => this.querySelector(s.trim())); }
  getElementById(id) { return this.querySelector('#' + id); }
  createElement(tag) { const node = new Element(this, tag); this.created.push(node); return node; }
  async setHidden(hidden) { this.hidden = hidden; await this.emit('visibilitychange'); }
}
class Clock {
  now = Date.parse('2026-12-08T10:00:00Z');
  next = 1;
  tasks = new Map();
  setTimeout(fn, delay = 0) { const id = this.next++; this.tasks.set(id, { fn, at: this.now + delay, interval: 0 }); return id; }
  setInterval(fn, interval) { const id = this.setTimeout(fn, interval); this.tasks.get(id).interval = interval; return id; }
  clear(id) { this.tasks.delete(id); }
  advance(ms) {
    // Deliver already-due tasks at the final time, reproducing a delayed
    // background wakeup rather than promising normal 100ms timer resolution.
    this.now += ms;
    const due = [...this.tasks].filter(([, t]) => t.at <= this.now).sort((a, b) => a[1].at - b[1].at);
    for (const [id, task] of due) {
      if (!this.tasks.has(id)) continue;
      this.tasks.delete(id); if (task.interval) this.tasks.set(id, { ...task, at: this.now + task.interval }); task.fn();
    }
  }
}
async function flush() { for (let i = 0; i < 16; i++) await Promise.resolve(); }

function runtime({ initial, storage = new Map(), now, failWrites = false, deferredSpeech = false } = {}) {
  if (initial) storage.set(KEY, JSON.stringify(initial));
  const document = new Document(), windowEvents = new Events(), clock = new Clock();
  if (now) clock.now = now;
  const media = { streams: [], recorders: [], recognizers: [], permission: null };
  const urls = new Map(), downloads = [], engines = [], players = [];
  let nextURL = 1;
  class TestDate extends Date { constructor(...args) { super(...(args.length ? args : [clock.now])); } static now() { return clock.now; } }
  class TestURL extends URL {
    static createObjectURL(blob) { const id = 'blob:fixture-' + nextURL++; urls.set(id, blob); return id; }
    static revokeObjectURL(id) { urls.delete(id); }
  }
  class Engine {
    constructor(config) { this.config = config; this.stopCount = 0; this.calls = []; this.pending = []; engines.push(this); }
    voices() { return [{ lang: 'ja-JP', voiceURI: 'fixture', localService: true }]; }
    stop() { this.stopCount++; for (const p of this.pending.splice(0)) p.resolve({ completed: false, canceled: true }); }
    speak(text, options = {}) {
      this.calls.push({ text, options });
      if (!deferredSpeech) return Promise.resolve({ completed: true, provider: 'browser' });
      return new Promise(resolve => {
        const entry = { resolve, options }; this.pending.push(entry);
        options.signal?.addEventListener('abort', () => { this.pending = this.pending.filter(x => x !== entry); resolve({ completed: false, canceled: true }); }, { once: true });
      });
    }
    finish() { const item = this.pending.shift(); assert.ok(item, 'There should be a pending utterance'); item.resolve({ completed: true, provider: 'browser' }); }
    cacheStats() { return Promise.resolve({ count: 0, bytes: 0, available: true }); }
    clearCache() { return Promise.resolve(); }
  }
  class Background {
    constructor(config) { this.config = config; this.state = { status: 'idle', ready: false }; this.pauseCount = 0; this.stopCount = 0; players.push(this); }
    pause() { this.pauseCount++; if (this.state.status === 'playing') this.state.status = 'paused'; this.config.onState?.(); }
    stop() { this.stopCount++; this.state.status = this.state.ready ? 'ready' : 'idle'; this.config.onState?.(); }
    async prepare(segments, options) { this.segments = segments; this.state = { status: 'ready', ready: true, title: options.title, duration: 30 }; this.config.onState?.(); }
    async play() { this.state.status = 'playing'; this.config.onState?.(); }
    download() {}
    clear() { this.state = { status: 'idle', ready: false }; }
  }
  class Recorder {
    static isTypeSupported() { return true; }
    constructor(stream) { this.stream = stream; this.state = 'inactive'; this.mimeType = 'audio/webm'; media.recorders.push(this); }
    start() { this.state = 'recording'; }
    stop() { this.state = 'inactive'; this.onstop?.(); }
  }
  class Recognition {
    constructor() { this.stopped = false; media.recognizers.push(this); }
    start() { this.started = true; }
    stop() { this.stopped = true; this.onend?.(); }
    abort() { this.stop(); }
  }
  const navigator = { onLine: true, mediaDevices: { getUserMedia: () => new Promise(resolve => { media.permission = resolve; }) } };
  const context = vm.createContext({
    document, navigator, console, structuredClone, Blob, DOMException, AbortController, Uint8Array, ArrayBuffer,
    Date: TestDate, URL: TestURL, Math, RIEngine: Engine, RIBackgroundPlayer: Background, MediaRecorder: Recorder,
    SpeechRecognition: Recognition, Audio: class { play() { return Promise.resolve(); } pause() {} },
    localStorage: { getItem: key => storage.get(key) ?? null, setItem: (key, value) => { if (failWrites) throw new Error('Quota exceeded'); storage.set(key, String(value)); } },
    setTimeout: clock.setTimeout.bind(clock), clearTimeout: clock.clear.bind(clock),
    setInterval: clock.setInterval.bind(clock), clearInterval: clock.clear.bind(clock),
    requestAnimationFrame: fn => clock.setTimeout(fn, 16),
    addEventListener: windowEvents.addEventListener.bind(windowEvents),
    removeEventListener: windowEvents.removeEventListener.bind(windowEvents),
  });
  context.window = context;
  for (const name of ['data', 'book', 'papers', 'atlas','dictionary','exam','builder', 'pack', 'journey', 'art', 'characters', 'kanji', 'walk', 'progress']) vm.runInContext(source[name], context, { filename: `src/${name}.js` });
  // Only the in-memory test copy exposes internal handlers. Production remains
  // unmodified; the handlers being exercised are the application's real code.
  const instrumented = source.app.replace(/\}\)\(\);\s*$/, `
    window.__test = { clickAction, startPractice, checkpoint, restoreCheckpoint, normaliseBackup, currentDeck, current, overview, pauseGap, kanji, getUI:()=>ui };
  })();`);
  assert.notEqual(instrumented, source.app, 'Application test hook must be inserted');
  vm.runInContext(instrumented, context, { filename: 'src/app.js' });
  const snapshot = () => context.RenshuuIslands.getSnapshot();
  const action = (action, dataset = {}) => {
    const button = new Element(document, 'button'); button.dataset = { action, ...dataset };
    return context.__test.clickAction({ target: button, preventDefault() {} });
  };
  const setting = async (name, value) => {
    const el = new Element(document, typeof value === 'boolean' ? 'input' : 'select');
    el.dataset.setting = name; el.value = String(value); el.type = typeof value === 'boolean' ? 'checkbox' : 'select-one'; el.checked = value;
    await document.emit('change', { target: el }); await flush();
  };
  const importBackup = async value => {
    await action('import-json');
    const input = document.created.findLast(el => el.type === 'file');
    const text = typeof value === 'string' ? value : JSON.stringify(value);
    input.files = [{ size: Buffer.byteLength(text), text: async () => text }];
    await input.onchange(); await flush();
  };
  const correctAnswer = async () => {
    const p = snapshot().runtime.practice, s = context.RI_DATA.sentences.concat(snapshot().customSentences).find(s => s.id === p.ids[p.at]);
    const answer = p.mode === 'blank' ? s.tokens[s.blankIndex].kana : s.english;
    await action('answer', { index: String(p.options.indexOf(answer)) });
  };
  return { context, document, windowEvents, navigator, clock, storage, media, urls, engines, players, action, setting, importBackup, correctAnswer, snapshot, get html() { return document.querySelector('#app').innerHTML; }, data: context.RI_DATA, hooks: context.__test };
}

function legacyFixture() {
  return {
    version: 1, activeIslandId: 'routine', tab: 'shadow', settings: { autoAudio: false, provider: 'azure', azureVoice: 'ja-JP-KeitaNeural', fontSize: 52 },
    comprehension: { 'routine-1': 2 }, speaking: { 'routine-1': 1 }, passes: { 'routine-1': 9 },
    favorites: ['routine-1'], mnemonics: { 'まいあさ': 'Morning sound hook' }, vocabMissed: { 'まいあさ': '2026-12-09' },
    customIslands: [{ id: 'custom-existing', name: 'My trip', kana: 'わたしの たび', description: 'Words I saved', color: '#9dbb8d' }],
    customSentences: [{ id: 'custom-existing-1', islandId: 'custom-existing', level: 'N5', english: 'The coffee is good.', ttsText: 'コーヒーはおいしい。', blankIndex: 1, distractors: ['を', 'で', 'に'], patternNote: 'A useful sentence.', tokens: [{ kana: 'コーヒー', romaji: 'koohii', pos: 'noun', meaning: 'coffee', tts: 'コーヒー' }, { kana: 'は', romaji: 'wa', pos: 'particle', meaning: 'topic', tts: 'わ' }, { kana: 'おいしい', romaji: 'oishii', pos: 'adjective', meaning: 'good', tts: '美味しい' }] }],
    activity: { '2026-12-07': { shadow: 9, recall: 1, practice: 2, ids: ['routine-1'] } },
  };
}

test('existing progress, content, preferences and legacy known marks survive startup and reload', () => {
  const r = runtime({ initial: legacyFixture() }), s = r.snapshot();
  assert.equal(s.comprehension['routine-1'], 2); assert.equal(s.speaking['routine-1'], 1); assert.equal(s.passes['routine-1'], 9);
  assert.equal(s.customSentences.length, 1); assert.equal(s.customIslands[0].id, 'custom-existing');
  assert.deepEqual(s.favorites, ['routine-1']); assert.equal(s.mnemonics['まいあさ'], 'Morning sound hook');
  assert.equal(s.settings.azureVoice, 'ja-JP-KeitaNeural'); assert.equal(s.settings.fontSize, 52);
  assert.equal(s.progress.records['routine-1'].legacyKnown, true);
  assert.match(r.context.RIProgress.status(s.progress, 'routine-1').label, /previous progress/);
  const reloaded = runtime({ storage: r.storage }).snapshot();
  assert.deepEqual(reloaded.customSentences, s.customSentences); assert.deepEqual(reloaded.activity, s.activity);
  assert.equal(reloaded.progress.records['routine-1'].legacyKnown, true);
});

test('marking known and clearing it persist honestly without inflating daily practice', async () => {
  const r = runtime({ initial: { ...legacyFixture(), comprehension: {} } });
  await r.action('understood');
  let s = r.snapshot(); assert.equal(s.progress.records['routine-1'].manualKnown, true); assert.equal(r.hooks.overview().today, 0);
  await r.action('difficulty', { id: 'routine-1', value: 'learning' });
  s = runtime({ storage: r.storage }).snapshot();
  assert.equal(s.progress.records['routine-1'].manualKnown, false); assert.equal(s.progress.records['routine-1'].legacyKnown, false);
  assert.equal(s.passes['routine-1'], 9); assert.equal(s.mnemonics['まいあさ'], 'Morning sound hook'); assert.equal(s.speaking['routine-1'], 1);
});

test('too-easy sentences are parked from learning, retained in known/all, and can be restored', async () => {
  const r = runtime();
  await r.action('difficulty', { id: 'routine-1', value: 'easy' });
  assert.ok(!r.hooks.currentDeck().some(s => s.id === 'routine-1'));
  assert.equal(r.snapshot().progress.records['routine-1'].parked, true);
  await r.action('stage', { stage: '3' }); assert.ok(r.hooks.currentDeck().some(s => s.id === 'routine-1'));
  await r.action('stage', { stage: '1' }); await r.setting('deckFocus', 'all');
  assert.ok(r.hooks.currentDeck().some(s => s.id === 'routine-1'));
  await r.action('difficulty', { id: 'routine-1', value: 'restore' }); await r.setting('deckFocus', 'learning');
  assert.ok(r.hooks.currentDeck().some(s => s.id === 'routine-1'));
  assert.equal(runtime({ storage: r.storage }).snapshot().progress.records['routine-1'].parked, false);
});

test('reading and aided listening record practice but never claim unaided known status', async () => {
  const r = runtime(); await r.setting('autoAudio', false); await r.action('tab', { tab: 'practice' });
  for (let i = 0; i < 3; i++) { r.hooks.startPractice('meaning', ['routine-1']); await r.correctAnswer(); }
  r.hooks.startPractice('listening', ['routine-1']); await r.action('practice-hint'); await r.correctAnswer();
  let s = r.snapshot(); assert.equal(s.progress.records['routine-1'].attempts, 4); assert.deepEqual(s.progress.records['routine-1'].listenDays, []);
  assert.equal(r.context.RIProgress.status(s.progress, 'routine-1').known, false);
  s = runtime({ storage: r.storage }).snapshot();
  assert.equal(s.progress.records['routine-1'].legacyKnown, false, 'new reading scores must not be remigrated as old known marks');
});

test('unaided listening needs successful answers on separate days, not repeated same-day clicks', async () => {
  const r = runtime(); await r.setting('autoAudio', false); await r.action('tab', { tab: 'practice' });
  for (let i = 0; i < 2; i++) { r.hooks.startPractice('listening', ['routine-1']); await r.action('practice-audio'); await r.correctAnswer(); }
  assert.equal(r.snapshot().progress.records['routine-1'].listenDays.length, 1);
  assert.equal(r.context.RIProgress.status(r.snapshot().progress, 'routine-1').known, false);
  r.clock.advance(DAY);
  r.hooks.startPractice('listening', ['routine-1']); await r.action('practice-audio'); await r.correctAnswer();
  assert.equal(r.snapshot().progress.records['routine-1'].listenDays.length, 2);
  assert.match(r.context.RIProgress.status(r.snapshot().progress, 'routine-1').label, /Known · checked/);
  assert.equal(r.snapshot().speaking['routine-1'], undefined);
});

test('a revealed kana hint remains aided after saving and resuming the unfinished question', async () => {
  const r = runtime(); await r.setting('autoAudio', false); await r.action('tab', { tab: 'practice' });
  r.hooks.startPractice('listening', ['routine-1']); await r.action('practice-hint');
  await r.document.setHidden(true);
  const resumed = runtime({ storage: r.storage }); await resumed.correctAnswer();
  assert.deepEqual(resumed.snapshot().progress.records['routine-1'].listenDays, []);
  assert.equal(resumed.snapshot().progress.records['routine-1'].attempts, 1);
});

test('default practice is two sentences and daily progress counts distinct sentences', async () => {
  const r = runtime(); await r.setting('autoAudio', false); await r.action('tab', { tab: 'practice' });
  assert.equal(r.snapshot().runtime.practice.ids.length, 2);
  await r.correctAnswer(); await r.action('practice-next'); await r.correctAnswer();
  const stats = r.hooks.overview(); assert.equal(stats.today, 2); assert.equal(stats.goal, 2);
  assert.equal(r.snapshot().runtime.practice.correct, 2);
  const repeatedId = r.snapshot().runtime.practice.ids[0]; r.hooks.startPractice('meaning', [repeatedId]); await r.correctAnswer();
  assert.equal(r.hooks.overview().today, 2);
  assert.equal(runtime({ storage: r.storage }).hooks.overview().today, 2);
});

test('daily-goal and reading settings save as valid types and survive reload', async () => {
  const r = runtime(); await r.setting('dailyGoal', '5'); await r.setting('inputOnly', true); await r.setting('levelFilter', 'N4');
  const s = runtime({ storage: r.storage }).snapshot();
  assert.equal(s.settings.dailyGoal, 5); assert.equal(s.settings.inputOnly, true); assert.equal(s.settings.levelFilter, 'N4');
});

test('visibility loss leaves active shadow playback running and completed input progress saves', async () => {
  const r = runtime({ deferredSpeech: true }); await r.setting('inputOnly', true);
  const running = r.action('shadow-start'); await flush();
  const engine = r.engines[0], stopCount = engine.stopCount;
  assert.equal(engine.pending.length, 1);
  await r.document.setHidden(true);
  assert.equal(engine.stopCount, stopCount); assert.equal(engine.pending[0].options.signal.aborted, false);
  engine.finish(); await flush(); r.clock.advance(1000); await flush();
  assert.equal(engine.calls.length, 2, 'one delayed wakeup should finish the elapsed gap');
  engine.finish(); await flush(); r.clock.advance(1000); await flush(); await running;
  const s = r.snapshot(); assert.equal(r.hooks.overview().today, 2); assert.equal(Object.keys(s.passes).length, 2);
  assert.equal(s.progress.records['routine-1'].listens, 1); assert.equal(s.progress.records['routine-1'].manualKnown, false);
  assert.equal(JSON.parse(r.storage.get(KEY)).activity['2026-12-08'].ids.length, 2);
});

test('hidden-page cleanup invalidates pending microphone permission and stops mic-check recognition', async () => {
  const r = runtime();
  const pending = r.action('record'); await flush();
  assert.equal(typeof r.media.permission, 'function');
  await r.document.setHidden(true);
  let stopped = 0; const stream = { getTracks: () => [{ stop() { stopped++; } }] };
  r.media.permission(stream); await pending;
  assert.equal(stopped, 1); assert.equal(r.media.recorders.length, 0); assert.equal(r.snapshot().runtime.recording, false);
  await r.document.setHidden(false); await r.action('tab', { tab: 'recall' }); await r.action('mic-check');
  assert.equal(r.media.recognizers.at(-1).started, true);
  await r.document.setHidden(true); assert.equal(r.media.recognizers.at(-1).stopped, true);
});

test('a stale recognizer end cannot prevent the active microphone from stopping when hidden', async () => {
  const r = runtime();
  await r.action('tab', { tab: 'recall' }); await r.action('mic-check');
  const old = r.media.recognizers.at(-1);
  // Browser recognition end events arrive asynchronously after stop/abort.
  old.stop = old.abort = function () { this.stopped = true; };
  await r.action('mic-check');
  const active = r.media.recognizers.at(-1);
  assert.notEqual(active, old); assert.equal(active.started, true);
  old.onend?.();
  await r.document.setHidden(true);
  assert.equal(active.stopped, true, 'The current microphone must remain reachable by hidden-page cleanup');
});

test('prepared-audio heard cues count Japanese exposure, never the English prompt or known proof', () => {
  const r = runtime(), player = r.players[0];
  player.config.onHeard({ sentenceId: 'routine-1', lang: 'en-GB', kind: 'recall' });
  assert.equal(r.hooks.overview().today, 0);
  player.config.onHeard({ sentenceId: 'routine-1', lang: 'ja-JP', kind: 'recall' });
  assert.equal(r.hooks.overview().today, 1); assert.equal(r.snapshot().passes['routine-1'], 1);
  assert.equal(r.snapshot().progress.records['routine-1'].listens, 1);
  assert.equal(r.context.RIProgress.status(r.snapshot().progress, 'routine-1').known, false);
});

test('backup restore preserves progress, custom content and the current sentence instead of overwriting resume', async () => {
  const donor = runtime({ initial: legacyFixture() }); await donor.action('next'); await donor.action('next');
  await donor.action('difficulty', { id: 'routine-4', value: 'easy' });
  const exported = JSON.parse(donor.storage.get(KEY));
  assert.equal(exported.progress.resume.shadowId, 'routine-3');
  const receiver = runtime(); await receiver.importBackup(exported);
  assert.equal(receiver.hooks.current().id, 'routine-3');
  const s = receiver.snapshot(); assert.equal(s.customSentences[0].id, 'custom-existing-1'); assert.equal(s.progress.records['routine-4'].parked, true);
  assert.equal(s.settings.azureVoice, 'ja-JP-KeitaNeural');
  assert.equal(JSON.parse(receiver.storage.get(KEY)).progress.resume.shadowId, 'routine-3');
  assert.ok(receiver.storage.has(KEY + '-before-import'));
});

test('invalid backup leaves existing progress and custom content untouched', async () => {
  const r = runtime({ initial: legacyFixture() }), before = r.storage.get(KEY), malformed = JSON.parse(before);
  malformed.customSentences[0].tokens[0].kana = '漢字';
  await r.importBackup(malformed);
  assert.equal(r.storage.get(KEY), before); assert.equal(r.snapshot().customSentences[0].tokens[0].kana, 'コーヒー');
  assert.match(r.document.querySelector('#toast').textContent, /kana/i);
});

test('imported fractional cursors are integers and imported question options are regenerated', async () => {
  const r = runtime(), backup = JSON.parse(r.storage.get(KEY)); backup.tab = 'practice';
  backup.progress.resume = { islandId: 'routine', tab: 'practice', recallQueue: ['routine-1', 'routine-2'], recallAt: 0.5,
    practice: { mode: 'listening', ids: ['routine-1', 'routine-2'], at: 0.5, correct: 0.5, round: '2', options: ['<img src=x>', '漢字'], hinted: false } };
  await r.importBackup(backup);
  const { practice, recallAt } = r.snapshot().runtime;
  assert.ok(Number.isInteger(practice.at)); assert.ok(Number.isInteger(practice.correct)); assert.ok(Number.isInteger(recallAt));
  assert.equal(practice.options.length, 4); assert.ok(practice.options.every(v => !/[<>]|\p{Script=Han}/u.test(v)));
});

test('storage failures are reported truthfully while keeping session progress and export usable', async () => {
  const r = runtime({ failWrites: true }); await r.action('understood');
  assert.equal(r.snapshot().progress.records['routine-1'].manualKnown, true);
  assert.match(r.document.querySelector('#save-status').textContent, /Not saved/);
  const key = new Element(r.document, 'input'); key.type = 'password'; key.dataset.preference = 'geminiKey'; key.value = 'fixture-private-key';
  await r.document.emit('input', { target: key }); await r.action('export-json');
  const anchor = r.document.clicked.findLast(el => el.tagName === 'A');
  const json = await r.urls.get(anchor.href).text();
  assert.ok(!json.includes('fixture-private-key')); assert.ok(!json.includes('geminiKey'));
  assert.equal(JSON.parse(json.replace(/^\uFEFF/, '')).progress.records['routine-1'].manualKnown, true);
});

test('connected-story steps survive save/load without being counted as listening-test proof', async () => {
  const r = runtime(); await r.action('two-story'); await r.action('story-followed');
  const s = r.snapshot(), story = r.data.monologues[1]; assert.deepEqual(s.storyProgress[story.id].steps, [2]);
  assert.equal(r.hooks.overview().checkedKnown, 0);
  const restored = runtime({ storage: r.storage }).snapshot();
  assert.deepEqual(restored.storyProgress[story.id].steps, [2]); assert.equal(restored.tab, 'patterns');
});


test('corrupt saved data is preserved until a valid recovery import, including after new actions', async () => {
  const broken='{ "version":1,"customSentences":';
  const storage=new Map([[KEY,broken]]),r=runtime({storage});
  assert.equal(storage.get(KEY),broken);
  await r.action('understood');
  assert.equal(storage.get(KEY),broken);
  await r.action('tab',{tab:'progress'});
  assert.match(r.html,/previous save needs recovery/);
  await r.action('export-recovery');
  const file=[...r.urls.values()].at(-1);
  assert.equal((await file.text()).replace(/^\uFEFF/,''),broken);
  await r.importBackup(legacyFixture());
  assert.equal(r.snapshot().passes['routine-1'],9);
  assert.equal(JSON.parse(storage.get(KEY)).passes['routine-1'],9);
  assert.equal(storage.get(KEY+'-before-import'),broken);
});
const act=(r,action,id='')=>r.action('course-'+action,{id});
test('all levels have unique stable islands, new material, grammar, and 3 + 6 checks',()=>{
  const r=runtime(),book=r.context.RI_BOOK;
  assert.equal(book.units.length,620);
  assert.equal(book.sentences.length,9300);
  assert.equal(new Set(r.data.sentences.map(s=>s.id)).size,r.data.sentences.length);
  const texts=new Set(book.sentences.map(s=>s.ttsText));
  let questions=0;
  function check(q){
    assert.equal(q.options.length,3);
    assert.equal(texts.has(q.written),false,q.written);texts.add(q.written);
    assert(!/\p{Script=Han}/u.test(q.reading));questions++;
  }
  for(const level of book.levels){
    assert.equal(book.units.filter(i=>i.level===level).length,({N5:80,N4:120,N3:180,N2:240})[level]);
    book.exams[level].start.forEach(check);
    book.exams[level].final.forEach(check);
  }
  for(const u of book.units){
    assert.equal(book.sentences.filter(s=>s.islandId===u.id).length,15);
    assert(u.focus[2]>=0&&u.focus[2]<6);
    u.questions.forEach(check);u.later.forEach(check);
  }
  assert.equal(questions,2516);
  assert.equal(book.syllabary.flatMap(s=>s.pairs).length,118);
});
test('manual skip persists across reload and backup without credit, then restores progress',async()=>{
  const r=runtime(),id='n5-hello';
  await act(r,'open',id);await act(r,'follow');
  assert.equal(r.hooks.overview().today,2);
  await act(r,'skip',id);
  assert.match(r.html,/1 skipped/);
  const r2=runtime({storage:r.storage});
  assert.deepEqual(r2.snapshot().course.retired,[id]);
  assert.equal(r2.hooks.overview().known,0);
  assert.equal(r2.html.includes('Start island'),true);
  const destination=runtime();await destination.importBackup(JSON.parse(r.storage.get(KEY)));
  assert.deepEqual(destination.snapshot().course.retired,[id]);
  await act(destination,'skip',id);await act(destination,'open',id);
  assert.equal(destination.snapshot().course.part,1);
  assert.match(destination.html,/2 \/ 15 lines covered/);
  assert.deepEqual(destination.snapshot().course.passed,{});
});
test('two fresh situations require both answers and preserve support through reload',async()=>{
  const r=runtime();await act(r,'open','n5-hello');await act(r,'unit','n5-hello');
  await act(r,'answer','0');await act(r,'advance');
  await act(r,'answer','0');assert.equal(r.snapshot().course.quiz.answers.length,1);
  await act(r,'hint');
  const back=runtime({storage:r.storage});await act(back,'answer','0');await act(back,'advance');
  assert.equal(back.snapshot().course.passed['n5-hello'].audio,false);
  assert.match(back.html,/Used text for listening/);
  assert.equal(back.hooks.overview().checkedKnown,0);
  await act(back,'unit','n5-hello');await act(back,'answer','0');await act(back,'advance');
  await act(back,'audio','question');await act(back,'answer','0');await act(back,'advance');
  assert.equal(back.snapshot().course.passed['n5-hello'].audio,true);
  assert.equal(back.snapshot().course.first['n5-hello-check-1'].kind,'With text');
  assert.match(back.html,/Next island/);
});
test('wrong answer offers review and retains the first result when retried',async()=>{
  const r=runtime(),id='n3-rail';await act(r,'open',id);
  for(const choice of ['1','0']){
    await act(r,'unit',id);await act(r,'answer',choice);await act(r,'advance');await act(r,'hint');await act(r,'answer','0');await act(r,'advance');
    if(choice==='1'){assert.equal(r.snapshot().course.passed[id],undefined);assert.match(r.html,/Try again/);}
  }
  assert.equal(r.snapshot().course.first['n3-rail-check-0'].correct,false);
  assert.match(r.html,/Same topic · N2/);
  await r.action('tab',{tab:'progress'});assert.match(r.html,/Reading · 0 \/ 1/);
});
test('all placement and checkpoint questions render, gates enforce audio, results reload',async()=>{
  const r=runtime(),book=r.context.RI_BOOK;
  for(const level of book.levels){
    for(const type of ['start','final']){
      await act(r,type,level);
      for(const item of book.exams[level][type]){
        if(item.kind==='Listening')await act(r,'audio','question');
        await act(r,'answer','0');await act(r,'advance');
      }
      assert.match(r.html,type==='start'?/looks comfortable|Try N2/:/Checkpoint reached/);
    }
  }
  const c=runtime({storage:r.storage}).snapshot().course;
  assert.equal(Object.keys(c.first).length,36);assert.deepEqual(c.retired,[]);
  for(const level of book.levels){assert.equal(c.scores[level].correct,6);assert.equal(c.scores[level].independent,true);}
});
test('parked course lines leave the queue, pair playback records only completed lines',async()=>{
  const r=runtime();await act(r,'open','n2-rail');
  await act(r,'park','n2-rail-1');await act(r,'audio','pair');
  assert.equal(r.engines[0].calls.length,1);assert.equal(r.hooks.overview().today,1);
  await act(r,'follow');assert.equal(r.hooks.overview().today,1);
  await act(r,'map');assert.match(r.html,/No reviews due/);
  r.clock.advance(DAY);await act(r,'map');assert.match(r.html,/Review 1 due sentence/);
  await act(r,'review');assert.deepEqual(r.snapshot().runtime.practice.ids,['n2-rail-2']);
  await r.action('tab',{tab:'course'});await act(r,'skip','n2-rail');assert.match(r.html,/No reviews due/);
});
test('Practice cannot give listening credit for an unplayed, failed or cancelled clip',async()=>{
  const r=runtime({deferredSpeech:true});await r.setting('autoAudio',false);
  await r.action('tab',{tab:'practice'});r.hooks.startPractice('listening',['routine-1']);await r.correctAnswer();
  assert.equal(r.snapshot().progress.records['routine-1'].attempts,0);
  const pending=r.action('practice-audio');await flush();await r.action('stop-audio');await pending;
  await r.correctAnswer();assert.equal(r.snapshot().progress.records['routine-1'].attempts,0);
  await r.action('practice-hint');await r.correctAnswer();assert.deepEqual(r.snapshot().progress.records['routine-1'].listenDays,[]);
});
test('manual island form validates all lines before saving, then restores chosen level',async()=>{
  const r=runtime();await act(r,'build');
  const input=(id,v)=>{r.document.querySelector('#'+id).value=v;};
  const submit=()=>r.document.emit('submit',{target:{id:'island-form'},preventDefault(){}});
  input('island-name','My commute');input('island-level','N3');
  input('island-source','I walk. | あるきます。\nBad | 駅');await submit();
  assert.equal(r.snapshot().customIslands.length,0);
  input('island-source','I walk. | あるきます。\nLet’s go. | いきましょう。 | Suggest a plan');await submit();
  const s=runtime({storage:r.storage}).snapshot();
  assert.equal(s.customIslands[0].level,'N3');assert.equal(s.customSentences[1].level,'N3');
  assert.equal(s.customSentences[0].tokens[0].romaji,'arukimasu');
  assert.equal(s.activeIslandId,s.customIslands[0].id);
  await r.action('tab',{tab:'islands'});await act(r,'skip',s.activeIslandId);
  assert.match(r.html,/Skipped islands/);assert.notEqual(r.snapshot().activeIslandId,s.activeIslandId);
});
test('malformed course records do not embed untrusted backup strings or break old saves',async()=>{
  const r=runtime({initial:{...legacyFixture(),tab:'course',course:{level:'xyz',unit:'__proto__',retired:['constructor'],view:'quiz',quiz:{type:'unit',key:'constructor',answers:[{choice:56}]},first:{'n5-hello-check-1':{correct:true,kind:'<img>',date:'bad'}},part:9000}}});
  const c=r.snapshot().course;
  assert.equal(c.level,'N5');assert.equal(c.view,'map');assert.equal(c.quiz,null);assert.deepEqual(c.first,{});
  assert.doesNotMatch(r.html,/<img>/);assert.equal(r.snapshot().customIslands[0].id,'custom-existing');
});
test('kana guide and writing preference persist separately from the legacy deck',async()=>{
  const r=runtime();await act(r,'map');await act(r,'kana');await act(r,'row','15');await act(r,'kana-known');
  const back=runtime({storage:r.storage});assert.equal(back.snapshot().course.kanaRow,15);assert.deepEqual(back.snapshot().course.kanaRows,[15]);
  await act(back,'open','n2-rail');assert.doesNotMatch(back.html,/\p{Script=Han}/u);
  await act(back,'kanji');assert.match(back.html,/線路/);await act(back,'study','shadow');assert.doesNotMatch(back.html,/\p{Script=Han}/u);
});

const examAction=(r,action,id='')=>r.action('exam-'+action,{id:String(id)});
const vocabAction=(r,action,id='')=>r.action('wordlist-'+action,{id:String(id)});
async function passCourseCheck(r,id,type='unit',last='0'){
  await act(r,type,id);await act(r,'answer','0');await act(r,'advance');
  await act(r,'audio','question');await act(r,'answer','0');await act(r,'advance');
  if(type==='later'){await act(r,'answer',last);await act(r,'advance');}
}
test('620 islands have 15 distinct study lines, four separate transfer prompts, continuous kana and two grammar tasks',()=>{
  const r=runtime(),{units,sentences}=r.context.RI_BOOK;
  const all=new Set(sentences.map(s=>s.ttsText));
  assert.equal(all.size,9300);
  assert(sentences.every(s=>s.tokens.length&&s.distractors.length===3&&s.tokens[s.blankIndex]&&s.english&&!/[\p{Script=Han}ぁ-ヾ]/u.test(s.english)));
  for(const u of units){
    assert(/[ぁ-ヾ一-龠]/u.test(u.grammar),u.id);
    assert(u.follow&&u.followEn&&u.followKana&&!/[\p{Script=Han}|]/u.test(u.followKana),u.id);
    for(const q of [u.reverse,u.probe,...u.later,...u.questions]){
      assert.equal(new Set(q.options).size,3,u.id);
      assert(q.why&&q.ask,u.id);
    }
    assert.equal(new Set(u.reverse.readings).size,3,u.id);
    assert(!/\p{Script=Han}/u.test(r.context.RIReadingGuide(u.grammar+' '+u.focus[1]+' '+u.prompt)),u.id);
  }
});
test('bulk skip and undo across reload preserve studied lines, aid status and grammar skips',async()=>{
  const r=runtime();await act(r,'level','N5');
  await act(r,'open','n5-hello');await act(r,'follow');await act(r,'grammar-known','n5-hello');
  await act(r,'map');await act(r,'batch');await act(r,'pick-page');await act(r,'multi-skip');
  assert.equal(r.snapshot().course.retired.length,10);assert.match(r.html,/Undo last group/);
  const re=runtime({storage:r.storage});assert.equal(re.snapshot().course.retired.length,10);
  assert.equal(re.snapshot().course.seen.length,2);
  assert.deepEqual(re.snapshot().course.grammar,['n5-hello']);
  await act(r,'undo-batch');assert.equal(r.snapshot().course.retired.length,0);
  await act(r,'grammar');assert.match(r.html,/Grammar guide/);
  await r.action('tab',{tab:'islands'});assert.match(r.html,/Course islands/);
  const input=r.document.querySelector('#atlas-query');input.id='atlas-query';input.value='次第';
  await r.document.emit('input',{target:input});
  assert.match(r.document.querySelector('#atlas-results').innerHTML,/The ridge reopens/);
});
test('later memory requires a second day, a separate grammar answer and independent listening',async()=>{
  const r=runtime(),id='n5-hello';await act(r,'open',id);await passCourseCheck(r,id);
  await passCourseCheck(r,id,'later');
  assert.equal(!!r.snapshot().course.memory[id].kept,false);
  await act(r,'retell',id);await act(r,'show-ask');await act(r,'rating','both');
  await act(r,'retell',id);await act(r,'rating','said');
  assert.equal(r.snapshot().course.memory[id].retells,1);
  r.clock.advance(DAY);await act(r,'map');assert.match(r.html,/island reviews? due/);
  await passCourseCheck(r,id,'later');assert.equal(r.snapshot().course.memory[id].kept,true);
  await act(r,'retell',id);await act(r,'rating','said');await r.action('tab',{tab:'progress'});
  const m=r.snapshot().course.memory[id];assert(m.active&&m.responded&&m.retells===2);
  assert.match(r.html,/<b>1<\/b>Mastered/);
  const re=runtime({storage:r.storage});assert.equal(re.snapshot().course.memory[id].kept,true);
  await passCourseCheck(re,id,'later','1');assert.equal(re.snapshot().course.memory[id].needs,true);
  assert.equal(re.snapshot().course.memory[id].kept,false);
});
test('grammar practice cannot stand in for an island pass or spoken evidence',async()=>{
  const r=runtime();await act(r,'grammar-test','n5-hello');
  for(let i=0;i<2;i++){await act(r,'answer','0');await act(r,'advance');}
  assert.match(r.html,/Grammar check complete/);
  assert(r.snapshot().course.memory['n5-hello'].grammarDate);assert.deepEqual(r.snapshot().course.passed,{});
  await act(r,'retell','n5-hello');await act(r,'model');await act(r,'rating','both');
  assert.equal(r.snapshot().course.memory['n5-hello'].retells,undefined);
});
test('vocabulary skill scheduling survives backups, prevents silent listening and same-day inflation',async()=>{
  const r=runtime();await vocabAction(r,'open');
  assert.match(r.html,/Vocabulary/);await vocabAction(r,'drill','listening');
  const d=r.hooks.getUI().wordDrill,k=d.w.id;
  await vocabAction(r,'answer',0);assert.equal(r.snapshot().dictionary[k],undefined);
  await vocabAction(r,'hear',k);await vocabAction(r,'answer',d.options.indexOf(d.answer));
  assert.equal(r.snapshot().dictionary[k].listening[1],1);
  await vocabAction(r,'open');await vocabAction(r,'park',k);
  const re=runtime({storage:r.storage});assert.equal(re.snapshot().dictionary[k].parked,true);
  assert.equal(re.snapshot().dictionary[k].listening[1],1);
  assert.equal(re.snapshot().dictionary[k].reading,undefined);
});
test('exam centre keeps five full papers per level with independent skills and no exact repeat within a form',()=>{
  const r=runtime(),all=r.context.RI_PAPERS;
  for(const [level,expected] of Object.entries({N5:[21,17,5,24],N4:[28,21,8,28],N3:[35,22,16,28],N2:[30,21,20,30]})){
    assert.equal(all[level].length,5);
    for(const paper of all[level]){
      const items=new Set();
      for(const [n,k] of ['Vocabulary','Grammar','Reading','Listening'].entries())assert.equal(paper.filter(q=>q.kind===k).length,expected[n]);
      for(const q of paper){
        const id=q.passage+'|'+q.ask+'|'+q.options[0];
        assert(!items.has(id),level+' '+id);items.add(id);
        assert(q.ask&&q.why&&q.type&&q.options.every(x=>x&&typeof x==='string'));
        assert(q.options.length===3||q.options.length===4);
        if(q.kind==='Listening')assert(q.spoken||q.passage);
      }
    }
  }
});
test('timed mock hides answers, restores order, enforces section boundaries, breaks and audio lock',async()=>{
  const r=runtime();await examAction(r,'home');await examAction(r,'timed',0);
  await examAction(r,'answer',1);await examAction(r,'flag');
  assert.doesNotMatch(r.html,/answer-note/);
  const re=runtime({storage:r.storage});let t=re.snapshot().exams.active;
  assert.equal(t.answers[0],1);assert.equal(t.flag[0],0);assert.deepEqual(t.order[0],r.snapshot().exams.active.order[0]);
  const first=t.at;
  await examAction(re,'go',t.ids.length-1);assert.equal(re.snapshot().exams.active.at,first);
  re.clock.advance(20*60000+10);assert.equal(re.snapshot().exams.active.pause,true);
  await examAction(re,'continue');re.clock.advance(40*60000+10);
  assert.equal(re.snapshot().exams.active.pause,true);await examAction(re,'continue');
  const pos=re.snapshot().exams.active.at;await examAction(re,'answer',0);
  assert.equal(re.snapshot().exams.active.answers[pos],-1);
  await examAction(re,'listen');await examAction(re,'listen');assert.equal(re.engines[0].calls.length,1);
  await examAction(re,'answer',0);assert.equal(re.snapshot().exams.active.answers[pos],0);
  re.clock.advance(30*60000+10);
  assert.equal(re.snapshot().exams.active,null);assert.equal(re.snapshot().exams.history.length,1);
  assert.match(re.html,/Focus on/);
  await examAction(re,'retry',0);assert.equal(re.snapshot().exams.active.ids.length,t.ids.length-1);
});
test('diagnostic feedback and untimed scripts, N2 combined section, and practice discard',async()=>{
  const r=runtime();await examAction(r,'home');await examAction(r,'level','N2');
  await examAction(r,'diagnostic');assert.match(r.html,/Diagnostic/);
  await examAction(r,'answer',0);assert.match(r.html,/answer-note/);
  await examAction(r,'home');await examAction(r,'warn');await examAction(r,'discard');
  await examAction(r,'drill','Listening');await examAction(r,'reveal');await examAction(r,'answer',0);
  assert.match(r.html,/answer-note/);assert.equal(r.snapshot().exams.active.revealed[0],0);
  await examAction(r,'home');await examAction(r,'warn');await examAction(r,'discard');
  await examAction(r,'timed',4);r.clock.advance(105*60000+1);assert.equal(r.snapshot().exams.active.pause,true);
  await examAction(r,'continue');r.clock.advance(50*60000+1);
  assert.equal(r.snapshot().exams.history[0].form,4);
});
test('sparse persistence keeps old and new evidence even at the end of a very large deck',async()=>{
  const r=runtime(),id=r.context.RI_BOOK.sentences.at(-1).id;
  await act(r,'park',id);const data=JSON.parse(r.storage.get(KEY));
  assert(Object.keys(data.progress.records).length<10);assert.equal(data.progress.records[id].parked,true);
  const re=runtime({storage:r.storage});assert.equal(re.snapshot().progress.records[id].parked,true);
  assert.equal(re.snapshot().progress.records['n5-hello-1'].parked,false);
});

test('all twenty timed forms run through their real section boundaries, playback gates and scoring',async()=>{
  const r=runtime(),bank=r.context.RI_PAPERS;
  await examAction(r,'home');
  let total=0;
  for(const [level,forms] of Object.entries(bank)){
    await examAction(r,'level',level);
    for(const [form,items] of forms.entries()){
      await examAction(r,'timed',form);
      for(const [i,item] of items.entries()){
        if(item.kind==='Listening')await examAction(r,'listen');
        await examAction(r,'answer',0);total++;
        if(i===items.length-1||items[i+1].kind==='Listening'&&item.kind!=='Listening'||level!=='N2'&&item.kind==='Vocabulary'&&items[i+1].kind==='Grammar'){
          await examAction(r,'confirm');await examAction(r,'submit');
          if(i<items.length-1)await examAction(r,'continue');
        }else await examAction(r,'go',i+1);
      }
      const h=JSON.parse(r.storage.get(KEY)).exams.history[0];
      assert.equal(h.level,level);assert.equal(h.form,form);assert(h.answers.every(v=>v===0),level+' / '+form);
      assert.match(r.html,/correct/);await examAction(r,'home');
    }
  }
  assert.equal(total,1770);assert.equal(r.engines[0].calls.length,550);
  const re=runtime({storage:r.storage});assert.equal(re.snapshot().exams.history.length,20);
});
test('interrupted timed listening never grants a play or opens a silent answer',async()=>{
  const r=runtime({deferredSpeech:true});await examAction(r,'home');await examAction(r,'level','N2');await examAction(r,'timed',0);
  r.clock.advance(105*60000+1);await examAction(r,'continue');
  const pending=examAction(r,'listen');await flush();await r.action('course-stop');await pending;
  await examAction(r,'answer',0);
  const m=r.snapshot().exams.active;assert.equal(m.played.length,0);assert.equal(m.answers[m.at],-1);
});
test('all grammar prompts have a single blank, three unique choices and a separate reverse check',()=>{
  const r=runtime(),units=r.context.RI_BOOK.units;
  assert.equal(new Set(units.map(u=>u.probe.written)).size,620);
  for(const u of units){
    assert.equal(u.probe.written.split('＿').length,2,u.id);
    assert.equal(u.probe.reading.split('＿').length,2,u.id);
    assert(u.probe.ask.includes(u.probe.english),u.id);
    assert(!/[\p{Script=Han}]/u.test(u.probe.reading));
    assert.equal(u.reverse.readings.length,3);
  }
});
test('a retained item requires unaided evidence on two different days, even after assisted success',async()=>{
  const r=runtime(),id='n4-rail';
  await act(r,'unit',id);await act(r,'answer','0');await act(r,'advance');await act(r,'hint');await act(r,'answer','0');await act(r,'advance');
  r.clock.advance(DAY);await passCourseCheck(r,id,'later');assert(!r.snapshot().course.memory[id].kept);
  r.clock.advance(DAY);await passCourseCheck(r,id,'later');assert(r.snapshot().course.memory[id].kept);
});

test('the full dictionary covers every level with valid kana, single identifiers and in-island practice',async()=>{
  const r=runtime(),words=r.context.RI_WORDS;
  assert.equal(words.length,5602);assert.equal(new Set(words.map(w=>w[1]+'|'+w[2])).size,words.length);
  for(const [level,head,kana,en] of words){
    assert(head&&en&&r.context.RI_BOOK.levels.includes(level));
    assert(/^[ぁ-ゖァ-ヾー・、\s]+$/u.test(kana),head+' '+kana);
  }
  await act(r,'open','n5-hello');assert.match(r.html,/Words in this island/);
  await vocabAction(r,'related','n5-hello');assert.match(r.html,/Return to island/);
  const d=r.hooks.getUI().wordDrill;
  await vocabAction(r,'answer',d.options.indexOf(d.answer));assert.match(r.html,/Next review/);
  await act(r,'open','n5-hello');assert.equal(r.snapshot().course.view,'lesson');
});
test('backup round trip includes word schedules, speaking dates, active mock, linked personal islands and skips',async()=>{
  const r=runtime(),id='n5-hello';
  await act(r,'open',id);await act(r,'build',id);
  function input(name,value){r.document.querySelector('#'+name).value=value;}
  input('island-name','My reply');input('island-level','N5');input('island-source','I am Ken. | わたし は けん です。');
  await r.document.emit('submit',{target:{id:'island-form'},preventDefault(){}});
  const personal=r.snapshot().customIslands[0].id;assert.equal(r.snapshot().course.links[personal],id);
  await act(r,'retell',id);await act(r,'rating','said');await act(r,'skip','n4-rail');
  await vocabAction(r,'open');await vocabAction(r,'drill','meaning');
  const d=r.hooks.getUI().wordDrill;await vocabAction(r,'answer',d.options.indexOf(d.answer));
  await examAction(r,'home');await examAction(r,'timed',2);await examAction(r,'answer',1);
  const re=runtime();await re.importBackup(JSON.parse(r.storage.get(KEY)));
  const data=re.snapshot();assert.equal(data.course.links[personal],id);
  assert.equal(data.exams.active.answers[0],1);assert.equal(data.course.retired[0],'n4-rail');
  assert.equal(data.dictionary[d.w.id].meaning[1],1);assert.equal(data.course.memory[id].retells,1);
});

// Drive real walk actions one speech completion at a time. A pending utterance
// can be cancelled just like one interrupted by the listener on a phone.
test('a continuous walk crosses N5 into N4 and resumes the unfinished line after reload', async () => {
  const r = runtime({ initial:{...legacyFixture(),walk:{}}, deferredSpeech: true }), engine = r.engines[0];
  const lines = r.context.RI_BOOK.sentences, boundary = lines.findIndex(s => s.level === 'N4');
  const [last, first, second, third] = lines.slice(boundary-1, boundary+3);
  assert.equal(last.level, 'N5');
  const running = r.action('walk-start', { id: last.id }); await flush();
  assert.equal(r.snapshot().tab, 'walk');
  assert.equal(engine.calls.at(-1).text, last.ttsText);
  engine.finish(); await flush();
  const saved = JSON.parse(r.storage.get(KEY));
  assert.equal(saved.walk.id, first.id, 'save the next line before the gap');
  assert.equal(saved.progress.records[last.id].listens, 1);
  assert(!saved.course.passed[last.islandId], 'hearing the island does not pass its check');
  r.clock.advance(1999); await flush(); assert.equal(engine.pending.length, 0);
  r.clock.advance(1); await flush(); assert.equal(engine.calls.at(-1).text, first.ttsText);
  engine.finish(); await flush(); r.clock.advance(2000); await flush();
  assert.equal(engine.calls.at(-1).text, second.ttsText, 'continue beyond the default two-line study session');
  await r.action('walk-toggle'); await running;
  assert.equal(engine.pending.length, 0);
  assert.equal(r.snapshot().progress.records[second.id].listens, 0);

  const re = runtime({ deferredSpeech: true, storage: r.storage }), voice = re.engines[0];
  assert.equal(re.snapshot().walk.id, second.id);
  assert.equal(voice.calls.length, 0, 'reloading should not autoplay');
  const resumed = re.action('walk-toggle'); await flush();
  assert.equal(voice.calls.at(-1).text, second.ttsText);
  voice.finish(); await flush();
  assert.equal(re.snapshot().walk.id, third.id);
  await re.action('walk-toggle'); await resumed;
  re.clock.advance(5000); await flush();
  assert.equal(voice.calls.length, 1, 'pausing during the gap cancels the next utterance');
});

test('a walk skips a retired island and individual parked sentences in course order', async () => {
  const r = runtime({ initial:{...legacyFixture(),walk:{}}, deferredSpeech: true }), engine = r.engines[0];
  const { units, sentences } = r.context.RI_BOOK;
  const last = sentences.findLast(s => s.islandId === units[0].id);
  const [parked, target] = sentences.filter(s => s.islandId === units[2].id);
  await act(r, 'skip', units[1].id);
  await r.action('difficulty', { id: parked.id, value: 'easy' });
  const running = r.action('walk-start', { id: last.id }); await flush();
  engine.finish(); await flush(); r.clock.advance(2000); await flush();
  assert.deepEqual(engine.calls.map(c => c.text), [last.ttsText, target.ttsText]);
  await r.action('walk-toggle'); await running;
  const s = r.snapshot();
  assert.equal(s.walk.id, target.id);
  assert(s.course.retired.includes(units[1].id));
  assert(s.progress.records[parked.id].parked);
  assert.equal(s.progress.records[parked.id].listens, 0);
});

test('finishing the final N2 line ends the walk without wrapping or awarding mastery', async () => {
  const r = runtime({ initial:{...legacyFixture(),walk:{}}, deferredSpeech: true }), engine = r.engines[0];
  const last = r.context.RI_BOOK.sentences.at(-1);
  assert.equal(last.level, 'N2');
  const running = r.action('walk-start', { id: last.id }); await flush();
  assert.equal(engine.calls.at(-1).text, last.ttsText);
  assert.equal(r.snapshot().walk.done, false);
  engine.finish(); await flush(); r.clock.advance(5000); await flush();
  assert.equal(engine.calls.length, 1); await running;
  const s = JSON.parse(r.storage.get(KEY));
  assert.equal(s.walk.done, true);
  assert.equal(s.progress.records[last.id].listens, 1);
  assert(!s.course.passed[last.islandId]);
  assert.equal(runtime({ storage: r.storage }).snapshot().walk.done, true);
});

test('walk repeat waits for the last Japanese repeat before advancing', async () => {
  const r = runtime({ deferredSpeech: true }), engine = r.engines[0];
  const [line, next] = r.context.RI_BOOK.sentences.slice(4,6);
  await r.setting('shadowReps', 2); await r.setting('shadowGap', 2500);
  const started = r.action('walk-start', { id: line.id }); await flush();
  await r.action('walk-toggle'); await started;
  await r.action('walk-mode', { id: 'repeat' });
  const running = r.action('walk-toggle'); await flush();
  assert.equal(engine.calls.at(-1).text, line.ttsText);
  engine.finish(); await flush();
  assert.equal(r.snapshot().walk.id, line.id);
  r.clock.advance(2499); await flush(); assert.equal(engine.pending.length, 0);
  r.clock.advance(1); await flush(); assert.equal(engine.calls.at(-1).text, line.ttsText);
  engine.finish(); await flush();
  assert.equal(r.snapshot().walk.id, next.id);
  await r.action('walk-toggle'); await running;
});

test('walk recall leaves time to answer and gives no Japanese listening credit for English', async () => {
  const r = runtime({ deferredSpeech: true }), engine = r.engines[0];
  const [line, next] = r.context.RI_BOOK.sentences;
  const started = r.action('walk-start', { id: line.id }); await flush();
  await r.action('walk-toggle'); await started;
  await r.action('walk-mode', { id: 'recall' });
  const running = r.action('walk-toggle'); await flush();
  assert.equal(engine.calls.at(-1).text, line.english);
  assert.match(engine.calls.at(-1).options.lang, /^en-/);
  engine.finish(); await flush();
  assert.equal(r.snapshot().progress.records[line.id].listens, 0);
  assert.equal(r.snapshot().walk.id, line.id);
  r.clock.advance(r.snapshot().settings.handsFreeGap); await flush();
  assert.equal(engine.calls.at(-1).text, line.ttsText);
  engine.finish(); await flush();
  assert.equal(r.snapshot().walk.id, next.id);
  await r.action('walk-toggle'); await running;
});

test('leaving a walk opens the same line in practice, shadow, recall or its lesson', async () => {
  const r = runtime({ initial:{...legacyFixture(),walk:{}}, deferredSpeech: true }), engine = r.engines[0];
  await r.setting('autoAudio', false);
  const line = r.context.RI_BOOK.sentences.find(s => s.level === 'N3' && s.id.endsWith('-8'));
  for (const mode of ['practice', 'shadow', 'recall', 'lesson']) {
    const running = r.action('walk-start', { id: line.id }); await flush();
    assert.equal(engine.calls.at(-1).text, line.ttsText);
    await r.action('walk-study', { id: mode }); await running;
    const s = r.snapshot(), { practice, recallQueue, recallAt } = s.runtime;
    assert.equal(engine.pending.length, 0);
    assert.equal(s.activeIslandId, line.islandId);
    assert.equal(s.tab, mode === 'lesson' ? 'course' : mode);
    if (mode === 'practice') assert.equal(practice.ids[practice.at], line.id);
    if (mode === 'shadow') assert.equal(r.hooks.current().id, line.id);
    if (mode === 'recall') assert.equal(recallQueue[recallAt], line.id);
    if (mode === 'lesson') {
      assert.equal(s.course.view, 'lesson');
      assert.equal(s.course.unit, line.islandId);
      const unit = r.context.RI_BOOK.units.find(u => u.id === line.islandId);
      assert.equal(s.course.part, unit.story ? 3 : 2, 'open the section containing line eight');
    }
  }
});

test('walk scope limits the route and linked personal islands follow their parent when mixed in', () => {
  const initial = legacyFixture();
  initial.customIslands[0].level = 'N5';
  initial.course = { links: { 'custom-existing': 'n5-hello' } };
  const r = runtime({ initial }), s = r.snapshot(), { RI_BOOK, RIWalk } = r.context;
  const start = RI_BOOK.sentences.findLastIndex(line => line.islandId === 'n5-hello');
  const last = RI_BOOK.sentences[start], next = RI_BOOK.sentences[start+1];
  const route = () => {
    const { ids, at } = RIWalk.path(s, last.id);
    return at < 0 ? [] : Array.from(ids.slice(at), line => line.id);
  };
  assert.deepEqual(route().slice(0,2), [last.id, next.id]);
  s.walk.mix = true;
  assert.deepEqual(route().slice(0,3), [last.id, 'custom-existing-1', next.id]);
  s.walk.scope = 'level';
  assert.equal(route().at(-1), RI_BOOK.sentences.findLast(line => line.level === 'N5').id);
  s.walk.scope = 'island';
  assert.deepEqual(route(), [last.id]);
  s.progress.records[last.id].parked = true;
  assert.deepEqual(route(), [], 'a parked final bookmark must not restart the island');
});

test('the Islands home contains the entire mapped course and one player route with stable line IDs', async () => {
  const r=runtime(), {RI_BOOK,RIWalk}=r.context;
  await r.action('tab',{tab:'islands'});
  assert.match(r.html,/Your islands/);
  assert.match(r.html,/Play from here/);
  assert.doesNotMatch(r.html,/data-tab="course"/);
  const route=RIWalk.path(r.snapshot(),RI_BOOK.sentences[0].id);
  assert.deepEqual(Array.from(route.ids,s=>s.id),Array.from(RI_BOOK.sentences,s=>s.id));
  assert.equal(route.islands.length,620);
  assert.equal(route.ids.length,9300);
  assert.equal(route.at,0);
  await act(r,'level','N3');
  await r.action('tab',{tab:'walk'});
  assert.equal(r.snapshot().walk.id,'n3-rail-1');
  await r.action('walk-scope',{id:'level'});
  assert.match(r.html,/180 islands/);
  await r.action('walk-scope',{id:'island'});
  assert.match(r.html,/1 island · 15 lines/);
  await r.action('walk-scope',{id:'all'});
  assert.match(r.html,/620 islands/);
});
test('island, player and practice controls retain an exact bookmarked line within its group',async()=>{
  const r=runtime({deferredSpeech:true});
  await r.setting('autoAudio',false);
  const id='n5-hello-2';
  const running=r.action('walk-start',{id});await flush();
  await r.action('walk-study',{id:'lesson'});await running;
  assert.match(r.html,/Audio bookmark/);
  assert.match(r.html,/data-action="walk-start"[^>]*data-id="n5-hello-2"/);
  const re=runtime({storage:r.storage});
  await act(re,'study','shadow');
  assert.equal(re.hooks.current().id,id);
  await re.action('tab',{tab:'practice'});
  assert.equal(re.snapshot().runtime.practice.ids[0],id);
  await re.action('tab',{tab:'recall'});
  assert.equal(re.snapshot().runtime.recallQueue[0],id);
  await re.action('tab',{tab:'walk'});
  assert.equal(re.snapshot().walk.id,id);
  await re.action('walk-study',{id:'lesson'});
  await act(re,'part','1');await act(re,'study','shadow');
  assert.equal(re.hooks.current().id,'n5-hello-3');
});
test('walk skip acts on the visible line during a gap and undo restores its prior evidence',async()=>{
  const r=runtime({initial:{...legacyFixture(),walk:{}},deferredSpeech:true});
  const running=r.action('walk-start',{id:'n5-hello-1'});await flush();
  r.engines[0].finish();await flush();
  assert.equal(r.snapshot().walk.id,'n5-hello-2');
  const prior=r.snapshot().progress.records['n5-hello-1'];
  const continuePlaying=r.action('walk-park');await flush();
  await r.action('walk-toggle');await Promise.all([running,continuePlaying]);
  let data=r.snapshot();
  assert.equal(data.progress.records['n5-hello-1'].parked,true);
  assert.equal(data.progress.records['n5-hello-2'].parked,false);
  await r.action('walk-undo');
  data=r.snapshot();
  assert.equal(data.walk.id,'n5-hello-1');
  assert.deepEqual(data.progress.records['n5-hello-1'],prior);
  await r.action('walk-skip');
  assert.equal(r.snapshot().walk.id,r.context.RI_BOOK.sentences[15].id);
  await r.action('walk-undo');
  assert.equal(r.snapshot().walk.id,'n5-hello-1');
});
test('prepared walks cross boundaries, ignore English prompts and resume at the first unfinished line after seeking',async()=>{
  const r=runtime({initial:{...legacyFixture(),walk:{}},deferredSpeech:true}),p=r.players[0];
  const [a,b,c]=r.context.RI_BOOK.sentences.slice(14,17);
  await r.setting('provider','azure');
  const running=r.action('walk-start',{id:a.id});await flush();await r.action('walk-toggle');await running;
  await r.action('walk-announce');await r.action('walk-language',{id:'en-ja'});
  await r.action('prepare-background',{mode:'walk'});
  const clips=p.segments;
  assert.equal(clips[0].cue.phase,'title');
  assert.equal(clips[0].lang,'en-GB');
  assert.equal(clips[3].cue.phase,'title');
  assert.equal(clips[3].cue.sentenceId,b.id);
  const jp=clips.filter(x=>x.lang==='ja-JP');
  assert(jp.length>=2&&jp.length<=30);
  await r.action('background-play');
  p.config.onHeard(clips[0].cue);p.config.onHeard(clips[1].cue);
  assert.equal(r.snapshot().progress.records[a.id].listens,0);
  p.config.onHeard(jp[1].cue);
  assert.equal(r.snapshot().walk.id,a.id);
  p.config.onHeard(jp[0].cue);
  assert.equal(r.snapshot().walk.id,c.id);
  assert.equal(r.snapshot().activeIslandId,b.islandId);
  assert.equal(r.snapshot().progress.records[b.id].listens,1);
  const restored=runtime({storage:r.storage});
  assert.equal(restored.snapshot().walk.id,c.id);
  assert(restored.snapshot().walk.announce);
  assert(restored.snapshot().walk.bilingual);
  await r.action('walk-mode',{id:'shadow'});
  assert.equal(p.state.ready,false);
});
test('interrupted playback of a personal island, old saves and invalid bookmarks stay usable',async()=>{
  const initial=legacyFixture();
  initial.walk={id:'<bad>',mode:'invalid',scope:'bad',done:true};
  const r=runtime({initial,deferredSpeech:true});
  assert.equal(r.snapshot().walk.id,null);
  assert.equal(r.snapshot().walk.mode,'listen');
  assert.equal(r.snapshot().walk.done,false);
  const id=initial.customSentences[0].id;
  const running=r.action('walk-start',{id});await flush();
  assert.equal(r.engines[0].calls[0].text,initial.customSentences[0].ttsText);
  await r.action('walk-toggle');await running;
  const re=runtime({storage:r.storage});
  assert.equal(re.snapshot().walk.id,id);
  await re.action('walk-study',{id:'shadow'});
  assert.equal(re.hooks.current().id,id);
});
test('English-only walk saves the next line across islands without Japanese listening or review credit', async()=>{
  const r=runtime({deferredSpeech:true}),engine=r.engines[0];
  const [a,b]=r.context.RI_BOOK.sentences.slice(14,16);
  const paused=r.action('walk-start',{id:a.id});await flush();
  await r.action('walk-toggle');await paused;
  assert.match(r.html,/English then Japanese/);assert.match(r.html,/English only/);
  await r.action('walk-language',{id:'en'});
  const running=r.action('walk-toggle');await flush();
  assert.equal(engine.calls.at(-1).text,a.english);assert.equal(engine.calls.at(-1).options.lang,'en-GB');
  engine.finish();await flush();r.clock.advance(2000);await flush();
  assert.equal(engine.calls.at(-1).text,b.english);assert.equal(engine.calls.at(-1).options.lang,'en-GB');
  await r.action('walk-toggle');await running;
  const re=runtime({storage:r.storage}),s=re.snapshot();
  assert.equal(s.walk.id,b.id);assert.equal(s.activeIslandId,b.islandId);assert.equal(s.walk.englishOnly,true);
  assert.equal(s.progress.records[a.id].listens,0);assert(!s.progress.records[a.id].nextReview);
  assert(!s.passes[a.id]);assert.equal(re.hooks.overview().today,0);
});

test('bilingual walk resumes the English cue after interruption and advances once Japanese finishes',async()=>{
  const r=runtime({initial:{...legacyFixture(),walk:{}},deferredSpeech:true}),engine=r.engines[0],[a,b]=r.context.RI_BOOK.sentences;
  await act(r,'open',a.islandId);await r.action('tab',{tab:'walk'});await r.action('walk-language',{id:'en-ja'});
  const interrupted=r.action('walk-toggle');await flush();engine.finish();await flush();
  assert.equal(r.snapshot().walk.id,a.id);await r.action('walk-toggle');await interrupted;
  const running=r.action('walk-toggle');await flush();
  assert.equal(engine.calls.at(-1).text,a.english);engine.finish();await flush();r.clock.advance(2000);await flush();
  assert.equal(engine.calls.at(-1).text,a.ttsText);assert.equal(r.snapshot().walk.id,a.id);
  engine.finish();await flush();
  await r.action('walk-toggle');await running;
  assert.equal(r.snapshot().walk.id,b.id);assert.equal(r.snapshot().progress.records[a.id].listens,1);
});

test('English-only prepared tracks move the bookmark only for fully heard translations',async()=>{
  const r=runtime(),p=r.players[0],[a,b]=r.context.RI_BOOK.sentences;
  await act(r,'open',a.islandId);await r.action('tab',{tab:'walk'});await r.action('walk-language',{id:'en'});
  await r.setting('provider','voicevox');assert.match(r.html,/Choose a bilingual voice/);
  await r.setting('provider','azure');await r.action('walk-announce');
  await r.action('prepare-background',{mode:'walk'});
  assert(p.segments.length>2&&p.segments.every(x=>x.lang==='en-GB'));
  const [title,translation]=p.segments;
  assert.equal(title.cue.phase,'title');assert.equal(translation.text,a.english);
  p.config.onHeard(title.cue);assert.equal(r.snapshot().walk.id,a.id);
  p.config.onHeard(translation.cue);assert.equal(r.snapshot().walk.id,b.id);
  assert.equal(r.snapshot().progress.records[a.id].listens,0);
  await r.action('walk-language',{id:'ja'});assert.equal(p.state.ready,false);
  await r.action('prepare-background',{mode:'walk'});
  assert(p.segments.some(x=>x.lang==='ja-JP'&&x.text===b.ttsText));
});

test('English is available on island lines, grouped playback, shadow and recall with no listening credit',async()=>{
  const r=runtime(),[a,b]=r.context.RI_BOOK.sentences,engine=r.engines[0];
  await act(r,'open',a.islandId);
  assert.match(r.html,/data-action="listen-english"/);
  await r.action('listen-english',{id:a.id});assert.equal(engine.calls.at(-1).text,a.english);
  await act(r,'audio','english-pair');
  assert.deepEqual(engine.calls.slice(-2).map(x=>x.text),[a.english,b.english]);
  await act(r,'park',b.id);
  const before=engine.calls.length;await act(r,'audio','english-pair');assert.equal(engine.calls.length,before+1);
  for(const mode of ['shadow','recall']){
    await act(r,'open',a.islandId);await act(r,'study',mode);
    assert.match(r.html,/data-action="listen-english"/);
    await r.action('listen-english',{id:a.id});assert.equal(engine.calls.at(-1).text,a.english);
  }
  assert(engine.calls.every(x=>x.options.lang==='en-GB'));
  assert.equal(r.snapshot().progress.records[a.id].listens,0);assert.equal(r.hooks.overview().today,0);
});

test('English word and sentence answers only become audible after the exercise is answered',async()=>{
  const r=runtime(),engine=r.engines[0];
  await vocabAction(r,'open');assert.match(r.html,/data-action="wordlist-english"/);
  await vocabAction(r,'drill','meaning');const d=r.hooks.getUI().wordDrill;
  assert.doesNotMatch(r.html,/data-action="wordlist-english"/);
  await vocabAction(r,'english',d.w.id);assert.equal(engine.calls.length,0);
  await vocabAction(r,'answer',d.options.indexOf(d.answer));await vocabAction(r,'english',d.w.id);
  assert.equal(engine.calls.at(-1).text,d.w.meaning);assert.equal(engine.calls.at(-1).options.lang,'en-GB');
  await act(r,'unit','n5-hello');assert.doesNotMatch(r.html,/review-english-0/);
  await act(r,'audio','review-english-0');assert.equal(engine.calls.length,1);
  await act(r,'answer','0');assert.match(r.html,/review-english-0/);
  await act(r,'audio','review-english-0');assert.equal(engine.calls.length,2);
  assert.equal(engine.calls.at(-1).options.lang,'en-GB');
});
test('kanji reading, spelling and word formation wait for answers before offering speech and study links',async()=>{
  for(const [level,type] of [['N5','Kanji reading'],['N4','Spelling'],['N2','Word formation']]){
    const r=runtime(),bank=r.context.RI_PAPERS[level][0];
    const i=bank.findIndex(q=>q.type===type),q=bank[i];
    assert(i>=0);
    await examAction(r,'home'); await examAction(r,'level',level);
    await examAction(r,'practice',0);await examAction(r,'go',i);
    assert.doesNotMatch(r.html,/data-action="(?:exam-read|exam-options|kanji-text)"/);
    await examAction(r,'read');await examAction(r,'options');
    assert.equal(r.engines[0].calls.length,0);
    await examAction(r,'answer',1);
    const chars=(type==='Kanji reading'?q.passage.match(/【([^】]+)】/u)[1]:q.options[0]).match(/\p{Script=Han}/gu).join('');
    assert(r.html.includes('data-action="kanji-text" data-id="'+chars+'"'));
    assert.match(r.html,/data-action="exam-read"/);
    await examAction(r,'read');
    assert(r.engines[0].calls.length>0);
    assert.equal(r.snapshot().exams.active.revealed.length,0);
    await examAction(r,'home');
    assert(r.html.includes('data-action="kanji-missed" data-id="'+level+'"'));
    await examAction(r,'resume');assert.equal(r.snapshot().exams.active.at,i);
    assert.equal(r.snapshot().exams.active.answers[i],1);
  }
});
test('exam kanji priorities use actual wrong answers, clear corrected attempts and keep active timed questions private',async()=>{
  const r=runtime(),bank=r.context.RI_PAPERS.N5[0];
  const state=()=>JSON.parse(r.storage.get(KEY));
  const exam=r.context.createExam({get:state});
  const first=bank[0].passage.match(/【([^】]+)】/u)[1];
  await examAction(r,'home');await examAction(r,'timed',0);await examAction(r,'answer',1);
  assert.doesNotMatch(r.html,/data-action="kanji-(?:missed|text)"/);
  assert.equal(exam.missedKanji('N5'),'');
  await examAction(r,'home');await examAction(r,'warn');await examAction(r,'discard');
  await examAction(r,'practice',0);await examAction(r,'answer',1);
  assert(exam.missedKanji('N5').startsWith(first));
  assert.equal(exam.missedKanji('N4'),'');
  await examAction(r,'confirm');await examAction(r,'submit');
  assert.match(r.html,/Kanji from missed questions/);
  assert.match(r.html,/Study tested kanji · 1/);
  assert(exam.missedKanji('all').startsWith(first));
  const re=runtime({storage:r.storage});
  await examAction(re,'history',0);assert.match(re.html,/Study tested kanji · 1/);
  await examAction(re,'retry',0);await examAction(re,'answer',0);
  assert.equal(exam.missedKanji('N5'),'');
  await examAction(re,'confirm');await examAction(re,'submit');
  assert.doesNotMatch(re.html,/Kanji from missed questions/);
  assert.equal(exam.missedKanji(),'');
});
test('exam kanji links contain only bounded characters from the question and correct response',()=>{
  const r=runtime(),state=r.snapshot(),ui={examResult:0};
  const exam=r.context.createExam({get:()=>state,ui,esc:String,course:{suggest:()=>[]}});
  for(const [level,forms] of Object.entries(r.context.RI_PAPERS)){
    for(const [form,items] of forms.entries()){
      state.exams.history=[{level,form,mode:'timed',date:'2026-12-15',ids:items.map((_,i)=>i),answers:items.map(()=>1),revealed:[]}];
      const html=exam.view();
      const links=[...html.matchAll(/data-action="kanji-text" data-id="([^"]+)"/gu)];
      assert(links.length);
      const source=items.map(q=>q.passage+q.ask+q.options[0]).join('');
      const tested=exam.missedKanji(level);
      for(const [,id] of links){
        assert.match(id,/^\p{Script=Han}{1,200}$/u);
        assert([...id].every(x=>source.includes(x)&&tested.includes(x)));
      }
      assert([...tested].every(x=>links.some(([,id])=>id.includes(x))));
    }
  }
});

const kanjiAct=(r,a,id='')=>r.action('kanji-'+a,{id:String(id)});
const studyChar=(r,ch)=>kanjiAct(r,'view',ch.codePointAt(0).toString(36));
const pickK=(r,right=true)=>{
  const q=r.hooks.getUI().kanjiPage.q;
  return kanjiAct(r,'answer',q.options.findIndex(x=>(x===q.answer)===right));
};
async function passK(r){
  await kanjiAct(r,'check');await pickK(r);await kanjiAct(r,'spell');await pickK(r);
}
test('kanji bank includes every island, vocabulary and exam character with genuine example words and readings',async()=>{
  const r=runtime(),a=r.hooks.kanji;
  const {RI_WORDS,RI_PAPERS,RI_BOOK,RI_CHARACTERS}=r.context;
  const expected=new Set([...RI_BOOK.sentences.map(s=>s.ttsText),...RI_WORDS.map(x=>x[1]),...Object.values(RI_PAPERS).flat(2).map(q=>q.passage+q.ask+q.options.join(''))].join('').match(/\p{Script=Han}/gu));
  const ordered=a.sorted();
  assert.equal(ordered.length,1488);
  assert.equal(expected.size,ordered.length);
  assert.equal(new Set(ordered).size,ordered.length);
  for(const ch of expected){
    assert(RI_CHARACTERS[ch],ch);
    const data=a.info(ch);
    assert(data.words.length>0,ch);
    assert(data.words.every(w=>w.jp.includes(ch)&&!/[\p{Script=Han}]/u.test(w.k)&&w.k&&w.meaning),ch);
    for(const s of data.lines)assert(s.ttsText.includes(ch));
  }
  await act(r,'map');
  assert.match(r.html,/Learn kanji/);
  await kanjiAct(r,'open');
  assert.match(r.html,/starter characters/);
  assert.match(r.html,/Learn up to 5/);
  await kanjiAct(r,'start');
  assert.equal(r.snapshot().kanji.session.keys.length,5);
  assert.match(r.html,/Where it appears/);
});
test('one character unlocks app-wide only after both checks, and reviews require a different day',async()=>{
  const r=runtime(),k=r.hooks.kanji;
  await kanjiAct(r,'open');await studyChar(r,'私');
  assert.equal(k.known('私'),false);
  await kanjiAct(r,'check');
  await pickK(r);assert.equal(k.known('私'),false);
  await kanjiAct(r,'spell');await pickK(r);
  assert.equal(k.known('私'),true);
  assert.equal(r.snapshot().kanji.records['私'].step,1);
  assert.equal(r.hooks.overview().today,0);
  await studyChar(r,'私');await passK(r);
  assert.equal(r.snapshot().kanji.records['私'].step,1);
  r.clock.advance(DAY);
  await studyChar(r,'私');await passK(r);
  assert.equal(r.snapshot().kanji.records['私'].step,2);
  const s=r.context.RI_BOOK.sentences.find(s=>s.ttsText.startsWith('私は'));
  await kanjiAct(r,'jump',s.id);
  assert.match(r.html,/<ruby>私<rt>わたし/);
  await r.action('tab',{tab:'shadow'});assert.match(r.html,/<ruby>私<rt>わたし/);
  await r.action('tab',{tab:'recall'});await r.action('reveal');assert.equal(k.known('私'),true);
  const re=runtime({storage:r.storage});
  assert.equal(re.snapshot().kanji.records['私'].step,2);
  await kanjiAct(re,'open');await studyChar(re,'私');await kanjiAct(re,'check');await pickK(re,false);
  assert.equal(re.hooks.kanji.known('私'),false);
  assert.equal(re.snapshot().kanji.records['私'].step,0);
  assert.equal(re.snapshot().kanji.records['私'].due,re.snapshot().kanji.records['私'].last);
});
test('learned writing keeps unknown compounds intact, respects furigana, preserves readings in all 9300 lines',async()=>{
  const r=runtime(),k=r.hooks.kanji;
  await kanjiAct(r,'open');
  await studyChar(r,'日');await kanjiAct(r,'known');
  assert.doesNotMatch(k.writing('今日は月曜日です。','きょうは げつようびです。'),/[\p{Script=Han}]/u);
  await studyChar(r,'今');await kanjiAct(r,'known');
  assert.equal(k.writing('今日は月曜日です。','きょうは げつようびです。'),'<ruby>今日<rt>きょう</rt></ruby>は げつようびです。');
  assert.match(k.writing('今日は雨です。','きょうは あめです。'),/^<ruby>今日<rt>きょう/);
  await kanjiAct(r,'ruby');
  assert.equal(k.writing('今日は雨です。','きょうは あめです。'),'今日は あめです。');
  await kanjiAct(r,'mode','kana');assert.doesNotMatch(k.writing('今日は雨です。','きょうは あめです。'),/今日/);
  await kanjiAct(r,'mode','all');await kanjiAct(r,'ruby');
  let failures=[];
  for(const s of r.context.RI_BOOK.sentences){
    const reading=s.tokens.map(t=>t.kana).join(' ')+(s.end||'。');
    const output=k.writing(s.ttsText,reading);
    const back=output.replace(/<ruby>[^<]*<rt>(.*?)<\/rt><\/ruby>/g,'$1').replace(/<[^>]*>|\s/g,'');
    if(back!==reading.replace(/\s/g,''))failures.push(s.id);
  }
  assert.equal(failures.length,0,failures.slice(0,20).join(','));
});
test('missed kanji open real usage, speak both languages, then return to the same marked exam question',async()=>{
  const r=runtime();
  await examAction(r,'home');await examAction(r,'level','N5');await examAction(r,'practice',0);
  const index=r.context.RI_PAPERS.N5[0].findIndex(q=>q.passage.includes('【雨】'));
  await examAction(r,'go',index);await examAction(r,'answer',1);
  await kanjiAct(r,'text','雨');
  assert.match(r.html,/Where it appears/);assert.match(r.html,/mock paper/);assert.match(r.html,/あめ/);
  const id='雨'.codePointAt(0).toString(36)+'.0';
  await kanjiAct(r,'speak',id);await kanjiAct(r,'english',id);
  assert.equal(r.engines[0].calls.at(-2).text,'あめ');
  assert.equal(r.engines[0].calls.at(-1).options.lang,'en-GB');
  await kanjiAct(r,'known');await kanjiAct(r,'back');
  assert.equal(r.snapshot().tab,'exams');assert.equal(r.snapshot().exams.active.at,index);
  assert.equal(r.snapshot().exams.active.answers[index],1);assert.match(r.html,/【雨】/);
  await kanjiAct(r,'missed','N5');assert.match(r.html,/From exam mistakes/);
  assert.match(r.html,/雨/);
  assert.equal(r.hooks.getUI().kanjiPage.source,'missed');
});
test('kanji study saves a small set, survives backup, and rejects invented characters and forged counters',async()=>{
  const r=runtime();
  await kanjiAct(r,'open');await kanjiAct(r,'start');
  const chars=r.snapshot().kanji.session.keys;
  await passK(r);await kanjiAct(r,'advance');
  const backup=JSON.parse(r.storage.get(KEY));
  backup.kanji.records['<bad>']={manual:true,step:5};
  backup.kanji.records[chars[2]]={step:200,due:'<bad>'};
  const re=runtime();await re.importBackup(backup);
  const state=re.snapshot();
  assert.equal(state.kanji.session.at,1);
  assert.equal(state.kanji.records[chars[0]].step,1);
  assert.equal(state.kanji.records[chars[2]].step,0);
  assert.equal(state.kanji.records['<bad>'],undefined);
  assert.equal(re.hooks.getUI().kanjiPage.current,chars[1]);
  assert.doesNotMatch(re.html,/<bad>/);
});

test('a learned character follows the chosen line into Walk, recall, word chips and the island',async()=>{
  const r=runtime({deferredSpeech:true});
  const s=r.context.RI_BOOK.sentences[1];
  await kanjiAct(r,'open');await studyChar(r,'私');await passK(r);
  assert.match(r.hooks.getUI().kanjiToken(s,0),/<ruby>私<rt>わたし/);
  assert.equal(r.hooks.getUI().kanjiToken(s,1),'は');
  await kanjiAct(r,'jump',s.id);
  assert(r.html.includes('id="example-'+s.id+'"'));assert.equal(r.snapshot().course.line,s.id);
  const run=r.action('walk-start',{id:s.id});await flush();
  await r.action('walk-toggle');await run;
  assert.match(r.html,/<ruby>私<rt>わたし/);
  await r.action('walk-study',{id:'recall'});
  assert.doesNotMatch(r.html,/class="kana recall-answer"/);
  await r.setting('autoAudio',false);
  await r.action('reveal');assert.match(r.html,/class="kana recall-answer" lang="ja"><ruby>私<rt>わたし/);
  await kanjiAct(r,'sentence',s.id);await kanjiAct(r,'mode','kana');await kanjiAct(r,'back');
  assert.doesNotMatch(r.html,/<ruby>私/);
  assert.equal(r.hooks.getUI().kanjiToken(s,0),'わたし');
});

test('the active kanji set takes precedence over recommendations, and corrected reviews leave due today',async()=>{
  const r=runtime();
  await kanjiAct(r,'open');await kanjiAct(r,'start');await passK(r);
  await kanjiAct(r,'advance');const k=r.snapshot().kanji.session.keys[1];
  await kanjiAct(r,'list');assert.match(r.html,/Your current set/);assert.match(r.html,/Continue set · 2/);
  await kanjiAct(r,'continue');assert.equal(r.hooks.getUI().kanjiPage.current,k);
  await kanjiAct(r,'check');await pickK(r,false);await kanjiAct(r,'list');
  await kanjiAct(r,'filter','due');assert.match(r.html,/Due now/);assert.doesNotMatch(r.html,/id="kanji-next"/);
  await kanjiAct(r,'batch');assert.equal(r.hooks.getUI().kanjiPage.current,k);await passK(r);
  await kanjiAct(r,'advance');await kanjiAct(r,'list');assert.match(r.html,/You’re up to date/);
});

test('exam explanations switch between Japanese readings and English only after answering or in results',async()=>{
  const r=runtime(),engine=r.engines[0];
  await examAction(r,'home');await examAction(r,'level','N5');await examAction(r,'practice',0);
  assert.doesNotMatch(r.html,/Hear explanation/);
  await examAction(r,'explain',0);assert.equal(engine.calls.length,0);
  await examAction(r,'answer',1);assert.match(r.html,/Hear explanation/);
  await examAction(r,'explain',0);
  assert.deepEqual(engine.calls.map(v=>[v.text,v.options.lang]),[['あめ','ja-JP'],['means rain.','en-GB']]);
  await examAction(r,'go',1);await examAction(r,'explain',0);
  assert.equal(engine.calls.length,2);
  await examAction(r,'confirm');await examAction(r,'submit');
  await examAction(r,'explain',0);assert.equal(engine.calls.length,4);
  assert.equal(r.hooks.overview().today,0);
  const timed=runtime();await examAction(timed,'home');await examAction(timed,'timed',0);
  await examAction(timed,'answer',1);await examAction(timed,'explain',0);
  assert.equal(timed.engines[0].calls.length,0);assert.doesNotMatch(timed.html,/Hear explanation/);
});

test('new player models twice in bilingual Listen and gives Shadow no turn gaps',async()=>{
  const r=runtime({deferredSpeech:true}),engine=r.engines[0];
  const [a,b]=r.context.RI_BOOK.sentences;
  await act(r,'open',a.islandId);await r.action('tab',{tab:'walk'});
  const clips=()=>r.context.RIWalk.clips(r.snapshot(),a);
  assert.deepEqual(Array.from(clips(),x=>x.text),[a.english,a.ttsText,a.ttsText]);
  await r.action('walk-mode',{id:'shadow'});
  await r.action("walk-gap",{id:"0"});
  assert.deepEqual(Array.from(clips(),x=>x.gap),[0,0,0]);
  const running=r.action('walk-toggle');await flush();
  for(let i=0;i<3;i++){
    assert.equal(engine.calls.at(-1).text,a.ttsText);
    engine.finish();await flush();
  }
  assert.equal(engine.calls.at(-1).text,b.ttsText);
  await r.action('walk-toggle');await running;
  assert.equal(runtime({storage:r.storage}).snapshot().walk.mode,'shadow');
});
test('an old paused shadow session becomes Repeat, while together stays Shadow',()=>{
  for(const gap of [0,2500]){
    const initial=legacyFixture(); initial.walk={mode:'shadow'};initial.settings.shadowGap=gap;
    assert.equal(runtime({initial}).snapshot().walk.mode,gap?'repeat':'shadow');
  }
});
test('guided bilingual practice waits for the learner and bookmarks only after the answer',async()=>{
  const r=runtime({deferredSpeech:true}),engine=r.engines[0],[a,b]=r.context.RI_BOOK.sentences;
  await act(r,'open',a.islandId);await r.action('tab',{tab:'walk'});
  await r.action('walk-language',{id:'guided'});
  await r.action('walk-gap',{id:'3000'});await r.action('walk-answer',{id:'8000'});
  const run=r.action('walk-toggle');await flush();
  for(const [text,gap] of [[a.ttsText,3000],[a.english,8000],[a.ttsText,3000]]){
    assert.equal(engine.calls.at(-1).text,text);
    assert.equal(r.snapshot().walk.id,a.id);
    engine.finish();await flush();r.clock.advance(gap-1);await flush();
    assert.equal(engine.pending.length,0);
    r.clock.advance(1);await flush();
  }
  assert.equal(engine.calls.at(-1).text,b.ttsText);
  await r.action('walk-toggle');await run;
  const w=runtime({storage:r.storage}).snapshot().walk;
  assert.deepEqual([w.order,w.gap,w.answer,w.id],['guided',3000,8000,b.id]);
});
test('Japanese-first prepared tracks wait for the English translation before advancing',async()=>{
  const r=runtime(),p=r.players[0],[a,b]=r.context.RI_BOOK.sentences;
  await act(r,'open',a.islandId);await r.action('tab',{tab:'walk'});
  await r.action('walk-language',{id:'ja-en'});await r.action('walk-count',{id:'1'});
  await r.setting('provider','azure');await r.action('prepare-background',{mode:'walk'});
  const [ja,en]=p.segments;
  assert.deepEqual([ja.text,en.text,ja.gapAfterMs,en.gapAfterMs],[a.ttsText,a.english,2000,2000]);
  await r.action('background-play');p.config.onHeard(ja.cue);
  assert.equal(r.snapshot().walk.id,a.id);p.config.onHeard(en.cue);
  assert.equal(r.snapshot().walk.id,b.id);
});

const examplePack = name => readFile(new URL(`../../spec/island-pack/examples/${name}`, import.meta.url), 'utf8');
const importPackText = async (r, text) => {
  await r.action('import-pack');
  const input = r.document.created.findLast(el => el.type === 'file');
  input.files = [{ size: Buffer.byteLength(text), text: async () => text }];
  await input.onchange(); await flush();
};
const exported = async r => {
  const anchor = r.document.clicked.findLast(el => el.tagName === 'A');
  return { name: anchor.download, text: await r.urls.get(anchor.href).text() };
};

test('a KanaPanel island pack becomes personal islands that keep their origin, and re-importing adds nothing', async () => {
  const r = runtime();
  await importPackText(r, await examplePack('kanapanel.json'));
  const s = r.snapshot();
  assert.deepEqual(s.customIslands.map(i => i.id), ['kanapanel-hoshi-no-machi', 'kanapanel-kaze-to-ki']);
  assert.equal(s.customSentences.length, 3);
  assert.deepEqual(s.customSentences[0].origin, { app: 'kanapanel', id: 'sentence_1a2b3c4d5e6f7a8b' });
  assert.match(r.document.querySelector('#toast').textContent, /2 new islands, 3 sentences\. 1 skipped/);
  await importPackText(r, await examplePack('kanapanel.json'));
  assert.deepEqual(r.snapshot().customSentences, s.customSentences);
  assert.match(r.document.querySelector('#toast').textContent, /2 updated, 3 sentences/);
  const reloaded = runtime({ storage: r.storage }).snapshot();
  assert.deepEqual(reloaded.customSentences.map(x => x.context?.work), ['ほしの まち', 'ほしの まち', undefined]);
  // Exported again from here, each line names the note KanaPanel itself writes for it in Anki.
  await r.action('export-my-islands');
  const pack = await exported(r);
  assert.equal(pack.name, 'Renshuu-Islands-my-islands.island-pack.json');
  assert.ok(!pack.text.startsWith('\uFEFF'));
  const guids = text => text.split('\n').slice(7).filter(Boolean).map(line => line.split('\t')[0]);
  const ours = guids(r.context.RIPack.anki(r.context.RIPack.parse(pack.text)));
  const theirs = new Set(guids(await examplePack('kanapanel.anki.txt')));
  assert.equal(ours.length, 3);
  assert.ok(ours.every(g => theirs.has(g)), ours.join());
});

test('a personal island goes out as an island pack and comes back unchanged in another browser', async () => {
  const r = runtime(); await act(r, 'build');
  r.document.querySelector('#island-name').value = 'My commute'; r.document.querySelector('#island-level').value = 'N4';
  r.document.querySelector('#island-source').value = 'I take the train. | でんしゃ に のります。\nI get off at Ueno. | うえの で おります。 | で marks the place.';
  await r.document.emit('submit', { target: { id: 'island-form' }, preventDefault() {} });
  const before = r.snapshot();
  await r.action('export-pack');
  const file = await exported(r);
  assert.match(file.name, /^Renshuu-Islands-custom-.*\.island-pack\.json$/);
  const other = runtime();
  await importPackText(other, file.text);
  assert.deepEqual(other.snapshot().customIslands.map(i => [i.id, i.name, i.level]), before.customIslands.map(i => [i.id, i.name, i.level]));
  assert.deepEqual(other.snapshot().customSentences, before.customSentences);
});

test('the Anki export is the spec text file with one note per line of the island', async () => {
  const r = runtime();
  await r.action('export-anki');
  const file = await exported(r);
  const lines = file.text.split('\n');
  assert.equal(file.name, 'Renshuu-Islands-routine.anki.txt');
  assert.deepEqual(lines.slice(0, 7), ['#separator:tab', '#html:true', '#notetype:Basic', '#guid column:1', '#deck column:2', '#tags column:3', '#columns:GUID\tDeck\tTags\tFront\tBack']);
  const deck = r.data.sentences.filter(s => s.islandId === 'routine');
  assert.equal(lines.length, 7 + deck.length + 1);
  assert.equal(lines.at(-1), '');
  assert.ok(lines[7].startsWith(`renshuu-islands:${deck[0].id}\tRenshuu Islands::Daily routine\trenshuu-islands::routine N5\t<div lang="ja">`));
  assert.ok(lines.slice(7, -1).every(line => line.split('\t').length === 5));
});

test('a damaged or newer island pack changes nothing', async () => {
  const r = runtime();
  const before = r.snapshot();
  const ok = await examplePack('kanapanel.json');
  await importPackText(r, ok.replace('"version": 1', '"version": 2'));
  assert.match(r.document.querySelector('#toast').textContent, /newer version/);
  await importPackText(r, ok.replace('"translation": { "en": "star" }', '"translation": "star"'));
  assert.match(r.document.querySelector('#toast').textContent, /could not be read \(island 1 item 2 translation\)\. Nothing was changed/);
  await importPackText(r, '{"format":"something-else"}');
  assert.match(r.document.querySelector('#toast').textContent, /not an island pack/);
  assert.deepEqual(r.snapshot().customIslands, before.customIslands);
  assert.deepEqual(r.snapshot().customSentences, before.customSentences);
});
