/* Island packs (spec/island-pack): share islands with other apps and write Anki import files. */
(() => {
  'use strict';
  const APP = Object.freeze({id:'renshuu-islands', name:'Renshuu Islands'});
  const LEVELS = ['N5', 'N4', 'N3', 'N2'];
  const HAN = /\p{Script=Han}/u;
  const KANA = /^[\p{Script=Hiragana}\p{Script=Katakana}ー・。、！？?!…\s]+$/u;
  const UNSAFE = /[<>\u0000-\u001f\u007f\u202a-\u202e\u2066-\u2069]/u;
  // Unicode White_Space, spelled out so JavaScript, the JVM and Android's ICU agree.
  const SPACE = /[\t\n\u000B\f\r \u0085\u00A0\u1680\u2000-\u200A\u2028\u2029\u202F\u205F\u3000]+/gu;
  const trimSpaces = v => v.replace(/^ +| +$/g, '');
  const APP_ID = /^[a-z0-9][a-z0-9-]{0,39}$/;
  const ID = /^[A-Za-z0-9_-]{1,128}$/;
  const ISLAND_ID = /^[-a-zA-Z0-9_]{1,90}$/;
  const SENTENCE_ID = /^[-a-zA-Z0-9_]{1,100}$/;
  const LANGUAGE = /^[a-z]{2,3}(-[A-Za-z0-9]{1,8})*$/;
  const PLACEHOLDER_GLOSS = ['Your phrase', 'Part of your sentence'];
  const NOT_PACK = 'This file is not an island pack.';
  const NEWER = 'This island pack needs a newer version of Renshuu Islands.';
  const NOT_JAPANESE = 'This island pack is not for learning Japanese.';
  const broken = where => new Error(`This island pack could not be read (${where}). Nothing was changed.`);

  const isObject = v => !!v && typeof v === 'object' && !Array.isArray(v);
  const str = (v, max = 2000) => typeof v === 'string' && v.length <= max;
  const optionalStr = (v, max = 2000) => v === undefined || str(v, max);
  const nonEmpty = v => typeof v === 'string' && v.trim() !== '';

  /** Structural checks from the spec. Throws on anything that is not a usable version 1 pack. */
  function check(raw) {
    if (!isObject(raw) || raw.format !== 'island-pack') throw new Error(NOT_PACK);
    if (!Number.isInteger(raw.version) || raw.version < 1) throw broken('version');
    if (raw.version > 1) throw new Error(NEWER);
    if (typeof raw.language !== 'string' || !LANGUAGE.test(raw.language)) throw broken('language');
    if (raw.language.split('-')[0] !== 'ja') throw new Error(NOT_JAPANESE);
    if (!isObject(raw.app) || !APP_ID.test(raw.app.id) || !nonEmpty(raw.app.name) || !str(raw.app.name, 80)) throw broken('app');
    if (!Array.isArray(raw.islands) || !raw.islands.length || raw.islands.length > 300) throw broken('islands');
    const islandIds = new Set();
    raw.islands.forEach((island, i) => {
      const where = `island ${i + 1}`;
      if (!isObject(island) || !ID.test(island.id) || islandIds.has(island.id)) throw broken(`${where} id`);
      islandIds.add(island.id);
      if (!nonEmpty(island.name) || !str(island.name, 200)) throw broken(`${where} name`);
      for (const key of ['kana', 'description', 'level']) if (!optionalStr(island[key])) throw broken(`${where} ${key}`);
      if (!Array.isArray(island.items) || !island.items.length || island.items.length > 5000) throw broken(`${where} items`);
      const itemIds = new Set();
      island.items.forEach((item, j) => checkItem(item, itemIds, `${where} item ${j + 1}`));
    });
    return raw;
  }

  function checkItem(item, itemIds, where) {
    if (!isObject(item) || !ID.test(item.id) || itemIds.has(item.id)) throw broken(`${where} id`);
    itemIds.add(item.id);
    if (item.kind !== 'sentence' && item.kind !== 'word') throw broken(`${where} kind`);
    if (!nonEmpty(item.kana) || !str(item.kana)) throw broken(`${where} kana`);
    const t = item.translation;
    if (!isObject(t) || !Object.keys(t).length || Object.entries(t).some(([k, v]) => !LANGUAGE.test(k) || !str(v))) throw broken(`${where} translation`);
    for (const key of ['text', 'romaji', 'note', 'level', 'addedAt']) if (!optionalStr(item[key])) throw broken(`${where} ${key}`);
    if (item.tokens !== undefined && (!Array.isArray(item.tokens) || item.tokens.length > 200 || item.tokens.some(k => !isObject(k) || !nonEmpty(k.kana)
      || !str(k.kana, 250) || ['surface', 'romaji', 'gloss', 'pos'].some(f => !optionalStr(k[f], 500))))) throw broken(`${where} tokens`);
    if (item.tags !== undefined && (!Array.isArray(item.tags) || item.tags.length > 20 || item.tags.some(x => !str(x, 60)))) throw broken(`${where} tags`);
    if (item.context !== undefined && (!isObject(item.context) || ['work', 'section', 'location', 'url'].some(f => !optionalStr(item.context[f], 500)))) throw broken(`${where} context`);
    if (item.origin !== undefined && (!isObject(item.origin) || !APP_ID.test(item.origin.app) || !ID.test(item.origin.id))) throw broken(`${where} origin`);
    if (item.extra !== undefined && !isObject(item.extra)) throw broken(`${where} extra`);
  }

  function parse(text) {
    let raw;
    try { raw = JSON.parse(String(text).replace(/^\uFEFF/u, '')); } catch { throw new Error(NOT_PACK); }
    return check(raw);
  }

  /** The origin and context kept on a personal sentence, or undefined. Used by backup validation too. */
  function cleanOrigin(o) {
    return isObject(o) && APP_ID.test(o.app) && ID.test(o.id) ? {app:o.app, id:o.id} : undefined;
  }
  function cleanContext(c) {
    if (!isObject(c)) return undefined;
    const out = {};
    for (const key of ['work', 'section', 'location']) if (nonEmpty(c[key]) && str(c[key], 200) && !UNSAFE.test(c[key])) out[key] = c[key];
    if (typeof c.url === 'string' && c.url.length <= 500 && /^https?:\/\/[^\s<>"]+$/u.test(c.url)) out.url = c.url;
    return Object.keys(out).length ? out : undefined;
  }

  const ending = s => s.end || s.ttsText?.match(/[？！!?]$/u)?.[0] || '。';
  const clip = v => typeof v === 'string' ? trimSpaces(v.replace(SPACE, ' ')) : '';

  /** One pack from islands and their Renshuu Islands sentences, in order. */
  function fromIslands(list, exportedAt) {
    const islands = list.filter(({sentences}) => sentences.length).map(({island, sentences}) => {
      const out = {id:island.id, name:island.name};
      if (island.kana) out.kana = island.kana;
      if (island.description) out.description = island.description;
      if (island.level) out.level = island.level;
      out.items = sentences.map(item);
      return out;
    });
    const pack = {format:'island-pack', version:1, language:'ja', app:{...APP}};
    if (exportedAt) pack.exportedAt = exportedAt;
    pack.islands = islands;
    return pack;
  }

  function item(s) {
    const tokens = Array.isArray(s.tokens) ? s.tokens : [];
    const out = {id:s.id, kind:'sentence', kana:tokens.length ? tokens.map(t => t.kana).join(' ') + ending(s) : String(s.kana || '')};
    if (s.ttsText) out.text = s.ttsText;
    const romaji = clip(tokens.map(t => t.romaji || '').join(' '));
    if (romaji) out.romaji = romaji;
    out.translation = {en:s.english};
    if (tokens.length) out.tokens = tokens.map(t => {
      const token = {kana:t.kana};
      if (HAN.test(t.tts || '')) token.surface = t.tts;
      if (t.romaji) token.romaji = t.romaji;
      if (t.meaning && !t.meaning.includes('＿') && !PLACEHOLDER_GLOSS.includes(t.meaning)) token.gloss = t.meaning;
      if (t.pos) token.pos = t.pos;
      return token;
    });
    if (s.patternNote) out.note = s.patternNote;
    if (s.level) out.level = s.level;
    const context = cleanContext(s.context), origin = cleanOrigin(s.origin);
    if (context) out.context = context;
    if (origin) out.origin = origin;
    if (tokens.length && Number.isInteger(s.blankIndex)) {
      out.extra = {[APP.id]:{blankIndex:s.blankIndex, distractors:[...(s.distractors || [])], tts:tokens.map(t => t.tts || t.kana)}};
    }
    return out;
  }

  const stringify = pack => JSON.stringify(pack, null, 2) + '\n';

  // Anki text import (spec "Anki export"). The output depends on the pack alone.
  const esc = v => String(v).replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/"/g, '&quot;')
    .replace(/\r\n|\r|\n/g, '<br>').replace(/\t/g, ' ');
  const clean = v => trimSpaces(String(v).replace(/"/g, "'").replace(SPACE, ' ').replace(/:{2,}/g, ':'));
  const tag = v => String(v).replace(SPACE, '_').replace(/"/g, '');
  const bare = v => String(v).replace(SPACE, '');

  function anki(pack) {
    const lang = pack.language;
    const lines = ['#separator:tab', '#html:true', '#notetype:Basic', '#guid column:1', '#deck column:2', '#tags column:3',
      '#columns:GUID\tDeck\tTags\tFront\tBack'];
    const seen = new Set();
    for (const island of pack.islands) for (const it of island.items) {
      const origin = it.origin || {app:pack.app.id, id:it.id};
      const guid = origin.app + ':' + origin.id;
      if (seen.has(guid)) continue;
      seen.add(guid);
      const tags = [...new Set([pack.app.id + '::' + island.id, it.level || island.level || '', ...(it.tags || [])].map(tag))].filter(Boolean);
      const t = it.translation;
      const back = [];
      const meaning = t.en ?? Object.values(t)[0] ?? '';
      if (meaning) back.push(`<b>${esc(meaning)}</b>`);
      if (it.text && bare(it.text) !== bare(it.kana)) back.push(`<span lang="${lang}">${esc(it.text)}</span>`);
      if (it.romaji) back.push(`<i>${esc(it.romaji)}</i>`);
      if (it.note) back.push(`<small>${esc(it.note)}</small>`);
      const where = [it.context?.work, it.context?.section].filter(Boolean).join(' · ');
      if (where) back.push(`<small>${esc(where)}</small>`);
      lines.push([guid, clean(pack.app.name) + '::' + clean(island.name), tags.join(' '),
        `<div lang="${lang}">${esc(it.kana)}</div>`, back.join('<br>')].join('\t'));
    }
    return lines.join('\n') + '\n';
  }

  // Import: islands become personal islands. Matching islands and lines are updated, never removed.
  function islandIdFor(packAppId, id, builtinIslandIds) {
    let out = (packAppId === APP.id ? id : packAppId + '-' + id).slice(0, 90);
    if (builtinIslandIds.has(out) || out === 'saved') out = ('my-' + out).slice(0, 90);
    return out;
  }
  function sentenceIdFor(itemId, islandId, keep, taken) {
    const free = id => SENTENCE_ID.test(id) && !taken.has(id);
    if (keep && free(itemId)) return itemId;
    const base = (islandId + '-' + itemId).slice(0, 100);
    if (free(base)) return base;
    for (let n = 2; ; n++) {
      const candidate = base.slice(0, 100 - String(n).length - 1) + '-' + n;
      if (free(candidate)) return candidate;
    }
  }
  const visible = (v, max) => {
    const text = typeof v === 'string' ? trimSpaces(v.replace(SPACE, ' ')).normalize('NFC') : '';
    return text && text.length <= max && !HAN.test(text) && !UNSAFE.test(text) ? text : '';
  };
  const englishOf = t => t.en ?? Object.entries(t).find(([k]) => k.startsWith('en-'))?.[1];

  function merge(pack, {customIslands, customSentences, builtinIslandIds, builtinSentenceIds, validateSentence, romanise = () => ''}) {
    const islands = [...customIslands];
    let sentences = [...customSentences];
    const skipped = [];
    let added = 0, updated = 0, lines = 0;
    const own = pack.app.id === APP.id;
    for (const src of pack.islands) {
      const islandId = islandIdFor(pack.app.id, src.id, builtinIslandIds);
      const name = [src.name, src.kana, pack.app.name + ' island'].map(v => visible(v, 120)).find(Boolean) || 'Imported island';
      const rows = [];
      for (const it of src.items) {
        const english = visible(englishOf(it.translation), 1000);
        const label = `${name}: “${visible(it.kana, 80) || it.id}”`;
        if (!english) { skipped.push(`${label} has no English translation this app can show.`); continue; }
        try { rows.push({it, english, ...RIBuilder.splitKana(it.kana)}); } catch { skipped.push(`${label} is not written in plain kana.`); }
      }
      const taken = new Set(builtinSentenceIds);
      for (const s of sentences) if (s.islandId !== islandId) taken.add(s.id);
      const gaps = RIBuilder.practice(rows);
      const made = [];
      rows.forEach((row, i) => {
        const {it} = row;
        const id = sentenceIdFor(it.id, islandId, own && islandId === src.id, taken);
        const tokens = RIBuilder.makeTokens(row, romanise);
        const given = Array.isArray(it.tokens) && it.tokens.length === tokens.length && it.tokens.every((t, j) => t.kana === tokens[j].kana) ? it.tokens : null;
        const ours = isObject(it.extra?.[APP.id]) ? it.extra[APP.id] : {};
        const tts = Array.isArray(ours.tts) && ours.tts.length === tokens.length && ours.tts.every(x => str(x, 500)) ? ours.tts : null;
        tokens.forEach((token, j) => {
          const t = given?.[j];
          if (t) {
            if (visible(t.romaji, 300)) token.romaji = visible(t.romaji, 300);
            if (visible(t.gloss, 500)) token.meaning = visible(t.gloss, 500);
            if (visible(t.pos, 80)) token.pos = visible(t.pos, 80);
            if (HAN.test(t.surface || '') && str(t.surface, 500)) token.tts = t.surface;
          }
          if (tts) token.tts = tts[j];
        });
        const ownGap = Number.isInteger(ours.blankIndex) && ours.blankIndex >= 0 && ours.blankIndex < tokens.length
          && Array.isArray(ours.distractors) && ours.distractors.length && ours.distractors.every(x => str(x, 250) && KANA.test(x));
        const text = str(it.text) && nonEmpty(it.text) && !UNSAFE.test(it.text) ? it.text : row.parts.join('') + row.end;
        const level = LEVELS.includes(it.level) ? it.level : LEVELS.includes(src.level) ? src.level : 'N5';
        const origin = it.origin || {app:pack.app.id, id:it.id};
        const sentence = {id, islandId, level, english:row.english, ttsText:text, tokens,
          blankIndex:ownGap ? ours.blankIndex : gaps[i].blankIndex, distractors:ownGap ? ours.distractors : gaps[i].distractors,
          patternNote:visible(it.note, 1000) || RIBuilder.NOTE};
        if (!(origin.app === APP.id && origin.id === id)) sentence.origin = origin;
        if (it.context) sentence.context = it.context;
        try {
          made.push(validateSentence(sentence, new Set([islandId])));
          taken.add(id);
        } catch (error) {
          skipped.push(`${name}: “${row.english}” did not pass this app’s checks. ${error.message || ''}`.trim());
        }
      });
      if (!made.length) continue;
      const existing = islands.findIndex(x => x.id === islandId);
      const island = {...(existing >= 0 ? islands[existing] : {icon:'leaf', color:'#9dbb8d'}), id:islandId, name,
        kana:typeof src.kana === 'string' && KANA.test(src.kana) ? src.kana : 'わたしの しま',
        description:visible(src.description, 300) || made[0].english.slice(0, 150), track:'personal',
        level:LEVELS.includes(src.level) ? src.level : 'Mixed'};
      if (existing >= 0) { islands[existing] = island; updated++; } else { islands.push(island); added++; }
      const fresh = new Map(made.map(s => [s.id, s]));
      sentences = sentences.map(s => {
        if (s.islandId !== islandId || !fresh.has(s.id)) return s;
        const next = fresh.get(s.id);
        fresh.delete(s.id);
        return next;
      }).concat([...fresh.values()]);
      lines += made.length;
    }
    if (islands.length > 300) throw new Error('This pack would take you past 300 personal islands. Nothing was changed.');
    if (sentences.length > 5000) throw new Error('This pack would take you past 5,000 personal sentences. Nothing was changed.');
    if (!added && !updated) throw new Error(('Nothing in this pack could be added. ' + (skipped[0] || '')).trim());
    return {customIslands:islands, customSentences:sentences, added, updated, lines, skipped};
  }

  /** A file name part from an island id or name. */
  const fileName = v => String(v).normalize('NFKC').replace(/[^\p{L}\p{N}_-]+/gu, '-').replace(/^-+|-+$/g, '').slice(0, 60) || 'island';

  window.RIPack = Object.freeze({APP, parse, check, fromIslands, stringify, anki, merge, cleanOrigin, cleanContext, fileName});
})();
