/* Prepared lessons use one continuous WAV and one persistent native media element.
 * Playback never depends on JavaScript timers or a visible tab. Native media
 * support and the phone's own power controls still determine background access.
 * Times in state, cues, seek(), and MediaSession use the native media timeline;
 * playbackDuration accounts for the current playback rate.
 */
(function (g) {
  'use strict';
  const RATE = 24000;
  const LIMIT = Object.freeze({ segments: 256, unique: 96, text: 2000, totalText: 40000,
    gapMs: 30000, clipSeconds: 90, playbackSeconds: 900,
    encodedBytes: 12 * 1024 * 1024, decodedBytes: 40 * 1024 * 1024,
    uniquePcmBytes: 40 * 1024 * 1024, wavBytes: 64 * 1024 * 1024 });
  const ACTIONS = ['play', 'pause', 'stop', 'seekbackward', 'seekforward', 'seekto', 'previoustrack', 'nexttrack'];
  const HAN = /\p{Script=Han}/u;

  function abortError() { return new DOMException('Audio preparation canceled.', 'AbortError'); }
  function check(signal) { if (signal && signal.aborted) throw abortError(); }
  function attempt(callback) { try { const result = callback(); if (result && result.catch) result.catch(function () {}); } catch (_) {} }
  function abortable(promise, signal) {
    if (!signal) return Promise.resolve(promise);
    return new Promise(function (resolve, reject) {
      let done = false;
      function finish(error, value) {
        if (done) return;
        done = true; signal.removeEventListener('abort', cancel);
        error ? reject(error) : resolve(value);
      }
      function cancel() { finish(abortError()); }
      signal.addEventListener('abort', cancel, { once: true });
      Promise.resolve(promise).then(function (value) { finish(null, value); }, function (error) { finish(error); });
      if (signal.aborted) cancel();
    });
  }
  function safeTitle(value) {
    const title = String(value || 'Renshuu Islands').replace(/\p{Script=Han}/gu, '')
      .replace(/[\u0000-\u001f\u007f]/g, ' ').replace(/\s+/g, ' ').trim().slice(0, 120);
    return title || 'Renshuu Islands';
  }
  function message(error) {
    const text = error && typeof error.message === 'string' ? error.message : '';
    return text && text.length <= 280 && !HAN.test(text) && !/https?:\/\/|[\u0000-\u0008]/i.test(text)
      ? text : 'Could not prepare the audio. Check your voice settings and try again.';
  }
  function timeLabel(seconds) {
    const n = Math.max(0, Math.round(Number(seconds) || 0));
    return Math.floor(n / 60) + ':' + String(n % 60).padStart(2, '0');
  }
  function cueData(value) {
    const source = value && typeof value === 'object' ? value : {}, result = {};
    ['sentenceId', 'index', 'kind', 'phase', 'rep'].forEach(function (key) {
      const item = source[key];
      if (typeof item === 'string') result[key] = item.slice(0, 150);
      else if (typeof item === 'number' && Number.isFinite(item)) result[key] = item;
    });
    return result;
  }
  function normalizeSegments(segments, speed) {
    if (!Array.isArray(segments) || !segments.length) throw new Error('Choose some sentences before preparing audio.');
    if (segments.length > LIMIT.segments) throw new Error('This lesson has too many repeats. Prepare up to 256 spoken segments at a time.');
    let totalText = 0;
    return segments.map(function (segment) {
      if (!segment || typeof segment.text !== 'string' || !segment.text.trim()) throw new Error('A lesson segment has no speech text.');
      const text = segment.text.trim(), lang = segment.lang || 'ja-JP';
      if (text.length > LIMIT.text) throw new Error('A sentence is too long for a prepared lesson. Shorten it and try again.');
      totalText += text.length;
      if (totalText > LIMIT.totalText) throw new Error('This lesson contains too much text. Prepare a smaller selection.');
      if (!['ja-JP', 'en-GB', 'en-US'].includes(lang)) throw new Error('Prepared lessons support Japanese and English speech.');
      const gap = segment.gapAfterMs === undefined ? 0 : Number(segment.gapAfterMs);
      if (!Number.isFinite(gap) || gap < 0 || gap > LIMIT.gapMs) throw new Error('Speaking pauses must be between 0 and 30 seconds.');
      return { text: text, lang: lang, gapAfterMs: gap, gapFrames: Math.round(gap * RATE * speed / 1000),
        key: JSON.stringify([lang, text]), cue: cueData(segment.cue) };
    });
  }
  function assertLessonSize(frames, speed) {
    if (frames / RATE / speed > LIMIT.playbackSeconds + 1 / RATE) throw new Error('This lesson would last more than 15 minutes. Use fewer sentences or repeats.');
    if (44 + frames * 2 > LIMIT.wavBytes) throw new Error('This audio file would be too large. Prepare a smaller lesson.');
  }
  function decoder() {
    const Offline = g.OfflineAudioContext || g.webkitOfflineAudioContext;
    if (Offline) {
      try { return new Offline(1, 1, RATE); } catch (_) {}
    }
    const Audio = g.AudioContext || g.webkitAudioContext;
    if (Audio) {
      try { return new Audio({ sampleRate: RATE }); } catch (_) {}
    }
    throw new Error('This browser cannot prepare audio files. Try a current browser with Web Audio support.');
  }
  function decode(context, bytes) {
    // Both callback and Promise forms are supported without decoding twice.
    return new Promise(function (resolve, reject) {
      let settled = false;
      function yes(buffer) { if (!settled) { settled = true; resolve(buffer); } }
      function no() { if (!settled) { settled = true; reject(new Error('A generated clip could not be decoded. Try another listening voice.')); } }
      try { const result = context.decodeAudioData(bytes, yes, no); if (result && result.then) result.then(yes, no); }
      catch (_) { no(); }
    });
  }
  function inspectBuffer(buffer) {
    const channels = Number(buffer && buffer.numberOfChannels), rate = Number(buffer && buffer.sampleRate), length = Number(buffer && buffer.length);
    if (!Number.isInteger(channels) || channels < 1 || channels > 8 || !Number.isFinite(rate) || rate < 8000 || rate > 192000 || !Number.isInteger(length) || length < 1)
      throw new Error('A generated clip has an unsupported audio format. Try another voice.');
    if (length / rate > LIMIT.clipSeconds) throw new Error('A generated clip is longer than 90 seconds. Shorten the sentence and try again.');
    if (length * channels * 4 > LIMIT.decodedBytes) throw new Error('A generated clip needs too much memory. Try a shorter sentence or another voice.');
    return { channels: channels, rate: rate, length: length, frames: Math.max(1, Math.round(length * RATE / rate)) };
  }
  async function pcmMono(buffer, info, signal) {
    // decodeAudioData resamples to the decoder's 24 kHz rate. The interpolation
    // path accommodates implementations that ignore the requested context rate.
    const channels = [];
    for (let c = 0; c < info.channels; c++) channels.push(buffer.getChannelData(c));
    const bytes = new Uint8Array(info.frames * 2), view = new DataView(bytes.buffer), ratio = info.rate / RATE;
    for (let offset = 0; offset < info.frames; offset += 131072) {
      check(signal);
      const end = Math.min(info.frames, offset + 131072);
      for (let i = offset; i < end; i++) {
        const source = i * ratio, left = Math.min(info.length - 1, Math.floor(source)), right = Math.min(info.length - 1, left + 1), fraction = source - left;
        let sample = 0;
        for (let c = 0; c < channels.length; c++) sample += channels[c][left] * (1 - fraction) + channels[c][right] * fraction;
        sample = Number.isFinite(sample) ? Math.max(-1, Math.min(1, sample / info.channels)) : 0;
        view.setInt16(i * 2, Math.round(sample < 0 ? sample * 32768 : sample * 32767), true);
      }
      if (end < info.frames) await abortable(new Promise(function (resolve) { setTimeout(resolve, 0); }), signal);
    }
    return bytes;
  }
  function wavHeader(frames) {
    const bytes = new Uint8Array(44), view = new DataView(bytes.buffer);
    function text(offset, value) { for (let i = 0; i < value.length; i++) bytes[offset + i] = value.charCodeAt(i); }
    text(0, 'RIFF'); view.setUint32(4, 36 + frames * 2, true); text(8, 'WAVE'); text(12, 'fmt ');
    view.setUint32(16, 16, true); view.setUint16(20, 1, true); view.setUint16(22, 1, true);
    view.setUint32(24, RATE, true); view.setUint32(28, RATE * 2, true); view.setUint16(32, 2, true);
    view.setUint16(34, 16, true); text(36, 'data'); view.setUint32(40, frames * 2, true);
    return bytes;
  }
  function rangeCovers(ranges, start, end) {
    let until = start;
    const epsilon = 1 / RATE; // At most one PCM sample for boundary rounding.
    for (let i = 0; i < ranges.length; i++) {
      const a = ranges[i][0], b = ranges[i][1];
      if (b <= until) continue;
      if (a > until + epsilon) return false;
      until = Math.max(until, b);
      if (until >= end - epsilon) return true;
    }
    return false;
  }

  class RIBackgroundPlayer {
    constructor(options) {
      options = options || {};
      if (!options.engine || typeof options.engine.audioBlob !== 'function') throw new Error('The background player needs an audio engine.');
      this.engine = options.engine;
      this.getSettings = options.getSettings || function () { return {}; };
      this.onState = options.onState || function () {};
      this.onCue = options.onCue || function () {};
      this.onHeard = options.onHeard || function () {};
      this._state = { status: 'idle', progress: 0, total: 0, title: 'Renshuu Islands', error: '' };
      this._generation = 0; this._preparation = null; this._blob = null; this._url = '';
      this._duration = 0; this._speed = 1; this._cues = []; this._speechCues = []; this._heard = new Set();
      this._lastCue = -1; this._pendingSeek = null; this._metadata = null; this._ownsSession = false;
      this._makeDock(); this._bindMedia();
    }
    get state() {
      const rate = Number(this.audio.playbackRate) || this._speed || 1;
      const current = this._blob ? Math.max(0, Math.min(this._duration, Number(this.audio.currentTime) || 0)) : 0;
      return Object.assign({}, this._state, { ready: !!this._blob, duration: this._duration,
        currentTime: current, speed: rate, playbackDuration: this._duration / rate, playbackTime: current / rate });
    }
    get cues() { return this._cues.map(function (cue) { return Object.assign({}, cue); }); }
    _makeDock() {
      const d = g.document;
      this.dock = d.createElement('section'); this.dock.id = 'background-dock'; this.dock.hidden = true;
      this.dock.className = 'background-dock'; this.dock.setAttribute('aria-labelledby', 'background-title');
      const heading = d.createElement('div'); heading.className = 'background-heading';
      const headingText = d.createElement('div');
      this.titleElement = d.createElement('h2'); this.titleElement.id = 'background-title'; this.titleElement.textContent = 'Renshuu Islands';
      this.statusElement = d.createElement('p'); this.statusElement.className = 'background-status';
      this.statusElement.setAttribute('role', 'status'); this.statusElement.setAttribute('aria-live', 'polite');
      headingText.append(this.titleElement, this.statusElement);
      this.closeButton = d.createElement('button'); this.closeButton.type = 'button'; this.closeButton.className = 'btn background-close';
      this.closeButton.textContent = 'Close'; this.closeButton.setAttribute('aria-label', 'Close the prepared audio player');
      this.closeButton.addEventListener('click', () => this.clear()); heading.append(headingText, this.closeButton);
      this.audio = d.createElement('audio'); this.audio.id = 'background-audio'; this.audio.controls = true; this.audio.preload = 'metadata';
      this.audio.hidden = true; this.audio.setAttribute('playsinline', ''); this.audio.setAttribute('aria-label', 'Prepared Japanese lesson audio');
      const actions = d.createElement('div'); actions.className = 'background-actions';
      this.downloadButton = d.createElement('button'); this.downloadButton.type = 'button'; this.downloadButton.className = 'btn background-download';
      this.downloadButton.textContent = 'Download audio'; this.downloadButton.disabled = true;
      this.downloadButton.addEventListener('click', () => { attempt(() => this.download()); });
      this.noteElement = d.createElement('span'); this.noteElement.className = 'background-note';
      actions.append(this.downloadButton, this.noteElement); this.dock.append(heading, this.audio, actions); d.body.appendChild(this.dock);
    }
    _currentMedia() { return !!this._blob && !!this._url && this.audio.getAttribute('src') === this._url; }
    _notify(patch) {
      if (patch) Object.assign(this._state, patch);
      const state = this.state;
      this.dock.hidden = state.status === 'idle'; this.audio.hidden = !state.ready; this.downloadButton.hidden = !state.ready;
      this.downloadButton.disabled = !state.ready; this.titleElement.textContent = state.title;
      this.closeButton.textContent = state.status === 'preparing' ? 'Cancel' : 'Close';
      this.closeButton.setAttribute('aria-label', state.status === 'preparing' ? 'Cancel audio preparation' : 'Close the prepared audio player');
      let label = '';
      if (state.status === 'preparing') label = 'Preparing audio ' + state.progress + ' of ' + state.total + '. Keep this tab open until ready.';
      else if (state.status === 'error') label = state.error;
      else if (state.status === 'ready') label = 'Ready · ' + timeLabel(state.playbackDuration) + ' at ' + state.speed + '×. Press Play to start.';
      else if (state.status === 'ended') label = 'Lesson complete. Play it again whenever you like.';
      else if (state.ready) label = (state.status === 'playing' ? 'Playing' : 'Paused') + ' · ' + timeLabel(state.playbackTime) + ' / ' + timeLabel(state.playbackDuration);
      // Avoid announcing a timer every timeupdate while preserving visible time.
      this.statusElement.setAttribute('aria-live', state.status === 'playing' ? 'off' : 'polite');
      this.statusElement.textContent = label;
      this.noteElement.textContent = state.ready ? 'One continuous lesson. For the same pace after downloading, use ' + this._speed + '× speed.' : '';
      attempt(() => this.onState(state));
    }
    _bindMedia() {
      const on = (name, callback) => this.audio.addEventListener(name, () => { if (this._currentMedia()) callback(); });
      on('playing', () => { this._notify({ status: 'playing', error: '' }); this._updateSession(); this._cue(); });
      on('pause', () => {
        this._markHeard();
        if (this.audio.ended) this._notify({ status: 'ended' });
        else if (!(this._state.status === 'ready' && this.audio.currentTime === 0)) this._notify({ status: 'paused' });
        this._updateSession();
      });
      on('ended', () => { this._markHeard(); this._cue(); this._notify({ status: 'ended' }); this._updateSession(); });
      on('timeupdate', () => { this._markHeard(); this._cue(); this._notify(); this._updateSession(); });
      on('seeked', () => { this._markHeard(); this._cue(); this._notify(); this._updateSession(); });
      on('loadedmetadata', () => {
        if (this._pendingSeek !== null) { const target = this._pendingSeek; this._pendingSeek = null; this.seek(target); }
        this._cue(); this._notify(); this._updateSession();
      });
      on('ratechange', () => { this._notify(); this._updateSession(); });
      on('error', () => { this._notify({ status: 'error', error: 'This browser could not play the prepared audio. Try downloading it.' }); this._updateSession(); });
      g.document.addEventListener('visibilitychange', () => {
        if (!g.document.hidden && this._currentMedia()) { this._markHeard(); this._cue(); this._notify(); this._updateSession(); }
      });
    }
    _assert(generation, signal) { check(signal); if (generation !== this._generation) throw abortError(); }
    _cancelPreparation() {
      this._generation++;
      if (this._preparation) { this._preparation.abort(); this._preparation = null; }
    }
    _releaseMedia() {
      const url = this._url;
      this._url = ''; this._blob = null; this._duration = 0; this._cues = []; this._speechCues = []; this._heard.clear();
      this._lastCue = -1; this._pendingSeek = null;
      attempt(() => this.audio.pause()); this.audio.removeAttribute('src'); attempt(() => this.audio.load());
      if (url) attempt(() => g.URL.revokeObjectURL(url));
      this._clearSession();
    }
    async prepare(segments, options) {
      options = options || {};
      this._cancelPreparation(); this._releaseMedia();
      const generation = this._generation, controller = new AbortController(), signal = controller.signal;
      this._preparation = controller;
      const cancel = function () { controller.abort(); };
      if (options.signal) { options.signal.addEventListener('abort', cancel, { once: true }); if (options.signal.aborted) cancel(); }
      let context = null;
      this._notify({ status: 'preparing', progress: 0, total: 0, title: safeTitle(options.title), error: '' });
      try {
        this._assert(generation, signal);
        const speed = options.speed === undefined ? 1 : Number(options.speed);
        if (!Number.isFinite(speed) || speed < 0.5 || speed > 2) throw new Error('Choose a preparation speed between 0.5× and 2×.');
        const settings = Object.freeze(Object.assign({}, this.getSettings()));
        if (!settings.provider || settings.provider === 'browser') throw new Error('Choose a neural or local voice in Settings. Device speech cannot make a continuous audio file.');
        const list = normalizeSegments(segments, speed), unique = new Map();
        if (['aivis', 'voicevox'].includes(settings.provider) && list.some(function (item) { return item.lang !== 'ja-JP'; }))
          throw new Error('Walk and chores lessons need a voice that supports English too. Choose Gemini, OpenAI, Azure, or ElevenLabs.');
        let frames = list.reduce(function (sum, item) { return sum + item.gapFrames; }, 0), uniqueBytes = 0;
        list.forEach(function (item) {
          if (!unique.has(item.key)) unique.set(item.key, { segment: item, count: 0, pcm: null, frames: 0 });
          unique.get(item.key).count++;
        });
        if (unique.size > LIMIT.unique) throw new Error('Prepare up to 96 different speech clips at a time. Choose a smaller lesson.');
        assertLessonSize(frames, speed); this._notify({ total: unique.size });
        context = decoder();
        for (const item of unique.values()) {
          this._assert(generation, signal);
          const result = await abortable(this.engine.audioBlob(item.segment.text, settings, signal, { lang: item.segment.lang }), signal);
          this._assert(generation, signal);
          const blob = result && result.blob;
          if (!blob || typeof blob.arrayBuffer !== 'function' || !blob.size) throw new Error('The voice provider returned no audio file. Try another voice.');
          if (blob.size > LIMIT.encodedBytes) throw new Error('A voice clip is too large to prepare safely. Shorten the sentence and try again.');
          const bytes = await abortable(blob.arrayBuffer(), signal);
          this._assert(generation, signal);
          const buffer = await abortable(decode(context, bytes), signal);
          this._assert(generation, signal);
          const info = inspectBuffer(buffer);
          assertLessonSize(frames + info.frames * item.count, speed);
          if (uniqueBytes + info.frames * 2 > LIMIT.uniquePcmBytes) throw new Error('This lesson needs too much audio memory. Prepare fewer sentences at a time.');
          item.pcm = await pcmMono(buffer, info, signal); item.frames = info.frames;
          this._assert(generation, signal);
          frames += item.frames * item.count; uniqueBytes += item.pcm.byteLength;
          this._notify({ progress: this._state.progress + 1 });
        }
        this._assert(generation, signal); assertLessonSize(frames, speed);
        const maxGap = list.reduce(function (max, item) { return Math.max(max, item.gapFrames); }, 0);
        const silence = new Uint8Array(maxGap * 2), parts = [wavHeader(frames)], cues = [], speechCues = [];
        let position = 0;
        list.forEach(function (segment, segmentIndex) {
          const item = unique.get(segment.key);
          const speech = Object.assign({}, segment.cue, { type: 'speech', phase: segment.cue.phase || 'speech',
            lang: segment.lang, segmentIndex: segmentIndex, time: position / RATE, duration: item.frames / RATE });
          cues.push(speech); speechCues.push(speech); parts.push(item.pcm); position += item.frames;
          if (segment.gapFrames) {
            cues.push(Object.assign({}, segment.cue, { type: 'gap', phase: 'gap', sourcePhase: speech.phase,
              lang: segment.lang, segmentIndex: segmentIndex, time: position / RATE,
              duration: segment.gapFrames / RATE, gapAfterMs: segment.gapAfterMs }));
            parts.push(silence.subarray(0, segment.gapFrames * 2)); position += segment.gapFrames;
          }
        });
        const wav = new Blob(parts, { type: 'audio/wav' });
        this._assert(generation, signal);
        if (wav.size !== 44 + frames * 2) throw new Error('The prepared audio could not be assembled. Please try again.');
        const url = g.URL.createObjectURL(wav);
        this._blob = wav; this._url = url; this._duration = frames / RATE; this._speed = speed;
        this._cues = cues; this._speechCues = speechCues; this._heard.clear(); this._lastCue = -1;
        this.audio.loop = !!options.loop;
        ['preservesPitch', 'webkitPreservesPitch', 'mozPreservesPitch'].forEach((key) => { attempt(() => { if (key in this.audio) this.audio[key] = true; }); });
        this.audio.defaultPlaybackRate = speed; this.audio.src = url; this.audio.load(); this.audio.playbackRate = speed;
        this._notify({ status: 'ready', progress: unique.size, error: '' });
        this._assert(generation, signal); this._installSession(); this._cue();
        return this.state;
      } catch (error) {
        const aborted = signal.aborted || generation !== this._generation || error && error.name === 'AbortError';
        if (generation === this._generation) {
          this._releaseMedia();
          this._notify({ status: aborted ? 'idle' : 'error', progress: 0, error: aborted ? '' : message(error) });
        }
        if (aborted) throw abortError();
        throw new Error(message(error));
      } finally {
        if (options.signal) options.signal.removeEventListener('abort', cancel);
        if (context && typeof context.close === 'function') attempt(() => context.close());
        if (this._preparation === controller) this._preparation = null;
      }
    }
    async play() {
      if (!this._currentMedia()) throw new Error('Prepare a lesson before pressing Play.');
      const url = this._url;
      if (this.audio.ended || this.audio.currentTime >= this._duration) this.seek(0);
      this._installSession();
      try {
        // Call synchronously inside the user's click; do not await a voice/API first.
        const result = this.audio.play();
        if (result && result.then) await result;
        if (url !== this._url) throw abortError();
        return this.state;
      } catch (error) {
        if (url !== this._url || error && error.name === 'AbortError') throw abortError();
        const text = error && error.name === 'NotAllowedError'
          ? 'Tap Play in the audio controls to start the lesson.'
          : 'The prepared lesson could not play. Try the audio controls or download the file.';
        this._notify({ status: 'error', error: text }); this._updateSession(); throw new Error(text);
      }
    }
    pause() { if (this._currentMedia()) this.audio.pause(); return this.state; }
    stop() {
      this._cancelPreparation();
      if (this._currentMedia()) {
        this._markHeard(); this.audio.pause(); this._lastCue = -1;
        try { this.audio.currentTime = 0; } catch (_) { this._pendingSeek = 0; }
        this._notify({ status: 'ready', error: '' }); this._cue(); this._updateSession();
      } else this._notify({ status: 'idle', progress: 0, total: 0, error: '' });
      return this.state;
    }
    clear() {
      this._markHeard(); this._cancelPreparation(); this._releaseMedia();
      this._notify({ status: 'idle', progress: 0, total: 0, title: 'Renshuu Islands', error: '' });
      return this.state;
    }
    seek(seconds) {
      if (!this._currentMedia()) return this.state;
      const value = Number(seconds);
      if (!Number.isFinite(value)) throw new Error('Choose a valid audio position.');
      this._markHeard();
      const target = Math.max(0, Math.min(this._duration, value));
      try { this.audio.currentTime = target; } catch (_) { this._pendingSeek = target; }
      if (this._state.status === 'ended' && target < this._duration) this._state.status = 'paused';
      this._cue(); this._notify(); this._updateSession(); return this.state;
    }
    download() {
      if (!this._blob || !this._url) throw new Error('Prepare a lesson before downloading its audio.');
      const name = this._state.title.normalize('NFKD').replace(/[\u0300-\u036f]/g, '').replace(/[^a-z0-9]+/gi, '-').replace(/^-|-$/g, '').toLowerCase().slice(0, 80) || 'renshuu-islands';
      const filename = name + '-' + String(this._speed).replace('.', 'p') + 'x.wav';
      const anchor = g.document.createElement('a'); anchor.href = this._url; anchor.download = filename;
      anchor.hidden = true; g.document.body.appendChild(anchor); anchor.click(); anchor.remove();
      return filename;
    }
    _cue() {
      if (!this._currentMedia() || !this._cues.length) return;
      const time = Number(this.audio.currentTime) || 0;
      let low = 0, high = this._cues.length - 1;
      while (low < high) { const middle = Math.ceil((low + high) / 2); if (this._cues[middle].time <= time) low = middle; else high = middle - 1; }
      if (low !== this._lastCue) { this._lastCue = low; attempt(() => this.onCue(Object.assign({}, this._cues[low]))); }
    }
    _markHeard() {
      if (!this._currentMedia() || !this._speechCues.length) return;
      let ranges;
      try {
        const played = this.audio.played; ranges = [];
        for (let i = 0; i < played.length; i++) ranges.push([played.start(i), played.end(i)]);
      } catch (_) { return; }
      if (!ranges.length) return;
      const generation = this._generation;
      for (const cue of this._speechCues) {
        if (generation !== this._generation) return;
        if (!this._heard.has(cue.segmentIndex) && rangeCovers(ranges, cue.time, cue.time + cue.duration)) {
          this._heard.add(cue.segmentIndex);
          attempt(() => this.onHeard(Object.assign({}, cue)));
        }
      }
    }
    _jumpCue(direction) {
      const time = Number(this.audio.currentTime) || 0;
      if (direction > 0) {
        const cue = this._speechCues.find(function (item) { return item.time > time + 0.05; });
        this.seek(cue ? cue.time : this._duration);
      } else {
        let index = 0;
        for (let i = 0; i < this._speechCues.length; i++) { if (this._speechCues[i].time <= time + 0.01) index = i; else break; }
        const current = this._speechCues[index];
        this.seek(current && time - current.time > 2 ? current.time : this._speechCues[Math.max(0, index - 1)].time);
      }
    }
    _session() { try { return g.navigator && g.navigator.mediaSession; } catch (_) { return null; } }
    _installSession() {
      const session = this._session(); if (!session || !this._blob) return;
      this._ownsSession = true;
      if (typeof g.MediaMetadata === 'function') attempt(() => {
        if (!this._metadata) this._metadata = new g.MediaMetadata({ title: this._state.title, artist: 'Renshuu Islands', album: 'Japanese practice' });
        session.metadata = this._metadata;
      });
      const handlers = {
        play: () => { attempt(() => this.play()); }, pause: () => this.pause(), stop: () => this.stop(),
        seekbackward: (event) => this.seek(this.audio.currentTime - (Number(event && event.seekOffset) || 10)),
        seekforward: (event) => this.seek(this.audio.currentTime + (Number(event && event.seekOffset) || 10)),
        seekto: (event) => { if (event && Number.isFinite(event.seekTime)) this.seek(event.seekTime); },
        previoustrack: () => this._jumpCue(-1), nexttrack: () => this._jumpCue(1)
      };
      if (typeof session.setActionHandler === 'function') ACTIONS.forEach((action) => { attempt(() => session.setActionHandler(action, handlers[action])); });
      this._updateSession();
    }
    _updateSession() {
      const session = this._session(); if (!session || !this._ownsSession || !this._blob) return;
      const state = this.state;
      attempt(() => { session.playbackState = state.status === 'playing' ? 'playing' : 'paused'; });
      if (typeof session.setPositionState === 'function' && state.duration > 0) attempt(() => session.setPositionState({
        duration: state.duration, playbackRate: state.speed, position: Math.min(state.duration, Math.max(0, state.currentTime))
      }));
    }
    _clearSession() {
      const session = this._session();
      if (session && this._ownsSession && (!this._metadata || session.metadata === this._metadata)) {
        attempt(() => { session.playbackState = 'none'; session.metadata = null; });
        if (typeof session.setPositionState === 'function') attempt(() => session.setPositionState());
        if (typeof session.setActionHandler === 'function') ACTIONS.forEach(function (action) { attempt(function () { session.setActionHandler(action, null); }); });
      }
      this._ownsSession = false; this._metadata = null;
    }
  }
  RIBackgroundPlayer.limits = LIMIT;
  g.RIBackgroundPlayer = RIBackgroundPlayer;
})(window);
