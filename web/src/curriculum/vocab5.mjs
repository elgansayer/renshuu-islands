// Core beginner vocabulary and common expressions. Each kana-only entry
// also supplies its written form. Groups keep related meanings together.
const entries=[];
export default entries;
function add(text){
  for(const row of text.trim().split(/[;\n]/)){
    const v=row.trim().split('/');
    if(v.length===2) v.unshift(v[0]);
    if(v.length!==3||!v.every(s=>s.trim())||!/^[ぁ-ゖァ-ヶー・]+$/u.test(v[1])) throw Error(row);
    if(entries.some(e=>e[0]===v[0]))throw Error('Duplicate '+v[0]);
    entries.push(v);
  }
}
// People and social relationships
add(`
私/わたし/I, me;私たち/わたしたち/we, us;僕/ぼく/I, me (usually masculine);あなた/you;あの人/あのひと/that person;あの方/あのかた/that person (polite)
人/ひと/person;大人/おとな/adult;子供/こども/child;赤ちゃん/あかちゃん/baby;男/おとこ/man, male;女/おんな/woman, female
男の人/おとこのひと/man;女の人/おんなのひと/woman;男の子/おとこのこ/boy;女の子/おんなのこ/girl;彼/かれ/he, boyfriend;彼女/かのじょ/she, girlfriend
友達/ともだち/friend;皆/みんな/everyone;皆さん/みなさん/everyone (polite);名前/なまえ/name;名字/みょうじ/surname;家族/かぞく/family
両親/りょうしん/parents;父/ちち/my father;母/はは/my mother;お父さん/おとうさん/father (address or respectful reference);お母さん/おかあさん/mother (address or respectful reference)
兄/あに/my older brother;姉/あね/my older sister;弟/おとうと/younger brother;妹/いもうと/younger sister;兄弟/きょうだい/siblings;姉妹/しまい/sisters
お兄さん/おにいさん/older brother (respectful);お姉さん/おねえさん/older sister (respectful);祖父/そふ/my grandfather;祖母/そぼ/my grandmother
おじいさん/grandfather or elderly man;おばあさん/grandmother or elderly woman;おじ/uncle;おば/aunt;おじさん/uncle or middle-aged man;おばさん/aunt or middle-aged woman
夫/おっと/my husband;妻/つま/my wife;ご主人/ごしゅじん/someone’s husband;奥さん/おくさん/someone’s wife;息子/むすこ/son;娘/むすめ/daughter
夫婦/ふうふ/married couple;親/おや/parent;いとこ/cousin;お客さん/おきゃくさん/guest or customer;外国人/がいこくじん/foreigner;日本人/にほんじん/Japanese person
学生/がくせい/student;生徒/せいと/pupil;先生/せんせい/teacher or professional title;教師/きょうし/teacher (occupation);小学生/しょうがくせい/primary school pupil
中学生/ちゅうがくせい/junior high school pupil;高校生/こうこうせい/high school student;大学生/だいがくせい/university student;留学生/りゅうがくせい/international student
会社員/かいしゃいん/company employee;社員/しゃいん/employee of a company;店員/てんいん/shop assistant;駅員/えきいん/station staff member;運転手/うんてんしゅ/driver
医者/いしゃ/doctor;看護師/かんごし/nurse;警官/けいかん/police officer;お巡りさん/おまわりさん/police officer (friendly term);銀行員/ぎんこういん/bank employee;料理人/りょうりにん/cook
`);
// Question words and reference
add(`
これ/this one;それ/that one near you;あれ/that one over there;どれ/which one;この/this (before a noun);その/that (before a noun);あの/that over there (before a noun);どの/which (before a noun)
ここ/here;そこ/there near you;あそこ/over there;どこ/where;こちら/this way or this person (polite);そちら/that way or your side (polite);あちら/over that way (polite);どちら/which way or which of two (polite)
こっち/this way (casual);そっち/that way (casual);あっち/over there (casual);どっち/which of two (casual)
誰/だれ/who;どなた/who (polite);何/なに/what;何か/なにか/something;何も/なにも/nothing (with a negative);誰か/だれか/someone;誰も/だれも/nobody (with a negative);どこか/somewhere;どこも/nowhere (with a negative)
いつ/when;どう/how;いかが/how (polite);どうして/why;なぜ/why, for what reason;どんな/what kind of;どのぐらい/how long or how much;いくら/how much money;いくつ/how many or how old;何歳/なんさい/how old;何人/なんにん/how many people
`);
// Numbers, prices and counters
add(`
ゼロ/zero;一/いち/one;二/に/two;三/さん/three;四/よん/four;五/ご/five;六/ろく/six;七/なな/seven;八/はち/eight;九/きゅう/nine;十/じゅう/ten
十一/じゅういち/eleven;十二/じゅうに/twelve;二十/にじゅう/twenty;三十/さんじゅう/thirty;百/ひゃく/one hundred;三百/さんびゃく/three hundred;六百/ろっぴゃく/six hundred;八百/はっぴゃく/eight hundred
千/せん/one thousand;三千/さんぜん/three thousand;八千/はっせん/eight thousand;一万/いちまん/ten thousand;十万/じゅうまん/one hundred thousand;円/えん/yen
一つ/ひとつ/one item;二つ/ふたつ/two items;三つ/みっつ/three items;四つ/よっつ/four items;五つ/いつつ/five items;六つ/むっつ/six items;七つ/ななつ/seven items;八つ/やっつ/eight items;九つ/ここのつ/nine items;とお/ten items
一人/ひとり/one person or alone;二人/ふたり/two people;三人/さんにん/three people;四人/よにん/four people;一歳/いっさい/one year old;八歳/はっさい/eight years old;二十歳/はたち/twenty years old
一円/いちえん/one yen;百円/ひゃくえん/one hundred yen;千円/せんえん/one thousand yen;半分/はんぶん/half of something;全部/ぜんぶ/all of it;一番/いちばん/number one or most
一枚/いちまい/one flat object;二枚/にまい/two flat objects;一冊/いっさつ/one book;二冊/にさつ/two books;一台/いちだい/one vehicle or machine;一個/いっこ/one small object;二個/にこ/two small objects
一本/いっぽん/one long object;二本/にほん/two long objects;三本/さんぼん/three long objects;一杯/いっぱい/one cupful;二杯/にはい/two cupfuls;三杯/さんばい/three cupfuls
一匹/いっぴき/one small animal;二匹/にひき/two small animals;三匹/さんびき/three small animals;一回/いっかい/once;二回/にかい/twice;何回/なんかい/how many times
一階/いっかい/first floor;二階/にかい/second floor;三階/さんがい/third floor;何階/なんがい/which floor;番号/ばんごう/number or identifier;数/かず/number or quantity
`);
// Time, days and dates
add(`
今/いま/now;時/とき/time or occasion;時間/じかん/time or duration;何時/なんじ/what time;何分/なんぷん/how many minutes;午前/ごぜん/a.m.;午後/ごご/p.m.;半/はん/half past
朝/あさ/morning;昼/ひる/midday or daytime;夕方/ゆうがた/late afternoon;晩/ばん/evening;夜/よる/night;夜中/よなか/middle of the night;今朝/けさ/this morning;今晩/こんばん/this evening;今夜/こんや/tonight;昨夜/ゆうべ/last night
昨日/きのう/yesterday;今日/きょう/today;明日/あした/tomorrow;おととい/the day before yesterday;あさって/the day after tomorrow;毎朝/まいあさ/every morning;毎晩/まいばん/every evening;毎日/まいにち/every day
今週/こんしゅう/this week;先週/せんしゅう/last week;来週/らいしゅう/next week;再来週/さらいしゅう/the week after next;毎週/まいしゅう/every week;週末/しゅうまつ/weekend;平日/へいじつ/weekday
先月/せんげつ/last month;今月/こんげつ/this month;来月/らいげつ/next month;毎月/まいつき/every month;去年/きょねん/last year;今年/ことし/this year;来年/らいねん/next year;毎年/まいとし/every year;おととし/the year before last
日曜日/にちようび/Sunday;月曜日/げつようび/Monday;火曜日/かようび/Tuesday;水曜日/すいようび/Wednesday;木曜日/もくようび/Thursday;金曜日/きんようび/Friday;土曜日/どようび/Saturday;何曜日/なんようび/which day of the week
一月/いちがつ/January;二月/にがつ/February;三月/さんがつ/March;四月/しがつ/April;五月/ごがつ/May;六月/ろくがつ/June;七月/しちがつ/July;八月/はちがつ/August;九月/くがつ/September;十月/じゅうがつ/October;十一月/じゅういちがつ/November;十二月/じゅうにがつ/December;何月/なんがつ/which month
一日/ついたち/first day of the month;二日/ふつか/second day or two days;三日/みっか/third day or three days;四日/よっか/fourth day or four days;五日/いつか/fifth day or five days;六日/むいか/sixth day or six days
七日/なのか/seventh day or seven days;八日/ようか/eighth day or eight days;九日/ここのか/ninth day or nine days;十日/とおか/tenth day or ten days;十四日/じゅうよっか/fourteenth day or fourteen days;二十日/はつか/twentieth day or twenty days;二十四日/にじゅうよっか/twenty-fourth day or twenty-four days;何日/なんにち/which day or how many days
一時/いちじ/one o’clock;四時/よじ/four o’clock;七時/しちじ/seven o’clock;九時/くじ/nine o’clock;十二時/じゅうにじ/twelve o’clock;一分/いっぷん/one minute;二分/にふん/two minutes;三分/さんぷん/three minutes;五分/ごふん/five minutes;十分/じゅっぷん/ten minutes
一時間/いちじかん/one hour;一週間/いっしゅうかん/one week;一か月/いっかげつ/one month;一年/いちねん/one year;誕生日/たんじょうび/birthday;休み/やすみ/rest or day off;夏休み/なつやすみ/summer holiday;冬休み/ふゆやすみ/winter holiday;正月/しょうがつ/New Year period
`);
// Local geography, directions and travel
add(`
上/うえ/above or on top;下/した/below or under;中/なか/inside;外/そと/outside;前/まえ/front or before;後ろ/うしろ/behind;後/あと/after or later;左/ひだり/left;右/みぎ/right;隣/となり/next door;横/よこ/side;そば/beside or nearby;近く/ちかく/nearby area;向こう/むこう/over there or opposite side;間/あいだ/between or interval
東/ひがし/east;西/にし/west;南/みなみ/south;北/きた/north;場所/ばしょ/place;所/ところ/place or spot;国/くに/country;外国/がいこく/foreign country;日本/にほん/Japan;東京/とうきょう/Tokyo;京都/きょうと/Kyoto;大阪/おおさか/Osaka;中国/ちゅうごく/China;韓国/かんこく/South Korea;アメリカ/United States;イギリス/United Kingdom
町/まち/town;村/むら/village;市/し/city (administrative unit);道/みち/road or path;通り/とおり/street;交差点/こうさてん/crossroads;信号/しんごう/traffic light;角/かど/corner;橋/はし/bridge;地図/ちず/map;住所/じゅうしょ/address
駅/えき/station;駅前/えきまえ/area in front of the station;空港/くうこう/airport;港/みなと/port;バス停/バスてい/bus stop;入口/いりぐち/entrance;出口/でぐち/exit;改札/かいさつ/ticket gate;切符/きっぷ/ticket;電車/でんしゃ/train;地下鉄/ちかてつ/underground railway;新幹線/しんかんせん/bullet train;バス/bus;タクシー/taxi
車/くるま/car;自動車/じどうしゃ/automobile;自転車/じてんしゃ/bicycle;飛行機/ひこうき/aeroplane;船/ふね/ship or boat;バイク/motorcycle;旅行/りょこう/travel or trip;荷物/にもつ/luggage or parcel;パスポート/passport;ホテル/hotel;旅館/りょかん/Japanese inn;観光/かんこう/sightseeing
公園/こうえん/park;銀行/ぎんこう/bank;郵便局/ゆうびんきょく/post office;交番/こうばん/police box;病院/びょういん/hospital;店/みせ/shop;本屋/ほんや/bookshop;花屋/はなや/florist;八百屋/やおや/greengrocer;肉屋/にくや/butcher’s shop;魚屋/さかなや/fish shop;薬局/やっきょく/pharmacy
スーパー/supermarket;コンビニ/convenience store;デパート/department store;市場/いちば/marketplace;食堂/しょくどう/dining hall;喫茶店/きっさてん/coffee shop;レストラン/restaurant;映画館/えいがかん/cinema;美術館/びじゅつかん/art museum;図書館/としょかん/library;建物/たてもの/building;ビル/multistorey building;お寺/おてら/Buddhist temple;神社/じんじゃ/Shinto shrine
`);
// Home, belongings and clothes
add(`
家/いえ/house;うち/home or one’s own household;アパート/flat or apartment building;マンション/modern block of flats;部屋/へや/room;台所/だいどころ/kitchen;居間/いま/living room;玄関/げんかん/entryway;庭/にわ/garden;窓/まど/window;ドア/door;戸/と/door or sliding panel;壁/かべ/wall;階段/かいだん/stairs;廊下/ろうか/corridor;エレベーター/lift;エスカレーター/escalator
お風呂/おふろ/bath;シャワー/shower;トイレ/toilet;お手洗い/おてあらい/lavatory (polite);洗面所/せんめんじょ/washroom;石鹸/せっけん/soap;歯ブラシ/はブラシ/toothbrush;タオル/towel;鏡/かがみ/mirror
椅子/いす/chair;机/つくえ/desk;テーブル/table;ベッド/bed;布団/ふとん/futon bedding;枕/まくら/pillow;棚/たな/shelf;本棚/ほんだな/bookshelf;箱/はこ/box;鍵/かぎ/key;時計/とけい/clock or watch;ごみ/rubbish;ごみ箱/ごみばこ/bin
電気/でんき/electricity or light;電池/でんち/battery;冷蔵庫/れいぞうこ/fridge;洗濯機/せんたくき/washing machine;掃除機/そうじき/vacuum cleaner;エアコン/air conditioner;テレビ/television;ラジオ/radio;カメラ/camera;写真/しゃしん/photo;電話/でんわ/telephone or call;携帯電話/けいたいでんわ/mobile phone;スマホ/smartphone;パソコン/personal computer;インターネット/internet
お金/おかね/money;財布/さいふ/wallet;かばん/bag;袋/ふくろ/sack or carrier bag;傘/かさ/umbrella;眼鏡/めがね/glasses;帽子/ぼうし/hat;ハンカチ/handkerchief;服/ふく/clothes;洋服/ようふく/Western-style clothes;着物/きもの/kimono;上着/うわぎ/jacket;シャツ/shirt;ズボン/trousers;スカート/skirt;コート/coat;セーター/jumper;ネクタイ/tie;靴/くつ/shoes;靴下/くつした/socks;スリッパ/slippers;ポケット/pocket;ボタン/button;プレゼント/gift
`);
// Food and ordering
add(`
食べ物/たべもの/food;飲み物/のみもの/drink;食事/しょくじ/meal;朝ご飯/あさごはん/breakfast;昼ご飯/ひるごはん/lunch;晩ご飯/ばんごはん/evening meal;弁当/べんとう/boxed lunch;料理/りょうり/cooking or dish;ご飯/ごはん/cooked rice or meal;米/こめ/uncooked rice;パン/bread;おにぎり/rice ball;寿司/すし/sushi;カレー/curry;ラーメン/ramen noodles;うどん/thick wheat noodles;蕎麦/そば/buckwheat noodles;サンドイッチ/sandwich;サラダ/salad;スープ/soup;味噌汁/みそしる/miso soup
肉/にく/meat;牛肉/ぎゅうにく/beef;豚肉/ぶたにく/pork;鶏肉/とりにく/chicken meat;魚/さかな/fish;卵/たまご/egg;豆腐/とうふ/tofu;牛乳/ぎゅうにゅう/milk;チーズ/cheese;バター/butter
野菜/やさい/vegetables;じゃがいも/potato;にんじん/carrot;玉ねぎ/たまねぎ/onion;トマト/tomato;きゅうり/cucumber;キャベツ/cabbage;果物/くだもの/fruit;りんご/apple;みかん/mandarin;バナナ/banana;いちご/strawberry
水/みず/water;お湯/おゆ/hot water;お茶/おちゃ/tea;紅茶/こうちゃ/black tea;コーヒー/coffee;ジュース/juice;お酒/おさけ/alcohol or sake;ビール/beer;ワイン/wine;氷/こおり/ice
砂糖/さとう/sugar;塩/しお/salt;醤油/しょうゆ/soy sauce;油/あぶら/oil;お菓子/おかし/sweets or snacks;ケーキ/cake;アイスクリーム/ice cream
皿/さら/plate;茶碗/ちゃわん/rice bowl;コップ/drinking glass;カップ/cup;箸/はし/chopsticks;スプーン/spoon;フォーク/fork;ナイフ/knife;メニュー/menu;注文/ちゅうもん/order;会計/かいけい/bill or payment;値段/ねだん/price;お釣り/おつり/change from a payment;レシート/receipt;買い物/かいもの/shopping
`);
// Study, work and leisure
add(`
学校/がっこう/school;小学校/しょうがっこう/primary school;中学校/ちゅうがっこう/junior high school;高校/こうこう/high school;大学/だいがく/university;教室/きょうしつ/classroom;クラス/class group;授業/じゅぎょう/lesson;勉強/べんきょう/study;宿題/しゅくだい/homework;試験/しけん/exam;テスト/test;問題/もんだい/problem or exam question;質問/しつもん/question to ask;答え/こたえ/answer;練習/れんしゅう/practice;復習/ふくしゅう/review of a lesson;作文/さくぶん/written composition;例/れい/example
言葉/ことば/word or language;日本語/にほんご/Japanese language;英語/えいご/English language;外国語/がいこくご/foreign language;漢字/かんじ/kanji;ひらがな/hiragana;カタカナ/katakana;字/じ/character or letter;文/ぶん/sentence;意味/いみ/meaning;会話/かいわ/conversation;話/はなし/story or talk;声/こえ/voice;音/おと/sound;歌/うた/song;音楽/おんがく/music
本/ほん/book;教科書/きょうかしょ/textbook;辞書/じしょ/dictionary;新聞/しんぶん/newspaper;雑誌/ざっし/magazine;漫画/まんが/comic;ページ/page;紙/かみ/paper;ノート/notebook;ペン/pen;鉛筆/えんぴつ/pencil;ボールペン/ballpoint pen;消しゴム/けしゴム/eraser;はさみ/scissors
会社/かいしゃ/company;仕事/しごと/work or job;事務所/じむしょ/office;会議/かいぎ/meeting;受付/うけつけ/reception desk;メール/email;手紙/てがみ/letter;切手/きって/postage stamp;封筒/ふうとう/envelope;はがき/postcard;ポスト/postbox;予定/よてい/plan or schedule;約束/やくそく/promise or appointment;用事/ようじ/errand
趣味/しゅみ/hobby;暇/ひま/free time;散歩/さんぽ/walk for pleasure;運動/うんどう/exercise;スポーツ/sport;野球/やきゅう/baseball;サッカー/football;テニス/tennis;水泳/すいえい/swimming;プール/swimming pool;試合/しあい/match;ボール/ball;ゲーム/game;映画/えいが/film;絵/え/picture;絵葉書/えはがき/picture postcard;ピアノ/piano;ギター/guitar;ダンス/dance;パーティー/party;お祭り/おまつり/festival;花見/はなみ/cherry-blossom viewing
`);
// Body, health, weather and nature
add(`
体/からだ/body;頭/あたま/head;顔/かお/face;目/め/eye;耳/みみ/ear;鼻/はな/nose;口/くち/mouth;歯/は/tooth;舌/した/tongue;喉/のど/throat;首/くび/neck;肩/かた/shoulder;腕/うで/arm;手/て/hand;指/ゆび/finger;足/あし/foot or leg;背/せ/height or back;背中/せなか/back of the body;お腹/おなか/stomach;髪/かみ/hair;病気/びょうき/illness;風邪/かぜ/cold (illness);熱/ねつ/fever or heat;薬/くすり/medicine;歯医者/はいしゃ/dentist
天気/てんき/weather;晴れ/はれ/clear weather;曇り/くもり/cloudy weather;雨/あめ/rain;雪/ゆき/snow;風/かぜ/wind;雲/くも/cloud;空/そら/sky;星/ほし/star;月/つき/moon;太陽/たいよう/sun;春/はる/spring;夏/なつ/summer;秋/あき/autumn;冬/ふゆ/winter;季節/きせつ/season
山/やま/mountain;川/かわ/river;海/うみ/sea;池/いけ/pond;湖/みずうみ/lake;島/しま/island;森/もり/forest;木/き/tree or wood;花/はな/flower;桜/さくら/cherry blossom;葉/は/leaf;草/くさ/grass;石/いし/stone;火/ひ/fire;土/つち/soil
動物/どうぶつ/animal;犬/いぬ/dog;猫/ねこ/cat;鳥/とり/bird;馬/うま/horse;牛/うし/cow;豚/ぶた/pig;虫/むし/insect
色/いろ/colour;白/しろ/white (noun);黒/くろ/black (noun);赤/あか/red (noun);青/あお/blue (noun);黄色/きいろ/yellow (noun);緑/みどり/green (noun);茶色/ちゃいろ/brown (noun)
`);
// Godan (group 1). Kept in dictionary form to support inflection practice.
add(`
会う/あう/to meet;買う/かう/to buy;洗う/あらう/to wash;使う/つかう/to use;歌う/うたう/to sing;言う/いう/to say;習う/ならう/to learn from someone;思う/おもう/to think;違う/ちがう/to differ or be incorrect;笑う/わらう/to laugh;手伝う/てつだう/to help with a task;払う/はらう/to pay;もらう/to receive;吸う/すう/to inhale or smoke
行く/いく/to go;聞く/きく/to listen or ask;書く/かく/to write;歩く/あるく/to walk;働く/はたらく/to work;置く/おく/to put down;開く/あく/to open (by itself);咲く/さく/to bloom;着く/つく/to arrive;吹く/ふく/to blow;泣く/なく/to cry;弾く/ひく/to play a stringed or keyboard instrument;引く/ひく/to pull;履く/はく/to put on shoes or trousers;磨く/みがく/to polish or brush;動く/うごく/to move (by itself);押す/おす/to push
泳ぐ/およぐ/to swim;脱ぐ/ぬぐ/to take off clothing;急ぐ/いそぐ/to hurry;話す/はなす/to speak;貸す/かす/to lend;返す/かえす/to return something;消す/けす/to erase or switch off;出す/だす/to take out or send;探す/さがす/to look for;渡す/わたす/to hand over;なくす/to lose something;直す/なおす/to fix;起こす/おこす/to wake someone up
立つ/たつ/to stand;待つ/まつ/to wait;持つ/もつ/to hold or have;死ぬ/しぬ/to die;遊ぶ/あそぶ/to play or spend time together;呼ぶ/よぶ/to call someone over;飛ぶ/とぶ/to fly or jump;並ぶ/ならぶ/to queue or stand in a row;選ぶ/えらぶ/to choose;運ぶ/はこぶ/to carry or transport
読む/よむ/to read;飲む/のむ/to drink;休む/やすむ/to rest or take time off;住む/すむ/to live somewhere;頼む/たのむ/to request or order;込む/こむ/to be crowded;楽しむ/たのしむ/to enjoy
ある/to exist (thing);分かる/わかる/to understand;帰る/かえる/to return home;入る/はいる/to enter;走る/はしる/to run;知る/しる/to get to know;切る/きる/to cut;要る/いる/to need;取る/とる/to take or get;撮る/とる/to take a photo;乗る/のる/to board or ride;降る/ふる/to fall (rain or snow)
作る/つくる/to make;終わる/おわる/to end;始まる/はじまる/to begin (by itself);閉まる/しまる/to close (by itself);座る/すわる/to sit;登る/のぼる/to climb;渡る/わたる/to cross;曲がる/まがる/to turn a corner;止まる/とまる/to stop (by itself);泊まる/とまる/to stay overnight;売る/うる/to sell;送る/おくる/to send or see someone off;かかる/to take time or cost money;やる/to do (casual);困る/こまる/to be in difficulty;なる/to become;乗り換える/のりかえる/to change trains or buses
`);
// Ichidan (group 2) and irregular verbs
add(`
いる/to exist (person or animal);見る/みる/to see or watch;見せる/みせる/to show;見える/みえる/to be visible;聞こえる/きこえる/to be audible;食べる/たべる/to eat;起きる/おきる/to wake up or get up;寝る/ねる/to go to bed;浴びる/あびる/to shower or bathe;着る/きる/to put on upper-body clothing;降りる/おりる/to get off or descend;借りる/かりる/to borrow;できる/to be able to
教える/おしえる/to teach or tell;覚える/おぼえる/to memorise;忘れる/わすれる/to forget;考える/かんがえる/to consider;答える/こたえる/to answer;調べる/しらべる/to look up;信じる/しんじる/to believe;疲れる/つかれる/to get tired;生まれる/うまれる/to be born;出る/でる/to go out or appear;出かける/でかける/to leave home for an outing;入れる/いれる/to put in;出迎える/でむかえる/to go out to greet someone;迎える/むかえる/to welcome or pick up
開ける/あける/to open something;閉める/しめる/to close something;つける/to switch on or attach;消える/きえる/to disappear or go out;掛ける/かける/to hang or put on glasses;並べる/ならべる/to arrange in a row;止める/とめる/to stop something;始める/はじめる/to start something;やめる/to quit or give up;あげる/to give to someone;くれる/to give to me or my group;受ける/うける/to receive or sit an exam;洗面する/せんめんする/to wash one’s face
する/to do;来る/くる/to come;勉強する/べんきょうする/to study;練習する/れんしゅうする/to practise;散歩する/さんぽする/to go for a walk;掃除する/そうじする/to clean;洗濯する/せんたくする/to do laundry;旅行する/りょこうする/to travel;料理する/りょうりする/to cook;電話する/でんわする/to make a phone call;結婚する/けっこんする/to get married;運動する/うんどうする/to exercise;買い物する/かいものする/to go shopping;仕事をする/しごとをする/to do work;質問する/しつもんする/to ask a question
`);
// Descriptions
add(`
大きい/おおきい/big;小さい/ちいさい/small;長い/ながい/long;短い/みじかい/short in length;高い/たかい/high or expensive;低い/ひくい/low or short in height;安い/やすい/inexpensive;新しい/あたらしい/new;古い/ふるい/old (object);若い/わかい/young;良い/よい/good (formal form);いい/good;悪い/わるい/bad
広い/ひろい/wide or spacious;狭い/せまい/narrow or cramped;太い/ふとい/thick or stout;細い/ほそい/thin or slender;薄い/うすい/thin or weak in flavour;厚い/あつい/thick or deep;重い/おもい/heavy;軽い/かるい/light in weight;強い/つよい/strong;弱い/よわい/weak;近い/ちかい/near;遠い/とおい/far away;速い/はやい/fast;早い/はやい/early;遅い/おそい/slow or late
暑い/あつい/hot weather;熱い/あつい/hot to touch;寒い/さむい/cold weather;冷たい/つめたい/cold to touch;暖かい/あたたかい/warm weather;温かい/あたたかい/warm to touch;涼しい/すずしい/pleasantly cool;ぬるい/lukewarm;明るい/あかるい/bright;暗い/くらい/dark;汚い/きたない/dirty;うるさい/noisy
おいしい/delicious;まずい/bad-tasting;甘い/あまい/sweet;辛い/からい/spicy;苦い/にがい/bitter;酸っぱい/すっぱい/sour;丸い/まるい/round;白い/しろい/white (adjective);黒い/くろい/black (adjective);赤い/あかい/red (adjective);青い/あおい/blue (adjective);黄色い/きいろい/yellow (adjective)
多い/おおい/many;少ない/すくない/few;忙しい/いそがしい/busy;面白い/おもしろい/interesting or funny;つまらない/boring;楽しい/たのしい/enjoyable;うれしい/happy or glad;悲しい/かなしい/sad;怖い/こわい/scary;寂しい/さびしい/lonely;眠い/ねむい/sleepy;痛い/いたい/painful;欲しい/ほしい/wanted or desired;かわいい/cute;美しい/うつくしい/beautiful;難しい/むずかしい/difficult;易しい/やさしい/easy;優しい/やさしい/kind or gentle;危ない/あぶない/dangerous
好き/すき/fond of;大好き/だいすき/love or like very much;嫌い/きらい/dislike;上手/じょうず/skilled;下手/へた/unskilled;得意/とくい/good at;苦手/にがて/not good at;元気/げんき/well or energetic;静か/しずか/quiet;にぎやか/lively;きれい/pretty or clean;便利/べんり/convenient;不便/ふべん/inconvenient;有名/ゆうめい/famous;簡単/かんたん/simple;大変/たいへん/difficult or demanding;大切/たいせつ/precious or important;大丈夫/だいじょうぶ/all right;丈夫/じょうぶ/sturdy;親切/しんせつ/kind or helpful;同じ/おなじ/the same;いろいろ/various;本当/ほんとう/true or real
`);
// Frequency, degree, connectors and fixed expressions
add(`
いつも/always;よく/often or well;時々/ときどき/sometimes;たまに/occasionally;あまり/not very (with a negative);全然/ぜんぜん/not at all (with a negative);たくさん/a lot;少し/すこし/a little;ちょっと/a bit or a moment;とても/very;たいへん/very or greatly;もっと/more;一緒に/いっしょに/together;ゆっくり/slowly or at leisure;すぐ/right away;もう/already or any more;まだ/still or not yet;また/again;初めて/はじめて/for the first time;初め/はじめ/beginning;次/つぎ/next;最後/さいご/last or end;先に/さきに/ahead or first;まず/first of all;後で/あとで/later;さっき/just now;今度/こんど/this time or next time;まっすぐ/straight ahead;ちょうど/exactly or just;多分/たぶん/probably;もちろん/of course
そして/and then;それから/after that;でも/but;しかし/however;だから/so or therefore;じゃあ/well then;どうぞ/please, go ahead;どうも/thanks or very much;はい/yes;いいえ/no;ええ/yes (conversational);そう/so or that way;そうです/that’s right;そうですか/I see, is that so?
おはようございます/good morning;こんにちは/hello or good afternoon;こんばんは/good evening;おやすみなさい/good night;さようなら/goodbye;また明日/またあした/see you tomorrow;ありがとうございます/thank you;どういたしまして/you’re welcome;すみません/excuse me or sorry;ごめんなさい/I’m sorry;お願いします/おねがいします/please (request);ください/please give me;初めまして/はじめまして/nice to meet you;よろしくお願いします/よろしくおねがいします/pleased to meet you or I appreciate your help
行ってきます/いってきます/I’m off and will be back;行ってらっしゃい/いってらっしゃい/take care on your way out;ただいま/I’m home;お帰りなさい/おかえりなさい/welcome home;いただきます/thanks before a meal;ごちそうさまでした/thanks after a meal;いらっしゃいませ/welcome (to a shop);お元気ですか/おげんきですか/how are you?;おめでとうございます/congratulations;もしもし/hello (on the phone);失礼します/しつれいします/excuse me (entering or leaving);分かりました/わかりました/I understand;分かりません/わかりません/I don’t understand
`);
