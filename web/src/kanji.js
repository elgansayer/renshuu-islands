'use strict';
// Keep the actual spelling and the supplied reading paired. A run like 今日
// has one reading, so it must never be split into guessed per-character sounds.
window.createKanji=function({get,ui,esc,day,save,render,stop,listen,course,exam,kana,kanaMarkup,icon,shuffle,toast,openLine}){
  const cues=RI_CHARACTERS,levels=RI_BOOK.levels,han=/\p{Script=Han}/u;
  const chars=t=>[...new Set([...String(t||'')].filter(k=>Object.hasOwn(cues,k)))];
  const start=chars('私人日本水火木山川田月金土曜一年二三四五六七八九十百千万円時分半今午前後上下中大小左右外入出東西南北口目耳手足雨天気電車駅行来帰見聞読書食飲話語学校生先友父母子男女名何毎休会白赤青高長新古買店道国空花本早立多少間週父母社好海魚安朝昼夜明');
  const bank=()=>get().kanji,records=()=>bank().records;
  const known=k=>!!records()[k]?.manual||records()[k]?.step>0;
  const due=k=>!!records()[k]?.due&&records()[k].due<=day();
  const days=[0,1,3,7,14,30,60];
  const validDate=s=>typeof s==='string'&&/^\d{4}-\d\d-\d\d$/.test(s)&&Number.isFinite(Date.parse(s))&&new Date(s).toISOString().slice(0,10)===s;
  const future=n=>{const d=new Date(day()+'T00:00:00Z');d.setUTCDate(d.getUTCDate()+n);return d.toISOString().slice(0,10);};
  const safe=(v,a,f)=>a.includes(v)?v:f;
  const fold=v=>String(v||'').normalize('NFKC').toLowerCase().replace(/[ァ-ヶ]/g,x=>String.fromCharCode(x.charCodeAt(0)-96)).replace(/\s/g,'');
  const entry=(jp,k,meaning,level)=>({jp,k,meaning,level});
  const idFor=k=>k.codePointAt(0).toString(36);
  const decode=id=>{const n=parseInt(id,36);return n>0&&n<=0x10ffff?String.fromCodePoint(n):'';};
  const lineIndex=new Map(RI_BOOK.sentences.map(s=>[s.id,s]));
  const list=Object.keys(cues);
  const at=()=>ui.kanjiPage??={source:'path',level:'all',query:'',page:0,set:[],current:null};
  let index=null,readings=null;
  function clean(raw){
    const out={mode:safe(raw?.mode,['learned','kana','all'],'learned'),ruby:raw?.ruby!==false,records:{},last:null,session:null};
    for(const [key,r] of Object.entries(raw?.records||{})){
      if(!Object.hasOwn(cues,key)||!r||typeof r!=='object')continue;
      const step=Number.isInteger(r.step)&&r.step>=0&&r.step<=6?r.step:0;
      out.records[key]={step,manual:r.manual===true,last:validDate(r.last)?r.last:null,due:validDate(r.due)?r.due:null};
    }
    if(typeof raw?.last==='string'&&Object.hasOwn(cues,raw.last))out.last=raw.last;
    const s=raw?.session;
    if(Array.isArray(s?.keys)){
      const keys=chars(s.keys.slice(0,5).filter(x=>typeof x==='string'&&x.length===1).join(''));
      if(keys.length&&Number.isInteger(s.at)&&s.at>=0&&s.at<keys.length)out.session={keys,at:s.at};
    }
    return out;
  }
  function build(){
    if(index)return index;
    index=new Map(list.map(k=>[k,{key:k,words:[],lines:[],papers:new Set(),level:'N2'}]));
    const add=(k,l)=>{const info=index.get(k);if(levels.indexOf(l)<levels.indexOf(info.level))info.level=l;return info;};
    const priority=new Set(start);
    for(const [l,w,k,m] of [...RI_WORDS,...RI_EXTRA_WORDS]){
      for(const ch of chars(w))add(ch,l).words.push(entry(w,k,m,l));
    }
    for(const s of RI_BOOK.sentences)for(const ch of chars(s.ttsText))add(ch,s.level).lines.push(s);
    for(const l of levels)RI_PAPERS[l].forEach((paper,n)=>{
      for(const q of paper)for(const ch of chars([q.passage,q.ask,...q.options].join('')))index.get(ch).papers.add(l+' · '+(n+1));
    });
    const preferred={日:'日',初:'初めて',学:'学校',校:'学校',電:'電車',車:'車',食:'食べる',読:'読む',書:'書く',行:'行く',来:'来る',見:'見る',聞:'聞く',語:'日本語',大:'大きい',小:'小さい',曜:'月曜日',前:'前',金:'お金',先:'先生',休:'休む',友:'友達',帰:'帰る',田:'田んぼ',気:'天気',生:'学生',飲:'飲む',話:'話す',名:'名前',分:'一分',何:'何',年:'年',々:'時々'};
    for(const [ch,data] of index){
      if(priority.has(ch))data.level='N5';
      const score=w=>w.jp===preferred[ch]?-50:w.jp===ch?-20:levels.indexOf(w.level)*6+w.jp.length+(w.jp.startsWith(ch)?0:1);
      data.words.sort((a,b)=>score(a)-score(b));
    }
    return index;
  }
  function info(k){return build().get(k);}
  function sorted(){
    const t=build();
    return [...start,...list.filter(k=>!start.includes(k)).sort((a,b)=>{
      const x=t.get(a),y=t.get(b);
      return levels.indexOf(x.level)-levels.indexOf(y.level)||y.lines.length-x.lines.length||y.words.length-x.words.length;
    })];
  }
  const spellingMode=()=>bank().mode;
  const hide=/[「」。、！？、\s…・,?!"〜]/u;
  const alignmentCache=new Map();
  function segments(text,reading){
    const key=text+'\n'+reading;
    if(alignmentCache.has(key))return alignmentCache.get(key);
    if(!text||text.length>240||reading.length>420)return null;
    if(!readings){
      readings=new Set();
      for(const [,w,k] of [...RI_WORDS,...RI_EXTRA_WORDS]){
        readings.add(w+' '+k);
        const parts=w.match(/^([\p{Script=Han}]+)([ぁ-ん]+)$/u);
        if(parts&&k.endsWith(parts[2]))readings.add(parts[1]+' '+k.slice(0,-parts[2].length));
      }
    }
    const parts=text.replace(/\s+/gu,'').replace(/[。！？?!]$/u,'').match(/[\p{Script=Han}]+|[a-zA-Z０-９0-9]+|./gu)||[];
    const data=[...reading],pos=[],memo=new Map();
    data.forEach((c,i)=>{if(!/\s/u.test(c)&&!(i===data.length-1&&/[。！？?!]/u.test(c)))pos.push(i);});
    const r=pos.map(i=>data[i]).join('');
    const extraPauses=Math.max(0,parts.filter(x=>x==='、').length-(r.match(/、/g)?.length||0));
    let work=0;
    function fit(i,p){
      if(i===parts.length)return p===r.length?{score:0,items:[]}:null;
      if(p>=r.length||++work>8000)return null;
      const memoKey=i*512+p;
      if(memo.has(memoKey))return memo.get(memoKey);
      const part=parts[i];
      let result=null;
      if(han.test(part)||/[a-zA-Z０-９0-9]/.test(part)){
        const max=Math.min(r.length-(parts.length-i-1)+extraPauses,p+Math.max(part.length*6,12));
        for(let end=p+1;end<=max;end++){
          if(hide.test(r[end-1]))break;
          const next=fit(i+1,end);
          if(!next)continue;
          const yomi=r.slice(p,end);
          const score=next.score+(readings.has(part+' '+yomi)?15:0)-Math.abs(yomi.length-2*part.length);
          if(!result||score>result.score)result={score,items:[{part,yomi,from:pos[p],to:pos[end-1]+1},...next.items]};
        }
      }else if(part===r[p]||fold(part)===fold(r[p]))result=fit(i+1,p+1);
      else if(part==='、')result=fit(i+1,p);
      memo.set(memoKey,result);return result;
    }
    const result=fit(0,0)?.items||null;
    if(alignmentCache.size>=600)alignmentCache.clear();
    alignmentCache.set(key,result);return result;
  }
  function writing(written,reading,preview=false){
    const state=bank(),full=preview||state.mode==='all';
    if(preview||full&&!state.ruby)return esc(written);
    if(!written||!han.test(written)||!full&&(state.mode==='kana'||!chars(written).some(known)))return kanaMarkup(reading);
    const plan=segments(written,reading);
    if(!plan)return full?esc(written):kanaMarkup(reading);
    let out='',cursor=0;
    const data=[...reading];
    for(const part of plan){
      if(!han.test(part.part)||!full&&![...part.part].every(k=>k==='々'||known(k)))continue;
      out+=esc(data.slice(cursor,part.from).join(''));
      out+=state.ruby?`<ruby>${esc(part.part)}<rt>${esc(part.yomi)}</rt></ruby>`:esc(part.part);
      cursor=part.to;
    }
    return out+esc(data.slice(cursor).join(''));
  }
  function sentence(s,peek=false){return writing(s.ttsText,kana(s),peek);}
  function token(s,i,preview=false){
    const t=s.tokens[i],raw=esc(t.kana);
    if(!s.ttsText||!han.test(s.ttsText)||!preview&&bank().mode==='kana')return raw;
    const spoken=kana(s),plan=segments(s.ttsText,spoken);
    if(!plan)return raw;
    const start=s.tokens.slice(0,i).reduce((n,t)=>n+[...t.kana].length+(get().settings.spacing?1:0),0);
    const end=start+[...t.kana].length;
    let value='',cursor=start;
    const data=[...spoken];
    for(const p of plan){
      if(!han.test(p.part)||p.from<start||p.to>end)continue;
      if(!preview&&bank().mode!=='all'&&![...p.part].every(k=>k==='々'||known(k)))continue;
      value+=esc(data.slice(cursor,p.from).join(''));
      value+=preview||!bank().ruby?esc(p.part):`<ruby>${esc(p.part)}<rt>${esc(p.yomi)}</rt></ruby>`;
      cursor=p.to;
    }
    return value+esc(data.slice(cursor,end).join(''));
  }
  function action(label,name,id='',cls='',opts=''){
    return `<button class="btn ${cls}" type="button" data-action="kanji-${name}" data-id="${esc(id)}" ${opts}>${label}</button>`;
  }
  const direct=(text,title='Learn kanji')=>chars(text).length?action(title,'codes',chars(text).map(idFor).join('.')):'';
  const show=(ch,word='')=>action(word||esc(ch),'view',idFor(ch),'k-link');
  function preferences(){
    return `<div class="k-pref"><div class="k-modes" role="group" aria-label="Japanese writing in study">
      ${[['kana','Kana only'],['learned','Learned kanji'],['all','All kanji']].map(([id,name])=>action(name,'mode',id,spellingMode()===id?'selected':'',`aria-pressed="${spellingMode()===id}"`)).join('')}</div>
      <label class="input-toggle"><input type="checkbox" data-kanji="ruby" ${bank().ruby?'checked':''}>Show kana above kanji (furigana)</label></div>`;
  }
  function summary(){
    const items=Object.keys(records());
    return `<section class="card route-fold journey"><div class="route-flex"><h2>Kanji</h2>${action('Study kanji','open')}</div>
    <p>${items.filter(known).length} unlocked · ${items.filter(k=>records()[k].manual).length} marked by you · ${items.filter(k=>records()[k].step>=2).length} checked on separate days · ${items.filter(due).length} due</p></section>`;
  }
  function islandButton(id){
    const unit=course.lesson(id);
    if(!unit)return '';
    const set=chars(RI_BOOK.sentences.filter(s=>s.islandId===id).map(s=>s.ttsText).join(''));
    return set.length?action('Kanji · '+set.filter(known).length+' / '+set.length,'island',id):'';
  }
  const wordMedia=(k,n)=>action(icon('volume',16)+'Japanese','speak',idFor(k)+'.'+n)+action('English','english',idFor(k)+'.'+n);
  const meaning=k=>esc(cues[k]);
  const status=k=>due(k)?'Due now':records()[k]?.manual?'Marked known':records()[k]?.step>=2?'Retained':known(k)?'Unlocked':records()[k]?'Learning':'New';
  const jp=(w,showKana=true)=>`<span lang="ja" class="k-word">${esc(w.jp)}</span>${showKana?`<span class="k-yomi" lang="ja">${esc(w.k)}</span>`:''}`;
  function fromMistakes(level){return chars(exam.missedKanji(level));}
  const filterLabels={path:'All characters',starter:'Start here',missed:'Exam mistakes',due:'Review due',new:'New',known:'Unlocked',set:'This selection'};
  function pool(){
    const a=at(),query=fold(a.query);
    let base=a.source==='set'?a.set:a.source==='missed'?fromMistakes(a.level):a.source==='starter'?start:sorted();
    return base.filter(k=>{
      const i=info(k);
      if(a.source!=='missed'&&a.level!=='all'&&i.level!==a.level)return false;
      if(query&&!fold([k,cues[k],...i.words.flatMap(x=>[x.jp,x.k,x.meaning])].join(' ')).includes(query))return false;
      if(a.source==='due'&&!due(k)||a.source==='new'&&records()[k]||a.source==='known'&&!known(k))return false;
      return true;
    });
  }
  function library(){
    const a=at(),items=pool(),per=12,n=items.length;
    const page=a.page=Math.max(0,Math.min(a.page,Math.ceil(n/per)-1));
    return `<div class="route-flex k-total"><span>${n.toLocaleString()} characters · ${items.filter(known).length} unlocked</span>${n?action('Study up to 5','batch','','primary'):''}</div>
    <div class="k-grid">${items.slice(page*per,page*per+per).map(k=>{
      const i=info(k);
      return action(`<span lang="ja" class="k-glyph">${esc(k)}</span><span><b>${meaning(k)}</b><small>${i.level} · ${status(k)}</small></span>`,'view',idFor(k),'k-tile');
    }).join('')}</div>
    ${!n?(a.source==='due'&&!a.query&&a.level==='all'?'You’re up to date.':a.source==='missed'&&!a.query?'No recent mistakes with kanji at this level.':'No matches here. Change the level or filter.'):''}
    ${n>per?`<div class="route-flex k-pages">${action('Previous','page',page-1,'',page?'':'disabled')}<span>${page+1} / ${Math.ceil(n/per)}</span>${action('Next','page',page+1,'',(page+1)*per<n?'':'disabled')}</div>`:''}`;
  }
  function origin(){
    const title={exams:'Back to exams',course:get().course.view==='lesson'?'Back to island':get().course.view==='dictionary'?'Back to vocabulary':'Island map',walk:'Back to walk',practice:'Back to practice',recall:'Back to recall',shadow:'Back to shadow',progress:'Back to progress'}[ui.kanjiFrom]||'Island map';
    return action(title,'back');
  }
  function hub(){
    const a=at(),items=Object.keys(records()),newCount=items.filter(known).length,review=items.filter(due);
    const missed=fromMistakes('all');
    const focus=a.source==='set'||a.source==='missed';
    const qs=bank().session;
    const next=qs?.keys[qs.at]||sorted().find(due)||missed.find(k=>!known(k))||sorted().find(k=>!known(k));
    return `<div class="journey route-narrow kanji">
      <div class="route-flex route-top">${origin()}<span>${newCount} unlocked · ${review.length} due</span></div>
      <h1>${focus?esc(a.title||filterLabels[a.source]):'Learn kanji'}</h1>
      ${!focus&&a.source==='path'&&a.level==='all'?`<section class="card k-feature" id="kanji-next" ${a.query?'hidden':''}>
        <div class="k-glyph" lang="ja">${esc(next||bank().last||start[0])}</div>
        <div><div class="section-kicker">${qs?'Your current set':!next?'All characters unlocked':due(next)?'Review due':missed.includes(next)?'From a missed question':'Up next'}</div>
        <h2>${meaning(next||bank().last||start[0])}</h2>
        <p>${start.filter(known).length} / ${start.length} starter characters unlocked</p>
        <div class="route-actions">${qs?action('Continue set · '+(qs.at+1)+' / '+qs.keys.length,'continue','','primary'):next?action('Learn up to 5','start','','primary'):''}${review.length?action('Review '+review.length,'filter','due'):''}${missed.length?action('From mistakes · '+missed.length,'filter','missed'):''}
        ${bank().last?action('Last character','view',idFor(bank().last)):''}</div></div></section>`:''}
      <details class="card route-fold k-intro" ${!focus&&!items.length?'open':''}><summary>How kanji appear as you learn</summary>
      <p>Practise reading a real word and picking its spelling. Pass both checks or mark the character known to use it in study. A compound stays in kana until you know all its kanji. Kana above the word shows its reading in that sentence.</p>
      <p>Review on a later day to strengthen recall. Missing a check brings the character back for study. Reading tests keep the original script.</p>
      ${preferences()}</details>
      ${a.source==='missed'?'<p>Tested characters come first. Others are here for context. Skip any you know.</p>':''}
      <section class="card k-browse"><h2>${focus?'Characters to study':'Find a character'}</h2>
        <div class="atlas-controls"><label>Search<input id="kanji-query" type="search" placeholder="Kanji, kana or English" value="${esc(a.query)}"></label>
        <label>Collection<select id="kanji-source">${Object.entries(filterLabels).filter(([v])=>v!=='set'||a.set.length).map(([v,t])=>`<option value="${v}" ${a.source===v?'selected':''}>${t}</option>`).join('')}</select></label>
        <label>Level<select id="kanji-level">${['all',...levels].map(l=>`<option value="${l}" ${a.level===l?'selected':''}>${l==='all'?'All levels':l}</option>`).join('')}</select></label></div>
        <div id="kanji-grid">${library()}</div>
        <p class="muted">The levels organise examples in this app. They are study suggestions, not official JLPT lists. Includes the repeat mark 々.</p></section></div>`;
  }
  function choose(k,index){
    if(!Object.hasOwn(cues,k))return;
    const a=at(),data=info(k);
    a.current=k;bank().last=k;
    a.word=Number.isInteger(index)&&data.words[index]?index:0;
    if(index===undefined&&a.set.length>1&&a.source==='set'){
      const i=data.words.findIndex(w=>w.jp===a.set.join(''));
      if(i>=0)a.word=i;
    }
    a.linePage=0;a.wordPage=0;a.part='read';a.q=null;a.complete=null;
  }
  function examples(k){
    const a=at(),data=info(k),lines=data.lines,words=data.words;
    const count=new Set(lines.map(s=>s.islandId)).size;
    const step=(name,page,size,items)=>items.length<=size?'':`<div class="route-flex k-pages">
      ${action('Previous',name,page-1,'',page?'':'disabled')}<span>${page+1} / ${Math.ceil(items.length/size)}</span>${action('Next',name,page+1,'',(page+1)*size<items.length?'':'disabled')}</div>`;
    return `<section class="card k-browse"><div class="section-kicker">Where it appears</div>
      <h2>${words.length} ${words.length===1?'word':'words'} with ${esc(k)}</h2>
      <p>Listen to the whole word. The same character can sound different in another word.</p>
      ${words.slice(a.wordPage*4,a.wordPage*4+4).map((word,j)=>{
        const n=a.wordPage*4+j;
        return `<div class="k-row"><div>${jp(word)}<p>${esc(word.meaning)}</p></div><div class="route-actions">
          ${wordMedia(k,n)}${n!==a.word?action('Study this word','word',n):''}</div></div>`;
      }).join('')}${step('wordpage',a.wordPage,4,words)}</section>
      <section class="card k-browse"><h2>${lines.length} ${lines.length===1?'line':'lines'} in ${count} ${count===1?'island':'islands'}</h2>
      ${lines.slice(a.linePage*3,a.linePage*3+3).map(s=>{
        const u=course.lesson(s.islandId);
        return `<article class="k-example"><div class="section-kicker">${u.level} · ${esc(u.name)} · Line ${Number(s.id.split('-').pop())}</div>
          <div lang="ja" class="exam-jp">${esc(s.ttsText).split(k).join('<mark>'+esc(k)+'</mark>')}</div>
          <div class="k-yomi" lang="ja">${esc(kana(s))}</div><p>${esc(s.english)}</p>
          <div class="route-actions">${action(icon('volume')+'Japanese','line',s.id)}${ui.englishButton(s.id)}
          ${course.retired(s.islandId)?'<span>Island set aside</span>':action('Open island','jump',s.id)}</div></article>`;
      }).join('')}${step('linepage',a.linePage,3,lines)}
      ${!lines.length?'<p>This character has no island sentence yet. Use the words above for practice.</p>':''}
      ${data.papers.size?`<details class="route-help"><summary>Found in ${data.papers.size} mock ${data.papers.size===1?'paper':'papers'}</summary>
        <p>These papers use the character in a question, passage or answer choice. It may be part of a name.</p>${levels.map(l=>{
          const ns=[...data.papers].filter(p=>p.startsWith(l)).map(p=>p.slice(-1));
          return ns.length?`<p>${l} · ${ns.length===1?'Paper':'Papers'} ${ns.join(', ')}</p>`:'';
        }).join('')}</details>`:''}
      </section>`;
  }
  function study(){
    const a=at(),k=a.current,data=info(k),w=data.words[a.word],set=bank().session,part=set&&set.keys[set.at]===k?set:null;
    const title=part?'Character '+(part.at+1)+' of '+part.keys.length:'Character study';
    const head=`<div class="route-flex route-top">${action('Kanji list','list')}${origin()}</div>
      <div class="route-flex k-meta"><div class="section-kicker">${title}</div><span>${data.level} · ${status(k)}</span></div>`;
    if(a.q)return `<div class="journey route-narrow kanji">${head}${quiz(k,w,a.q,part)}</div>`;
    const manual=known(k),others=chars(w.jp).filter(x=>x!==k);
    return `<div class="journey route-narrow kanji">${head}
      <section class="card k-learn">
        <div class="k-feature"><div class="k-glyph" lang="ja">${esc(k)}</div>
          <div><h1>${meaning(k)}</h1><div class="route-actions">${action(icon('volume')+'Hear meaning','cue',idFor(k))}</div>
          ${records()[k]?.due?`<p>Next review · ${records()[k].due}</p>`:''}</div></div>
        <div class="k-focus"><div>${jp(w)}<p>${esc(w.meaning)}</p></div><div class="route-actions">${wordMedia(k,a.word)}</div></div>
        ${others.length?`<p>Also in this word</p><div class="route-actions">${others.map(ch=>show(ch,esc(ch)+' · '+meaning(ch))).join('')}</div>`:''}
        <div class="route-actions k-study-buttons">${action('Check reading & spelling','check','','primary')+action(manual?'Learn again':'I know this kanji',manual?'reset':'known')}
          ${manual&&part?action('Continue set','advance'):''}</div>
        <p class="muted">${manual?(spellingMode()==='kana'?'Unlocked. To see it in study, select Learned kanji.':'Unlocked in study. Words with other kanji appear when you know the whole group.'):'Both checks unlock this character. Mark it known if you already recognise it.'}</p>
      </section>${examples(k)}</div>`;
  }
  function question(step){
    const a=at(),k=a.current,s=info(k).words[a.word];
    const read=step==='read';
    const label=w=>read?w.k:w.jp;
    const first=label(s),ban=new Set();
    // Different readings of this spelling, or alternative spellings of this reading, cannot be distractors.
    for(const w of info(k).words)if(w.jp===s.jp||fold(w.k)===fold(s.k))ban.add(fold(label(w)));
    const opts=[first];
    const pool=shuffle([...RI_WORDS,...RI_EXTRA_WORDS].filter(x=>x[0]===s.level&&han.test(x[1])));
    const length=[...first].length;
    pool.sort((x,y)=>Math.abs(x[read?2:1].length-length)-Math.abs(y[read?2:1].length-length));
    for(const [l,jp,k,meaning] of pool){
      const w=entry(jp,k,meaning,l),v=label(w);
      if(!ban.has(fold(v))&&jp!==s.jp&&fold(k)!==fold(s.k)&&meaning!==s.meaning){opts.push(v);ban.add(fold(v));}
      if(opts.length===4)break;
    }
    a.q={step,options:shuffle(opts),answer:first,choice:null};
  }
  function quiz(k,w,q,session){
    const read=q.step==='read',answered=q.choice!==null,yes=answered&&q.options[q.choice]===q.answer;
    const end=session&&session.at+1===session.keys.length;
    return `<section class="card k-browse">
      <div class="section-kicker">${read?'1 · Reading':'2 · Spelling'}</div>
      <h1>${read?'How do you read this word?':'Which spelling is right?'}</h1>
      <div class="k-prompt" lang="ja">${esc(read?w.jp:w.k)}</div>
      <p>${esc(w.meaning)}</p>
      ${read?'':wordMedia(k,at().word)}
      <div class="route-options k-choices">${q.options.map((v,i)=>action(`<span lang="ja">${esc(v)}</span>`,'answer',i,answered?v===q.answer?'correct':i===q.choice?'incorrect':'':'',answered?'disabled':'')).join('')}</div>
      ${answered?`<div class="answer-note" role="status"><h2>${yes?read?'Correct. Now pick the spelling.':records()[k].step>=2?'Remembered on another day':'Character unlocked':'Let’s practise that word again'}</h2>
        ${yes&&read?'':`<div>${jp(w)} · ${esc(w.meaning)}</div>${wordMedia(k,at().word)}`}
        ${yes&&!read?`<p>Next review · ${records()[k].due}</p>`:''}
        <div class="route-actions">${yes?action(read?'Check spelling':end?'Finish set':session?'Next character':'See where it’s used',read?'spell':'advance','','primary'):action('Review word','retry','','primary')}
        ${!yes&&session?action('Come back later','advance'):''}</div></div>`:''}
      </section>`;
  }
  function grade(k,correct,manual=false){
    const prev=records()[k],d=day();
    const step=correct&&!manual?prev?.step&&prev?.last===d?prev.step:Math.min((prev?.step||0)+1,6):0;
    records()[k]={manual,step,last:d,due:future(manual?7:days[step])};
  }
  function begin(keys){
    keys=keys.slice(0,5);
    if(!keys.length){toast('Choose a collection with characters first.');return;}
    bank().session={keys,at:0};choose(keys[0]);
  }
  function advance(){
    const a=at(),r=bank().session;
    if(!r||r.keys[r.at]!==a.current){a.q=null;return;}
    if(++r.at<r.keys.length){choose(r.keys[r.at]);return;}
    a.current=null;a.q=null;a.complete=r.keys;bank().session=null;
  }
  function view(){
    const a=at();
    if(a.current)return study();
    if(!a.complete)return hub();
    return `<div class="journey route-narrow kanji">${origin()}<section class="card k-browse"><h1>${a.complete.filter(known).length} / ${a.complete.length} unlocked</h1>
      <p>${a.complete.some(k=>!known(k))?'Characters you missed are ready to practise again.':'You’ll see these kanji in study when you know the whole group.'}</p>
      <div class="route-actions">${a.complete.map(k=>show(k,esc(k)+' · '+status(k))).join('')}</div>
      ${preferences()}<div class="route-actions k-study-buttons">${action('Kanji list','list')}${a.complete.some(k=>!known(k))?action('Retry missed','again','','primary'):action('Study more','batch','','primary')}</div></section></div>`;
  }

  function update(key,value){
    const a=at();
    if(key==='query')a.query=value.slice(0,120);
    if(key==='source'){a.source=Object.hasOwn(filterLabels,value)?value:'path';a.title='';}
    if(key==='level')a.level=safe(value,levels,'all');
    a.page=0;
    if(key==='query'){
      const hero=document.querySelector('#kanji-next');if(hero)hero.hidden=!!a.query;
      const el=document.querySelector('#kanji-grid');if(el)el.innerHTML=library();
    }else render();
  }
  function enter(){
    const S=get();
    if(S.tab!=='kanji')ui.kanjiFrom=S.tab;
    S.tab='kanji';ui.drawer=false;ui.popover=false;ui.modal=null;ui.kanjiPage=null;
    return at();
  }
  function listFrom(selected,title){
    const a=enter();
    a.set=selected;a.title=title;a.source='set';
    if(selected.length===1)choose(selected[0]);
  }
  function startPage(){
    if(!ui.kanjiPage&&bank().session)choose(bank().session.keys[bank().session.at]);
  }
  function answer(id){
    const a=at(),q=a.q,i=Number(id);
    if(!q||q.choice!==null||!Number.isInteger(i)||i<0||i>=q.options.length)return;
    q.choice=i;
    if(q.options[i]!==q.answer)grade(a.current,false);
    else if(q.step==='spell')grade(a.current,true);
  }
  function preference(mode){
    const b=bank();
    if(['kana','all','learned'].includes(mode))b.mode=mode;
    if(mode==='ruby')b.ruby=!b.ruby;
    get().course.kanji=false;
    save();render();
    const help=document.querySelector('.k-intro');if(help)help.open=true;
    if(ui.drawer)document.querySelector('[data-action="kanji-mode"][aria-pressed="true"]')?.focus();
  }
  async function handle(name,id=''){
    const S=get(),a=at(),k=a.current,q=a.q;
    stop();
    const parts=id.split('.'),character=decode(parts[0]),n=Number(parts[1]);
    if(name==='mode'||name==='ruby')return preference(name==='ruby'?name:id);
    if(name==='line'&&lineIndex.has(id))return listen([lineIndex.get(id)]);
    if(name==='jump'&&lineIndex.has(id)){
      const s=lineIndex.get(id);
      if(course.retired(s.islandId))return;
      await openLine(s);
      const line=document.querySelector('#example-'+id);
      if(line){line.classList.add('k-target');line.focus?.({preventScroll:true});line.scrollIntoView?.({block:'center'});}
      return;
    }
    if(name==='cue'&&Object.hasOwn(cues,character))return listen([{ttsText:cues[character],lang:'en-GB'}]);
    if(['speak','english'].includes(name)){
      const w=info(character)?.words[n];
      if(w)return listen([{ttsText:name==='english'?w.meaning:w.k,lang:name==='english'?'en-GB':'ja-JP'}]);
      return;
    }
    let scroll=true;
    switch(name){
      case 'open': enter();break;
      case 'missed':{
        const dest=enter();dest.level=safe(id,levels,'all');dest.source='missed';dest.title='From exam mistakes';break;
      }
      case 'text':listFrom(chars(id),'Kanji in this question');break;
      case 'codes':listFrom(chars(parts.map(decode).join('')),'Kanji in this word');break;
      case 'sentence':{
        const s=RIWalk.find(S,id);if(!s)return;
        listFrom(chars(s.ttsText),'Kanji in this line');break;
      }
      case 'island':{
        const u=course.lesson(id);if(!u)return;
        listFrom(chars(RI_BOOK.sentences.filter(x=>x.islandId===id).map(x=>x.ttsText).join('')),u.name);break;
      }
      case 'filter':a.source=id;a.level='all';a.title='';a.page=0;a.query='';break;
      case 'back':
        S.tab=ui.kanjiFrom||'course';if(!ui.kanjiFrom)S.course.view='map';ui.kanjiFrom=null;ui.kanjiPage=null;break;
      case 'list':a.current=null;a.complete=null;a.q=null;break;
      case 'page':a.page=Number(id);scroll=false;break;
      case 'view':choose(character);break;
      case 'word':choose(k,Number(id));break;
      case 'linepage':a.linePage=Number(id);scroll=false;break;
      case 'wordpage':a.wordPage=Number(id);scroll=false;break;
      case 'start':{
        const order=[...new Set([...sorted().filter(due),...fromMistakes('all').filter(x=>!known(x)),...sorted().filter(x=>!known(x))])];
        begin(order);break;
      }
      case 'batch':{
        const use=pool(),next=use.filter(x=>due(x)||!known(x));
        begin(next.length?next:use);break;
      }
      case 'continue':if(bank().session)choose(bank().session.keys[bank().session.at]);break;
      case 'known':if(k){grade(k,true,true);toast('Marked known. You can relearn this character at any time.');}break;
      case 'reset':if(k)grade(k,false);break;
      case 'check':if(k)question('read');break;
      case 'spell':if(q&&q.step==='read'&&q.options[q.choice]===q.answer)question('spell');break;
      case 'answer':answer(id);scroll=false;break;
      case 'advance':advance();break;
      case 'retry':a.q=null;break;
      case 'again':begin(a.complete.filter(x=>!known(x)));break;
      default:return;
    }
    save();render();
    if(scroll)window.scrollTo?.({top:0,behavior:'instant'});
    if(name==='answer')document.querySelector('.answer-note')?.scrollIntoView?.({block:'nearest'});
    if(name==='page'||name==='filter')document.querySelector('#kanji-grid')?.scrollIntoView?.({block:'start'});
    if(name==='linepage'||name==='wordpage')document.querySelector(name==='linepage'?'.k-example':'.k-row')?.scrollIntoView?.({block:'start'});
  }
  const lineButton=s=>s&&chars(s.ttsText).length?action('Kanji in this line','sentence',s.id):'';
  Object.assign(ui,{writing,kanjiToken:token,kanjiLine:sentence,kanjiLink:direct,kanjiIsland:islandButton,kanjiPrefs:preferences,kanjiBtn:lineButton});
  return {handle,clean,summary,view,update,preferences,writing,known,sentence,lineButton,startPage,info,segments,chars,sorted,spellingMode};
};

