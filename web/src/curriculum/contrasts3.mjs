// Three-way choices. Parentheses pair each written expression with its reading.
// English specifies the target meaning where another form makes a different valid sentence.
const output={}
function add(data){
 for(const row of data.trim().split('\n')){
  const [num,stem,en,key,a,b,why]=row.split('/')
  const jp=stem.replace('_','＿')
  const id='n3-plus-'+num.padStart(3,'0')
  if(output[id])throw Error(id)
  output[id]=[jp.replace(/\([ぁ-ゖー]+\)/g,''),jp.replace(/[一-龯々]+\(([ぁ-ゖー]+)\)/g,'$1'),en,key,a,b,why]
 }
}
// Habits, commitments and intentions
add(`
1/前(まえ)は読(よ)めなかった漢字(かんじ)が、今(いま)は読(よ)める_。/I can now read kanji I couldn’t read before./ようになった/ことにした/つもりだった/The change is in ability. A decision or a past intention cannot establish that new skill.
2/忘(わす)れないように、毎回(まいかい)メモを取(と)る_。/I make a conscious effort to take notes each time so I won’t forget./ようにしている/ところだった/はずがない/The speaker actively maintains a habit. Being about to start and denying a possibility do not express an effort.
3/自分(じぶん)で考(かんが)えて、留学(りゅうがく)する_。/I thought it through myself and decided to study abroad./ことにした/ことになっていた/おそれがある/The speaker makes a new choice. An existing arrangement would put the decision in the past and leave control unspecified.
4/自分(じぶん)のルールだ。夜(よる)は仕事(しごと)をしない_。/It’s my rule. I make a point of leaving work alone at night./ことにしている/ところだ/わけがない/A personal rule uses the continuing form of deciding. A point in time cannot describe the rule.
5/会社(かいしゃ)の決定(けってい)で、来月(らいげつ)転勤(てんきん)する_。/The company has decided that I’ll transfer next month./ことになった/ことにしている/ところだった/The company made the arrangement. A personal rule would give the speaker control instead.
6/まだ未定(みてい)だけど、京都(きょうと)へ行(い)こう_。/I haven’t settled it yet, but I think I’ll go to Kyoto./とおもう/つもりだ/ことにした/The volitional ending already expresses an intention. Follow it with the quotation particle and a verb of thought.
7/数年前(すうねんまえ)から、店(みせ)を開(ひら)こう_。/For several years I’ve been thinking about opening a shop./とおもっている/としたとたん/ことになった/The volitional form plus the continuing thought marks a plan held over time. A sudden event would need a result clause.
8/席(せき)を立(た)とう_が、足(あし)が痛(いた)くて立(た)てなかった。/I tried to stand up, but my leg hurt too much./とした/ことにした/ようになった/The volitional followed by an attempt can report an action that failed. A decision takes the dictionary form instead.
9/やっと早起(はやお)きする_慣(な)れた。/I finally got used to getting up early./のに/のを/のが/Turn the action into a noun, then use the target particle that normally follows the thing you become accustomed to.
10/子供(こども)のころは、よく川(かわ)で泳(およ)いだ_。/I used to swim in the river a lot as a child./ものだ/ばかりだ/ところだ/The childhood time frame and repeated action call for nostalgic recollection. The other forms describe a recent event.
11/普段(ふだん)は歩(ある)くが、たまにバスに乗(の)る_。/I usually walk, but sometimes I take the bus too./こともある/わけがない/ところだった/The nonpast form plus an occasional occurrence fits sometimes. Denying the possibility contradicts the exception.
12/医者(いしゃ)に相談(そうだん)して、もう夜更(よふ)かししない_。/After speaking to my doctor, I decided to stop staying up late./ことにした/ことはない/わけにはいかない/The decision applies to the negative action. A negative before the form for having no choice would oblige the speaker to stay up late.
13/時計(とけい)が壊(こわ)れて、動(うご)か_。/The clock broke and stopped working./なくなった/ないことにした/ないつもりだ/The clock changed state. A decision or intention would require an agent capable of choosing.
14/おなかがいっぱいなら、無理(むり)に食(た)べ_よ。/If you’re full, you don’t have to force yourself to eat./なくてもいい/なければならない/ないわけにはいかない/The aim is to release someone from pressure. Both alternatives impose a duty to eat.
15/いつか一度(いちど)、宇宙(うちゅう)から地球(ちきゅう)を見(み)たい_。/I’d really love to see Earth from space one day./ものだ/ところだった/ばかりだった/The wish form followed by this ending gives a heartfelt aspiration. A past near-event conflicts with the future wish.
16/この景色(けしき)は、何時間(なんじかん)も歩(ある)いて見(み)に来(く)る_。/This view is worth walking for hours to see./だけのかちがある/はずがない/ことにしている/A verb followed by the value expression weighs the sight against the effort. A personal routine would need a person as its subject.
17/雨(あめ)が降(ふ)り_ので、傘(かさ)を開(ひら)いた。/It started to rain, so I opened my umbrella./はじめた/おわった/そこねた/The umbrella is a response to the onset of rain. The other endings indicate completion or a missed opportunity.
18/雨(あめ)の中(なか)、休(やす)まずに走(はし)り_。/I kept running in the rain without stopping./つづけた/そこねた/わすれた/The verb stem plus continuation matches the uninterrupted activity. The other endings mean failing or forgetting to do it.
19/まだ切符(きっぷ)はないが、来月(らいげつ)帰国(きこく)する_。/I still intend to return home next month, though I have no ticket yet./つもりでいる/ところだった/ことはなかった/The plan remains in mind. The past alternatives would refer to an earlier moment or an event that never happened.
20/時間(じかん)が許(ゆる)す_、質問(しつもん)に答(こた)えます。/I’ll answer questions as long as time allows./かぎり/とたん/ばかりに/The restriction is how much time permits. A sudden event requires a completed action, and an unfortunate cause would change the meaning.
21/来週(らいしゅう)、みんなに会(あ)える_楽(たの)しみだ。/I’m looking forward to being able to see everyone next week./のが/のを/のに/The anticipated event becomes a noun and takes the subject marker before the expression of anticipation.
22/機会(きかい)があれば、一度(いちど)馬(うま)に乗(の)って_。/If I get a chance, I’d like to try riding a horse once./みたい/しまった/おいた/The linking form plus trying and wanting conveys curiosity. The past endings would say the ride had already happened.
23/迷(まよ)ったら先生(せんせい)に聞(き)く_決(き)めている。/I’ve made up my mind to ask the teacher whenever I’m unsure./と/を/で/The clause before the decision is quoted directly. The object marker would need a noun or a nominalised clause.
24/参加(さんか)する_迷(まよ)っている。/I’m undecided about whether to take part./かどうか/ことにして/ようになって/The uncertainty concerns a yes-or-no question. A settled policy or a change in habit would not introduce that question.
`)
// Conditional statements, causes and contingencies
add(`
25/このボタンを押(お)す_、必(かなら)ず音(おと)が鳴(な)る。/Every time you press this button, a sound plays./と/のに/たら/The dictionary form takes the automatic-result linker directly. For the past-based conditional, first change the verb to its past form.
26/あと一人(ひとり)来(く)れ_、試合(しあい)ができる。/If one more person comes, we can play the match./ば/なら/と/The irregular conditional of coming uses the kure stem with the conditional ending. The other linkers require a complete verb form.
27/明日(あした)、雨(あめ)が降(ふ)った_、家(いえ)で練習(れんしゅう)しよう。/If it rains tomorrow, let’s practise indoors./ら/と/ば/The plain past is already present. Add the final syllable to form an open condition that can lead to an invitation.
28/京都(きょうと)へ行(い)く_、出発前(しゅっぱつまえ)に切符(きっぷ)を買(か)ってください。/If you’re going to Kyoto, please buy a ticket before you leave./なら/とたん/たら/The advice applies before the proposed trip. The information-based conditional can take a dictionary form directly.
29/欠席(けっせき)する_、前日(ぜんじつ)までにご連絡(れんらく)ください。/If you’ll be absent, please let us know by the previous day./ばあいは/とたんに/たびに/The formal contingency names a possible case. A sudden result would follow the event, and a repeated occasion changes the instruction.
30/万一(まんいち)、電車(でんしゃ)が止(と)まっ_、この番号(ばんごう)に電話(でんわ)を。/If the trains should happen to stop, call this number./たら/ても/れば/The doubled consonant points to the past-based conditional here. The regular conditional of this verb uses the re sound directly after its root.
31/もし一日(いちにち)だけ鳥(とり)になれる_、どこへ飛(と)びたい？/Suppose you could become a bird for one day. Where would you fly?/としたら/せいで/ばかりに/The speaker sets up an imagined premise. The other endings would blame the situation for an adverse result.
32/寝坊(ねぼう)した_、始発(しはつ)に乗(の)れなかった。/Because I overslept, I missed the first train./せいで/おかげで/にもかかわらず/The speaker blames oversleeping. A favourable cause or an unexpected contrast would misrepresent that relationship.
33/大雪(おおゆき)の_、本日(ほんじつ)は休校(きゅうこう)です。/School is closed today due to heavy snow./ため/ので/からです/A formal notice often puts the cause noun before the possessive particle and a reason noun. A noun before the softer reason linker needs a different connector.
34/今日(きょう)は少(すこ)し熱(ねつ)がある_、早(はや)めに失礼(しつれい)します。/I have a slight fever today, so I’ll excuse myself early./ので/のに/とたん/The speaker gives a reason for leaving. A concession would imply leaving is surprising despite the fever.
35/大雨(おおあめ)で川(かわ)があふれる_。十分(じゅうぶん)に注意(ちゅうい)してください。/There is a risk the river will overflow in the heavy rain. Please take care./おそれがある/つもりだ/ことにした/The warning concerns a possible harmful event. A river cannot form an intention or choose a course of action.
36/予報(よほう)では降水確率(こうすいかくりつ)は九割(きゅうわり)だ。雨(あめ)が降(ふ)る_。/The forecast gives a ninety per cent chance of rain. Rain is highly likely./かのうせいがたかい/はずがない/わけがない/The figure supports a high probability. Both alternatives reject the possibility outright.
37/道(みち)が凍(こお)っている_、ゆっくり歩(ある)こう。/The path might be icy, so let’s walk slowly./かもしれないから/はずがないから/わけがないから/A possible hazard motivates caution. The other reasons state that ice is impossible.
38/駅員(えきいん)の話(はなし)では、電車(でんしゃ)はもう出(で)た_。/The station attendant says the train has already left./そうだ/つもりだ/ことにした/A report can follow the complete past verb. A train cannot have an intention or make a personal decision.
39/うわさでは、駅前(えきまえ)に映画館(えいがかん)ができる_。/Rumour has it a cinema will open by the station./らしい/つもりだ/ようにした/A rumour is indirect evidence. The cinema is the subject and cannot make an intentional effort.
40/財布(さいふ)をなくす_困(こま)るから、ここに入(い)れておく。/Losing my wallet would be a problem, so I’ll keep it here./と/ために/のが/The conditional links a possible loss to the difficulty it would cause. Purpose would imply aiming to lose the wallet.
41/一日(いちにち)でこんなに雪(ゆき)が積(つ)もる_、信(しん)じられない。/I can’t believe so much snow could pile up in one day!/なんて/ために/ように/The speaker reacts to a surprising proposition. Neither a purpose clause nor a desired outcome expresses that disbelief.
42/終電(しゅうでん)もバスもない。歩(ある)く_。/There are no more trains or buses. Walking is our only option./しかない/ことはない/わけにはいかない/The traveller is out of options. The other choices remove the need to walk or make walking unacceptable.
43/切符(きっぷ)がなければ、ここで買(か)え_いい。/If you don’t have a ticket, just buy one here./ば/なら/たら/The e-row stem here takes the regular conditional ending. Following that condition with good presents a simple solution.
44/道(みち)に迷(まよ)ったら、だれに聞(き)い_いいですか。/If I get lost, whom should I ask?/たら/れば/なくて/The sound change in this stem points to the past form followed by the conditional. The regular conditional would instead use the ke sound.
45/暗(くら)くなってきた。今(いま)のうちに帰(かえ)った_。/It’s getting dark. It looks wiser to go home now./ほうがよさそうだ/ことはない/はずがない/The completed verb form introduces the recommended choice. The ending softens it to an impression rather than a firm command.
46/試合(しあい)ができるかは、雨(あめ)がやむ_。/Whether we can play depends on whether the rain stops./かどうかによる/ところだ/ことにした/The first question depends on a second yes-or-no question. The ending identifies that deciding factor.
47/許可(きょか)は出(で)ています。ここで写真(しゃしん)を撮(と)っ_。/Permission has been granted. You may take photos here./てもいい/てはいけない/てはだめだ/Permission makes the action optional. Both alternatives explicitly prohibit it.
48/避難訓練(ひなんくんれん)では、どこに集(あつ)まる_。/Where are we scheduled to assemble for the evacuation drill?/ことになっていますか/つもりでしたか/ひつようがありますか/The question asks about an established arrangement. Asking what someone intended or what is needed does not specifically check an existing plan.
`)
// Comparison, audiences and the limits of a claim
add(`
49/都会(とかい)は便利(べんり)な_、家賃(やちん)が高(たか)い。/City life is convenient, but on the other hand the rent is high./いっぽうで/ために/だけあって/The sentence sets an advantage beside a drawback. It presents two sides without claiming one causes the other.
50/この店(みせ)は味(あじ)_、値段(ねだん)も魅力的(みりょくてき)だ。/The food here tastes good and the prices are appealing too./だけでなく/にくらべて/にかぎって/The second item carries the additive particle. The first item needs a form that leaves room for another advantage.
51/この宿(やど)は静(しず)かな_、駅(えき)にも近(ちか)い。/This inn is quiet and, what’s more, close to the station./うえに/かわりに/わりに/The second feature reinforces the first as a benefit. A trade-off or an unexpected comparison would change the relationship.
52/使(つか)える_使(つか)えるが、遅(おそ)すぎる。/It does work, admittedly, but it’s far too slow./ことは/たびに/ところに/Repeat the predicate on either side of the concession marker. The second occurrence leads into the speaker’s reservation.
53/春(はる)_、山(やま)にはまだ雪(ゆき)がある。/Spring though it is, there’s still snow in the mountains./とはいえ/のおかげで/にそって/The season suggests warmer weather, yet the snow remains. The other expressions signal a benefit or following a course.
54/高(たか)い物(もの)が必(かなら)ずしも長持(ながも)ちする_。/Expensive things don’t necessarily last a long time./とはかぎらない/にきまっている/にちがいない/The opening adverb limits a generalisation and normally calls for a negative ending. Both alternatives insist on certainty.
55/駅(えき)に近(ちか)い_、便利(べんり)だとは限(かぎ)らない。/Being near the station alone doesn’t guarantee convenience./からといって/ようにする/おそれがある/The sentence rejects an inference from the first fact. The other forms finish a predicate without connecting that reason to the denial.
56/前回(ぜんかい)は負(ま)けた。今度(こんど)_勝(か)ちたい。/I lost last time. This time of all times, I want to win./こそ/さえも/しか/The focus particle singles out this occasion emphatically. The restrictive alternative would also require a negative ending.
57/町(まち)の交通(こうつう)_調(しら)べました。/We investigated transport in the town./について/にとって/にむけて/The noun is the topic investigated. A viewpoint or intended destination would give transport a different role.
58/防災(ぼうさい)_質問(しつもん)は、こちらで受(う)け付(つ)けます。/We take questions concerning disaster preparedness here./にかんする/について/にたいして/The expression must modify the following noun directly. The two adverbial alternatives would need a noun-linking form.
59/私(わたし)_、家族(かぞく)と過(す)ごす時間(じかん)が一番(いちばん)大切(たいせつ)だ。/For me, time with family matters most./にとって/について/にしたがって/The first person is the one making the evaluation. The other choices introduce a topic or something being followed.
60/これは海外(かいがい)からの旅行者(りょこうしゃ)_に作(つく)った地図(ちず)です。/This map was made specifically for visitors from abroad./むけ/にとって/について/A creator deliberately targets an audience. The following particle turns the audience suffix into a modifier of making.
61/この道(みち)は坂(さか)が少(すく)なく、初心者(しょしんしゃ)_だ。/This route has few hills and is suitable for beginners./むき/にたいして/にとって/The terrain makes the route suitable. The other choices introduce a target or viewpoint and cannot complete the description here.
62/子供(こども)_、この机(つくえ)は高(たか)すぎる。/From a child’s perspective, this desk is too high./からみると/をとおって/にかわって/The first noun supplies the observer’s viewpoint. The other forms describe passing through something or taking someone’s place.
63/会議(かいぎ)で「休(やす)みが短(みじか)い」_意見(いけん)が出(で)た。/Someone at the meeting expressed the view that the break is short./という/とおりに/によれば/The quoted words give the content of the opinion. A source marker would introduce the person supplying it.
64/この町(まち)を選(えら)んだ_なぜですか。/Why did you choose this town?/のは/のを/のに/The reason question takes the whole past action as its topic. An object or indirect marker would require a different predicate.
65/京都(きょうと)_、まず古(ふる)いお寺(てら)を思(おも)い出(だ)す。/Speaking of Kyoto, old temples come to mind first./といえば/にとって/にかわって/The speaker uses the place name to trigger an association. The city is neither the person remembering nor someone being replaced.
66/少(すこ)し高(たか)い_確(たし)かだが、長(なが)く使(つか)える。/It’s certainly a little expensive, but it will last./のは/のを/のであれば/The statement about price is being acknowledged as a fact. Turn it into the topic of the adjective expressing certainty.
67/この店(みせ)は店員(てんいん)が親切(しんせつ)だ_評判(ひょうばん)だ。/This shop has a reputation for friendly staff./と/を/に/The reputation is the quoted judgement of other people. The full statement retains its plain ending before the quotation particle.
68/遠(とお)くからは島(しま)の_見(み)えるが、実(じつ)は船(ふね)だ。/From far away it looks like an island, but it’s actually a ship./ように/そうに/らしく/The possessive particle already links the noun to a comparison. The appearance suffix takes a verb or adjective stem. The expression for typical qualities would attach directly to the noun.
69/この部屋(へや)は、窓(まど)がない_点(てん)が気(き)になる。/What bothers me about this room is the fact that it has no window./という/にとって/といえば/The clause specifies the point of concern. The other choices introduce a perspective or a new conversational topic.
70/この計画(けいかく)_反対意見(はんたいいけん)が多(おお)い。/Many objections have been raised against this plan./にたいする/にたいして/にとって/The plan is the target of the objections. The noun immediately after the blank calls for the noun-modifying form.
71/予約(よやく)を変更(へんこう)したい_、まだ間(ま)に合(あ)いますか。/I’d like to change my booking. Is there still time?/のですが/わけではありません/ことはありません/The speaker softens a request before asking the question. The other expressions would deny wishing to change the booking.
72/切符(きっぷ)を買(か)った_、結局(けっきょく)行(い)けなかった。/Although I bought a ticket, I couldn’t go in the end./ものの/おかげで/たびに/The completed purchase sets up an outcome that failed to follow. A favourable cause or a repeated event does not fit this one missed trip.
`)
// Requests, voice and obligation
add(`
73/恐(おそ)れ入(い)りますが、手続(てつづ)きを説明(せつめい)して_。/Excuse me, would you be so kind as to explain the procedure?/いただけませんか/さしあげますか/いただきました/The speaker politely asks to receive a favour. The offer reverses who will explain, and the past form says the help is already complete.
74/ねえ、ちょっと手伝(てつだ)って_？/Hey, could you give me a hand?/もらえない/あげない/おいた/An informal negative potential question asks a friend for help. The other endings would offer a favour or check preparation.
75/私(わたし)が困(こま)っていたら、友達(ともだち)が助(たす)けて_。/When I was in trouble, a friend helped me out./くれた/もらった/あげた/The friend is marked as the helper and the benefit comes towards me. Receiving help uses a different viewpoint.
76/私(わたし)は先生(せんせい)に発音(はつおん)を直(なお)して_。/I got my teacher to correct my pronunciation./もらった/くれた/あげた/The recipient is the topic and the helper is marked as the source of help. Giving would reverse our roles.
77/部長(ぶちょう)が私(わたし)に声(こえ)をかけて_。/The department head kindly spoke to me./くださった/いただいた/さしあげた/The senior colleague is the grammatical subject giving a favour. Respect that helper rather than lowering the subject.
78/私(わたし)は先生(せんせい)に推薦状(すいせんじょう)を書(か)いて_。/My teacher kindly wrote me a reference, for which I am grateful./いただいた/くださった/さしあげた/The speaker humbly reports receiving help. The teacher is marked as the source, rather than the subject of a giving verb.
79/弟(おとうと)はまだ小(ちい)さいので、私(わたし)が靴(くつ)を履(は)かせて_。/My little brother is still small, so I’ll help him put on his shoes./あげる/くれる/もらう/The speaker acts for a younger sibling. The other forms would place the speaker on the receiving side.
80/先生(せんせい)は生徒(せいと)に作文(さくぶん)を書(か)か_。/The teacher makes the pupils write an essay./せる/れる/せられる/The teacher directs the pupils to act. Change the final syllable to the a row and add the causative ending. Passive endings shift who is affected.
81/今度(こんど)は私(わたし)に発表(はっぴょう)させて_。/Please let me give the presentation this time./ください/あげます/しまいました/The request follows the causative linking form. The speaker is asking permission to act rather than granting it.
82/ご許可(きょか)をいただき、私(わたし)から説明(せつめい)させて_。/With your permission, I’ll explain it myself./いただきます/くださいます/あげます/The speaker humbly receives permission to explain. A respectful giving verb would assign the favour to a different subject.
83/昨日(きのう)は上司(じょうし)に三時間(さんじかん)も待(ま)たせ_。/Yesterday my boss made me wait for three whole hours./られた/てあげた/てもらった/The boss is the source of an unwelcome obligation. Add passive morphology to the causative stem to show who was made to wait.
84/私(わたし)は医者(いしゃ)に、早(はや)く寝(ね)るように_。/My doctor told me to go to bed early./いわれた/いってあげた/たのんだ/The speaker received an instruction from the doctor. An active request would instead have the speaker giving the direction.
85/私(わたし)は友人(ゆうじん)に、駅(えき)まで迎(むか)えに来(く)るように_。/I asked a friend to come and meet me at the station./たのんだ/たのまれた/いわれた/The speaker initiates the request. The passive alternatives make the friend the one asking or giving instructions.
86/私(わたし)は兄(あに)に、もっと休(やす)んで_。/I want my older brother to rest more./ほしい/みたい/しまった/The desired action belongs to someone marked by the indirect particle. The other endings place the action with the speaker.
87/申請(しんせい)には、本人(ほんにん)が署名(しょめい)する_。/The applicant needs to sign in person./ひつようがある/ことはない/わけにはいかない/The form states a practical requirement. The alternatives say a signature is unnecessary or that signing is unacceptable.
88/もう解決(かいけつ)しました。心配(しんぱい)する_。/It’s sorted out. There’s no need to worry./ことはありません/ひつようがあります/べきです/Resolution removes the reason to worry. The other choices recommend or require worry.
89/借(か)りた物(もの)は、きちんと返(かえ)す_。/You ought to return what you borrow properly./べきだ/ことはない/わけにはいかない/The speaker states a principle of behaviour. Removing the obligation or ruling out repayment reverses that principle.
90/秘密(ひみつ)にすると約束(やくそく)したから、話(はな)す_。/I promised secrecy, so I can’t in good conscience tell you./わけにはいかない/しかない/べきだ/The promise creates a social barrier even though speaking is physically possible. The other forms would push the speaker to disclose the secret.
91/私(わたし)が責任者(せきにんしゃ)だ。出席(しゅっせき)しない_。/I’m in charge. I can’t very well stay away./わけにはいかない/ほうがいい/ことにした/The action is already negative. Ruling out nonattendance creates an obligation to go.
92/規則(きそく)では全員(ぜんいん)が登録(とうろく)し_。/The rules require everyone to register./なければならない/なくてもいい/てはいけない/The conditional negative plus an unacceptable result expresses obligation. Permission to skip and prohibition are different rules.
93/もう八時(はちじ)だ。急(いそ)が_！/It’s eight already. I’ve got to hurry!/なくちゃ/なくてもいい/ないほうがいい/The clipped ending conveys urgent necessity in speech. The other endings say hurrying is unnecessary or undesirable.
94/明日(あした)使(つか)うので、今夜(こんや)のうちに充電(じゅうでん)して_。/I’ll use it tomorrow, so I’ll charge it tonight in advance./おく/いたところだ/しまったばかりだ/The preparation is for a future use. Both alternatives point back to an earlier event instead of making a plan.
95/うっかり、手紙(てがみ)に切手(きって)を貼(は)り_。/I absent-mindedly forgot to put a stamp on the letter./わすれた/つづけた/なおした/The verb stem combines with forgetting to show an omission. The other compounds describe continuing or redoing the action.
96/残(のこ)りは一枚(いちまい)だ。今日中(きょうじゅう)に全部(ぜんぶ)書(か)いて_。/One page is left. I’ll finish writing everything today./しまう/いるところだった/あるはずだ/The speaker commits to finishing the remaining work. The alternatives describe a past stage or a result expected to exist already.
`)
// Time, interruptions and prerequisites
add(`
97/まだ家(いえ)にいる。今(いま)から出(で)る_。/I’m still at home. I’m just about to leave./ところだ/たびに/たばかりだ/The dictionary form identifies the stage just before leaving. A recent action would use the past form of the verb.
98/今(いま)、ちょうど原稿(げんこう)を書(か)い_です。まだ半分(はんぶん)です。/I’m right in the middle of writing the draft. I’m only halfway through./ているところ/たところ/たばかり/Only halfway means the action is in progress. The other endings both follow a completed action.
99/たった今(いま)、駅(えき)に着(つ)_です。/I’ve just arrived at the station this very moment./いたところ/くところ/こうとしたところ/The time expression stresses immediate completion. The other two describe moments before arrival.
100/先月(せんげつ)引(ひ)っ越(こ)した_で、まだ道(みち)が分(わ)からない。/I only moved here last month, so I still don’t know my way around./ばかり/とたん/たび/The move still feels recent even though a month has passed. A split-second interruption or repeated event would clash with the time span.
101/窓(まど)を開(あ)けた_、急(きゅう)に鳥(とり)が飛(と)び込(こ)んだ。/The instant I opened the window, a bird suddenly flew in./とたん/まえに/あいだずっと/The plain past marks the trigger for an unexpected immediate event. The other choices suggest prior action or a continuing interval.
102/会議(かいぎ)の_、突然(とつぜん)電気(でんき)が消(き)えた。/The lights suddenly went out in the middle of the meeting./さいちゅうに/たびに/おかげで/The power failure interrupts one ongoing meeting. Repeated occasions or a beneficial cause would change that situation.
103/最初(さいしょ)の一口(ひとくち)を食(た)べよう_、電話(でんわ)が鳴(な)った。/The phone rang just as I was about to take my first bite./としたとき/としたあとで/ことにしたら/The volitional form introduces an attempted start. The phone rang before eating began.
104/駅(えき)へ行(い)く_、先生(せんせい)にばったり会(あ)った。/On the way to the station, I ran into my teacher./とちゅうで/ちょくごに/ために/The meeting occurred along the route. An event just after arrival needs a completed verb, and purpose would make the meeting intentional.
105/内容(ないよう)をよく確認(かくにん)した_、署名(しょめい)してください。/Please check the contents carefully before signing./うえで/まえに/せいで/The completed check is the basis for the next step. The marker for before takes a dictionary form and would reverse the order.
106/許可(きょか)を得(え)て_、中(なか)に入(はい)れない。/You can’t go in until you have obtained permission./からでないと/からこそ/からでも/The negative ending requires permission as a prerequisite. The other linkers would make getting permission the reason or time for still being unable to enter.
107/出発(しゅっぱつ)は雨(あめ)がやんで_。/Let’s set our departure for after the rain stops./からにしよう/からでないと/いるうちだった/The choice concerns when to leave. The prerequisite form would need a further negative clause to complete the idea.
108/提出期限(ていしゅつきげん)は金曜(きんよう)です。金曜(きんよう)_一度(いちど)だけ送(おく)ってください。/Friday is the deadline. Please send it just once by Friday./までに/までずっと/からずっと/One submission must occur no later than the deadline. The other choices describe an activity continuing over time.
109/スープが冷(さ)め_、どうぞ召(め)し上(あ)がってください。/Please have the soup before it cools down./ないうちに/たあとで/てから/Take advantage of the time while the change has yet to occur. Both alternatives would have the guest wait until the soup cooled.
110/ご利用(りよう)の_、会員証(かいいんしょう)をお見(み)せください。/Please show your membership card when using the service./さいに/おかげで/せいで/Formal instructions use a noun linked to the occasion marker. Blaming or crediting the use of a service would not identify when you need to show the card.
111/靴(くつ)を脱(ぬ)い_、部屋(へや)に入(はい)ってください。/Please take off your shoes and then enter the room./でから/だまま/でいるあいだに/The linking form ends in a voiced sound here. The sequence expression makes removing shoes the first completed step.
112/結果(けっか)が分(わ)かり_、すぐにご連絡(れんらく)します。/I’ll contact you as soon as the result is known./しだい/とたん/ところ/The immediate-action expression attaches directly to the polite stem. The sudden-event marker would require a past form instead.
113/私(わたし)が寝(ね)ている_、一度(いちど)だけ電話(でんわ)があった。/The phone rang just once while I was asleep./あいだに/たびに/ために/One brief event falls inside a longer activity. Repetition and purpose do not express that time relationship.
114/この曲(きょく)を聞(き)く_、いつも故郷(ふるさと)を思(おも)い出(だ)す。/Every time I hear this song, I remember my hometown./たびに/とたんに/まえに/The dictionary form pairs with a repeated occasion. The sudden-event pattern needs a past form, and a before marker reverses the order.
115/寝(ね)る_、必(かなら)ず歯(は)を磨(みが)きます。/I always brush my teeth before going to bed./まえに/あとで/ちょくごに/The dictionary form presents sleep as still ahead. Both expressions for after require a completed verb.
116/飛行機(ひこうき)が着陸(ちゃくりく)した_、すぐに拍手(はくしゅ)が起(お)きた。/Applause broke out immediately after the plane landed./ちょくごに/ちょくぜんに/あいだに/The landing is already complete. The immediate aftermath marker links it to applause without an intervening pause.
117/まだ半分(はんぶん)しか読(よ)んでいない。これは読(よ)み_の本(ほん)だ。/I’ve read only half of it. This is a book I’ve started but haven’t finished./かけ/おわり/ずみ/The stem combines with a marker of unfinished action. The other choices imply the reading has reached its end.
118/一人暮(ひとりぐ)らしをし_、家事(かじ)の大変(たいへん)さが分(わ)かった。/Only after living alone did I understand how demanding housework is./てはじめて/ないうちに/まえから/The first experience unlocks a new understanding. The alternatives would place the realisation before the experience.
119/引(ひ)っ越(こ)して_、ようやく隣(となり)の人(ひと)に会(あ)えた。/Some time after moving, I finally got to meet my neighbour./しばらくして/とたんに/ちょくごに/The linking form is followed by an elapsed interval. The immediate-event expressions normally follow a plain past verb.
120/もう満席(まんせき)だ。昨日(きのう)予約(よやく)して_。/It’s fully booked. I wish I’d made a reservation yesterday./おけばよかった/おくつもりだ/おくことにする/The conditional plus past evaluation expresses regret about missed preparation. A fresh intention cannot change yesterday’s action.
`)
// Trends, announcements and the interpretation of evidence
add(`
121/山(やま)を登(のぼ)る_、だんだん空気(くうき)が薄(うす)くなった。/As we climbed the mountain, the air gradually grew thinner./につれて/にとって/にかぎって/The two changes progress together. The alternative particles introduce a viewpoint or a special exception.
122/夜(よる)が更(ふ)ける_、人通(ひとどお)りが減(へ)っていく。/As the night wears on, fewer people pass by./にしたがって/にたいして/にかわって/The first gradual change accompanies the second. No target or replacement is being introduced.
123/人口(じんこう)の増加(ぞうか)_、学校(がっこう)の数(かず)も増(ふ)えた。/The number of schools increased along with the population./にともなって/にとって/をめぐって/The two increases accompany each other. The other choices introduce a viewpoint or an issue under discussion.
124/練習(れんしゅう)すればする_、上手(じょうず)になる。/The more you practise, the better you get./ほど/しか/さえ/The same verb appears in conditional and dictionary forms. This ending completes a proportional comparison.
125/十年前(じゅうねんまえ)から今(いま)まで、利用者(りようしゃ)の数(かず)は増(ふ)え_。/Over the past ten years the number of users has grown up to the present./てきた/ていくだろう/るつもりだ/The time line ends at the present. The future continuation points away from now, and a count cannot have an intention.
126/これからも気温(きおん)は上(あ)がっ_。/Temperatures will probably keep rising from now on./ていくだろう/てきた/たところだ/The opening points forward. Choose continuing change with a prediction rather than change leading up to now or an event just completed.
127/古(ふる)い町並(まちな)みが今(いま)、消(き)え_。/The historic streetscape is now in the process of disappearing./つつある/にちがいない/たばかりである/The stem takes an ongoing-change ending. A recent completed change would conflict with a process still unfolding.
128/対策(たいさく)がなく、費用(ひよう)は増(ふ)える_。/With no measures in place, costs just keep rising./いっぽうだ/つもりだ/ことはない/One direction continues unchecked. An intention requires an agent and the negative form would deny an increase.
129/あの黒(くろ)い雲(くも)を見(み)て。もうすぐ雨(あめ)が降(ふ)り_。/Look at those dark clouds. It looks like rain soon./そうだ/らしい/ようだ/The prediction comes from visible signs. The stem takes the appearance suffix directly, whereas the other forms require a full predicate.
130/予報(よほう)では、午後(ごご)には風(かぜ)が弱(よわ)まる_。/The forecast expects the wind to ease in the afternoon./みこみだ/つもりだ/ことにしている/A forecast states an expected development. The wind cannot form an intention or keep a conscious routine.
131/専門家(せんもんか)の間(あいだ)では、景気(けいき)は回復(かいふく)する_。/Experts generally expect the economy to recover./とみられている/とみせている/つもりでいる/The quoted proposition is followed by an impersonal passive. An active display or a personal intention does not report a shared assessment.
132/この地域(ちいき)では、冬(ふゆ)に雨(あめ)が少(すく)なくなる_。/In this region, rainfall tends to decrease in winter./けいこうがある/ことにした/つもりだ/A tendency describes a repeated pattern without guaranteeing it. Neither an intention nor a deliberate decision fits rainfall.
133/時刻表(じこくひょう)を見直(みなお)した_、待(ま)ち時間(じかん)が短(みじか)くなった。/As a result of revising the timetable, waiting times became shorter./けっか/まえに/せいではなく/The completed revision produced a measurable result. The other choices reverse the timing or explicitly deny a causal link.
134/店(みせ)に電話(でんわ)してみた_、まだ席(せき)があると分(わ)かった。/When I rang the restaurant to check, I discovered seats were still available./ところ/まえに/せいで/The past action leads directly to a discovery. The other choices would indicate a prior time or assign blame.
135/市(し)の発表(はっぴょう)_、来年(らいねん)新(あたら)しい駅(えき)ができるそうだ。/According to the city’s announcement, a new station is due to open next year./によれば/にとって/をとわず/The announcement supplies information. The alternatives would make it the viewpoint holder or an irrelevant condition.
136/工事中(こうじちゅう)_、通行止(つうこうど)め。/Closed to traffic due to construction./につき/あたり/ごとに/The clipped official notice gives a reason. A per-unit rate or repeated interval would require a quantity or recurring event.
137/去年(きょねん)_、今年(ことし)降(ふ)った雪(ゆき)の量(りょう)は二倍(にばい)だ。/Compared with last year, we’ve had twice as much snow this year./にくらべて/にたいする/についての/The first year serves as the comparison baseline. The alternative noun modifiers cannot stand alone before this pause.
138/調査(ちょうさ)で、十人(じゅうにん)に一人(ひとり)が自転車(じてんしゃ)で通(かよ)う_。/The survey found that one in ten people commutes by bike./ことがわかった/つもりだった/ことにした/The full finding becomes the subject of discovery. A decision or intention would describe future plans rather than a survey result.
139/大雨(おおあめ)_、会場(かいじょう)は満員(まんいん)だった。/Despite the heavy rain, the venue was full./にもかかわらず/にそって/にかわって/The turnout defies the expectation raised by the weather. The other forms express following something or replacing it.
140/売上(うりあげ)が伸(の)びたのは、値段(ねだん)を下(さ)げた_。/Could the reason sales rose be that we cut the price?/からではないか/わけがない/ばかりではない/The first clause asks for a cause. The tentative question at the end offers the price cut as an explanation.
141/先方(せんぽう)からの連絡(れんらく)では、会議(かいぎ)は延期(えんき)になった_。/We’ve heard from the other party that the meeting has been postponed./とのことだ/つもりだ/ことにした/The speaker relays a message from a named source. The other endings concern an intention or a deliberate choice.
142/たとえ雨(あめ)が降(ふ)っ_、試合(しあい)は行(おこな)います。/Even if it rains, the match will go ahead./ても/たから/たので/The opening invites a hypothetical concession. The two cause markers would treat rain as a fact and a reason.
143/この二(ふた)つの問題(もんだい)は関係(かんけい)がある_。/I wonder whether these two issues might be linked./のではないか/はずがない/わけがない/The ending tentatively proposes a link. Both alternatives reject the very possibility of one.
144/明日(あした)出発(しゅっぱつ)できるかどうかは、天気(てんき)_。/Whether we can leave tomorrow depends on the weather./しだいだ/にすぎない/にたいして/The noun names the deciding factor. With a verb stem, the same expression instead signals acting as soon as something happens.
`)
// Judgement, evidence and informal speech
add(`
145/靴(くつ)がある。彼(かれ)はまだ家(いえ)にいる_。/His shoes are here. He must still be at home./にちがいない/かもしれない/わけがない/The speaker makes a confident deduction from a clue. A possibility is weaker and an outright denial rules out his being home.
146/練習(れんしゅう)もしなかったんだ。負(ま)ける_よ。/You didn’t even practise. Of course you’re going to lose!/にきまっている/かもしれない/わけがない/The speaker sees defeat as obvious and speaks emphatically. One alternative merely allows for defeat and the other rejects it.
147/電気(でんき)が消(き)えている。もう寝(ね)た_。/The lights are off. It looks as though they’ve gone to bed./ようだ/はずがない/ことにした/The visible clue suggests a tentative conclusion about a completed action. It neither rules out sleep nor reports a decision.
148/あれ、あの店(みせ)、今日(きょう)は休(やす)み_。/Oh, it looks like that shop’s closed today./みたいだ/のつもりだ/にしている/The casual appearance expression follows a noun directly. Neither personal intention nor a regular policy expresses what the speaker notices.
149/時刻表(じこくひょう)どおりなら、電車(でんしゃ)は六時(ろくじ)に着(つ)く_。/If it runs to the timetable, the train should arrive at six./はずだ/わけがない/つもりだ/The timetable supports a reasonable expectation. A train does not make plans, and denying the arrival contradicts the schedule.
150/鍵(かぎ)は私(わたし)しか持(も)っていない。彼(かれ)が持(も)っている_。/Only I have the key. He can’t possibly have it./はずがない/はずだ/にちがいない/The evidence excludes the other person. Both affirmative endings predict that he has the key.
151/一分(いっぷん)で百冊(ひゃくさつ)も読(よ)める_！/There’s absolutely no way anyone could read a hundred books in a minute!/わけがない/わけだ/にきまっている/The speaker rejects an absurd claim. The explanatory and emphatic affirmative endings would accept it.
152/今日(きょう)は祝日(しゅくじつ)か。なるほど、銀行(ぎんこう)が閉(し)まっている_。/Oh, today’s a public holiday. That explains why the bank is closed./わけだ/はずがない/ところだった/New information explains an observation. The response accepts the closure instead of denying it or describing an earlier moment.
153/日本(にほん)に住(す)んでいても、漢字(かんじ)が全部(ぜんぶ)読(よ)める_。/Living in Japan doesn’t mean you can read every kanji./というわけではない/にきまっている/にちがいない/The sentence rejects an automatic inference while allowing individual exceptions. The alternatives both express strong certainty.
154/まだ分(わ)からない。明日(あした)は雪(ゆき)が降(ふ)る_。/We don’t know yet. It might snow tomorrow./かもしれない/にきまっている/わけがない/The speaker keeps both outcomes open. Certainty about snow or certainty against it would contradict the uncertainty.
155/一人(ひとり)千円(せんえん)か。つまり二人(ふたり)で二千円(にせんえん)_。/A thousand yen each? So that means two thousand for two./ということだ/しだいだ/にくらべて/The second amount restates a consequence of the first. It is not a deciding factor or the start of a comparison.
156/ほかに説明(せつめい)がつかない。だれかが動(うご)かした_。/There’s no other explanation. I can only conclude someone moved it./としかおもえない/とはおもえない/かどうかわからない/The restrictive particle with the negative ending leaves only one conclusion. Without that particle the conclusion would be rejected.
157/明日(あした)は晴(は)れる_。/I wonder if it’ll be fine tomorrow./のかな/んだっけ/にきまっている/The speaker wonders aloud about an unknown outcome. A memory check assumes earlier information, and a confident prediction closes the question.
158/ほら、地図(ちず)を見(み)て。こっちの道(みち)のほうが近(ちか)い_？/Look at the map. Don’t you think this route is shorter?/んじゃない/とはかぎらない/はずがない/The casual rising question invites agreement. The alternatives weaken or reject the claim rather than seeking confirmation.
159/前(まえ)に聞(き)いたけど、集合(しゅうごう)は何時(なんじ)な_？/You told me before, but what time were we meeting again?/んだっけ/んじゃない/のに/The speaker is trying to retrieve a forgotten detail. A request for agreement does not fit an open question about the time.
160/今(いま)、母(はは)から電話(でんわ)。父(ちち)はもう着(つ)いた_。/Mum just called. She says Dad’s arrived./って/はずがない/ところだった/The short quotation ending casually passes on a message. It does not deny the arrival or locate it at an earlier reference point.
161/来月(らいげつ)店(みせ)が閉(し)まる_本当(ほんとう)ですか。/Is it true that the shop is closing next month?/というのは/というのを/というのに/The reported claim is the topic of the truth question. Neither an object marker nor a concession supplies that role.
162/返事(へんじ)がまだないので、彼(かれ)が来(く)る_。/He hasn’t replied, so I don’t know whether he’ll come./かどうかわからない/にきまっている/わけがない/The missing reply leaves a yes-or-no question unresolved. The other forms choose a definite answer without evidence.
163/出発前(しゅっぱつまえ)に、何番線(なんばんせん)から出(で)る_確(たし)かめた。/Before departure I checked which platform the train left from./か/かどうか/を/The question already contains a question word. Use the single embedded-question particle rather than a yes-or-no alternative.
164/証拠(しょうこ)がない。彼(かれ)がうそをついた_。/There’s no evidence. I can’t believe he lied./とはおもえない/としかおもえない/にちがいない/The speaker cannot accept the claim. The restrictive particle would instead make lying the only conceivable conclusion.
165/その話(はなし)が本当(ほんとう)だ_、計画(けいかく)を変(か)える必要(ひつよう)がある。/If we take that account to be true, we need to change the plan./とすれば/にとって/ためには/The speaker temporarily accepts a complete proposition as a premise. The plain copula stays before the quotation-based conditional.
166/どうして彼(かれ)は何(なに)も言(い)わずに帰(かえ)った_。/I wonder why he went home without saying anything./のだろう/にきまっている/はずがない/The initial why invites speculation about an explanation. Both alternatives instead make a confident assertion about whether he left.
167/雪(ゆき)の中(なか)の町(まち)は、まるで時間(じかん)が止(と)まった_。/The snowy town looks as though time itself has stopped./かのようだ/かどうかだ/というきまりだ/The comparison creates a vivid imaginary impression. An actual yes-or-no question or a rule cannot convey that image.
168/会場(かいじょう)は駅前(えきまえ)だ_が、実際(じっさい)は港(みなと)だった。/I’d been convinced the venue was by the station, but it was actually at the port./とおもいこんでいた/とはおもえなかった/とはかぎらなかった/The later correction overturns a firmly held assumption. The other forms would already express doubt about the location.
`)
export default output
