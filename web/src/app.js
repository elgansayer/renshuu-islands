(() => {
  'use strict';
  const D = window.RI_DATA, A = window.RIArt;
  const $ = (s) => document.querySelector(s);
  const esc = (s = '') => String(s).replace(/[&<>"']/g, c => ({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
  const icon = (n, z = 19) => A.icon(n, z);
  const HAN = /\p{Script=Han}/u;
  const KANA = /^[\p{Script=Hiragana}\p{Script=Katakana}ー・。、！？?!…\s]+$/u;
  const KEY = 'renshuu-islands-v1';
  const defaults = { activeIslandId:'routine', tab:'shadow', settings:{spacing:true,romaji:false,autoAudio:true,dark:true,fontSize:44,speed:0.9,shadowReps:3,shadowGap:2500,handsFreeGap:3000,handsFreeJpReps:1,listeningStage:1,practiceRound:'2',dailyGoal:2,deckFocus:'learning',levelFilter:'all',sessionSize:'2',inputOnly:false,keepScreenOn:false,provider:'browser',browserVoiceURI:'',geminiVoice:'Kore',aivisUrl:'http://127.0.0.1:10101',aivisSpeaker:'',voicevoxUrl:'http://127.0.0.1:50021',voicevoxSpeaker:'1',azureRegion:'japaneast',azureVoice:'ja-JP-NanamiNeural',openaiModel:'gpt-4o-mini-tts',openaiVoice:'coral',elevenVoiceId:''},comprehension:{},speaking:{},favorites:[],passes:{},mnemonics:{},vocabMissed:{},customIslands:[],customSentences:[],activity:{},progress:{},storyProgress:{},savedAt:null };
  let S = structuredClone(defaults), storageOK = true, persistenceReady = false, storedRaw = null, recoveryRaw = null;
  try { storedRaw=localStorage.getItem(KEY);const v=JSON.parse(storedRaw||'null');if(v){if(v.version!==1)throw new Error('Unsupported saved version');S={...S,...v,settings:{...S.settings,...v.settings}};} } catch {storageOK=false;recoveryRaw=storedRaw;}
  // Credentials intentionally live only in memory and never enter a backup.
  const secrets = {};
  for(const k of ['geminiKey','azureKey','openaiKey','elevenKey']) delete S.settings[k];
  let ui = {index:0,word:null,focus:false,peek:false,modal:null,drawer:false,popover:false,stage:S.settings.listeningStage,recallMode:'cards',recallAt:0,recallQueue:[],reveal:false,hint:false,grades:[],practice:null,pattern:'matrix',verb:0,mask:false,unmasked:new Set(),step:0,monologue:0,storySpan:2,storyEnglish:false,hub:'personal',search:'',vocabAt:0,vocabCovered:true,coachText:'',coachResults:[],chat:[],chatBusy:false,chatMode:false,recording:false,recordKind:null,recordTime:0,recordUrl:null,recordFor:null,busy:false,localSpeakers:[],cacheCount:null,cacheBytes:null};
  let run = null, runKind = '', audioStatus = 'Ready to listen', toastTimer, recorder=null, recordStream=null, recordInterval=null, recordSeconds=0, recordAudio=null, recognition=null, transcriptBuffer='', practiceSequence=0;
  const app = $('#app'), overlay = $('#overlay');
  const engine = new RIEngine({getSettings:()=>({...S.settings,...secrets}),onStatus: (message) => { audioStatus = HAN.test(message)?'Audio status updated':message; const el=$('#audio-status'); if(el) el.textContent=audioStatus; }});
  let background = null, wakeLock = null, wakeRequest = false, wakeMessage = '', backgroundKind = '', preparedIds = [];
  background = new RIBackgroundPlayer({
    engine, getSettings:()=>({...S.settings,...secrets}),
    onState:()=>{syncBackgroundUI();syncWakeLock();syncWalkTransport();},
    onCue:cue=>{if(cue?.kind==='recall')playerStatus(cue.lang?.startsWith('en')?'Listen to the English prompt':'Listen to the Japanese answer');else if(cue?.sentenceId)playerStatus('Prepared listening · follow the meaning');},
    onHeard:cue=>{
      if(cue?.kind==='walk')return heardWalk(cue);
      if(!cue?.sentenceId||cue.lang?.startsWith('en')||!learningIds().has(cue.sentenceId))return;
      S.passes[cue.sentenceId]=(S.passes[cue.sentenceId]||0)+1;
      S.progress=RIProgress.recordListen(S.progress,cue.sentenceId,day());touch('input',cue.sentenceId);
    }
  });
  const all = () => [...D.sentences,...S.customSentences];
  const storySentenceId=(story,index)=>'story-'+story.id+'-'+index;
  const learningIds=()=>new Set([...all().map(s=>s.id),...D.monologues.flatMap(story=>story.lines.map((_,index)=>storySentenceId(story,index)))]);
  const allIslands = () => [...S.customIslands,...D.islands,{id:'saved',name:'My collection',kana:'わたしの コレクション',description:'Useful sentences you have made your own.',icon:'star',color:'#e2bc7b',track:'personal',level:'Mixed'}];
  const island = () => allIslands().find(x=>x.id===S.activeIslandId)||D.islands[0];
  const byIsland=new Map();
  for(const s of D.sentences){if(!byIsland.has(s.islandId))byIsland.set(s.islandId,[]);byIsland.get(s.islandId).push(s);}
  const deck = () => S.activeIslandId==='saved'?all().filter(s=>S.favorites.includes(s.id)):[...(byIsland.get(S.activeIslandId)||[]),...S.customSentences.filter(s=>s.islandId===S.activeIslandId)];
  const known = id => RIProgress.status(S.progress,id).known;
  const studyDeck = () => deck().filter(s=>(S.settings.deckFocus==='all'||!course.retired(s.islandId))&&(S.settings.levelFilter==='all'||s.level===S.settings.levelFilter)&&(S.settings.deckFocus==='all'||!S.progress.records?.[s.id]?.parked)&&(S.settings.deckFocus!=='review'||RIProgress.due(S.progress,s.id,day())));
  const currentDeck = () => S.tab==='shadow' && ui.stage===3 ? deck().filter(s=>known(s.id)) : studyDeck();
  const current = () => currentDeck()[Math.min(ui.index,Math.max(0,currentDeck().length-1))];
  const kana = s => s.tokens.map(t=>t.kana).join(S.settings.spacing?' ':'')+(s.end||s.ttsText?.match(/[？！!?]$/)?.[0]||'。');
  const kanaMarkup = text => S.settings.spacing ? text.split(/\s+/).map(w=>`<span class="kana-word">${esc(w)}</span>`).join(' ') : esc(text.replace(/\s+/g,''));
  const romaji = s => s.tokens.map(t=>t.romaji).join(' ');
  const day = () => { const d=new Date(); return `${d.getFullYear()}-${String(d.getMonth()+1).padStart(2,'0')}-${String(d.getDate()).padStart(2,'0')}`; };
  const save = () => {
    if(recoveryRaw!==null){storageOK=false;refreshSaveStatus();return;}
    if(persistenceReady) S.progress.resume=checkpoint();
    const timestamp=new Date().toISOString();
    try {localStorage.setItem(KEY,JSON.stringify({...S,progress:RIProgress.compact(S.progress,S.comprehension),savedAt:timestamp,version:1}));S.savedAt=timestamp;storageOK=true;}
    catch{storageOK=false;}
    refreshSaveStatus();
  };
  const touch = (kind,id) => {const d=day(); S.activity[d]||={shadow:0,recall:0,practice:0,input:0,ids:[]};S.activity[d][kind]=(S.activity[d][kind]||0)+1;if(!S.activity[d].ids.includes(id))S.activity[d].ids.push(id);save();refreshDailyProgress();};
  const toast = msg => {const t=$('#toast'); t.textContent=HAN.test(msg)?'Please check your input and try again.':msg;t.classList.add('visible');clearTimeout(toastTimer);toastTimer=setTimeout(()=>t.classList.remove('visible'),5000);};
  const score = (type,list=deck()) => list.length?Math.round(list.reduce((a,s)=>a+Math.min(3,S[type][s.id]||0),0)/(list.length*3)*100):0;
  const shuffle = a => {a=[...a];for(let i=a.length-1;i>0;i--){const j=Math.floor(Math.random()*(i+1));[a[i],a[j]]=[a[j],a[i]];}return a;};
  const btn = (label,action,opts='')=>`<button class="btn" data-action="${action}" ${opts}>${label}</button>`;
  const select = (key,values,value=S.settings[key])=>`<select data-setting="${key}" aria-label="${esc(key.replace(/([A-Z])/g,' $1'))}">${values.map(v=>{const [val,label]=Array.isArray(v)?v:[v,v];return `<option value="${esc(val)}" ${String(val)===String(value)?'selected':''}>${esc(label)}</option>`;}).join('')}</select>`;
  const field=(label,html)=>`<label class="field"><span>${label}</span>${html}</label>`;
  const delay = (ms,signal) => new Promise(resolve=>{if(signal?.aborted)return resolve(false);const id=setTimeout(()=>{signal?.removeEventListener('abort',abort);resolve(true);},ms);function abort(){clearTimeout(id);resolve(false);}signal?.addEventListener('abort',abort,{once:true});});
  function stopRun(){run?.abort();run=null;runKind='';engine.stop();if(background?.state.status==='preparing')background.stop();else background?.pause();if(recordAudio){recordAudio.pause();recordAudio=null;}updateTransport();syncWakeLock();}
  function updateTransport(){const courseStop=document.querySelector('#course-stop');if(courseStop)courseStop.hidden=runKind!=='course';document.querySelectorAll('[data-action="shadow-start"]').forEach(b=>{b.innerHTML=icon(runKind==='shadow'?'pause':'play',22)+(runKind==='shadow'?'Pause practice':S.settings.inputOnly?'Start listening':S.settings.shadowGap===0?'Shadow with the voice':'Listen & repeat');b.setAttribute('aria-pressed',String(runKind==='shadow'));});document.querySelectorAll('[data-action="handsfree-start"]').forEach(b=>b.innerHTML=icon(runKind==='handsfree'?'pause':'play')+(runKind==='handsfree'?'Pause audio recall':'Start audio recall'));document.querySelectorAll('[data-action="pattern-play"]').forEach(b=>b.innerHTML=icon(runKind==='pattern'?'pause':'play')+(runKind==='pattern'?'Stop playing':ui.pattern==='monologues'?'Listen to this passage':'Shadow this set'));document.body.classList.toggle('playing',!!run||background?.state.status==='playing');syncWakeLock();}
  function playerStatus(text,percentage=0){const el=$('#player-status');if(el)el.textContent=text;const bar=$('#loop-progress');if(bar)bar.style.width=`${Math.max(0,Math.min(100,percentage))}%`;}
  async function pauseGap(ms,signal,label='Your turn'){
    const start=Date.now(),deadline=start+ms;
    while(!signal.aborted){const remaining=Math.max(0,deadline-Date.now());if(!document.hidden)playerStatus(`${label} · ${(remaining/1000).toFixed(1)}s`,ms?(ms-remaining)/ms*100:100);if(!remaining||!await delay(Math.min(150,remaining),signal))break;}
  }
  async function play(text,options={}){try{return await engine.speak(text,{speed:S.settings.speed,...options});}catch(e){toast(e.message||'Audio is unavailable in this browser. Try another voice in Settings.');return {completed:false};}}
  async function single(text,lang='ja-JP'){stopRun();await play(text,{lang});}
  function resetIsland(id){stopRun();stopRecording();S.activeIslandId=id;ui.index=0;ui.word=null;ui.peek=false;ui.recallQueue=[];ui.recallAt=0;ui.grades=[];ui.reveal=false;ui.hint=false;ui.practice=null;ui.popover=false;ui.vocabAt=0;}
  function setIsland(id){
    if(!allIslands().some(i=>i.id===id))return;
    if(['course','exams','walk','islands','kanji'].includes(S.tab))S.tab='shadow';
    if(!all().some(s=>(id==='saved'?S.favorites.includes(s.id):s.islandId===id)&&s.level===S.settings.levelFilter))S.settings.levelFilter='all';
    resetIsland(id);save();render();
  }
  function openBuilder(seed='',parent=''){ui.builderParent=parent;
    ui.builderSeed=seed;ui.modal='builder';ui.popover=false;ui.drawer=false;renderOverlay();
  }
  async function listenCourse(list){
    stopRun();
    const control=new AbortController();run=control;runKind='course';updateTransport();
    try{
      for(const item of list){
        const lang=item.lang==='en-GB'?'en-GB':'ja-JP';
        const result=await play(item.ttsText,{signal:control.signal,lang});
        if(!result?.completed||control.signal.aborted)return false;
        if(item.id&&lang==='ja-JP'){
          S.passes[item.id]=(S.passes[item.id]||0)+1;
          const first=!S.progress.records[item.id]?.nextReview;
          S.progress=RIProgress.recordListen(S.progress,item.id,day());
          if(first)S.progress.records[item.id].nextReview=tomorrow();
          touch('input',item.id);
        }
      }
      return true;
    }finally{if(run===control){run=null;runKind='';updateTransport();}}
  }
  ui.englishButton=(id,label='English')=>`<button class="btn" data-action="listen-english" data-id="${esc(id)}">${icon('volume',17)}${esc(label)}</button>`;
  async function hearEnglish(id){
    const s=RIWalk.find(S,id);
    if(!s?.english)return;
    if(S.tab==='exams'||S.tab==='course'&&S.course.view==='quiz')return;
    if(S.tab==='practice'&&ui.practice&&!ui.practice.answered&&['meaning','listening'].includes(ui.practice.mode))return;
    if(S.tab==='course')return listenCourse([{ttsText:s.english,lang:'en-GB'}]);
    stopRun();stopRecording();
    if(S.tab==='walk'){
      // A tap in the speaking gap refers to the line still on screen.
      if(trail?.ids[ui.walkVisible]?.id===id&&S.walk.id!==id){walkPoint(ui.walkVisible);save();}
      ui.walkFailed=false;render();
    }
    await play(s.english,{lang:'en-GB'});
  }
  // Long walks use the normal speech engine, with one bookmark across islands.
  let trail=null, preparedWalk=null;
  function syncWalkTransport(){
    if(!background||backgroundKind!=='walk'||S.tab!=='walk'||runKind==='walk')return;
    const playing=background.state.status==='playing';
    const btn=document.querySelector('[data-action="walk-toggle"]');
    if(btn&&btn.getAttribute?.('aria-pressed')!==String(playing)){
      btn.setAttribute('aria-pressed',String(playing));
      btn.innerHTML=icon(playing?'pause':'play',22)+(playing?'Pause':S.walk.done?'Play again':background.state.status==='paused'?'Resume track':'Play');
    }
  }
  function forgetTrack(){
    if(backgroundKind==='walk'||S.tab==='walk'){
      preparedWalk=null;backgroundKind='';preparedIds=[];
      if(background.state.status!=='idle')background.clear();
    }
  }
  function walkPoint(at){
    const s=trail.ids[at];if(!s)return;
    const meta=trail.meta.get(s.islandId), u=meta.u;
    if(S.activeIslandId!==u.id){
      S.activeIslandId=u.id;ui.word=null;ui.peek=false;ui.vocabAt=0;
      ui.practice=null;ui.recallAt=0;ui.recallQueue=[];ui.grades=[];ui.reveal=false;
    }
    trail.at=at;S.walk.id=s.id;S.walk.done=false;
    ui.index=at-meta.first;
    if(course.lesson(u.id)){
      const index=meta.lines.indexOf(s);
      S.course.level=u.level;S.course.unit=u.id;S.course.line=s.id;S.course.part=course.partAt(u,index);
      S.course.view='lesson';
    }
  }
  function walkLoad(from=S.walk.id){
    const done=from===S.walk.id&&S.walk.done;
    trail=RIWalk.path(S,from);
    if(trail.at>=0){
      walkPoint(trail.at);
      S.walk.done=done&&trail.at===trail.ids.length-1;
    }else if(trail.ids.length){
      walkPoint(trail.ids.length-1);S.walk.done=true;
    }else{S.walk.id=from||null;S.walk.done=false;}
  }
  function firstFor(u){
    if(!u)return null;
    const a=byIsland.get(u.id)||S.customSentences.filter(s=>s.islandId===u.id);
    const pos=u.id===S.course.unit&&course.lesson(u.id)?course.startAt(u,S.course.part):0;
    const cursor=a.findIndex(s=>s.id===S.course.line);
    if(cursor>=0&&u.id===S.course.unit&&course.lesson(u.id)&&course.partAt(u,cursor)===S.course.part&&!S.progress.records[a[cursor].id]?.parked)return a[cursor].id;
    return a.slice(pos).find(s=>!S.progress.records[s.id]?.parked)?.id||a.find(s=>!S.progress.records[s.id]?.parked)?.id||a[0]?.id;
  }
  function walkLaunch(sid,caption='Play from here',style=''){
    if(!sid)return '';
    const line=RIWalk.find(S,sid),unit=course.lesson(line?.islandId);
    const label=unit?caption+' · '+unit.name+' · Line '+((byIsland.get(unit.id)||[]).indexOf(line)+1):caption;
    return `<button class="btn ${style}" data-action="walk-start" aria-label="${esc(label)}" data-id="${esc(sid)}">${icon('headphones',18)}${caption}</button>`;
  }
  function walkResume(){

    const s=RIWalk.find(S,S.walk.id);
    if(!s)return '';
    const u=allIslands().find(x=>x.id===s.islandId);
    const title=S.walk.done?'End of playlist':course.retired(u.id)||S.progress.records[s.id]?.parked?'Continue past skipped material':`${u.level} · ${esc(u.name)} · Line ${(byIsland.get(u.id)||S.customSentences.filter(x=>x.islandId===u.id)).indexOf(s)+1}`;
    return `<div class="walk-resume route-flex"><span>${icon('headphones')} ${title}</span>
      <button class="btn" data-action="${S.walk.done?'walk-open':'walk-resume'}">${S.walk.done?'Open player':'Resume audio'}</button></div>`;
  }
  function studyStrip(s){
    if(!s)return '';
    const u=course.lesson(s.islandId),w=S.walk;
    return `<div class="course-strip"><span>${icon('waves')}${esc(allIslands().find(i=>i.id===s.islandId)?.name||'My island')}</span>
      ${u?`<button class="btn" data-action="walk-island" data-id="${s.id}">Open island</button>`:''}
      ${walkLaunch(s.id,'Play from here')}${S.tab==='shadow'||S.tab==='practice'&&ui.practice?.answered||S.tab==='recall'&&ui.reveal?kanji.lineButton(s):''}${w.id&&!w.done&&w.id!==s.id?'<button class="btn" data-action="walk-resume">Resume audio</button>':''}</div>`;
  }
  function walkEnter(from,resume=false){
    stopRun();stopRecording();
    if(!resume||backgroundKind!=='walk')forgetTrack();
    if(backgroundKind!=='walk'&&background.state.ready)background.clear();
    ui.walkFailed=false;ui.walkUndo=null;
    ui.drawer=false;ui.popover=false;ui.modal=null;ui.practice=null;ui.recallQueue=[];ui.recallAt=0;
    S.tab='walk';S.settings.levelFilter='all';S.settings.deckFocus='learning';
    if(!resume){S.walk.scope='all';S.walk.done=false;}
    walkLoad(from||S.walk.id||firstFor(course.next())||RI_BOOK.sentences[0].id);
    save();render();window.scrollTo?.({top:0,behavior:'instant'});
  }
  // The bookmark tracks the audio queue. Only Japanese counts towards listening practice.
  function advanceWalk(){
    if(trail.at+1<trail.ids.length)walkPoint(trail.at+1);
    else S.walk.done=true;
  }
  function walkCredit(s,final,kind){
    const first=!S.progress.records[s.id]?.nextReview;
    S.passes[s.id]=(S.passes[s.id]||0)+1;
    S.progress=RIProgress.recordListen(S.progress,s.id,day());
    if(first)S.progress.records[s.id].nextReview=tomorrow();
    if(final&&S.walk.id===s.id)advanceWalk();
    touch(kind==='shadow'||kind==='repeat'?'shadow':'input',s.id);
  }
  async function walkPlay(){
    if(!trail?.ids.length||S.walk.done)return;
    stopRun();forgetTrack();
    const control=new AbortController(),signal=control.signal;
    run=control;runKind='walk';ui.walkFailed=false;
    try{
      let firstClip=true;
      while(!signal.aborted&&!S.walk.done){
        const s=trail.ids[trail.at],mode=S.walk.mode,clips=RIWalk.clips(S,s,trail.meta.get(s.islandId),firstClip);
        firstClip=false;
        ui.hideModel=false;ui.walkReveal=false;render();
        for(const clip of clips){
          if(signal.aborted)return;
          const english=clip.lang==='en-GB';
          if(mode==='listen'&&S.walk.order==='guided'){
            ui.hideModel=clip.phase==='prompt';render();
          }
          if(mode==='recall'&&!english&&!ui.walkReveal){ui.walkReveal=true;render();}
          playerStatus(english?(clip.phase==='title'?'Next island':clip.phase==='translation'?'Listen in English':'English prompt'):mode==='shadow'&&!clip.rep?'Listen first':mode==='shadow'?`Speak along · ${clip.rep+1} of ${S.settings.shadowReps}`:'Listen in Japanese');
          const result=await play(clip.text,{signal,lang:clip.lang});
          if(signal.aborted)return;
          if(!result?.completed){ui.walkFailed=true;return;}
          if(!english)walkCredit(s,clip.phase==='finish',mode);
          else if(clip.phase==='translation'&&s.id===S.walk.id){advanceWalk();save();}
          if(clip.gap)await pauseGap(clip.gap,signal,clip.label);
        }
      }
    }finally{
      if(run===control){run=null;runKind='';render();}
    }
  }
  function prepareWalk(add){
    if(!trail||S.walk.done)return;
    const lines=[],mode=S.walk.mode;
    let seconds=0,chars=0;
    for(const s of trail.ids.slice(trail.at,trail.at+30)){
      const clips=RIWalk.clips(S,s,trail.meta.get(s.islandId),s===trail.ids[trail.at]);
      const estimate=clips.reduce((n,x)=>n+x.gap/1000+(1.5+x.text.length/(x.lang==='en-GB'?10:4))/S.settings.speed,0);
      chars+=clips.reduce((n,x)=>n+x.text.length,0);
      if((seconds+estimate>620||chars>40000)&&lines.length)break;
      seconds+=estimate;
      lines.push(s);
      for(const clip of clips)add(clip.text,clip.lang,clip.gap,{kind:'walk',sentenceId:s.id,phase:clip.phase,rep:clip.rep||0});
    }
    preparedWalk={lines,mode,heard:new Set()};
  }
  function heardWalk(cue){
    if(!preparedWalk||backgroundKind!=='walk')return;
    const {lines,mode,heard}=preparedWalk,s=lines.find(x=>x.id===cue.sentenceId);
    if(!s)return;
    if(cue.lang?.startsWith('en')){
      if(cue.phase!=='translation')return;
      heard.add(s.id);
    }else{
      if(cue.phase==='finish')heard.add(s.id);
      walkCredit(s,false,mode);
    }
    // A forward seek must not count the intervening lines as heard.
    if(S.tab==='walk'&&trail&&heard.has(S.walk.id)){
      while(heard.has(S.walk.id)&&!S.walk.done)advanceWalk();
      save();if(!document.hidden)render();
    }
  }
  function studyFrom(s,mode){
    if(!s)return;
    const u=course.lesson(s.islandId);
    if(u){
      S.course.unit=u.id;S.course.line=s.id;S.course.level=u.level;S.course.part=course.partAt(u,byIsland.get(u.id).indexOf(s));S.course.view='lesson';
    }
    if(mode==='lesson'&&u){
      if(S.activeIslandId!==u.id)resetIsland(u.id);
      return course.handle('open',u.id);
    }
    return courseStudy(mode==='lesson'?'shadow':mode,[],0,s);
  }
  function walkAction(name,id){
    if(name==='island')return studyFrom(RIWalk.find(S,id),'lesson');
    if(name==='start'||name==='open'||name==='resume'){
      let explicit=name==='start'&&RIWalk.find(S,id);
      if(name==='open'&&!S.walk.id&&['shadow','recall','practice'].includes(S.tab)){
        explicit=S.tab==='recall'?recallSentence():S.tab==='practice'?practiceSentence():current();
      }
      walkEnter(explicit?.id||null,!explicit);
      if(name!=='open'&&!S.walk.done)return walkPlay();
      return;
    }
    if(S.tab!=='walk'||!trail)return;
    const w=S.walk,wasPlaying=runKind==='walk';
    const visible=wasPlaying&&ui.walkVisible!==undefined?ui.walkVisible:trail.at;
    const s=trail.ids[visible];
    if(name==='toggle'&&!wasPlaying&&backgroundKind==='walk'&&background.state.status==='playing'){background.pause();render();return;}
    if(name==='toggle'&&!wasPlaying&&backgroundKind==='walk'&&background.state.status==='paused'&&!w.done)return background.play();
    stopRun();
    if(name==='toggle'){
      if(wasPlaying){render();return;}
      if(w.done){walkPoint(0);save();}
      return walkPlay();
    }
    if(name==='study'){forgetTrack();return studyFrom(s,id);}
    forgetTrack();
    if(name==='mode'&&['listen','repeat','shadow','recall'].includes(id)){if(wasPlaying&&visible!==trail.at)walkPoint(visible);w.mode=id;
      if(id==='repeat'&&!S.settings.shadowGap)S.settings.shadowGap=2500;
      if(id==='shadow'&&S.settings.shadowReps<2)S.settings.shadowReps=2;}
    else if(name==='language'&&['ja','en-ja','en','ja-en','guided'].includes(id)){
      if(wasPlaying&&visible!==trail.at)walkPoint(visible);
      w.englishOnly=id==='en';w.bilingual=id!=='en'&&id!=='ja';w.order=['guided','ja-en'].includes(id)?id:null;
    }else if(name==='gap'||name==='answer'){
      w[name]=Number(id);
    }else if(name==='count'){w.listenCount=id==='2'?2:1;}else if(name==='scope'&&['all','level','island'].includes(id)){
      w.scope=id;walkLoad();
    }else if(['mix','meaning','announce'].includes(name)){
      w[name]=!w[name];if(name==='mix')walkLoad();
    }else if(name==='move'&&s){
      const m=trail.meta.get(s.islandId);
      const target={prev:visible-1,next:visible+1,back:trail.meta.get(trail.islands[m.number-1]?.id)?.first,
        forward:trail.meta.get(trail.islands[m.number+1]?.id)?.first,first:m.first,begin:0}[id];
      if(Number.isInteger(target))walkPoint(target);
    }else if((name==='park'||name==='skip')&&s){
      ui.walkUndo={name,s,record:S.progress.records[s.id],understood:S.comprehension[s.id]};
      if(name==='park'){
        S.progress=RIProgress.mark(S.progress,s.id,'easy',day());S.comprehension[s.id]=Math.max(2,S.comprehension[s.id]||0);
      }else if(!course.retired(s.islandId))S.course.retired.push(s.islandId);
      walkLoad(s.id);
    }else if(name==='undo'&&ui.walkUndo){
      const undo=ui.walkUndo;ui.walkUndo=null;
      if(undo.name==='park'){
        const key=undo.s.id;
        S.progress.records[key]=undo.record;
        if(undo.understood===undefined)delete S.comprehension[key];else S.comprehension[key]=undo.understood;
      }
      else S.course.retired=S.course.retired.filter(x=>x!==undo.s.islandId);
      w.done=false;walkLoad(undo.s.id);
    }
    ui.walkFailed=false;save();render();
    if(wasPlaying&&!w.done)return walkPlay();
  }

  function walkView(){
    if(!trail)walkLoad(S.walk.id||firstFor(course.next()));
    const w=S.walk, {ids,at,meta,islands}=trail,s=ids[at];
    ui.walkVisible=at;
    const button=(name,id,label,style='',extra='')=>`<button class="btn ${style}" data-action="walk-${name}" data-id="${id}" ${extra}>${label}</button>`;
    const undo=ui.walkUndo?button('undo','',icon('undo',16)+' Undo skip'):'';
    const back=`<div class="route-flex route-top"><button class="btn" data-action="course-map">${icon('waves')} Island map</button>${undo}</div>`;
    if(!s)return `<div class="journey route-narrow">${back}<section class="card route-intro"><h1>No lines left in this playlist</h1><p>Bring back an island or a line, or choose a different starting point on the map.</p>${w.scope!=='all'?button('scope','all','All islands'):''}</section></div>`;
    const {u,number,lines,first}=meta.get(s.islandId),next=islands[number+1],n=lines.indexOf(s)+1;
    const guided=!!course.lesson(u.id),playing=runKind==='walk'||backgroundKind==='walk'&&background.state.status==='playing';
    const recall=w.mode==='recall',shadow=w.mode==='shadow',repeat=w.mode==='repeat',hidden=(playing&&w.mode==='listen'&&w.order==='guided'&&ui.hideModel)||recall&&(!playing||!ui.walkReveal);
    const englishOnly=w.mode==='listen'&&w.englishOnly;
    const language=englishOnly?'en':w.bilingual?(w.order||'en-ja'):'ja';
    const choice=(name,value,items)=>`<select data-player-option="${name}">${items.map(([key,title])=>`<option value="${key}" ${value===key?'selected':''}>${title}</option>`).join('')}</select>`;
    const seconds=(name,times)=>choice(name,w[name],times.map(t=>[t,t?t/1000+' s':'No gap']));
    const guide=recall?'Hear English and say the Japanese from memory before the answer.':repeat?'Listen to the Japanese. Copy it out loud in the silence.':shadow?'Listen once. On the next plays, speak at the same time as the voice.':language==='guided'?'Hear Japanese, then English. Say it in Japanese before the voice gives the answer.':'Listen for meaning. No need to speak.';
    const progress=(w.done?ids.length:at)/ids.length*100;
    const selectButtons=(name,value,items)=>`<div class="walk-choices" role="group" aria-label="${name==='scope'?'Play through':name==='language'?'Listening language':'Audio mode'}">${items.map(([id,title])=>button(name,id,title,value===id?'chosen':'',`aria-pressed="${value===id}"`)).join('')}</div>`;
    const nav=(id,disabled,label,art)=>button('move',id,icon(art,23),'icon',`aria-label="${label}" ${disabled?'disabled':''}`);
    return `<div class="journey route-narrow walk">${back}
      <div class="walk-info route-flex"><span class="section-kicker">${esc(u.level)} · ${u.number?'Island '+u.number:'My islands'} · Line ${n} of ${lines.length}</span>
      <span>${w.done?'End of playlist':(ids.length-at).toLocaleString()+' lines left'}</span></div>
      <h1>${esc(u.name)}</h1>
      ${selectButtons('mode',w.mode,[['listen','Listen'],['repeat','Repeat'],['shadow','Shadow'],['recall','Recall']])}
      <p class="audio-guide">${guide}</p>
      <div class="audio-options">
      ${w.mode==='listen'?field('Listening order',choice('language',language,[['guided','Guided bilingual practice'],['ja-en','Japanese then English'],['en-ja','English then Japanese'],['ja','Japanese only'],['en','English only']])):''}
      ${repeat?field('Gap to repeat',select('shadowGap',[[1500,'1.5 s'],[2500,'2.5 s'],[3000,'3 s'],[4000,'4 s']])):field('Gap between plays',seconds('gap',[0,500,1000,1500,2000,3000,4000,5000,6000,8000,10000]))}
      ${recall?field('Answer time',select('handsFreeGap',[[1500,'1.5 s'],[2500,'2.5 s'],[3000,'3 s'],[4000,'4 s']])):w.mode==='listen'&&language==='guided'?field('Time to answer',seconds('answer',[2000,3000,4000,5000,6000,8000,10000,15000])):''}
      </div>
      <section class="card walk-card">
        <div class="walk-controls">${nav('prev',!at,'Previous line','skip-back')}
          ${button('toggle','',icon(playing?'pause':'play',22)+(playing?'Pause':w.done?'Play again':'Play'),'primary',`aria-pressed="${playing}"`)}
          ${nav('next',at===ids.length-1,'Next line','skip-forward')}</div>
        <div class="walk-caption" id="player-status">${w.done?'End of playlist':ui.walkFailed?'Audio stopped · Check your voice in Settings':recall?'Hear the English, try the Japanese, then check':repeat?'Listen, then say it back during the pause':shadow?'Listen once, then speak with the voice. Match its rhythm.':englishOnly?'English only · Your place saves without Japanese listening credit':language==='guided'?'Listen, try, then check':language==='ja-en'?'Listen to Japanese, then English':w.bilingual?'Listen to English, then Japanese':'Listen from here through the next islands'}</div>
        ${ui.walkFailed?'<button class="btn" data-action="settings">Choose an audio voice</button>':''}
        <div class="progress-track"><div class="progress-fill" style="width:${progress}%"></div></div>
        <div class="walk-script">
        ${hidden?'':`<div class="kana" lang="ja">${kanji.sentence(s)}</div>${S.settings.romaji?`<p class="romaji">${esc(romaji(s))}</p>`:''}`}
        <p class="english">${esc(s.english)}</p>${englishOnly?'':ui.englishButton(s.id,'Hear English')}</div>
        <div class="route-actions walk-actions">${favButton(s)}${button('park','','I know this line')}${button('skip','','I know this island')}</div>
      </section>
      <div class="route-flex walk-next"><span>${next?'Next island · '+esc(next.name):'Final island in this playlist'}</span>
      <div class="route-actions">${button('move','back','Previous island','',''+(number===0?'disabled':''))}${button('move','forward','Next island','',next?'':'disabled')}</div></div>
      <section class="card walk-options"><h2>Play through</h2>
      ${selectButtons('scope',w.scope,[['all',guided||w.mix?'All levels':'All islands'],['level','This level'],['island','This island']])}
      <div class="walk-fields">${field('Speed',select('speed',[[0.7,'0.7×'],[0.8,'0.8×'],[0.9,'0.9×'],[1,'1×'],[1.1,'1.1×']]))}
      ${shadow?field('Plays including model',select('shadowReps',[2,3,4,5])):repeat?field('Plays',select('shadowReps',[1,2,3,4,5])):recall?field('Repeat',select('handsFreeJpReps',[1,2])):''}</div>
      ${w.mode==='listen'&&!englishOnly&&language!=='guided'?`<label>Japanese plays<select data-walk-count="1"><option value="1">Once</option><option value="2" ${w.listenCount===2?'selected':''}>Twice</option></select></label>`:''}
      ${shadow||repeat?`<label class="input-toggle"><input type="checkbox" data-walk="meaning" ${w.meaning?'checked':''}>English before Japanese</label>`:''}
      <label class="input-toggle"><input type="checkbox" data-walk="announce" ${w.announce?'checked':''}>Announce each island’s name in English</label>
      ${S.customIslands.length&&(guided||S.customIslands.includes(u))?`<label class="input-toggle"><input type="checkbox" data-walk="mix" ${w.mix?'checked':''}>Include my islands after their source island or level</label>`:''}
      <p>${islands.length} ${islands.length===1?'island':'islands'} · ${ids.length.toLocaleString()} lines. Skipped material stays out. Your place saves after each line.</p>
      <div class="route-actions">${button('move','first','Restart island','',at===first&&!w.done?'disabled':'')}${w.scope!=='island'?button('move','begin','Go to beginning'):''}</div></section>
      <section class="card walk-options"><h2>Practise this line</h2><div class="route-actions">${guided?button('study','lesson','Open island'):''}${button('study','shadow','Study & record')}${button('study','recall','Recall cards')}${button('study','practice','Practice')}${kanji.lineButton(s)}</div></section>
      ${backgroundPanel('walk')}</div>`;
  }


  function courseStudy(mode,ids,index=0,target=null){
    if(mode==='review'){
      if(!ids.length)return;
      S.tab='practice';startPractice('listening',ids);save();
    }else{
      if(!['shadow','recall','practice'].includes(mode))return;
      const key=target?.islandId||S.course.unit;
      if(!key)return;
      resetIsland(key);S.tab=mode;ui.stage=S.settings.listeningStage=1;
      S.settings.levelFilter='all';S.settings.deckFocus='learning';
      if(!studyDeck().length)S.settings.deckFocus='all';
      const list=currentDeck(),start=target||deck().slice(index).find(s=>list.includes(s));
      ui.index=Math.max(0,list.indexOf(start));
      if(mode==='recall'){
        ui.recallMode='cards';
        ui.recallQueue=[...list.slice(ui.index),...list.slice(0,ui.index)].map(s=>s.id);
        if(S.settings.sessionSize!=='all')ui.recallQueue=ui.recallQueue.slice(0,Number(S.settings.sessionSize));
      }
      if(mode==='practice')startPractice('listening',null,list[ui.index]?.id);else render();
      save();
    }
    window.scrollTo?.({top:0,behavior:'instant'});
  }
  const course=createCourse({get:()=>S,ui,all,allIslands,known,day,esc,kana,kanaMarkup,romaji,icon,save,render,toast,touch,
    stop:()=>{stopRun();stopRecording();},listen:listenCourse,study:courseStudy,reset:resetIsland,openBuilder});
  Object.assign(ui,{walkLaunch,walkResume,firstFor});
  const dictionary=createDictionary({get:()=>S,ui,esc,day,listen:listenCourse,stop:()=>{stopRun();stopRecording();},save,render,toast,icon,shuffle,course,kana});
  const exam=createExam({get:()=>S,ui,esc,day,listen:listenCourse,stop:()=>{stopRun();stopRecording();},save,render,toast,icon,shuffle,course});
  const kanji=createKanji({get:()=>S,ui,esc,day,icon,shuffle,save,render,course,exam,kana,kanaMarkup,toast,
    listen:listenCourse,stop:()=>{stopRun();stopRecording();},openLine:s=>studyFrom(s,'lesson')});
  function setTab(id){
    if(id==='kanji')return kanji.handle('open');
    if(id==='exams'&&!S.exams.active){S.exams.level=S.course.level;ui.examResult=null;ui.examPreview=null;}
    if(id==='walk')return walkAction('open');
    if(['shadow','recall','practice'].includes(id)){
      if(S.tab==='walk'&&trail?.ids[trail.at])return walkAction('study',id);
      if(S.tab==='course'&&['lesson','map'].includes(S.course.view)){
        const u=S.course.view==='lesson'?course.lesson(S.course.unit):course.next();
        if(u)return studyFrom(RIWalk.find(S,firstFor(u)),id);
      }
    }
    if(['shadow','practice','recall'].includes(id)&&['shadow','practice','recall'].includes(S.tab)&&S.tab!==id){
      const target=S.tab==='practice'?practiceSentence():S.tab==='recall'?recallSentence():current();
      if(target&&course.lesson(target.islandId))return studyFrom(target,id);
    }
    if(id==='islands'||id==='course'){
      const own=S.tab==='shadow'&&S.customIslands.some(x=>x.id===S.activeIslandId);
      ui.filters=null;ui.hub=own?'personal':'course';id=own?'islands':'course';S.course.view='map';
    }
    stopRun();stopRecording();ui.drawer=false;ui.modal=null;ui.popover=false;ui.word=null;S.tab=id;
    if(id==='course'&&S.course.view==='lesson'&&S.course.unit!==S.activeIslandId)S.course.view='map';
    save();render();window.scrollTo?.({top:0,behavior:'instant'});if(id==='practice'&&ui.practice?.mode==='listening'&&S.settings.autoAudio)playPractice();}
  function nav(delta){stopRun();stopRecording();ui.index=(ui.index+delta+currentDeck().length)%Math.max(1,currentDeck().length);ui.word=null;ui.peek=false;save();render();}
  const favButton = s => `<button class="btn icon ${S.favorites.includes(s.id)?'is-saved':''}" data-action="favorite" data-id="${s.id}" title="${S.favorites.includes(s.id)?'Remove from':'Save to'} My collection" aria-label="${S.favorites.includes(s.id)?'Remove from':'Save to'} My collection" aria-pressed="${S.favorites.includes(s.id)}">${icon('star')}</button>`;
  function words(s){return `<div class="word-chips">${s.tokens.map((t,i)=>`<button class="word-chip ${ui.word===i?'active':''}" data-action="word" data-id="${s.id}" data-index="${i}" lang="ja" aria-label="${esc(t.kana+' — '+t.meaning)}">${ui.kanjiToken(s,i)}</button>`).join('')}</div>${ui.word!==null&&s.tokens[ui.word]?`<div class="token-detail"><b lang="ja">${ui.kanjiToken(s,ui.word)}</b><span>${esc(s.tokens[ui.word].romaji)} · ${esc(s.tokens[ui.word].pos)}</span><strong>${esc(s.tokens[ui.word].meaning)}</strong><button class="btn" data-action="token-english" data-id="${esc(s.id)}" data-index="${ui.word}">${icon('volume',16)} English</button></div>`:'<div class="token-detail muted">Tap a word to hear it and explore its meaning.</div>'}`;}
  function header(title,subtitle,eyebrow='SMALL STEPS. REAL CONVERSATIONS.'){return `<header class="page-header"><div><div class="eyebrow">${eyebrow}</div><h1 class="page-title">${title}</h1><p class="subtitle">${subtitle}</p></div><div class="header-art" aria-hidden="true">${A.island(island().color||'#a5cda0',0)}</div></header>`;}
  function sidebar(){const list=deck(),count=list.filter(s=>known(s.id)).length;return `<aside class="sidebar">${dailyCard()}<section class="stat-card card"><div class="section-kicker">GROW AT YOUR OWN PACE</div><h2 class="section-title">${count} / ${list.length} familiar sentences</h2><p class="muted">Known marks are separate from speaking confidence.</p><div class="mini-stat"><div>${icon('mic',17)}<span>Recall confidence</span><b>${score('speaking')}<small>%</small></b></div><div class="meter"><span style="width:${score('speaking')}%"></span></div></div><p class="small muted">Based on your Recall self-ratings, not a fluency score.</p><button class="btn text-btn" data-action="tab" data-tab="progress">How known is decided</button></section><section class="card queue-card"><div class="section-heading"><h2 class="section-title">On this island</h2><span class="badge">${list.length}</span></div><div class="queue-list">${list.map((s,i)=>`<button class="queue-item ${current()?.id===s.id?'active':''}" data-action="jump" data-id="${s.id}"><span class="queue-num">${String(i+1).padStart(2,'0')}</span><span class="queue-text">${esc(s.english)}${S.progress.records?.[s.id]?.parked?'<small>Parked</small>':''}</span><span class="queue-state">${known(s.id)?icon('check',15):'<span class="tiny-dot"></span>'}</span></button>`).join('')}</div><button class="btn text-btn" data-action="tab" data-tab="islands">Explore your islands ${icon('arrow-right',16)}</button></section></aside>`;}

  function stagePicker(){return `<div class="stage-picker" role="group" aria-label="Listening stage">${[[1,'Study'],[2,'Listen'],[3,'Known only']].map(([v,t])=>`<button class="stage ${ui.stage===v?'active':''}" data-action="stage" data-stage="${v}" aria-pressed="${ui.stage===v}"><span>${v}</span>${t}</button>`).join('')}</div>`;}
  function recordPanel(){const valid=!!ui.recordUrl&&ui.recordFor===current()?.id;return `<section class="record-panel"><div><strong>Find your voice</strong><span>Record a take, then listen side by side.</span></div><div class="record-actions"><button class="btn ${ui.recording?'danger':''}" data-action="record">${icon(ui.recording?'stop':'mic',17)}${ui.recording?'Stop · '+ui.recordTime+'s':'Record'}</button><button class="btn" data-action="my-voice" ${valid?'':'disabled'}>${icon('play',15)} My voice</button><button class="btn icon" data-action="replay" title="Play original" aria-label="Play original">${icon('volume',18)}</button></div></section>`;}
  function saveStatusText(){return storageOK?(S.savedAt?'Saved on this device · '+new Date(S.savedAt).toLocaleTimeString([], {hour:'2-digit',minute:'2-digit'}):'Ready to save on this device'):'Not saved · download a backup now';}
  function refreshSaveStatus(){for(const el of document.querySelectorAll('[data-save-status],#save-status'))el.textContent=saveStatusText();}
  function checkpoint(){
    const p=ui.practice;
    return {islandId:S.activeIslandId,tab:S.tab,shadowId:current()?.id||null,stage:ui.stage,recallQueue:ui.recallQueue.slice(0,10000),recallAt:ui.recallAt,recallMode:ui.recallMode,
      practice:p?{mode:p.mode,ids:p.ids.slice(0,10000),at:p.at+(p.answered?1:0),correct:p.correct,missed:p.missed,review:p.review,round:p.round,hintUsed:!p.answered&&!!p.hint}:null,
      pattern:ui.pattern,monologue:ui.monologue,storySpan:ui.storySpan};
  }
  function restoreCheckpoint(){
    const r=S.progress.resume;if(!r||r.islandId!==S.activeIslandId)return;
    ui.index=Math.max(0,currentDeck().findIndex(s=>s.id===r.shadowId));
    const valid=new Set(all().map(s=>s.id));
    if(Array.isArray(r.recallQueue)){ui.recallQueue=r.recallQueue.filter(id=>valid.has(id)).slice(0,10000);ui.recallAt=Math.min(ui.recallQueue.length,Math.max(0,Math.floor(Number(r.recallAt)||0)));}
    ui.recallMode=r.recallMode==='audio'?'audio':'cards';
    const p=r.practice;if(p&&['blank','builder','meaning','listening'].includes(p.mode)&&Array.isArray(p.ids)){
      const ids=p.ids.filter(id=>valid.has(id)).slice(0,10000);ui.practice={mode:p.mode,ids,at:Math.min(ids.length,Math.max(0,Math.floor(Number(p.at)||0))),correct:Math.min(ids.length,Math.max(0,Math.floor(Number(p.correct)||0))),missed:Array.isArray(p.missed)?p.missed.filter(id=>valid.has(id)):[],review:!!p.review,round:['2','5','10','continuous'].includes(p.round)?p.round:'2',answered:false,chosen:null,tiles:[],hint:false,options:[],tokenOrder:[],sequence:++practiceSequence};prepareQuestion();if(p.hintUsed===true)ui.practice.hint=true;
    }
    if(['matrix','escalator','monologues'].includes(r.pattern))ui.pattern=r.pattern;
    if(Number.isInteger(r.monologue)&&D.monologues[r.monologue])ui.monologue=r.monologue;
    if([2,4,'all'].includes(r.storySpan))ui.storySpan=r.storySpan;
  }
  function overview(){return RIProgress.overview(S.progress,S.activity,learningIds(),day(),S.settings.dailyGoal);}
  function refreshDailyProgress(){
    if(!persistenceReady)return;const stats={today:S.activity[day()]?.ids?.length||0,goal:S.settings.dailyGoal};
    for(const el of document.querySelectorAll('[data-daily-count]'))el.textContent=`${stats.today} / ${stats.goal} sentences today`;
    for(const el of document.querySelectorAll('[data-daily-fill]'))el.style.width=Math.min(100,stats.today/stats.goal*100)+'%';
    for(const el of document.querySelectorAll('[data-daily-message]'))el.textContent=stats.today>=stats.goal?'Your small goal is complete. You can stop here or enjoy some more.':'Island study, listening, practice and story check-ins count. Repeated sentences count once towards this goal.';
  }
  function dailyCard(){const stats=overview();return `<section class="card daily-card"><div class="section-kicker">A SMALL STEP COUNTS</div><h2 data-daily-count>${stats.today} / ${stats.goal} sentences today</h2><div class="meter"><span data-daily-fill style="width:${Math.min(100,stats.today/stats.goal*100)}%"></span></div><p class="muted" data-daily-message>${stats.today>=stats.goal?'Your small goal is complete. You can stop here or enjoy some more.':'Island study, listening, practice and story check-ins count. Repeated sentences count once towards this goal.'}</p><button class="btn text-btn" data-action="tab" data-tab="progress">Progress & saved data ${icon('arrow-right',16)}</button></section>`;}
  function learningControls(){return `<section class="learning-controls card" aria-label="Study choices"><div class="control-settings">${field('Session',select('sessionSize',[['2','2 sentences'],['5','Up to 5'],['all','Whole island']]))}${field('Sentence set',select('deckFocus',[['learning','Keep learning'],['review','Due for review'],['all','All, including parked']]))}${field('Level',select('levelFilter',[['all','All levels'],['N5','N5'],['N4','N4'],['N3','N3'],['N2','N2']]))}</div><label class="input-toggle"><input type="checkbox" data-setting="inputOnly" ${S.settings.inputOnly?'checked':''}><span>Just listen for meaning <small>Speaking and tests are optional.</small></span></label></section>`;}
  function sentenceDifficulty(s){const record=S.progress.records?.[s.id]||{},st=RIProgress.status(S.progress,s.id);return `<section class="card difficulty-card"><div><h2 class="section-title">Does this sentence fit?</h2><p class="small muted">${esc(st.label)}. ${esc(st.reason)}</p></div><div class="difficulty-actions"><button class="btn" data-action="difficulty" data-id="${s.id}" data-value="easy">Too easy · park it</button><button class="btn ${record.difficulty==='just-right'?'selected':''}" data-action="difficulty" data-id="${s.id}" data-value="restore">Keep practising</button><button class="btn" data-action="difficulty" data-id="${s.id}" data-value="hard">Needs support</button></div><p class="small muted">Parked sentences leave your learning sessions and stay available in Known only or All. You can bring them back at any time.</p></section>`;}
  function backgroundPanel(kind){const local=['aivis','voicevox'].includes(S.settings.provider),needsProvider=S.settings.provider==='browser',unsupported=(kind==='recall'||kind==='walk'&&(S.walk.mode==='recall'||(S.walk.mode==='listen'?S.walk.englishOnly||S.walk.bilingual:S.walk.meaning)||S.walk.announce))&&local;return `<section class="card background-panel"><div class="section-heading"><h2 class="section-title">${icon('headphones',18)} Screen-off listening</h2></div><p class="muted small">${kind==='walk'?'Prepare up to 30 lines from this point, including pauses. Each track is limited to 15 minutes. Prepare the next one from your saved place.':'Prepare one audio track with the speech and pauses included.'} Keep the page open while it prepares, then press Play before locking your phone.</p>${needsProvider?'<p class="small">Device voices can stop when a phone locks. Choose a connected audio voice to prepare a track, or use Keep screen on below.</p><button class="btn" data-action="settings">Choose an audio voice</button>':unsupported?'<p class="small">This local voice prepares Japanese only. Live English uses your device voice. For screen-off English, choose a bilingual cloud voice.</p><button class="btn" data-action="settings">Choose a bilingual voice</button>':`<button class="btn" data-action="prepare-background" data-mode="${kind}" ${background?.state.status==='preparing'?'disabled':''}>${icon('download',16)}Prepare this session</button>`}<div class="prepared-actions"><button class="btn primary" data-action="background-play" ${background?.state.ready?'':'disabled'}>${icon('play',16)}Play prepared audio</button><button class="btn" data-action="background-pause">Pause</button><button class="btn" data-action="background-download" ${background?.state.ready?'':'disabled'}>Download WAV</button>${background?.state.status==='preparing'?'<button class="btn" data-action="background-cancel">Cancel preparation</button>':''}</div><p class="small background-status" data-background-status role="status"></p><label class="input-toggle"><input type="checkbox" data-setting="keepScreenOn" ${S.settings.keepScreenOn?'checked':''}><span>Keep screen on during practice <small>Prevents automatic screen timeout when supported. Manual locking still turns the screen off.</small></span></label><p class="small muted" data-wake-status>${esc(wakeMessage)}</p></section>`;}
  function syncBackgroundUI(){
    const state=background?.state;if(!state)return;
    const text=state.status==='preparing'?`Preparing audio · ${state.progress||0} of ${state.total||0} clips. Keep this page open.`:state.ready?`${state.title} · ${state.status==='playing'?'Playing':state.status==='paused'?'Paused':state.status==='ended'?'Finished':'Ready'} · ${Math.ceil((state.playbackDuration||state.duration||0)/60)} min. Native controls are below the page. Downloaded audio uses your external player's speed setting.`:state.error||'No prepared session yet. Preparing may use your connected voice service.';
    document.querySelectorAll('[data-background-status]').forEach(el=>el.textContent=text);
    document.querySelectorAll('[data-action="background-play"],[data-action="background-download"]').forEach(el=>el.disabled=!state.ready);
    document.querySelectorAll('[data-action="prepare-background"]').forEach(el=>el.disabled=state.status==='preparing');
    document.body.classList.toggle('playing',!!run||state.status==='playing');
  }
  async function prepareBackground(kind){
    stopRun();stopRecording();const segments=[],speed=S.settings.speed,limit=S.settings.sessionSize==='all'?Infinity:Number(S.settings.sessionSize);
    const add=(text,lang,gapAfterMs,cue)=>segments.push({text,lang,gapAfterMs,cue:{...cue,lang}});
    if(kind==='walk'){prepareWalk(add);}else if(kind==='shadow'){
      const list=currentDeck().slice(ui.index,ui.index+limit);for(const s of list)for(let rep=0;rep<(S.settings.inputOnly?1:S.settings.shadowReps);rep++)add(s.ttsText,'ja-JP',S.settings.inputOnly?700:S.settings.shadowGap,{sentenceId:s.id,kind:'shadow',rep});
    }else if(kind==='recall'){
      const ids=recallDeck().slice(ui.recallAt,ui.recallAt+limit);for(const id of ids){const s=all().find(x=>x.id===id);if(!s)continue;add(s.english,'en-GB',S.settings.handsFreeGap,{sentenceId:id,kind:'recall',phase:'prompt'});for(let rep=0;rep<S.settings.handsFreeJpReps;rep++)add(s.ttsText,'ja-JP',1500,{sentenceId:id,kind:'recall',phase:'answer',rep});}
    }else patternSet().forEach((s,index)=>add(s.ttsText,'ja-JP',ui.pattern==='monologues'?650:S.settings.shadowGap,{kind:'pattern',index,...(ui.pattern==='monologues'?{sentenceId:storySentenceId(D.monologues[ui.monologue],index)}:{})}));
    if(!segments.length){toast('Choose some sentences first, or change the sentence filter.');return;}
    backgroundKind=kind;preparedIds=[...new Set(segments.map(s=>s.cue.sentenceId).filter(Boolean))];
    const title=kind==='walk'?'Island player · '+(S.walk.mode==='listen'&&S.walk.englishOnly?'English · ':'')+preparedIds.length+' lines':kind==='pattern'?(ui.pattern==='monologues'?D.monologues[ui.monologue].title:ui.pattern==='matrix'?'Verb patterns · '+D.verbs[ui.verb].english:'Build it up'):kind==='recall'?island().name+' · audio recall':island().name+' · listening';
    const preparing=background.prepare(segments,{title,speed,loop:kind==='shadow'&&ui.stage===3&&S.settings.sessionSize==='all'});render();
    try{await preparing;toast('Your audio is ready. Press Play prepared audio, then lock your screen.');}catch(e){if(e.name!=='AbortError')toast(e.message||'The session could not be prepared.');}finally{render();}
  }
  function releaseWakeLock(){const lock=wakeLock;wakeLock=null;if(lock)lock.release().catch(()=>{});wakeMessage=S.settings.keepScreenOn?'Screen can turn off while practice is paused.':'';document.querySelectorAll('[data-wake-status]').forEach(el=>el.textContent=wakeMessage);}
  async function syncWakeLock(){
    const wanted=!!S.settings.keepScreenOn&&!document.hidden&&(!!run||background?.state.status==='playing');
    if(!wanted){if(wakeLock)releaseWakeLock();return;}
    if(wakeLock||wakeRequest)return;
    if(!navigator.wakeLock?.request){wakeMessage='Keeping the screen on is unavailable in this browser.';document.querySelectorAll('[data-wake-status]').forEach(el=>el.textContent=wakeMessage);return;}
    wakeRequest=true;try{const lock=await navigator.wakeLock.request('screen');if(!S.settings.keepScreenOn||document.hidden||(!run&&background?.state.status!=='playing')){await lock.release();return;}wakeLock=lock;wakeMessage='Screen is being kept on during playback.';lock.addEventListener('release',()=>{if(wakeLock===lock){wakeLock=null;wakeMessage='Screen lock released by the browser. Keep screen on may need a visible, active page.';document.querySelectorAll('[data-wake-status]').forEach(el=>el.textContent=wakeMessage);}});}catch{wakeMessage='The browser could not keep the screen on. Check power-saving settings, or use a prepared audio track.';}finally{wakeRequest=false;document.querySelectorAll('[data-wake-status]').forEach(el=>el.textContent=wakeMessage);}
  }
  function progressView(){
    const stats=overview(),list=deck(),storySteps=Object.values(S.storyProgress).reduce((sum,s)=>sum+s.steps.length,0);
    return header('See the small steps add up.','Your progress is saved after each completed activity. Listening, understanding and speaking stay separate.','YOUR PROGRESS & SAVED DATA')+course.summary()+kanji.summary()+exam.summary()+dictionary.summary()+`<div class="progress-layout"><section class="card progress-summary">${dailyCard()}<div class="stats-grid"><div><strong>${stats.known}</strong><span>${stats.known===1?'sentence':'sentences'} marked known</span></div><div><strong>${stats.checkedKnown}</strong><span>confirmed on different days</span></div><div><strong>${stats.activeDays}</strong><span>${stats.activeDays===1?'day':'days'} with practice</span></div><div><strong>${Object.values(S.passes).reduce((sum,n)=>sum+n,0)}</strong><span>completed sentence listens</span></div><div><strong>${stats.attempts}</strong><span>practice ${stats.attempts===1?'answer':'answers'} recorded</span></div><div><strong>${storySteps}</strong><span>story ${storySteps===1?'step':'steps'} you followed</span></div></div><h2 class="section-title">The last seven days</h2><div class="week-chart" role="img" aria-label="${esc(stats.last7.map(d=>d.day+': '+d.count+' sentences').join('; '))}">${stats.last7.map(d=>`<div class="week-day"><strong>${d.count}</strong><div><span style="height:${Math.max(3,Math.min(100,d.count/Math.max(S.settings.dailyGoal,...stats.last7.map(x=>x.count))*100))}%"></span></div><small>${new Date(d.day+'T12:00:00').toLocaleDateString([], {weekday:'short'})}</small></div>`).join('')}</div><div class="control-settings">${field('Daily goal',select('dailyGoal',[[2,'2 sentences'],[5,'5 sentences'],[10,'10 sentences']]))}</div><p class="small muted">The daily goal counts different sentences, not repetitions. Listening is exposure, not proof of understanding. No streak is lost when you take a day off.</p></section><section class="card save-card"><h2 class="section-title">Your progress is yours</h2>${recoveryRaw!==null?'<div class="recovery-note" role="alert"><strong>Your previous save needs recovery.</strong><p>It could not be opened safely, so it has not been overwritten. Download the original data, then restore a valid backup. Current practice stays in this session.</p><button class="btn" data-action="export-recovery">Download original saved data</button></div>':''}<p class="save-status" data-save-status>${saveStatusText()}</p><p>Automatic saves include your marks, listening counts, practice history, difficulty choices, custom islands and your place in a session.</p><div class="toolbar-flex"><button class="btn primary" data-action="export-json">${icon('download',16)}Download backup</button><button class="btn" data-action="import-json">${icon('upload',16)}Restore backup</button><button class="btn" data-action="protect-storage">Protect device storage</button></div><p class="small muted">Saved in this browser on this device. This is not automatic cloud sync. Export a backup before clearing browser data or switching devices. Voice API keys and audio files are excluded.</p><p class="small muted">${S.progress.lastBackupAt?'Last backup requested: '+new Date(S.progress.lastBackupAt).toLocaleString()+'. Check your Downloads folder.':'No backup recorded yet.'}</p><div data-storage-status class="small" role="status"></div></section></div><section class="card known-explainer"><h2 class="section-title">What does “known” mean?</h2><div class="explanation-grid"><div><strong>Known · you marked</strong><p>You chose “I understand this without English” or “Too easy”. You can change your mind.</p></div><div><strong>Known · checked</strong><p>You answered a listening meaning check without a kana hint on two different days.</p></div><div><strong>Known · previous progress</strong><p>A known mark from the previous version. The old app also awarded this after two correct answers, including text exercises.</p></div></div><p class="small muted">Known means ready for familiar listening here, not fluent or permanently mastered. New fill-blank, builder and reading answers add practice evidence; they do not independently confirm listening. Speaking remains your self-rating in Recall. Review timing is an app heuristic.</p><button class="btn" data-action="short-listening-check">Try a two-sentence listening check</button></section><section class="card progress-sentences"><div class="section-heading"><h2 class="section-title">${esc(island().name)} · sentence history</h2><span class="badge">${list.length} sentences</span></div>${list.map(s=>{const r=S.progress.records?.[s.id]||{},st=RIProgress.status(S.progress,s.id);return `<article class="sentence-history"><div><p lang="ja" class="progress-kana">${kanji.sentence(s)}</p><p>${esc(s.english)}</p><span class="evidence-tag">${esc(st.label)}${r.parked?' · parked':''}</span><p class="small muted">${S.passes[s.id]||0} listens · ${r.correct||0}/${r.attempts||0} new practice checks correct · Recall confidence ${S.speaking[s.id]||0}/3${r.nextReview?' · review '+esc(r.nextReview):''}</p></div><div class="history-actions"><button class="btn" data-action="search-sentence" data-id="${s.id}">Practise</button><button class="btn" data-action="difficulty" data-id="${s.id}" data-value="${r.parked?'restore':'easy'}">${r.parked?'Bring back':'Too easy · park'}</button><button class="btn text-btn" data-action="difficulty" data-id="${s.id}" data-value="learning">Mark as learning</button></div></article>`;}).join('')||'<p>No sentences on this island yet.</p>'}</section><section class="card learning-note"><h2 class="section-title">Meaning first, at your pace</h2><p>Choose a topic you care about. Listen or read with enough support to follow the message. English and word help are available whenever you need them. You can listen without speaking, take an optional check, or move on when material is too easy.</p><div class="toolbar-flex"><button class="btn primary" data-action="two-story">Try two connected sentences</button><button class="btn" data-action="next-level">Explore N4 connections</button></div><p class="small muted">Inspired by <a href="https://www.sdkrashen.com/content/articles/optimal_input_krashen_2020_.pdf" target="_blank" rel="noopener">Stephen Krashen’s writing on optimal input</a>. The app does not measure your “i+1”, fluency, or learning scientifically.</p></section>`;
  }
  function shadow(){const s=current(),list=currentDeck();return header('Find your Japanese rhythm.','Listen. Say it back. Make it yours.')+studyStrip(s)+`<div class="study-layout"><div class="main-column">${learningControls()}${stagePicker()}${!s?`<section class="card empty-state">${icon('headphones',36)}<h2>${ui.stage===3?'A playlist you already understand.':'A little island of your own.'}</h2><p>${ui.stage===3?'Mark a sentence as known yourself, or pass an unaided listening check on two different days. Previous known marks are kept and labelled.':'This filter has no sentences. Show all sentences, change the level, or choose another island.'}</p><button class="btn primary" data-action="${ui.stage===3?'stage':'tab'}" data-stage="1" data-tab="islands">${ui.stage===3?'Return to Study':'Explore islands'}</button></section>`:`<section class="card study-card"><div class="card-top"><div class="tag">${icon(island().icon,15)} ${esc(island().name)} <span class="tag-divider"></span>${esc(s.level)}</div><div class="card-actions"><span class="counter">${String(ui.index+1).padStart(2,'0')} <span>/ ${String(list.length).padStart(2,'0')}</span></span>${favButton(s)}</div></div><div class="sentence-body"><div class="sentence-overline">${ui.stage===1?(S.settings.inputOnly?'FOLLOW THE MEANING · SPEAKING IS OPTIONAL':'LISTEN, THEN SAY IT WITH ME'):ui.stage===2?'LET THE JAPANESE COME FIRST':'FAMILIAR WORDS, NATURAL RHYTHM'}</div><div class="kana" lang="ja">${kanji.sentence(s)}</div>${S.settings.romaji?`<div class="romaji">${esc(romaji(s))}</div>`:''}${ui.stage===1||ui.peek?`<p class="english">${esc(s.english)}</p>${ui.englishButton(s.id,'Hear English')}`:'<button class="peek-btn" data-action="peek">'+icon('eye',16)+' Reveal English</button>'+ui.englishButton(s.id,'Hear English')}<div class="sound-bars" aria-hidden="true">${[9,15,23,12,32,18,27,38,20,29,16,24,10,19,12].map(h=>`<i style="--h:${h}px"></i>`).join('')}</div></div><div class="player-caption"><span id="player-status">Listen for the meaning. Speaking is optional.</span><span class="shortcut-hint"><kbd>space</kbd> to play</span></div><div class="progress-track"><div id="loop-progress" class="progress-fill"></div></div><div class="transport"><button class="btn icon" data-action="prev" aria-label="Previous sentence">${icon('skip-back',21)}</button><button class="btn primary play-btn" data-action="shadow-start" aria-pressed="${runKind==='shadow'}">${icon(runKind==='shadow'?'pause':'play',22)}${runKind==='shadow'?'Pause practice':'Play study set'}</button><button class="btn icon" data-action="next" aria-label="Next sentence">${icon('skip-forward',21)}</button></div><div class="control-settings">${field('Repeat',select('shadowReps',[[1,'1 time'],[2,'2 times'],[3,'3 times'],[5,'5 times']]))}${field('Speed',select('speed',[[0.7,'0.7×'],[0.8,'0.8×'],[0.9,'0.9×'],[1,'1.0×'],[1.1,'1.1×']]))}${field('Your speaking time',select('shadowGap',[[0,'No gap · shadow together'],[1500,'1.5 seconds'],[2500,'2.5 seconds'],[3000,'3 seconds'],[4000,'4 seconds']]))}</div><div class="understood-row"><button class="btn text-btn ${known(s.id)?'is-saved':''}" data-action="understood">${icon('check',16)}${known(s.id)?esc(RIProgress.status(S.progress,s.id).label):'I understand this without English'}</button><span class="muted small">${S.passes[s.id]||0} listens</span></div></section>${sentenceDifficulty(s)}${backgroundPanel('shadow')}${S.settings.inputOnly?'':recordPanel()}<section class="card breakdown"><div class="section-heading"><h2 class="section-title">A sentence, piece by piece</h2><span class="muted small">Tap to listen</span></div>${words(s)}<div class="pattern-note">${icon('sparkles',16)}<span>${esc(s.patternNote)}</span></div></section>`}</div>${sidebar()}</div>`;}
  async function shadowLoop(){if(runKind==='shadow'){stopRun();return;}stopRun();const controller=new AbortController();run=controller;runKind='shadow';updateTransport();const signal=controller.signal;let completedSentences=0;try{do{const list=currentDeck(),s=list[ui.index];if(!s)break;for(let n=0;n<(S.settings.inputOnly?1:S.settings.shadowReps)&&!signal.aborted;n++){playerStatus(S.settings.inputOnly?'Follow the meaning':`Listen ${n+1} of ${S.settings.shadowReps}`,0);const result=await play(s.ttsText,{signal});if(signal.aborted||!result?.completed)return;S.passes[s.id]=(S.passes[s.id]||0)+1;S.progress=RIProgress.recordListen(S.progress,s.id,day());touch(S.settings.inputOnly?'input':'shadow',s.id);await pauseGap(S.settings.inputOnly?700:S.settings.shadowGap,signal,S.settings.inputOnly?'Next listen':'Your turn');}if(signal.aborted)break;completedSentences++;if(S.settings.sessionSize!=='all'&&completedSentences>=Number(S.settings.sessionSize)){ui.index=(ui.index+1)%list.length;save();toast(`${completedSentences} sentences listened to. Your progress is saved.`);break;}if(ui.index>=list.length-1){if(ui.stage!==3){toast('Island complete. A little more natural each time.');break;}ui.index=0;}else ui.index++;ui.word=null;ui.peek=false;render();}while(!signal.aborted);}finally{if(run===controller){run=null;runKind='';render();}}}
  function recallDeck(){if(!ui.recallQueue.length){ui.recallQueue=shuffle(studyDeck().map(x=>x.id));if(S.settings.sessionSize!=='all')ui.recallQueue=ui.recallQueue.slice(0,Number(S.settings.sessionSize));}return ui.recallQueue;}
  const recallSentence=()=>all().find(s=>s.id===recallDeck()[ui.recallAt]);
  function recall(){const ids=recallDeck(),s=recallSentence();return header('Make it come to you.','A thought in English. A sentence in your own voice.','FROM UNDERSTANDING TO SPEAKING')+studyStrip(s)+`<div class="study-layout"><div class="main-column">${learningControls()}<div class="subnav"><button class="subtab ${ui.recallMode==='cards'?'active':''}" data-action="recall-mode" data-mode="cards">${icon('book',17)}Recall cards</button><button class="subtab ${ui.recallMode==='audio'?'active':''}" data-action="recall-mode" data-mode="audio">${icon('headphones',17)}Audio recall</button></div>${!s?`<section class="card empty-state">${icon('check',36)}<h2>${ids.length?'You showed up. That counts.':'Start with a few sentences.'}</h2><p>${ids.length?`${ui.grades.filter(g=>g===3).length} easy · ${ui.grades.filter(g=>g===2).length} hard · ${ui.grades.filter(g=>g===1).length} missed`:'Choose an island, or add sentences in Islands.'}</p><button class="btn primary" data-action="recall-restart">Practise again</button></section>`:`<section class="card study-card recall-card"><div class="card-top"><span class="tag">${icon('mic',15)} ${ui.recallMode==='audio'?'Hands-free recall':'Say it out loud'}</span><div class="card-actions"><span class="counter">${ui.recallAt+1} <span>/ ${ids.length}</span></span>${favButton(s)}</div></div><div class="sentence-body"><div class="sentence-overline">HOW WOULD YOU SAY THIS?</div><h2 class="recall-prompt">${esc(s.english)}</h2>${ui.englishButton(s.id,'Hear English')}${ui.reveal?`<div class="kana recall-answer" lang="ja">${kanji.sentence(s)}</div>${S.settings.romaji?`<p class="romaji">${esc(romaji(s))}</p>`:''}`:ui.hint?`<p class="hint-text" lang="ja">${esc(s.tokens[0].kana)} …</p>`:'<div class="thinking-dots" aria-hidden="true"><i></i><i></i><i></i></div>'}</div><div class="player-caption"><span id="player-status">${ui.recallMode==='audio'?'English → thinking time → Japanese':'Give yourself a moment. You know more than you think.'}</span></div><div class="progress-track"><div class="progress-fill" id="loop-progress"></div></div>${ui.recallMode==='audio'?`<div class="transport"><button class="btn primary" data-action="handsfree-start">${icon(runKind==='handsfree'?'pause':'play')}${runKind==='handsfree'?'Pause audio recall':'Start audio recall'}</button></div><div class="control-settings">${field('Thinking time',select('handsFreeGap',[[1500,'1.5 seconds'],[2500,'2.5 seconds'],[3000,'3 seconds'],[4000,'4 seconds']]))}${field('Japanese answer',select('handsFreeJpReps',[[1,'1 time'],[2,'2 times']]))}${field('Speed',select('speed',[[0.7,'0.7×'],[0.8,'0.8×'],[0.9,'0.9×'],[1,'1.0×'],[1.1,'1.1×']]))}</div><p class="small muted center">Audio recall does not grade your speaking automatically.</p>${backgroundPanel('recall')}`:!ui.reveal?`<div class="transport recall-tools"><button class="btn" data-action="hint">${icon('sparkles',16)}First-word hint</button><button class="btn primary" data-action="reveal">Reveal answer ${icon('arrow-right',18)}</button><button class="btn" data-action="mic-check">${icon('mic',17)}Mic check</button></div><div id="mic-feedback" class="mic-feedback" aria-live="polite"></div>`:`<div class="grade-question">How did that feel?</div><div class="grade-buttons"><button class="btn grade missed" data-action="grade" data-grade="1"><span>Missed</span><small>Back in a few cards · 1</small></button><button class="btn grade hard" data-action="grade" data-grade="2"><span>Hard</span><small>Keep practising · 2</small></button><button class="btn grade easy" data-action="grade" data-grade="3"><span>Easy</span><small>Felt natural · 3</small></button></div><div class="center"><button class="btn text-btn" data-action="recall-replay">${icon('volume',16)}Listen again</button></div>`}</section>${ui.reveal?`<section class="card breakdown"><h2 class="section-title">The building blocks</h2>${words(s)}<p class="pattern-note">${esc(s.patternNote)}</p></section>`:''}`}</div>${sidebar()}</div>`;}
  function revealRecall(){const s=recallSentence();if(!s)return;ui.reveal=true;render();if(S.settings.autoAudio)single(s.ttsText);}
  function gradeRecall(g){const s=recallSentence();if(!s||!ui.reveal||ui.recallMode!=='cards')return;if(g===1){S.speaking[s.id]=0;ui.recallQueue.splice(Math.min(ui.recallAt+3,ui.recallQueue.length),0,s.id);}else if(g===2)S.speaking[s.id]=Math.max(1,(S.speaking[s.id]||0)-1);else if(!ui.hint)S.speaking[s.id]=Math.min(3,(S.speaking[s.id]||0)+1);if(g===3&&ui.hint)toast('Saved as supported practice. Try without a hint when you are ready.');touch('recall',s.id);ui.grades.push(g);stopRun();ui.recallAt++;ui.reveal=false;ui.hint=false;ui.word=null;save();render();}
  async function handsfree(){if(runKind==='handsfree'){stopRun();return;}stopRun();const controller=new AbortController();run=controller;runKind='handsfree';const signal=controller.signal;try{while(!signal.aborted){const s=recallSentence();if(!s)break;ui.reveal=false;render();playerStatus('Listen to the English prompt');let r=await play(s.english,{lang:'en-GB',speed:1,signal});if(!r?.completed||signal.aborted)break;await pauseGap(S.settings.handsFreeGap,signal,'Say it in Japanese');if(signal.aborted)break;ui.reveal=true;render();playerStatus('Listen, then say it again');for(let i=0;i<S.settings.handsFreeJpReps&&!signal.aborted;i++){r=await play(s.ttsText,{signal});if(!r?.completed)break;if(i+1<S.settings.handsFreeJpReps)await pauseGap(1500,signal);}if(!r?.completed||signal.aborted)break;touch('recall',s.id);await pauseGap(1500,signal,'Next sentence');if(signal.aborted)break;ui.recallAt++;}}finally{if(run===controller){run=null;runKind='';render();}}}
  function startPractice(mode=ui.practice?.mode||'blank',review=null,firstId=null){stopRun();const list=review?.length?review:studyDeck().map(s=>s.id);let ids=firstId&&list.includes(firstId)?[firstId,...shuffle(list.filter(id=>id!==firstId))]:shuffle(list);if(!review&&S.settings.practiceRound!=='continuous')ids=ids.slice(0,Number(S.settings.practiceRound));ui.practice={mode,ids,at:0,correct:0,missed:[],answered:false,chosen:null,tiles:[],hint:false,options:[],review:!!review,round:S.settings.practiceRound,tokenOrder:[],sequence:++practiceSequence};prepareQuestion();render();if(mode==='listening'&&S.settings.autoAudio)playPractice();}
  const practiceSentence=()=>all().find(s=>s.id===ui.practice?.ids[ui.practice.at]);
  function meaningOptions(s){
    const list=all().filter(x=>x.english!==s.english&&!course.retired(x.islandId));
    // Prefer related answers so the learner needs to understand the detail.
    const pool=[...shuffle(list.filter(x=>x.islandId===s.islandId)),...shuffle(list.filter(x=>x.level===s.level)),...shuffle(list)];
    const choices=[...new Set(pool.map(x=>x.english))];
    if(choices.length<3)for(const x of shuffle(D.sentences))if(x.english!==s.english&&!choices.includes(x.english))choices.push(x.english);
    return choices.slice(0,3);
  }
  function prepareQuestion(){const p=ui.practice,s=practiceSentence();if(!s)return;p.answered=false;p.heard=false;p.chosen=null;p.tiles=[];p.hint=false;p.tokenOrder=shuffle(s.tokens.map((_,i)=>i));p.options=p.mode==='blank'?shuffle([...new Set([s.tokens[s.blankIndex].kana,...s.distractors])]).slice(0,4):shuffle([s.english,...meaningOptions(s)]);ui.word=null;}
  function practice(){if(!ui.practice){const ids=shuffle(studyDeck().map(s=>s.id));let qs=[...ids];if(S.settings.practiceRound!=='continuous')qs=qs.slice(0,Number(S.settings.practiceRound));ui.practice={mode:'blank',ids:qs,at:0,correct:0,missed:[],answered:false,chosen:null,tiles:[],hint:false,options:[],review:false,round:S.settings.practiceRound,sequence:++practiceSequence};prepareQuestion();}const p=ui.practice,s=practiceSentence();return header('Let the pieces click.','Small challenges for the sentences you want to keep.','PRACTISE WITH PURPOSE')+studyStrip(s)+`<div class="practice-top"><div class="subnav">${[['blank','Fill blank'],['builder','Builder'],['meaning','Meaning'],['listening','Listening']].map(([id,n])=>`<button class="subtab ${p.mode===id?'active':''}" data-action="practice-mode" data-mode="${id}">${n}</button>`).join('')}</div>${field('Round',select('practiceRound',[['2','2 sentences'],['5','5 sentences'],['10','Up to 10 sentences'],['continuous','Continuous']]))}</div><div class="study-layout"><div class="main-column">${!s?`<section class="card empty-state">${icon('check',36)}<h2>${p.ids.length?'A little more connected.':'This island needs some sentences.'}</h2>${p.ids.length?`<div class="round-score">${Math.round(p.correct/p.ids.length*100)}<small>%</small></div><p>${p.correct} of ${p.ids.length} correct · ${new Set(p.missed).size} sentences to revisit</p><div class="transport"><button class="btn primary" data-action="practice-restart">Start another round</button>${p.missed.length?'<button class="btn" data-action="practice-review">Review missed</button>':''}</div>`:'<button class="btn primary" data-action="tab" data-tab="islands">Explore islands</button>'}</section>`:`<section class="card study-card practice-card"><div class="card-top"><span class="tag">${esc(allIslands().find(x=>x.id===s.islandId)?.name||island().name)} · ${s.level}</span><div class="card-actions"><span class="counter">${p.at+1}<span>${p.round!=='continuous'||p.review?' / '+p.ids.length:' · continuous'}</span></span>${favButton(s)}</div></div><div class="practice-body">${p.mode==='blank'?`<p class="question-label">Choose the missing piece.</p><div class="kana blank-kana" lang="ja">${s.tokens.map((t,i)=>i===s.blankIndex?'<span class="blank-slot">'+(p.answered?esc(t.kana):'•••')+'</span>':esc(t.kana)).join(S.settings.spacing?' ':'')}。</div><p class="english">${esc(s.english)}</p>${ui.englishButton(s.id,'Hear English')}`:p.mode==='builder'?`<p class="question-label">Rebuild the study sentence.</p><h2 class="recall-prompt">${esc(s.english)}</h2>${ui.englishButton(s.id,'Hear English')}<div class="builder-slots" aria-label="Your sentence">${p.tiles.length?p.tiles.map((idx,i)=>`<button class="tile placed" data-action="remove-tile" data-index="${i}" ${p.answered?'disabled':''} lang="ja">${esc(s.tokens[idx].kana)}</button>`).join(''):'<span class="muted">Use the word order from your study sentence.</span>'}</div><div class="builder-bank">${p.tokenOrder.map(idx=>`<button class="tile" data-action="tile" data-index="${idx}" ${p.tiles.includes(idx)||p.answered?'disabled':''} lang="ja">${esc(s.tokens[idx].kana)}</button>`).join('')}</div><div class="builder-actions"><button class="btn" data-action="builder-undo" ${p.answered?'disabled':''}>${icon('undo',16)}Undo</button><button class="btn" data-action="builder-clear" ${p.answered?'disabled':''}>Clear</button><button class="btn primary" data-action="builder-check" ${p.answered||p.tiles.length!==s.tokens.length?'disabled':''}>Check sentence ${icon('check',17)}</button></div>`:p.mode==='meaning'?`<p class="question-label">What does this sentence mean?</p><div class="kana" lang="ja">${kanji.sentence(s)}</div><button class="btn text-btn" data-action="practice-audio">${icon('volume',17)}Listen</button>`:`<p class="question-label">Listen, then choose the meaning.</p><button class="listen-orb" data-action="practice-audio" aria-label="Play Japanese sentence">${icon('volume',36)}</button>${p.hint||p.answered?`<div class="kana hint-kana" lang="ja">${kanji.sentence(s)}</div>`:'<button class="btn text-btn" data-action="practice-hint">Reveal kana hint</button>'}`}${p.mode!=='builder'?`<div class="options-grid ${p.mode==='blank'?'kana-options':''}">${p.options.map((o,i)=>`<button class="option ${p.answered&&o===(p.mode==='blank'?s.tokens[s.blankIndex].kana:s.english)?'correct':p.answered&&p.chosen===i?'wrong':''}" data-action="answer" data-index="${i}" ${p.answered||(p.mode==='listening'&&!p.hint&&!p.heard)?'disabled':''}><span class="option-key">${i+1}</span><span ${p.mode==='blank'?'lang="ja"':''}>${esc(o)}</span>${p.answered&&o===(p.mode==='blank'?s.tokens[s.blankIndex].kana:s.english)?icon('check',18):''}</button>`).join('')}</div>`:''}</div>${p.answered?`<div class="feedback ${p.wasCorrect?'good':'bad'}" role="status"><strong>${p.wasCorrect?'That’s it. Nicely connected.':'Keep this one. It will get easier.'}</strong><div class="feedback-kana" lang="ja">${kanji.sentence(s)}</div><p>${esc(s.patternNote)}</p>${p.mode==='meaning'||p.mode==='listening'?ui.englishButton(s.id,'Hear English'):''}<button class="btn ${p.wasCorrect?'primary':''}" data-action="practice-next">${p.at===p.ids.length-1&&p.round!=='continuous'?'See your round':'Next question'} ${icon('arrow-right',17)}</button></div>`:''}</section>${p.answered?`<section class="card breakdown"><h2 class="section-title">Get to know each word</h2>${words(s)}</section>`:''}`}</div>${sidebar()}</div>`;}
  function answerPractice(index){const p=ui.practice,s=practiceSentence();if(!s||p.answered||(p.mode==='listening'&&!p.hint&&!p.heard)||(p.mode!=='builder'&&p.options[index]===undefined))return;const correct=p.mode==='builder'?p.tiles.length===s.tokens.length&&p.tiles.every((idx,i)=>s.tokens[idx].kana===s.tokens[i].kana):p.options[index]===(p.mode==='blank'?s.tokens[s.blankIndex].kana:s.english);p.chosen=index;p.answered=true;p.wasCorrect=correct;if(correct){p.correct++;S.comprehension[s.id]=Math.min(3,(S.comprehension[s.id]||0)+1);}else{p.missed.push(s.id);S.comprehension[s.id]=Math.max(0,(S.comprehension[s.id]||0)-1);}S.progress=RIProgress.recordCheck(S.progress,s.id,{correct,mode:p.mode,hinted:p.hint,day:day()});touch('practice',s.id);render();if(S.settings.autoAudio)single(s.ttsText);}
  function nextPractice(){const p=ui.practice;if(!p?.answered)return;stopRun();p.at++;if(p.at===p.ids.length&&p.round==='continuous'&&!p.review)p.ids.push(...shuffle(studyDeck().map(s=>s.id)));prepareQuestion();save();render();if(p.mode==='listening'&&S.settings.autoAudio)playPractice();}
  async function playPractice(){
    const s=practiceSentence(),p=ui.practice,at=p?.at;
    if(!s)return;
    stopRun();
    const result=await play(s.ttsText,{lang:'ja-JP'});
    if(result?.completed&&p===ui.practice&&p.at===at&&p.mode==='listening'&&!p.answered&&S.tab==='practice'){
      p.heard=true;
      S.passes[s.id]=(S.passes[s.id]||0)+1;
      S.progress=RIProgress.recordListen(S.progress,s.id,day());touch('input',s.id);
      render();
    }
  }
  function storyLines(){const lines=D.monologues[ui.monologue].lines;return ui.storySpan==='all'?lines:lines.slice(0,Number(ui.storySpan));}
  function storyView(){
    const story=D.monologues[ui.monologue],lines=storyLines(),saved=S.storyProgress[story.id]||{steps:[],listens:0};
    return `<div class="subnav story-tabs" aria-label="Choose a story">${D.monologues.map((m,i)=>`<button class="subtab ${ui.monologue===i?'active':''}" data-action="monologue" data-index="${i}">${esc(m.title)}</button>`).join('')}</div><p class="muted">${esc(story.description)} Start with enough context to follow the message; add more when it feels comfortable.</p><div class="story-steps" role="group" aria-label="Connected speech length">${[[2,'Two sentences'],[4,'Four sentences'],['all','Whole story']].map(([v,label])=>`<button class="btn ${ui.storySpan===v?'selected':''}" data-action="story-span" data-value="${v}" aria-pressed="${ui.storySpan===v}">${saved.steps.includes(v==='all'?story.lines.length:v)?icon('check',16):''}${label}</button>`).join('')}</div><div class="story-passage" lang="ja">${lines.map((l,i)=>`<p class="kana story-line" data-pattern-card="${i}">${kanji.writing(l.ttsText||l.tts,l.kana)}</p>`).join('')}</div><button class="btn" data-action="story-english" aria-expanded="${ui.storyEnglish}">${icon('eye',16)}${ui.storyEnglish?'Hide English support':'Show English support'}</button>${ui.storyEnglish?`<div class="story-translation">${lines.map((l,i)=>`<p>${esc(l.english)} <button class="btn" data-action="pattern-english" data-index="${i}">${icon('volume',16)} English</button></p>`).join('')}</div>`:''}<div class="story-check"><button class="btn primary" data-action="story-followed">${icon('check',17)}I followed these ${lines.length} sentences</button><p class="small muted">${saved.steps.includes(lines.length)?'You marked this step as understood. Revisit it whenever you want.':'A personal check-in. It does not award a tested known label.'} Speaking is optional.</p></div>`;
  }
  function patterns(){const v=D.verbs[ui.verb];return header('From a sentence to a story.','Follow the meaning, add a little more, and speak when you want to.','CONNECTED JAPANESE AT YOUR PACE')+`<div class="subnav pattern-tabs">${[['monologues','Connected stories'],['matrix','Verb patterns'],['escalator','Build it up']].map(([id,n])=>`<button class="subtab ${ui.pattern===id?'active':''}" data-action="pattern-tab" data-mode="${id}">${n}</button>`).join('')}</div><section class="card pattern-shell"><div class="pattern-toolbar"><div><h2 class="section-title">${ui.pattern==='matrix'?'Eight ways to make it yours':ui.pattern==='escalator'?'One sentence, six steps':'Two sentences. Then a little more.'}</h2><p class="muted">${ui.pattern==='matrix'?'Hear each form in a complete sentence.':ui.pattern==='escalator'?'Try a new sentence shape when you are ready.':'Stay with a familiar topic as the passage grows.'}</p></div><div class="toolbar-flex">${ui.pattern==='monologues'?'':`<button class="btn ${ui.mask?'selected':''}" data-action="mask" aria-pressed="${ui.mask}">${icon(ui.mask?'eye-off':'eye',17)}${ui.mask?'Recall mask on':'Recall mask'}</button>`}<button class="btn primary" data-action="pattern-play">${icon(runKind==='pattern'?'pause':'play',17)}${runKind==='pattern'?'Stop playing':ui.pattern==='monologues'?'Listen to this passage':'Shadow this set'}</button></div></div>${ui.pattern==='matrix'?`<div class="verb-picker">${D.verbs.map((x,i)=>`<button class="verb-tab ${ui.verb===i?'active':''}" data-action="verb" data-index="${i}"><strong lang="ja">${esc(x.kana)}</strong><span>${esc(x.english)}</span></button>`).join('')}</div><div class="pattern-grid">${v.forms.map((f,i)=>patternCard(f,i)).join('')}</div>`:ui.pattern==='escalator'?`<div class="escalator">${D.escalator.map((f,i)=>`<div class="escalator-row ${ui.step===i?'active':''}"><button class="step-number" data-action="step" data-index="${i}" aria-label="Step ${i+1}">${i+1}</button><div>${patternCard(f,i,true)}</div></div>`).join('')}</div>`:storyView()}<div class="player-caption pattern-player"><span id="player-status">${ui.pattern==='monologues'?'Enjoy the message. English support is there if you need it.':'Listen to the full set, then try it from memory when you feel ready.'}</span><span class="muted">${S.settings.speed}× speed</span></div><div class="progress-track"><div class="progress-fill" id="loop-progress"></div></div></section>${backgroundPanel('pattern')}`;}

  function patternCard(f,i){const hidden=ui.mask&&!ui.unmasked.has(i);return `<div class="pattern-card" data-pattern-card="${i}"><div class="card-top"><span class="pattern-label">${esc(f.label||f.title||'Step '+(i+1))}</span><button class="btn icon" data-action="pattern-audio" data-index="${i}" aria-label="Listen to ${esc(f.label||'sentence '+(i+1))}">${icon('volume',17)}</button></div>${hidden?`<button class="recall-mask" data-action="unmask" data-index="${i}">${icon('eye',17)}Tap to reveal kana</button>`:`<p class="pattern-kana" lang="ja">${kanji.writing(f.ttsText||f.tts,f.kana)}</p>`}<p class="pattern-english">${esc(f.english)}</p><button class="btn" data-action="pattern-english" data-index="${i}">${icon('volume',16)} English</button>${f.note?`<p class="pattern-small-note">${esc(f.note)}</p>`:''}</div>`;}
  const patternSet=()=>ui.pattern==='matrix'?D.verbs[ui.verb].forms:ui.pattern==='escalator'?D.escalator:storyLines();
  async function playPatterns(){
    if(runKind==='pattern'){stopRun();return;}stopRun();const controller=new AbortController();run=controller;runKind='pattern';updateTransport();const list=patternSet(),story=ui.pattern==='monologues'?D.monologues[ui.monologue]:null;let completed=0;
    try{for(let i=0;i<list.length&&!controller.signal.aborted;i++){document.querySelectorAll('[data-pattern-card]').forEach(el=>el.classList.toggle('is-playing',Number(el.dataset.patternCard)===i));playerStatus(`Sentence ${i+1} of ${list.length}`);const r=await play(list[i].ttsText,{signal:controller.signal});if(!r?.completed||controller.signal.aborted)break;completed++;if(story){const id=storySentenceId(story,i);S.passes[id]=(S.passes[id]||0)+1;S.progress=RIProgress.recordListen(S.progress,id,day());touch('input',id);}await pauseGap(story?650:S.settings.shadowGap,controller.signal,story?'Next sentence':'Your turn');}
      if(story&&completed===list.length&&!controller.signal.aborted){S.storyProgress[story.id]||={steps:[],listens:0,lastSeen:null};S.storyProgress[story.id].listens++;S.storyProgress[story.id].lastSeen=day();save();}
    }finally{if(run===controller){run=null;runKind='';render();}}
  }

  const vocab=()=>{const out=new Map();deck().forEach(s=>s.tokens.forEach(t=>{if(t.pos!=='particle'&&t.pos!=='punct'&&!out.has(t.kana))out.set(t.kana,t);}));return [...out.values()].sort((a,b)=>Number(!!S.vocabMissed[b.kana]&&S.vocabMissed[b.kana]<=day())-Number(!!S.vocabMissed[a.kana]&&S.vocabMissed[a.kana]<=day()));};
  const hubTools=[['jlpt','Extra practice'],['vocab','Word primer'],['lab','Input lab'],['coach','Speaking studio']];
  function islandNav(){
    const hub=S.tab==='course'?'course':ui.hub;
    const tab=([id,t])=>`<button class="subtab ${hub===id?'active':''}" data-action="hub" data-mode="${id}" aria-pressed="${hub===id}">${t}</button>`;
    return `<div class="hub-navigation island-nav"><div class="subnav" role="group" aria-label="Course islands and tools">
      ${tab(['course','Island map'])}${tab(['personal','My islands'])}
      <button class="subtab hub-shortcut ${hubTools.some(([k])=>k===hub)?'active':''}" data-action="hub-more" aria-expanded="${!!ui.hubMore}">More tools ${icon('chevron-down',14)}</button>
      <div class="hub-extras ${ui.hubMore?'expanded':''}">${hubTools.map(tab).join('')}</div></div></div>`;
  }
  function islandsView(){return islandNav()+header(hubTools.find(([k])=>k===ui.hub)?.[1]||'My islands','Practise your own sentences alongside the N5 to N2 islands.','RENSHUU ISLANDS')+(ui.hub==='personal'||ui.hub==='jlpt'?hubCards():ui.hub==='vocab'?vocabView():ui.hub==='lab'?labView():coachView());}
  function hubCards(){const list=allIslands().filter(x=>x.track===ui.hub);return `<div class="island-toolbar"><label class="search-bar">${icon('search',18)}<input id="island-search" type="search" placeholder="Find an island or a sentence…" value="${esc(ui.search)}" aria-label="Search islands and sentences"></label><button class="btn" data-action="open-modal" data-modal="manual">${icon('plus',17)}Add sentence</button><button class="btn primary" data-action="open-modal" data-modal="builder">${icon('plus',17)}New island</button></div><div id="island-results">${hubResults(list)}</div><div class="card library-tools"><div><h2 class="section-title">Take your learning with you.</h2><p class="muted">Send this island to Anki, share it as an island pack with apps such as KanaPanel, or keep a complete backup of your progress.</p></div><div class="toolbar-flex"><button class="btn" data-action="export-anki">${icon('download',16)}Anki</button><button class="btn" data-action="export-pack">${icon('download',16)}Island pack</button><button class="btn" data-action="import-pack">${icon('upload',16)}Import island pack</button><button class="btn" data-action="export-json">${icon('download',16)}Backup</button><button class="btn" data-action="import-json">${icon('upload',16)}Restore backup</button></div></div>`;}
  function hubResults(list=allIslands().filter(x=>x.track===ui.hub)){
    const hidden=list.filter(i=>course.retired(i.id));
    const shelf=hidden.length?'<details class="card route-fold"><summary>Skipped islands · '+hidden.length+'</summary>'+hidden.map(i=>'<div class="route-flex retired-row"><b>'+esc(i.name)+'</b>'+course.skipButton(i)+'</div>').join('')+'</details>':'';
    list=list.filter(i=>!course.retired(i.id));const q=ui.search.trim().toLowerCase(),filtered=list.filter(i=>(i.name+' '+i.kana+' '+i.description).toLowerCase().includes(q));const matches=q?all().filter(s=>!course.retired(s.islandId)&&(s.english+' '+kana(s)+' '+romaji(s)).toLowerCase().includes(q)).slice(0,30):[];return `<div class="island-grid">${filtered.map((i,j)=>{const sentences=all().filter(s=>i.id==='saved'?S.favorites.includes(s.id):s.islandId===i.id);return `<div class="shelf-item"><button class="island-card ${S.activeIslandId===i.id?'current':''}" data-action="choose-island" data-id="${i.id}"><div class="island-art" aria-hidden="true">${A.island(i.color,j%3)}</div><div class="island-card-body"><div class="island-meta"><span class="tag">${i.track==='jlpt'?i.level:i.id==='saved'?'YOUR COLLECTION':RI_BOOK.levels.includes(i.level)?i.level+' · YOUR ISLAND':'PERSONAL ISLAND'}</span>${S.activeIslandId===i.id?'<span class="current-dot" aria-label="Current island"></span>':icon('arrow-right',18)}</div><h2>${esc(i.name)}</h2><p class="island-kana" lang="ja">${esc(i.kana)}</p><p class="island-description">${esc(i.description)}</p><div class="island-bottom"><span>${sentences.length} sentences</span><span>${sentences.filter(s=>known(s.id)).length} known</span></div><div class="meter"><span style="width:${sentences.length?sentences.filter(s=>known(s.id)).length/sentences.length*100:0}%;background:${esc(i.color)}"></span></div></div></button>${i.id==='saved'?'':`<div class="route-actions shelf-actions">${walkLaunch(sentences[0]?.id,'Player')}${course.skipButton(i,true)}</div>`}</div>`;}).join('')}</div>${shelf}${matches.length?`<section class="card search-results"><h2 class="section-title">Matching sentences</h2>${matches.map(s=>`<button class="search-result" data-action="search-sentence" data-id="${s.id}"><span><b lang="ja">${kanji.sentence(s)}</b><small>${esc(s.english)}</small></span>${icon('arrow-right',17)}</button>`).join('')}</section>`:''}${!filtered.length&&!matches.length?'<div class="empty-state"><h2>No matches yet.</h2><p>Try another word, or create an island of your own.</p></div>':''}`;}
  function vocabView(){const list=vocab();if(!list.length)return '<section class="card empty-state"><h2>Words will appear here.</h2><p>Choose an island with sentences to begin.</p></section>';ui.vocabAt%=list.length;const w=list[ui.vocabAt],due=list.filter(w=>S.vocabMissed[w.kana]&&S.vocabMissed[w.kana]<=day()).length;return `<div class="vocab-layout"><section class="card study-card"><div class="card-top"><span class="tag">${esc(island().name)} · word primer</span><span class="counter">${ui.vocabAt+1} / ${list.length}</span></div><div class="sentence-body"><div class="sentence-overline">CAN YOU BRING THE WORD TO MIND?</div><h2 class="recall-prompt">${esc(w.meaning)}</h2><button class="btn" data-action="vocab-english">${icon('volume',16)} Hear English</button>${ui.vocabCovered?'<button class="recall-mask" data-action="vocab-reveal">'+icon('eye',18)+'Reveal the word</button>':`<div class="kana" lang="ja">${esc(w.kana)}</div><div class="romaji">${esc(w.romaji)} · ${esc(w.pos)}</div><button class="btn text-btn" data-action="vocab-play">${icon('volume',17)}Listen</button>`}</div><div class="grade-buttons"><button class="btn" data-action="vocab-miss">Practise tomorrow</button><button class="btn primary" data-action="vocab-known">I knew it ${icon('check',17)}</button></div><div class="vocab-navigation"><button class="btn icon" data-action="vocab-prev" aria-label="Previous word">${icon('arrow-left')}</button><span class="muted">${due} words due for review</span><button class="btn icon" data-action="vocab-next" aria-label="Next word">${icon('arrow-right')}</button></div></section><section class="card mnemonic-panel"><div class="section-kicker">A LITTLE HOOK FOR YOUR MEMORY</div><h2 class="section-title">Make it memorable.</h2><p class="muted">Write a sound association that works for you, or ask the AI for an idea.</p><textarea id="mnemonic-text" rows="5" placeholder="A familiar sound, a funny image…" aria-label="Your mnemonic">${esc(S.mnemonics[w.kana]||'')}</textarea><div class="toolbar-flex"><button class="btn" data-action="save-mnemonic">Save note</button><button class="btn primary" data-action="ai-mnemonic" ${ui.busy?'disabled':''}>${icon('sparkles',16)}${ui.busy?'Thinking…':'Find a sound hook'}</button></div><p class="small muted">AI sound hooks need a Gemini connection in Settings. They are memory cues, not pronunciation guides.</p><div class="word-chips vocab-all">${list.map((t,i)=>`<button class="word-chip ${ui.vocabAt===i?'active':''}" data-action="vocab-jump" data-index="${i}">${esc(t.kana)}${S.vocabMissed[t.kana]?' ·':''}</button>`).join('')}</div></section></div>`;}
  function labView(){return `<div class="studio-layout"><section class="card studio-card"><div class="studio-icon">${icon('headphones',30)}</div><h2>Make your next listen feel familiar.</h2><p class="muted">Bring a Japanese podcast or video transcript. Get a kana-only island of useful sentences and vocabulary before you listen.</p><label class="transcript-drop">${icon('upload',24)}<strong>${transcriptBuffer?'Transcript ready · '+transcriptBuffer.length+' characters':'Paste a Japanese transcript'}</strong><span>The original text stays hidden; only kana is shown in your island.</span><input id="transcript-input" type="password" autocomplete="off" aria-label="Paste the Japanese transcript here; original text is hidden" placeholder="Click here, then paste" value=""></label><div class="toolbar-flex"><button class="btn primary" data-action="prime-transcript" ${!transcriptBuffer||ui.busy?'disabled':''}>${icon('sparkles',17)}${ui.busy?'Building your island…':'Build a listening island'}</button>${transcriptBuffer?'<button class="btn" data-action="clear-transcript">Clear</button>':''}</div><p class="small muted">When you choose Build, the transcript is sent to Gemini using your connected key. Nothing is sent while you paste.</p></section><section class="card how-to-card"><div class="section-kicker">A SOFTER WAY INTO REAL JAPANESE</div><h2 class="section-title">Before you press play</h2><ol class="simple-steps"><li><b>Get a foothold.</b><span>Prime useful words in the Word primer.</span></li><li><b>Find the rhythm.</b><span>Shadow the new sentences a few times.</span></li><li><b>Listen for familiar shapes.</b><span>Return to the original audio with more to recognise.</span></li></ol><button class="btn" data-action="settings">Connect Gemini ${icon('arrow-right',16)}</button></section></div>`;}
  function coachView(){return `<div class="subnav"><button class="subtab ${!ui.chatMode?'active':''}" data-action="coach-mode" data-mode="monologue">One-minute speak</button><button class="subtab ${ui.chatMode?'active':''}" data-action="coach-mode" data-mode="chat">Conversation</button></div><div class="studio-layout"><section class="card studio-card"><div class="studio-icon">${icon('mic',30)}</div><h2>${ui.chatMode?'Keep the conversation going.':'A minute in your own words.'}</h2><p class="muted">${ui.chatMode?'Speak a turn, or type in kana. The coach replies after you finish, so you can take your time.':'Talk about your day, your plans, or something you enjoyed. Record your voice, then ask for a few useful corrections.'}</p>${ui.chatMode?`<div class="chat-log" aria-live="polite">${ui.chat.map((m,i)=>`<div class="chat-turn ${m.role}"><span class="chat-role">${m.role==='user'?'You':'Kana coach'}</span><p lang="ja">${esc(m.kana||'Your spoken turn')}</p>${m.english?`<small>${esc(m.english)}</small>`:''}${m.role==='assistant'?`<button class="btn icon" data-action="chat-play" data-index="${i}" aria-label="Play coach response">${icon('volume',16)}</button>`:''}</div>`).join('')||'<div class="muted">Try introducing yourself, or asking about the weekend.</div>'}</div>`:''}<textarea id="coach-text" rows="4" placeholder="Type in kana, or use the microphone to capture your words…" aria-label="Your Japanese in kana" data-kana-input>${esc(ui.coachText)}</textarea><div class="coach-recording"><span class="record-timer" id="record-timer">${ui.recording?String(Math.floor(ui.recordTime/60)).padStart(2,'0')+':'+String(ui.recordTime%60).padStart(2,'0'):'01:00'}</span><button class="btn" data-action="studio-record">${icon(ui.recording?'stop':'mic',18)}${ui.recording?'Finish speaking':'Record & transcribe'}</button>${ui.recordUrl&&ui.recordFor==='studio'?'<button class="btn" data-action="my-voice">'+icon('play',17)+'Listen to my take</button>':''}</div><div id="studio-status" class="small muted" aria-live="polite">${ui.coachText==='[Spoken transcript captured]'?'Your spoken words are ready for the coach.':''}</div><div class="toolbar-flex"><button class="btn primary" data-action="${ui.chatMode?'send-chat':'coach-review'}" ${ui.busy||ui.recording?'disabled':''}>${icon('sparkles',17)}${ui.busy?'Coach is thinking…':ui.chatMode?'Send my turn':'Get kana feedback'}</button>${ui.chatMode&&ui.chat.length?'<button class="btn" data-action="end-chat">Finish & review</button>':''}</div><p class="small muted">${ui.chatMode?'AI replies use Gemini. ':'Feedback uses Gemini. '}Microphone access is requested when you record. Browser speech recognition may use your browser’s online service.</p></section><section class="card coach-feedback"><div class="section-kicker">WORDS TO TAKE WITH YOU</div><h2 class="section-title">A little clearer each time.</h2>${ui.coachResults.length?ui.coachResults.map((r,i)=>`<article class="coach-correction"><p lang="ja">${esc(r.kana)}</p><p>${esc(r.english)}</p><small class="muted">${esc(r.note||'')}</small><div class="toolbar-flex"><button class="btn text-btn" data-action="coach-audio" data-index="${i}">${icon('volume',15)}Listen</button><button class="btn" data-action="coach-add" data-index="${i}">${icon('plus',16)}Add to my island</button></div></article>`).join(''):'<p class="muted">Your coach will suggest useful, natural sentences here. Keep any you want to practise again.</p><div class="studio-prompt"><span>Something to talk about</span><p>What does a good weekend look like for you?</p></div>'}</section></div>`;}
  function render(){document.body.dataset.theme=S.settings.dark?'dark':'light';document.body.classList.toggle('focus',ui.focus);document.documentElement.style.setProperty('--kana-size',S.settings.fontSize+'px');app.innerHTML=`<a class="skip-link" href="#main">Skip to practice</a><header class="topbar" id="topbar"><button class="island-trigger" data-action="island-picker" aria-haspopup="dialog" aria-expanded="${ui.popover}" aria-label="Choose an island. Current: ${esc(pickerCurrent().name)}">${icon('waves',20)}<span>${esc(pickerCurrent().name)}</span>${icon('chevron-down',14)}</button><nav class="tabs" aria-label="Study modes">${[['islands','Islands'],['walk','Player'],['shadow','Study'],['recall','Recall'],['practice','Practice'],['patterns','Patterns'],['exams','Exams'],['progress','Progress']].map(([id,label])=>`<button class="tab ${(['kanji','course'].includes(S.tab)?'islands':S.tab)===id?'active':''}" data-action="tab" data-tab="${id}" aria-current="${(['kanji','course'].includes(S.tab)?'islands':S.tab)===id?'page':'false'}">${label}</button>`).join('')}</nav><div class="top-actions"><button class="btn icon" data-action="focus" title="Focus mode (F)" aria-label="Enter focus mode">${icon('focus',17)}</button><button class="btn icon" data-action="settings" title="Settings & voices" aria-label="Settings and voices">${icon('settings',18)}</button></div></header>${ui.focus?'<button class="focus-return btn" data-action="focus">'+icon('focus',17)+'Exit focus <kbd>F</kbd></button>':''}<main class="shell" id="main" tabindex="-1">${S.tab==='kanji'?kanji.view()+'<button class="btn primary" hidden id="course-stop" data-action="course-stop">Stop audio</button>':S.tab==='walk'?walkView():S.tab==='course'||S.tab==='exams'?(S.tab==='course'?S.course.view==='dictionary'?dictionary.view():(S.course.view==='map'?islandNav():'')+course.view():exam.view())+'<button class="btn primary" hidden id="course-stop" data-action="course-stop">Stop audio</button>':S.tab==='shadow'?shadow():S.tab==='recall'?recall():S.tab==='practice'?practice():S.tab==='patterns'?patterns():S.tab==='progress'?progressView():islandsView()}<footer class="bottom-note"><span class="brand-mark">${icon('waves',18)}renshuu islands <span class="brand-separator">/</span> <span>little by little.</span></span><span id="save-status">${saveStatusText()}</span><span id="audio-status" aria-live="polite">${esc(audioStatus)}</span></footer><div class="keyboard-footer"><span><kbd>F</kbd> focus</span><span><kbd>R</kbd> replay</span><span><kbd>←</kbd><kbd>→</kbd> move</span><span>Made for your own pace.</span></div></main>`;renderOverlay();updateTransport();syncBackgroundUI();refreshDailyProgress();}
  function renderOverlay(){const previousFocus=document.activeElement;overlay.innerHTML=ui.drawer?settingsDrawer():ui.modal?modalView():ui.popover?islandPopover():'';const showing=ui.drawer||ui.modal||ui.popover;app.inert=!!showing;document.body.classList.toggle('overlay-open',!!showing);if(showing)requestAnimationFrame(()=>{const el=overlay.querySelector('[autofocus],button,input,select,textarea');if(!overlay.contains(document.activeElement))el?.focus();});else if(previousFocus&&previousFocus!==document.body&&previousFocus.closest('#overlay'))$('#main')?.focus({preventScroll:true});}
  function pickerCurrent(){
    return S.tab==='course'&&S.course.view==='map'?course.next()||island():island();
  }
  function pickerResults(query=''){
    const q=query.trim().toLowerCase(), selected=pickerCurrent();
    const pool=allIslands().filter(i=>!course.retired(i.id));
    const matches=pool.filter(i=>[i.level,i.name,i.kana,i.topic,i.grammar,i.description].join(' ').toLowerCase().includes(q));
    const recommended=[selected,...pool.filter(x=>x.track==='course'&&x.level===S.course.level&&x.id!==selected.id&&!S.course.passed[x.id]).slice(0,3)];
    function row(i){
      const core=course.lesson(i.id);
      return `<button class="island-picker-item ${i.id===selected.id?'active':''}" data-action="${core?'course-open':'pick-island'}" data-id="${esc(i.id)}">
        <span class="island-picker-icon" style="color:${esc(i.color)}">${icon(i.icon||'waves',20)}</span>
        <span><b>${esc(i.name)}</b><small>${esc(i.level)}${core?' · Island '+core.number:' · '+esc(i.kana)}</small></span>${i.id===selected.id?icon('check',17):''}</button>`;
    }
    const group=(title,items)=>items.length?`<div class="section-kicker">${title}</div><div class="island-picker-list">${items.map(row).join('')}</div>`:'';
    if(q)return group(matches.length+(matches.length===1?' match':' matches')+(matches.length>30?' · first 30':''),matches.slice(0,30))||'<p>No matching islands. Try a level or topic.</p>';
    return group('Continue studying',recommended.filter(i=>!course.retired(i.id)))+group('My islands',pool.filter(x=>x.track==='personal'&&x.id!==selected.id))+group('Extra practice',pool.filter(x=>x.track==='jlpt'&&x.id!==selected.id));
  }
  function islandPopover(){
    return `<div class="modal-overlay" data-dismiss="true"><section class="popover island-popover" role="dialog" aria-modal="true" aria-labelledby="island-picker-title">
      <div class="section-heading"><h2 id="island-picker-title">Choose an island</h2><button class="btn icon" data-action="close-overlay" aria-label="Close island picker">${icon('close')}</button></div>
      <input type="search" id="quick-islands" placeholder="Search islands by level or topic" aria-label="Search islands by level or topic">
      <div class="route-actions">${RI_BOOK.levels.map(level=>`<button class="btn" data-action="course-level" data-id="${level}">${level}</button>`).join('')}</div>
      <div id="quick-results">${pickerResults()}</div><button class="btn full" data-action="course-map">Browse all islands</button></section></div>`;
  }
  const inputField=(label,key,value='',type='text',placeholder='')=>`<label class="form-field"><span>${label}</span><input type="${type}" data-preference="${key}" value="${esc(value)}" placeholder="${esc(placeholder)}" autocomplete="off" ${type==='password'?'spellcheck="false"':''}></label>`;
  function settingsDrawer(){const p=S.settings.provider,voices=engine.voices().filter(v=>v.lang.startsWith('ja'));return `<div class="drawer-overlay" data-dismiss="true"><aside class="drawer" role="dialog" aria-modal="true" aria-labelledby="settings-title"><div class="drawer-header"><div><span class="section-kicker">MAKE YOURSELF AT HOME</span><h2 id="settings-title">Settings & voices</h2></div><button class="btn icon" data-action="close-overlay" aria-label="Close settings">${icon('close')}</button></div><section class="settings-section"><h3>Japanese writing</h3>${kanji.preferences()}<p class="small muted">Learned kanji appear in study as you unlock them. Exams use the original writing.</p><button class="btn" data-action="kanji-open">Learn kanji</button></section><section class="settings-section"><h3>Reading comfort</h3>${[['spacing','Space between words'],['romaji','Show romaji'],['dark','Dark appearance'],['autoAudio','Play answers automatically']].map(([k,label])=>`<label class="toggle-row"><span>${label}</span><input class="toggle" type="checkbox" data-setting="${k}" ${S.settings[k]?'checked':''}></label>`).join('')}<label class="form-field"><span>Kana text size <b>${S.settings.fontSize}px</b></span><input type="range" min="30" max="68" step="2" data-setting="fontSize" value="${S.settings.fontSize}"></label></section><section class="settings-section"><h3>Your listening voice</h3><p class="muted small">Device voices need no key. Neural voices require your own provider connection.</p>${field('Voice provider',select('provider',[['browser','Device voice · no key'],['gemini','Gemini neural voice'],['aivis','AivisSpeech · local'],['voicevox','VOICEVOX · local'],['azure','Azure Speech'],['openai','OpenAI speech'],['eleven','ElevenLabs']]))}${providerFields(p,voices)}<div class="toolbar-flex"><button class="btn" data-action="test-voice">${icon('volume',16)}Try Japanese</button><button class="btn" data-action="test-english">${icon('volume',16)}Try English</button><button class="btn" data-action="stop-audio">${icon('stop',16)}Stop</button></div><p class="small muted">Live English uses an English voice from your device. Screen-off tracks use the connected provider for both languages.</p><p class="small muted">API keys stay in this open session and are sent only to the provider you choose. They are excluded from backups. Connected services may charge for use.</p><div id="settings-audio-status" class="small status-line" aria-live="polite"></div></section><section class="settings-section"><h3>AI island tools</h3><p class="muted small">Island generation, the Input lab and the Kana coach use Gemini, independently of your listening voice.</p>${p==='gemini'?'':inputField('Gemini API key','geminiKey',secrets.geminiKey||'','password','Your key')}<p class="connection-pill">${secrets.geminiKey?'Key entered · ready to try':'No key entered'}</p></section><section class="settings-section"><h3>Offline audio</h3><p class="small muted">Generated audio is cached on this device. Device speech uses installed voices and cannot be downloaded here.</p><p id="cache-summary" class="small">${ui.cacheCount===null?'Checking saved audio…':`${ui.cacheCount} saved clips · ${((ui.cacheBytes||0)/1024/1024).toFixed(1)} MB`}</p><div class="toolbar-flex"><button class="btn" data-action="precache" ${p==='browser'||ui.busy?'disabled':''}>${icon('download',16)}${ui.busy?'Saving audio…':'Save this island’s audio'}</button><button class="btn" data-action="clear-cache" ${ui.busy?'disabled':''}>Clear saved audio</button></div><div id="cache-progress" class="small muted" aria-live="polite"></div></section><section class="settings-section"><h3>Small sessions & screen</h3>${field('Daily goal',select('dailyGoal',[[2,'2 sentences'],[5,'5 sentences'],[10,'10 sentences']]))}<label class="toggle-row"><span>Keep screen on during practice</span><input class="toggle" type="checkbox" data-setting="keepScreenOn" ${S.settings.keepScreenOn?'checked':''}></label><p class="small muted">This prevents automatic timeout while playback is active when supported. It cannot keep a manually locked screen awake.</p></section><section class="settings-section"><h3>Your data</h3><p data-save-status>${saveStatusText()}</p><button class="btn" data-action="tab" data-tab="progress">Open progress dashboard</button><div class="toolbar-flex"><button class="btn" data-action="export-json">${icon('download',16)}Export backup</button><button class="btn" data-action="import-json">${icon('upload',16)}Import backup</button></div><p class="small muted">Progress belongs to this browser. Keep a backup before clearing browser data or moving devices.</p><div class="toolbar-flex"><button class="btn" data-action="export-my-islands">${icon('download',16)}Export my islands</button><button class="btn" data-action="import-pack">${icon('upload',16)}Import island pack</button></div><p class="small muted">Island packs move islands between Renshuu Islands, KanaPanel and other apps. Importing adds or updates islands and never removes any.</p></section><div class="drawer-footer">Kana on the page. Standard Japanese only in the audio engine.</div></aside></div>`;}
  function providerFields(p,voices){if(p==='browser')return `<label class="form-field"><span>Japanese voice</span><select data-setting="browserVoiceURI"><option value="">Automatic · best available</option>${voices.map((v,i)=>`<option value="${esc(v.voiceURI)}" ${v.voiceURI===S.settings.browserVoiceURI?'selected':''}>Japanese voice ${i+1}${v.localService?' · on device':' · online'}</option>`).join('')}</select></label>${!voices.length?'<p class="small muted">No Japanese device voice detected yet. Your browser may load voices when you press Play. If none are available, choose a connected provider.</p>':''}`;if(p==='gemini')return inputField('Gemini API key','geminiKey',secrets.geminiKey||'','password')+field('Voice',select('geminiVoice',['Kore','Aoede','Puck','Charon','Fenrir','Leda','Orus','Zephyr']));if(p==='aivis'||p==='voicevox')return inputField('Local server URL',p+'Url',S.settings[p+'Url'])+inputField('Speaker ID',p+'Speaker',S.settings[p+'Speaker'])+`<button class="btn" data-action="load-speakers">Load available speakers</button>${ui.localSpeakers.length?`<label class="form-field"><span>Available speaker styles</span><select data-setting="${p}Speaker"><option value="">Choose a speaker</option>${ui.localSpeakers.map((s,i)=>`<option value="${esc(s.id)}" ${String(s.id)===String(S.settings[p+'Speaker'])?'selected':''}>Speaker ${i+1} · ID ${esc(s.id)}</option>`).join('')}</select></label>`:''}<p class="small muted">Your local server must allow requests from this app. Embedded previews may block local network connections.</p>`;if(p==='azure')return inputField('Azure Speech key','azureKey',secrets.azureKey||'','password')+inputField('Azure region','azureRegion',S.settings.azureRegion)+field('Voice',select('azureVoice',[['ja-JP-NanamiNeural','Nanami'],['ja-JP-KeitaNeural','Keita']]));if(p==='openai')return inputField('OpenAI API key','openaiKey',secrets.openaiKey||'','password')+field('Voice',select('openaiVoice',['coral','nova','alloy','ash','sage','shimmer']))+'<p class="small muted">This is an AI-generated voice.</p>';return inputField('ElevenLabs API key','elevenKey',secrets.elevenKey||'','password')+inputField('Native Japanese voice ID','elevenVoiceId',S.settings.elevenVoiceId);}
  function modalView(){if(ui.modal==='builder')return RIBuilder.modal({esc,icon,level:S.course.level,seed:ui.builderSeed});const manual=ui.modal==='manual';return `<div class="modal-overlay" data-dismiss="true"><section class="modal" role="dialog" aria-modal="true" aria-labelledby="modal-title"><div class="section-heading"><h2 id="modal-title">${manual?'A sentence you will actually use.':'Make an island of your own.'}</h2><button class="btn icon" data-action="close-overlay" aria-label="Close dialog" ${ui.busy?'disabled':''}>${icon('close')}</button></div>${manual?`<p class="muted">Add to ${esc(island().name)}. Keep visible Japanese in hiragana or katakana.</p><form id="manual-form"><label class="form-field"><span>English meaning</span><input id="manual-english" required maxlength="300" placeholder="I work from home."></label><label class="form-field"><span>Japanese in kana · separate words with spaces</span><textarea id="manual-kana" required rows="3" placeholder="いえ で はたらいて います" data-kana-input></textarea></label><label class="form-field"><span>Romaji · optional</span><input id="manual-romaji" maxlength="500" placeholder="ie de hataraite imasu"></label><label class="form-field"><span>A note to remember · optional</span><input id="manual-note" maxlength="400" placeholder="で marks where an action happens."></label><button class="btn primary" type="submit">${icon('plus',17)}Add sentence</button><p class="small muted">Your new sentence appears in Study and Recall. You can practise it immediately.</p></form>`:`<p class="muted">Describe a topic, a situation, or paste the English sentences you wish you could say.</p><form id="generate-form"><label class="form-field"><span>What would you like to talk about?</span><textarea id="generate-topic" required rows="5" maxlength="4000" placeholder="Ordering breakfast at a small café, asking about the menu, and paying by card…"></textarea></label><div class="prompt-chips">${['A weekend in Tokyo','Working from a café','Making plans with friends'].map(t=>`<button type="button" class="word-chip" data-action="topic-example" data-topic="${t}">${t}</button>`).join('')}</div><label class="form-field"><span>Challenge level</span><select id="generate-level"><option value="N5" ${S.course.level==='N5'?'selected':''}>N5 · supported everyday sentences</option><option value="N4" ${S.course.level==='N4'?'selected':''}>N4 · connect ideas and add detail</option><option value="N3" ${S.course.level==='N3'?'selected':''}>N3 · connected stories</option><option value="N2" ${S.course.level==='N2'?'selected':''}>N2 · opinions and inference</option></select></label><button class="btn primary" type="submit" ${ui.busy?'disabled':''}>${icon('sparkles',17)}${ui.busy?'Building your island…':'Generate my island'}</button><p class="small muted">Uses your Gemini connection. AI suggestions can make mistakes; review new sentences as you learn.</p></form>`}<div id="modal-error" class="form-error" role="status"></div></section></div>`;}
  let aiAbort=null, recordToken=0, recordPending=false, spokenTranscript='';
  function closeOverlay(){if(ui.busy&&aiAbort){aiAbort.abort();ui.busy=false;}ui.modal=null;ui.drawer=false;ui.popover=false;renderOverlay();}
  async function showSettings(){stopRun();stopRecording();ui.drawer=true;ui.modal=null;ui.popover=false;if(S.tab==='walk')render();else renderOverlay();const stats=await engine.cacheStats();ui.cacheCount=stats.count;ui.cacheBytes=stats.bytes;const el=$('#cache-summary');if(el)el.textContent=stats.available?`${stats.count} saved clips · ${(stats.bytes/1024/1024).toFixed(1)} MB`:'Audio storage is unavailable in this preview.';}
  function stopRecording(){recordToken++;recordPending=false;try{recognition?.stop();}catch{}recognition=null;if(recorder&&recorder.state!=='inactive')try{recorder.stop();}catch{}if(recordStream){recordStream.getTracks().forEach(t=>t.stop());recordStream=null;}clearInterval(recordInterval);ui.recording=false;}
  async function record(kind='shadow'){if(ui.recording){stopRecording();render();return;}if(recordPending)return;stopRun();if(!navigator.mediaDevices?.getUserMedia||!window.MediaRecorder){toast('Recording is unavailable in this preview. Open the HTML in a browser with microphone support.');return;}recordPending=true;const token=++recordToken,forId=kind==='studio'?'studio':kind==='retell'?'retell-'+S.course.unit:current()?.id;if(!forId){recordPending=false;return;}try{const stream=await navigator.mediaDevices.getUserMedia({audio:true});if(token!==recordToken){stream.getTracks().forEach(t=>t.stop());return;}recordStream=stream;const mime=['audio/webm;codecs=opus','audio/webm','audio/mp4'].find(t=>MediaRecorder.isTypeSupported(t));const rec=new MediaRecorder(stream,mime?{mimeType:mime}:undefined),chunks=[];recorder=rec;rec.ondataavailable=e=>{if(e.data.size)chunks.push(e.data);};rec.onstop=()=>{stream.getTracks().forEach(t=>t.stop());if(chunks.length){if(ui.recordUrl)URL.revokeObjectURL(ui.recordUrl);ui.recordUrl=URL.createObjectURL(new Blob(chunks,{type:rec.mimeType||'audio/webm'}));ui.recordFor=forId;}if(recorder===rec){recorder=null;ui.recording=false;clearInterval(recordInterval);render();}};rec.onerror=()=>{stopRecording();toast('The microphone could not finish the recording. Try again.');render();};ui.recording=true;ui.recordKind=kind;ui.recordTime=0;recordSeconds=0;rec.start();recordPending=false;render();if(kind==='studio')startTranscription();recordInterval=setInterval(()=>{ui.recordTime=++recordSeconds;const t=$('#record-timer');if(t)t.textContent=`${String(Math.floor(recordSeconds/60)).padStart(2,'0')}:${String(recordSeconds%60).padStart(2,'0')}`;const b=document.querySelector('[data-action="record"]');if(b&&ui.recording)b.innerHTML=icon('stop',17)+'Stop · '+recordSeconds+'s';if(recordSeconds>=60)stopRecording();},1000);}catch(e){recordPending=false;if(token!==recordToken)return;toast(e.name==='NotAllowedError'?'Microphone access was not granted. You can still listen and practise without recording.':'The microphone is unavailable. Check your browser permissions.');}}
  function startTranscription(){const Speech=window.SpeechRecognition||window.webkitSpeechRecognition;if(!Speech){const el=$('#studio-status');if(el)el.textContent='Your browser can record audio but cannot transcribe here. Type a kana transcript to get feedback.';return;}try{recognition=new Speech();recognition.lang='ja-JP';recognition.continuous=true;recognition.interimResults=false;spokenTranscript='';recognition.onresult=e=>{const text=Array.from(e.results).filter(r=>r.isFinal).map(r=>r[0].transcript).join(' ');spokenTranscript=text;ui.coachText=HAN.test(text)?'[Spoken transcript captured]':text;const el=$('#coach-text');if(el)el.value=ui.coachText;const st=$('#studio-status');if(st)st.textContent=HAN.test(text)?'Your spoken transcript is captured. Original text stays hidden until the coach returns kana.':'Your words have been captured.';};recognition.onerror=e=>{const st=$('#studio-status');if(st)st.textContent=e.error==='not-allowed'?'Speech recognition is blocked here. You can still type in kana.':'Transcription paused. Your voice recording can still be played back.';};recognition.start();}catch{const el=$('#studio-status');if(el)el.textContent='Transcription is unavailable here. Type your words in kana for feedback.';}}
  function micCheck(){
    const Speech=window.SpeechRecognition||window.webkitSpeechRecognition;
    if(!Speech){toast('Mic check is not supported by this browser. Say the sentence, then reveal and self-grade.');return;}
    const s=recallSentence();if(!s)return;stopRun();stopRecording();
    try{
      const rec=new Speech();recognition=rec;rec.lang='ja-JP';rec.interimResults=false;
      const status=msg=>{if(recognition!==rec)return;const el=$('#mic-feedback');if(el)el.textContent=msg;};
      status('Listening… say your Japanese answer.');
      rec.onresult=e=>{if(recognition!==rec||document.hidden)return;const t=e.results[0][0].transcript,clean=x=>x.replace(/[\s。、！？!?]/g,'');const matched=clean(t)===clean(s.ttsText)||clean(t)===clean(kana(s));status(matched?'Your words matched the sentence. Reveal it and judge your own speaking.':'Speech captured. Reveal the answer to compare. Recognition is not a pronunciation score.');};
      rec.onerror=e=>status(e.error==='not-allowed'?'Microphone permission is needed for mic check.':'No usable speech was captured. Try again, or reveal the answer.');
      rec.onend=()=>{if(recognition===rec)recognition=null;};rec.start();
    }catch{recognition=null;toast('Mic check is unavailable here. Reveal and self-grade instead.');}
  }

  async function withAI(work,onSuccess){if(ui.busy)return;const controller=new AbortController();aiAbort=controller;ui.busy=true;const targets=[...document.querySelectorAll('button[type="submit"], [data-action="prime-transcript"], [data-action="ai-mnemonic"], [data-action="coach-review"], [data-action="send-chat"], [data-action="end-chat"]')];targets.forEach(b=>{b.disabled=true;b.dataset.oldLabel=b.innerHTML;b.innerHTML='Working…';});try{const result=await work({...S.settings,...secrets,studyLevel:S.course.level},controller.signal);if(!controller.signal.aborted){ui.busy=false;aiAbort=null;onSuccess(result);}}catch(e){if(!controller.signal.aborted){const message=HAN.test(e.message||'')?'The generated content could not be used. Please try again.':e.message||'The AI service is unavailable. Check your connection in Settings.';const el=$('#modal-error');if(el)el.textContent=message;else toast(message);}}finally{if(aiAbort===controller){aiAbort=null;ui.busy=false;}targets.forEach(b=>{b.disabled=false;if(b.dataset.oldLabel)b.innerHTML=b.dataset.oldLabel;});}}
  function addGenerated(result){const valid=RI_AI.validateIsland(result),id='custom-'+Date.now().toString(36)+'-'+Math.random().toString(36).slice(2,6);S.customIslands.push({id,name:valid.name,kana:valid.kana||'わたしの しま',description:valid.description||'Words for your world.',icon:'leaf',color:'#9dbb8d',track:'personal',level:valid.sentences[0]?.level||'N5'});valid.sentences.forEach((s,i)=>S.customSentences.push({...s,id:id+'-'+i,islandId:id,level:s.level||'N5'}));resetIsland(id);S.settings.levelFilter='all';S.settings.deckFocus='learning';ui.stage=S.settings.listeningStage=1;ui.modal=null;ui.hub='personal';S.tab='shadow';save();render();toast(`Your island is ready. ${valid.sentences.length} new sentences to make yours.`);}
  function addManual(english,text,roman='',note='',tts=''){const stripped=text.trim().replace(/[。！？!?]+$/,''),parts=stripped.split(/\s+/).filter(Boolean);if(!english.trim()||!parts.length||!KANA.test(stripped))throw new Error('Enter an English meaning and Japanese written only in kana.');if(HAN.test(english+roman+note))throw new Error('Visible Japanese must use kana only.');let target=island().id;if(target==='saved'){let custom=S.customIslands.find(i=>i.id==='my-words');if(!custom){custom={id:'my-words',name:'My own words',kana:'わたしの ことば',description:'Sentences for the things you want to say.',icon:'leaf',color:'#9dbb8d',track:'personal',level:'Mixed'};S.customIslands.push(custom);}target=custom.id;}const rs=roman.trim().split(/\s+/);const tokens=parts.map((k,i)=>({kana:k,romaji:rs.length===parts.length?rs[i]:'',pos:'word',meaning:parts.length===1?english.trim():'Your phrase',tts:k==='は'?'わ':k==='を'?'お':k}));let idx=tokens.findIndex(t=>['は','を','に','で','が','と'].includes(t.kana));if(idx<0)idx=tokens.length-1;const alternatives=idx<tokens.length&&['は','を','に','で','が','と'].includes(tokens[idx].kana)?['は','を','に','で','が','と'].filter(x=>x!==tokens[idx].kana).slice(0,3):['わかります','ちがいます','おねがいします'].filter(x=>x!==tokens[idx].kana);while(alternatives.length<3)alternatives.push('すみません');const s={id:'sentence-'+Date.now().toString(36)+'-'+Math.random().toString(36).slice(2,5),islandId:target,level:RI_BOOK.levels.includes(island().level)?island().level:'N5',english:english.trim(),ttsText:tts||stripped.replace(/\s/g,'')+'。',blankIndex:idx,distractors:[...new Set(alternatives)],patternNote:note||'Your own sentence. Listen, then say it in your own voice.',tokens};S.customSentences.push(s);if(S.activeIslandId==='saved')S.favorites.push(s.id);save();return s;}
  function coachText(){const typed=$('#coach-text')?.value||ui.coachText;return typed==='[Spoken transcript captured]'?spokenTranscript:typed.trim();}
  async function reviewCoach(){const text=coachText();if(!text){toast('Record a short take or type your words in kana first.');return;}ui.coachText=$('#coach-text')?.value||ui.coachText;await withAI((settings,signal)=>RI_AI.coach(text,settings,signal),result=>{ui.coachResults=result;render();});}
  async function sendChat(){const text=coachText();if(!text){toast('Say or type a turn first.');return;}const visible=HAN.test(text)?'Your spoken turn':text;await withAI((settings,signal)=>RI_AI.chat([...ui.chat.map(m=>({role:m.role,text:m.ttsText})),{role:'user',text}],settings,signal),result=>{ui.chat.push({role:'user',kana:visible,ttsText:text},{...result,role:'assistant'});ui.coachText='';spokenTranscript='';render();single(result.ttsText);});}
  function tomorrow(){const d=new Date();d.setDate(d.getDate()+1);return `${d.getFullYear()}-${String(d.getMonth()+1).padStart(2,'0')}-${String(d.getDate()).padStart(2,'0')}`;}
  function exportFile(name,type,content,bom=true){const url=URL.createObjectURL(new Blob([(bom?'\ufeff':'')+content],{type})),a=document.createElement('a');a.href=url;a.download=name;document.body.append(a);a.click();a.remove();setTimeout(()=>URL.revokeObjectURL(url),5000);toast('Your export is ready.');}
  function islandPack(mine){const list=mine?S.customIslands.map(u=>({island:u,sentences:S.customSentences.filter(x=>x.islandId===u.id)})):[{island:island(),sentences:deck()}];return RIPack.fromIslands(list,new Date().toISOString());}
  function exportAnki(){const pack=islandPack(false);if(!pack.islands.length){toast('This island has no sentences to export yet.');return;}exportFile('Renshuu-Islands-'+RIPack.fileName(island().id)+'.anki.txt','text/plain;charset=utf-8',RIPack.anki(pack),false);}
  function exportPack(mine){const pack=islandPack(mine);if(!pack.islands.length){toast(mine?'You have no personal islands to export yet.':'This island has no sentences to export yet.');return;}exportFile(mine?'Renshuu-Islands-my-islands.island-pack.json':'Renshuu-Islands-'+RIPack.fileName(island().id)+'.island-pack.json','application/json',RIPack.stringify(pack),false);}
  function packSummary(r){const parts=[];if(r.added)parts.push(`${r.added} new island${r.added===1?'':'s'}`);if(r.updated)parts.push(`${r.updated} updated`);return `Island pack imported: ${parts.join(', ')}, ${r.lines} sentence${r.lines===1?'':'s'}.`+(r.skipped.length?` ${r.skipped.length} skipped. ${r.skipped[0]}`:'');}
  function importPack(){const input=document.createElement('input');input.type='file';input.accept='.json,application/json';input.onchange=async()=>{const file=input.files[0];if(!file)return;if(file.size>24*1024*1024){toast('That island pack is too large. Choose a file smaller than 24 MB.');return;}try{const pack=RIPack.parse(await file.text());const r=RIPack.merge(pack,{customIslands:S.customIslands,customSentences:S.customSentences,builtinIslandIds:new Set(D.islands.map(i=>i.id)),builtinSentenceIds:new Set([...D.sentences.map(x=>x.id),...D.monologues.flatMap(story=>story.lines.map((_,index)=>storySentenceId(story,index)))]),validateSentence,romanise:RIRomanise});S.customIslands=r.customIslands;S.customSentences=r.customSentences;ui.hub='personal';save();render();toast(packSummary(r));}catch(e){toast(e.message||'This island pack could not be imported. Nothing was changed.');}};input.click();}
  function safeVisible(value,max=1000){if(typeof value!=='string'||value.length>max||HAN.test(value)||/[<>]/.test(value))throw new Error('The backup contains invalid visible text. Only kana and plain English are allowed.');return value;}
  function validateSentence(s,islandIds){if(!s||typeof s!=='object'||!/^[-a-zA-Z0-9_]{1,100}$/.test(s.id)||!islandIds.has(s.islandId))throw new Error('The backup has an invalid sentence.');if(!Array.isArray(s.tokens)||s.tokens.length<1||s.tokens.length>50)throw new Error('A sentence has an invalid word list.');const tokens=s.tokens.map(t=>{if(!t||!KANA.test(t.kana)||String(t.kana).length>250)throw new Error('Japanese words must contain kana only.');return {kana:t.kana,romaji:safeVisible(t.romaji||'',300),pos:safeVisible(t.pos||'word',80),meaning:safeVisible(t.meaning||'',500),tts:typeof t.tts==='string'&&t.tts.length<=500?t.tts:t.kana};});if(!Number.isInteger(s.blankIndex)||s.blankIndex<0||s.blankIndex>=tokens.length||!Array.isArray(s.distractors)||s.distractors.length<1||s.distractors.length>8)throw new Error('A sentence has invalid practice options.');const distractors=[...new Set(s.distractors.map(x=>{if(typeof x!=='string'||!KANA.test(x)||x.length>250)throw new Error('Practice options must use kana.');return x;}))].filter(x=>x!==tokens[s.blankIndex].kana);if(!distractors.length)throw new Error('A sentence needs a distinct practice option.');return{id:s.id,islandId:s.islandId,english:safeVisible(s.english,1000),ttsText:typeof s.ttsText==='string'&&s.ttsText.length<=2000?s.ttsText:tokens.map(t=>t.kana).join('')+'。',blankIndex:s.blankIndex,distractors,patternNote:safeVisible(s.patternNote||'',1000),tokens,level:RI_BOOK.levels.includes(s.level)?s.level:'N5',...provenance(s)};}
  function provenance(s){const out={},origin=RIPack.cleanOrigin(s.origin),context=RIPack.cleanContext(s.context);if(origin)out.origin=origin;if(context)out.context=context;return out;}
  function normaliseBackup(raw){if(!raw||raw.version!==1||!Array.isArray(raw.customIslands)||!Array.isArray(raw.customSentences)||raw.customIslands.length>300||raw.customSentences.length>5000)throw new Error('This is not a supported Renshuu Islands backup.');const next=structuredClone(defaults),ids=new Set(D.islands.map(i=>i.id));next.customIslands=raw.customIslands.map(i=>{if(!i||!/^[-a-zA-Z0-9_]{1,90}$/.test(i.id)||ids.has(i.id)||i.id==='saved')throw new Error('The backup has duplicate or invalid islands.');ids.add(i.id);return{id:i.id,name:safeVisible(i.name,120),kana:KANA.test(i.kana)?i.kana:'わたしの しま',description:safeVisible(i.description||'',300),icon:'leaf',color:/^#[0-9a-f]{6}$/i.test(i.color)?i.color:'#9dbb8d',track:'personal',level:RI_BOOK.levels.includes(i.level)?i.level:'Mixed'};});const sentenceIds=new Set(D.sentences.map(s=>s.id));next.customSentences=raw.customSentences.map(s=>{const v=validateSentence(s,ids);if(sentenceIds.has(v.id))throw new Error('The backup has duplicate sentence IDs.');sentenceIds.add(v.id);return v;});for(const story of D.monologues)story.lines.forEach((_,index)=>sentenceIds.add(storySentenceId(story,index)));for(const key of ['comprehension','speaking','passes']){if(raw[key]&&typeof raw[key]==='object')for(const [id,value]of Object.entries(raw[key]))if(sentenceIds.has(id)&&Number.isFinite(value))next[key][id]=Math.min(key==='passes'?1000000:3,Math.max(0,Math.floor(value)));}next.favorites=Array.isArray(raw.favorites)?[...new Set(raw.favorites.filter(id=>sentenceIds.has(id)))]:[];for(const key of ['mnemonics','vocabMissed'])if(raw[key]&&typeof raw[key]==='object')for(const [k,v]of Object.entries(raw[key]).slice(0,10000))if(KANA.test(k)&&typeof v==='string'&&!HAN.test(v)&&v.length<3000&&(key==='mnemonics'||/^\d{4}-\d\d-\d\d$/.test(v)))next[key][k]=v;for(const [date,value]of Object.entries(raw.activity||{}).slice(-1000)){if(/^\d{4}-\d\d-\d\d$/.test(date)&&value&&typeof value==='object'){next.activity[date]={input:Math.max(0,Number(value.input)||0),shadow:Math.max(0,Number(value.shadow)||0),recall:Math.max(0,Number(value.recall)||0),practice:Math.max(0,Number(value.practice)||0),ids:Array.isArray(value.ids)?value.ids.filter(id=>sentenceIds.has(id)):[]};}}const settings=raw.settings||{};for(const k of ['spacing','romaji','autoAudio','dark','inputOnly','keepScreenOn'])if(typeof settings[k]==='boolean')next.settings[k]=settings[k];for(const [k,min,max]of [['fontSize',30,68],['speed',0.7,1.1],['shadowReps',1,5],['shadowGap',0,4000],['handsFreeGap',1500,4000],['handsFreeJpReps',1,2],['listeningStage',1,3]])if(Number.isFinite(settings[k]))next.settings[k]=Math.max(min,Math.min(max,settings[k]));if(['2','5','10','continuous'].includes(settings.practiceRound))next.settings.practiceRound=settings.practiceRound;
    if(['browser','gemini','aivis','voicevox','azure','openai','eleven'].includes(settings.provider))next.settings.provider=settings.provider;
    for(const k of ['geminiVoice','aivisSpeaker','voicevoxSpeaker','azureRegion','azureVoice','openaiModel','openaiVoice','elevenVoiceId'])if(typeof settings[k]==='string'&&settings[k].length<=200&&!HAN.test(settings[k])&&!/[<>\r\n]/.test(settings[k]))next.settings[k]=settings[k];
    if(typeof settings.browserVoiceURI==='string'&&settings.browserVoiceURI.length<=1000)next.settings.browserVoiceURI=settings.browserVoiceURI;
    for(const k of ['aivisUrl','voicevoxUrl']){try{const u=new URL(settings[k]);if(['http:','https:'].includes(u.protocol)&&['localhost','127.0.0.1','[::1]'].includes(u.hostname)&&!u.username&&!u.password)next.settings[k]=u.href.replace(/\/$/,'');}catch{}}
    next.activeIslandId=ids.has(raw.activeIslandId)||raw.activeIslandId==='saved'?raw.activeIslandId:'routine';next.course=course.normalise(raw.course,ids);next.exams=exam.sanitise(raw.exams);next.dictionary=dictionary.sanitise(raw.dictionary);next.walk=RIWalk.clean(raw.walk,sentenceIds);
    if(!raw.walk?.playerVersion&&next.walk.mode==='shadow'&&next.settings.shadowGap!==0)next.walk.mode='repeat';
    next.kanji=kanji.clean(raw.kanji);next.tab=['kanji','course','walk','exams','shadow','recall','practice','patterns','islands','progress'].includes(raw.tab)?raw.tab:'shadow';
    for(const [key,choices] of Object.entries({deckFocus:['learning','all','review'],levelFilter:['all',...RI_BOOK.levels],sessionSize:['2','5','all']}))if(choices.includes(settings[key]))next.settings[key]=settings[key];
    if([2,5,10].includes(settings.dailyGoal))next.settings.dailyGoal=settings.dailyGoal;
    next.progress=RIProgress.normalise(raw.progress,sentenceIds,next.comprehension);
    next.storyProgress={};for(const story of D.monologues){const entry=raw.storyProgress?.[story.id];if(entry&&typeof entry==='object')next.storyProgress[story.id]={steps:Array.isArray(entry.steps)?[...new Set(entry.steps.filter(n=>[2,4,story.lines.length].includes(n)))]:[],listens:Math.min(1000000,Math.max(0,Number(entry.listens)||0)),lastSeen:/^\d{4}-\d{2}-\d{2}$/.test(entry.lastSeen)?entry.lastSeen:null};}
    next.savedAt=typeof raw.savedAt==='string'&&Number.isFinite(Date.parse(raw.savedAt))?raw.savedAt:null;
    return next;}
  function importJSON(){const input=document.createElement('input');input.type='file';input.accept='.json,application/json';input.onchange=async()=>{const file=input.files[0];if(!file)return;if(file.size>24*1024*1024){toast('That backup is too large. Choose a file smaller than 8 MB.');return;}try{const raw=JSON.parse((await file.text()).replace(/^\uFEFF/,'')),next=normaliseBackup(raw);stopRun();stopRecording();const existing=recoveryRaw!==null?recoveryRaw:JSON.stringify({...S,version:1});try{localStorage.setItem(KEY+'-before-import',existing);}catch{}recoveryRaw=null;forgetTrack();trail=null;ui.walkUndo=null;S=next;ui.kanjiPage=null;ui.kanjiFrom=null;if(S.tab==='kanji')kanji.startPage();course.clearQuizUI();ui.index=0;ui.stage=S.settings.listeningStage;ui.recallQueue=[];ui.recallAt=0;ui.practice=null;ui.drawer=false;ui.modal=null;ui.popover=false;restoreCheckpoint();save();render();toast(storageOK?'Backup restored and saved on this device.':'Backup restored for this session. Saving is unavailable; keep your backup file.');}catch(e){toast(e.message||'This file could not be imported. Your current progress is unchanged.');}};input.click();}
  async function preCache(){if(ui.busy)return;stopRun();ui.busy=true;const ctrl=new AbortController();aiAbort=ctrl;const b=document.querySelector('[data-action="precache"]');if(b){b.disabled=true;b.textContent='Saving audio…';}try{const result=await engine.preCache(deck(),(done,total)=>{const el=$('#cache-progress');if(el)el.textContent=`Saved ${done} of ${total} sentences`;},ctrl.signal);if(result.completed)toast('This island’s audio is saved for offline replay.');const stats=await engine.cacheStats();ui.cacheCount=stats.count;ui.cacheBytes=stats.bytes;const el=$('#cache-summary');if(el)el.textContent=`${stats.count} saved clips · ${(stats.bytes/1024/1024).toFixed(1)} MB`;}catch(e){if(!ctrl.signal.aborted)toast(e.message||'Audio could not be saved.');}finally{ui.busy=false;if(aiAbort===ctrl)aiAbort=null;if(b){b.disabled=false;b.innerHTML=icon('download',16)+'Save this island’s audio';}}}
  async function clickAction(e){const button=e.target.closest('[data-action]');if(!button||button.disabled)return;const action=button.dataset.action,idx=Number(button.dataset.index),id=button.dataset.id;
    if(action.startsWith('kanji-')){
      if(S.tab==='walk'&&action==='kanji-sentence'&&trail?.ids[ui.walkVisible]?.id===id&&S.walk.id!==id){walkPoint(ui.walkVisible);save();}
      return kanji.handle(action.slice(6),id);
    }
    if(action==='listen-english')return hearEnglish(id);
    if(action.startsWith('walk-'))return walkAction(action.slice(5),id);
    if(S.tab==='walk'&&backgroundKind==='walk'&&['course-map','course-level','course-open','tab','pick-island'].includes(action))forgetTrack();
    if(action==='course-stop'){stopRun();return;}
    if(action.startsWith('wordlist-'))return dictionary.handle(action.slice(9),id);
    if(action.startsWith('exam-'))return exam.handle(action.slice(5),id);
    if(action.startsWith('course-'))return course.handle(action.slice(7),id);
    switch(action){
    case 'prepare-background':await prepareBackground(button.dataset.mode);break;
    case 'background-play':stopRun();stopRecording();await background.play();break;
    case 'background-pause':background.pause();break;
    case 'background-download':background.download();break;
    case 'background-cancel':background.stop();render();break;
    case 'difficulty':{
      if(!all().some(s=>s.id===id))break;stopRun();stopRecording();const value=button.dataset.value;
      S.progress=RIProgress.mark(S.progress,id,value,day());
      if(value==='easy'||value==='known')S.comprehension[id]=Math.max(2,S.comprehension[id]||0);
      if(value==='hard'||value==='learning')S.comprehension[id]=Math.min(1,S.comprehension[id]||0);
      ui.recallQueue=[];ui.recallAt=0;ui.practice=null;ui.index=Math.min(ui.index,Math.max(0,currentDeck().length-1));
      if(value==='hard'){ui.stage=1;S.settings.listeningStage=1;ui.peek=true;}
      save();render();toast(value==='easy'?'Parked as known · you marked. It stays in All and Known only.':value==='hard'?'Marked for support. English and word help are ready.':value==='learning'?'Marked as learning. Your listens and practice history are kept.':'Back in your learning sessions.');break;
    }
    case 'short-listening-check':S.tab='practice';S.settings.practiceRound='2';startPractice('listening');save();break;
    case 'two-story':stopRun();S.tab='patterns';ui.pattern='monologues';ui.monologue=1;ui.storySpan=2;ui.storyEnglish=false;save();render();break;
    case 'next-level':S.tab='shadow';S.settings.levelFilter='N4';ui.stage=1;setIsland('n4');break;
    case 'story-span':stopRun();ui.storySpan=button.dataset.value==='all'?'all':Number(button.dataset.value);save();render();break;
    case 'story-english':ui.storyEnglish=!ui.storyEnglish;render();break;
    case 'story-followed':{const story=D.monologues[ui.monologue],n=storyLines().length;S.storyProgress[story.id]||={steps:[],listens:0,lastSeen:null};const progress=S.storyProgress[story.id];if(!progress.steps.includes(n))progress.steps.push(n);progress.lastSeen=day();for(let i=0;i<n;i++)touch('input',storySentenceId(story,i));save();render();toast(`${n} connected sentences marked as followed. Your next step is ready when you are.`);break;}
    case 'protect-storage':{const el=document.querySelector('[data-storage-status]');if(!navigator.storage?.persist){if(el)el.textContent='This browser does not offer protected storage. Keep a downloaded backup.';break;}try{const protectedStorage=await navigator.storage.persist();if(el)el.textContent=protectedStorage?'Device storage protection is enabled. Clearing browser data still removes it; keep a backup.':'The browser did not grant storage protection. Progress still saves normally; keep a backup.';}catch{if(el)el.textContent='Storage protection is unavailable. You can still download a backup.';}break;}
    case 'tab':setTab(button.dataset.tab);break;
    case 'focus':ui.focus=!ui.focus;render();break;
    case 'settings':await showSettings();break;
    case 'close-overlay':closeOverlay();break;
    case 'island-picker':if(S.tab==='walk'){stopRun();render();}ui.popover=!ui.popover;renderOverlay();break;
    case 'pick-island':setIsland(id);break;
    case 'choose-island':S.tab='shadow';S.settings.deckFocus='learning';ui.stage=S.settings.listeningStage=1;setIsland(id);break;
    case 'stage':stopRun();ui.stage=Number(button.dataset.stage);S.settings.listeningStage=ui.stage;ui.index=0;ui.peek=false;save();render();break;
    case 'prev':nav(-1);break;
    case 'next':nav(1);break;
    case 'jump':{stopRun();stopRecording();S.settings.deckFocus='all';S.settings.levelFilter='all';const list=currentDeck();let at=list.findIndex(s=>s.id===id);if(S.tab!=='shadow'){S.tab='shadow';ui.stage=1;at=deck().findIndex(s=>s.id===id);}if(at<0){ui.stage=1;at=deck().findIndex(s=>s.id===id);}ui.index=Math.max(0,at);ui.word=null;ui.peek=false;render();break;}
    case 'peek':ui.peek=!ui.peek;render();break;
    case 'favorite':{const at=S.favorites.indexOf(id);if(at<0){S.favorites.push(id);toast('Saved to My collection.');}else S.favorites.splice(at,1);save();render();break;}
    case 'understood':{const s=current();if(s){S.comprehension[s.id]=Math.max(2,S.comprehension[s.id]||0);S.progress=RIProgress.mark(S.progress,s.id,'known',day());save();render();toast('Saved as known · you marked. It is available in Known only.');}break;}
    case 'word':{const s=all().find(x=>x.id===id);if(s?.tokens[idx]){ui.word=idx;render();await single(s.tokens[idx].tts||s.tokens[idx].kana);}break;}
    case 'shadow-start':await shadowLoop();break;
    case 'token-english':{
      const t=RIWalk.find(S,id)?.tokens[idx];
      if(t?.meaning)await single(t.meaning,'en-GB');
      break;
    }
    case 'vocab-english':{const w=vocab()[ui.vocabAt];if(w?.meaning)await single(w.meaning,'en-GB');break;}
    case 'pattern-english':{const s=patternSet()[idx];if(s?.english)await single(s.english,'en-GB');break;}
    case 'replay':{const s=current();if(s)await single(s.ttsText);break;}
    case 'record':await record(S.tab==='course'&&S.course.view==='retell'?'retell':'shadow');break;
    case 'my-voice':if(ui.recordUrl){stopRun();recordAudio=new Audio(ui.recordUrl);try{await recordAudio.play();}catch{toast('Recorded audio could not play here. Try opening the app in a browser.');}}break;
    case 'recall-mode':stopRun();ui.recallMode=button.dataset.mode;ui.reveal=false;ui.hint=false;render();break;
    case 'recall-restart':stopRun();ui.recallAt=0;ui.recallQueue=[];ui.grades=[];ui.reveal=false;ui.hint=false;render();break;
    case 'hint':ui.hint=true;render();break;
    case 'reveal':revealRecall();break;
    case 'grade':gradeRecall(Number(button.dataset.grade));break;
    case 'recall-replay':{const s=recallSentence();if(s)await single(s.ttsText);break;}
    case 'handsfree-start':await handsfree();break;
    case 'mic-check':micCheck();break;
    case 'practice-mode':startPractice(button.dataset.mode,null,practiceSentence()?.id);break;
    case 'practice-restart':startPractice();break;
    case 'practice-review':startPractice(ui.practice.mode,[...new Set(ui.practice.missed)]);break;
    case 'answer':answerPractice(idx);break;
    case 'practice-next':nextPractice();break;
    case 'practice-hint':ui.practice.hint=true;render();break;
    case 'practice-audio':await playPractice();break;
    case 'tile':if(!ui.practice.answered&&!ui.practice.tiles.includes(idx)){ui.practice.tiles.push(idx);render();}break;
    case 'remove-tile':if(!ui.practice.answered){ui.practice.tiles.splice(idx,1);render();}break;
    case 'builder-undo':if(!ui.practice.answered){ui.practice.tiles.pop();render();}break;
    case 'builder-clear':if(!ui.practice.answered){ui.practice.tiles=[];render();}break;
    case 'builder-check':answerPractice(-1);break;
    case 'pattern-tab':stopRun();ui.pattern=button.dataset.mode;ui.unmasked.clear();render();break;
    case 'verb':stopRun();ui.verb=idx;ui.unmasked.clear();render();break;
    case 'mask':ui.mask=!ui.mask;ui.unmasked.clear();render();break;
    case 'unmask':ui.unmasked.add(idx);render();break;
    case 'pattern-audio':if(patternSet()[idx])await single(patternSet()[idx].ttsText);break;
    case 'pattern-play':await playPatterns();break;
    case 'step':ui.step=idx;ui.unmasked.add(idx);render();break;
    case 'monologue':stopRun();ui.monologue=idx;ui.unmasked.clear();render();break;
    case 'hub-more':ui.hubMore=!ui.hubMore;render();break;
    case 'hub':ui.hubMore=false;ui.filters=null;stopRun();stopRecording();ui.hub=button.dataset.mode;ui.search='';ui.word=null;S.tab=ui.hub==='course'?'course':'islands';S.course.view='map';save();render();window.scrollTo?.({top:0,behavior:'instant'});break;
    case 'search-sentence':{const s=all().find(s=>s.id===id);if(s){S.tab='shadow';ui.stage=1;S.settings.deckFocus='all';S.settings.levelFilter='all';setIsland(s.islandId);ui.index=deck().findIndex(x=>x.id===id);render();}break;}
    case 'open-modal':if(button.dataset.modal==='builder'){openBuilder();break;}ui.modal=button.dataset.modal;ui.drawer=false;ui.popover=false;renderOverlay();break;
    case 'topic-example':if($('#generate-topic'))$('#generate-topic').value=button.dataset.topic;break;
    case 'vocab-reveal':ui.vocabCovered=false;render();break;
    case 'vocab-play':if(vocab()[ui.vocabAt])await single(vocab()[ui.vocabAt].tts);break;
    case 'vocab-prev':ui.vocabAt=(ui.vocabAt-1+vocab().length)%Math.max(1,vocab().length);ui.vocabCovered=true;render();break;
    case 'vocab-next':ui.vocabAt=(ui.vocabAt+1)%Math.max(1,vocab().length);ui.vocabCovered=true;render();break;
    case 'vocab-jump':ui.vocabAt=idx;ui.vocabCovered=true;render();break;
    case 'vocab-miss':{const w=vocab()[ui.vocabAt];if(w){S.vocabMissed[w.kana]=tomorrow();save();ui.vocabAt++;ui.vocabCovered=true;render();toast('Added to tomorrow’s word review.');}break;}
    case 'vocab-known':{const w=vocab()[ui.vocabAt];if(w){delete S.vocabMissed[w.kana];save();ui.vocabAt++;ui.vocabCovered=true;render();}break;}
    case 'save-mnemonic':{const w=vocab()[ui.vocabAt];if(w){S.mnemonics[w.kana]=($('#mnemonic-text')?.value||'').slice(0,2999);save();toast('Your memory hook is saved.');}break;}
    case 'ai-mnemonic':{const w=vocab()[ui.vocabAt];if(w)await withAI((settings,signal)=>RI_AI.mnemonic(w,settings,signal),text=>{S.mnemonics[w.kana]=text;save();render();});break;}
    case 'clear-transcript':transcriptBuffer='';render();break;
    case 'prime-transcript':if(transcriptBuffer)await withAI((settings,signal)=>RI_AI.primeTranscript(transcriptBuffer,settings,signal),addGenerated);break;
    case 'coach-mode':stopRun();stopRecording();ui.chatMode=button.dataset.mode==='chat';render();break;
    case 'studio-record':await record('studio');break;
    case 'coach-review':await reviewCoach();break;
    case 'send-chat':await sendChat();break;
    case 'end-chat':{const text=ui.chat.filter(m=>m.role==='user').map(m=>m.ttsText).join('\n');if(text)await withAI((settings,signal)=>RI_AI.coach(text,settings,signal),results=>{ui.coachResults=results;ui.chatMode=false;render();});break;}
    case 'chat-play':if(ui.chat[idx])await single(ui.chat[idx].ttsText);break;
    case 'coach-audio':if(ui.coachResults[idx])await single(ui.coachResults[idx].ttsText);break;
    case 'coach-add':{const r=ui.coachResults[idx];if(r){addManual(r.english,r.kana,'',r.note,r.ttsText);toast('Added to '+island().name+'.');}break;}
    case 'export-recovery':if(recoveryRaw!==null)exportFile('Renshuu-Islands-original-save.json','application/json',recoveryRaw);break;
    case 'export-anki':exportAnki();break;
    case 'export-pack':exportPack(false);break;
    case 'export-my-islands':exportPack(true);break;
    case 'import-pack':importPack();break;
    case 'export-json':S.progress.lastBackupAt=new Date().toISOString();save();exportFile('Renshuu-Islands-backup.json','application/json',JSON.stringify({...S,progress:RIProgress.compact(S.progress,S.comprehension),version:1,exportedAt:new Date().toISOString()},null,2));toast('Backup download requested. Keep the file in a safe place.');if(S.tab==='progress')render();break;
    case 'import-json':importJSON();break;
    case 'test-english':
    case 'test-voice':{
      const english=action==='test-english',st=$('#settings-audio-status');
      if(st)st.textContent=english?'Trying your device’s English voice…':'Trying your selected voice…';
      const result=english?await play('Ready for a walk? Let’s listen together.',{lang:'en-GB'}):await play(current()?.ttsText||D.sentences[0].ttsText);
      if(st&&!result?.canceled)st.textContent=result?.completed?audioStatus:english?'Check that your device has an English voice installed.':'Playback stopped or unavailable.';
      break;
    }
    case 'stop-audio':stopRun();aiAbort?.abort();if($('#settings-audio-status'))$('#settings-audio-status').textContent='Playback stopped.';break;
    case 'load-speakers':try{ui.localSpeakers=await engine.localSpeakers(S.settings.provider);renderOverlay();toast(`Found ${ui.localSpeakers.length} speaker styles.`);}catch(e){toast(e.message);}break;
    case 'precache':await preCache();break;
    case 'clear-cache':try{await engine.clearCache();ui.cacheCount=0;ui.cacheBytes=0;renderOverlay();toast('Saved audio cleared. Your learning progress is unchanged.');}catch(e){toast(e.message);}break;
  }}
  document.addEventListener('click',e=>{if(e.target.matches('[data-dismiss="true"]')){closeOverlay();return;}clickAction(e).catch(err=>toast(err.message||'Something could not finish. Please try again.'));});
  document.addEventListener('change',e=>{
    const el=e.target;
    if(el.dataset.playerOption)return walkAction(el.dataset.playerOption,el.value);
    if(el.dataset.walkCount)return walkAction('count',el.value);
    if(el.dataset.walk)return walkAction(el.dataset.walk);
    if(el.dataset.kanji==='ruby')return kanji.handle('ruby');
    if(el.id?.startsWith('kanji-')){kanji.update(el.id.slice(6),el.value);return;}
    if(el.id?.startsWith('words-')){dictionary.update(el.id.slice(6),el.value);return;}
    if(el.id?.startsWith('atlas-')){course.atlas.update(el.id.slice(6),el.value);return;}
    if(el.id==='lex-level'){ui.lexLevel=el.value;ui.lexPage=0;render();return;}
    if(el.id==='kana-select'){course.handle('row',el.value);return;}if(el.dataset.setting){
      const k=el.dataset.setting,oldFocus=k,scroll=$('.drawer')?.scrollTop||0;
      const numeric=['fontSize','speed','shadowReps','shadowGap','handsFreeGap','handsFreeJpReps','dailyGoal'];
      S.settings[k]=el.type==='checkbox'?el.checked:numeric.includes(k)?Number(el.value):el.value;
      if(['provider','speed','shadowReps','shadowGap','handsFreeGap','handsFreeJpReps','deckFocus','levelFilter','sessionSize','inputOnly'].includes(k))stopRun();
      if(S.tab==='walk'&&['provider','speed','shadowReps','shadowGap','handsFreeGap','handsFreeJpReps'].includes(k))forgetTrack();
      if(k==='provider'){ui.localSpeakers=[];background.clear();}
      if(['deckFocus','levelFilter','sessionSize'].includes(k)){ui.index=0;ui.recallQueue=[];ui.recallAt=0;ui.practice=null;}
      save();
      if(k==='practiceRound'){startPractice();return;}
      render();syncWakeLock();
      if(ui.drawer){const drawer=$('.drawer');if(drawer)drawer.scrollTop=scroll;document.querySelector(`[data-setting="${oldFocus}"]`)?.focus({preventScroll:true});}
    }
    if(el.dataset.preference){const k=el.dataset.preference;if(k.endsWith('Key'))secrets[k]=el.value.trim();else{S.settings[k]=el.value.trim();save();}}
  });
  document.addEventListener('input',e=>{const el=e.target;
    if(el.id==='words-query'){dictionary.update('query',el.value);return;}
    if(el.id==='kanji-query'){kanji.update('query',el.value);return;}
    if(el.id==='quick-islands'){const box=$('#quick-results');if(box)box.innerHTML=pickerResults(el.value);return;}
    if(el.id==='atlas-query'){course.atlas.update('query',el.value);return;}
    if(el.id==='lex-query'){ui.lexQuery=el.value;ui.lexPage=0;const results=$('#lex-results');if(results)results.innerHTML=course.atlas.words();return;}
    if(['island-name','island-source'].includes(el.id))return;if(el.id==='transcript-input'){transcriptBuffer=el.value;el.value='';render();return;}if(el.tagName==='INPUT'||el.tagName==='TEXTAREA'){if(el.type!=='password'&&HAN.test(el.value)){el.value=el.value.replace(/\p{Script=Han}/gu,'');toast('Kana only on the page. Use the Input lab to paste an original Japanese transcript.');}}if(el.id==='island-search'){ui.search=el.value;const target=$('#island-results');if(target)target.innerHTML=hubResults();}if(el.id==='coach-text'){ui.coachText=el.value;if(ui.coachText!=='[Spoken transcript captured]')spokenTranscript='';}if(el.dataset.preference){const k=el.dataset.preference;if(k.endsWith('Key'))secrets[k]=el.value.trim();}if(el.dataset.setting==='fontSize'){S.settings.fontSize=Number(el.value);document.documentElement.style.setProperty('--kana-size',el.value+'px');}});
  document.addEventListener('paste',e=>{
    if(['island-name','island-source'].includes(e.target.id)&&HAN.test(e.clipboardData?.getData('text/plain')||'')){
      e.preventDefault();$('#modal-error').textContent='Paste Japanese in hiragana or katakana. The original text is unchanged.';return;
    }if(e.target.id==='transcript-input'){e.preventDefault();const text=e.clipboardData?.getData('text/plain')||'';if(text.length>50000){toast('Use a transcript of 50,000 characters or fewer.');return;}transcriptBuffer=text;render();}});
  document.addEventListener('submit',e=>{if(e.target.id==='island-form'){
      e.preventDefault();
      try{
        const result=RIBuilder.create({name:$('#island-name').value,level:$('#island-level').value,source:$('#island-source').value,
          customSentences:S.customSentences,customIslands:S.customIslands,validateSentence,romanise:RIRomanise});
        S.customIslands.unshift(result.island);S.customSentences.push(...result.sentences);
        if(course.lesson(ui.builderParent))S.course.links[result.island.id]=ui.builderParent;
        ui.builderParent='';
        S.progress=RIProgress.normalise(S.progress,learningIds(),S.comprehension);
        ui.modal=null;ui.builderSeed='';ui.hub='personal';ui.stage=S.settings.listeningStage=1;
        S.settings.deckFocus='learning';S.settings.levelFilter='all';S.tab='shadow';
        resetIsland(result.island.id);save();render();window.scrollTo?.({top:0,behavior:'instant'});
        toast(storageOK?'Island created. Your sentences are ready to practise.':'Island created for this session. Download a backup to keep it.');
      }catch(error){$('#modal-error').textContent=error.message;}
      return;
    }
    if(e.target.id==='manual-form'){e.preventDefault();try{addManual($('#manual-english').value,$('#manual-kana').value,$('#manual-romaji').value,$('#manual-note').value);ui.modal=null;ui.practice=null;ui.recallQueue=[];render();toast('Your sentence is ready to practise.');}catch(error){$('#modal-error').textContent=error.message;}}if(e.target.id==='generate-form'){e.preventDefault();const topic=$('#generate-topic').value.trim();if(topic)withAI((settings,signal)=>RI_AI.generateIsland(topic+'\nTarget level: '+($('#generate-level')?.value||'N4')+'. Use meaningful, related sentences about this topic. Include connected thoughts and useful details rather than only basic introductions.',settings,signal),addGenerated);}});
  document.addEventListener('keydown',e=>{const target=e.target,isInput=target.matches('input,textarea,select,[contenteditable="true"]');if((ui.modal||ui.drawer||ui.popover)&&e.key==='Tab'){const focusable=[...overlay.querySelectorAll('button:not(:disabled),input,select,textarea,a[href]')];if(focusable.length){const first=focusable[0],last=focusable.at(-1);if(e.shiftKey&&target===first){e.preventDefault();last.focus();}else if(!e.shiftKey&&target===last){e.preventDefault();first.focus();}}return;}if(e.key==='Escape'){stopRun();stopRecording();if(ui.modal||ui.drawer||ui.popover)closeOverlay();else if(ui.focus){ui.focus=false;render();}else if(S.tab==='walk')render();return;}if(isInput||ui.modal||ui.drawer||ui.popover||e.metaKey||e.ctrlKey||e.altKey||e.repeat)return;const key=e.key.toLowerCase();if(S.tab==='walk'&&key!=='f'){
      if(e.code==='Space'&&!target.closest('button')){e.preventDefault();walkAction('toggle');}
      if(['ArrowLeft','ArrowRight'].includes(e.key)){e.preventDefault();walkAction('move',e.key==='ArrowLeft'?'prev':'next');}
      if(key==='r'&&trail?.ids[trail.at]){e.preventDefault();single(trail.ids[trail.at].ttsText);render();}
      return;
    }if(['exams','kanji'].includes(S.tab)&&key!=='f')return;if(S.tab==='practice'&&key==='r'){e.preventDefault();playPractice();return;}if(S.tab==='course'&&key==='r'){
      if(S.course.view==='lesson')course.handle('audio',S.course.part===(course.lesson(S.course.unit).story?6:5)?'whole':'pair');
      if(S.course.view==='quiz'&&S.course.quiz.answers.length-(S.course.quiz.feedback?1:0)<(['unit','later','context'].includes(S.course.quiz.type)?2:S.course.quiz.type==='final'?6:3))course.handle('audio','question');
      return;
    }if(key==='f'){e.preventDefault();ui.focus=!ui.focus;render();}else if(key==='r'){e.preventDefault();const s=S.tab==='recall'?recallSentence():S.tab==='practice'?practiceSentence():current();if(s)single(s.ttsText);}else if(e.code==='Space'&&!target.closest('button')){if(S.tab==='shadow'){e.preventDefault();shadowLoop();}else if(S.tab==='recall'){e.preventDefault();ui.recallMode==='audio'?handsfree():!ui.reveal?revealRecall():null;}}else if(['1','2','3','4'].includes(key)){if(S.tab==='recall'&&ui.reveal&&Number(key)<=3)gradeRecall(Number(key));else if(S.tab==='practice'&&ui.practice?.mode!=='builder')answerPractice(Number(key)-1);}else if(e.key==='ArrowRight'){if(S.tab==='shadow'){e.preventDefault();nav(1);}else if(S.tab==='practice'&&ui.practice?.answered){e.preventDefault();nextPractice();}}else if(e.key==='ArrowLeft'&&S.tab==='shadow'){e.preventDefault();nav(-1);}else if(e.key==='Enter'&&S.tab==='practice'&&!target.closest('button')){e.preventDefault();if(ui.practice?.answered)nextPractice();else if(ui.practice?.mode==='builder'&&ui.practice.tiles.length===practiceSentence()?.tokens.length)answerPractice(-1);}});
  window.addEventListener('pagehide',()=>{save();stopRun();stopRecording();aiAbort?.abort();if(ui.recordUrl){URL.revokeObjectURL(ui.recordUrl);ui.recordUrl=null;}releaseWakeLock();});
  document.addEventListener('visibilitychange',()=>{if(document.hidden){stopRecording();save();releaseWakeLock();}else{if(S.tab==='walk')render();syncWakeLock();syncBackgroundUI();refreshDailyProgress();}});
  try {S=normaliseBackup({...S,version:1});ui.stage=S.settings.listeningStage;}catch{recoveryRaw=storedRaw;S=structuredClone(defaults);S.progress=RIProgress.normalise({},new Set(D.sentences.map(s=>s.id)));storageOK=false;}
  S.kanji||=kanji.clean(null);
  S.walk||=RIWalk.clean(null,new Set());
  S.course||=course.normalise(null,new Set());S.exams||=exam.sanitise();S.dictionary||={};
  function courseLink(){
    if(window.location?.hash==='#kanji'){
      ui.kanjiFrom=null;ui.kanjiPage=null;S.tab='kanji';
      try{window.history?.replaceState(null,'',window.location.pathname+window.location.search);}catch{}return;
    }
    if(window.location?.hash==='#exams'){S.tab='exams';ui.examHome=true;
      try{window.history?.replaceState(null,'',window.location.pathname+window.location.search);}catch{}return;}
    if(window.location?.hash==='#walk'){
      S.tab='walk';trail=null;try{window.history?.replaceState(null,'',window.location.pathname+window.location.search);}catch{}return;
    }
    if(!['#course','#islands'].includes(window.location?.hash))return;
    if(window.location.hash==='#islands')S.course.view='map';
    S.tab='course';
    if(S.course.view==='lesson'&&S.course.unit!==S.activeIslandId)S.course.view='map';
    try{window.history?.replaceState(null,'',window.location.pathname+window.location.search);}catch{}
  }
  if(!storedRaw&&window.location)S.tab='course';
  courseLink();
  window.addEventListener('hashchange',()=>{if(['#course','#islands','#walk','#exams','#kanji'].includes(window.location?.hash)){courseLink();setTab(S.tab);}});
  persistenceReady=true;restoreCheckpoint();if(S.tab==='kanji')kanji.startPage();if(S.tab==='walk'){S.settings.deckFocus='learning';S.settings.levelFilter='all';}render();save();if(recoveryRaw!==null)toast('Your previous save needs recovery and has been preserved. Open Progress to download it.');
  // Expose read-only diagnostics for the app's own accessibility and flow checks.
  window.RenshuuIslands={getSnapshot:()=>structuredClone({...S,settings:{...S.settings},runtime:{tab:S.tab,index:ui.index,practice:ui.practice,recallQueue:ui.recallQueue,recallAt:ui.recallAt,grades:ui.grades,recording:ui.recording}}),stop:()=>{stopRun();stopRecording();}};
})();
