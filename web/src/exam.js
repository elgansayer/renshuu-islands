'use strict';
window.createExam = function({get,ui,esc,day,listen,stop,save,render,toast,icon,shuffle,course}){
  const levels=RI_BOOK.levels,skills=['Vocabulary','Grammar','Reading','Listening'];
  const times={N5:[20,40,30],N4:[25,55,35],N3:[30,70,40],N2:[105,50]};
  const subtitles=['Names, times and everyday requests','Plans, reasons and short messages','Connected arguments and changing plans','Inference, register and complex reports'];
  const state=()=>get().exams;
  const paper=r=>RI_PAPERS[r.level][r.form];
  const question=(r,i=r.at)=>paper(r)[r.ids[i]];
  const types=['practice','timed','diagnostic','review'];
  const labels={practice:'Practice',timed:'Timed mock',diagnostic:'Diagnostic',review:'Mistake review'};
  const section=(r,k)=>r.mode!=='timed'?0:k==='Listening'?times[r.level].length-1:r.level==='N2'||k==='Vocabulary'?0:1;
  const currentSection=r=>section(r,question(r).kind);
  const sectionTitle=(l,n)=>(l==='N2'?['Language & reading','Listening']:['Vocabulary','Grammar & reading','Listening'])[n];
  const bounds=r=>r.ids.map((_,i)=>i).filter(i=>section(r,question(r,i).kind)===currentSection(r));
  const int=(x,n)=>Number.isInteger(x)&&x>=0&&x<n;
  const clean=(a,n)=>Array.isArray(a)?[...new Set(a.filter(x=>int(x,n)))]:[];
  function sanitise(raw){
    const out={level:levels.includes(raw?.level)?raw.level:'N5',history:[],active:null};
    const run=(s,done)=>{
      if(!s||!levels.includes(s.level)||!int(s.form,5)||!types.includes(s.mode))return null;
      const n=paper(s).length, ids=clean(s.ids,n);
      if(!ids.length||!int(s.at,ids.length)||!Array.isArray(s.answers))return null;
      if(s.mode==='timed'&&(ids.length!==n||ids.some((x,i)=>x!==i)))return null;
      const r={mode:s.mode,form:s.form,level:s.level,ids,at:s.at,flag:clean(s.flag,ids.length),
        date:/^\d{4}-\d\d-\d\d$/.test(s.date)?s.date:day(),played:clean(s.played,ids.length),
        revealed:clean(s.revealed,ids.length),pause:!!s.pause,answers:[],order:[]};
      ids.forEach((_,i)=>{
        const len=question(r,i).options.length, order=clean(s.order?.[i],len);
        r.answers.push(int(s.answers[i],len)?s.answers[i]:-1);
        if(!done)r.order.push(order.length===len?order:shuffle([...Array(len).keys()]));
      });
      if(r.mode==='timed'&&!done&&!r.pause){
        const max=Date.now()+times[r.level][currentSection(r)]*60000;
        r.until=Number.isFinite(s.until)?Math.min(max,s.until):Date.now();
      }
      if(!done&&r.mode!=='timed')r.pause=false;
      if(done)delete r.order;
      return r;
    };
    out.active=run(raw?.active,false);
    if(Array.isArray(raw?.history))out.history=raw.history.slice(0,80).map(h=>run(h,true)).filter(Boolean);
    return out;
  }
  function pick(level,n,mode,filter){
    const e=state(),items=RI_PAPERS[level][n];
    let ids=items.map((_,i)=>i);
    if(mode==='diagnostic'){
      // Sample every domain. Rotate away from seen material and weight the weakest skill.
      const old=e.history.filter(h=>h.level===level&&h.mode==='diagnostic');
      const weak=old[0]?weakest(old[0]):null;
      const done=new Set(old.filter(h=>h.form===n).flatMap(h=>h.ids));
      ids=skills.flatMap(k=>shuffle(ids.filter(i=>items[i].kind===k)).sort((a,b)=>Number(done.has(a))-Number(done.has(b))).slice(0,k===weak?5:weak? k==='Grammar'?3:2:3));
    }else if(mode==='review')ids=filter;
    else if(filter)ids=ids.filter(i=>items[i].kind===filter);
    if(!ids.length)return;
    const r={level,form:n,ids,mode,at:0,order:ids.map(i=>shuffle(items[i].options.map((_,j)=>j))),answers:ids.map(()=>-1),flag:[],revealed:[],played:[],date:day()};
    if(mode==='timed')r.until=Date.now()+times[level][0]*60000;
    e.active=r;
    ui.examHome=false;ui.examResult=null;ui.examConfirm=false;ui.examWarning='';
  }
  function score(r,kind){
    const indexes=r.ids.map((_,i)=>i).filter(i=>!kind||question(r,i).kind===kind);
    const yes=indexes.filter(i=>r.answers[i]===0).length;
    return {yes,n:indexes.length,ratio:indexes.length?yes/indexes.length:null};
  }
  function weakest(r){
    return skills.filter(k=>score(r,k).n).sort((a,b)=>score(r,a).ratio-score(r,b).ratio)[0];
  }
  function finish(r){
    const e=state();
    const {order,until,...entry}=r;
    e.history.unshift({...entry,date:day()});e.history.length=Math.min(80,e.history.length);
    e.active=null;ui.examHome=false;ui.examResult=0;ui.examAll=false;ui.examConfirm=false;
  }
  function advanceSection(r){
    const last=bounds(r).at(-1);
    ui.examConfirm=false;
    if(last===r.ids.length-1)return finish(r);
    r.at=last+1;r.pause=true;r.until=null;
  }
  const btn=(label,name,id='',cls='',attrs='')=>`<button type="button" class="btn ${cls}" data-action="exam-${name}" data-id="${esc(id)}" ${attrs}>${label}</button>`;
  // Keep the tested spelling distinct from the other characters in its sentence.
  const testsKanji=q=>['Kanji reading','Spelling','Word formation'].includes(q.type);
  const han=text=>[...new Set(text.match(/\p{Script=Han}/gu)||[])].join('');
  const target=q=>['Kanji reading','Paraphrase'].includes(q.type)?han(q.passage.match(/【([^】]+)】/u)?.[1]||''):testsKanji(q)?han(q.options[0]):'';
  const context=q=>han(q.options[0]+q.passage+(['Reading','Listening'].includes(q.kind)?q.ask:''));
  function priority(items){
    const direct=han(items.map(target).join(''));
    const others=han(items.map(context).join(''));
    return {direct,others:[...others].filter(x=>!direct.includes(x)).join('')};
  }
  function missedKanji(level='all'){
    const e=state(),misses=[];
    for(const l of levels){
      if(level!=='all'&&l!==level)continue;
      const runs=e.history.filter(r=>r.level===l).slice(0,5);
      if(e.active?.level===l&&e.active.mode!=='timed')runs.unshift(e.active);
      const seen=new Set();
      for(const r of runs)r.ids.forEach((id,i)=>{
        const key=r.form+'.'+id;
        // A submitted blank isn't evidence about a character. A successful
        // retry supersedes that question's earlier error.
        if(r.answers[i]<0||seen.has(key))return;
        seen.add(key);
        if(r.answers[i]>0)misses.push(question(r,i));
      });
    }
    const {direct,others}=priority(misses);
    return direct+others;
  }
  function studyLinks(chars,label){
    if(!chars||state().active?.mode==='timed')return '';
    const list=[...chars],chunks=Math.ceil(list.length/200);
    return Array.from({length:chunks},(_,i)=>{
      const group=list.slice(i*200,i*200+200).join('');
      return '<button type="button" class="btn" data-action="kanji-text" data-id="'+esc(group)+'">'+esc(label)+(chunks>1?' · Set '+(i+1):'')+'</button>';
    }).join('');
  }
  // Use the supplied kana when a gloss gives an explicit reading, then speak
  // each language in its own voice without giving any listening credit.
  function explanation(q){
    const source=q.why.replace(/[\p{Script=Han}ぁ-んァ-ヶー]+（([ぁ-んァ-ヶー]+)）/gu,'$1');
    const chunks=source.split(/([\p{Script=Han}ぁ-んァ-ヶー、。？！「」々・〜（）　]+)/u);
    return chunks.map(t=>t.trim()).filter(t=>/[\p{L}\p{N}]/u.test(t)).map(ttsText=>({
      ttsText,lang:/[\p{Script=Han}ぁ-んァ-ヶ]/u.test(ttsText)?'ja-JP':'en-GB'
    }));
  }
  function explainButton(i){
    return state().active?.mode==='timed'?'':btn('Hear explanation','explain',i);
  }
  function questionLink(q){
    const tested=target(q);
    return studyLinks(tested||context(q),tested?'Study '+tested:'Study kanji in this question');
  }
  function kanjiReview(r){
    const misses=r.ids.flatMap((_,i)=>r.answers[i]>0?[question(r,i)]:[]);
    const {direct,others}=priority(misses);
    if((!direct&&!others)||state().active?.mode==='timed')return '';
    return '<section class="card task-card"><h2>Kanji from missed questions</h2>'+
      (direct?'<p>Start with the characters the questions tested directly.</p><div class="exam-jp" lang="ja">'+esc([...direct].slice(0,12).join(' '))+([...direct].length>12?' …':'')+'</div>':'')+
      (others?'<p>Check which characters you recognise from the surrounding text.</p>':'')+
      '<div class="route-actions">'+studyLinks(direct,'Study tested kanji · '+[...direct].length)+studyLinks(others,'Review in context · '+[...others].length)+'</div></section>';
  }
  function refresh(move=true){
    save();render();
    if(move)window.scrollTo?.({top:0,behavior:'instant'});
  }
  function time(r){
    const s=Math.max(0,Math.ceil((r.until-Date.now())/1000));
    return Math.floor(s/60)+':'+('0'+s%60).slice(-2);
  }
  function elapsed(){
    const r=state()?.active;
    if(!r||r.mode!=='timed'||r.pause||r.until>Date.now())return false;
    if(get().tab==='exams')stop();
    advanceSection(r);save();
    if(get().tab==='exams'){render();toast('Time is up. Your answers have been saved.');}
    return true;
  }
  setInterval(()=>{
    const r=state()?.active;
    if(!r||r.mode!=='timed'||r.pause||elapsed())return;
    const el=document.querySelector('#exam-clock');if(el)el.textContent=time(r);
  },500);
  const card=r=>`${r.level} · ${labels[r.mode]} · Paper ${r.form+1}`;
  function summary(){
    const e=state();
    if(!e)return '';
    return `<section class="card route-fold journey"><div class="route-flex"><h2>Exam history</h2>${btn('Exam centre','home')}</div>
    ${e.active?`<p>${card(e.active)} · In progress</p>`:''}
    ${e.history.length?history(e.history.slice(0,4)):'<p>Try a short diagnostic to find your weakest skill.</p>'}</section>`;
  }
  function history(entries){
    return entries.map((h,i)=>`<div class="route-flex theme-row"><div><b>${card(h)}</b><p>${h.date} · ${score(h).yes} / ${h.ids.length} correct</p></div>${btn('View results','history',i)}</div>`).join('');
  }
  function home(){
    const e=state(),l=e.level,minutes=times[l].reduce((a,b)=>a+b),r=e.active;
    return `<div class="journey"><header class="route-flex course-heading"><div><div class="eyebrow">JLPT practice · N5 to N2</div><h1>Exam centre</h1></div>
    ${!r?btn('Quick diagnostic','diagnostic','','primary'):btn('Resume '+r.level,'resume','','primary')}</header>
    <div class="levels">${levels.map((k,i)=>`<button class="level ${k===l?'active':''}" data-action="exam-level" data-id="${k}" aria-pressed="${k===l}"><strong>${k}</strong><small>${times[k].reduce((a,b)=>a+b)} min</small><span>${subtitles[i]}</span></button>`).join('')}</div>
    ${r?`<section class="card task-card"><h2>${card(r)}</h2><p>${r.answers.filter(a=>a>=0).length} of ${r.ids.length} answered${r.mode==='timed'&&!r.pause?' · Timer continues even if you leave this page.':''}</p>
    <div class="route-actions">${btn('Resume','resume','','primary')}${ui.discard?btn('Discard this attempt','discard','','danger')+btn('Keep attempt','keep'):btn('End attempt','warn')}</div></section>`:''}
    <section class="card task-card"><h2>${l} · ${RI_PAPERS[l][0].length} questions · ${minutes} minutes</h2>
    <p>${times[l].map((t,i)=>sectionTitle(l,i)+' '+t+' min').join(' · ')}</p>
    <p>Even <a href="https://www.jlpt.jp/e/guideline/pdf/n5_e_revised.pdf" target="_blank" rel="noopener">JLPT N5</a> tests how to read kanji and choose a word’s spelling. Exam papers keep the original Japanese even when you study with kana.</p>
    <p>Practice gives immediate feedback. For kanji questions, answer before using read-aloud help. In a timed mock, you get one play per listening question and results at the end. Submit each section before taking a break.</p>
    ${r?.mode!=='timed'&&missedKanji(l)?`<div class="route-actions"><button type="button" class="btn" data-action="kanji-missed" data-id="${l}">Study kanji from recent ${l} mistakes</button></div>`:''}
    <details class="route-help"><summary>How the papers work</summary><p>These independent papers use Japanese choices, generated variations of shared question patterns and your selected speech voice. Listening is self-paced within its time limit. Some formats use text in place of pictures. You may see familiar material across forms, practice and diagnostics. Check your Japanese audio before starting.</p>
    <p>Results show raw accuracy. Official JLPT scores use scaling and separate passing requirements. Compare your progress with the <a href="https://www.jlpt.jp/e/samples/sampleindex.html" target="_blank" rel="noopener">official practice workbooks and recordings</a>.</p></details>
    <div class="route-actions">${btn(icon('volume')+'Check audio','test')}${!r?btn('Practise one skill','drills'):''}</div>
    ${ui.drills&&!r?`<p>Choose a section from Paper 1 for untimed practice.</p><div class="route-actions">${skills.map(k=>btn(k,'drill',k)).join('')}</div>`:''}
    </section>
    <section class="card route-list">${RI_PAPERS[l].map((items,n)=>{
      const done=e.history.filter(h=>h.level===l&&h.form===n);
      const mock=done.find(h=>h.mode==='timed');
      return `<div class="route-flex route-intro theme-row"><div><h2>Paper ${n+1}</h2><p>${mock?'Last timed result · '+score(mock).yes+' / '+mock.ids.length:done.length?'Previously practised':'No previous attempt'}</p></div>
      ${r?'':`<div class="route-actions">${btn('Practice','practice',n)}${btn('Timed mock','preview',n,'secondary')}</div>`}</div>`;
    }).join('')}</section>
    ${e.history.length?`<details class="card route-fold"><summary>Attempt history · ${e.history.length}</summary>${history(e.history)}</details>`:''}</div>`;
  }
  function preview(n){
    const l=state().level;
    return `<div class="journey route-narrow">${btn('Exam centre','home')}<section class="card task-card"><div class="section-kicker">${l} · Paper ${n+1}</div><h1>Ready for the timed mock?</h1>
    <p>${times[l].map((t,i)=>sectionTitle(l,i)+' '+t+' min').join(' · ')}</p>
    <p>Each clock keeps running if you leave. You can review and change answers within a section. Listening plays once per question. A failed clip can be retried. Unanswered questions count as incorrect.</p><p>Use the button below to check that you hear Japanese clearly.</p>
    <div class="route-actions">${btn(icon('volume')+'Check audio','test')}${btn('Start '+times[l][0]+' minute section','timed',n,'primary')}</div></section></div>`;
  }
  function results(r){
    const {yes,n}=score(r),weak=weakest(r);
    const errors=r.ids.map((_,i)=>i).filter(i=>r.answers[i]!==0);
    const data=errors.map(i=>question(r,i)).filter(q=>q.kind===weak);
    const links=course.suggest(r.level,data.map(q=>q.passage+' '+q.options[0]).join(' '),weak);
    return `<div class="journey route-narrow"><div class="route-flex">${btn('Exam centre','home')}<span>${r.date}</span></div>
    <section class="card task-card"><div class="section-kicker">${card(r)}</div><h1>${yes} / ${n} correct</h1>
    <p>${r.answers.filter(x=>x===-1).length} unanswered${r.revealed.length?' · '+r.revealed.length+' with help':''} · Raw practice results only. JLPT scores use a different scale.</p>
    ${r.mode==='diagnostic'?`<p>${yes/n>=.84&&skills.every(k=>score(r,k).ratio>=.5)?'Your answers suggest trying '+(levels[levels.indexOf(r.level)+1]||'a full N2 mock')+'.':yes/n<.5?'Start with '+(levels[levels.indexOf(r.level)-1]||'N5')+' foundations, then try this level again.':'Stay with '+r.level+' and practise your weakest skill first.'} This short sample only suggests a starting point.</p>`:''}
    ${skills.map(k=>{const t=score(r,k);return t.n?`<div class="exam-skill"><b>${k}</b><div class="meter"><span style="width:${100*t.ratio}%"></span></div><span>${t.yes} / ${t.n}</span></div>`:'';}).join('')}</section>
    ${kanjiReview(r)}
    ${errors.length?`<section class="card task-card"><h2>Focus on ${weak.toLowerCase()}</h2><p>${esc([...new Set(data.map(q=>q.type))].join(' · '))}</p>
    <div class="route-actions">${state().active?'':btn('Retry '+errors.length+' missed','retry',ui.examResult,'primary')}
    ${links.map(u=>`<button class="btn" data-action="course-open" data-id="${u.id}">${esc(u.name)}</button>`).join('')}</div></section>`:
    '<p>Try a different form to check how well this carries over to new questions.</p>'}
    <div class="route-flex"><h2>Review answers</h2>${errors.length?btn(ui.examAll?'Missed only':'All questions','all'):''}</div>
    ${r.ids.map((_,i)=>{
      if(errors.length&&!ui.examAll&&r.answers[i]===0)return '';
      const q=question(r,i);
      return `<details class="card route-fold"><summary>${i+1} · ${esc(q.type)} · ${r.answers[i]===0?'Correct':r.answers[i]<0?'Unanswered':'Review'}</summary>
      <div class="exam-jp" lang="ja">${esc(q.passage)}<br>${esc(q.ask)}</div>
      ${btn(q.kind==='Listening'?'Listen again':'Read aloud','replay',i)}
      ${r.answers[i]>0?`<p>Your answer · <span lang="ja">${esc(q.options[r.answers[i]])}</span></p>`:''}
      <b lang="ja" class="exam-jp">${esc(q.options[0])}</b><p>${esc(q.why)}</p><div class="route-actions">${explainButton(i)}${questionLink(q)}</div></details>`;
    }).join('')}</div>`;
  }

  function running(r){
    const i=r.at,q=question(r),timed=r.mode==='timed',a=r.answers[i],heard=r.played.includes(i),
      audio=q.kind==='Listening',assessed=testsKanji(q)&&a===-1,help=!timed&&(r.revealed.includes(i)||a!==-1),
      range=bounds(r),first=range[0],last=range.at(-1),sectionIndex=currentSection(r),
      close=last===r.ids.length-1?'Finish paper':'Submit section';
    const title=timed?sectionTitle(r.level,sectionIndex):labels[r.mode];
    if(r.pause)return `<div class="journey route-narrow"><section class="card task-card"><div class="section-kicker">${card(r)} · Break</div><h1>Next up · ${title}</h1>
      <p>Take a break. Your next timer starts when you’re ready.</p><div class="route-actions">${audio?btn('Check audio','test'):''}${btn('Start '+times[r.level][sectionIndex]+' minutes','continue','','primary')}</div></section></div>`;
    return `<div class="journey route-narrow">
    <div class="route-flex exam-top">${btn('Exam centre','home')}<b>${r.level} · ${title} · ${i+1-first} / ${range.length}</b>${timed?`<strong id="exam-clock" role="timer">${time(r)}</strong>`:''}</div>
    <div class="meter"><span style="width:${100*range.filter(j=>r.answers[j]>=0).length/range.length}%"></span></div>
    <section class="card task-card">
    <div class="route-flex"><div class="section-kicker">${i+1} · ${esc(q.type)}</div>${btn(r.flag.includes(i)?'Flagged':'Flag','flag','',r.flag.includes(i)?'selected':'')}</div>
    ${audio?`<div class="route-actions">${btn(icon('volume')+(heard?timed?'Played once':'Replay':'Listen'),'listen','','primary',heard&&timed||ui.examPlaying?'disabled':'')}
      ${!timed&&!help?btn('Show script','reveal'):''}</div>`:''}
    ${ui.examWarning?`<p role="alert">${esc(ui.examWarning)}</p>`:''}
    ${!timed&&assessed?'<p>Choose your answer first. You can hear the word and study the kanji afterwards.</p>':''}
    ${!audio&&!timed&&!assessed?`<div class="route-actions">${btn(icon('volume')+'Read aloud','read')}${btn('Hear options','options')}</div>`:''}
    ${audio&&!timed?btn('Hear options','options'):''}
    ${!audio||help?`<div class="exam-jp" lang="ja">${esc(q.passage)}</div>`:''}
    <div class="exam-jp" lang="ja"><strong>${esc(q.ask)}</strong></div>
    ${!timed&&!assessed&&q.kana&&(!audio||help)?`<details class="route-help"><summary>Kana</summary><div lang="ja" class="exam-jp">${esc(q.kana)}</div></details>`:''}
    ${audio&&timed?'<p>Listen once. You can change your answer until the end of this section.</p>':''}
    <div class="route-options exam-options">${r.order[i].map((k,j)=>btn(`<span>${j+1}</span><span lang="ja">${esc(q.options[k])}</span>`,'answer',k,
      !timed&&a>=0?k===0?'correct':a===k?'incorrect':'':a===k?'selected':'',
      `aria-pressed="${k===a}" ${(!timed&&a!==-1||audio&&!heard&&!help)?'disabled':''}`)).join('')}</div>
    ${!timed&&a>=0?`<div class="answer-note" role="status"><h3>${a===0?'Correct':'Answer · '+esc(q.options[0])}</h3><p>${esc(q.why)}</p><div class="route-actions">${explainButton(i)}${questionLink(q)}</div></div>`:''}
    </section>
    <div class="route-flex">${i>first?btn('Previous','go',i-1):'<span></span>'}${i<last?btn('Next question','go',i+1,'primary'):btn(close,'confirm','','primary')}</div>
    ${ui.examConfirm?`<section class="card task-card" role="alert"><h2>${close}?</h2>
    <p>${range.filter(j=>r.answers[j]===-1).length} unanswered · ${range.filter(j=>r.flag.includes(j)).length} flagged. Submitted answers are final.</p><div class="route-actions">${btn('Keep working','keep')}${btn(close+' now','submit','','primary')}</div></section>`:''}
    <details class="card route-fold"><summary>Question list · ${range.filter(j=>r.answers[j]<0).length} unanswered</summary>
    <div class="route-actions">${range.map(j=>btn((j+1)+(r.flag.includes(j)?' ⚑':'')+(r.answers[j]>=0?' ✓':''),'go',j,j===i?'selected':'')).join('')}</div>
    ${btn(close,'confirm')}</details></div>`;
  }
  function view(){
    const e=state();
    if(Number.isInteger(ui.examResult)&&e.history[ui.examResult])return results(e.history[ui.examResult]);
    if(e.active&&!ui.examHome)return running(e.active);
    if(int(ui.examPreview,5)&&!e.active)return preview(ui.examPreview);
    return home();
  }
  const script=q=>q.spoken||q.passage+'。'+q.ask;
  async function handle(name,id){
    const e=state(),r=e.active,n=Number(id);
    if(elapsed())return;
    const changed=get().tab!=='exams';
    if(changed){get().tab='exams';e.level=get().course.level;}
    if(name==='listen'&&ui.examPlaying)return;
    stop();ui.examPlaying=false;ui.examWarning='';ui.examTurn=(ui.examTurn||0)+1;
    if(name==='explain'){
      if(r?.mode==='timed')return;
      const past=Number.isInteger(ui.examResult)?e.history[ui.examResult]:null;
      if(past&&int(n,past.ids.length))return listen(explanation(question(past,n)));
      if(!past&&r&&!ui.examHome&&r.at===n&&r.answers[n]>=0)return listen(explanation(question(r)));
      return;
    }
    if(['read','options'].includes(name)){
      if(!r||r.mode==='timed'||r.pause)return;
      const q=question(r),i=r.at;
      if(testsKanji(q)&&r.answers[i]===-1)return;
      const texts=name==='options'?r.order[i].map((k,j)=>(j+1)+'番。'+q.options[k]):[q.passage,q.ask];
      const ok=await listen(texts.filter(Boolean).map(ttsText=>({ttsText:ttsText.replaceAll('（　）','、かっこ、')})));
      if(ok&&r===e.active&&r.at===i&&r.answers[i]===-1&&!r.revealed.includes(i)&&q.kind!=='Listening'){
        r.revealed.push(i);save();
      }
      return;
    }
    if(['listen','test','replay'].includes(name)){
      const i=r?.at,turn=ui.examTurn;
      if(name==='listen'&&(!r||r.pause||question(r).kind!=='Listening'||r.mode==='timed'&&r.played.includes(i)))return;
      const q=name==='test'?null:name==='listen'?question(r):question(e.history[ui.examResult],n);
      ui.examPlaying=true;
      const ok=await listen([{ttsText:q?script(q):'音が聞こえますか。これから試験を始めます。'}]);
      if(turn!==ui.examTurn)return;
      ui.examPlaying=false;
      if(!ok){ui.examWarning='Audio did not finish. Check your Japanese voice in Settings and try again.';toast(ui.examWarning);}
      else if(name==='listen'&&r===e.active&&r.at===i&&!r.played.includes(i))r.played.push(i);
      if(name==='listen'&&get().tab==='exams')refresh(false);
      return;
    }
    const current=!!r&&!r.pause;
    let move=true;
    switch(name){
      case 'home':ui.examHome=true;ui.examResult=null;ui.examPreview=null;ui.discard=false;ui.examConfirm=false;break;
      case 'level':if(levels.includes(id))e.level=id;move=false;break;
      case 'warn':ui.discard=true;move=false;break;
      case 'discard':if(ui.discard)e.active=null;ui.discard=false;break;
      case 'resume':ui.examHome=false;ui.examResult=null;ui.discard=false;break;
      case 'preview':if(!r&&int(n,5))ui.examPreview=n;break;
      case 'practice':case 'timed':if(!r&&int(n,5))pick(e.level,n,name);ui.examPreview=null;break;
      case 'drills':ui.drills=!ui.drills;move=false;break;
      case 'drill':if(!r&&skills.includes(id))pick(e.level,0,'practice',id);break;
      case 'diagnostic':if(!r)pick(e.level,e.history.filter(h=>h.level===e.level&&h.mode==='diagnostic').length%5,'diagnostic');break;
      case 'history':if(e.history[n]){ui.examResult=n;ui.examAll=false;}break;
      case 'retry':{
        const h=e.history[n];if(!h||r)return;
        pick(h.level,h.form,'review',h.ids.filter((_,i)=>h.answers[i]!==0));break;
      }
      case 'all':ui.examAll=!ui.examAll;move=false;break;
      case 'continue':if(!r?.pause)return;r.pause=false;r.until=Date.now()+60000*times[r.level][currentSection(r)];break;
      case 'go':if(!current||!bounds(r).includes(n))return;r.at=n;ui.examConfirm=false;break;
      case 'reveal':if(!current||r.mode==='timed'||question(r).kind!=='Listening')return;if(!r.revealed.includes(r.at))r.revealed.push(r.at);move=false;break;
      case 'answer':
        if(!current||!int(n,question(r).options.length)||r.mode!=='timed'&&r.answers[r.at]>=0||
          question(r).kind==='Listening'&&!r.played.includes(r.at)&&!r.revealed.includes(r.at))return;
        r.answers[r.at]=n;move=false;break;
      case 'flag':if(!current)return;r.flag=r.flag.includes(r.at)?r.flag.filter(j=>j!==r.at):r.flag.concat(r.at);move=false;break;
      case 'confirm':if(!current)return;ui.examConfirm=true;move=false;break;
      case 'keep':ui.examConfirm=false;ui.discard=false;move=false;break;
      case 'submit':if(!current||!ui.examConfirm)return;advanceSection(r);break;
      default:return;
    }
    refresh(move);
    if(name==='confirm')document.querySelector('[role="alert"]')?.scrollIntoView?.({block:'center'});
    if(name==='answer'&&r.mode!=='timed')document.querySelector('.answer-note')?.scrollIntoView?.({block:'nearest'});
  }
  return {view,summary,handle,sanitise,elapsed,missedKanji};
};

