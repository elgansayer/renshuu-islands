import test from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import vm from 'node:vm';

// The island pack spec's conformance files: every implementation must turn each example pack
// into exactly its .anki.txt file. The Android app runs the same check in IslandPackTest.
const context = vm.createContext({});
context.window = context;
for (const name of ['builder', 'pack']) vm.runInContext(readFileSync(new URL(`../src/${name}.js`, import.meta.url), 'utf8'), context);
const { RIPack } = context;
const example = name => readFileSync(new URL(`../../spec/island-pack/examples/${name}`, import.meta.url), 'utf8');

for (const name of ['kanapanel', 'renshuu-islands']) {
  test(`${name} example pack gives exactly its Anki conformance file`, () => {
    assert.equal(RIPack.anki(RIPack.parse(example(`${name}.json`))), example(`${name}.anki.txt`));
  });
}

test('files that are not usable version 1 Japanese packs are refused whole', () => {
  const ok = example('kanapanel.json');
  RIPack.parse('\uFEFF' + ok);
  const rejects = (text, message) => assert.throws(() => RIPack.parse(text), e => e.message.includes(message), text.slice(0, 60));
  rejects('{}', 'not an island pack');
  rejects('not json', 'not an island pack');
  rejects(ok.replace('"version": 1', '"version": 2'), 'newer version');
  rejects(ok.replace('"language": "ja"', '"language": "ko"'), 'not for learning Japanese');
  rejects(ok.replace('"id": "kaze-to-ki"', '"id": "hoshi-no-machi"'), 'island 2 id');
  rejects(ok.replace('"translation": { "en": "star" }', '"translation": {}'), 'island 1 item 2 translation');
  rejects(ok.replace('"kind": "word"', '"kind": "phrase"'), 'island 1 item 2 kind');
  rejects(ok.replace('"id": "kanapanel"', '"id": "Kana Panel"'), '(app)');
});

test('the same GUID is written once', () => {
  const pack = RIPack.parse(example('renshuu-islands.json'));
  const twice = { ...pack, islands: [...pack.islands, ...pack.islands.map(i => ({ ...i, id: 'copy' }))] };
  assert.equal(RIPack.anki(twice), RIPack.anki(pack));
});

test('Anki fields escape HTML and keep tabs and line breaks out of the columns', () => {
  const pack = RIPack.parse(example('kanapanel.json'));
  const item = pack.islands[1].items[0];
  item.note = 'a\tb\r\nc "d" & <e>';
  pack.islands[1].name = 'Wind\t::: "Trees"';
  const line = RIPack.anki(pack).split('\n').find(l => l.startsWith('kanapanel:' + item.id));
  const [, deck, , , back] = line.split('\t');
  assert.equal(deck, "KanaPanel::Wind : 'Trees'");
  assert.ok(back.endsWith('<small>a b<br>c &quot;d&quot; &amp; &lt;e&gt;</small>'), back);
});
