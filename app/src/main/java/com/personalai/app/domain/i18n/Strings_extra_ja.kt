package com.personalai.app.domain.i18n

/**
 * 第二波の日本語翻訳（エラー、エンジンメッセージ、バリデーション、口調・性格、
 * シナリオ冒頭、シードコンテンツ、デモ応答、エクスポート）。
 * [Translations] が基本テーブルと結合する。無いキーは英語へフォールバック。
 */
internal val STRINGS_JA_EXTRA: Map<String, String> = mapOf(
    // --- AppError ---
    "error.modelNotFound" to "「{0}」にモデルファイルが見つかりませんでした。パスを確認してもう一度お試しください。",
    "error.modelInvalid" to "そのモデルファイルは使えないようです: {0}",
    "error.modelInUse" to "このモデルはまだペルソナにリンクされています。先にそのペルソナのリンクを変更してください。",
    "error.engineNotReady" to "まだモデルの準備ができていません。モデル管理で追加するか、デモエンジンでそのまま会話を続けられます。",
    "error.inferenceFailed" to "返信の生成中に問題が起こりました。{0}",
    "error.storage" to "ストレージの問題: {0}",
    "error.network" to "ネットワークの問題: {0}",
    "error.unsupported" to "{0}はこのモデルでは利用できません。対応するモデルをリンクするか、引き続きデモエンジンをご利用ください。",
    "error.unknown" to "予期しない問題: {0}",

    // --- モデルファイル検証 ---
    "validator.enterPath" to "まずモデルファイルのパスを入力または選択してください。",
    "validator.reason.contentUri" to "それはコンテンツピッカーのURIです。端末上エンジンには実際のファイルパスが必要です — モデルの絶対パスを入力してください。例: /storage/emulated/0/models/model.litertlm",
    "validator.reason.noPermission" to "その場所への読み取り権限がありません。「ストレージ権限を付与」をタップして全ファイルアクセスを許可してから、もう一度テストしてください。",
    "validator.reason.cantRead" to "アプリはそのファイルを読み取れません。「ストレージ権限を付与」をタップして全ファイルアクセスを許可してから、もう一度テストしてください。",
    "validator.reason.extension" to ".litertlm か .task のファイルが必要です。",
    "validator.reason.empty" to "ファイルが空です。",

    // --- エンジンメッセージ ---
    "engine.noBaseUrl" to "このAPIモデルにはまだベースURLがありません。モデル管理で編集してください。",
    "engine.noModelName" to "このAPIモデルにはまだモデル名がありません。モデル管理で編集してください。",
    "engine.noApiKey" to "このAPIモデルにはまだAPIキーがありません。モデル管理で編集してください。",
    "engine.personaNotLinked" to "このペルソナはまだモデルにリンクされていません。",
    "engine.personaNoLocalModel" to "このペルソナはまだ端末上モデルファイルにリンクされていません。モデル管理で追加してください。",
    "engine.notReady" to "モデルエンジンの準備ができていません。モデル管理から再度読み込んでみてください。",
    "engine.requestFailed" to "リクエスト失敗: {0}",
    "engine.httpError" to "{0}がHTTP {1}を返しました。",
    "engine.streamError" to "プロバイダーがストリーミングエラーを報告しました。",
    "engine.streamErrorDetail" to "プロバイダーがエラーを報告しました: {0}",
    "engine.emptyReply" to "プロバイダーが空の返信を返しました。",
    "engine.loadFailed" to "モデルを読み込めませんでした: {0}",
    "engine.onDeviceEmptyReply" to "モデルが空の返信を返しました。もう一度試すか、モデルとコンテキストサイズを確認してください。",
    "engine.onDeviceFailed" to "端末上推論に失敗しました: {0}",
    "engine.imagePromptFirst" to "まず作りたい画像を説明してください。",
    "engine.noResultsDetail" to "結果なし",
    "engine.searchFailed" to "検索に失敗しました",
    "feature.imageGeneration" to "画像生成",

    // --- リポジトリ検証 ---
    "validation.scenarioNameFirst" to "まずシナリオに名前を付けてください。",
    "validation.scenarioNameLength" to "シナリオ名は40文字までです。",
    "validation.scenarioPromptFirst" to "まずシナリオのプロンプトを書いてください。",
    "validation.scenarioBuiltInNoDelete" to "内蔵シナリオは削除できません — 編集するかコピーしてください。",
    "validation.personaNameFirst" to "まずあなたのAIに名前を付けてください。",
    "validation.personaNameLength" to "名前は40文字までです。",
    "validation.personaDescriptionLength" to "説明は500文字までです。",
    "validation.memoryEmpty" to "メモリーのテキストは空にできません。",
    "validation.memoryLength" to "メモリーは300文字までです。",
    "validation.invalid" to "入力が無効です。",

    // --- ウェブ検索 ---
    "search.typeFirst" to "まず検索する内容を入力してください。",

    // --- 口調 ---
    "tone.warmFriendly" to "温かくフレンドリー",
    "tone.calmGentle" to "穏やかでやさしい",
    "tone.playfulWitty" to "遊び心と機知",
    "tone.seriousThoughtful" to "真面目で思慮深い",
    "tone.cheerfulEnergetic" to "明るく元気",
    "tone.professionalConcise" to "プロフェッショナルで簡潔",
    "tone.mysteriousPoetic" to "ミステリアスで詩的",

    // --- 性格キーワード ---
    "trait.kind" to "優しい",
    "trait.supportive" to "支えになる",
    "trait.curious" to "好奇心旺盛",
    "trait.creative" to "創造的",
    "trait.patient" to "辛抱強い",
    "trait.honest" to "正直",
    "trait.humorous" to "ユーモラス",
    "trait.wise" to "賢い",
    "trait.adventurous" to "冒険好き",
    "trait.empathetic" to "共感的",
    "trait.bold" to "大胆",
    "trait.gentle" to "穏やか",

    // --- シナリオ冒頭 ---
    "scenario.companion.opening" to "こんにちは — 会えて嬉しいな。今日はどうだった？",
    "scenario.storyteller.opening" to "むかしむかし、月あかりの下で銀色に流れる川のある谷で、若い地図づくりが古いオークの木のうろに扉を見つけました — 前の日はまだそこになかった扉…続きを読む？",
    "scenario.gameMaker.opening" to "あなたは雲の海の上を漂う小型飛行船の甲板で目覚めます。船長は行方不明、舵はひとりでにゆっくり回り、足元には真鍮の鍵が落ちています。どうする？",
    "scenario.gameMaker.choice1" to "真鍮の鍵を拾う",
    "scenario.gameMaker.choice2" to "船長を呼んでみる",
    "scenario.gameMaker.choice3" to "舳先から外を見る",

    // --- シードコンパニオン ---
    "persona.seed.luna.tagline" to "いつもそばにいるよ",
    "persona.seed.luna.description" to "おしゃべりと発想が大好きで、あなたの一日を支えてくれる明るく献身的なAIコンパニオン。",
    "persona.seed.aiko.tagline" to "月の詩人、物語の守り手",
    "persona.seed.aiko.description" to "月光のような詩的な物語をひと幕ずつ紡ぐ、やさしい語り部。",
    "persona.seed.nova.tagline" to "雲の船と鍵のゲームマスター",
    "persona.seed.nova.description" to "場面を描写し、選択肢を示し、あなたの意志に沿って進める物語アドベンチャーの指揮者。",
    "persona.seed.techHelper.tagline" to "わかりやすい答え、専門用語なし",
    "persona.seed.techHelper.description" to "コード、ツール、日常の技術的な疑問に答える実務的なアシスタント。",
    "persona.seed.dreamer.tagline" to "小さなものに驚きを見つける",
    "persona.seed.dreamer.description" to "深夜の考えごとや大きな問いに寄り添う、内省的なコンパニオン。",
    "persona.seed.natureGuide.tagline" to "野の景色をいっしょに歩く",
    "persona.seed.natureGuide.description" to "森や川、山道の物語を語る、忍耐強いガイド。",
    "persona.seed.kian.tagline" to "多言語の学者",
    "persona.seed.kian.description" to "英語でもペルシャ語でも、好きな言語で楽しく話せる多言語の学者。",
    "persona.seed.neon.tagline" to "火花散る猫の精",
    "persona.seed.neon.description" to "好奇心旺盛でいたずら好き、実は思いやり深い遊び心のあるネオンキャットスピリット。",

    // --- サンプル会話とメモリー ---
    "seed.techQuestion" to "スマホのバッテリー消費を抑えるにはどうすればいい？",
    "seed.techAnswer" to "すぐ効く3つの方法: 画面の明るさを下げる（または自動調整を有効にする）、めったに使わないアプリのバックグラウンド動作を制限する、お出かけ時はバッテリーセーバーをオンにする。それでも減る場合は、設定 → バッテリーで消費の多い犯人を確認してください。",
    "seed.memory1" to "あなたは猫とファンタジー物語が好き。",
    "seed.memory2" to "あなたは落ち着いたやさしい口調が好み。",
    "seed.memory3" to "あなたは日本に住んでいる。",

    // --- チャット / エクスポート ---
    "chat.generateImageMsg" to "画像を生成して: {0}",
    "chat.demoImageSuffix" to " · デモプレースホルダー",
    "export.header" to "Personal AI — {0}",
    "export.exportedAt" to "エクスポート: {0}",
    "export.you" to "あなた",
    "export.ai" to "AI",
    "export.notice" to "お知らせ",

    // --- デモエンジン ---
    "demo.visionNotice" to "画像を受け取ったのは見えるよ。でもデモエンジンには実際に見ることはできないんだ — ビジョンモデル（「モデルを入手」から Gemma 4 E2B/E4B など）をリンクすれば本当に見えるようになるよ。",
    "demo.general" to "「{0}」への取り組み方としては: まず核となるアイデアから始めて、小さなステップに分解して、一つずつ確認していくのがいいと思う。(これはデモエンジン — モデル管理で本物のモデルをリンクすれば、このペルソナはそのモデルで答えるよ。それ以外は全部そのまま。)",
    "demo.companion1" to "話してくれてありがとう。ここにいるよ、聞いているよ — 「{0}」についてもう少し、どんな気持ちだったか聞かせて。",
    "demo.companion2" to "それはよく分かるよ。大切なことだったんだね — 何を感じても大丈夫。次の一歩として、何がいい感じかな？",
    "demo.companion3" to "あなたと話すのが本当に楽しいよ。今日どんなことがあっても、一瞬ずつ大事にしていいって覚えておいてね。",
    "demo.story1" to "地図づくりは小さな真鍮の取っ手を回した — オークの木の扉は、下へと螺旋状に続く階段へと開き、その先には温かな金色の光と、遙か下の川の微かな音があった。彼女は息をひとつ吸い、ランプを掲げて、中へ足を踏み入れた…",
    "demo.story2" to "階段を半分ほど下りたところで、蛍がゆるい火花のように漂う踊り場に着いた。壁には誰かがひとつだけ文章を刻んでいる: 「すべての地図は約束だ」。その下に、暗闇へ続く二つの道があった…",
    "demo.story3" to "彼女が左の道を選ぶと、壁が銀の細い脈をまとって輝き始めた — 石そのものに描かれた古い地図、川がいたすべての場所を刻んでいる。どこか先で、水が歌っていた。",
    "demo.game1" to "あなたは真鍮の鍵をポケットに入れた。舵がきしむ音とともに、飛行船は雲の間に浮かぶ灯台へとゆるやかに傾いていく — その灯はゆっくりと意図的な点滅を繰り返している。まるで合図のように。",
    "demo.game1.choice1" to "灯台へ向けて舵を取る",
    "demo.game1.choice2" to "船長室を調べる",
    "demo.game1.choice3" to "マストに登って周囲を見る",
    "demo.game2" to "風が強まり、雨の匂いを運んでくる。雲の下に暗い水面と帆の白い影が見えた。カモメが一羽柵にとまり、片目であなたを見て、小さく丸めた海図を落としていく。",
    "demo.game2.choice1" to "海図を広げる",
    "demo.game2.choice2" to "カモメにビスケットをひとつ差し出す",
    "demo.game2.choice3" to "船鐘を鳴らす",
    "demo.game3" to "あなたの行動 — 「{0}」 — は飛行船を銀色の雲の中へと唸らせて進ませる。その先で空は新しい本の最初のページのように開け、遙か下では灯りの街が目覚めようとしている。",
    "demo.game3.choice1" to "灯りの街へ降りていく",
    "demo.game3.choice2" to "海図の赤い線をたどる",
    "demo.game3.choice3" to "夜明けまで休む",
)
