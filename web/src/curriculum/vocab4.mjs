// Common words for the N4 practice band. One everyday sense per entry.
const list = []
function add(rows){
 for(const row of rows.trim().split('\n')){
  const [jp,...gloss]=row.trim().split(' '), [written,kana=written]=jp.split('/')
  list.push([written,kana,gloss.join(' ')])
 }
}
// People, relationships and households
add(`
相手/あいて other person
赤ちゃん/あかちゃん baby
赤ん坊/あかんぼう infant
お子さん/おこさん someone else’s child
息子/むすこ son
娘/むすめ daughter
お嬢さん/おじょうさん someone’s daughter
息子さん/むすこさん someone’s son
祖父/そふ my grandfather
祖母/そぼ my grandmother
孫/まご grandchild
叔父/おじ parent’s younger brother
叔母/おば parent’s younger sister
いとこ cousin
おじさん middle-aged man
おばさん middle-aged woman
親/おや parent
両親/りょうしん both parents
兄弟/きょうだい siblings
姉妹/しまい sisters
家内/かない my wife
主人/しゅじん my husband
妻/つま wife
夫/おっと husband
夫婦/ふうふ married couple
ご主人/ごしゅじん someone’s husband
奥さん/おくさん someone’s wife
男性/だんせい man
女性/じょせい woman
彼/かれ he
彼女/かのじょ she
恋人/こいびと romantic partner
親友/しんゆう close friend
仲間/なかま companion
知り合い/しりあい acquaintance
先輩/せんぱい senior colleague
後輩/こうはい junior colleague
同僚/どうりょう coworker
近所/きんじょ neighbourhood
近所の人/きんじょのひと neighbour
皆さん/みなさん everyone
自分/じぶん oneself
僕/ぼく I, informal masculine
私たち/わたしたち we
大人/おとな adult
若者/わかもの young person
子/こ child
高校生/こうこうせい senior high school student
中学生/ちゅうがくせい junior high school student
親戚/しんせき relative
`)
// Invitations, social exchanges and manners
add(`
あいさつ greeting
お礼/おれい thanks
お返し/おかえし return gift
お見舞い/おみまい visit to someone unwell
お祝い/おいわい celebration gift
お土産/おみやげ souvenir
お宅/おたく your home
ご存じ/ごぞんじ knowing, respectful
お気に入り/おきにいり favourite
おかげ thanks to
久しぶり/ひさしぶり first time in a while
ご無沙汰/ごぶさた long silence
返事/へんじ reply
連絡/れんらく contact
紹介/しょうかい introduction
約束/やくそく promise
招待/しょうたい invitation
相談/そうだん consultation
案内/あんない guidance
招待状/しょうたいじょう invitation card
待ち合わせ/まちあわせ meeting by arrangement
一緒/いっしょ together
世話/せわ care of someone
手伝い/てつだい help
助け/たすけ help in trouble
気持ち/きもち feeling
気分/きぶん mood
心/こころ heart or mind
笑顔/えがお smile
涙/なみだ tear
心配/しんぱい worry
安心/あんしん peace of mind
無理/むり unreasonable demand
遠慮/えんりょ restraint
迷惑/めいわく trouble caused to others
けんか quarrel
うそ lie
本当/ほんとう truth
冗談/じょうだん joke
秘密/ひみつ secret
うわさ rumour
話題/わだい topic of conversation
会話/かいわ conversation
意見/いけん opinion
賛成/さんせい agreement
反対/はんたい opposition
理由/りゆう reason
都合/つごう availability
用事/ようじ errand
機会/きかい opportunity
`)
// Everyday actions, giving and receiving
add(`
会う/あう meet someone
合う/あう suit or fit
挨拶する/あいさつする greet
誘う/さそう invite along
招く/まねく invite over
訪ねる/たずねる visit someone
尋ねる/たずねる ask
寄る/よる stop by
集まる/あつまる gather together
集める/あつめる collect
迎える/むかえる welcome
連れる/つれる take someone along
送る/おくる send
届ける/とどける deliver
届く/とどく reach a destination
もらう receive
くれる give to me
あげる give to someone
差し上げる/さしあげる give humbly
いただく receive humbly
くださる give respectfully
いらっしゃる be, come or go respectfully
おっしゃる say respectfully
召し上がる/めしあがる eat or drink respectfully
なさる do respectfully
いたす do humbly
参る/まいる go or come humbly
申す/もうす say humbly
伺う/うかがう visit or ask humbly
拝見する/はいけんする look at humbly
おる be humbly
ご覧になる/ごらんになる see respectfully
存じる/ぞんじる know humbly
承知する/しょうちする agree formally
祝う/いわう celebrate
謝る/あやまる apologise
断る/ことわる turn down
頼む/たのむ request
頼る/たよる rely on
助ける/たすける help someone
手伝う/てつだう lend a hand
守る/まもる protect
貸す/かす lend
借りる/かりる borrow
返す/かえす give back
預ける/あずける leave in someone’s care
預かる/あずかる take into safekeeping
渡す/わたす hand over
分ける/わける share out
配る/くばる distribute
`)
// Changes and actions around the house
add(`
開く/あく open by itself
開ける/あける open something
閉まる/しまる close by itself
閉める/しめる close something
つく come on, of a light
つける switch on
消える/きえる go out, disappear
消す/けす turn off
動く/うごく move by itself
動かす/うごかす move something
壊れる/こわれる break down
壊す/こわす break something
割れる/われる shatter
割る/わる split something
折れる/おれる snap or break
折る/おる fold
落ちる/おちる fall
落とす/おとす drop something
倒れる/たおれる fall over
倒す/たおす knock down
汚れる/よごれる get dirty
汚す/よごす make dirty
片付く/かたづく become tidy
片付ける/かたづける tidy up
直る/なおる be repaired
直す/なおす fix
並ぶ/ならぶ line up
並べる/ならべる arrange in a row
掛かる/かかる take time or cost
掛ける/かける hang something
置く/おく put in position
入れる/いれる put in
出す/だす take out
捨てる/すてる throw away
拾う/ひろう pick up
探す/さがす search for
見つける/みつける find
見つかる/みつかる be found
取り替える/とりかえる replace
しまう put away
磨く/みがく polish
洗う/あらう wash
拭く/ふく wipe
掃く/はく sweep
乾く/かわく become dry
乾かす/かわかす dry something
ぬれる get wet
干す/ほす hang out to dry
包む/つつむ wrap
運ぶ/はこぶ carry
`)
// Decisions, emotion and thought
add(`
思う/おもう think
思い出す/おもいだす remember
考える/かんがえる consider
信じる/しんじる believe
知る/しる get to know
調べる/しらべる investigate
比べる/くらべる compare
選ぶ/えらぶ choose
決める/きめる decide
決まる/きまる be decided
変える/かえる change something
変わる/かわる change by itself
間違える/まちがえる make a mistake
間違う/まちがう be mistaken
答える/こたえる answer a question
説明する/せつめいする explain
伝える/つたえる pass on a message
知らせる/しらせる inform
気付く/きづく notice
気にする/きにする be bothered by
楽しむ/たのしむ enjoy
喜ぶ/よろこぶ be pleased
笑う/わらう laugh
泣く/なく cry
怒る/おこる get angry
驚く/おどろく be surprised
びっくりする get a shock
恥ずかしがる/はずかしがる act shy
困る/こまる be in trouble
苦しむ/くるしむ suffer
疲れる/つかれる become tired
慣れる/なれる get used to
飽きる/あきる get bored with
迷う/まよう lose one’s way
願う/ねがう wish
諦める/あきらめる give up
頑張る/がんばる do one’s best
気を付ける/きをつける take care
安心する/あんしんする feel relieved
心配する/しんぱいする worry about
ほめる praise
叱る/しかる scold
見える/みえる be visible
聞こえる/きこえる be audible
似る/にる resemble
覚える/おぼえる memorise
忘れる/わすれる forget
感じる/かんじる feel
理解する/りかいする understand
認める/みとめる acknowledge
`)
// Home, furniture and clothing
add(`
生活/せいかつ daily life
暮らし/くらし way of life
家賃/やちん rent
住所/じゅうしょ address
引っ越し/ひっこし moving house
建物/たてもの building
マンション apartment block
アパート flat
一戸建て/いっこだて detached house
玄関/げんかん entrance hall
階段/かいだん stairs
廊下/ろうか corridor
居間/いま living room
台所/だいどころ kitchen
寝室/しんしつ bedroom
和室/わしつ Japanese-style room
洋室/ようしつ Western-style room
押し入れ/おしいれ built-in cupboard
屋上/おくじょう rooftop
屋根/やね roof
天井/てんじょう ceiling
壁/かべ wall
床/ゆか floor
畳/たたみ tatami mat
障子/しょうじ paper sliding screen
布団/ふとん futon
枕/まくら pillow
毛布/もうふ blanket
棚/たな shelf
引き出し/ひきだし drawer
鏡/かがみ mirror
家具/かぐ furniture
道具/どうぐ tool
洗濯機/せんたくき washing machine
冷蔵庫/れいぞうこ fridge
電子レンジ/でんしレンジ microwave oven
暖房/だんぼう heating
冷房/れいぼう air conditioning
エアコン air conditioner
掃除機/そうじき vacuum cleaner
電灯/でんとう lamp
水道/すいどう water supply
鍵/かぎ key
ごみ rubbish
ごみ箱/ごみばこ rubbish bin
石けん/せっけん soap
歯ブラシ/はブラシ toothbrush
タオル towel
カーテン curtain
ベランダ balcony
`)
add(`
着物/きもの kimono
洋服/ようふく Western clothes
上着/うわぎ jacket
下着/したぎ underwear
背広/せびろ business suit
手袋/てぶくろ gloves
靴下/くつした socks
帽子/ぼうし hat
浴衣/ゆかた light cotton kimono
指輪/ゆびわ ring
腕時計/うでどけい wristwatch
眼鏡/めがね glasses
財布/さいふ wallet
袋/ふくろ bag
ひも string
ボタン button
サイズ size
形/かたち shape
柄/がら pattern
色/いろ colour
茶色/ちゃいろ brown
黄色/きいろ yellow
緑/みどり green
紫/むらさき purple
灰色/はいいろ grey
金色/きんいろ gold colour
銀色/ぎんいろ silver colour
着る/きる wear on the upper body
履く/はく wear on the feet
かぶる put on a hat
脱ぐ/ぬぐ take clothes off
着替える/きがえる change clothes
似合う/にあう look good on someone
太る/ふとる put on weight
やせる lose weight
引っ越す/ひっこす move house
建つ/たつ be built
建てる/たてる build
住む/すむ live somewhere
暮らす/くらす lead a life
泊まる/とまる stay overnight
起こす/おこす wake someone
寝坊/ねぼう oversleeping
眠る/ねむる go to sleep
過ごす/すごす spend time
掃除/そうじ cleaning
洗濯/せんたく laundry
留守/るす absence from home
留守番/るすばん looking after a house
支度/したく getting ready
`)
// Food, eating out and shopping
add(`
食事/しょくじ meal
朝食/ちょうしょく breakfast
昼食/ちゅうしょく lunch
夕食/ゆうしょく evening meal
おかず side dish
弁当/べんとう packed lunch
おにぎり rice ball
和食/わしょく Japanese food
洋食/ようしょく Western food
刺身/さしみ sashimi
納豆/なっとう fermented soybeans
豆腐/とうふ tofu
米/こめ uncooked rice
小麦粉/こむぎこ flour
材料/ざいりょう ingredients
牛肉/ぎゅうにく beef
豚肉/ぶたにく pork
鶏肉/とりにく chicken meat
卵/たまご egg
野菜/やさい vegetables
果物/くだもの fruit
玉ねぎ/たまねぎ onion
大根/だいこん daikon radish
にんじん carrot
じゃがいも potato
ぶどう grapes
みかん mandarin
いちご strawberry
砂糖/さとう sugar
塩/しお salt
しょうゆ soy sauce
みそ bean paste
油/あぶら cooking oil
味/あじ taste
におい smell
お菓子/おかし sweets
和菓子/わがし traditional sweets
飲み物/のみもの drink
お湯/おゆ hot water
氷/こおり ice
紅茶/こうちゃ black tea
お酒/おさけ alcohol
調理/ちょうり food preparation
皿/さら plate
茶わん/ちゃわん rice bowl
箸/はし chopsticks
包丁/ほうちょう kitchen knife
鍋/なべ cooking pot
缶/かん can
瓶/びん bottle
`)
add(`
焼く/やく grill
煮る/にる simmer
切る/きる cut
混ぜる/まぜる mix
沸く/わく come to the boil
沸かす/わかす boil water
温める/あたためる heat up
冷える/ひえる get cold
冷やす/ひやす chill
残す/のこす leave behind
残る/のこる remain
足りる/たりる be enough
足す/たす add
減る/へる decrease
増える/ふえる increase
売れる/うれる sell well
払う/はらう pay
取り消す/とりけす cancel
注文/ちゅうもん order
予約/よやく reservation
料金/りょうきん charge
値段/ねだん price
価格/かかく selling price
会計/かいけい bill
お釣り/おつり change from a purchase
現金/げんきん cash
小銭/こぜに coins
代金/だいきん payment
品物/しなもの goods
商品/しょうひん product
売り場/うりば sales floor
市場/いちば market
店員/てんいん shop assistant
お客様/おきゃくさま customer
売り切れ/うりきれ sold out
割引/わりびき discount
無料/むりょう free of charge
有料/ゆうりょう requiring payment
半額/はんがく half price
領収書/りょうしゅうしょ receipt for payment
レシート till receipt
レジ checkout
値札/ねふだ price tag
おすすめ recommendation
メニュー menu
定食/ていしょく set meal
食堂/しょくどう canteen
喫茶店/きっさてん coffee shop
席/せき seat
禁煙/きんえん no smoking
`)
// Travel, timetables and getting around
add(`
旅行/りょこう trip
観光/かんこう sightseeing
出発/しゅっぱつ departure
到着/とうちゃく arrival
出張/しゅっちょう business trip
帰国/きこく return to one’s country
国内/こくない within the country
海外/かいがい overseas
外国/がいこく foreign country
空港/くうこう airport
港/みなと port
船/ふね boat
新幹線/しんかんせん bullet train
地下鉄/ちかてつ underground railway
特急/とっきゅう limited express
急行/きゅうこう express train
普通/ふつう ordinary or local service
快速/かいそく rapid service
各駅停車/かくえきていしゃ all-stations train
始発/しはつ first departure
終電/しゅうでん last train
電車/でんしゃ train
汽車/きしゃ steam train
乗り物/のりもの vehicle
オートバイ motorcycle
自転車/じてんしゃ bicycle
乗り場/のりば boarding point
駅員/えきいん station attendant
切符/きっぷ ticket
片道/かたみち one way
往復/おうふく round trip
改札口/かいさつぐち ticket gate
ホーム train platform
時刻表/じこくひょう timetable
乗り換え/のりかえ transfer
指定席/していせき reserved seat
自由席/じゆうせき unreserved seat
運転手/うんてんしゅ driver
運転/うんてん driving
運賃/うんちん fare
交通/こうつう traffic
渋滞/じゅうたい traffic jam
事故/じこ accident
駐車場/ちゅうしゃじょう car park
荷物/にもつ luggage
旅館/りょかん Japanese inn
温泉/おんせん hot spring
旅/たび journey
パスポート passport
お祭り/おまつり festival
`)
add(`
急ぐ/いそぐ hurry
間に合う/まにあう make it in time
遅れる/おくれる be late
進む/すすむ move forward
曲がる/まがる turn
渡る/わたる cross
通る/とおる pass through
通う/かよう commute regularly
戻る/もどる return
戻す/もどす put back
向かう/むかう head towards
出かける/でかける go out
乗る/のる get on
乗り換える/のりかえる change trains
降りる/おりる get off
乗り遅れる/のりおくれる miss a departure
着く/つく arrive
止まる/とまる stop moving
止める/とめる stop something
過ぎる/すぎる go past
登る/のぼる climb
下りる/おりる go down
上がる/あがる go up
下がる/さがる go down in level
上げる/あげる raise
下げる/さげる lower
歩く/あるく walk
走る/はしる run
飛ぶ/とぶ fly
込む/こむ become crowded
すく become less crowded
道路/どうろ road
交差点/こうさてん crossroads
信号/しんごう traffic light
横断歩道/おうだんほどう pedestrian crossing
橋/はし bridge
坂/さか slope
角/かど corner
通り/とおり street
道順/みちじゅん directions
場所/ばしょ place
近く/ちかく nearby
向こう/むこう over there
途中/とちゅう on the way
周り/まわり surroundings
向かい/むかい facing across
真ん中/まんなか middle
隅/すみ inside corner
表/おもて front side
裏/うら back side
`)
// Work, digital life and public services
add(`
仕事/しごと work
会社員/かいしゃいん company employee
社長/しゃちょう company president
部長/ぶちょう department head
課長/かちょう section manager
上司/じょうし boss
事務所/じむしょ office
受付/うけつけ reception desk
本社/ほんしゃ head office
工場/こうじょう factory
店長/てんちょう shop manager
公務員/こうむいん civil servant
研究者/けんきゅうしゃ researcher
仕事場/しごとば workplace
職業/しょくぎょう occupation
関係/かんけい relationship
会議/かいぎ meeting
会議室/かいぎしつ meeting room
予定/よてい schedule
計画/けいかく plan
準備/じゅんび preparation
報告/ほうこく report
説明/せつめい explanation
資料/しりょう reference materials
書類/しょるい paperwork
用紙/ようし form
封筒/ふうとう envelope
切手/きって postage stamp
はがき postcard
郵便/ゆうびん post
郵便局/ゆうびんきょく post office
郵便番号/ゆうびんばんごう postcode
市役所/しやくしょ city hall
区役所/くやくしょ ward office
警察/けいさつ police
交番/こうばん police box
銀行/ぎんこう bank
口座/こうざ bank account
給料/きゅうりょう salary
残業/ざんぎょう overtime
アルバイト part-time job
面接/めんせつ job interview
会場/かいじょう venue
駐輪場/ちゅうりんじょう cycle parking
工事/こうじ construction work
修理/しゅうり repair
連休/れんきゅう consecutive days off
休日/きゅうじつ day off
平日/へいじつ weekday
締め切り/しめきり deadline
`)
add(`
働く/はたらく work for a living
勤める/つとめる work for an organisation
やめる give up or quit
休む/やすむ take time off
始める/はじめる start something
始まる/はじまる begin
終わる/おわる finish
続く/つづく continue
続ける/つづける keep doing
申し込む/もうしこむ apply
受け付ける/うけつける accept an application
受け取る/うけとる receive something
払込用紙/はらいこみようし payment slip
確認/かくにん confirmation
変更/へんこう alteration
案内所/あんないじょ information desk
番号/ばんごう number
印刷/いんさつ printing
印鑑/いんかん personal seal
名前/なまえ name
名字/みょうじ surname
住所録/じゅうしょろく address book
地図/ちず map
記入/きにゅう filling in a form
方法/ほうほう method
使い方/つかいかた how to use
機械/きかい machine
画面/がめん screen
写真/しゃしん photograph
動画/どうが video clip
音声/おんせい audio
電池/でんち battery
電話番号/でんわばんごう telephone number
携帯電話/けいたいでんわ mobile phone
電波/でんぱ radio signal
パソコン personal computer
プリンター printer
コピー copy
キーボード keyboard
メール email
アドレス address for email or web
インターネット internet
スマホ smartphone
アプリ app
メッセージ message
ニュース news
番組/ばんぐみ programme
放送/ほうそう broadcast
返事をする/へんじをする give a reply
電源/でんげん power supply
`)
// Study, hobbies and arts
add(`
予習/よしゅう lesson preparation
復習/ふくしゅう revision
授業/じゅぎょう lesson
講義/こうぎ lecture
宿題/しゅくだい homework
教科書/きょうかしょ textbook
教室/きょうしつ classroom
小学校/しょうがっこう primary school
中学校/ちゅうがっこう junior high school
高校/こうこう senior high school
大学生/だいがくせい university student
大学院/だいがくいん graduate school
教育/きょういく education
研究/けんきゅう research
留学/りゅうがく study abroad
入学/にゅうがく school enrolment
卒業/そつぎょう graduation
試験/しけん examination
結果/けっか result
問題/もんだい question or problem
質問/しつもん question to someone
答え/こたえ answer
点/てん point or mark
合格/ごうかく passing an exam
練習/れんしゅう practice
間違い/まちがい mistake
正解/せいかい correct answer
言葉/ことば word
発音/はつおん pronunciation
文法/ぶんぽう grammar
漢字/かんじ Chinese character
読み方/よみかた way to read
意味/いみ meaning
作文/さくぶん essay
文章/ぶんしょう written passage
例/れい example
辞書/じしょ dictionary
翻訳/ほんやく translation
歴史/れきし history
文化/ぶんか culture
地理/ちり geography
科学/かがく science
数学/すうがく mathematics
経済/けいざい economy
社会/しゃかい society
政治/せいじ politics
法律/ほうりつ law
図書館/としょかん library
本棚/ほんだな bookshelf
校長/こうちょう head teacher
`)
add(`
趣味/しゅみ hobby
経験/けいけん experience
興味/きょうみ interest
日記/にっき diary
小説/しょうせつ novel
漫画/まんが manga
雑誌/ざっし magazine
物語/ものがたり story
絵/え picture
展覧会/てんらんかい exhibition
美術館/びじゅつかん art museum
博物館/はくぶつかん museum
映画館/えいがかん cinema
音楽/おんがく music
歌手/かしゅ singer
歌/うた song
曲/きょく piece of music
楽器/がっき musical instrument
音/おと sound
声/こえ voice
踊り/おどり dance
遊び/あそび play
試合/しあい match
選手/せんしゅ player
運動/うんどう exercise
水泳/すいえい swimming
野球/やきゅう baseball
柔道/じゅうどう judo
体育館/たいいくかん gymnasium
公園/こうえん park
散歩/さんぽ stroll
釣り/つり fishing
花火/はなび fireworks
花見/はなみ cherry-blossom viewing
結婚式/けっこんしき wedding ceremony
描く/かく draw a picture
撮る/とる take a photo
弾く/ひく play a string or keyboard instrument
踊る/おどる perform a dance
歌う/うたう sing
習う/ならう learn from someone
教える/おしえる teach
練習する/れんしゅうする practise
受ける/うける take an exam
勝つ/かつ win
負ける/まける lose a contest
投げる/なげる throw
泳ぐ/およぐ swim
釣る/つる catch fish
参加する/さんかする participate
`)
// Health, the outdoors and weather
add(`
体/からだ body
頭/あたま head
顔/かお face
歯/は tooth
首/くび neck
肩/かた shoulder
腕/うで arm
指/ゆび finger
胸/むね chest
背中/せなか back of the body
おなか stomach
足/あし leg or foot
膝/ひざ knee
髪/かみ hair
血/ち blood
汗/あせ sweat
力/ちから strength
健康/けんこう health
病気/びょうき illness
熱/ねつ fever
風邪/かぜ cold as an illness
せき cough
のど throat
けが injury
病院/びょういん hospital
歯医者/はいしゃ dentist
医者/いしゃ doctor
看護師/かんごし nurse
患者/かんじゃ patient
薬/くすり medicine
薬局/やっきょく pharmacy
救急車/きゅうきゅうしゃ ambulance
入院/にゅういん admission to hospital
退院/たいいん discharge from hospital
治る/なおる recover
治す/なおす cure
休憩/きゅうけい break
調子/ちょうし condition
具合/ぐあい physical state
命/いのち life
力持ち/ちからもち strong person
身長/しんちょう height
体重/たいじゅう weight
背/せ height of a person
睡眠/すいみん sleep
運動場/うんどうじょう sports ground
原因/げんいん cause
危険/きけん danger
安全/あんぜん safety
禁止/きんし prohibition
`)
add(`
自然/しぜん nature
季節/きせつ season
気温/きおん air temperature
天気予報/てんきよほう weather forecast
晴れ/はれ clear weather
曇り/くもり cloudy weather
大雨/おおあめ heavy rain
雪/ゆき snow
風/かぜ wind
台風/たいふう typhoon
地震/じしん earthquake
火事/かじ fire disaster
雷/かみなり thunder
霧/きり fog
雲/くも cloud
星/ほし star
月/つき moon
太陽/たいよう sun
光/ひかり light
空気/くうき air
景色/けしき scenery
海岸/かいがん coast
砂浜/すなはま sandy beach
湖/みずうみ lake
池/いけ pond
島/しま island
森/もり forest
林/はやし grove
山道/やまみち mountain path
草/くさ grass
葉/は leaf
枝/えだ branch
桜/さくら cherry blossom
石/いし stone
砂/すな sand
土/つち soil
動物/どうぶつ animal
鳥/とり bird
虫/むし insect
馬/うま horse
牛/うし cow
犬/いぬ dog
飼う/かう keep a pet
鳴く/なく make an animal sound
咲く/さく bloom
植える/うえる plant
育てる/そだてる raise or grow
晴れる/はれる clear up
降る/ふる fall as rain or snow
吹く/ふく blow
`)
// Descriptions and comparisons
add(`
新しい/あたらしい new
古い/ふるい old
深い/ふかい deep
浅い/あさい shallow
太い/ふとい thick
細い/ほそい thin
厚い/あつい thick in layers
薄い/うすい thin or pale
広い/ひろい spacious
狭い/せまい narrow
低い/ひくい low
近い/ちかい near
遠い/とおい far away
軽い/かるい light in weight
重い/おもい heavy
強い/つよい strong
弱い/よわい weak
柔らかい/やわらかい soft
硬い/かたい hard to the touch
きつい tight or demanding
明るい/あかるい bright
暗い/くらい dark
暖かい/あたたかい warm weather
温かい/あたたかい warm to the touch
涼しい/すずしい comfortably cool
蒸し暑い/むしあつい hot and humid
冷たい/つめたい cold to the touch
苦い/にがい bitter
甘い/あまい sweet
辛い/からい spicy
酸っぱい/すっぱい sour
うまい tasty or skilful
珍しい/めずらしい unusual
厳しい/きびしい strict
優しい/やさしい kind
恥ずかしい/はずかしい embarrassing
寂しい/さびしい lonely
悲しい/かなしい sad
うれしい happy
怖い/こわい scary
眠い/ねむい sleepy
痛い/いたい painful
汚い/きたない dirty
欲しい/ほしい wanted
正しい/ただしい correct
おかしい odd or funny
すごい amazing
素晴らしい/すばらしい wonderful
ひどい awful
詳しい/くわしい detailed
`)
add(`
丁寧/ていねい polite and careful
親切/しんせつ kind and helpful
失礼/しつれい rude
残念/ざんねん disappointing
大切/たいせつ precious
大事/だいじ important
必要/ひつよう necessary
便利/べんり convenient
不便/ふべん inconvenient
簡単/かんたん straightforward
複雑/ふくざつ complicated
丈夫/じょうぶ sturdy
十分/じゅうぶん sufficient
特別/とくべつ special
自由/じゆう free to choose
熱心/ねっしん enthusiastic
まじめ serious and conscientious
苦手/にがて poor at
得意/とくい good at
上手/じょうず skilful
下手/へた unskilled
嫌/いや unpleasant
静か/しずか quiet
にぎやか lively
きれい clean or beautiful
有名/ゆうめい famous
変/へん strange
元気/げんき energetic
暇/ひま free time
幸せ/しあわせ happiness
楽/らく easy or comfortable
大変/たいへん difficult or serious
大丈夫/だいじょうぶ all right
だめ no good
同じ/おなじ same
反対側/はんたいがわ opposite side
別/べつ separate
特に/とくに especially
大体/だいたい roughly
大抵/たいてい usually
直接/ちょくせつ directly
絶対に/ぜったいに definitely
確か/たしか if I remember correctly
急に/きゅうに suddenly
実は/じつは actually
初めて/はじめて for the first time
例えば/たとえば for example
最近/さいきん recently
将来/しょうらい future
昔/むかし long ago
`)
// Time, degree and conversational links
add(`
あまり not very with a negative
あんなに that much
あんな that kind of
いくら how much
いったい on earth, in a question
いつか someday
いつも always
うっかり carelessly
必ず/かならず without fail
きっと surely
きちんと properly
ぐっすり soundly asleep
けっこう quite
こっそり secretly
この間/このあいだ the other day
このごろ these days
こんなに this much
さっき a moment ago
さっそく straight away
しっかり firmly
しばらく for a while
ずいぶん considerably
すっかり completely
ずっと all along
ぜひ by all means
そろそろ about time
たった only
たぶん probably
たまに occasionally
だんだん gradually
ちょうど exactly
ちっとも not at all with a negative
とうとう eventually
どうして why
どうやって how
なかなか not easily with a negative
なるべく as far as possible
ぴったり exactly right
まだ still or not yet
もう already
もっと more
やっと at last
やはり as expected
もし if
だから so
ところで by the way
それでは in that case
それでも even so
それに besides
しかし however
`)
export default list
