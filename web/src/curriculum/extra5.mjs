// N5. Five short, related scenes per island and two held-out pairs.
// Japanese in the source has local readings in braces, e.g. 今{いま}.
// Each pair of arguments to line() forms an aligned listening chunk.
const units=[];
export default units;
const jp=s=>s.replace(/\{[^}]+\}/g,'');
const kana=s=>s.replace(/[一-龯々]+\{([^}]+)\}/gu,'$1');
function l(...pairs){
  const a=[], b=[];
  for(let i=0;i<pairs.length;i+=2){
    a.push(pairs[i]);
    b.push(pairs[i+1]);
  }
  let w=jp(a.join(''));
  if(!/[。？！]$/.test(w)) w+='。';
  b[0]=b[0].charAt(0).toUpperCase()+b[0].slice(1);
  if(!/[.!?]$/.test(b.at(-1))) b[b.length-1]+='.';
  return [w,a.map(kana).join('|'),b.join('|')];
}
function add(slug,name,topic,grammar,rule,prompt,f,followEn,scene){
 const lines=[];
 for(let i=0;i<7;i++){
  const part=scene(i);
  if(part.length!==3)throw Error(name);
  lines.push(...part.slice(0,i<5?3:2));
 }
 units.push({id:'n5-plus-'+slug,name,topic,grammar,rule,prompt,follow:jp(f)+'？',followKana:kana(f)+'？',followEn,lines});
}
const list=s=>s.split(';').map(row=>row.split('/'));
const names=list('山田{やまだ}/Yamada;森{もり}/Mori;林{はやし}/Hayashi;木村{きむら}/Kimura;石田{いしだ}/Ishida;中田{なかた}/Nakata;小川{おがわ}/Ogawa');
const roles=list('学生{がくせい}/a student;会社員{かいしゃいん}/an office worker;医者{いしゃ}/a doctor;店員{てんいん}/a shop assistant;料理人{りょうりにん}/a cook;看護師{かんごし}/a nurse;運転手{うんてんしゅ}/a driver');
const family=list('兄{あに}/my older brother;姉{あね}/my older sister;母{はは}/my mother;弟{おとうと}/my younger brother;父{ちち}/my father;妹{いもうと}/my younger sister;おじ/my uncle');
const countries=list('日本{にほん}/Japan/日本語{にほんご}/Japanese;韓国{かんこく}/Korea/韓国語{かんこくご}/Korean;中国{ちゅうごく}/China/中国語{ちゅうごくご}/Chinese;イギリス/the UK/英語{えいご}/English;フランス/France/フランス語{ご}/French;ドイツ/Germany/ドイツ語{ご}/German;スペイン/Spain/スペイン語{ご}/Spanish');
const iAm='私{わたし}は';

const today='今日{きょう}',tom='明日{あした}',yest='昨日{きのう}';
const person=(i)=>[names[i][0]+'さん',names[i][1]];
const next=(a,i)=>a[(i+1)%a.length];
const people='People and family',town='Life in town',food='Food and markets',plans='Making plans',life='Daily life',trip='Travelling by train',work='At work',home='At home',hike='On the trail';
add('meet','Meet the neighbours',people,'は・です','Put the person before は (pronounced wa), then a noun and です. Japanese has no separate word for “a” here.','Introduce yourself and a family member. Give each of your occupations.','お仕事{しごと}は何{なん}ですか','What do you do for work?',i=>{
 const [n,e]=names[i], [r,t]=roles[i],[f,g]=family[i];
 return [l(iAm,'I',n+'です','am '+e),l(f+'は',g,r+'です','is '+t),l(iAm,'I',next(roles,i)[0]+'です','am '+next(roles,i)[1])];
});
add('question','Find the right person',people,'ですか','Add か after です for a polite question. Keep the same word order as a statement. In a short answer leave out what is already clear.','Ask whether someone is a student, then answer with your real role.','どなたが学生{がくせい}ですか','Who is a student?',i=>{
 const [n,e]=person(i),[r,t]=roles[i];
 return [l(n+'は','is '+e,r+'ですか',t+'?'),l('この人{ひと}は','is this person',n+'ですか',e+'?'),l('はい、','yes,',n+'です','this is '+e)];
});
add('correct','Correct a mix-up',people,'じゃありません','For a polite negative, replace noun + です with noun + じゃありません. The more formal ではありません means the same thing.','Correct a mistaken name and occupation in two short exchanges.','田中{たなか}さんですか','Are you Tanaka?',i=>{
 const [n,e]=person(i),[r,t]=roles[i],[a,b]=next(roles,i);
 return [l(n+'は',e,r+'じゃありません','is not '+t),l(iAm,'I',a+'ではありません','am not '+b),l('いいえ、','no,',n+'じゃありません','that is not '+e)];
});
add('also','Things we have in common',people,'も','Replace the topic marker は with も to add another person in the same situation. In a question, も checks if the similarity holds.','Say what you and a relative have in common. Ask whether a friend does too.','ご家族{かぞく}も学生{がくせい}ですか','Is someone in your family a student too?',i=>{
 const [n,e]=person(i),[r,t]=roles[i],[a,b]=family[i];
 return [l(n+'も',e,r+'です','is also '+t),l(a+'も',b,r+'です','is also '+t),l('あなたも','are you',r+'ですか',t+' too?')];
});
add('origins','Where people come from',people,'の・から','Use a noun followed by の to specify the next noun. 国の人 refers to a person from a country. Place + から marks a starting point.','Give your country of origin, then introduce a friend from another country.','どこから来{き}ましたか','Where did you come from?',i=>{
 const [n,e]=person(i),[c,d,v,w]=countries[i];
 return [l(n+'は',e,c+'の人{ひと}です','is from '+d),l('これは','this is',c+'の地図{ちず}です','a map of '+d),l(n+'は',e,c+'から来{き}ました','came from '+d)];
});
const things=list('本{ほん}/book/五百円{ごひゃくえん}/500;傘{かさ}/umbrella/千円{せんえん}/1,000;時計{とけい}/watch/三千円{さんぜんえん}/3,000;かばん/bag/二千円{にせんえん}/2,000;ペン/pen/百円{ひゃくえん}/100;ノート/notebook/三百円{さんびゃくえん}/300;財布{さいふ}/wallet/六百円{ろっぴゃくえん}/600');
add('lost','Lost and found',town,'だれの・の','Put the owner first and の before the item. If you both know which item, leave it out after の. Ask with だれの.','Ask who owns a dropped object. Say that it belongs to a friend.','これはだれのですか','Whose is this?',i=>{
 const [n,e]=person(i),[x,y]=things[i];
 return [l('これは','this is',n+'の'+x+'です',e+'’s '+y),l('その'+x+'は','that '+y,n+'のです','is '+e+'’s'),l('あれはだれの'+x+'ですか','whose '+y+' is that over there?')];
});
add('point','At the market stall',food,'これ・それ・あれ','Use これ near you, それ near the listener and あれ away from both. These words stand alone. Ask which item with どれ.','Name something near you and ask about two things further away.','どれがいいですか','Which one would you like?',i=>{
 const [x,y,p,q]=things[i];
 return [l('これは','this one',p+'です','is '+q+' yen'),l('それは','is that',x+'ですか',/^[aeiou]/.test(y)?'an '+y+'?':'a '+y+'?'),l('あれは','does the one over there',p+'ですか','cost '+q+' yen?')];
});
add('price','Check the price',food,'この・その・あの','Use この, その or あの directly before a noun. Compare これは (this one) with この本は (this book). Ask a price with いくら.','Pick an object, ask its price, then compare two prices.','そのかばんはいくらですか','How much is that bag?',i=>{
 const [x,y,p,q]=things[i];
 return [l('この'+x+'は','this '+y,p+'です','costs '+q+' yen'),l('あの'+x+'も','does that '+y+' over there',p+'ですか','also cost '+q+' yen?'),l('その'+x+'は','that '+y+' —','いくらですか','how much is it?')];
});
const places=list('図書館{としょかん}/library;学校{がっこう}/school;駅{えき}/station;銀行{ぎんこう}/bank;公園{こうえん}/park;病院{びょういん}/hospital;郵便局{ゆうびんきょく}/post office');
add('map','Read a town map',town,'ここ・そこ・あそこ','Use ここ for here, そこ for there and あそこ for over there. Replace the missing place with どこ to ask where.','Tell a visitor where you are and point out two nearby buildings.','駅{えき}はどこですか','Where is the station?',i=>{
 const [p,q]=places[i];
 return [l('ここは','this is',p+'です','the '+q),l(p+'は','the '+q,'あそこです','is over there'),l('そこは','is that place',p+'ですか','the '+q+'?')];
});
add('locate','Find facilities',town,'に・が・あります','For a thing, start with the place + に and put が after what exists. Switch to は when a known thing is your topic. Use います for a person or animal.','Name two things near your home and ask if there is a bank nearby.','近{ちか}くに何{なに}がありますか','What is nearby?',i=>{
 const [p,q]=places[i],[x,y]=next(places,i);
 return [l('この町{まち}に','in this town',p+'があります','there is a '+q),l(x+'の近{ちか}くに','near the '+y,p+'がありますか','is there a '+q+'?'),l(p+'は','the '+q,'ここにあります','is here')];
});
add('meetup','Find your friends',town,'に・が・います','Use place + に + person + がいます to say who is there. If you want to find someone, ask their name + はどこにいますか.','Ask where someone is. Reply with a meeting place and say who else is there.','今{いま}、どこにいますか','Where are you now?',i=>{
 const [p,q]=places[i],[x,y]=person(i),[a,b]=family[i];
 return [l(p+'に'+x+'がいます',y+' is at the '+q),l(a+'は',b,p+'にいます','is at the '+q),l(x+'はどこにいますか','where is '+y+'?')];
});
const positions=list('前{まえ}/in front of;後{うし}ろ/behind;中{なか}/inside;隣{となり}/next to;右{みぎ}/to the right of;左{ひだり}/to the left of;近{ちか}く/near');
add('landmarks','Give directions',town,'場所の前・隣・中','Start with the landmark, add の and the position, then に. Put the landmark first even when English would put the position first.','Describe where a person is in relation to a building, then move the meeting point.','どこで会{あ}いましょうか','Where shall we meet?',i=>{
 const [p,q]=places[i],[x,y]=positions[i],[n,e]=person(i),at=p+'の'+x,loc=y+' the '+q;
 return [l(n+'は',e,at+'にいます','is '+loc),l(at+'に',loc,'バス停{てい}があります','there is a bus stop'),l(at+'で会{あ}いましょう','let’s meet '+loc)];
});
const days=list('月曜日{げつようび}/Monday;火曜日{かようび}/Tuesday;水曜日{すいようび}/Wednesday;木曜日{もくようび}/Thursday;金曜日{きんようび}/Friday;土曜日{どようび}/Saturday;日曜日{にちようび}/Sunday');
const events=list('試験{しけん}/exam/一月一日{いちがつついたち}/1 January;試合{しあい}/match/二月二日{にがつふつか}/2 February;旅行{りょこう}/trip/三月三日{さんがつみっか}/3 March;映画{えいが}/film/四月四日{しがつよっか}/4 April;パーティー/party/五月五日{ごがついつか}/5 May;会議{かいぎ}/meeting/七月十四日{しちがつじゅうよっか}/14 July;コンサート/concert/九月二十日{くがつはつか}/20 September');
const hours=list('七時{しちじ}/seven/八時半{はちじはん}/eight thirty;八時{はちじ}/eight/九時半{くじはん}/nine thirty;九時{くじ}/nine/十時半{じゅうじはん}/ten thirty;十時{じゅうじ}/ten/十一時半{じゅういちじはん}/eleven thirty;十一時{じゅういちじ}/eleven/十二時半{じゅうにじはん}/twelve thirty;三時{さんじ}/three/四時半{よじはん}/four thirty;四時{よじ}/four/五時半{ごじはん}/five thirty');
add('day','A week of plans',plans,'曜日・いつ','Ask when with いつ. Name the day before です or put に after a specific day before an action. 今日 and 明日 usually need no に.','Ask what day a film is on. Tell a friend two things in your diary.','次{つぎ}の休{やす}みは何曜日{なんようび}ですか','What day is your next day off?',i=>{
 const [d,e]=days[i],[x,y]=events[i];
 return [l(x+'は','the '+y,d+'です','is on '+e),l(d+'に','on '+e,x+'があります','there is '+(/^[aeiou]/.test(y)?'an ':'a ')+y),l(x+'はいつですか','when is the '+y+'?')];
});
add('dates','Save the date',plans,'月・日・何日','Read calendar dates in the order month, then day. Watch for しがつ, しちがつ and くがつ. Days 1 to 10, 14, 20 and 24 have special readings.','Say two dates aloud. Ask the date of an upcoming event.','誕生日{たんじょうび}は何月何日{なんがつなんにち}ですか','When is your birthday?',i=>{
 const [x,y,d,e]=events[i];
 return [l(x+'は','the '+y,d+'です','is on '+e),l('誕生日{たんじょうび}も','my birthday',d+'です','is also on '+e),l(x+'は何月何日{なんがつなんにち}ですか','what date is the '+y+'?')];
});
add('hour','Tell the time',plans,'時・半・に','Add 時 to the hour and 半 for another thirty minutes. Four, seven and nine o’clock are よじ, しちじ and くじ. Put に after the time of an action.','Read the clock and suggest two meeting times, one on the half hour.','何時{なんじ}に会{あ}いますか','What time will we meet?',i=>{
 const [h,t,a,b]=hours[i];
 return [l('今{いま}、','it’s now',h+'です',t+' o’clock'),l(a+'に会{あ}いますか','shall we meet at '+b+'?'),l('もう','it’s already',a+'です',b)];
});
add('span','Start and finish',plans,'から・まで','Follow the start time with から and the end time with まで. Either side can stand alone. Unlike に, まで stresses the limit of a continuing action.','Tell someone the start and end of your day. Ask when their plans finish.','仕事{しごと}は何時{なんじ}までですか','What time does your work finish?',i=>{
 const [h,t,a,b]=hours[i],[x,y]=events[i];
 return [l(x+'は','the '+y,h+'からです','starts at '+t),l(x+'は','does the '+y,a+'までですか','run until '+b+'?'),l(h+'から', 'from '+t,a+'までです','until '+b)];
});
const foods=list('りんご/apples/一{ひと}つ/one/apple;みかん/mandarins/二{ふた}つ/two/mandarin;おにぎり/rice balls/三{みっ}つ/three/rice ball;パン/bread rolls/四{よっ}つ/four/bread roll;卵{たまご}/eggs/五{いつ}つ/five/egg;ケーキ/cakes/六{むっ}つ/six/cake;トマト/tomatoes/八{やっ}つ/eight/tomato');
add('count','A shopping list',food,'を・一つ・ください','For many small things, use the general counter after を. Count ひとつ, ふたつ, みっつ, よっつ, いつつ, むっつ, ななつ, やっつ, ここのつ, とお. Ask how many with いくつ.','Ask for three apples and two other items. Change one quantity.','いくつ要{い}りますか','How many do you need?',i=>{
 const [x,y,q,e,z]=foods[i],thing=e+' '+(!i?z:y);
 return [l(x+'を'+q,thing+',','ください','please'),l(x+'が'+q+'あります',(i?'there are ':'there is ')+thing),l(x+'を'+q+'買{か}いますか','will you buy '+thing+'?')];
});
add('together','Pack a picnic',food,'と・や・など','Put と between items for a closed list. Use や and optionally など for examples from a longer list. Put the object marker only after the list.','Name all the things in your bag. Give an open-ended example of food to bring.','何{なに}を買{か}いますか','What will you buy?',i=>{
 const [x,y]=foods[i],[a,b]=next(foods,i);
 return [l(x+'と'+a+'を',y+' and '+b,'ください','please'),l('ここには','here we have',x+'や'+a+'などがあります','things like '+y+' and '+b),l('今朝{けさ}は','this morning',x+'と'+a+'を買{か}いました','I bought '+y+' and '+b)];
});
add('want','Choose something new',town,'が欲しい','Use a noun with が欲しいです for something you want. 欲しい is an い-adjective. For an action, use the verb stem plus たい instead.','Say what you want for your birthday and ask about a friend’s wish.','今{いま}、何{なに}が欲{ほ}しいですか','What do you want now?',i=>{
 const [x,y]=things[i];
 return [l(iAm,'I','新{あたら}しい'+x+'が欲{ほ}しいです','want a new '+y),l('どんな'+x+'が','what kind of '+y,'欲{ほ}しいですか','do you want?'),l('この'+x+'が', 'this '+y+' —','とても欲{ほ}しいです','I really want it')];
});
add('favourites','Ask about tastes',food,'が好き・が嫌い','Say what you like with が好きです. Turn it into a question with か. あまり好きじゃありません is gentler than 嫌いです.','Explain two food preferences. Say politely that you dislike something.','どんな食{た}べ物{もの}が好{す}きですか','What kinds of food do you like?',i=>{
 const [x,y]=foods[i],[n,e]=person(i);
 return [l(iAm,'I',x+'が好{す}きです','like '+y),l(n+'は','does '+e,x+'が嫌{きら}いですか','dislike '+y+'?'),l(x+'は',y+'?','あまり好{す}きじゃありません','I’m not very fond of them')];
});
const skills=list('料理{りょうり}/cooking;歌{うた}/singing;絵{え}/drawing;水泳{すいえい}/swimming;テニス/tennis;ダンス/dancing;ピアノ/playing the piano');
add('skills','Talk about strengths',people,'が上手・が下手','Use が上手です to praise another person and が下手です to describe a weakness. For yourself, 得意 or 苦手 can sound more natural.','Praise a friend. Describe a skill that comes easily to you and one you struggle with.','何{なに}が得意{とくい}ですか','What are you good at?',i=>{
 const [x,y]=skills[i],[n,e]=person(i);
 return [l(n+'は',e,x+'が上手{じょうず}です','is good at '+y),l(iAm,'I',x+'が下手{へた}です','am bad at '+y),l(x+'は','as for '+y,'ちょっと苦手{にがて}です','I find it a bit difficult')];
});
add('language','Languages at home',people,'が分かります','Use が with 分かります to name what you understand. 少し means a little. Pair 全然 with a negative to mean not at all.','Say how much Japanese you understand. Ask a visitor about another language.','日本語{にほんご}が分{わ}かりますか','Do you understand Japanese?',i=>{
 const [,,x,y]=countries[i],[n,e]=person(i);
 return [l(n+'は','does '+e,x+'が分{わ}かりますか','understand '+y+'?'),l(x+'が',y+'?', '少{すこ}し分{わ}かります','I understand a little'),l(x+'は',y+'?','全然{ぜんぜん}分{わ}かりません','I don’t understand it at all')];
});
const adjectives=list('山{やま}/mountain/高{たか}/high;道{みち}/road/長{なが}/long;川{かわ}/river/広{ひろ}/wide;家{いえ}/house/大{おお}き/big;店{みせ}/shop/小{ちい}さ/small;ホテル/hotel/安{やす}/cheap;橋{はし}/bridge/古{ふる}/old');
const inas=list('公園{こうえん}/park/静{しず}か/quiet;駅{えき}/station/にぎやか/lively;町{まち}/town/有名{ゆうめい}/famous;部屋{へや}/room/きれい/clean;仕事{しごと}/job/大変{たいへん}/demanding;アプリ/app/便利{べんり}/convenient;料理{りょうり}/dish/簡単{かんたん}/simple');
const article=s=>(/^[aeiou]/.test(s)?'an ':'a ')+s;
add('i','Views from the trail',hike,'い形容詞・です','For a polite description, keep final い before です. Add とても before the adjective for emphasis. A final い sound alone does not settle the group, as in きれい.','Describe what you see from a path. Ask how a second landmark compares.','どんな道{みち}ですか','What is the road like?',i=>{
 const [x,y,a,b]=adjectives[i];
 return [l('この'+x+'は','this '+y,a+'いです','is '+b),l('あの'+x+'は','that '+y+' over there','とても'+a+'いです','is very '+b),l('その'+x+'も','is that '+y,a+'いですか',b+' too?')];
});
add('i-neg','Change a first impression',hike,'〜くないです','Replace the final い with くないです for a polite negative. あまり needs a negative here. The exception いい becomes よくない.','Correct two descriptions by making the adjective negative.','あの山{やま}は高{たか}いですか','Is that mountain high?',i=>{
 const [x,y,a,b]=adjectives[i];
 return [l('この'+x+'は','this '+y,a+'くないです','is not '+b),l('あの'+x+'は','that '+y+' over there','あまり'+a+'くないです','is not very '+b),l('いいえ、','no,','そんなに'+a+'くないです','it isn’t that '+b)];
});
add('i-past','Remember a journey',trip,'〜かった・〜くなかった','Replace final い with かった for the past. Use くなかった for the negative past. Keep です for politeness, as in よかったです from いい.','Describe what a place was like yesterday. Change the adjective to its negative past.','旅行{りょこう}はどうでしたか','How was the trip?',i=>{
 const [x,y,a,b]=adjectives[i];
 return [l('あの'+x+'は','that '+y,a+'かったです','was '+b),l('その'+x+'は','wasn’t that '+y,a+'くなかったですか',b+'?'),l('思{おも}ったより'+a+'かったです','it was '+['higher','longer','wider','bigger','smaller','cheaper','older'][i]+' than I expected')];
});
add('na','Describe a neighbourhood',town,'な形容詞・です','A な-adjective ends directly in です for a polite statement. Use な only when the next word is a noun. きれい follows this pattern despite its ending.','Describe a place or situation and ask about a different one.','この町{まち}は静{しず}かですか','Is this town quiet?',i=>{
 const [x,y,a,b]=inas[i];
 return [l('この'+x+'は','this '+y,a+'です','is '+b),l('その'+x+'は','is that '+y,a+'ですか',b+'?'),l('あの'+x+'も','that other '+y,'とても'+a+'です','is very '+b+' too')];
});
add('na-neg','Set expectations',town,'〜じゃないです','For な-adjectives, add じゃないです or じゃありません to the unchanged stem. You can use では instead of じゃ in formal speech.','Tell a friend what to expect. Correct one inaccurate description.','この公園{こうえん}は静{しず}かですか','Is this park quiet?',i=>{
 const [x,y,a,b]=inas[i];
 return [l('あの'+x+'は','that '+y,a+'じゃないです','is not '+b),l('この'+x+'は','this '+y,'あまり'+a+'じゃありません','is not very '+b),l('いいえ、','no,','そんなに'+a+'ではありません','it is not that '+b)];
});
add('na-past','How was it?',town,'〜でした・〜じゃなかった','For nouns or な-adjectives, replace です with でした. For the negative past, attach じゃなかったです or じゃありませんでした.','Say what a place was like before. Say what it was not like.','ホテルはきれいでしたか','Was the hotel clean?',i=>{
 const [x,y,a,b]=inas[i];
 return [l('その'+x+'は','that '+y,a+'でした','was '+b),l('この'+x+'は','this '+y,a+'じゃなかったです','was not '+b),l('あの'+x+'は','was that other '+y,a+'でしたか',b+'?')];
});
add('modify','Which one was it?',trip,'〜い名詞・〜な名詞','Put an い-adjective directly before a noun. Put な between a な-adjective and a noun. In both cases any particle comes after the full noun phrase.','Describe one thing with an い-adjective and another with a な-adjective.','どんなホテルが好{す}きですか','What kind of hotel do you like?',i=>{
 const [x,y,a,b]=inas[i],[w,z,c,d]=adjectives[i];
 return [l('これは','this is',a+'な'+x+'です',article(b+' '+y)),l('あれは','that over there is',c+'い'+w+'です',article(d+' '+z)),l(c+'い'+w+'が',article(d+' '+z),'見{み}えます','is visible')];
});
add('compare','Compare two options',hike,'より・のほうが','Put the comparison standard before より. Mark your choice with のほうが. There is no need to change the adjective to a comparative form.','Compare two routes. Reverse your comparison with a different adjective.','どちらの道{みち}が長{なが}いですか','Which road is longer?',i=>{
 const [x,y,a]=adjectives[i], comp=['higher','longer','wider','bigger','smaller','cheaper','older'][i];
 return [l('この'+x+'は','this '+y,'あの'+x+'より'+a+'いです','is '+comp+' than that one over there'),l('こっちの'+x+'のほうが','is the '+y+' on this side',a+'いですか',comp+'?'),l('あちらのほうが','the one over there','もっと'+a+'いです','is even '+comp)];
});
add('best','Pick a favourite',food,'で・一番','Mark the set with で. Use が for the item and 一番 before the quality. Ask which is best among several options with どれ, or use 何 for an open choice.','Choose a favourite food and ask a friend about theirs.','何{なに}が一番好{いちばんす}きですか','What do you like best?',i=>{
 const [x,y]=foods[i],[n,e]=person(i);
 return [l(iAm,'I',x+'が一番好{いちばんす}きです','like '+y+' best'),l('この店{みせ}では','in this shop',x+'が一番安{いちばんやす}いです','the '+y+' are the cheapest'),l(n+'も','does '+e+' also',x+'が一番好{いちばんす}きですか','like '+y+' best?')];
});
// Verb entries keep arguments, readings, lexical class and English inflections
// together. The sound changes are derived from the dictionary ending.
const verbForms={
  'う':['い','わ','って'],'つ':['ち','た','って'],'る':['り','ら','って'],
  'む':['み','ま','んで'],'ぶ':['び','ば','んで'],'ぬ':['に','な','んで'],
  'く':['き','か','いて'],'ぐ':['ぎ','が','いで'],'す':['し','さ','して'],
  'i':['','','て'],'s':['し','し','して'],'k':['来{き}','来{こ}','来{き}て']
};
const verbs=rows=>list(rows).map(([o,stem,key,base,past,ing])=>{
 const [p,n,t]=verbForms[key];
 const f=key==='k'?'来{く}る':stem+({i:'る',s:'する'}[key]||key);
 const te=stem+t;
 return {o,p:o+stem+p,n:o+stem+n+'ない',d:o+f,t:o+te,ta:o+te.slice(0,-1)+(te.endsWith('で')?'だ':'た'),base,past,ing,f};
});
const gdA=verbs('野菜{やさい}を/買{か}/う/buy vegetables/bought vegetables/buying vegetables;バスを/待{ま}/つ/wait for the bus/waited for the bus/waiting for the bus;写真{しゃしん}を/撮{と}/る/take photos/took photos/taking photos;お皿{さら}を/洗{あら}/う/wash the dishes/washed the dishes/washing the dishes;入口{いりぐち}に/立{た}/つ/stand at the entrance/stood at the entrance/standing at the entrance;切符{きっぷ}を/取{と}/る/get a ticket/got a ticket/getting a ticket;荷物{にもつ}を/持{も}/つ/carry the luggage/carried the luggage/carrying the luggage');
const gdB=verbs('本{ほん}を/読{よ}/む/read a book/read a book/reading a book;お茶{ちゃ}を/飲{の}/む/drink tea/drank tea/drinking tea;子供{こども}と/遊{あそ}/ぶ/play with the children/played with the children/playing with the children;色{いろ}を/選{えら}/ぶ/choose a colour/chose a colour/choosing a colour;荷物{にもつ}を/運{はこ}/ぶ/move the luggage/moved the luggage/moving the luggage;友達{ともだち}を/呼{よ}/ぶ/call a friend/called a friend/calling a friend;列{れつ}に/並{なら}/ぶ/join the queue/joined the queue/joining the queue');

const gdC=verbs('手紙{てがみ}を/書{か}/く/write a letter/wrote a letter/writing a letter;海{うみ}で/泳{およ}/ぐ/swim in the sea/swam in the sea/swimming in the sea;日本語{にほんご}で/話{はな}/す/speak in Japanese/spoke in Japanese/speaking in Japanese;音楽{おんがく}を/聞{き}/く/listen to music/listened to music/listening to music;鍵{かぎ}を/探{さが}/す/look for the key/looked for the key/looking for the key;靴{くつ}を/脱{ぬ}/ぐ/take off your shoes/took off your shoes/taking off my shoes;駅{えき}まで/歩{ある}/く/walk to the station/walked to the station/walking to the station');

const ich=verbs('朝{あさ}ご飯{はん}を/食{た}べ/i/eat breakfast/ate breakfast/eating breakfast;映画{えいが}を/見{み}/i/watch a film/watched a film/watching a film;窓{まど}を/開{あ}け/i/open the window/opened the window/opening the window;ドアを/閉{し}め/i/close the door/closed the door/closing the door;教室{きょうしつ}を/出{で}/i/leave the classroom/left the classroom/leaving the classroom;電気{でんき}を/つけ/i/switch on the light/switched on the light/switching on the light;シャワーを/浴{あ}び/i/take a shower/took a shower/taking a shower');
const ir=verbs('/勉強{べんきょう}/s/study/studied/studying;学校{がっこう}に//k/come to school/came to school/coming to school;/掃除{そうじ}/s/clean up/cleaned up/cleaning up;店{みせ}に//k/come to the shop/came to the shop/coming to the shop;/散歩{さんぽ}/s/go for a walk/went for a walk/going for a walk;会社{かいしゃ}に//k/come to the office/came to the office/coming to the office;/練習{れんしゅう}/s/practise/practised/practising');
const mix=[gdB[0],ich[1],gdC[3],ir[4],gdA[3],ir[0],ich[6]];
const mixedI=[ich[0],ir[2],ich[2],ir[3],ich[5],ir[6],ich[1]];
const mixedG=[gdA[0],gdB[1],gdC[0],gdA[2],gdC[3],gdB[4],gdC[2]];
const at=list('図書館{としょかん}/the library;公園{こうえん}/the park;家{いえ}/home;駅{えき}/the station;学校{がっこう}/school;店{みせ}/the shop;川{かわ}の近{ちか}く/near the river');

const transport=list('電車{でんしゃ}/train;バス/bus;車{くるま}/car;自転車{じてんしゃ}/bicycle;タクシー/taxi;地下鉄{ちかてつ}/underground;新幹線{しんかんせん}/bullet train');
const cities=list('東京{とうきょう}/Tokyo;京都{きょうと}/Kyoto;大阪{おおさか}/Osaka;鎌倉{かまくら}/Kamakura;横浜{よこはま}/Yokohama;上野{うえの}/Ueno;長野{ながの}/Nagano');
add('travel','Cities by train',trip,'へ・に・行きます','Use へ (pronounced e) for a direction or に for a destination. 行きます is go. 来ます is come towards the speaker or a shared destination.','Tell a friend where you are going this week. Ask which city they will visit.','次{つぎ}はどこへ行{い}きますか','Where will you go next?',i=>{
 const [c,d]=cities[i],[n,e]=person(i);
 return [l(tom+'、','tomorrow,',c+'へ行{い}きます','I’m going to '+d),l(n+'は','is '+e,c+'に来{き}ますか','coming to '+d+'?'),l(c+'へ帰{かえ}ります','I’m going back to '+d)];
});
add('vehicle','Choose how to travel',trip,'乗り物で','Put で after the means of transport. For going on foot, say 歩いて行きます. Use に for the vehicle you board in 電車に乗ります.','Plan a trip using two modes of transport. Ask how a friend will get there.','何{なに}で駅{えき}まで行{い}きますか','How will you get to the station?',i=>{
 const [x,y]=transport[i],[c,d]=cities[i];
 return [l(x+'で'+c+'へ行{い}きます','I’ll go to '+d+' by '+y),l(c+'から','from '+d+',',x+'で帰{かえ}りますか','will you go home by '+y+'?'),l('ここからは','from here',x+'です','it’s by '+y)];
});
add('action-place','Where things happen',town,'場所で','Mark the setting for an activity with で. Compare 図書館で読む (read at the library) with 図書館にいる (be at the library).','Name two activities and say where you do them. Contrast that with where you are now.','いつもどこで勉強{べんきょう}しますか','Where do you usually study?',i=>{
 const [x,y]=at[i],a=[gdB[0],gdB[2],gdC[3],gdA[1],ir[0],gdA[0],gdA[2]][i],where=i===6?y:'at '+y;
 return [l(x+'で',where+',',a.p+'ます','I’ll '+a.base),l('よく','do you often',x+'で'+a.p+'ますか',a.base+' '+where+'?'),l(x+'で',where+',','少{すこ}し休{やす}みます','I’ll take a short break')];
});
add('companions','Make plans with friends',people,'人と・一人で','Put と after the person who joins you. Unlike the list marker, here it means with. Use 一人で to do something by yourself.','Tell a friend who is coming. Name an activity you enjoy doing alone.','だれと行{い}きますか','Who will you go with?',i=>{
 const [n,e]=person(i),[a,b]=family[i],[c,d]=cities[i];
 return [l(n+'と'+c+'に行{い}きます','I’ll go to '+d+' with '+e),l(a+'とご飯{はん}を食{た}べます','I’ll have a meal with '+b),l('一人{ひとり}で'+c+'まで行{い}きますか','will you go all the way to '+d+' on your own?')];
});
add('object','What do you do?',life,'を・何を','Put を (pronounced o) after the direct object. Start with 何を to ask what someone does, buys or reads. Some verbs, like go, take a destination instead.','Describe what you do with a book, some tea and a new notebook.','朝{あさ}、何{なに}をしますか','What do you do in the morning?',i=>{
 const a=[gdB[0],gdB[1],gdC[0],gdA[0],gdA[2],ich[1],gdC[3]][i];
 return [l(iAm,'I',a.p+'ます',a.base),l('これから','are you about to',a.p+'ますか',a.base+'?'),l('ときどき','sometimes',a.p+'ます','I '+a.base)];
});
function polite(group){return i=>{
 const a=group[i],[d,e]=days[i];
 return [l(d+'に','on '+e+',',a.p+'ます','I’ll '+a.base),l('いつ','when will you',a.p+'ますか',a.base+'?'),l('あとで','later,',a.p+'ます','I’ll '+a.base)];
}}
add('godan','Build polite u-verbs',life,'五段動詞＋ます','For group 1 verbs, change the final u sound to its i partner before ます. Use う→い, く→き, ぐ→ぎ, す→し, つ→ち, ぬ→に, ぶ→び, む→み, る→り. 買う becomes 買います.','Say that you will buy something and drink tea. Ask when someone will take a photo.','いつ写真{しゃしん}を撮{と}りますか','When will you take photos?',polite(mixedG));
add('ichidan','Build polite ru-verbs',life,'一段動詞＋ます','For group 2, drop る and add ます. 食べる becomes 食べます and 見る becomes 見ます. Many verbs ending in -iru or -eru belong here, but 帰る is group 1.','Choose three everyday actions. Give their dictionary forms and turn them into polite plans.','いつ映画{えいが}を見{み}ますか','When will you watch a film?',polite(ich));
add('irregular','Do and come',work,'する→します・来る→来ます','Memorise the two irregular verbs. する becomes します and くる becomes きます. Keep the same changes in compounds, as in 勉強する becoming 勉強します.','Explain when you will come to the office and when you will study.','何時{なんじ}に来{き}ますか','What time will you come?',polite(ir));
add('polite-no','Change your plans',plans,'〜ません','Replace ます with ません to make a polite negative for the present or future. A time word tells you which meaning fits.','Tell a friend what you usually avoid and what you will skip tomorrow.','明日{あした}は何{なに}をしませんか','What will you skip tomorrow?',i=>{
 const a=mix[i],[d,e]=days[i];
 return [l(today+'は','today',a.p+'ません','I won’t '+a.base),l(d+'は','on '+e+'s',a.p+'ません','I don’t '+a.base),l('家{いえ}では','at home',a.p+'ません','I don’t '+a.base)];
});
add('polite-yes-past','Yesterday’s diary',life,'〜ました','Swap ます for ました to report a finished action politely. Do not change the stem again, even for しました and 来ました.','Give three events from yesterday and say roughly when they happened.','昨日{きのう}は何{なに}をしましたか','What did you do yesterday?',i=>{
 const a=[gdA[0],ich[0],gdA[2],ir[1],gdA[1],ir[6],gdB[3]][i],[d,e]=hours[i];
 return [l(yest+'、','yesterday',a.p+'ました','I '+a.past),l(d+'に','at '+e+' o’clock,',a.p+'ましたか','did you '+a.base+'?'),l('さっき','a little while ago',a.p+'ました','I '+a.past)];
});
add('polite-no-past','What didn’t happen',life,'〜ませんでした','Use ませんでした after the stem to deny a completed action. Keep ません on its own if you mean a plan or a habit.','Tell someone two things you did not do yesterday, then one thing you did.','昨日{きのう}は勉強{べんきょう}しましたか','Did you study yesterday?',i=>{
 const a=[ir[0],gdC[3],ich[1],ir[5],gdC[1],gdB[1],ir[4]][i],[d,e]=days[i];
 return [l(yest+'は','yesterday',a.p+'ませんでした','I didn’t '+a.base),l(d+'も','on '+e+' as well,',a.p+'ませんでした','I didn’t '+a.base),l('先週{せんしゅう}は','last week',a.p+'ませんでした','I didn’t '+a.base)];
});
add('frequency','Regular routines',life,'よく・あまり〜ない','Put a frequency word before the action. よく means often, ときどき means sometimes and あまり with a negative means not very often.','Contrast a frequent habit with something you hardly ever do.','休{やす}みの日{ひ}はよく何{なに}をしますか','What do you often do on a day off?',i=>{
 const a=[gdC[1],gdC[0],gdB[0],ir[4],gdA[2],ich[1],gdB[1]][i],[n,e]=person(i);
 return [l('よく','do you often',a.p+'ますか',a.base+'?'),l(iAm,'I','あまり'+a.p+'ません','don’t '+a.base+' very often'),l(n+'は',e,'ときどき'+a.p+'ます','sometimes '+a.base.replace(/^(\w+)/,x=>x==='go'?'goes':x==='watch'?'watches':x+'s'))];
});
add('limits','Only one thing',food,'だけ・しか〜ない','Use だけ after a noun for a neutral limit. For a smaller amount than expected, しか takes a negative ending and replaces を or が.','Name something you buy exclusively. Say that only one sort of food is left.','何{なに}が残{のこ}っていますか','What is left?',i=>{
 const [x,y]=foods[i];
 return [l(x+'だけ','just '+y,'ください','please'),l('冷蔵庫{れいぞうこ}には','in the fridge',x+'しかありません','there are only '+y),l(today+'は','today',x+'だけ買{か}います','I’ll buy only '+y)];
});
const shared=[ir[4],ich[1],gdB[1],gdC[1],gdA[2],ir[0],gdC[2]];
add('invite','Invite someone out',plans,'〜ませんか','A polite negative question can invite someone to join you. Use the ます stem with ませんか and 一緒に to make the invitation clear.','Invite a friend to join you for tea. Suggest another activity on a different day.','一緒{いっしょ}に何{なに}をしましょうか','What shall we do together?',i=>{
 const a=shared[i],[d,e]=days[i];
 return [l('一緒{いっしょ}に'+a.p+'ませんか','would you like to '+a.base+' together?'),l(d+'に','on '+e+',',a.p+'ませんか','would you like to '+a.base+'?'),l('みんなで','as a group,',a.p+'ませんか','shall we '+a.base+'?')];
});
add('suggest','Agree on a plan',plans,'〜ましょう・〜ましょうか','Use the stem before ましょう to propose a shared action. Add か to ask for agreement or, with a task you can do alone, to offer help.','Accept an invitation and suggest a start time. Ask if everyone is ready.','何時{なんじ}に始{はじ}めましょうか','What time shall we start?',i=>{
 const a=shared[i],[h,t]=hours[i];
 return [l('じゃあ、','all right,',a.p+'ましょう','let’s '+a.base),l(h+'に','at '+t+' o’clock,',a.p+'ましょうか','shall we '+a.base+'?'),l('まず、','first,',a.p+'ましょう','let’s '+a.base)];
});
add('wish','A personal wish list',plans,'〜たいです','Join the ます stem to たいです to describe what you want to do. It behaves like an い-adjective, so its negative is たくないです.','Describe two things you want to do this year and one you would rather avoid.','日本{にほん}で何{なに}をしたいですか','What would you like to do in Japan?',i=>{
 const a=[gdC[1],ich[1],gdA[2],ir[4],gdC[2],gdB[1],gdB[0]][i];
 return [l('今{いま}、','right now',a.p+'たいです','I want to '+a.base),l(today+'は','today',a.p+'たくないです','I don’t want to '+a.base),l('いつ','when',a.p+'たいですか','would you like to '+a.base+'?')];
});
const purposes=list('公園{こうえん}/the park/写真{しゃしん}を撮{と}り/take photos;店{みせ}/the shop/野菜{やさい}を買{か}い/buy vegetables;図書館{としょかん}/the library/本{ほん}を借{か}り/borrow a book;駅{えき}/the station/友達{ともだち}を迎{むか}え/meet a friend;学校{がっこう}/school/日本語{にほんご}を習{なら}い/learn Japanese;川{かわ}/the river/魚{さかな}を釣{つ}り/catch fish;海{うみ}/the seaside/泳{およ}ぎ/swim');
add('purpose','An outing with a purpose',trip,'〜に行きます','Use a verb’s ます stem before に行きます to express the purpose of a journey. Add the destination with へ. Keep に for the activity.','Say where you are going and why. Ask a friend to come with you.','駅{えき}へ何{なに}をしに行{い}きますか','What are you going to the station to do?',i=>{
 const [p,q,a,b]=purposes[i];
 return [l(p+'へ','I’ll go to '+q,a+'に行{い}きます','to '+b),l('一緒{いっしょ}に','shall we go together',a+'に行{い}きませんか','to '+b+'?'),l(yest+'、','yesterday',a+'に行{い}きました','I went to '+b)];
});
add('plain','Keep a casual diary',life,'辞書形','Use the dictionary form to state a habit or plan in casual speech. For example, 読みます becomes 読む and 食べます becomes 食べる. A time expression tells the two uses apart.','Describe your routine casually. Repeat the same actions politely with ます.','明日{あした}、何{なに}する','What are you doing tomorrow?',i=>{
 const a=[gdB[0],gdC[3],ich[1],ir[4],gdA[2],ir[0],ich[6]][i],[d,e]=days[i];
 return [l(d+'は','on '+e+'s',a.d,'I '+a.base),l(tom+'は','tomorrow',a.d+'よ','I’m going to '+a.base),l('いつも','I always','朝{あさ}に'+a.d,a.base+' in the morning')];
});
add('nai-g','Say no casually',life,'五段動詞のない形','For group 1, change the final sound to its a partner and add ない. Use か, が, さ, た, な, ば, ま or ら. The exception is う, which becomes わ in 買わない.','Give the negatives of 買う, 飲む and 話す. Use two of them in casual sentences.','今日{きょう}は何{なに}を買{か}う','What will you buy today?',i=>{
 const a=[gdA[0],gdB[1],gdC[0],gdC[1],gdA[2],gdC[2],gdA[1]][i];
 return [l(today+'は','today',a.n,'I won’t '+a.base),l('もう','I won’t',a.n+'よ',a.base+' any more'),l('ふだんは','I don’t usually',a.n,a.base)];
});
add('nai-i','Turn down a plan',plans,'〜ない・しない・来ない','For group 2, take off る and add ない. Learn the irregular negatives separately. する becomes しない, 来る becomes 来ない (こない), ある becomes ない.','Say that you won’t watch a film, won’t study, and that a friend won’t come.','明日{あした}、だれが来{く}る','Who is coming tomorrow?',i=>{
 const a=[ich[0],ir[0],ir[1],ich[1],ir[4],ir[5],ich[6]][i],[n,e]=person(i);
 return [l(n+'は',e,a.n+'よ','won’t '+a.base),l(tom+'は','tomorrow',a.n,'I won’t '+a.base),l('週末{しゅうまつ}は','at weekends',a.n,'I don’t '+a.base)];
});
function teLab(set){return i=>{
 const a=set[i];
 return [l('まず、','first,',a.t+'ください','please '+a.base),l(a.t+'から、','after '+a.ing+',','少{すこ}し休{やす}みます','I’ll take a short break'),l('今{いま}、','right now,',a.t+'もいいですか','may I '+a.base+'?')];
}}
add('tte','Small っ before て',town,'う・つ・る→って','For group 1 verbs ending in う, つ or る, replace the ending with って. Hold the pause in 買って, 待って and 撮って. The same form can lead into several endings.','Give a polite shopping instruction and ask permission to take a picture.','ここで写真{しゃしん}を撮{と}ってもいいですか','May I take photos here?',teLab(gdA));
add('nde','When て becomes で',life,'ぬ・む・ぶ→んで','For ぬ, む and ぶ, replace the ending with んで. 読む becomes 読んで, 遊ぶ becomes 遊んで and 死ぬ becomes 死んで. Hold the nasal sound before で.','Ask a friend to read something, choose a colour and get in line.','何{なに}を飲{の}んでから出{で}かけますか','What will you drink before you go out?',teLab(gdB));
add('ite','Three more sound changes',life,'く→いて・ぐ→いで・す→して','Change く to いて, ぐ to いで and す to して. 聞く becomes 聞いて, 泳ぐ becomes 泳いで and 話す becomes 話して. Memorise 行く separately as 行って.','Ask someone to write, listen and speak. Form the linking form of 行く.','ここで泳{およ}いでもいいですか','May I swim here?',teLab(gdC));
add('te','The remaining te-forms',life,'る→て・して・来て','For group 2, remove る and add て. 見る becomes 見て. The irregular forms are して from する and 来て (きて) from 来る. Compare きて with the こ in 来ない.','Ask someone to open a window and come to the shop. Ask if you can watch a film.','何{なに}をしてから休{やす}みますか','What will you do before you rest?',teLab(mixedI));
const requests=verbs('名前{なまえ}を/書{か}/く/write your name/wrote your name/writing your name;ここに/座{すわ}/る/sit here/sat here/sitting here;電気{でんき}を/消{け}/す/turn off the light/turned off the light/turning off the light;地図{ちず}を/見{み}/i/look at the map/looked at the map/looking at the map;ドアを/開{あ}け/i/open the door/opened the door/opening the door;ここで/待{ま}/つ/wait here/waited here/waiting here;先生{せんせい}を/呼{よ}/ぶ/call the teacher/called the teacher/calling the teacher');
add('requests','Give clear instructions',work,'〜てください','Use the て-form plus ください when politely asking someone to act. Add お願いします for emphasis or soften the request by asking くれますか.','Ask someone to take a seat, write their name and wait a moment.','何{なに}をしましょうか','What shall I do?',i=>{
 const a=requests[i];
 return [l('では、','now,',a.t+'ください','please '+a.base),l('すみませんが、','excuse me,',a.t+'ください','please '+a.base),l('次{つぎ}に、','next,',a.t+'ください','please '+a.base)];
});
add('progressive','What’s happening now?',life,'〜ています','Put います after the て-form. With an activity this describes action in progress. With a time word like 毎日 it can describe a repeated routine.','Tell someone what you are doing now and what a friend is doing nearby.','今{いま}、何{なに}をしていますか','What are you doing now?',i=>{
 const a=[gdB[0],ir[0],gdC[3],gdA[3],ich[1],ir[2],gdB[2]][i],[n,e]=person(i);
 return [l('今{いま}、','right now',a.t+'います','I’m '+a.ing),l(n+'は','is '+e,a.t+'いますか',a.ing+'?'),l('毎日{まいにち}、','every day',a.t+'います','I '+a.base)];
});
const sequence=[
 [ich[0],ir[4]],[gdB[1],gdB[0]],[gdA[0],gdA[3]],[ir[0],ich[1]],
 [ich[2],ir[2]],[gdC[1],ich[6]],[gdA[5],gdA[1]]
];
add('sequence','Build a two-step story',life,'〜て、〜・〜てから','Connect actions with the て-form. The last verb sets the tense. Use てから to make it clear that the first step finishes before the next begins.','Give a two-step plan for tomorrow. Repeat the same sequence as yesterday’s diary.','朝{あさ}ご飯{はん}を食{た}べてから何{なに}をしますか','What do you do after breakfast?',i=>{
 const [a,b]=sequence[i];
 return [l(a.t+'、','I’ll '+a.base,b.p+'ます','and then '+b.base),l(a.t+'から、','after '+a.ing+',',b.p+'ました','I '+b.past),l(a.t+'から、','after '+a.ing+',',b.p+'ましょう','let’s '+b.base)];
});
const allowed=verbs('水{みず}を/飲{の}/む/drink water/drank water/drinking water;電話{でんわ}を//s/make a call/made a call/making a call;写真{しゃしん}を/撮{と}/る/take a photo/took a photo/taking a photo;昼{ひる}ご飯{はん}を/食{た}べ/i/eat lunch/ate lunch/eating lunch;荷物{にもつ}を/置{お}/く/leave the luggage/left the luggage/leaving the luggage;音楽{おんがく}を/聞{き}/く/listen to music/listened to music/listening to music;パソコンを/使{つか}/う/use a computer/used a computer/using a computer');
add('permission','Ask before you act',town,'〜てもいいですか','Use て or で plus もいいですか for permission. Answer with the same form ending in です to grant it. You can leave out the action in a brief reply.','Ask if you can use a computer here and whether you can make a phone call.','ここで電話{でんわ}をしてもいいですか','May I make a call here?',i=>{
 const a=allowed[i];
 return [l('ここで','here,',a.t+'もいいですか','may I '+a.base+'?'),l('あそこでは','over there',a.t+'もいいです','you may '+a.base),l('私{わたし}も','may I',a.t+'もいいですか',a.base+' too?')];
});
add('rules','Read the house rules',town,'〜てはいけません','Use the て-form plus はいけません for a firm rule or prohibition. The は is pronounced wa. For a personal request, use ないでください instead.','Tell someone two museum rules and one activity that is allowed outside.','ここでは何{なに}をしてはいけませんか','What must we avoid doing here?',i=>{
 const a=allowed[i];
 return [l('この部屋{へや}では','in this room',a.t+'はいけません','you must not '+a.base),l('授業中{じゅぎょうちゅう}は','during class',a.t+'はいけません','you must not '+a.base),l('ここでは','here,',a.t+'はいけませんか','is it forbidden to '+a.base+'?')];
});
add('dont','Polite warnings',town,'〜ないでください','Make the plain negative ending in ない first. Add でください to ask someone to refrain. Compare 写真を撮ってください and 写真を撮らないでください.','Ask someone not to take photos now and not to leave luggage here.','ここに荷物{にもつ}を置{お}いてもいいですか','Can I leave my luggage here?',i=>{
 const a=allowed[i];
 return [l('ここでは','here,',a.n+'でください','please don’t '+a.base),l('今{いま}は','for now,',a.n+'でください','please don’t '+a.base),l('すみませんが、','sorry,',a.n+'でください','please don’t '+a.base)];
});
add('past','Tell a friend what happened',life,'た形・なかった','Make the て-form, then replace final て with た or で with だ. 行く becomes 行った. For the negative past, replace ない with なかった.','Tell a friend two things you did yesterday and one thing you didn’t do. Use casual endings.','昨日{きのう}は何{なに}をした','What did you do yesterday?',i=>{
 const a=[gdA[0],gdB[0],gdC[0],gdC[1],ich[1],ir[0],ir[1]][i];
 return [l('おととい、','the day before yesterday',a.ta,'I '+a.past),l('先月{せんげつ}は','last month',a.n.slice(0,-1)+'かった','I didn’t '+a.base),l('今朝{けさ}、','this morning',a.ta+'よ','I '+a.past)];
});
add('experience','A first visit',trip,'〜たことがあります','Put ことがあります after the plain past to describe experience, without naming a specific date. Make the last part negative for something you have never done.','Ask if a friend has visited a place. Name a city you have visited and another you haven’t.','京都{きょうと}へ行{い}ったことがありますか','Have you ever been to Kyoto?',i=>{
 const [x,y]=cities[i];
 return [l(x+'に行{い}ったことがありますか','have you ever been to '+y+'?'),l(x+'に住{す}んだことがあります','I’ve lived in '+y+' before'),l('まだ','I haven’t',x+'へ行{い}ったことがありません','been to '+y+' yet')];
});
add('must','What has to be done',work,'〜なければなりません','Start with the plain negative and change ない to なければなりません for an obligation. Contrast with なくてもいいです when something is optional.','Tell someone about an errand you have to do today and another task that can wait.','今日{きょう}は何{なに}をしなければなりませんか','What do you have to do today?',i=>{
 const a=[gdA[0],gdA[3],ir[0],gdC[0],gdB[4],ir[2],gdA[5]][i];
 return [l(today+'は','today',a.n.slice(0,-1)+'ければなりません','I have to '+a.base),l(tom+'は','tomorrow',a.n.slice(0,-1)+'くてもいいです','I don’t have to '+a.base),l('今{いま}、','right now,',a.n.slice(0,-1)+'ければなりませんか','do I have to '+a.base+'?')];
});
add('order','Before and after',life,'〜前に・〜た後で','Put the dictionary form before 前に and the plain past before 後で. These choices stay the same even if you are talking about tomorrow.','Give your morning routine in two different ways, once using before and once using after.','寝{ね}る前{まえ}に何{なに}をしますか','What do you do before bed?',i=>{
 const [a,b]=sequence[i];
 return [l(b.d+'前{まえ}に、','before '+b.ing+',',a.p+'ます','I '+a.base),l(a.ta+'後{あと}で、','after '+a.ing+',',b.p+'ます','I’ll '+b.base),l(b.d+'前{まえ}に、','before '+b.ing+',',a.p+'ました','I '+a.past)];
});
const reasons=list('雨{あめ}です/it’s raining/傘{かさ}を持{も}って行{い}きます/I’ll take an umbrella/出{で}かけません/I won’t go out/家{いえ}にいましょう/let’s stay home;暑{あつ}いです/it’s hot/水{みず}を飲{の}みます/I’ll drink some water/走{はし}りません/I won’t run/少{すこ}し休{やす}みましょう/let’s rest for a bit;寒{さむ}いです/it’s cold/コートを着{き}ます/I’ll put on a coat/泳{およ}ぎません/I won’t swim/窓{まど}を閉{し}めましょう/let’s close the window;時間{じかん}がありません/there’s no time/タクシーで行{い}きます/I’ll take a taxi/店{みせ}に寄{よ}りません/I won’t stop at the shop/急{いそ}ぎましょう/let’s hurry;明日{あした}は試験{しけん}です/there’s an exam tomorrow/今晩{こんばん}は勉強{べんきょう}します/I’ll study tonight/遊{あそ}びに行{い}きません/I won’t go out for fun/早{はや}く寝{ね}ましょう/let’s go to bed early;おなかがすきました/I’m hungry/パンを買{か}います/I’ll buy some bread/もう待{ま}ちません/I won’t wait any longer/ご飯{はん}を食{た}べましょう/let’s eat;疲{つか}れました/I’m tired/バスで帰{かえ}ります/I’ll go home by bus/山{やま}に登{のぼ}りません/I won’t climb the mountain/ここで休{やす}みましょう/let’s rest here');
add('reason','Explain a change of plan',hike,'〜から','Attach から to a complete reason, then give the result. A noun needs です or だ before から. A place followed directly by から instead means from that place.','Give a reason you might change your hiking plans. Suggest a different activity.','どうして早{はや}く帰{かえ}りますか','Why are you going home early?',i=>{
 const [a,b,c,d,e,f,g,h]=reasons[i];
 return [[c,d],[e,f],[g,h]].map(([p,q])=>l(a+'から、','because '+b+',',p,q));
});
const contrasts=list('雨{あめ}です/it’s raining/散歩{さんぽ}に行{い}きます/I’ll go for a walk/試合{しあい}はあります/the match is on/寒{さむ}くないです/it’s not cold;少{すこ}し遠{とお}いです/it’s a little far/歩{ある}いて行{い}きます/I’ll go on foot/大丈夫{だいじょうぶ}です/it’s fine/行{い}きたいです/I’d like to go;高{たか}いです/it’s expensive/この時計{とけい}を買{か}います/I’ll buy this watch/とても便利{べんり}です/it’s very handy/いい品物{しなもの}です/it’s a good product;古{ふる}いです/it’s old/まだ使{つか}えます/it still works/きれいです/it’s clean/とても好{す}きです/I really like it;忙{いそが}しいです/I’m busy/手伝{てつだ}います/I’ll help/元気{げんき}です/I’m well/少{すこ}し時間{じかん}があります/I have a little time;日本語{にほんご}は難{むずか}しいです/Japanese is difficult/面白{おもしろ}いです/it’s interesting/毎日練習{まいにちれんしゅう}します/I practise every day/もっと勉強{べんきょう}したいです/I want to study more;部屋{へや}は狭{せま}いです/the room is small/明{あか}るいです/it’s bright/家賃{やちん}は安{やす}いです/the rent is low/静{しず}かです/it’s quiet');
add('contrast','See both sides',town,'〜が・〜けど','Attach が or けど to a clause to add a contrasting point. が sounds more formal. Keep です after a noun or な-adjective in these polite examples.','Give a good and a bad point about your home. Describe something difficult that you enjoy.','今{いま}の部屋{へや}はどうですか','How is your current room?',i=>{
 const [a,b,c,d,e,f,g,h]=contrasts[i];
 return [[c,d],[e,f],[g,h]].map(([p,q],j)=>l(a+(j===1?'けど、':'が、'),b+', but',p,q));
});
add('already','Check what is left to do',work,'もう・まだ〜ていません','Ask if something is done with もう and a past verb. Reply もう〜ました for already or まだ〜ていません for not yet. Use まだ〜ています for an action still underway.','Ask whether a task is finished. Reply that one is done and another is still waiting.','もう切符{きっぷ}を買{か}いましたか','Have you bought your ticket yet?',i=>{
 const a=[gdA[3],ich[0],gdA[0],ir[2],gdC[0],gdB[3],gdA[5]][i],done=a.past.replace('ate breakfast','eaten breakfast').replace('wrote a letter','written a letter').replace('chose a colour','chosen a colour');
 return [l('もう','have you',a.p+'ましたか',done+' yet?'),l('いいえ、まだ','no, I haven’t',a.t+'いません',done+' yet'),l('はい、もう','yes, I’ve already',a.p+'ました',done)];
});
// Follow-on turns for each short scene. A vertical bar in both parts links
// matching meaning groups. A sentence remains whole when word order diverges.
function turns(slug,rows,slot=2){
  const u=units.find(x=>x.id==='n5-plus-'+slug);
  if(!u||rows.length!==5)throw Error(slug);
  rows.forEach((row,i)=>{
    const [j,e]=row.split('/');
    const a=j.split('|'),b=e.split('|');
    if(a.length!==b.length)throw Error(row);
    u.lines[i*3+slot]=l(...a.flatMap((x,k)=>[x,b[k]]));
  });
}
turns('question',[
 'はい、|大学生{だいがくせい}です/yes,|a university student',
 'いいえ、|森{もり}さんはあの人{ひと}です/no,|Mori is that person over there',
 'はい、|病院{びょういん}の先生{せんせい}です/yes,|a doctor at the hospital',
 'こちらは|木村{きむら}さんの妹{いもうと}です/this is|Kimura’s younger sister',
 'ええ、|レストランの料理人{りょうりにん}です/yes,|a cook at the restaurant'
]);
turns('correct',[
 '私{わたし}は|大学{だいがく}の先生{せんせい}です/I|am a university teacher',
 '私{わたし}は|病院{びょういん}の看護師{かんごし}です/I|am a nurse at the hospital',
 '私{わたし}は|この店{みせ}の客{きゃく}です/I|am a customer at this shop',
 '私{わたし}は|ここの店長{てんちょう}です/I|am the manager here',
 '私{わたし}は|病院{びょういん}の受付{うけつけ}です/I|am the receptionist at the hospital'
]);
turns('also',[
 'あなたも|学生{がくせい}ですか/are you|a student too?',
 'お父{とう}さんも|会社員{かいしゃいん}ですか/is your father|an office worker too?',
 '父{ちち}も|同{おな}じ病院{びょういん}の医者{いしゃ}です/my father|is also a doctor at the same hospital',
 '友達{ともだち}も|その店{みせ}の店員{てんいん}です/my friend|also works at that shop',
 '私{わたし}も|ホテルの料理人{りょうりにん}です/I|am also a hotel cook'
]);
turns('origins',[
 '東京{とうきょう}は|日本{にほん}の首都{しゅと}です/Tokyo|is the capital of Japan',
 'ソウルは|韓国{かんこく}の首都{しゅと}です/Seoul|is the capital of Korea',
 'あれは|中国{ちゅうごく}の山{やま}です/that is|a mountain in China',
 'ロンドンは|イギリスの町{まち}です/London|is a city in the UK',
 'パリはフランスのどこですか/where in France is Paris?'
]);
turns('map',[
 'あそこは|大学{だいがく}の図書館{としょかん}です/that building over there|is the university library',
 'そこは|小学校{しょうがっこう}ですか/is that|a primary school?',
 'ここが|駅{えき}の入口{いりぐち}です/this is|the station entrance',
 'あそこも|銀行{ぎんこう}ですか/is that place over there|a bank too?',
 'ここは|公園{こうえん}の出口{でぐち}です/this is|the park exit'
]);
turns('locate',[
 'はい、|学校{がっこう}の隣{となり}にあります/yes,|it’s next to the school',
 'いいえ、|駅{えき}の近{ちか}くにはありません/no,|there isn’t one near the station',
 '駅{えき}は|銀行{ぎんこう}の前{まえ}にあります/the station|is in front of the bank',
 '公園{こうえん}の近{ちか}くには|郵便局{ゆうびんきょく}もあります/near the park|there is also a post office',
 '病院{びょういん}の前{まえ}に|小{ちい}さい公園{こうえん}があります/in front of the hospital|there’s a small park'
]);
turns('meetup',[
 '兄{あに}は|図書館{としょかん}の二階{にかい}にいます/my older brother|is on the second floor of the library',
 '姉{あね}は|今{いま}、教室{きょうしつ}にいます/my older sister|is in the classroom right now',
 'お母{かあ}さんはどこにいますか/where is your mother?',
 '銀行{ぎんこう}には|だれがいますか/at the bank,|who is there?',
 '祖父{そふ}も|公園{こうえん}にいます/my grandfather|is also at the park'
]);
turns('landmarks',[
 'バス停{てい}の前{まえ}で会{あ}いましょう/let’s meet in front of the bus stop',
 '学校{がっこう}の後{うし}ろには|川{かわ}もあります/behind the school|there’s also a river',
 '駅{えき}の中{なか}に|店{みせ}がありますか/inside the station,|is there a shop?',
 '銀行{ぎんこう}の隣{となり}で待{ま}ちます/I’ll wait next to the bank',
 '公園{こうえん}の左{ひだり}は何{なん}ですか/what is to the left of the park?'
]);
turns('hour',[
 'はい、|八時半{はちじはん}に駅{えき}で会{あ}いましょう/yes,|let’s meet at the station at eight thirty',
 '九時半{くじはん}は|ちょっと早{はや}いです/nine thirty|is a little early',
 'もう|十時半{じゅうじはん}です/it’s already|ten thirty',
 '十一時半{じゅういちじはん}にここに来{き}ます/I’ll be here at eleven thirty',
 '十二時半{じゅうにじはん}に|昼{ひる}ご飯{はん}を食{た}べます/at twelve thirty|I’ll have lunch'
]);
turns('span',[
 '七時{しちじ}から|八時半{はちじはん}までです/from seven|until eight thirty',
 '九時{くじ}まで|試合{しあい}を見{み}ます/until nine|I’ll watch the match',
 '九時{くじ}から|十時半{じゅうじはん}までバスに乗{の}ります/from nine|until ten thirty I’ll be on the bus',
 'いいえ、|十二時{じゅうにじ}までです/no,|it runs until twelve',
 'パーティーは|一時{いちじ}までです/the party|lasts until one'
]);
turns('count',[
 'もう一{ひと}つ|お願{ねが}いします/one more,|please',
 'このみかんを二{ふた}つ買{か}います/I’ll buy two of these mandarins',
 'おにぎりを三{みっ}つ作{つく}ります/I’ll make three rice balls',
 'パンを|いくつ買{か}いますか/how many bread rolls|will you buy?',
 '卵{たまご}が五{いつ}つ要{い}ります/we need five eggs'
]);
turns('want',[
 '日本語{にほんご}の本{ほん}が欲{ほ}しいです/I want a book in Japanese',
 '赤{あか}い傘{かさ}が欲{ほ}しいです/I want a red umbrella',
 '小{ちい}さい時計{とけい}が欲{ほ}しいです/I want a small watch',
 '軽{かる}いかばんが欲{ほ}しいです/I want a light bag',
 '黒{くろ}いペンが欲{ほ}しいです/I want a black pen'
]);
turns('favourites',[
 'りんごは|あまり好{す}きじゃありません/apples?|I’m not very fond of them',
 'いいえ、|みかんが大好{だいす}きです/no,|I love mandarins',
 'このおにぎりは好{す}きです/I like this rice ball',
 'パンは|好{す}きじゃありません/bread?|I don’t like it',
 '卵{たまご}は|ちょっと苦手{にがて}です/eggs?|I’m not keen on them'
]);
turns('skills',[
 '料理{りょうり}は|ちょっと苦手{にがて}です/as for cooking,|I find it a little difficult',
 'でも、|歌{うた}が大好{だいす}きです/but|I love singing',
 '絵{え}が上手{じょうず}な人{ひと}はだれですか/who is good at drawing?',
 '水泳{すいえい}は|父{ちち}が得意{とくい}です/as for swimming,|my father is good at it',
 'テニスよりサッカーが得意{とくい}です/I’m better at football than tennis'
]);
turns('language',[
 'でも、|漢字{かんじ}は分{わ}かりません/but|I don’t understand kanji',
 '韓国語{かんこくご}の歌{うた}も少{すこ}し分{わ}かります/I understand a little of the songs in Korean too',
 '中国語{ちゅうごくご}のニュースは|全然{ぜんぜん}分{わ}かりません/news in Chinese?|I don’t understand it at all',
 '簡単{かんたん}な英語{えいご}なら分{わ}かります/I understand simple English',
 'フランス語{ご}の映画{えいが}は|難{むずか}しいです/films in French|are difficult'
]);
turns('i',[
 '山{やま}の上{うえ}は|寒{さむ}いです/at the top of the mountain|it’s cold',
 'でも、|歩{ある}きやすいです/but|it’s easy to walk along',
 '川{かわ}の水{みず}は|冷{つめ}たいです/the river water|is cold',
 '庭{にわ}も|大{おお}きいです/the garden|is big too',
 'あの店{みせ}のパンは|おいしいです/the bread from that shop|is delicious'
]);
turns('i-neg',[
 'でも、|道{みち}は広{ひろ}くないです/but|the path isn’t wide',
 '駅{えき}から遠{とお}くないです/it isn’t far from the station',
 '川{かわ}の水{みず}は|冷{つめ}たくないです/the river water|isn’t cold',
 'この家{いえ}は|新{あたら}しくないです/this house|isn’t new',
 '店{みせ}の中{なか}は|暗{くら}くないです/inside the shop|it isn’t dark'
]);
turns('na',[
 'はい、|朝{あさ}は静{しず}かです/yes,|it’s quiet in the morning',
 '夕方{ゆうがた}は|にぎやかです/in the evening|it’s lively',
 'はい、|町{まち}のお祭{まつ}りが有名{ゆうめい}です/yes,|the town festival is famous',
 '部屋{へや}もお風呂{ふろ}も|きれいです/both the room and the bath|are clean',
 '少{すこ}し大変{たいへん}ですが、|楽{たの}しいです/it’s a little tough,|but I enjoy it'
]);
turns('na-neg',[
 '朝{あさ}も|静{しず}かじゃないです/even in the morning,|it isn’t quiet',
 '夜{よる}は|にぎやかではありません/at night|it isn’t lively',
 'この山{やま}も|有名{ゆうめい}ではありません/this mountain|isn’t famous either',
 '窓{まど}も|きれいじゃないです/the windows|aren’t clean either',
 '掃除{そうじ}は|そんなに大変{たいへん}じゃありません/cleaning up|isn’t so hard'
]);
turns('modify',[
 'あの山{やま}の下{した}に|小{ちい}さい公園{こうえん}があります/at the foot of that mountain|there’s a small park',
 '長{なが}い道{みち}の先{さき}に|にぎやかな駅{えき}があります/at the end of the long road|there is a lively station',
 '有名{ゆうめい}な町{まち}の中{なか}を|広{ひろ}い川{かわ}が流{なが}れています/through the famous town|a wide river flows',
 '大{おお}きい家{いえ}には|きれいな庭{にわ}があります/the big house|has a pretty garden',
 '小{ちい}さい店{みせ}で働{はたら}いています/I work in a small shop'
]);
turns('compare',[
 '富士山{ふじさん}のほうが|もっと高{たか}いです/Mount Fuji|is even higher',
 '川{かわ}の道{みち}より|山{やま}の道{みち}のほうが長{なが}いです/compared with the riverside path,|the mountain path is longer',
 'この川{かわ}は|駅前{えきまえ}の川{かわ}より広{ひろ}いです/this river|is wider than the one by the station',
 '隣{となり}の家{いえ}のほうが|少{すこ}し大{おお}きいです/the house next door|is a little bigger',
 '駅{えき}の店{みせ}より|ここの店{みせ}のほうが小{ちい}さいです/compared with the shop at the station,|this one is smaller'
]);
turns('best',[
 '赤{あか}いりんごが|一番甘{いちばんあま}いです/the red apples|are the sweetest',
 'このみかんが|一番大{いちばんおお}きいです/this mandarin|is the biggest',
 '魚{さかな}のおにぎりが|一番好{いちばんす}きです/the fish rice balls|are my favourite',
 'このパンが|一番柔{いちばんやわ}らかいです/this bread|is the softest',
 'どの卵{たまご}が|一番新{いちばんあたら}しいですか/which eggs|are the freshest?'
]);
turns('travel',[
 '午後{ごご}、|東京駅{とうきょうえき}に来{き}ます/this afternoon,|they’re coming to Tokyo Station',
 '来週{らいしゅう}、|京都{きょうと}へ帰{かえ}ります/next week,|they’re going back to Kyoto',
 '大阪{おおさか}には|土曜日{どようび}に来{き}ます/as for Osaka,|they’re coming on Saturday',
 '一緒{いっしょ}に|鎌倉{かまくら}の海{うみ}へ行{い}きましょう/together,|let’s go to the beach in Kamakura',
 'いいえ、|横浜{よこはま}には来{き}ません/no,|they’re not coming to Yokohama'
]);
turns('vehicle',[
 'はい、|夜{よる}の電車{でんしゃ}で帰{かえ}ります/yes,|I’ll go home on an evening train',
 '帰{かえ}りは|新幹線{しんかんせん}です/on the way back,|I’ll take the bullet train',
 '車{くるま}で|家{いえ}まで二時間{にじかん}です/by car|it’s two hours to my house',
 '今度{こんど}は|電車{でんしゃ}で帰{かえ}ります/this time|I’ll return by train',
 'ここからは|歩{ある}いて帰{かえ}ります/from here|I’ll go home on foot'
]);
turns('action-place',[
 '毎週{まいしゅう}、|図書館{としょかん}で新聞{しんぶん}を読{よ}みます/every week,|I read the newspaper at the library',
 '公園{こうえん}で|一緒{いっしょ}にサッカーをします/at the park|we play football together',
 '自分{じぶん}の部屋{へや}で|歌{うた}を聞{き}きます/in my room|I listen to songs',
 'いいえ、|学校{がっこう}の前{まえ}で待{ま}ちます/no,|I wait in front of the school',
 '学校{がっこう}で|漢字{かんじ}を練習{れんしゅう}します/at school|I practise kanji'
]);
turns('object',[
 'はい、|小説{しょうせつ}を読{よ}みます/yes,|I’ll read a novel',
 'いいえ、|水{みず}を飲{の}みます/no,|I’ll drink water',
 '友達{ともだち}に手紙{てがみ}を書{か}きます/I’ll write a letter to a friend',
 '野菜{やさい}と果物{くだもの}を買{か}います/I’ll buy vegetables and fruit',
 'この山{やま}の写真{しゃしん}を撮{と}ります/I’ll take a picture of this mountain'
]);
turns('godan',[
 '野菜{やさい}は|朝{あさ}の市場{いちば}で買{か}います/vegetables?|I buy them at the morning market',
 '朝{あさ}ご飯{はん}の後{あと}で|お茶{ちゃ}を飲{の}みます/after breakfast|I drink tea',
 '夜{よる}、|母{はは}に手紙{てがみ}を書{か}きます/in the evening,|I’ll write a letter to my mother',
 '夕方{ゆうがた}、|海{うみ}の写真{しゃしん}を撮{と}ります/at dusk,|I’ll take a picture of the sea',
 '電車{でんしゃ}の中{なか}で|音楽{おんがく}を聞{き}きます/on the train|I listen to music'
]);
turns('ichidan',[
 '八時{はちじ}に|朝{あさ}ご飯{はん}を食{た}べます/at eight|I eat breakfast',
 '今晩{こんばん}、|家族{かぞく}と映画{えいが}を見{み}ます/tonight,|I’ll watch a film with my family',
 '毎朝{まいあさ}、|窓{まど}を開{あ}けます/every morning,|I open the window',
 '今{いま}、|ドアを閉{し}めます/right now,|I’ll close the door',
 '授業{じゅぎょう}の後{あと}で|教室{きょうしつ}を出{で}ます/after class|I leave the classroom'
]);
turns('irregular',[
 '毎晩{まいばん}、|日本語{にほんご}を勉強{べんきょう}します/every evening,|I study Japanese',
 '八時{はちじ}に|学校{がっこう}に来{き}ます/at eight|I come to school',
 '土曜日{どようび}に|部屋{へや}の掃除{そうじ}をします/on Saturday|I’ll clean my room',
 '午後{ごご}、|この店{みせ}に来{き}ます/this afternoon,|I’ll come to this shop',
 '毎朝{まいあさ}、|犬{いぬ}と散歩{さんぽ}します/every morning,|I take a walk with my dog'
]);
turns('invite',[
 'いいですね、|どこを歩{ある}きますか/sounds good,|where shall we walk?',
 '火曜日{かようび}は|ちょっと忙{いそが}しいです/on Tuesday|I’m a bit busy',
 '駅前{えきまえ}の喫茶店{きっさてん}はどうですか/how about the café by the station?',
 '海{うみ}は|まだ冷{つめ}たいですよ/the sea|is still cold, you know',
 'じゃあ、|カメラを持{も}って行{い}きます/all right,|I’ll bring a camera'
]);
turns('experience',[
 '東京{とうきょう}で電車{でんしゃ}に乗{の}ったことがあります/I’ve taken a train in Tokyo',
 '京都{きょうと}のお寺{てら}を見{み}たことがあります/I’ve seen the temples in Kyoto',
 '大阪{おおさか}でたこ焼{や}きを食{た}べたことがあります/I’ve tried takoyaki in Osaka',
 '鎌倉{かまくら}の海{うみ}で泳{およ}いだことがあります/I’ve swum in the sea at Kamakura',
 '横浜{よこはま}の港{みなと}を歩{ある}いたことがあります/I’ve walked around the port of Yokohama'
]);
turns('requests',[
 'ここに|住所{じゅうしょ}も書{か}いてください/here,|please write your address too',
 'いすに座{すわ}って、|少{すこ}し待{ま}ってください/please sit on a chair|and wait a moment',
 '帰{かえ}る前{まえ}に|電気{でんき}を消{け}してください/before you leave,|please turn off the light',
 'この赤{あか}い線{せん}を見{み}てください/please look at this red line',
 'ドアを開{あ}けて、|中{なか}に入{はい}ってください/please open the door|and go inside'
]);
