window.RI_DATA = (() => {
  const islands = [
    {id:'routine',name:'Daily routine',kana:'まいにち',description:'Little moments, from morning to night.',icon:'sun',color:'#dcaa57',track:'personal',level:'N5–N4'},
    {id:'food',name:'Food & cafés',kana:'たべもの と カフェ',description:'Order something good. Stay for a conversation.',icon:'coffee',color:'#ce8d73',track:'personal',level:'N5–N4'},
    {id:'trains',name:'Trains & travel',kana:'でんしゃ',description:'Find your platform and your next adventure.',icon:'train',color:'#7caaa5',track:'personal',level:'N5–N4'},
    {id:'gym',name:'At the gym',kana:'ジム',description:'Useful phrases between your sets.',icon:'dumbbell',color:'#b59cc2',track:'personal',level:'N5–N4'},
    {id:'work',name:'Remote work',kana:'しごと',description:'Meetings, messages, and a little coffee break.',icon:'laptop',color:'#829fc5',track:'personal',level:'N5–N4'},
    {id:'hiking',name:'Out on a hike',kana:'やまあるき',description:'Fresh air and words for the way.',icon:'mountain',color:'#8eaa71',track:'personal',level:'N5–N4'},
    {id:'friends',name:'With friends',kana:'ともだち',description:'Make plans and find things in common.',icon:'people',color:'#d18fa1',track:'personal',level:'N5–N4'},
    {id:'reactions',name:'Everyday reactions',kana:'あいづち',description:'The small phrases that keep you talking.',icon:'sparkles',color:'#d3b16b',track:'personal',level:'N5–N4'},
    {id:'n5',name:'N5 essentials',kana:'きほん の ことば',description:'A first foothold in everyday Japanese.',icon:'book',color:'#7aaca1',track:'jlpt',level:'N5'},
    {id:'n4',name:'N4 connections',kana:'つながる ことば',description:'Connect ideas and say a little more.',icon:'layers',color:'#a899c7',track:'jlpt',level:'N4'}
  ];
  const sentences=[];
  function add(islandId, rows) {
    rows.forEach((r,i) => sentences.push({
      id:islandId+'-'+(i+1),islandId,level:r[6]||'N5',english:r[0],ttsText:r[1],blankIndex:r[2],distractors:r[3].split('|'),patternNote:r[4],
      tokens:r[5].split('~').map(v=>{const [kana,romaji,pos,meaning,tts]=v.split('|');const particleVoice=pos==='particle'?({'は':'わ','を':'お'})[kana]:null;return {kana,romaji,pos,meaning,tts:particleVoice||tts||kana};})
    }));
  }
  add('routine',[
    ["I wake up at seven every morning.",'毎朝七時に起きます。',2,'で|を|が','Use に after a specific time.', 'まいあさ|maiasa|noun|every morning|毎朝~しちじ|shichiji|noun|seven o’clock|七時~に|ni|particle|at a time~おきます|okimasu|verb|wake up|起きます'],
    ['I drink coffee at home.','家でコーヒーを飲みます。',1,'に|を|が','で marks the place where an action happens.','いえ|ie|noun|home|家~で|de|particle|at; in~コーヒー|koohii|noun|coffee~を|o|particle|object marker~のみます|nomimasu|verb|drink|飲みます'],
    ['I take a shower before breakfast.','朝ご飯の前にシャワーを浴びます。',5,'に|で|と','A noun + の まえ に means before that thing.','あさごはん|asagohan|noun|breakfast|朝ご飯~の|no|particle|links nouns~まえ|mae|noun|before|前~に|ni|particle|at a time~シャワー|shawaa|noun|shower~を|o|particle|object marker~あびます|abimasu|verb|take a shower|浴びます'],
    ['I work from nine.','九時から働きます。',1,'まで|を|で','から marks a starting point in time.','くじ|kuji|noun|nine o’clock|九時~から|kara|particle|from~はたらきます|hatarakimasu|verb|work|働きます'],
    ['I go to the gym after work.','仕事の後でジムに行きます。',3,'を|が|と','A noun + の あと で means after that thing.','しごと|shigoto|noun|work|仕事~の|no|particle|links nouns~あと|ato|noun|after|後~で|de|particle|after a sequence~ジム|jimu|noun|gym~に|ni|particle|destination~いきます|ikimasu|verb|go|行きます'],
    ['I make dinner every evening.','毎晩晩ご飯を作ります。',2,'に|で|と','を marks what you make, eat, or do.','まいばん|maiban|noun|every evening|毎晩~ばんごはん|bangohan|noun|dinner|晩ご飯~を|o|particle|object marker~つくります|tsukurimasu|verb|make|作ります'],
    ['I read a book before bed.','寝る前に本を読みます。',2,'で|を|が','Dictionary form + まえ に means before doing something.','ねる|neru|verb|sleep|寝る~まえ|mae|noun|before|前~に|ni|particle|at a time~ほん|hon|noun|book|本~を|o|particle|object marker~よみます|yomimasu|verb|read|読みます'],
    ['Tomorrow will be busy, so I will go to bed early.','明日は忙しいので早く寝ます。',3,'でも|まで|だけ','ので gives a reason for what comes next.','あした|ashita|noun|tomorrow|明日~は|wa|particle|topic marker~いそがしい|isogashii|adjective|busy|忙しい~ので|node|connector|because; so~はやく|hayaku|adverb|early|早く~ねます|nemasu|verb|go to bed|寝ます','N4']
  ]);
  add('food',[
    ['One coffee, please.','コーヒーを一つお願いします。',2,'ふたつ|みっつ|よっつ','ひとつ counts one item without a specialised counter.','コーヒー|koohii|noun|coffee~を|o|particle|object marker~ひとつ|hitotsu|counter|one item|一つ~おねがいします|onegaishimasu|expression|please|お願いします'],
    ['What do you recommend?','おすすめは何ですか。',2,'だれ|いつ|どこ','なん asks what something is.','おすすめ|osusume|noun|recommendation~は|wa|particle|topic marker~なん|nan|question|what|なん~ですか|desu ka|expression|is it?'],
    ['I want to eat sushi.','寿司を食べたいです。',2,'たべたくない|のみたい|つくりたい','Verb stem + たい expresses what you want to do.','すし|sushi|noun|sushi|寿司~を|o|particle|object marker~たべたい|tabetai|verb|want to eat|食べたい~です|desu|copula|polite ending'],
    ['Some water, please.','お水をください。',1,'で|に|と','A noun + を ください is a polite request for something.','おみず|omizu|noun|water|お水~を|o|particle|object marker~ください|kudasai|expression|please give me'],
    ['This curry is not spicy.','このカレーは辛くないです。',3,'からい|あまい|つめたい','For an い adjective, replace い with くない to make it negative.','この|kono|determiner|this~カレー|karee|noun|curry~は|wa|particle|topic marker~からくない|karakunai|adjective|not spicy|辛くない~です|desu|copula|polite ending'],
    ['I cannot eat meat.','肉は食べられません。',2,'たべられます|たべました|たべています','The negative potential form says you cannot do something.','にく|niku|noun|meat|肉~は|wa|particle|as for~たべられません|taberaremasen|verb|cannot eat|食べられません','N4'],
    ['Can I pay by card?','カードで払えますか。',1,'を|に|と','で can mark the means used to do something.','カード|kaado|noun|card~で|de|particle|using; by~はらえますか|haraemasu ka|verb|can I pay?|払えますか','N4'],
    ['The bill, please.','お会計をお願いします。',1,'で|に|と','おねがいします politely asks for a service or item.','おかいけい|okaikei|noun|bill; check|お会計~を|o|particle|object marker~おねがいします|onegaishimasu|expression|please|お願いします']
  ]);
  add('trains',[
    ['Where is the station?','駅はどこですか。',2,'だれ|なん|いつ','どこ asks about a place.','えき|eki|noun|station|駅~は|wa|particle|topic marker~どこ|doko|question|where~ですか|desu ka|expression|is it?'],
    ['Does this train go to Shinjuku?','この電車は新宿に行きますか。',4,'を|で|と','に marks the destination of いきます.','この|kono|determiner|this~でんしゃ|densha|noun|train|電車~は|wa|particle|topic marker~しんじゅく|shinjuku|proper noun|Shinjuku|新宿~に|ni|particle|to a destination~いきますか|ikimasu ka|verb|does it go?|行きますか'],
    ['Two tickets to Tokyo, please.','東京までの切符を二枚ください。',5,'いちまい|さんまい|よんまい','まい counts flat items, including tickets.','とうきょう|tookyoo|proper noun|Tokyo|東京~まで|made|particle|as far as~の|no|particle|links nouns~きっぷ|kippu|noun|ticket|切符~を|o|particle|object marker~にまい|nimai|counter|two flat items|二枚~ください|kudasai|expression|please give me'],
    ['I get off at the next station.','次の駅で降ります。',3,'が|と|の','Use で for the station where you get off.','つぎ|tsugi|noun|next|次~の|no|particle|links nouns~えき|eki|noun|station|駅~で|de|particle|at a place~おります|orimasu|verb|get off|降ります'],
    ['Where do I change trains?','どこで乗り換えますか。',1,'に|を|と','で marks where you change trains.','どこ|doko|question|where~で|de|particle|at a place~のりかえますか|norikaemasu ka|verb|do I change trains?|乗り換えますか'],
    ['May I sit here?','ここに座ってもいいですか。',1,'を|が|と','て-form + も いい ですか asks permission.','ここ|koko|pronoun|here~に|ni|particle|where to sit~すわっても|suwatte mo|verb|even if I sit|座っても~いい|ii|adjective|okay~ですか|desu ka|expression|is it?','N4'],
    ['What time is the next train?','次の電車は何時ですか。',4,'だれ|どこ|なんにん','なんじ asks for a clock time.','つぎ|tsugi|noun|next|次~の|no|particle|links nouns~でんしゃ|densha|noun|train|電車~は|wa|particle|topic marker~なんじ|nanji|question|what time|何時~ですか|desu ka|expression|is it?'],
    ['Please tell me when we arrive at the station.','駅に着いたら教えてください。',2,'つくまえに|つかないで|つきながら','Past form + ら can mean when something happens.','えき|eki|noun|station|駅~に|ni|particle|arrival point~ついたら|tsuitara|verb|when we arrive|着いたら~おしえて|oshiete|verb|tell me|教えて~ください|kudasai|expression|please','N4']
  ]);
  add('gym',[
    ['I go to the gym three times a week.','一週間に三回ジムに行きます。',2,'いっかい|にかい|よんかい','A period + に + a count expresses frequency.','いっしゅうかん|isshuukan|noun|one week|一週間~に|ni|particle|per~さんかい|sankai|counter|three times|三回~ジム|jimu|noun|gym~に|ni|particle|destination~いきます|ikimasu|verb|go|行きます'],
    ['Today I am training my legs.','今日は足を鍛えます。',3,'に|で|と','を marks the body part you train.','きょう|kyoo|noun|today|今日~は|wa|particle|topic marker~あし|ashi|noun|legs|足~を|o|particle|object marker~きたえます|kitaemasu|verb|train; strengthen|鍛えます','N4'],
    ['May I use this machine?','このマシンを使ってもいいですか。',2,'に|で|と','つかっても いい ですか asks if you may use something.','この|kono|determiner|this~マシン|mashin|noun|machine~を|o|particle|object marker~つかっても|tsukatte mo|verb|even if I use|使っても~いい|ii|adjective|okay~ですか|desu ka|expression|is it?','N4'],
    ['Let us take a five-minute break.','五分休憩しましょう。',0,'じゅっぷん|さんぷん|にふん','A duration before the action says how long to do it.','ごふん|gofun|duration|five minutes|五分~きゅうけい|kyuukei|noun|a break|休憩~しましょう|shimashoo|verb|let us do'],
    ['How many more sets?','あと何セットですか。',1,'なんじ|どこ|だれ','あと means remaining in this question.','あと|ato|adverb|remaining~なんセット|nan setto|question|how many sets|何セット~ですか|desu ka|expression|is it?'],
    ['I want to get stronger.','もっと強くなりたいです。',1,'よわく|さむく|おそく','An い adjective changes to く before なります.','もっと|motto|adverb|more~つよく|tsuyoku|adverb|stronger|強く~なりたい|naritai|verb|want to become~です|desu|copula|polite ending','N4'],
    ['I stretch before running.','走る前にストレッチをします。',2,'で|を|が','Dictionary form + まえ に means before doing something.','はしる|hashiru|verb|run|走る~まえ|mae|noun|before|前~に|ni|particle|at a time~ストレッチ|sutorecchi|noun|stretching~を|o|particle|object marker~します|shimasu|verb|do'],
    ['I am tired, so I am taking today off.','疲れたので今日は休みます。',1,'まで|でも|だけ','ので connects a reason to a result.','つかれた|tsukareta|verb|am tired|疲れた~ので|node|connector|because; so~きょう|kyoo|noun|today|今日~は|wa|particle|topic marker~やすみます|yasumimasu|verb|rest; take time off|休みます','N4']
  ]);
  add('work',[
    ['I work from home.','家で働いています。',1,'に|を|と','て-form + います can describe an ongoing situation.','いえ|ie|noun|home|家~で|de|particle|at a place~はたらいて|hataraite|verb|working|働いて~います|imasu|auxiliary|ongoing action'],
    ['I am a software engineer.','私はソフトウェアエンジニアです。',1,'を|に|で','A は B です introduces a person or their role.','わたし|watashi|pronoun|I|私~は|wa|particle|topic marker~ソフトウェアエンジニア|sofutowea enjinia|noun|software engineer~です|desu|copula|am; is'],
    ['There is a meeting from three.','三時から会議があります。',1,'まで|を|で','から gives the starting time.','さんじ|sanji|noun|three o’clock|三時~から|kara|particle|from~かいぎ|kaigi|noun|meeting|会議~が|ga|particle|subject marker~あります|arimasu|verb|there is'],
    ['Please send me an email.','メールを送ってください。',1,'に|で|と','て-form + ください makes a polite request.','メール|meeru|noun|email~を|o|particle|object marker~おくって|okutte|verb|send|送って~ください|kudasai|expression|please'],
    ['Please wait a moment.','少し待ってください。',1,'かえって|いって|たべて','まって is the て-form of まつ, to wait.','すこし|sukoshi|adverb|a little|少し~まって|matte|verb|wait|待って~ください|kudasai|expression|please'],
    ['I will finish by tomorrow.','明日までに終わります。',1,'から|だけ|ほど','まで に marks a deadline.','あした|ashita|noun|tomorrow|明日~まで|made|particle|by~に|ni|particle|deadline marker~おわります|owarimasu|verb|finish|終わります','N4'],
    ['My computer is not working.','パソコンが動きません。',1,'を|に|で','が marks what is not working.','パソコン|pasokon|noun|computer~が|ga|particle|subject marker~うごきません|ugokimasen|verb|does not work; does not move|動きません'],
    ['I am taking a short break.','少し休憩しています。',1,'べんきょう|うんどう|そうじ','しています describes an action in progress.','すこし|sukoshi|adverb|a little|少し~きゅうけい|kyuukei|noun|break|休憩~して|shite|verb|doing~います|imasu|auxiliary|ongoing action']
  ]);
  add('hiking',[
    ['I want to go to the mountains this weekend.','週末に山に行きたいです。',4,'いきたくない|すみたい|かえりたい','いきたい means want to go.','しゅうまつ|shuumatsu|noun|weekend|週末~に|ni|particle|at a time~やま|yama|noun|mountain|山~に|ni|particle|destination~いきたい|ikitai|verb|want to go|行きたい~です|desu|copula|polite ending'],
    ['The weather is nice today.','今日はいい天気です。',2,'わるい|さむい|あつい','いい means good; it comes before the noun here.','きょう|kyoo|noun|today|今日~は|wa|particle|topic marker~いい|ii|adjective|good~てんき|tenki|noun|weather|天気~です|desu|copula|is'],
    ['The view from here is beautiful.','ここからの景色はきれいです。',1,'まで|だけ|ほど','から means from, including a viewing point.','ここ|koko|pronoun|here~から|kara|particle|from~の|no|particle|links nouns~けしき|keshiki|noun|view; scenery|景色~は|wa|particle|topic marker~きれい|kirei|adjective|beautiful~です|desu|copula|is'],
    ['How long does it take to reach the top?','頂上までどのくらいかかりますか。',1,'から|だけ|より','まで marks the endpoint. どのくらい asks how long.','ちょうじょう|choojoo|noun|summit; top|頂上~まで|made|particle|as far as~どのくらい|dono kurai|question|how long~かかりますか|kakarimasu ka|verb|does it take?'],
    ['This path is easy to walk on.','この道は歩きやすいです。',3,'あるきにくい|あるけない|あるきたい','Verb stem + やすい means easy to do.','この|kono|determiner|this~みち|michi|noun|path; road|道~は|wa|particle|topic marker~あるきやすい|arukiyasui|verb|easy to walk on|歩きやすい~です|desu|copula|is','N4'],
    ['We need to take some water.','水を持っていく必要があります。',1,'に|で|と','Dictionary form + ひつよう が あります expresses a need.','みず|mizu|noun|water|水~を|o|particle|object marker~もっていく|motte iku|verb|take along|持っていく~ひつよう|hitsuyoo|noun|need; necessity|必要~が|ga|particle|subject marker~あります|arimasu|verb|there is','N4'],
    ['Let us rest here.','ここで休みましょう。',1,'に|を|と','で marks the place of the suggested action.','ここ|koko|pronoun|here~で|de|particle|at a place~やすみましょう|yasumimashoo|verb|let us rest|休みましょう'],
    ['If it rains, I will not go.','雨が降ったら行きません。',2,'ふるまで|ふりながら|ふるまえに','たら introduces an if condition.','あめ|ame|noun|rain|雨~が|ga|particle|subject marker~ふったら|futtara|verb|if it rains|降ったら~いきません|ikimasen|verb|will not go|行きません','N4']
  ]);
  add('friends',[
    ['Are you free tomorrow?','明日は暇ですか。',2,'いそがしい|さむい|たかい','ひま means free or having time available.','あした|ashita|noun|tomorrow|明日~は|wa|particle|topic marker~ひま|hima|adjective|free; available|暇~ですか|desu ka|expression|are you?'],
    ['Would you like to have a meal together?','一緒にご飯を食べませんか。',1,'を|で|が','ませんか makes a polite invitation.','いっしょ|issho|noun|together|一緒~に|ni|particle|forms together with~ごはん|gohan|noun|meal; rice|ご飯~を|o|particle|object marker~たべませんか|tabemasen ka|verb|would you like to eat?|食べませんか'],
    ['Let us meet at the station at six.','六時に駅で会いましょう。',3,'に|を|と','Use に for the time and で for where you meet.','ろくじ|rokuji|noun|six o’clock|六時~に|ni|particle|at a time~えき|eki|noun|station|駅~で|de|particle|at a place~あいましょう|aimashoo|verb|let us meet|会いましょう'],
    ['I like horror films.','私はホラー映画が好きです。',3,'を|に|で','The thing you like is marked by が before すき.','わたし|watashi|pronoun|I|私~は|wa|particle|topic marker~ホラーえいが|horaa eiga|noun|horror films|ホラー映画~が|ga|particle|marks what you like~すき|suki|adjective|like; fond of|好き~です|desu|copula|polite ending'],
    ['I have not seen that film yet.','その映画はまだ見ていません。',3,'もう|いつも|とても','まだ + negative て-form means not yet.','その|sono|determiner|that~えいが|eiga|noun|film|映画~は|wa|particle|topic marker~まだ|mada|adverb|not yet~みていません|mite imasen|verb|have not seen|見ていません','N4'],
    ['Yesterday was fun.','昨日は楽しかったです。',2,'たのしい|たのしくない|たのしくなかった','For an い adjective, replace い with かった for the past.','きのう|kinoo|noun|yesterday|昨日~は|wa|particle|topic marker~たのしかった|tanoshikatta|adjective|was fun|楽しかった~です|desu|copula|polite ending'],
    ['Please let me know when you are free.','暇な時に教えてください。',1,'に|を|で','A な adjective takes な before とき.','ひま|hima|adjective|free; available|暇~な|na|link|links a な adjective~とき|toki|noun|when; time|時~に|ni|particle|at a time~おしえて|oshiete|verb|tell me|教えて~ください|kudasai|expression|please','N4'],
    ['Let us go together again.','また一緒に行きましょう。',0,'まだ|もうすぐ|はじめて','また means again. ましょう suggests a shared action.','また|mata|adverb|again~いっしょ|issho|noun|together|一緒~に|ni|particle|forms together with~いきましょう|ikimashoo|verb|let us go|行きましょう']
  ]);
  add('reactions',[
    ['Really?','本当ですか。',0,'いつ|どこ|だれ','ほんとう ですか expresses surprise or checks that something is true.','ほんとう|hontoo|noun|really; the truth|本当~ですか|desu ka|expression|is it?'],
    ['That sounds nice.','いいですね。',0,'いや|まだ|どこ','ね invites agreement and sounds friendly.','いい|ii|adjective|nice; good~です|desu|copula|is~ね|ne|particle|isn’t it'],
    ['I see.','なるほど。',0,'こんにちは|さようなら|おやすみ','Use なるほど when an explanation makes sense.','なるほど|naruhodo|expression|I see; that makes sense'],
    ['Understood.','分かりました。',0,'わかりません|しりません|すみません','わかりました acknowledges that you understand.','わかりました|wakarimashita|expression|understood|分かりました'],
    ['One more time, please.','もう一度お願いします。',1,'にど|さんど|よんど','もう いちど asks for one more repetition.','もう|moo|adverb|one more~いちど|ichido|counter|once|一度~おねがいします|onegaishimasu|expression|please|お願いします'],
    ['Please speak slowly.','ゆっくり話してください。',0,'はやく|おおきく|ながく','An adverb before the verb describes how to act.','ゆっくり|yukkuri|adverb|slowly~はなして|hanashite|verb|speak|話して~ください|kudasai|expression|please'],
    ['I do not know yet.','まだ分かりません。',0,'もう|いつも|とても','まだ with a negative means not yet.','まだ|mada|adverb|not yet~わかりません|wakarimasen|verb|do not know; do not understand|分かりません'],
    ['I think it is okay.','大丈夫だと思います。',2,'を|で|に','と おもいます expresses what you think.','だいじょうぶ|daijoobu|adjective|okay; all right|大丈夫~だ|da|copula|is~と|to|particle|marks a thought~おもいます|omoimasu|verb|think|思います','N4']
  ]);
  add('n5',[
    ['This is my book.','これは私の本です。',3,'に|で|を','の connects an owner to the thing they own.','これ|kore|pronoun|this~は|wa|particle|topic marker~わたし|watashi|pronoun|I; me|私~の|no|particle|belonging to~ほん|hon|noun|book|本~です|desu|copula|is'],
    ['There is a cat under the table.','テーブルの下に猫がいます。',3,'で|を|と','Use place + に with います for a living thing.','テーブル|teeburu|noun|table~の|no|particle|links nouns~した|shita|noun|under|下~に|ni|particle|location~ねこ|neko|noun|cat|猫~が|ga|particle|subject marker~います|imasu|verb|there is a living thing'],
    ['The library is quiet.','図書館は静かです。',2,'にぎやか|べんり|ゆうめい','しずか is a な adjective; use it directly before です.','としょかん|toshokan|noun|library|図書館~は|wa|particle|topic marker~しずか|shizuka|adjective|quiet|静か~です|desu|copula|is'],
    ['I bought new shoes yesterday.','昨日新しい靴を買いました。',4,'かいます|かいません|かえません','ました is the polite past tense.','きのう|kinoo|noun|yesterday|昨日~あたらしい|atarashii|adjective|new|新しい~くつ|kutsu|noun|shoes|靴~を|o|particle|object marker~かいました|kaimashita|verb|bought|買いました'],
    ['My older brother lives in Tokyo.','兄は東京に住んでいます。',3,'で|を|と','すんでいます describes where someone lives. Use に for the place.','あに|ani|noun|my older brother|兄~は|wa|particle|topic marker~とうきょう|tookyoo|proper noun|Tokyo|東京~に|ni|particle|location~すんでいます|sunde imasu|verb|lives|住んでいます'],
    ['What will you do on Sunday?','日曜日に何をしますか。',3,'が|に|で','なに を asks what action or activity someone will do.','にちようび|nichiyoobi|noun|Sunday|日曜日~に|ni|particle|on a day~なに|nani|question|what|何~を|o|particle|object marker~しますか|shimasu ka|verb|will you do?'],
    ['This bag is expensive.','この鞄は高いです。',3,'やすい|おもい|かるい','たかい can mean expensive or tall, depending on context.','この|kono|determiner|this~かばん|kaban|noun|bag|鞄~は|wa|particle|topic marker~たかい|takai|adjective|expensive|高い~です|desu|copula|is'],
    ['The room is not very spacious.','部屋はあまり広くないです。',2,'とても|よく|いつも','あまり + negative means not very or not much.','へや|heya|noun|room|部屋~は|wa|particle|topic marker~あまり|amari|adverb|not very~ひろくない|hirokunai|adjective|not spacious|広くない~です|desu|copula|is']
  ]);
  add('n4',[
    ['I have been to Kyoto.','京都に行ったことがあります。',3,'もの|ひと|ところ','Past form + こと が あります expresses experience.','きょうと|kyooto|proper noun|Kyoto|京都~に|ni|particle|destination~いった|itta|verb|went|行った~こと|koto|noun|an experience; a thing~が|ga|particle|subject marker~あります|arimasu|verb|there is','N4'],
    ['I must study.','勉強しなければなりません。',1,'すれば|しても|しながら','しなければ なりません means must do.','べんきょう|benkyoo|noun|study|勉強~しなければ|shinakereba|verb|if I do not do~なりません|narimasen|auxiliary|will not do','N4'],
    ['May I try these shoes on?','この靴を履いてみてもいいですか。',2,'に|で|と','て-form + みる means to try doing something.','この|kono|determiner|these~くつ|kutsu|noun|shoes|靴~を|o|particle|object marker~はいてみても|haite mite mo|verb|even if I try wearing|履いてみても~いい|ii|adjective|okay~ですか|desu ka|expression|is it?','N4'],
    ['I work while listening to music.','音楽を聞きながら働きます。',2,'きくまえに|きいたあとで|きかないで','Verb stem + ながら means while doing.','おんがく|ongaku|noun|music|音楽~を|o|particle|object marker~ききながら|kikinagara|verb|while listening|聞きながら~はたらきます|hatarakimasu|verb|work|働きます','N4'],
    ['Let us go for a walk after eating.','ご飯を食べてから散歩しましょう。',2,'たべるまえに|たべながら|たべないで','て-form + から puts one action after another.','ごはん|gohan|noun|a meal|ご飯~を|o|particle|object marker~たべてから|tabete kara|verb|after eating|食べてから~さんぽ|sanpo|noun|a walk|散歩~しましょう|shimashoo|verb|let us do','N4'],
    ['It looks as though it is going to rain.','雨が降りそうです。',2,'ふるそう|ふらないそう|ふったそう','Verb stem + そう describes appearances; plain form + そう reports what you heard.','あめ|ame|noun|rain|雨~が|ga|particle|subject marker~ふりそう|furisoo|verb|looks about to fall|降りそう~です|desu|copula|polite ending','N4'],
    ['I have become able to speak a little Japanese.','日本語が少し話せるようになりました。',3,'はなせない|よめる|かける','Potential form + ように なりました describes a new ability.','にほんご|nihongo|noun|Japanese language|日本語~が|ga|particle|marks the ability~すこし|sukoshi|adverb|a little|少し~はなせる|hanaseru|verb|can speak|話せる~ように|yoo ni|expression|so that~なりました|narimashita|verb|became','N4'],
    ['You should book early.','早く予約したほうがいいです。',2,'しない|しながら|して','Past form + ほうが いい offers advice about what to do.','はやく|hayaku|adverb|early|早く~よやく|yoyaku|noun|reservation|予約~した|shita|verb|did~ほうが|hoo ga|expression|the option of~いい|ii|adjective|better; good~です|desu|copula|is','N4']
  ]);
  const labels=['Plain','Polite','Negative','Polite negative','Past','Please','Want to','Can'];
  const verbs=[];
  function verb(id,kana,english,pk,pt,rows,potentialPrefix) {
    verbs.push({id,kana,english,forms:rows.map((r,i)=>({label:labels[i],kana:(i===7&&potentialPrefix?potentialPrefix[0]:pk)+' '+r[0]+'。',ttsText:(i===7&&potentialPrefix?potentialPrefix[1]:pt)+r[1]+'。',english:r[2]}))});
  }
  verb('taberu','たべる','eat','パン を','パンを',[
    ['たべる','食べる','I eat bread.'],['たべます','食べます','I eat bread.'],['たべない','食べない','I do not eat bread.'],['たべません','食べません','I do not eat bread.'],['たべた','食べた','I ate bread.'],['たべて ください','食べてください','Please eat the bread.'],['たべたい です','食べたいです','I want to eat bread.'],['たべられます','食べられます','I can eat bread.']
  ]);
  verb('iku','いく','go','がっこう に','学校に',[
    ['いく','行く','I go to school.'],['いきます','行きます','I go to school.'],['いかない','行かない','I do not go to school.'],['いきません','行きません','I do not go to school.'],['いった','行った','I went to school.'],['いって ください','行ってください','Please go to school.'],['いきたい です','行きたいです','I want to go to school.'],['いけます','行けます','I can go to school.']
  ]);
  verb('miru','みる','watch','えいが を','映画を',[
    ['みる','見る','I watch a film.'],['みます','見ます','I watch a film.'],['みない','見ない','I do not watch films.'],['みません','見ません','I do not watch films.'],['みた','見た','I watched a film.'],['みて ください','見てください','Please watch the film.'],['みたい です','見たいです','I want to watch a film.'],['みられます','見られます','I can watch a film.']
  ]);
  verb('nomu','のむ','drink','みず を','水を',[
    ['のむ','飲む','I drink water.'],['のみます','飲みます','I drink water.'],['のまない','飲まない','I do not drink water.'],['のみません','飲みません','I do not drink water.'],['のんだ','飲んだ','I drank water.'],['のんで ください','飲んでください','Please drink some water.'],['のみたい です','飲みたいです','I want to drink water.'],['のめます','飲めます','I can drink water.']
  ]);
  verb('kau','かう','buy','きっぷ を','切符を',[
    ['かう','買う','I buy a ticket.'],['かいます','買います','I buy a ticket.'],['かわない','買わない','I do not buy a ticket.'],['かいません','買いません','I do not buy a ticket.'],['かった','買った','I bought a ticket.'],['かって ください','買ってください','Please buy a ticket.'],['かいたい です','買いたいです','I want to buy a ticket.'],['かえます','買えます','I can buy a ticket.']
  ]);
  verb('suru','する','do','べんきょう を','勉強を',[
    ['する','する','I study.'],['します','します','I study.'],['しない','しない','I do not study.'],['しません','しません','I do not study.'],['した','した','I studied.'],['して ください','してください','Please study.'],['したい です','したいです','I want to study.'],['できます','できます','I can study.']
  ],['べんきょう が','勉強が']);
  verb('hanasu','はなす','speak','にほんご を','日本語を',[
    ['はなす','話す','I speak Japanese.'],['はなします','話します','I speak Japanese.'],['はなさない','話さない','I do not speak Japanese.'],['はなしません','話しません','I do not speak Japanese.'],['はなした','話した','I spoke Japanese.'],['はなして ください','話してください','Please speak Japanese.'],['はなしたい です','話したいです','I want to speak Japanese.'],['はなせます','話せます','I can speak Japanese.']
  ],['にほんご が','日本語が']);
  verb('kuru','くる','come','ここ に','ここに',[
    ['くる','来る','I come here.'],['きます','来ます','I come here.'],['こない','来ない','I do not come here.'],['きません','来ません','I do not come here.'],['きた','来た','I came here.'],['きて ください','来てください','Please come here.'],['きたい です','来たいです','I want to come here.'],['こられます','来られます','I can come here.']
  ]);
  function lines(rows) { return rows.map(r=>({kana:r[0],ttsText:r[1],english:r[2]})); }
  const monologues=[
    {id:'intro',title:'A little about me',description:'Introduce yourself and invite a conversation.',lines:lines([
      ['はじめまして。','初めまして。','Nice to meet you.'],
      ['わたし は イギリス から きました。','私はイギリスから来ました。','I am from the UK.'],
      ['ソフトウェアエンジニア です。','ソフトウェアエンジニアです。','I am a software engineer.'],
      ['にほんご を べんきょう して います。','日本語を勉強しています。','I am studying Japanese.'],
      ['しゅうまつ は よく やま に いきます。','週末はよく山に行きます。','I often go to the mountains at weekends.'],
      ['よろしく おねがいします。','よろしくお願いします。','I am glad to meet you.']
    ])},
    {id:'day',title:'My typical day',description:'Connect your morning, work, and evening.',lines:lines([
      ['まいあさ しちじ に おきます。','毎朝七時に起きます。','I wake up at seven every morning.'],
      ['まず、 コーヒー を のみます。','まず、コーヒーを飲みます。','First, I have some coffee.'],
      ['それから、 いえ で はたらきます。','それから、家で働きます。','Then I work from home.'],
      ['しごと の あと で ジム に いきます。','仕事の後でジムに行きます。','After work, I go to the gym.'],
      ['よる は ほん を よんで、 はやく ねます。','夜は本を読んで、早く寝ます。','In the evening, I read a book and go to bed early.']
    ])},
    {id:'weekend',title:'A weekend story',description:'Talk about a good day using the past tense.',lines:lines([
      ['きのう は ともだち と やま に いきました。','昨日は友達と山に行きました。','Yesterday I went to the mountains with a friend.'],
      ['てんき が よかった ので、 たくさん あるきました。','天気が良かったので、たくさん歩きました。','The weather was good, so we walked a lot.'],
      ['ちょうじょう から の けしき は とても きれい でした。','頂上からの景色はとてもきれいでした。','The view from the top was very beautiful.'],
      ['そのあと、 カフェ で ごはん を たべました。','その後、カフェでご飯を食べました。','After that, we ate at a café.'],
      ['すこし つかれました が、 たのしかった です。','少し疲れましたが、楽しかったです。','I was a little tired, but it was fun.']
    ])},
    {id:'mywork',title:'What I do',description:'Explain a working day in a few natural sentences.',lines:lines([
      ['わたし は ソフトウェアエンジニア です。','私はソフトウェアエンジニアです。','I am a software engineer.'],
      ['ふだん は いえ で はたらいて います。','普段は家で働いています。','I usually work from home.'],
      ['まいにち、 チーム と はなします。','毎日、チームと話します。','I talk with my team every day.'],
      ['いそがしい とき も あります が、 この しごと が すき です。','忙しい時もありますが、この仕事が好きです。','It can be busy, but I like this work.'],
      ['きゅうけい の とき に にほんご を れんしゅう します。','休憩の時に日本語を練習します。','I practise Japanese during my breaks.']
    ])}
  ];
  const escalator=[
    {label:'Statement',kana:'まいあさ いえ で コーヒー を のみます。',ttsText:'毎朝家でコーヒーを飲みます。',english:'I drink coffee at home every morning.',note:'Start with a useful sentence. Say it smoothly.'},
    {label:'Negative',kana:'まいあさ いえ で コーヒー を のみません。',ttsText:'毎朝家でコーヒーを飲みません。',english:'I do not drink coffee at home every morning.',note:'Change のみます to のみません.'},
    {label:'Question',kana:'あさ いえ で コーヒー を のみますか。',ttsText:'朝家でコーヒーを飲みますか。',english:'Do you drink coffee at home in the morning?',note:'Return to the positive form and add か to ask a question.'},
    {label:'Reply',kana:'はい、 まいあさ のみます。',ttsText:'はい、毎朝飲みます。',english:'Yes, I drink it every morning.',note:'Leave out information that is already understood.'},
    {label:'Time & place',kana:'しゅうまつ は カフェ で コーヒー を のみます。',ttsText:'週末はカフェでコーヒーを飲みます。',english:'At weekends, I drink coffee at a café.',note:'Swap the time and place while keeping the sentence shape.'},
    {label:'Connect an idea',kana:'カフェ で コーヒー を のんでから、 さんぽ します。',ttsText:'カフェでコーヒーを飲んでから、散歩します。',english:'After having coffee at a café, I go for a walk.',note:'Use のんでから to connect the next action.'}
  ];
  return {islands,sentences,verbs,monologues,escalator};
})();
