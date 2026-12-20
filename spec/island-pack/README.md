# Island Pack, version 1

An island pack is a JSON file that moves study material between language apps. One pack holds
one or more *islands* (a named set of lines, like a lesson, a deck or a manga series), and each
island holds *items* (sentences or words) with their reading, translation and optional
word-by-word breakdown.

Shima Sanpo (the Android app, formerly Renshuu Islands), the Renshuu Islands website and
KanaPanel read and write it, and all of them turn it into the same Anki import file (see
[Anki export](#anki-export)), so a line exported from any of them lands on the same Anki note.
Shima Sanpo and the website share the app id `renshuu-islands`, so their packs are the same
app's packs and differ only in `app.name`.

- Schema: [`island-pack.schema.json`](island-pack.schema.json) (JSON Schema 2020-12).
- Examples and conformance files: [`examples/`](examples/).
- The words MUST, SHOULD and MAY are used as in RFC 2119.

## File

- UTF-8 JSON, one object. Writers MUST NOT add a byte order mark; readers SHOULD ignore one.
- Suggested file name: `<name>.island-pack.json`. Media type: `application/json`.
- Readers MAY refuse files over 24 MiB.

## Top level

| Field | Required | Meaning |
|---|---|---|
| `format` | yes | Always `"island-pack"`. |
| `version` | yes | `1`. A reader MUST refuse a version higher than the one it knows. Fields added later without breaking readers do not change the version. |
| `language` | yes | BCP 47 tag of the language being learned, for example `"ja"`. |
| `app` | yes | The app that wrote the file: `{ "id": "kanapanel", "name": "KanaPanel" }`. `id` is lower-case letters, digits and hyphens, at most 40 characters, and never changes. `name` is for people. |
| `exportedAt` | no | When the file was written, RFC 3339 date-time. |
| `islands` | yes | 1 to 300 islands. |

## Island

| Field | Required | Meaning |
|---|---|---|
| `id` | yes | Stable identifier within the writing app: letters, digits, `_` and `-`, at most 128 characters. Unique in the pack. Writing the same island again MUST reuse the id. |
| `name` | yes | Display name, 1 to 200 characters. |
| `kana` | no | Reading of the name. |
| `description` | no | One or two sentences. |
| `level` | no | Difficulty label such as `"N5"`. |
| `items` | yes | 1 to 5,000 items. |
| `extra` | no | App-specific data, see [Extensions](#extensions). |

## Item

| Field | Required | Meaning |
|---|---|---|
| `id` | yes | Stable identifier, same characters as an island id. Unique in its island. |
| `kind` | yes | `"sentence"` or `"word"`. |
| `kana` | yes | The reading in kana. Spaces separate words. |
| `text` | no | The line as written, with kanji. Defaults to `kana` without spaces. |
| `romaji` | no | Romanised reading. |
| `translation` | yes | Object keyed by BCP 47 tag, for example `{ "en": "Nice to meet you." }`. At least one entry. |
| `tokens` | no | Word-by-word breakdown, in order: `{ "kana", "surface"?, "romaji"?, "gloss"?, "pos"? }`. `kana` is required; `surface` is the written form when it differs from `kana`; `gloss` is a short meaning; `pos` a part of speech. Punctuation SHOULD be attached to the word before it, not given its own token. |
| `note` | no | A usage or grammar note. |
| `level` | no | Difficulty label, overrides the island's. |
| `tags` | no | Up to 20 tags, each without spaces. |
| `context` | no | Where the line came from: `{ "work"?, "section"?, "location"?, "url"? }`, for example a series, chapter and panel. |
| `origin` | no | `{ "app", "id" }`: the app and item id where the line was first saved. See [Identity](#identity). |
| `addedAt` | no | When the learner saved it, RFC 3339 date-time. |
| `extra` | no | App-specific data, see [Extensions](#extensions). |

## Identity

An item's identity is its `origin` when present, otherwise the pack's `app.id` with the item's
own `id`. When an app imports an item from another app it MUST store that identity, and when it
exports the item again it MUST write it as `origin`, unchanged. This is what lets the same line
travel KanaPanel → Shima Sanpo → Anki without becoming a second card.

## Reading a pack

1. Refuse the file if `format` is not `"island-pack"`, `version` is higher than supported,
   `language` is one the app does not teach, or a required field is missing or of the wrong
   type. Refuse it as a whole; never import half of a broken file.
2. Ignore fields you do not know. They are how the format grows.
3. Apply your own app's rules item by item. An item your app cannot use (no translation in a
   language it shows, text it cannot display) is skipped and reported, not fatal.
4. Importing the same pack again MUST update what the first import created, matched by island
   `id` and item identity, and MUST NOT create duplicates. An import SHOULD NOT delete anything
   the learner already has.

## Extensions

`extra` holds data only one app understands, under that app's id:
`"extra": { "renshuu-islands": { "blankIndex": 2 } }`. Apps MUST ignore other apps' entries and
SHOULD write back entries they read when they export the same island again.

Shima Sanpo and the website write `extra["renshuu-islands"]` on items with `blankIndex` (the token used for
the gap), `distractors` (wrong answers in kana) and `tts` (the spoken form of each token).

## Anki export

Each app also writes an Anki text import file built from the pack it would export, with no
add-on needed. Anki 2.1.54 or later reads the header lines. The output is fully determined by
the pack, so the two `.anki.txt` files in [`examples/`](examples/) are conformance tests: an
implementation MUST turn each example pack into exactly that file.

File: UTF-8 without a byte order mark, lines end with `\n`, the file ends with `\n`. Suggested
name `<name>.anki.txt`. The first seven lines are:

```
#separator:tab
#html:true
#notetype:Basic
#guid column:1
#deck column:2
#tags column:3
#columns:GUID	Deck	Tags	Front	Back
```

Then one line per item, islands in order and items in order, five tab-separated columns:

1. **GUID**: the item's identity, `origin.app + ":" + origin.id`, or `app.id + ":" + id` when
   there is no `origin`. If two items share a GUID, only the first is written. Importing the
   file again updates these notes instead of duplicating them.
2. **Deck**: `clean(app.name) + "::" + clean(island.name)`, so each island becomes a subdeck.
3. **Tags**: space-separated, in this order without repeats: `app.id + "::" + island.id`, then
   the item's `level` (or the island's), then the item's `tags`. Each run of whitespace inside a
   tag becomes `_` and `"` is removed.
4. **Front**: `<div lang="LANG">` + `esc(kana)` + `</div>`, where `LANG` is the pack's
   `language`.
5. **Back**: these parts joined with `<br>`, skipping any that are empty:
   - `<b>` + `esc(translation)` + `</b>`, using the `en` entry or else the first entry;
   - `<span lang="LANG">` + `esc(text)` + `</span>`, only when `text` differs from `kana` once
     all whitespace is removed from both;
   - `<i>` + `esc(romaji)` + `</i>`;
   - `<small>` + `esc(note)` + `</small>`;
   - `<small>` + `esc(work + " · " + section)` + `</small>` from `context`, with only the
     parts that are present.

Whitespace means the Unicode White_Space characters: U+0009 to U+000D, U+0020, U+0085,
U+00A0, U+1680, U+2000 to U+200A, U+2028, U+2029, U+202F, U+205F and U+3000 (the ideographic
space common in Japanese text).

- `clean(s)`: replace `"` with `'`, then each run of whitespace with one space, then each run of
  two or more `:` with one `:`, then remove leading and trailing spaces.
- `esc(s)`: replace `&`, `<`, `>` and `"` with `&amp;`, `&lt;`, `&gt;` and `&quot;`, then each
  line break (`\r\n`, `\r` or `\n`) with `<br>`, then each tab with a space.

To import: in Anki, **File → Import**, choose the file, check that the note type is Basic (or
one with at least two fields), and import. In Anki versions where the default note type has a
translated name, pick it by hand; the column mapping stays the same.
