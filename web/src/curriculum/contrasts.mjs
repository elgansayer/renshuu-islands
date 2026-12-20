// Each independent item contains written Japanese, kana, the intended
// meaning, the correct completion, two alternatives and an explanation.
// Order is fixed by stable island IDs, independent of display order.
const contrasts = {};
function add(prefix, source){
  for (const row of source.trim().split('\n')){
    const [key,written,kana,en,choices,reason,...rest]=row.split('|');
    const options = choices.split(' ');
    const id = prefix + key;
    if(!key || contrasts[id] || rest.length || !en || !reason || options.length!==3 ||
        new Set(options).size!==3 || !options.every(t=>/^[ぁ-ゖァ-ヶー]+$/u.test(t)) ||
        [written,kana].some(t=>t.split('＿').length!==2) ||
        /[^ぁ-ゖァ-ヶー、。？！「」＿・]/u.test(kana)) throw Error(row);
    contrasts[id] = [written,kana,en,...options,reason];
  }
}
add('',`
n5-hello|私は銀行員＿。|わたしはぎんこういん＿。|I work at a bank.|です います します|A job title is a noun. End a polite statement of identity with です. います locates a person.
n5-bag|これは誰＿手袋ですか。|これはだれ＿てぶくろですか。|Whose gloves are these?|の で を|だれの goes before the item to ask who owns it. だれを would make someone a verb's object.
n5-cat|窓のそばに犬が＿。|まどのそばにいぬが＿。|There's a dog by the window.|います あります です|Locate a living animal with います. あります fits an object such as its bed.
n5-fruit|白い＿を二つください。|しろい＿をふたつください。|Two white ones, please.|の な に|の takes the place of the understood noun. Keep the final い in しろい.
n5-clock|受付は九時から四時＿です。|うけつけはくじからよじ＿です。|Reception runs from nine until four.|まで から ごろ|から opens the range and まで closes it. ごろ would only give an approximate time.
n5-rail|家＿駅まで歩きました。|いえ＿えきまであるきました。|I walked from home to the station.|から まで に|家 is where the walk starts, so use から. 駅まで marks its endpoint.
n5-lunch|父は焼き魚＿好きです。|ちちはやきざかな＿すきです。|My father likes grilled fish.|が を で|すき takes が for the thing liked. Use を with an action such as eating the fish.
n5-work|昨日は何を＿か。|きのうはなにを＿か。|What did you do yesterday?|しました します しています|The complete past question uses しました. します would ask about a plan or routine.
n5-trip|あの宿はとても＿。|あのやどはとても＿。|That inn was very quiet.|しずかでした しずかかったです しずかです|しずか is a な adjective. Keep its stem and put the past tense on でした.
n5-choice|この部屋は隣の部屋＿広いです。|このへやはとなりのへや＿ひろいです。|This room is larger than the room next door.|より まで ほど|より marks the comparison point. A negative comparison would use ほど広くない.
n5-library|この椅子に＿もいいですか。|このいすに＿もいいですか。|May I sit on this chair?|すわって すわる すわり|Ask permission with て plus もいいですか. すわる changes to すわって.
n5-hike|切符を＿、電車に乗りましょう。|きっぷを＿、でんしゃにのりましょう。|Let's buy tickets and board the train.|かって かいた かうて|かう becomes かって. The final ましょう makes both actions part of the suggestion.
n4-rail|この駅では乗り換え＿いいです。|このえきではのりかえ＿いいです。|You don't have to change trains at this station.|なくても なければ ないと|なくてもいい removes the obligation. ないといい can express a hope and does not grant permission.
n4-lunch|まだ食べたことがないので、食べて＿です。|まだたべたことがないので、たべて＿です。|I haven't had it yet, so I'd like to try it.|みたい みたこと みよう|A て form plus みたい expresses wanting to try an action. Past experience uses たことがある.
n4-gym|練習して、長く泳げる＿なりました。|れんしゅうして、ながくおよげる＿なりました。|With practice I've become able to swim for longer.|ように ために ような|After a potential verb, ようになった marks a new ability. ために introduces a purpose or cause.
n4-date|もし雨が＿、映画を見ましょう。|もしあめが＿、えいがをみましょう。|If it rains, let's watch a film.|ふったら ふっても ふったのに|Use ふった plus ら for the condition. ふっても means even if it rains.
n4-neighbours|私は隣の人に道を教えて＿。|わたしはとなりのひとにみちをおしえて＿。|I got directions from my neighbour.|もらいました あげました くれました|The subject receives the help and に identifies the helper. あげました would reverse who was helped.
n4-rooms|この机は重＿運べません。|このつくえはおも＿はこべません。|This desk is too heavy to carry.|すぎて いすぎて すぎるに|Drop the adjective's final い before すぎる. Use すぎて to connect to the consequence.
n4-work|添付できた＿、確認してください。|てんぷできた＿、かくにんしてください。|Please check whether the attachment went through.|かどうか ことに までに|かどうか embeds a yes-or-no question. までに gives a deadline.
n4-inn|すぐ戻ります。車から荷物を取って＿。|すぐもどります。くるまからにもつをとって＿。|I'll be back in a moment. I'll fetch my luggage from the car.|きます いきます あります|てきます brings the action back to the speaker's starting point. ていきます would take something away.
n4-hike|さっきから空が＿なってきた。|さっきからそらが＿なってきた。|The sky has been getting darker for a while.|くらく くらい くらくて|An い adjective changes to its く form before なる. てきた traces the change towards now.
n4-gig|主催者の話では、開演が一時間＿そうだ。|しゅさいしゃのはなしでは、かいえんがいちじかん＿そうだ。|The organiser says the start will be an hour late.|おくれる おくれ おくれて|Reporting someone else's statement uses the full plain verb. おくれそうだ is a prediction from appearances.
n4-camera|窓を＿まま、外出してしまった。|まどを＿まま、がいしゅつしてしまった。|I accidentally went out with the window left open.|あけた あける あけて|Use the completed verb before まま when the resulting state continues. The window stayed open.
n4-festival|自分で考えて、来年も参加することに＿。|じぶんでかんがえて、らいねんもさんかすることに＿。|I thought it over and personally decided to take part again next year.|しました なりました ありました|ことにしました claims the decision as your own. ことになりました presents it as an arrangement.
n3-rail|切符を買っている＿、電車が出てしまった。|きっぷをかっている＿、でんしゃがでてしまった。|The train left while I was buying a ticket.|あいだに まえに あとで|The departure occurred at one point inside the longer activity. あいだに places it inside that interval.
n3-bakery|朝一番に＿つもりだったのに、寝坊した。|あさいちばんに＿つもりだったのに、ねぼうした。|I meant to go first thing but overslept.|いく いった いこう|A past intention still uses the dictionary form before つもりだった. 行ったつもり is a belief about having gone.
n3-hike|日が暮れない＿、山を下りよう。|ひがくれない＿、やまをおりよう。|Let's get down the mountain before dark.|うちに あとで たびに|ないうちに takes advantage of the time before the change. たびに means each time.
n3-friends|明日の集合は何時＿？|あしたのしゅうごうはなんじ＿？|What time were we meeting tomorrow again?|だっけ だってば っぽい|After a noun, だっけ asks for help remembering. だってば emphatically repeats a point.
n3-garden|苗が育つ＿、必要な水の量も増えた。|なえがそだつ＿、ひつようなみずのりょうもふえた。|As the seedlings grew, they needed progressively more water.|につれて にそなえて にかぎって|につれて links changes that develop together. にそなえて would mean in preparation for something.
n3-work|今夜中に仕上げる＿、応援が必要です。|こんやじゅうにしあげる＿、おうえんがひつようです。|If we're talking about finishing tonight, we'll need help.|となると にしても うちに|となると presents the demanding condition that creates a need. にしても would concede it as a possibility.
n3-gym|このジムは料金が安い＿設備がいい。|このジムはりょうきんがやすい＿せつびがいい。|The gym is surprisingly well equipped for the low fee.|わりに ために うちに|わりに compares the actual facilities with what the price would lead you to expect. ために gives a reason.
n3-wallet|財布を最後に見た＿駅の売店だった。|さいふをさいごにみた＿えきのばいてんだった。|The last place I saw my wallet was the station kiosk.|のは ものは のに|のは turns the event into the topic so the place can be identified at the end. ものは would focus on an object.
n3-library|予約＿、直接窓口へお越しください。|よやく＿、ちょくせつまどぐちへおこしください。|Please come straight to the counter without booking.|せずに しずに せずの|The irregular negative connector for する is せずに. Do not attach ず directly to し.
n3-festival|強風で花火が中止に＿可能性があります。|きょうふうではなびがちゅうしに＿かのうせいがあります。|The fireworks may be cancelled because of high winds.|なる なります なって|Use a plain verb to modify 可能性. The polite ending belongs to the final あります.
n3-market|試しに値段を下げた＿、注文が倍になった。|ためしにねだんをさげた＿、ちゅうもんがばいになった。|When we tried lowering the price, we found orders doubled.|ところ ばかりか くらいなら|たところ introduces the result of an experiment. ばかりか would add a second point with the sense of not only.
n3-opinion|確かに便利だ。＿、全員に必要だとは限らない。|たしかにべんりだ。＿、ぜんいんにひつようだとはかぎらない。|It is certainly convenient. That doesn't mean everyone needs it.|だからといって そのため たとえば|だからといって challenges an inference after granting a point. そのため would introduce a consequence.
n2-rail|駅の改修工事＿、東口を一時閉鎖します。|えきのかいしゅうこうじ＿、ひがしぐちをいちじへいさします。|In connection with the station renovations, we'll temporarily close the east exit.|にともない にくらべて にかかわらず|に伴い introduces a related change. にかかわらず would say the closure happens regardless of the renovation.
n2-rental|契約書に署名した＿、条件を守る義務がある。|けいやくしょにしょめいした＿、じょうけんをまもるぎむがある。|Having signed the contract, we are obliged to follow its terms.|いじょう ものの かぎりでは|A completed clause plus 以上 treats the signature as a fact that entails responsibility. With a number, 以上 instead sets a lower bound.
n2-trail|ツアーを実施するかどうかは天候＿。|ツアーをじっしするかどうかはてんこう＿。|Whether the tour goes ahead depends on the weather.|しだいだ にすぎない というより|天候 is a noun naming the deciding factor. A verb stem before 次第 would instead mean as soon as.
n2-work|不具合を再現＿ことには、原因を絞れない。|ふぐあいをさいげん＿ことには、げんいんをしぼれない。|Unless we reproduce the fault, we can't narrow down its cause.|しない する しよう|ないことには marks a prerequisite. Here the conclusion names what remains impossible without it.
n2-water|根拠のない発言は混乱を招き＿。|こんきょのないはつげんはこんらんをまねき＿。|Unsupported claims could cause confusion.|かねない かねます きった|Attach かねない to the verb stem to warn of an undesirable possibility. かねます politely says one is unable to do something.
n2-library|相談＿にも、相手の連絡先が分からない。|そうだん＿にも、あいてのれんらくさきがわからない。|Even if I wanted to consult them, I don't know how to reach them.|しよう しない できて|Use the volitional しよう before にも. The second clause identifies what blocks the intended action.
n2-feed|在宅勤務は自由＿反面、孤独を感じやすい。|ざいたくきんむはじゆう＿はんめん、こどくをかんじやすい。|Working from home offers freedom but can feel lonely.|な に を|自由 is a な adjective here. Its noun-modifying form introduces 反面 before the other side of the trade-off.
n2-survey|回答が十件では、全体の傾向を把握した＿。|かいとうがじゅっけんでは、ぜんたいのけいこうをはあくした＿。|With ten replies, we can't confidently claim to understand the overall trend.|とはいいきれない にちがいない にきまっている|とは言い切れない withholds certainty when the evidence is incomplete. The other endings express confidence.
n2-vacancy|町の空き家は少しずつ減り＿。|まちのあきやはすこしずつへり＿。|Vacant homes in town are gradually declining in number.|つつある つつも ぬいた|The verb stem plus つつある describes a change underway. つつも would need a contrasting main clause.
n2-subtitles|冗談を直訳＿ものなら、誤解を招くだろう。|じょうだんをちょくやく＿ものなら、ごかいをまねくだろう。|If we went so far as to translate the joke literally, it would invite misunderstanding.|しよう して しながら|The volitional form before ものなら imagines a risky action and its unwelcome result.
n2-market|売り切れか＿、奥にまだ十箱もあった。|うりきれか＿、おくにまだじゅっぱこもあった。|I thought they had sold out, only to find ten boxes left in the back.|とおもいきや にともない というより|と思いきや introduces a reversal of the initial expectation. The stock in the back overturns the first impression.
n2-detour|あの道を通っていた＿、店には気づかなかっただろう。|あのみちをとおっていた＿、みせにはきづかなかっただろう。|If I had taken that road, I probably wouldn't have noticed the shop.|としたら にもかかわらず たびに|A past clause plus としたら imagines a different past. だろう estimates the consequence of that alternative.
`);
add('n5-plus-',`
meet|私＿ミナです。|わたし＿ミナです。|I'm Mina.|は を で|は marks the person being introduced. Write は and pronounce it wa here.
question|あの方は先生です＿。|あのかたはせんせいです＿。|Is that person a teacher?|か を で|Add か after です to turn the statement into a polite question.
correct|いいえ、私は学生＿。|いいえ、わたしはがくせい＿。|No, I'm not a student.|じゃありません です じゃいます|Use じゃありません to deny a noun-based description. です affirms it.
also|兄は会社員です。私＿会社員です。|あにはかいしゃいんです。わたし＿かいしゃいんです。|My older brother works for a company. So do I.|も を だけ|も adds me to the same group as my brother. だけ would mean only.
origins|私は京都＿来ました。|わたしはきょうと＿きました。|I came from Kyoto.|から へ の|から marks the origin. へ would make Kyoto the destination.
lost|この本は＿ですか。|このほんは＿ですか。|Whose book is this?|だれの だれを だれに|だれの asks about ownership. The understood noun 本 needn't be repeated.
point|＿は何の鍵ですか。|＿はなんのかぎですか。|What is this key for?|これ この ここ|これ stands alone for an object by the speaker. この needs a noun after it and ここ is a place.
price|＿傘はいくらですか。|＿かさはいくらですか。|How much is this umbrella?|この これ ここ|Use この before the noun 傘. これ replaces a noun instead.
map|＿は駅の西口です。|＿はえきのにしぐちです。|Here is the station's west exit.|ここ この こう|ここ points to the present location. この needs a noun, and こう means in this way.
locate|机の上に鍵が＿。|つくえのうえにかぎが＿。|There's a key on the desk.|あります います します|A key is an object. Place it with あります, reserving います for people and animals.
meetup|改札の前＿友達がいます。|かいさつのまえ＿ともだちがいます。|My friend is in front of the ticket gates.|に を と|Use に for the location where someone is present. が marks the person.
landmarks|学校＿前に店があります。|がっこう＿まえにみせがあります。|There's a shop in front of the school.|の に で|Link a landmark to a position word with の. 学校の前 is the whole location.
day|今日は火曜日です。明日は＿です。|きょうはかようびです。あしたは＿です。|Today is Tuesday. Tomorrow is Wednesday.|すいようび げつようび もくようび|水曜日 comes after 火曜日. 月曜日 is Monday and 木曜日 is Thursday.
dates|私の誕生日は五月＿です。|わたしのたんじょうびはごがつ＿です。|My birthday is the fifth of May.|いつか ごにち ようか|The fifth day of the month has the special reading いつか. ようか is the eighth.
hour|今、七時＿です。|いま、しちじ＿です。|It's half past seven.|はん はち まで|半 follows the hour directly to add thirty minutes. まで means until.
span|授業は朝九時＿始まります。|じゅぎょうはあさくじ＿はじまります。|Classes start from nine in the morning.|から まで よりも|から introduces the starting point. まで indicates an end.
count|パンを＿ください。|パンを＿ください。|Three bread rolls, please.|みっつ むっつ ふたつ|みっつ is three things. むっつ is six and ふたつ is two.
together|りんご＿梨などを買いました。|りんご＿なしなどをかいました。|I bought apples, pears and other things.|や まで の|や introduces examples from a longer list. など signals that there were others too.
want|新しい靴が＿です。|あたらしいくつが＿です。|I want new shoes.|ほしい したい ほしく|Use ほしい for an item you want. したい expresses wanting to do something.
favourites|妹は魚が＿です。|いもうとはさかなが＿です。|My younger sister dislikes fish.|きらい すき じょうず|きらい expresses dislike. すき is its opposite and じょうず describes skill.
skills|兄は料理＿上手です。|あにはりょうり＿じょうずです。|My older brother is good at cooking.|が を へ|Use が to name the skill with 上手. を would fit an action such as 料理をします.
language|英語は分かりますが、韓国語は＿。|えいごはわかりますが、かんこくごは＿。|I understand English, but I don't understand Korean.|わかりません わかります わかりました|The second language takes the negative polite ending ません. ました describes a past event.
i|このお茶は＿です。|このおちゃは＿です。|This tea is hot.|あつい あつな あつく|Keep the final い of 熱い when adding です. The く form connects to other words.
i-neg|今日の海は＿です。|きょうのうみは＿です。|The sea isn't cold today.|つめたくない つめたいじゃない つめたない|Change 冷たい to 冷たく before ない. The い does not stay.
i-past|昨日の試験は＿です。|きのうのしけんは＿です。|Yesterday's test wasn't difficult.|むずかしくなかった むずかしかった むずかしいでした|Negative past changes い to くなかった. かった alone would mean it was difficult.
na|この町はとても＿です。|このまちはとても＿です。|This town is very lively.|にぎやか にぎやかな にぎやかに|A な adjective takes です directly. Save な for a following noun.
na-neg|この道は安全＿です。|このみちはあんぜん＿です。|This road isn't safe.|じゃない くない ではある|安全 is a な adjective. じゃない negates it, whereas くない follows the stem of an い adjective.
na-past|昔、この駅は＿。|むかし、このえきは＿。|This station used to be quiet.|しずかでした しずかなでした しずかかったです|Put でした directly after 静か. The past ending かった belongs to い adjectives.
modify|あれは有名＿お寺です。|あれはゆうめい＿おてらです。|That is a famous temple.|な に い|有名 requires な directly before お寺. に would make the adjective adverbial.
compare|電車はバス＿速いです。|でんしゃはバス＿はやいです。|The train is faster than the bus.|より の まで|バスより marks the bus as the baseline. The adjective describes the train.
best|この町＿一番大きい公園です。|このまち＿いちばんおおきいこうえんです。|It's the biggest park in this town.|で を と|で sets the group or area within which something ranks first.
travel|来年、日本＿行きます。|らいねん、にほん＿いきます。|I'm going to Japan next year.|へ で から|へ points towards the destination and is pronounced e. から would make Japan the starting point.
vehicle|駅まで自転車＿行きます。|えきまでじてんしゃ＿いきます。|I'll go to the station by bike.|で に を|で identifies the means of transport. に would work with the verb 乗る for getting on the bike.
action-place|駅前の店＿昼ご飯を食べます。|えきまえのみせ＿ひるごはんをたべます。|I eat lunch at the restaurant by the station.|で に を|で marks where the eating takes place. に often marks a destination or place of existence.
companions|土曜日は姉＿映画を見ます。|どようびはあね＿えいがをみます。|On Saturday I'll watch a film with my older sister.|と を の|と marks the person joining you. の would connect your sister to a noun.
object|朝、新聞＿読みます。|あさ、しんぶん＿よみます。|I read a newspaper in the morning.|を へ に|新聞 is the direct object of 読む. Write を and pronounce it o.
godan|毎日、川で＿ます。|まいにち、かわで＿ます。|I swim in the river every day.|およぎ およぐ およげ|In 泳ぐ the final ぐ becomes ぎ before ます. 泳げます would mean can swim.
ichidan|毎朝、七時に＿ます。|まいあさ、しちじに＿ます。|I get up at seven each morning.|おき おきる おきり|起きる is an ichidan verb. Remove る directly before adding ます.
irregular|友達が家に＿ます。|ともだちがいえに＿ます。|A friend is coming to my house.|き くる こ|来る has the irregular polite form きます. こ is used in the negative 来ない.
polite-no|明日は学校に＿。|あしたはがっこうに＿。|I won't go to school tomorrow.|いきません いきました いきませんでした|ません is the polite nonpast negative. ませんでした is the past negative.
polite-yes-past|昨日、海で＿。|きのう、うみで＿。|Yesterday I swam in the sea.|およぎました およぎます およぎませんでした|Use ました for a completed affirmative action. ませんでした says it didn't happen.
polite-no-past|昨夜はテレビを＿。|さくやはテレビを＿。|I didn't watch television last night.|みませんでした みません みました|The negative polite past is ませんでした. みました would mean you watched it.
frequency|肉はあまり＿。|にくはあまり＿。|I don't eat meat very often.|たべません たべます たべましょう|あまり with a negative expresses a low frequency or degree.
limits|財布に百円しか＿。|さいふにひゃくえんしか＿。|I have only a hundred yen in my wallet.|ありません あります ありましょう|しか requires a negative ending and draws attention to how little there is.
invite|一緒に公園を散歩＿か。|いっしょにこうえんをさんぽ＿か。|Would you like to take a walk in the park together?|しません しました しながら|ませんか is a gentle invitation. ましたか asks about a past action.
suggest|じゃあ、ここで少し休み＿。|じゃあ、ここですこしやすみ＿。|Well then, let's rest here for a little while.|ましょう ました ませんでした|ましょう includes the listener in the proposal. The alternatives talk about the past.
wish|来月、京都に＿たいです。|らいげつ、きょうとに＿たいです。|I want to go to Kyoto next month.|いき いく いって|Use the stem of 行きます before たい. The dictionary and て forms do not attach here.
purpose|空港へ母を迎え＿行きます。|くうこうへははをむかえ＿いきます。|I'm going to the airport to meet my mother.|に で から|The ます stem plus に names the purpose of travelling. The airport is the destination.
plain|週末は家で音楽を＿。|しゅうまつはいえでおんがくを＿。|At weekends I listen to music at home.|きく きいて きいた|聞く is the plain nonpast form for this habit. 聞いた reports a past event.
nai-g|今日は何も＿。|きょうはなにも＿。|I won't buy anything today.|かわない かいない かうない|Before ない the final う in 買う changes to わ. The polite stem かい is used before ます.
nai-i|明日、弟はここに＿。|あした、おとうとはここに＿。|My younger brother won't come here tomorrow.|こない きない くない|The negative of 来る is こない. きない is the negative of 着る, to wear.
tte|ここで五分＿ください。|ここでごふん＿ください。|Please wait here for five minutes.|まって まちて まんで|待つ belongs to the う, つ, る group. Its て form ends in って.
nde|この手紙を＿ください。|このてがみを＿ください。|Please read this letter.|よんで よみて よって|読む belongs to the む group. Change む to んで.
ite|ここに住所を＿ください。|ここにじゅうしょを＿ください。|Please write your address here.|かいて かいで かきて|書く ends in く and changes to 書いて. The voiced いで goes with verbs ending in ぐ.
te|明日の朝、ここに＿ください。|あしたのあさ、ここに＿ください。|Please come here tomorrow morning.|きて くて こて|来る changes irregularly to きて in a request.
requests|窓を＿ください。|まどを＿ください。|Please close the window.|しめて しめる しめた|A positive request uses the て form plus ください. 閉める becomes 閉めて.
progressive|今、妹は電話で話して＿。|いま、いもうとはでんわではなして＿。|My younger sister is speaking on the phone right now.|います あります ください|ている shows an activity in progress. In polite speech this becomes ています.
sequence|手を洗って＿、ご飯を食べます。|てをあらって＿、ごはんをたべます。|I'll eat after washing my hands.|から まで ので|てから explicitly orders the actions. Handwashing happens first.
permission|このペンを使って＿ですか。|このペンをつかって＿ですか。|May I use this pen?|もいい はだめ ください|てもいいですか asks for permission. てはだめ asks about a prohibition.
rules|ここで走って＿。|ここではしって＿。|You mustn't run here.|はいけません もいいです ください|てはいけません forbids the action. てもいい permits it, and てください requests it.
dont|この写真を＿ください。|このしゃしんを＿ください。|Please don't show this photo.|みせないで みせて みせなくて|A negative request uses the ない form with でください. 見せてください would request the opposite.
past|先週、友達に＿。|せんしゅう、ともだちに＿。|I met my friend last week.|あった あわなかった あう|会う becomes 会った in the plain past. 会わなかった would mean the meeting didn't happen.
experience|日本でお正月を＿ことがあります。|にほんでおしょうがつを＿ことがあります。|I've spent New Year in Japan before.|すごした すごす すごして|Use a past plain verb before ことがあります to describe experience. The dictionary form would express occasional behaviour.
must|今日は早く帰ら＿なりません。|きょうははやくかえら＿なりません。|I have to go home early today.|なければ なくても ないで|For obligation, change 帰らない to 帰らなければ and add なりません.
order|寝る＿、歯を磨きます。|ねる＿、はをみがきます。|I brush my teeth before sleeping.|まえに あとで からに|Use the dictionary form before 前に. 後で would require 寝た and reverse the order.
reason|寒いです＿、温かいお茶を飲みましょう。|さむいです＿、あたたかいおちゃをのみましょう。|It's cold, so let's have some hot tea.|から まで だけ|から after a complete statement gives the reason for the suggestion.
contrast|このかばんは安いです＿、重いです。|このかばんはやすいです＿、おもいです。|This bag is cheap, but it's heavy.|が から まで|が connects opposite evaluations. から would make the price the reason for the weight.
already|宿題は＿終わっていません。|しゅくだいは＿おわっていません。|I haven't finished my homework yet.|まだ もう いつも|まだ with a negative means not yet. もう with the affirmative would mean already.
`);
add('n4-plus-',`
001|来週は弟と山に＿。|らいしゅうはおとうととやまに＿。|Next week I'll climb a mountain with my younger brother.|のぼる のぼった のぼり|A plain future plan uses the dictionary form 登る. 登った would put the climb in the past.
002|明日は会社に＿。|あしたはかいしゃに＿。|Tomorrow I won't go to the office.|いかない いかなかった いく|行かない is plain nonpast negative. 行かなかった describes a missed trip in the past.
003|昨日の夜、手紙を＿。|きのうのよる、てがみを＿。|Last night I wrote a letter.|かいた かく かかなかった|書く changes く to いた in its affirmative past form.
004|先週は海で＿。|せんしゅうはうみで＿。|I didn't swim in the sea last week.|およがなかった およがない およいだ|Start from 泳がない and change the final い to かった for a past negative.
005|この封筒に名前を＿ください。|このふうとうになまえを＿ください。|Please write your name on this envelope.|かいて かき かかないで|Use 書いてください for a positive request. 書かないでください asks someone to refrain.
006|まだ電気を＿ください。|まだでんきを＿ください。|Please don't turn off the light yet.|けさないで けして けさなくて|For a negative request add でください to 消さない. 消して would ask someone to switch it off.
007|今、父は台所で魚を焼いて＿。|いま、ちちはだいどころでさかなをやいて＿。|Dad is grilling fish in the kitchen right now.|います あります おきました|The subject is doing something now. ている shows the ongoing action and ておいた would describe a completed preparation.
008|明日の朝に備えて、今夜のうちに荷物をまとめて＿。|あしたのあさにそなえて、こんやのうちににもつをまとめて＿。|To prepare for tomorrow morning, I'll pack in advance tonight.|おきます しまいました もらいました|ておく describes a step taken ahead of time. The others describe past actions.
009|うっかり電車に傘を忘れて＿。|うっかりでんしゃにかさをわすれて＿。|I accidentally left my umbrella on the train, unfortunately.|しまいました おきました みました|てしまった expresses regret here. ておいた would suggest preparation, and てみた a deliberate trial.
010|ごめん、君のジュースまで飲ん＿。|ごめん、きみのジュースまでのん＿。|Sorry, I ended up drinking your juice too.|じゃった ちゃった でおく|飲んでしまった contracts to 飲んじゃった. A て form ending in で uses じゃった.
011|どんな味か知りたいので、一口食べて＿。|どんなあじかしりたいので、ひとくちたべて＿。|I'd like to know the taste, so I'll try a bite.|みます ありました くれました|てみる means to try something and see the result. The speaker wants to learn the flavour.
012|雪の中でキャンプを＿ことがありますか。|ゆきのなかでキャンプを＿ことがありますか。|Have you ever camped in the snow?|した する して|Past した before ことがある asks about experience. することがある asks about occasional behaviour.
013|忙しい日は昼ご飯を抜く＿あります。|いそがしいひはひるごはんをぬく＿あります。|On busy days I sometimes skip lunch.|ことが ほうが ために|Dictionary form plus ことがある describes an occasional event. Past experience would take 抜いた.
014|休日は泳いだり、映画を＿します。|きゅうじつはおよいだり、えいがを＿します。|On days off, I do things like swimming and watching films.|みたり みながら みたら|Pair examples with たり and finish the list with する. 見たら instead gives a condition.
015|子供が寝て＿、映画を見ます。|こどもがねて＿、えいがをみます。|We'll watch a film after the children go to sleep.|から まで いるから|てから explicitly orders events. ているから would give the children's sleep as a reason.
016|電車に＿前に切符を買った。|でんしゃに＿まえにきっぷをかった。|I bought my ticket before getting on the train.|のる のった のって|Even in a past story the verb before 前に takes the dictionary form.
017|宿題が＿後で、外で遊んだ。|しゅくだいが＿あとで、そとであそんだ。|After finishing my homework, I played outside.|おわった おわる おわって|Use the plain past before 後で to present the first event as complete.
018|子供＿とき、海の近くに住んでいた。|こども＿とき、うみのちかくにすんでいた。|When I was a child, I lived near the sea.|の な を|A noun such as 子供 takes の before とき. な belongs with a な adjective.
019|まだ食べていません。今から昼ご飯を＿ところです。|まだたべていません。いまからひるごはんを＿ところです。|I haven't eaten yet. I'm just about to have lunch.|たべる たべている たべた|今から points ahead. Dictionary form plus ところ means about to begin.
020|まだ電話を切らないで。今、番号を＿ところです。|まだでんわをきらないで。いま、ばんごうを＿ところです。|Don't hang up yet. I'm in the middle of writing down the number.|かいている かいた かく|ているところ focuses on an action now underway. 書くところ is just before it starts.
021|たった今、駅に＿ところです。|たったいま、えきに＿ところです。|I've just arrived at the station this instant.|ついた つく ついていく|たところ pinpoints immediate completion. 着くところ would mean you are about to arrive.
022|先月この町に＿ばかりで、まだ道が分かりません。|せんげつこのまちに＿ばかりで、まだみちがわかりません。|I only moved here last month, so I still don't know the streets.|ひっこした ひっこす ひっこして|たばかり expresses the speaker's sense of recency, even when the move was a month ago.
023|音楽を＿ながら、部屋を掃除します。|おんがくを＿ながら、へやをそうじします。|I clean my room while listening to music.|きき きく きいて|Attach ながら to the ます stem. Both actions have the same performer.
024|申込書は金曜日＿提出してください。|もうしこみしょはきんようび＿ていしゅつしてください。|Please submit the application by Friday.|までに から のあいだ|までに sets the latest time for one action. から would mark the start.
025|パンが温かい＿、食べてください。|パンがあたたかい＿、たべてください。|Please eat the bread while it's still warm.|うちに あとで までに|うちに makes use of a temporary state before it changes. Here the bread may cool.
026|私が留守の＿、小包が一つ届いた。|わたしがるすの＿、こづつみがひとつとどいた。|One parcel arrived while I was out.|あいだに あとで たびに|間に places a specific event inside a period of absence. たびに would imply repetition.
027|眼鏡を＿まま眠ってしまった。|めがねを＿ままねむってしまった。|I fell asleep with my glasses still on.|かけた かける かけて|Use the completed form かけた before まま when the glasses stay on.
028|誰にも相談＿、一人で決めた。|だれにもそうだん＿、ひとりできめた。|I decided on my own without consulting anyone.|せずに しずに せないで|する becomes せずに. The alternative negative connector would be しないで.
029|地図を＿、駅まで歩けました。|ちずを＿、えきまであるけました。|I managed to walk to the station without looking at a map.|みないで みてから みながら|ないで states which action was omitted. ながら would make looking at the map simultaneous.
030|図書館へ本を＿に行きました。|としょかんへほんを＿にいきました。|I went to the library to return a book.|かえし かえす かえして|Take the stem of 返します before に行く to express the purpose of going.
031|留学する＿、毎月貯金しています。|りゅうがくする＿、まいつきちょきんしています。|I save money every month in order to study abroad.|ために ところで たびに|ために states a deliberate goal. たびに means every time something happens.
032|後ろの人にも聞こえる＿、大きな声で話した。|うしろのひとにもきこえる＿、おおきなこえではなした。|I spoke loudly so even the people in the back could hear.|ように ことに ところに|Use ように with a desired outcome outside the speaker's direct control, such as someone else hearing.
033|健康のため、毎日歩くように＿。|けんこうのため、まいにちあるくように＿。|For my health, I make a point of walking daily.|しています なりました されました|ようにしている describes a deliberate repeated effort. ようになった describes a change that has occurred.
034|練習のおかげで、漢字が読めるように＿。|れんしゅうのおかげで、かんじがよめるように＿。|Thanks to practice, I've become able to read kanji.|なりました してください しよう|ようになった describes a newly acquired ability. The other choices express a request or intention.
035|よく考えて、自分で留学することに＿。|よくかんがえて、じぶんでりゅうがくすることに＿。|After careful thought, I decided for myself to study abroad.|しました なりました あります|ことにする assigns the decision to the speaker. ことになる presents a settled arrangement.
036|会社の決定で、来春大阪へ転勤することに＿。|かいしゃのけっていで、らいしゅんおおさかへてんきんすることに＿。|My company has decided that I'm to transfer to Osaka next spring.|なりました しました ありました|ことになった presents an arrangement made for the speaker. The company made the decision.
037|夏休みに北海道を＿つもりです。|なつやすみにほっかいどうを＿つもりです。|I intend to travel around Hokkaido during the summer break.|りょこうする りょこうした りょこうしよう|For a future intention put the dictionary form before つもり. The volitional does not attach here.
038|工事は来月＿予定です。|こうじはらいげつ＿よていです。|The work is scheduled to finish next month.|おわる おわろう おわりたい|A scheduled action takes the dictionary form before 予定. 工事 has no personal wishes.
039|少し休んだら、また＿。|すこしやすんだら、また＿。|After a short rest, let's walk again.|あるこう あるいた あるかない|To make a plain suggestion, change the final く of 歩く to こう.
040|今度は一人で山に＿と思います。|こんどはひとりでやまに＿とおもいます。|This time I'm thinking of climbing the mountain alone.|のぼろう のぼった のぼり|A volitional plus と思います is a tentative intention. 登った would put the climb in the past.
041|私は古い地図を見る＿好きです。|わたしはふるいちずをみる＿すきです。|I like looking at old maps.|のが のを には|の makes the activity into a noun and が connects it to 好き.
042|このカードで電車に＿ことができます。|このカードででんしゃに＿ことができます。|You can board the train with this card.|のる のって のり|Dictionary form plus ことができる expresses an available action. Do not use the ます stem.
043|この図書館なら外国の新聞も＿。|このとしょかんならがいこくのしんぶんも＿。|At this library you can also read foreign newspapers.|よめます よませます よまれました|読む changes to 読める for ability. 読ませる would mean to make or let somebody read.
044|字が大きくて、この本は＿やすい。|じがおおきくて、このほんは＿やすい。|With its large print, this book is easy to read.|よみ よむ よんで|Use the ます stem before やすい. 読みやすい describes ease of reading.
045|音が小さくて、声が聞き＿です。|おとがちいさくて、こえがきき＿です。|The volume is low, so the voice is hard to hear.|にくい やすい たい|にくい marks difficulty with an action, whereas やすい marks ease.
046|昨夜はコーヒーを＿すぎて眠れなかった。|さくやはコーヒーを＿すぎてねむれなかった。|I drank too much coffee last night and couldn't sleep.|のみ のんで のむ|The stem 飲み takes すぎる. The て form すぎて connects the excess to its consequence.
047|私は弟に部屋を片付けて＿。|わたしはおとうとにへやをかたづけて＿。|I want my younger brother to tidy the room.|ほしいです あげました みました|に marks the person whose action the speaker wants. てあげました would mean I tidied it for him.
048|今度は自分で料理を作り＿です。|こんどはじぶんでりょうりをつくり＿です。|Next time I want to cook for myself.|たい ほしい たがる|たい follows a verb stem to express one's own desire. ほしい directly follows a desired noun with が.
049|弟は早く家に帰り＿。|おとうとははやくいえにかえり＿。|My brother is showing that he wants to go home soon.|たがっています ました たくないです|たがっている reports outward signs of someone else's desire. たくない would express the opposite wish.
050|机の上に資料が並べて＿。|つくえのうえにしりょうがならべて＿。|The handouts have been deliberately laid out on the desk.|あります ください みます|てある describes the present result of someone's deliberate preparation. 資料 is marked by が.
051|もう九時よ。早く＿なさい。|もうくじよ。はやく＿なさい。|It's nine already. Go to bed now.|ね ねる ねて|Attach なさい to the ます stem for a firm instruction. 寝る has the stem 寝.
052|ここで写真を＿な。|ここでしゃしんを＿な。|Don't take pictures here!|とる とった とって|The dictionary form plus な makes a strong prohibition. This is much blunter than ないでください.
053|この辞書を借りて＿ですか。|このじしょをかりて＿ですか。|May I borrow this dictionary?|もいい から にいい|て plus もいいですか asks whether the action is permitted.
054|館内で食事をして＿。|かんないでしょくじをして＿。|Eating inside the building is prohibited.|はいけません もいいです ください|てはいけません prohibits the action. てもいいです grants permission.
`);
add('n4-plus-',`
055|予約済みなら、もう一度申し込ま＿いいです。|よやくずみなら、もういちどもうしこま＿いいです。|If you've already booked, there's no need to apply again.|なくても なければ ないほうが|なくてもいい removes the requirement. ないほうがいい would advise against doing it.
056|明日は早く起き＿いけません。|あしたははやくおき＿いけません。|I have to get up early tomorrow.|ないと ては ても|ないといけません expresses necessity. てはいけません would forbid the action.
057|乗る前に切符を買わ＿なりません。|のるまえにきっぷをかわ＿なりません。|You must buy a ticket before boarding.|なければ なくても ないで|買わない changes to 買わなければ before なりません to express an obligation.
058|今日は六時までに帰ら＿いけません。|きょうはろくじまでにかえら＿いけません。|I need to be home by six today.|なくては ないで ないから|Replace the final い of 帰らない with くては before いけません.
059|疲れているなら、少し＿ほうがいいよ。|つかれているなら、すこし＿ほうがいいよ。|If you're tired, you'd better rest a little.|やすんだ やすまない やすみ|Use the plain past before ほうがいい for positive advice. The advice concerns what to do now.
060|そんなに急いで食べ＿ほうがいいです。|そんなにいそいでたべ＿ほうがいいです。|You'd better avoid eating so quickly.|ない た て|Use ないほうがいい for advice against an action. たほうがいい would recommend doing it.
061|分からなければ、先生に＿どうですか。|わからなければ、せんせいに＿どうですか。|If you don't understand, why not ask the teacher?|きいたら きいても ききながら|Use たらどうですか for a suggestion. 聞く becomes 聞いたら.
062|どの駅で＿いいですか。|どのえきで＿いいですか。|Which station should I get off at?|おりれば おりる おりよう|The conditional 降りれば plus いいですか asks for guidance.
063|このボタンを押す＿、自動でドアが開きます。|このボタンをおす＿、じどうでドアがひらきます。|Whenever you press this button, the door opens automatically.|と のに けれど|と introduces the regular result of pressing the button. のに and けれど signal a contrast instead.
064|時間が＿、手伝えます。|じかんが＿、てつだえます。|If I have time, I can help.|あれば あっても なければ|ある becomes あれば for a positive condition. なければ is the opposite condition.
065|駅に＿、電話してください。|えきに＿、でんわしてください。|When you get to the station, please call me.|ついたら つくと ついても|たら allows a request after the condition. The regular-result と does not normally introduce a request.
066|京都に行く＿、この店がおすすめです。|きょうとにいく＿、このみせがおすすめです。|If you're going to Kyoto, I recommend this shop.|なら たびに ところを|なら takes up a proposed plan before giving relevant advice. たびに means every time.
067|雨が＿、試合は行います。|あめが＿、しあいはおこないます。|Even if it rains, the match will go ahead.|ふっても ふるから ふるまで|ても keeps the result unchanged despite the condition. から would make rain the reason.
068|早く出た＿、電車に間に合わなかった。|はやくでた＿、でんしゃにまにあわなかった。|Even though I left early, I missed the train.|のに から ために|のに signals an unexpected result. Leaving early would normally help you catch the train.
069|今日は休み＿、家でゆっくりします。|きょうはやすみ＿、いえでゆっくりします。|Since it's a day off, I'll relax at home.|なので ので だので|A noun takes な before ので. The whole clause gives a reason.
070|この店は安いし、駅にも近い＿、便利です。|このみせはやすいし、えきにもちかい＿、べんりです。|This shop is cheap and close to the station, so it's convenient.|し たり ながら|Repeated し lists reasons or qualities. It follows a plain adjective directly.
071|少し高い＿、長く使えます。|すこしたかい＿、ながくつかえます。|It's a little expensive, but it will last a long time.|けれど ので ために|けれど contrasts a drawback and a benefit. ので would present the price as the cause.
072|午後は雪が降る＿。|ごごはゆきがふる＿。|It might snow this afternoon.|かもしれません にきまっています ことにしました|かもしれません leaves open the possibility. に決まっています would express a strong conviction.
073|時刻表どおりなら、もうすぐ電車が来る＿です。|じこくひょうどおりなら、もうすぐでんしゃがくる＿です。|If the timetable is right, the train should arrive soon.|はず つもり ため|はず expresses a reasoned expectation based on evidence. つもり would require an intention.
074|天気予報です。明日は晴れる＿。|てんきよほうです。あしたははれる＿。|Here is the weather forecast. It will probably be sunny tomorrow.|でしょう つもりです ことにします|でしょう fits a forecast. The other forms describe intentions or decisions.
075|私はこの町が好き＿思います。|わたしはこのまちがすき＿おもいます。|I think I like this town.|だと なと にと|A positive plain な adjective takes だ before the quotation particle と. Compare 好きな町 before a noun.
076|弟は「明日帰る」＿言いました。|おとうとは「あしたかえる」＿いいました。|My brother said, “I'll come home tomorrow.”|と が の|Use と after quoted speech to connect it to 言う.
077|友達から、駅前に店ができた＿聞きました。|ともだちから、えきまえにみせができた＿ききました。|I heard from a friend that a shop opened by the station.|と を まで|と marks the statement heard. から introduces the source.
078|ニュースによると、明日は雨が＿そうです。|ニュースによると、あしたはあめが＿そうです。|According to the news, it'll rain tomorrow.|ふる ふり ふって|Hearsay attaches そうです to the full plain verb. 降りそうです is an inference from appearances.
079|あの黒い雲を見て。今にも雨が＿そうです。|あのくろいくもをみて。いまにもあめが＿そうです。|Look at those dark clouds. It looks about to rain.|ふり ふる ふった|For visible signs of an imminent action, put the verb stem before そう. 降るそう reports hearsay.
080|うわさでは、あの店は来月閉まる＿。|うわさでは、あのみせはらいげつしまる＿。|Rumour has it that the shop will apparently close next month.|らしい つもりだ ことにした|らしい relays apparently true information indirectly. The other endings express a plan or decision.
081|窓がぬれています。雨が降った＿です。|まどがぬれています。あめがふった＿です。|The window is wet. It appears to have rained.|よう ため つもり|ようです gives a conclusion drawn from evidence. ためです would explain a cause, without the uncertainty.
082|あの建物は昔の学校＿だね。|あのたてものはむかしのがっこう＿だね。|That building looks like an old school, doesn't it?|みたい のみたい なみたい|After a noun, casual みたい attaches directly. The more formal よう would require の.
083|その日が休み＿、確認してください。|そのひがやすみ＿、かくにんしてください。|Please check whether that day is a holiday.|かどうか だかどうか なかどうか|For a present noun predicate drop だ before かどうか. The question has a yes-or-no answer.
084|次の電車が何時に出る＿教えてください。|つぎのでんしゃがなんじにでる＿おしえてください。|Please tell me what time the next train leaves.|か かどうか ことを|何時 already names the missing detail. Use か alone to embed this open question.
085|実は、明日は休み＿。|じつは、あしたはやすみ＿。|Actually, the thing is that tomorrow's a day off.|なんです んです だんです|A noun takes な before explanatory んです. The resulting sequence is なんです.
086|私は弟のために自転車を直して＿。|わたしはおとうとのためにじてんしゃをなおして＿。|I fixed my younger brother's bike for him.|あげました くれました もらいました|The speaker performs a favour for someone else. あげる points away from the speaker.
087|友達が私の荷物を運んで＿。|ともだちがわたしのにもつをはこんで＿。|My friend carried my luggage for me.|くれました あげました もらいました|The friend is the subject and the speaker benefits. くれる points towards the speaker.
088|私は姉に写真を撮って＿。|わたしはあねにしゃしんをとって＿。|I had my older sister take a photo for me.|もらいました くれました あげました|もらう makes the beneficiary the subject. 姉に identifies the person who took the photo.
089|私は先生に作文を直して＿。|わたしはせんせいにさくぶんをなおして＿。|I was fortunate to have my teacher correct my essay.|いただきました くださいました さしあげました|いただく is the humble form of receiving a favour. The teacher as helper is marked with に.
090|先生が私の質問に答えて＿。|せんせいがわたしのしつもんにこたえて＿。|My teacher kindly answered my question.|くださいました いただきました さしあげました|くださる honours the giver of the favour, who is marked by が.
091|恐れ入りますが、もう一度説明して＿。|おそれいりますが、もういちどせつめいして＿。|Excuse me, could you please explain that once more?|いただけませんか いただきました あげませんか|ていただけませんか politely asks to receive help. いただきました would report help already received.
092|私は先生に名前を＿。|わたしはせんせいになまえを＿。|My name was called by the teacher.|よばれました よびました よばせました|呼ぶ becomes 呼ばれる in the passive. 呼ばせる would make someone call a name.
093|私は弟に大切なカメラを＿。|わたしはおとうとにたいせつなカメラを＿。|To my dismay, my brother broke my precious camera.|こわされました こわしました こわれました|This passive puts the affected owner first, marks the doer with に and keeps the damaged camera as the object.
094|母は私に部屋を＿。|はははわたしにへやを＿。|Mum made me tidy the room.|かたづけさせました かたづけました かたづけられました|片付ける becomes 片付けさせる in the causative. に marks the person made to tidy.
095|私は先輩に重い箱を＿。|わたしはせんぱいにおもいはこを＿。|I was made to carry a heavy box by my senior.|はこばされました はこばせました はこびました|運ばされる is the contracted causative passive. 運ばせる would make someone else carry it.
096|父が私に車を運転＿くれました。|ちちがわたしにくるまをうんてん＿くれました。|My father kindly let me drive the car.|させて して されて|させてくれる describes permission received. してくれる would mean Dad did the driving for me.
097|社長は何時にお帰りに＿か。|しゃちょうはなんじにおかえりに＿か。|What time will the company president leave?|なります します ございます|お plus the verb stem and になる honours someone else's action.
098|私が駅までお送り＿。|わたしがえきまでおおくり＿。|I'll see you to the station, if I may.|します になります くださいます|お plus the stem and する humbly describes the speaker's service to someone else.
099|先生は今、職員室に＿。|せんせいはいま、しょくいんしつに＿。|The teacher is in the staffroom now, spoken respectfully.|いらっしゃいます おります まいります|いらっしゃる is the respectful form of いる. おる is humble and 参る describes coming or going.
100|駅までお迎え＿か。|えきまでおむかえ＿か。|Shall I come to meet you at the station?|しましょう になります くださいました|お迎えしましょうか offers the speaker's help. お迎えになります would honour the other person's action.
101|切符は二枚しか＿。|きっぷはにまいしか＿。|There are only two tickets left.|ありません あります ありました|しか requires a negative ending. The whole statement says the quantity is limited.
102|お茶を一杯＿飲みました。|おちゃをいっぱい＿のみました。|I drank just one cup of tea.|だけ しか ずつ|だけ works with a positive ending. しか requires a negative and ずつ distributes amounts.
103|今日は昨日＿寒くないです。|きょうはきのう＿さむくないです。|Today isn't as cold as yesterday.|ほど までに のため|ほど plus a negative means the first item does not reach the comparison standard.
104|あの道よりこの道＿近いです。|あのみちよりこのみち＿ちかいです。|This route is shorter than that one.|のほうが のために にとって|より marks the benchmark. のほうが highlights the route with the greater advantage.
105|夕方になると、急に＿なりました。|ゆうがたになると、きゅうに＿なりました。|When evening came, it suddenly grew cold.|さむく さむいに さむな|Change the final い of 寒い to く before なる.
106|引っ越してから、生活が便利＿なりました。|ひっこしてから、せいかつがべんり＿なりました。|Life became more convenient after I moved.|に く な|A な adjective uses に before なる. The く form is for い adjectives.
107|このケーキは見るからに＿そうです。|このケーキはみるからに＿そうです。|This cake looks delicious at first glance.|おいし おいしい おいしくて|Drop final い before appearance-based そう. おいしいそうです would report what someone said.
108|風で窓が＿。|かぜでまどが＿。|The window opened in the wind.|あきました あけました あけさせました|窓が marks what opened by itself. A person actively opening the window would use 窓を開けました.
`);
export default contrasts;
