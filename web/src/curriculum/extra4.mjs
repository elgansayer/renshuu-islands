// N4 bridge. Written forms and readings stay together through conjugation.
// Each row supplies a noun phrase and an inflecting final verb.
const units = [];
const written = s=>s.replace(/\([ぁ-ゖー]+\)/g,'')
const kana = s=>s.replace(/[一-龯々]+\(([ぁ-ゖー]+)\)/g,'$1')
const split = s=>s.trim().split('\n').map(r=>r.split('/'))
const actions = split(`
手紙(てがみ)を/書(か)く/write,wrote,writing/a letter
写真(しゃしん)を/撮(と)る/take,took,taking/a photo
おにぎりを/作(つく)る/make,made,making/rice balls
魚(さかな)を/焼(や)く/grill/fish
野菜(やさい)を/切(き)る/cut,cut,cutting/the vegetables
スープを/温(あたた)める*/heat/the soup
お茶(ちゃ)を/入(い)れる*/make,made,making/tea
ケーキを/飾(かざ)る/decorate,decorated,decorating/the cake
床(ゆか)を/磨(みが)く/polish/the floor
お皿(さら)を/洗(あら)う/wash/the dishes
ごみを/捨(す)てる*/throw,threw,throwing/the rubbish away
部屋(へや)を/片付(かたづ)ける*/tidy,tidied,tidying/the room
机(つくえ)を/並(なら)べる*/arrange,arranged,arranging/the desks
窓(まど)を/拭(ふ)く/wipe,wiped,wiping/the windows
荷物(にもつ)を/運(はこ)ぶ/carry,carried,carrying/the luggage
自転車(じてんしゃ)を/直(なお)す/fix/the bicycle
新聞(しんぶん)を/配(くば)る/deliver/the newspapers
予定(よてい)を/決(き)める*/decide,decided,deciding/on the schedule
地図(ちず)を/描(か)く/draw,drew,drawing/a map
資料(しりょう)を/集(あつ)める*/gather/the materials
書類(しょるい)を/届(とど)ける*/deliver/the documents
メールを/送(おく)る/send,sent,sending/an email
住所(じゅうしょ)を/調(しら)べる*/look/the address up
値段(ねだん)を/比(くら)べる*/compare,compared,comparing/the prices
切符(きっぷ)を/買(か)う/buy,bought,buying/the tickets
ホテルを/予約(よやく)する/book/the hotel
動画(どうが)を/編集(へんしゅう)する/edit/the video
名簿(めいぼ)を/確認(かくにん)する/check/the list of names
古(ふる)い本(ほん)を/売(う)る/sell,sold,selling/the old books
庭(にわ)を/掃除(そうじ)する/clean/the garden
花(はな)を/植(う)える*/plant/flowers
犬(いぬ)を/洗(あら)う/wash/the dog
ピアノを/弾(ひ)く/play/the piano
歌(うた)を/歌(うた)う/sing,sang,singing/a song
山(やま)に/登(のぼ)る/climb,climbed,climbing/a mountain
海(うみ)で/泳(およ)ぐ/swim,swam,swimming/in the sea
公園(こうえん)を/走(はし)る/run,ran,running/through the park
森(もり)を/歩(ある)く/walk/through the woods
川(かわ)で/釣(つ)りをする/go,went,going/fishing at the river
テニスを/する/play/tennis
映画(えいが)を/見(み)る*/watch/a film
小説(しょうせつ)を/読(よ)む/read,read,reading/a novel
ラジオを/聞(き)く/listen/to the radio
そばを/食(た)べる*/eat,ate,eating/soba noodles
和菓子(わがし)を/食(た)べる*/eat,ate,eating/Japanese sweets
紅茶(こうちゃ)を/飲(の)む/drink,drank,drinking/black tea
温泉(おんせん)に/入(はい)る/soak/in a hot spring
美術館(びじゅつかん)に/行(い)く/go,went,going/to the art museum
友達(ともだち)に/会(あ)う/meet,met,meeting/a friend
漫画(まんが)を/描(か)く/draw,drew,drawing/manga
着物(きもの)を/着(き)る*/wear,wore,wearing/a kimono
日本語(にほんご)を/勉強(べんきょう)する/study,studied,studying/Japanese
短(みじか)い詩(し)を/書(か)く/write,wrote,writing/a short poem
新(あたら)しい靴(くつ)を/選(えら)ぶ/choose,chose,choosing/new shoes
船(ふね)に/乗(の)る/ride,rode,riding/a boat
実家(じっか)に/電話(でんわ)する/call/home
朝市(あさいち)に/出(で)かける*/go,went,going/to the morning market
古(ふる)い町(まち)を/訪(たず)ねる*/visit/an old town
馬(うま)に/乗(の)る/ride,rode,riding/a horse
ヨガを/する/do,did,doing/yoga
`)
function forms([obj,raw,v,rest]){
 const ich=raw.endsWith('*'), b=raw.replace('*',''), stem=b.slice(0,-1),
 pos='うくぐすつぬぶむる'.indexOf(b.at(-1)),suru=b.endsWith('する'),base=suru?b.slice(0,-2):stem;
 const row=(chars,s)=>ich?stem:suru?base+s:stem+chars[pos]
 const i=row('いきぎしちにびみり','し'),a=row('わかがさたなばまら','し'),e=row('えけげせてねべめれ','すれ')
 const t=ich?stem+'て':suru?i+'て':stem+(b==='行(い)く'?'って':['って','いて','いで','して','って','んで','んで','んで','って'][pos])
 const [x,p=x+'ed',g=x+'ing']=v.split(',')
 const voice=suru?base+'さ':a
 const f = {b,i,t,d:t.slice(0,-1)+(t.endsWith('で')?'だ':'た'),n:a+'ない',a,pot:ich?stem+'られる':suru?base+'できる':e+'る',pass:(ich?stem+'ら':voice)+'れる',cause:(ich?stem+'さ':voice)+'せる',vol:ich||suru?i+'よう':stem+'おこごそとのぼもろ'[pos]+'う',ba:ich?stem+'れば':e+'ば'}
 f.force=f.cause.slice(0,-1)+'られる'
 f.can=f.pot.slice(0,-1)
 f.short=t.slice(0,-1)+(t.endsWith('で')?'じゃう':'ちゃう')
 const en={x,p,g}
 f.cstem=f.cause.slice(0,-1); f.fstem=f.force.slice(0,-1)
 const out={obj,stem:i,sub:obj.replace(/を$/,'が'),rest}
 for(const [k,m] of Object.entries(f))out[k]=obj+m
 if(suru && b==='する' && obj.endsWith('を')){
   // Standalone する with a sport uses が before できる.
   out.pot=obj.slice(0,-1)+'ができる'
   out.can=obj.slice(0,-1)+'ができ'
 } else if (b==='釣(つ)りをする'){
   out.pot=obj+'釣(つ)りができる';out.can=obj+'釣(つ)りができ'
 }
 for(const [k,m] of Object.entries(en))out[k]=m+' '+rest
 return out
}
const all=actions.map(forms), tasks=all.slice(0,32), fun=all.slice(32), some=[...tasks.slice(0,20),...fun.slice(0,14)];
// Paired contexts. Each row sets up an action before conjugating its predicate.
const context = {
future:'明日(あした)は、/Tomorrow,~来週(らいしゅう)は、/Next week,~休(やす)みの日(ひ)には、/On the day off,~今度(こんど)は、/Next time,~来月(らいげつ)は、/Next month,~土曜日(どようび)は、/On Saturday,~日曜日(にちようび)は、/On Sunday,~夕方(ゆうがた)は、/This evening,',
past:'昨日(きのう)は、/Yesterday,~先週(せんしゅう)は、/Last week,~休(やす)みの日(ひ)に、/On my day off,~あのときは、/That time,~先月(せんげつ)は、/Last month,~土曜日(どようび)に、/On Saturday,~去年(きょねん)は、/Last year,~この前(まえ)、/The other day,',
often:'土曜日(どようび)は、/On Saturdays,~暇(ひま)なときは、/When I have time,~週末(しゅうまつ)は、/At weekends,~夏(なつ)は、/In summer,~日曜日(にちようび)は、/On Sundays,~日中(にっちゅう)は、/During the day,~休(やす)みの日(ひ)は、/On days off,',
now:'今(いま)、/Right now,~ちょうど今(いま)、/Just now,~みんなと一緒(いっしょ)に、/Together with everyone,~一人(ひとり)で、/On my own,~友達(ともだち)と、/With a friend,~弟(おとうと)と、/With my little brother,',
try:'練習(れんしゅう)すれば、/With practice,~時間(じかん)があれば、/Given time,~二人(ふたり)なら、/With two of us,~手伝(てつだ)ってもらえば、/With help,~道具(どうぐ)がそろえば、/With the right equipment,~今(いま)なら、/Now,~やり方(かた)が分(わ)かれば、/Once I know how,',
prep:'昼(ひる)までに、/By noon,~出発(しゅっぱつ)の前(まえ)に、/Before departure,~食事(しょくじ)の前(まえ)に、/Before the meal,~みんなが来(く)る前(まえ)に、/Before everyone comes,~朝(あさ)のうちに、/During the morning,~今日中(きょうじゅう)に、/By the end of today,~先(さき)に、/First,~帰(かえ)る前(まえ)に、/Before leaving,',
req:'今日(きょう)は、/Today,~今回(こんかい)は、/This time,~悪(わる)いけど、/Sorry to ask, but~今度(こんど)は、/Next time,~できれば、/If possible,~今(いま)は、/For now,~ここでは、/Here,~しばらくは、/For a while,',
why:'忙(いそが)しいので、/Since I’m busy,~時間(じかん)がないので、/Since I have no time,~手(て)が痛(いた)いので、/Since my hand hurts,~疲(つか)れたので、/Since I’m tired,~よく分(わ)からないので、/Since I’m unsure how,~初(はじ)めてなので、/Since this is my first time,',
other:'姉(あね)は、/My older sister~兄(あに)は、/My older brother~友達(ともだち)は、/My friend~妹(いもうと)は、/My little sister~弟(おとうと)は、/My little brother~あの人(ひと)は、/That person~あの子(こ)は、/That child~家族(かぞく)は、/My family',
by:'姉(あね)に、/My older sister~兄(あに)に、/My older brother~友達(ともだち)に、/My friend~妹(いもうと)に、/My little sister~弟(おとうと)に、/My little brother~父(ちち)に、/My father~母(はは)に、/My mother',
subject:'姉(あね)が、/My older sister~兄(あに)が、/My older brother~友達(ともだち)が、/My friend~妹(いもうと)が、/My little sister~弟(おとうと)が、/My little brother~父(ちち)が、/My father~母(はは)が、/My mother',
respect:'先生(せんせい)は、/The teacher~社長(しゃちょう)は、/The company president~山田(やまだ)先生(せんせい)は、/Professor Yamada~お客様(きゃくさま)は、/The guest~部長(ぶちょう)は、/The department head~校長(こうちょう)先生(せんせい)は、/The head teacher',
}
// Keep forms with special verb groups in every sample batch where possible.
const pools={all,tasks,fun,some}
context.ever='今(いま)までに、/So far,~子供(こども)のころに、/As a child,~旅行中(りょこうちゅう)に、/While travelling,~日本(にほん)で、/In Japan,~一人(ひとり)で、/On your own,~友達(ともだち)と、/With friends,~家族(かぞく)と、/With family,'
const followups = {
plan:'いつ、だれとするつもりですか。/When do you plan to do it and with whom?',
past:'そのあと、どうなりましたか。/What happened after that?',
habit:'どのぐらいのペースでしますか。/How often do you do it?',
now:'今(いま)、どこまでできましたか。/How far have you got now?',
help:'だれに頼(たの)むのがいいですか。/Who would be good to ask?',
why:'どうしてそう思(おも)うんですか。/What makes you think so?',
rule:'どんなときなら大丈夫(だいじょうぶ)ですか。/When would it be all right?',
learn:'どうやって覚(おぼ)えましたか。/How did you learn to do it?',
change:'前(まえ)はどうでしたか。/What was it like before?',
choice:'ほかに何(なに)ができますか。/What else can you do?',
work:'いつまでに必要(ひつよう)ですか。/When do you need it by?',
say:'それを聞(き)いて、どう思(おも)いましたか。/How did you feel when you heard that?',
wish:'できたら、次(つぎ)は何(なに)をしたいですか。/If you manage it, what would you like to do next?',
ask:'断(ことわ)られたら、どうしますか。/What will you do if they say no?',
kind:'どうやってお礼(れい)を言(い)いましたか。/How did you thank them?',
trial:'やってみて、何(なに)が難(むずか)しかったですか。/What was difficult when you tried it?',
}
const topics={D:'Daily life',S:'Study',T:'Travel',O:'Outdoors',W:'Work',F:'Food',P:'People',C:'Community',H:'Health',A:'Culture'}
function group(rows){
 for(const [meta,name,grammar,rule,jp,en] of split(rows)){
   const [topic,ctx,pool,fl]=meta.split(' ')
   if(!topics[topic]||!context[ctx]||!pools[pool]||!followups[fl]||!en) throw Error(name+meta)
   const idx=units.length+1
   const [fq,followEn]=followups[fl].split('/')
   const lines=[]
   const entries = context[ctx].split('~')
   const words=pools[pool],step=[7,11,13,17,3,1].find(k=>gcd(words.length,k)===1)
   for(let j=0;j<20;j++){
     const item=words[(idx*13+Math.floor(idx/3)+j*step)%words.length]
     const [cj,ce]=entries[(idx+j)%entries.length].split('/')
     const fill=s=>s.replace(/\$([a-zA-Z]+)/g,(_,k)=>{if(!item[k])throw Error(k+' '+name);return item[k]})
     const variant=Math.floor(j/2)%jp.split('~').length
     const phrase=fill(jp.split('~')[variant]),meaning=fill(en.split('~')[variant])
     const J=fill(cj)+'|'+phrase
     lines.push([written(J).replaceAll('|',''),kana(J),fill(ce)+'|'+meaning.replace(/(person|child) looks (happy|busy), doesn’t it/, '$1 looks $2, don’t they')])
   }
   units.push({id:'n4-plus-'+String(idx).padStart(3,'0'),name,topic:topics[topic],grammar,rule,
    prompt:'Make this about your own life. '+name+' using '+grammar+' and add a second detail before the follow-up.',
    follow:written(fq),followKana:kana(fq),followEn,lines})
 }
}
function gcd(a,b){return b?gcd(b,a%b):a}
// 01–12. The spoken forms needed to combine clauses.
group(`
D future all plan/Make a casual plan/辞書形/Use the dictionary form with friends or before another clause. Group 1 ends in a u sound, Group 2 in る. 見る → 見ます but 帰る → 帰ります. Check the group of a new る verb./$b。~$bよ。/I’ll $x.~I’ll $x, just so you know.
D future all why/Decline a plan/ない/Shift a Group 1 ending to the a row before ない. Watch 買う → 買わない. Drop る in Group 2. する → しない and 来る → こない./$n。~$nよ。/I won’t $x.~I won’t $x, just so you know.
O past fun past/Tell a friend what you did/た形/For the plain past, う・つ・る → った, む・ぶ・ぬ → んだ, く → いた, ぐ → いだ, す → した. Group 2 drops る before た. 行く → 行った, する → した, 来る → きた./$d。~$dよ。/I $p.~I $p, actually.
D past all why/Mention what you missed/なかった/Make the plain negative first, then change ない to なかった. Contrast a past decision with つもりはなかった, which only rules out the intention./$aなかった。~$aなかったんだ。/I didn’t $x.~the thing is, I didn’t $x.
C prep tasks work/Ask for a task to be done/てください/Turn the final た or だ of the plain past into て or で. 書いた → 書いて, 読んだ → 読んで, 来た → きて. Add ください for a direct polite request./$tください。~$tくれませんか。/please $x.~could you $x for me?
P req tasks rule/Ask someone to hold off/ないでください/Add でください to the short negative. 書かないでください asks someone to refrain. 書かなくて connects the negative to a reason or result./$nでください。~$nでもらえますか。/please don’t $x.~could you please avoid $g?
D now some now/Describe an action in progress/ている/Use the て form with いる for an activity in progress. With a change such as 結婚する it can describe a lasting state instead. In speech ている often becomes てる./$tいます。~$tるよ。/I’m $g.~I’m $g.
W prep tasks work/Plan a little ahead/ておく/Add おく after a て form to prepare for later. The agent acts deliberately. Compare てある, which draws attention to the prepared result./$tおきます。~$tおこう。/I’ll $x in advance.~let’s $x in advance.
P past all past/Admit what ended up happening/てしまう/The て form plus しまう can signal an unintended outcome or completion. Context supplies regret. It does not always mean by mistake./$tしまいました。~$tしまったんだ。/I ended up $g.~the thing is, I ended up $g.
W future tasks plan/Finish a job in casual speech/ちゃう・じゃう/Contract てしまう to ちゃう and でしまう to じゃう. The same sound change gives ちゃった in the past. Use these with friends./$short。~$shortよ。/I’ll go ahead and $x.~I’ll go ahead and $x.
A past fun trial/Tell a friend what you tried/てみる/Attach みる to the て form for an experiment. Compare ようとする, which emphasises an attempt that might fail./$tみました。~$tみたことがありますか。/I tried $g.~did you ever try $g?
T ever fun past/Recall an experience/たことがある/Attach ことがある to the plain past for prior experience. For a single event on a specific day use the simple past. For a span of time specify the period with に or は./$dことがありますか。~$dことがある？/did you ever $x?~did you ever $x?
`)
// Related actions form small scripts. Reversing their order changes the point in time.
const pairs = [[0,21],[2,6],[3,5],[4,3],[5,6],[6,7],[8,13],[9,11],[10,11],[11,8],[12,6],[13,9],[14,12],[15,11],[17,25],[18,19],[19,27],[20,22],[22,18],[23,24],[24,25],[26,21],[27,16],[28,11],[29,30],[31,29],[32,33],[34,1],[35,37],[36,39],[37,38],[40,41],[42,44],[43,48],[47,1],[49,52],[51,42],[53,43],[55,0],[56,24],[57,1]].map(([i,j])=>{
 const a=all[i],b=all[j]
 return {...a,other:b.b,second:b.i,next:b.d,also:b.x,more:b.p,ger:b.g}
})
pools.pairs=pairs
pools.seated=[0,2,4,6,7,11,17,18,19,21,22,23,25,26,27,41,43,44,45,49,51,52,55,1].map(i=>all[i])
context.during='母(はは)が出(で)かけている間(あいだ)に、/While my mother was out,~子供(こども)が寝(ね)ている間(あいだ)に、/While the child was asleep,~兄(あに)が働(はたら)いている間(あいだ)に、/While my brother was working,~みんなが食事(しょくじ)をしている間(あいだ)に、/While everyone was eating,~姉(あね)が電話(でんわ)している間(あいだ)に、/While my sister was on the phone,~父(ちち)が休(やす)んでいる間(あいだ)に、/While my father rested,'
context.before='今(いま)のうちに、/While there’s still time,~休(やす)みのうちに、/Before the break ends,~明(あか)るいうちに、/Before it gets dark,~時間(じかん)があるうちに、/While there’s time,~元気(げんき)なうちに、/While I still have energy,~忘(わす)れないうちに、/Before I forget,'
context.music='ラジオを聞(き)きながら、/While listening to the radio,~おしゃべりしながら、/While chatting,~音楽(おんがく)を聞(き)きながら、/While listening to music,~歌(うた)いながら、/While singing,~鼻歌(はなうた)を歌(うた)いながら、/While humming,~話(はな)しながら、/While talking,'
context.asis='帽子(ぼうし)をかぶったまま、/With my hat still on,~上着(うわぎ)を着(き)たまま、/With my jacket still on,~眼鏡(めがね)をかけたまま、/With my glasses still on,~窓(まど)を開(あ)けたまま、/With the window still open,~椅子(いす)に座(すわ)ったまま、/Still seated,~コートを着(き)たまま、/With my coat still on,'
context.without='休(やす)まずに、/Without a break,~だれにも相談(そうだん)せずに、/Without asking anyone for advice,~何(なに)も言(い)わずに、/Without a word,~寝(ね)ずに、/Without sleeping,~昼(ひる)ご飯(はん)も食(た)べずに、/Without even eating lunch,~人(ひと)に頼(たの)まずに、/Without asking anyone for help,'
context.skip='休(やす)まないで、/Without taking a break,~相談(そうだん)しないで、/Without consulting anyone,~何(なに)も言(い)わないで、/Without a word,~朝(あさ)ご飯(はん)を食(た)べないで、/Without eating breakfast,~お茶(ちゃ)も飲(の)まないで、/Without even having tea,~人(ひと)に頼(たの)まないで、/Without asking anyone for help,'
context.sharp='今朝(けさ)までに、/By this morning,~昼(ひる)までに、/By noon,~昨日(きのう)までに、/By yesterday,~金曜日(きんようび)までに、/By Friday,~夕方(ゆうがた)までに、/By evening,~九時(くじ)までに、/By nine,~会議(かいぎ)までに、/By the meeting,'
// 13–29. Timing, order and how two actions fit together.
group(`
P often fun habit/Describe an occasional outing/ることがある/Use a dictionary form plus ことがある for something that happens now and then. A past form before こと changes this to an experience./$bことがあります。~$bこともあります。/I sometimes $x.~I sometimes $x too.
A past pairs past/Give a couple of examples/たり～たりする/Add り to the plain past of each action, then put the real tense on する. The list gives examples and leaves the exact order open./$dり、$nextりしました。~$dり、$nextりしたよ。/I did things like $g and $ger.~I did things like $g and $ger.
W future pairs plan/Explain the order of two jobs/てから/Use the て form with から when completing the first action matters for the second one. The tense goes on the final verb./$tから、$secondます。~$tから、$otherつもりです。/I’ll $x and then $also.~I plan to $also once I $x.
D past pairs past/Explain what you did first/前に/Use a dictionary form before 前に even in a story about the past. With a noun use の前に. The action at the end of this sentence happened first./$other前(まえ)に、$iました。~$other前(まえ)に、$dよ。/before $ger, I $p.~I $p before $ger.
C past pairs past/Describe what came afterwards/た後で/Put the completed action in the た form before 後で and put the actual tense on the next action. A noun takes の後で./$d後(あと)で、$secondました。~$d後(あと)で、$nextんだ。/after $g, I $more.~what happened after $g was that I $more.
S often tasks habit/Describe what you do at a certain time/とき/Use a dictionary form before とき when the event is pending or starting. A past form before とき suggests it has happened. A noun needs の./$bとき、メモを見(み)ます。~$bとき、時間(じかん)を計(はか)ります。/when I $x, I check my notes.~when I $x, I time myself.
D now all plan/Announce what is about to happen/るところ/Use the dictionary form with ところだ when an action is about to start. ているところ means mid-action and たところ means just finished./$bところです。~$bところなんです。/I’m about to $x.~I’m just about to $x.
W now some now/Say you are in the middle of a job/ているところ/Add ところ to the ている form to stress the exact stage of an activity. With a visitor or caller, ところなんです can explain why you are busy./$tいるところです。~$tいるところなんです。/I’m in the middle of $g.~I’m right in the middle of $g.
D now some past/Report something just completed/たところ/Attach ところだ to the plain past for an event that has just finished. A longer personal sense of recency calls for ばかり./$dところです。~$dところなんです。/I’ve just finished $g.~I’ve only just finished $g.
A other fun say/Tell a friend about a recent event/たばかり/Use たばかり to present something as recent from your point of view, even if days have passed. The verb before ばかり carries the past marker./$dばかりです。~$dばかりなんです。/only recently $p.~only just $p.
D music tasks habit/Describe multitasking/ながら/Attach ながら to the stem before ます, then state the main activity. Both actions normally have the same person doing them. Use 間に for a different subject./$iます。~$iました。/I $x.~I $p.
W sharp tasks work/Say you met a deadline/までに/Use までに for the latest point by which a single event must occur. まで alone normally shows an activity continuing up to the endpoint./$iました。~$tおきました。/I $p.~I had already $p in preparation.
O before tasks plan/Act while you still can/うちに/Use い adjective plus うちに or noun plus のうちに for a window of opportunity. A negative plain verb with うちに means before that change occurs./$tおきます。~$bつもりです。/I’ll $x in advance.~I plan to $x.
P during tasks past/Fit something into a free interval/間に/Attach 間に to an ongoing clause such as 寝ている. It marks a shorter event within the interval. 間 alone often describes something continuing throughout./$iました。~$tおきました。/I $p.~I $p in advance.
D asis seated past/Leave something as it is/まま/A た form before まま describes a resulting state that continues during another action. Compare ながら, which links two activities in progress./$iました。~$tしまいました。/I $p.~I ended up $g.
W without tasks past/Describe a step you omitted/ずに/Replace ない with ずに to express doing one thing without doing another. The irregular verbs are する → せずに and 来る → こずに. This is slightly formal./$iました。~$tしまいました。/I $p.~I ended up $g.
D skip all past/Tell a friend what you skipped/ないで/Put で after the short negative to say without doing. Unlike なくて, this version usually links two actions under the same person’s control./$iました。~$dよ。/I $p.~I $p.
`)
const pick=(...ids)=>ids.map(k=>all[k])
pools.dest=pick(1,7,10,13,14,15,16,19,20,23,24,27,28,30,32,33,34,35,36,37,38,39,40,43,44,45,46,48,50,51,53,54,58,59)
pools.skill=pick(0,1,2,3,4,6,7,15,18,25,26,32,33,34,35,36,38,39,41,49,50,52,58,59)
pools.external=fun.filter((o,i)=>i!==23)
// Keep the reason for ease or difficulty tied to the action.
pools.flex=split(`
0/ペンが軽(かる)い/the pen is light/ペンが重(おも)い/the pen is heavy
1/明(あか)るい/it’s bright/暗(くら)い/it’s dark
2/ご飯(はん)が温(あたた)かい/the rice is warm/ご飯(はん)が熱(あつ)すぎる/the rice is too hot
4/包丁(ほうちょう)がよく切(き)れる/the knife is sharp/包丁(ほうちょう)が切(き)れない/the knife is blunt
7/台(だい)が回(まわ)る/the stand rotates/台(だい)が動(うご)く/the stand moves about
8/家具(かぐ)が少(すく)ない/there’s little furniture/家具(かぐ)が多(おお)い/there’s a lot of furniture
9/台所(だいどころ)が広(ひろ)い/the kitchen is spacious/台所(だいどころ)が狭(せま)い/the kitchen is cramped
12/軽(かる)い/they’re light/重(おも)い/they’re heavy
13/柄(え)が長(なが)い/the handle is long/柄(え)が短(みじか)い/the handle is short
14/車(くるま)がある/there’s a car/車(くるま)がない/there’s no car
15/工具(こうぐ)がそろっている/all the tools are here/工具(こうぐ)が足(た)りない/some tools are missing
17/みんながそろっている/everyone is here/連絡(れんらく)が取(と)れない/we can’t reach everyone
18/紙(かみ)が大(おお)きい/the paper is large/紙(かみ)が小(ちい)さい/the paper is small
21/キーボードがある/there’s a keyboard/電波(でんぱ)が弱(よわ)い/the signal is weak
22/名前(なまえ)が分(わ)かる/I know the name/名前(なまえ)が分(わ)からない/I don’t know the name
23/表(ひょう)がある/there’s a chart/表(ひょう)がない/there’s no chart
26/画面(がめん)が大(おお)きい/the screen is big/画面(がめん)が小(ちい)さい/the screen is small
27/字(じ)が大(おお)きい/the print is large/字(じ)が小(ちい)さい/the print is small
30/土(つち)が柔(やわ)らかい/the soil is soft/土(つち)が硬(かた)い/the soil is hard
36/人(ひと)が少(すく)ない/there aren’t many people/人(ひと)が多(おお)い/there are many people
41/静(しず)かな/it’s quiet/うるさい/it’s noisy
49/机(つくえ)が広(ひろ)い/the desk is spacious/机(つくえ)が狭(せま)い/the desk is cramped
51/先生(せんせい)がいる/there’s a teacher/先生(せんせい)がいない/there’s no teacher
`).map(([k,easy,good,hard,bad])=>({...all[k],easy,good,hard,bad}))
pools.long=split(`
0/wrote too many letters
1/took too many photos
2/made too many rice balls
4/cut up too many vegetables
6/made too much tea
14/carried too much luggage
19/gathered too much material
21/sent too many emails
24/bought too many tickets
32/played the piano for too long
33/sang too many songs
35/swam in the sea for too long
36/spent too long running through the park
37/spent too long walking through the woods
39/played too much tennis
40/watched too many films
41/read too many novels
42/spent too long listening to the radio
44/ate too many Japanese sweets
45/drank too much black tea
51/studied Japanese for too long
59/did too much yoga
`).map(([k,excess])=>({...all[k],excess}))
// A purpose clause needs a specific reason, not a random second verb.
pools.tools=split(`
1/カメラを借(か)りました/I borrowed a camera
2/米(こめ)を買(か)いました/I bought rice
3/炭(すみ)を用意(ようい)しました/I prepared charcoal
4/包丁(ほうちょう)を研(と)ぎました/I sharpened a knife
6/お湯(ゆ)を沸(わ)かしました/I boiled water
7/いちごを買(か)いました/I bought strawberries
8/ブラシを探(さが)しました/I looked for a brush
9/ゴム手袋(てぶくろ)をしました/I put on rubber gloves
12/会議室(かいぎしつ)を開(あ)けました/I opened the meeting room
14/車(くるま)を借(か)りました/I hired a car
15/工具(こうぐ)を借(か)りました/I borrowed some tools
16/早(はや)く起(お)きました/I got up early
18/大(おお)きな紙(かみ)を広(ひろ)げました/I spread out a large sheet of paper
20/会社(かいしゃ)に寄(よ)りました/I stopped at the office
21/パソコンを借(か)りました/I borrowed a computer
24/駅(えき)に行(い)きました/I went to the station
25/旅行会社(りょこうがいしゃ)に電話(でんわ)しました/I rang a travel agent
29/ほうきを買(か)いました/I bought a broom
30/土(つち)を買(か)いました/I bought soil
34/丈夫(じょうぶ)な靴(くつ)を買(か)いました/I bought sturdy shoes
35/水着(みずぎ)を持(も)ってきました/I brought a swimsuit
38/えさを用意(ようい)しました/I prepared some bait
39/コートを予約(よやく)しました/I booked a court
40/映画館(えいがかん)に行(い)きました/I went to the cinema
41/図書館(としょかん)に寄(よ)りました/I stopped at the library
51/辞書(じしょ)を買(か)いました/I bought a dictionary
`).map(([k,need,tool])=>({...all[k],need,tool}))
context.improve='毎日(まいにち)練習(れんしゅう)して、/With daily practice,~先生(せんせい)に習(なら)って、/After lessons with a teacher,~何度(なんど)もやって、/After trying many times,~動画(どうが)で勉強(べんきょう)して、/After studying videos,~少(すこ)しずつ、/Little by little,~友達(ともだち)のおかげで、/Thanks to a friend,'
context.quality='$easyので、/Since $good,'
context.obstacle='$hardので、/Since $bad,'
context.limit='昨日(きのう)は、/Yesterday,~先月(せんげつ)は、/Last month,~休(やす)みの日(ひ)に、/On my day off,~つい、/Without thinking,~連休中(れんきゅうちゅう)に、/Over the long weekend,~週末(しゅうまつ)は、/At the weekend,'
context.you='次(つぎ)は、/Next time,~今日(きょう)は、/Today,~今度(こんど)は、/This time,~明日(あした)は、/Tomorrow,~来週(らいしゅう)は、/Next week,~週末(しゅうまつ)は、/At the weekend,'
// 30–50. Intentions, purpose, ability and desire.
group(`
T future dest plan/Give a reason for going out/に行く・に来る/Put the stem before ます in front of に and a verb of movement. 釣りに行く also works with an activity noun. Contrast a destination marked by に./$iに行(い)きます。~$iに行(い)きませんか。/I’m going out to $x.~would you like to go and $x?
W past tools why/Explain what a purchase was for/ために/A dictionary form plus ために states an intentional goal. Keep the same actor for both actions. A noun uses のために. For an ability goal consider ように./$bために、$need。/to $x, $tool.
S past skill learn/Practise with a goal in mind/ように/Put a potential or negative form before ように to work towards a result. Compare the deliberate goal expressed by ために after a dictionary form./$potように、練習(れんしゅう)しました。~$potように、教(おし)えてもらいました。/I practised so I could $x.~I got someone to teach me so I could $x.
H often all habit/Build a habit/ようにする/Use the dictionary or negative form with ようにする for a conscious effort. ようにしている describes maintaining that effort over time./$bようにしています。~$nようにしています。/I make a point of $g.~I try to avoid $g.
S improve skill change/Describe a new skill/ようになる/Follow the potential form with ようになる when an ability emerges over time. In the past ようになった shows the change has already taken place./$potようになりました。~$potようになったんです。/I’ve become able to $x.~I can now $x.
D future all why/Announce your own decision/ことにする/Put ことにする after a dictionary or negative form for a decision you control. ことにした reports the decision as made, even if the action is future./$bことにしました。~$nことにしました。/I’ve decided to $x.~I’ve decided against $g.
C future tasks work/Explain a group arrangement/ことになる/Add ことになる to a dictionary or negative form when arrangements or circumstances decide the outcome. Compare ことにする for taking the decision yourself./$bことになりました。~$bことになっています。/it’s been decided that I’ll $x.~I’m scheduled to $x.
T future fun plan/Describe your intentions/つもり/Use a dictionary form with つもりだ for a settled intention. For a negative intention put ない before つもり. A question about a superior’s intentions may sound blunt./$bつもりです。~$nつもりです。/I intend to $x.~I intend to avoid $g.
W future tasks work/Outline what is scheduled/予定/Use a verb in the dictionary form with 予定です for a planned event. Use の after a noun. つもり is more personal and need not be on a schedule./$b予定(よてい)です。~$b予定(よてい)ですか。/I’m due to $x.~are you due to $x?
P you all plan/Invite a friend along/意向形/Shift Group 1 to the o row and add う. For Group 2 drop る and add よう. する → しよう, 来る → こよう. A rising tone invites agreement./$vol。~一緒(いっしょ)に$volよ。/let’s $x.~let’s $x together.
O future all plan/Float a possible plan/ようと思う/Use the volitional form with と思う for an idea about your own next action. と思っている suggests you have been considering it for some time./$volと思(おも)います。~$volと思(おも)っています。/I think I’ll $x.~I’m thinking of $g.
A often fun habit/Talk about the things you enjoy/のが好き/Use plain verb plus の to turn an activity into a noun phrase. Mark it with が before 好き or 得意. こと can also turn a verb into a noun./$bのが好(す)きです。~$bのが一番(いちばん)好(す)きです。/I like $g.~what I like most is $g.
S try tasks choice/Explain what is possible/ことができる/Combine a dictionary form and ことができる. Use this longer construction for general ability or circumstances. The shorter potential often sounds more conversational./$bことができます。~$bことができると思(おも)います。/I can $x.~I think I can $x.
S try skill learn/Demonstrate a skill/可能形/Shift a Group 1 ending to the e row and add る. Group 2 replaces る with られる. する → できる, 来る → こられる. Both を and が can mark an object here./$canます。~$potと思(おも)います。/I’m able to $x.~I reckon I can $x.
D quality flex why/Describe a convenient place/やすい/Attach やすい to the stem used before ます for something easy to do. It behaves like an い adjective. やすかったです puts the ease in the past./$iやすいです。~$iやすいですね。/it’s easy to $x.~it’s easy to $x, isn’t it?
D obstacle flex why/Explain an awkward task/にくい/Attach にくい to a verb stem to describe difficulty. にくい behaves like an い adjective. It implies an obstacle, while a negative potential rules out ability./$iにくいです。~$iにくいんです。/it’s hard to $x.~I find it awkward to $x.
H limit long change/Admit you overdid something/すぎる/Attach すぎる to the stem before ます for too much of an activity. With an い adjective drop い and with a な adjective drop な. すぎる conjugates as a Group 2 verb./$iすぎました。~$iすぎたんです。/I $excess.~I $excess.
P you tasks ask/Tell someone what you want them to do/てほしい/Use the て form with ほしい for a desired action by someone else. Use に for that person. For a polite request choose ていただけませんか instead./$tほしいです。~$tほしいんだけど。/I’d like you to $x.~I was hoping you’d $x.
O you external wish/Ask someone about a wish/たい/Attach たい to the stem before ます. Use たいですか to ask what someone wants. たくない means no desire and たかった reports a past wish./$iたいですか。~$iたい？/would you like to $x?~do you want to $x?
P other external say/Describe someone else’s wish/たがる/Attach たがる to a verb stem to describe visible signs of wanting something. Use たがっている for a current desire. Reserve たい for your own wish or a direct question./$iたがっています。~$iたがっていました。/seems keen to $x.~seemed keen to $x.
`)
// Deliberate preparation versus an observable result. English past participles are explicit.
const results=split(`
窓(まど)/開(あ)く/開(あ)ける/window/open/opened
店(みせ)/閉(し)まる/閉(し)める/shop/close/closed
電気(でんき)/つく/つける/light/come on/switched on
テレビ/消(き)える/消(け)す/television/go off/switched off
車(くるま)/止(と)まる/止(と)める/car/stop/stopped
お湯(ゆ)/沸(わ)く/沸(わ)かす/water/come to the boil/boiled
机(つくえ)/並(なら)ぶ/並(なら)べる/desks/line up/lined up
手紙(てがみ)/届(とど)く/届(とど)ける/letter/arrive/delivered
値段(ねだん)/下(さ)がる/下(さ)げる/price/go down/reduced
音量(おんりょう)/上(あ)がる/上(あ)げる/volume/go up/turned up
予定(よてい)/決(き)まる/決(き)める/schedule/be set/decided
道具(どうぐ)/集(あつ)まる/集(あつ)める/tools/come together/gathered
時計(とけい)/直(なお)る/直(なお)す/clock/be fixed/repaired
計画(けいかく)/変(か)わる/変(か)える/plan/change/changed
席(せき)/空(あ)く/空(あ)ける/seat/become free/kept free
椅子(いす)/動(うご)く/動(うご)かす/chair/move/moved
部屋(へや)/片付(かたづ)く/片付(かたづ)ける/room/become tidy/tidied
壁(かべ)/汚(よご)れる/汚(よご)す/wall/get dirty/dirtied
ドア/開(あ)く/開(あ)ける/door/open/opened
門(もん)/閉(し)まる/閉(し)める/gate/close/closed
エアコン/つく/つける/air conditioner/come on/switched on
火(ひ)/消(き)える/消(け)す/fire/go out/put out
自転車(じてんしゃ)/止(と)まる/止(と)める/bicycle/stop/parked
写真(しゃしん)/並(なら)ぶ/並(なら)べる/photographs/line up/arranged
`)
pools.ready=results.filter((_,i)=>i!==17).map(([n,v,w,eng,iv,pp])=>{
 const te=forms(['',w+(w.endsWith('る')?'*':''),'move','it']).t
 return {thing:n,prepared:te,state:'the '+eng+(/s$/.test(eng)?' have':' has')+' been '+pp}
})
context.already='もう、/Already,~ご覧(らん)のとおり、/As you can see,~先(さき)に、/In advance,~言(い)われたとおり、/As requested,~念(ねん)のため、/As a precaution,~お約束(やくそく)どおり、/As promised,'
group(`
C already ready work/Show what has been prepared/てある/Attach ある to a transitive て form. The prepared object is often marked by が and the doer stays in the background. Contrast 窓が開いている, which simply describes an open window./$thingが$preparedあります。~$thingが$preparedありますよ。/$state.~$state.
`)
// 51–62. Directions, permission and advice.
context.direct='今日(きょう)は、/Today,~今度(こんど)は、/Next time,~先(さき)に、/First,~すぐに、/Right away,~明日(あした)は、/Tomorrow,~出発(しゅっぱつ)までに、/By the time you leave,~今(いま)のうちに、/While you have time,'
context.ban='ここで、/Here,~今(いま)は、/For now,~勝手(かって)に、/Without permission,~授業中(じゅぎょうちゅう)に、/During class,~人(ひと)の前(まえ)で、/In front of others,~夜中(よなか)に、/In the middle of the night,'
context.duty='当番(とうばん)なので、/Since it’s my turn,~頼(たの)まれたので、/Since I’ve been asked,~今日(きょう)は、/Today,~今回(こんかい)は、/This time,~仕事(しごと)で、/For work,~手伝(てつだ)いで、/To help out,'
context.advice='念(ねん)のため、/To be safe,~できれば、/If possible,~最初(さいしょ)は、/At first,~今度(こんど)は、/Next time,~今(いま)のうちに、/While there’s still time,~できるだけ早(はや)く、/As soon as possible,'
context.suggest='気分転換(きぶんてんかん)に、/For a change of pace,~今度(こんど)は、/Next time,~天気(てんき)がよければ、/If it’s fine,~休(やす)みの日(ひ)に、/On your day off,~せっかくだから、/Since you have the chance,~週末(しゅうまつ)に、/At the weekend,'
context.question='いつ、/When~どこで、/Where~だれと、/With whom~どうやって、/How~何時(なんじ)に、/At what time~何曜日(なんようび)に、/On which day'
group(`
P direct tasks rule/Give a firm instruction/なさい/Attach なさい to the stem before ます. This is a firm direction from a parent or teacher. Avoid directing a customer or senior this way./$iなさい。~$iなさいね。/$x.~please $x.
C ban tasks rule/Recognise a blunt warning/禁止のな/Put な after the dictionary form for a strong prohibition. This form can sound harsh. For an everyday request use ないでください instead./$bな。~$bなよ。/don’t $x!~don’t you $x!
C you all rule/Check permission/てもいい/Attach もいいですか to the て form to ask whether an action is allowed. てもかまいませんか is a more formal way to check./$tもいいですか。~$tもかまいませんか。/may I $x?~would it be all right if I $p?
D ban tasks rule/Explain a restriction/てはいけない/Use てはいけない to state a rule or prohibition. Casual ては becomes ちゃ and では becomes じゃ. Compare なくてもいい, which removes an obligation./$tはいけません。~$tはいけないんです。/you mustn’t $x.~it’s forbidden to $x.
P you tasks plan/Release someone from a task/なくてもいい/Replace ない with なくてもいい to remove an obligation. The listener can still do the task. Compare てはいけない for a ban./$aなくてもいいです。~$aなくても大丈夫(だいじょうぶ)です。/you don’t have to $x.~it’s fine if you don’t $x.
D duty tasks work/Explain an everyday duty/ないといけない/Use the short negative and といけない for an obligation. The second half is often left out when speaking. Contrast ないでいい for no obligation./$nといけません。~$nと。/I have to $x.~I’ve got to $x.
W prep tasks work/State a formal obligation/なければならない/Turn ない into なければ and add ならない. This is common in careful explanations or formal rules. A casual contraction is なきゃ./$aなければなりません。~$aなきゃ。/I must $x.~I’ve got to $x.
W duty tasks work/Explain why something must be done/なくてはいけない/Change ない to なくて and add はいけない to express necessity. The spoken contraction なくちゃ can stand alone in conversation./$aなくてはいけません。~$aなくちゃ。/I need to $x.~I’ve got to $x.
H advice tasks why/Recommend an action/たほうがいい/Use the plain past before ほうがいい to recommend a course of action. The action itself can be in the future. Soften direct advice with と思います./$dほうがいいです。~$dほうがいいと思(おも)います。/you’d better $x.~I think you should $x.
H you all why/Advise someone against a plan/ないほうがいい/Keep the verb in its plain negative before ほうがいい for advice against an action. Positive advice uses the た form instead./$nほうがいいです。~$nほうがいいと思(おも)います。/you’d better not $x.~I don’t think you should $x.
O suggest external wish/Suggest an alternative/たらどう/Put ら after the plain past form and add どうですか. This offers a suggestion, though a sharp tone can sound critical./$dらどうですか。~$dらどう？/how about $g?~why don’t you $x?
W question tasks work/Ask how to proceed/ばいいですか/Use a question word and the ば conditional with いいですか to seek guidance. Group 1 uses the e row plus ば. Group 2 uses れば. する → すれば, 来る → くれば./$baいいですか。~$baいいでしょうか。/should I $x?~would it be best to $x?
`)
// 63–71. Each first clause has a meaningful outcome and a plausible exception.
pools.cause=split(`
2/昼(ひる)ご飯(はん)の準備(じゅんび)が楽(らく)になります/it’s easier to get lunch ready
4/料理(りょうり)の時間(じかん)が短(みじか)くなります/cooking takes less time
6/気持(きも)ちが落(お)ち着(つ)きます/I feel calmer
8/床(ゆか)がきれいになります/the floor gets clean
10/部屋(へや)が広(ひろ)く感(かん)じられます/the room feels bigger
11/探(さが)し物(もの)が見(み)つかります/I find what I was looking for
13/外(そと)がよく見(み)えます/I can see outside clearly
15/通勤(つうきん)が楽(らく)になります/my commute gets easier
18/道(みち)を覚(おぼ)えやすくなります/it’s easier to learn the route
19/説明(せつめい)がしやすくなります/it’s easier to explain
22/場所(ばしょ)が分(わ)かります/I know where it is
23/安(やす)い店(みせ)が分(わ)かります/I can tell which shop is cheap
28/本棚(ほんだな)に場所(ばしょ)ができます/there’s room on the bookshelf
30/庭(にわ)が明(あか)るくなります/the garden looks brighter
32/いい気分(きぶん)になります/I feel good
33/元気(げんき)が出(で)ます/I feel more energetic
34/足(あし)が疲(つか)れます/my legs get tired
35/おなかがすきます/I get hungry
36/体(からだ)が温(あたた)まります/I warm up
37/気分(きぶん)が変(か)わります/my mood changes
39/汗(あせ)をかきます/I break a sweat
41/眠(ねむ)くなります/I get sleepy
45/目(め)が覚(さ)めます/I feel more awake
46/疲(つか)れが取(と)れます/I feel refreshed
48/気持(きも)ちが明(あか)るくなります/I cheer up
51/分(わ)かる言葉(ことば)が増(ふ)えます/I understand more words
59/体(からだ)が軽(かる)く感(かん)じられます/my body feels lighter
`).map(([k,outcome,result])=>({...all[k],outcome,result}))
context.cond='たいてい、/Usually,~私(わたし)の場合(ばあい)、/In my case,~いつも、/Every time,~不思議(ふしぎ)なことに、/Curiously,~最近(さいきん)は、/These days,~経験(けいけん)から言(い)うと、/In my experience,'
context.though='忙(いそが)しくても、/Even if I’m busy,~疲(つか)れていても、/Even if I’m tired,~だれも手伝(てつだ)ってくれなくても、/Even if no one helps me,~少(すこ)し時間(じかん)がかかっても、/Even if it takes a little time,~難(むずか)しくても、/Even if it’s difficult,~うまくいかなくても、/Even if it goes badly,'
context.expect='忙(いそが)しかったのに、/Despite being busy,~休(やす)みだったのに、/Despite it being a day off,~疲(つか)れていたのに、/Despite being tired,~時間(じかん)がなかったのに、/Despite having no time,~手(て)が痛(いた)かったのに、/Despite having a sore hand,~初(はじ)めてだったのに、/Despite it being my first time,'
context.cause='時間(じかん)があるので、/Since I have time,~急(いそ)いでいるので、/Because I’m in a hurry,~心配(しんぱい)なので、/Because I’m worried,~今日(きょう)は暇(ひま)なので、/Since I’m free today,~明日(あした)は忙(いそが)しいので、/Since I’m busy tomorrow,~手伝(てつだ)いたいので、/Since I want to help,'
context.list='天気(てんき)もいいし、時間(じかん)もあるし、/The weather is fine and we have time, so~久(ひさ)しぶりだし、みんなもいるし、/It’s been a while and everyone is here, so~明日(あした)は休(やす)みだし、まだ早(はや)いし、/Tomorrow is a day off and it’s still early, so~せっかく来(き)たし、時間(じかん)もあるし、/We’ve come all this way and have time, so~楽(たの)しいし、いい経験(けいけん)にもなるし、/It’s fun and good experience too, so'
context.mixed='難(むずか)しいけれど、/It’s difficult, but~忙(いそが)しいけれど、/I’m busy, but~少(すこ)し疲(つか)れたけど、/I’m a little tired, but~明日(あした)は仕事(しごと)だけど、/I have work tomorrow, but~まだ下手(へた)だけど、/I’m not very good yet, but~不安(ふあん)だけれど、/I’m nervous, but'
group(`
H cond cause habit/Explain what usually happens/と（条件）/A plain nonpast verb plus と marks a regular or automatic outcome. Avoid using a request or invitation as its direct result. For that, consider たら./$bと、$outcome。/when I $x, $result.
D cond cause why/Describe what would help/ば（条件）/Group 1 moves to the e row plus ば. Group 2 takes れば. する → すれば, 来る → くれば. Use ば to focus on the condition for a result./$ba、$outcome。/if I $x, $result.
C future pairs plan/Agree on what comes next/たら（条件）/Add ら to a plain past form for a condition or sequence. The first action can still be in the future. Invitations and requests may follow./$dら、$secondましょう。~$dら、$secondませんか。/once we $x, let’s $also.~once we $x, shall we $also?
T advice tools plan/Give advice based on a plan/なら/Use a plain verb plus なら to pick up a proposal. The advice can apply before the proposed action. A noun or な adjective goes straight before なら./$bなら、準備(じゅんび)をしてください。~$bなら、早(はや)めに教(おし)えてください。/if you plan to $x, get ready first.~if you plan to $x, please let me know early.
W though tasks why/Persist despite a setback/ても/Put も after the て form to show that something still holds even if a condition applies. い adjectives take くても, nouns and な adjectives take でも./$iます。~$bつもりです。/I’ll $x.~I intend to $x.
P expect tasks say/Point out a surprising result/のに/Follow a plain clause with のに for a result contrary to expectation. Use なのに after nouns and な adjectives in the nonpast. Compare the neutral contrast けれど./$iました。~一人(ひとり)で$dんです。/I $p.~I $p on my own.
W cause tasks why/Offer a reason politely/ので/Use plain form plus ので for an explanation. In the affirmative nonpast use なので after a noun or な adjective. から often sounds more direct./今(いま)$iます。~先(さき)に$tおきます。/I’ll $x now.~I’ll $x in advance.
O list external plan/Build a case for an outing/し～し/Attach し to plain predicates to stack reasons and imply there may be others. Keep だ after a noun or な adjective. Use も to emphasise the list./$iましょう。~$iませんか。/let’s $x.~shall we $x?
S mixed skill trial/Admit a reservation/けれど・けど/Add けれど or the shorter けど after a predicate to soften a contrast. Keep だ when a noun or な adjective stands in plain nonpast form./$tみます。~$tみたいです。/I’ll try $g.~I’d like to try $g.
`)
pools.actions=split(`
泣(な)き/cry
笑(わら)い/laugh
怒(おこ)り/get angry
歌(うた)い出(だ)し/start singing
立(た)ち上(あ)がり/stand up
転(ころ)び/fall over
眠(ねむ)り/fall asleep
寝(ね)てしまい/doze off
走(はし)り出(だ)し/start running
飛(と)び込(こ)み/jump in
話(はな)し始(はじ)め/start talking
倒(たお)れ/collapse
帰(かえ)り/go home
何(なに)か言(い)い/say something
踊(おど)り出(だ)し/start dancing
目(め)を覚(さ)まし/wake up
くしゃみをし/sneeze
あくびをし/yawn
乗(の)り遅(おく)れ/miss the train
外(そと)に出(で)/go outside
手(て)を挙(あ)げ/raise a hand
水(みず)をこぼし/spill the water
`).map(([about,soon])=>({about,soon}))
// 72–85. Evidence, reported speech and indirect questions.
context.evidence='様子(ようす)を見(み)ると、/Judging by how things look,~写真(しゃしん)を見(み)ると、/Judging from the photo,~話(はなし)を聞(き)くと、/Judging from what I hear,~記録(きろく)によると、/According to the record,~どうやら、/From the looks of it,~日記(にっき)を読(よ)むと、/Judging by the diary,'
context.hear='友達(ともだち)の話(はなし)では、/According to a friend,~先生(せんせい)によると、/According to the teacher,~姉(あね)の話(はなし)では、/According to my older sister,~兄(あに)の話(はなし)では、/According to my older brother,~母(はは)の話(はなし)では、/According to my mother,~父(ちち)によると、/According to my father,'
context.uncertain='明日(あした)、/Tomorrow,~今度(こんど)、/Next time,~今週末(こんしゅうまつ)、/This weekend,~来週(らいしゅう)、/Next week,~次(つぎ)の休(やす)みに、/On my next day off,~日曜日(にちようび)、/On Sunday,'
context.quoted='会議(かいぎ)で、/At the meeting,~昨日(きのう)、/Yesterday,~電話(でんわ)で、/On the phone,~学校(がっこう)で、/At school,~さっき、/A moment ago,~集(あつ)まりで、/At the gathering,'
context.people='私(わたし)の友達(ともだち)は、/My friend~あの人(ひと)は、/That person~あの選手(せんしゅ)は、/That athlete~弟(おとうと)は、/My younger brother~妹(いもうと)は、/My younger sister~うちの子(こ)は、/My child'
group(`
T uncertain fun plan/Keep a plan open/かもしれない/Add かもしれない after the plain form to acknowledge a possibility. Drop final だ on nouns and な adjectives. In conversation かも can stand alone./$bかもしれません。~$bかも。/I might $x.~maybe I’ll $x.
W other tasks why/Express a reasoned expectation/はず/Use a plain verb with はず when evidence or a plan supports what you expect. A noun takes の and a な adjective takes な. ないはず expresses an expected negative./$bはずです。~もう$dはずです。/is supposed to $x.~should have finished $g by now.
C other external why/Make a prediction/でしょう/Use a plain verb with でしょう for a probable result. Drop だ after a noun or な adjective. Rising intonation can ask for agreement instead of predicting./たぶん$bでしょう。~おそらく$nでしょう。/will probably $x.~probably won’t $x.
P uncertain all plan/Share a tentative idea/と思う/Put a plain statement before と思う to mark it as a thought. Keep だ for nouns and な adjectives. Use ないと思う when you expect a negative outcome./$bと思(おも)います。~$nと思(おも)います。/I think I’ll $x.~I don’t think I’ll $x.
P other tasks say/Report a promise/と言う/Use a plain clause followed by と言う for reported speech. A direct quotation can instead keep the speaker’s original polite ending. って is a casual quotation marker./自分(じぶん)で$bと言(い)いました。~自分(じぶん)で$bって言(い)ってたよ。/said they’d $x themselves.~said they’d personally $x.
C quoted tasks say/Pass on something you heard/と聞く/Put the content of a report in plain form before と聞きました. Mark the source with に or から and the setting with で./みんなで$bと聞(き)きました。~明日(あした)$bと聞(き)きました。/I heard we’d all $x together.~I heard we’d $x tomorrow.
A hear external say/Quote a source/そうだ（伝聞）/Attach そうだ to a complete plain statement including だ after nouns. The plain past can report something that happened. A verb stem plus そうだ suggests appearances instead./田中(たなか)さんは$dそうです。~田中(たなか)さんは明日(あした)$bそうです。/I hear Tanaka $p.~I hear Tanaka will $x tomorrow.
O people actions why/Describe what seems imminent/そうだ（様子）/Attach そうだ to the stem before ます when you infer an impending action from signs. Compare dictionary form plus そうだ for reported information./今(いま)にも$aboutそうです。~もうすぐ$aboutそうです。/looks ready to $soon at any moment.~looks likely to $soon soon.
P evidence tasks say/Report a likely explanation/らしい/Attach らしい to a plain verb when a conclusion comes from indirect clues or reports. Leave off final だ after a noun or な adjective. In other contexts らしい can mean typical of./田中(たなか)さんが$dらしいです。~田中(たなか)さんが$dらしい。/it seems Tanaka $p.~apparently Tanaka $p.
W evidence tasks why/Explain an inference/ようだ/Use a plain verb with ようだ for an inference from evidence. A noun takes の and a な adjective takes な. In a casual exchange みたいだ can fill the same role./あの人(ひと)が$dようです。~あの人(ひと)が$dようですね。/it looks as if that person $p.~it seems that person $p, doesn’t it?
P evidence external why/Share a casual impression/みたい/Use a plain clause before みたい for an informal impression. A noun goes straight before みたい without の. Use ようです when a more formal tone is appropriate./あの人(ひと)は$dみたい。~あの人(ひと)は$dみたいだね。/looks like that person $p.~seems that person $p, right?
W you tasks work/Ask for a yes or no decision/かどうか/Use a plain clause plus かどうか as a yes or no question inside a sentence. Drop だ after nouns and な adjectives. If there’s a question word, prefer か alone./$bかどうか教(おし)えてください。~$bかどうか決(き)めてください。/please tell me whether you’ll $x.~please decide whether you’ll $x.
W you tasks plan/Put a question inside a request/疑問詞＋か/Use a question word, a plain clause and か before the main verb. Use が for the unknown subject. かどうか is for a question with no question word./だれが$bか教(おし)えてください。~いつ$bか決(き)めてください。/please tell me who will $x.~please decide when to $x.
D past all past/Add some background/んです/Put んです after a plain predicate to give background or seek an explanation. A noun or な adjective takes なんです. のです is the fuller form./$dんです。~$aなかったんです。/the thing is, I $p.~the thing is, I didn’t $x.
`)
// 86–100. Who helps whom, who acts and who is affected.
pools.services=pick(0,1,2,3,4,5,6,7,9,11,12,14,15,17,18,19,20,21,22,23,24,25,26,27,28,30)
pools.guest=pick(0,1,2,3,4,5,6,7,8,9,11,12,13,14,15,16,17,18,19,20,21,22,23,24,28,30)
context.gift='友達(ともだち)のために、/For a friend,~姉(あね)のために、/For my older sister,~弟(おとうと)のために、/For my little brother,~母(はは)のために、/For my mother,~近所(きんじょ)の人(ひと)のために、/For a neighbour,~仲間(なかま)のために、/For a teammate,'
context.senior='先生(せんせい)に、/With help from the teacher,~社長(しゃちょう)に、/With help from the company president,~山田(やまだ)先生(せんせい)に、/With help from Professor Yamada,~先輩(せんぱい)に、/With help from a senior colleague,~部長(ぶちょう)に、/With help from the department head,~校長(こうちょう)先生(せんせい)に、/With help from the head teacher,'
context.senior=context.senior.replaceAll('With help from the ','The ').replaceAll('With help from ','').replaceAll(',','')
context.seniorG=context.respect.replaceAll('は、','が、')
context.acting='私(わたし)が、/I’ll~それでは、/In that case, I’ll~すぐに、/Right away, I’ll~本日中(ほんじつちゅう)に、/By the end of today, I’ll~こちらで、/Here, I’ll~明日(あした)までに、/By tomorrow, I’ll'
context.agent='私(わたし)は、/I~友達(ともだち)は、/My friend~あの人(ひと)は、/That person~弟(おとうと)は、/My younger brother~学生(がくせい)は、/The student~兄(あに)は、/My older brother'
context.event='昨日(きのう)、/Yesterday,~この前(まえ)、/The other day,~朝早(あさはや)く、/Early in the morning,~先週(せんしゅう)、/Last week,~その日(ひ)、/That day,~休(やす)みの日(ひ)に、/On my day off,'
pools.person=split(`
褒(ほ)める*/praised
呼(よ)ぶ/called
叱(しか)る/scolded
起(お)こす/woken up
助(たす)ける*/helped
笑(わら)う/laughed at
誘(さそ)う/invited
押(お)す/pushed
選(えら)ぶ/chosen
迎(むか)える*/welcomed
見(み)つける*/found
注意(ちゅうい)する/warned
紹介(しょうかい)する/introduced
質問(しつもん)する/questioned
応援(おうえん)する/cheered on
招待(しょうたい)する/invited over
励(はげ)ます/encouraged
頼(たよ)る/relied on
追(お)い越(こ)す/overtaken
無視(むし)する/ignored
責(せ)める*/blamed
断(ことわ)る/turned down
`).map(([v,meaning])=>({pass:forms(['',v,'go','it']).pass.slice(0,-1),meaning}))
pools.affected=split(`
弟(おとうと)にケーキを食(た)べられた/my little brother ate my cake
妹(いもうと)に日記(にっき)を読(よ)まれた/my little sister read my diary
知(し)らない人(ひと)に足(あし)を踏(ふ)まれた/a stranger stepped on my foot
兄(あに)に傘(かさ)を持(も)っていかれた/my older brother went off with my umbrella
姉(あね)に部屋(へや)を使(つか)われた/my older sister used my room
猫(ねこ)に魚(さかな)を食(た)べられた/the cat ate my fish
犬(いぬ)に靴(くつ)をかまれた/a dog chewed my shoe
友達(ともだち)に秘密(ひみつ)を話(はな)された/a friend gave away my secret
子供(こども)に眼鏡(めがね)を壊(こわ)された/a child broke my glasses
隣(となり)の人(ひと)に大声(おおごえ)で歌(うた)われた/the person next door sang loudly
家族(かぞく)に先(さき)に出(で)かけられた/my family went out ahead of me
子供(こども)に泣(な)かれた/a child started crying on me
雨(あめ)に降(ふ)られた/I got caught in the rain
鳥(とり)に野菜(やさい)を食(た)べられた/birds ate my vegetables
だれかに席(せき)を取(と)られた/someone took my seat
どろぼうに財布(さいふ)を盗(ぬす)まれた/a thief stole my wallet
だれかに自転車(じてんしゃ)を動(うご)かされた/someone moved my bike
友達(ともだち)に先(さき)に帰(かえ)られた/my friend went home before me
駅(えき)で人(ひと)に押(お)された/someone pushed me at the station
子供(こども)にシャツを汚(よご)された/a child got my shirt dirty
母(はは)に古(ふる)い写真(しゃしん)を捨(す)てられた/my mother threw out my old photos
猫(ねこ)に手(て)を引(ひ)っかかれた/a cat scratched my hand
`).map(([happened,news])=>({happened,news}))
pools.special=split(`
こちらにいらっしゃいます/is here
すぐにいらっしゃいます/will come shortly
午後(ごご)においでになります/will come in the afternoon
本社(ほんしゃ)にいらっしゃいます/is at head office
写真(しゃしん)をご覧(らん)になります/will look at the photographs
地図(ちず)をご覧(らん)になります/will look at the map
お茶(ちゃ)を召(め)し上(あ)がります/will have tea
昼食(ちゅうしょく)を召(め)し上(あ)がります/will have lunch
そうおっしゃいました/said so
明日(あした)だとおっしゃいました/said it was tomorrow
この方(かた)をご存(ぞん)じです/knows this person
住所(じゅうしょ)をご存(ぞん)じです/knows the address
テニスをなさいます/plays tennis
毎日(まいにち)散歩(さんぽ)をなさいます/goes for a walk every day
和菓子(わがし)をくださいました/gave me Japanese sweets
お返事(へんじ)をくださいました/sent me a reply
もうお帰(かえ)りになりました/has gone home
何(なん)でもご存(ぞん)じです/knows everything
まだいらっしゃいません/isn’t here yet
この映画(えいが)をもうご覧(らん)になりました/has already seen this film
これは召(め)し上(あ)がりません/doesn’t eat this
そうはおっしゃいませんでした/didn’t say that
`).map(([phrase,meaning])=>({phrase,meaning}))
group(`
P gift services kind/Describe a favour you did/てあげる/Put あげる after a て form to describe helping someone else. It can sound self-congratulatory when said to the recipient. An offer with ましょうか is safer there./$tあげました。~$tあげたんです。/I helped by $g.~I helped out by $g.
P subject services kind/Tell someone who helped you/てくれる/Use てくれる when someone does something for you or your group. The helper is marked by が. In てもらう the viewpoint shifts to the recipient./$tくれました。~$tくれたんです。/$p for me.~kindly $p for me.
P by services kind/Explain how you got help/てもらう/Mark the helper with に and use the て form plus もらう. You are the recipient. The structure often suggests asking or arranging for the help./$tもらいました。~$tもらったんです。/helped me by $g.~did me a favour by $g.
S senior services kind/Acknowledge a senior’s help/ていただく/Use いただく as a humble version of もらう. Mark the person providing help with に. For a request change it to いただけませんか./$tいただきました。/was kind enough to $x for me.
C seniorG services kind/Describe help respectfully/てくださる/Use the て form with くださる to honour the helper. Mark that person with が. The polite form is くださいます and the past is くださいました./$tくださいました。/$p for me.
W why services ask/Make a courteous request/ていただけませんか/Use the て form followed by the negative potential question いただけませんか. The indirect request asks whether you might receive a favour./$tいただけませんか。~$tいただけないでしょうか。/could you please $x?~would you be so kind as to $x?
S agent person say/Report what someone did to you/受身形/Group 1 changes to the a row plus れる, with う → われる. Group 2 drops る before られる. する → される and 来る → こられる. Mark the agent with に./先生(せんせい)に$passました。~先輩(せんぱい)に$passました。/was $meaning by the teacher.~was $meaning by a senior colleague.
P event affected past/Explain how an event affected you/迷惑の受身/Keep the affected person as the topic, mark the agent with に and put the verb into the passive. An object may keep を. Even 雨が降る can become 雨に降られた./$happenedんです。~$happenedので、困(こま)りました。/to my dismay, $news.~I was in a bind because $news.
P subject tasks why/Describe making someone do a job/使役形/Group 1 takes the a row plus せる. Group 2 drops る before させる. する → させる, 来る → こさせる. Use に for the person when an object already takes を./私(わたし)に$cstemました。/made me $x.
W by tasks say/Tell someone you had no choice/使役受身/Make the causative first, then replace final る with られる. 書く → 書かせる → 書かせられる. In speech 書かされる is common. Mark the person compelling you with に./$fstemました。/made me $x against my will.
P subject tasks kind/Talk about being allowed to help/させてくれる/Put the causative in its て form and add くれる when someone lets you do something. This changes the likely interpretation from pressure to permission./$cstemてくれました。~$cstemてくれたんです。/let me $x.~kindly let me $x.
W respect guest work/Describe a senior’s actions/お～になる/Wrap a native verb stem in お and になる to raise the person doing the action. Do not apply this to yourself. For special verbs such as 見る, learn the dedicated respectful form./$objお$stemになります。~$objお$stemになりました。/will $x.~$p.
W acting guest work/Promise respectful service/お～する/Wrap your own verb stem in お and する when serving another person. いたす is more formal. Avoid using this humble pattern to describe a guest’s own action./$objお$stemします。~$objお$stemいたします。/$x for you.~$x for you.
C respect special say/Recognise special respectful verbs/尊敬語/Use いらっしゃる for 行く, 来る or いる. 見る becomes ご覧になる, 飲む and 食べる become 召し上がる, 言う becomes おっしゃる, and する becomes なさる./$phrase。/$meaning.
T you guest ask/Offer to assist a guest/お～しましょうか/Use お plus a verb stem with しましょうか to offer your own service. The listener remains free to decline. A request for the listener to act uses a different pattern./$objお$stemしましょうか。~$objお$stemいたしましょうか。/shall I $x for you?~may I $x for you?
`)
// 101–108. Quantities, comparisons and descriptions of change.
pools.count=split(`
切符(きっぷ)/一枚(いちまい)/one ticket
切手(きって)/二枚(にまい)/two stamps
はがき/三枚(さんまい)/three postcards
招待状(しょうたいじょう)/四枚(よんまい)/four invitations
写真(しゃしん)/五枚(ごまい)/five photos
傘(かさ)/一本(いっぽん)/one umbrella
ペン/二本(にほん)/two pens
鉛筆(えんぴつ)/三本(さんぼん)/three pencils
花(はな)/六本(ろっぽん)/six flowers
箸(はし)/一膳(いちぜん)/one pair of chopsticks
お皿(さら)/二枚(にまい)/two plates
辞書(じしょ)/一冊(いっさつ)/one dictionary
教科書(きょうかしょ)/二冊(にさつ)/two textbooks
雑誌(ざっし)/三冊(さんさつ)/three magazines
ノート/八冊(はっさつ)/eight notebooks
かばん/一(ひと)つ/one bag
箱(はこ)/二(ふた)つ/two boxes
鍵(かぎ)/三(みっ)つ/three keys
みかん/四(よっ)つ/four mandarins
りんご/五(いつ)つ/five apples
トマト/六(むっ)つ/six tomatoes
時計(とけい)/七(なな)つ/seven clocks
`).map(([thing,count,amount])=>({thing,count,amount}))
context.only='この店(みせ)には、/In this shop,~ここには、/Here,~家(いえ)には、/At home,~手元(てもと)には、/On hand,~今(いま)は、/At present,~全部(ぜんぶ)で、/In total,'
context.buy='昨日(きのう)、/Yesterday,~駅前(えきまえ)で、/Near the station,~今日(きょう)、/Today,~帰(かえ)りに、/On the way back,~お店(みせ)で、/At the shop,~先週(せんしゅう)、/Last week,'
context.comp='どちらかというと、/If I had to choose,~確(たし)かに、/Certainly,~今回(こんかい)は、/This time,~今(いま)は、/Now,~思(おも)ったとおり、/As I expected,~意外(いがい)なことに、/Surprisingly,'
context.grad='以前(いぜん)より、/Compared with before,~最近(さいきん)、/Recently,~少(すこ)しずつ、/Little by little,~急(きゅう)に、/Suddenly,~いつの間(ま)にか、/Before I knew it,~だんだん、/Gradually,'
context.look='遠(とお)くから見(み)ると、/From a distance,~写真(しゃしん)で見(み)ると、/In the photograph,~見(み)たところ、/At a glance,~こうして見(み)ると、/Looking at it this way,~実際(じっさい)に見(み)ると、/Seeing it in person,~近(ちか)くで見(み)ると、/Up close,'
pools.iadj=split(`
道(みち)/広(ひろ)/road/wider/wide
通(とお)り/狭(せま)/street/narrower/narrow
川(かわ)/深(ふか)/river/deeper/deep
山(やま)/白(しろ)/mountain/whiter/white
空(そら)/暗(くら)/sky/darker/dark
部屋(へや)/明(あか)る/room/brighter/bright
水(みず)/冷(つめ)た/water/colder/cold
スープ/熱(あつ)/soup/hotter/hot
風(かぜ)/強(つよ)/wind/stronger/strong
声(こえ)/小(ちい)さ/voice/quieter/quiet
音(おと)/大(おお)き/sound/louder/loud
日(ひ)/短(みじか)/day/shorter/short
髪(かみ)/長(なが)/hair/longer/long
子供(こども)/大(おお)き/child/bigger/big
靴(くつ)/きつ/shoe/tighter/tight
かばん/重(おも)/bag/heavier/heavy
荷物(にもつ)/軽(かる)/luggage/lighter/light
野菜(やさい)/安(やす)/vegetable/cheaper/cheap
家賃(やちん)/高(たか)/rent/higher/high
試験(しけん)/難(むずか)し/exam/harder/hard
宿題(しゅくだい)/易(やさ)し/homework/easier/easy
授業(じゅぎょう)/面白(おもしろ)/class/more interesting/interesting
冬(ふゆ)/寒(さむ)/winter/colder/cold
夏(なつ)/暑(あつ)/summer/hotter/hot
`).map(([noun,adj,nounEn,comp,desc])=>({noun,adj,nounEn,comp,desc}))
pools.compare=pools.iadj.filter((_,i)=>[0,1,2,5,6,7,13,14,15,16,17,19,20,21].includes(i)).concat(split(`
靴下(くつした)/厚(あつ)/sock/thicker/thick
ホテル/新(あたら)し/hotel/newer/new
家(いえ)/古(ふる)/house/older/old
ケーキ/甘(あま)/cake/sweeter/sweet
椅子(いす)/低(ひく)/chair/lower/low
木(き)/高(たか)/tree/taller/tall
道(みち)のり/長(なが)/route/longer/long
シャツ/薄(うす)/shirt/thinner/thin
`).map(([noun,adj,nounEn,comp,desc])=>({noun,adj,nounEn,comp,desc})))
pools.naadj=split(`
町(まち)/静(しず)か/town/quieter
駅前(えきまえ)/にぎやか/area by the station/livelier
部屋(へや)/きれい/room/cleaner
道具(どうぐ)/便利(べんり)/tool/more useful
通勤(つうきん)/楽(らく)/commute/easier
料理(りょうり)/上手(じょうず)/cooking/better
子供(こども)/元気(げんき)/child/more energetic
あの人(ひと)/元気(げんき)/person/healthier
店員(てんいん)/親切(しんせつ)/shop assistant/kinder
町(まち)/有名(ゆうめい)/town/more famous
庭(にわ)/きれい/garden/prettier
道(みち)/安全(あんぜん)/road/safer
仕事(しごと)/大変(たいへん)/job/more demanding
問題(もんだい)/簡単(かんたん)/problem/simpler
体(からだ)/丈夫(じょうぶ)/body/stronger
説明(せつめい)/丁寧(ていねい)/explanation/more careful
生活(せいかつ)/楽(らく)/life/easier
景色(けしき)/きれい/scenery/prettier
村(むら)/不便(ふべん)/village/less convenient
海(うみ)/静(しず)か/sea/calmer
歌(うた)/上手(じょうず)/singing/better
交差点(こうさてん)/危険(きけん)/junction/more dangerous
`).map(([noun,adj,nounEn,comp])=>({noun,adj,nounEn,comp}))
pools.visual=split(`
ケーキ/おいし/cake/delicious
山道(やまみち)/険(けわ)し/mountain path/steep
橋(はし)/古(ふる)/bridge/old
箱(はこ)/重(おも)/box/heavy
温泉(おんせん)/熱(あつ)/hot spring/hot
水(みず)/冷(つめ)た/water/cold
子供(こども)/楽(たの)し/child/happy
人(ひと)/忙(いそが)し/person/busy
本(ほん)/面白(おもしろ)/book/interesting
問題(もんだい)/難(むずか)し/problem/difficult
川(かわ)/深(ふか)/river/deep
車(くるま)/高(たか)/car/expensive
道(みち)/狭(せま)/road/narrow
靴(くつ)/大(おお)き/shoe/big
部屋(へや)/広(ひろ)/room/spacious
犬(いぬ)/眠(ねむ)/dog/sleepy
りんご/甘(あま)/apple/sweet
カレー/辛(から)/curry/spicy
服(ふく)/暖(あたた)か/outfit/warm
席(せき)/よさ/seat/good
景色(けしき)/よさ/view/good
椅子(いす)/小(ちい)さ/chair/small
`).map(([noun,adj,nounEn,desc])=>({noun,adj,nounEn,desc}))
const resultPast=['opened','closed','came on','went off','stopped','came to the boil','lined up','arrived','went down','went up','was set','came together','was fixed','changed','became free','moved','became tidy','got dirty','opened','closed','came on','went out','stopped','lined up']
pools.result=results.map(([noun,w,t,nounEn],i)=>({noun,nounEn,intrans:forms(['',w+([3,17,21].includes(i)?'*':''),'go','it']).d,happened:resultPast[i]}))
context.eventual='やっと、/Finally,~その後(あと)、/After that,~しばらくして、/After a while,~そのとき、/At that moment,~気(き)がつくと、/When I looked,~まもなく、/Before long,'
group(`
D only count work/Point out a shortage/しか～ない/Use しか with a negative predicate to imply less than desired. The item or quantity comes before しか. Compare neutral だけ with an affirmative verb./$thingが$countしかありません。~$thingが$countしかないんです。/we only have $amount.~all we’ve got is $amount.
F buy count why/Set a limit on a purchase/だけ/Put だけ after the limited noun or quantity. It works with an affirmative predicate. しか needs a negative and usually suggests a shortage./$thingを$countだけ買(か)いました。~$thingを$countだけ買(か)ったんです。/I bought just $amount.~I bought only $amount.
T comp compare choice/Compare two options/ほど～ない/Use A は B ほど followed by a negative predicate to say A is less so than B. For い adjectives change い to くない. A な adjective takes ではない./この$nounはあの$nounほど$adjくないです。/this $nounEn isn’t as $desc as that one.
T comp compare choice/Pick the stronger example/より～のほうが/Put the reference point before より and the stronger example before のほうが. An adjective needs no special comparative ending. Remember which option carries が./あの$nounよりこの$nounのほうが$adjいです。/this $nounEn is $comp than that one.
H grad iadj change/Explain a change in quality/くなる/Replace the final い of an い adjective with く before なる. いい becomes よくなる. Compare くする when someone deliberately changes the quality./$nounが$adjくなりました。/the $nounEn has become $comp.
C grad naadj change/Describe a changing neighbourhood/になる/Use に between a な adjective or noun and なる. きれい is a な adjective despite ending in い. Compare にする for a deliberate change./$nounが$adjになりました。/the $nounEn has become $comp.
F look visual why/Say how something looks/形容詞＋そう/Drop final い or な before そう for a visual impression. いい becomes よさそう. Keep the い in きれい. With a complete plain sentence そうだ instead reports what someone said./あの$nounは$adjそうです。~あの$nounは$adjそうですね。/that $nounEn looks $desc.~that $nounEn looks $desc, doesn’t it?
D eventual result past/Report a change without naming a doer/自動詞と他動詞/Use が with the thing that changes, as in ドアが開く. When naming an action on an object, use を as in ドアを開ける. Learn the pairs together. They do not follow one fixed rule./$nounが$intrans。/the $nounEn $happened.
`)
export default units
