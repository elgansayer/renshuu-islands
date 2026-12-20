// Readings for grammar labels and explanatory prose. Lesson lines have their own author-supplied kana.
window.RIReadingGuide=(()=>{
  const table={};
  for(const token of `国くに 人ひと 本ほん 場所ばしょ 前まえ 隣となり 中なか 曜日ようび 今日きょう 明日あした 月がつ 日にち 何日なんにち 時じ 半はん 一ひと 大おお 二ふた 欲ほ 好す 嫌きら 上手じょうず 下手へた 得意とくい 苦手にがて 分わ 少すこ 全然ぜんぜん 形容詞けいようし 名詞めいし 一番いちばん 何なに 行い 来き 乗の 物もの 歩ある 電車でんしゃ 図書館としょかん 読よ 一人ひとり 五段動詞ごだんどうし 買か 一段動詞いちだんどうし 食た 見み 帰かえ 勉強べんきょう 一緒いっしょ 辞書形じしょけい 形けい 飲の 話はな 待ま 撮と 遊あそ 死し 聞き 泳およ 願ねが 毎日まいにち 写真しゃしん 後あと 書か 結婚けっこん 間あいだ 寝ね 釣つ 予定よてい 意向形いこうけい 思おも 可能形かのうけい 窓まど 開あ 禁止きんし 条件じょうけん 言い 伝聞でんぶん 様子ようす 疑問詞ぎもんし 受身形うけみけい 迷惑めいわく 受身うけみ 雨あめ 降ふ 使役形しえきけい 使役受身しえきうけみ 尊敬語そんけいご 覧らん 召め 上うえ 自動詞じどうし 他動詞たどうし 慣な 無理むり 価値かち 始はじ 続つづ 限かぎ 時間じかん 許ゆる 楽たの 決き 迷まよ 場合ばあい 万一まんいち 可能性かのうせい 高たか 低ひく 困こま 一方いっぽう 必かなら 関かん 向む 意見いけん 確たし 評判ひょうばん 点てん 対たい 頼たの 必要ひつよう 忘わす 最中さいちゅう 途中とちゅう 際さい 次第しだい 直後ちょくご 初はじ 伴ともな 見込みこ 傾向けいこう 結果けっか 比くら 違ちが 本当ほんとう 込こ 問と 有無うむ 対象たいしょう 中心ちゅうしん 先立さきだ 当あ 通つう 応おう 以上いじょう 超こ 満み 得え 越こ 基もと 沿そ 踏ふ 抜ぬ 加くわ 別べつ 反はん 契機けいき 切き 相違そうい 起お 反面はんめん 以来いらい 折おり 末すえ 幸さいわ 拝見はいけん 存ぞん 伺うかが 訪たず 申もう 直なお 気味ぎみ`.split(' ')){
    const [,kanji,kana]=token.match(/^(\p{Script=Han}+)(.+)$/u);table[kanji]=kana;
  }
  return value=>String(value).replaceAll('来る','くる').replaceAll('来ない','こない').replaceAll('上がる','あがる').replaceAll('上げ','あげ').replaceAll('通して','とおして').replaceAll('応えて','こたえて').replaceAll('応える','こたえる').replaceAll('得る','うる').replaceAll('気味','ぎみ').replace(/\p{Script=Han}+/gu,k=>table[k]||k);
})();

'use strict';
// Course and Islands use one index. A search is never a second copy of the learner's history.
window.makeAtlas=function({get,c,ui,esc,action,lines,group,lesson,reached,retired,skipButton,reviewDue,known,day,icon,kana,next,allIslands}){
  const {units,levels,sentences}=RI_BOOK;
  const unitSearch=new Map(), textSearch=new Map();
  const fold=x=>x.normalize('NFKC').toLowerCase().replace(/[\s〜～~・]/g,'').replace(/[ァ-ヶ]/g,c=>String.fromCharCode(c.charCodeAt(0)-96));
  const current=()=>get().tab==='islands'?'library':c().view;
  const filter=()=>ui.filters??={query:'',level:'all',topic:'all',status:'active',page:0,selected:new Set(),bulk:false};
  const hasGrammar=u=>c().grammar.includes(u.id);
  const guide=v=>c().kanji?v:RIReadingGuide(v);
  const focus=u=>guide(u.grammar||u.focus[0]);
  function evidence(u){
    const id=u.id,d=c().memory[id];
    if(retired(id))return 'Already known';
    if(d?.needs)return 'Needs practice';
    if(d?.kept&&d?.active&&d?.responded&&d?.retells>=2)return 'Mastered';
    if(d?.active)return 'Active';
    if(d?.kept)return 'Retained';
    if(c().passed[id]?.audio)return 'Understood';
    if(c().passed[id]||reached(u)||d?.spoken||lines(u).some(s=>get().progress.records[s.id]?.lastSeen))return 'Familiar';
    return 'New';
  }
  const tags=['New','Familiar','Understood','Retained','Active','Mastered','Needs practice','Already known'];
  function totals(list){
    const data=list.map(evidence);
    return `<div class="evidence-grid">${tags.map((v,i)=>`<div><b>${data.filter(t=>t===v).length}</b>${v}</div>`).join('')}</div>`;
  }
  function skillSummary(){
    const a=c(),m=Object.values(a.memory);
    return `<div class="route-intro"><h2>Island skills</h2>${totals(units)}
      <p>${m.filter(d=>d.kept).length} retained after a delay · ${m.filter(d=>d.active).length} spoken from memory · ${m.filter(d=>d.grammarDate).length} grammar checks passed · ${a.grammar.length} grammar focuses set aside</p>
      <details class="route-help"><summary>How an island moves up</summary>
      <p>Familiar means you’ve started or used support. Understood requires the reading and listening checks without a transcript. Retained requires another unaided pass on a later day. A miss puts the island back into practice.</p>
      <p>Active adds a self-rated spoken retelling on a later day. Mastered combines retention, two separate days of successful retelling and an unscripted follow-up. Speaking is self-assessed. Already known is your choice and gives no test credit.</p></details></div>`;
  }
  const search=u=>{
    if(!unitSearch.has(u.id))unitSearch.set(u.id,fold([u.topic,u.level,u.name,u.kana,u.focus[1],u.grammar,u.prompt,RIReadingGuide(u.grammar)].join(' ')));
    return unitSearch.get(u.id);
  };
  const searchable=s=>{
    if(!textSearch.has(s.id))textSearch.set(s.id,fold([s.english,s.ttsText,kana(s),s.tokens.map(t=>t.romaji).join(' ')].join(' ')));
    return textSearch.get(s.id);
  };
  function filtered(){
    const f=filter(),v=current(),query=fold(f.query);
    const base=v==='map'&&!query?group(c().level):f.level==='all'?units:group(f.level);
    return base.filter(u=>{
      if(f.topic!=='all'&&u.topic!==f.topic)return false;
      if(f.status==='active'&&(retired(u.id)||v==='grammar'&&hasGrammar(u)))return false;
      if(f.status==='grammar'&&!hasGrammar(u))return false;
      if(f.status==='due'&&!reviewDue(u))return false;
      if(tags.includes(f.status)&&f.status!==evidence(u))return false;
      return !query||search(u).includes(query)||lines(u).some(s=>searchable(s).includes(query));
    });
  }
  function pager(num,size,page){
    const max=Math.ceil(num/size);
    if(max<2)return '';
    return `<div class="route-flex route-intro">${action('Previous','page',page-1,'',page?'':'disabled')}
    <label>Page <select id="atlas-page" aria-label="Page">${Array.from({length:max},(_,i)=>`<option value="${i}" ${page===i?'selected':''}>${i+1}</option>`).join('')}</select> of ${max}</label>
    ${action('Next','page',page+1,'',page+1<max?'':'disabled')}</div>`;
  }
  function tools(){
    const f=filter(),v=current();
    function select(name,label,options){
      return `<label>${label}<select id="atlas-${name}">${options.map(([k,value])=>`<option value="${esc(k)}" ${f[name]===k?'selected':''}>${esc(value)}</option>`).join('')}</select></label>`;
    }
    return `<div class="atlas-controls">
    <label>Search<input id="atlas-query" type="search" value="${esc(f.query)}" placeholder="Search all levels"></label>
    ${v!=='map'?select('level','Level',[['all','All levels'],...levels.map(l=>[l,l])]):''}
    ${select('topic','Topic',[['all','All topics'],...[...new Set(units.map(u=>u.topic))].sort().map(t=>[t,t])])}
    ${select('status','Progress',[['active','In rotation'],['all','Everything'],['due','Due for review'],['grammar','Grammar set aside'],...tags.map(t=>[t,t])])}</div>`;
  }
  function list(){
    const f=filter(),v=current(),items=filtered(),size=10,grammar=v==='grammar',active=next();
    const page=f.page=Math.min(Math.max(0,f.page),Math.max(0,Math.ceil(items.length/size)-1));
    const visible=items.slice(page*size,page*size+size);
    const selected=[...f.selected],includesKnown=selected.some(retired);
    return `<div class="route-flex batch-bar"><span>${items.length.toLocaleString()} ${grammar?'grammar focuses':'islands'}</span><div class="route-actions">
    ${f.bulk? action('Select page','pick-page')+action('Select all '+items.length,'pick-all')+action('Cancel','batch'):action('Select islands','batch')}
    ${f.bulk&&selected.length?action('I know these · '+selected.length,'multi-skip','','primary')+(includesKnown?action('Bring back','multi-restore'):''):''}
    ${ui.lastSkipped?.length?action('Undo last group','undo-batch'):''}</div></div>
    ${!visible.length?`<div class="route-intro"><p>No islands match these filters.</p>${action('Clear filters','clear-filter')}</div>`:''}
    ${visible.map(u=>{
      const id=u.id,s=lines(u)[u.focus[2]],picked=f.selected.has(id);
      return `<div class="route-row ${active===u?'current':''} ${picked?'picked':''}">
      <button class="route-open" data-action="course-${f.bulk?'pick':'open'}" data-id="${id}" ${f.bulk?'aria-pressed="'+picked+'"':''}>
      <span class="route-dot">${f.bulk?picked?'✓':'＋':c().passed[id]?icon('check'):u.number}</span>
      <span class="route-info"><small>${u.level} · ${esc(u.topic)} · ${evidence(u)}${reviewDue(u)?' · Review due':''}</small>
      <b>${esc(u.name)}</b>${grammar?`<span class="grammar-form" lang="ja">${esc(focus(u))}</span><span>${esc(guide(u.focus[1]))}</span>`:`<span>${esc(guide(u.description))}</span>`}
      <small>${reached(u)} / 15 lines · ${lines(u).filter(x=>get().progress.records[x.id]?.listens>0).length} heard · ${hasGrammar(u)?'Grammar set aside':grammar?'Grammar practice':esc(focus(u))}${active===u?' · Up next':''}</small></span></button>
      ${f.bulk?'':grammar?action(hasGrammar(u)?'Restore grammar':'I know this grammar','grammar-known',id):`<div class="route-actions row-tools">${retired(u.id)?'':ui.walkLaunch(lines(u)[0].id,'Walk')}${skipButton(u,true)}</div>`}</div>
      ${grammar?`<details class="grammar-example"><summary>Example & audio</summary><div class="route-jp" lang="ja">${ui.kanjiLine(s,c().kanji)}</div><p lang="ja">${esc(s.ttsText)}</p><p>${esc(s.english)}</p><div class="route-actions">${action('Listen','sample',s.id)}${action('Check grammar','grammar-test',id)}${action('Study island','open',id)}</div></details>`:''}`;
    }).join('')}${pager(items.length,size,page)}`;
  }
  const browser=()=>`${tools()}<div id="atlas-results">${list()}</div>`;
  function update(key,value){
    const f=filter();
    if(key==='page')f.page=Number(value)||0;
    else{f[key]=String(value).slice(0,160);f.page=0;}
    if(key!=='page')f.selected.clear();
    const el=document.querySelector('#atlas-results');
    if(el){el.innerHTML=list();if(key==='page')el.scrollIntoView?.({block:'start'});}
  }
  function pickPage(name,id){
    const f=filter();
    if(name==='batch'){f.bulk=!f.bulk;f.selected.clear();}
    if(name==='page')f.page=Number(id)||0;
    if(name==='pick')f.selected.has(id)?f.selected.delete(id):f.selected.add(id);
    if(name==='pick-all'||name==='pick-page'){
      const results=filtered();
      for(const u of name==='pick-all'?results:results.slice(f.page*10,f.page*10+10))f.selected.add(u.id);
    }
  }
  function words(){
    const a=c(),q=fold(ui.lexQuery||''),level=ui.lexLevel||a.level;
    const pool=sentences.filter(s=>(level==='all'||level===s.level)&&!retired(s.islandId)&&(!q||searchable(s).includes(q)));
    const page=ui.lexPage=Math.min(Math.max(0,ui.lexPage||0),Math.max(0,Math.ceil(pool.length/8)-1));
    const set=pool.slice(page*8,page*8+8);
    const kanji=new Set(pool.flatMap(s=>s.ttsText.match(/\p{Script=Han}/gu)||[]));
    return `<div class="route-flex route-status"><span>${pool.length.toLocaleString()} lines · ${kanji.size} different kanji in context</span>${pool.length?action('Practise these lines','lex-drill',set.map(s=>s.id).join(',')):''}</div>
    ${set.map(s=>`<section class="card task-card"><div class="route-flex"><small>${s.level} · ${esc(lesson(s.islandId).name)}</small>${action(icon('volume')+'Japanese','sample',s.id)}${ui.englishButton(s.id)}</div>
    <div lang="ja" class="route-jp">${ui.kanjiLine(s,a.kanji)}</div>
    <details class="route-help"><summary>Reading & meaning</summary><div class="exam-jp" lang="ja">${esc(a.kanji?kana(s):s.ttsText)}</div>
    <p>${esc(s.english)}</p><div class="route-tokens">${s.tokens.map((t,i)=>`<span><b lang="ja">${ui.kanjiToken(s,i,a.kanji)}</b>${esc(t.meaning)}</span>`).join('')}</div></details>
    <div class="route-actions">${ui.kanjiBtn(s)}${action('Open island','open',s.islandId)}${action(get().progress.records[s.id]?.parked?'Bring back':'I know this','park',s.id)}</div></section>`).join('')}
    ${!set.length?'<p>No matching lines. Try part of a word or a different level.</p>':''}
    <div class="route-flex">${page?action('Previous','lex-page',page-1):'<span></span>'}${set.length?'Page '+(page+1)+' of '+Math.ceil(pool.length/8):''}${(page+1)*8<pool.length?action('Next','lex-page',page+1):''}</div>`;
  }
  function reference(){
    if(c().view==='grammar')return `<div class="journey"><div class="route-flex">${action('Island map','map')}${action(c().kanji?'Use my writing setting':'Show all here','kanji')}</div><h1>Grammar guide</h1><p>Look up a form, see it in a sentence or jump into its island. Set aside grammar separately from the listening and reading tasks.</p><section class="card route-list">${browser()}</section></div>`;
    return `<div class="journey route-narrow">${action('Island map','map')}<h1>Words & kanji</h1><p>Search the course for a word, sound or meaning. Discover how it changes across sentences. Counts show what appears in the text.</p>
    <div class="atlas-controls"><label>Search<input id="lex-query" type="search" placeholder="Search all levels" value="${esc(ui.lexQuery||'')}"></label>
    <label>Level<select id="lex-level">${['all',...levels].map(l=>`<option value="${l}" ${l===(ui.lexLevel||c().level)?'selected':''}>${l==='all'?'All levels':l}</option>`).join('')}</select></label>
    ${action(c().kanji?'Use my writing setting':'Show all here','kanji')}</div><div id="lex-results">${words()}</div></div>`;
  }
  function suggest(l,source,weak){
    const sample=fold(source),symbols=new Set(sample.match(/\p{Script=Han}/gu)||[]);
    const score=u=>{
      const grammar=fold(u.grammar).split(/[^ぁ-ん一-龯]+/).filter(x=>x.length>=2);
      return (grammar.some(x=>sample.includes(x))?12:0)+Number(reviewDue(u))*3+
        (u.story&&weak==='Reading'?1:0)+Number(!c().passed[u.id])+
        [...new Set(lines(u).map(s=>s.ttsText).join('').match(/\p{Script=Han}/gu)||[])].filter(x=>symbols.has(x)).length;
    };
    return group(l).filter(u=>!retired(u.id)).map(u=>[u,score(u)]).sort((a,b)=>b[1]-a[1]).slice(0,3).map(([u])=>u);
  }
  return {reference,words,browser,list,update,pickPage,filter,evidence,totals,skillSummary,suggest};
};
