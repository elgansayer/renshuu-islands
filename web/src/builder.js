/* Make a personal island without a provider, network request or storage write. */
(() => {
  'use strict';
  const LEVELS = ['N5', 'N4', 'N3', 'N2'];
  const HAN = /\p{Script=Han}/u;
  const KANA = /^[\p{Script=Hiragana}\p{Script=Katakana}ー・。、！？?!…\s]+$/u;
  const SYLLABLE = /[\p{Script=Hiragana}\p{Script=Katakana}]/u;
  const UNSAFE = /[<>\u0000-\u001f\u007f\u202a-\u202e\u2066-\u2069]/u;
  const DEFAULT_NOTE = 'Say this in your own words, then change one detail and try it again.';
  const EXAMPLE = 'I take the train. | でんしゃ に のります。\nI get off at Ueno. | うえの で おります。 | で marks the place.';
  function modal({esc, icon, level, seed = ''}) {
    const current = LEVELS.includes(level) ? level : 'N5';
    const invalidSeed = typeof seed !== 'string' || HAN.test(seed);
    return `<div class="modal-overlay" data-dismiss="true">
      <section class="modal island-builder" role="dialog" aria-modal="true" aria-labelledby="modal-title" aria-describedby="builder-intro">
        <div class="section-heading">
          <h2 id="modal-title">Create a personal island</h2>
          <button type="button" class="btn icon" data-action="close-overlay" aria-label="Close island builder">${icon('close')}</button>
        </div>
        <p class="muted" id="builder-intro">Write the phrases you wish you’d had in a conversation. You can practise them straight away, with no API key.</p>
        <form id="island-form">
          <div class="builder-fields">
            <label class="form-field"><span>Island name</span>
              <input id="island-name" required maxlength="120" autocomplete="off" placeholder="My morning train">
            </label>
            <label class="form-field"><span>Level</span>
              <select id="island-level">${LEVELS.map(l => `<option value="${l}"${l === current ? ' selected' : ''}>${l}</option>`).join('')}</select>
            </label>
          </div>
          <label for="island-source">Sentences</label>
          <p class="builder-format" id="builder-format">Use one line per sentence. Separate English, kana and an optional note with a vertical bar <b>|</b> or a tab.</p>
          <div class="builder-example" id="builder-example"><span>Example</span><div>${esc(EXAMPLE)}</div></div>
          <textarea id="island-source" rows="4" required autocapitalize="off" spellcheck="false" autocomplete="off"
            aria-describedby="builder-format builder-example builder-tip modal-error"
            placeholder="I walk. | あるきます。">${invalidSeed ? '' : esc(seed)}</textarea>
          <p class="builder-format" id="builder-tip">Add spaces between Japanese words to make them separate tiles for sentence practice.</p>
          <div id="modal-error" role="alert" class="form-error" tabindex="-1">${invalidSeed ? 'Please enter the Japanese in hiragana or katakana.' : ''}</div>
          <div class="builder-actions">
            <button class="btn primary" type="submit">${icon('plus', 18)}Create island</button>
            <button class="btn secondary" type="button" data-action="open-modal" data-modal="generate">${icon('sparkles', 17)}Use AI instead</button>
          </div>
        </form>
      </section>
    </div>`;
  }

  const cleanName = name => name.normalize('NFKC').trim().replace(/\s+/gu, ' ').toLowerCase();
  const sentenceKey = kana => kana.normalize('NFKC').replace(/[\s。、・！？!?…]/gu, '');
  // Kana as typed becomes word tiles plus the sentence ending. Shared with island pack import.
  function splitKana(reading) {
    const kana = reading.normalize('NFKC').replace(/\.\.\./gu, '…').replace(/\.$/u, '。');
    if (!KANA.test(kana) || !SYLLABLE.test(kana)) throw new Error('The second column needs Japanese in hiragana or katakana.');
    if (kana.length > 1999) throw new Error('Shorten the Japanese to fewer than 2,000 characters.');
    const parts = kana.replace(/[。！？!?]+$/u, '').trim().replace(/\s+([。、!?…・])/gu, '$1').split(/\s+/u);
    if (parts.length > 50 || parts.some(part => part.length > 250)) throw new Error('Use up to 50 words per row, each no longer than 250 characters.');
    if (parts.some(part => !SYLLABLE.test(part))) throw new Error('Join punctuation to the word it belongs to.');
    const end = kana.endsWith('?') ? '？' : kana.endsWith('!') ? '！' : '。';
    return {parts, end, key:sentenceKey(kana)};
  }
  function parseLine(raw, line) {
    const fail = message => { throw new Error(`Line ${line}. ${message}`); };
    const cols = raw.split(/[|｜\t]/u).map(s => s.trim().normalize('NFC'));
    const [english, reading, note = ''] = cols;
    if (cols.length < 2 || cols.length > 3 || !english || !reading) {
      fail('Use English | kana, followed by an optional third column for a note.');
    }
    if (HAN.test(raw)) fail('Use hiragana or katakana for all Japanese text, including the note.');
    if (cols.some(s => UNSAFE.test(s))) fail('Use plain text without angle brackets or control characters.');
    if (!/[\p{Script=Latin}\p{Number}]/u.test(english)) fail('Put the English meaning first.');
    if (english.length > 500 || note.length > 1000) fail('Keep the English within 500 characters and the note within 1,000.');
    let split;
    try { split = splitKana(reading); } catch (error) { fail(error.message); }
    return {english, note, line, ...split};
  }

  // The last word is the gap. Wrong answers come from the other lines' last words, then common replies.
  function practice(rows) {
    const endings = [...new Set(rows.map(r => r.parts.at(-1)))].slice(0, 4);
    return rows.map(row => {
      const blankIndex = row.parts.length - 1;
      const right = row.parts[blankIndex];
      const distractors = endings.filter(k => k !== right).slice(0, 3);
      for (const extra of ['わかります', 'ちがいます', 'おねがいします', 'すみません']) {
        if (distractors.length < 3 && right !== extra && !distractors.includes(extra)) distractors.push(extra);
      }
      return {blankIndex, distractors};
    });
  }

  // A pasted pair provides a sentence translation, not a word-by-word gloss.
  // Supply an honest gap cue when a word has no personal translation.
  function makeTokens(row, romanise) {
    const particles = ['は','を','に','で','が','と','へ','も','の','から','まで'];
    return row.parts.map((kana,i) => {
      const particle = i > 0 && particles.includes(kana);
      const tts = particle ? ({'は':'わ','を':'お','へ':'え'}[kana] || kana) : kana;
      const cue = row.parts.map((part,j) => j === i ? '＿' : part).join(' ');
      const meaning = row.parts.length === 1 ? row.english : cue.length <= 500 ? cue : 'Part of your sentence';
      const roman = romanise(tts);
      return {kana, romaji: typeof roman === 'string' && roman.length <= 300 ? roman : '',
        pos: particle ? 'particle' : row.parts.length === 1 ? 'phrase' : 'word', meaning, tts};
    });
  }

  function create({name, level, source, customSentences = [], customIslands = [], validateSentence, romanise = () => ''}) {
    if (typeof name !== 'string' || !name.trim()) throw new Error('Give your island a name.');
    name = name.trim().normalize('NFC');
    if (name.length > 120 || HAN.test(name) || UNSAFE.test(name)) throw new Error('Use up to 120 characters of plain English or kana for the name.');
    if (!LEVELS.includes(level)) throw new Error('Choose a level from N5 to N2.');
    if (customIslands.length >= 300) throw new Error('You have reached the limit of 300 personal islands.');
    if (customIslands.some(i => cleanName(i.name) === cleanName(name))) throw new Error('You already have an island with this name. Choose a different name.');
    if (typeof source !== 'string' || !source.trim()) throw new Error('Enter at least one English and kana pair.');
    const seen = new Map();
    const rows = [];
    const remaining = 5000 - customSentences.length;
    for (const [index, raw] of source.split(/\r\n?|\n/u).entries()) {
      if (!raw.trim()) continue;
      if (rows.length >= remaining) throw new Error(`You have room for ${Math.max(0,remaining)} more personal sentences in this browser.`);
      const row = parseLine(raw, index + 1);
      if (seen.has(row.key)) throw new Error(`Line ${row.line} repeats the Japanese on line ${seen.get(row.key)}. Keep one copy.`);
      seen.set(row.key, row.line);
      rows.push(row);
    }
    const used = new Set([...customIslands, ...customSentences].map(item => item.id));
    const base = 'custom-' + Date.now().toString(36) + '-' + Math.random().toString(36).slice(2, 10);
    let id = base, n = 0;
    while (used.has(id) || rows.some((_, i) => used.has(id + '-' + i))) id = base + '-' + (++n);
    const island = {id, name, level, kana:'わたしの しま', description: rows[0].english.slice(0, 150),
      icon:'leaf', color:'#9dbb8d', track:'personal'};
    const ids = new Set([id]);
    const gaps = practice(rows);
    const sentences = rows.map((row, i) => {
      const tokens = makeTokens(row, romanise);
      const {blankIndex, distractors} = gaps[i];
      const sentence = {id:id + '-' + i, islandId:id, level, english:row.english,
        ttsText:row.parts.join('') + row.end, tokens, blankIndex, distractors,
        patternNote: row.note || DEFAULT_NOTE};
      try {
        return {...validateSentence(sentence, ids), level};
      } catch (error) {
        throw new Error(`Line ${row.line}. ${error.message || 'Check the sentence and try again.'}`);
      }
    });
    return {island, sentences};
  }

  window.RIBuilder = Object.freeze({modal, create, splitKana, makeTokens, practice, NOTE:DEFAULT_NOTE});
})();
