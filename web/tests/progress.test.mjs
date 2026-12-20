import test from 'node:test';
import assert from 'node:assert/strict';
import {readFileSync} from 'node:fs';
import vm from 'node:vm';

const context = vm.createContext({window: {}});
vm.runInContext(readFileSync(new URL('../src/progress.js', import.meta.url), 'utf8'), context);
const P = context.window.RIProgress;
const json = value => JSON.parse(JSON.stringify(value));
const initial = () => P.normalise(null, ['a', 'b', 'c']);
const check = (p, id, day, extra = {}) => P.recordCheck(p, id, {mode: 'listening', correct: true, hinted: false, day, ...extra});

test('legacy progress is honestly labelled and clearing it does not remigrate it', () => {
  let p = P.normalise(null, ['a', 'b'], {a: 2, b: 1});
  assert.equal(P.status(p, 'a').label, 'Known · previous progress');
  assert.equal(P.status(p, 'b').known, false);
  p = P.mark(p, 'a', 'learning', '2026-12-08');
  p = P.normalise(p, ['a', 'b'], {a: 3});
  assert.equal(P.status(p, 'a').known, false);
});

test('only unaided listening success on two different days establishes checked knowledge', () => {
  let p = initial();
  for (let i = 0; i < 4; i++) p = check(p, 'a', '2026-12-08');
  assert.equal(P.status(p, 'a').known, false);
  assert.equal(p.records.a.listenDays.length, 1);
  p = check(p, 'a', '2026-12-09', {hinted: true});
  p = check(p, 'a', '2026-12-09', {mode: 'builder'});
  p = check(p, 'a', '2026-12-09', {mode: 'meaning'});
  p = check(p, 'a', '2026-12-09', {mode: 'blank'});
  assert.equal(P.status(p, 'a').known, false);
  p = check(p, 'a', '2026-12-09');
  assert.equal(P.status(p, 'a').label, 'Known · checked');
  assert.equal(p.records.a.attempts, 9);
  assert.equal(p.records.a.correct, 9);
  assert.equal(p.records.a.nextReview, '2026-12-16');
});

test('replay and recall do not impersonate listening-check evidence', () => {
  let p = P.recordListen(initial(), 'a', '2026-12-08');
  p = P.recordListen(p, 'a', '2026-12-09');
  p = check(p, 'a', '2026-12-08', {mode: 'recall'});
  p = check(p, 'a', '2026-12-09', {mode: 'recall'});
  assert.equal(P.status(p, 'a').known, false);
  assert.equal(p.records.a.listens, 2);
  assert.equal(p.records.a.listenDays.length, 0);
  assert.equal(p.records.a.speakingDays.length, 2);
});

test('missing hint information cannot establish unaided evidence', () => {
  let p = P.recordCheck(initial(), 'a', {correct: true, mode: 'listening', day: '2026-12-08'});
  p = P.recordCheck(p, 'a', {correct: true, mode: 'listening', day: '2026-12-09'});
  assert.equal(P.status(p, 'a').known, false);
  assert.equal(p.records.a.attempts, 2);
});

test('a missed unaided listening check resets checked evidence, not an explicit self-mark', () => {
  let p = check(check(initial(), 'a', '2026-12-08'), 'a', '2026-12-09');
  p = check(p, 'a', '2026-12-10', {correct: false, hinted: true});
  assert.equal(P.status(p, 'a').label, 'Known · checked');
  p = P.mark(p, 'a', 'known', '2026-12-10');
  p = check(p, 'a', '2026-12-10', {correct: false});
  assert.equal(p.records.a.listenDays.length, 0);
  assert.equal(P.status(p, 'a').label, 'Known · you marked');
  assert.equal(p.records.a.nextReview, '2026-12-10');
  p = P.mark(p, 'a', 'hard', '2026-12-10');
  assert.equal(P.status(p, 'a').known, false);
  assert.equal(p.records.a.difficulty, 'hard');
});

test('a failed new listening check retires old inferred knowledge', () => {
  const p = check(P.normalise(null, ['a'], {a: 3}), 'a', '2026-12-08', {correct: false});
  assert.equal(p.records.a.legacyKnown, false);
  assert.equal(P.status(p, 'a').known, false);
});

test('easy parks a self-known sentence and restore only unparks it', () => {
  const p = P.mark(initial(), 'a', 'easy', '2026-12-08');
  assert.equal(P.status(p, 'a').label, 'Known · you marked');
  assert.equal(P.due(p, 'a', '2026-12-20'), false);
  const restored = P.mark(p, 'a', 'restore', '2026-12-20');
  assert.deepEqual(json(restored.records.a), {...json(p.records.a), parked: false});
  assert.equal(P.due(restored, 'a', '2026-12-20'), true);
});

test('review dates are real calendar dates and honour scheduled learning reviews', () => {
  const first = check(initial(), 'a', '2028-02-28');
  assert.equal(first.records.a.nextReview, '2028-02-29');
  assert.equal(P.due(first, 'a', '2028-02-28'), false);
  assert.equal(P.due(first, 'a', '2028-02-29'), true);
  const known = P.mark(first, 'b', 'known', '2026-12-28');
  assert.equal(known.records.b.nextReview, '2027-01-04');
  assert.equal(P.due(known, 'b', '2027-01-03'), false);
  assert.equal(P.due(known, 'b', '2027-01-04'), true);
  assert.equal(P.due(initial(), 'a', '2026-12-08'), true);
  assert.equal(P.due(initial(), 'a', 'not-a-date'), false);
});

test('overview counts distinct sentences, separates evidence, and shows calendar days', () => {
  let p = check(check(initial(), 'a', '2026-12-07'), 'a', '2026-12-08');
  p = P.mark(p, 'b', 'easy', '2026-12-08');
  p = P.recordListen(p, 'a', '2026-12-08');
  const activity = {'2026-12-08': {ids: ['a', 'a', 'b', 'removed']}, '2026-12-07': {ids: ['c']}, '2026-12-06': {ids: []}, '2026-12-12': {ids: ['a']}, invalid: {ids: ['a']}};
  const result = P.overview(p, activity, ['a', 'b', 'c', 'a'], '2026-12-08', 2);
  assert.equal(result.today, 2);
  assert.equal(result.goal, 2);
  assert.equal(result.known, 2);
  assert.equal(result.checkedKnown, 1);
  assert.equal(result.parked, 1);
  assert.equal(result.total, 3);
  assert.equal(result.activeDays, 2);
  assert.equal(result.attempts, 2);
  assert.equal(result.correct, 2);
  assert.equal(result.listens, 1);
  assert.deepEqual(json(result.last7), [{day: '2026-12-02', count: 0}, {day: '2026-12-03', count: 0}, {day: '2026-12-04', count: 0}, {day: '2026-12-05', count: 0}, {day: '2026-12-06', count: 0}, {day: '2026-12-07', count: 1}, {day: '2026-12-08', count: 2}]);
});

test('normalisation drops invalid dates, counters, identifiers, and unsafe keys', () => {
  const raw = JSON.parse('{"records":{"a":{"manualKnown":"yes","listenDays":["2026-02-29","2026-12-08","2026-12-08","bad"],"attempts":2.8,"correct":99,"listens":-2,"lastSeen":"2026-13-01","difficulty":"impossible","__proto__":{"polluted":true}},"__proto__":{"manualKnown":true},"removed":{"manualKnown":true}},"resume":{"__proto__":{"polluted":true},"constructor":"bad","recallQueue":["a","removed"],"stage":2},"sessions":[{"day":"2026-12-08","ids":["a","removed"],"__proto__":{"polluted":true}}],"lastBackupAt":"2026-12-08T12:34:56Z"}');
  const p = P.normalise(raw, ['a', '__proto__', 'constructor']);
  assert.deepEqual(Object.keys(p.records), ['a']);
  assert.equal(p.records.a.manualKnown, false);
  assert.equal(p.records.a.attempts, 2);
  assert.equal(p.records.a.correct, 2);
  assert.equal(p.records.a.listens, 0);
  assert.equal(p.records.a.lastSeen, null);
  assert.equal(p.records.a.difficulty, 'just-right');
  assert.deepEqual(json(p.records.a.listenDays), ['2026-12-08']);
  assert.deepEqual(json(p.resume), {recallQueue: ['a'], stage: 2});
  assert.deepEqual(json(p.sessions), [{day: '2026-12-08', ids: ['a']}]);
  assert.equal(p.lastBackupAt, '2026-12-08T12:34:56.000Z');
  assert.equal({}.polluted, undefined);
});

test('invalid activity and corrupt resume values do not break progress', () => {
  const p = P.normalise({records: {a: {attempts: Infinity, correct: NaN}}, resume: {value: Infinity, fn() {}, nested: {safe: true}}, lastBackupAt: '2026-02-30T00:00:00Z'}, ['a']);
  assert.equal(p.records.a.attempts, 0);
  assert.equal(p.lastBackupAt, null);
  assert.deepEqual(json(p.resume), {nested: {safe: true}});
  const overview = P.overview(p, null, ['a'], 'invalid', Infinity);
  assert.equal(overview.today, 0);
  assert.equal(overview.goal, 2);
  assert.deepEqual(json(overview.last7), []);
});

test('every update is immutable and invalid events do not grant progress', () => {
  const p = initial();
  const before = JSON.stringify(p);
  const q = check(p, 'a', '2026-12-08');
  const r = P.recordListen(q, 'b', '2026-12-08');
  assert.equal(JSON.stringify(p), before);
  assert.notEqual(q, p);
  assert.notEqual(q.records.a, p.records.a);
  assert.equal(q.records.b.listens, 0);
  assert.equal(r.records.b.listens, 1);
  const invalid = check(p, 'a', '2026-02-30');
  assert.equal(invalid.records.a.attempts, 0);
});

test('ranking prioritises due hard items while keeping parked items out of the way', () => {
  let p = P.mark(initial(), 'b', 'hard', '2026-12-08');
  p = P.mark(p, 'c', 'easy', '2026-12-08');
  assert.deepEqual(json(P.rank(p, ['a', 'c', 'b'], '2026-12-08')), ['b', 'a', 'c']);
});
