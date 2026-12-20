'use strict';
window.createDictionary=function({get,ui,esc,day,listen,stop,save,render,toast,icon,shuffle,course,kana}){
  const levels=RI_BOOK.levels;
  const entries=RI_WORDS.map(([level,jp,k,meaning])=>({level,jp,k,meaning,id:level+'.'+[...jp+'.'+k].map(x=>x.codePointAt(0).toString(36)).join('-')}));
  const byId=new Map(entries.map(w=>[w.id,w]));
  const bank=()=>get().dictionary,level=()=>ui.wordLevel||get().course.level;
  const terms={meaning:'Meaning',reading:'Kanji reading',listening:'Listening'};
  const spellings=new Map(),sounds=new Map(), fold=v=>v.normalize('NFKC').toLowerCase().replace(/[ァ-ヶ]/g,c=>String.fromCharCode(c.charCodeAt(0)-96)).replace(/\s/g,'');
  for(const w of entries)spellings.set(w.jp,(spellings.get(w.jp)||0)+1);
  for(const w of entries)sounds.set(fold(w.k),(sounds.get(fold(w.k))||0)+1);
  const date=v=>typeof v==='string'&&/^\d{4}-\d\d-\d\d$/.test(v)&&Number.isFinite(Date.parse(v))&&new Date(v).toISOString().slice(0,10)===v;
  function sanitise(raw){
    const out={};
    if(raw&&typeof raw==='object')for(const [key,entry] of Object.entries(raw)){
      if(!byId.has(key)||!entry||typeof entry!=='object')continue;
      const row=out[key]={};
      if(entry.parked===true)row.parked=true;
      for(const mode of Object.keys(terms)){
        const p=entry[mode];
        if(Array.isArray(p)&&date(p[0])&&Number.isInteger(p[1])&&p[1]>=0&&p[1]<=6&&date(p[2]))row[mode]=[...p.slice(0,3)];
      }
    }
    return out;
  }
  const btn=(text,name,id='',cls='',attr='')=>`<button class="btn ${cls}" data-action="wordlist-${name}" data-id="${esc(id)}" ${attr}>${text}</button>`;
  const eligible=(w,mode)=>mode==='reading'?spellings.get(w.jp)===1&&/\p{Script=Han}/u.test(w.jp):mode==='listening'?sounds.get(fold(w.k))===1:true;
  const due=(w,mode)=>bank()[w.id]?.[mode]?.[0]<=day();
  const checked=(w,mode)=>bank()[w.id]?.[mode]?.[1]>=2;
  const box=w=>bank()[w.id]??={};
  function summary(){
    const rows=Object.values(bank()),n=entries.length;
    return `<section class="card route-fold journey"><div class="route-flex"><h2>Vocabulary</h2>${btn('Study words','open')}</div>
    <p>${n.toLocaleString()} entries · ${rows.filter(r=>r.parked).length} set aside</p>
    ${Object.entries(terms).map(([mode,title])=>`<p>${title} · ${rows.filter(r=>r[mode]?.[1]>=2).length} checked on separate days</p>`).join('')}</section>`;
  }
  const wordList=()=>entries.filter(w=>level()==='all'||w.level===level());
  const relatedIndex=new Map();
  function related(u){
    if(!relatedIndex.has(u.id)){
      const lines=RI_BOOK.sentences.filter(s=>s.islandId===u.id).map(s=>[s.ttsText,fold(kana(s))]);
      const pool=entries.filter(w=>w.k.length>=2&&!/^[一二三四五六七八九十百千]+$/u.test(w.jp)&&lines.some(([written,reading])=>written.includes(w.jp)&&reading.includes(fold(w.k))));
      relatedIndex.set(u.id,pool.sort((a,b)=>b.jp.length-a.jp.length));
    }
    return relatedIndex.get(u.id).filter(w=>!bank()[w.id]?.parked).slice(0,10);
  }
  ui.relatedWords=u=>{
    const items=related(u);
    if(!items.length)return '';
    return `<details class="card route-fold"><summary>Words in this island · ${items.length}</summary>
      ${items.map(w=>`<div class="route-flex theme-row"><div><b class="exam-jp" lang="ja">${ui.writing(w.jp,w.k,get().course.kanji)}</b><p>${esc(w.meaning)}</p></div>
      <div class="route-actions">${btn('Japanese','play',w.id)}${btn('English','english',w.id)}${ui.kanjiLink(w.jp)}${btn('I know this','park',w.id)}</div></div>`).join('')}
      ${btn('Practise these words','related',u.id,'primary')}</details>`;
  };
  ui.dueWords=l=>{
    const count=entries.filter(w=>w.level===l&&!bank()[w.id]?.parked&&Object.keys(terms).some(k=>due(w,k))).length;
    return count?`<div class="route-flex route-status"><b>${count} vocabulary reviews due</b>${btn('Review words','due',l)}</div>`:'';
  };
  function matches(){
    const input=fold(ui.wordQuery||'');
    return wordList().filter(w=>{
      const r=bank()[w.id];
      if(input&&!fold(w.jp+' '+w.k+' '+w.meaning).includes(input))return false;
      if(ui.wordSet==='all')return true;
      if(ui.wordSet==='known')return !!r?.parked;
      if(r?.parked)return false;
      if(ui.wordSet==='due')return Object.keys(terms).some(t=>due(w,t));
      if(ui.wordSet==='new')return !r||!Object.keys(terms).some(t=>r[t]);
      return true;
    });
  }
  function list(){
    const words=matches(),n=words.length,per=12;
    const page=ui.wordPage=Math.min(Math.max(0,ui.wordPage||0),Math.max(0,Math.ceil(n/per)-1));
    return `<div class="route-flex route-intro"><span>${n.toLocaleString()} entries</span><div class="route-actions">
    ${Object.entries(terms).map(([m,title])=>words.some(w=>!bank()[w.id]?.parked&&eligible(w,m))?btn(title,'drill',m,m==='meaning'?'primary':''):'' ).join('')}</div></div>
    ${words.slice(page*per,page*per+per).map(w=>{
      const r=bank()[w.id]||{};
      const evidence=Object.entries(terms).filter(([k])=>r[k]).map(([k,v])=>v+' · '+(due(w,k)?'due':checked(w,k)?'checked':'learning')).join(' / ');
      return `<div class="word-entry route-flex"><div><small>${w.level}${evidence?' · '+evidence:''}</small>
      <div class="exam-jp" lang="ja"><b>${esc(w.jp)}</b> ${w.jp!==w.k?'　'+esc(w.k):''}</div>
      <p>${esc(w.meaning)}</p></div>
      <div class="route-actions">${btn(icon('volume')+'Japanese','play',w.id)}${btn(icon('volume')+'English','english',w.id)}${ui.kanjiLink(w.jp)}${btn(r.parked?'Bring back':'I know this','park',w.id)}${btn('Examples','examples',w.id)}</div>
      ${ui.example===w.id?examples(w):''}</div>`;
    }).join('')}
    ${!n?'<div class="route-intro"><p>No matching words. Try a different level or filter.</p></div>':''}
    ${n>per?`<div class="route-flex route-intro">${btn('Previous','page',page-1,'',page?'':'disabled')}
      <label>Page <select id="words-page">${Array.from({length:Math.ceil(n/per)},(_,i)=>`<option value="${i}" ${page===i?'selected':''}>${i+1}</option>`).join('')}</select></label>
      ${btn('Next','page',page+1,'',(page+1)*per>=n?'disabled':'')}</div>`:''}`;
  }
  function examples(w){
    const exact=RI_BOOK.sentences.filter(s=>s.ttsText.includes(w.jp)&&fold(kana(s)).includes(fold(w.k)));
    const stem=exact.length?exact:/[一-龯][うくぐすつぬぶむるい]$/u.test(w.jp)?RI_BOOK.sentences.filter(s=>s.ttsText.includes(w.jp.slice(0,-1))&&fold(kana(s)).includes(fold(w.k.slice(0,-1)))):[];
    return `<div class="word-examples">${stem.length?(exact.length?'Matching lines':'Related spellings')+stem.slice(0,3).map(s=>`<div class="exam-jp" lang="ja">${esc(s.ttsText)}</div><div lang="ja">${esc(kana(s))}</div><p>${esc(s.english)}</p>
      ${btn('Japanese','line',s.id)}${ui.englishButton(s.id)} <button class="btn" data-action="course-open" data-id="${s.islandId}">${esc(course.lesson(s.islandId).name)}</button>`).join(''):'This spelling has no example in the current course. Try the Words & kanji search for related forms.'}</div>`;
  }
  function view(){
    const d=ui.wordDrill;
    if(d)return quiz(d);
    return `<div class="journey route-narrow"><div class="route-flex"><button class="btn" data-action="course-map">Island map</button><button class="btn" data-action="course-words">Search sentences</button></div>
    <div class="route-flex"><h1>Vocabulary</h1><button class="btn" data-action="kanji-open">Learn kanji</button></div><p>Study up to ten words at a time. Reviews come first. Reading, meaning and listening each have their own schedule. Listening leaves out ambiguous readings.</p>
    <section class="card route-list"><div class="atlas-controls">
    <label>Find a word<input type="search" id="words-query" value="${esc(ui.wordQuery||'')}" placeholder="English, kana or kanji"></label>
    <label>Level<select id="words-level">${['all',...levels].map(l=>`<option value="${l}" ${l===level()?'selected':''}>${l==='all'?'All levels':l}</option>`).join('')}</select></label>
    <label>Show<select id="words-set">${Object.entries({active:'In rotation',due:'Due',new:'New',known:'Set aside',all:'All words'}).map(([k,v])=>`<option value="${k}" ${k===ui.wordSet?'selected':''}>${v}</option>`).join('')}</select></label>
    </div><div id="words-list">${list()}</div></section></div>`;
  }
  function update(key,value){
    const opts={query:'wordQuery',level:'wordLevel',set:'wordSet',page:'wordPage'};
    if(!Object.hasOwn(opts,key))return;
    ui.wordPage=0;ui[opts[key]]=key==='page'?Number(value):value;
    const el=document.querySelector('#words-list');if(el)el.innerHTML=list();
    if(key==='page')window.scrollTo?.({top:0,behavior:'instant'});
  }
  function assemble(d){
    const w=d.words[d.at];
    if(!w)return;
    const mode=d.mode,answer=x=>mode==='reading'?x.k:x.meaning;
    d.w=w;d.heard=false;d.choice=null;d.answer=answer(w);
    const choices=new Set([d.answer]);
    for(const x of shuffle(entries.filter(x=>x.level===w.level&&x.jp!==w.jp&&x.k!==w.k&&eligible(x,mode)))){
      if(choices.size===4)break;choices.add(answer(x));
    }
    d.options=shuffle([...choices]);
  }
  function quiz(d){
    const w=d.w,answered=d.choice!==null,audio=d.mode==='listening';
    const header=`<div class="route-flex">${d.unit?`<button class="btn" data-action="course-open" data-id="${esc(d.unit)}">Return to island</button>`:btn('Vocabulary','open')}<span>${terms[d.mode]} · ${Math.min(d.at+1,d.words.length)} / ${d.words.length}</span></div>`;
    if(d.at>=d.words.length)return `<div class="journey route-narrow">${header}<section class="card task-card"><h1>${d.words.length-d.misses.length} / ${d.words.length} correct</h1>
      <p>Missed words stay due. Get a word right on a different day to extend its review interval.</p>
      <div class="route-actions">${d.misses.length?btn('Retry missed','retry','','primary'):''}${btn('Study more','open')}</div></section></div>`;
    return `<div class="journey route-narrow">${header}<section class="card task-card"><h1>${d.mode==='reading'?'How do you read this?':audio?'Which meaning did you hear?':'What does it mean?'}</h1>
      ${audio||!answered&&d.mode==='reading'?'':btn('Listen','play',w.id)}
      ${audio?btn(icon('volume')+(d.heard?'Replay':'Listen'),'hear',w.id,'primary'):`<div class="route-jp" lang="ja">${d.mode==='reading'?esc(w.jp):sounds.get(fold(w.k))>1||spellings.get(w.jp)>1?esc(w.jp+'　'+w.k):ui.writing(w.jp,w.k,get().course.kanji)}</div>`}
      <div class="route-options ${d.mode==='reading'?'jp-options':''}">${d.options.map((x,i)=>btn(esc(x),'answer',i,answered?x===d.answer?'correct':i===d.choice?'incorrect':'':'',answered||audio&&!d.heard?'disabled':'')).join('')}</div>
      ${answered?`<div class="answer-note" role="status"><h2>${d.options[d.choice]===d.answer?'Correct':'Review this word'}</h2>
      <div class="exam-jp" lang="ja">${esc(w.jp)}　${esc(w.k)}</div><p>${esc(w.meaning)} · Next review ${box(w)[d.mode][0]}</p>
      ${ui.kanjiLink(w.jp)}${btn(d.at===d.words.length-1?'Finish':'Next word','next','','primary')} ${btn(icon('volume')+'Hear English','english',w.id)} ${btn('Examples','examples',w.id)}${ui.example===w.id?examples(w):''}</div>`:''}</section></div>`;
  }
  async function handle(name,id){
    const w=byId.get(id),d=ui.wordDrill;
    stop();
    let move=false;
    if(name==='open'||name==='due'){
      if(get().course.view!=='dictionary'||name==='due'){
        ui.wordLevel=get().course.level;ui.wordPage=0;ui.wordQuery='';ui.wordSet=name==='due'?'due':'active';
      }
      get().tab='course';get().course.view='dictionary';ui.wordDrill=null;ui.example=null;move=true;
    }
    if(name==='related'&&course.lesson(id)){
      const words=shuffle(related(course.lesson(id)));
      if(!words.length)return;
      get().course.view='dictionary';ui.wordDrill={mode:'meaning',words,at:0,misses:[],unit:id};
      assemble(ui.wordDrill);move=true;ui.example=null;
    }
    if(name==='play'&&w)return listen([{ttsText:w.k}]);
    if(name==='english'&&w){
      if(get().course.view==='dictionary'&&d&&d.choice===null)return;
      return listen([{ttsText:w.meaning,lang:'en-GB'}]);
    }
    if(name==='line'){const s=RI_BOOK.sentences.find(x=>x.id===id);if(s)return listen([s]);return;}
    if(name==='park'&&w){const row=box(w);row.parked=!row.parked;}
    if(name==='examples'&&w)ui.example=ui.example===w.id?null:w.id;
    if(name==='page'){ui.wordPage=Number(id);move=true;}
    if(name==='drill'||name==='retry'){
      const mode=name==='retry'?d.mode:id;if(!Object.hasOwn(terms,mode))return;
      const list=name==='retry'?d.misses:shuffle(matches().filter(x=>!bank()[x.id]?.parked&&eligible(x,mode)&&(ui.wordSet!=='due'||due(x,mode))));
      const priority=w=>due(w,mode)?0:bank()[w.id]?.[mode]?2:1;
      const words=list.sort((a,b)=>priority(a)-priority(b)).slice(0,10);
      if(!words.length){toast('No words due in this skill. Try another skill or choose In rotation.');return;}
      ui.wordDrill={mode,words,at:0,misses:[],unit:name==='retry'?d.unit:null};assemble(ui.wordDrill);move=true;ui.example=null;
    }
    if(name==='hear'&&d?.w===w){
      const ok=await listen([{ttsText:w.k}]);if(!ok||d!==ui.wordDrill||d.w!==w)return;
      d.heard=true;
    }
    if(name==='answer'&&d&&d.choice===null&&d.at<d.words.length&&d.options[Number(id)]&&(d.mode!=='listening'||d.heard)){
      d.choice=Number(id);const right=d.options[d.choice]===d.answer;
      const row=box(d.w),prev=row[d.mode];
      const step=right?prev?.[2]===day()&&prev[1]>0?prev[1]:Math.min((prev?.[1]||0)+1,6):0;
      const next=new Date(day()+'T00:00:00Z');next.setUTCDate(next.getUTCDate()+[0,1,3,7,14,30,60][step]);
      row[d.mode]=[next.toISOString().slice(0,10),step,day()];if(!right)d.misses.push(d.w);
    }
    if(name==='next'&&d&&d.choice!==null){d.at++;ui.example=null;assemble(d);move=true;}
    save();render();
    if(name==='park'&&get().course.view==='lesson'){const fold=document.querySelectorAll('.route-fold')[1];if(fold)fold.open=true;}
    if(move)window.scrollTo?.({top:0,behavior:'instant'});
    if(name==='answer')document.querySelector('.answer-note')?.scrollIntoView?.({block:'nearest'});
  }
  return {view,handle,update,sanitise,summary};
};
