// Original practice forms. Each slot is built deterministically from level-aligned
// lexemes, scene families or passages. The client randomises display order.
import assert from 'node:assert/strict';
const lex = [
`雨 あめ かさをさしました。外は*です。 降っている水 rain
駅 えき 電車に乗るので、*へ行きます。 電車に乗るところ station
病院 びょういん あたまがいたいので、*でいしゃに会いました。 医者がいるところ hospital
友達 ともだち わたしとよくあそぶ人はわたしの*です。 なかのいい人 friend
店 みせ パンを買うために、パンの*に入りました。 物を売るところ shop
入口 いりぐち ここから中に入れます。ここは*です。 入るところ entrance
出口 でぐち まっすぐ行くと外に出られます。そこが*です。 出るところ exit
外 そと へやの中はあついので、*に出ました。 家の中ではないところ outside
水 みず この川の*はつめたくてきれいです。 川を流れるもの water
山 やま 富士山は日本でいちばん高い*です。 高くなっている土地 mountain
毎朝 まいあさ 月よう日から日よう日まで、*七時におきます。 どの日の朝も every morning
来週 らいしゅう 今週ではありません。つぎの週、つまり*です。 つぎの週 next week
去年 きょねん 今年の前の年を*といいます。 一年前 last year
今日 きょう きのうは金よう日でした。*は土よう日です。 今の日 today
明日 あした 今日は水よう日です。*は木よう日です。 きょうのつぎの日 tomorrow
昨日 きのう 今日は日よう日です。*は土よう日でした。 きょうの前の日 yesterday
午前 ごぜん 朝ごはんは*七時に食べます。 お昼の前 a.m.
午後 ごご ばんごはんは*七時に食べます。 お昼のあと p.m.
半分 はんぶん パンが四つあります。*の二つをあげます。 二つに分けた一つ half
二人 ふたり あにとわたしの*で映画を見ました。 一人ともう一人 two people
百円 ひゃくえん 五十円のりんごが二つで*です。 五十円が二つ one hundred yen
学校 がっこう 子どもが先生に字をならうところは*です。 子どもが勉強するところ school
先生 せんせい 田中さんはわたしに英語をおしえる*です。 おしえる人 teacher
母 はは わたしのおかあさんは、わたしの*です。 自分のおかあさん my mother
父 ちち わたしのおとうさんは、わたしの*です。 自分のおとうさん my father
自転車 じてんしゃ 足でペダルをまわして、*に乗ります。 ペダルをふむ乗り物 bicycle
切符 きっぷ 電車に乗る前に、駅で百円の*を買いました。 電車に乗るための紙 ticket
電話 でんわ 友達のばんごうをおして、*をかけます。 とおくの人と話すもの telephone
手紙 てがみ 切手をはって、*をポストに入れました。 人に書いておくるもの letter
電気 でんき へやがくらいから、*をつけてください。 へやを明るくするもの light
名前 なまえ はじめまして。わたしの*はスミスです。 人をよぶときのことば name
右 みぎ 左にまがりません。はんたいの*にまがります。 左のはんたい right
北 きた 南のはんたいは*です。 南のはんたい north
下 した つくえの上ではありません。はんたいの*です。 上のはんたい below
白い しろい このシャツはゆきと同じ*色のシャツです。 ゆきと同じ色の white
大きい おおきい ぞうはねずみよりずっと*です。 小さくない big
長い ながい このえんぴつは二十センチで、十センチのより*です。 みじかくない long
高い たかい これは千円です。百円のよりねだんが*です。 やすくない expensive
新しい あたらしい この車は古くないです。きのうできた*車です。 できたばかりの new
休み やすみ 日よう日は仕事がありません。*です。 仕事をしない日 day off`,
`空港 くうこう 飛行機に乗るので*へ向かいます。 飛行機が出る所 airport
港 みなと 船から下りると、*に父が待っていた。 船が着く所 port
教室 きょうしつ 授業が始まるので、*の自分の席に座りました。 授業を受ける部屋 classroom
受付 うけつけ 病院に着いたら、まず*で名前を言ってください。 来た人を案内する所 reception
住所 じゅうしょ この紙に家がある町の名前と番地、つまり*を書いてください。 住んでいる所 address
近所 きんじょ 家のすぐ近く、つまり*に店ができた。 家の近く neighbourhood
工場 こうじょう この車を作っている*を見学しました。 物を作る場所 factory
旅館 りょかん 今晩は和室がある日本の*に泊まります。 日本の宿 inn
台所 だいどころ 母は*で夕ご飯を作っています。 料理をする所 kitchen
売り場 うりば めがねを買いたいので、めがねの*を教えてください。 売っている所 sales counter
試合 しあい 野球の*で、私のチームは三対二で勝った。 スポーツの勝負 match
試験 しけん 数学の*で百点を取りました。 テスト examination
答え こたえ この問題が分かりません。正しい*を教えてください。 問題に対して書くもの answer
質問 しつもん 分からないことがあれば、先生に*してください。 聞きたいこと question
意見 いけん あなたはどう思いますか。あなたの*を聞かせてください。 自分の考え opinion
理由 りゆう どうして休みましたか。休んだ*を話してください。 わけ reason
予定 よてい 来月の*を手帳に書きました。これからすることばかりです。 これからすること plan
準備 じゅんび 旅行の*として、かばんに服を入れました。 前もって用意すること preparation
注意 ちゅうい 車が多いので、道を渡るときは*してください。 気をつけること caution
必要 ひつよう これがないと困ります。私には*な物です。 なくてはならない necessary
残念 ざんねん 楽しみにしていた旅行に行けなくて、本当に*です。 思いどおりにならず悲しい disappointing
安全 あんぜん ここなら危なくないので、子どもにも*です。 危なくない safe
親切 しんせつ 道に迷った私を駅まで案内してくれる*な人でした。 人にやさしい kind
大切 たいせつ なくしたくないので、この写真を*にしています。 大事 precious
便利 べんり 駅まで一分で、電車を使うのにとても*です。 使いやすくて助かる convenient
無料 むりょう お金は要りません。入るのは*です。 お金がかからないこと free of charge
特急 とっきゅう 普通の電車よりずっと速く、ほとんどの駅に止まらない*に乗った。 特に速い列車 limited express
運転 うんてん 父は車の*が上手です。 車を動かすこと driving
交通 こうつう この道を通る車やバスの数を調べ、*量を記録しました。 車などの行き来 traffic
天気予報 てんきよほう テレビの*によると、明日は雪だそうです。 これからの天気の知らせ weather forecast
季節 きせつ 春、夏、秋、冬の四つの*があります。 春や夏など season
景色 けしき 山の上から見える海の*がきれいです。 そこから見える様子 scenery
旅行 りょこう 休みに京都や奈良を見て歩く三日間の*をしました。 旅 trip
留学 りゅうがく 外国の大学で勉強するため、来年日本へ*します。 外国で勉強すること study abroad
卒業 そつぎょう 大学の勉強を全部終えて三月に*しました。 学校の勉強を終えること graduation
入学 にゅうがく 妹は四月に初めて小学校に*します。 学校に入ること starting school
人口 じんこう この市に住む人の数、つまり*は一万人です。 住んでいる人の数 population
文化 ぶんか 着物やお祭りなど、日本の*を調べています。 その国の生活や考え方など culture
生活 せいかつ 食事や仕事など、毎日の*について話した。 暮らし daily life
習慣 しゅうかん 毎朝走ることが、いつもの*になりました。 いつもすること habit
用事 ようじ 銀行でしなければならない*があるので出かけます。 しなければならないこと errand
道具 どうぐ はさみは紙を切るための*です。 何かをするときに使う物 tool
番号 ばんごう 十五番の次の*は十六番です。 順番を表す数字 number
音 おと ドアを閉めたとき、大きな*がしました。 耳に聞こえるもの sound
力 ちから 重い荷物を持ち上げるには腕の*が要ります。 物を動かす強さ strength`,
`締切 しめきり この日より後は応募できない。金曜が原稿の*だ。 最後に受け付ける日 deadline
日程 にってい 出発は一日、帰国は七日という旅行の*が決まった。 予定された日にち schedule
期間 きかん この券が使える*は発売から三か月だ。 ある時から別の時までの長さ period
延期 えんき 雨で試合の実施を一週間後に延ばすことを、試合の*という。 後の日に移すこと postponement
中止 ちゅうし 試合は別の日に行う予定もなく、完全に*となった。 途中でやめるか実施を取りやめること cancellation
変更 へんこう 会場を二階から三階に変えたので、会場*のお知らせを送った。 前とは違うように変えること change
連絡 れんらく 到着したら、無事に着いたと家族に*を入れます。 知らせること contact
返信 へんしん 届いたメールに対して、すぐお礼の*を書いた。 返事を送ること reply
確認 かくにん 念のため、予約に間違いがないか*をお願いします。 確かめること confirmation
相談 そうだん 一人では決められず、先輩に*に乗ってもらった。 解決方法を人と話すこと consultation
判断 はんだん 今の資料だけでは正しいかどうかの*がつかない。 考えて決めること judgement
選択 せんたく 三つの中から一つを選ぶことを*という。 選ぶこと selection
条件 じょうけん この仕事に応募するための*は、経験が三年以上あることだ。 守る必要のある決まり requirement
許可 きょか 先生に使ってもいいと言われて、ようやく教室を使う*が下りた。 してもよいと認めること permission
禁止 きんし 危ないから立ち入り*という札が出ていて、中には入れなかった。 してはいけないと決めること prohibition
規則 きそく 学校で生徒全員が守るべき*が手帳に書いてある。 決まり rule
資料 しりょう 会議で参考にするため、調査結果をまとめた*を配った。 参考にするための情報や書類 materials
調査 ちょうさ 利用者千人に質問して、満足度の*を行った。 詳しく調べること survey
結果 けっか 原因は水不足で、その*として野菜の値段が上がった。 あることから起こったこと result
原因 げんいん なぜ事故が起きたか、警察が*を調べている。 そうなったもと cause
影響 えいきょう 大雪の*で、遠く離れた町の交通にも変化が出た。 他のことに変化を与える働き influence
効果 こうか この薬を飲むと痛みが消える。薬の*は一時間ほど続く。 期待した働きや結果 effect
方法 ほうほう この機械を動かす*を、順番に説明します。 やり方 method
目的 もくてき 大会で勝つことを*に、練習を続けている。 実現しようとすること objective
努力 どりょく 毎日遅くまで一生懸命練習した。その*が実って優勝した。 力を尽くして頑張ること effort
成長 せいちょう 子どもが大きくなっていく*の様子を写真に残した。 育って大きくなること growth
進歩 しんぽ 昔できなかった治療が可能になったのは、医学の*のおかげだ。 前より発達すること progress
経験 けいけん 実際に海外で働いた*を生かし、現地の事情を伝えている。 自分で実際にしたこと experience
発見 はっけん 今まで知られていなかった星の*が新聞で報じられた。 初めて見つけること discovery
失敗 しっぱい 何度も*を重ねた末に、やっと初めて成功した。 うまくいかないこと failure
責任 せきにん 自分の判断で起こした問題なので、私が*を取ります。 引き受けるべき役目や義務 responsibility
就職 しゅうしょく 大学を出てすぐに会社に*し、社員として働き始めた。 職に就くこと employment
出張 しゅっちょう 会社の仕事で三日間大阪へ*することになった。 仕事で他の土地へ行くこと business trip
給料 きゅうりょう 働いた分のお金として毎月会社から*を受け取る。 働いた人に支払われるお金 salary
費用 ひよう 交通費と宿泊代を合わせると旅行にかかる*は五万円です。 かかるお金 cost
予算 よさん 使えるお金の上限を決めた。今回の行事の*は三万円だ。 使う予定のお金 budget
現金 げんきん カードは使えません。紙のお金や硬貨などの*でお願いします。 紙幣や硬貨 cash
支払い しはらい 食事を終え、代金の*を済ませて店を出た。 お金を払うこと payment
割引 わりびき 定価より二割安くなる学生向けの*がある。 決まった値段より安くすること discount
配達 はいたつ 注文した品を家まで届ける*の仕事をしている。 品物などを届けること delivery
交換 こうかん 小さすぎたシャツを大きいものと*してもらった。 取り替えること exchange
修理 しゅうり 壊れた時計を直してほしいので*に出した。 壊れたものを直すこと repair
故障 こしょう 機械が急に動かなくなった。モーターの*らしい。 機械の調子が悪くなること breakdown
渋滞 じゅうたい 車が長い列を作り、道路の*は五キロに及んだ。 車が多くて進まないこと traffic jam
事故 じこ 車とバイクがぶつかる*が交差点で起きた。 思いがけず起きる危険な出来事 accident
避難 ひなん 津波から身を守るため、高い所へ*してください。 危険な所から逃げること evacuation
環境 かんきょう 騒音が減り、家の周りの生活*がよくなった。 周囲の状況 environment
地域 ちいき この地方の中でも海に近い*だけに雨が降った。 一定の範囲の土地 area
自然 しぜん 人の手が入っていない山や森が多く、*が豊かだ。 人間が作ったものではない山や川など nature
表情 ひょうじょう うれしそうな顔から急に悲しそうな顔に変わり、*が暗くなった。 顔に出る気持ち facial expression
態度 たいど 客に対する話し方や行動など、店員の*が失礼だ。 人に接するときの様子 attitude
印象 いんしょう 彼の明るい声は初めて会ったときから強く*に残った。 心に残る感じ impression
感動 かんどう 美しい演奏に心を動かされ、深い*を覚えた。 心が強く動くこと being moved
不安 ふあん うまくいくかどうか心配で、*で眠れない。 心配で落ち着かないこと anxiety
安心 あんしん 家族が無事だと知って、ようやく*して眠れた。 心配がなくなること relief`,
`契約 けいやく 両社は条件に合意し、正式な*を結んだ。 法的な約束 contract
交渉 こうしょう 取引先と値下げについて何度も*を重ね、ようやく合意した。 条件などを話し合うこと negotiation
提携 ていけい 両社は互いの技術を活用するために業務*を結んだ。 協力関係を組むこと partnership
採用 さいよう 面接の結果、応募者五人のうち二人の*を決め、入社日を伝えた。 人を選んで雇うこと hiring
待遇 たいぐう 給与や休日などの*が以前の職場より良い。 雇われる人が受ける条件 employment conditions
手当 てあて 給料のほかに、通勤にかかる費用が通勤*として支給される。 給与に加えて支給されるお金 allowance
負担 ふたん 学費をすべて自分で払うのは学生にとって大きな経済的*だ。 責任や費用などの重み burden
融資 ゆうし 新しい設備を買うため銀行から返済期限十年の*を受けた。 資金を貸すこと lending
利益 りえき 売上高からすべての費用を引くと、会社の*は百万円だった。 もうけ profit
損失 そんしつ 製品の回収によって、会社は一億円の*を被った。 失った分 loss
需要 じゅよう 暑さが続き、冷房を買いたい人が増えて冷房の*が伸びた。 商品を求める動き demand
供給 きょうきゅう 発電所が止まり、地域への電力の*が一時途絶えた。 必要な物を送り届けること supply
普及 ふきゅう 今ではほとんどの家庭に広まり、この機器の*率は九割を超える。 広く行き渡ること spread
拡大 かくだい 店舗を全国に増やし、事業の規模の*を図った。 範囲や規模を大きくすること expansion
縮小 しゅくしょう 支店を半分に減らすなど、事業の規模の*を進めた。 規模を小さくすること reduction in scale
維持 いじ 現在の水準を下げずに、そのまま*する方針だ。 同じ状態を保つこと maintenance
廃止 はいし 不要になった制度は来年度から完全に*される。 制度などをやめること abolition
導入 どうにゅう これまで使っていなかった新しい制度の*を決めた。 新たに取り入れること introduction
改善 かいぜん 労働条件を今より良くするため、職場環境の*に取り組んだ。 悪い点を直して良くすること improvement
対策 たいさく 被害を防ぐため、地震に備えて早急に*を講じる必要がある。 問題に対応するための手段 measures
方針 ほうしん 利益より安全を優先するという会社の基本*が示された。 進むべき方向や考え policy
基準 きじゅん 何点以上を合格とするか、合否を判断する*を定めた。 判断のもとになるもの criterion
対象 たいしょう この調査で回答を求める*は、二十歳以上の住民だ。 調査などが向けられる人や物 target
傾向 けいこう 年齢が高いほど利用時間が短くなる*が見られる。 ある方向に偏る様子 tendency
割合 わりあい 三百人のうち九十人が賛成したため、賛成者の*は三割だ。 全体の中で占める比率 proportion
統計 とうけい 大勢の人の回答を集め、*を取って全体の傾向を分析した。 集めた数値をまとめたもの statistics
根拠 こんきょ その説を裏付ける具体的な*を一つ挙げてほしい。 判断を支える理由や事実 basis
証拠 しょうこ 当日の映像が、彼が現場にいたことを示す決定的な*となった。 事実を証明するもの evidence
仮説 かせつ まだ証明されていないが、ある原因を想定して*を立て、実験で確かめた。 仮に立てた説明 hypothesis
矛盾 むじゅん 彼の二つの発言はつじつまが合わず、互いに*している。 内容が食い違うこと contradiction
誤解 ごかい 皮肉で言ったのに本気だと受け取られたので、*を解いた。 間違った理解 misunderstanding
解釈 かいしゃく 読む人によって文章の意味のとらえ方、つまり*が異なる。 意味をどうとらえるか interpretation
評価 ひょうか 質の高さが認められ、その作品は専門家から高い*を得た。 価値を判断すること evaluation
批判 ひはん 計画の欠点を厳しく指摘する*の声が相次いだ。 問題点を取り上げて論じること criticism
承認 しょうにん 委員長が提案を正式に認めた。委員長の*を得たので実行に移す。 正しいとして認めること approval
拒否 きょひ 相手の要求を一切受け入れず、話し合いも*した。 いやだと断ること refusal
妥協 だきょう 双方が少しずつ条件を譲り合い、ようやく*が成立した。 互いに譲って折り合うこと compromise
手続き てつづき 申請書を提出し、窓口で住所変更の*を済ませた。 決められた順序で行う作業 procedure
資格 しかく この職に就くには国家試験に合格して専門の*を取得する必要がある。 一定の仕事をするための条件 qualification
権利 けんり 法律により、社員には有給休暇を取る*が認められている。 正当に主張できること right
義務 ぎむ 規則によって必ず報告しなければならず、報告の*を負っている。 しなければならないこと duty
制限 せいげん 車が出せる速さには上限があり、この道路の速度*は時速三十キロだ。 範囲や限度を決めること restriction
例外 れいがい 原則として予約は必要だが、幼児だけは*として予約なしで入れる。 一般の扱いから外れるもの exception
優先 ゆうせん 他の作業を後回しにして、救助を最も*した。 他より先に扱うこと priority
支障 ししょう けがは軽く、日常生活にまったく*を来さなかった。 差し支え hindrance
不足 ふそく 必要な人数に達せず、人手*が続いている。 足りないこと shortage`
].map(data=>data.split('\n').map(row=>{const [w,k,s,p,...e]=row.split(' ');return {w,k,s,p,en:e.join(' ')}}));
const sets = ['N5','N4','N3','N2'];
const lengths = [[21,17,5,24],[28,21,8,28],[35,22,16,28],[30,21,20,30]];
const choose=(list,n)=>list[(n%list.length+list.length)%list.length];
const select=(spec,n)=>choose(spec.split('/'),n);
const vocabCounts=[[7,5,0,6,3,0],[7,5,0,8,4,4],[8,6,0,11,5,5],[5,5,3,7,5,5]];
const formations=`この商店街の中心にある店は、創業百年の老（　）だ。 舗 所 家 業 老舗（しにせ） is a long-established business.
台風の影響で新幹線の運（　）が見合わされた。 転 動 用 搬 運転 refers to the operation of trains. 運動 means movement or exercise.
旧制度は来年をもって廃（　）され、以後利用できない。 止 棄 材 車 廃止 means formally ending a system. 廃棄 is disposal of goods.
家族全員の協（　）を得て計画を進めた。 力 会 調 同 協力を得る means securing cooperation. 協会 is an association.
今回初めて海外へ進（　）することになり、現地に支店を開く。 出 歩 展 行 進出 describes entry into a new market.
この工場で生（　）した製品は海外にも出荷される。 産 活 命 存 生産 is manufacture or production.
本日は臨（　）休業とさせていただきます。 時 場 海 床 臨時 means temporary or exceptional. 臨時休業 is an unscheduled closure.
この国では人口が急（　）に増えている。 速 行 病 用 急速に means rapidly. 急行 is an express service.
彼の演技は国内外で高く評（　）されている。 価 判 論 点 評価される means to be rated or appreciated.
相手の発言に反（　）し、自分の考えが正しい理由を述べた。 論 射 復 映 反論する means to counter an argument with reasons.
議長が会議の開（　）を宣言し、最初の議題に入った。 会 店 業 放 開会 is the opening of a meeting.
今回の調査は市民の意（　）を把握するのが目的だ。 識 外 味 地 意識 here means public attitudes and awareness.
社員の健（　）診断を毎年実施している。 康 全 在 闘 健康診断 is a medical check-up.
全員の賛（　）を得て議案は可決された。 成 美 歌 辞 賛成を得る means getting agreement.
雨が続いたので予定を一部変（　）することにした。 更 化 身 動 変更する takes an object when you change a plan.`.split('\n');
const misleading=[
  '根拠証拠理由原因訳権利基準','必要大切','名前友達父母','用事予定運転準備','番号答え','台所空港','確認調査','義務廃止承認','採用普及','制限導入','批判廃止','対象例外','調査確認','方法環境','締切規則','条件予算','規則義務条件基準資格制限','承認許可確認','連絡返信','方法対策手続き','支障負担','効果影響結果','意見提案批判判断評価解釈','近所住所','予算費用支払い現金','試合試験','午前午後','父母','今日明日昨日','授業教室学校','予定日程','環境自然地域','安全安心','準備用意','表情態度印象','仕事就職','飛行機空港港駅','計画目的予定','報告発表','大きい長い高い'
];
function similar(a,b){return a.w.includes(b.w)||b.w.includes(a.w)||misleading.some(g=>g.includes(a.w)&&g.includes(b.w));}
function vocabulary(i,f,add){
 const words=lex[i],counts=vocabCounts[i];
 let pos=f*[8,9,11,9][i];
 for(const [t,size] of counts.entries())for(let a=0;a<size;a++){
   if(t===2){
      const [passage,...data]=formations[3*f+a].split(' ');
      add('Vocabulary','Word formation',passage,'（　）に入る漢字はどれですか。',data.slice(0,4),data.slice(4).join(' '));continue;
   }
   const x=choose(words,pos++);
   let distract=[];
   for(let j=0;j<words.length && distract.length<3;j++){
      const y=choose(words,pos+f+t+7*j);
      if(![x,...distract].some(z=>similar(z,y)))distract.push(y);
   }
   let all=[x,...distract],title='【　】のことばは';
   const text=s=>x.s.replace('*',s);
   let note=x.w+'（'+x.k+'） means '+x.en+'.';
   if(t===0) {
      // Mix a near-miss with genuine readings of other same-level words.
      const a=x.k.replace(/[きがぐじしかくけこたちつてとでひびふぶべはわさせそすざぞごよゅょおねなえやぬまむらに]/,ch=>({
        き:'ぎ',が:'か',ぐ:'く',じ:'し',し:'じ',か:'が',く:'ぐ',け:'げ',こ:'ご',た:'だ',ち:'じ',つ:'ず',て:'で',と:'ど',で:'て',ひ:'び',び:'ひ',ふ:'ぶ',ぶ:'ふ',べ:'へ',は:'ば',わ:'ば',さ:'ざ',せ:'ぜ',そ:'ぞ',す:'ず',ざ:'さ',ぞ:'そ',ご:'こ',よ:'ゆ',ゅ:'ょ',ょ:'ゅ',お:'う',ね:'め',な:'ま',え:'い',や:'ゆ',ぬ:'む',ま:'な',む:'ぬ',ら:'り',に:'み'
      }[ch]));
      const opts=[...new Set([x.k,a,...distract.map(w=>w.k)])].slice(0,4);
      add('Vocabulary','Kanji reading',text('【'+x.w+'】'),title+'どうよみますか。',opts,note);
   }else if(t===1)add('Vocabulary','Spelling',text('【'+x.k+'】'),title+'どう書きますか。',all.map(w=>w.w),note);
   else if(t===3)add('Vocabulary','Word in context',text('（　）'),'（　）に入ることばはどれですか。',all.map(w=>w.w),note+' The completed sentence is '+text(x.w));
   else if(t===4)add('Vocabulary','Paraphrase',text('【'+x.w+'】'),'【　】といちばん近い意味はどれですか。',all.map(w=>w.p),note+' Here it corresponds to '+x.p+'。');
   else add('Vocabulary','Usage',x.w,'このことばの使い方として、最もよいものはどれですか。',all.map(w=>w.s.replace('*','【'+x.w+'】')),note+' The alternatives describe '+distract.map(w=>w.w).join('、')+' respectively in their original contexts.');
 }
}
// Sentence grammar. Five distinct contexts per target. Each line has one keyed
// answer followed by three contrast forms and an English explanation.
const grammarSets=[
`きのうは[学校/図書館/駅/町/デパート]（　）行きました。 へ を で が A motion verb takes へ or に to mark a destination.
[パン/りんご/魚/ごはん/バナナ]（　）食べます。 を へ で に 食べる marks the food being eaten with を.
[電車/自転車/車/バス/タクシー]（　）学校まで行きます。 で を が の The means of transport is marked with で.
[父/母/弟/兄/姉]（　）いっしょに写真をとりました。 と の を で と marks the companion in といっしょに.
今、[公園/駅/店/学校/教室]にだれ（　）いません。 も で が を だれも followed by a negative means nobody.
この[店/銀行/学校/本屋/花屋]はきのう（　）ずっと休みです。 から の に を The present state began yesterday. から marks its starting point.
[店/駅/銀行/ホテル/学校]の前に車が（　）。 あります います します ねます A car is inanimate, so use あります to say it is there.
[かばん/本/ぼうし/シャツ/くつ]を（　）ください。 見せて 見せた 見せる 見せている A simple request needs the て form before ください.
先週の[月/火/水/木/金]よう日はとても（　）です。 あつかった あついでした あつく あつくて The affirmative past of an い adjective replaces い with かった.
家を出る（　）、[水を飲みます/ドアを見ます/手を洗います/朝ごはんを食べます/テレビを消します]。 前に 後で の前に を前に Use the dictionary form before 前に. 後で would need 出た.
[お茶/コーヒー/水/ジュース/牛乳]を飲み（　）です。 たい に て たくて The verb stem plus たい expresses a wish. たくて needs a following clause.
[りんご/みかん/バナナ/たまご/パン]が一つ（　）ありません。 しか に の を しか combines with a negative to focus on a small quantity.
[火/木/水/金/土]よう日は、いつも朝九時（　）おきます。 に へ を の A specific time of waking is marked with に.
すみません、[これは/あの本は/このかばんは/その車は/このペンは]だれ（　）ですか。 の が を で の can stand alone to mean whose one it is.
この町は[春/夏/冬/秋/夜]も（　）町です。 しずかな しずかの しずかに しずかで A な adjective takes な directly before a noun.`,
`[お酒を飲んだら/熱が出たら/事故にあったら/大雨が降ったら/かぜをひいたら]、運転（　）ほうがいいですよ。 しない しなく しないで しません For advice against an action use ないほうがいい.
これまでに一度だけ[北海道/京都/九州/沖縄/大阪]へ（　）ことがあります。 行った 行くの 行き 行って A past plain verb before ことがあります reports experience.
あしたまでに[宿題/仕事/掃除/計算/準備]を（　）なりません。 しなければ しなくても しないで したら Verb negative stem plus なければなりません expresses an obligation.
[父/母/弟/兄/姉]は私のために料理を作って（　）。 くれた あげた みせたい ありました The giver is the subject and I benefit. Use てくれる.
[父/母/弟/兄/姉]に頼んで、私の代わりに日本語の手紙を読んで（　）。 もらいました くれました あります しまいます The person marked by に does the reading for me in てもらう.
[駅/京都/お店/ホテル/学校]に着い（　）、電話してください。 たら つつ つもり ば 着いたら gives the condition for a future request.
[バス/電車/飛行機/船/タクシー]に乗るとき、かばんを（　）しまいました。 忘れて 忘れる 忘れた 忘れず The て form plus しまう conveys a regrettable outcome.
[お皿/コップ/はし/いす/ノート]を使ったら、元の場所に戻す（　）してください。 ように ことにし はずで あいだに ようにしてください asks the listener to make sure to do something.
[来週/今月/来年/来月/春休み]から毎日日本語を勉強する（　）にしました。 こと つもり はず ところ Dictionary form plus ことにする expresses a decision.
[ピアノ/ギター/歌/英語/日本語]の練習をし（　）、休むのを忘れてはいけません。 ていても ように ていくの たがって Even while practising, do not forget to rest. ていても combines an ongoing action with concession.
[駅/大学/コンビニ/スーパー/薬局]への道が分からない（　）、教えていただけませんか。 のですが ならば にしますが みたいに のですが softly introduces the reason for a request.
弟は[先生/母/父/祖母/祖父]に名前を（　）、返事をして立ち上がった。 呼ばれて 呼びたいと 呼べると 呼ぶよう Here the brother receives the action of being called. Use the passive.
[妹/弟/娘/息子/子ども]はまだ小さいので、一人で出かけ（　）ください。 させないで させなくて させるのを させられた The person in charge is asked not to let the child go out. Use negative causative plus でください.
[昼休み/授業/練習/試合/食事]が終わった（　）、少し話しませんか。 あとで まえに ながら までに A completed plain verb naturally precedes あとで to sequence events.
[新しい字/この漢字/外国のことば/英語の歌/人の名前]を忘れない（　）、毎日ノートを見ています。 ように ことに はずに ところに ように marks an aim phrased as a negative outcome to avoid.
この[ケーキ/パン/スープ/魚/お菓子]はおいし（　）ですね。一つください。 そう よう らしい みたい Attach そう to the adjective stem to judge from appearance.
[走り/食べ/歩き/笑い/話し]（　）て、疲れました。 すぎ すぎる すぎた すぎない The stem plus すぎる marks excess. Use すぎて to lead into its consequence.
[窓/戸/ドア/門/店の入口]が風で急に（　）。 開きました 開けました 開けています 開ける The subject opens on its own in this past event, requiring intransitive 開く.`,
`[東京/大阪/仙台/札幌/名古屋]に来て（　）、一度も帰省していない。 以来 直後に までに ばかり て以来 marks the starting point for a state that has continued ever since.
こんなに[練習した/勉強した/早く出た/よく調べた/気をつけた]（　）、うまくいかなかったのが悔しい。 のに わけで ことから ように The effort and disappointing outcome contrast, so use のに.
[天気/道路の状況/人数/予算/出発時間]（　）、行き先を変えるかもしれません。 によっては についての にとっての としての によっては presents the circumstances that could change a plan.
[仕事/勉強/子育て/介護/練習]が忙しくて、旅行（　）ではない。 どころ わけ こと つもり どころではない rules out an activity when circumstances make it unrealistic.
[人気がある/高い/有名だ/新しい/値段が安い]からといって、必ずしも良い（　）。 とは限らない に決まっていた わけがある ばかりだ 必ずしも～とは限らない qualifies a generalisation.
[電車に乗る/朝起きる/帰宅する/外出する/食事をする]（　）に、このアプリで時間を記録しています。 たび はず ついでの ことが The dictionary form plus たびに means on every occasion.
この[車/機械/道具/パソコン/カメラ]は、使え（　）使うほど好きになる。 ば て たら ながら A conditional verb followed by its dictionary form and ほど means the more, the more.
[学校/職場/会社/隣の家/近所]の人に会ったら、あいさつする（　）している。 ように ことが ための ところを ようにしている describes an ongoing conscious effort.
[会社/家族/団体/学校/地域]を代表する者（　）、皆様にお礼を申し上げます。 として について に比べて に対する として gives the role in which the person speaks.
[けが/大雨/事故/停電/故障]の（　）で、予定が台無しになった。 せい おかげ とおり かわり せいで assigns blame for an unwelcome result. The tone here is plainly negative.
[日本にいる/若い/体が元気な/時間がある/明るい]（　）に、ぜひあの山に登っておきたい。 うち はず ほど わけ うちに signals a limited window before circumstances change.
[姉/弟/友人/先輩/同僚]に頼まれたので、断る（　）にはいかなかった。 わけ もの ほど ことが わけにはいかない conveys a social or moral constraint.
[家賃/電気代/食費/交通費/材料費]が去年（　）比べて三割も増えた。 に の で として に比べて marks the comparison baseline.
[担当者/受付/先輩/事務所/先生]に問い合わせた（　）、すでに申し込みは終わっていた。 ところ ために ばかりで かわりに A past verb plus ところ can introduce a discovery made by taking an action.
[駅/学校/工場/空港/図書館]は広いので、案内がないと迷って（　）そうだ。 しまい しまう しまった しまって The verb stem before そうだ predicts an unwanted result from current conditions.
[家/仕事/健康/子ども/生活]のことが心配で（　）、夜も眠れない。 たまらず いけるほど はならず まもなく 心配でたまらない conveys overwhelming worry. The connective is たまらず.
[事故/病気/台風/急用/けが]で行けない（　）、すぐに連絡してください。 場合は おかげで ことから ばかりに 場合は introduces a specific contingency for an instruction.
[試合/実験/発表/テスト/演奏]は失敗したが、できる（　）のことはした。 だけ ごと しか たび できるだけのこと means everything one could do.
[先生/社長/課長/校長/部長]がおっしゃった（　）に、手順を変えてみました。 とおり きり ため ほう A past verb plus とおりに means following exactly what was said.`,
`[長い交渉/数回の話し合い/二日間の協議/慎重な検討/何度もの議論]の（　）、ようやく合意に達した。 末 以上 一方 上での Noun の末 introduces a result after a process, often a lengthy one.
[天候/応募者数/予算/準備の進み具合/会場の都合]（　）では、計画の変更もあり得る。 次第 以来 の反面 に応じて Noun plus 次第では makes the outcome depend on a factor.
[準備が整い/結果が分かり/書類が届き/確認が取れ/手続きが済み]（　）、直ちにご連絡いたします。 次第 つつ ばかりに きり A verb stem plus 次第 promises action as soon as a prerequisite is met.
[契約した/責任者を引き受けた/参加すると約束した/自ら立候補した/全員の前で宣言した]（　）、最後まで責任を持つべきだ。 以上 どころか ことなく 次第で Plain past plus 以上 introduces an obligation arising from a commitment.
[経験/性別/年齢/国籍/学歴]の違い（　）かかわらず、誰でも応募できる。 に で を が にかかわらず sets a condition aside as irrelevant.
このままでは[大きな事故/深刻な不況/混乱/環境破壊/経営の悪化]を招き（　）。 かねない ようがない きれた にすぎない The stem plus かねない warns that something undesirable could happen.
[本人/担当者/責任者/当事者/専門家]に確認しない（　）、断定はできない。 ことには ものながら のみならず ことになると Negative plain form plus ことには with a negative conclusion states an essential prerequisite.
[価格/見た目/品質/性能/内容]はともかく（　）、手に入りにくいのが難点だ。 として に応じて を問わず に限って はともかくとして temporarily sets one issue aside to discuss another.
[地域/収入/経験/希望/能力]に（　）、支援の内容を調整する必要がある。 応じて 反する 応える 沿っての に応じて governs how support should vary with circumstances.
[大雨/猛暑/不況/資金不足/人手不足]にも（　）、行事は予定どおり行われた。 かかわらず かかわる 限った ほかなく にもかかわらず introduces a result contrary to expectation.
[店長/課長/代表/委員長/議長]に就任する（　）、一言ご挨拶申し上げます。 にあたり に限った につれて にすぎず Formal にあたり introduces an important occasion for a greeting.
[物価の上昇/人口の減少/働き方の変化/工場の移転/制度の改正]に（　）、生活にも変化が生じた。 伴い 通じた 先立つ 至った に伴い connects change in one area with accompanying change in another.
[技術/知識/経験/資金/情報]を十分に持ってい（　）、それを生かせずにいる。 ながらも た末に ようにも るくらいの The stem plus ながらも marks contrast despite having the resource.
[店/図書館/会社/区役所/事務所]に問い合わせ（　）にも、電話番号が分からない。 よう たく ている ず Volitional plus にも with a barrier means being unable even to try.
[地元の人/若い世代/研究者/観光客/専門家]のみ（　）、幅広い層から支持を集めた。 ならず なくても せず ではあれ のみならず expands support beyond the group mentioned first.
[家賃/原料費/人件費/光熱費/輸送費]の上昇を（　）、価格を改定せざるを得なかった。 受け 問わず 見たくて かかわらず を受け introduces the development prompting a response.
[仕事/留学/転職/結婚/引っ越し]を（　）に、生活習慣が変わった。 きっかけ もとづく 次第 反面 をきっかけに presents the trigger for a change.
[古い工場/空き家/木造の店/小さな映画館/昔ながらの店]は、町から少しずつ姿を消し（　）ある。 つつ てこそ がち 抜いた The stem plus つつある describes a change in progress.`
].map(data=>data.split('\n'));
// Four movable pieces enclosed by two fixed ends. Keep noun + particle links
// unambiguous. The star position varies by form.
const orders=[
`この|[白い/黒い/赤い/青い/大きい]|かばん|は|だれの|ですか。
ここは|[日本/中国/アメリカ/イギリス/フランス]|から|来た|人の|へやです。
あれは|[父/母/兄/姉/友達]|から|もらった|白い|ぼうしです。
きのうは|[朝/午前九時/昼/二時/夕方]|から|雨|が|ふりました。
わたしの家は|[駅/学校/病院/図書館/川]|の|すぐ|前に|あります。`,
`わたしは|[着物/この服/白いくつ/赤いシャツ/青いズボン]|を|買う|つもり|です。
この町には|[海/山/川/町全体/島]|が|見える|公園|があります。
[姉/弟/兄/妹/友達]は|新しい|言葉|を|覚えるのが|上手です。
来年は|[京都/大阪/神戸/奈良/横浜]|に|行って|みたいと|思っています。
まだ|[部屋/お風呂/台所/教室/車]|の|掃除を|して|いません。
あの人は|[先生/部長/父/社長/祖父]|が|話して|いた|方です。`,
`この[仕事/計画/活動/調査/研究]は|一人|で|できる|ような|ものではない。
[経験/収入/年齢/目的/能力]に|よって|必要|な|ものが|変わります。
[学校/会社/工場/病院/大学]で|働く|こと|に|なった|理由を教えてください。
[店/図書館/工場/役所/レストラン]が|開く|まで|待つ|しか|なかった。
もう少し|[早く/丁寧に/大きな声で/詳しく/ゆっくり]|話して|くれる|と|助かります。
[姉/友人/彼/彼女/同僚]が|来られ|なく|なった|と|聞きました。`,
`[交渉/協議/議論/検討/調査]を|重ねた|末|に|ようやく|結論が出た。
[実績/費用/安全性/品質/収入]を|考慮|に|入れた|上で|判断するべきだ。
[地域/状況/天候/時期/条件]に|よって|は|中止せざる|を|得ないこともある。
この[計画/事業/試み/調査/研究]は|住民|の|協力|なしには|実現できなかった。
[住民/利用者/社員/専門家/顧客]の|意見|を|踏まえて|こそ|有効な対策が立てられる。
[効率/売上/利益/生産性/収益]を|重視する|あまり|安全|を|軽視してはならない。`
].map(d=>d.split('\n'));
const texts=[
[
`わたしは きのう、友だち［と］山へ 行きました。朝は いい 天気でした。［でも］、昼から 雨が ふりました。山の 上には 行きませんでした。山の 下で うどんを ［食べて］、うちへ 帰りました。来月 また 山へ［行きたい］です。
を に で と joins a companion to the action.
それから では だから The weather turns bad, reversing the morning's promise.
食べた 食べる 食べます Link the meal and return with the て form.
行きたかった 行って 行かないでした A wish for next month takes the present たい form.`,
`うちには 犬が 一ぴき［います］。名前は くろです。くろは 毎朝、わたし［より］早く おきます。わたしは くろと 公園を さんぽします。うちに［帰って］から、朝ごはんを 食べます。あしたも くろと［歩きます］。
あります します です Use いる for the existence of a dog.
から へ の より supplies the comparison point for earlier.
帰る 帰った 帰ります The action completed before breakfast takes てから.
歩いた 歩きました 歩いて 明日 calls for the nonpast.`,
`今日は 母の たんじょう日です。きのう、わたしは 花を［買いました］。白い 花は 高かったです。［だから］、安い 赤い 花に しました。今朝、母に その 花［を］あげました。母は「とても［きれい］ですね」と 言いました。
買いましょう 買いません 買います 昨日 and the gift already given require a completed purchase.
でも それに それでは The cost explains the choice of cheaper flowers.
で が から The flowers are the object of あげる.
きれいな きれいに きれいで With です, use きれい without attributive な.`,
`わたしの 町の 図書館は 駅の となり［に］あります。日よう日は 休みです。［ですから］、わたしは 土よう日に 行きます。本を 三さつ［借りて］、うちで 読みます。今 読んでいるのは 料理［の］本です。
が で を A location with ある takes に.
ところが しかし それとも Saturday is chosen because the library closes on Sunday.
借りた 借りる 借りません て links borrowing to reading.
を は で 料理の modifies 本 as its subject matter.`,
`わたしは 毎日 バスで 学校へ 行きます。バスに 乗る［前に］、駅で 新聞を 買います。［その］新聞を バスの 中で 読みます。バスは 三十分［ぐらい］で 学校に 着きます。きょうは いつもより 五分［おそかった］です。
あとで の前に あとに The dictionary form permits 前に. After would require 乗った.
どの だれの なんの その points back to the specific newspaper just mentioned.
から を だけに ぐらい expresses an approximate duration.
おそく おそいでした おそくて The bus has already arrived and the past form of 遅い is 遅かった.`],
[
`先月、初めて一人で旅行をしました。行く［前に］、泊まるホテルを予約しました。駅から近い［はず］でしたが、十分歩いても見つかりませんでした。そこで店の人に道を教えて［もらいました］。駅の出口をまちがえた［のです］。
あとで ながら によって The reservation happened before departure, with the dictionary form.
ほう ため うち The distance was expected to be short. はず expresses that expectation.
くれました あげました しまいます The shopkeeper marked with に helps the traveller.
からなら ところを だけで のです supplies the explanation for the difficulty.`,
`来月、日本語でスピーチをする［ことに］なりました。人の前で話すのは苦手です。［それで］、毎晩、家族に聞いてもらっています。ゆっくり話す［ように］していますが、まだ早すぎるそうです。もっと練習し［なければ］なりません。
ためで あいだが ところを ことになりました reports an arrangement.
ところが それとも それにしても The difficulty motivates asking the family to listen.
そうで はずに うちを ようにしている means making a deliberate effort.
たほうが てから ておいて なければなりません indicates necessity.`,
`わたしの町では、春になる［と］花がたくさん咲きます。去年は忙しくて、一度も花を見に行け［ませんでした］。今年は、花が咲いたらすぐに友達を［誘って］、公園に行こうと思います。今からその日［が］楽しみです。
までを のにしか あいだを と expresses a regular seasonal consequence.
ます ました ましょう 一度も with a missed opportunity last year requires past negative.
誘うためを 誘ったの 誘わなく The て form links the invitation with going to the park.
を に で The day anticipated is marked with が before 楽しみです.`,
`兄が使っていた自転車を［もらいました］。古いですが、まだ十分乗れます。今までは駅まで歩いて二十分もかかりました。［でも］、自転車なら五分で着きます。雨が［降らなければ］、明日から自転車で駅に［行くつもり］です。
くれました なさい あげて In the narrator's account, receiving the bicycle takes もらいました.
だから それとも つまり The new shorter commute contrasts with the old one.
降らないに 降るように 降らなかったのに なければ sets the condition of no rain.
行きつもり 行こうつもり 行ってつもり つもり follows the dictionary form for a plan.`,
`日曜日、妹とケーキを作りました。作り方は本に書いて［ありました］。そのとおりに作った［つもり］でしたが、ケーキがふくらみませんでした。よく見ると、卵を入れるのを忘れて［いました］。今度は材料をよく確かめて［から］作ります。
しました ください なります てある describes instructions written in advance.
そう べき かぎり つもりでした describes what the writer believed had been done.
おきたい みます くれました 忘れていました reports the prior omission discovered later.
までを まえに ときに てから puts checking ingredients before preparing the cake.`],
[
`通勤時間を短くしたくて、会社の近くに引っ越した。ところが、自由な時間が増えた［はず］なのに、以前より本を読まなくなった。よく考えてみると、電車に乗っている間は読書に集中できていた［のだ］。家ではついほかのことを始めてしまう。［そこで］、朝、近くの喫茶店で本を読むことにした。最近は店に入る［たびに］、店主がおすすめの本を教えてくれる。
おそれ べきで ついで The shorter commute leads to a reasonable expectation, followed by なのに.
ことを ものの ために のだ explains why reading decreased.
するとして ところで それとも The writer introduces a solution to the problem.
たびの ついでの うちを たびに means on each visit.`,
`毎週日曜日に商店街の掃除を手伝っている。参加したのは、近所の人に誘われた［からだ］。初めのうちは朝早く起きるのがつらかった。［ところが］、三か月も続けると、一緒に掃除をする人と話せるのが楽しみになった。いまでは掃除が終わった［あとも］、みんなでお茶を飲む。ごみを減らす［だけでなく］、人と知り合う機会にもなっている。
以来だ 一方だ ようにする のは～からだ explains the reason for joining.
そのため そのうえ あるいは The attitude reverses despite the early difficulty.
うちから まえまで ながら The social time continues beyond the end of cleaning.
に対して のくせを についても だけでなく pairs with も to add a second benefit.`,
`近所に野菜の無人販売所ができた。自分で品物を選び、お金を箱に入れる［仕組み］だ。初めて利用した日は小銭がなく、買うのをあきらめる［しかなかった］。そこで、次に行くときは百円玉を持っていく［ようにした］。店の人に会うことはない［ものの］、袋に入った手書きの料理の説明から、人の温かさが伝わってくる。
動機 証拠 権利 The writer describes how the unmanned shop operates.
にしなかった ほかならなかった しだいだった しかない means having no other choice.
うちにいた わけではなかった にもよった ようにした describes a deliberate adjustment.
のであるほか というからには ことによる Although there is no face-to-face contact, warmth still comes through.
`.trim(),
`初めての海外出張で、言葉がうまく通じず困った。文法を間違えない［ように］気をつけるあまり、話し始めるまでに時間がかかったのだ。［一方］、同行した先輩は、知らない単語があると、簡単な言葉で説明していた。正しい文を作ることはもちろん大事だ。［しかし］、それに時間をかけすぎては話が進まない。それ［以来］、まず伝えることを意識している。
ほどが ままを ところに The aim is to avoid errors, so use negative plain form plus ように.
したがって それとも つまりほど The senior colleague offers a contrasting example.
なぜなら あるいは つまり The writer limits the preceding claim by pointing to a drawback.
ばかり どころ たび それ以来 means since that experience.`,
`買い物のたびに袋を買わなくても［すむように］、布の袋をかばんに入れている。それでも、荷物が多い日は一枚では［足りない］ことがある。そんな日は段ボール箱をもらっていた。［ところが］、最近は店に置いていない。そこで、小さくたためる袋をもう一枚持ち歩くことに［した］。
あるために しまわず すんだのに なくても済む means managing without having to do something.
足りずに 足りなくて 足りなければ One bag can be insufficient, so use 足りない before こと.
つまり そのため それに加えれば The new problem is that boxes have stopped being available.
しての できた させるのだ ことにした marks a decision made by the writer.`],
[
`近年、商店街の空き店舗を短期間だけ貸し出す試みが広がりつつある。出店にかかる初期費用を抑えられる［反面］、営業できる日が限られるという弱点もある。［そこで］、ある町では出店者同士が同じ店舗を曜日ごとに使い分ける方式を取り入れた。客にとっては、曜日によって違う店を訪れる楽しみが生まれた［わけだ］。［もっとも］、扱う商品によっては、毎週の搬入が負担になるため、誰にでも向いているとは言えない。
あまり あげく 以上 The advantage and drawback are two sides of the same arrangement.
ところが いわば その一方では The arrangement is introduced as a response to limited business days.
のみならず ものなら ばかりに わけだ draws out what follows from the arrangement.
つまり したがって たとえば もっとも introduces a qualification to the positive assessment.`,
`会議の記録は詳しければ詳しい［ほど］役に立つと思われがちだ。［だが］、全員の発言をそのまま並べた記録から、決定事項を探し出すのは意外に難しい。記録を残す［にあたっては］、後から読む人が何を知りたいかを考える必要がある。決定事項と担当者を冒頭に示し、議論の過程は別にまとめておく。こうして［こそ］、記録は次の行動の手がかりになるのである。
だけに さえ 以上 ば～ほど gives a proportional relationship.
したがって そうして それゆえ The next sentence challenges the assumption about detail.
につれての をもとに に代わって にあたっては introduces what to consider when doing a task.
ほどに までが すらも こうしてこそ emphasises the condition under which a record becomes useful.`,
`川沿いの遊歩道には、以前、注意書きの看板がいくつも並んでいた。事故を防ごう［として］設置されたものだが、数が多すぎて、かえって大切な警告が目につかなかった。市は利用者の声を［踏まえ］、看板を半分に減らし、危険な場所に集中させた。［その結果］、注意書きを読む人が増えたという。情報は量を増やせば伝わる［というものではない］。
としたのを に応じて ばかりで Volitional plus として gives the aim behind installation.
問わず 反しての 限りで 声を踏まえ means taking users’ comments into account.
とはいえ その一方 あるいは The increase in readers is presented as an outcome of the change.
に相違ない に決まっている ほかはない The conclusion rejects a simple equation between quantity and communication.`,
`若い職員に仕事を教える際、手順だけを示しても、状況が変われば応用が［利かない］。なぜその順序で行うのかを説明して［初めて］、何を変えてよく、何を守るべきかが分かる。説明には時間がかかる。［それでも］、その時間を惜しんでいては、似た質問に何度も答えることに［なりかねない］。遠回りに見える説明が、結局は時間の節約につながるのである。
行かない 出ない 尽きない 応用が利く means being adaptable to other uses or circumstances.
一応 ついに せめて て初めて identifies an essential prerequisite for understanding.
それゆえ なぜなら 要するに The writer acknowledges the cost but warns against skipping explanation.
なりきれない なろうとしない なったに違いない かねない marks the risk of an undesirable outcome.
`.trim(),
`市が古い倉庫を図書館に改修するに［際し］、住民からは保存を望む声と建て替えを求める声の両方が寄せられた。検討を重ねた［末］、外壁を残し、内部を一新する案が採用された。［ただし］、外観を残すこと自体が目的になってはならない。訪れた人が、かつてこの町で何が生産され、どのように運ばれたかを知ることができて［こそ］、建物を残す意味がある。
反し 伴う 限る に際し is a formal way of marking an occasion.
直前 最中 途中 The decision came after repeated deliberation. Use Ｖた末.
そのため つまり たとえば ただし signals the condition the writer adds to the decision.
まで すら でも てこそ emphasises that learning the history gives preservation its meaning.`]
];
function grammar(i,f,add){
 const fill=s=>s.replace(/\[(.+?)\]/g,(_,items)=>select(items,f));
 const orderCount=[3,4,5,5][i],clozeCount=lengths[i][1]-4-orderCount;
 for(let j=0;j<clozeCount;j++){
    const [passage,...r]=fill(choose(grammarSets[i],f*3+j)).split(' ');
    add('Grammar','Grammar in context',passage,'（　）に入るものはどれですか。',r.slice(0,4),r.slice(4).join(' '));
 }
 for(let j=0;j<orderCount;j++){
    const parts=fill(choose(orders[i],f+j)).split('|');
    const star=j%4;
    const gaps=[1,2,3,4].map((a,k)=>k===star?' ★ ':' ＿ ').join('');
    const answers=parts.slice(1,5);
    const key=answers.splice(star,1)[0];answers.unshift(key);
    add('Grammar','Sentence composition',parts[0]+gaps+parts[5],'四つをならべると、★に入るものはどれですか。',answers,'Reconstruct the sentence in this order. '+parts.join('')+' The starred slot is number '+(star+1)+'.');
 }
 const [raw,...items]=texts[i][f].split('\n');
 const keys=[];
 const body=raw.replace(/［(.+?)］/g,(_,x)=>'（'+keys.push(x)+'）');
 assert.equal(keys.length,4);assert.equal(items.length,4);
 items.forEach((s,j)=>{
    const r=s.split(' ');
    add('Grammar','Text grammar',body,'（'+(j+1)+'）に入るものはどれですか。',[keys[j],...r.slice(0,3)],r.slice(3).join(' '));
 });
}
// Reading texts are original. Within multi-question sets the display repeats
// the whole passage so that a learner may look back while answering.
const shorts=[
`山田さんへ。あしたは朝九時に駅で会いましょう。学校の前ではありません。お昼のパンはわたしが買います。お茶だけ持ってきてください。 山田さんは何を持って行きますか。 お茶 パン お茶とパン 何も持っていかない The writer will buy the bread and asks Yamada to bring only tea.
この店は朝八時から夜七時までです。日よう日だけは朝十時に開きます。火よう日は休みです。 日よう日の朝、何時から買い物ができますか。 十時 八時 七時 休みでできない Sunday is the exception, with a ten o’clock opening.
弟はコーヒーを飲みません。父も飲みません。母とわたしは毎朝飲みますが、今日は母が旅行に行って、わたしだけが飲みました。 今朝、家でだれがコーヒーを飲みましたか。 わたしだけ わたしと母 父と弟 母だけ 母 is away today, so only the writer drank it at home.
きのうは月よう日でした。わたしはきのう、学校で本を借りました。本はあした返します。 あしたは何よう日ですか。 水よう日 月よう日 火よう日 木よう日 Monday was yesterday, so tomorrow is Wednesday.
まりさん、赤いかばんはわたしのです。青いのは兄のです。わたしのかばんだけ、へやに持ってきてください。ゆき まりさんはどのかばんを持っていきますか。 赤いかばん 青いかばん 二つのかばん 兄のかばん Yuki wants her own bag, identified as red.
学校へ行くときは、家から駅まで十分歩いて、それから電車に十五分乗ります。駅の前に学校があります。 家から駅までどうやって行きますか。 歩いて 電車で バスで 車で The first leg is a ten-minute walk before the train journey.
りんさんへ。今日はテニスをしません。雨ですから、うちで映画を見ます。三時に来てください。あき りんさんはどこへ行きますか。 あきさんの家 映画館 テニスをする所 学校 The invitation is to watch a film at Aki’s home.
月よう日から金よう日まで、一日二時間日本語を勉強します。土よう日は一時間だけです。日よう日は勉強しません。 土よう日と日よう日で何時間ですか。 一時間 二時間 三時間 四時間 Saturday contributes an hour and Sunday none.
公園の入口に大きな木があります。その右に白いいすがあります。いすの下に小さいねこがいます。 ねこはどこですか。 いすの下 木の上 いすの左 公園の外 The last sentence puts the cat under the chair.
よしさん。わたしは八時のバスに乗れませんでした。つぎのバスで行きます。九時に着きます。先に朝ごはんを食べてください。たけし よしさんは九時までに何をしますか。 朝ごはんを食べる バスに乗る たけしさんを起こす バスを運転する Takeshi asks Yoshi to eat before he arrives.
うちには大きい犬が一ぴき、小さい犬が二ひきいます。ねこはいません。先月まで鳥もいましたが、今は兄の家にいます。 今、うちにいるどうぶつは何びきですか。 三びき 一ぴき 二ひき 四ひき Only the three dogs are there now.
今日の昼ごはんは、パンと魚でした。パンはおいしかったですが、魚はつめたくておいしくありませんでした。 どうでしたか。 パンだけおいしかった 魚だけおいしかった どちらもおいしかった どちらもおいしくなかった The contrast marker が separates a positive and a negative opinion.
川の前にある白い家がわたしの家です。きのう、家の前に赤い花を、家のうしろに白い花をうえました。 白い花はどこにありますか。 家のうしろ 家の前 川の中 家の中 The white flowers went behind the house.
今朝は六時に目がさめました。まだねむかったので、もう一時間ねました。それからすぐにシャワーをあびました。 シャワーをあびたのは何時ごろですか。 七時 六時 八時 五時 One more hour of sleep after six makes it about seven.
ちちの日に、姉は父にぼうしをあげました。わたしは父にくつをあげました。母には先月、花をあげました。 わたしが父にあげた物は何ですか。 くつ ぼうし 花 シャツ The writer gave shoes, while the older sister gave a hat.`,
`鈴木さん、会議の部屋が変わりました。二階は窓を直しているので、三階の一番奥の部屋に来てください。時間は前にお知らせしたとおりです。 何が変わりましたか。 会議をする場所 会議を始める時間 会議の日 会議の長さ Only the location changed. Time stayed as announced.
この図書館の本は二週間借りられます。次に借りる人がいなければ、返す日までに電話すると、もう一週間借りられます。 もう一週間借りるには何が必要ですか。 予約がなく、返す日までに電話する 予約があっても今週電話する 返す日を過ぎてから電話する 必ず図書館に持っていく Both the absence of a reservation and timely contact are required.
天気がよかったら庭で昼ご飯を食べるつもりでした。でも、風が強くて皿まで飛んでしまいそうだったので、部屋に入りました。雨は夜まで降りませんでした。 どうして部屋に入りましたか。 風が強かったから 雨が降っていたから 皿が割れたから もう夜になったから Strong wind forced the change despite no rain.
日曜日の料理教室は、材料はこちらで用意します。エプロンを持ってきてください。持っていない人には貸しますが、今日中にメールで知らせてください。 エプロンを借りたい人はどうしますか。 今日メールを送る 日曜日に材料を買う 明日電話する 日曜日に自分で買う The request for an apron must be emailed today.
友達の家へ行く途中でかさを買った。着いたとき、友達はびっくりした。先週わたしが忘れていったかさを玄関に置いてくれていたのだ。 友達はなぜびっくりしましたか。 前のかさがあるのに新しい物を買ってきたから かさを二本忘れたから 友達のかさを持ってきたから 雨なのにかさを持っていなかったから The old umbrella was waiting in the entrance, making the new one surprising.
この駐車場は買い物をした人なら一時間まで無料です。千円以上買った人はさらに一時間無料になります。あとの時間は三十分ごとに百円です。 二千円買って二時間半とめた人はいくら払いますか。 百円 二百円 三百円 無料です Spending at least 1,000 yen grants two free hours. The extra half hour costs 100 yen.
あしたは遠足です。晴れたら駅に、雨だったら学校に集まってください。どちらの場合も、お弁当を忘れないでください。学校からもバスで出かけます。 雨の日はどうしますか。 お弁当を持って学校に行く お弁当を持って駅に行く 学校で勉強する 家で待つ The meeting place changes with rain, but lunch is needed either way.
駅前に大きい店ができてから、家の近くの小さい店によく行くようになった。大きい店はにぎやかすぎて、ゆっくり品物を選べないからだ。 この人はどうして小さい店に行きますか。 落ち着いて買い物ができるから 駅に近いから 物が多いから 新しくできたから The writer values being able to choose things calmly.
日本語の歌の会からのお知らせ。今月は最後の土曜日ではなく、その前の土曜日に集まります。時間と場所はいつもと同じです。初めての方もどうぞ。 今月はいつ集まりますか。 最後から二番目の土曜日 最後の土曜日 最初の日曜日 最後の日曜日 The meeting moves one week earlier than the last Saturday.
きのう妹は私より早く家を出ましたが、私のほうが早く学校に着きました。妹は途中で宿題を忘れたことに気がついて、家に取りに戻ったそうです。 妹はどうして遅く着きましたか。 宿題を家に取りに帰ったから 家を出るのが遅かったから 学校で宿題をしたから 道をまちがえたから The return trip for homework explains why the earlier departure did not help.
学生のみなさんへ。食堂は工事のため今週いっぱい使えません。昼ご飯は一階の売店でも買えます。食べるときは二階の空いている教室を使ってください。 今週、学校ではどこで昼ご飯を食べられますか。 二階の空き教室 一階の売店 工事中の食堂 一階の職員室 The shop sells lunch, while the free classrooms are for eating.
田中先生はいつも少し早く教室に来る。学生が質問しやすいようにしているそうだ。授業のあとではすぐ次の教室に行かなければならないからだ。 田中先生はどうして早く来ますか。 学生の質問に答えるため 次の授業の本を読むため 他の先生に会うため 教室を掃除するため Arriving early gives students time to ask questions.
田中さん、先週貸していただいた本、金曜にお返しする約束でしたね。金曜は出張になったので、一日早くお持ちしてもいいですか。小川 小川さんはいつ本を返したいですか。 木曜日 金曜日 土曜日 日曜日 One day earlier than Friday means Thursday.
市民プールでは、大人も子どもも水泳帽を使ってください。眼鏡はプールの中で使えません。水泳用の眼鏡なら使えます。タオルは自分で用意してください。 プールで必ず使う物はどれですか。 水泳帽 ふつうの眼鏡 水泳用の眼鏡 時計 Everyone must wear a swimming cap. Goggles are optional.
父は駅へ行くたびにパンを買ってきてくれる。今朝も買うつもりだったそうだが、駅のパン屋が休みだったので、かわりに近くの店で果物を買ってきた。 今朝、父は何を買いましたか。 果物 パン パンと果物 何も買わなかった The bakery was closed, so fruit replaced bread.
映画館では、映画が始まってから十五分を過ぎると入れません。切符を持っていても同じです。遅れる人は始まる前に電話で次の回に変えてください。 二十分遅れそうな人はどうしますか。 上映前に電話して次の回に変える 遅れてから電話する 切符を見せて途中で入る 映画が終わるまで待って電話する The learner must apply the fifteen-minute limit and call before the film starts.
昨日から急に寒くなったので、秋に買った上着を出した。まだ大きいかなと思ったのに、着てみるともう小さかった。子どもは本当にすぐに大きくなる。 だれの上着ですか。 子どもの上着 父の上着 母の上着 店の人の上着 The final observation identifies the child as the person who outgrew the coat.
お知らせ。明日の朝八時から十時までは水道の工事があります。その間、水が出ません。必要な水は今夜のうちに用意しておいてください。電気は使えます。 今夜しておくことは何ですか。 水をためる 電気を消す 水道を直す 工事の所へ行く Water must be stored before the morning supply interruption.
レストランで働き始めたころは、お客さんの注文を聞くのがこわかった。今は問題なく聞けるが、料理について詳しく説明するのはまだ苦手だ。 この人は今、何が難しいですか。 料理の説明をすること 注文を聞くこと 店を見つけること 料理を運ぶこと 今 and まだ distinguish the remaining problem from earlier anxiety.
新しい自転車を買うつもりで店に行ったが、店の人に見てもらったら古い自転車も少し直せば使えるそうだ。そこで、今日はお金を払わずに自転車を店に置いてきた。 この人はどうすることにしましたか。 古い自転車を直してもらう 新しい自転車を買って帰る 自転車を家で直す 自転車を店に売る Leaving the bicycle after learning it can be fixed indicates a repair.`,
`新入社員の皆様へ。研修は昨年まで本社で行っていましたが、今年は各支店で動画を見ていただきます。動画は期間中なら何度でも見られます。ただし、最終日の午後に行う本社との意見交換だけは、全員同じ時刻に参加してください。 同じ時刻に行う必要があるのは何か。 意見交換 動画の初回視聴 本社への移動 動画の復習 だけ limits the shared appointment to the final discussion.
以前は、地図を見ながら目的地まで最短の道を歩くことばかり考えていた。最近はわざと一本手前で曲がってみる。そうして偶然見つけた店や公園のほうが、目的地よりも心に残ることが少なくない。 筆者は最近なぜ違う道を歩くのか。 思いがけない出会いを楽しめるから 地図が読めなくなったから 最短の道を探すため 目的地が決まっていないため Detours offer memorable discoveries the writer has come to value.
会員証をなくされた場合は、まず電話で利用停止をお申し込みください。再発行はご本人が身分証明書を持って窓口にお越しの場合に限ります。再発行前に元のカードが見つかった場合も、利用を再開するには同じ手続きが必要です。 会員証をなくしたら最初に何をするか。 電話で使えないようにする 新しいカードを郵送で頼む 窓口で会員をやめる 家族に再発行を頼む まず puts the phone request before visiting a counter.
父は失敗した料理ほど写真を撮る。上手に作れたときは同じ味をもう一度作れるが、失敗したものはどこを直したか忘れやすいという。写真の下には、次に減らすべき調味料の量などが書いてある。 写真を撮る目的は何か。 次に直す点を覚えておくため 同じ失敗を人に見せるため 成功した料理と値段を比べるため 毎日の食事量を調べるため The notes preserve specific changes for the next attempt.
帰りのバスが一日二本しかないため、午後の見学を最後まで続けると、駅で最終列車に間に合いません。お帰りに列車を利用する方は、三時の説明が終わったところで案内係に声をかけてください。 最終列車に乗る人はどうするか。 三時の説明後に係の人に伝える 見学が全部終わってから駅へ行く 午前中に駅でバスを予約する 最終列車で来る人を待つ People using the train must leave before the visit finishes.
母は旅行の前に現地の言葉で「ありがとう」と「おいしい」だけを覚えていく。もっと多くの言葉が話せたら便利だとは思う。それでも、食堂の人が急に笑顔になるのを見ると、この二つの力も小さくないと感じる。 筆者は何を感じているか。 少ない言葉でも相手に気持ちが伝わる 便利な言葉を覚える必要はない 食堂では母に代わって話したい 二つでは何も伝わらない The smile illustrates the social value of a small vocabulary.
市の運動教室について。申し込みは一人一教室までですが、受付終了時に空きのある教室については、すでに他の教室に申し込んだ方にも追加で申し込んでいただけます。空き状況は翌朝に発表します。 二つ目の教室に申し込めるのはどんな場合か。 最初の受付の後に空きがあった場合 同じ日に続けて申し込む場合 家族も会員の場合 受付の前に電話した場合 Extra enrolment depends on remaining places after registration closes.
友人に借りた本に、一枚の古い切符がはさんであった。返すときに落とし物だと思って渡すと、友人は、読み終わった場所を思い出すためにわざと残していると言う。私も次の旅からまねをしてみたい。 友人が切符を残した理由は何か。 読み終えた所の記憶を残すため 次の電車で使うため 本を返す日を知らせるため 筆者に駅を紹介するため The ticket is a deliberate memory cue rather than something lost.
展示作品の撮影は、赤い印の付いたものを除いて自由です。ただし、撮影した写真をインターネットで公開する場合には、作品の印に関係なく受付で許可を得てください。 印のない作品の写真をネットに載せたい。何が必要か。 受付の許可 赤い印をもらうこと 写真を印刷すること 何も必要ない Permission applies to publication even when taking the photograph is unrestricted.
朝の自習会は全員が同じことを勉強する集まりではない。何をするか宣言したあと、各自で好きなことをする。わざわざ集まるのは、一人だとつい机に向かうのを後回しにしてしまうからだ。 集まる一番の理由は何か。 勉強を始めるきっかけを作るため 全員で同じ課題を解くため 好きな勉強を禁止するため 先生の説明を聞くため A shared start helps participants overcome procrastination.
お送りいただいた原稿は、長さも内容も問題ありません。写真については、一枚目だけ少し暗いようです。明後日までに別の写真をお送りいただければ交換できます。難しければ、こちらで明るさを調整して使います。 写真を送り直せない場合、どうなるか。 編集側が今の写真を明るくする 写真をすべて外す 原稿を短くして掲載する 掲載を取りやめる 難しければ refers to difficulty providing a replacement.
私は以前、辞書に知らない単語があればすぐに調べていた。今はまず話の先を読んでみる。意味が想像できれば、辞書で確かめたときも、ただ答えを知ったとき以上に記憶に残るからだ。 今の読み方はどれか。 文脈から意味を考えてから調べる 言葉を見たらすぐ辞書を引く 辞書はまったく使わない 読む前に全ての意味を覚える The writer predicts meaning before checking.
金曜日は市内の小学校の行事のため、通常のバスに加えて臨時バスが走ります。臨時バスは学校前と駅の間を止まらずに走ります。途中で降りる方はいつものバスをご利用ください。 学校と駅の間にある公園へは何に乗るか。 通常のバス 臨時バスだけ 最初の臨時バス どちらでもよい The extra service runs directly between its endpoints.
新しい靴は、買った日から足にぴったり合っていたわけではない。少しずつ歩く距離を延ばし、一か月たってようやくどこまでも歩けそうな気がしてきた。旅行の直前に買わなくてよかった。 筆者はなぜ早く買ってよかったと思うのか。 靴に慣れる時間があったから 安い時期に買えたから 初めから歩きやすかったから 旅行の日が早まったから The month of gradual use was needed to become comfortable.
注文を受けてから焼くパンですので、出来上がりまで二十分ほどかかります。あらかじめお電話でご注文の場合は、受け取りたい時刻の三十分前までにご連絡をお願いします。 正午に電話注文のパンを受け取りたい。最も遅くて何時に電話するか。 十一時半 十一時四十分 正午 十二時二十分 The phone order deadline is thirty minutes before pickup, even though baking takes twenty.
絵を習い始めたころ、先生が何も言わずに私の絵を見ていると不安だった。最近は、私自身が気づくまで待っていてくれるのだと分かった。先生が黙っている時間にも、教えられている。 今、先生の沈黙をどう考えているか。 自分で考える時間をくれるもの 絵に興味がないしるし 教える内容がない証拠 すぐにやめてほしい習慣 The writer now understands the silence as an intentional teaching choice.
このホテルの送迎車は、前日の午後六時までに予約が一件でもあれば運行します。すでに運行が決まっている日の追加予約は、空席がある場合に限り当日の朝も受け付けます。 当日の朝でも予約できる条件は何か。 運行が決まり、空席があること 前日の予約が一件もないこと 午後六時より後に電話すること 宿泊する人が全員申し込むこと The car must already be scheduled and have a free seat.
祖母は、初めての町では必ず市場に寄る。特別なお土産を探すためではない。人々がふだんどんな魚を買い、どんな野菜を食べているのかを見ると、そこに暮らす様子が少し分かるのだそうだ。 祖母は何を知りたいのか。 町の人の日常 一番高い土産の値段 市場の歴史 魚の取り方 Everyday food purchases reveal how people live.
本日のサッカー教室は雨のため体育館で行います。外で使う靴は体育館では履けません。室内用の靴を持っていない方には貸し出しますので、受付で足のサイズをお知らせください。 室内用の靴を持っていない人はどうするか。 受付でサイズを伝える 外の靴で参加する 今日は参加をやめる 体育館の外で待つ The facility offers borrowed shoes after checking size.
いつも通る道にできた小さな庭には、花の名前の代わりに、植えた人の名前が書いてある。毎日顔を合わせても話したことのなかった人と、花をきっかけに言葉を交わすようになった。 庭ができて何が変わったか。 近所の人と会話が始まった 花の名前を全部覚えた 毎日通る道を変えた 他人の庭に花を植えた The garden gave neighbours something to talk about.`,
`会社では、会議を短くするため、説明用の資料を前もって配ることにした。ところが、その資料の内容を会議で一から説明する習慣は変わらず、資料を用意する時間だけが増えた。形式を改める際には、それに伴って何をやめるのかまで決めておく必要がある。 筆者が指摘しているのはどんなことか。 従来の作業を見直さなければ負担が増す 資料は配らずに会議中に読み上げるべきだ 資料を増やせば説明の時間は必ず減る 会議の目的を資料作成に変更すべきだ The old explanation was retained, leaving preparation as extra work.
休館中に有効期限を迎える年間入場券につきましては、休館開始日から各券の有効期限までの日数分を、再開日以降にご利用いただけます。お手元の券をそのままお持ちください。延長期間を含め、払い戻しはいたしかねます。 休館開始時に有効期間が十日残っていた券はどうなるか。 再開後十日間使える 休館した全日数分使える 残り十日分が払い戻される 新しい券との交換が必要だ Only the unexpired portion carries over, with the original ticket.
自分の得意な分野ほど、初めて学ぶ人のつまずきが理解しにくい。練習を重ねるうちに、かつて意識していた細かな手順を無意識にこなせるようになるためだ。教えるには、わざわざその手順を言葉に戻す作業が欠かせない。 なぜ得意なことを教えるのが難しいのか。 自動的にできる作業の過程を意識しなくなるから 以前よりも実際の手順が増えるから 初心者のほうが知識を多く持っているから 練習するほど手順を忘れて失敗するから Expertise hides steps from conscious attention, making them hard to explain.
当店は六月より取り置き期間を三日から一週間に延長いたします。ただし、六月以降にお受け取りになる商品であっても、五月末までにお申し込みいただいた分については従来どおりとなります。 五月三十一日に取り置きを申し込んだ場合、適用されるのはどれか。 従来の三日間 七日間 六月末まで 当日限り The date of application determines the rule, even for June collections.
観光客の数を増やすことは、町の活気を取り戻す手段の一つにすぎない。人が増えても、交通の混雑で住民が町を離れてしまっては、本来の目的を果たしたとは言い難い。人数だけを成果の指標にする危うさがここにある。 筆者が問題にしていることは何か。 住民への影響を考えずに人数だけで成功を測ること 観光が町を活性化する可能性を認めること 交通の混雑を防ぐために観光を禁止したこと 町を訪れた人の数を調べること自体 The goal is a thriving town. More visitors may be counterproductive if residents leave.
講座は全六回で、二回までは欠席しても修了証を発行します。ただし、実習を行う最終回への参加は必須です。欠席した回については録画をご覧いただけますが、視聴をもって出席に代えることはできません。 修了証が発行されるのはどの人か。 初回と三回目だけを休んだ人 最終回だけを休んで録画を見た人 初回から三回休み残りに出た人 全回の録画だけを見た人 Attendance at the final session and at least four sessions overall are both compulsory.
新商品を考えるとき、利用者に何が欲しいかと尋ねても、既存の商品に少し手を加えた案しか出てこないことがある。むしろ、その商品を使っていてどんなときに手が止まるかを観察すると、本人さえ気づかない課題が見えてくる。 新しい発想を得るのに有効だとされているのは何か。 使用中に行動が途切れる場面を見る 利用者の提案をそのまま採用する すでにある製品を使わせない 利用者が慣れるまで質問を続ける Observing pauses can uncover difficulties people cannot articulate.
投稿原稿の採否は来月末までに通知します。結果が出るまでは、同じ内容を他の雑誌に投稿することはご遠慮ください。なお、すでに個人のウェブサイトに掲載したものについては、その旨をご記入の上、ご応募いただけます。 この雑誌の投稿規定に合うのはどれか。 個人サイトで公開したことを明記して応募する 選考中に別の雑誌にも同じ原稿を送る 公開済みの原稿を未公開と記入する 結果を待たず他誌への投稿を優先する Personal publication is allowed with disclosure. Simultaneous submission during review is discouraged.
地域の祭りで、毎年同じ動きを繰り返す踊りがある。外から見れば変化に乏しいかもしれない。だが、久しぶりに戻った人も初めて参加する子どもも、同じ輪に加われるのは、その変わらなさのおかげでもある。 踊りが変わらないことを筆者はどう見ているか。 経験の異なる人も一緒に参加できる利点がある 新しい参加者の増加を妨げている 見物人を増やすため毎年変えるべきだ 長く参加してきた人しか楽しめない Repetition lowers the barrier for both returnees and children.
図書の返却が遅れている間は新たな貸し出しを停止します。返却後は原則として即日利用できますが、三十日以上遅れた場合に限り、返却日の翌日から七日間は貸し出しをお断りしています。 三十日遅れて返却した人について正しいのはどれか。 翌日から一週間は借りられない 二十九日遅れた場合と同じ扱いだ 返却の翌日から借りられる 三十日間は図書館に入れない 以上 includes exactly thirty. The seven-day restriction starts the following day.
文章を短くする作業で難しいのは、言葉を削ることそのものではない。書き手にとっては当然でも、読み手には初めての情報がある。それまで削ってしまえば、文字数は減っても、内容を理解するのに必要な時間はかえって増えかねない。 文章を短くする際に何を意識すべきか。 読み手が理解するために必要な情報を残すこと 筆者がよく知ることは全て削ること 文字数だけを減らすこと 読む時間と文字数は必ず比例すること Eliminating unfamiliar but necessary context can make a shorter text harder to understand.
研究室の備品を学外で使用する場合、事前申請が必要です。学内であっても、一週間を超えて使用する場合は同様です。申請書は使用開始日の三営業日前までに担当者へ提出してください。 事前申請が不要なのはどの場合か。 学内でちょうど七日間使う 学外で一時間使う 学内で八日間使う 学外で七日間使う 超えて excludes exactly one week. Outside campus any duration requires approval.
運動を続けるには高い目標が必要だと思っていた。実際には、調子の悪い日にどこまでなら減らしてよいかを決めてからのほうが続いた。少しでも取り組めば、翌日また始めることへの抵抗が小さくなるからだ。 筆者にとって習慣を保つ助けになったことは何か。 負担を減らす基準を設けること 毎日必ず同じ量を行うこと 達成できないほど目標を上げること 一度休むと翌日も休むこと Setting a feasible minimum keeps momentum during difficult days.
商品に不具合が認められた際は、使用の有無にかかわらず送料を当社負担で交換いたします。色や形がお好みに合わないなど、お客様の都合による交換は未使用品に限り、送料はお客様のご負担となります。 使用後に製造上の不具合が確認された場合はどうなるか。 会社が送料を負担して交換する 客が送料を負担して交換する 未使用品ではないので交換できない 色を変える場合にだけ交換する A confirmed fault overrides the unused condition for preference-based exchanges.
地元の方言を記録する際、単語を一つずつ読み上げてもらうだけでは、日常の響きがなかなか残せない。誰に向かって、どのような気持ちで話すかによって、同じ言葉でも音の長さや高さが変わるためである。 筆者の考えに最も合う記録の方法はどれか。 親しい人同士の自然な会話も収録する 方言を標準語に直して読んでもらう 音の高さを一定にして読むよう頼む 単語の数だけをできるだけ増やす The context and relationship between speakers shape everyday pronunciation.
博物館では、寄贈のお申し出をいただいた資料について事前に写真と説明を拝見し、収蔵の可否を検討しております。保管場所に限りがあるため、直接お持ちいただいてもその場ではお引き受けできません。 資料の寄贈を希望する場合、まず何をすべきか。 写真と説明を博物館に送る 実物を窓口に届けて帰る 保管場所を自分で確保する 写真を展示する許可を求める The museum needs documentation to assess the offer before accepting physical objects.
音楽配信のおかげで好きな種類の曲を次々と聴けるようになった。便利な一方、自分が何を好むのかを決めてしまうのが、過去の自分だという点が少し気になる。今の私なら楽しめるはずの未知の曲に出会う機会は、増えたのだろうか。 筆者が気にしている点は何か。 過去の好みが新しい音楽との出会いを狭めうること 好きな曲を聴くために時間がかかること 自分の好みが以前と全く変わらないこと 配信される曲の総数が減少したこと The final rhetorical question challenges recommendations based only on prior taste.
採用面接の日程変更は一度に限り承ります。希望日の前日ではなく、当初お知らせした面接日の二営業日前までに電話でご相談ください。メールでのご連絡だけでは手続きが完了しません。 変更を希望する人はどうすればよいか。 元の面接日の二営業日前までに電話する 新たな希望日の前日までにメールする 元の日程が過ぎてから電話する 何度でも前日に電話で変更する The deadline refers to the original date and the channel is telephone.
新しい橋が完成し、対岸へ渡る時間が半分になった。ところが川沿いの食堂では客が減ったという。以前は船を待つ人が立ち寄っていたが、橋を利用する人には待ち時間がない。待つことにも思わぬ役割があったわけだ。 「思わぬ役割」とは何か。 周辺の店を利用する機会を生むこと 川を横断する時間を短くすること 船の安全性を向上させること 橋の利用料金を抑えること Waiting for a boat brought diners to nearby restaurants.
同窓会の参加費は、今月末までにお振り込みください。期限内に欠席の連絡をいただいた場合に限り、手数料を差し引いた額をお返しします。期限後は料理の手配が済んでいるため、欠席されてもお返しできません。 今月中に振り込み、同じ月に欠席を伝えた人はどうなるか。 手数料を除いた額が戻る 全額が戻る 一切戻らない 料理代だけを追加で支払う Timely cancellation permits a refund after deducting the fee.
調査に答えた人の九割が現状に満足していた。しかし回答したのは会員の二割にすぎない。満足していない人ほど回答を控えた可能性もある以上、会員全体が満足していると結論づけるには慎重であるべきだ。 筆者が慎重さを求めている理由は何か。 回答者が全会員を代表しているとは限らないから 満足した人は一人も回答していないから 質問の意味が全員に伝わっていないから 会員数に比べて満足度が高すぎるから A low response rate and possible self-selection undermine generalisation.
市民ホールの利用料には、会場の準備や片付けに要する時間も含まれます。午後一時から四時までの枠を予約された方は、一時より前の入室はできません。また、四時までに退出を完了していただく必要があります。 この枠で認められる使い方はどれか。 一時に準備を始め、三時半から片付けて四時に退出する 十二時半に準備を始め、四時に退出する 一時に開演し、四時半まで片付ける 四時の終演後に準備した機材を運び出す Setup and removal both count against the booked window.
失敗を共有することが大切だと言いながら、報告のたびに個人の責任ばかり追及すれば、次からは誰も口を開かなくなる。何が起きたかを率直に話せる場を作らなければ、原因を明らかにすることすら難しい。 筆者は何が必要だと述べているか。 失敗を隠さずに語れる状況を整えること 失敗のたびに個人に説明を禁じること 責任者を決めるまで報告を保留すること 原因を調べるより先に処分を決めること A climate of blame discourages open reporting needed to identify causes.
予約済みの座席を変更するには、一度現在の予約を取り消して、改めてお申し込みください。取り消した時点でその席は他の方も予約可能となりますので、元の席を再び確保できるとは限りません。 変更の際に注意すべき点は何か。 一度手放した席が他人に取られる可能性がある 変えた席には追加料金が必ずかかる 元の席を確保したまま別の席を選べる 予約の取り消し自体が認められない Cancelling releases the original seat to other customers.
歩道に置かれたベンチの価値は、一日に何人が座ったかだけでは測れない。途中で休める場所があるという安心感が、実際には一度も座らなかった人の外出を後押ししているかもしれないからだ。 筆者が挙げるベンチの効果は何か。 使わなくても外出しようという気持ちを支える 歩く距離を必ず短くする 座った人の数を正確に測れるようにする 利用しない人を遠回りさせること Even unused seating offers reassurance that can make leaving home easier.`
].map(d=>d.split('\n'));
const basicTexts=[
[
`わたしの家は学校から遠いです。いつも七時に家を出て、電車に乗ります。今朝は七時半におきました。朝ごはんを食べないで、父の車で学校に行きました。八時半からの授業に間に合いました。
今朝はどうして車で行きましたか。 おきるのがおそかったから 電車がなかったから 家が近いから 授業が休みだったから Waking at 7.30 was half an hour after the normal departure time.`,
`きのう、駅の近くの店へくつを買いに行きました。あおいくつがよかったですが、小さかったです。くろいくつはちょうどよかったです。でも、お金がたりませんでした。来週もう一度行きます。
きのう買ったくつはどれですか。 何も買わなかった あおいくつ くろいくつ あおいくつとくろいくつ One pair was too small and the other cost more than the writer had.`,
`毎年、夏におばあさんの家へ行きます。近くに海があるので、いつも泳ぎます。今年は二日間いましたが、一日目は雨でした。二日目の朝は海で泳ぎました。昼ごはんのあと、家に帰りました。
いつ海で泳ぎましたか。 二日目の朝 一日目の朝 一日目の昼 二日目の昼ごはんのあと The explicit 二日目の朝 places the swim before lunch on day two.`,
`きょうはあにのたんじょう日です。母はケーキを作ります。わたしはきのう、あにの好きな歌のＣＤを買いました。父は仕事でおそく帰りますから、みんなでケーキを食べるのは夜九時です。
どうして夜九時にケーキを食べますか。 父の帰りがおそいから ケーキをまだ買っていないから あにが九時におきるから 母が仕事に行くから The family waits until the father returns late from work.`,
`家の近くの公園でテニスをしました。いつもは友だちとしますが、今日は弟としました。テニスのあと、弟はコンビニに飲み物を買いに行きました。わたしは公園のいすにすわって弟を待ちました。
飲み物を買ったのはだれですか。 弟 友だち わたし 友だちと弟 The younger brother went to the shop while the writer stayed in the park.`],
[
`去年、友達にさそわれて、町のマラソン大会に出ました。それまで、走るのは学校の体育の時間だけでした。初めは五分走ると足が痛くなったので、毎朝、家から駅まで歩いたり走ったりしました。二か月後には、休まないで三十分走れるようになりました。大会では、友達より十分遅く着きましたが、最後まで歩かずに走れたことが一番うれしかったです。
どうして大会に出ましたか。 友達にさそわれたから 体育の授業だったから 駅で大会を見たから 先生に言われたから A friend's invitation was the trigger.
初めの練習はどうでしたか。 歩く時間もあった 三十分ずっと走った 毎晩学校で走った 足が痛くならなかった Walking alternated with running at first.
一番うれしかったことは何ですか。 ずっと走って最後まで行けたこと 友達より早く着いたこと 大会で一番になったこと 五分歩けたこと Personal endurance mattered more than finishing time.`,
`先月、祖母の家の古い机をもらいました。家に持って帰るには大きすぎたので、父に車で運んでもらいました。引き出しを開けると、知らない子どもの写真が入っていました。祖母に電話で聞くと、それは父が小学生のときの写真でした。今の弟によく似ています。父にはまだ見せていません。来週の父の誕生日に、弟と同じ場所で写真をとって、二枚並べてあげるつもりです。
車を使ったのはどうしてですか。 机が大きかったから 雨が降ったから 祖母が急いでいたから 父が旅行に行くから The desk was too large to take home without a car.
写真に写っていたのはだれですか。 子どものときの父 今の弟 祖母の弟 知らない人の弟 The grandmother identifies the child as the narrator’s father.
来週は何をあげますか。 古い写真と弟の写真 机だけ 弟が使うカメラ 新しい机と車 The writer plans to pair the old picture with a new one of the brother.`,
`会社に行く前に駅前のパン屋でパンを買うのが楽しみでした。ところが、先週から店が閉まっています。駅の近くに大きいスーパーができたからだろうと思っていました。今朝、店の前を通ったら、紙がはってありました。「パンを焼く機械を新しくするため、今月は休みます。来月一日から、朝は今までより三十分早い七時に開けます。」来月が楽しみです。
いつ店に行っていましたか。 出勤する前 仕事のあと 日曜の夜だけ 昼休みだけ The regular visit was before going to work.
本当の休みの理由は何ですか。 機械を取り替えるため スーパーができたため 駅がなくなるため 店を引っ越すため The written notice corrects the earlier assumption about the supermarket.
今までの開店時間は何時でしたか。 七時半 六時半 七時 八時 The new seven o’clock opening is thirty minutes earlier.`,
`日本に来たばかりのころ、スーパーのレジで店の人に何か聞かれると、いつも「はい」と答えていました。そのため、家には買い物の袋がたくさん集まってしまいました。ある日、前の人が自分の袋を見せながら「いりません」と言うのを見て、何を聞かれていたか分かりました。それからは、家にある袋を一枚かばんに入れて買い物に行っています。
初めはどう答えていましたか。 いつも同じ返事をしていた だまっていた 質問を聞き直した 袋を見せて断った The narrator always said yes without understanding.
何を見て質問の意味が分かりましたか。 前の人の行動と返事 店の袋のねだん レジにあった本 家にあるかばん A preceding customer’s gesture and words clarified the question.
今はどうしていますか。 持っている袋をまた使う 毎回新しい袋を買う 買い物をやめた 何も持たずに行く One bag from home is taken along on each trip.`,
`夏休みに妹と山のホテルに泊まりました。駅からホテルまでは、ふつうバスで四十分です。私たちは景色を見ながら歩くことにしました。ところが、半分ぐらい行ったところで雨が降り始めました。近くにバス停がありましたが、次のバスは一時間後です。ホテルに電話して道を聞くと、車で迎えに来てくれました。次の日はよく晴れたので、帰りは駅まで全部歩きました。
行くとき、どうして歩き始めましたか。 景色を楽しみたかったから バスが一日なかったから お金がなかったから ホテルが駅前だったから They initially chose to enjoy the scenery.
最後はどうやってホテルに着きましたか。 ホテルの車で バスで 歩いて 電車で A pickup from the hotel completed the outward journey.
次の日はどうでしたか。 駅までずっと歩いた 途中からバスに乗った 一時間雨を待った 車で帰った The weather allowed them to walk the entire return route.`]
];
const longEssays=[
`「使わなくなった物は捨てたほうがよい」とよく言われる。確かに、物が多ければ探し物にも時間がかかる。私も引っ越しを機に、本棚の整理を始めた。ところが、学生時代の古い辞書を前にして、手が止まった。新しい辞書があり、調べ物にはほとんど携帯電話を使うから、今後この辞書を開く必要はない。使うかどうかだけを基準にすれば、迷う余地などないはずだった。
ページを開いてみると、何度も同じ単語に線を引いた跡があった。今では何の苦労もなく使っている言葉ばかりだ。そのころは、覚えたはずの言葉をまた調べている自分が情けなかったに違いない。しかし、その線を見ているうちに、私にもできるようになったことがこれほどあるのだと、妙に心強くなった。ちょうど新しい仕事を始め、毎日のように同じ質問をしては落ち込んでいた時期のことだ。
結局、私はその辞書を新しい部屋へ持っていった。だからといって、古い物は何でも取っておくべきだと言いたいわけではない。ただ、物の働きは、作られたときの目的だけで決まるものではない。言葉の意味を調べる役割を終えた辞書が、今の私に必要なことを、どんな新しい辞書よりもはっきり教えてくれたのだから。
「迷う余地などない」と思った理由は何か。 言葉を調べる道具としてはもう不要だから 引っ越し先に本棚を置けないから 線が多くて単語が読めなかったから 学生時代のことを忘れたいから The original function of the dictionary had been replaced.
線の跡が筆者を励ましたのはなぜか。 繰り返し苦労したこともやがて身につくと感じたから 新しい仕事が昔と同じ内容だったから 線を引くだけで単語を覚えられると知ったから 学生時代はすぐに言葉を覚えたと思い出したから Once difficult words became effortless, suggesting hope for a current struggle.
筆者が最も言いたいことは何か。 物には本来の用途とは別の価値が生まれることがある すべての物を手元に残す必要がある 古い辞書の説明は新しい辞書より正確だ 物を減らすと探す時間が増える The conclusion distinguishes new personal value from indiscriminate hoarding.`,
`町の図書館で働いていたときのことだ。利用者から、ある植物についての本がないかと尋ねられた。私は急いで端末を操作し、画面に並んだ本を上から順に紹介した。ところが、利用者の表情は晴れない。ようやく事情を聞いてみると、庭に毎年咲いていた花が今年に限って咲かないので、その原因を知りたいという。必要なのは、植物の名前が題名に入った本ではなく、地域の気候や土の状態にも触れた園芸の本だったのだ。
それ以来、私は本を探す前に、できればもう一つ質問するようにしている。もちろん、借りたい本がはっきりしている人に、なぜ読むのかと聞く必要はない。調べたいことがうまく言葉になっていないと感じたときに限り、どんな場面でそのことが気になったのか、差し支えない範囲で聞かせてもらうのである。
検索の技術が進み、一瞬で大量の候補が示されるようになった。しかし、入力された言葉と、その人が解決したい問題とは必ずしも一致しない。答えを出す速さが競われる時代だからこそ、そもそも何に答えようとしているのかを確かめるための時間を惜しんではならないと思う。
利用者の表情が晴れなかったのはなぜか。 紹介された本が知りたい原因を調べるのに適していなかったから 端末の操作に長い時間がかかったから 借りたかった本がすべて貸し出し中だったから 花の名前を知らなかったから The search terms found plant titles rather than help with flowering problems.
筆者がさらに質問するのはどんなときか。 相手が知りたいことを十分に表現できていないと感じたとき 借りる本の題名が決まっているときだけ すべての利用者が本を返すとき 検索結果が一冊だけだったとき An extra question is conditional on the need being unclear.
筆者が重視していることは何か。 解決すべき問題を確かめてから答えを探すこと 短時間でできる限り多くの候補を示すこと 利用者の私生活を詳しく調べること 検索の技術に頼らず全て記憶すること Speed is useful only after establishing what needs an answer.`,
`子どものころ、祖父と散歩をすると、いつになっても目的地に着かなかった。道端の木の芽を見つけては立ち止まり、顔見知りの店の前を通るたびに話し込む。急いでいる私には、その一つ一つが無駄に思えた。やがて私は駅までの時間を正確に計算し、信号の少ない道を選んで歩くようになった。
数十年後、仕事で町の地図を作ることになった。観光名所を結ぶ道順を示すだけでは、どこにでもある案内になってしまう。困った私の頭に浮かんだのは、祖父が立ち止まっていた場所だった。春先に一番早く花が開く角、雨の日に音が変わる石の階段。地図に印を付けてみると、目的地の間に、それまで見落としていた町の表情が現れた。
効率よく移動できるのはありがたい。通院や通勤で急ぐ人に遠回りを勧める気もない。ただ、移動の途中を、短くすればするほどよい時間としか考えないとき、私たちはそこにあるものを見ようとしなくなる。地図の余白には、急ぐ人のための近道とともに、時間がある日には足を止めたくなる場所も書き込んだ。
子どものころの筆者は祖父の散歩をどう感じていたか。 途中で時間を使いすぎると思っていた 階段の音を聞くための楽しい時間だった 近道を探す工夫に感心していた 店での話が短すぎると思っていた The child saw stops as wasted time.
地図作りに祖父の記憶が役立ったのはなぜか。 名所の間にある町独自の魅力に気づけたから 最も短い経路を正確に計算できたから 祖父が観光名所の名前を全て覚えていたから 新しい道路を建設する場所を決められたから The stops revealed local character a standard tourist route omitted.
完成した地図にはどのような考えが表れているか。 速く行く便利さと途中を味わう楽しさの両方を大切にする 全ての人に遠回りを勧める 観光名所だけを目立たせる 移動時間を短くすることに価値はない Both shortcuts and points of interest were included.`,
`私の勤める会社では、数年前から会議で自由に意見を出してほしいという呼びかけが盛んになった。ところが、毎回発言するのは決まった数人で、会議後に廊下で聞かされる話のほうがはるかに多様だった。そこで、議題を事前に知らせ、当日は話し合いに入る前に三分間だけ各自が考えを書き出す時間を設けた。
始めたころは、その三分で会議が長引くのではないかという声もあった。しかし実際には、同じ話が繰り返されることが減り、時間内に終わることが増えた。それまで黙っていた同僚の一人は、考えをまとめている間に話題が移ることが多かったが、今は手元のメモを見て、自分の意見がどの話題に関係するかを判断できるという。
この経験から、人が発言しないという事実だけを見て、その人に意見がない、あるいは積極性に欠けると判断することの危うさを知った。考えながら話す人もいれば、考えを整理して初めて話せる人もいる。多くの声を求めるなら、参加しようという気持ちを個人に求めるだけでなく、参加の仕方を選べる場を用意することも必要なのではないか。
変更前の会議の問題点は何だったか。 会議以外では聞けるさまざまな意見が会議に出なかった 会議の外でも誰も話さなかった 議題を事前に知らせたため意見が減った 書く時間が長く話し合えなかった The ideas expressed in the hallway showed that the meeting missed many perspectives.
考えを書き出す時間を設けた結果、どうなったか。 話の重複が減り予定時間内に終わりやすくなった 毎回必ず三分延長された 会議中に話す必要がなくなった 書くのが遅い人だけが発言した The feared delay did not materialise because discussion became more focused.
筆者の主張は何か。 考え方の違いに対応できる参加方法を整えるべきだ すぐ発言できる人だけを会議に呼ぶべきだ 参加者の積極性だけが会議の質を決める 会議後の会話を禁止すべきだ The environment can enable contributions from people with different thinking styles.`,
`出張先の宿で、毎朝同じ形の器に料理が盛られていた。手作りだと聞いたが、並べてもほとんど違いが分からない。近くの工房を訪ね、「同じ形を作るなら機械のほうが楽ではありませんか」と尋ねると、職人は二枚の皿を重ね、私に横から見るように言った。一方は真ん中がほんの少し深かった。
その宿では、季節によって同じ野菜でも水分の量が変わる。汁の多い料理には、持ち運んだときにこぼれにくいように、わずかに深い皿を使うのだという。重ねて収納できることや、食卓全体の印象が変わらないことも大切なので、外側の形はそろえてある。職人は、新しい料理を出すたびに宿の人から使い心地を聞き、少しずつ直してきたそうだ。
私はそれまで、手仕事の魅力とは、同じ物が二つとないほど個性的な形にあると考えていた。だが、目立つ違いを作ることより、使う人が意識しないで済むほど細かく違いを調整することにこそ、長年の技術が表れる場合もある。翌朝、器を持ち上げたとき、前日まで気にも留めなかったその軽さが、妙に印象に残った。
最初に筆者が疑問に思ったことは何か。 ほぼ同じ形をなぜ手で作るのか 宿がなぜ料理を毎朝変えるのか 機械で作った器がなぜ高いのか 一枚ずつ全く違う色にするのはなぜか The apparent uniformity led to a question about using a machine.
器の外側の形をそろえた理由は何か。 収納の便利さと食卓の統一感を保つため 季節による野菜の味の違いをなくすため 深さの違いを職人にも分からなくするため 手作りに見えないようにするため Matching exteriors make stacking easy and preserve visual consistency.
経験を通して筆者は何に気づいたか。 目立たない使いやすさにも職人の技が表れる 個性的な形でなければ手仕事とは言えない 使う人に相談すると技術が失われる 手作りなら料理に関係なく同じ皿でよい The article shifts from visible individuality to subtle functional adjustments.`];
// Connected reading sets with specific local facts. A different organisation,
// issue, action and result are used for each form.
const features=[
['商店街の本屋','閉店時間が早くて仕事帰りに寄れない','仕事が終わってから本を受け取りたい','駅前に受け取り用の箱を置く','電話で注文した本を帰りに受け取れる','閉店を二時間遅くする','夜働ける店員を増やす','読書会','会社員','受け取り用の箱を別の駅にも置く'],
['市立の美術館','小さな子どもが騒ぐと周りに迷惑をかける','家族で気楽に作品を見たい','親子専用の時間を作る','子どもと声を出して話しながら絵を見られる','子どもだけを別の部屋で預かる','子どもの世話をする人を探す','絵の教室','子育て中の家族','親子で入れる時間を週に二回に増やす'],
['駅前の食堂','昼休みが短くて注文の列に並べない','待たずに食事をしたい','前日までの予約を受け付ける','席に着いたらすぐに食べられる','食事をする場所を広げる','隣の建物を借りる','料理教室','昼休みの短い人','朝の予約も受け付ける'],
['町の体育館','初めてだと機械の使い方が分からない','始める前に安心して使い方を学びたい','機械の横に短い説明動画を用意する','何度でも動きを確認できる','すべての機械に指導員をつける','大勢の専門家を雇う','水泳教室','初めて来る人','動画に外国語の説明を加える'],
['公園の案内所','足が疲れたときどこで休めるか分からない','休む場所を知ってから散歩したい','ベンチの位置を示す地図を配る','出発前に自分に合った道を選べる','公園の道に十メートルごとにベンチを置く','新しいベンチを大量に買う','自然観察会','足が疲れやすい人','坂の位置も地図に加える']
];
const letters=[
['工場見学','製品を作る様子','工場の機械の点検','作業場','説明室','工場の入口','工場の食堂','働いている人への質問','帽子','機械を動かす体験'],
['料理講座','野菜の切り方','水道の工事','調理室','大きな会議室','会館の受付','近くの食堂','先生による実演','エプロン','一人ずつ料理を作る実習'],
['庭園ツアー','季節の花','庭の橋の修理','池の周り','展示館','公園の正門','園内のカフェ','庭の歴史の紹介','歩きやすい靴','池を一周する散歩'],
['写真講座','風景の撮り方','海岸の工事','海岸','駅前の教室','駅の東口','駅のレストラン','写真家の作品の説明','カメラ','海での撮影'],
['音楽体験会','楽器の作り方','ホールの照明の故障','大ホール','小ホール','会館の西口','地下の食堂','職人の話','自分の楽器','全員での演奏']
];
const experiments=[
['机をきれいにすれば、宿題を早く始められる','机の上を片付ける','机の中を探して鉛筆やノートを用意する','次に使う道具だけ前の晩に出しておく','整理にかかる時間','すべての物を見えなくする','勉強を始めるまでの時間','机に何も置かない'],
['外国語の言葉は、一度にたくさん書けば覚えられる','同じ言葉を一度に二十回書く','前に覚えたはずの言葉を辞書で調べ直す','一回の数を減らして、数日後にも思い出してみる','一日の練習時間','同じ日に何度も書く','思い出すまでの時間','一度に書く回数を増やす'],
['旅の荷物は軽ければ軽いほどよい','持っていく物をできるだけ減らす','旅先で足りない日用品を買いに行く','小さくても毎日使う物は家から持っていく','荷物を運ぶ時間','かばんの重さだけを考える','旅先で買い物に使う時間','家にある物を全て置いていく'],
['料理は手順を減らすほど早く作れる','材料を切りながらすぐに焼き始める','材料が足りないことに途中で気づいて火を止める','最初に材料を全部用意してから火をつける','火をつける前の時間','準備の手順をなくす','食事ができるまでの時間','来た順に材料を焼く'],
['本は最後まで一度に読めばよく分かる','途中で止まらず一気に読む','前のページの内容を忘れて何度も読み直す','章が終わるたびに短い感想をメモする','最後のページに着くまでの時間','とにかく先に進む','本の説明を準備する時間','内容を確認せずに先を急ぐ']
];
const editorial=[
['駅の案内','案内板を増やす','文字が多すぎて必要な情報を見つけられない','迷う人の多い分かれ道に行き先だけを示す','案内板の枚数','目的地に迷わず着けた人の割合','急いで乗り換える人','駅員に道を尋ねる','駅を初めて利用する人'],
['病院の予約','予約できる時間帯を細かく分ける','診察の長さが違うため予定どおりに進まない','待ち時間の目安を携帯電話に知らせる','時間帯の数','予定外の待ち時間の長さ','小さな子を連れた人','受付で順番を聞く','携帯電話を使わない人'],
['商店街の宣伝','割引券を大量に配る','一度買い物をしても再び訪れる理由がない','商店の人から技術を学べる定期講座を開く','配った券の枚数','三か月後も訪れる人の割合','地元で暮らし始めた人','広告を持って買い物に来る','近隣の店で働く人'],
['社内の研修','参加を義務づける講座を増やす','聞いた内容を実際の業務に使う機会がない','受講後に学んだ方法を職場で試す時間を設ける','講座の開催回数','現場で新しい方法を使えた人の割合','入社したばかりの社員','研修内容を質問する','研修を担当する社員'],
['公園の利用','遊具を大型のものに取り替える','遊ぶ子どもを見守る場所が日なたにしかない','木陰に子どもを見守れる席を設ける','遊具の大きさ','安心して遊び続けられた時間','子どもと一緒に来る人','遊具のそばで立って待つ','公園を管理する人']
];
const comparisons=[
['山あいの村の観光案内','地元の人が交代で案内役を務める','暮らしの中で受け継がれた知識','混雑時に人手が足りなくなる','専門の案内人に任せる','案内のできる住民が限られる日','地域独自の魅力を来訪者に伝える'],
['職場での語学研修','勤務時間の一部を研修に充てる','仕事で実際に使う表現を学ぶ機会','仕事が忙しい部署の負担が増す','自分の都合に合わせて受講できる方式を採る','業務量に大きな差がある職場','職員の語学力を高める'],
['地域の古い写真の保存','原本を一か所に集める','裏にある書き込みや紙質も含めた情報','一か所の被害で全てを失う恐れがある','画像を複数の場所で保管する','災害時の資料の損失が心配される地域','町の記憶を将来に残す'],
['学校の昼休みの読書','全校で同じ時間に本を読む','家で読めない子にも保障される読書時間','一斉に始めると読書を義務と感じる子もいる','好きな時間に選んで読める場所を増やす','休み時間を自由に使いたい子が多い学校','子どもが本に親しむ機会を作る'],
['空き店舗の活用','家賃を下げて新しい店を募集する','開業時の負担を減らす効果','短期間で店が入れ替わる可能性がある','開業後の経営相談にも予算を回す','開業は多いが長く続かない町','商店街に継続的な活気を取り戻す']
];
function reading(i,f,add){
 const q=(type,p,a,o,w)=>add('Reading',type,p,a,o,w);
 const block=(type,data)=>{
   const lines=data.split('\n'), n=lines.findIndex(v=>v.includes('。 ')||v.includes('か。 '));
   const p=lines.slice(0,n).join('\n\n');
   for(const s of lines.slice(n)){
      const [a,...rest]=s.split(' ');q(type,p,a,rest.slice(0,4),rest.slice(4).join(' '));
   }
 };
 const n=[3,4,4,5][i];
 for(const row of shorts[i].slice(f*n,f*n+n)){
   const [p,a,...r]=row.split(' ');q('Short passage',p,a,r.slice(0,4),r.slice(4).join(' '));
 }
 if(i<2)block('Medium passage',basicTexts[i][f]);
 if(i>=2){
   const [org,issue,need,change,good,idea,cost,event,aud,next]=features[(f+(i===3?2:0))%5];
   const p=i===2?
    `${org}では、以前から「${issue}」という声が多かった。そこで、${idea}という案が出た。しかし、そのためには${cost}必要があり、お金の面で難しかった。\n\n担当者が利用者の話を詳しく聞いてみると、希望は「${need}」ということだった。そこで、${change}ことにした。初めは一か月だけ試すつもりだったが、「${good}のがうれしい」と特に${aud}に喜ばれ、今も続けている。\n\nその結果、以前は足を運ばなかった人も来るようになった。ただ、知らない人もまだ多いので、来月の${event}でこの取り組みを紹介するそうだ。`:
    `${org}が${change}試みを始めて半年がたつ。きっかけは、以前から寄せられていた「${issue}」という意見だった。当初、運営側は${idea}方向で話を進めていたが、${cost}ための費用が問題となり、実施を見送ったという。\n\n転機となったのは、担当者が普段ほとんど利用していない人にまで話を聞いたことだった。「${need}」という要望に着目すれば、大きな予算を組まなくても、別の手段がありそうだと気づいたのである。現在の方式はこうして生まれた。「${good}点がありがたい」と、特に${aud}から評価されている。\n\n来月の${event}では利用方法を紹介する。さらに、${next}案もあるが、まずは現在の取り組みを継続できる体制を整えたいと担当者は語った。`;
   const m=(a,o,w)=>q('Medium passage',p,a,o,w);
   m('最初に出た案を実施しなかった主な理由は何か。',[cost+'費用が問題だったから',aud+'が反対したから',event+'が中止になったから','初めの案が全員に知られていたから'],'The initial proposal required spending on '+cost+'こと.');
   m('現在行われているのはどれか。',[change,idea,next,event+'の回数を減らす'],'The current solution addresses the request '+need+'。');
   m(i===2?'これから行うと決まっているのは何か。':'新しい方法を思いついたきっかけは何か。',i===2?[event+'で利用方法を知らせる',idea,next,'一か月でやめる']:['普段利用しない人の要望も聞いたこと','新しい予算が十分に認められたこと',event+'が開かれたこと',aud+'に利用を断られたこと'],i===2?'The event next month is intended to reach people who still do not know about the service.':'Listening beyond existing users shifted attention from the proposed means to the underlying need.');
 }
 if(i>=2){
    const [title,study,reason,old,now,meet,lunch,live,carry,cancel]=letters[(f+2*(i-2))%5];
    const day=[9,12,15,21,25][f],time=9+(f%3);
    const p=`${title}に参加される皆様へ\n\n今月${day}日の${title}では、${study}をご紹介する予定です。${reason}のため、会場は${old}から${now}に変更となりました。現地へ直接向かわず、午前${time}時の十五分前までに${meet}にお集まりください。係がご案内します。\n\n当日は${live}を予定どおり行いますが、${cancel}は実施できなくなりました。したがって、先にお願いした${carry}も不要です。昼食は${lunch}でご用意します。\n\n${i===3?'変更に伴い参加を取りやめる場合、開催日の三日前までにご連絡をいただいた方には参加費を全額返金いたします。それ以降は、昼食代を除いた額のみとなります。なお、当日ご連絡なしに欠席された場合は、返金の対象とはなりません。':'今回の変更で参加できなくなった方だけ、前日までにご連絡ください。予定どおり参加される場合、お返事は必要ありません。'}`;
    const m=(a,o,w)=>q('Medium passage',p,a,o,w);
    m('どこに、何時までに集まるか。',[meet+'に'+(time-1)+'時45分',meet+'に'+time+'時',now+'に'+(time-1)+'時45分',old+'に'+time+'時'],'The meeting point is separate from the new venue. Arrive fifteen minutes before '+time+' a.m.');
    m('変更後も行われることはどれか。',[live,cancel,old+'での活動',carry+'の持ち物検査'],'予定どおり confirms '+live+' will still take place.');
    m(i===3?'開催の二日前に欠席を伝えた人への対応はどれか。':'主催者に連絡する必要があるのはだれか。',i===3?['昼食代以外が返金される','全額返金される','一切返金されない','昼食代だけ返金される']:['変更のため欠席する人','予定どおり参加する人',carry+'を持っていない人',lunch+'で食べる人'],i===3?'Two days before is after the full-refund cutoff. Contact still qualifies for a refund less lunch.':'だけ limits the communication request to those who can no longer attend.');
 }
 if(i===2){
    const [belief,start,issue,fix,measure,wrong,gain,alt]=experiments[f];
    const p=`以前、私は「${belief}」と思っていた。それで、${start}ことを続けていた。人からもよく、ずいぶん工夫しているね、と言われた。自分でも、${measure}のことだけを考えると、たしかに無駄がないように感じていた。\n\nところが、ある日、毎日何に時間を使っているのか、朝から簡単に記録してみた。すると、${issue}ことが何度もあって、予想していたよりずっと時間を取られていた。いつも同じようにしていると、そういう小さなことには気づきにくいものだ。\n\nそこで、思い切ってやり方を変えた。今度は${fix}ことにしたのだ。初めは前のほうが楽だったという気もした。でも、一週間後にもう一度記録を取ってみると、${gain}が短くなっていることが分かった。以前ほど疲れたと感じなくなったのもうれしかった。\n\n自分に合った方法は、実際にやってみなければ分からない。ただ、一つの作業がどれだけ早く終わったかだけを見ても、それが本当に良い方法かどうかは分からない。準備から後のことまで含めて比べることが大切なのだと思う。`;
    const m=(a,o,w)=>q('Long passage',p,a,o,w);
    m('初めに試した方法はどれか。',[start,fix,'人にすべて任せる','何もしないで一週間休む'],'それで introduces the practice based on the original belief.');
    m('方法を変えるきっかけは何だったか。',['記録を取って、気づいていなかった無駄を知った','友人に同じ失敗を注意された','記録を取るのが面倒になった','前の方法が周りの人に不評だった'],'The record revealed time lost on '+issue+'こと.');
    m('やり方を変えたあと、どうなったか。',[gain+'が減った',wrong+'ことばかり続けた','前より疲れるようになった',alt+'ことにした'],'The second set of records showed a shorter time for '+gain+'。');
    m('筆者が最も言いたいことは何か。',['方法の良さは作業全体を見て判断する','準備はいつでもなくしたほうがよい','人と同じ方法なら、まず失敗しない','早く終わることは全く意味がない'],'The last paragraph asks for an assessment of the entire process, including preparation and what follows.');
 }
 if(i===3){
    const [title,proposal,issue,solution,index,metric,audience,behaviour,other]=editorial[f];
    const p=`${title}の改善に関する会議で、${proposal}案が出された。確かに、${index}は、担当者がどれだけ取り組んだかを表す数字としては分かりやすい。しかし、現場に足を運んでみると、「${issue}」という声が、特に${audience}から聞かれた。\n\nそこで、予算の一部を使って、${solution}ことにした。導入から一か月後、${behaviour}人は以前より減った。これを効果があった証拠だと見る人もいる。だが、その行動を取る人が減っただけでは、利用すること自体をあきらめた可能性も否定できない。\n\nそこで次回は、${metric}を、変更前の同じ時期の数字と比べることにした。さらに、${other}にも話を聞き、数字だけでは見落としがちな不便が生じていないかを確かめる予定だ。`;
    const m=(a,o,w)=>q('Medium passage',p,a,o,w);
    m('現場の声を受けて実際に行った対策は何か。',[solution,proposal,'改善予算をすべて削減する','従来の記録を処分する'],'The response was '+solution+'こと, distinct from the initial suggestion.');
    m('筆者が効果を断定できないと考えるのはなぜか。',['利用そのものをやめた人がいるかもしれないから','導入からまだ一日しかたっていないから','対策がまだ実施されていないから','もとの案の予算が増えすぎたから'],'There is an alternative explanation for the change in behaviour. Fewer people might be using the service.');
    m('次に調べる予定のものは何か。',[metric+'と'+other+'の意見',index+'だけ',audience+'の年齢と職業','会議を開催した回数'],'The plan combines a same-period comparison with interviews, as the final paragraph specifies.');
    const [theme,A,merit,draw,B,scene,aim]=comparisons[f];
    const c=`Ａ　${theme}をめぐって\n${aim}ためには、${A}ことを基本にしてはどうだろうか。何より、${merit}は大きな意味を持つ。確かに、「${draw}」という指摘もあるが、それを理由に最初からこの方法をあきらめる必要はない。まず、小さな規模で試してみる価値がある。\n\nＢ　${theme}を考える\n私も${aim}ことには賛成である。しかし、${scene}では、${A}ことだけに頼るのは現実的だろうか。${draw}という問題を軽視すべきではない。むしろ、${B}ほうが、長い目で見て目的を実現しやすいと思う。`;
    q('Integrated reading',c,'ＡとＢが共通して重視していることは何か。',[aim,A+'ことを原則とする',B+'ことを最優先する','試す前に計画を取りやめる'],'Both writers endorse the shared aim, while recommending different means.');
    q('Integrated reading',c,'ＡとＢの意見の違いを正しく述べているものはどれか。',['Ａは小さく試すことを勧め、Ｂは別の方法を重視する','Ａは問題を全く認めず、Ｂは試すことだけを主張する','ＡもＢも同じ手段を最優先している','Ａは目的自体に反対し、Ｂはその目的に関心がない'],'A recognises a drawback but favours a trial. B recommends '+B+'こと.');
    block('Long opinion passage',longEssays[f]);
 }
 lookup(i,f,q);
}
function lookup(i,f,q){
 const sub=select('絵/音楽/料理/英語/写真',f);
 const day=select('月/火/水/木/金',f),other=select('火/水/木/金/土',f);
 const amount=500*(f+1),begin=9+f;
 const classes=['あ','い','う','え'].map((_,j)=>choose(['あ','い','う','え'],j+f)+'組');
 const rows=[
   [day,begin+1,amount+500,'初めての人'],
   [other,begin+1,amount,'初めての人'],
   [day,begin,amount,'初めての人'],
   [day,begin+1,amount,'一年以上経験のある人']];
 const schedule=classes.map((c,j)=>{
   const [d,h,fee,who]=rows[j];return c+'　'+d+'よう日　'+h+'時から　'+fee+'円'+(i?'　'+who:'');
 });
 const title=sub+'の教室\n'+[...schedule.slice(f%4),...schedule.slice(0,f%4)].join('\n');
 const opts=(k)=>[classes[k],...classes.filter((_,j)=>j!==k)];
 const table=(a,o,w,tail='')=>q('Information retrieval',title+tail,a,o,w);
 if(!i)table(day+'よう日の'+begin+'時に始まるのはどれですか。',opts(2),'Match both the weekday and start time. Only '+classes[2]+' starts at '+begin+' on '+day+'よう日。');
 if(i===1)table('初めての人です。'+day+'よう日の'+(begin+1)+'時から出られます。どれを選びますか。',opts(0),'The cheaper class on the same day at this time requires prior experience. Select the beginner group.');
 if(i>=2){
    const suffix='\n\n※参加費のほかに、初回のみ教材費300円がかかります。すでに教材をお持ちの方は不要です。\n※会員は参加費のみ二割引です。教材費は割引の対象になりません。'+(i===3?'\n※今月に限り、新会員の方は初回の参加費が半額になります。通常の会員割引との併用はできません。':'');
    const fee=amount+500;
    if(i===2)table('経験がない人で、'+day+'曜日の'+(begin+1)+'時以降にだけ参加できる人が選べるのはどの組か。',opts(0),'Read across the table for the day, earliest possible time and beginner condition.',suffix);
    const total=fee*(i===3?.5:.8);
    table((i===3?'今月入会したばかりの':'以前からの')+'会員が、教材を持たずに'+classes[0]+'に初めて参加する。合計いくら支払うか。',[total+300,total,fee+300,(fee+300)*(i===3?.5:.8)].map(n=>Math.round(n)+'円'),'Apply the '+(i===3?'new member half-price':'member 20% discount')+' rate to '+fee+' yen, then add the full 300 yen for materials.',suffix);
 }
}
// Listening scripts are single-voice-friendly. Do not reveal the script before
// the response in timed mode. Graded prompts and supplied choices are visible.
// Each group of five substitutions rotates the concrete details across forms.
const scenes={
物:'ノート/かさ/かばん/ぼうし/さいふ',
色:'赤/青/白/黒/黄色',
色い:'赤い/青い/白い/黒い/黄色い',
場:'駅/学校/図書館/公園/銀行',
所:'受付/会議室/事務室/食堂/図書室',
食:'パン/おにぎり/りんご/バナナ/サンドイッチ',
温:'スープ/みそ汁/おでん/うどん/ラーメン',
家:'母/父/兄/姉/妹',
乗:'電車/バス/タクシー/自転車/車',
人:'山田/田中/小川/中村/佐藤',
週:'月曜日/火曜日/水曜日/木曜日/金曜日',
時:'一時/二時/三時/四時/五時',
朝:'八時/九時/十時/十一時/十二時',
行:'京都/神戸/東京/大阪/横浜',
飲:'お茶/コーヒー/水/牛乳/ジュース',
冊:'本/雑誌/辞書/教科書/地図',
学:'日本語/英語/数学/歴史/科学',
品:'時計/カメラ/ラジオ/パソコン/テレビ',
服:'シャツ/コート/セーター/スカート/ズボン',
決:'計画書/報告書/提案書/企画書/申請書',
資:'案内状/予定表/お知らせ/資料/名簿',
会:'講演会/説明会/研修会/交流会/発表会',
備:'机/いす/箱/棚/資料',
係:'部長/課長/係長/店長/社長',
活:'料理/水泳/英語/写真/音楽',
仕:'予約の確認/会場の準備/参加者への連絡/受付の手伝い/資料の印刷',
校:'授業/練習/会議/勉強会/説明会',
店:'本屋/花屋/パン屋/魚屋/八百屋',
天:'雨/雪/強い風/暑さ/寒さ',
金:'五百円/六百円/七百円/八百円/九百円',
向:'右/左/前/後ろ/中',
階:'一階/二階/三階/四階/五階',
数:'一つ/二つ/三つ/四つ/五つ',
曜:'月/火/水/木/金',
枚:'一枚/二枚/三枚/四枚/五枚',
町:'東町/西町/南町/北町/本町',
机:'机の上/棚の下/いすの上/箱の中/かばんの中',
旅:'海/山/温泉/動物園/美術館',
先:'歯医者/美容院/レストラン/ホテル/病院',
国:'日本/中国/フランス/イギリス/アメリカ',
項:'価格/色/大きさ/重さ/形',
便:'午前便/午後便/夕方便/夜の便/早朝便',
業:'営業部/総務部/人事部/広報部/開発部',
停:'市役所前/図書館前/公園前/病院前/学校前',
具:'封筒/用紙/カード/切手/写真',
部:'野球部/サッカー部/水泳部/テニス部/バスケットボール部',
策:'交通費の補助/食堂の改善/休憩室の拡張/通勤バスの増便/自転車置き場の整備',
市:'駅前の図書館/市民ホール/文化会館/地域センター/市立体育館',
形:'丸い/四角い/三角の/細長い/星の形の',
花:'桜/ひまわり/バラ/チューリップ/あじさい',
社:'製品の使い方/注文の手続き/返品の条件/送料の計算/配達の方法',
趣:'読書/散歩/旅行/釣り/絵を描くこと',
話:'健康/仕事/環境/旅行/教育'
};
const listenData=[
`駅で話しています。「$人さん、$物を忘れましたよ」「あっ、すみません。今、両手に荷物があります。$机に置いてください」「$机1ですね」「いいえ、$机です」 $物をどこに置きますか。 $机 $机1 $机2 $机3 The correction after いいえ identifies the requested place.
「明日は$朝1に$場で会いましょう」「その時間はちょっと。$朝ならいいですよ」「じゃ、そうしましょう。場所は同じです」 明日、何時に会いますか。 $朝 $朝1 $朝2 $朝3 The second speaker proposes a different time and the first agrees.
「買い物に行くけど、$食1と$食、両方買うの」「$食1はまだあるから、$食だけでいいよ」「うん、分かった」 何を買いますか。 $食 $食1 $食と$食1 $食2だけ The first item is still in stock. だけ restricts the purchase.
「この$物、だれのですか」「$人1さんのじゃありませんか」「あ、ここに$人さんの名前がありますね」「じゃ、$人さんに返しましょう」 だれに返しますか。 $人さん $人1さん $人2さん $人3さん A written name overrides the initial guess.
「$場に行きたいんですが」「この道をまっすぐ行ってください。$店1の前ではなく、$店の前で右に曲がってください」「ありがとうございます」 どこで右に曲がりますか。 $店の前 $店1の前 $店2の前 $場の中 The turn comes at the shop named after ではなく.
「これから$乗1で$場まで行くの」「ううん。帰りは$乗1だけど、行くときは$乗だよ」 行くとき、何に乗りますか。 $乗 $乗1 $乗2 $乗3 The question asks for the outward journey. The return uses another mode.
「先生、この$冊を読みますか」「それは明日です。今日はまず$冊1を出してください。それから$冊2も使います」 学生はまず何を出しますか。 $冊1 $冊 $冊2 $冊3 まず marks the first task. The initial suggestion is for tomorrow.
「$色い$服はどうですか」「もう持っています。$色い1のをお願いします」「$色い2のもありますよ」「いいえ、$色い1のがいいです」 どの色にしますか。 $色1 $色 $色2 $色3 The shopper repeats the preferred colour after another suggestion.
「いつも$週1に泳ぐんですか」「前はね。今は$週です。$週1は日本語の勉強があります」 今、いつ泳ぎますか。 $週 $週1 $週2 $週3 今 contrasts the current day with the old routine.
「朝、何を飲みましたか」「いつもは$飲ですが、今日は$飲1です。$飲はありませんでした」 今日、何を飲みましたか。 $飲1 $飲 $飲2 $飲3 今日は introduces the exceptional choice.
「$行への切符はいくらでしたか」「子どもは$金1です。わたしは大人ですから、$金でしたよ」 大人の切符はいくらですか。 $金 $金1 $金2 $金3 The adult price is specified after the child fare.
先生が話しています。「昨日は私の$家と$家1が来ました。$家は昼に帰りました。$家1は夜までいました」 夜までいたのは先生のだれですか。 $家1 $家 $家2 $家3 The first relative went home at midday, leaving the second until evening.
「$場はどこですか」「$店のとなりです」「$店1のとなりですか」「いいえ、$店です」 $場のとなりに何がありますか。 $店 $店1 $店2 $店3 The reply corrects the shop name.
「このビルですか」「はい。$階は食堂です。教室は$階1です。先生のへやは$階2ですよ」 教室は何階ですか。 $階1 $階 $階2 $階3 Listen for 教室 rather than the dining room or staff room.
「$旅に行ったのはいつですか」「去年です。今年は$旅1に行きました。来年は$旅2に行きたいです」 今年はどこへ行きましたか。 $旅1 $旅 $旅2 $旅3 The middle destination belongs to this year.
$店で買い物をします。ねだんがわかりません。 店の人に何と言いますか。 これはいくらですか。 ここは何時ですか。 これはだれですか。 Ask いくら for the price.
$場に行きたいです。道がわかりません。 人に何と言いますか。 $場はどこですか。 $場はだれですか。 $場を食べますか。 どこ asks for a place.
$人さんに朝、会いました。 朝のあいさつはどれですか。 おはようございます。 おやすみなさい。 こんばんは。 Use the morning greeting.
友だちが$冊を貸してくれました。 お礼を言います。何と言いますか。 ありがとう。 いただきます。 いってきます。 Thank the friend for lending the item.
$飲を飲みませんか。 何と答えますか。 はい、いただきます。 いいえ、読みません。 はい、見せます。 いただきます politely accepts the drink.
$場までどのくらいかかりますか。 何と答えますか。 歩いて十分です。 十時に行きました。 はい、かかります。 どのくらいかかる asks for travel time.
この$物はだれのですか。 何と答えますか。 わたしのです。 きのうです。 $場です。 だれの asks who owns the item.
$学のテストはいつですか。 何と答えますか。 $週です。 $人さんです。 五人です。 いつ calls for a day or time.
$行へはどうやって行きますか。 何と答えますか。 電車で行きます。 $行からです。 父と行きます。 どうやって asks about the method of travel.`,
`会社で二人が話しています。「$決、もうできましたか」「はい。印刷してから、$係に見せます」「順番が逆ですよ。先に$係に見せてください。そのあとで印刷して、私が配りますから」「分かりました」 この人はまず何をしますか。 $係に見せる 印刷する 全員に配る 最初から作り直す The reviewer reverses the intended order. Approval comes before printing.
「すみません、$先の予約を$週から$週1に変えたいんですが」「$週1はいっぱいです。$週2なら空いています」「それでお願いします」 予約は何曜日になりましたか。 $週2 $週1 $週 $週3 The requested new day is full. The last offered date is accepted.
「$人さん、午後の$会の準備をお願いできますか。$仕と$仕1が残っています」「両方ですね」「あ、$仕1は私がやります。もう一つのほうだけお願いします」 $人さんがするのはどれですか。 $仕 $仕1 $仕2 両方する The speaker takes the second task, leaving the first to the listener.
「$行へはどのバスがいいですか」「直通はもう出ました。次のバスに乗って、$停で乗り換えてください。$停1まで行ってはいけませんよ」 どこでバスを乗り換えますか。 $停 $停1 $停2 $停3 The first stop named after 乗って is the transfer point.
「すみません、$服を買ったんですが、サイズが合わないんです」「取り替えられますよ。レシートと商品をお持ちですか」「レシートを家に忘れました」「では、明日一緒にお持ちください」 明日、何を持っていきますか。 $服とレシート レシートだけ $服だけ お金だけ 一緒に requires both the garment and receipt.
「$会に申し込みたいんですが、名前と住所を紙に書けばいいですか」「前はそうでしたが、今はこのページから申し込めます。名前と電話番号だけ入れてください」 何を入力しますか。 名前と電話番号 名前と住所 住所と電話番号 電話番号だけ The current online application asks for a name and phone number.
「$朝に$場で待ち合わせだったね」「うん。でも雨が降ってきたから、場所を$場1に変えない」「いいよ。時間も変える」「ううん、同じでいいよ」 どこで何時に会いますか。 $場1で$朝 $場で$朝 $場1で$朝1 $場で$朝1 Only the meeting place changes.
「$所に$備を運んでください」「今すぐですか」「いいえ。まだ会議中です。今のうちに$所1の窓を閉めてきてください」 最初に何をしますか。 $所1の窓を閉める $所に$備を運ぶ $所の窓を開ける 会議を始める The meeting delays moving the items. Close the windows first.
「$品、もう直ったんですか」「はい、$金かかると言われたんですが、買ってから一年以内だったので、結局払わなくてよかったんです」 修理代はいくらでしたか。 無料 $金 $金1 $金2 The estimate did not apply because the product was under warranty.
「最近$活の教室に通ってるんだって」「うん、$週と$週1の週二回。でも今週は$週1が休みだから、一度だけだよ」 今週、何曜日に教室へ行きますか。 $週 $週1 $週2 $週と$週1 The second regular class is cancelled only this week.
「$人さんの家は駅から遠いですか」「歩くと二十分ですが、$乗に乗ると五分です。今日は天気がいいから歩きました」 今日、駅から家までどのくらいかかりましたか。 二十分 五分 十五分 二十五分 Today’s choice was walking. Its time is explicitly twenty minutes.
「$国の旅行はどうだった」「町は思ったより静かだったよ。食べ物もよかった。でも、一番よかったのは道を聞いた人が、わざわざホテルまで案内してくれたことだね」 何が一番よかったのですか。 人が親切だったこと 町が静かだったこと 料理がおいしかったこと ホテルが安かったこと 一番 highlights the kindness of someone who went out of their way.
「$人さん、きのうの$校に来ませんでしたね。病気だったんですか」「いいえ、家を出るときは元気だったんですが、電車が途中で止まって、間に合わなかったんです」 なぜ来られませんでしたか。 電車が動かなかったから 病気になったから 時間を忘れたから 家に客が来たから The speaker rejects illness and describes the stopped train.
「$町のホテル、駅に近いのでそこに決めたの」「いや、駅からは遠いんだ。駅前には安い所もあったけど、部屋から海が見えるのはそこだけだったからね」 決め手は何でしたか。 海が見えること 駅に近いこと 一番安いこと 部屋が広いこと The view was unique and outweighed cost and location.
「何の勉強をしているの」「$学の試験が終わったから、今は$学1の宿題をやっているんだ。これが終わったら$学2の本を読むつもりだよ」 今、何をしていますか。 $学1の宿題 $学の試験 $学2の読書 $学3の復習 Separate the completed exam and the future reading from the task underway.
$人先生の話が速くて分かりません。 先生に何と言いますか。 もう少しゆっくり話していただけませんか。 もっと速くお願いできますか。 私がお話ししましょうか。 Politely request slower speech from the teacher.
友達の家で食事が終わりました。$食がおいしかったです。 何と言いますか。 ごちそうさまでした。 いただきます。 おかえりなさい。 ごちそうさまでした thanks the host after eating.
会議中に$係の部屋に入る必要があります。 ドアを開けるとき何と言いますか。 失礼します。 行ってらっしゃい。 お大事に。 Use 失礼します when entering a formal space.
駅で$物を落とした人を見ました。 その人に何と言いますか。 あの、$物が落ちましたよ。 $物を買ってください。 $物をいただきませんか。 Call attention to the dropped item.
そこの$冊、ちょっと見せてもらえない？ 何と答えますか。 うん、どうぞ。 見せてくれてありがとう。 うん、見せてもらった。 The person is requesting your permission. どうぞ grants it.
明日の$会、何を持っていけばいいんですか。 何と答えますか。 ペンだけで大丈夫です。 先月も行きました。 駅から五分です。 The question asks what to bring.
この$品、使い方が分からないんですが。 何と答えますか。 私が説明しましょうか。 昨日は使いませんでした。 値段は分かりません。 An offer to explain addresses the problem.
$人さんにこの書類を渡しておいてくれませんか。 何と答えますか。 ええ、会ったら渡します。 いいえ、私の名前です。 はい、いただきます。 Agree to deliver the document when you see the person.
$行へ行ったことがありますか。 何と答えますか。 はい、一度だけ。 はい、行きたいです。 今日はまだです。 たことがある asks about prior experience.
$飲をもう少しいかがですか。 何と答えますか。 いえ、もう十分です。 どうぞお飲みください。 はい、今買いに行きました。 Politely decline a refill.
この辺に$店はありませんか。 何と答えますか。 あの角を曲がるとありますよ。 午後は雨です。 よく買いましたね。 A negative existence question here asks for directions.
$週の予定、もう決めましたか。 何と答えますか。 まだ考えているところです。 はい、毎週です。 先週のことですか。 まだ考えている answers the question about whether a decision has been made.
$場までの道、教えていただいて助かりました。 何と答えますか。 いいえ、どういたしまして。 そうです、道を教えてください。 まだ助かっていません。 Respond politely to thanks.`,
`「$会の$資、印刷はもう済んだ」「まだです。$人さんが内容を確認してから印刷する予定で」「$人さんなら急に出張になったよ。代わりに$人1さんに見てもらって。先にメールで送っておくといいよ」「はい、そうします」 担当者はまず何をするか。 $人1さんにメールを送る $人さんに印刷を頼む そのまま印刷する 出張の手続きをする The original reviewer is away. Email the replacement before printing.
「$所の$備、片付けておきますね」「あ、それ、午後も使うので、そのままで。$所1のほうは先に片付けてもらえますか。窓は私が閉めます」「分かりました」 頼まれた人はこれからどうするか。 $所1を片付ける $所を片付ける $所の窓を閉める 両方の窓を閉める The original room is needed later. The second room is the requested task.
「$活教室を申し込んだんですが、参加費の振り込み方が分からなくて」「先ほどお送りしたメールに番号がございます。まずその番号を電話でお伝えください。その後、お支払いの方法をご案内します」 最初に何を伝える必要があるか。 メールにある番号 希望の支払い方法 自分の口座番号 教室の開始時刻 The registration number must be given before payment instructions.
「$行への出張、宿はもう決めた」「会場の近くだと予算を超えるんです」「駅の近くなら安いよ。会場までは会社のバスが出るから。空きがあるか今日中に聞いてみて」「そうします」 今日中に何をするか。 駅の近くの宿に空室を確認する 会場の近くの宿を予約する バスを借りる 予算を増やしてもらう The instruction is an availability enquiry, before any reservation.
「$人さん、先方が見えるまでに$仕をお願いできますか」「今、$仕1を始めたところなんですが」「そちらは私が引き継ぐので、先方の件を優先してください」 $人さんはこのあと何をするか。 $仕 $仕1 $仕2 $仕3 The speaker takes over the ongoing job so the other can prioritise the initial request.
「$品を修理に出したいんですが、店へ持っていったほうがいいですか」「お送りいただければ結構ですが、その前に、裏に書いてある番号をこちらの用紙にご記入ください。箱は後ほどお送りします」 客は最初に何をするか。 番号を書く 箱を買う 店に持って行く 品物を送る その前に establishes priority. Enter the number before sending anything.
「$週の$校、開始を一時間早めたいんだけど」「全員に連絡しておきます」「いや、まだ部屋が取れるか分からないから、先に空き状況を調べてもらえる」「はい」 頼まれた人は何を先にするか。 部屋が空いているか調べる 全員に時刻を知らせる 会場を取り消す 開始を遅らせる The change is tentative until room availability is known.
「$市へ行くんですが、$停で降りればいいですか」「平日ならそうですが、今日は日曜日ですから、そこには止まりません。一つ前の$停1で降りて、橋を渡ってください」 今日どこで降りるか。 $停1 $停 $停2 終点まで乗る The Sunday service skips the usual stop.
「どうしてその$品にしたの。$項が気に入ったから」「それもあるけど、最後まで迷ったよ。結局、故障したときに近所で直してもらえるのが一番大きかったかな」 この商品を選んだ一番の理由は何か。 修理を近くで頼めること $項が良かったこと 一番新しかったこと 無料でもらえたこと The first factor mattered but local repairs were decisive.
「$人さん、先週の$会、参加者が少なかったですね。雨のせいでしょうか」「雨は夕方からでしたよ。それより、駅前で同じ時間に似た内容の無料の会があったそうで、そちらに流れたようです」 参加者が少なかった主な理由をどう考えているか。 同じ時間に無料の会があった 雨が一日中降っていた 駅が閉鎖されていた 参加費が急に上がった それより introduces the preferred explanation over rain.
「$町に引っ越したそうですね。通勤は楽になりましたか」「電車に乗る時間は短くなりましたよ。ただ、駅まで歩く時間が増えたので、家を出る時刻は結局前と同じです」 引っ越してどうなったか。 電車の時間は減ったが家を出る時刻は同じだ 通勤時間が半分になった 駅まで歩かなくなった 家を出る時刻が遅くなった The two changes cancel out, leaving departure time unchanged.
「$部に入ったのは友達に誘われたからですか」「いえ、最初は運動不足を解消したくて。今、毎週通うのは仲間に会うのが楽しいからですけどね」 入った当初の目的は何か。 運動不足を解消する 仲間と毎週会う 大会に出る 友達の希望をかなえる Initially the aim was exercise. Friendship became the motivation later.
「$行の旅行、ホテルは駅前でよかった」「部屋が静かで眠れたし、朝ごはんもおいしかったよ。ただ、入り口が通りから見えなくて、何度も前を通り過ぎたよ」 ホテルについて何が問題だったか。 入り口を見つけにくかった 駅からずいぶん遠かった 部屋がうるさかった 朝食がなかった ただ introduces the one complaint in an otherwise positive assessment.
「$学の本、新しいのを買ったんだ」「いや、図書館から借りてたんだけど、先輩がもう使わないからって、同じ本をくれたんだ。借りたほうは昨日返したよ」 今手元にある本はどうしたものか。 先輩からもらった 図書館から借りている 自分で買った 友人に貸した The library copy was returned. The senior’s copy remains.
「$週の$会は午後一時からでしたよね」「参加者はそうなんですが、私たち係は準備のため一時間前です。ただ、受付担当のあなたはさらに三十分早く来てください」 受付の担当者は何時に来るか。 十一時半 十二時 十二時半 一時 Subtract an hour for staff and a further thirty minutes for reception.
$活を教え始めたころは、できるだけ多くのことを一度に伝えようとしていました。でも、帰ってから一人で試すと何もできない、と言われたんです。それで今は、一回に一つだけ、家でもできるようになるまで繰り返すんです。 何について話しているか。 教え方を変えた理由 生徒を募集する方法 教室に必要な道具 自宅で勉強できない決まり The speaker contrasts information-heavy teaching with practising one usable skill.
$市は建物や設備の新しさで知られています。私が好きなのは、実は入り口の小さな掲示板なんです。お祭りの案内や、困っている人を助ける募集を見て、ここで初めて近所の人と知り合えましたから。 話し手が最も気に入っているのは何か。 地域とのつながりができた掲示板 新しい設備 有名な建物 祭りの人数 The personal emphasis falls on the noticeboard and neighbourhood connections.
$話について文章を書くとき、最初からきれいな文を作ろうとすると、一行も進まないことがあります。私はまず思いついたことを順番を気にせず書いて、それから読み手に伝わる形に直します。 話し手が勧めている方法は何か。 まず考えを書き出してから整える 最初から完璧な文章にする 順番を決めるまで何も書かない 他人の文章をそのまま使う Separate collecting ideas from arranging them.
$行に住んでいたころ、休みの日には決まって遠くへ出かけていました。引っ越す直前に散歩して、近くにあんなに面白い店があると知ったんです。もっと早く近所を歩いておけばよかったですね。 話し手は何を残念に思っているか。 近所の魅力に気づくのが遅かったこと 遠くまで旅行できなかったこと すぐ店が閉まったこと 引っ越しが遅れたこと ておけばよかった expresses regret about missing earlier local discoveries.
$週の$校、出られないわけじゃないんだけど。 どう答えるのがよいか。 何か気になることでもあるの？ じゃ、絶対無理なんだね。 もう終わったってこと？ The double negative suggests hesitation despite being available.
$品、持ってくるのを忘れちゃって。 どう答えるのがよいか。 よかったら私のを使って。 忘れなかったんだね。 持ってきてくれて助かった。 Offer a loan in response to the forgotten item.
あのう、$係は今日いらっしゃいますか。 どう答えるのがよいか。 あいにく今日は外出しております。 いいえ、私が参りました。 そちらへいらしてくださいましたね。 Report the manager’s absence politely.
この$決、もう少し早くいただけると助かるんですが。 どう答えるのがよいか。 では、明日の朝までにお送りします。 どういたしまして、助かりました。 はい、もう少し遅らせます。 The indirect request asks for earlier delivery.
$人さんに連絡したほうがよかったかな。 どう答えるのがよいか。 今からでも遅くないよ。 連絡なんて受け取れたんだ。 じゃ、電話を切ったことにしたよ。 Respond to regret with a practical next step.
$市まで歩けないこともないよ。 どう答えるのがよいか。 でもちょっと遠そうだね。 じゃ、歩くのは絶対無理だね。 一歩も歩けないんだね。 歩けないこともない allows walking as a possibility, with reservations.
$会に間に合ってよかったですね。 どう答えるのがよいか。 ええ、走ってきたんです。 はい、間に合いませんでした。 いいえ、昨日申し込めばいいです。 Confirm the successful arrival and explain it.
$温、冷めないうちにどうぞ。 どう答えるのがよいか。 ありがとうございます、いただきます。 できたら呼んでください。 どうぞ、もう終わりました。 The food is already being offered.
$国での生活にはもう慣れましたか。 どう答えるのがよいか。 ええ、やっと少しずつ。 はい、毎週です。 いいえ、遠くありません。 The reply indicates gradual adaptation.`,
`「$決の件ですが、$業にも目を通してもらう予定でしたよね」「ええ、ただ、$業1から金額の訂正が入るかもしれないんです。先方に何度も送るのも失礼ですし、まずそちらに電話して数字を確定させてくれますか」「承知しました」 担当者はまず何をするか。 $業1に電話する $業に書類を送る 先方に訂正を依頼する 今の金額で確定する The possible correction comes from the second department. Confirm the figures with them before circulation.
「$会の会場ですが、予約していた所が急に使えなくなって」「別の会場は押さえたの」「ええ、$市なら同じ日に空きがあったので仮予約しました」「それなら、参加者に知らせる前に、予定どおりの人数を収容できるか、もう一度確かめておいて」 次に何を確認する必要があるか。 新しい会場に入れる人数 元の会場の予約日 参加者の連絡先 開催日を変更できるか The date is available. Capacity must be checked before notifying attendees.
「$社についてのお問い合わせが増えています。案内ページを書き直しましょうか」「それもいいですが、まず、どこで迷ったのか、これまで寄せられたメールを分類してみてください。相談窓口の増員はその結果を見てからです」「分かりました」 担当者が最初に行う作業は何か。 問い合わせの内容を整理する ページを直す 窓口の人数を増やす 全員に返信を求める First classify past messages to identify the problem. Neither solution has been selected.
「$行支店への異動の件、社内に発表してもいいでしょうか」「$人さんにはもう伝わっていますね」「ええ、ただ、後任にはまだです」「でしたら、公表は後任の了承を得てからにしましょう。面談の時間を取ってもらえますか」 依頼された人は何をするか。 後任と話す予定を調整する すぐ社内に発表する $人さんに初めて知らせる 支店への異動を取り消す A meeting with the successor is needed before the announcement.
「$品の修理についてご相談いただいた件です。お送りいただいた写真では、故障の原因までは判断しかねます。ただ、実物をお送りになる前に、一度、電源を入れ直して表示される文字をお知らせいただけますか。料金のご案内はその後になります」 客に求めていることは何か。 再起動後に出た文字を伝える すぐ本体を送る 同じ写真をもう一度送る 見積額を振り込む Before sending the equipment, report what appears after cycling the power.
「$活講座の参加希望者が定員を超えています。抽選を行いますか」「いや、会場に余裕があるなら、希望者全員に参加してもらいたいんだ。ただ、講師一人で対応できるかどうか。まず先生のご意向を伺ってくれる」「はい、事情を説明してみます」 最初に誰に何を尋ねるか。 講師に全員を受け入れられるか聞く 希望者に辞退できるか聞く 係員に抽選を頼む 会場に中止の連絡をする The key uncertainty is the instructor’s ability to manage the larger group.
「$町での調査について、天気予報によると$天が予想されています。屋内の聞き取りだけは予定どおりですが、外での人数の記録は来週に回します。聞き取りの担当者は、延期になった班から一人ずつ応援を頼んでください」 聞き取りの担当者は何をするか。 他の班に人を出してもらう 外の人数を今日記録する 聞き取りを来週に延ばす 全員に中止を知らせる Only outdoor data collection is postponed. Interviewers should request helpers.
「$係から、$決を一枚にまとめてほしいと言われたんですが、これ以上文字を小さくすると読みにくくなってしまって」「具体例まで入れる必要はないでしょう。数字は残して、例は当日口頭で紹介することにしては」「なるほど、そうします」 どのように書類を直すか。 数字を残して例を省く 数字も例も消す 文字をさらに小さくする 例だけ残す The accepted suggestion separates spoken examples from the written figures.
「$市で開かれた催し、参加者は去年の半分だそうですね」「今年は定員を減らしましたからね。こちらが意外だったのは、申し込みが始まったその日に、全ての枠が埋まったことです。去年は前日まで空きがあったんですよ」 話し手が驚いたのは何か。 受け付けた初日に定員に達したこと 定員が半分になったこと 去年は満員にならなかったこと 申し込みが一日延期されたこと 意外だったのは highlights unexpectedly rapid booking, not the smaller headcount.
「新しい$品の$項が話題になっていますね」「ええ。でも開発中、一番議論になったのは、使い始めるまでの手順をどれだけ減らせるかでした。説明書がなくても操作できるものにしたかったので」 開発時に最も重視したことは何か。 初めて使うときの分かりやすさ $項に対する評判 説明書のページ数 宣伝の量 Public discussion concerns one feature, but developers focused on ease of setup.
「$人さんが$会の司会を引き受けたそうですね。人前で話すのが好きだからですかね」「いや、むしろ苦手だそうです。ただ、それを理由に断ってばかりいては、いつまでも自信がつかないと言っていました」 引き受けた動機は何か。 苦手なことに挑戦して自信をつけたい 得意な話術を見せたい 頼まれると断れない 多くの人に名前を覚えてほしい The role is a chance to overcome a weakness through practice.
「$業で試している勤務時間の変更ですが、社員の満足度は上がっています。一方で、取引先からは、日によって窓口が変わると困るという声もあります。導入自体を取りやめるより、連絡先を一本化するのが先でしょう」 何を提案しているか。 問い合わせ先を一つにする 勤務時間を元に戻す 取引先を変更する 制度を直ちに全部署に広げる The proposal addresses inconsistent contacts while retaining the trial.
「$行で開かれた展示会、また行きたいと思いますか」「作品の質については申し分ないですよ。ただ、作品の背景を知る手がかりが少なくて。専門家でなければ分からない説明ばかりだったのが惜しいですね」 何に不満を感じたか。 一般の人向けの説明が乏しかった 作品の質が低かった 展示点数が少なすぎた 専門的な説明が一切なかった 申し分ない praises the work. 惜しい introduces the inaccessible explanations.
「$週の会議をオンラインにしたのは交通費を抑えるためですか」「結果としてそうなりましたが、それが狙いではないんです。支店ごとに一名しか参加できなかったのを、希望する社員なら誰でも意見が言えるようにしたかったんです」 変更の主な目的は何だったか。 意見を述べる機会を広げる 旅費を削減する 代表者を一人に絞る 会議の回数を減らす Lower travel costs were a side effect rather than the original objective.
「$話に関する今回の調査、回答数は前回の倍になりましたね」「ええ。もっとも、今回はインターネットだけで受け付けたでしょう。年齢の分布が前回とかなり違っていますから、単純に比べるわけにはいきませんね」 比較する際の問題は何か。 回答者の年齢構成が変化した 回答数が減少した 調査のテーマが分からない 同じ人が二回答えた The changed method affected the age mix. A greater number of replies does not resolve that.
$策の案について、費用の話ばかりが先に出ています。もちろん予算には限りがあります。ただ、何も変えなかった場合にも、社員が離れて新しい人を採用し直すなどの費用が発生するかもしれません。少なくとも、実施する場合だけに費用がかかるという見方は改めたいですね。 話し手が言いたいことは何か。 実施しない場合の費用も考慮すべきだ 予算を考慮する必要はない 社員の採用はすぐに中止すべきだ 現在の計画なら必ず費用がなくなる Both acting and doing nothing may have costs.
私が$話について取材するとき、事前に細かく質問を準備はしますが、その順番にはあまりこだわりません。相手が話している途中で、一瞬言葉を探すことがあるでしょう。そういうところにこそ、こちらが予想もしなかった重要な話が隠れているものです。 取材で大切にしているのは何か。 相手の反応に応じて話を掘り下げること 質問を一切準備しないこと 問いを必ず予定どおりに進めること 相手の話をなるべく短く切り上げること Preparation is useful, but following unexpected cues allows new information to emerge.
$市の利用時間を延ばしてほしいという要望に応え、先月、一時間遅くまで開けてみました。閉館前にいらした方の数だけを見ると、決して多くはありません。ただ、早い時間から来た方が以前より長く滞在できたという点も、判断材料に含めるべきでしょう。 話し手が強調しているのは何か。 新たに来た人以外にも延長の利点があった 利用者が少ないのですぐ中止すべきだ 早く閉めるほど滞在時間が長くなる 利用者が全員閉館直前に来るようになった Earlier arrivals could stay longer. Counting late arrivals alone misses that effect.
$国で働き始めた当初、分からない表現があると、会話を止めるのが申し訳なくて黙っていました。ところが、後で仕事をやり直すほうが、結局相手にずっと大きな負担をかけていたんですよ。その場で聞くことも、相手への配慮になると気づいたわけです。 話し手は何に気づいたか。 疑問をすぐ確認することが相手のためにもなる 会話を止めないことが最優先だ 仕事を一人でやり直すべきだ 言葉の意味は後で必ず分かる Avoiding interruptions caused larger problems than a timely question.
$会、私が出ないことには始められないって？ 返事として最もよいものはどれか。 ええ、最初のご挨拶をお願いしていますので。 ええ、もう終わりましたから。 いいえ、昨日は欠席しました。 ないことには marks necessary participation. The opening greeting explains why.
$決の修正、今日中にとは言いませんが。 返事として最もよいものはどれか。 明日の午前中でしたらいかがでしょうか。 では今日中でなければいけませんね。 直す必要はないんですね。 The softened deadline invites negotiation about the next day.
$品の件、直せるものなら自分で直したいんだけど。 返事として最もよいものはどれか。 やっぱり専門の人に頼むしかないかな。 自分で直せてよかったね。 もう直したから頼まないんだね。 ものなら suggests a desired but difficult action.
$業への連絡、もう少しで忘れるところだったよ。 返事として最もよいものはどれか。 思い出してよかったね。 結局忘れたままなんだね。 じゃ、思い出さないほうがいいね。 ところだった describes a near miss, implying the speaker remembered.
$人さんの案、検討する余地がないわけじゃないね。 返事として最もよいものはどれか。 では、もう少し詳しく聞いてみましょう。 では、検討せずに捨てるしかありませんね。 はい、もう採用が決まったんですね。 The double negative allows further consideration without guaranteeing adoption.
$行出張、私に代わっていただくわけにはいきませんか。 返事として最もよいものはどれか。 日程によっては可能ですが、いつですか。 ええ、代わってくださって助かりました。 代わりに行ってくれたんですね。 A polite request for a substitute calls for an answer about availability.
$係にこの件をお伝えしそびれまして。 返事として最もよいものはどれか。 では、私から伝えておきましょうか。 早速伝えていただいて助かりました。 もうご存じだと確認できたんですね。 しそびれる means missing the opportunity to do something.
$市にしては、今日はずいぶんすいてるね。 返事として最もよいものはどれか。 いつもはもっと混んでるのにね。 ほんと、いつも以上に人が多いね。 いつ来ても同じ混み方だね。 にしては presents fewer visitors than expected.
$週まで引き受けた以上、途中で投げ出すわけにはいかないよ。 返事として最もよいものはどれか。 じゃ、私にも手伝わせて。 もうやめるって決めたんだね。 まだ引き受けてないんだね。 The speaker feels committed, so an offer of help fits.
「来月の$会ですが、会場は三つ候補があります。駅前のホールは百人入れますが、予算を二万円超えます。$市も百人で予算内ですが、駅から歩いて二十分です。ホテルの部屋は駅に近くて安いですが、八十人が限度です」「九十人は入れたいですね。交通の便については、無料の送迎車が一台使えるそうですよ」「では、予算も変えずに済みますね。そちらで進めましょう」 どの案に決まったか。 $市を使い車で送迎する 駅前のホールに予算を追加する ホテルで人数を減らす ホテルを二部屋借りる Only the second proposal fits at least ninety people within budget. Transport resolves access.
「$行への出張、どうしますか。朝の列車なら会議開始の十分前に着きます。昼の飛行機は安いけれど、会議には間に合いません。前日の夜のバスなら朝着きますし、宿泊費もかかりません」「前日は$町で夜遅くまで仕事があるんです」「それなら、会議を午後にずらせないか聞きますか」「いえ、皆さんの予定を変えるわけにはいきません。十分あれば何とかなるでしょう」 出張する人はどうするか。 当日の朝に列車で行く 当日の昼に飛行機で行く 前夜にバスに乗る 会議を午後に移す The prior commitment rules out the night bus. Keeping the meeting time leaves the morning train.`
];
function listening(i,f,add){
 const items=listenData[i].split('\n');
 const fill=s=>s.replace(/\$([^\s\x00-\x7F。、！？「」]{1})(い(?=[0-4])|(?<=色)い)?([0-4]?)/gu,(_,x,t,n)=>{
    const key=x+(t||'');
    assert(scenes[key],key);
    return select(scenes[key],f+Number(n));
 });
 for(const [j,row] of items.entries()){
    const [passage,ask,...r]=row.split(' '),k=j<8?'Task comprehension':j<15?'Key detail':j<19?i<2?'Situation and expression':'Main idea':i===3&&j>=28?'Integrated listening':'Quick response';
    const count=k==='Quick response'||k==='Situation and expression'?3:4;
    const p=fill(passage),a=fill(ask),o=r.slice(0,count).map(fill),why=r.slice(count).join(' ');
    add('Listening',k,p,a,o,why,{spoken:k==='Quick response'?p:a+' '+p+' '+a});
 }
}
function make(level,form){
 const i=sets.indexOf(level),paper=[];
 const add=(kind,type,passage,ask,options,why,extra={})=>{
    assert([3,4].includes(options.length)&&options.length===new Set(options).size&&[passage,ask,...options,why].every(s=>s&&s.trim()&&!s.includes('$')),JSON.stringify({level,form,passage,ask,options,why}));
    paper.push({kind,type,passage,ask,options,why,...extra});
 };
 vocabulary(i,form,add);
 grammar(i,form,add);
 reading(i,form,add);
 listening(i,form,add);
 assert.deepEqual(['Vocabulary','Grammar','Reading','Listening'].map(k=>paper.filter(q=>q.kind===k).length),lengths[i]);
 assert.equal(new Set(paper.map(q=>q.passage+'#'+q.ask)).size,paper.length);
 return paper;
}
export default Object.fromEntries(sets.map(level=>[level,Array.from({length:5},(_,f)=>make(level,f))]));
