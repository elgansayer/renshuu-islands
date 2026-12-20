'use strict';
window.createCourse = function createCourse({get,ui,all,allIslands,known,day,esc,kana,kanaMarkup,romaji,icon,save,render,toast,touch,stop,listen,study,reset,openBuilder}){
  const {levels,units,exams,syllabary}=RI_BOOK;
  const stage=['First conversations','Everyday plans','Connected stories','Opinions & inference'];
  const goals=['Catch names, times, prices and places in short exchanges.','Follow reasons, requests and changes of plan in everyday Japanese.','Follow a story, infer relationships and explain what changed.','Read between the lines in reports, notices and competing arguments.'];
  const lesson=id=>units.find(u=>u.id===id);
  const group=level=>units.filter(u=>u.level===level);
  const byUnit=new Map(units.map((u,i)=>[u.id,RI_BOOK.sentences.slice(15*i,15*i+15)]));
  const lines=u=>byUnit.get(u.id);
  const c=()=>get().course;
  const plain=v=>esc(c().kanji?v:RIReadingGuide(v));
  const count=(list,p)=>list.filter(p).length;
  const retired=id=>c().retired.includes(id);
  const covered=u=>!!c().passed[u.id]||retired(u.id);
  const heard=u=>count(lines(u),s=>get().progress.records[s.id]?.listens>0);
  const seen=s=>c().seen.includes(s.id)||known(s.id);
  const reached=u=>count(lines(u),seen);
  const dateOK=v=>typeof v==='string' && /^\d{4}-\d\d-\d\d$/.test(v)&&Number.isFinite(Date.parse(v))&&new Date(v).toISOString().slice(0,10)===v;
  const valid=(val,arr,fallback)=>arr.includes(val)?val:fallback;
  const uniq=(a,allowed)=>Array.isArray(a)?[...new Set(a.filter(x=>allowed.has(x)))]:[];
  const levelOf=x=>levels.includes(x)?x:'N5';
  const courseIds=new Set(units.map(x=>x.id));
  const coreIds=new Set(RI_BOOK.sentences.map(x=>x.id));
  const later=d=>{const t=new Date(day()+'T00:00:00Z');t.setUTCDate(t.getUTCDate()+d);return t.toISOString().slice(0,10);};
  const memory=id=>c().memory[id]??={};
  const reviewDue=u=>!retired(u.id)&&!!c().memory[u.id]?.due&&c().memory[u.id].due<=day();
  const atlas=makeAtlas({get,c,ui,esc,action,lines,group,lesson,reached,retired,skipButton:(...args)=>skipButton(...args),reviewDue,known,day,icon,kana,next,allIslands});
  const unitQuiz=type=>['unit','later','context','grammar-test'].includes(type);
  const stops=u=>u.story?[0,2,4,6,9,12,15]:[0,3,6,9,12,15];
  const lastPart=u=>stops(u).length-1;
  const segment=(u,p)=>lines(u).slice(stops(u)[p],stops(u)[p+1]);
  function targets(type,key){
    if(type==='later'){const u=lesson(key);return u?[...u.later,u.probe]:null;}
    if(type==='grammar-test'){const u=lesson(key);return u?[u.probe,u.reverse]:null;}
    if(type==='context')return lesson(key)?.context;
    if(type==='unit')return lesson(key)?.questions;
    if(type==='final')return exams[levelOf(key)].final;
    if(type==='start')return exams[levelOf(key)].start;
    return null;
  }
  function normalise(raw,ids){
    raw=raw&&typeof raw==='object'?raw:{};
    const level=levelOf(raw.level),u=lesson(raw.unit);
    const out={level,unit:u?.id||null,line:coreIds.has(raw.line)?raw.line:null,view:u&&raw.view==='lesson'?'lesson':'map',
      revision:4,part:u&&Number.isInteger(raw.part)&&raw.part>=0&&raw.part<=lastPart(u)?raw.part:0,grammar:uniq(raw.grammar,courseIds),memory:{},links:{},seen:uniq(raw.seen,coreIds),retired:uniq(raw.retired,ids),
      spoken:uniq(raw.spoken,courseIds),first:readFirst(raw.first),passed:{},scores:{},quiz:null,
      kanji:raw.kanji===true,kanaRows:uniq(raw.kanaRows,new Set(syllabary.map((_,i)=>i))),
      kanaRow:valid(raw.kanaRow,syllabary.map((_,i)=>i),0)};
    if(['kana','grammar','words'].includes(raw.view))out.view=raw.view;
    if(raw.links&&typeof raw.links==='object')for(const [id,unit] of Object.entries(raw.links))if(ids.has(id)&&id.startsWith('custom-')&&courseIds.has(unit))out.links[id]=unit;
    for(const id of courseIds){
      const d=raw.memory?.[id];
      if(!d)continue;
      const row=out.memory[id]={};
      for(const k of ['kept','active','needs','responded','said','spoken'])if(d[k]===true)row[k]=true;
      for(const k of ['due','date','last','retold','prompted','grammarDate'])if(dateOK(d[k]))row[k]=d[k];
      for(const k of ['retells','streak'])if(Number.isInteger(d[k]))row[k]=Math.min(1000,Math.max(0,d[k]));
    }
    for(const id of courseIds){
      const entry=raw.passed?.[id];
      if(dateOK(entry?.date)){
        out.passed[id]={date:entry.date,audio:entry.audio===true};
        out.memory[id]??={due:entry.date,date:entry.date};
      }
    }
    for(const l of levels){
      const s=raw.scores?.[l];
      if(dateOK(s?.date)&&Number.isInteger(s.correct)&&s.correct>=0&&s.correct<=6)
        out.scores[l]={date:s.date,correct:s.correct,independent:s.independent===true};
    }
    const q=raw.quiz;
    if(q&&((unitQuiz(q.type)&&courseIds.has(q.key)&&targets(q.type,q.key))||(['start','final'].includes(q.type)&&levels.includes(q.key)))){
      const quizType=q.type==='unit'&&raw.revision!==4&&lesson(q.key).story?'context':q.type;
      const qs=targets(quizType,q.key);
      if(Array.isArray(q.answers)&&q.answers.length<=qs.length&&q.answers.every(a=>a&&[0,1,2].includes(a.choice))){
        out.quiz={type:quizType,key:q.key,answers:q.answers.map(a=>({choice:a.choice,aided:a.aided===true})),hint:q.hint===true,
          feedback:!!q.answers.length&&q.feedback===true};
        if(raw.view==='quiz')out.view='quiz';
      }
    }
    return out;
  }
  function next(l=c().level){
    const list=group(l);
    const focus=list.find(u=>u.id===c().unit&&!covered(u));
    if(focus)return focus;
    return list.find(u=>!covered(u));
  }
  function reviews(){
    const prog=get().progress,today=day();
    return all().filter(s=>{
      const r=prog.records[s.id];
      return !retired(s.islandId)&&!r?.parked&&r?.nextReview&&r.nextReview<=today;
    }).sort((a,b)=>prog.records[a.id].nextReview.localeCompare(prog.records[b.id].nextReview));
  }
  function action(label,name,id='',cls='',attr=''){
    return `<button class="btn ${cls}" data-action="course-${name}" data-id="${esc(id)}" ${attr}>${label}</button>`;
  }
  function meter(n,total){
    return `<div class="meter" role="progressbar" aria-label="Progress" aria-valuenow="${n}" aria-valuemin="0" aria-valuemax="${total}"><span style="width:${100*n/total}%"></span></div>`;
  }
  function levelsBar(){
    return `<div class="levels" role="group" aria-label="Island levels">${levels.map((l,i)=>{
      const a=group(l),n=count(a,covered);
      return `<button data-action="course-level" class="level ${l===c().level?'active':''}" data-id="${l}" aria-pressed="${l===c().level}"><strong>${l}</strong><span>${stage[i]}</span>${meter(n,a.length)}<small>${n} / ${a.length}</small></button>`;
    }).join('')}</div>`;
  }
  function summary(){
    const l=c().level,u=next(l),done=count(units,x=>c().passed[x.id]),skipped=count(units,x=>retired(x.id)&&!c().passed[x.id]);
    return `<section class="course-summary card journey"><div class="section-kicker">N5 to N2 · Islands</div>
    <div class="route-flex"><h2>${done} ${done===1?'island':'islands'} passed · ${skipped} skipped</h2>${action('Island map','map','','primary')}</div>
    ${atlas.skillSummary()}${levelsBar()}<p>${count(RI_BOOK.sentences,s=>get().progress.records[s.id]?.listens>0).toLocaleString()} / ${RI_BOOK.sentences.length.toLocaleString()} lines heard · ${count(RI_BOOK.sentences,seen)} / ${RI_BOOK.sentences.length.toLocaleString()} lines covered · Personal replies · ${c().spoken.length}<br>Islands passed without listening text · ${count(units,x=>c().passed[x.id]?.audio)}</p>
    <p>${u?'Up next in '+l+' · '+esc(u.name):l+' islands covered'} · ${reviews().length} due for review</p>
    ${levels.map(k=>c().scores[k]?`<p>${k} checkpoint · ${c().scores[k].correct}/6 · ${c().scores[k].independent?'without listening text':'with listening text'} · ${c().scores[k].date}</p>`:'').join('')}
    ${firstScores()}<p class="muted">Passing both questions completes an island. Choosing “I know this” sets it aside. Neither changes your checked listening count.</p></section>`;
  }
  const skipButton=(u,compact=false)=>action(retired(u.id)?'Bring back':compact?'I know this':'I know this island','skip',u.id,'secondary',`aria-label="${retired(u.id)?'Bring back':'I know this island'} · ${esc(u.name)}"`);
  const themes=[
    ['Travelling by train','n5-rail','n4-rail','n3-rail','n2-rail'],
    ['On the trail','n5-hike','n4-hike','n3-hike','n2-trail'],
    ['At work','n5-work','n4-work','n3-work','n2-work'],
    ['Food and markets','n5-fruit','n4-lunch','n3-market','n2-market'],
    ['Life in town','n5-choice','n4-rooms','n3-opinion','n2-vacancy'],
    ['Getting help','n5-library','n4-neighbours','n3-library','n2-library'],
    ['Making plans','n5-plus-invite','n4-date','n3-friends','n2-plus-duty-1'],
    ['Exercise and routines','n5-clock','n4-gym','n3-gym','n2-plus-reflection-1'],
    ['Trips and detours','n5-trip','n4-inn','n3-wallet','n2-detour'],
    ['Events and tickets','n5-plus-hour','n4-gig','n3-festival','n2-plus-entry-1'],
    ['Getting to know a place','n5-hello','n4-festival','n3-garden','n2-water']
  ];
  function paths(){
    return `<details class="card route-fold"><summary>Follow a topic through all four levels</summary>
      <p>Stay with a familiar subject and try a harder conversation. Choose a level in any row. An undo symbol restores a skipped island.</p>
      ${themes.map(([title,...ids])=>`<div class="route-flex theme-row"><b>${title}</b><div class="route-actions">${ids.map(id=>{
        const u=lesson(id);
        return action((retired(id)?icon('undo',15):c().passed[id]?icon('check',15):'')+u.level,retired(id)?'skip':'open',id,'',`aria-label="${retired(id)?'Bring back ':''}${u.level} · ${esc(u.name)}" ${retired(id)?'title="Bring back"':''}`);
      }).join('')}</div></div>`).join('')}</details>`;
  }
  function concept(u){
    const [title,explain,index,vary]=u.focus,s=lines(u)[index];
    const hidden=c().grammar.includes(u.id);
    return `<details class="card route-fold"><summary>${hidden?'Grammar set aside':'Grammar'} · ${plain(u.grammar)}</summary><div class="route-flex"><h3>${esc(title)}</h3>${action(hidden?'Restore grammar':'I know this grammar','grammar-known',u.id)}</div><p>${plain(explain)}</p>
      ${displayText(kana(s),s.ttsText)}<p>${esc(s.english)}</p>
      <div class="route-actions">${action(icon('volume')+'Japanese','audio',s.id)}${ui.englishButton(s.id)}${action('Check the grammar','grammar-test',u.id)}</div>
      <h3>Change one detail</h3><p>${plain(vary)}</p></details>`;
  }
  function firstScores(){

    return `<details class="route-help"><summary>First attempts by skill</summary><p>Only your first answer to each course question counts here. Listening with text appears separately. Repeat the questions as often as you like.</p>
    ${levels.map(l=>{
      const rows=Object.entries(c().first).filter(([id])=>id.startsWith(l.toLowerCase()+'-')||id.startsWith(l+'-')).map(([,a])=>a);
      const band=group(l);
      return `<h3>${l}</h3><p>${band.filter(u=>c().memory[u.id]?.active).length} active in speech · ${band.filter(u=>c().memory[u.id]?.kept).length} retained · ${band.filter(u=>c().memory[u.id]?.needs&&!retired(u.id)).length} need practice</p><div class="route-actions">${['Language','Reading','Listening','With text'].map(kind=>{
        const items=rows.filter(a=>a.kind===kind);
        return items.length?`<p>${kind} · ${count(items,a=>a.correct)} / ${items.length}</p>`:'';
      }).join('')}</div>`;
    }).join('')}</details>`;
  }
  function firstKey(type,key,n){
    return type==='unit'?key+'-check-'+n:key+'-'+type+'-'+n;
  }
  function readFirst(source){
    const records={};
    function load(type,key,items){
      items.forEach((question,i)=>{
        const id=firstKey(type,key,i),row=source?.[id];
        if(typeof row?.correct!=='boolean'||!dateOK(row.date))return;
        const kind=question.kind==='Listening'&&row.kind==='With text'?'With text':question.kind;
        records[id]={correct:row.correct,kind,date:row.date};
      });
    }
    for(const u of units){load('unit',u.id,u.questions);load('later',u.id,targets('later',u.id));if(u.context)load('context',u.id,u.context);load('grammar-test',u.id,targets('grammar-test',u.id));}
    for(const l of levels)for(const type of ['start','final'])load(type,l,exams[l][type]);
    return records;
  }
  function map(){
    const l=c().level,i=levels.indexOf(l),list=group(l),u=next(),k=count(list,x=>c().passed[x.id]),s=count(list,x=>retired(x.id)&&!c().passed[x.id]),due=reviews();
    const away=list.filter(x=>retired(x.id));
    const pending=finished(c().quiz)?null:c().quiz;
    const practice=get().activity[day()]?.ids?.length||0;
    const vocab=RI_WORDS.filter(w=>w[0]===l).length;
    const listens=list.reduce((n,v)=>n+heard(v),0);
    return `<div class="journey">
      <header class="route-flex course-heading"><div><div class="eyebrow">Renshuu Islands · N5 to N2</div><h1>Your islands</h1></div>
      <div class="route-actions"><button class="btn" data-action="kanji-open">Learn kanji</button>${action('Find my level','start','N5')}${action(icon('plus')+'New island','build')}</div></header>
      ${ui.walkResume()}
      ${levelsBar()}
      <section class="card destination"><div>
      <div class="section-kicker">${l} · ${u?'Island '+u.number+' of '+list.length:'Checkpoint'}</div>
      <h2>${u?esc(u.name):'You’ve covered the '+l+' islands'}</h2>
      <p>${u?plain(u.description):'Try a new set of six questions in vocabulary, listening and reading.'}</p>
      <div class="route-actions">${u?action(reached(u)||c().unit===u.id?'Continue island':'Start island','open',u.id,'primary')+ui.walkLaunch(ui.firstFor(u),'Play from here')+skipButton(u):action('Take the checkpoint','final',l,'primary')+(i<3?action('Explore '+levels[i+1],'level',levels[i+1]):'')}</div></div>
      <div class="destination-art" aria-hidden="true">${RIArt.island(list[0].color,i)}</div></section>
      ${pending?`<div class="route-flex return-quiz"><span>In progress · ${unitQuiz(pending.type)?esc(lesson(pending.key).name):pending.type==='start'?'Find my level':pending.key+' checkpoint'}</span>${action('Resume check','resume')}</div>`:''}
      <div class="route-flex route-status"><div><span>${k} passed · ${s} skipped · ${list.length-k-s} to go</span><div class="heard-count">${listens.toLocaleString()} / ${(list.length*15).toLocaleString()} ${l} lines heard</div><div class="route-today" data-daily-count>${practice} / ${get().settings.dailyGoal} sentences today</div></div><div class="route-actions">${action('Kana guide · '+c().kanaRows.length+'/'+syllabary.length,'kana')}${due.length?action(icon('repeat')+(due.length===1?'Review 1 due sentence':'Review '+Math.min(5,due.length)+' of '+due.length+' due'),'review'):'<span class="muted">No reviews due</span>'}</div></div>
      ${daily(l)}
      <div class="route-actions atlas-links">${action('Grammar guide','grammar')}<button class="btn" data-action="wordlist-open">Vocabulary</button>${action('Sentence search','words')}<button class="btn" data-action="exam-home">Exam centre</button>${action('Try checkpoint','final',l)}</div>
      ${personal(l)}${paths()}
      <details class="card route-fold"><summary>Inside ${l} · ${list.length} islands · ${vocab.toLocaleString()} vocabulary entries</summary>
      <p>${(list.length*15).toLocaleString()} study lines, ${(list.length*4).toLocaleString()} comprehension prompts and ${list.length} grammar checks, plus five timed papers. Twelve story islands link the practice sets at this level.</p>
      <p>Try the examples, personalise one, then close the script and answer the follow-up. Return for the next review to see what stuck. You can skip familiar language at any time.</p>
      <p>These are independent study bands. Story continuations and pattern variations share familiar situations. The course measures practice and recall, and does not certify JLPT readiness.</p></details><section class="card route-list"><div class="route-intro"><h2>${l} · ${stage[i]}</h2><p>${goals[i]}</p></div>
      ${atlas.browser()}
      <div class="route-flex route-final"><div><h3>${l} checkpoint</h3><p>${c().scores[l]?'Latest result · '+c().scores[l].correct+'/6 on '+c().scores[l].date:'Six questions on new material'}</p></div>${action('Take the checkpoint','final',l)}</div></section>
      ${away.length?`<details class="card route-fold"><summary>Skipped islands · ${away.length}</summary>${away.map(x=>`<div class="route-flex retired-row"><b>${esc(x.name)}</b>${skipButton(x)}</div>`).join('')}</details>`:''}
      <details class="card route-fold"><summary>How to study with islands</summary>
      <p>Pick any level, or try three short questions per level to find a starting point. Two correct answers are enough to try the next band. You can change it at any time.</p>
      <p>Choose “Play from here” for continuous audio through N2. Switch between Listen, Repeat, Shadow and Recall as you go. The player skips islands and lines you set aside. Your listening bookmark is independent of your checks.</p>
      <p>Work in short groups of sentences. Read or listen, check the meaning, then try the same idea in two fresh situations. Answer both correctly to pass the island. You can read the listening text if needed. The result records that help.</p>
      <p>Use “I know this” to hide a whole island. Bring it back here. Individual lines you set aside remain in Progress. Use Review for older lines and ones you missed. Only listening checks on separate days can establish checked listening knowledge.</p>
      <p>These are practice bands. The short checkpoints cover a sample of skills and cannot predict an official JLPT result. For independent exam practice, use the <a target="_blank" rel="noopener" href="https://www.jlpt.jp/e/samples/sampleindex.html">official JLPT workbooks</a>. Try more voices and longer texts with <a target="_blank" rel="noopener" href="https://www.irodori.jpf.go.jp/en/">Irodori</a> and <a target="_blank" rel="noopener" href="https://tadoku.org/japanese/en/free-books-en/">NPO Tadoku’s graded books</a>.</p></details>
      </div>`;
  }


  function top(heading,caption){
    return `<div class="route-flex route-top">${action(icon('waves')+'Island map','map')}<span>${caption}</span></div><h1>${heading}</h1>`;
  }
  function displayText(reading,written){
    return `<div class="route-jp" lang="ja">${ui.writing(written,reading,c().kanji)}</div>`;
  }
  function spelling(){return action(c().kanji?'Use my writing setting':'Show all here','kanji','','secondary');}

  function daily(l){
    const due=units.filter(reviewDue).sort((a,b)=>c().memory[a.id].due.localeCompare(c().memory[b.id].due));
    const personal=units.find(x=>!retired(x.id)&&c().memory[x.id]?.spoken&&c().memory[x.id]?.retold<day()&&(!c().memory[x.id].active||c().memory[x.id].retells<2));
    const x=due[0]||personal;
    if(!x)return ui.dueWords?.(l)||'';
    const d=memory(x.id);
    return `<section class="card route-flex route-intro daily-route">
    <div><div class="section-kicker">${due.length?due.length+(due.length===1?' island review due':' island reviews due'):'Spoken recall'} · ${x.level}</div><h2>${esc(x.name)}</h2>
    <p>${!due.length?'Can you still say it without the script?':d.needs?'Go back to the example, then try again.':'Check the same idea in a different situation.'}</p></div>
    <div class="route-actions">${action('Continue learning',!due.length?'retell':d.needs?'open':'later',x.id,'primary')}
    ${d.needs?action('Try check','unit',x.id):''}</div></section>`;
  }
  function personal(l){
    const own=get().customIslands.filter(i=>i.level===l&&!retired(i.id));
    if(!own.length)return '';
    return `<details class="card route-fold" ${own.length<4?'open':''}><summary>My ${l} islands · ${own.length}</summary>${own.map(x=>{
      const root=lesson(c().links[x.id]);
      return `<div class="route-flex theme-row"><div><b>${esc(x.name)}</b>${root?`<p>From ${esc(root.name)}</p>`:''}</div><div class="route-actions"><button class="btn" data-action="choose-island" data-id="${x.id}">Practise</button>${ui.walkLaunch(ui.firstFor(x),'Player')}${skipButton(x)}</div></div>`;
    }).join('')}</details>`;
  }
  function retell(u){
    const d=memory(u.id),set=lines(u).filter(s=>!get().progress.records[s.id]?.parked);
    return `<div class="journey route-narrow">${top(esc(u.name),u.level+' · Spoken recall')}
    <section class="card task-card"><div class="section-kicker">Step 1 · From memory</div><h2>${plain(u.prompt)}</h2>
    <div class="route-actions"><button class="btn" data-action="record">${ui.recording?'Stop · '+ui.recordTime+'s':icon('mic')+'Record a reply'}</button><button class="btn" data-action="my-voice" ${!ui.recordUrl||ui.recordFor!=='retell-'+u.id||ui.recording?'disabled':''}>Play my reply</button></div>
    <p>Say two or three connected sentences out loud. Add one true detail. Use the prompt only if you get stuck.</p>
    <div class="route-actions">${action('Show examples','model')}${action('Return to lesson','open',u.id)}</div>
    ${ui.model?set.slice(0,3).map(s=>displayText(kana(s),s.ttsText)+`<p>${esc(s.english)}</p>${ui.englishButton(s.id)}`).join(''):''}</section>
    <section class="card task-card"><div class="section-kicker">Step 2 · A question back</div>
    <h2>Listen and answer in your own words</h2><div class="route-actions">${action(icon('volume')+'Hear the question','ask',u.id,'primary')}${action('Show question','show-ask')}</div>
    ${ui.showAsk?displayText(u.followKana,u.follow)+`<details class="route-help"><summary>English</summary><p>${esc(u.followEn)}</p>${action(icon('volume')+'Hear English','audio','follow-english')}</details>`:''}
    <p>How did it go? This is your own assessment. Using examples makes this a rehearsal. Your recording stays in this tab until you record another or reload.</p>
    <div class="route-actions">${action('Needed help','rating','help')}${action('Retold it','rating','said','',ui.model?'disabled':'')}${action('Also answered the follow-up','rating','both','',ui.model||!ui.showAsk&&!ui.heardAsk?'disabled':'')}</div>
    <p>${d.retells||0} days of independent retelling${d.active?' · Active':''}</p></section></div>`;
  }
  function pageLesson(){
    const u=lesson(c().unit),p=c().part,shown=segment(u,p),end=lastPart(u),a=stops(u),d=memory(u.id),title=u.story&&p<3?'pair':'group';
    return `<div class="journey route-narrow">${top(esc(u.name),u.level+' · Island '+u.number+' · '+atlas.evidence(u))}<p>${plain(u.description)}</p>
    <div class="route-actions study-choices">${ui.walkLaunch(ui.firstFor(u),'Play from here','primary')}${['shadow','recall','practice'].map((m,i)=>action(['Study','Recall cards','Practice'][i],'study',m)).join('')}${ui.kanjiIsland(u.id)}</div>
    ${concept(u)}${ui.relatedWords?.(u)||''}<div class="pair-tabs steps">${a.map((n,j)=>action(j===end?'Your turn':(n+1)+'–'+a[j+1],'part',String(j),j===p?'selected':'',`aria-pressed="${p===j}"`)).join('')}</div>
    <div class="route-flex pair-info"><span>${reached(u)} / 15 lines covered · ${heard(u)} heard</span><div class="route-actions">${p<end?action(icon('headphones')+'Play '+title,'audio','pair')+action(icon('volume')+'English '+title,'audio','english-pair')+spelling():action(icon('headphones')+'Play all 15','audio','whole')+action(icon('volume')+'English · all 15','audio','english-whole')}</div></div>
    ${p===end?`<section class="card task-card"><div class="section-kicker">Make it yours · Optional</div><h2>${plain(u.prompt)}</h2><p>Say two connected sentences from memory. Change a detail and try again.</p>
    <div class="route-actions">${action(c().spoken.includes(u.id)?icon('check')+'Reply practised':'I said my reply','speak',u.id)}${action('Retell & respond','retell',u.id)}${action('Build a follow-up island','build',u.id)}</div></section>
    <section class="card task-card"><h2>Can you follow a different situation?</h2><p>One reading question and one listening question. Use the written version if you need it.</p>${action('Check my understanding','unit',u.id,'primary')}</section>`:
    shown.map((s,j)=>{
      const parked=get().progress.records[s.id]?.parked,id=s.id;
      return `<section id="example-${esc(id)}" tabindex="-1" class="card task-card ${parked?'parked':''}"><div class="route-flex"><span class="section-kicker">Line ${a[p]+j+1} ${parked?'· Set aside':seen(s)?'· Covered':get().progress.records[id]?.listens?'· Heard':''}${!parked&&get().walk.id===id&&!get().walk.done?' · Audio bookmark':''}</span>
      <div class="route-actions">${parked?'':action(icon('volume',19)+'Japanese','audio',id)+ui.englishButton(id)+ui.walkLaunch(id,'Player')}${action(parked?'Bring back':'I know this','park',id,'secondary')}</div></div>
      ${parked?`<p>${esc(s.english)}</p>`:`${displayText(kana(s),s.ttsText)}${get().settings.romaji?`<p>${esc(romaji(s))}</p>`:''}
      <details class="route-help"><summary>Meaning & grammar</summary><p>${esc(s.english)}</p>${ui.kanjiBtn(s)}<p class="grammar">${plain(s.patternNote)}</p><div class="route-tokens">${s.tokens.map((t,i)=>`<span><b lang="ja">${ui.kanjiToken(s,i,c().kanji)}</b>${esc(t.meaning)}</span>`).join('')}</div></details>`}</section>`;
    }).join('')+
    `<div class="route-actions pair-actions">${action('I follow this · '+(p===end-1?'Your turn':'Next group'),'follow',u.id,'primary')}${action('Try the check now','unit',u.id)}${action('Check grammar','grammar-test',u.id)}${action('Retell & respond','retell',u.id)}</div>`}
    ${d.due?`<p>Next review · ${d.due} ${reviewDue(u)?action('Review now',d.needs?'unit':'later',u.id):''}</p>`:''}
    <div class="route-flex study-links"><div class="route-actions">${ui.walkLaunch(lines(u)[0].id,'Play from line 1')}${action('Personalise','build',u.id)}</div>${skipButton(u)}</div>
    ${get().customIslands.filter(x=>c().links[x.id]===u.id&&!retired(x.id)).map(x=>`<button class="btn" data-action="choose-island" data-id="${x.id}">Practise · ${esc(x.name)}</button>`).join('')}
    </div>`;
  }
  function challenge(){
    const q=c().quiz,qs=targets(q.type,q.key);
    const n=q.answers.length-(q.feedback?1:0);
    if(n===qs.length)return results(q);
    const item=qs[n],a=q.feedback?q.answers[n]:null,listenQ=item.kind==='Listening';
    const title=q.type==='grammar-test'?'Grammar practice':q.type==='later'?'Island review':unitQuiz(q.type)?esc(lesson(q.key).name):q.type==='start'?'Find my level · '+q.key:q.key+' checkpoint';
    if(!ui.courseOrder)ui.courseOrder=shuffleOptions();
    const choices=ui.courseOrder,textOn=!listenQ||q.hint||a;
    return `<div class="journey route-narrow">${top(title,item.kind+' · '+(n+1)+' of '+qs.length)}${meter(n,qs.length)}
    <section class="card task-card quiz-card">
    ${q.type==='start'&&n===0?'<p>Try three questions. Two correct answers bring up the next level. This won’t skip any islands.</p>':''}
    <div class="route-actions">${['later','grammar-test'].includes(q.type)&&item.kind==='Language'?'':action(icon('volume')+(ui.courseHeard?'Replay':'Listen'),'audio','question',listenQ?'primary':'secondary')}${!textOn?action('Show text instead','hint'):spelling()}</div>

    ${textOn?(item.written?displayText(item.reading,item.written):''):'<p>Listen first. Showing the text records a supported answer.</p>'}
    <h2>${esc(item.ask)}</h2>
    <div class="route-options ${item.kind==='Language'&&unitQuiz(q.type)?'jp-options':''}">${choices.map(index=>action(item.readings?ui.writing(item.options[index],item.readings[index],c().kanji):esc(item.options[index]),'answer',String(index),a?index===0?'correct':a.choice===index?'incorrect':'':'',a||(!textOn&&!ui.courseHeard)?'disabled':'')).join('')}</div>
    ${a?`<div role="status" class="answer-note"><h3>${a.choice===0?'Correct':'Answer · '+(item.readings?ui.writing(item.options[0],item.readings[0],c().kanji):esc(item.options[0]))}</h3><p>${esc(item.english)}</p>${item.english?action(icon('volume')+'Hear English','audio','review-english-'+(q.answers.length-1)):''}<p>${plain(item.why)}</p>
    ${ui.kanjiLink(item.written,'Study these kanji')}${action(n+1===qs.length?'See result':'Next question','advance','','primary')}</div>`:''}</section></div>`;
  }
  function shuffleOptions(){
    const a=[0,1,2];
    for(let j=2;j>0;j--){const i=Math.floor(Math.random()*(j+1));[a[i],a[j]]=[a[j],a[i]];}
    return a;
  }
  function results(q){
    const score=count(q.answers,a=>a.choice===0),total=q.answers.length,good=score===total,aided=q.answers.some(a=>a.aided);
    const l=unitQuiz(q.type)?lesson(q.key).level:q.key;
    const nextL=levels[levels.indexOf(l)+1],u=next(l);
    let title,copy,actions;
    if(q.type==='start'){
      const go=score>=2&&nextL;
      title=go?`${l} looks comfortable`:`Try ${l}`;
      copy=go?`Ready for three questions at ${nextL}? You can also start learning here.`:'This short sample suggests a starting point. Choose any island and adjust from there.';
      actions=(go?action('Try '+nextL,'start',nextL,'primary'):'')+action('Start '+l,'level',l,go?'':'primary');
    }else if(q.type==='grammar-test'){
      title=good?'Grammar check complete':'Try the pattern again';
      copy=good?'You distinguished the forms and recognised the meaning. A later review will test this in context.':'Go back to the formation notes, then try another example.';
      actions=action('Open island','open',q.key,'primary')+action('Grammar guide','grammar')+action('Retry','grammar-test',q.key);
    }else if(unitQuiz(q.type)){
      title=good?q.type==='later'?'Review complete':q.type==='context'?'Story complete':'Island passed':'Another pass will help';
      copy=good?(u?'Your next island is '+u.name+'.':'You’ve covered every island at '+l+'.'):'Go through the explanation below, then try the questions again.';
      actions=good?(u?action('Next island','open',u.id,'primary'):action('Try '+l+' checkpoint','final',l,'primary')):action('Try again',q.type,q.key,'primary')+action('Revisit the lesson','open',q.key);
      if(good)actions+=action('Retell from memory','retell',q.key)+action('Check the grammar','grammar-test',q.key);
      if(lesson(q.key).context&&q.type!=='context')actions+=action('Try the story challenge','context',q.key);
      const trail=themes.find(path=>path.includes(q.key)),related=trail&&lesson(trail[trail.indexOf(q.key)+1]);
      if(good&&related&&!covered(related))actions+=action('Same topic · '+related.level,'open',related.id);
      if(good&&aided)actions+=action('Try without text',q.type,q.key);
      if(q.type==='later'&&good)copy=memory(q.key).kept?'You understood this on separate days. Next review · '+memory(q.key).due+'.':'Try an independent check on another day to record retention.';
      if(q.type==='context'&&good)copy='You followed the story in a new situation. Your island score stays separate.';
    }else{
      title=score>=5?'Checkpoint reached':'Keep practising '+l;
      copy=score>=5?(nextL?'Try a new island at '+nextL+'.':'Try a longer article or recording and explain both sides of the argument.'):'Review the missed questions below and try the material again later.';
      actions=(score>=5&&nextL?action('Explore '+nextL,'level',nextL,'primary'):'')+action('Revisit '+l,'level',l)+action('Retry checkpoint','final',l);
    }
    const questions=targets(q.type,q.key);
    return `<div class="journey route-narrow">${top(title,l+' · '+score+' / '+total)}
    <section class="card task-card"><p>${esc(copy)}</p><p>${score} of ${total} correct · ${q.type==='grammar-test'?'Grammar and meaning':aided?'Used text for listening':'Listening without text'}</p>
    <div class="route-actions">${actions}</div></section>
    ${q.answers.map((a,n)=>`<details class="card route-fold" ${a.choice===0?'':'open'}><summary>${a.choice===0?'Correct':'Review'} · ${esc(questions[n].ask)}</summary>${displayText(questions[n].reading,questions[n].written)}<p>Answer · ${esc(questions[n].readings&&!c().kanji?questions[n].readings[0]:questions[n].options[0])}</p><p>${esc(questions[n].english)}</p>${questions[n].english?action(icon('volume')+'Hear English','audio','review-english-'+n):''}<p>${plain(questions[n].why)}</p></details>`).join('')}</div>`;
  }
  function kanaGuide(){
    const index=c().kanaRow,row=syllabary[index],done=c().kanaRows.includes(index);
    return `<div class="journey route-narrow">${top('Kana guide',c().kanaRows.length+' / '+syllabary.length+' rows familiar')}
    <label class="route-actions">Choose a group<select id="kana-select">${syllabary.map((g,j)=>`<option value="${j}" ${j===index?'selected':''}>${c().kanaRows.includes(j)?'✓ ':''}${esc(g.title)}</option>`).join('')}</select></label>
    <p>${esc(row.note)}</p><div class="route-actions">${action(ui.hideSounds?'Reveal readings':'Hide readings','mask')}</div>
    <div class="sound-grid">${row.pairs.map(([h,k,r,word,tts,meaning],i)=>`<button class="card" data-action="course-audio" data-id="kana${i}"><span class="route-jp" lang="ja">${esc(h)}　${esc(k)}</span><span>${ui.hideSounds?'':esc(r)}</span><b lang="ja">${icon('volume')} ${esc(word)}</b><span>${esc(meaning)}</span></button>`).join('')}</div>
    <div class="route-actions">${action(done?'Practise again':'I know this group','kana-known')}${index<syllabary.length-1?action('Next group','row',String(index+1),'primary'):action('Open N5','level','N5','primary')}</div></div>`;
  }


  function view(){
    if(['grammar','words'].includes(c().view))return atlas.reference();if(c().view==='retell'&&lesson(c().unit))return retell(lesson(c().unit));return c().view==='lesson'?pageLesson():c().view==='quiz'?challenge():c().view==='kana'?kanaGuide():map();
  }
  function clearQuizUI(){ui.courseOrder=null;ui.courseHeard=false;}
  function toggle(list,id){
    const n=list.indexOf(id);
    if(n<0)list.push(id);else list.splice(n,1);
  }
  function complete(q){
    const score=count(q.answers,a=>a.choice===0),independent=!q.answers.some(a=>a.aided),perfect=score===targets(q.type,q.key).length;
    if(q.type==='grammar-test'){
      const d=memory(q.key);
      if(!perfect){d.needs=true;d.due=day();d.kept=false;d.streak=0;}
      else{d.grammarDate=day();if(!d.due)d.due=later(1);}
    }
    if(['unit','later'].includes(q.type)){
      const d=memory(q.key);
      const delayed=q.type==='later'&&c().passed[q.key]?.audio&&d.date&&day()>d.date;
      if(perfect&&independent){
        if(delayed&&d.last!==day()){
          d.kept=true;d.streak=Math.min((d.streak||0)+1,5);
        }
        d.date||=day();d.last=day();d.needs=false;if(q.type==='later')d.grammarDate=day();
        d.due=later([1,3,7,14,30,60][d.streak||0]);
      }else{
        d.streak=0;d.kept=false;d.needs=true;d.due=perfect?later(1):day();
        d.date=null;
        const example=lines(lesson(q.key))[lesson(q.key).focus[2]];
        const rec=get().progress.records[example.id];
        if(!rec.parked)rec.nextReview=d.due;
      }
    }
    if(['unit','later'].includes(q.type)&&perfect){
      c().passed[q.key]={date:day(),audio:independent||!!c().passed[q.key]?.audio};
    }
    if(q.type==='final')c().scores[q.key]={date:day(),correct:score,independent};
  }
  async function sound(id){
    const q=c().quiz;
    if(id.startsWith('review-english-')&&q){
      const n=Number(id.slice('review-english-'.length));
      if(!Number.isInteger(n)||!q.answers[n]||(!finished(q)&&!(q.feedback&&n===q.answers.length-1)))return;
      const text=targets(q.type,q.key)[n]?.english;
      if(text)return listen([{ttsText:text,lang:'en-GB'}]);
      return;
    }
    if(id==='follow-english'&&c().view==='retell'&&ui.showAsk){
      const text=lesson(c().unit)?.followEn;
      if(text)return listen([{ttsText:text,lang:'en-GB'}]);
      return;
    }
    if((id==='english-pair'||id==='english-whole')&&c().view==='lesson'){
      const u=lesson(c().unit);
      const eligible=(id==='english-whole'?lines(u):segment(u,c().part)).filter(s=>!get().progress.records[s.id]?.parked);
      if(!eligible.length)return toast('These lines are set aside. Bring one back to listen.');
      return listen(eligible.map(s=>({ttsText:s.english,lang:'en-GB'})));
    }
    if(id==='question'&&q){
      const n=q.answers.length-(q.feedback?1:0);
      const item=targets(q.type,q.key)[n];if(!item||['later','grammar-test'].includes(q.type)&&item.kind==='Language')return;
      const ok=await listen([{ttsText:item.written}]);
      if(ok&&q===c().quiz&&n===q.answers.length&&!q.feedback&&c().view==='quiz'){
        ui.courseHeard=true;render();
      }
    }else if(id.startsWith('kana')){
      const tuple=syllabary[c().kanaRow].pairs[Number(id.slice(4))];
      if(tuple)await listen([{ttsText:tuple[4]}]);
    }else if(lesson(c().unit)){
      const list=lines(lesson(c().unit)),p=c().part;
      const playList=(id==='whole'?list:id==='pair'?segment(lesson(c().unit),p):list.filter(s=>s.id===id)).filter(s=>id===s.id||!get().progress.records[s.id]?.parked);
      if(!playList.length)toast('These lines are set aside. Bring one back to listen.');
      else{
        const key=c().unit;
        const complete=await listen(playList);
        if(key===c().unit&&c().view==='lesson'){
          if(complete&&coreIds.has(id))c().line=id;
          save();render();
        }
      }
    }
  }
  function finished(q){return q&&!q.feedback&&q.answers.length===targets(q.type,q.key).length;}
  async function handle(name,id){
    const S=get(),r=c(),q=r.quiz,u=lesson(r.unit);
    if(name==='audio')return sound(id);
    stop();
    let move=true;
    switch(name){
      case 'grammar':case 'words':
        S.tab='course';r.view=name;ui.filters=null;ui.lexQuery='';ui.lexPage=0;ui.lexLevel=r.level;break;
      case 'sample':{
        const sample=RI_BOOK.sentences.find(s=>s.id===id);
        if(sample)return listen([sample]);return;
      }
      case 'lex-drill':return study('review',id.split(',').filter(k=>coreIds.has(k)));
      case 'lex-page':ui.lexPage=Number(id);break;
      case 'clear-filter':ui.filters=null;move=false;break;
      case 'batch':case 'pick':case 'pick-page':case 'pick-all':case 'page':{
        atlas.pickPage(name,id);
        const results=document.querySelector('#atlas-results');
        if(results){results.innerHTML=atlas.list();if(name==='page')results.scrollIntoView?.({block:'start'});return;}
        move=false;break;
      }
      case 'undo-batch':case 'multi-skip':case 'multi-restore':{
        const ids=name==='undo-batch'?ui.lastSkipped||[]:[...atlas.filter().selected];
        const skip=name==='multi-skip',changed=ids.filter(key=>courseIds.has(key)&&retired(key)!==skip);
        const set=new Set(r.retired);
        for(const key of changed)skip?set.add(key):set.delete(key);
        r.retired=[...set];ui.lastSkipped=skip?changed:null;
        if(q&&set.has(q.key))r.quiz=null;
        if(set.has(S.activeIslandId))reset(next()?.id||allIslands().find(x=>!set.has(x.id))?.id||'saved');
        ui.recallQueue=[];ui.practice=null;ui.recallAt=0;
        atlas.filter().selected.clear();atlas.filter().bulk=false;
        toast(changed.length+(skip?' islands set aside.':' islands restored.'));move=false;break;
      }
      case 'grammar-known':if(lesson(id))toggle(r.grammar,id);move=false;break;
      case 'retell':{
        const target=lesson(id);if(!target)return;
        if(S.activeIslandId!==id)reset(id);r.unit=id;r.level=target.level;S.tab='course';
        if(r.part>lastPart(target))r.part=0;
        r.view='retell';ui.model=ui.showAsk=ui.heardAsk=false;break;
      }
      case 'model':ui.model=true;move=false;break;
      case 'show-ask':ui.showAsk=true;move=false;break;
      case 'ask':{
        const ok=await listen([{ttsText:u.follow}]);
        if(ok&&r.unit===u.id&&r.view==='retell'){ui.heardAsk=true;render();}
        return;
      }
      case 'rating':{
        if(!u||r.view!=='retell'||!['both','help','said'].includes(id)||id!=='help'&&ui.model||id==='both'&&!ui.showAsk&&!ui.heardAsk)return;
        const d=memory(u.id);
        d.spoken=true;
        if(id!=='help'){
          if(d.retold!==day()){
            if(d.retold&&d.retells)d.active=true;
            d.retells=(d.retells||0)+1;
          }
          if(id==='both')d.responded=true;
          if(!r.spoken.includes(u.id))r.spoken.push(u.id);
        }else{d.active=false;d.responded=false;d.retells=0;}
        d.retold=day();r.view='map';
        toast(id==='help'?'Try the retelling again tomorrow.':'Speaking saved as a self-assessment.');break;
      }
      case 'level':case 'map':
        if(name==='level')r.level=levelOf(id);ui.filters=null;
        if(finished(q))r.quiz=null;
        r.view='map';S.tab='course';break;
      case 'open':{
        const target=lesson(id);
        if(!target)return;
        r.level=target.level;
        if(r.unit!==id||retired(id)){
          r.line=null;
          if(retired(id))toggle(r.retired,id);
          const first=lines(target).findIndex(s=>!seen(s));
          r.part=first===-1?0:stops(target).findIndex(n=>n>first)-1;
        }
        if(finished(q))r.quiz=null;
        r.unit=id;r.view='lesson';S.tab='course';
        if(S.activeIslandId!==id)reset(id);
        if(S.settings.levelFilter!=='all'&&S.settings.levelFilter!==target.level)S.settings.levelFilter='all';
        S.settings.deckFocus='learning';ui.stage=S.settings.listeningStage=1;
        break;
      }
      case 'follow':
        if(!u||r.part>=lastPart(u))return;
        for(const s of segment(u,r.part)){
          const rec=S.progress.records[s.id];
          if(rec.parked)continue;
          if(!r.seen.includes(s.id))r.seen.push(s.id);
          rec.lastSeen=day();
          if(!rec.nextReview){
            const due=new Date(day()+'T00:00:00Z');due.setUTCDate(due.getUTCDate()+1);
            rec.nextReview=due.toISOString().slice(0,10);
          }
          touch('input',s.id);
        }
        r.line=null;r.part++;break;
      case 'part':r.line=null;if(u&&stops(u)[Number(id)]!==undefined)r.part=Number(id);break;
      case 'speak':if(u){toggle(r.spoken,u.id);const d=memory(u.id);if(!d.retells){d.spoken=r.spoken.includes(u.id);d.retold=day();}move=false;}break;
      case 'kanji':r.kanji=!r.kanji;move=false;break;
      case 'park':{
        if(!coreIds.has(id))return;
        const restore=S.progress.records[id]?.parked;
        S.progress=RIProgress.mark(S.progress,id,restore?'restore':'easy',day());
        if(!restore)S.comprehension[id]=Math.max(2,S.comprehension[id]||0);
        ui.practice=null;ui.recallQueue=[];ui.recallAt=0;ui.index=0;
        move=false;break;
      }
      case 'skip':{
        const item=allIslands().find(x=>x.id===id&&id!=='saved');
        if(!item)return;
        toggle(r.retired,id);
        if(q&&unitQuiz(q.type)&&q.key===id)r.quiz=null;
        if(S.tab==='course'){move=r.view==='lesson';if(r.view!=='grammar')r.view='map';}
        else{if(!lesson(id))ui.hub=item.track;move=false;}
        ui.recallQueue=[];ui.recallAt=0;ui.practice=null;ui.index=0;
        if(S.activeIslandId===id&&retired(id))reset(next()?.id||allIslands().find(x=>!retired(x.id))?.id||'saved');
        toast(retired(id)?'Island skipped. Find it under Skipped islands.':'Island brought back with your progress.');
        break;
      }
      case 'start':case 'final':case 'unit':case 'later':case 'context':case 'grammar-test':
        if(unitQuiz(name)?!courseIds.has(id)||!targets(name,id):!levels.includes(id))return;
        clearQuizUI();
        r.quiz={type:name,key:id,answers:[],feedback:false,hint:false};r.view='quiz';S.tab='course';break;
      case 'resume':if(q){r.view='quiz';clearQuizUI();}break;
      case 'hint':if(q)q.hint=true;move=false;break;
      case 'answer':{
        if(!q||q.feedback||![0,1,2].includes(Number(id)))return;
        const item=targets(q.type,q.key)[q.answers.length];
        if(!item||(item.kind==='Listening'&&!q.hint&&!ui.courseHeard))return;
        const key=firstKey(q.type,q.key,q.answers.length);
        r.first[key]||={date:day(),kind:item.kind==='Listening'&&q.hint?'With text':item.kind,correct:Number(id)===0};
        q.answers.push({choice:Number(id),aided:item.kind==='Listening'&&q.hint});
        q.feedback=true;
        if(q.answers.length===targets(q.type,q.key).length)complete(q);
        move=false;break;
      }
      case 'advance':if(!q?.feedback)return;q.hint=false;q.feedback=false;clearQuizUI();break;
      case 'review':return study('review',reviews().slice(0,5).map(s=>s.id));
      case 'study':if(u)return study(id,[],0,lines(u).find(s=>s.id===ui.firstFor(u)));return;
      case 'build':return openBuilder(lesson(id)?lines(lesson(id)).slice(0,3).map(s=>s.english+' | '+kana(s)).join('\n'):'',id);
      case 'kana':r.view='kana';break;
      case 'row':if(syllabary[Number(id)])r.kanaRow=Number(id);break;
      case 'kana-known':toggle(r.kanaRows,r.kanaRow);move=false;break;
      case 'mask':ui.hideSounds=!ui.hideSounds;move=false;break;
      default:return;
    }
    ui.popover=false;ui.modal=null;save();render();
    if(name==='skip'&&!retired(id)){
      const section=document.querySelector('.retired-row')?.closest('details');
      if(section)section.open=true;
    }
    if(name==='grammar-known'&&r.view==='lesson'){const fold=document.querySelector('.route-fold');if(fold)fold.open=true;}
    if(move)window.scrollTo?.({top:0,behavior:'instant'});
    if(name==='answer')document.querySelector('.answer-note')?.scrollIntoView?.({block:'nearest'});
  }
  return {atlas,next,partAt:(u,i)=>Math.max(0,stops(u).findIndex(n=>n>i)-1),startAt:(u,p)=>stops(u)[p]===15?0:stops(u)[p]||0,suggest:atlas.suggest,normalise,view,summary,handle,retired,skipButton,lesson,clearQuizUI,reviewIds:()=>reviews().map(s=>s.id)};

};
