'use strict';
// The player reads the same sentences and level order as the island map.
// The saved cursor is an ID, never a position in a filtered or shuffled deck.
window.RIWalk = (() => {
  const units = RI_BOOK.units;
  const line = new Map(RI_DATA.sentences.map(s=>[s.id,s]));
  const core = new Set(units.map(u=>u.id));
  const builtin = new Map();
  for(const s of RI_DATA.sentences){
    if(!builtin.has(s.islandId))builtin.set(s.islandId,[]);
    builtin.get(s.islandId).push(s);
  }
  function clean(raw,valid){
    const id = valid.has(raw?.id) ? raw.id : null;
    return {id, done:!!id&&raw?.done===true,
      playerVersion:3,
      gap:[0,500,1000,1500,2000,3000,4000,5000,6000,8000,10000].includes(raw?.gap)?raw.gap:2000,
      answer:[2000,3000,4000,5000,6000,8000,10000,15000].includes(raw?.answer)?raw.answer:5000,
      order:['ja-en','guided'].includes(raw?.order)?raw.order:null,
      listenCount:raw?.listenCount===2||!raw?2:1,
      mode:['repeat','shadow','recall'].includes(raw?.mode)?raw.mode:'listen',
      scope: ['level','island'].includes(raw?.scope)?raw.scope:'all',
      mix:raw?.mix===true, announce:raw?.announce===true, meaning:raw?.meaning===true, bilingual:raw?.bilingual??(raw?raw.meaning===true:true), englishOnly:raw?.englishOnly===true};
  }
  function find(S,id){return line.get(id)||S.customSentences.find(s=>s.id===id);}
  function path(S,from){
    const w=S.walk, start=find(S,from);
    const custom=new Map(S.customIslands.map(u=>[u.id,[]]));
    for(const s of S.customSentences){
      if(!custom.has(s.islandId))custom.set(s.islandId,[]);
      custom.get(s.islandId).push(s);
    }
    const manual=S.customIslands, predefined=RI_DATA.islands.filter(u=>!core.has(u.id));
    const origin=manual.concat(predefined).find(u=>u.id===start?.islandId);
    let order=[];
    // A personal walk can also continue through the learner’s other islands.
    if(origin && (!w.mix || !manual.includes(origin))){
      order=[...manual,...predefined].filter(u=>u.track===origin.track);
    }else if(w.mix && manual.length){
      const parents=new Map(manual.map(u=>[u.id,S.course.links[u.id]]));
      for(const level of RI_BOOK.levels){
        for(const u of units)if(u.level===level){
          order.push(u,...manual.filter(x=>parents.get(x.id)===u.id));
        }
        order.push(...manual.filter(x=>!parents.get(x.id)&&x.level===level));
      }
      order.push(...manual.filter(x=>!parents.get(x.id)&&!RI_BOOK.levels.includes(x.level)));
    }else order=units;
    const root=order.find(u=>u.id===start?.islandId)||order.find(u=>u.level===S.course.level)||order[0];
    const excluded=new Set(S.course.retired),ids=[],islands=[],meta=new Map();
    let at=-1,passedStart=!start;
    for(const u of order){
      if((w.scope==='island'&&root!==u)||(w.scope==='level'&&root?.level!==u.level))continue;
      const lines=(builtin.get(u.id)||[]).concat(custom.get(u.id)||[]);
      for(const s of lines){
        if(s===start)passedStart=true;
        if(excluded.has(u.id)||S.progress.records[s.id]?.parked)continue;
        if(at===-1&&passedStart)at=ids.length;
        if(!meta.has(u.id)){
          meta.set(u.id,{u,lines,number:islands.length,first:ids.length,firstLine:s});islands.push(u);
        }
        ids.push(s);
      }
    }
    // If the bookmark itself was set aside at the end, never wrap unannounced.
    return {ids,islands,meta,at,root};
  }
  function clips(S,s,section,starting){
    const w=S.walk, settings=S.settings;
    const repeat=w.mode==='repeat',shadow=w.mode==='shadow', recall=w.mode==='recall';
    const reps=shadow?Math.max(2,settings.shadowReps):repeat?settings.shadowReps:recall?settings.handsFreeJpReps:w.listenCount;
    const gap=repeat?(settings.shadowGap||2500):w.gap;
    const clips=[];
    if(w.announce&&section&&(starting||section.firstLine===s)){
      const u=section.u;
      const title=u.number?'Level '+u.level+'. Island '+u.number+'. '+u.name:u.name;
      clips.push({text:title,lang:'en-GB',gap:w.gap,label:'Listen for the first line',phase:'title'});
    }
    if(w.mode==='listen'&&w.englishOnly){
      clips.push({text:s.english,lang:'en-GB',gap,label:'Next line',phase:'translation'});
      return clips;
    }
    if(w.mode==='listen'&&w.bilingual&&w.order){
      const guided=w.order==='guided';
      for(let i=0;i<(guided?1:reps);i++)clips.push({text:s.ttsText,lang:'ja-JP',gap,rep:i,
        label:!guided&&i+1<reps?'Listen again':'English next',phase:'model'});
      clips.push({text:s.english,lang:'en-GB',gap:guided?w.answer:gap,
        label:guided?'Say it in Japanese':'Next line',phase:guided?'prompt':'translation'});
      if(guided)clips.push({text:s.ttsText,lang:'ja-JP',gap,label:'Next line',phase:'finish'});
      return clips;
    }
    if(recall||(w.mode==='listen'?w.bilingual:w.meaning))clips.push({text:s.english,lang:'en-GB',gap:recall?settings.handsFreeGap:w.gap,
      label:recall?'Say it in Japanese':'Listen for the Japanese',phase:'prompt'});
    for(let i=0;i<reps;i++)clips.push({text:s.ttsText,lang:'ja-JP',gap,rep:i,
      label:repeat?'Your turn':i===reps-1?'Next line':shadow?'Speak along':'Listen again',phase:i===reps-1?'finish':'repeat'});
    return clips;
  }
  return Object.freeze({clean,path,clips,find});
})();
