import fs from 'node:fs';
import assert from 'node:assert/strict';

const levels = ['N5','N4','N3','N2'];
const kana = /^[\p{Script=Hiragana}\p{Script=Katakana}ー・。、！？?!…〜「」\s]+$/u;
const text = x => typeof x === 'string' && x.trim() && !/[<>\p{Script=Han}]/u.test(x);
function question(q) {
  let [kind,written,reading,english,ask,answer,b,c,why] = q;
  assert(q.length===9 && ['Language','Reading','Listening'].includes(kind) && written &&
    q.slice(2).every(text) && kana.test(reading) && new Set([answer,b,c]).size===3, JSON.stringify(q));
  if(!/[。？！!?」]$/.test(reading))reading+=written.match(/[。？！!?]$/)?.[0]||'。';
  return {kind,written,reading,english,ask,options:[answer,b,c],why};
}
const syllables = new Map();
for(const row of ['ぁあぃいぅうぇえぉお a a i i u u e e o o','かきくけこ ka ki ku ke ko','がぎぐげご ga gi gu ge go','さしすせそ sa shi su se so','ざじずぜぞ za ji zu ze zo','たちつてと ta chi tsu te to','だぢづでど da ji zu de do','なにぬねの na ni nu ne no','はひふへほ ha hi fu he ho','ばびぶべぼ ba bi bu be bo','ぱぴぷぺぽ pa pi pu pe po','まみむめも ma mi mu me mo','やゆよゃゅょ ya yu yo ya yu yo','らりるれろ ra ri ru re ro','わをんゔ wa o n vu','、。！？ , . ! ?']) {
  const [letters,...sounds]=row.split(' ');
  [...letters].forEach((ch,i)=>syllables.set(ch,sounds[i]));
}
function romanise(str) {
  const hira=str.replace(/[ァ-ヶ]/g,c=>String.fromCharCode(c.charCodeAt(0)-96));
  const seq=[];
  for(const ch of hira) {
    const prev=seq.at(-1);
    let syl=syllables.get(ch) || ch;
    if(/[ゃゅょ]/.test(ch) && prev?.endsWith('i')){
      syl=seq.pop().slice(0,-1)+(/^(sh|ch|j)i$/.test(prev)?syl.slice(-1):syl);
    } else if(ch==='ー')syl=prev?.slice(-1)||'';
    else if(/[ぁぃぅぇぉ]/.test(ch) && prev && /[aiueo]$/.test(prev)){
      syl=seq.pop().slice(0,-1)+syl;
    }
    seq.push(syl);
  }
  return seq.join('').replace(/っ([a-z])/g,'$1$1').replace(/っ/g,'');
}
function token(value){
  const [k,meaning,...rest]=value.split('|');
  assert(kana.test(k) && text(meaning) && !rest.length, value);
  const clean=k.replace(/[、。！？!?]$/,'');
  const particle=/^(は|を|へ|で|に|が|の|から|まで|と|も|か)$/.test(clean);
  const tts=particle?({'は':'わ','へ':'え','を':'お'}[clean]||clean):k;
  let romaji=romanise(tts).replace(/he(?=,?$)/,'e');
  if(!particle && !/^(はは|こんにちは|こんばんは|いろは|は)$/.test(clean))romaji=romaji.replace(/ha(?=,?$)/,'wa');
  return {kana:k,meaning,tts,romaji,pos:particle?'particle':'phrase'};
}
function originalCourse() {
  const read = name => JSON.parse(fs.readFileSync(new URL('./src/lessons/'+name+'.json',import.meta.url),'utf8'));
  const exams=read('exams'),focus=read('focus'),units=[],sentences=[];
  for(const [i,level] of levels.entries()){
    const {start,final}=exams[level];
    assert(start.length===3 && final.length===6,level);
    exams[level]={start:start.map(question),final:final.map(question)};
    const input=read(level.toLowerCase());
    assert(input.length>=12);
    for (const [j,u] of input.entries()) {
      const {id,name,kana:label,goal,prompt,lines,checks}=u;
      assert(id.startsWith(level.toLowerCase()+'-') && /^[a-z0-9-]+$/.test(id) && !units.some(x=>x.id===id),id);
      assert([name,label,goal,prompt].every(text)&&kana.test(label)&&lines.length===6&&checks.length===2,id);
      assert(focus[id]?.length===4 && lines[focus[id][2]] && [0,1,3].every(k=>text(focus[id][k])),id);
      const unit={id,focus:focus[id],name,kana:label,description:goal,prompt,level,track:'course',number:j+1,
        color:['#adc788','#7fbdb6','#a0b5df','#d9ac72'][i],icon:['sun','train','mountain','book'][i],
        questions:checks.map((q,n)=>question([n?'Listening':'Reading',...q]))};
      units.push(unit);
      const items=lines.map(([ttsText,english,gloss,patternNote],n)=>{
        assert(ttsText && [english,gloss,patternNote].every(text),id+' '+n);
        const tokens=gloss.split('~').map(token);
        assert(tokens.length>=2 && tokens.length<=32,id+' '+n);
        return {id:id+'-'+(n+1),islandId:id,level,english,ttsText,patternNote,tokens,end:ttsText.match(/[。？！!?]$/)?.[0]||'。'};
      });
      for (const [n,item] of items.entries()) {
        const pool=items.flatMap(x=>x.tokens);
        const choices=item.tokens.map((t,k)=>({t,k})).filter(({t})=>t.kana.length>1);
        const {t,k}=choices[n%choices.length]||{t:item.tokens[0],k:0};
        item.blankIndex=k;
        item.distractors=[...new Set(pool.filter(x=>!item.tokens.some(y=>y.kana===x.kana))
          .sort((a,b)=>Math.abs(a.kana.length-t.kana.length)-Math.abs(b.kana.length-t.kana.length))
          .map(x=>x.kana))].slice(0,3);
        assert(item.distractors.length===3,id);
        sentences.push(item);
      }
    }
  }
  return {levels,units,sentences,exams,syllabary:read('kana')};
}

import beginner from './src/curriculum/extra5.mjs';
import elementary from './src/curriculum/extra4.mjs';
import intermediate from './src/curriculum/extra3.mjs';
import advanced from './src/curriculum/extra2.mjs';
import extensions from './src/curriculum/legacy.mjs';
import papers from './src/curriculum/papers.mjs';

const tidy = v=>v.trim().replace(/\|/g,' ').replace(/\s+([.,!?])/g,'$1').replace(/\s+/g,' ');
function studyItem(u,row,i){
  const [ja,k,en]=row;
  const reading=k.trim().replace(/[。！？?!]+$/,'');
  const parts=reading.split('|'),meanings=en.split('|');
  const chunks=parts.length===meanings.length&&parts.every(s=>s.trim())&&meanings.every(s=>s.trim())
    ?parts.map((s,n)=>[s.trim(),meanings[n].trim()]):[[tidy(reading),tidy(en)]];
  const tokens=chunks.map(([kana,meaning])=>({
    kana,meaning,romaji:romanise(kana).replace(/ha$/,'wa').replace(/^he$/,'e'),
    tts:kana,pos:'phrase'
  }));
  return {id:u.id+'-'+(i+1),islandId:u.id,level:u.level,ttsText:ja,english:tidy(en),tokens,
    patternNote:u.focus[1],end:ja.match(/[。？！!?]$/)?.[0]||'。'};
}
function setBlanks(items,u){
  const pool=items.flatMap(s=>s.tokens.map(t=>t.kana));
  for (const [i,s] of items.entries()){
    if(s.distractors)continue;
    const candidates=s.tokens.map((t,i)=>i).filter(i=>s.tokens[i].kana.length>1);
    s.blankIndex=candidates[i%candidates.length]??0;
    const correct=s.tokens[s.blankIndex].kana;
    const dist=x=>Math.abs(x.length-correct.length);
    s.distractors=[...new Set(pool)].filter(x=>!s.tokens.some(t=>t.kana===x))
      .sort((a,b)=>dist(a)-dist(b)).slice(0,3);
    assert(s.distractors.length===3,u.id);
  }
}
function transfer(u,row,i,items){
  const [written,k,en]=row,english=tidy(en);
  const related=items.map(s=>s.english).filter(x=>x!==english);
  // Draw alternatives only from the same situation and target pattern.
  const dist=x=>Math.abs(x.length-english.length);
  const others=[...new Set(related)].sort((a,b)=>dist(a)-dist(b)).slice(0,2);
  assert(others.length===2, u.id);
  return {kind:i%2?'Listening':'Reading',written,reading:tidy(k),english,
    ask:i%2?'Which meaning did you hear?':'What does this mean?',options:[english,...others],why:u.focus[1]};
}
export function compileCourse(){
  const base=originalCourse(), units=[],sentences=[];
  const ids=new Set();
  levels.forEach((level,i)=>{
    const full=[...[beginner,elementary,intermediate,advanced][i]];
    // Interleave the longer, connected stories throughout each level.
    const stories=base.units.filter(u=>u.level===level);
    const size=full.length+stories.length;
    stories.forEach((u,j)=>full.splice(Math.floor(j*size/stories.length),0,u));
    for(const [index,v] of full.entries()){
      const story=v.track==='course',addon=story?extensions[v.id]:v;
      assert(addon&&(story||typeof addon.rule==='string'),v.id);
      const {topic,grammar,follow,followKana,followEn,lines}=addon;
      const u=story?{...v}:{id:v.id,name:v.name,kana:tidy(v.lines[0][1]),level,track:'course',prompt:v.prompt,
        description:v.rule,focus:[v.name,v.rule,0,v.prompt],icon:stories[0].icon,color:stories[0].color};
      Object.assign(u,{topic,grammar,follow,followKana,followEn,number:index+1,story});
      assert(!ids.has(u.id)&&/^[a-z0-9-]+$/.test(u.id)&&u.id.startsWith(level.toLowerCase()+'-'),u.id);
      ids.add(u.id);
      assert([u.name,u.prompt,u.description,topic,grammar,follow,followKana,followEn].every(x=>typeof x==='string'&&x.trim()),u.id);
      const items=story?base.sentences.filter(s=>s.islandId===u.id):[];
      const needed=15-items.length;
      assert(lines.length>=needed+4,u.id);
      for(const row of lines){
        assert(row.length>=3&&row.slice(0,3).every(x=>typeof x==='string'&&x.trim())&&!/\p{Script=Han}/u.test(row[1]),u.id+' '+row);
      }
      for(const line of lines.slice(0,needed))items.push(studyItem(u,line,items.length));
      setBlanks(items,u);
      u.questions=lines.slice(needed,needed+2).map((row,j)=>transfer(u,row,j,items));
      u.later=lines.slice(needed+2,needed+4).map((row,j)=>transfer(u,row,j,items));
      if(story)u.context=v.questions;
      units.push(u); sentences.push(...items);
    }
  });
  linkPractice(units,sentences);
  assert.equal(units.length,620);
  assert.equal(sentences.length,9300);
  assert.equal(new Set(sentences.map(s=>s.ttsText)).size,9300);
  assert.equal(new Set(units.map(u=>u.probe.written)).size,620);
  assert(!units.some(u=>!/[぀-ヿ一-龠]/u.test(u.grammar)));
  return {...base,units,sentences};
}
function encode(value){return JSON.stringify(value).replaceAll('<','\\u003c').replaceAll('\u2028','\\u2028').replaceAll('\u2029','\\u2029');}
export function courseScript(){
  const {sentences,...index}=compileCourse();
  // Reuse phrase objects and grammar notes. No copy of the course goes into a learner's backup.
  const dictionary=[], keys=new Map();
  function phrase(t){
    const key=JSON.stringify(t);
    if(!keys.has(key)){ keys.set(key,dictionary.length); dictionary.push([t.kana,t.meaning,t.romaji,t.tts,t.pos]); }
    return keys.get(key);
  }
  const rows=sentences.map((s,i)=>[s.ttsText,s.english,s.tokens.map(phrase),s.blankIndex,s.distractors,
    index.units[Math.floor(i/15)].focus[1]===s.patternNote?null:s.patternNote,s.end]);
  return `window.RIRomanise=(()=>{const syllables=new Map(${encode([...syllables])});return ${romanise.toString()};})();
  window.RI_WORDS=${encode(compileWords())};
  window.RI_BOOK=${encode(index)};
  (()=>{
    const phrases=${encode(dictionary)}.map(([kana,meaning,romaji,tts,pos])=>({kana,meaning,romaji,tts,pos}));
    RI_BOOK.sentences=${encode(rows)}.map(([ttsText,english,ids,blankIndex,distractors,note,end],i)=>{
      const u=RI_BOOK.units[Math.floor(i/15)];
      return {id:u.id+'-'+(1+i%15),islandId:u.id,level:u.level,ttsText,english,tokens:ids.map(k=>phrases[k]),blankIndex,distractors,patternNote:note||u.focus[1],end};
    });
    RI_DATA.islands.push(...RI_BOOK.units);
    RI_DATA.sentences.push(...RI_BOOK.sentences);
  })();`;
}
export function paperScript(){
  for(const level of levels){
    assert(papers[level].length===5);
    for(const paper of papers[level])for(const item of paper){
      assert(['Vocabulary','Grammar','Reading','Listening'].includes(item.kind)&&item.type&&item.why&&item.ask&&item.options.length>=3&&new Set(item.options).size===item.options.length,JSON.stringify(item));
    }
  }
  return 'window.RI_PAPERS='+encode(papers)+';';
}

// Select an authentic sentence with the same subject but a different grammatical job.
// Exclude assessment lines from this comparison so a distractor never leaks a later prompt.
import featured from './src/curriculum/contrasts.mjs';
import contrasts2 from './src/curriculum/contrasts2.mjs';
import contrasts3 from './src/curriculum/contrasts3.mjs';
const contrasts={...featured,...contrasts2,...contrasts3};
function linkPractice(units,sentences){
  const index=new Map(),records=[];
  const tags=s=>new Set((s.match(/[\p{Script=Han}]/gu)||[]).concat((s.match(/[\p{Script=Katakana}ー]{2,}/gu)||[])));
  const prepare=(u,s)=>{
    const row={u,s,tags:tags(s.ttsText)};
    for(const t of row.tags){
      const k=u.level+'-'+t;if(!index.has(k))index.set(k,[]);
      index.get(k).push(row);
    }
    return row;
  };
  for(const [i,u] of units.entries())records.push(sentences.slice(i*15,i*15+15).map(s=>prepare(u,s)));
  function neighbours(u,written,english){
    const keys=tags(written),scores=new Map();
    for(const key of keys){
      const bank=index.get(u.level+'-'+key)||[];
      for(const row of bank){
        if(row.u===u||row.u.grammar===u.grammar||row.s.english===english)continue;
        const boost=row.u.topic===u.topic?1.2:1;
        scores.set(row,(scores.get(row)||0)+boost/Math.sqrt(bank.length));
      }
    }
    const best=new Map();
    for(const [row,n] of scores){
      const value=n/(1+Math.abs(row.tags.size-keys.size)*.13);
      if(!best.has(row.u)||best.get(row.u).value<value)best.set(row.u,{row,value});
    }
    return [...best.values()].sort((a,b)=>b.value-a.value).map(e=>e.row);
  }
  for(const [i,u] of units.entries()){
    for(const q of u.questions.concat(u.later)){
      const close=neighbours(u,q.written,q.english);
      if(close.length)q.options=[...new Set([q.english,...close.slice(0,2).map(x=>x.s.english),...q.options])].slice(0,3);
    }
    const manual=contrasts[u.id];
    assert(manual,u.id+' missing grammar contrast');
    if(manual){
      const [written,reading,english,a,b,c,why]=manual;
      assert(written.includes('＿')&&reading.includes('＿')&&new Set([a,b,c]).size===3&&why,u.id);
      u.probe={kind:'Language',written,reading,english,options:[a,b,c],why,ask:'Choose the missing expression. '+english};
    }
    {
      const {s}=records[i][9];
      const candidates=neighbours(u,s.ttsText,s.english);
      const others=[...candidates,...records[i]].filter(x=>x.s!==s&&x.s.english!==s.english);
      const options=[...new Set([s.ttsText,...others.map(x=>x.s.ttsText)])].slice(0,3);
      const readings=[s,...options.slice(1).map(v=>others.find(x=>x.s.ttsText===v).s)].map(s=>s.tokens.map(t=>t.kana).join(' ')+s.end);
      u.reverse={kind:'Language',written:'',reading:'',english:s.english,options,readings,why:u.focus[1],
        ask:'Which Japanese sentence best matches this meaning? '+s.english};

    }
  }
}
import vocab5 from './src/curriculum/vocab5.mjs';
import vocab4 from './src/curriculum/vocab4.mjs';
import vocab3 from './src/curriculum/vocab3.mjs';
import vocab2 from './src/curriculum/vocab2.mjs';
import more2 from './src/curriculum/more2.mjs';
import more3 from './src/curriculum/more3.mjs';
import more4 from './src/curriculum/more4.mjs';
export function compileWords(){
  const seen=new Set(),out=[];
  for(const [i,rows] of [vocab5,[...vocab4,...more4],[...vocab3,...more3],[...vocab2,...more2]].entries()){
    for(const [w,k,en] of rows){
      const key=w+'|'+k;
      if(seen.has(key))continue;
      assert(w&&k&&en&&!/\p{Script=Han}/u.test(k)&&![w,k,en].some(v=>v.includes('<')),key);
      seen.add(key);out.push([levels[i],w,k,en]);
    }
  }
  return out;
}
