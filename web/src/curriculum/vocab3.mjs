// Intermediate vocabulary for use with the N3 course. Each gloss is deliberately short.
// First field: headword, second: reading (- repeats the headword), rest: gloss.
const entries=[];
const group=(t,s)=>{
 for(const row of s.split(/[;\n]/u)){
  if(!row.trim())continue;
  const [word,k,...meaning]=row.trim().split(' ');
  const kana=k==='-'?word:k;
  if(!word||!kana||!meaning.length||!/^[ぁ-ゖァ-ヶー・]+$/u.test(kana))throw Error(row);
  entries.push([word,kana,meaning.join(' ')]);
 }
};
group('Everyday actions',`
扱う あつかう handle or deal with
合わせる あわせる match or adjust
移す うつす move something elsewhere
移る うつる shift or move over
追う おう follow in pursuit
押さえる おさえる hold down
折りたたむ おりたたむ fold up
数える かぞえる count
重なる かさなる overlap
重ねる かさねる stack or layer
固まる かたまる become solid
刻む きざむ finely chop or carve
切れる きれる snap or run out
組み立てる くみたてる assemble
繰り返す くりかえす repeat
加える くわえる add something
削る けずる shave off or cut back
越える こえる cross over
超える こえる exceed
こぼす - spill something
こぼれる - spill out
転ぶ ころぶ trip and fall
避ける さける avoid
支える ささえる support or hold up
指す さす point to
刺す さす pierce or sting
差す さす hold up an umbrella
沈む しずむ sink or set
縛る しばる tie up
占める しめる account for a share
締める しめる tighten or fasten
吸い込む すいこむ breathe in
進める すすめる move something forward
済ませる すませる get something done
滑る すべる slip or slide
揃える そろえる put in order
`);
group('Movement and handling',`
確かめる たしかめる check for sure
畳む たたむ fold
立ち上がる たちあがる stand up
立ち寄る たちよる drop by
試す ためす try something out
近寄る ちかよる come closer
近づける ちかづける bring closer
捕まえる つかまえる catch or grab
捕まる つかまる get caught
つかむ - seize or grasp
突く つく poke or thrust
つなぐ - connect or fasten
つながる - be connected
積む つむ load or pile up
詰める つめる pack tightly
詰まる つまる become blocked
出会う であう encounter
通り過ぎる とおりすぎる pass by
飛び出す とびだす rush out
取り出す とりだす take out
取り付ける とりつける install or attach
流す ながす let flow or play audio
流れる ながれる flow
握る にぎる grasp in the hand
抜く ぬく pull out or omit
抜ける ぬける come out or slip through
塗る ぬる paint or spread on
伸ばす のばす stretch or extend
伸びる のびる grow longer
延ばす のばす postpone or extend time
離す はなす let go of
離れる はなれる move away from
引っ張る ひっぱる pull hard
振り返る ふりかえる look back
踏む ふむ step on
振る ふる shake or wave
曲げる まげる bend something
回す まわす turn or rotate
見送る みおくる see someone off
結ぶ むすぶ tie or link
寄せる よせる draw closer
`);
group('Choices and effort',`
当たる あたる hit or turn out right
当てる あてる guess correctly
慌てる あわてる panic or hurry
失う うしなう lose
疑う うたがう doubt or suspect
奪う うばう take away by force
得る える obtain
選び直す えらびなおす choose again
行う おこなう carry out
抑える おさえる restrain or limit
収める おさめる put away or achieve
思いつく おもいつく think of an idea
思い込む おもいこむ firmly assume
思わず おもわず without thinking
輝く かがやく shine
抱える かかえる carry or face a problem
関わる かかわる be involved with
欠ける かける be lacking
限る かぎる limit or restrict
構う かまう mind or care about
考え直す かんがえなおす reconsider
気に入る きにいる take a liking to
気になる きになる catch one's attention
工夫する くふうする devise a clever way
加わる くわわる join in
探し出す さがしだす find after searching
支払う しはらう pay
失敗する しっぱいする fail or make a mistake
済む すむ be settled or finished
選択する せんたくする select
備える そなえる prepare for
`);
group('Reactions and change',`
耐える たえる endure
助かる たすかる be saved or helped
通じる つうじる be understood or connected
努める つとめる make an effort
整える ととのえる arrange or prepare
整う ととのう be ready or in order
取り戻す とりもどす recover or regain
無くす なくす lose or do away with
悩む なやむ worry or struggle with
慣らす ならす help someone get used to
望む のぞむ hope for or desire
果たす はたす fulfil or accomplish
発見する はっけんする discover
広がる ひろがる spread or expand
広げる ひろげる spread something out
含む ふくむ include or contain
増やす ふやす increase something
減らす へらす reduce something
任せる まかせる entrust
見つめる みつめる gaze at
見直す みなおす review or rethink
目指す めざす aim for
求める もとめる seek or request
許す ゆるす forgive or permit
`);
group('Understanding and communication',`
挨拶 あいさつ greeting
相づち あいづち listener's response
意思 いし intention or will
意識 いしき awareness
印象 いんしょう impression
噂 うわさ rumour
表す あらわす express or represent
表れる あらわれる become apparent
言い訳 いいわけ excuse or justification
言い方 いいかた way of saying something
言い直す いいなおす rephrase
言い出す いいだす bring up a topic
言い合う いいあう argue with each other
受け入れる うけいれる accept
うなずく - nod
打ち合わせ うちあわせ coordination meeting
解釈 かいしゃく interpretation
回答 かいとう response to a question
感想 かんそう personal impression
聞き取る ききとる catch what was said
聞き直す ききなおす ask again or listen again
聞き手 ききて listener
期待 きたい expectation
希望 きぼう hope or preference
議論 ぎろん discussion or debate
疑問 ぎもん doubt or question
口調 くちょう tone of voice
苦情 くじょう complaint
敬語 けいご honorific language
警告 けいこく warning
結論 けつろん conclusion
言語 げんご language
原稿 げんこう manuscript or script
誤解 ごかい misunderstanding
語学 ごがく language study
交換 こうかん exchange
講演 こうえん public lecture
広告 こうこく advertisement
言葉遣い ことばづかい choice of language
主張 しゅちょう assertion
情報 じょうほう information
説得 せっとく persuasion
`);
group('Sharing information',`
指示 しじ instructions
事実 じじつ fact
実際 じっさい reality or actual circumstances
注意 ちゅうい care or warning
通訳 つうやく interpreting speech
伝言 でんごん message to pass on
伝わる つたわる be conveyed
提案 ていあん proposal
問い合わせ といあわせ enquiry
内容 ないよう contents
納得 なっとく acceptance after understanding
話し合い はなしあい discussion
話し手 はなして speaker
反応 はんのう reaction
発表 はっぴょう presentation or announcement
表現 ひょうげん expression
評判 ひょうばん reputation
返答 へんとう answer or response
目的 もくてき purpose
理解 りかい understanding
文句 もんく complaint or objection
明かす あかす reveal
現れる あらわれる appear
聞き返す ききかえす ask someone to repeat
叫ぶ さけぶ shout
しゃべる - chat or talk
勧める すすめる recommend
黙る だまる fall silent
たとえる - compare figuratively
述べる のべる state or express
呼び出す よびだす call someone over
訳す やくす translate
`);
group('Work and careers',`
扱い あつかい treatment or handling
営業 えいぎょう sales or business operations
応募 おうぼ application for a position
会員 かいいん member
解雇 かいこ dismissal from a job
開発 かいはつ development
係員 かかりいん staff member on duty
活動 かつどう activity
管理 かんり management
企業 きぎょう business enterprise
企画 きかく project planning
期限 きげん time limit
技術 ぎじゅつ technology or technique
休暇 きゅうか leave from work
勤務 きんむ work duty
求人 きゅうじん job vacancy
契約 けいやく contract
経営 けいえい running a business
研修 けんしゅう training
効率 こうりつ efficiency
雇用 こよう employment
作業 さぎょう task or operation
採用 さいよう hiring or adoption
資格 しかく qualification
支店 してん branch office
事務 じむ administration
出勤 しゅっきん going to work
就職 しゅうしょく finding employment
職員 しょくいん staff
職場 しょくば workplace
新人 しんじん new recruit
人事 じんじ personnel matters
責任 せきにん responsibility
製品 せいひん manufactured product
専門家 せんもんか specialist
`);
group('Projects and administration',`
退職 たいしょく leaving a job
担当 たんとう being in charge
代表 だいひょう representative
通勤 つうきん commuting to work
定員 ていいん maximum capacity
手続き てつづき procedure or formalities
転職 てんしょく changing careers
取引 とりひき business transaction
日程 にってい schedule
能率 のうりつ work efficiency
販売 はんばい selling goods
部下 ぶか subordinate
目標 もくひょう goal or target
役割 やくわり role
余裕 よゆう time or capacity to spare
利益 りえき profit or benefit
労働 ろうどう labour
案 あん plan or draft
依頼 いらい request or commission
終了 しゅうりょう completion or end
開始 かいし start
完成 かんせい completion of a project
許可 きょか permission
記録 きろく record
検討 けんとう careful consideration
更新 こうしん renewal or update
作成 さくせい creation of a document
人数 にんずう number of people
申請 しんせい formal application
承知 しょうち acknowledgement or acceptance
請求 せいきゅう billing or claim
整理 せいり organisation or sorting
提出 ていしゅつ submission
登録 とうろく registration
報酬 ほうしゅう compensation for work
`);
group('Education and learning',`
暗記 あんき memorisation
生き方 いきかた way of living
一般 いっぱん general public or common usage
入れ物 いれもの container
英会話 えいかい English conversation
応用 おうよう practical application
科目 かもく school subject
学期 がっき school term
学者 がくしゃ scholar
学習 がくしゅう learning
学費 がくひ tuition fees
学部 がくぶ university faculty
学問 がくもん academic study
課題 かだい assigned task or issue
記憶 きおく memory
規則 きそく rule or regulation
基礎 きそ foundation or basics
教材 きょうざい teaching materials
教授 きょうじゅ professor
競争 きょうそう competition
訓練 くんれん practical training
講座 こうざ course of lessons
講師 こうし instructor
校庭 こうてい school yard
黒板 こくばん blackboard
国語 こくご Japanese as a school subject
言い換え いいかえ paraphrase
失点 しってん lost points
自習 じしゅう self-study
辞典 じてん reference dictionary
実験 じっけん experiment
実習 じっしゅう practical course
実力 じつりょく actual ability
出席 しゅっせき attendance
受験 じゅけん sitting an exam
`);
group('Studying and ideas',`
奨学金 しょうがくきん scholarship
進学 しんがく advancing to higher education
成績 せいせき grades or results
専攻 せんこう academic speciality
専門 せんもん field of expertise
単位 たんい unit or academic credit
単語 たんご word
知識 ちしき knowledge
知恵 ちえ wisdom or resourcefulness
通学 つうがく commuting to school
点数 てんすう points or score
独学 どくがく independent study
入試 にゅうし entrance exam
能力 のうりょく ability
不合格 ふごうかく failing an exam
分野 ぶんや field of study
編集 へんしゅう editing
本物 ほんもの genuine article
見本 みほん sample or model
文字 もじ written character
問題集 もんだいしゅう exercise book
例文 れいぶん example sentence
論文 ろんぶん academic paper
理論 りろん theory
解説 かいせつ commentary or explanation
誤り あやまり error
具体的 ぐたいてき concrete or specific
個人 こじん individual
共通 きょうつう shared or in common
基本 きほん foundation or basics
応援 おうえん support or cheering
辞める やめる resign or quit
学ぶ まなぶ learn
`);
group('People and relationships',`
一人暮らし ひとりぐらし living alone
親子 おやこ parent and child
末っ子 すえっこ youngest child
一人っ子 ひとりっこ only child
祖父母 そふぼ grandparents
長男 ちょうなん eldest son
長女 ちょうじょ eldest daughter
双子 ふたご twins
家庭 かてい household or home life
子育て こそだて raising children
離婚 りこん divorce
出産 しゅっさん childbirth
青年 せいねん young adult
老人 ろうじん elderly person
高齢者 こうれいしゃ older person
世代 せだい generation
年齢 ねんれい age
年上 としうえ older person
年下 としした younger person
友人 ゆうじん friend
同級生 どうきゅうせい classmate
お互い おたがい each other
人間 にんげん human being
性格 せいかく personality
付き合う つきあう spend time with or date
付き合い つきあい social relationship
友情 ゆうじょう friendship
出会い であい encounter
別れ わかれ farewell
`);
group('Feelings and behaviour',`
愛情 あいじょう affection
不安 ふあん anxiety
笑い声 わらいごえ sound of laughter
驚き おどろき surprise
悲しみ かなしみ sadness
感情 かんじょう emotion
感謝 かんしゃ gratitude
感動 かんどう being moved emotionally
機嫌 きげん mood or temper
緊張 きんちょう nervousness
好奇心 こうきしん curiosity
自信 じしん confidence
自慢 じまん boasting or pride
失望 しつぼう disappointment
信頼 しんらい trust
責任感 せきにんかん sense of responsibility
態度 たいど attitude
楽しみ たのしみ pleasure or anticipation
努力 どりょく effort
悩み なやみ worry or concern
判断 はんだん judgement
反省 はんせい reflection on mistakes
不満 ふまん dissatisfaction
不思議 ふしぎ mysterious or strange
満足 まんぞく satisfaction
勇気 ゆうき courage
夢 ゆめ dream or ambition
喜び よろこび joy
礼儀 れいぎ manners
わがまま - selfish or wilful
嫌う きらう dislike
慌ただしい あわただしい hectic
落ち着く おちつく calm down
恐れる おそれる fear
感心する かんしんする admire or be impressed
かわいそう - deserving sympathy
かわいがる - show affection to
励ます はげます encourage
褒める ほめる praise
`);
group('Travel and transit',`
行き先 いきさき destination
移動 いどう movement or travel
運休 うんきゅう service suspension
空席 くうせき vacant seat
空車 くうしゃ available taxi or parking space
交通費 こうつうひ travel expenses
航空券 こうくうけん airline ticket
航空会社 こうくうがいしゃ airline
航空便 こうくうびん air mail or flight
高速道路 こうそくどうろ motorway
混雑 こんざつ crowding
最終 さいしゅう last service or final stage
座席 ざせき seat
時刻 じこく time of day
終点 しゅうてん final stop
乗客 じょうきゃく passenger
乗車券 じょうしゃけん passenger ticket
線路 せんろ railway track
速度 そくど speed
遅延 ちえん delay
通路 つうろ aisle or passage
定期券 ていきけん season ticket
停留所 ていりゅうじょ bus or tram stop
鉄道 てつどう railway
`);
group('Exploring and getting around',`
移民 いみん immigrant
裏口 うらぐち back entrance
帰宅 きたく returning home
行列 ぎょうれつ queue or procession
観光客 かんこうきゃく tourist
観光地 かんこうち tourist destination
見学 けんがく educational visit
現地 げんち local area or site
国際 こくさい international
坂道 さかみち slope or inclined path
車内 しゃない inside a vehicle
出国 しゅっこく leaving a country
宿泊 しゅくはく overnight stay
宿 やど lodging
手荷物 てにもつ personal luggage
宿泊費 しゅくはくひ lodging expenses
水族館 すいぞくかん aquarium
滞在 たいざい staying in a place
大通り おおどおり main street
税関 ぜいかん customs
通行止め つうこうどめ road closure
徒歩 とほ on foot
入国 にゅうこく entering a country
場合 ばあい case or situation
便 びん scheduled service
方向 ほうこう direction
歩道 ほどう pavement
満員 まんいん full to capacity
満席 まんせき fully booked
目印 めじるし landmark
名所 めいしょ famous sight
目的地 もくてきち destination
旅行者 りょこうしゃ traveller
列車 れっしゃ train
路線 ろせん transit route
`);
group('Travel verbs and public spaces',`
預金 よきん bank deposit
案内する あんないする guide or show around
歩き回る あるきまわる walk around
急カーブ きゅうカーブ sharp bend
行き止まり いきどまり dead end
追い越す おいこす overtake
追いつく おいつく catch up
下ろす おろす take down or unload
降ろす おろす let a passenger off
往来 おうらい traffic or coming and going
帰り道 かえりみち way home
外出 がいしゅつ going out
外側 そとがわ outer side
川沿い かわぞい along a river
距離 きょり distance
曲がり角 まがりかど street corner
経由 けいゆ via or by way of
見物 けんぶつ sightseeing or watching
広場 ひろば square or plaza
越す こす go beyond or move house
混む こむ be crowded
最寄り もより nearest
進行 しんこう progress or forward movement
周囲 しゅうい surroundings
周辺 しゅうへん surrounding area
出入り でいり entering and leaving
正面 しょうめん front or directly ahead
近道 ちかみち shortcut
近づく ちかづく approach
通過 つうか passing through
通行 つうこう passage or traffic
通す とおす let pass
遠回り とおまわり detour
泊める とめる put someone up overnight
乗り越える のりこえる get over a barrier
乗せる のせる give someone a lift
踏切 ふみきり level crossing
迎え むかえ coming to meet someone
忘れ物 わすれもの item left behind
`);
group('Home and services',`
住宅 じゅうたく housing
管理費 かんりひ maintenance charge
空き部屋 あきべや vacant room
風呂場 ふろば bathing area
階 かい floor or storey
窓口 まどぐち service counter
照明 しょうめい lighting
家電 かでん home appliances
家事 かじ housework
生活費 せいかつひ living expenses
洗剤 せんざい detergent
故障 こしょう breakdown
近隣 きんりん surrounding neighbourhood
住民 じゅうみん resident
騒音 そうおん noise pollution
`);
group('Shopping and money',`
物価 ぶっか cost of goods
費用 ひよう cost or expense
合計 ごうけい total
消費税 しょうひぜい consumption tax
紙幣 しへい banknote
硬貨 こうか coin
貯金 ちょきん savings
両替 りょうがえ money exchange
支払い しはらい payment
家計簿 かけいぼ household account book
予算 よさん budget
収入 しゅうにゅう income
支出 ししゅつ expenditure
借金 しゃっきん debt
無駄 むだ waste
節約 せつやく saving money or resources
新品 しんぴん brand-new article
中古 ちゅうこ second-hand
売り上げ うりあげ sales revenue
商店街 しょうてんがい shopping street
商売 しょうばい trade or business
買い物客 かいものきゃく shopper
返品 へんぴん return of goods
返金 へんきん refund
値上げ ねあげ price increase
値下げ ねさげ price reduction
購入 こうにゅう purchase
品質 ひんしつ quality of goods
在庫 ざいこ stock or inventory
配達 はいたつ delivery
送料 そうりょう delivery charge
発送 はっそう dispatch
`);
group('Food and daily life',`
外食 がいしょく eating out
自炊 じすい cooking for yourself
食卓 しょくたく dining table
食器 しょっき tableware
食材 しょくざい food ingredients
食品 しょくひん food products
調味料 ちょうみりょう seasoning
味噌 みそ miso
豆 まめ beans
麦 むぎ barley or wheat
焼き魚 やきざかな grilled fish
分量 ぶんりょう measured amount
味見 あじみ tasting
栄養 えいよう nutrition
食欲 しょくよく appetite
新鮮 しんせん fresh
生 なま raw or uncooked
濃い こい strong in flavour or colour
冷める さめる cool down
ゆでる - boil food
揚げる あげる deep-fry
炒める いためる stir-fry
腐る くさる go rotten
`);
group('Society and current events',`
世界 せかい world
地域 ちいき region or community
地方 ちほう region outside major cities
都会 とかい big city
都市 とし city
田舎 いなか countryside
地元 じもと local area
人口 じんこう population
国民 こくみん citizens of a country
市民 しみん citizens
政府 せいふ national government
政治家 せいじか politician
大臣 だいじん minister
首相 しゅしょう prime minister
大統領 だいとうりょう president of a country
議員 ぎいん elected assembly member
国会 こっかい national parliament
選挙 せんきょ election
候補者 こうほしゃ candidate
投票 とうひょう vote or ballot
制度 せいど system or institution
権利 けんり right or entitlement
義務 ぎむ duty or obligation
平和 へいわ peace
景気 けいき economic conditions
不景気 ふけいき economic downturn
産業 さんぎょう industry
農業 のうぎょう agriculture
工業 こうぎょう manufacturing industry
貿易 ぼうえき international trade
輸出 ゆしゅつ export
輸入 ゆにゅう import
税金 ぜいきん taxes
記事 きじ article
記者 きしゃ reporter
見出し みだし headline
取材 しゅざい news gathering
事件 じけん incident or case
現場 げんば scene or work site
発生 はっせい occurrence
影響 えいきょう influence or effect
`);
group('Community, environment and change',`
環境 かんきょう environment
地球 ちきゅう Earth
資源 しげん resources
水質 すいしつ water quality
汚染 おせん pollution
温暖化 おんだんか global warming
省エネ しょうエネ energy saving
電力 でんりょく electric power
電気代 でんきだい electricity bill
燃料 ねんりょう fuel
分別 ぶんべつ sorting into categories
回収 かいしゅう collection or retrieval
再利用 さいりよう reuse
容器 ようき container
協力 きょうりょく cooperation
交流 こうりゅう interaction or exchange
参加 さんか participation
団体 だんたい organisation or group
組織 そしき organisation or structure
委員 いいん committee member
役所 やくしょ government office
施設 しせつ facility
設備 せつび equipment or facilities
公共 こうきょう public or communal
利用 りよう use of a service
調査 ちょうさ investigation or survey
対策 たいさく countermeasure
行動 こうどう action or behaviour
改善 かいぜん improvement
変化 へんか change or transformation
増加 ぞうか increase
減少 げんしょう decrease
発展 はってん development or growth
成長 せいちょう growth
進歩 しんぽ progress
実施 じっし implementation
実現 じつげん realisation
現実 げんじつ reality
状況 じょうきょう situation
状態 じょうたい condition or state
可能性 かのうせい possibility
傾向 けいこう trend or tendency
予想 よそう expectation or forecast
`);
group('Nature and trails',`
天候 てんこう weather conditions
予報 よほう forecast
気候 きこう climate
湿度 しつど humidity
梅雨 つゆ rainy season
波 なみ wave
夕日 ゆうひ setting sun
日光 にっこう sunlight
日陰 ひかげ shade from the sun
日差し ひざし sunshine
災害 さいがい natural disaster
洪水 こうずい flood
地面 じめん ground
山頂 さんちょう summit
登山 とざん mountain climbing
登山口 とざんぐち trailhead
山小屋 やまごや mountain hut
頂上 ちょうじょう top or peak
岩 いわ rock
根 ね root
植物 しょくぶつ plant
滝 たき waterfall
景観 けいかん landscape
風景 ふうけい view or scene
流れ ながれ current or flow
眺める ながめる look out over
`);
group('Health and body language',`
体調 たいちょう physical condition
寝不足 ねぶそく lack of sleep
体力 たいりょく physical stamina
体温 たいおん body temperature
姿勢 しせい posture or attitude
姿 すがた appearance or figure
顔色 かおいろ complexion
表情 ひょうじょう facial expression
髪の毛 かみのけ hair on the head
額 ひたい forehead
腰 こし lower back or waist
爪 つめ fingernail
骨 ほね bone
心臓 しんぞう heart
息 いき breath
疲れ つかれ tiredness
痛み いたみ pain
症状 しょうじょう symptom
医師 いし physician
診察 しんさつ medical examination
検査 けんさ inspection or test
治療 ちりょう treatment
保険 ほけん insurance
怪我 けが injury
回復 かいふく recovery
`);
group('Arts and leisure',`
習慣 しゅうかん habit or custom
読書 どくしょ reading for pleasure
作品 さくひん work of art
小説家 しょうせつか novelist
作者 さくしゃ creator or author
読者 どくしゃ reader
文学 ぶんがく literature
詩 し poem
写真家 しゃしんか photographer
撮影 さつえい filming or photography
映像 えいぞう video image
劇場 げきじょう theatre
舞台 ぶたい stage
俳優 はいゆう actor
女優 じょゆう actress
演技 えんぎ acting or performance
演奏 えんそう musical performance
音楽会 おんがくかい concert
歌詞 かし lyrics
観客 かんきゃく audience or spectators
人気 にんき popularity
絵画 かいが painting
美術 びじゅつ fine arts
入場券 にゅうじょうけん admission ticket
祭り まつり festival
行事 ぎょうじ event or ceremony
伝統 でんとう tradition
時代 じだい historical era
芸術 げいじゅつ art
`);
group('Sport, recreation and technology',`
大会 たいかい competition or convention
優勝 ゆうしょう winning a championship
優れる すぐれる excel
勝負 しょうぶ contest
得点 とくてん points scored
競技 きょうぎ competitive event
練習場 れんしゅうじょう practice ground
運転免許 うんてんめんきょ driving licence
休み明け やすみあけ first day back
気晴らし きばらし recreation or diversion
機能 きのう function or feature
操作 そうさ operation of equipment
設定 せってい settings or setup
接続 せつぞく connection
通信 つうしん communication or data transmission
回線 かいせん communication line
充電 じゅうでん battery charging
保存 ほぞん saving or preservation
検索 けんさく search
再生 さいせい playback
録音 ろくおん sound recording
録画 ろくが video recording
画像 がぞう image
字幕 じまく subtitles
返信 へんしん reply to a message
送信 そうしん transmission or sending
`);
group('Describing things',`
粗い あらい rough or coarse
荒い あらい wild or violent
激しい はげしい intense or fierce
鋭い するどい sharp or perceptive
四角い しかくい square
細かい こまかい fine or detailed
固い かたい solid or stiff
まぶしい - dazzling
等しい ひとしい equal
ありがたい - welcome or appreciated
物足りない ものたりない unsatisfying
もったいない - wasteful or too good to waste
だらしない - untidy or careless
みっともない - unseemly or embarrassing
くだらない - silly or worthless
緩い ゆるい loose or relaxed
怪しい あやしい suspicious or doubtful
惜しい おしい a shame or a close miss
`);
group('Character and feelings',`
明らか あきらか evident
いい加減 いいかげん irresponsible or half-hearted
意外 いがい unexpected
意地悪 いじわる mean or unkind
偉い えらい admirable or important
うらやましい - envious
恐ろしい おそろしい frightening
惜しむ おしむ regret losing
おとなしい - quiet or well behaved
穏やか おだやか calm or mild
快適 かいてき comfortable
活発 かっぱつ lively or active
気楽 きらく carefree
気の毒 きのどく unfortunate
苦しい くるしい painful or difficult
悔しい くやしい frustrated after a setback
健康的 けんこうてき healthy in lifestyle
親しい したしい close in friendship
正直 しょうじき honest
心細い こころぼそい uneasy or helpless
心強い こころづよい reassuring
素直 すなお receptive or honest
すばらしい - wonderful
積極的 せっきょくてき proactive
消極的 しょうきょくてき passive or reluctant
退屈 たいくつ bored or tedious
つらい - painful to endure
得意げ とくいげ looking proud
懐かしい なつかしい nostalgic
不幸 ふこう unlucky or unhappy
真面目 まじめ serious or diligent
面倒 めんどう troublesome
落ち込む おちこむ feel down
冷静 れいせい calm and composed
`);
group('Descriptions and evaluation',`
安定 あんてい stability
異常 いじょう abnormality
大げさ おおげさ exaggerated
大幅 おおはば substantial in scale
確実 かくじつ certain or dependable
可能 かのう possible
完全 かんぜん complete or perfect
急 きゅう sudden or steep
巨大 きょだい enormous
強力 きょうりょく powerful
具体性 ぐたいせい specificity
最高 さいこう highest or best
最低 さいてい lowest or worst
様々 さまざま varied
重大 じゅうだい serious or major
重要 じゅうよう important
新た あらた fresh or renewed
深刻 しんこく serious in nature
正式 せいしき formal or official
正確 せいかく accurate
清潔 せいけつ clean or hygienic
盛ん さかん thriving or active
全体的 ぜんたいてき overall
大量 たいりょう large quantity
単純 たんじゅん simple or uncomplicated
適切 てきせつ appropriate
適当 てきとう suitable or careless
独特 どくとく distinctive
平等 びょうどう equal or fair
豊富 ほうふ plentiful
有効 ゆうこう valid or effective
有利 ゆうり advantageous
余分 よぶん extra or excess
立派 りっぱ splendid or admirable
豊か ゆたか rich or abundant
`);
group('Time and frequency',`
あっという間に あっというまに in no time
あらかじめ - in advance
以前 いぜん previously
以後 いご from then on
以来 いらい ever since
一時的 いちじてき temporary
いつでも - at any time
いつの間にか いつのまにか without noticing when
いよいよ - finally or at last
今にも いまにも at any moment
今まで いままで until now
今後 こんご from now on
今回 こんかい this time
先日 せんじつ the other day
かつて - once in the past
近頃 ちかごろ lately
結局 けっきょく in the end
現在 げんざい at present
最初 さいしょ beginning or first
早速 さっそく without delay
しばしば - often
次第に しだいに gradually
すでに - already
すぐに - immediately
そのうち - before long
たった今 たったいま just now
たびたび - repeatedly
たまたま - by chance
つい - unintentionally or just recently
ついに - finally after a long wait
とっくに - long ago already
突然 とつぜん suddenly
普段 ふだん usually
別々に べつべつに separately
めったに - rarely with a negative
やがて - eventually
ようやく - at last
`);
group('Intensity and stance',`
あまりにも - excessively
あんまり - not very with a negative
一応 いちおう for now or just in case
いっぱい - full or a lot
おそらく - probably
かなり - considerably
必ずしも かならずしも not necessarily with a negative
偶然 ぐうぜん by chance
決して けっして never with a negative
結構 けっこう quite or fairly
さすが - as expected of someone
さらに - further or additionally
実に じつに truly
実際に じっさいに in practice
じっくり - carefully without rushing
少しずつ すこしずつ little by little
せっかく - after going to the trouble
そっくり - exactly alike
だいたい - roughly or mostly
大分 だいぶ considerably
確かに たしかに certainly or admittedly
たとえ - even if
ちゃんと - properly
どうしても - no matter what
どうやら - apparently
なんとなく - somehow or for no clear reason
非常に ひじょうに extremely
ほとんど - almost or hardly any
まさか - surely not
まったく - entirely or not at all
まるで - just like or as if
むしろ - rather
わざわざ - going out of one's way
ぐっと - markedly or sharply
`);
group('Connectors, position and quantities',`
あるいは - or alternatively
一方 いっぽう on the other hand
かえって - contrary to expectations
代わりに かわりに instead or in return
きっかけ - trigger or opportunity
結果として けっかとして as a result
けれども - however or although
しかも - moreover
したがって - therefore
つまり - in other words
ところが - however unexpectedly
なぜなら - the reason is
そのため - for that reason
ただし - with the proviso that
ちなみに - incidentally
ですから - therefore
なお - additionally in formal notices
または - or
もしも - if by chance
もしかすると - perhaps
やっぱり - as expected in casual speech
要するに ようするに in short
以上 いじょう at least or the above
以下 いか at most or the following
未満 みまん less than a threshold
以内 いない within a limit
以外 いがい other than
およそ - approximately
約 やく approximately before a number
割合 わりあい proportion
一部 いちぶ one part
全体 ぜんたい whole or entirety
平均 へいきん average
それぞれ - each
ほぼ - almost
数量 すうりょう quantity
多少 たしょう somewhat or a little
範囲 はんい range or scope
程度 ていど degree or extent
条件 じょうけん condition or requirement
`);
group('Verb compounds',`
引き受ける ひきうける accept responsibility for
引き返す ひきかえす turn back
引き起こす ひきおこす cause or trigger
引き出す ひきだす withdraw or draw out
引き続き ひきつづき continuing as before
引き止める ひきとめる hold someone back
引き渡す ひきわたす hand something over
引っ掛かる ひっかかる get caught on something
引っ掛ける ひっかける hook something onto
引っくり返す ひっくりかえす turn something over
引っくり返る ひっくりかえる turn upside down
取り上げる とりあげる take up a topic
取り組む とりくむ tackle a task
取り入れる とりいれる introduce or adopt
取り扱う とりあつかう handle or deal in
取り除く とりのぞく remove or clear away
取り寄せる とりよせる order something in
取り付く とりつく cling to
取りかかる とりかかる begin work on
受け持つ うけもつ be responsible for
受け継ぐ うけつぐ inherit or carry on
請け負う うけおう undertake a job
言い返す いいかえす talk back
言い換える いいかえる put another way
言い切る いいきる state with certainty
言い過ぎる いいすぎる say too much
言い残す いいのこす leave a final message
思い切る おもいきる take a bold step
思い切って おもいきって boldly or after deciding
思い浮かべる おもいうかべる picture in one's mind
思いがけない おもいがけない unexpected or unforeseen
思いやり おもいやり consideration for others
思い出 おもいで recollection
考え方 かんがえかた way of thinking
見上げる みあげる look up at
見下ろす みおろす look down from above
見かける みかける catch sight of
見分ける みわける distinguish between
見比べる みくらべる compare visually
見渡す みわたす look across a wide area
見落とす みおとす overlook a detail
見逃す みのがす miss seeing or let pass
見慣れる みなれる become familiar by sight
見守る みまもる watch over
見習う みならう learn by following an example
見積もる みつもる estimate costs
見込み みこみ prospect or expectation
見当 けんとう rough idea or estimate
`);
group('Relationships and interaction',`
憧れる あこがれる long for or admire
甘える あまえる depend on someone's kindness
争う あらそう argue or compete
打ち明ける うちあける confide in someone
裏切る うらぎる betray
応じる おうじる respond to a request
追いかける おいかける chase after
教わる おそわる learn from someone
おごる - treat someone to a meal
驚かす おどろかす surprise someone
可愛らしい かわいらしい charming or adorable
からかう - tease
気遣う きづかう show concern for
気を配る きをくばる pay attention to someone's needs
気を失う きをうしなう lose consciousness
逆らう さからう go against or disobey
騒ぐ さわぐ make a fuss
従う したがう follow or obey
親しむ したしむ get acquainted with
従える したがえる have someone accompany you
支え合う ささえあう support each other
すれ違う すれちがう pass each other
世話になる せわになる receive someone's help
頼り たより source of support
助け合う たすけあう help each other
だます - deceive
頼もしい たのもしい dependable or reassuring
近所付き合い きんじょづきあい neighbourly relations
付き添う つきそう accompany someone in need
出迎え でむかえ welcome on arrival
出席者 しゅっせきしゃ attendee
慰める なぐさめる comfort someone
仲直り なかなおり making up after a quarrel
仲良し なかよし close friends
憎む にくむ hate
にらむ - glare at
話しかける はなしかける start talking to someone
張り切る はりきる be full of enthusiasm
触れ合う ふれあう interact closely
ほほえむ - smile gently
待たせる またせる keep someone waiting
待ち望む まちのぞむ await eagerly
真似 まね imitation
譲る ゆずる give up one's place
分かり合う わかりあう understand one another
`);
group('Actions and processes',`
当てはまる あてはまる apply or fit a case
当てはめる あてはめる apply to a case
合わせて あわせて in total or together
温まる あたたまる become warm
暖まる あたたまる warm up in the air
生かす いかす put to good use
活躍する かつやくする play an active role
傷む いたむ become damaged or spoil
至る いたる lead or extend to
祈る いのる pray
浮かぶ うかぶ float or come to mind
浮く うく float or stand out
打ち合わせる うちあわせる discuss arrangements
映る うつる appear on a screen
写る うつる appear in a photograph
映す うつす project or reflect
写す うつす copy or photograph
生み出す うみだす produce or create
得意とする とくいとする specialise in
埋める うめる fill in or bury
埋まる うまる become full or buried
裏返す うらがえす turn inside out
映える はえる look striking
追い出す おいだす force out
追い抜く おいぬく overtake or surpass
終える おえる bring to an end
教え方 おしえかた teaching method
収まる おさまる settle down or fit
落ち着かせる おちつかせる calm someone down
訪れる おとずれる visit or arrive
思い当たる おもいあたる recall a possible clue
泳ぎ およぎ swimming style
替える かえる replace one with another
抱く いだく hold a feeling
抱きしめる だきしめる hug tightly
輝き かがやき brilliance or shine
関心 かんしん interest or concern
関係者 かんけいしゃ person involved
隠す かくす conceal
隠れる かくれる hide oneself
囲む かこむ surround
固める かためる make firm or solid
傾く かたむく lean or incline
`);
group('Progress and response',`
叶う かなう come true
叶える かなえる fulfil a wish
枯れる かれる wilt or wither
乾燥 かんそう drying or dryness
気が付く きがつく become aware
気が済む きがすむ feel satisfied
気がする きがする have a feeling
気が合う きがあう get along naturally
気をつかう きをつかう be considerate
気を取り直す きをとりなおす regain composure
気軽 きがる easygoing or informal
気配 けはい sign of someone’s presence
聞き慣れる ききなれる become accustomed to hearing
聞き流す ききながす listen without much attention
刻み きざみ increments or chopped pieces
傷つく きずつく get hurt
傷つける きずつける hurt someone or damage
気を引く きをひく attract attention
効く きく take effect
効かせる きかせる bring into effect
嫌がる いやがる show dislike
組む くむ join or team up
組み合わせる くみあわせる combine
繰り返し くりかえし repetition
狂う くるう go wrong or out of order
経つ たつ pass in time
決意 けつい determination
欠点 けってん shortcoming
蹴る ける kick
削減 さくげん cutback or reduction
凍る こおる freeze
焦げる こげる become burnt
こする - rub or scrub
断り ことわり refusal or prior notice
転がる ころがる roll along
混ざる まざる become mixed
叫び声 さけびごえ shout or scream
支払い方法 しはらいほうほう payment method
仕上げる しあげる finish off a task
調べ直す しらべなおす examine again
知らせ しらせ news or notification
仕方 しかた way of doing something
仕方がない しかたがない it cannot be helped
`);
group('Technology and practical choices',`
画質 がしつ picture quality
音質 おんしつ sound quality
番号札 ばんごうふだ numbered ticket
端末 たんまつ terminal or device
機器 きき device or equipment
機材 きざい equipment for a task
容量 ようりょう capacity
電球 でんきゅう light bulb
電池切れ でんちぎれ dead battery
停電 ていでん power cut
故障中 こしょうちゅう out of order
修正 しゅうせい revision or correction
削除 さくじょ deletion
変更点 へんこうてん change from the previous version
案内図 あんないず layout map
解約 かいやく ending a contract
解除 かいじょ release or cancellation
不具合 ふぐあい malfunction
電源を切る でんげんをきる switch the power off
電話を切る でんわをきる hang up the phone
問い合わせる といあわせる enquire
上達 じょうたつ improvement in skill
貸し出し かしだし lending service
返却 へんきゃく return of borrowed items
説明書 せつめいしょ instruction manual
整理券 せいりけん numbered entry ticket
乗車 じょうしゃ boarding a vehicle
乗り切る のりきる get through a difficulty
回数 かいすう number of times
回数券 かいすうけん book of tickets
時差 じさ time difference
乗務員 じょうむいん crew member
駅構内 えきこうない inside a station
最終便 さいしゅうびん last scheduled service
車道 しゃどう roadway
曲線 きょくせん curved line
片側 かたがわ one side
両側 りょうがわ both sides
右側 みぎがわ right-hand side
左側 ひだりがわ left-hand side
地下道 ちかどう underground passage
乗り込む のりこむ get into a vehicle
`);
group('Nouns for argument and explanation',`
相違 そうい difference or discrepancy
案外 あんがい unexpectedly
相変わらず あいかわらず as usual or still
合図 あいず signal or cue
明かり あかり light or illumination
明け方 あけがた daybreak
悪影響 あくえいきょう negative influence
足元 あしもと the area around one's feet
後回し あとまわし postponement
辺り あたり surrounding area or vicinity
穴 あな hole or gap
一面 いちめん one aspect or entire surface
一生 いっしょう a lifetime
一種 いっしゅ one type
一段と いちだんと even more
一般的 いっぱんてき general or typical
一流 いちりゅう first-rate
移転 いてん relocation
位置 いち position or location
異なる ことなる differ in nature
違い ちがい difference
印象的 いんしょうてき memorable or striking
裏側 うらがわ reverse side
売れ行き うれゆき how well something sells
噂話 うわさばなし gossip
運 うん luck
運営 うんえい running an organisation
影 かげ shadow
延期 えんき postponement
演説 えんぜつ public speech
延長 えんちょう extension
大勢 おおぜい many people
大半 たいはん majority or most
思い込み おもいこみ fixed assumption
おしゃれ - stylish or fashionable
および - and in formal writing
恩 おん debt of gratitude
温度 おんど temperature
会費 かいひ membership fee
`);
group('Contemporary vocabulary',`
アイデア - idea
アドバイス - advice
アナウンス - public announcement
イメージ - image or impression
インタビュー - interview
ウイルス - virus
エネルギー - energy
エリア - area
エンジン - engine
オフィス - office
オンライン - online
オープン - opening for business
カタログ - catalogue
カバー - cover
カード - card
ガイド - guide
キャンセル - cancellation
キャンプ - camping
キロメートル - kilometre
クラスメート - classmate
クリーニング - dry cleaning
グループ - group
ケース - case or example
コース - course or route
コーチ - coach
コスト - cost
コミュニケーション - communication
コンサート - concert
サービス - service
サイン - signature or sign
サークル - hobby or student club
システム - system
シャッター - camera or shop shutter
ショップ - shop
シリーズ - series
スキー - skiing
スケジュール - schedule
スタイル - style
スタート - start
ストレス - stress
スピーチ - speech
セール - sale
センター - centre
ソフト - software
タイトル - title
ダウンロード - download
チャンス - chance
`);
group('Media, community and recreation',`
チャンネル - broadcast channel
チーム - team
テーマ - theme or subject
デザイン - design
データ - data
トラブル - problem or trouble
ドライブ - drive for pleasure
ネット - internet or net
ハイキング - hiking
パスワード - password
パート - part-time work
ビジネス - business
ビデオ - video or recording
ファイル - file
ファン - enthusiast or fan
プラン - plan or package
プロ - professional
プログラム - programme or computer program
ボランティア - volunteer work
ポイント - point or key detail
マナー - manners
モデル - model
ユニーク - distinctive
ライバル - rival
レベル - level
レポート - report or assignment
ログイン - signing in
イベント - event
クレジットカード - credit card
コンクール - contest or competition
サークル活動 サークルかつどう club activities
サポート - support
サンプル - sample
スタッフ - staff members
ストーリー - story or plot
スマートフォン - smartphone
セミナー - seminar
ツアー - organised tour
デジタル - digital
ノートパソコン - laptop
パンフレット - leaflet or brochure
ホームページ - website
リズム - rhythm
リサイクル - recycling
`);
group('Beyond the basics',`
解決 かいけつ solution
開会 かいかい opening of a meeting
開催 かいさい holding an event
開催地 かいさいち host city or location
開店 かいてん opening a shop
開始時刻 かいしじこく starting time
会話力 かいわりょく conversational ability
絵本 えほん picture book
海外旅行 かいがいりょこう travel abroad
快晴 かいせい clear weather
化学 かがく chemistry
確率 かくりつ probability
拡大 かくだい expansion
学歴 がくれき educational background
欠席 けっせき absence from a meeting or class
学年 がくねん year at school
課外活動 かがいかつどう extracurricular activities
価値 かち value or worth
型 かた model or type
片方 かたほう one of a pair
活気 かっき liveliness
勝手 かって one's own convenience
仮 かり provisional arrangement
仮に かりに supposing or temporarily
髪型 かみがた hairstyle
感覚 かんかく sense or sensation
感激 かんげき deep emotion
観察 かんさつ observation
観点 かんてん viewpoint
管理人 かんりにん caretaker or manager
関連 かんれん connection or relevance
記憶力 きおくりょく memory ability
記念 きねん commemoration
記念品 きねんひん commemorative gift
期間 きかん period of time
機関 きかん institution or agency
規模 きぼ scale or scope
規定 きてい regulation
議題 ぎだい topic for discussion
疑問点 ぎもんてん point in question
基本的 きほんてき basic
気温差 きおんさ difference in temperature
緊急 きんきゅう urgent
`);
group('Public affairs and planning',`
近代 きんだい modern era
現在地 げんざいち current location
現代 げんだい present age
現状 げんじょう current state
具体例 ぐたいれい concrete example
計算 けいさん calculation
結果的に けっかてきに as it turned out
結局のところ けっきょくのところ when all is said and done
原則 げんそく principle or general rule
原料 げんりょう raw material
呼吸 こきゅう breathing
交通量 こうつうりょう traffic volume
合格者 ごうかくしゃ successful candidate
効果 こうか effect or result
効果的 こうかてき effective
公共交通機関 こうきょうこうつうきかん public transport
好み このみ taste or preference
国境 こっきょう national border
個性 こせい individuality
この頃 このごろ these days
今月中 こんげつちゅう by the end of this month
今のところ いまのところ as things stand
今度こそ こんどこそ this time for sure
採点 さいてん grading or marking
最低限 さいていげん bare minimum
再開 さいかい resumption
再会 さいかい reunion
再度 さいど once again
作家 さっか author
差 さ difference or gap
左右 さゆう left and right or influence
才能 さいのう talent
参考 さんこう reference or guidance
参考書 さんこうしょ study guide
賛否 さんぴ approval and opposition
参加者 さんかしゃ participant
示す しめす indicate or show
支援 しえん assistance
事前 じぜん beforehand
事後 じご after the event
事業 じぎょう business or project
時期 じき time or season for something
時給 じきゅう hourly wage
時代遅れ じだいおくれ out of date
実用的 じつようてき practical
事態 じたい state of affairs
`);
group('Assessment and discussion',`
実物 じつぶつ actual object
実行 じっこう carrying out a plan
実験室 じっけんしつ laboratory
実感 じっかん real feeling or awareness
視点 してん point of view
自動 じどう automatic operation
自動的 じどうてき automatic
自分自身 じぶんじしん oneself
締切日 しめきりび closing date
事情 じじょう circumstances
社会人 しゃかいじん working adult
写真集 しゃしんしゅう photography book
集中 しゅうちゅう concentration
集中力 しゅうちゅうりょく ability to concentrate
需要 じゅよう demand
種類 しゅるい kind or category
手段 しゅだん means or method
出版 しゅっぱん publishing
出身 しゅっしん place of origin
出身地 しゅっしんち home town
習得 しゅうとく acquisition of a skill
順番 じゅんばん turn or order
順序 じゅんじょ sequence
詳細 しょうさい details
証明 しょうめい proof
証明書 しょうめいしょ certificate
消費者 しょうひしゃ consumer
商業 しょうぎょう commerce
少数 しょうすう minority
進路 しんろ future course or career path
信用 しんよう credit or trust
心理 しんり psychology
水準 すいじゅん standard or level
数字 すうじ numeral or figure
成分 せいぶん component or ingredient
制限 せいげん restriction
性質 せいしつ nature or property
生産 せいさん production
成功 せいこう success
精神 せいしん mind or spirit
世界中 せかいじゅう around the world
世間 せけん society at large
設計 せっけい design or planning
`);
group('Abstract language',`
想像 そうぞう imagination
創造 そうぞう creation
相当 そうとう considerable
存在 そんざい existence
尊敬 そんけい respect
損 そん loss or disadvantage
損害 そんがい damage or losses
態度を取る たいどをとる adopt an attitude
対象 たいしょう target or subject
対応 たいおう response or handling
代表者 だいひょうしゃ representative person
立場 たちば standpoint or position
担当者 たんとうしゃ person in charge
単に たんに merely
地域社会 ちいきしゃかい local community
知人 ちじん acquaintance
知能 ちのう intelligence
中心 ちゅうしん centre or focus
長所 ちょうしょ strong point
短所 たんしょ weak point
通知 つうち notification
手順 てじゅん order of steps
展開 てんかい development or unfolding
特徴 とくちょう characteristic
得 とく benefit or advantage
年代 ねんだい decade or age group
年度 ねんど financial or school year
発想 はっそう idea or way of thinking
比較 ひかく comparison
表面 ひょうめん surface
評価 ひょうか assessment
部分 ぶぶん part or portion
分類 ぶんるい classification
分析 ぶんせき analysis
方向性 ほうこうせい overall direction
方針 ほうしん policy or course of action
報道 ほうどう news reporting
未来 みらい future
魅力 みりょく appeal or charm
目的意識 もくてきいしき sense of purpose
役目 やくめ duty or function
様子 ようす appearance or state
要求 ようきゅう demand or request
用意 ようい preparation or provision
理想 りそう ideal
両方 りょうほう both
例外 れいがい exception
連続 れんぞく succession
話し合う はなしあう discuss together
`);
export default entries;
