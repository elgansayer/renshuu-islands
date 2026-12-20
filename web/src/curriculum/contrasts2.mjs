// New short contexts, independent of the teaching and transfer sets.
// Annotate a kanji run once so both display modes ask the same question.
const probes={};
export default probes;
function section(key,source){
 let rows=source.trim().split('\n');
 if(rows.length!==19)throw Error(key+' '+rows.length);
 rows.forEach((row,i)=>{
  const [cue,answers,english,why,...extra]=row.split('|');
  const opt=answers.split(' ');
  const sentence=cue+(/[。！？」]$/.test(cue)?'':'。');
  const written=sentence.replace(/\[([ぁ-ゖー]+)\]/gu,'');
  const kana=sentence.replace(/[一-龯々]+\[([ぁ-ゖー]+)\]/gu,'$1');
  const id='n2-plus-'+key+'-'+(i+1);
  if(probes[id]||extra.length||!english||!why||opt.length!==3||new Set(opt).size!==3||
    !opt.every(x=>/^[ぁ-ゖァ-ヶー]+$/u.test(x))||
    !/^[ぁ-ゖァ-ヶー、。？！「」＿・]+$/u.test(kana)||written.split('＿').length!==2||
    written.includes('[')||kana.split('＿').length!==2)throw Error(id+' '+row);
  probes[id]=[written,kana,english,...opt,why];
 });
}
section('entry',`
本日[ほんじつ]＿、入館料[にゅうかんりょう]は半額[はんがく]です。明日[あした]からは通常料金[つうじょうりょうきん]です|にかぎり にかぎらず にわたり|Admission is half price today only. Normal prices resume tomorrow.|に限り confines the discount to today. に限らず would include other days.
この本[ほん]は子供[こども]＿、大人[おとな]にも人気[にんき]だ|にかぎらず にかぎり にかぎる|This book is popular with adults as well as children.|にも adds a second group. に限らず opens the category beyond children.
いつもは空[す]いているのに、今日[きょう]＿満席[まんせき]だ|にかぎって にむけた をとわず|It’s usually quiet, yet today of all days every seat is taken.|に限って singles out a surprising exception to a familiar pattern.
年齢[ねんれい]＿、赤[あか]ちゃんから大人[おとな]まで入[はい]れます|をとわず をのぞき にかぎって|Anyone from babies to adults can come in, regardless of age.|を問わず removes age as a restriction. を除き would exclude a group.
雨[あめ]が降[ふ]るかどうか＿、試合[しあい]は行[おこな]います|にかかわらず にかぎり にそった|The match will go ahead whether it rains or not.|かどうかにかかわらず makes both possible weather outcomes irrelevant.
留学生[りゅうがくせい]＿、生活相談会[せいかつそうだんかい]を開[ひら]きます。留学生以外[りゅうがくせいいがい]は申[もう]し込[こ]めません|をたいしょうに にかぎらず をとわず|We will hold an advice session for international students. Other students cannot register.|を対象に names the intended participants. The next sentence confirms the restriction.
初[はじ]めて山[やま]に登[のぼ]る人[ひと]＿、易[やさ]しい言葉[ことば]で書[か]いた|むけに にかわる むけの|I wrote it in simple language for first-time hikers.|向けに modifies how the text was written for a particular readership.
駅[えき]＿、半径[はんけい]一[いち]キロの円[えん]を地図[ちず]に描[えが]いた|をちゅうしんに にかぎって をとわず|I drew a circle on the map with a radius of one kilometre centred on the station.|を中心に identifies the centre of the circle. A limit or a waiver makes no sense here.
開店[かいてん]＿、前日[ぜんじつ]に関係者[かんけいしゃ]だけを招[まね]いた|にさきだち のあとで とどうじに|Ahead of the opening, we invited only those involved on the previous day.|前日 means the day before. に先立ち places the invitation before the opening.
留学[りゅうがく]する＿、現地[げんち]の習慣[しゅうかん]を調[しら]べておいた|にあたって にかけて にともなう|In preparation for studying abroad, I looked into local customs.|A dictionary verb plus に当たって frames preparations for an important undertaking.
入国[にゅうこく]＿、旅券[りょけん]を提示[ていじ]してください|にさいして にさいしての をめぐる|Please present your passport upon entering the country.|に際して identifies the formal occasion for an action. The blank leads into a clause.
紹介会社[しょうかいがいしゃ]＿、今[いま]の仕事[しごと]を見[み]つけた|をつうじて にさきだつ にとっての|I found my current job through a recruitment agency.|を通じて marks the intermediary through which the job was found.
人数[にんずう]＿部屋[へや]を変[か]えます。十人以上[じゅうにんいじょう]なら大広間[おおひろま]です|におうじて にかかわらず をとわず|We change rooms according to group size. Ten or more use the hall.|The ten-person threshold shows the choice depends on numbers. に応じて expresses that adjustment.
出発[しゅっぱつ]できるかどうかは、明日[あした]の天気[てんき]＿|しだいだ にむけて にさきだち|Whether we can leave depends on tomorrow’s weather.|Noun plus 次第だ completes the sentence by naming a deciding factor.
結果[けっか]が分[わ]かり＿、すぐにお知[し]らせします|しだい たとたん ていらい|We will let you know as soon as we have the result.|次第 follows the verb stem 分かり for a promised next action. たとたん needs a past form.
十八歳[じゅうはっさい]＿の方[かた]が対象[たいしょう]です。十八歳[じゅうはっさい]も含[ふく]みますが、十七歳[じゅうななさい]は対象外[たいしょうがい]です|いじょう みまん いか|The minimum age is eighteen. Eighteen qualifies but seventeen does not.|以上 includes the lower endpoint. 未満 would exclude it and 以下 would also admit younger people.
参加者[さんかしゃ]は十人[じゅうにん]＿。全部[ぜんぶ]で八人[はちにん]だ|にみたない をこえる いじょうだ|There are fewer than ten participants. There are eight in total.|に満たない means falling short of a number. Eight is below ten.
入場者[にゅうじょうしゃ]一人[ひとり]＿、地図[ちず]を一枚[いちまい]ずつ配[くば]る|につき をめぐり にわたり|We give each visitor one map.|につき gives a rate per unit. 一枚ずつ confirms the one-to-one allocation.
応募[おうぼ]できるのは市内[しない]の高校生[こうこうせい]＿。該当[がいとう]しない人[ひと]は応募[おうぼ]できない|にかぎる にかぎらない をとわない|Only high school students in the city can apply. Those who do not qualify may not apply.|に限る sets a restriction at the end of a notice. に限らない would open the category.
`);
section('duty',`
署名[しょめい]した＿、契約[けいやく]を守[まも]る義務[ぎむ]がある|いじょうは ついでに にかぎる|Now that you have signed, you are obliged to honour the contract.|以上は treats signing as the basis for a duty. ついでに introduces a side activity.
試合[しあい]に出[で]る＿、最後[さいご]まで全力[ぜんりょく]で戦[たたか]いたい|からには ところだった つつも|Since I’m entering the match, I want to give it my all to the end.|からには connects a commitment to the speaker’s determination.
一度[いちど]決[き]めた＿、今[いま]さら引[ひ]き返[かえ]すわけにはいかない|うえは ついでに かわりに|Having made the decision, we cannot turn back now.|上は after a completed decision marks a firm commitment to its consequences.
一般[いっぱん]に、人[ひと]の家[いえ]に上[あ]がるときは靴[くつ]を脱[ぬ]ぐ＿|ものだ ところだった ばかりだ|Generally, one takes off one’s shoes when entering someone’s home.|Dictionary form plus ものだ states a social custom. ところだった would locate a specific moment.
親[おや]に向[む]かってそんな言葉[ことば]を使[つか]う＿。今[いま]すぐ謝[あやま]りなさい|ものではない ものだ はずだった|You should never speak to your parents like that. Apologise now.|ものではない discourages behaviour as a matter of principle. The demand for an apology confirms disapproval.
安全[あんぜん]を守[まも]るために、全員[ぜんいん]が規則[きそく]に従[したが]う＿|べきだ べきではない わけにはいかない|For everyone’s safety, we should all obey the rules.|べきだ makes a positive judgement about a duty. The safety aim rules out the negative advice.
確認[かくにん]もせずに人[ひと]を疑[うたが]う＿。まず事実[じじつ]を調[しら]べよう|べきではない べきだ ところだ|We shouldn’t suspect people without checking. Let’s find the facts first.|まず事実を調べよう supports the negative recommendation べきではない.
秘密[ひみつ]だと約束[やくそく]したから、君[きみ]にも話[はな]す＿|わけにはいかない ことにした つもりだ|I promised to keep it secret, so I can’t tell even you.|わけにはいかない expresses a moral constraint despite being physically able to speak.
気[き]が進[すす]まないが、主催者[しゅさいしゃ]なので出席[しゅっせき]し＿|ないわけにはいかない ないことにした なくてもいい|I’m reluctant, but as the organiser I have to attend.|ないわけにはいかない uses two negatives to make attendance unavoidable.
電車[でんしゃ]が全[すべ]て止[と]まり、タクシーを使[つか]わ＿|ざるをえなかった べきだった がちだった|All the trains stopped, so I had no choice but to take a taxi.|使わ is the negative stem. ざるを得なかった expresses a forced choice after events removed the alternatives.
助[たす]けを呼[よ]ぶ手段[しゅだん]もない。ただ朝[あさ]を待[ま]つ＿|よりほかない ことはない までもない|There is no way to call for help. All we can do is wait for morning.|よりほかない leaves waiting as the sole option. ことはない and までもない say an action is unnecessary.
まだ一時間[いちじかん]もあるから、そんなに急[いそ]ぐ＿|ことはない しかない べきだ|We still have a whole hour, so there’s no need to hurry like that.|ことはない reassures someone that there is no need for an action.
発音[はつおん]を良[よ]くしたいなら、毎日[まいにち]声[こえ]に出[だ]して読[よ]む＿|ことだ ことはない べきではない|If you want better pronunciation, read aloud every day.|A goal with なら and dictionary form plus ことだ gives practical advice.
荷物[にもつ]は軽[かる]い＿。重[おも]いと歩[ある]きにくいからだ|にこしたことはない にむけた にかぎらず|The lighter the luggage, the better. Heavy bags make walking difficult.|に越したことはない says the stated quality is preferable. It can follow an い-adjective directly.
私[わたし]のおすすめは一[ひと]つ。疲[つか]れた夜[よる]は早[はや]く寝[ね]る＿|にかぎる にかぎらない べきではない|I have one recommendation. On a tiring night, nothing beats going to bed early.|に限る after a verb singles out the speaker’s preferred solution.
健康[けんこう]を犠牲[ぎせい]にし＿昇進[しょうしん]したいとは思[おも]わない|てまで てばかりの かねない|I don’t want a promotion badly enough to sacrifice my health.|てまで marks a price the speaker regards as excessive. かねない would predict a possible harmful outcome.
借金[しゃっきん]をし＿、どうしても店[みせ]を守[まも]りたい|てでも つつある かけの|I’m determined to save the shop even if I have to borrow money.|てでも presents a costly action the speaker is willing to take to reach the goal.
毎回[まいかい]遅刻[ちこく]する＿、信用[しんよう]は得[え]られない|ようでは にさきだち だけの|If you’re late every time, you can’t earn people’s trust.|ようでは sets up an undesirable state that prevents a good result.
現場[げんば]を見[み]＿、原因[げんいん]は判断[はんだん]できない|ないことには るどころか てはじめて|We can’t determine the cause without seeing the site.|ないことには pairs with a negative result to establish a necessary first step.
`);
section('policy',`
土地[とち]の使[つか]い方[かた]＿、住民[じゅうみん]の意見[いけん]が真[ま]っ二[ぷた]つに分[わ]かれた|をめぐって にそった をとおした|Residents were split down the middle over how to use the land.|をめぐって introduces the issue at the centre of a dispute. The other forms would introduce a noun.
新制度[しんせいど]＿、何[なに]か質問[しつもん]はありますか|にかんして にかんする における|Do you have any questions regarding the new system?|に関して frames the topic of the following question. に関する would directly modify a noun.
これは水質[すいしつ]＿調査結果[ちょうさけっか]の一覧[いちらん]です|にかんする にかかわらず にたいして|This is a list of survey results concerning water quality.|に関する directly modifies 調査結果. に対して would introduce a target of a response.
騒音[そうおん]への苦情[くじょう]＿、市[し]は文書[ぶんしょ]で回答[かいとう]した|にたいして にとって にたいする|The city replied in writing to the noise complaints.|に対して marks what the city responds to. にとって would name a viewpoint.
この坂[さか]は車椅子[くるまいす]の利用者[りようしゃ]＿大[おお]きな障害[しょうがい]だ|にとって にむけて にともない|This slope is a major obstacle for wheelchair users.|にとって identifies whose experience makes the slope a barrier. に向けて points towards a recipient or goal.
市長[しちょう]＿、議員[ぎいん]や地元[じもと]の代表[だいひょう]も出席[しゅっせき]した|をはじめ をのぞいた にかぎった|The mayor attended, along with councillors and local representatives.|をはじめ presents the mayor as the first of several examples. も adds further participants.
住民[じゅうみん]の証言[しょうげん]＿、当時[とうじ]の町並[まちな]みを再現[さいげん]した|をもとに において をとわず|We reconstructed the streets of the time based on residents’ accounts.|をもとに names the source material used to create something. において locates an event.
審査[しんさ]は、法律[ほうりつ]＿厳正[げんせい]に行[おこな]われた|にもとづいて にもとづく にたいする|The review was conducted strictly in accordance with the law.|に基づいて modifies how the review was conducted. に基づく needs a noun to modify.
川[かわ]＿歩[ある]くと、やがて古[ふる]い橋[はし]が見[み]えてくる|にそって にそった にとって|If you walk along the river, an old bridge will come into view.|に沿って modifies the movement verb 歩く and traces the river’s course. に沿った belongs before a noun.
専門家[せんもんか]の指導[しどう]＿、学生[がくせい]が実験[じっけん]を行[おこな]った|のもとで にむけた をはじめとする|The students conducted the experiment under expert supervision.|のもとで identifies the supervision under which the work took place.
前回[ぜんかい]の失敗[しっぱい]＿、同[おな]じ失敗[しっぱい]を防[ふせ]ぐ対策[たいさく]を練[ね]った|をふまえて をさかいとする をよそに|Taking the previous failure into account, we devised steps to prevent a repeat.|を踏まえて uses past evidence to shape the next decision. をよそに would imply disregarding it.
地元[じもと]の協力[きょうりょく]＿、この祭[まつ]りは成[な]り立[た]たない|をぬきにしては にかぎらず をもとにした|This festival cannot function without local cooperation.|を抜きにしては requires a negative conclusion. The cooperation is indispensable.
砂糖[さとう]は入[い]れないでください。コーヒーは砂糖[さとう]＿お願[ねが]いします|ぬきで こみで にくわえて|Please leave out the sugar. I’d like my coffee without it.|抜きで requests omission. 込みで means the item is included.
家賃[やちん]＿、管理費[かんりひ]も毎月[まいつき]払[はら]う|にくわえて にかわって にかぎって|I pay a monthly maintenance charge in addition to rent.|も makes the charge an extra cost. に代わって would make it a replacement.
大学[だいがく]は市[し]と共同[きょうどう]で調査[ちょうさ]した。市[し]＿報告書[ほうこくしょ]も作成[さくせい]した|とともに にかぎる にたいする|The university conducted research jointly with the city. They also wrote the report together.|とともに marks a partner in joint work. The previous sentence identifies that partner.
調印式[ちょういんしき]は市役所[しやくしょ]の講堂[こうどう]＿行[おこな]われた|において における にとって|The signing ceremony took place in the city hall auditorium.|において gives the formal setting for a verb. における normally modifies a noun.
海外[かいがい]＿当社[とうしゃ]の活動[かつどう]について説明[せつめい]します|における にとって にかぎって|I’ll explain our company’s activities overseas.|における connects 海外 to the noun 活動, identifying where the activities take place.
事業[じぎょう]を始[はじ]める＿、資金[しきん]の確保[かくほ]は欠[か]かせない|うえで ところへ ことなく|Securing funds is essential when starting a business.|Dictionary form plus 上で introduces a practical consideration. A sequence would begin 始めた上で.
詳[くわ]しい説明[せつめい]を聞[き]い＿、契約[けいやく]するか決[き]めます|たうえで るうえで たうえに|I’ll decide whether to sign after hearing the detailed explanation.|聞いた上で completes the preparatory step before the decision. The dictionary form would be 聞く.
`);
section('decision',`
値段[ねだん]が高[たか]い＿、必[かなら]ずしも品質[ひんしつ]が良[よ]いわけではない|からといって にかかわる にしたがって|A high price alone doesn’t mean the quality is necessarily good.|からといって challenges a conclusion drawn from a single premise. 必ずしも and the negative ending reinforce it.
天気予報[てんきよほう]では晴[は]れだが、予報[よほう]が必[かなら]ず当[あ]たる＿|とはかぎらない にきまっている にちがいない|The forecast says clear skies, but forecasts aren’t always right.|とは限らない qualifies 必ず. Both other endings would insist the forecast is correct.
甘[あま]い物[もの]が嫌[きら]いな＿。今[いま]はおなかがいっぱいなだけだ|わけではない わけだ にすぎない|It isn’t that I dislike sweets. I’m just full right now.|The second sentence supplies the real reason. な-adjective plus わけではない rejects an explanation.
謝[あやま]ればいい＿。壊[こわ]した物[もの]も弁償[べんしょう]すべきだ|というものではない というものだ にちがいない|An apology alone is not enough. You should also pay for what you broke.|ばいいというものではない rejects an overly simple solution. Compensation is also required.
一人[ひとり]に全部[ぜんぶ]任[まか]せるなんて、あまりに無責任[むせきにん]＿。許[ゆる]せない|というものだ とはいえない ではない|Leaving everything to one person is downright irresponsible. I can’t accept it.|というものだ delivers an emphatic judgement. 許せない confirms the criticism.
締切[しめきり]まであと五分[ごふん]だ。今[いま]は雑談[ざつだん]＿|どころではない にかぎる のおかげだ|The deadline is five minutes away. This is no time for small talk.|どころではない excludes an activity because the situation is urgent.
給料[きゅうりょう]は増[ふ]える＿、逆[ぎゃく]に減[へ]ってしまった|どころか ばかりか とともに|Far from going up, my salary actually fell.|逆に signals the opposite of the expected outcome. ばかりか would add a further fact in the same direction.
この機械[きかい]は音[おと]が静[しず]かな＿、電気代[でんきだい]も安[やす]い|ばかりか たびに ところで|This machine is quiet and also cheap to run.|ばかりか after a な-adjective adds another benefit, marked by も. たびに would imply a repeated event.
被害[ひがい]は沿岸部[えんがんぶ]＿、内陸部[ないりくぶ]にも広[ひろ]がった|のみならず にかぎり にとって|The damage extended inland as well as along the coast.|のみならず adds a second area. に限り would restrict the damage to the coast.
この辞書[じしょ]は学生[がくせい]＿、教師[きょうし]にも役立[やくだ]つ|はもとより にかぎって にかぎる|The dictionary is useful to teachers as well as, of course, students.|はもとより treats the first group as expected and adds the second with にも.
味[あじ]＿、見[み]た目[め]だけは立派[りっぱ]だ。まだ食[た]べていない|はともかく にくわえて はもとより|Leaving the taste aside, it certainly looks impressive. I haven’t eaten it yet.|はともかく postpones a judgement about flavour. The writer can assess only the appearance.
行[い]けるかどうか＿、とりあえず日程[にってい]を教[おし]えてください|はべつとして にかぎって にともなう|Whether I can go is a separate matter. Please tell me the dates for now.|は別として sets aside the open question before making a request.
冗談[じょうだん]＿、そろそろ真面目[まじめ]な話[はなし]に戻[もど]ろう|はさておき にくわえて をはじめ|Joking aside, let’s get back to the serious discussion.|はさておき marks a change of subject. The speaker puts jokes aside.
断[ことわ]る＿、せめて理由[りゆう]は伝[つた]えるべきだ|にしても たびの にさきだつ|Even if you turn it down, you should at least explain why.|Dictionary form plus にしても concedes the refusal and sets a minimum duty with せめて.
仮[かり]に宝[たから]くじが当[あ]たった＿、今[いま]の仕事[しごと]は続[つづ]ける|としても にさきだち をきっかけに|Even if I won the lottery, I’d keep my present job.|仮に marks a hypothetical case. としても leaves the decision unchanged even then.
賛成[さんせい]にしろ反対[はんたい]＿、理由[りゆう]を聞[き]かせてほしい|にしろ だけは によって|Whether you agree or disagree, I’d like to hear your reasons.|Repeat にしろ after both alternatives to show the request holds either way.
だれが代表[だいひょう]になる＿、規則[きそく]は同[おな]じだ|にせよ にかぎった ついでに|Whoever becomes the representative, the rules stay the same.|A question word plus にせよ leaves the person unspecified and the conclusion unchanged.
連絡先[れんらくさき]を知[し]らないので、連絡[れんらく]のし＿|ようがない つつある がちだ|I have no contact details, so there’s no way to get in touch.|しようがない expresses a lack of means. 連絡のしよう is the means of contacting someone.
二度[にど]とあんな店[みせ]に行[い]く＿。もう絶対[ぜったい]に行[い]かない|ものか つもりだ にちがいない|As if I’d ever go to that shop again! I’m absolutely never going back.|ものか makes a forceful rhetorical rejection. The following negative confirms it.
`);
section('trends',`
山[やま]を登[のぼ]る＿、空気[くうき]が少[すこ]しずつ薄[うす]くなった|につれて にさきだつ やいなや|As we climbed the mountain, the air gradually became thinner.|につれて links two gradual changes. や否や would signal a sudden event.
日[ひ]が暮[く]れる＿、気温[きおん]も徐々[じょじょ]に下[さ]がった|にしたがって にそった にかかわる|As evening fell, the temperature gradually dropped too.|にしたがって after a change verb links a gradual parallel development. 徐々に is a useful clue.
人口[じんこう]の増加[ぞうか]＿、水[みず]の使用量[しようりょう]も増[ふ]えた|にともなって にともなう における|Water consumption rose alongside population growth.|に伴って links a cause or accompanying change to a clause. に伴う would modify a noun.
駅[えき]の移転[いてん]＿費用[ひよう]の内訳[うちわけ]です|にともなう にともなって をとわず|This is the breakdown of the costs associated with moving the station.|に伴う modifies 費用 directly. A form ending in て would need a following action.
年[とし]を重[かさ]ねる＿、故郷[ふるさと]への思[おも]いも強[つよ]くなった|とともに をはじめ とたんに|As I grew older, my feelings for my hometown grew stronger.|とともに pairs two developments. とたんに requires a past form and describes a sudden change.
生徒[せいと]一人一人[ひとりひとり]の力[ちから]＿教材[きょうざい]が必要[ひつよう]だ|におうじた におうじると にかわって|We need teaching materials suited to each pupil’s ability.|に応じた directly modifies the teaching materials. に代わって would indicate replacement.
都心[としん]では人口[じんこう]が増[ふ]える＿、山村[さんそん]では減[へ]り続[つづ]けている|いっぽうで いっぽうだ ばかりだ|While the city centre gains residents, mountain villages keep losing them.|一方で connects contrasting trends. 一方だ describes a single continuing trend and finishes a sentence.
予想[よそう]＿、最下位[さいかい]と見[み]られた選手[せんしゅ]が優勝[ゆうしょう]した|にはんして どおりに にそって|Contrary to expectations, the athlete tipped to finish last won.|に反して marks a result opposite to the prediction. どおりに would confirm it.
規則[きそく]＿行為[こうい]は禁止[きんし]されています|にはんする にはんしたら にはんしつつ|Actions that violate the rules are prohibited.|に反する qualifies 行為 as a violation. A conditional form would require a separate resulting clause.
昨年[さくねん]＿、今年[ことし]の収穫量[しゅうかくりょう]は二割[にわり]多[おお]い|にくらべて にかぎり をめぐる|This year’s harvest is twenty per cent larger than last year’s.|に比べて marks the baseline for the quantified comparison.
会議[かいぎ]は三日間[みっかかん]＿行[おこな]われた|にわたって にわたる をつうじた|The meeting ran over three days.|にわたって adverbially marks the full span of an event. にわたる would modify a noun.
この島[しま]は一年[いちねん]＿暖[あたた]かく、冬[ふゆ]も泳[およ]げる|をとおして をきっかけに にかけた|The island is warm throughout the year and you can swim even in winter.|を通して stresses continuity across the whole year. The reference to winter confirms it.
かつての工場街[こうじょうがい]が今[いま]、住宅地[じゅうたくち]に変[か]わり＿|つつある たばかりだ ところだ|The former industrial district is now gradually turning into a residential area.|The stem 変わり takes つつある for change in progress. たばかり would need 変わった.
対策[たいさく]を取[と]らないまま、赤字[あかじ]は増[ふ]える＿。一度[いちど]も減[へ]っていない|いっぽうだ ところだった わけではない|Without corrective action, the deficit just keeps growing. It hasn’t fallen once.|A change verb plus 一方だ indicates an uninterrupted trend in one direction.
話[はな]し合[あ]っても溝[みぞ]は埋[う]まらず、深[ふか]まる＿|ばかりだ どころではない はずがない|Even after discussions the rift hasn’t closed. It just keeps deepening.|Dictionary form plus ばかりだ emphasises a continuing, unwelcome trend.
友人[ゆうじん]の誘[さそ]い＿、初[はじ]めて登山[とざん]に興味[きょうみ]を持[も]った|をきっかけに にくらべて をめぐる|A friend’s invitation first sparked my interest in climbing.|をきっかけに marks what triggered a new interest. 初めて points to the beginning.
大事故[だいじこ]＿、国[くに]は安全基準[あんぜんきじゅん]を見直[みなお]した|をけいきに にわたる をはじめとした|The major accident prompted a national review of safety standards.|を契機に is a formal way to identify a turning point that triggered a change.
過去[かこ]の記録[きろく]＿、今年[ことし]も豊作[ほうさく]になりそうだ|からみると をめぐる にさきだつ|Judging from past records, we’re likely to have a good harvest this year too.|から見ると gives the evidence for an inference. そうだ presents the expectation.
成功[せいこう]の理由[りゆう]はただ一[ひと]つ。全員[ぜんいん]の努力[どりょく]＿|にほかならない にかぎらない によると|There is a single reason for our success. It is none other than everyone’s hard work.|にほかならない emphatically identifies the reason. に限らない would leave room for others.
`);
section('risk',`
大雨[おおあめ]で川[かわ]が氾濫[はんらん]する＿。直[ただ]ちに避難[ひなん]してください|おそれがある はずがない ことはない|The river may overflow because of the heavy rain. Please evacuate immediately.|おそれがある warns of a possible harmful outcome. The instruction to evacuate confirms the risk.
このままでは重大[じゅうだい]な事故[じこ]につながり＿。今[いま]すぐ作業[さぎょう]を止[と]めよう|かねない かねる うちに|This could lead to a serious accident. Let’s stop work at once.|かねない marks an undesirable possibility. かねる would mean being unable or unwilling to do something.
守秘義務[しゅひぎむ]があるため、その質問[しつもん]にはお答[こた]えし＿|かねます かねません つつあります|I’m afraid confidentiality prevents me from answering that question.|しかねます is a restrained refusal. しかねません would describe the unwelcome possibility of answering.
確率[かくりつ]は低[ひく]いが、再発[さいはつ]し＿。万一[まんいち]に備[そな]えよう|ないともかぎらない ないにきまっている ないにちがいない|It’s unlikely, but a recurrence can’t be ruled out. Let’s be prepared.|ないとも限らない uses a double negative to leave a small possibility open.
資料[しりょう]が少[すく]なく、本人[ほんにん]の筆跡[ひっせき]だ＿。まだ断定[だんてい]はできない|とはいいきれない とだんげんできる とわかった|With so little evidence, we can’t say for sure that it’s their handwriting. It’s still inconclusive.|とは言い切れない withholds certainty. The speaker explicitly cannot draw a firm conclusion.
春[はる]になった＿、山頂[さんちょう]にはまだ雪[ゆき]が残[のこ]っている|とはいえ からこそ かぎりでは|Although spring has come, there’s still snow at the summit.|とはいえ concedes a fact before limiting what follows from it. からこそ would make spring the very cause.
免許[めんきょ]を取[と]った＿、一度[いちど]も運転[うんてん]していない|ものの からには ばかりに|Although I got my licence, I haven’t driven even once.|ものの introduces an unexpected contrast. ばかりに would blame the licence for the outcome.
休館日[きゅうかんび]である＿、入口[いりぐち]には長[なが]い列[れつ]ができていた|にもかかわらず にそって をきっかけとする|Despite the museum being closed that day, a long queue had formed at the entrance.|にもかかわらず follows the formal clause ending in である and marks the contradiction.
この説明書[せつめいしょ]は冒頭[ぼうとう]の一文[いちぶん]＿意味[いみ]が分[わ]からない。後[あと]はなおさらだ|からして にさきだって をとおした|I can’t make sense of even the first sentence of these instructions, let alone the rest.|からして singles out the opening sentence as a telling example of a wider problem.
足跡[あしあと]の大[おお]きさ＿、かなり大[おお]きな動物[どうぶつ]らしい|からすると をめぐる にかわる|Judging by the size of the tracks, it seems to be quite a large animal.|からすると identifies the evidence used to reach a tentative conclusion.
部屋[へや]に明[あ]かりがついている。だれかいる＿。絶対[ぜったい]にそうだ|にちがいない はずがない わけがない|The lights are on. Someone must be in there. I’m certain of it.|に違いない expresses confident positive inference. The other two endings deny the possibility.
私[わたし]がここに署名[しょめい]しました。この署名[しょめい]は私[わたし]のもの＿|にそういありません ではありません ではないはずです|I signed here. I confirm this is my signature.|に相違ありません formally confirms identity. The opening statement identifies the speaker as the person who signed.
まだ計画[けいかく]の段階[だんかい]＿。実施[じっし]は決[き]まっていない|にすぎない にかぎらない にわたっている|It’s still only at the planning stage. Implementation hasn’t been decided.|にすぎない limits the status to a preliminary stage. に限らない would suggest something beyond it.
駅員[えきいん]の話[はなし]によると、運転[うんてん]は昼[ひる]に再開[さいかい]する＿|ということだ ことにした ことはない|According to the station staff, services will resume at noon.|によると identifies an outside source. ということだ relays the report instead of making a personal decision.
先方[せんぽう]から、会議[かいぎ]には少[すこ]し遅[おく]れる＿。伝言[でんごん]をお預[あず]かりしました|とのことです つもりです ところです|The other party says they’ll be a little late to the meeting. I took the message.|とのことです politely passes on someone else’s words. つもりです would give the speaker’s intention.
町[まち]のうわさでは、駅前[えきまえ]に映画館[えいがかん]ができる＿。本当[ほんとう]ですか|とか ところだった ことにした|I hear there’s going to be a cinema by the station. Is that true?|とか at the end of a report marks unconfirmed news. The speaker asks for confirmation.
雪[ゆき]は夜[よる]までやむ＿。今夜[こんや]も降[ふ]り続[つづ]くと予想[よそう]される|まい にきまっている はずだ|The snow probably won’t stop before evening. It is expected to continue tonight.|やむまい predicts that it will not stop. The other endings predict the opposite.
小[ちい]さな不注意[ふちゅうい]でも事故[じこ]は起[お]こり＿。可能性[かのうせい]はある|うる えない かねる|Even a small lapse can cause an accident. It is possible.|起こり得る expresses possibility in principle. 得ない denies it.
同[おな]じ人[ひと]が同時[どうじ]に東京[とうきょう]とパリにいるなど、あり＿。物理的[ぶつりてき]に不可能[ふかのう]だ|えない うる かねない|One person cannot be in Tokyo and Paris at once. It’s physically impossible.|あり得ない denies possibility. あり得る and ありかねない both allow the outcome.
`);
section('sequence',`
窓[まど]を開[あ]け＿、急[きゅう]に鳥[とり]が飛[と]び込[こ]んできた|たとたんに ていらい るたびの|The instant I opened the window, a bird suddenly flew in.|たとたんに links a completed action to a sudden unexpected event. て以来 would suggest a longer time span.
赤[あか]ちゃんは泣[な]いた＿、もう笑[わら]っている|かとおもうと にさきだって ことなく|One moment the baby is crying and the next it’s already smiling.|かと思うと follows a past form to present a surprisingly quick shift.
バスが着[つ]いた＿、客[きゃく]を乗[の]せずにすぐ出[で]てしまった|かとおもったら しだい にさきだち|The bus had barely arrived when it left again without picking up passengers.|かと思ったら highlights the unexpected speed of the second event. 次第 would need the verb stem.
席[せき]に着[つ]いたか着[つ]か＿、料理[りょうり]が運[はこ]ばれてきた|ないかのうちに ないことには ないものなら|I had barely sat down when the food arrived.|たか followed by the same verb in ないかのうちに puts the two events almost simultaneously.
電話[でんわ]が鳴[な]ったとき、私[わたし]はちょうど家[いえ]に帰[かえ]った＿|ところだった ところに ついでに|When the phone rang, I had just got home.|A completed verb plus ところだった marks what had just happened. ところに requires another event to follow.
係員[かかりいん]に尋[たず]ね＿、落[お]とし物[もの]はすでに届[とど]いていた|たところ るついでに るにあたって|When I asked the attendant, it turned out the lost item had already been handed in.|たところ introduces a discovery made after an actual inquiry. The other choices look ahead to a future inquiry.
まだ慣[な]れないのも当然[とうぜん]だ。先週[せんしゅう]引[ひ]っ越[こ]してき＿だから|たばかり ていらい つつある|Of course I’m not used to it yet. I only moved here last week.|来たばかり treats last week’s move as recent. ところ would usually refer to the immediate moment.
東京[とうきょう]を離[はな]れ＿、一度[いちど]も彼[かれ]に会[あ]っていない|ていらい るまえに たとたんに|I haven’t seen him once since leaving Tokyo.|て以来 opens an interval continuing to the present. 一度も and the negative refer to that whole interval.
予約[よやく]を済[す]ませ＿、座席[ざせき]は選[えら]べません。先[さき]に予約[よやく]してください|てからでないと たあとで ているあいだに|You can’t choose a seat until you’ve made a booking. Please book first.|てからでないと with a negative result sets the required first step.
子供[こども]が生[う]まれ＿、毎朝[まいあさ]五時[ごじ]に起[お]きている|てからというもの たとたんに かけの|Ever since my child was born, I’ve been getting up at five every morning.|てからというもの introduces a lasting change in routine. 毎朝 rules out a single sudden event.
機内[きない]に荷物[にもつ]を持[も]ち込[こ]む＿、大[おお]きさをご確認[かくにん]ください|さいに さいの たところ|Please check the size of your luggage when bringing it on board.|際に introduces an action on a formal occasion. 際の would modify a noun.
この歌[うた]を聞[き]く＿、必[かなら]ず高校時代[こうこうじだい]を思[おも]い出[だ]す|たびに きり たとたんに|Every time I hear this song, it brings back memories of high school.|Dictionary form plus たびに marks a repeated trigger. 必ず confirms the recurring association.
買[か]い物[もの]に行[い]く＿、近[ちか]くのポストにこの手紙[てがみ]も出[だ]してくれない？|ついでに かわりに ところだった|While you’re out shopping, could you also post this letter nearby?|ついでに adds a small errand to another trip. も indicates both actions will happen.
以前[いぜん]そちらへ伺[うかが]った＿、お母様[かあさま]にもお会[あ]いしました|おりに おりの しだい|On an earlier visit to your home, I met your mother too.|折に politely recalls an occasion. 折の would need a following noun.
自分[じぶん]で教[おし]え＿、先生[せんせい]の苦労[くろう]が分[わ]かった。それまで知[し]らなかった|てはじめて るまえに るにさきだち|Only after doing some teaching myself did I understand a teacher’s hardships. I hadn’t known before.|て初めて marks the first realisation after an experience. それまで知らなかった rules out any earlier awareness.
夕食[ゆうしょく]を終[お]えた＿、ちょうど客[きゃく]が訪[たず]ねてきた|ところに ところを ところの|Just as we finished dinner, a visitor arrived.|ところに places the arrival at that precise moment. ところを is used when the scene is the object of observation.
こっそり部屋[へや]を出[で]た＿、先生[せんせい]に見[み]られた|ところを ところの にさきだって|My teacher caught me slipping out of the room.|ところを makes the departure the scene witnessed. 見られた identifies the observer.
兄[あに]は釣[つ]りに出[で]かけた＿、夜[よる]になっても戻[もど]らない|きり たびに ところの|My older brother went fishing and still hasn’t come back, even though it’s night.|Past form plus きり leaves the first action as the last event. The negative describes what still hasn’t happened.
駅[えき]を出[で]＿、ほんの数秒[すうびょう]で海[うみ]が見[み]えた|てすぐ ていらい るたびの|I saw the sea within seconds of leaving the station.|てすぐ fits a very short interval after one action. て以来 would introduce a lasting state.
`);
section('craft',`
練習[れんしゅう]すればする＿、指[ゆび]がなめらかに動[うご]くようになった|ほど まで ついでに|The more I practised, the more smoothly my fingers moved.|Repeat the verb after ば and add ほど to express a proportional change.
私[わたし]には、絵[え]を描[か]くこと＿楽[たの]しいことはほかにない|ほど にかぎり をとわず|For me, nothing else is as enjoyable as drawing.|ほど with ほかにない sets drawing above all alternatives.
嫌[きら]いな曲[きょく]を弾[ひ]く＿、演奏会[えんそうかい]に出[で]ないほうがましだ|くらいなら たびに かぎりでは|I’d sooner skip the concert than play a piece I dislike.|くらいなら pairs with ほうがましだ to prefer even an unattractive alternative.
さすが元選手[もとせんしゅ]＿、泳[およ]ぎ方[かた]が美[うつく]しい|だけあって にしては のわりに|As you’d expect of a former competitor, their swimming technique is beautiful.|さすが shows that the praise matches expectations. にしては and のわりに introduce a surprising contrast.
期待[きたい]が大[おお]きかった＿、落選[らくせん]の知[し]らせは一層[いっそう]つらかった|だけに にもかかわらず たびに|My hopes had been so high that the news of rejection hurt all the more.|だけに identifies the reason that intensifies a feeling. 一層 shows that high hopes heightened the pain.
難曲[なんきょく]も楽[らく]に弾[ひ]ける。毎朝[まいあさ]三時間[さんじかん]も練習[れんしゅう]した＿|だけのことはある にもかかわらず にかかわらず|I can even play difficult pieces with ease. Those three hours of practice every morning truly paid off.|だけのことはある ends a positive assessment of effort. The other forms need a following contrast.
この靴[くつ]は値段[ねだん]の＿、驚[おどろ]くほど丈夫[じょうぶ]だ。とても安[やす]かったのに|わりに おかげで はじめに|These shoes are surprisingly durable for the price, even though they were very cheap.|Noun plus のわりに expresses a mismatch with expectations. おかげで would credit the price as a cause.
初[はじ]めて作[つく]った＿、ずいぶん立派[りっぱ]な作品[さくひん]だ|にしては しだい にとって|For a first attempt, this is an impressive piece.|にしては gives a surprising assessment against a standard. にとって would require a viewpoint holder.
包丁[ほうちょう]さばき＿、彼[かれ]の右[みぎ]に出[で]る者[もの]はいない|にかけては にかわって における|When it comes to knife skills, no one surpasses him.|にかけては singles out an area of excellence. 右に出る者はいない is an emphatic compliment.
一人[ひとり]の親[おや]＿、子供[こども]の希望[きぼう]を尊重[そんちょう]したい|としては にむけて にかぎって|As a parent, I want to respect my child’s wishes.|としては gives the role from which the speaker expresses a personal view.
彼女[かのじょ]は俳優[はいゆう]だけでなく、監督[かんとく]＿活躍[かつやく]している|としても にとっても にたいしても|She is active as a director as well as an actor.|Noun plus としても adds a second capacity. にとっても would introduce an affected party.
この大会[たいかい]には、国籍[こくせき]＿、どの国[くに]の選手[せんしゅ]でも参加[さんか]できる|をとわず にかぎり をのぞいて|Athletes from any country can take part in this competition, regardless of nationality.|どの国の選手でも confirms that を問わず removes nationality restrictions.
本番[ほんばん]で緊張[きんちょう]するのは初心者[しょしんしゃ]＿。プロも緊張[きんちょう]する|にかぎったことではない にかぎる だけだ|Nerves during a performance aren’t confined to beginners. Professionals get nervous too.|に限ったことではない denies exclusivity. プロも supplies a counterexample.
一人[ひとり]では優勝[ゆうしょう]できなかった。仲間[なかま]の協力[きょうりょく]＿勝利[しょうり]だ|あっての をよそに のかわりに|I couldn’t have won alone. This victory depended on my teammates’ cooperation.|あっての joins two nouns and credits an indispensable condition for success.
音楽[おんがく]＿、言葉[ことば]の通[つう]じない人[ひと]とも交流[こうりゅう]できた|をつうじて にとって における|Through music I connected with people who didn’t share my language.|を通じて marks a medium of communication. The wording identifies music as the bridge.
観客[かんきゃく]からの再演[さいえん]の要望[ようぼう]＿、もう一度同[いちどおな]じ曲[きょく]を演奏[えんそう]した|にこたえて にはんして をよそに|Responding to the audience’s request for an encore, we played the piece again.|に応えて fulfils a request. 反して or よそに would conflict with granting the encore.
一枚[いちまい]の写真[しゃしん]＿、野鳥[やちょう]の観察[かんさつ]を始[はじ]めた|をきっかけとして にわたって にともなう|One photograph prompted me to start observing wild birds.|をきっかけとして identifies the trigger for beginning a new activity.
実際[じっさい]に舞台[ぶたい]に立[た]っ＿、観客[かんきゃく]の力[ちから]が分[わ]かる。見[み]るだけでは分[わ]からない|てこそ たところで てもなお|Only by actually standing on stage can you understand an audience’s power. Watching alone won’t do.|てこそ stresses that the experience is essential. たところで usually dismisses an action as ineffective.
歌[うた]にしても踊[おど]り＿、基礎練習[きそれんしゅう]は欠[か]かせない|にしても にかぎって のみで|Whether you sing or dance, basic practice is essential.|Repeat にしても after both examples. The same principle applies to them both.
`);
section('reflection',`
子供[こども]の頃[ころ]は、夏[なつ]になるとよく川[かわ]で泳[およ]いだ＿。懐[なつ]かしい|ものだ ところだ ばかりだ|As a child I often used to swim in the river in summer. Those were the days.|The past form with ものだ looks back fondly on a repeated experience. よく and 懐かしい support that reading.
一日[いちにち]だけ過去[かこ]に戻[もど]れる＿、祖父[そふ]ともう一度話[いちどはな]したい|ものなら からには たとたんに|If only I could go back in time for a day, I would love to talk to my grandfather again.|A potential verb plus ものなら imagines a difficult or impossible wish. からには would take it as given.
ここで秘密[ひみつ]を漏[も]らそう＿、全員[ぜんいん]の信用[しんよう]を失[うしな]うだろう|ものなら ものだから たところで|If I were to disclose the secret here, I’d lose everyone’s trust.|A volitional form plus ものなら warns of a severe consequence. 漏らそう is the volitional form.
初[はじ]めての道[みち]だった＿、迷[まよ]ってしまいました。遅[おく]れてすみません|ものですから にもかかわらず ついでに|I got lost because I’d never been on this road before. I’m sorry I’m late.|ものですから is the polite version of ものだから. The apology frames the sentence as an explanation.
住所[じゅうしょ]を一文字[ひともじ]間違[まちが]えた＿、大切[たいせつ]な手紙[てがみ]が届[とど]かなかった|ばかりに おかげで ものの|Just because I got one character of the address wrong, an important letter never arrived.|ばかりに blames a small cause for an unfortunate outcome. おかげで normally credits a positive result.
発表[はっぴょう]の前[まえ]、緊張[きんちょう]の＿、自分[じぶん]の名前[なまえ]まで忘[わす]れた|あまり ついでに とおりに|Before my presentation I was so nervous that I even forgot my own name.|Noun plus のあまり shows an excessive feeling leading to an involuntary result.
何時間[なんじかん]も言[い]い争[あらそ]った＿、結局[けっきょく]二人[ふたり]は別[わか]れた|あげく にさきだって にあたって|After hours of arguing, the two finally broke up.|あげく follows a prolonged, difficult process that ends badly. 結局 highlights the result.
何年[なんねん]も研究[けんきゅう]を重[かさ]ねた＿、ついに新薬[しんやく]の開発[かいはつ]に成功[せいこう]した|すえに ばかりに ところの|After years of research, the team finally succeeded in developing a new medicine.|末に marks the eventual outcome of prolonged effort. ばかりに would describe a regrettable result.
無理[むり]だと分[わ]かり＿、挑戦[ちょうせん]をやめなかった|つつも たものの ていらい|Even knowing it was impossible, I kept trying.|つつも attaches to the stem 分かり and contrasts knowledge with action. The past form would be 分かった.
不安[ふあん]を感[かん]じ＿、私[わたし]は笑顔[えがお]で舞台[ぶたい]に立[た]った。怖[こわ]かったが、顔[かお]には出[だ]さなかった|ながらも るどころか たばかりに|Despite feeling anxious, I went on stage with a smile. I was scared but didn’t show it.|ながらも joins simultaneous, contrasting states with the same subject. るどころか would deny the anxiety.
昔[むかし]の写真[しゃしん]を見[み]ると、笑[わら]わ＿。どうしても笑[わら]ってしまう|ずにはいられない なくてもいい ないでいられる|Whenever I look at old photos, I can’t help laughing. I always end up laughing.|笑わ plus ずにはいられない expresses an irresistible impulse. The last sentence says it cannot be controlled.
泣[な]いている子[こ]を見[み]ると、声[こえ]をかけ＿。必[かなら]ず話[はな]しかけてしまう|ないではいられない ないでいられる なくてもかまわない|When I see a child crying, I can’t help saying something. I always end up speaking to them.|ないではいられない expresses an impulse too strong to resist. ないでいられる says the opposite.
昨夜[さくや]は一睡[いっすい]もできず、今[いま]は眠[ねむ]く＿。目[め]を開[あ]けていられない|てたまらない てもいい てはならない|I didn’t sleep at all last night and now I’m unbearably sleepy. I can’t keep my eyes open.|The く form of an adjective plus てたまらない gives an intense bodily sensation.
一人暮[ひとりぐ]らしの母[はは]が心配[しんぱい]＿。何[なに]をしても気[き]になる|でならない であってはならない でなくていい|I can’t help worrying about my mother who lives alone. Whatever I do, she’s on my mind.|A な-adjective takes でならない for an uncontrollable feeling. であってはならない would express prohibition.
試験[しけん]の結果[けっか]が気[き]になっ＿。何度[なんど]も画面[がめん]を見[み]てしまう|てしょうがない てはいけない てもかまわない|I’m so anxious about the exam result that I keep checking the screen.|てしょうがない expresses an overwhelming feeling. The repeated checking is evidence of that anxiety.
鍵[かぎ]をなくして、家[いえ]に入[はい]ろう＿入[はい]れない|にも とする ものだから|I’ve lost my key. Even though I want to get inside, I can’t.|Volitional 入ろう plus にも leads into a negative potential form. Losing the key blocks the intention.
彼[かれ]は一度[いちど]も休[やす]む＿、最後[さいご]まで走[はし]り続[つづ]けた|ことなく たびに にさきだち|He kept running to the end without stopping once.|ことなく means without doing something. 一度も rules out repeated breaks.
驚[おどろ]いた＿、百年前[ひゃくねんまえ]の手紙[てがみ]が机[つくえ]の中[なか]から出[で]てきた|ことに からには ついでに|To my surprise, a hundred-year-old letter turned up inside the desk.|驚いたことに gives an emotional reaction before stating the surprising discovery.
時間[じかん]に正確[せいかく]な彼[かれ]の＿、もう駅[えき]に着[つ]いているだろう|ことだから ついでに かわりに|Knowing how punctual he is, he’s probably at the station already.|Person plus のことだから uses a known trait to justify a prediction. だろう marks the inference.
`);
section('office',`
申込書[もうしこみしょ]にご記入[きにゅう]＿。記入後[きにゅうご]は受付[うけつけ]にお出[だ]しください|ねがいます いたしました もうしあげました|Please fill out the application form. Hand it to reception when it’s complete.|ご plus a verbal noun and 願います requests an action. The other endings would report the writer’s own past action.
恐[おそ]れ入[い]りますが、もう少[すこ]しゆっくり話[はな]して＿か。お願[ねが]いします|いただけません おりません くださった|Excuse me, could you speak a little more slowly, please?|ていただけませんか asks someone politely to do you a favour. The request concerns what happens next.
お手数[てすう]ですが、金曜日[きんようび]までに返送[へんそう]していただけると＿|さいわいです わけです かねます|I would appreciate it if you could return it by Friday.|いただけると幸いです is a courteous closing for a request. 幸い describes gratitude for the requested action.
私[わたし]は先生[せんせい]に推薦状[すいせんじょう]を書[か]いて＿。ありがたいことです|いただきました くださいました さしあげました|My teacher kindly wrote me a letter of recommendation. I’m grateful.|先生に identifies the person providing the service. ていただく presents it from the receiver’s perspective.
先生[せんせい]が私[わたし]のために推薦状[すいせんじょう]を書[か]いて＿|くださいました いただきました さしあげました|My teacher kindly wrote a reference for me.|先生が makes the teacher the subject. てくださる honours the person doing something for the speaker.
先生[せんせい]は今[いま]も大学[だいがく]で教[おし]えて＿か|いらっしゃいます ぞんじます うかがいます|Are you still teaching at the university, Professor?|ていらっしゃいます is the respectful counterpart of ています for another person’s ongoing work.
先生[せんせい]、私[わたし]の作品[さくひん]はもう＿か|ごらんになりました はいけんしました ぞんじあげました|Professor, have you seen my work yet?|ご覧になる honours the teacher’s act of looking. 拝見する would humbly describe the speaker’s own action.
先生[せんせい]、お送[おく]りいただいた原稿[げんこう]を私[わたし]も＿|はいけんしました ごらんになりました おめしになりました|Professor, I too have read the manuscript you sent.|拝見しました describes my own act of looking humbly. ご覧になる would elevate the subject.
私[わたし]からも一言[ひとこと]ご挨拶[あいさつ]したいと＿|ぞんじます ごぞんじです いらっしゃいます|I would also like to say a few words of greeting.|たいと存じます is a formal, humble expression of my own wish. ご存知です honours another person’s knowledge.
日程[にってい]について、私[わたし]から部長[ぶちょう]に直接[ちょくせつ]＿。部長[ぶちょう]が答[こた]えてくださいました|うかがいました おっしゃいました いらっしゃいました|I asked the department head directly about the schedule. They kindly replied.|伺いました is a humble way to say I asked. The reply confirms an enquiry.
皆様[みなさま]のご協力[きょうりょく]に、心[こころ]よりお礼[れい]＿|もうしあげます おっしゃいます ごらんになります|Please accept my heartfelt thanks for everyone’s cooperation.|お礼申し上げます is a humble formal expression of thanks directed to the recipients.
詳[くわ]しい資料[しりょう]は、私[わたし]が本日中[ほんじつちゅう]に送付[そうふ]＿|いたします なさいます いらっしゃいます|I’ll send the detailed materials by the end of today.|私が marks the speaker as acting. いたします lowers the speaker’s action, while なさいます honours another person.
ご許可[きょか]を得[え]ましたので、私[わたし]が写真[しゃしん]を掲載[けいさい]＿|させていただきます してくださいます なさいます|Now that I have your permission, I’ll publish the photo.|させていただきます suits a beneficial action the speaker is permitted to take. The other choices honour the recipient’s action.
社長[しゃちょう]は何時[なんじ]にお帰[かえ]り＿か|になります いたします もうしあげます|What time will the company president leave?|お plus the stem 帰り and になる shows respect for the person leaving. いたす is humble.
弊社[へいしゃ]では現在[げんざい]、原因[げんいん]を調[しら]べて＿|おります いらっしゃいます くださいます|Our company is currently investigating the cause.|ております is the polite, modest ongoing form for the speaker’s organisation. いらっしゃる honours others.
請求額[せいきゅうがく]に誤[あやま]りがあり、ご連絡[れんらく]した＿|しだいです しだいで ところに|There was an error in the amount billed, which is why I contacted you.|A past verb plus 次第です formally explains what led to the action. An immediate future response would use a verb stem.
来月[らいげつ]の予定[よてい]＿、次[つぎ]のとおりご案内[あんない]いたします|につきまして における にともなう|With regard to next month’s plans, here are the details.|につきまして is a formal topic marker. The two attributive endings would directly describe a noun.
説明会[せつめいかい]は本社[ほんしゃ]の会議室[かいぎしつ]＿開催[かいさい]いたします|にて にとって にさきだって|We’ll hold the briefing in the head office meeting room.|にて is a formal alternative to で for a venue. に先立って refers to a prior occasion.
皆様[みなさま]にぜひ会場[かいじょう]で実物[じつぶつ]を見[み]て＿と考[かんが]えております|いただきたい くださりたい さしあげたい|We would very much like you all to see the actual item at the venue.|皆様に identifies the people whose action we hope for. ていただきたい expresses that wish politely.
`);
section('editing',`
机[つくえ]に書[か]き＿手紙[てがみ]がある。まだ一行[いちぎょう]しか書[か]いていない|かけの きった ぬいた|There’s an unfinished letter on the desk. I’ve only written one line.|The stem 書き plus かけの modifies an unfinished object. きった would indicate completion.
危[あや]うく大事[だいじ]な原稿[げんこう]を捨[す]て＿が、直前[ちょくぜん]に気[き]づいてやめた|かけた きった なおした|I nearly threw away an important manuscript, but I noticed just in time and stopped.|かけた with 危うく indicates a near miss. The action was stopped before completion.
朝[あさ]から窓[まど]を開[あ]け＿にして、閉[し]めるのを忘[わす]れていた|っぱなし かける ぬいた|I’d left the window open since morning and forgotten to shut it.|Stem plus っぱなしにする leaves a state unchanged, often through carelessness.
長[なが]い小説[しょうせつ]を一晩[ひとばん]で最後[さいご]まで読[よ]み＿。一[いち]ページも残[のこ]っていない|きった かけた きれなかった|I finished the entire long novel in one night. There isn’t a page left.|読み切った signals full completion. 最後まで and no pages left exclude an incomplete reading.
質問[しつもん]が多[おお]すぎて、一時間[いちじかん]では全部[ぜんぶ]に答[こた]え＿。まだ半分[はんぶん]残[のこ]った|きれなかった きった ぬいた|There were too many questions to answer in an hour. Half remained.|きれなかった expresses insufficient time or capacity to complete all of an action.
何度[なんど]も転[ころ]んだが、途中[とちゅう]で諦[あきら]めず最後[さいご]まで走[はし]り＿|ぬいた かけた きれなかった|I fell many times but persevered and ran all the way to the finish.|抜く highlights perseverance through difficulty. The runner did reach the end.
数字[すうじ]を間違[まちが]えたので、最初[さいしょ]の表[ひょう]を消[け]して一[いち]から作[つく]り＿|なおした がちだった っぱなしだ|I got the figures wrong, so I deleted the first table and remade it from scratch.|直す attached to the stem repeats the task to correct an error. 一から means from scratch.
忙[いそが]しい時期[じき]は何度[なんど]も昼食[ちゅうしょく]を抜[ぬ]いてしまう。特[とく]に月末[げつまつ]は抜[ぬ]き＿|がちだ きった なおした|I often skip lunch at busy times. I’m especially prone to it at the end of the month.|がちだ describes a recurring, often undesirable tendency. 何度も signals repetition.
最近[さいきん]は少[すこ]し寝不足[ねぶそく]＿だ。いつもより三十分[さんじゅっぷん]ほど睡眠時間[すいみんじかん]が短[みじか]い|ぎみ だらけ ばかりに|Lately I’ve been a little short of sleep. I’m sleeping about thirty minutes less than usual.|気味 after a noun indicates a slight condition. だらけ suggests being covered or filled with something.
同[おな]じ内容[ないよう]でも言[い]い方[かた]＿、丁寧[ていねい]にも失礼[しつれい]にも聞[き]こえる|しだいで にかかわらず をとわず|Depending on how you say it, the same message can sound polite or rude.|次第で makes wording the deciding variable. The other two choices make wording irrelevant.
ほかには何[なに]も要[い]らない。この番号[ばんごう]＿分[わ]かれば、予約[よやく]を確認[かくにん]できる|さえ しか ばかりで|Nothing else is needed. As long as I know this number I can confirm the booking.|さえ plus a conditional singles out the one sufficient requirement. しか needs a negative predicate.
忙[いそが]しすぎて、水[みず]を飲[の]む時間[じかん]＿なかった。一口[ひとくち]も飲[の]めなかった|さえ しか だけは|I was so busy that I didn’t even have time for water. I couldn’t take a single sip.|さえなかった denies even the minimum. しかなかった would mean there was time for water alone.
あの秘密[ひみつ]は本人[ほんにん]だけが知[し]っている。親友[しんゆう]の私[わたし]＿知[し]らない|すら しか ばかりで|Only that person knows the secret. Even I, their closest friend, don’t know it.|すら emphasises an unexpected example. しか知らない would wrongly make the friend the only person who knows.
前回[ぜんかい]は負[ま]けた。今度[こんど]＿必[かなら]ず勝[か]つぞ|こそ ばかりで しか|I lost last time. This time I’ll definitely win!|今度こそ emphatically singles out the next attempt after a previous failure. しか would need a negative ending.
親友[しんゆう]だ＿、あえて厳[きび]しい忠告[ちゅうこく]をした。親[した]しくなければ言[い]えなかった|からこそ としても としたら|Precisely because we’re close friends, I dared to give some tough advice. I couldn’t have said it otherwise.|からこそ singles out friendship as the very reason for acting. The next sentence rules out a mere concession.
このボタンを押[お]し＿、設定[せってい]は完了[かんりょう]です。ほかの操作[そうさ]は不要[ふよう]です|さえすれば さえしなければ かねます|All you need to do to finish setup is press this button. No other steps are needed.|The stem 押し plus さえすれば makes a single action sufficient.
私[わたし]が確認[かくにん]した＿、誤字[ごじ]は見[み]つからなかった。全体[ぜんたい]はまだ見[み]ていない|かぎりでは いじょうは にさきだって|As far as I checked, I found no typos. I haven’t examined the whole thing yet.|限りでは explicitly limits a claim to the evidence reviewed. The rest remains unchecked.
本人[ほんにん]の許可[きょか]が＿、写真[しゃしん]は掲載[けいさい]できません。まず許可[きょか]を取[と]ってください|ないかぎり あるかぎり あるいじょう|Unless we have the person’s permission, we can’t publish the photo. Please obtain it first.|ない限り with a negative result gives a necessary condition. ある限り would reverse it.
救助[きゅうじょ]を求[もと]めて、出[だ]せる＿の大声[おおごえ]で叫[さけ]んだ|かぎり たび ものなら|I shouted for help as loudly as I possibly could.|Potential 出せる plus 限りの marks the greatest extent the speaker can manage.
`);
section('review',`
京都[きょうと]＿、真[ま]っ先[さき]に古[ふる]いお寺[てら]を思[おも]い浮[う]かべる|というと にとって にかぎる|At the mention of Kyoto, old temples are the first thing I picture.|というと introduces a topic that spontaneously calls an image to mind. 真っ先に marks the first association.
「昨日[きのう]、芝居[しばい]を見[み]たよ」「芝居[しばい]＿、来月[らいげつ]の新作[しんさく]はもう予約[よやく]した？」|といえば にともなう における|“I saw a play yesterday.” “Speaking of plays, have you booked next month’s new show yet?”|といえば picks up the previous speaker’s word and moves the conversation to a related topic.
この作品[さくひん]は小説[しょうせつ]＿、むしろ長[なが]い詩[し]に近[ちか]い|というより にくわえて そのものだ|This piece is closer to a long poem than a novel.|というより replaces the first label with a more fitting one. むしろ introduces the correction.
画家[がか]＿、趣味[しゅみ]で休日[きゅうじつ]に描[か]く程度[ていど]です|といっても だけあって にかぎって|I call myself a painter, but I only paint for fun on days off.|といっても qualifies a label by narrowing expectations. だけあって would praise a result fitting the label.
あの結末[けつまつ]は悲[かな]しいというか寂[さび]しい＿、うまく言葉[ことば]にできない|というか にすぎず のみならず|That ending felt sad, or perhaps lonely. I can’t quite put it into words.|Repeating というか after two possible descriptions conveys uncertainty about the right word.
客席[きゃくせき]は静[しず]まり返[かえ]り、まるで時間[じかん]が止[と]まった＿|かのようだ にちがいない ということだ|The audience fell silent. It was as if time had stopped.|まるで pairs with かのようだ to make a figurative comparison. It is not a literal report.
この童話[どうわ]は子供[こども]＿、大人[おとな]にも広[ひろ]く読[よ]まれている|ばかりでなく にかぎり だけに|This children’s story is widely read by adults too.|ばかりでなく adds a second readership. 大人にも rules out limiting it to children.
この映画[えいが]は映像[えいぞう]が美[うつく]しい＿、物語[ものがたり]が単調[たんちょう]で退屈[たいくつ]だ|はんめん うえに ばかりか|The film has beautiful imagery, but its story is monotonous and dull.|反面 gives a contrasting side of the same film. The other connectors normally add qualities pointing the same way.
この劇場[げきじょう]は席[せき]が広[ひろ]い＿、音[おと]も良[よ]い。どちらも魅力[みりょく]だ|うえに はんめん にもかかわらず|The theatre has spacious seats and good sound. Both are attractions.|上に adds a second positive feature. 反面 and にもかかわらず suggest contrast.
細部[さいぶ]まで工夫[くふう]がある。衣装[いしょう]＿、一枚[いちまい]ずつ手[て]で染[そ]めている|にしても をのぞく のかわりに|There’s ingenuity in every detail. Take the costumes, for example. Each is dyed by hand.|にしても after a noun picks one concrete example to illustrate a broader claim.
祖母[そぼ]から聞[き]いた実話[じつわ]＿小説[しょうせつ]を出版[しゅっぱん]した|をもとにした をもとにしては にしたがっては|I published a novel based on a true story I heard from my grandmother.|をもとにした directly modifies 小説 and identifies the source story.
亡[な]き友[とも]への感謝[かんしゃ]＿、この曲[きょく]を作[つく]った|をこめて にとって をはじめとした|I composed this piece with gratitude to my late friend.|を込めて expresses the emotion invested in a creative act. 感謝 is the feeling conveyed.
この写真[しゃしん]を見[み]る＿、遠[とお]い故郷[こきょう]が恋[こい]しくなる。何度見[なんどみ]ても同[おな]じだ|につけ にさきだち ところの|Every time I see this photograph, I long for my distant hometown. It happens every time.|につけ pairs each reminder with a spontaneous feeling. に先立ち would place the feeling before the reminder.
面白[おもしろ]い＿面白[おもしろ]いが、二度読[にどよ]みたいとは思[おも]わない|ことは うえで かぎりで|It is certainly interesting, but I wouldn’t want to read it twice.|Repeating the same adjective around ことは concedes a point before が introduces a reservation.
気持[きも]ちは分[わ]から＿。少[すこ]しは理解[りかい]できるが、賛成[さんせい]はできない|ないことはない ないにきまっている ないままだ|I do understand the feeling to some extent. I can see the point a little, but I can’t agree.|ないことはない uses a double negative for partial acceptance. 少しは理解できる confirms some understanding.
条件[じょうけん]が合[あ]えば出演[しゅつえん]し＿。引[ひ]き受[う]ける可能性[かのうせい]は少[すこ]しある|ないこともない ないにきまっている たいとはおもえない|If the conditions are right, I might perform. There’s a small chance I’ll accept.|ないこともない leaves the possibility open without promising to accept.
原作[げんさく]が世界中[せかいじゅう]で売[う]れたのか。なるほど、それで映画化[えいがか]された＿|というわけだ わけではない はずがない|So the original sold worldwide. Now I see why it was adapted into a film.|なるほど and それで signal a newly understood explanation. というわけだ sums up that conclusion.
同[おな]じ誤字[ごじ]が十[じゅっ]か所[しょ]もある。私[わたし]には写[うつ]した＿。ほかに説明[せつめい]がつかない|としかおもえない とはおもえない わけがない|There are ten identical typos. I can only think it was copied. I see no other explanation.|としか思えない leaves one interpretation. とは思えない would reject that interpretation.
弟[おとうと]はこの作家[さっか]の大[だい]ファンだ。新刊[しんかん]を渡[わた]せば喜[よろこ]ぶ＿。絶対[ぜったい]だよ|にきまっている はずがない わけがない|My brother is a huge fan of this author. He’s sure to be delighted with the new book. I’m certain of it.|に決まっている asserts strong personal conviction. 絶対 reinforces the positive prediction.
`);
