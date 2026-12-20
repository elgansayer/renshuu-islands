// N3 practice. Each row is a matched situation, never a Cartesian product.
// Brackets annotate the pronunciation of exactly the preceding kanji run.
const parse=x=>x.trim().split('\n').map(s=>s.split(';'));
const W=t=>t.replace(/\[[^\]]*\]/gu,'');
const K=t=>t.replace(/[一-龠々]+\[([^\]]+)\]/gu,'$1');
const cap=t=>t[0].toUpperCase()+t.slice(1);
const line=(j,e)=>{
 let w=W(j).replaceAll('|',''), k=K(j),en=cap(e);
 if(!/[？！。]$/.test(w)){w+='。';k+='。'}
 if(!/[?!.]$/.test(en))en+='.';
 if(k.split('|').length!==en.split('|').length||/[一-龠々\[\]]/u.test(k)) throw Error(k+' '+en)
 return [w,k,en]
};
const endings={
 う:'いわったっておえ',つ:'ちたったってとて',る:'りらったってろれ',む:'みまんだんでもめ',ぶ:'びばんだんでぼべ',ぬ:'になんだんでのね',く:'きかいたいてこけ',ぐ:'ぎがいだいでごげ',す:'しさしたしてそせ'
};
function v(w){
 const ii=w.endsWith('*');w=w.replace('*','')
 const x=w.slice(0,-1),s=endings[w.at(-1)],su=w.endsWith('する'),y=su?w.slice(0,-2):x;
 const [m,a,t,d,z,p]=ii?[x,x,x+'た',x+'て',x+'よう',x+'られる']:su?[y+'し',y+'し',y+'した',y+'して',y+'しよう',y+'できる']:[x+s[0],x+s[1],x+s.slice(2,4),x+s.slice(4,6),x+s[6]+'う',x+s[7]+'る'];
 return {w,m,a,t,d,z,p,n:a+'ない',b:ii?x+'れば':su?y+'すれば':x+s[7]+'ば'}
}
const units=[],scenes=[];
function section(topic,rows,questions) {
 let i=0;
 const qs=parse(questions);
 return (name,grammar,rule,pair,prompt)=>{
  const [follow,followEn]=qs[i++%qs.length];
  const id='n3-plus-'+String(units.length+1).padStart(3,'0');
  const lines=Array.from({length:19},(_,j)=>line(...pair(rows[(i*7+j*11)%rows.length],j)));
  scenes.push([topic,[3,7,11].map(j=>rows[(i*7+j*11)%rows.length])]);
  units.push({id,name,topic,grammar,rule,prompt:prompt||'Talk about your own experience. '+name+' using '+grammar+' and give a reason.',follow:W(follow),followKana:K(follow),followEn,lines});
 }
}
// Deliberate, repeatable routines
const routine=parse(`
家計簿[かけいぼ]をつける*;keep a household budget
新聞[しんぶん]の社説[しゃせつ]を読[よ]む;read newspaper editorials
野菜[やさい]を育[そだ]てる*;grow vegetables
朝食[ちょうしょく]を自分[じぶん]で作[つく]る;make my own breakfast
自転車[じてんしゃ]で通勤[つうきん]する;cycle to work
駅[えき]まで歩[ある]く;walk to the station
地元[じもと]の店[みせ]で買[か]い物[もの]をする;shop locally
日記[にっき]を書[か]く;keep a diary
近所[きんじょ]の温泉[おんせん]に通[かよ]う;visit the local hot spring
昼休[ひるやす]みに散歩[さんぽ]する;take a lunchtime walk
食事[しょくじ]の写真[しゃしん]を撮[と]る;photograph my meals
図書館[としょかん]で勉強[べんきょう]する;study at the library
野鳥[やちょう]を観察[かんさつ]する;watch wild birds
祖母[そぼ]に電話[でんわ]する;phone my grandmother
街[まち]の清掃[せいそう]に参加[さんか]する;join community clean-ups
弁当[べんとう]を持参[じさん]する;bring a packed lunch
短[みじか]い詩[し]を暗記[あんき]する;memorise short poems
予定[よてい]を手帳[てちょう]に書[か]き込[こ]む;write plans in my diary
身近[みぢか]な風景[ふうけい]を描[えが]く;draw scenes from my neighbourhood
英語[えいご]で手紙[てがみ]を書[か]く;write letters in English
朝[あさ]の市場[いちば]で魚[さかな]を買[か]う;buy fish at the morning market
料理教室[りょうりきょうしつ]に通[かよ]う;attend cookery classes
公園[こうえん]で体操[たいそう]する;exercise in the park
洋服[ようふく]を手[て]で縫[ぬ]う;sew clothes by hand
古[ふる]い家具[かぐ]を修理[しゅうり]する;repair old furniture
録音[ろくおん]を聞[き]き直[なお]す;listen to recordings again
日本語[にほんご]で独[ひと]り言[ごと]を言[い]う;talk to myself in Japanese
短編小説[たんぺんしょうせつ]を訳[やく]す;translate short stories
楽器[がっき]を練習[れんしゅう]する;practise a musical instrument
発音[はつおん]を録音[ろくおん]する;record my pronunciation
山道[やまみち]を走[はし]る;run on mountain trails
`).map(([j,e])=>[v(j),e]);
const habit=section('Habits and plans',routine,`
どのくらい続[つづ]きそうですか？;How long do you think it will last?
きっかけは何[なん]でしたか？;What prompted it?
友達[ともだち]にも勧[すす]めますか？;Would you recommend it to friends?
何[なに]が一番[いちばん]大変[たいへん]ですか？;What is the hardest part?
自分[じぶん]で決[き]めたんですか？;Was it your decision?
昔[むかし]はどうでしたか？;What was it like before?
一人[ひとり]でもできますか？;Can you do it alone too?
どんな変化[へんか]がありましたか？;What changed?
家族[かぞく]はどう思[おも]っていますか？;What does your family think?
忙[いそが]しい日[ひ]はどうしますか？;What do you do on busy days?
`);
habit('Describe a new habit','〜ようになった','Dictionary form plus ようになる describes a change in behaviour. The past marks the transition.',([x,e])=>['去年[きょねん]から|'+x.w+'ようになった','since last year|I have made it a habit to '+e]);
habit('Describe a conscious effort','〜ようにしている','Use a dictionary form before ようにしている for an ongoing effort, even if you sometimes slip.',([x,e])=>['最近[さいきん]は|'+x.w+'ようにしている','lately|I make a point of trying to '+e]);
habit('Announce a decision','〜ことにした','Dictionary form plus ことにする puts you in charge of the decision. Use した once it is made.',([x,e])=>['来月[らいげつ]から|'+x.w+'ことにした','starting next month|I have decided to '+e]);
habit('Set a personal rule','〜ことにしている','Use a verb plus ことにしている for a standing personal rule. This is stronger than an occasional effort.',([x,e])=>['時間[じかん]がある日[ひ]は|'+x.w+'ことにしている','on days when I have time|I make it a rule to '+e]);
habit('Explain an arrangement','〜ことになった','A dictionary form plus ことになった presents a decision as an arrangement rather than claiming it as your own.',([x,e])=>['話[はな]し合[あ]いの結果[けっか]、|'+x.w+'ことになった','after our discussion,|it was agreed that I would '+e]);
habit('Share a tentative intention','〜ようと思う','Put a verb in its volitional form before と思う. Use the o-row plus う for group one and stem plus よう for group two.',([x,e])=>['今度[こんど]は|'+x.z+'と思[おも]う','next time|I think I will '+e]);
habit('Describe a long-standing plan','〜ようと思っている','Volitional plus と思っている shows an intention already on your mind before this conversation.',([x,e])=>['前[まえ]から|'+x.z+'と思[おも]っている','for some time now|I have been planning to '+e]);
habit('Admit a failed attempt','〜ようとした','Follow the volitional form with とした for an attempt. Add が and the obstacle if it failed.',([x,e])=>[x.z+'としたが、|時間[じかん]が足[た]りなかった','I tried to '+e+',|but ran out of time']);
habit('Get used to a routine','〜のに慣れる','Dictionary form plus の turns an action into a noun. に marks what you become accustomed to.',([x,e])=>['やっと|'+x.w+'のに慣[な]れた','at last|it feels normal for me to '+e]);
habit('Recall a former routine','〜たものだ','Past form plus ものだ looks back fondly on something repeated. Use a plain past for a single event.',([x,e])=>['あの頃[ころ]はよく|'+x.t+'ものだ','in those days|I often used to '+e]);
habit('Mention an occasional change','〜こともある','Dictionary form plus こともある makes room for an occasional case. The past form before こと would indicate experience.',([x,e])=>['たまには|'+x.w+'こともある','once in a while|I also '+e]);
habit('Decide against a habit','〜ないことにした','Use the short negative before ことにした when the decision is to refrain.',([x,e])=>['しばらくは|'+x.n+'ことにした','for a while|I have decided not to '+e]);
habit('Describe a gradual shift','〜なくなった','Replace the final い in the negative with く before なる to show a habit has stopped.',([x,e])=>['引[ひ]っ越[こ]してから、|'+x.a+'なくなった','since moving house,|I no longer '+e]);
habit('Resist overdoing it','無理に〜なくてもいい','Use なくてもいい to remove an obligation. 無理に adds the idea of forcing yourself.',([x,e])=>['疲[つか]れた日[ひ]は、|無理[むり]に'+x.a+'なくてもいいと思[おも]う','on days when I am tired,|I think I need not force myself to '+e]);
habit('Admit a private wish','〜たいものだ','Attach たいものだ to the polite stem to express an earnest wish. It can sound reflective.',([x,e])=>['もっと余裕[よゆう]があれば、|ゆっくり'+x.m+'たいものだ','if I had more time,|I would really like to '+e+' without rushing']);
habit('Explain why a routine is worthwhile','〜だけの価値がある','After a dictionary form, だけの価値がある means the result justifies the effort.',([x,e])=>['面倒[めんどう]でも、|'+x.w+'だけの価値[かち]はある','even if it is a hassle,|it is worth the effort to '+e]);
habit('Describe a fresh start','〜始めた','Attach 始める to a polite stem for the start of an activity. It can mark a new routine.',([x,e])=>['春[はる]から|'+x.m+'始[はじ]めた','this spring|I started to '+e]);
habit('Keep a commitment','〜続ける','Polite stem plus 続ける describes sustained or repeated action. The last verb carries tense.',([x,e])=>['この先[さき]も|'+x.m+'続[つづ]けるつもりだ','from here on too|I intend to continue to '+e]);
habit('Describe an unfinished intention','〜つもりでいる','Dictionary form plus つもりでいる presents a plan you still hold, even if circumstances may change.',([x,e])=>['来年[らいねん]も|'+x.w+'つもりでいる','next year too|I still intend to '+e]);
habit('Limit a routine to spare time','〜限り','A verb before 限り sets a limit. 時間が許す限り means as far as time permits.',([x,e])=>['時間[じかん]が許[ゆる]す限[かぎ]り、|'+x.w+'ようにしている','whenever time permits,|I try to '+e]);
habit('Explain what makes you happy','〜のが楽しみだ','A dictionary form plus のが楽しみだ looks forward to an event. 楽しい describes present enjoyment.',([x,e])=>['休[やす]み明[あ]けに|'+x.w+'のが楽[たの]しみだ','after the holidays|I look forward to the chance to '+e]);
habit('Say what you would try','〜てみたい','Use the te-form before みたい for a trial you would like to make. This differs from plain form plus みたい for resemblance.',([x,e])=>['機会[きかい]があれば、|一度[いちど]'+x.d+'みたい','if I get the chance,|I would like to try to '+e+' once']);
habit('Remember a resolution','〜と決めている','Add と決めている to a plain clause for a firm decision you mean to keep.',([x,e])=>['どんなに忙[いそが]しくても、|'+x.w+'と決[き]めている','no matter how busy I am,|I am determined to '+e]);
habit('Weigh a new idea','〜かどうか迷う','A plain clause before かどうか turns both possibilities into the object of 迷う.',([x,e])=>['来月[らいげつ]から|'+x.w+'かどうか迷[まよ]っている','starting next month|I am undecided about whether to '+e]);
// A change of circumstances, the likely impact, and a realistic alternative.
const disruptions=parse(`
橋[はし]が通行止[つうこうど]めになる;the bridge is closed;村[むら]に入[はい]れない;we cannot enter the village;北[きた]の道[みち]を使[つか]う;take the northern route
最終電車[さいしゅうでんしゃ]が運休[うんきゅう]になる;the last train is cancelled;家[いえ]に帰[かえ]れない;we cannot get home;駅前[えきまえ]の宿[やど]に泊[と]まる;stay at the inn by the station
雨[あめ]が強[つよ]まる;the rain gets heavier;外[そと]で撮影[さつえい]できない;we cannot film outdoors;室内[しつない]の場面[ばめん]を先[さき]に撮[と]る;film the indoor scenes first
電池[でんち]が切[き]れる*;the battery runs out;地図[ちず]を確認[かくにん]できない;we cannot check the map;案内所[あんないじょ]で道[みち]を聞[き]く;ask for directions at the information desk
会場[かいじょう]が満員[まんいん]になる;the hall fills up;全員[ぜんいん]は入[はい]れない;some people cannot get in;別室[べっしつ]で中継[ちゅうけい]を見[み]る*;watch the broadcast in another room
気温[きおん]が下[さ]がる;the temperature drops;外[そと]では寝[ね]られない;we cannot sleep outside;山小屋[やまごや]を予約[よやく]する;book a mountain hut
バスが遅[おく]れる*;the bus is late;開演[かいえん]に間[ま]に合[あ]わない;we will miss the opening;途中[とちゅう]からタクシーに乗[の]る;take a taxi partway
波[なみ]が高[たか]くなる;the waves get higher;船[ふね]を出[だ]せない;we cannot take the boat out;港[みなと]で待機[たいき]する;wait at the harbour
道路[どうろ]が混[こ]む;the roads become congested;予定[よてい]どおりに着[つ]けない;we cannot arrive on schedule;地下鉄[ちかてつ]に乗[の]り換[か]える*;switch to the underground
断水[だんすい]になる;the water is cut off;ここでは料理[りょうり]ができない;we cannot cook here;弁当[べんとう]を注文[ちゅうもん]する;order packed meals
停電[ていでん]になる;the power goes out;機械[きかい]が使[つか]えない;we cannot use the machines;手作業[てさぎょう]に切[き]り替[か]える*;switch to manual work
霧[きり]が出[で]る*;fog rolls in;頂上[ちょうじょう]が見[み]えない;we cannot see the summit;安全[あんぜん]な場所[ばしょ]で休[やす]む;rest somewhere safe
回線[かいせん]が切[き]れる*;the connection drops;会議[かいぎ]を続[つづ]けられない;we cannot continue the meeting;電話[でんわ]で連絡[れんらく]を取[と]る;stay in touch by phone
席[せき]が埋[う]まる;all the seats are taken;並[なら]んで座[すわ]れない;we cannot sit together;次[つぎ]の便[びん]を待[ま]つ;wait for the next service
風[かぜ]が強[つよ]くなる;the wind gets stronger;テントを張[は]れない;we cannot put up the tent;近[ちか]くの小屋[こや]を借[か]りる*;rent a nearby cabin
納品[のうひん]が遅[おく]れる*;the delivery is delayed;期限[きげん]を守[まも]れない;we cannot meet the deadline;別[べつ]の業者[ぎょうしゃ]に頼[たの]む;ask another supplier
参加者[さんかしゃ]が減[へ]る;the number of participants falls;費用[ひよう]をまかなえない;we cannot cover the costs;もっと安[やす]い会場[かいじょう]を探[さが]す;look for a cheaper venue
予算[よさん]が削[けず]られる*;our budget is cut;新[あたら]しい機材[きざい]が買[か]えない;we cannot buy new equipment;中古品[ちゅうこひん]を探[さが]す;look for second-hand items
担当者[たんとうしゃ]が休[やす]む;the person in charge takes the day off;その日[ひ]には決[き]められない;we cannot decide that day;判断[はんだん]を翌日[よくじつ]に延[の]ばす;delay the decision until the following day
工事[こうじ]が長引[ながび]く;the building work drags on;今月[こんげつ]は入居[にゅうきょ]できない;we cannot move in this month;仮住[かりず]まいを探[さが]す;look for temporary housing
水位[すいい]が上[あ]がる;the water level rises;川[かわ]を渡[わた]れない;we cannot cross the river;上流[じょうりゅう]の橋[はし]まで戻[もど]る;go back to the bridge upstream
駐車場[ちゅうしゃじょう]が満車[まんしゃ]になる;the car park fills up;車[くるま]を止[と]められない;we cannot park;市役所[しやくしょ]の駐車場[ちゅうしゃじょう]を利用[りよう]する;use the city hall car park
図書館[としょかん]が閉[し]まる;the library closes;資料[しりょう]を借[か]りられない;we cannot borrow the reference materials;電子版[でんしばん]を利用[りよう]する;use the digital edition
食材[しょくざい]が売[う]り切[き]れる*;the ingredients sell out;予定[よてい]の料理[りょうり]は作[つく]れない;we cannot make the dish we planned;献立[こんだて]を変[か]える*;change the menu
`).map(([j,e,n,en,a,b])=>[v(j),e,n,en,v(a),b]);
const resolved=Object.fromEntries(disruptions.map(([,e],i)=>[e,[
 'the bridge has been closed','the last train has been cancelled','the rain has got heavier','the battery has run out','the hall has filled up','the temperature has dropped','the bus is late','the waves have got higher','the roads have become congested','the water has been cut off','the power has gone out','fog has rolled in','the connection has dropped','all the seats are taken','the wind has got stronger','the delivery has been delayed','the number of participants has fallen','our budget has been cut','the person in charge has taken the day off','the building work has dragged on','the water level has risen','the car park has filled up','the library has closed','the ingredients have sold out'
][i]]));
const future=Object.fromEntries(disruptions.map(([,e],i)=>[e,[
 'the bridge will be closed','the last train will be cancelled','the rain will get heavier','the battery will run out','the hall will fill up','the temperature will drop','the bus will be late','the waves will get higher','the roads will become congested','the water will be cut off','the power will go out','fog will roll in','the connection will drop','all the seats will be taken','the wind will get stronger','the delivery will be delayed','the number of participants will fall','our budget will be cut','the person in charge will take the day off','the building work will drag on','the water level will rise','the car park will fill up','the library will close','the ingredients will sell out'
][i]]));
const risk=section('Changing conditions',disruptions,`
ほかにどんな方法[ほうほう]がありますか？;What other way could you do it?
一番[いちばん]困[こま]るのは誰[だれ]ですか？;Who will be most affected?
いつまでに決[き]める必要[ひつよう]がありますか？;When do you need to decide by?
前[まえ]にも同[おな]じことがありましたか？;Has this happened before?
どうやって確[たし]かめますか？;How will you check?
誰[だれ]に相談[そうだん]しますか？;Who will you ask for advice?
まず何[なに]をしますか？;What will you do first?
予定[よてい]を変[か]えてもいいですか？;Would it be all right to change the plan?
`);
risk('Explain a predictable result','〜と','Attach と to the plain nonpast form for a predictable outcome. Avoid a command or invitation in the result.',([x,e,n,f])=>[x.w+'と、|'+n,'when '+e+',|'+f]);
risk('Explain a necessary condition','〜ば','For group one, use the e-row plus ば. For group two, replace る with れば. する becomes すれば.',([x,e,n,f])=>[x.b+'、|'+n,'if '+e+',|'+f]);
risk('Make a backup plan','〜たら','Attach ら to the past form for an open condition. The outcome can be a proposal.',([x,e,n,f,y,g])=>['もし'+x.t+'ら、|'+y.z,'if '+e+',|let’s '+g]);
risk('Act on advance information','〜なら','A plain verb plus なら takes up a reported or assumed situation. Your response can precede it.',([x,e,n,f,y,g])=>[x.w+'なら、|'+y.w+'つもりだ','if '+e+' as expected,|we plan to '+g]);
risk('State a formal contingency','〜場合は','A dictionary form plus 場合は introduces a specific eventuality, often in notices or instructions.',([x,e,n,f,y,g])=>[x.w+'場合[ばあい]は、|'+y.m+'ます','in the event that '+e+',|we will '+g]);
risk('Prepare for an emergency','万一〜たら','万一 highlights a possibility you hope to avoid. Use a past form plus ら to propose a response.',([x,e,n,f,y,g])=>['万一[まんいち]'+x.t+'ら、|'+y.m+'ましょう','if by any chance '+e+',|let’s '+g]);
risk('Ask about a hypothetical','〜としたら','Use a plain clause plus としたら to set up an imagined case. The past-looking ending does not require past time.',([x,e,n,f,y,g])=>['仮[かり]に'+x.w+'としたら、|'+y.m+'ますか？','supposing '+e+',|would you '+g+'?']);
risk('Describe an adverse cause','〜せいで','Attach せいで to a plain clause to assign blame for a negative outcome. Keep neutral causes separate.',([x,e,n,f])=>[x.t+'せいで、|'+n,'because '+resolved[e]+',|'+f]);
risk('Give an objective cause','〜ため','Past form plus ため presents a cause formally. A dictionary form before ために can instead express purpose.',([x,e,n,f])=>[x.t+'ため、|'+n.slice(0,-2).replace(/わ$/,'い')+'ません','as '+resolved[e]+',|'+f]);
risk('Explain a decision gently','〜ので','Plain verb plus ので presents a cause as background information. It tends to sound softer than から.',([x,e,n,f,y,g])=>[x.t+'ので、|'+y.w+'ことにした','since '+resolved[e]+',|we have decided to '+g]);
risk('Signal a risk in a report','〜おそれがある','Use a dictionary form before おそれがある for an unwelcome possibility. This is common in public announcements.',([x,e])=>[x.w+'恐[おそ]れがあるため、|ご注意[ちゅうい]ください','there is a risk that '+future[e]+',|so please be careful']);
risk('Assess a strong possibility','〜可能性が高い','A verb before 可能性が高い identifies what is likely. Replace 高い with 低い to reverse the assessment.',([x,e])=>['今[いま]のところ、|'+x.w+'可能性[かのうせい]が高[たか]い','at present,|there is a strong chance that '+future[e]]);
risk('Pass on a warning','〜かもしれないから','A plain clause plus かもしれない marks uncertainty. Attach から to justify a precaution.',([x,e,n,f])=>[x.w+'かもしれないから、|事前[じぜん]に確認[かくにん]しよう','there’s a chance that '+future[e]+',|so let’s check in advance']);
risk('Report what you heard','〜そうだ','A complete plain verb plus そうだ passes on information. A stem plus そうだ expresses an appearance instead.',([x,e])=>['係[かかり]の人[ひと]によると、|'+x.w+'そうだ','according to the attendant,|I hear that '+future[e]]);
risk('Cite second-hand evidence','〜らしい','Use らしい after a plain verb for an inference from indirect evidence. It does not guarantee certainty.',([x,e,n,f,y,g])=>[x.w+'らしいので、|'+y.w+'ことにした','apparently '+future[e]+',|so we decided to '+g]);
risk('Identify the worst outcome','〜と困る','Plain nonpast plus と困る identifies something that would create a problem. Give the precaution after ので.',([x,e])=>[x.w+'と困[こま]るので、|別[べつ]の案[あん]も用意[ようい]しよう','it would be a problem if '+e+',|so let’s prepare another plan']);
risk('Consider an unpleasant scenario','〜なんて','A plain clause plus なんて conveys emotional surprise. Here the speaker did not anticipate the change.',([x,e])=>[x.w+'なんて、|思[おも]ってもみなかった','the idea that '+future[e].replace('will','would')+'|never even occurred to me']);
risk('Explain a forced choice','〜しかない','When a dictionary form precedes しかない, the action is the only remaining choice. A noun plus しか counts a limited amount.',([x,e,n,f,y,g])=>[x.t+'から、|'+y.w+'しかない','now that '+resolved[e]+',|we have no choice but to '+g]);
risk('Propose an alternative if necessary','〜ばいい','Put a conditional form before いい for a simple solution. With する use すればいい.',([x,e,n,f,y,g])=>[x.t+'ら、|'+y.b+'いい','if '+e+',|all we need to do is '+g]);
risk('Request instructions','〜たらいいですか','After setting a condition, use a second past form plus らいいですか to ask what is advisable.',([x,e,n,f,y,g])=>[x.t+'場合[ばあい]は、|'+y.t+'らいいですか？','in case '+e+',|should we '+g+'?']);
risk('Recommend a precaution','〜ほうがよさそうだ','Past form plus ほうがいい recommends an action. Replacing いい with よさそうだ softens the recommendation.',([x,e,n,f,y,g])=>[x.w+'なら、|'+y.t+'ほうがよさそうだ','if '+e+',|it looks like we had better '+g]);
risk('Raise an unanswered question','〜かどうかによる','Attach かどうか to the plain form before による. The outcome depends on which possibility is true.',([x,e,n,f,y,g])=>[y.w+'かどうかは、|'+x.w+'かどうかによる','whether we '+g+'|depends on whether '+e]);
risk('Leave an option open','〜てもいい','Use te-form plus もいい for a permissible option. The condition before it explains when the option is available.',([x,e,n,f,y,g])=>[x.t+'ら、|'+y.d+'もいいと思[おも]う','if '+e+',|I think we could '+g]);
risk('Check a contingency plan','〜ことになっていますか','Use a dictionary form plus ことになっている to ask what an established plan requires.',([x,e,n,f,y,g])=>[x.t+'場合[ばあい]、|'+y.w+'ことになっていますか？','if '+e+',|are we supposed to '+g+'?']);
// A product or service, two genuine advantages, a drawback, and an audience.
const choices=parse(`
路線図[ろせんず];route map;見[み]やすい;easy to read;情報[じょうほう]が多[おお]い;informative;折[お]りたたみにくい;hard to fold;旅行者[りょこうしゃ];travellers
辞書[じしょ];dictionary;安[やす]い;inexpensive;例文[れいぶん]が多[おお]い;full of examples;字[じ]が小[ちい]さい;printed in small type;学生[がくせい];students
自転車[じてんしゃ];bicycle;乗[の]りやすい;easy to ride;丈夫[じょうぶ]だ;sturdy;重[おも]い;heavy;初心者[しょしんしゃ];beginners
旅館[りょかん];inn;清潔[せいけつ]だ;clean;料理[りょうり]がおいしい;known for good food;駅[えき]から遠[とお]い;far from the station;観光客[かんこうきゃく];tourists
公園[こうえん];park;広[ひろ]い;spacious;緑[みどり]が多[おお]い;full of greenery;日陰[ひかげ]が少[すく]ない;short on shade;親子[おやこ];parents and children
講座[こうざ];course;分[わ]かりやすい;easy to follow;内容[ないよう]が豊富[ほうふ]だ;rich in content;宿題[しゅくだい]が多[おお]い;heavy on homework;社会人[しゃかいじん];working adults
靴[くつ];shoe;軽[かる]い;lightweight;値段[ねだん]が安[やす]い;affordable;滑[すべ]りやすい;prone to slipping;子供[こども];children
食堂[しょくどう];canteen;安[やす]い;cheap;量[りょう]が多[おお]い;generous with portions;席[せき]が少[すく]ない;short on seats;学生[がくせい];students
机[つくえ];desk;広[ひろ]い;spacious;高[たか]さを変[か]えられる;adjustable in height;動[うご]かしにくい;hard to move;在宅勤務[ざいたくきんむ]の人[ひと];remote workers
図書館[としょかん];library;静[しず]かだ;quiet;資料[しりょう]が豊富[ほうふ]だ;well stocked;開館時間[かいかんじかん]が短[みじか]い;open for too few hours;研究者[けんきゅうしゃ];researchers
包丁[ほうちょう];kitchen knife;よく切[き]れる;sharp;握[にぎ]りやすい;easy to grip;手入[てい]れが難[むずか]しい;difficult to maintain;料理人[りょうりにん];chefs
眼鏡[めがね];pair of glasses;軽[かる]い;light;丈夫[じょうぶ]だ;durable;曇[くも]りやすい;likely to fog up;運転手[うんてんしゅ];drivers
教材[きょうざい];textbook;読[よ]みやすい;readable;説明[せつめい]が丁寧[ていねい]だ;thorough in its explanations;練習問題[れんしゅうもんだい]が少[すく]ない;short on exercises;独学[どくがく]する人[ひと];independent learners
アプリ;app;操作[そうさ]が簡単[かんたん]だ;easy to operate;機能[きのう]が多[おお]い;feature-rich;広告[こうこく]が多[おお]い;full of adverts;観光客[かんこうきゃく];tourists
会議室[かいぎしつ];meeting room;明[あか]るい;bright;設備[せつび]が整[ととの]っている;well equipped;予約[よやく]しにくい;hard to book;社員[しゃいん];employees
かばん;bag;軽[かる]い;light;容量[ようりょう]が大[おお]きい;roomy;汚[よご]れやすい;easily stained;通勤客[つうきんきゃく];commuters
カメラ;camera;小[ちい]さい;compact;画質[がしつ]がいい;capable of great picture quality;電池[でんち]の減[へ]りが早[はや]い;quick to run down its battery;写真家[しゃしんか];photographers
手袋[てぶくろ];pair of gloves;暖[あたた]かい;warm;柔[やわ]らかい;soft;乾[かわ]きにくい;slow to dry;登山者[とざんしゃ];hikers
時計[とけい];watch;正確[せいかく]だ;accurate;文字盤[もじばん]が見[み]やすい;easy to read;傷[きず]がつきやすい;easily scratched;選手[せんしゅ];athletes
劇場[げきじょう];theatre;駅[えき]に近[ちか]い;near the station;音響[おんきょう]がいい;acoustically impressive;座席[ざせき]が狭[せま]い;cramped for seating;学生劇団[がくせいげきだん];student theatre groups
講堂[こうどう];auditorium;新[あたら]しい;new;明[あか]るい;bright;声[こえ]が届[とど]きにくい;hard to project your voice in;講師[こうし];lecturers
運動場[うんどうじょう];sports ground;広[ひろ]い;large;水[みず]はけがいい;well drained;風[かぜ]が強[つよ]い;windy;地元[じもと]の人[ひと];local people
商店街[しょうてんがい];shopping street;活気[かっき]がある;lively;品[しな]ぞろえがいい;well stocked;歩道[ほどう]が狭[せま]い;short on pavement space;高齢者[こうれいしゃ];older people
遊歩道[ゆうほどう];footpath;景色[けしき]がいい;scenic;静[しず]かだ;quiet;坂[さか]が多[おお]い;hilly;家族連[かぞくづ]れ;families
`).map(([j,e,a,b,c,d,h,k,m,n])=>({j,e,a,b,c,d,h,k,m,n,r:a.replace(/だ$/,'な'),s:c.replace(/だ$/,'な'),g:a.replace(/だ$/,'')}));
const view=section('Opinions and trade-offs',choices,`
自分[じぶん]なら選[えら]びますか？;Would you choose it yourself?
どこを直[なお]したいですか？;What would you improve?
反対[はんたい]の意見[いけん]もありますか？;Do others disagree?
友人[ゆうじん]にどう説明[せつめい]しますか？;How would you describe it to a friend?
一番[いちばん]気[き]になる点[てん]は何[なん]ですか？;What concerns you most?
誰[だれ]に向[む]いていますか？;Who would it suit?
実際[じっさい]に見[み]たことがありますか？;Have you seen it in person?
どんな点[てん]を比[くら]べましたか？;What aspects did you compare?
`);
view('Balance two sides','〜一方で','Attach 一方で to a noun-modifying clause. Use な after a na-adjective. Present another side of the same subject.',({j,e,r,b,h,k})=>['この'+j+'は'+r+'一方[いっぽう]で、|'+h,'this '+e+' is '+b+',|but on the other hand it is '+k]);
view('Stack two advantages','〜だけでなく','Add だけでなく after a plain verb, i-adjective or na-adjective plus な. A second quality extends the first.',({j,e,r,b,c,d})=>['この'+j+'は'+r+'だけでなく、|'+c,'this '+e+' is not only '+b+'|but also '+d]);
view('Add a further selling point','〜上に','Use a noun-modifying form plus 上に to add another point in the same direction. Use な with na-adjectives.',({j,e,r,b,c,d})=>['あの'+j+'は'+r+'上[うえ]に、|'+c,'that '+e+' is '+b+'|and on top of that it is '+d]);
view('Concede a point before objecting','〜ことは〜が','Repeat the predicate after ことは to acknowledge one point before adding a reservation. Use な before こと with na-adjectives.',({j,e,r,a,b,h,k})=>['この'+j+'は'+r+'ことは'+a+'が、|'+h,'this '+e+' is indeed '+b+',|but it is '+k]);
view('Report a drawback others missed','〜とはいえ','Place とはいえ after a complete plain clause, including だ. It grants a claim before limiting it.',({j,e,a,b,h,k})=>['あの'+j+'は'+a+'とはいえ、|'+h,'although that '+e+' is admittedly '+b+',|it is '+k]);
view('Make a cautious generalisation','必ずしも〜とは限らない','必ずしも signals a limit to a generalisation. A plain clause plus とは限らない means it is not always true.',({j,e,a,b})=>['この種類[しゅるい]の'+j+'が|必[かなら]ずしも'+a+'とは限[かぎ]らない','this kind of '+e+'|is not necessarily '+b]);
view('Question a sweeping claim','〜からといって','Use a plain clause plus からといって to challenge a conclusion. It often pairs with a negative ending.',({j,e,a,b,c,d})=>['この'+j+'が'+a+'からといって、|'+c+'とは限[かぎ]らない','just because this '+e+' is '+b+'|does not mean it is necessarily '+d]);
view('Make an emphatic recommendation','〜こそ','Replace は with こそ to single out the decisive item. A contrast with other possibilities is implied.',({j,e,m,n})=>['この'+j+'こそ、|'+m+'に勧[すす]めたい','this '+e+' in particular|is what I would recommend to '+n]);
view('Introduce the topic of a survey','〜について','Put について after the noun being discussed. Before another noun, use についての.',({j,e,m,n})=>['この'+j+'について、|'+m+'に意見[いけん]を聞[き]いた','about this '+e+',|I asked '+n+' for their views']);
view('Explain a formal inquiry','〜に関する','Use noun plus に関する directly before another noun for a formal link. に関して normally introduces a clause.',({j,e,m,n})=>['この'+j+'に関[かん]する質問[しつもん]が|'+m+'から届[とど]いた','a question about this '+e+'|came in from '+n]);
view('Explain whose needs matter','〜にとって','Noun plus にとって identifies the person for whom something has value. It normally precedes an evaluation.',({j,e,m,n})=>[m+'にとって、|この'+j+'は欠[か]かせない','for '+n+',|this '+e+' is indispensable']);
view('Identify an intended audience','〜向け','Attach 向け to the target audience. Before another noun add の. This expresses intended design.',({j,e,m,n})=>['この'+j+'は、|'+m+'向[む]けに作[つく]られました','this '+e+'|was designed for '+n]);
view('Describe suitability','〜向き','Noun plus 向き expresses suitability. Contrast 向け, which is about the intended audience.',({j,e,m,n})=>['この'+j+'なら、|'+m+'向[む]きだと思[おも]う','as for this '+e+',|I think it would suit '+n]);
view('Adopt another perspective','〜から見ると','Use a person or group plus から見ると to frame an opinion from that standpoint.',({j,e,m,n})=>[m+'から見[み]ると、|この'+j+'には問題[もんだい]がある','from the perspective of '+n+',|there are problems with this '+e]);
view('Qualify a reported opinion','〜という意見','A complete plain clause before という identifies the content of an opinion. Keep だ if the quoted proposition requires it.',({j,e,h,k})=>['この'+j+'は'+h+'という意見[いけん]も|少[すく]なくない','the view that this '+e+' is '+k+'|is also fairly widespread']);
view('Ask for the reason behind a rating','〜のはなぜ','A noun-modifying clause plus のは turns it into the topic. End in なぜですか to ask why.',({j,e,m,n})=>['この'+j+'が'+m+'に人気[にんき]な'+'のは|なぜですか？','this '+e+' is popular with '+n+'.|Why is that?']);
view('Recall an associated problem','〜といえば','Noun plus といえば links a mentioned topic to a related thought or shared memory.',({j,e,h,k})=>['あの'+j+'といえば、|'+h+'のが気[き]になる','speaking of that '+e+',|I am concerned that it is '+k]);
view('Acknowledge a problem reluctantly','〜のは確かだ','Place a noun-modifying clause before のは確かだ to concede that one fact is beyond doubt.',({j,e,h,k})=>['この'+j+'が'+h+'のは|確[たし]かだ','that this '+e+' is '+k+'|is certainly true']);
view('Describe a reputation','〜と評判だ','Put a quoted plain claim before と評判だ to report a reputation. で評判だ more often follows a noun.',({j,e,a,b,m,n})=>['この'+j+'は'+m+'の間[あいだ]で、|'+a+'と評判[ひょうばん]だ','among '+n+', this '+e+'|has a reputation for being '+b]);
view('Distinguish an impression from reality','〜ように見える','Use a noun-modifying form plus ように見える for an impression based on appearance. Use な with na-adjectives.',({j,e,r,b,h,k})=>['この'+j+'は'+r+'ように見[み]えるが、|実際[じっさい]は'+h,'this '+e+' appears to be '+b+',|but in practice it is '+k]);
view('Clarify the main disadvantage','〜という点','Add という点 to a plain clause to isolate a particular aspect. Use it as the subject of a judgement.',({j,e,h,k})=>['この'+j+'は'+h+'という点[てん]が|少[すこ]し残念[ざんねん]だ','the fact that this '+e+' is '+k+'|is a little disappointing']);
view('Describe how an issue was received','〜に対する','Noun plus に対する modifies a noun describing a response or attitude directed towards the first noun.',({j,e,m,n})=>['この'+j+'に対[たい]する評価[ひょうか]は、|'+m+'の間[あいだ]でも分[わ]かれている','opinions on this '+e+'|differ even among '+n]);
view('Express a reservation politely','〜のですが','A plain clause plus のですが gives background before a request or reservation. Follow na-adjectives with な.',({j,e,r,b,h,k})=>['こちらの'+j+'は'+r+'のですが、|少[すこ]し'+h+'ですね','this '+e+' is '+b+',|though it is a little '+k+', isn’t it?']);
view('Describe a favourable exception','〜ものの','Use a noun-modifying clause plus ものの to concede a fact before contrasting it. It is common in writing.',({j,e,h,k,c,d})=>['あの'+j+'は'+h+'ものの、|'+c,'although that '+e+' is '+k+',|it is '+d]);
// Work handovers. All verbs have a bounded endpoint and take a direct object.
const duties=parse(`
見積書[みつもりしょ]を作[つく]る;prepare the estimate;会計[かいけい];accounts
議事録[ぎじろく]を整理[せいり]する;organise the minutes;会議[かいぎ];meeting
契約書[けいやくしょ]を確認[かくにん]する;check the contract;手続[てつづ]き;paperwork
案内状[あんないじょう]を発送[はっそう]する;send out the invitations;式典[しきてん];ceremony
原稿[げんこう]を直[なお]す;revise the draft;編集[へんしゅう];editing
座席表[ざせきひょう]を印刷[いんさつ]する;print the seating plan;受付[うけつけ];reception
動画[どうが]を編集[へんしゅう]する;edit the video;撮影[さつえい];filming
商品の数[かず]を数[かぞ]える*;count the items;在庫[ざいこ];stock
参加者[さんかしゃ]の名簿[めいぼ]を作成[さくせい]する;compile the list of participants;大会[たいかい];tournament
資料[しりょう]を配[くば]る;hand out the materials;研修[けんしゅう];training
展示品[てんじひん]を並[なら]べる*;arrange the exhibits;展覧会[てんらんかい];exhibition
椅子[いす]を片付[かたづ]ける*;put the chairs away;講演会[こうえんかい];lecture
企画書[きかくしょ]を書[か]く;write the proposal;新企画[しんきかく];new project
荷物[にもつ]を運[はこ]ぶ;carry the luggage;旅行[りょこう];trip
機材[きざい]を点検[てんけん]する;inspect the equipment;作業[さぎょう];work
画像[がぞう]を加工[かこう]する;process the images;広告[こうこく];advertising
発表[はっぴょう]の準備[じゅんび]をする;prepare the presentation;研究[けんきゅう];research
部屋[へや]を掃除[そうじ]する;clean the room;施設[しせつ];facilities
売[う]り上[あ]げを計算[けいさん]する;calculate the sales figures;経理[けいり];accounting
資料[しりょう]に番号[ばんごう]を付[つ]ける*;number the documents;書類[しょるい];documents
日程[にってい]を調整[ちょうせい]する;coordinate the schedule;出張[しゅっちょう];business trip
報告書[ほうこくしょ]を読[よ]む;read the report;調査[ちょうさ];survey
説明文[せつめいぶん]を翻訳[ほんやく]する;translate the description;販売[はんばい];sales
会場[かいじょう]を下見[したみ]する;inspect the venue beforehand;行事[ぎょうじ];event
伝票[でんぴょう]をまとめる*;collect the invoices;支払[しはら]い;payments
注文[ちゅうもん]の内容[ないよう]を確[たし]かめる*;verify the order details;仕入[しい]れ;purchasing
予算案[よさんあん]をまとめる*;draw up a budget proposal;予算[よさん];budget
工場[こうじょう]の写真[しゃしん]を撮[と]る;photograph the factory;広報[こうほう];public relations
設計図[せっけいず]を見直[みなお]す;review the plans;設計[せっけい];design
`.replace('商品の','商品[しょうひん]の')).map(([j,e,a,b])=>[v(j),e,a,b]);
const office=section('Work and responsibility',duties,`
なぜその人[ひと]に頼[たの]むんですか？;Why ask that person?
自分[じぶん]でもできそうですか？;Could you manage it yourself?
何時[なんじ]までに終[お]わりそうですか？;What time do you think it will be done?
手伝[てつだ]ってほしいですか？;Would you like some help?
断[ことわ]られたらどうしますか？;What will you do if they say no?
前回[ぜんかい]は誰[だれ]が担当[たんとう]しましたか？;Who was responsible last time?
どのくらいかかりますか？;How long will it take?
誰[だれ]に報告[ほうこく]しますか？;Who will you report to?
`);
office('Ask for help tactfully','〜ていただけませんか','Te-form plus いただけませんか politely asks someone to do you a favour. It is suitable for a senior colleague.',([x,e])=>['お忙[いそが]しいところすみませんが、|'+x.d+'いただけませんか？','sorry to interrupt you,|but could you please '+e+'?']);
office('Ask someone you know for a favour','〜てもらえない？','Use a te-form before もらえない with rising intonation for a friendly request. Reserve this plain ending for familiar people.',([x,e])=>['私[わたし]の代[か]わりに|'+x.d+'もらえない？','in my place,|could you '+e+'?']);
office('Confirm who helped you','〜てくれた','Te-form plus くれた describes a favour from another person towards your group. Mark the helper with が.',([x,e])=>['結局[けっきょく]、誰[だれ]が|'+x.d+'くれたの？','in the end, who|took the trouble to '+e+' for us?']);
office('Report delegating a task','〜てもらった','With te-form plus もらった, the speaker received the benefit. Mark the person who helped with に.',([x,e])=>['今回[こんかい]は同僚[どうりょう]に|'+x.d+'もらった','this time I got a colleague|to '+e+' for me']);
office('Acknowledge a senior colleague','〜てくださった','Use the te-form with くださった to respectfully credit someone for a favour. The polite past is くださいました.',([x,e])=>['部長[ぶちょう]が自[みずか]ら|'+x.d+'くださいました','the manager personally took the trouble|to '+e+' for us']);
office('Report help formally','〜ていただいた','Attach いただく to the te-form to describe receiving help humbly. Use に with the person giving the help.',([x,e])=>['担当[たんとう]の方[かた]に|'+x.d+'いただきました','we were fortunate to have the person in charge|'+e+' for us']);
office('Offer help to a teammate','〜てあげる','Te-form plus あげる frames your action as a favour. With superiors this can sound patronising.',([x,e])=>['新人[しんじん]が困[こま]っていたので、|代[か]わりに'+x.d+'あげた','the new recruit was struggling,|so I stepped in to '+e+' for them']);
office('Describe assigning work','〜させる','For group one use the a-row plus せる. For group two use the stem plus させる. する becomes させる. Mark the worker with に here.',([x,e])=>['課長[かちょう]は新人[しんじん]に|'+caus(x)+'た','the section head made the new recruit|'+e]);
office('Ask for a chance to take charge','〜させてください','Use the te-form of the causative before ください to ask for permission to act. The speaker does the work.',([x,e])=>['今度[こんど]は私[わたし]に|'+caus(x)+'てください','next time, please let me|'+e]);
office('Offer to act with permission','〜させていただく','Causative te-form plus いただく humbly presents an action as permitted. Use it when the other party has a say.',([x,e])=>['よろしければ、こちらで|'+caus(x)+'ていただきます','if that is all right,|please allow us to '+e]);
office('Describe an unwelcome assignment','〜させられる','Put the causative in its passive form to express being made to act. Use させられる with する and group two, a-row plus せられる with group one.',([x,e])=>['急[きゅう]に上司[じょうし]に|'+caus(x)+'られた','my boss suddenly made me|'+e]);
office('Report instructions received','〜ように言われる','Plain verb plus ように言われた reports instructions indirectly. Use a negative verb when told to refrain.',([x,e])=>['今朝[けさ]、|'+x.w+'ように言[い]われた','this morning|I was told to '+e]);
office('Pass on a request','〜ように頼む','Use a plain verb plus ように頼む for an indirect request. に identifies the person you ask.',([x,e])=>['帰[かえ]る前[まえ]に後輩[こうはい]に|'+x.w+'ように頼[たの]んだ','before going home, I asked a junior colleague|to '+e]);
office('Request an action indirectly','〜てほしい','Te-form plus ほしい expresses a wish about someone else’s action. Mark that person with に.',([x,e])=>['できれば経験者[けいけんしゃ]に|'+x.d+'ほしい','if possible, I would like someone experienced|to '+e]);
office('Report a necessary step','〜必要がある','Use a dictionary form immediately before 必要がある. The speaker presents a practical need.',([x,e])=>['作業[さぎょう]を進[すす]めるには、|まず'+x.w+'必要[ひつよう]がある','to move the work forward,|we first need to '+e]);
office('Remove an unnecessary task','〜ことはない','A dictionary form plus ことはない can reassure someone that an action is unnecessary. Context distinguishes it from frequency.',([x,e])=>['担当者[たんとうしゃ]がいるから、|君[きみ]が'+x.w+'ことはない','someone is already assigned,|so there’s no need for you to '+e]);
office('Identify a duty','〜べきだ','Dictionary form plus べきだ expresses a judgement about duty. Both するべき and すべき are possible.',([x,e])=>['責任者[せきにんしゃ]が自分[じぶん]で|'+x.w+'べきだ','the person responsible should personally|'+e]);
office('Decline an inappropriate request','〜わけにはいかない','A dictionary form plus わけにはいかない means social or practical constraints prevent an action.',([x,e])=>['許可[きょか]もなく|'+x.w+'わけにはいかない','without permission|I can hardly '+e]);
office('Admit there is no way around a duty','〜ないわけにはいかない','A negative verb before わけにはいかない reverses the logic. You cannot avoid doing it.',([x,e])=>['約束[やくそく]した以上[いじょう]、|'+x.n+'わけにはいかない','now that I have promised,|I cannot very well refuse to '+e]);
office('Explain an unavoidable obligation','〜なければならない','Replace the い of a negative with ければ before ならない. The whole sentence means must do.',([x,e])=>['今週中[こんしゅうじゅう]に|もう一度[いちど]'+x.a+'なければならない','by the end of the week|I have to '+e+' again']);
office('Convey an urgent duty casually','〜なくちゃ','Replace final ない with なくちゃ. In casual conversation the final いけない can disappear.',([x,e])=>['あ、忘[わす]れてた。|今日[きょう]のうちに'+x.a+'なくちゃ','oh, I forgot.|I’ve got to '+e+' today']);
office('Describe doing a task in advance','〜ておく','Te-form plus おく marks preparation for later. In casual speech ておく can contract to とく.',([x,e])=>['後[あと]で慌[あわ]てないように、|今[いま]のうちに'+x.d+'おこう','to avoid rushing later,|let’s '+e+' now']);
office('Mention a last-minute omission','〜忘れる','Attach 忘れる directly to the polite stem. With する verbs this gives し忘れる.',([x,e])=>['急[いそ]いでいたので、|'+x.m+'忘[わす]れてしまった','I was in such a hurry|that I forgot to '+e]);
office('Take responsibility for finishing','〜てしまう','Use a te-form plus しまう to emphasise completion. In a deliberate plan the meaning need not involve regret.',([x,e])=>['休憩[きゅうけい]に入[はい]る前[まえ]に、|'+x.d+'しまおう','before we take a break,|let’s '+e+' and get it done']);
function caus(x){return x.w.endsWith('する')?x.w.slice(0,-2)+'させ':x.w.endsWith('る')&&x.m===x.w.slice(0,-1)?x.m+'させ':x.a+'せ'}
// Timelines. An activity with a duration, the next task, and an interruption.
const journeys=parse(`
朝食[ちょうしょく]を食[た]べる*;eat breakfast;have breakfast;朝市[あさいち]に出[で]かける*;head to the morning market;宿[やど]の主人[しゅじん]が現[あらわ]れた;the innkeeper appeared
荷物[にもつ]を詰[つ]める*;pack my bags;pack my bags;タクシーを呼[よ]ぶ;call a taxi;迎[むか]えの車[くるま]が来[き]た;my lift arrived
手紙[てがみ]を書[か]く;write the letter;write the letter;郵便局[ゆうびんきょく]に寄[よ]る;stop at the post office;友人[ゆうじん]から電話[でんわ]があった;a friend phoned
昼食[ちゅうしょく]を作[つく]る;make lunch;prepare lunch;子供[こども]を迎[むか]えに出[で]る*;go out to meet the children;玄関[げんかん]のベルが鳴[な]った;the doorbell rang
入場券[にゅうじょうけん]を買[か]う;buy an admission ticket;buy my ticket;本館[ほんかん]に向[む]かう;head to the main building;雨[あめ]が降[ふ]り出[だ]した;it started to rain
用紙[ようし]に記入[きにゅう]する;fill in the form;fill out my form;番号札[ばんごうふだ]を取[と]る;take a numbered ticket;係員[かかりいん]が声[こえ]をかけてきた;a staff member spoke to me
靴[くつ]を磨[みが]く;polish my shoes;clean my shoes;面接[めんせつ]に向[む]かう;set off for the interview;時計[とけい]のアラームが鳴[な]った;my alarm went off
花[はな]に水[みず]をやる;water the flowers;water the flowers;庭[にわ]の草[くさ]を取[と]る;weed the garden;隣[となり]の猫[ねこ]が来[き]た;the neighbour’s cat arrived
風呂場[ふろば]を洗[あら]う;wash the bathroom;clean the bathroom;お湯[ゆ]を張[は]る;fill the bath;家族[かぞく]が帰[かえ]ってきた;my family came home
調査票[ちょうさひょう]を読[よ]む;read the questionnaire;read through the questionnaire;質問[しつもん]に答[こた]える*;answer the questions;隣[となり]の人[ひと]が席[せき]を立[た]った;the person next to me stood up
靴下[くつした]を編[あ]む;knit the socks;knit a pair of socks;箱[はこ]に入[い]れる*;put them in a box;孫[まご]から連絡[れんらく]があった;my grandchild got in touch
自転車[じてんしゃ]を直[なお]す;fix my bicycle;repair my bike;川沿[かわぞ]いを走[はし]る;ride along the river;弟[おとうと]が庭[にわ]に出[で]てきた;my younger brother came into the garden
夕食[ゆうしょく]を注文[ちゅうもん]する;order dinner;order my dinner;飲[の]み物[もの]を取[と]りに立[た]つ;get up to fetch a drink;同僚[どうりょう]が店[みせ]に入[はい]ってきた;a colleague came into the restaurant
船[ふね]の予約[よやく]をする;reserve a place on the boat;book a ferry ticket;港[みなと]までの道[みち]を調[しら]べる*;look up the route to the port;天気予報[てんきよほう]が変[か]わった;the weather forecast changed
古[ふる]い地図[ちず]を広[ひろ]げる*;spread out the old map;unfold the old map;現在地[げんざいち]を探[さが]す;find my current position;強[つよ]い風[かぜ]が吹[ふ]いた;a strong wind blew
売[う]り場[ば]を片付[かたづ]ける*;tidy the sales floor;tidy up the shop;店[みせ]の鍵[かぎ]をかける*;lock the shop;最後[さいご]の客[きゃく]が戻[もど]ってきた;the last customer came back
髪[かみ]を乾[かわ]かす;dry my hair;dry my hair;制服[せいふく]に着替[きが]える*;change into my uniform;妹[いもうと]が起[お]きてきた;my younger sister got up
教科書[きょうかしょ]を開[ひら]く;open my textbook;open the textbook;問題[もんだい]を解[と]く;solve the problems;授業[じゅぎょう]のベルが鳴[な]った;the school bell rang
登山靴[とざんぐつ]のひもを結[むす]ぶ;tie my hiking boots;lace up my boots;坂道[さかみち]を上[のぼ]る;climb the slope;仲間[なかま]が出発[しゅっぱつ]した;my companions set off
茶碗[ちゃわん]を洗[あら]う;wash the bowls;wash up the bowls;棚[たな]に戻[もど]す;put them back on the shelf;地震[じしん]が起[お]きた;there was an earthquake
写真[しゃしん]を選[えら]ぶ;choose the photographs;select the photos;家族[かぞく]に送[おく]る;send them to my family;電源[でんげん]が切[き]れた;the power cut out
小包[こづつみ]を包[つつ]む;wrap the parcel;wrap up the parcel;宛名[あてな]を書[か]く;write the recipient’s address;配達員[はいたついん]が到着[とうちゃく]した;the courier arrived
看板[かんばん]を取[と]り付[つ]ける*;put up the sign;install the sign;店[みせ]を開[あ]ける*;open the shop;最初[さいしょ]の客[きゃく]がやってきた;the first customer arrived
会場[かいじょう]の飾[かざ]り付[つ]けをする;decorate the venue;decorate the hall;照明[しょうめい]を調整[ちょうせい]する;adjust the lighting;主役[しゅやく]が現[あらわ]れた;the star arrived
`);
const pastPairs=parse(`eat;ate;eating;eaten
pack;packed;packing;packed
write;wrote;writing;written
make;made;making;made
buy;bought;buying;bought
fill;filled;filling;filled
polish;polished;polishing;polished
water;watered;watering;watered
wash;washed;washing;washed
read;read;reading;read
knit;knitted;knitting;knitted
fix;fixed;fixing;fixed
order;ordered;ordering;ordered
reserve;reserved;reserving;reserved
spread;spread;spreading;spread
tidy;tidied;tidying;tidied
dry;dried;drying;dried
open;opened;opening;opened
tie;tied;tying;tied
choose;chose;choosing;chosen
wrap;wrapped;wrapping;wrapped
put;put;putting;put
decorate;decorated;decorating;decorated`);
const when=section('Timelines and interruptions',journeys.map(([j,e,u,a,b,h,k])=>{
 const forms=pastPairs.find(x=>e.startsWith(x[0]+' '));
 const [past,ing,done]=forms.slice(1).map(x=>x+e.slice(forms[0].length));
 return {x:v(j),e,y:v(a),g:b,h,k,past,ing,done}
}),`
その後[あと]はどうしましたか？;What did you do afterwards?
間[ま]に合[あ]いましたか？;Did you make it in time?
予定[よてい]は変[か]わりましたか？;Did your plans change?
その時[とき]はどこにいましたか？;Where were you then?
どれくらい時間[じかん]がかかりましたか？;How long did it take?
次[つぎ]は何[なに]をすればいいですか？;What should we do next?
前[まえ]もって準備[じゅんび]しましたか？;Did you prepare in advance?
一緒[いっしょ]にいたのは誰[だれ]ですか？;Who was with you?
`);
when('Describe an imminent action','〜ところだ','Dictionary form plus ところだ locates you just before an action. Add ちょうど to stress the timing.',({x,e,y,g})=>['ちょうど'+x.w+'ところだ。|その後[あと]で'+y.w+'よ','I’m just about to '+e+'.|After that I’ll '+g]);
when('Describe an action in progress','〜ているところ','Use the te-form plus いるところ to zoom in on the moment the action is happening.',({x,ing,h,k})=>[x.d+'いるところに、|'+h,'just as I was '+ing+',|'+k]);
when('Say something just happened','〜たところだ','A past verb plus ところだ describes the moment immediately after completion. It is narrower than ばかり.',({x,done,y,g})=>[x.t+'ところだ。|これから'+y.w,'I have just '+done+'.|Now I am going to '+g]);
when('Explain a recent action','〜たばかり','Past form plus ばかり means a recent event from the speaker’s perspective. The exact time span can vary.',({x,done,h,k})=>[x.t+'ばかりの時[とき]に、|'+h,'when I had only just '+done+',|'+k]);
when('Describe a sudden interruption','〜たとたん','Past form plus とたん introduces something unexpected the very instant another action ends.',({x,past,h,k})=>[x.t+'とたん、|'+h,'the very instant I '+past+',|'+k]);
when('Describe being caught in the middle','〜最中に','Use ている before 最中に. The second event cuts across an activity already in full swing.',({x,ing,h,k})=>[x.d+'いる最中[さいちゅう]に、|'+h,'right in the middle of '+ing+',|'+k]);
when('Describe an interruption before starting','〜ようとしたとき','Use the volitional plus としたとき to locate another event just as you were about to act.',({x,e,h,k})=>[x.z+'とした時[とき]、|'+h,'just as I was about to '+e+',|'+k]);
when('Mention an interrupted process','〜途中で','Use a dictionary form or ている plus 途中で for an event partway through a process. A place noun generally takes の.',({x,ing,h,k})=>[x.d+'いる途中[とちゅう]で、|'+h,'partway through '+ing+',|'+k]);
when('Sequence two actions formally','〜た上で','Past form plus 上で makes the first action a deliberate step before the next one.',({x,ing,y,g})=>[x.t+'上[うえ]で、|'+y.w+'ことにした','after '+ing+',|I decided to '+g]);
when('Insist on a prerequisite','〜てからでないと','A te-form plus からでないと states what must happen first. Follow it with a negative consequence.',({x,e,y,g})=>[x.d+'からでないと、|'+y.p.slice(0,-1)+'ない','unless I '+e+' first,|I cannot '+g]);
when('Make an appointment after a task','〜てからにする','Use te-form plus からにする to choose to postpone something until another activity is complete.',({x,e,y,g})=>[y.w+'のは、|'+x.d+'からにしよう','let’s wait to '+g+'|until after I '+e]);
when('Distinguish a deadline from duration','〜までに','A dictionary form before までに sets the deadline for a completed action. まで alone can mark duration.',({x,done,y,g})=>[y.w+'までに、|'+x.d+'おきたい','by the time I '+g+',|I want to have '+done]);
when('Discuss what happens before finishing','〜ないうちに','A negative verb plus うちに describes doing or experiencing something before a change takes place.',({x,e,h,k})=>['まだ'+x.w+'準備[じゅんび]もできないうちに、|'+h,'before I was even ready to '+e+',|'+k]);
when('Give a sequence for a future occasion','〜際に','A dictionary form or past verb plus 際に identifies a formal occasion. Nouns take の際に.',({x,e,y,g})=>['次[つぎ]に'+x.w+'際[さい]には、|'+y.w+'のを忘[わす]れないようにしよう','next time I '+e+',|I’ll try to remember to '+g]);
when('Choose the order of tasks','〜てから','Use the te-form plus から to establish the order of two actions. The second verb carries the tense.',({x,e,y,g})=>['まず'+x.d+'から、|'+y.w+'つもりだ','first I plan to '+e+'|and then '+g]);
when('Emphasise the first thing you will do','〜次第','Attach 次第 to the polite stem for a planned action immediately on completion. This differs from a noun plus 次第だ for dependence.',({x,e,y,g})=>[x.m+'次第[しだい]、|'+y.m+'ます','as soon as I '+e+',|I will '+g]);
when('Recount two overlapping events','〜間に','Use ている間に when something happens at a point within an activity. 間 without に emphasises the whole span.',({x,ing,h,k})=>[x.d+'いる間[あいだ]に、|'+h,'while I was '+ing+',|'+k]);
when('Describe a repeated sequence','〜たびに','Dictionary form plus たびに links every occurrence to a second action. Often conveys a personal association.',({x,e})=>[x.w+'たびに、|故郷[ふるさと]のことを思[おも]い出[だ]す','every time I '+e+',|I think of my home town']);
when('Identify what happened first','〜前に','A dictionary form before 前に indicates an event has not yet taken place, even if the main event is in the past.',({x,past,h,k})=>[x.w+'少[すこ]し前[まえ]に、|'+h,'shortly before I '+past+',|'+k]);
when('Identify what happened immediately after','〜直後に','Past form plus 直後に marks the time immediately following a completed action. A noun can attach directly to 直後.',({x,past,h,k})=>[x.t+'直後[ちょくご]に、|'+h,'immediately after I '+past+',|'+k]);
when('Describe an unfinished task','〜かける','Polite stem plus かける means the action has begun but has not finished. With a sudden event, it can also mean almost.',({x,e,h,k})=>[x.m+'かけた時[とき]に、|'+h,'when I had just started to '+e+',|'+k]);
when('Correct the expected order','〜て初めて','Te-form plus 初めて means the following realisation or possibility emerges only after the first action.',({x,past})=>[x.d+'初[はじ]めて、|時間[じかん]がないことに気[き]づいた','only after I '+past+'|did I realise how little time I had']);
when('Explain a delayed discovery','〜てしばらくして','Use a te-form plus しばらくして to move a story forward by an unspecified interval.',({x,past,h,k})=>[x.d+'しばらくして、|'+h,'a little while after I '+past+',|'+k]);
when('Describe what you should have done','〜ておけばよかった','Use the conditional of ておく plus よかった for regret about preparation that did not happen.',({x,done})=>[x.d+'おけばよかった。|もう時間[じかん]がない','I wish I had '+done+' in advance.|There’s no time left']);
// Paired gradual changes for interpreting surveys and local news.
const changes=parse(`
観光客[かんこうきゃく]が増[ふ]える*;tourist numbers;rise;駅[えき]が混[こ]む;the station;get busier;鉄道会社[てつどうがいしゃ];railway company
家賃[やちん]が上[あ]がる;rents;rise;空[あ]き部屋[べや]が増[ふ]える*;the number of vacant flats;increase;不動産会社[ふどうさんがいしゃ];estate agency
燃料費[ねんりょうひ]が上[あ]がる;fuel costs;go up;運賃[うんちん]も上[あ]がる;fares;rise too;バス会社[がいしゃ];bus company
気温[きおん]が上[あ]がる;temperatures;rise;氷[こおり]の売[う]り上[あ]げが伸[の]びる*;ice sales;grow;販売店[はんばいてん];retailer
利用者[りようしゃ]が減[へ]る;user numbers;fall;便数[びんすう]が減[へ]る;the number of services;fall;交通局[こうつうきょく];transport bureau
人口[じんこう]が減[へ]る;population figures;fall;店[みせ]の数[かず]も減[へ]る;shop numbers;drop too;市役所[しやくしょ];city office
雨[あめ]の日[ひ]が増[ふ]える*;rainy days;become more frequent;野菜[やさい]の値段[ねだん]が上[あ]がる;vegetable prices;go up;市場[いちば];market
交通量[こうつうりょう]が増[ふ]える*;traffic volumes;rise;騒音[そうおん]がひどくなる;noise pollution;get worse;住民団体[じゅうみんだんたい];residents’ association
空[あ]き家[や]が増[ふ]える*;vacant houses;become more common;町[まち]の活気[かっき]が失[うしな]われる*;the town;lose its vitality;町内会[ちょうないかい];neighbourhood association
労働時間[ろうどうじかん]が短[みじか]くなる;working hours;get shorter;自由時間[じゆうじかん]が増[ふ]える*;free time;increase;労働組合[ろうどうくみあい];labour union
物価[ぶっか]が上[あ]がる;prices;rise;生活[せいかつ]が苦[くる]しくなる;daily life;get harder;消費者団体[しょうひしゃだんたい];consumer group
留学生[りゅうがくせい]が増[ふ]える*;international student numbers;grow;寮[りょう]の部屋[へや]が不足[ふそく]する;dormitory rooms;become scarce;大学[だいがく];university
広告費[こうこくひ]が増[ふ]える*;advertising costs;increase;利益[りえき]が減[へ]る;profits;fall;経理部[けいりぶ];accounts department
荷物[にもつ]の量[りょう]が増[ふ]える*;parcel volumes;increase;配達[はいたつ]に時間[じかん]がかかる;deliveries;take longer;配達会社[はいたつがいしゃ];delivery company
働[はたら]く親[おや]が増[ふ]える*;numbers of working parents;rise;保育園[ほいくえん]の需要[じゅよう]が高[たか]まる;demand for nursery places;grow;区役所[くやくしょ];ward office
読者[どくしゃ]が減[へ]る;reader numbers;fall;発行部数[はっこうぶすう]が減[へ]る;circulation;decrease;新聞社[しんぶんしゃ];newspaper company
車[くるま]の台数[だいすう]が増[ふ]える*;car numbers;increase;駐車場[ちゅうしゃじょう]が不足[ふそく]する;parking spaces;become scarce;管理会社[かんりがいしゃ];management company
雪[ゆき]の量[りょう]が減[へ]る;snowfall levels;drop;営業期間[えいぎょうきかん]が短[みじか]くなる;the season;get shorter;スキー場[じょう];ski resort
注文[ちゅうもん]が増[ふ]える*;orders;increase;待[ま]ち時間[じかん]が長[なが]くなる;waiting times;get longer;店長[てんちょう];shop manager
生徒数[せいとすう]が増[ふ]える*;pupil numbers;rise;教室[きょうしつ]が足[た]りなくなる;classrooms;become scarce;学校[がっこう];school
水温[すいおん]が上[あ]がる;water temperatures;rise;魚[さかな]の種類[しゅるい]が変[か]わる;fish populations;change;研究所[けんきゅうじょ];research institute
職員[しょくいん]が減[へ]る;staff numbers;fall;一人当[ひとりあ]たりの負担[ふたん]が増[ふ]える*;each person’s workload;increase;職員組合[しょくいんくみあい];staff union
賃金[ちんぎん]が上[あ]がる;wages;rise;消費[しょうひ]が伸[の]びる*;consumer spending;grow;銀行[ぎんこう];bank
事故[じこ]が増[ふ]える*;accidents;become more frequent;保険料[ほけんりょう]が高[たか]くなる;insurance premiums;increase;保険会社[ほけんがいしゃ];insurance company
`).map(([j,a,b,m,c,d,t,u])=>{
 const x=v(j),y=v(m);
 const q=a+' '+b,r=c+' '+d.replace(/^([a-z]+)/,($0,w)=> /^(the station|the number|the town|noise pollution|free time|daily life|demand|circulation|the season|each person|consumer spending)/.test(c)?w+(w==='go'?'es':'s'):w);
 const noun=j.slice(0,j.indexOf(']が')+1),verb=j.slice(j.indexOf(']が')+1+1);
 const cont=b.replace(/^([a-z]+)/,w=>w==='get'?'getting':w==='drop'?'dropping':w.replace(/e$/,'')+'ing');
 return {x,y,q,r,t,u,a,b,c,d,noun,z:v(verb),cont}
});
const change=section('Trends and public life',changes,`
どんな影響[えいきょう]がありそうですか？;What impact do you expect?
どこで調[しら]べればいいですか？;Where could we check?
何[なに]が原因[げんいん]だと思[おも]いますか？;What do you think caused it?
あなたの町[まち]でも同[おな]じですか？;Is it the same in your town?
いつから変[か]わりましたか？;When did the change start?
来年[らいねん]はどうなるでしょうか？;What do you expect next year?
よい点[てん]もありますか？;Are there benefits too?
前[まえ]と何[なに]が違[ちが]いますか？;What has changed?
`);
change('Link gradual changes','〜につれて','A dictionary form before につれて links two gradual changes. Avoid a command in the second half.',({x,y,q,r})=>[x.w+'につれて、|'+y.w,'as '+q+',|'+r]);
change('Discuss a parallel trend','〜にしたがって','Use a dictionary form before にしたがって for a change following another trend. With a person’s directions it can also mean obey.',({x,y,q,r})=>[x.w+'に従[したが]って、|'+y.d+'いく','as '+q+',|'+r+' over time']);
change('Describe changes in a report','〜に伴って','A dictionary form plus のに伴って links a change with a related consequence. This style often appears in reports.',({x,y,q,r})=>[x.w+'のに伴[ともな]って、|'+y.m+'ます','in parallel, as '+q+',|'+r]);
change('Express a proportional change','〜ば〜ほど','Use the conditional form and repeat the verb in dictionary form before ほど. Repeat just the verb, not its subject.',({x,y,a,b,c,d,z})=>[x.b+z.w+'ほど、|'+y.w,proportion(a,b)+',|'+proportion(c,d)]);
change('Describe a growing trend','〜てきた','Attach きた to the te-form to trace change up to the present. Use いく to look forward.',({x,a,cont})=>['ここ数年[すうねん]、|'+x.d+'きた','over the last few years,|'+a+' have been '+cont]);
change('Predict a continuing change','〜ていくだろう','Te-form plus いく moves forward from now. Add だろう to mark a prediction.',({x,a,cont})=>['今後[こんご]も|'+x.d+'いくだろう','in the future too,|'+a+' will probably keep '+cont]);
change('Highlight an ongoing process','〜つつある','Use the polite stem before つつある in formal descriptions of changes in progress.',({x,a,cont,t,u})=>[t+'の報告[ほうこく]では、|'+x.m+'つつある','according to the '+u+'’s report,|'+a+' are '+cont]);
change('Describe a steady one-way trend','〜一方だ','A dictionary form plus 一方だ describes a trend moving in only one direction, often a worrying one.',({x,a,cont})=>['去年[きょねん]から|'+x.w+'一方[いっぽう]だ','since last year,|'+a+' have just kept '+cont]);
change('Report an apparent change','〜そうだ（様子）','Use the polite stem before そうだ for what looks likely. Compare a full plain verb before そうだ for hearsay.',({x,a,b})=>['この調子[ちょうし]では、|'+x.m+'そうだ','at this rate,|it looks as if '+a+' will '+b]);
change('Give a cautious forecast','〜見込みだ','Put a dictionary form before 見込みだ to state a forecast based on available information.',({x,a,b})=>['来年度[らいねんど]は、|'+x.w+'見込[みこ]みだ','next financial year,|'+a+' are expected to '+b]);
change('Explain an institutional prediction','〜とみられている','Use a plain clause plus とみられている for a widely held assessment. The passive leaves the observers unnamed.',({x,a,b})=>['専門家[せんもんか]の間[あいだ]では、|'+x.w+'と見[み]られている','among specialists,|the view is that '+a+' will '+b]);
change('Describe a general tendency','〜傾向がある','Dictionary form plus 傾向がある describes a pattern with exceptions. It does not guarantee the outcome.',({x,y,q,c,d})=>[x.w+'と、|'+y.w+'傾向[けいこう]がある','when '+q+',|'+c+' '+(/^(the station|the number|the town|noise pollution|free time|daily life|demand|circulation|the season|each person|consumer spending)/.test(c)?'tends':'tend')+' to '+d]);
change('Report the result of a change','〜た結果','Past form plus 結果 describes the consequence of an actual change. With a noun use の結果.',({x,y,a,cont,c,d})=>[x.t+'結果[けっか]、|'+y.t,'as a result of '+a+' '+cont+',|'+c+' '+after(d)]);
change('Report a discovery from data','〜たところ','A past verb plus ところ introduces what you discovered. A final たところだ would mean just finished.',({x,a,cont,t,u})=>[t+'に確認[かくにん]したところ、|'+x.d+'いた','when I checked with the '+u+',|I found that '+a+' were '+cont]);
change('Identify the source of a prediction','〜によれば','Noun plus によれば names a source. A prediction or reported statement generally follows.',({x,a,b,t,u})=>[t+'によれば、|'+x.w+'そうだ','according to the '+u+',|'+a+' will '+b]);
change('Give a reason for concern','〜につき','In formal notices a noun plus につき can mark a reason. Here the noun is a forecast. With an amount the same ending can mean per unit.',({x,a,b})=>[x.w+'見込[みこ]みにつき、|計画[けいかく]の見直[みなお]しが必要[ひつよう]です','given forecasts that '+a+' will '+b+',|we need to review the plan']);
change('Distinguish two time periods','〜に比べて','Use a noun plus に比べて to identify the benchmark for a comparison.',({x,a,cont})=>['十年前[じゅうねんまえ]に比[くら]べて、|'+x.d+'いる','compared with ten years ago,|'+a+' are '+cont]);
change('State what a survey suggests','〜ことが分かった','Use a plain clause plus ことが分かった when the fact has become clear through research or experience.',({x,a,cont})=>['今回[こんかい]の調査[ちょうさ]で、|'+x.d+'いることが分[わ]かった','this survey showed|that '+a+' are '+cont]);
change('Mark an unexpected finding','〜にもかかわらず','Use a plain verb before にもかかわらず for an outcome contrary to expectation. It has a formal tone.',({x,y,a,cont,c,d})=>[x.d+'いるにもかかわらず、|'+y.d+'いない','even though '+a+' are '+cont+',|'+c+' '+aux(c)+' yet to '+d]);
change('Suggest a likely explanation','〜からではないか','A plain clause plus からではないか proposes a cause while leaving room for disagreement.',({x,y,a,cont,c,d})=>[y.t+'のは、|'+x.t+'からではないか','could the reason '+c+' '+after(d)+'|be that '+a+' '+after(cont,true)+'?']);
change('Report a change indirectly','〜とのことだ','A plain clause before とのことだ passes on news formally. You are reporting what you heard.',({x,a,cont,t,u})=>[t+'の話[はなし]では、|'+x.d+'いるとのことだ','the '+u+' reports|that '+a+' are '+cont]);
change('Allow for an alternative outcome','たとえ〜ても','Even if the first condition holds, the second need not follow. Put も after the te-form.',({x,y,q,c,d})=>['たとえ'+x.d+'も、|'+y.w+'とは限[かぎ]らない','even if '+q+',|'+c+' will not necessarily '+d]);
change('Point out a possible link','〜のではないか','Use a plain verb plus のではないか to put forward a tentative hypothesis. A rising tone can invite agreement.',({x,y,q,c,d})=>[x.b+'、|'+y.w+'のではないか','if '+q+',|might '+c+' '+d+'?']);
change('Identify what a decision rests on','〜次第だ','A noun plus 次第だ names a deciding factor. A polite verb stem plus 次第 has the separate meaning as soon as.',({y,c,d,noun,a})=>[y.w+'かどうかは、|'+noun+'次第[しだい]だ','whether '+c+' will '+d+'|depends on '+a]);
function aux(c){return /^(the station|the number|the town|noise pollution|free time|daily life|demand|circulation|the season|each person|consumer spending)/.test(c)?'has':'have'}
function proportion(n,f){
 const q={
   'get shorter':'the shorter '+n+' get','get longer':'the longer '+n+' get','get busier':'the busier '+n+' gets',
   'become scarce':'the scarcer '+n+' become','get worse':'the worse '+n+' gets','get harder':'the harder '+n+' gets',
   'become more common':'the more common '+n+' become','become more frequent':'the more frequent '+n+' become',
   'take longer':'the longer '+n+' take'
 };
 if(q[f])return q[f].replace('the shorter the season get','the shorter the season gets');
 return 'the more '+n+' '+(aux(n)==='has'?f.replace(/^([a-z]+)/,w=>w+(w==='go'?'es':'s')):f);
}
function after(d,ing){return d.replace(/^[a-z]+/,w=>({rise:'rose',get:'got',increase:'increased',fall:'fell',go:'went',grow:'grew',drop:'dropped',lose:'lost',become:'became',take:'took',decrease:'decreased',change:'changed',rising:'rose',getting:'got',increasing:'increased',falling:'fell',going:'went',growing:'grew',dropping:'dropped',becoming:'became'}[w]||w))}
// What a clue can and cannot establish. Plain clauses in the second half express a hypothesis.
const clues=parse(`
玄関[げんかん]に靴[くつ]がない;there are no shoes by the door;家族[かぞく]は出[で]かけた;the family went out
机[つくえ]の上[うえ]がきれいだ;the desk is tidy;誰[だれ]かが片付[かたづ]けた;someone tidied up
道路[どうろ]がぬれている;the road is wet;夜中[よなか]に雨[あめ]が降[ふ]った;it rained overnight
店[みせ]の前[まえ]に行列[ぎょうれつ]がある;there is a queue outside the shop;新商品[しんしょうひん]が発売[はつばい]された;a new product went on sale
広場[ひろば]に人[ひと]がいない;the square is deserted;祭[まつ]りは中止[ちゅうし]になった;the festival was cancelled
電話[でんわ]がつながらない;I cannot get through on the phone;相手[あいて]は電源[でんげん]を切[き]った;the other person switched their phone off
窓[まど]が開[あ]いている;the window is open;誰[だれ]かが部屋[へや]に入[はい]った;someone entered the room
会場[かいじょう]が暗[くら]い;the hall is dark;上映[じょうえい]が始[はじ]まった;the screening started
車[くるま]がない;the car is gone;父[ちち]は車[くるま]で出勤[しゅっきん]した;my father drove to work
子供[こども]が笑[わら]っている;the children are laughing;面白[おもしろ]いことがあった;something funny happened
棚[たな]が空[から]だ;the shelves are empty;商品[しょうひん]が全部[ぜんぶ]売[う]れた;all the goods sold out
誰[だれ]も席[せき]にいない;nobody is at their desk;昼休[ひるやす]みに入[はい]った;the lunch break started
黒板[こくばん]に図[ず]がある;there is a diagram on the board;先生[せんせい]が説明[せつめい]した;the teacher explained it
旅館[りょかん]の前[まえ]にバスが止[と]まっている;there is a bus outside the inn;団体客[だんたいきゃく]が到着[とうちゃく]した;a tour group arrived
道[みち]に花[はな]びらが落[お]ちている;there are petals on the road;桜[さくら]が散[ち]った;the cherry blossoms fell
警察官[けいさつかん]が集[あつ]まっている;police officers are gathering;事故[じこ]が起[お]きた;there was an accident
部屋[へや]が暖[あたた]かい;the room is warm;兄[あに]が暖房[だんぼう]をつけた;my older brother turned the heating on
駅[えき]の時計[とけい]が止[と]まっている;the station clock has stopped;停電[ていでん]があった;there was a power cut
財布[さいふ]が軽[かる]い;my wallet feels light;現金[げんきん]を使[つか]い切[き]った;I used up all my cash
台所[だいどころ]に甘[あま]い匂[にお]いがする;there is a sweet smell in the kitchen;姉[あね]がケーキを焼[や]いた;my older sister baked a cake
山頂[さんちょう]が白[しろ]い;the summit is white;山[やま]で雪[ゆき]が降[ふ]った;it snowed in the mountains
駅[えき]が混雑[こんざつ]している;the station is crowded;列車[れっしゃ]が遅[おく]れた;a train was delayed
弟[おとうと]が元気[げんき]だ;my little brother is cheerful;弟[おとうと]は試験[しけん]に合格[ごうかく]した;my brother passed the exam
船[ふね]が見[み]えない;there is no sign of the boat;船[ふね]はもう出発[しゅっぱつ]した;the boat already left
`).map(([j,e,x,f])=>({j,e,x,f,r:j.replace(/だ$/,'な')}));
const clue=section('Evidence and inference',clues,`
どうしてそう思[おも]うんですか？;What makes you think that?
ほかの可能性[かのうせい]もありますか？;Could there be another explanation?
確[たし]かな情報[じょうほう]ですか？;Is that reliable information?
誰[だれ]から聞[き]きましたか？;Who told you?
現場[げんば]には誰[だれ]がいましたか？;Who was there?
どうやって確[たし]かめましょうか？;How shall we check?
その話[はなし]を信[しん]じますか？;Do you believe that story?
自分[じぶん]の目[め]で見[み]たんですか？;Did you see that for yourself?
`);
clue('Draw a confident conclusion','〜に違いない','A plain past clause plus に違いない expresses a strong deduction from clues. It is still an inference.',({j,e,x,f})=>[j+'。|'+x+'に違[ちが]いない',e+'.|I am convinced that '+f]);
clue('Give an emotional judgement','〜に決まっている','Add に決まっている to a plain clause for strong, often subjective certainty. Avoid this blunt tone in a formal report.',({j,e,x,f})=>[j+'から、|'+x+'に決[き]まっている','since '+e+',|obviously '+f]);
clue('Draw a tentative conclusion','〜ようだ','A plain verb before ようだ suggests an inference from evidence. Use a noun plus の or na-adjective plus な before よう.',({r,e,x,f})=>[r+'ので、|'+x+'ようだ','since '+e+',|it seems that '+f]);
clue('Share a casual impression','〜みたいだ','Use a plain clause plus みたいだ for a conversational inference. This is less formal than ようだ.',({j,e,x,f})=>[j+'よ。|'+x+'みたいだね',e+'.|Looks like '+f+', doesn’t it?']);
clue('Check a plausible expectation','〜はずだ','A plain clause before はずだ describes a logical expectation. The evidence could still turn out to be misleading.',({j,e,x,f})=>[j+'から、|'+x+'はずだ','given that '+e+',|I would expect that '+f]);
clue('Doubt another person’s story','〜はずがない','Put はずがない after a plain clause when an event contradicts your expectations or knowledge.',({x,f})=>[x+'はずがない。|もう一度[いちど]確認[かくにん]しよう','it is extremely unlikely that '+f+'.|Let’s check again']);
clue('Reject an explanation emphatically','〜わけがない','A plain clause plus わけがない strongly rejects a possibility. It can sound more categorical than はずがない.',({x,f})=>[x+'わけがない。|何[なに]かの間違[まちが]いだ','there is no way that '+f+'.|There must be some mistake']);
clue('Explain why a clue makes sense','〜わけだ','A noun-modifying clause plus わけだ presents a logical result or a realisation. A following ね can soften the tone.',({x,f,r,e})=>[x+'のか。|それで'+r+'わけだ','oh, so '+f+'.|That explains why '+e]);
clue('Reject a hasty inference','〜というわけではない','A plain clause plus というわけではない denies a conclusion without necessarily asserting the opposite.',({j,e,x,f})=>[j+'からといって、|'+x+'というわけではない','just because '+e+'|does not mean that '+f]);
clue('Offer a possible explanation','〜かもしれない','Use a past verb plus かもしれない to allow for a past possibility. It signals less confidence than だろう.',({j,e,x,f})=>[j+'。|もしかすると'+x+'かもしれない',e+'.|Perhaps '+f]);
clue('Summarise an implication','〜ということだ','Plain clause plus ということだ can restate an implication. つまり helps distinguish this from an indirect report.',({j,e,x,f})=>[j+'。|つまり、'+x+'ということだ',e+'.|In other words, that means '+f]);
clue('State a seemingly inescapable conclusion','〜としか思えない','Follow a quoted proposition with としか思えない when you can see no other explanation.',({j,e,x,f})=>[j+'。|どう考[かんが]えても'+x+'としか思[おも]えない',e+'.|However I look at it, I can only conclude that '+f]);
clue('Wonder aloud','〜のかな','Use のかな after a plain verb to let someone hear you thinking. It is less direct than asking them for an answer.',({j,e,x,f})=>[j+'なあ。|'+x+'のかな','hmm, '+e+'.|I wonder if '+f]);
clue('Ask for agreement informally','〜んじゃない？','A plain verb plus んじゃない with rising intonation invites agreement with your suggested explanation.',({j,e,x,f})=>[j+'よ。|ひょっとして'+x+'んじゃない？',e+'.|Don’t you think it’s possible that '+f+'?']);
clue('Recall a detail with a friend','〜んだっけ','Use a plain form before んだっけ to ask a familiar person to confirm a half-remembered detail.',({x,f})=>['ごめん、よく覚[おぼ]えていない。|'+x+'んだっけ？','sorry, I don’t remember clearly.|Was it the case that '+f+'?']);
clue('Repeat an informal report','〜って','Use って after a plain quotation in casual speech. The reporting verb can be left understood at the end.',({x,f})=>['さっき聞[き]いたんだけど、|'+x+'んだって','I just heard|that '+f]);
clue('Question the truth of a rumour','〜というのは本当ですか','A plain clause plus というのは makes the entire claim the topic. Finish with 本当ですか to check it.',({x,f})=>[x+'というのは|本当[ほんとう]ですか？','the claim that '+f+' —|is it true?']);
clue('Leave a fact unresolved','〜かどうか分からない','Use a plain past verb plus かどうか when it is unclear whether an event took place.',({j,e,x,f})=>[j+'が、|'+x+'かどうかは分[わ]からない',e+',|but we don’t know whether '+f]);
clue('Check an embedded question','〜か確かめる','A plain verb plus か can embed a yes-or-no question before a verb such as 確かめる. Omit です inside.',({j,e,x,f})=>[j+'から、|'+x+'か確[たし]かめてみよう','since '+e+',|let’s check whether '+f]);
clue('Dismiss an unsupported claim','〜とは思えない','A plain clause plus とは思えない expresses difficulty accepting a claim. The potential negative suggests an involuntary judgement.',({x,f})=>['その話[はなし]だけでは、|'+x+'とは思[おも]えない','based on that story alone,|I find it hard to believe that '+f]);
clue('Consider new information','〜とすれば','A clause plus とすれば tentatively accepts information and explores what would follow if it were true.',({x,f,r,e})=>[x+'とすれば、|'+r+'のも当然[とうぜん]だ','if it’s true that '+f+',|it makes sense that '+e]);
clue('Guess why something happened','〜のだろう','A plain verb plus のだろう offers a probable explanation. In a question it can express wondering.',({j,e,x,f})=>[j+'。|おそらく'+x+'のだろう',e+'.|The likely explanation is that '+f]);
clue('Describe the impression alone','まるで〜かのようだ','After まるで use a plain clause plus かのようだ for an impression that may differ from reality.',({j,e,x,f})=>[j+'。|まるで'+x+'かのようだ',e+'.|It is almost as if '+f]);
clue('Admit that your assumption was premature','〜と思い込んでいた','Use と after the belief followed by 思い込んでいた to describe an assumption you held without checking.',({x,f})=>[x+'と思[おも]い込[こ]んでいたが、|まだ確[たし]かめていない','I had assumed that '+f+',|but I haven’t checked yet']);

// Three short exchanges interrupt each set of contrast drills. Each pair frames one
// selected example with a question or observation and a connected follow-up.
// The four later checks stay outside all rehearsal examples.
function dialogue(topic,row,i,num){
 switch(topic){
 case 'Habits and plans': {
  const [x,e]=row;
  const you=e.replace(/\bmy\b/g,'your').replace(/\bmyself\b/g,'yourself');
  return [
   [
    ['今[いま]でも|'+x.w+'ことがありますか？','do you still|sometimes '+you+'?'],
    ['私[わたし]も一度[いちど]、|'+x.d+'みようかな','maybe I should also|try to '+e+' once']
   ],
   [
    ['私[わたし]はなかなか|'+x.w+'時間[じかん]が取[と]れないんです','I can hardly|find the time to '+e],
    ['もし私[わたし]も'+x.w+'なら、|何[なに]から始[はじ]めたらいいですか？','if I wanted to '+e+' too,|where should I start?']
   ],
   [
    ['この前[まえ]、|'+x.t+'時[とき]の話[はなし]をしてくれたよね','the other day,|you told me about a time you managed to '+you+', right?'],
    ['じゃあ、次[つぎ]に'+x.w+'時[とき]は|どんな工夫[くふう]をしたい？','so next time you '+you+',|what would you like to do differently?']
   ]
  ][i];
 }
 case 'Changing conditions': {
  const [x,e,n,f,y,g]=row;
  return [
   [
    ['もし'+x.t+'ら、|どんな影響[えいきょう]が出[で]ますか？','if '+e+',|what effect might that have?'],
    ['では、'+y.w+'案[あん]も|検討[けんとう]しておきますね','then I’ll also consider the option|of arranging for us to '+g]
   ],
   [
    ['念[ねん]のため、|'+x.w+'場合[ばあい]も考[かんが]えましょう','just in case,|let’s consider what happens if '+e+' too'],
    ['本当[ほんとう]に'+n+'なら、|早[はや]めに連絡[れんらく]をください','if '+f.replace('will miss','really will miss').replace('cannot','really cannot')+',|please let me know early']
   ],
   [
    ['前回[ぜんかい]は'+x.d+'、|大変[たいへん]でしたね','last time '+resolved[e].replace('has been ','was ').replace('have been ','were ').replace('has ','').replace('have ','').replace('is late','was late').replace('are taken','were taken').replace('run out','ran out').replace('taken the day','took the day').replace(' become ',' became ').replace(' fallen',' fell').replace(' risen',' rose').replace(' gone',' went')+',|and it was difficult, wasn’t it?'],
    ['次[つぎ]からは'+x.w+'前[まえ]に|対策[たいさく]を決[き]めておきたいですね','in future, before '+e+',|I’d like us to decide what to do in advance']
   ]
  ][i];
 }
 case 'Opinions and trade-offs': {
  const {j,e,m,n,r,b,h,k,c,d}=row;
  return [
   [
    ['この'+j+'について、|率直[そっちょく]な感想[かんそう]を聞[き]かせてください','about this '+e+',|please tell me your honest impression'],
    [m+'にも、|この'+j+'の感想[かんそう]を聞[き]きましょう','let’s also ask '+n+'|what they think of this '+e]
   ],
   [
    [m+'向[む]けの'+j+'を|一緒[いっしょ]に探[さが]しませんか？','shall we look for '+(/^[aeiou]/.test(e)?'an ':'a ')+e+' for '+n+'|together?'],
    ['では、'+h+'という指摘[してき]も|気[き]にした方[ほう]がいいでしょうか？','then the criticism that it is '+k+' —|should we take that into account too?']
   ],
   [
    ['この'+j+'が'+r+'ことは、|前[まえ]から知[し]っていました','I’ve known this '+e+' is '+b+'|for some time'],
    ['この'+j+'は'+c+'という評判[ひょうばん]は|本当[ほんとう]でしょうか？','people say this '+e+' is '+d+'.|Is that true?']
   ]
  ][i];
 }
 case 'Work and responsibility': {
  const [x,e,j,m]=row;
  return [
   [
    [j+'の件[けん]ですが、|少[すこ]しお時間[じかん]をいただけますか？','about the '+m+',|could I have a moment of your time?'],
    ['では、'+x.w+'前[まえ]に、|一度[いちど]打[う]ち合[あ]わせましょう','then before we '+e+',|let’s have a quick meeting']
   ],
   [
    ['今週[こんしゅう]は'+x.w+'人[ひと]が|足[た]りないそうですね','I hear we need more people to '+e+'|this week, is that right?'],
    ['ほかに'+x.p+'人[ひと]がいるか、|聞[き]いてみます','I’ll see if there is anyone else who can '+e+'|by asking around']
   ],
   [
    [j+'の担当者[たんとうしゃ]から|急[きゅう]に電話[でんわ]がありました','the person handling the '+m+'|called out of the blue'],
    [x.w+'時[とき]は、|この資料[しりょう]を参考[さんこう]にしてください','when you '+e+',|please refer to this material']
   ]
  ][i];
 }
 case 'Timelines and interruptions': {
  const {x,e,y,g,h,k,ing,past}=row;
  let you=e.replace(/\bmy\b/g,'your');
  let next=g.replace(/\bmy\b/g,'your');
  const before=[98,100,101,102,103,104,109,113,115,116,117,118,119,120].includes(num);
  const youPast=past.replace(/\bmy\b/g,'your');
  const we=e.replace(/\bmy\b/g,'our');
  const weNext=g.replace(/\bmy\b/g,'our');
  return [
   [
    before?['昨日[きのう]は'+x.w+'時間[じかん]が|ちゃんと取[と]れましたか？','did you find the time to '+you+'|yesterday?']:['そろそろ'+x.w+'時間[じかん]ですね。|準備[じゅんび]はどうですか？','it is nearly time to '+you+'.|How are the preparations going?'],
    before?['では、その後[あと]で|'+y.w+'余裕[よゆう]はありましたか？','well, after that|did you still have time to '+next+'?']:['では、'+y.w+'のは、|何時[なんじ]ごろになりそうですか？','then when you '+next+',|about what time will it be?']
   ],
   [
    !before?['この後[あと]で'+x.w+'予定[よてい]は|どうなっていますか？','what about your plans to '+you+'|later?']:['昨日[きのう]は、'+x.w+'予定[よてい]だったよね。|どうなったの？','you were planning to '+you+' yesterday, weren’t you?|What happened?'],
    ['同[おな]じように'+x.w+'時[とき]、|私[わたし]も時間[じかん]が気[き]になるな','when I '+e+' in a similar situation,|I worry about the time too']
   ],
   [
    before?['さっき'+x.w+'と言[い]っていましたが、|何[なに]かあったのですか？','earlier you said you were going to '+you+',|did something happen?']:[x.w+'のと'+y.w+'のと、|どちらが先[さき]ですか？','should we '+we+' or '+weNext+'|first?'],
    ['前[まえ]に私[わたし]が'+x.t+'時[とき]も、|予定[よてい]が少[すこ]し変[か]わりました','the last time I '+past+',|the plans changed a little too']
   ]
  ][i];
 }
 case 'Trends and public life': {
  const {x,y,q,r,t,u,a,b,c,d,cont}=row;
  return [
   [
    [t+'の最新[さいしん]の報告[ほうこく]には、|何[なん]と書[か]いてありますか？','in the '+u+'’s latest report,|what does it say?'],
    ['地域[ちいき]ごとに'+x.w+'理由[りゆう]は|違[ちが]うのでしょうか？','do the reasons why '+q+'|vary by region?']
   ],
   [
    ['先週[せんしゅう]、'+t+'に|今後[こんご]の予想[よそう]を聞[き]きました','last week we asked the '+u+'|about their forecast'],
    ['今後[こんご]も'+x.w+'としたら、|何[なに]を変[か]えるべきでしょうか？','if '+a+' continue '+cont+',|what should we change?']
   ],
   [
    [x.d+'いると聞[き]きましたが、|本当[ほんとう]でしょうか？','I’ve heard that '+a+' are '+cont+',|but is that true?'],
    ['では、'+y.w+'かどうかも|詳[くわ]しく調[しら]べてみましょう','then let’s investigate whether '+c+' will '+d+'|in detail too']
   ]
  ][i];
 }
 case 'Evidence and inference': {
  const {j,e,x,f,r}=row;
  return [
   [
    [j+'ね。|どうしたんだろう？',e+'.|What do you think happened?'],
    [x+'という話[はなし]は、|誰[だれ]かに確認[かくにん]した？','that story about how '+f+' —|did you check it with anyone?']
   ],
   [
    [r+'のは、|何[なに]か理由[りゆう]があるのかな？','I wonder why '+e+'.|Is there a reason?'],
    ['それなら、'+x+'かどうか、|一緒[いっしょ]に調[しら]べよう','in that case, whether '+f+'|is something we should check together']
   ],
   [
    [x+'と聞[き]いたけど、|どう思[おも]う？','I heard that '+f+',|what do you think?'],
    ['少[すく]なくとも'+r+'ことは、|私[わたし]も知[し]っていたよ','at least the fact that '+e+'|was something I knew too']
   ]
  ][i];
 }
 default: throw Error(topic)
 }
}
for(const [idx,u]of units.entries()){
 const [topic,rows]=scenes[idx];
 rows.forEach((row,i)=>{
  const [a,b]=dialogue(topic,row,i,idx+1);
  u.lines[2+i*4]=line(...a);
  u.lines[4+i*4]=line(...b);
 })
}

// Rotate environments and participants. Each variant is tied to the same
// construction and kept out of any unrelated frame.
const settings={
 1:'去年[きょねん]から;since last year;仕事[しごと]を変[か]えてから;since changing jobs;友人[ゆうじん]に勧[すす]められて;on a friend’s advice;一人暮[ひとりぐ]らしを始[はじ]めてから;since starting to live on my own',
 2:'最近[さいきん]は;lately;忘[わす]れないように;so that I don’t forget;友人[ゆうじん]に勧[すす]められて;after a friend suggested it;この春[はる]から;since this spring',
 3:'来月[らいげつ]から;starting next month;来年[らいねん]から;starting next year;生活[せいかつ]を見直[みなお]して、;after reviewing my routine,;家族[かぞく]と相談[そうだん]して、;after talking it over with my family,',
 4:'時間[じかん]がある日[ひ]は;on days when I have time;忙[いそが]しくない日[ひ]は;on days when I am not busy;余裕[よゆう]があれば、;if I have time to spare,;天気[てんき]がいい日[ひ]は;on fine days',
 5:'話[はな]し合[あ]いの結果[けっか]、;after our discussion,;家族会議[かぞくかいぎ]で、;at a family meeting,;先生[せんせい]と相談[そうだん]して、;after consulting my teacher,;来週[らいしゅう]から;from next week',
 6:'今度[こんど]は;next time;気分転換[きぶんてんかん]に;for a change of pace;明日[あした]から;starting tomorrow;時間[じかん]ができたら、;when I find time,',
 7:'前[まえ]から;for some time now;先月[せんげつ]から;since last month;だいぶ前[まえ]から;for quite a while;ここ数日[すうじつ];over the past few days',
 9:'やっと;at last;半年[はんとし]たってようやく;finally, after six months,;一人暮[ひとりぐ]らしを始[はじ]めてから、;since starting to live alone,;三回目[さんかいめ]でやっと;on the third try at last,',
 10:'あの頃[ころ]はよく;in those days;学生時代[がくせいじだい]はよく;in my student days;若[わか]い頃[ころ]はよく;when I was younger;東京[とうきょう]にいた時[とき]はよく;when I lived in Tokyo',
 11:'たまには;once in a while;時間[じかん]があれば、;if I have time,;一人[ひとり]の時[とき]は;when I’m on my own;そんな日[ひ]は;on days like that',
 12:'しばらくは;for a while;今月[こんげつ]は;this month;忙[いそが]しい日[ひ]は;on busy days;疲[つか]れている時[とき]は;when I’m tired',
 13:'引[ひ]っ越[こ]してから、;since moving house,;生活[せいかつ]が変[か]わってから、;since my routine changed,;忙[いそが]しくなって、;since I got busier,;仕事[しごと]を変[か]えてから、;since changing jobs,',
 14:'疲[つか]れた日[ひ]は、;on days when I am tired,;雨[あめ]の日[ひ]は、;on rainy days,;予定[よてい]が詰[つ]まっていたら、;if my schedule is packed,;余裕[よゆう]がなければ、;if I’m short of time,',
 15:'もっと余裕[よゆう]があれば、;if I had more time,;仕事[しごと]が落[お]ち着[つ]いたら、;once things settle down at work,;いつかは;someday;もっと自由[じゆう]になったら、;when I have more freedom,',
 16:'面倒[めんどう]でも、;even if it is a hassle,;少[すこ]し時間[じかん]がかかっても、;even if it takes a little time,;忙[いそが]しくても、;even when I am busy,;手間[てま]がかかっても、;even if it means extra work,',
 17:'春[はる]から;this spring;去年[きょねん]の秋[あき]から;last autumn;新年[しんねん]を機[き]に;at the start of the new year;生活[せいかつ]を変[か]えたくて、;wanting to change my routine,',
 18:'この先[さき]も;from here on too;来年[らいねん]も;next year too;忙[いそが]しくなっても、;even if life gets busy,;引[ひ]っ越[こ]しても、;even after moving house,',
 19:'来年[らいねん]も;next year too;できれば来月[らいげつ]も;if possible, next month too;環境[かんきょう]が変[か]わっても、;even if my circumstances change,;来週[らいしゅう]も;next week as well',
 20:'時間[じかん]が許[ゆる]す限[かぎ]り、;whenever time permits,;できる限[かぎ]り、;as far as I can,;予定[よてい]が合[あ]う限[かぎ]り、;as long as it fits my schedule,;体力[たいりょく]が続[つづ]く限[かぎ]り、;as long as I have the energy,',
 21:'休[やす]み明[あ]けに;after the holidays;来週[らいしゅう]から;starting next week;久[ひさ]しぶりに;for the first time in ages;新[あたら]しい町[まち]で;in my new town',
 22:'機会[きかい]があれば、;if I get the chance,;できれば、;if possible,;次[つぎ]の休[やす]みに;on my next break;いつかは;someday',
 23:'どんなに忙[いそが]しくても、;no matter how busy I am,;今度[こんど]こそ;this time for sure;仕事[しごと]が変[か]わっても、;even if I change jobs,;一人[ひとり]でも、;even on my own,',
 24:'来月[らいげつ]から;starting next month;この先[さき]も;in the future too;明日[あした]から;starting tomorrow;これから;from now on',
 36:'今[いま]のところ、;at present,;この調子[ちょうし]では、;at this rate,;予想[よそう]では、;according to forecasts,;前回[ぜんかい]と同[おな]じように、;as happened last time,',
 38:'係[かかり]の人[ひと]によると、;according to the attendant,;現地[げんち]の人[ひと]によると、;according to someone there,;担当者[たんとうしゃ]によると、;according to the person in charge,;最新情報[さいしんじょうほう]によると、;according to the latest update,',
 73:'お忙[いそが]しいところすみませんが、;sorry to interrupt you,;恐[おそ]れ入[い]りますが、;excuse me,;お手数[てすう]をおかけしますが、;sorry to trouble you,;急[きゅう]なお願[ねが]いで恐縮[きょうしゅく]ですが、;sorry for the short notice,',
 74:'私[わたし]の代[か]わりに;in my place,;できれば、;if possible,;明日[あした]の朝[あさ]までに;by tomorrow morning,;手[て]が空[あ]いたら、;when you are free,',
 75:'結局[けっきょく]、誰[だれ]が;in the end, who;昨日[きのう]は誰[だれ]が;yesterday, who;前回[ぜんかい]は誰[だれ]が;last time, who;今回[こんかい]は誰[だれ]が;this time, who',
 76:'今回[こんかい]は同僚[どうりょう]に;this time I got a colleague;昨日[きのう]は後輩[こうはい]に;yesterday I got a junior colleague;先週[せんしゅう]は先輩[せんぱい]に;last week I got a senior colleague;担当者[たんとうしゃ]に;I got the person in charge',
 77:'部長[ぶちょう]が自[みずか]ら;the manager personally took the trouble;先輩[せんぱい]が;my senior colleague took the trouble;先生[せんせい]がわざわざ;the instructor went out of their way;社長[しゃちょう]が直々[じきじき]に;the president personally took the trouble',
 78:'担当[たんとう]の方[かた]に;we were fortunate to have the person in charge;先生[せんせい]に;we had the instructor kindly;部長[ぶちょう]に;we were fortunate to have the department head;専門[せんもん]の方[かた]に;we had a specialist kindly',
 79:'新人[しんじん]が困[こま]っていたので、;the new recruit was struggling;後輩[こうはい]が休[やす]んだので、;my junior colleague was off work;友人[ゆうじん]が忙[いそが]しそうだったので、;my friend looked busy;同僚[どうりょう]が遅[おく]れたので、;my colleague was late',
 80:'課長[かちょう]は新人[しんじん]に;the section head made the new recruit;店長[てんちょう]は部下[ぶか]に;the shop manager made a subordinate;上司[じょうし]は私[わたし]に;my boss made me;先生[せんせい]は学生[がくせい]に;the instructor made the students',
 81:'今度[こんど]は私[わたし]に;next time, please let me;今日[きょう]だけは私[わたし]に;just for today, please let me;練習[れんしゅう]のために私[わたし]に;for practice, please let me;最後[さいご]にもう一度[いちど];one last time, please let me',
 82:'よろしければ、こちらで;if that is all right,;ご希望[きぼう]でしたら、;if you would like,;それでは、;in that case,;明日[あした]の午後[ごご]に;tomorrow afternoon,',
 83:'急[きゅう]に上司[じょうし]に;my boss suddenly made me;昨日[きのう]も課長[かちょう]に;yesterday my section head again made me;先輩[せんぱい]に一人[ひとり]で;my colleague made me single-handedly;忙[いそが]しいのに部長[ぶちょう]に;even though I was busy, the manager made me',
 84:'今朝[けさ]、;this morning;昨日[きのう]の会議[かいぎ]で、;at yesterday’s meeting;先週[せんしゅう]、;last week,;受付[うけつけ]で、;at reception,',
 85:'帰[かえ]る前[まえ]に後輩[こうはい]に;before going home, I asked a junior colleague;出張前[しゅっちょうまえ]に同僚[どうりょう]に;before my business trip, I asked a colleague;忙[いそが]しかったので友人[ゆうじん]に;as I was busy, I asked a friend;今朝[けさ]、担当者[たんとうしゃ]に;this morning, I asked the person in charge',
 86:'できれば経験者[けいけんしゃ]に;if possible, I would like someone experienced;今度[こんど]は君[きみ]に;this time, I want you;担当者[たんとうしゃ]に;I would like the person in charge;今日[きょう]は二人[ふたり]で;today I would like you both',
 87:'作業[さぎょう]を進[すす]めるには、;to move the work forward,;出発[しゅっぱつ]する前[まえ]に、;before we leave,;その前[まえ]に、;before that,;時間[じかん]を節約[せつやく]するには、;to save time,',
 88:'担当者[たんとうしゃ]がいるから、;someone is already assigned,;準備[じゅんび]は済[す]んでいるから、;we’ve already prepared,;私[わたし]がやるから、;I’ll do it,;私[わたし]が頼[たの]んでおいたから、;I’ve already asked someone,',
 89:'責任者[せきにんしゃ]が自分[じぶん]で;the person responsible should personally;今回[こんかい]は課長[かちょう]が;this time the section head should;全員[ぜんいん]で;we should all;慣[な]れた人[ひと]が;someone experienced should',
 90:'許可[きょか]もなく;without permission;一人[ひとり]だけで;on my own;こんな時間[じかん]に;at this hour;今[いま]すぐ;at such short notice',
 91:'約束[やくそく]した以上[いじょう]、;now that I have promised,;担当[たんとう]なので、;since it’s my responsibility,;頼[たの]まれたから、;since someone asked me,;皆[みな]が待[ま]っているので、;since everyone is waiting,',
 92:'今週中[こんしゅうじゅう]に;by the end of the week;明日[あした]までに;by tomorrow;月末[げつまつ]までに;by the end of the month;今日中[きょうじゅう]に;by the end of today',
 93:'あ、忘[わす]れてた。;oh, I forgot.;もうこんな時間[じかん]だ。;look at the time!;そうだった。;oh, that’s right.;あ、思[おも]い出[だ]した。;oh, I remember.',
 94:'後[あと]で慌[あわ]てないように、;to avoid rushing later,;時間[じかん]があるから、;since we’ve got time,;忙[いそが]しくなる前[まえ]に、;before things get busy,;皆[みな]がいる間[あいだ]に、;while everyone is here,',
 95:'急[いそ]いでいたので、;I was in such a hurry;疲[つか]れていたので、;I was so tired;ほかのことに気[き]を取[と]られて、;I got so distracted;あまりに忙[いそが]しくて、;I was so busy',
 96:'休憩[きゅうけい]に入[はい]る前[まえ]に、;before we take a break,;昼食前[ちゅうしょくまえ]に、;before lunch,;暗[くら]くなる前[まえ]に、;before dark,;残[のこ]りの時間[じかん]で、;in the time we have left,'
};
for(const [id,str]of Object.entries(settings)){
 const options=str.split(';');
 for(const [n,j] of [1,3,5,7,9,11,13,14,16,18].entries()){
  const offset=2+2*(n%3);
  const [w,k,e]=units[id-1].lines[j];
  units[id-1].lines[j]=[w.replace(W(options[0]),W(options[offset])),k.replace(K(options[0]),K(options[offset])),e.replace(cap(options[1]),cap(options[offset+1]))];
 }
}
export default units;
