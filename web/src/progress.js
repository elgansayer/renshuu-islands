/* Evidence-based progress records. Scheduling is a product heuristic, not a test of fluency. */
(() => {
  'use strict';
  const BAD_KEYS = new Set(['__proto__', 'prototype', 'constructor']);
  const ID_LISTS = new Set(['ids', 'completedIds', 'sentenceIds', 'queue', 'recallQueue', 'missed']);
  const own = (object, key) => !!object && Object.prototype.hasOwnProperty.call(object, key);
  const isObject = value => !!value && typeof value === 'object' && !Array.isArray(value);
  const count = value => typeof value === 'number' && Number.isFinite(value) ? Math.min(1000000000, Math.max(0, Math.floor(value))) : 0;
  const validId = value => typeof value === 'string' && /^[-a-zA-Z0-9_]{1,160}$/.test(value) && !BAD_KEYS.has(value);
  function idList(values) {
    if (!values || typeof values[Symbol.iterator] !== 'function') return [];
    return [...new Set(Array.from(values).filter(validId))].slice(0, 20000);
  }
  function date(value) {
    if (typeof value !== 'string' || !/^\d{4}-\d\d-\d\d$/.test(value)) return null;
    const stamp = new Date(value + 'T00:00:00.000Z');
    return Number.isFinite(stamp.getTime()) && stamp.toISOString().slice(0, 10) === value ? value : null;
  }
  function stamp(value) {
    if (date(value)) return value;
    if (typeof value !== 'string' || !/^\d{4}-\d\d-\d\dT\d\d:\d\d:\d\d(?:\.\d{1,3})?Z$/.test(value) || !date(value.slice(0, 10))) return null;
    const parsed = new Date(value);
    return Number.isFinite(parsed.getTime()) ? parsed.toISOString() : null;
  }
  function after(day, days) {
    if (!date(day)) return null;
    const result = new Date(day + 'T00:00:00.000Z');
    result.setUTCDate(result.getUTCDate() + days);
    const output = result.toISOString().slice(0, 10);
    return date(output);
  }
  function days(values) {
    return Array.isArray(values) ? [...new Set(values.filter(date))].sort().slice(-3660) : [];
  }
  function record(raw) {
    raw = isObject(raw) ? raw : {};
    const read = key => own(raw, key) ? raw[key] : undefined;
    const attempts = count(read('attempts'));
    return {
      manualKnown: read('manualKnown') === true,
      legacyKnown: read('legacyKnown') === true,
      listenDays: days(read('listenDays')),
      difficulty: ['easy', 'hard', 'just-right'].includes(read('difficulty')) ? read('difficulty') : 'just-right',
      parked: read('parked') === true,
      attempts,
      correct: Math.min(attempts, count(read('correct'))),
      listens: count(read('listens')),
      lastSeen: date(read('lastSeen')),
      nextReview: date(read('nextReview')),
      speakingDays: days(read('speakingDays'))
    };
  }
  // Resume/session data belongs to the UI. Keep bounded JSON only; the UI validates its own schema.
  function safeJSON(value, ids, key = '', depth = 0) {
    if (depth > 8 || value === undefined) return undefined;
    if (value === null || typeof value === 'boolean') return value;
    if (typeof value === 'number') return Number.isFinite(value) && Math.abs(value) <= Number.MAX_SAFE_INTEGER ? value : undefined;
    if (typeof value === 'string') {
      if (key === 'day' || key === 'date') return date(value) || undefined;
      return value.slice(0, 20000);
    }
    if (Array.isArray(value)) {
      if (ID_LISTS.has(key)) return value.slice(0, 20000).filter(id => validId(id) && ids.has(id));
      return value.slice(0, 2000).map(item => safeJSON(item, ids, '', depth + 1)).filter(item => item !== undefined);
    }
    if (!isObject(value)) return undefined;
    const out = {};
    for (const name of Object.keys(value).slice(0, 100)) {
      if (BAD_KEYS.has(name) || name.length > 120) continue;
      const result = safeJSON(value[name], ids, name, depth + 1);
      if (result !== undefined) out[name] = result;
    }
    return out;
  }
  const recordsReady=new WeakSet();
  function normalise(raw, validIds, legacyComprehension = {}) {
    raw = isObject(raw) ? raw : {};
    const ids = new Set(idList(validIds));
    const source = own(raw, 'records') && isObject(raw.records) ? raw.records : {};
    const records = {};
    for (const id of ids) {
      const exists = own(source, id);
      const entry = record(exists ? source[id] : null);
      if (!exists && own(legacyComprehension, id) && typeof legacyComprehension[id] === 'number' && Number.isFinite(legacyComprehension[id]) && legacyComprehension[id] >= 2) entry.legacyKnown = true;
      records[id] = entry;
    }
    const sessions = own(raw, 'sessions') && Array.isArray(raw.sessions) ? raw.sessions.slice(-1000).filter(isObject).map(item => safeJSON(item, ids)).filter(Boolean) : [];
    const resume = own(raw, 'resume') && isObject(raw.resume) ? safeJSON(raw.resume, ids) : null;
    recordsReady.add(records);
    return {records, sessions, lastBackupAt: own(raw, 'lastBackupAt') ? stamp(raw.lastBackupAt) : null, resume};
  }
  function prepare(progress, id) {
    if(recordsReady.has(progress?.records)&&validId(id)){
      const records={...progress.records,[id]:record(progress.records[id])};
      recordsReady.add(records);return {...progress,records};
    }
    const keys = isObject(progress?.records) ? Object.keys(progress.records) : [];
    if (validId(id)) keys.push(id);
    return normalise(progress, keys);
  }
  function getRecord(progress, id) {
    return record(validId(id) && own(progress?.records, id) ? progress.records[id] : null);
  }
  function status(progress, id) {
    const r = getRecord(progress, id);
    if (r.listenDays.length >= 2) return {known: true, label: 'Known · checked', reason: 'Understood in listening checks without a kana hint on at least two separate days. This checks comprehension, not speaking or pronunciation.'};
    if (r.manualKnown) return {known: true, label: 'Known · you marked', reason: r.parked ? 'You marked this as easy and parked it. It stays available for listening, but is not independently checked.' : 'You marked this as understood. This is your own assessment, not an independently checked result.'};
    if (r.legacyKnown) return {known: true, label: 'Known · previous progress', reason: 'Kept from your previous comprehension score. It has not yet met the new listening-check rule.'};
    if (r.attempts || r.listens || r.lastSeen || r.listenDays.length || r.speakingDays.length || r.difficulty === 'hard') return {known: false, label: 'Learning', reason: r.listenDays.length === 1 ? 'One day of listening success without a kana hint. Check again on another day, or mark it known yourself.' : 'Practice is recorded. Listening, reading, sentence building, and speaking are different kinds of evidence.'};
    return {known: false, label: 'New', reason: 'No practice is recorded for this sentence yet.'};
  }
  function recordCheck(progress, id, options = {}) {
    const next = prepare(progress, id);
    const day = date(options.day);
    if (!validId(id) || !day || typeof options.correct !== 'boolean') return next;
    const r = next.records[id];
    r.attempts = Math.min(1000000000, r.attempts + 1);
    if (options.correct) r.correct = Math.min(r.attempts, r.correct + 1);
    r.lastSeen = !r.lastSeen || day > r.lastSeen ? day : r.lastSeen;
    // Missing hint information is not sufficient evidence of an unaided answer.
    const unaided = options.hinted === false;
    if (options.mode === 'listening' && unaided) {
      if (options.correct) r.listenDays = days([...r.listenDays, day]);
      else {
        r.listenDays = [];
        r.legacyKnown = false;
      }
    }
    // Speaking days record self-rated recall; they never establish listening knowledge.
    if (options.mode === 'recall' && unaided) r.speakingDays = options.correct ? days([...r.speakingDays, day]) : [];
    r.nextReview = options.correct ? after(day, status(next, id).known ? 7 : 1) : day;
    return next;
  }
  function recordListen(progress, id, day) {
    const next = prepare(progress, id);
    if (!validId(id) || !date(day)) return next;
    const r = next.records[id];
    r.listens = Math.min(1000000000, r.listens + 1);
    r.lastSeen = !r.lastSeen || day > r.lastSeen ? day : r.lastSeen;
    if (!r.nextReview) r.nextReview = day;
    return next;
  }
  function mark(progress, id, action, day) {
    const next = prepare(progress, id);
    if (!validId(id) || !['known', 'easy', 'hard', 'learning', 'restore'].includes(action)) return next;
    const r = next.records[id];
    if (action === 'restore') { r.parked = false; return next; }
    if (!date(day)) return next;
    r.lastSeen = !r.lastSeen || day > r.lastSeen ? day : r.lastSeen;
    if (action === 'known' || action === 'easy') {
      r.manualKnown = true;
      r.legacyKnown = false;
      r.nextReview = after(day, 7);
      if (action === 'easy') { r.difficulty = 'easy'; r.parked = true; }
    } else {
      r.manualKnown = false;
      r.legacyKnown = false;
      r.listenDays = [];
      r.difficulty = action === 'hard' ? 'hard' : 'just-right';
      r.parked = false;
      r.nextReview = day;
    }
    return next;
  }
  function due(progress, id, day) {
    if (!validId(id) || !date(day)) return false;
    const r = getRecord(progress, id);
    if (r.parked) return false;
    return r.nextReview ? r.nextReview <= day : !status(progress, id).known;
  }
  function overview(progress, activity, validIds, day, goal) {
    const ids = idList(validIds), allowed = new Set(ids);
    const next=recordsReady.has(progress?.records)&&ids.every(id=>progress.records[id])?progress:normalise(progress,ids);
    const dailyCount = d => {
      const row = own(activity, d) && isObject(activity[d]) ? activity[d] : {};
      return Array.isArray(row.ids) ? new Set(row.ids.filter(id => allowed.has(id))).size : 0;
    };
    const last7 = date(day) ? Array.from({length: 7}, (_, index) => {const d = after(day, index - 6); return {day: d, count: dailyCount(d)};}) : [];
    const records = ids.map(id => next.records[id]);
    return {
      today: date(day) ? dailyCount(day) : 0,
      goal: Math.max(1, Math.min(100, count(goal) || 2)),
      known: records.filter(r=>r.manualKnown||r.legacyKnown||r.listenDays.length>=2).length,
      checkedKnown: records.filter(r => r.listenDays.length >= 2).length,
      parked: records.filter(r => r.parked).length,
      total: ids.length,
      activeDays: date(day) ? Object.keys(isObject(activity) ? activity : {}).filter(d => date(d) && d <= day && dailyCount(d) > 0).length : 0,
      last7,
      attempts: records.reduce((n, r) => n + r.attempts, 0),
      correct: records.reduce((n, r) => n + r.correct, 0),
      listens: records.reduce((n, r) => n + r.listens, 0)
    };
  }
  function rank(progress, ids, day) {
    return idList(ids).map((id, index) => ({id, index, r: getRecord(progress, id)})).sort((a, b) =>
      Number(a.r.parked) - Number(b.r.parked) ||
      Number(due(progress, b.id, day)) - Number(due(progress, a.id, day)) ||
      Number(b.r.difficulty === 'hard') - Number(a.r.difficulty === 'hard') ||
      Number(status(progress, a.id).known) - Number(status(progress, b.id).known) ||
      (a.r.lastSeen || '').localeCompare(b.r.lastSeen || '') || a.index - b.index
    ).map(item => item.id);
  }
  function compact(progress,comprehension){
    const records={};
    for(const id in progress.records){
      const r=progress.records[id];
      if(!r.lastSeen&&!r.attempts&&!r.listens&&!r.manualKnown&&!r.legacyKnown&&!r.parked&&!r.nextReview&&
        !r.listenDays.length&&!r.speakingDays.length&&!comprehension[id]&&r.difficulty==='just-right')continue;
      const entry={};
      for(const k in r){
        const v=r[k];
        if(v&&v!=='just-right'&&(!Array.isArray(v)||v.length))entry[k]=v;
      }
      records[id]=entry;
    }
    return {...progress,records};
  }
  window.RIProgress = Object.freeze({compact,normalise, status, recordCheck, recordListen, mark, due, overview, rank});
})();
