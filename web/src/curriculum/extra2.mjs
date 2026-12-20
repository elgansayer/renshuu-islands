// N2. Aligned scenario banks. Rows are deliberately coupled: never combine
// an arbitrary organisation with an unrelated event or access condition.
const courses=[],lex=new Map(),unread=new Set();
function dict(s) {
 for(const pair of s.trim().split(/\s+/)){
  const [k,r]=pair.split('=');
  if(!k||!r)throw Error(pair)
  lex.set(k,r)
 }
}
function kana(s) {
 return s.replaceAll("何です","なんです").replaceAll("出す","だす").replace(/(?<!提)出さ/g,"ださ").replaceAll("思い出し","おもいだし").replaceAll("降り出し","ふりだし").replaceAll("会い","あい").replaceAll("会っ","あっ").replaceAll("応えて","こたえて").replace(/(?<![一-龯々])話は/g,"はなしは").replace(/(?<![一-龯々])話が/g,"はなしが").replaceAll("別れ","わかれ").replaceAll("少し","すこし").replaceAll("楽しみ","たのしみ").replaceAll("急が","いそが").replaceAll("通う","かよう").replaceAll("通った","かよった").replaceAll("通す","とおす").replaceAll("間の取","まのと").replaceAll("言い方","いいかた").replaceAll("先ほど","さきほど").replaceAll("上が","あが").replaceAll("働き方","はたらきかた").replaceAll("降りる","おりる").replaceAll("降りた","おりた").replaceAll("降りて","おりて").replaceAll("降りな","おりな").replaceAll("起こり得る","おこりうる").replaceAll("何度","なんど").replaceAll("何と","なんと").replaceAll("何でも","なんでも").replaceAll("何か","なにか").replaceAll("見出し","みだし").replaceAll("上げ","あげ").replaceAll("上が","あが").replaceAll("急ぐ","いそぐ").replaceAll("決め","きめ").replaceAll("決ま","きま").replaceAll("生む","うむ").replaceAll("増す","ます").replaceAll("話も","はなしも").replaceAll("実現するかどうかは別","実現するかどうかはべつ").replace(/[一-龯々]+/gu,w=>{
 let out='';
 while(w){
 let part=w;
 while(part&&!lex.has(part))part=part.slice(0,-1);
 if(!part){unread.add(w);return w}
 out+=lex.get(part);
 w=w.slice(part.length)
 }
 return out
 })
}
function bank(src) {
 const rows=src.trim().split('\n').map(s=>s.split(';').map(pair=>{
  const [j,e]=pair.split('/');
  if(!e)throw Error(pair)
  return [j,e];
 }));
 if(rows.length!==19)throw Error('bank size '+rows.length);
 return rows
}
const cues=[
 'Explain the practical effect to someone who has to make a choice.',
 'Give a real example from your own town or workplace.',
 'Brief a friend on the situation and add one detail that matters.',
 'Compare two experiences of your own. Use the pattern in the second.',
 'Record a short voice message, then say it again from memory.',
 'Give your view and explain how someone else might see it.',
 'Describe a situation you would like to change and give a reason.',
 'Tell a colleague what happened and what to do next.',
 'Invent a short exchange with someone who questions your account.',
 'Relate this to your next trip or a project of your own.'
];
function topic(key,title,rows,followups,src) {
 const follow=followups.trim().split('\n').map(s=>s.split('/'));
 const parts=src.trim().split('\n');
 if(parts.length!==19)throw Error(title+' size '+parts.length)
 for(const [i,row] of parts.entries()){
 const [grammar,name,rule,jp,en]=row.split('~');
 if(!grammar||!name||!rule||!jp||!en)throw Error(row)
 const [question,followEn]=follow[i%follow.length];
 const lines=rows.map((fields,k)=>{
 const put=(s,t)=>s.replace(/@([A-Z])/g,(_,ch)=>fields[ch.charCodeAt(0)-65][t]);
 const source=put(jp,0), gloss=put(en,1).replace(/\ba (?=actor|editor|interpreter|architect|animated)/gi,"an ");
 if(source.split('|').length!==gloss.split('|').length||!source.includes('|'))throw Error(row)
 const j=source.replaceAll('|','');
 return [j,kana(source),gloss[0].toUpperCase()+gloss.slice(1)]
 });
 courses.push({id:'n2-plus-'+key+'-'+(i+1),topic:title,name,grammar,rule,
 prompt:cues[(i+courses.length*2)%cues.length]+' Use '+grammar+' in your response.',
 follow:question,followKana:kana(question),followEn,lines})
 }
}
dict('公開講座=こうかいこうざ 大学=だいがく 学生=がくせい 写真展=しゃしんてん 美術館=びじゅつかん 会員=かいいん 研修会=けんしゅうかい 本社=ほんしゃ 社員=しゃいん 講習会=こうしゅうかい 消防署=しょうぼうしょ 住民=じゅうみん 試食会=ししょくかい 農協=のうきょう 組合員=くみあいいん 読書会=どくしょかい 図書館=としょかん 利用者=りようしゃ 演奏会=えんそうかい 音楽院=おんがくいん 卒業生=そつぎょうせい 見学会=けんがくかい 工場=こうじょう 従業員=じゅうぎょういん 体験教室=たいけんきょうしつ 公民館=こうみんかん 親子=おやこ 映画祭=えいがさい 市役所=しやくしょ 市民=しみん 説明会=せつめいかい 学校=がっこう 保護者=ほごしゃ 相談会=そうだんかい 病院=びょういん 患者=かんじゃ 交流会=こうりゅうかい 商工会=しょうこうかい 経営者=けいえいしゃ 討論会=とうろんかい 新聞社=しんぶんしゃ 読者=どくしゃ 展示会=てんじかい 博物館=はくぶつかん 研究者=けんきゅうしゃ 発表会=はっぴょうかい 文化=ぶんか 受講生=じゅこうせい 勉強会=べんきょうかい 支店=してん 新人=しんじん 講演会=こうえんかい 協会=きょうかい 教員=きょういん 上映会=じょうえいかい 劇場=げきじょう 招待客=しょうたいきゃく')
dict("限=かぎ 参加費=さんかひ 免除=めんじょ 防災=ぼうさい 地元=じもと 登録=とうろく 家族=かぞく 入学=にゅうがく 健康=けんこう 誰=だれ 優先=ゆうせん 一般=いっぱん 方=かた 参加=さんか 何=なに 必要=ひつよう 今日=きょう 予約=よやく 不要=ふよう 条件=じょうけん 一=ひと 変=か 年齢=ねんれい 問=と 申=もう 込=こ 多=おお 有無=うむ 受付=うけつけ 名前=なまえ 書=か 初=はじ 人=ひと 伝=つた 対象=たいしょう 開=ひら 備=そな 向=む 資料=しりょう 作=つく 中心=ちゅうしん 大勢=おおぜい 集=あつ 先立=さきだ 注意事項=ちゅういじこう 発表=はっぴょう 当=あ 協力=きょうりょく 求=もと 際=さい 身分証=みぶんしょう 提示=ていじ 通=つう 招待状=しょうたいじょう 受=う 取=と 申込者数=もうしこみしゃすう 応=おう 会場=かいじょう 変更=へんこう 予算次第=よさんしだい 定員=ていいん 達=たっ 次第=しだい 締=し 切=き 十人以上=じゅうにんいじょう 団体割引=だんたいわりびき 申込者=もうしこみしゃ 十人=じゅうにん 満=み 場合=ばあい 開催=かいさい 見送=みおく 入場券=にゅうじょうけん 一人様=ひとりさま 二枚=にまい 先行予約=せんこうよやく")
dict("引=ひ 以上=いじょう 最後=さいご 責任=せきにん 持=も 前=まえ 確=たし 出=で 質問=しつもん 手伝=てつだ 頼=たの 決=き 上=うえ 準備=じゅんび 全力=ぜんりょく 尽=つ 自分=じぶん 遅=おく 事前=じぜん 連絡=れんらく 約束=やくそく 守=まも 責任者=せきにんしゃ 一人=ひとり 代=か 日程=にってい 早=はや 公表=こうひょう 急=きゅう 司会=しかい 欠席=けっせき 中止=ちゅうし 知=し 使=つか 延期=えんき 得=え 予算=よさん 足=た 寄付=きふ 募=つの 全部一人=ぜんぶひとり 抱=かか 成功=せいこう 役割=やくわり 駅=えき 近=ちか 越=こ 直接聞=ちょくせつき 仕事=しごと 休=やす 行=い 気=き 予定=よてい 目的=もくてき 説明=せつめい 許可=きょか 募集=ぼしゅう 始=はじ")
dict("改修=かいしゅう 間=あいだ 意見=いけん 分=わ 病棟=びょうとう 移転=いてん 商店街=しょうてんがい 再生=さいせい 路線=ろせん 再編=さいへん 水道管=すいどうかん 交換=こうかん 校庭=こうてい 整備=せいび 海岸=かいがん 清掃=せいそう 保育所=ほいくしょ 新設=しんせつ 市場=いちば 公園=こうえん 拡張=かくちょう 古民家=こみんか 修復=しゅうふく 給食=きゅうしょく 見直=みなお 河川=かせん 増築=ぞうちく 窓口=まどぐち 統合=とうごう 企業=きぎょう 誘致=ゆうち 登山道=とざんどう 改築=かいちく 欠=か 関=かん 工期=こうき 問題=もんだい 移転費=いてんひ 空=あ 店舗=てんぽ 数=かず 運転手=うんてんしゅ 断水=だんすい 期間=きかん 工事=こうじ 時期=じき 処分費=しょぶんひ 保育士=ほいくし 確保=かくほ 賃料=ちんりょう 用地=ようち 材料費=ざいりょうひ 食材=しょくざい 価格=かかく 同意=どうい 休館=きゅうかん 人員=じんいん 配置=はいち 補助金=ほじょきん 額=がく 通学=つうがく 距離=きょり 資材=しざい 運搬=うんぱん 仮=かり 保管場所=ほかんばしょ 案=あん 利点=りてん 報告書=ほうこくしょ 鉄道会社=てつどうがいしゃ 送付=そうふ 医師会=いしかい 商店会=しょうてんかい 会社=がいしゃ 水道局=すいどうきょく 教育委員会=きょういくいいんかい 漁協=ぎょきょう 市=し 担当者=たんとうしゃ 出店者=しゅってんしゃ 自治会=じちかい 所有者=しょゆうしゃ 栄養士=えいようし 県=けん 司書=ししょ 職員代表=しょくいんだいひょう 地元企業=じもときぎょう 会=かい 山岳会=さんがくかい 学芸員=がくげいいん 先=さき 調=しら 対=たい 反対=はんたい 答=こた 重大=じゅうだい 結果=けっか 関係者=かんけいしゃ 支持=しじ 提案=ていあん 計画=けいかく 練=ね 直=なお 調査結果=ちょうさけっか 基=もと 費用=ひよう 算出=さんしゅつ 方針=ほうしん 沿=そ 進=すす 専門家=せんもんか 指導=しどう 効果=こうか 検証=けんしょう 指摘=してき 踏=ふ 再検討=さいけんとう 抜=ぬ 実現=じつげん 当事者抜=とうじしゃぬ 加=くわ 検討=けんとう 課題=かだい 整理=せいり 会議=かいぎ 正式=せいしき 承認=しょうにん 最大=さいだい 段差=だんさ 病床=びょうしょう 増=ふ 客足=きゃくあし 戻=もど 乗=の 継=つ 改善=かいぜん 漏水=ろうすい 防=ふせ 減=へ 生=い 物=もの 待機児童=たいきじどう 衛生状態=えいせいじょうたい 緑=みどり 景観=けいかん 食品=しょくひん 水害=すいがい 閲覧席=えつらんせき 待=ま 時間=じかん 短=みじか 雇用=こよう 授業=じゅぎょう 選択肢=せんたくし 遭難=そうなん 収蔵品=しゅうぞうひん 話=はな 合=あ")
dict("賛成=さんせい 思=おも 根拠=こんきょ 考=かんが 必=かなら 結論=けつろん 見落=みお 心配=しんぱい 別=べつ 強引=ごういん 相手=あいて 立場=たちば 財政=ざいせい 厳=きび 今=いま 白紙=はくし 環境=かんきょう 影響=えいきょう 是非=ぜひ 細=こま 数字=すうじ 確認=かくにん 声=こえ 聞=き 理由=りゆう 示=しめ 安全=あんぜん 最優先=さいゆうせん 判断=はんだん 人口=じんこう 家=や 高齢化=こうれいか 介護=かいご 需要=じゅよう 高=たか 物価=ぶっか 家計=かけい 負担=ふたん 観光客=かんこうきゃく 街=まち 活気=かっき 在宅勤務=ざいたくきんむ 広=ひろ 通勤客=つうきんきゃく 技術=ぎじゅつ 進歩=しんぽ 作業=さぎょう 楽=らく 少子化=しょうしか 生徒=せいと 気温=きおん 氷=こおり 解=と 交通網=こうつうもう 発達=はったつ 行動範囲=こうどうはんい 伸=の 生産=せいさん 電気代=でんきだい 節電意識=せつでんいしき 都市化=としか 人手不足=ひとでぶそく 深刻=しんこく 残業=ざんぎょう 景気=けいき 回復=かいふく 消費=しょうひ 高層化=こうそうか 景色=けしき 規制=きせい 緩=ゆる 競争=きょうそう 激=はげ 砂漠化=さばくか 農地=のうち 通信費=つうしんひ 下=さ 燃料費=ねんりょうひ 輸送費=ゆそうひ 町=まち 傾向=けいこう 続=つづ 減少=げんしょう 伴=ともな 上昇=じょうしょう 増加=ぞうか 普及=ふきゅう 拡大=かくだい 値=ね 値上=ねあ 深刻化=しんこくか 緩和=かんわ 低下=ていか 原因=げんいん 注目=ちゅうもく 介護需要=かいごじゅよう 負担増=ふたんぞう 作業負担=さぎょうふたん 軽減=けいげん 生徒数=せいとすう 緑地=りょくち 変化=へんか 激化=げきか 生活=せいかつ 一番影響=いちばんえいきょう 十年前=じゅうねんまえ 比=くら 対策=たいさく 各地=かくち 一方=いっぽう 地域=ちいき 差=さ 目立=めだ 従来=じゅうらい 予想=よそう 反=はん 大=おお 五年=ごねん 一年=いちねん 見=み 徐々=じょじょ 明=あき 議論=ぎろん 深=ふか 情報=じょうほう 長期計画=ちょうきけいかく 契機=けいき 新=あら 調査=ちょうさ 最新=さいしん 統計=とうけい 今後=こんご 背景=はいけい")
dict("保管=ほかん 中=なか 作物=さくもつ 写真家=しゃしんか 書家=しょか 演奏家=えんそうか 大切=たいせつ 出会=であ 練習=れんしゅう 仕上=しあ 見出=みだ 何日=なんにち 会話=かいわ 人間=にんげん 人物=じんぶつ 大人=おとな 人気=にんき 対立=たいりつ")
const events=bank(`
公開講座/the public lecture;大学/the university;学生/students
写真展/the photography exhibition;美術館/the art museum;会員/members
研修会/the training session;本社/head office;社員/company employees
防災講習会/the disaster preparedness course;消防署/the fire station;地元の住民/local residents
試食会/the tasting;農協/the farming cooperative;組合員/cooperative members
読書会/the book discussion;図書館/the library;登録利用者/registered users
演奏会/the concert;音楽院/the conservatoire;卒業生/alumni
見学会/the site tour;工場/the factory;従業員の家族/employees’ families
体験教室/the introductory class;公民館/the community centre;親子/parents and children
映画祭/the film festival;市役所/city hall;市民/city residents
入学説明会/the admissions briefing;学校/the school;保護者/parents and guardians
健康相談会/the health advice session;病院/the hospital;患者/patients
交流会/the networking event;商工会/the chamber of commerce;経営者/business owners
討論会/the public debate;新聞社/the newspaper publisher;読者/readers
展示会/the exhibition;博物館/the history museum;研究者/researchers
発表会/the recital;文化センター/the arts centre;受講生/course participants
勉強会/the study session;支店/the branch office;新人/new recruits
講演会/the guest lecture;協会/the association;教員/teachers
上映会/the screening;劇場/the theatre;招待客/invited guests
`)
topic('entry','Tickets and access',events,`
誰を優先すべきですか。/Who should get priority?
参加するには何が必要ですか。/What do you need to take part?
条件を一つ変えるとしたら、どうしますか。/Which condition would you change?
申し込みが多すぎたらどうしましょう。/What should we do if too many people apply?
初めての人には何と伝えますか。/What would you tell a newcomer?
`,`
に限り~Who qualifies for a waiver~Noun + に限り restricts the benefit that follows. Look for the eligible group before the particle.~@Aでは@Cに限り、|参加費を免除します。~Only @C at @A|will have their fees waived.
に限らず~An invitation beyond the usual group~Noun + に限らず extends the scope. Name an additional group with も.~@Aには@Cに限らず、|一般の方も参加できます。~Participation in @A is open beyond @C|to the general public too.
に限って~An exception today~Time + に限って singles out an exceptional occasion. Contrast a standing policy with this specific date.~今日に限って、|@Aの予約は不要だ。~Just for today,|no reservation is needed for @A.
を問わず~No age barrier~Put a criterion immediately before を問わず. The result applies regardless of its value.~@Aは年齢を問わず、|どなたでも申し込めます。~Regardless of age,|anyone can sign up for @A.
にかかわらず~Registration either way~Pair の有無 with にかかわらず to explicitly include both possibilities.~予約の有無にかかわらず、|@Aの受付で名前を書いてください。~Whether or not you booked,|write your name at the desk for @A.
を対象に~A target audience~Group + を対象に identifies intended beneficiaries without necessarily excluding others.~@Bが@Cを対象に|@Aを開く。~@B will hold|@A for @C.
向けに~Tailoring a handout~Audience + 向けに marks deliberate design. 向き instead expresses suitability.~@Aに備え、|@C向けに資料を作った。~In preparation for @A,|we prepared materials for @C.
を中心に~The main participants~Use を中心に after the core group. Other participants may be present.~@Aには、|@Cを中心に大勢が集まった。~At @A,|a large crowd gathered, mainly @C.
に先立ち~Before the doors open~Event noun + に先立ち places a preparatory action first in formal reports.~@Aに先立ち、|@Bが注意事項を発表した。~Ahead of @A,|@B issued precautions.
に当たって~Preparing for an occasion~Dictionary verb + に当たって introduces a significant occasion requiring preparation.~@Aを開くに当たって、|@Bに協力を求めた。~As we prepared to hold @A,|we asked @B for help.
に際して~Rules at the point of entry~Action noun + に際して introduces formal guidance for that occasion.~@Aへの参加に際して、|身分証をご提示ください。~When attending @A,|please show proof of identity.
を通じて~An intermediary~Organisation + を通じて names a channel. With time periods the same form can mean throughout.~@Bを通じて|@Aの招待状を受け取った。~Through @B|I received an invitation to @A.
に応じて~Scaling the venue~Noun + に応じて links an adjustment to the size or nature of a need.~@Aの申込者数に応じて、|会場を変更します。~Depending on how many people sign up for @A,|we will change venues.
次第だ~The deciding factor~Noun + 次第だ identifies what a decision depends on. A verb stem before 次第 instead means as soon as.~@Aを開けるかどうかは、|@Bの予算次第だ。~Whether we can hold @A|depends on the budget available to @B.
次第~As soon as places run out~Verb stem + 次第 promises an immediate response. Compare a noun followed by 次第だ for dependence.~定員に達し次第、|@Aの受付を締め切ります。~As soon as we reach capacity,|we will close registration for @A.
以上~An inclusive minimum~Number + 以上 includes the stated number. 超える excludes it.~@Aには|十人以上の団体割引がある。~For @A,|groups of ten or more get a discount.
に満たない~Below the threshold~Number + に満たない excludes the threshold itself. Use なら or 場合 to state a consequence.~@Aの申込者が十人に満たない場合、|開催を見送ります。~If fewer than ten people sign up for @A,|we will put the event on hold.
につき~Per person~Unit + につき specifies an allocation. A reason noun before につき signals a different usage.~@Aの入場券は|お一人様につき二枚までです。~Admission tickets for @A|are limited to two per person.
に限る~Restricted admission~Noun + に限る at the end of a notice restricts the category that qualifies. With a verb it can express a personal preference.~@Aの先行予約は|@Cに限る。~Advance booking for @A|is restricted to @C.
`)
topic('duty','Promises and responsibilities',events,`
引き受ける前に何を確かめますか。/What will you check before agreeing?
誰に手伝いを頼みますか。/Who will you ask for help?
どこまで自分で決められますか。/What can you decide on your own?
約束を守れないときはどうしますか。/What if you cannot keep a promise?
代わりの人に何を伝えますか。/What will you tell your replacement?
`,`
以上は~Following through on a commitment~Plain verb + 以上は treats an accepted fact as grounds for a duty. Compare a number + 以上 for a minimum.~@Aを引き受けた以上は、|最後まで責任を持つ。~Now that I have taken charge of @A,|I will see it through.
からには~A public commitment~Plain clause + からには stresses a commitment made in light of the premise.~@Aに出るからには、|何か一つは質問したい。~Since I am attending @A,|I want to ask at least one question.
上は~A formal resolution~Past verb + 上は has a formal, resolute tone. Follow it with a decision or obligation.~@Aの開催を決めた上は、|準備に全力を尽くす。~Having resolved to hold @A,|we will put everything into the preparations.
ものだ~Accepted practice~Dictionary verb + ものだ can express a social norm. Past verb + ものだ often signals a memory.~@Aに遅れるなら、|事前に連絡するものだ。~If you are running late for @A,|it is customary to let people know beforehand.
ものではない~Advice against a habit~Dictionary verb + ものではない warns against conduct as a general principle.~@Aの責任者だからといって、|何でも一人で決めるものではない。~Even if you run @A,|you should not decide everything alone.
べきだ~What organisers should do~Dictionary verb + べきだ gives a judgement about proper conduct. する may become すべき.~@Aの日程は|早めに公表すべきだ。~The dates for @A|should be announced early.
べきではない~Advising against a decision~Negate べき with ではない to oppose an action. This differs from saying there is no need.~@Aの参加費を|急に引き上げるべきではない。~The fee for @A|should not be increased without warning.
わけにはいかない~Bound by circumstances~Dictionary verb + わけにはいかない rules out a choice for a social or moral reason.~@Aの司会を頼まれたので、|欠席するわけにはいかない。~I was asked to host @A,|so I cannot very well miss it.
ないわけにはいかない~A reluctant necessity~Negative verb + わけにはいかない uses two negatives to convey unavoidable action.~@Aを中止するなら、|@Bに知らせないわけにはいかない。~If we cancel @A,|we simply must notify @B.
ざるを得ない~No option left~Replace ない with ざるを得ない. Use せざる rather than しざる for する.~会場が使えず、|@Aを延期せざるを得ない。~With the venue unavailable,|we have no choice but to postpone @A.
よりほかない~Only one route remains~Dictionary verb + よりほかない presents a last resort after other options fail.~@Aの予算が足りず、|寄付を募るよりほかない。~The budget for @A falls short,|so our only option is to seek donations.
ことはない~Dispelling a worry~Dictionary verb + ことはない reassures someone an action is unnecessary. Distinguish past + ことがない for lack of experience.~@Aの準備を|全部一人で抱え込むことはない。~When preparing for @A,|there is no need to shoulder everything alone.
ことだ~A practical recommendation~Dictionary or negative verb + ことだ gives direct advice on how to reach a goal.~@Aを成功させたいなら、|まず役割を決めることだ。~If you want @A to succeed,|start by assigning roles.
に越したことはない~Best if possible~Verb or adjective + に越したことはない recommends an ideal without making it mandatory.~@Aの会場は|駅に近いに越したことはない。~As for the venue for @A,|the closer it is to the station the better.
に限る~A preferred solution~Dictionary verb + に限る gives a strong personal recommendation. A noun in a notice may instead set a limit.~@Aについては、|@Bに直接聞くに限る。~For information on @A,|nothing beats asking @B directly.
てまで~How far is too far~Te-form + まで singles out an extreme sacrifice, often to question its worth.~仕事を休んでまで|@Aに行く気はない。~I am unwilling to go so far as to take time off work|to attend @A.
てでも~Determination despite cost~Te-form + でも accepts a difficult measure to achieve a strongly desired result.~予定を変えてでも|@Aに参加したい。~Even if I have to rearrange my plans,|I want to attend @A.
ようでは~A performance warning~Plain clause + ようでは presents a troubling state that makes a good outcome unlikely.~@Aの目的も説明できないようでは、|協力は得られない。~If we cannot even explain the purpose of @A,|we will not secure support.
ないことには~A necessary first step~Negative verb + ことには precedes an outcome that remains impossible until a prerequisite is met.~@Bの許可を得ないことには、|@Aの募集は始められない。~Unless we obtain permission from @B,|we cannot recruit participants for @A.
`)
// Each project includes a specific purpose, a competing constraint and a partner.
const projects=bank(`
駅の改修/the station renovation;段差をなくす/remove changes of level;鉄道会社/the rail operator;工期/the construction period
病棟の移転/the hospital ward move;病床を増やす/add beds;医師会/the medical association;移転費/the relocation costs
商店街の再生/the shopping street revival;客足を取り戻す/win shoppers back;商店会/the traders’ association;空き店舗の数/the number of vacant premises
路線の再編/the route overhaul;乗り継ぎを改善する/improve connections;バス会社/the bus company;運転手の数/the number of drivers
水道管の交換/the water main replacement;漏水を防ぐ/prevent leaks;水道局/the water authority;断水の期間/the length of the water outage
校庭の整備/the school grounds upgrade;けがを減らす/reduce injuries;教育委員会/the board of education;工事の時期/the timing of the work
海岸の清掃/the beach clean-up;生き物を守る/protect wildlife;漁協/the fishing cooperative;ごみの処分費/the cost of waste disposal
保育所の新設/the new nursery project;待機児童を減らす/shorten childcare waiting lists;市の担当者/city officials;保育士の確保/securing childcare staff
市場の移転/the market relocation;衛生状態を改善する/improve hygiene;出店者/the stallholders;賃料/the rent
公園の拡張/the park expansion;緑を増やす/add greenery;自治会/the residents’ association;用地の確保/acquiring land
古民家の修復/the restoration of old houses;景観を守る/preserve the streetscape;所有者/the owners;材料費/the cost of materials
給食の見直し/the school lunch review;食品ロスを減らす/cut food waste;栄養士/the dietitian;食材の価格/ingredient prices
河川の整備/the river improvement project;水害を防ぐ/prevent flooding;県の担当者/prefectural officials;住民の同意/residents’ consent
図書館の増築/the library extension;閲覧席を増やす/add reading seats;司書/the librarians;休館の期間/the closure period
窓口の統合/the merger of service desks;待ち時間を短くする/shorten waiting times;職員代表/the staff representative;人員の配置/staff allocation
企業の誘致/the business attraction scheme;雇用を生む/create jobs;地元企業/local firms;補助金の額/the size of the subsidy
学校の統合/the school merger;授業の選択肢を増やす/offer more class options;保護者会/the parents’ association;通学の距離/travel distance to school
登山道の整備/the trail upgrade;遭難を防ぐ/prevent mountain accidents;山岳会/the climbing club;資材の運搬/transporting materials
美術館の改築/the art museum rebuild;収蔵品を守る/protect the collection;学芸員/the curators;仮の保管場所/temporary storage space
`)
topic('policy','Planning public works',projects,`
誰の意見が欠かせませんか。/Whose views are essential?
この案にはどんな利点がありますか。/What are the advantages of this proposal?
何を先に調べるべきですか。/What needs investigating first?
反対する人にどう答えますか。/How would you answer an opponent?
結果はどう確かめますか。/How will you check the results?
`,`
をめぐって~At the centre of debate~Noun + をめぐって introduces the matter around which views or disputes circulate.~@Aをめぐって、|住民の間で意見が分かれた。~Over @A,|local opinion was divided.
に関して~Regarding a specific issue~Noun + に関して formally limits the scope of a statement. Use に関する before another noun.~@Aに関しては、|@Dが問題になった。~Regarding @A,|@D became an issue.
に関する~Linking a topic to a report~Use noun + に関する immediately before the head noun. The resulting phrase is a single noun group.~@Aに関する報告書を|@Cに送付した。~We sent the report on @A|to @C.
に対して~Directing a request~Noun + に対して can point to the recipient of a demand. A whole clause before のに対して instead signals contrast.~@Cに対して、|@Aへの協力を求めた。~We approached @C|to ask for help with @A.
にとって~From a stakeholder’s position~Noun + にとって identifies whose evaluation matters. Use it with a judgement rather than a directed action.~@Cにとって、|@Dは重大な問題だ。~For @C,|@D is a serious issue.
をはじめ~Naming a representative example~Noun + をはじめ gives a leading example of a larger group. Add とする to modify a noun.~@Cをはじめ、|多くの関係者が@Aを支持した。~Starting with @C,|many stakeholders backed @A.
をもとに~Turning input into a draft~Source noun + をもとに marks material used to create something new.~@Cの提案をもとに、|@Aの計画を練り直した。~Using a proposal from @C,|we revised the plans for @A.
に基づいて~Grounded in evidence~Noun + に基づいて points to a firm basis such as data, regulations or a decision.~調査結果に基づいて、|@Aの費用を算出した。~Based on survey findings,|we calculated the cost of @A.
に沿って~Following an agreed policy~Plan noun + に沿って marks alignment with a policy or intention. Physical routes can take the same expression.~市の方針に沿って、|@Aを進める。~In line with city policy,|we will proceed with @A.
のもとで~Working under supervision~Noun + のもとで marks the authority or circumstances under which work takes place.~専門家の指導のもとで、|@Aの効果を検証した。~Under expert guidance,|we assessed the impact of @A.
を踏まえて~Taking findings into account~Evidence noun + を踏まえて signals that an earlier finding informs a subsequent decision.~@Cの指摘を踏まえて、|@Aの時期を再検討した。~Taking the points raised by @C into account,|we reconsidered the timing of @A.
を抜きにしては~An indispensable voice~Noun + を抜きにしては requires a negative conclusion. It rules out excluding an essential element.~@Cの協力を抜きにしては、|@Aは実現できない。~Without the cooperation of @C,|we cannot make @A a reality.
抜きで~Leaving someone out~Noun + 抜きで describes an omission. The sentence need not have a negative ending.~当事者抜きで|@Aの方針が決まった。~Without the people directly affected,|a policy was settled for @A.
に加えて~One more consideration~Noun + に加えて extends a list with a comparable concern. Use も on the addition.~予算に加えて、|@Dも検討する必要がある。~In addition to the budget,|we need to consider @D.
とともに~Acting jointly~Person or organisation + とともに names a collaborator in a formal report. A change before it can instead mean as.~@Cとともに、|@Aの課題を整理した。~Together with @C,|we identified the challenges facing @A.
において~A formal setting~Noun + において places an event in a setting. Use における to modify another noun.~市の会議において、|@Aが正式に承認された。~At a city meeting,|@A was formally approved.
における~An issue within a field~Noun + における directly modifies the following noun in formal prose.~@Aにおける最大の課題は|@Dだ。~The biggest challenge in @A|is @D.
上で~For the purpose of doing~Dictionary form + 上で frames a practical consideration. Past form + 上で instead orders two steps.~@B上で、|@Cの協力が欠かせない。~To @B,|cooperation from @C is essential.
た上で~Reaching a considered decision~Past verb + 上で places a deliberate preparatory step before the main action.~@Cと話し合った上で、|@Aの日程を決める。~After consulting @C,|we will set the dates for @A.
`)
topic('decision','Debate and counterarguments',projects,`
何を根拠にそう考えますか。/What grounds do you have for that view?
結論を急ぐと何を見落としますか。/What might a hasty conclusion miss?
別の案を出すとしたら何ですか。/What alternative would you propose?
考えが変わったのはなぜですか。/What made you change your mind?
相手の立場ならどう思いますか。/How would you feel in their position?
`,`
からといって~Challenging an assumption~Plain clause + からといって often precedes a partial negative. Accept the premise while rejecting the inference.~@Aに賛成だからといって、|問題がないと思っているわけではない。~Just because I support @A|does not mean I see no problems.
とは限らない~Questioning a guarantee~Plain clause + とは限らない denies certainty while leaving the stated possibility open.~@Aが必ずしも|成功するとは限らない。~In the case of @A,|success is by no means guaranteed.
わけではない~Correcting a perceived motive~Plain verb + わけではない corrects an inference. It is weaker than insisting something is impossible.~費用を心配しているだけで、|@Aに反対しているわけではない。~I am simply worried about the cost,|which does not mean I oppose @A.
というものではない~Rejecting a simplistic solution~Use ば followed by いいというものではない to challenge the idea that one step is enough.~@Aは、|予算を増やせばいいというものではない。~When it comes to @A,|simply increasing the budget will not do.
というものだ~An emphatic judgement~Plain predicate + というものだ presents a judgement as plain common sense. It can sound critical.~説明もせずに@Aを決めるのは、|あまりに強引というものだ。~Deciding on @A without explanation|is downright heavy-handed.
どころではない~A more urgent concern~Noun + どころではない says circumstances leave no room for the named action or project.~市の財政は厳しく、|今は@Aどころではない。~City finances are tight,|so now is hardly the time for @A.
どころか~An outcome in reverse~Verb + どころか overturns an expectation, usually with a stronger or opposite outcome.~@Aが進むどころか、|計画そのものが白紙に戻った。~Far from making progress on @A,|we were sent back to the drawing board.
ばかりか~More than anticipated~Plain clause + ばかりか adds another fact in the same direction. Mark the added element with も.~@Aは費用がかかるばかりか、|時間もかかる。~@A costs a lot of money|and takes considerable time as well.
のみならず~A formal addition~Noun + のみならず extends a list in formal or written language. The second element often takes も.~@Cのみならず、|地元の学生も@Aに協力した。~In addition to @C,|local students helped with @A.
はもとより~Beyond the obvious~Noun + はもとより treats the first item as obvious and adds something less predictable.~@Aでは費用はもとより、|環境への影響も調べた。~For @A we naturally examined costs|and also studied environmental effects.
はともかく~Setting one question aside~Noun + はともかく temporarily brackets one issue to focus on another. It leaves the first question unresolved.~@Aの是非はともかく、|説明は必要だ。~Whatever the merits of @A,|an explanation is necessary.
は別として~Separating feasibility and intent~A question ending in かどうか + は別として separates one issue from a different judgement.~@Aが実現するかどうかは別として、|目的には賛成だ。~Leaving aside whether @A is feasible,|I support the goal.
はさておき~Refocusing a meeting~Noun + はさておき deliberately postpones one topic to prioritise another.~細かい数字はさておき、|まず@Aの目的を確認しよう。~Setting the finer figures aside,|let us first review the aim of @A.
にしても~Conceding a point~Plain verb + にしても grants a possibility before stating what still needs doing.~@Aを急ぐにしても、|住民の声は聞くべきだ。~Even if we move quickly on @A,|we should still listen to residents.
としても~A hypothetical concession~Plain clause + としても grants a hypothetical case without committing to its truth.~仮に@Cが賛成したとしても、|@Aには時間がかかる。~Even supposing @C agreed,|@A would take time.
にしろ～にしろ~Whichever side you take~Repeat にしろ after parallel alternatives to give a conclusion shared by both.~@Aに賛成するにしろ反対するにしろ、|理由を示してほしい。~Whether you support or oppose @A,|please give your reasons.
にせよ~Whatever is eventually decided~Use a question + にせよ to leave the outcome open. The following point holds either way.~@Aをどう進めるにせよ、|安全が最優先だ。~However we proceed with @A,|safety comes first.
ようがない~No basis for a decision~Verb stem + ようがない means there is no means of doing something. Use しようがない with する verbs.~資料がなければ、|@Aの効果は判断しようがない。~Without documentation,|we have no way to assess the impact of @A.
ものか~An emphatic challenge~Plain predicate + ものか makes a forceful rhetorical rejection. Avoid this tone in formal negotiations.~住民の話も聞かずに、|@Aがうまくいくものか。~Without even hearing from residents,|how could @A possibly work?
`)
// Parallel nominal and verbal descriptions of a change, and the trend it sets off.
const trends=bank(`
人口の減少/population decline;人口が減る/the population shrinks;空き家が増える/more homes become vacant;空き家の増加/a rise in vacant properties
高齢化/population ageing;高齢化が進む/the population ages;介護の需要が高まる/demand for care grows;介護需要の増加/an increase in demand for care
物価の上昇/rising prices;物価が上がる/prices rise;家計の負担が増す/household budgets come under strain;家計の負担増/greater strain on household budgets
観光客の増加/rising visitor numbers;観光客が増える/visitor numbers rise;街に活気が戻る/the town comes back to life;街の活気の回復/a revival of the town
在宅勤務の普及/the spread of home working;在宅勤務が広がる/home working spreads;通勤客が減る/fewer people commute;通勤客の減少/a decline in commuters
技術の進歩/advances in technology;技術が進歩する/technology advances;作業が楽になる/the work gets easier;作業負担の軽減/a lighter workload
少子化/the declining birth rate;少子化が進む/the birth rate declines;生徒の数が減る/pupil numbers fall;生徒数の減少/a drop in pupil numbers
気温の上昇/rising temperatures;気温が上がる/temperatures climb;氷が解ける/the ice melts;氷の減少/a loss of ice
交通網の発達/transport network development;交通網が発達する/transport links improve;行動範囲が広がる/people travel farther afield;行動範囲の拡大/a widening range of travel
需要の拡大/growth in demand;需要が伸びる/demand grows;生産が増える/production increases;生産の増加/an increase in production
電気代の値上げ/electricity price rises;電気代が上がる/electricity gets dearer;節電意識が高まる/people become more conscious of saving power;節電意識の高まり/greater awareness of power conservation
都市化/urbanisation;都市化が進む/urbanisation progresses;緑が減る/green spaces shrink;緑地の減少/a decline in green space
人手不足の深刻化/a worsening labour shortage;人手不足が深刻になる/staff shortages worsen;残業が増える/overtime increases;残業の増加/an increase in overtime
景気の回復/economic recovery;景気が回復する/the economy recovers;消費が伸びる/consumer spending rises;消費の増加/higher consumer spending
高層化/the spread of tall buildings;高層化が進む/buildings get taller;街の景色が変わる/the skyline changes;景観の変化/a change in the skyline
規制の緩和/deregulation;規制が緩む/regulations ease;競争が激しくなる/competition intensifies;競争の激化/fiercer competition
砂漠化/desertification;砂漠化が進む/desertification advances;農地が減る/farmland contracts;農地の減少/a decline in farmland
通信費の低下/falling communication costs;通信費が下がる/communication costs fall;利用者が増える/user numbers grow;利用者の増加/growth in user numbers
燃料費の上昇/rising fuel costs;燃料費が上がる/fuel costs rise;輸送費がかさむ/transport costs mount;輸送費の増加/an increase in transport costs
`)
topic('trends','Social change and evidence',trends,`
あなたの町ではどうですか。/What is happening in your town?
この傾向は続くと思いますか。/Do you think this trend will last?
ほかにどんな原因が考えられますか。/What other causes might there be?
誰の生活に一番影響しますか。/Whose lives are affected most?
十年前と比べて何が変わりましたか。/What has changed in ten years?
`,`
につれて~Parallel developments~Use a changing verb in dictionary form before につれて for two naturally linked developments. Avoid commands in the result.~@Bにつれて、|@C。~As @B,|@C.
にしたがって~A gradual relationship~Dictionary verb + にしたがって expresses a progressive change in step with another. A rule noun instead marks compliance.~@Bにしたがって、|次第に@C。~As @B,|@C little by little.
に伴って~A related development~Change noun + に伴って links an accompanying development in formal language. It need not prove a direct cause.~@Aに伴って、|@C傾向がある。~Alongside @A,|the general trend is that @C.
に伴う~A trend as a noun phrase~Change noun + に伴う modifies a noun describing an accompanying development.~@Aに伴う@Dが|注目されている。~The trend accompanying @A, namely @D,|is attracting attention.
とともに~Two changes in step~Change verb + とともに marks parallel developments. A person before とともに instead indicates company.~@Bとともに、|@Cことが多い。~As @B,|we often find that @C.
に応じた~A response fitted to change~Noun + に応じた describes a response suited to changing conditions. The following word must be a noun.~@Aに応じた対策を|各地で検討している。~Measures tailored to @A|are under consideration in different regions.
一方で~A second side to a trend~Plain clause + 一方で juxtaposes two perspectives or concurrent developments. The second may qualify the first.~@B一方で、|地域による差も目立つ。~While @B,|regional differences also stand out.
に反して~Contrary to a forecast~Noun + に反して contrasts a result with expectations or wishes. Name the expectation first.~従来の予想に反して、|@Aが続いている。~Contrary to earlier predictions,|@A continues.
に反する~Conflicting with an assumption~Noun + に反する modifies an outcome that contradicts the named expectation or principle.~@Aという予想に反する結果が|出た。~A result contradicting the prediction of @A|has emerged.
に比べて~Comparing time periods~Noun + に比べて sets a benchmark for an explicit comparison. Use a matching time or group.~十年前に比べて、|@Aの影響が大きい。~Compared with a decade ago,|the impact of @A is greater.
にわたって~The duration of a study~Period noun + にわたって emphasises the full span of an activity. It also works for geographical extent.~五年にわたって、|@Aの影響を調べた。~Over a period of five years,|we studied the impact of @A.
を通して~Throughout a period~Period noun + を通して emphasises continuity across the period. An intermediary before it marks a channel instead.~一年を通して、|@Dが見られた。~Throughout the year,|we observed @D.
つつある~A change under way~Verb stem + つつある describes a change in progress in reports. It differs from simultaneous actions with つつ.~@Aの影響が|徐々に明らかになりつつある。~The impact of @A|is gradually becoming clear.
一方だ~Moving in one direction~Dictionary verb of change + 一方だ stresses a continuing trend, often a worrying one.~@Aをめぐる議論は|深まる一方だ。~Debate around @A|continues to deepen.
ばかりだ~An unchecked development~Dictionary verb + ばかりだ can mark an unchecked, often unwelcome trend. A past verb signals recent completion.~@Aに関する情報は|増えるばかりだ。~Information about @A|just keeps piling up.
をきっかけに~A starting point~Noun + をきっかけに gives the trigger for a new action. It does not mean an event lasted the whole period.~@Aをきっかけに、|市は長期計画を見直した。~Prompted by @A,|the city revised its long-term plan.
を契機に~A turning point in policy~Noun + を契機に signals a turning point in formal reporting. It is more formal than をきっかけに.~@Aを契機に、|新たな調査が始まった。~@A prompted|the launch of a new investigation.
から見ると~From what the data suggests~Evidence noun + から見ると identifies the basis of an inference. The conclusion is still a judgement.~最新の統計から見ると、|@Aは今後も続きそうだ。~Judging from the latest figures,|@A looks likely to continue.
にほかならない~Identifying the decisive factor~Noun + にほかならない strongly identifies a cause or essence. Use it when the speaker asserts a firm interpretation.~変化の背景にあるのは、|@Aにほかならない。~What lies behind the change|is nothing other than @A.
`)
// A warning sign, an adverse result, and its nominal form.
dict("車=くるま 違=ちが 船=ふね 川=かわ 路面=ろめん 凍=こお 港=みなと 入=はい 道=みち 迷=まよ 枯=か 通信=つうしん 信=しん 途切=とぎ 壁=かべ 崩=くず 資金=しきん 納期=のうき 誤解=ごかい 退職者=たいしょくしゃ 体調=たいちょう 滑=すべ 注文=ちゅうもん 水=みず 苦情=くじょう 寄=よ 道幅=みちはば 狭=せま 交通渋滞=こうつうじゅうたい 風=かぜ 強=つよ 欠航=けっこう 雨=あめ 浸水=しんすい 低=ひく 事故=じこ 波=なみ 入港=にゅうこう 霧=きり 濃=こ 少=すく 不作=ふさく 電波=でんぱ 弱=よわ 通信障害=つうしんしょうがい 建物=たてもの 古=ふる 損傷=そんしょう 資金不足=しきんぶそく 納品=のうひん 混乱=こんらん 日差=ひざ 体調不良=たいちょうふりょう 坂=さか 転倒=てんとう 在庫=ざいこ 品切=しなぎ 制限時間=せいげんじかん 確認不足=かくにんぶそく 不足=ふそく 排水=はいすい 悪=わる 冠水=かんすい 音=おと 近隣=きんりん 摩擦=まさつ 兆=きざ 可能性=かのうせい 段階=だんかい 最初=さいしょ 相談=そうだん 起=お 言=い 状況=じょうきょう 点=てん 無理=むり 現場=げんば 報告=ほうこく 懸念=けねん 相違=そうい 予測=よそく 注意=ちゅうい 本当=ほんとう 否定=ひてい")
dict("山小屋=やまごや 着=つ 降=ふ 改札=かいさつ 友人=ゆうじん 電話=でんわ 来=き 会議室=かいぎしつ 室=しつ 全員=ぜんいん 立=た 土砂降=どしゃぶ 店=みせ 自宅=じたく 停電=ていでん 職場=しょくば 上司=じょうし 呼=よ 岸壁=がんぺき 拍手=はくしゅ 教室=きょうしつ 試験=しけん 雪=ゆき 花火=はなび 犬=いぬ 駆=か 橋=はし 渡=わた 閉館=へいかん 放送=ほうそう 流=なが 診察室=しんさつしつ 看護師=かんごし 止=と 広場=ひろば 演奏=えんそう 新幹線=しんかんせん 発車=はっしゃ 合図=あいず 鳴=な 屋上=おくじょう 雲=くも 後=あと 私=わたし 一番意外=いちばんいがい 一緒=いっしょ 時=とき 日=ひ 帰=かえ 以来=いらい 度=ど 同=おな 夢=ゆめ 落=お 出来事=できごと 写真=しゃしん 撮=と 以前=いぜん 折=おり 偶然昔=ぐうぜんむかし 同僚=どうりょう 携帯=けいたい 忘=わす 母=はは 偶然友達=ぐうぜんともだち 兄=あに 無事=ぶじ 直前=ちょくぜん 一日=いちにち 空港=くうこう")
const risk=bank(`
道幅が狭い/the road is narrow;車がすれ違えなくなる/cars will struggle to pass each other;交通渋滞/traffic congestion
風が強い/the wind is strong;船が出せなくなる/boats will be unable to leave;欠航/cancellations of sailings
雨が激しい/the rain is heavy;川があふれる/the river will overflow;浸水/flooding
気温が低い/the temperature is low;路面が凍る/the road surface will freeze;スリップ事故/skidding accidents
波が高い/the waves are high;港に入れなくなる/entry to the harbour will be impossible;入港の遅れ/a delay in docking
霧が濃い/the fog is thick;道に迷う/we will lose our way;遭難/a mountain emergency
水が少ない/water is scarce;作物が枯れる/crops will wither;不作/a poor harvest
電波が弱い/the signal is weak;通信が途切れる/the connection will drop;通信障害/a service disruption
建物が古い/the building is old;壁が崩れる/a wall will collapse;建物の損傷/structural damage
費用が高い/costs are high;資金が足りなくなる/we will run out of funds;資金不足/a funding shortfall
準備が遅い/preparations are slow;納期に間に合わなくなる/we will miss the delivery deadline;納品の遅れ/late delivery
説明が短い/the explanation is brief;誤解が生じる/misunderstandings will arise;混乱/confusion
負担が大きい/the burden is heavy;退職者が増える/more people will leave their jobs;人手不足/a staffing shortage
日差しが強い/the sun is intense;体調を崩す/people will feel unwell;体調不良/illness
坂がきつい/the slope is steep;足を滑らせる/someone will slip;転倒/a fall
在庫が少ない/stock is low;注文に応じられなくなる/we will be unable to fill orders;品切れ/stock shortages
制限時間が短い/the time limit is short;見落としが増える/there will be more oversights;確認不足/inadequate checking
排水が悪い/drainage is poor;水がたまる/water will accumulate;冠水/surface flooding
音が大きい/the noise is loud;苦情が寄せられる/we will receive complaints;近隣との摩擦/friction with neighbours
`)
topic('risk','Warnings and uncertainty',risk,`
どうすれば防げますか。/How could we prevent this?
どんな兆しに気づきましたか。/What warning signs did you notice?
最初に誰に相談しますか。/Who would you consult first?
どのくらい確かな情報ですか。/How reliable is this information?
状況はいつ変わりそうですか。/When might things change?
`,`
おそれがある~A formal risk notice~Dictionary verb + おそれがある warns of a possible adverse outcome. Use noun + の before おそれ for a named hazard.~このままでは、|@Bおそれがある。~If things stay as they are,|there is a risk that @B.
かねない~A potentially serious consequence~Verb stem + かねない warns that an action or condition could produce a bad result. Contrast polite refusal with かねる.~@Aため、|@Cにつながりかねない。~Because @A,|this could lead to @C.
かねる~Unable to give a firm answer~Verb stem + かねる is a restrained way to decline or withhold a judgement. It does not mean something is likely.~@Cの可能性については、|今の段階では判断しかねます。~As for the likelihood of @C,|we cannot say at this stage.
ないとも限らない~A chance worth allowing for~Negative verb + とも限らない allows for a troubling possibility even if it is small.~@Aので、|@Cが起きないとも限らない。~Since @A,|we cannot rule out @C.
とは言い切れない~Stopping short of certainty~Plain clause + とは言い切れない rejects a categorical assertion. It can preserve an alternative interpretation.~これだけの情報では、|@Cの心配がないとは言い切れない。~With so little information,|we cannot say for certain that @C is no concern.
とはいえ~A qualification after a concession~Use a plain clause + とはいえ to acknowledge a fact before adding a reservation.~@Aとはいえ、|すぐに中止する必要はない。~Granted, @A,|but there is no need to call things off immediately.
ものの~A reservation in a report~Plain clause + ものの gives a factual concession followed by an unexpected qualification. Use であるものの for formal noun predicates.~@Aものの、|今のところ大きな問題はない。~Although @A,|there have been no major problems so far.
にもかかわらず~Defying expectations~Plain adjective or noun + にもかかわらず contrasts a fact with an unexpected action. It is common in formal writing.~@Aにもかかわらず、|対策は取られていない。~Even though @A,|no precautions have been taken.
からして~A telling piece of evidence~Noun + からして names an example or basis for judgement. Here a single fact helps assess the whole situation.~@Aという点からして、|計画には無理がある。~Judging by the very fact that @A,|the plan is impractical.
からすると~Assessing a likely outcome~Noun + からすると introduces the evidence behind an inference. Preserve the uncertainty of the result.~現場の報告からすると、|@Cの可能性が高い。~Judging from reports on site,|@C is likely.
に違いない~A confident inference~Plain clause + に違いない expresses strong personal certainty drawn from evidence. It is stronger than かもしれない.~@Aと聞けば、|担当者は心配するに違いない。~On hearing that @A,|the person in charge is bound to worry.
に相違ない~A formal conclusion~Noun + に相違ない gives a strong formal judgement. Use it sparingly in everyday conversation.~@Cこそが|最大の懸念に相違ない。~@C in particular|is undoubtedly the greatest concern.
にすぎない~Limiting a claim~Noun + にすぎない reduces the claim to its actual status. Use this to correct an overstatement.~@Bという話は、|まだ予測にすぎない。~The claim that @B|is still only a prediction.
ということだ~Relaying a report~Plain clause + ということだ can relay what another source said. Identify the source to distinguish it from an inference.~担当者によると、|@Aということだ。~According to the person in charge,|@A.
とのことだ~A concise message from someone~Plain clause + とのことだ conveys information received from another person, often in a written update.~現場からの連絡では、|@Cには注意が必要とのことだ。~The message from the site says|we need to watch out for @C.
とか~Unconfirmed second-hand news~Clause + とか can mark an unconfirmed report. The rising ending invites confirmation rather than listing alternatives.~こちらでは@Aとか。|本当ですか。~I hear @A here.|Is that true?
まい~A negative prediction~Dictionary form + まい gives a literary negative prediction. With する, あるまい or するまい can occur in distinct constructions.~@Cの可能性を|誰も否定できまい。~The possibility of @C|is something nobody could reasonably deny.
得る~A conceivable outcome~Verb stem + 得る means a result is possible in principle. In 起こり得る, うる and える are both heard.~条件によっては、|@Cも起こり得る。~Under some conditions,|even @C is possible.
得ない~An impossible conclusion~Verb stem + 得ない is read えない for impossibility. Distinguish it from an ordinary lack of skill.~@A以上、|対策が不要だとは考え得ない。~Given that @A,|it is inconceivable that no precautions are needed.
`)
const moments=bank(`
山小屋に着い/arrived at the mountain hut;雨が降り出した/it began to rain;登山口/the trailhead
改札を出/left the ticket gates;友人から電話が来た/a friend called;駅のホーム/the platform
会議室に入っ/entered the meeting room;全員が立ち上がった/everyone stood up;受付/the reception desk
バスに乗っ/boarded the bus;土砂降りになった/the rain turned torrential;バス停/the bus stop
店を出/left the shop;急に雨が強まった/the rain suddenly intensified;レジ/the checkout
自宅に戻っ/returned home;停電になった/the power went out;最寄り駅/the nearest station
職場に着い/got to work;上司に呼ばれた/my manager called me in;会社の玄関/the office entrance
空港に着い/arrived at the airport;欠航が決まった/the flight was cancelled;ホテル/the hotel
船を降り/stepped off the ship;岸壁で拍手が起きた/applause broke out on the quay;船内/the ship
教室に入っ/walked into class;試験が始まった/the test began;校門/the school gate
劇場を出/left the theatre;雪が降り始めた/it started snowing;客席/the auditorium
公園に着い/reached the park;花火が上がった/fireworks went up;商店街/the shopping street
車を降り/got out of the car;犬が駆け寄ってきた/a dog ran up;駐車場/the car park
橋を渡っ/crossed the bridge;風が強くなった/the wind picked up;川岸/the riverbank
図書館に入っ/entered the library;閉館の放送が流れた/the closing announcement began;入口/the entrance
診察室を出/left the consulting room;看護師に呼び止められた/a nurse stopped me;待合室/the waiting room
広場に着い/reached the square;演奏が始まった/the performance began;交差点/the junction
新幹線に乗っ/boarded the bullet train;発車の合図が鳴った/the departure signal sounded;駅の売店/the station kiosk
屋上に出/stepped onto the rooftop;雲が切れた/the clouds parted;階段/the stairs
`)

const transforms=[
 ['着い','着か','着く','arrived','arrive'],['出','出','出る','left','leave'],['入っ','入ら','入る','entered','enter'],
 ['乗っ','乗ら','乗る','boarded','board'],['出','出','出る','left','leave'],['戻っ','戻ら','戻る','returned','return'],
 ['着い','着か','着く','got','get'],['着い','着か','着く','arrived','arrive'],['降り','降り','降りる','stepped','step'],
 ['入っ','入ら','入る','walked','walk'],['出','出','出る','left','leave'],['着い','着か','着く','reached','reach'],
 ['降り','降り','降りる','got','get'],['渡っ','渡ら','渡る','crossed','cross'],['入っ','入ら','入る','entered','enter'],
 ['出','出','出る','left','leave'],['着い','着か','着く','reached','reach'],['乗っ','乗ら','乗る','boarded','board'],
 ['出','出','出る','stepped','step']
];
moments.forEach((r,i)=>{
 const [old,neg,base,past,present]=transforms[i], [jp,en]=r[0];
 const stem=jp.slice(0,-old.length);
 r.push([stem+neg,''],[stem+base,''],['',en.replace(past,present)]);
});
topic('sequence','Moments in a journey',moments,`
その後はどうしましたか。/What did you do afterwards?
何が一番意外でしたか。/What surprised you most?
その直前はどこにいましたか。/Where were you just before that?
誰かと一緒でしたか。/Was anyone with you?
その日はどんな一日でしたか。/What was the rest of your day like?
`,`
たとたんに~An abrupt change~Past verb + とたんに introduces an unexpected event immediately after an action. Avoid a deliberate plan in the result.~@Aたとたんに、|@B。~The instant I @A,|@B.
かと思うと~No sooner than~Past clause + かと思うと expresses a rapid sequence of events. The second event is beyond the speaker’s control.~私が@Aたかと思うと、|@B。~No sooner had I @A|than @B.
かと思ったら~A quick turn of events~Past clause + かと思ったら is a conversational way to narrate a surprising sequence. Notice the apparent question inside it.~私が@Aたかと思ったら、|@B。~I had barely @A|when @B.
たか～ないかのうちに~Almost simultaneous events~Repeat a verb in past and negative forms around か to show almost no time elapsed.~@Aたか@Dないかのうちに、|@B。~I had scarcely @A|when @B.
ところだった~A narrowly defined moment~Past verb + ところだった means just finished. Dictionary verb + ところだった can instead mean almost did.~その時、|私はちょうど@Aたところだった。~At that point,|I had just @A.
たところ~What came to light afterwards~Past verb + ところ introduces an actual discovery or outcome. No conditional assumption is needed.~@Aたところ、|予定が変わったと聞かされた。~When I @A,|I was told the plans had changed.
たばかり~A recent event by the speaker’s reckoning~Past verb + ばかり indicates subjective recency. ところ gives a narrower instant.~まだ@Aたばかりなのに、|もう帰る時間だ。~I have only just @A,|yet it is time to go home already.
て以来~A point from which things changed~Te-form + 以来 links a past event to a state lasting until now. Add the first occasion for a clear landmark.~初めて@Aて以来、|その日のことを何度も思い出した。~Ever since I first @A,|I have often thought back to that day.
てからでないと~An action that must wait~Te-form + からでないと introduces a prerequisite. The result normally contains a negative or inability.~@Aてからでないと、|時間が取れそうにない。~Until I have @A,|I doubt I will have any time.
てからというもの~A persistent change since then~Te-form + からというもの emphasises a continuing change going back to a memorable turning point.~あの日、@Aてからというもの、|同じ夢を何度も見ている。~Ever since I @A that day,|I have had the same dream repeatedly.
際に~At a particular moment~Past verb + 際に is a formal alternative to とき for a specified occasion. It is common in reports.~@Aた際に、|落とし物に気づきました。~When I @A,|I noticed a lost item.
たびに~Whenever it happens~Dictionary verb + たびに links every recurrence to the same experience. It differs from one particular event.~@Eたびに、|あの日の出来事を思い出す。~Every time I @F,|I remember what happened that day.
ついでに~A convenient extra errand~Past verb + ついでに makes a secondary action convenient because of a primary one.~@Aたついでに、|近くの写真も撮っておいた。~While I was there after I @A,|I took a few photos of the surroundings as well.
折に~A remembered occasion~Past verb + 折に recalls an occasion in a polite account. Dictionary form can refer to a future opportunity.~以前、@Aた折に、|偶然昔の同僚に会いました。~On a previous occasion when I @A,|I happened to meet a former colleague.
て初めて~Only once it happened~Te-form + 初めて marks the moment a new realisation finally became possible.~@Aて初めて、|携帯を忘れたことに気づいた。~Only once I had @A|did I realise I had forgotten my phone.
ところに~An interruption at just that point~Past verb + ところに marks an event arriving at a precise moment. Compare ところを when someone is caught doing something.~ちょうど@Aたところに、|母から電話がかかってきた。~Just as I @A,|my mother phoned.
ところを~Caught at a particular moment~Past verb + ところを marks the scene someone witnessed. The following verb often concerns seeing or recording.~@Aたところを|偶然友達に見られた。~Just as I @A,|a friend happened to see me.
きり~No further news~Past verb + きり marks the last known event before a state persists. A negative continuation is common.~兄は@Aたきり、|連絡をよこさない。~Since my older brother @A,|he has not been in touch.
てすぐ~An event immediately afterwards~Te-form + すぐ simply orders events. Unlike とたん, it can introduce an intentional response.~@Aてすぐ、|家族に無事だと伝えた。~Immediately after I @A,|I told my family I was safe.
`)
dict("水彩画=すいさいが 学=まな 奥=おく 感=かん 茶道=さどう 陶芸=とうげい 登山=とざん 写真撮影=しゃしんさつえい 通訳=つうやく 動画編集=どうがへんしゅう 演劇=えんげき 園芸=えんげい 料理=りょうり 木工=もっこう 作曲=さっきょく 翻訳=ほんやく 洋裁=ようさい 朗読=ろうどく 楽器=がっき 菓子作=かしづく 建築設計=けんちくせっけい 夢中=むちゅう 一番難=いちばんむずか 諦=あきら 趣味=しゅみ 教=おそ 画家=がか 色=いろ 重=かさ 茶道家=さどうか 道具=どうぐ 扱=あつか 陶芸家=とうげいか 土=つち 選=えら 登山家=とざんか 地図=ちず 読=よ 光=ひかり 通訳者=つうやくしゃ 編集者=へんしゅうしゃ 場面=ばめん 俳優=はいゆう 園芸家=えんげいか 苗=なえ 育=そだ 料理人=りょうりにん 包丁=ほうちょう 筆=ふで 木工作家=もっこうさっか 木材=もくざい 作曲家=さっきょくか 和音=わおん 組=く 翻訳家=ほんやくか 辞書=じしょ 仕立=した 屋=や 型紙=かたがみ 朗読家=ろうどくか 菓子職人=かししょくにん 生地=きじ 混=ま 建築家=けんちくか 図面=ずめん 描=えが 憧=あこが 初心者=しょしんしゃ 勧=すす 身=み 毎週=まいしゅう 習=なら 長=なが 基礎=きそ 自信=じしん 筋=すじ 姉=あね 右=みぎ 彼=かれ 教師=きょうし 活躍=かつやく 年代=ねんだい 親=した 仲間=なかま 支=ささ 失敗=しっぱい 恐=おそ 姿勢=しせい 要望=ようぼう 夜間講座=やかんこうざ 興味=きょうみ 経験=けいけん 難=むずか 独学=どくがく 復習=ふくしゅう 頃=ころ 週末=しゅうまつ 後悔=こうかい 工夫=くふう 昔=むかし 上手=じょうず 睡眠時間=すいみんじかん 削=けず 講座=こうざ 末=すえ 本格的=ほんかくてき 忙=いそが 二=ふた 失=うしな 話題=わだい 口=くち 熱=あつ 語=かた 最近=さいきん 懐=なつ 来週=らいしゅう 途中=とちゅう 仕=し 驚=おどろ 弟=おとうと 努力家=どりょくか 長続=ながつづ 上達=じょうたつ 一生=いっしょう 書道=しょどう")
dict("見積書=みつもりしょ 金額=きんがく 願=ねが 契約書=けいやくしょ 契約期間=けいやくきかん 研究計画書=けんきゅうけいかくしょ 調査方法=ちょうさほうほう 申請書=しんせいしょ 申請者名=しんせいしゃめい 集計結果=しゅうけいけっか 決算書=けっさんしょ 売上高=うりあげだか 開始時刻=かいしじこく 設計図=せっけいず 寸法=すんぽう 募集要項=ぼしゅうようこう 請求書=せいきゅうしょ 請求額=せいきゅうがく 納品書=のうひんしょ 個数=こすう 原稿=げんこう 議事録=ぎじろく 出席者名=しゅっせきしゃめい 出張届=しゅっちょうとどけ 訪問先=ほうもんさき 案内状=あんないじょう 会場名=かいじょうめい 献立表=こんだてひょう 原材料=げんざいりょう 時刻表=じこくひょう 発車時刻=はっしゃじこく 旅程表=りょていひょう 宿泊先=しゅくはくさき 配送予定表=はいそうよていひょう 到着予定日=とうちゃくよていび 写=うつ 送=おく 返事=へんじ 幸=さいわ 営業部=えいぎょうぶ 法務部=ほうむぶ 研究室=けんきゅうしつ 経理部=けいりぶ 事務局=じむきょく 建築事務所=けんちくじむしょ 入試課=にゅうしか 販売店=はんばいてん 倉庫=そうこ 編集部=へんしゅうぶ 委員会=いいんかい 総務部=そうむぶ 広報部=こうほうぶ 交通局=こうつうきょく 旅行会社=りょこうがいしゃ 運送会社=うんそうがいしゃ 丁寧=ていねい 修正=しゅうせい 覧=らん 拝見=はいけん 尋=たず 存=ぞん 件=けん 伺=うかが 心=こころ 礼申=れいもう 本日中=ほんじつちゅう 返送=へんそう 複写=ふくしゃ 置=お 誤=あやま 電子=でんし 作成=さくせい 机=つくえ 危=あや 外=そと 休憩=きゅうけい 内容=ないよう 次回=じかい 回=まわ 気味=ぎみ 印象=いんしょう 目=め 存在=そんざい 提出=ていしゅつ 終=お 次=つぎ 一度=いちど 一点=いってん 先方=せんぽう 間違=まちが 明日=あした")
dict("短編小説=たんぺんしょうせつ 頭=あたま 浮=う 映画=えいが 再会=さいかい 人形劇=にんぎょうげき 絵本=えほん 小鳥=ことり 旅立=たびだ 漫画=まんが 決勝戦=けっしょうせん 舞台劇=ぶたいげき 食事=しょくじ 連続=れんぞく 祖父=そふ 告白=こくはく 歴史小説=れきししょうせつ 城=しろ 森=もり 夜明=よあ 童話=どうわ 宝箱=たからばこ 舞台裏=ぶたいうら 探偵小説=たんていしょうせつ 謎解=なぞと 青春映画=せいしゅんえいが 卒業式=そつぎょうしき 夜=よる 紙芝居=かみしばい 贈=おく 長編小説=ちょうへんしょうせつ 喜劇=きげき 衣装=いしょう 時代劇=じだいげき 争=あらそ 恋愛小説=れんあいしょうせつ 手紙=てがみ 面白=おもしろ 孤独=こどく 友情=ゆうじょう 命=いのち 努力=どりょく 意味=いみ 貧困=ひんこん 世代=せだい 権力=けんりょく 怖=こわ 自然=しぜん 共存=きょうぞん 欲張=よくば 追=お 勇気=ゆうき 自立=じりつ 不安=ふあん 家庭=かてい 両立=りょうりつ 移住=いじゅう 苦労=くろう 正義=せいぎ 遠距離恋愛=えんきょりれんあい 魅力=みりょく 筋書=すじが 結末=けつまつ 子供向=こどもむ 似=に 意外=いがい 不思議=ふしぎ 言葉=ことば 作者=さくしゃ 触=ふ 場=ば 展開=てんかい 速=はや 反面=はんめん 温=あたた 実話=じつわ 祈=いの 胸=むね 迫=せま 納得=なっとく 主人公=しゅじんこう 超=こ 共感=きょうかん 続編=ぞくへん 意識=いしき 喜=よろこ 兄弟=きょうだい 対立=たいりつ")
const pursuits=bank(`
水彩画/watercolour painting;色の重ね方/how to layer colours;画家/painter
茶道/the tea ceremony;道具の扱い方/how to handle the utensils;茶道家/tea ceremony practitioner
陶芸/pottery;土の選び方/how to choose clay;陶芸家/potter
登山/mountaineering;地図の読み方/how to read a map;登山家/mountaineer
写真撮影/photography;光の使い方/how to work with light;写真家/photographer
通訳/interpreting;メモの取り方/how to take notes;通訳者/interpreter
動画編集/video editing;場面のつなぎ方/how to join scenes;編集者/editor
演劇/theatre;声の出し方/how to project my voice;俳優/actor
園芸/gardening;苗の育て方/how to grow seedlings;園芸家/gardener
料理/cooking;包丁の使い方/how to use a kitchen knife;料理人/cook
書道/calligraphy;筆の持ち方/how to hold the brush;書家/calligrapher
木工/woodworking;木材の選び方/how to select timber;木工作家/woodworker
作曲/composition;和音の組み立て方/how to build chords;作曲家/composer
翻訳/translation;辞書の引き方/how to consult a dictionary;翻訳家/translator
洋裁/dressmaking;型紙の作り方/how to make a pattern;仕立て屋/tailor
朗読/reading aloud;間の取り方/how to time a pause;朗読家/public reader
楽器の演奏/playing an instrument;音の出し方/how to produce a sound;演奏家/musician
菓子作り/baking sweets;生地の混ぜ方/how to mix batter;菓子職人/pastry chef
建築設計/architectural design;図面の描き方/how to draw plans;建築家/architect
`)
topic('craft','Interests and personal growth',pursuits,`
始めたきっかけは何ですか。/What got you started?
今一番難しいことは何ですか。/What do you find hardest now?
誰に教わりたいですか。/Who would you like to learn from?
上達したと感じるのはどんなときですか。/When do you feel you have made progress?
初心者に何を勧めますか。/What would you recommend to a beginner?
`,`
ば～ほど~Deeper appreciation through practice~Repeat a conditional verb in dictionary form before ほど. The second clause describes a parallel change.~@Aは学べば学ぶほど、|奥が深いと感じる。~The more I learn about @A,|the more depth I discover.
ほど～ない~A personal superlative~Noun + ほど followed by a negative comparison ranks that noun above the alternatives.~@Aほど|夢中になれるものはない。~When it comes to @A,|nothing else absorbs me quite as much.
くらいなら~Choosing the lesser sacrifice~Dictionary verb + くらいなら presents an unwelcome alternative before a strong preference.~@Aを諦めるくらいなら、|ほかの趣味を減らしたい。~Rather than give up @A,|I would prefer to cut back on other interests.
だけあって~Living up to a reputation~Noun + だけあって links a respected background to an impressive result. Use な after a na-adjective.~さすがプロの@Cだけあって、|@Bの説明が分かりやすい。~As you would expect of a professional @C,|the explanation of @B is easy to follow.
だけに~A heightened emotional result~Plain verb + だけに singles out a reason that makes a feeling especially strong.~ずっと@Aに憧れていただけに、|初めての授業は忘れられない。~Precisely because I had long admired @A,|I will never forget the first lesson.
だけのことはある~Effort that clearly paid off~Past verb + だけのことはある says the visible outcome justifies the effort. Here the evidence comes first.~@Bが身についた。|毎週、@Aを習っただけのことはある。~I have mastered @B.|Those weekly lessons in @A clearly paid off.
わりに~A surprising result for the time spent~Plain predicate + わりに compares a result against a reasonable expectation based on the premise.~長く@Aを習っているわりに、|まだ基礎に自信がない。~For someone who has studied @A for so long,|I am still unsure of the basics.
にしては~An unexpected performance for a beginner~Noun + にしては evaluates something against a specific category. No だ is needed after the noun.~@Aの初心者にしては、|なかなか筋がいい。~For a beginner in @A,|you show quite a knack.
にかけては~A particular strength~Noun + にかけては singles out an area of outstanding skill. Follow it with a positive evaluation.~@Aにかけては、|姉の右に出る人はいない。~When it comes to @A,|no one can beat my older sister.
としては~Speaking in a certain capacity~Role noun + としては limits a judgement to the named viewpoint. Compare にしては for an unexpected result.~@Cとしては、|道具にもこだわりたい。~As a @C,|I want to be particular about my tools too.
としても~Another role worth mentioning~Role noun + としても can mean also in a certain capacity. A preceding verb instead gives a hypothetical concession.~彼は教師のほか、|@Cとしても活躍している。~Besides teaching,|he is also active as a @C.
を問わず~A skill for every generation~Paired categories + を問わず include both sides of a contrast. Here the range is age groups.~@Aは年代を問わず、|多くの人に親しまれている。~Across generations,|many people enjoy @A.
に限ったことではない~A broadly shared challenge~Noun + に限ったことではない denies that a situation is unique to one field.~基礎が大切なのは、|@Aに限ったことではない。~The importance of the basics|is by no means unique to @A.
あっての~Recognising indispensable support~Noun + あっての + noun credits an essential foundation. The second noun names what it enables.~@Aを続けてきたが、|仲間の支えあっての今の私だ。~I have kept up @A,|and I owe who I am today to my friends’ support.
を通じて~A lesson learned through experience~Activity noun + を通じて identifies a means of learning. Here the activity is an experience rather than an intermediary.~@Aを通じて、|失敗を恐れない姿勢を学んだ。~Through @A,|I learned to face mistakes without fear.
に応えて~Responding to expectations~Expectation or request + に応えて introduces a deliberate response. Contrast に応じて for adjusting to a variable.~受講生の要望に応えて、|@Aの夜間講座が始まった。~In response to requests from learners,|an evening course in @A has begun.
をきっかけとして~A new direction in life~Event noun + をきっかけとして is a fuller written form identifying a trigger for change.~友人との出会いをきっかけとして、|@Aに興味を持った。~Meeting a friend was what|sparked my interest in @A.
てこそ~A condition for true understanding~Te-form + こそ emphatically identifies the action needed for a valued result.~自分で@Aを経験してこそ、|その難しさが分かる。~Only by trying @A yourself|can you appreciate how hard it is.
にしても～にしても~Two ways to study~Repeat にしても after two alternatives, then give what they have in common.~@Aを独学で学ぶにしても教室に通うにしても、|復習は欠かせない。~Whether you study @A on your own or take classes,|review is essential.
`)
topic('reflection','Reflecting on learning',pursuits,`
やめたいと思ったことはありますか。/Have you ever wanted to quit?
どんな失敗から学びましたか。/What mistake taught you something?
もう一度始めるなら何を変えますか。/What would you change if you started again?
続けるために何を工夫していますか。/How do you keep going?
昔の自分に何と言いたいですか。/What would you tell your younger self?
`,`
ものだ~Looking back on a routine~Past verb + ものだ recalls a familiar past habit with feeling. A dictionary verb can instead express a general truth.~学生の頃は、|週末によく@Aの教室に通ったものだ。~Back when I was a student,|I used to go to @A classes at weekends.
ものなら~A wish that seems difficult~Potential verb + ものなら imagines a difficult or unlikely possibility before a wish. It differs from a warning with ようものなら.~時間を戻せるものなら、|もっと早く@Aを始めたい。~If only I could turn back time,|I would start @A earlier.
ようものなら~An imagined negative reaction~Volitional form + ものなら predicts an extreme negative consequence. It is much stronger than a neutral condition.~今、@Aをやめようものなら、|一生後悔するだろう。~If I were to quit @A now,|I would regret it for life.
ものだから~An apologetic explanation~Plain clause + ものだから offers a personal reason, often as an excuse. Casual speech may use もんだから.~@Aの練習に夢中になったものだから、|つい時間を忘れました。~I got so absorbed in practising @A|that I lost track of time.
ばかりに~A single cause of regret~Past verb + ばかりに blames an unfortunate consequence on one factor. Keep it distinct from recent completion with たばかり.~無理をしたばかりに、|@Aの練習をしばらく休むことになった。~Just because I pushed myself too hard,|I had to take a break from practising @A.
あまり~An emotion that goes too far~Noun + のあまり or plain verb + あまり gives an excessive feeling that produces an unintended result.~@Aが上手になりたいあまり、|睡眠時間まで削ってしまった。~I was so eager to improve at @A|that I even cut into my sleep.
あげく~An unfortunate outcome after a struggle~Past verb + あげく marks an often disappointing result after a lengthy process. Follow it with what finally happened.~何度も迷ったあげく、|@Aの講座には申し込まなかった。~After much indecision,|I ended up passing on the course in @A.
末に~A decision reached after deliberation~Past verb + 末に marks an outcome reached after sustained effort. The result may be positive or negative.~家族と話し合った末に、|@Aを本格的に学ぶことにした。~After lengthy discussions with my family,|I decided to study @A seriously.
つつも~An inner contradiction~Verb stem + つつも acknowledges a thought or feeling while describing a conflicting action. It is more written than ながらも.~忙しいと分かりつつも、|@Aの講座を二つ申し込んだ。~Despite knowing how busy I am,|I signed up for two courses in @A.
ながらも~Persisting through uncertainty~Verb stem + ながらも concedes an obstacle while keeping the same subject in both parts.~自信を失いながらも、|何とか@Aを続けた。~Even as I lost confidence,|I somehow kept going with @A.
ずにはいられない~An irresistible urge~Replace ない with ずにはいられない for an action you cannot help doing. Use せず with する.~@Aの話題になると、|つい口を出さずにはいられない。~Whenever @A comes up,|I cannot help joining in.
ないではいられない~Unable to hold back~Negative verb + ではいられない marks an irresistible emotional response. It closely parallels ずにはいられない.~@Aについて聞かれると、|熱く語らないではいられない。~When people ask me about @A,|I cannot help speaking passionately.
てたまらない~A powerful desire~An i-adjective such as たい takes くてたまらない. Use it to describe an intense personal feeling.~最近、|また@Aを習いたくてたまらない。~Lately,|I have been desperate to take lessons in @A again.
てならない~A feeling that comes naturally~Te-form + ならない presents an involuntary emotion or impression. It commonly follows psychological expressions.~@Aを始めた頃が|懐かしくてならない。~When I think of my early days in @A,|I feel overwhelmingly nostalgic.
てしょうがない~An overwhelming everyday feeling~Te-form + しょうがない gives a conversational way to express an intense feeling. Use で after a na-adjective.~来週の@Aの授業が|楽しみでしょうがない。~As for next week’s lesson in @A,|I can hardly wait.
ようにも～ない~An obstacle to acting~Volitional verb + にも followed by a negative possibility describes a wish blocked by circumstances.~@Aを習おうにも、|近くに教室がない。~Even if I want to study @A,|there are no classes nearby.
ことなく~Without stopping along the way~Dictionary verb + ことなく means without doing the named action. It is a written alternative to ないで.~途中で諦めることなく、|@Aの課題を仕上げた。~Without giving up halfway,|I completed the assignment for @A.
ことに~An emotional introduction~Past verb or adjective + ことに foregrounds the speaker’s emotional response to a fact. The main clause states the fact.~驚いたことに、|弟も@Aを習っていた。~To my surprise,|my younger brother was also taking lessons in @A.
ことだから~An inference from character~Person + のことだから draws a conclusion from what the speaker knows about that person. Mention a relevant trait.~努力家の姉のことだから、|@Aもきっと長続きするだろう。~Knowing how hardworking my older sister is,|I am sure she will stick with @A too.
`)
const paperwork=bank(`
見積書/the quote;営業部/the sales department;金額/the amount
契約書/the contract;法務部/the legal team;契約期間/the term of the contract
研究計画書/the research proposal;研究室/the lab;調査方法/the research method
申請書/the application form;市役所/city hall;申請者名/the applicant’s name
報告書/the report;調査会社/the research firm;集計結果/the totals
決算書/the financial statement;経理部/the accounting department;売上高/the sales figure
招待状/the invitation;事務局/the secretariat;開始時刻/the start time
設計図/the design drawing;建築事務所/the architectural practice;寸法/the dimensions
募集要項/the application guidelines;入試課/the admissions office;締め切り/the deadline
請求書/the invoice;販売店/the retailer;請求額/the invoice amount
納品書/the delivery note;倉庫/the warehouse;個数/the item count
原稿/the manuscript;編集部/the editorial team;見出し/the headline
議事録/the minutes;委員会/the committee;出席者名/the attendees’ names
出張届/the business trip form;総務部/the administration department;訪問先/the destination
案内状/the notice;広報部/the publicity department;会場名/the venue name
献立表/the menu plan;給食室/the school kitchen;原材料/the ingredients
時刻表/the timetable;交通局/the transport bureau;発車時刻/the departure time
旅程表/the itinerary;旅行会社/the travel agency;宿泊先/the accommodation
配送予定表/the delivery schedule;運送会社/the carrier;到着予定日/the expected arrival date
`)
topic('office','Professional correspondence',paperwork,`
どの点を確認してほしいですか。/Which point needs checking?
返事はいつまでに必要ですか。/When do you need a reply?
先方にはどう伝えますか。/How will you tell the other party?
もっと丁寧な言い方はありますか。/Can you phrase that more politely?
間違いがあればどうしますか。/What if you find an error?
`,`
ご～願います~Making an administrative request~Use ご + a suitable verbal noun + 願います for a concise written request. A personal email can soften it with お願いいたします.~@Aの@Cについて、|ご確認願います。~Regarding @C in @A,|please check the details.
いただけませんか~A polite request for a favour~Te-form + いただけませんか asks whether the listener could do something for you. Add a brief reason if appropriate.~@Aの写しを|送っていただけませんか。~Could you send me|a copy of @A?
ていただけると幸いです~A softer written request~Te-form + いただけると幸いです makes a courteous written request without a direct imperative.~@Aを明日までに|送っていただけると幸いです。~As for @A,|I would appreciate it if you could send it by tomorrow.
ていただく~Acknowledging another person’s work~Te-form + いただく respectfully presents a service received. Mark the person providing it with に.~@Bの担当者に|@Aを確認していただきました。~A representative of @B|kindly checked @A for us.
てくださる~Thanking the person responsible~Te-form + くださる honours the person who acts for you. The past form is くださった.~@Aを修正してくださったのは|@Bの方です。~The person who kindly corrected @A|was from @B.
ていらっしゃる~Asking about another person’s actions~Te-form + いらっしゃる respectfully replaces ている when asking about the listener or a third party.~@Aの写しを|保管していらっしゃいますか。~As for a copy of @A,|are you keeping one on file?
ご覧になる~Asking whether a document was seen~Use ご覧になる as the honorific form of 見る. The polite past question uses なりましたか.~先ほどお送りした@Aを|もうご覧になりましたか。~As for @A I sent earlier,|have you seen it yet?
拝見する~Respectful handling of a document~拝見する humbly describes your own act of looking at something received from another person. Avoid it for the recipient’s action.~@Aを拝見し、|@Cを確認しました。~I reviewed @A|and checked @C.
存じる~A modest statement of intent~Use 存じる as a humble equivalent of 思う in a formal message. A preceding たい expresses intention.~@Aについて、|一点お尋ねしたいと存じます。~Concerning @A,|I would like to ask one question.
伺う~A humble enquiry~伺う can replace 聞く or 訪ねる. A topic marked with について and an addressee with に signal an enquiry.~@Aの件で、|@Bの担当者に伺いました。~About @A,|I asked the contact at @B.
申し上げる~Expressing formal gratitude~Use お or ご with a suitable noun and 申し上げる for a formal act directed towards someone. Here the act is thanking.~@Aをお送りいただき、|心よりお礼申し上げます。~For sending @A,|please accept my sincere thanks.
いたす~Reporting your own action politely~Use いたす in place of する for your own action in formal speech. Avoid using it to honour someone else’s action.~@Aは|本日中に返送いたします。~As for @A,|I will send it back by the end of today.
させていただく~Making use of permission~Causative te-form + いただく is most appropriate when permission has been granted and the speaker benefits.~許可をいただいたので、|@Aを複写させていただきます。~With your permission granted,|I will take a copy of @A.
お～になる~Asking where someone placed an item~お + verb stem + になる honours the actor. Compare the humble お + stem + する for your own action.~@Aは|どこにお置きになりましたか。~As for @A,|where did you put it?
ております~A formal progress update~Te-form + おります politely describes an ongoing action by the speaker or the speaker’s group. Use いらっしゃいます for honoured others.~ただいま@Aの@Cを|確認しております。~At present, @C in @A|is being checked by our team.
次第です~Explaining why you wrote~Verb in past form + 次第です explains the circumstances behind an action. Contrast a verb stem + 次第 for immediate sequence.~@Aに誤りがあり、|ご連絡した次第です。~There is an error in @A,|which is why I am contacting you.
につきまして~Introducing the subject of a letter~Noun + につきまして is a polite written topic marker. It is distinct from につき for a cause or unit.~@Aにつきまして、|一点お願いがございます。~Regarding @A,|I have one request.
にて~A formal channel~Noun + にて formally indicates the means of delivery or the location. It often corresponds to で in conversation.~@Aは|電子メールにてお送りします。~As for @A,|I will send it by email.
ていただきたい~Stating what you need from someone~Te-form + いただきたい states a request from the speaker’s perspective. A trailing のですが leaves room for a reply.~@Aにある@Cを|もう一度確認していただきたいのですが。~As for @C shown in @A,|could you check it once more?
`)
topic('editing','Deadlines and quality',paperwork,`
失敗を防ぐには何が必要ですか。/What would help prevent errors?
急ぐならどの作業から始めますか。/Which task comes first in a hurry?
誰に確認を頼むのがよさそうですか。/Who should you ask to check it?
時間が足りないときはどうしますか。/What if you run out of time?
次回はどう改善しますか。/How will you improve things next time?
`,`
かけの~Partway through a task~Verb stem + かけの modifies something left half done. With a different verb it can mean on the verge of something.~作成しかけの@Aを|机の上に置いてきた。~I left the half-finished @A|on the desk.
かける~An action narrowly avoided~Verb stem + かける can mark an act that nearly occurred. Use the context to distinguish this from interrupted work.~危うく@Aを|別の人に送ってしまいかけた。~I almost sent @A|to the wrong person.
っぱなし~Leaving something unattended~Verb stem + っぱなし marks a state left unchanged, often with criticism. It may also describe continuous action.~@Aを机に置きっぱなしにして、|外に出てしまった。~I left @A lying on my desk|and went out.
切る~Finishing completely~Verb stem + 切る emphasises carrying an action through to completion. Here it refers to the entire document.~休憩の間に|@Aを最後まで読み切った。~During the break|I finished reading all of @A.
切れない~Beyond what can be finished~Verb stem + 切れない expresses inability to complete the whole amount. It is the negative potential counterpart of 切る.~この時間では、|@Aの内容を確認し切れない。~In the time available,|I cannot finish checking everything in @A.
抜く~Persevering to the end~Verb stem + 抜く conveys sustained effort through difficulty. Here the effort is thinking something through.~@Aの内容は、|何日も考え抜いて決めた。~I decided what to put in @A|after thinking it over thoroughly for days.
直す~Doing a task afresh~Verb stem + 直す means redo or correct the action. Contrast ordinary repetition without a corrective purpose.~@Cが違っていたので、|@Aを作り直した。~Because @C was wrong,|I redid @A.
がちだ~A frequent unwelcome tendency~Verb stem + がちだ describes a tendency to do something, usually an undesirable one. It does not describe visual appearance.~忙しいと、|@Aの確認を後回しにしがちだ。~When I am busy,|I tend to put off checking @A.
気味だ~Slightly off course~Verb stem + 気味だ describes a slight state noticed by the speaker, often undesirable. Here the work is running a little late.~@Aの作成が|少し遅れ気味だ。~Work on @A|is running slightly behind.
次第で~An outcome that can change~Noun + 次第で identifies a factor on which a later result depends. Compare sentence-final 次第だ.~@Aの書き方次第で、|相手の印象は変わる。~Depending on how you write @A,|the reader’s impression will change.
さえ～ば~The one sufficient condition~Noun + さえ followed by a conditional identifies the single sufficient requirement.~@Aの写しさえあれば、|内容を確かめられる。~As long as I have a copy of @A,|I can verify its contents.
さえ～ない~Failing to meet even the minimum~Noun + さえ + negative predicate points out how little has been done. The noun is a low bar.~@Aを確認するどころか、|目を通す時間さえない。~Far from checking @A,|I do not even have time to skim it.
すら~An emphatic minimum in writing~Noun + すら stresses an extreme example in writing. It often appears with a negative predicate, like さえ.~@Aの存在すら|知らされていなかった。~I had not even been told|that @A existed.
こそ~Emphatic prioritisation~Noun + こそ singles out the item the speaker wishes to stress. Contrast も for a simple addition.~@Aこそ、|専門家に見てもらうべきだ。~@A in particular|should be checked by an expert.
からこそ~A positive reason singled out~Plain clause + からこそ strongly identifies the very reason for a decision. It often reverses an expectation.~大切な@Aだからこそ、|急がず丁寧に読みたい。~Precisely because @A is important,|I want to read it carefully without rushing.
さえすれば~A single action is enough~Verb stem + さえすれば makes one action sufficient. With a verbal noun, さえ can come before すれば.~@Aを提出さえすれば、|今日の作業は終わりだ。~All I have to do is submit @A|and today’s work is done.
限りでは~As far as a check reveals~Past verb + 限りでは limits a conclusion to available evidence. It leaves open the possibility of further information.~私が調べた限りでは、|@Aに間違いはない。~As far as I have checked,|there are no mistakes in @A.
ない限り~An exception that must be met~Negative verb + 限り means unless. A negative consequence often follows, but a state can also continue unchanged.~@Aを確認しない限り、|次の作業には進めない。~Unless we check @A,|we cannot move to the next task.
限り~Within the limits of capacity~Potential verb + 限り means as far as possible. Here it describes the scope of one person’s ability.~できる限り早く、|@Aを仕上げます。~As quickly as I can,|I will finish @A.
`)
const stories=bank(`
短編小説/short story;親子の対立/conflict between parent and child;駅での別れ/the farewell at the station
映画/film;孤独/loneliness;雨の中の再会/the reunion in the rain
人形劇/puppet play;友情/friendship;橋を渡る場面/the bridge crossing
絵本/picture book;命の大切さ/the value of life;小鳥の旅立ち/the little bird’s departure
漫画/manga;努力の意味/the meaning of effort;決勝戦/the final match
舞台劇/stage play;貧困/poverty;家族の食事/the family meal
連続ドラマ/drama series;世代の違い/generational differences;祖父の告白/the grandfather’s confession
歴史小説/historical novel;権力の怖さ/the dangers of power;城を出る場面/the departure from the castle
アニメ/animated film;自然との共存/coexistence with nature;森の夜明け/dawn in the forest
童話/fairy tale;欲張りな心/greed;宝箱を開ける場面/the opening of the treasure chest
ミュージカル/musical;夢を追う勇気/the courage to pursue a dream;舞台裏の会話/the conversation backstage
探偵小説/detective novel;人間の弱さ/human weakness;最後の謎解き/the final revelation
青春映画/coming-of-age film;自立への不安/anxiety about independence;卒業式/the graduation ceremony
テレビドラマ/television drama;仕事と家庭の両立/balancing work and family;夜の電話/the late-night call
紙芝居/picture-story show;思いやり/kindness;うさぎの贈り物/the rabbit’s gift
長編小説/full-length novel;移住の苦労/the hardships of migration;港での出会い/the encounter at the port
喜劇/comedy;思い込み/preconceptions;衣装の取り違え/the costume mix-up
時代劇/period drama;正義の意味/the meaning of justice;兄弟の争い/the brothers’ quarrel
恋愛小説/romance novel;遠距離恋愛/long-distance relationships;手紙を読む場面/the reading of the letter
`)
topic('review','Reviewing stories and art',stories,`
どの場面をもう一度見たいですか。/Which scene would you revisit?
どんな人に勧めたいですか。/Who would you recommend it to?
結末を変えるならどうしますか。/How would you change the ending?
自分の経験と似た点はありますか。/Did anything resemble your own experience?
作者に一つ聞くなら何ですか。/What one question would you ask the creator?
`,`
というと~What comes to mind~Noun + というと introduces the image most closely associated with a topic. The next clause supplies that association.~この@Aというと、|まず@Cが頭に浮かぶ。~When someone mentions this @A,|the first thing I picture is @C.
といえば~Picking up a conversational thread~Noun + といえば takes up something already mentioned and shifts to an associated topic or example.~@Bといえば、|最近面白い@Aに出会った。~Speaking of @B,|I recently came across an interesting @A.
というより~A better description~Noun + というより replaces a description with one the speaker finds more accurate. Both elements need not be strict opposites.~この@Aの魅力は、|筋書きというより人物の描き方にある。~The appeal of this @A|lies less in the plot than in its characterisation.
といっても~Qualifying a label~Expression + といっても acknowledges a label before narrowing the listener’s expectations. Use it after a quoted claim.~この@Aは子供向けといっても、|大人にも考えさせる内容だ。~This @A may be aimed at children,|but it gives adults food for thought too.
というか～というか~Searching for the right adjective~Repeat というか after candidate descriptions when neither seems quite adequate. Often used in conversation.~この@Aの結末は、|意外というか不思議というか、言葉にしにくい。~The ending of this @A|is surprising, or perhaps strange. It is hard to put into words.
かのようだ~An imagined experience~Past clause + かのようだ creates an unreal impression. な follows よう when modifying a noun.~この@Aに触れると、|まるで自分もその場にいたかのようだ。~When I experience this @A,|it feels as if I had been there myself.
ばかりでなく~Two reasons to admire something~Adjective + ばかりでなく adds another quality to the first. The added part often includes も.~この@Aは面白いばかりでなく、|@Bについても考えさせてくれる。~This @A is engaging|and also gets you thinking about @B.
反面~Two sides of one feature~Plain adjective + 反面 gives a contrasting aspect of the same subject. Avoid switching to an unrelated topic.~この@Aは展開が速い反面、|人物の気持ちがつかみにくい。~This @A moves quickly,|but it is hard to grasp the characters’ feelings.
上に~Another quality in the same direction~Plain adjective + 上に adds a quality with a similar positive or negative evaluation. It differs from contrasting 反面.~この@Aは話が分かりやすい上に、|せりふも自然だ。~This @A has a clear story|and the dialogue sounds natural too.
にしても~Illustrating by one example~Noun + にしても cites one representative example. The following claim explains what that example shows.~@Cにしても、|この@Aらしい温かさがある。~Take @C, for instance.|It has the warmth typical of this @A.
をもとにした~Based on actual events~Noun + をもとにした precedes a work created from that material. The past form links the source directly to the work.~実話をもとにしたこの@Aは、|@Bを描いている。~This @A, based on a true story,|portrays @B.
を込めて~A feeling expressed through art~Feeling noun + を込めて describes emotion invested in an action or work. It can also introduce a spoken message.~作者は祈りを込めて、|この@Aの結末を考えた。~With a prayer in mind,|the creator devised the ending for this @A.
につけ~Each reminder brings a feeling~Dictionary verb + につけ links each occurrence to a spontaneous emotion or thought. Compare neutral たびに.~この@Aのことを思い出すにつけ、|@Cが胸に迫る。~Whenever I think back to this @A,|I am moved by @C.
ことは～が~A guarded compliment~Repeat the same predicate around ことは and follow it with が to acknowledge a point with reservations.~この@Aは面白いことは面白いが、|結末には納得できない。~This @A certainly is interesting,|but the ending does not convince me.
ないことはない~A limited concession~Negative verb + ことはない gives a reluctant positive. Here it admits some understanding while withholding agreement.~この@Aの主人公の気持ちも、|分からないことはない。~As for the feelings of the main character in this @A,|I can understand them to some extent.
ないこともない~A cautious willingness~Negative verb + こともない suggests a possibility or willingness with reservations. Tone and context matter.~この@Aを友人に|勧めないこともない。~When it comes to this @A,|I might recommend it to a friend.
というわけだ~Drawing a conclusion~Plain clause + というわけだ sums up what follows logically from the information given. It can signal a new understanding.~世代を超えて共感できる。|だからこの@Aは人気があるというわけだ。~People of every generation can relate.|So that explains why this @A is popular.
としか思えない~Only one possible interpretation~Clause + としか思えない signals that no other interpretation seems plausible to the speaker. It remains a personal conclusion.~この@Aの結末は、|続編を意識したものとしか思えない。~The ending of this @A|can only have been written with a sequel in mind.
に決まっている~A forceful prediction in conversation~Plain predicate + に決まっている states confident personal conviction. It is more casual and subjective than に相違ない.~この@Aを見せたら、|弟は喜ぶに決まっている。~If I showed my younger brother this @A,|he would love it for sure.
`)
// In the middle and final blocks, reply to a speaker's follow-up before
// moving to the next scene. Each follow-up is tied to its own scenario.
function exchanges(keys,src){
 const extra=src.trim().split('\n').map(s=>s.split('/'));
 if(extra.length!==19)throw Error(keys+' exchange count '+extra.length)
 for(const unit of courses){
 const [, , key, n]=unit.id.split('-');
 if(!keys.split(' ').includes(key))continue;
 const orig=unit.lines;
 const offset=(+n*7+keys.indexOf(key))%19;
 unit.lines=orig.map((_,i)=>{
 const pos=(i+offset)%19;
 const [j,k,e]=orig[pos];
 if(![2,5,7,8,10,12,14,16,18].includes(i))return orig[pos]
 const [a,b,c]=extra[pos]
 return [j+a,k+'|'+b,e+'|'+c]
 })
 }
}
exchanges('entry duty',`
専門知識は必要ですか。/せんもんちしきはひつようですか。/Do I need specialist knowledge?
撮影は許可されますか。/さつえいはきょかされますか。/Will photography be allowed?
出張中の社員はどうしますか。/しゅっちょうちゅうのしゃいんはどうしますか。/What about staff who are away on business?
避難経路の確認もしますか。/ひなんけいろのかくにんもしますか。/Will we also review the evacuation routes?
食材の一覧はありますか。/しょくざいのいちらんはありますか。/Is there a list of ingredients?
課題の本は借りられますか。/かだいのほんはかりられますか。/Can I borrow the assigned book?
曲目は決まりましたか。/きょくもくはきまりましたか。/Has the programme been decided?
服装の指定はありますか。/ふくそうのしていはありますか。/Is there a dress code?
子供用の道具もありますか。/こどもようのどうぐもありますか。/Are tools for children available too?
外国語の字幕は付きますか。/がいこくごのじまくはつきますか。/Will there be subtitles in other languages?
入試日程も分かりますか。/にゅうしにっていもわかりますか。/Will we also find out the entrance exam dates?
個別に相談できますか。/こべつにそうだんできますか。/Is a private consultation possible?
名刺は必要ですか。/めいしはひつようですか。/Do I need business cards?
質問は会場でも受け付けますか。/しつもんはかいじょうでもうけつけますか。/Will you also take questions at the venue?
解説は誰が担当しますか。/かいせつはだれがたんとうしますか。/Who will provide the commentary?
出演順はどう決めますか。/しゅつえんじゅんはどうきめますか。/How will you decide the running order?
資料は先に読んでおきますか。/しりょうはさきによんでおきますか。/Shall we read the materials in advance?
講師の著書を購入できますか。/こうしのちょしょをこうにゅうできますか。/Can we buy the speaker’s books?
監督の挨拶もありますか。/かんとくのあいさつもありますか。/Will the director also say a few words?
`)
exchanges('policy decision',`
改札の位置は変わりますか。/かいさつのいちはかわりますか。/Will the ticket gates move?
入院中の患者はどうなりますか。/にゅういんちゅうのかんじゃはどうなりますか。/What will happen to current inpatients?
空き店舗をどう活用しますか。/あきてんぽをどうかつようしますか。/How will you use the vacant shops?
最終バスは何時になりますか。/さいしゅうバスはなんじになりますか。/What time will the last bus be?
断水にどう備えますか。/だんすいにどうそなえますか。/How will we prepare for the water outage?
体育の授業に影響はありますか。/たいいくのじゅぎょうにえいきょうはありますか。/Will PE lessons be affected?
集めたごみはどこで処分しますか。/あつめたごみはどこでしょぶんしますか。/Where will collected rubbish be disposed of?
保育士は何人必要ですか。/ほいくしはなんにんひつようですか。/How many childcare staff do we need?
魚の仕入れ先も変わりますか。/さかなのしいれさきもかわりますか。/Will the fish suppliers change too?
今ある木は残せますか。/いまあるきはのこせますか。/Can we keep the existing trees?
地元の木材を使えますか。/じもとのもくざいをつかえますか。/Can we use local timber?
残った食材はどうしますか。/のこったしょくざいはどうしますか。/What shall we do with leftover ingredients?
下流への影響はどうですか。/かりゅうへのえいきょうはどうですか。/What about the effects downstream?
休館中も本を返せますか。/きゅうかんちゅうもほんをかえせますか。/Can we return books during the closure?
待ち時間は短くなりますか。/まちじかんはみじかくなりますか。/Will waiting times get shorter?
地元での採用は何人を見込んでいますか。/じもとでのさいようはなんにんをみこんでいますか。/How many local hires do you expect?
通学バスは必要でしょうか。/つうがくバスはひつようでしょうか。/Will we need a school bus?
山小屋までの道は通れますか。/やまごやまでのみちはとおれますか。/Can we use the path to the mountain hut?
作品の保管場所は決まりましたか。/さくひんのほかんばしょはきまりましたか。/Have you decided where to store the artworks?
`)
exchanges('trends',`
空き家の管理は誰が担いますか。/あきやのかんりはだれがにないますか。/Who will look after vacant properties?
介護職の確保は進んでいますか。/かいごしょくのかくほはすすんでいますか。/Are efforts to recruit care staff progressing?
家計への影響はどうですか。/かけいへのえいきょうはどうですか。/How are family budgets affected?
宿泊施設は足りますか。/しゅくはくしせつはたりますか。/Is there enough accommodation?
出勤日は誰が決めますか。/しゅっきんびはだれがきめますか。/Who sets the days in the office?
従来の技術はどうなりますか。/じゅうらいのぎじゅつはどうなりますか。/What happens to conventional technology?
学校は統合されますか。/がっこうはとうごうされますか。/Will schools be merged?
海面にも変化はありますか。/かいめんにもへんかはありますか。/Are sea levels changing too?
地方の路線はどうですか。/ちほうのろせんはどうですか。/What about rural routes?
生産が追いつくでしょうか。/せいさんがおいつくでしょうか。/Will production keep up?
節電の効果は測れますか。/せつでんのこうかははかれますか。/Can we measure the effect of saving electricity?
緑地をどう守りますか。/りょくちをどうまもりますか。/How will we protect green spaces?
採用条件を見直しますか。/さいようじょうけんをみなおしますか。/Will you review hiring criteria?
賃金も上がるでしょうか。/ちんぎんもあがるでしょうか。/Will wages rise too?
日照時間は変わりますか。/にっしょうじかんはかわりますか。/Will the hours of sunlight change?
新規参入は増えますか。/しんきさんにゅうはふえますか。/Will more businesses enter the market?
農業は続けられますか。/のうぎょうはつづけられますか。/Can farming continue?
利用者にどんな利点がありますか。/りようしゃにどんなりてんがありますか。/How do users benefit?
運賃も見直しますか。/うんちんもみなおしますか。/Will fares be reviewed as well?
`)
exchanges('risk',`
別の道から行けますか。/べつのみちからいけますか。/Can we take another road?
出航の判断はいつですか。/しゅっこうのはんだんはいつですか。/When will you decide whether to sail?
川の水位はどうですか。/かわのすいいはどうですか。/How high is the river?
路面の様子は分かりますか。/ろめんのようすはわかりますか。/Do we know the state of the road surface?
港から連絡はありましたか。/みなとかられんらくはありましたか。/Have you heard from the harbour?
山小屋まで戻りますか。/やまごやまでもどりますか。/Shall we return to the mountain hut?
畑に水を引けますか。/はたけにみずをひけますか。/Can we channel water into the fields?
有線に切り替えますか。/ゆうせんにきりかえますか。/Shall we switch to a wired connection?
最後の点検はいつでしたか。/さいごのてんけんはいつでしたか。/When was the last inspection?
予算に余裕はありますか。/よさんによゆうはありますか。/Is there room in the budget?
納期の変更は可能ですか。/のうきのへんこうはかのうですか。/Could we change the delivery deadline?
具体例を加えてはどうですか。/ぐたいれいをくわえてはどうですか。/How about adding specific examples?
担当を分けられますか。/たんとうをわけられますか。/Can we divide the responsibilities?
日陰はありますか。/ひかげはありますか。/Is there any shade?
手すりはありますか。/てすりはありますか。/Is there a handrail?
次の入荷はいつですか。/つぎのにゅうかはいつですか。/When is the next shipment due?
延長は認められますか。/えんちょうはみとめられますか。/Are extensions permitted?
排水口は詰まっていませんか。/はいすいこうはつまっていませんか。/Is the drain clear?
防音対策は取れますか。/ぼうおんたいさくはとれますか。/Can we reduce the noise?
`)
exchanges('sequence',`
登山口から何時間かかりましたか。/とざんぐちからなんじかんかかりましたか。/How many hours did it take from the trailhead?
駅員は近くにいましたか。/えきいんはちかくにいましたか。/Was there a station attendant nearby?
席は決まっていましたか。/せきはきまっていましたか。/Were the seats assigned?
窓側に座れましたか。/まどがわにすわれましたか。/Did you get a window seat?
買い物は全部済みましたか。/かいものはぜんぶすみましたか。/Did you finish all your shopping?
家には誰かいましたか。/いえにはだれかいましたか。/Was anyone home?
同僚も来ていましたか。/どうりょうもきていましたか。/Were your colleagues there too?
空港は混んでいましたか。/くうこうはこんでいましたか。/Was the airport busy?
船は揺れましたか。/ふねはゆれましたか。/Was the crossing rough?
先生の様子はどうでしたか。/せんせいのようすはどうでしたか。/How did the teacher seem?
舞台はどうでしたか。/ぶたいはどうでしたか。/How was the show?
広場に人は集まっていましたか。/ひろばにひとはあつまっていましたか。/Was there a crowd in the square?
車はどこに止めましたか。/くるまはどこにとめましたか。/Where did you park?
橋の上は寒かったですか。/はしのうえはさむかったですか。/Was it cold on the bridge?
本は無事に返せましたか。/ほんはぶじにかえせましたか。/Did you manage to return the book?
診察は長引きましたか。/しんさつはながびきましたか。/Did the consultation run long?
広場はすぐに見つかりましたか。/ひろばはすぐにみつかりましたか。/Did you find the square easily?
指定席を取りましたか。/していせきをとりましたか。/Did you reserve a seat?
屋上から何が見えましたか。/おくじょうからなにがみえましたか。/What could you see from the roof?
`)
exchanges('craft reflection',`
どんな風景を描きたいですか。/どんなふうけいをえがきたいですか。/What kind of scenery would you like to paint?
正座には慣れましたか。/せいざにはなれましたか。/Are you used to sitting on your heels?
最初に何を焼きましたか。/さいしょになにをやきましたか。/What did you fire first?
次はどの山に登りますか。/つぎはどのやまにのぼりますか。/Which mountain will you climb next?
人物と風景のどちらを撮りますか。/じんぶつとふうけいのどちらをとりますか。/Do you photograph people or landscapes?
何語の通訳をしていますか。/なにごのつうやくをしていますか。/What language do you interpret?
どんなソフトを使いますか。/どんなソフトをつかいますか。/What software do you use?
どんな役に挑戦したいですか。/どんなやくにちょうせんしたいですか。/What role would you like to try?
今年は何を植えますか。/ことしはなにをうえますか。/What will you plant this year?
得意な料理は何ですか。/とくいなりょうりはなんですか。/What is your signature dish?
好きな字を教えてください。/すきなじをおしえてください。/Tell me your favourite character.
家具も作りますか。/かぐもつくりますか。/Do you also make furniture?
曲はどうやって書き始めますか。/きょくはどうやってかきはじめますか。/How do you start writing a piece?
どの分野の文章を訳しますか。/どのぶんやのぶんしょうをやくしますか。/What field do you translate in?
どんな生地を使いますか。/どんなきじをつかいますか。/What fabric do you use?
声の調子はどうですか。/こえのちょうしはどうですか。/How is your voice holding up?
どの楽器を演奏しますか。/どのがっきをえんそうしますか。/What instrument do you play?
甘さはどう調整しますか。/あまさはどうちょうせいしますか。/How do you adjust the sweetness?
どんな建物を設計したいですか。/どんなたてものをせっけいしたいですか。/What kind of building would you like to design?
`)
exchanges('office editing',`
税金は含まれていますか。/ぜいきんはふくまれていますか。/Is tax included?
更新の条件は何ですか。/こうしんのじょうけんはなんですか。/What are the renewal conditions?
対象者はどう選びますか。/たいしょうしゃはどうえらびますか。/How will the participants be selected?
本人の署名は必要ですか。/ほんにんのしょめいはひつようですか。/Does the applicant need to sign?
元の資料は残っていますか。/もとのしりょうはのこっていますか。/Do you still have the source material?
前年との差はどの程度ですか。/ぜんねんとのさはどのていどですか。/How big is the difference from last year?
返事の期限はいつですか。/へんじのきげんはいつですか。/When must we reply?
縮尺はいくつですか。/しゅくしゃくはいくつですか。/What is the scale?
追加の募集もありますか。/ついかのぼしゅうもありますか。/Will there be another round of applications?
支払期限はいつですか。/しはらいきげんはいつですか。/When is payment due?
不足分は届きましたか。/ふそくぶんはとどきましたか。/Have the missing items arrived?
見出しは短くできますか。/みだしはみじかくできますか。/Can the headline be shortened?
決議の記録は残っていますか。/けつぎのきろくはのこっていますか。/Is there a record of the resolution?
交通費も記入しますか。/こうつうひもきにゅうしますか。/Should I fill in travel expenses too?
会場の地図を付けますか。/かいじょうのちずをつけますか。/Shall I attach a map of the venue?
アレルギーの表示はありますか。/アレルギーのひょうじはありますか。/Is allergen information included?
休日も同じ時刻ですか。/きゅうじつもおなじじこくですか。/Are the times the same on holidays?
自由時間はありますか。/じゆうじかんはありますか。/Is there any free time?
時間帯の指定はできますか。/じかんたいのしていはできますか。/Can we request a time slot?
`)
exchanges('review',`
最後の一文を覚えていますか。/さいごのいちぶんをおぼえていますか。/Do you remember the last sentence?
音楽は印象に残りましたか。/おんがくはいんしょうにのこりましたか。/Did the music leave an impression?
人形の動きは自然でしたか。/にんぎょうのうごきはしぜんでしたか。/Did the puppets move naturally?
絵にはどんな色が使われていますか。/えにはどんないろがつかわれていますか。/What colours are used in the illustrations?
試合の結果は予想どおりでしたか。/しあいのけっかはよそうどおりでしたか。/Did the match end as you expected?
舞台装置はどうでしたか。/ぶたいそうちはどうでしたか。/What was the stage set like?
何話まで見ましたか。/なんわまでみましたか。/Which episode did you get up to?
どの時代の話ですか。/どのじだいのはなしですか。/What period is it set in?
背景の絵はどうでしたか。/はいけいのえはどうでしたか。/What did you think of the background art?
子供に読み聞かせたいですか。/こどもによみきかせたいですか。/Would you read it to a child?
好きな曲はありましたか。/すきなきょくはありましたか。/Was there a song you liked?
途中で謎が解けましたか。/とちゅうでなぞがとけましたか。/Did you solve the mystery before the end?
学生時代を思い出しましたか。/がくせいじだいをおもいだしましたか。/Did it remind you of your school days?
家族で楽しめますか。/かぞくでたのしめますか。/Can the whole family enjoy it?
何枚の絵が使われていますか。/なんまいのえがつかわれていますか。/How many illustrations are used?
最後まで読むのに何日かかりましたか。/さいごまでよむのになんにちかかりましたか。/How many days did it take to finish reading?
どこで一番笑いましたか。/どこでいちばんわらいましたか。/Which bit made you laugh most?
衣装は時代に合っていますか。/いしょうはじだいにあっていますか。/Do the costumes fit the period?
二人の将来をどう想像しますか。/ふたりのしょうらいをどうそうぞうしますか。/How do you imagine their future together?
`)
if(unread.size)throw Error('N2 missing readings '+[...unread])
const writtenSet=new Set();
for(const unit of courses){
 for(const [w,k,e] of unit.lines){
  if(!/^[ぁ-ゖァ-ヶー、。？！・|]+$/.test(k)||k.split('|').length!==e.split('|').length||/[@|]/.test(w)||/[一-龯ぁ-んァ-ヾ@]/.test(e)||writtenSet.has(w))throw Error([unit.id,w,k,e])
  writtenSet.add(w)
 }
 if(new Set(unit.lines.map(x=>x[2])).size!==19)throw Error(unit.id)
}
if(courses.length!==228)throw Error(courses.length+' extra N2 units')
export default courses
