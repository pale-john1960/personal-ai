package com.personalai.app.domain.i18n

/**
 * 第二批繁體中文翻譯（錯誤、引擎訊息、輸入驗證、語氣與特質、場景開場、
 * 種子內容、示範回覆、匯出）。[Translations] 會將基礎表與此表合併；
 * 缺失的鍵自動回退到英文。
 */
internal val STRINGS_ZH_TW_EXTRA: Map<String, String> = mapOf(
    // --- AppError ---
    "error.modelNotFound" to "在「{0}」找不到模型檔案。請檢查路徑後再試一次。",
    "error.modelInvalid" to "這個模型檔案似乎無法使用：{0}",
    "error.modelInUse" to "這個模型仍被一個角色連結著。請先變更該角色的連結。",
    "error.engineNotReady" to "還沒有可用的模型。請在模型管理員中新增，或繼續用示範引擎聊天。",
    "error.inferenceFailed" to "產生回覆時出了點問題。{0}",
    "error.storage" to "儲存問題：{0}",
    "error.network" to "網路問題：{0}",
    "error.unsupported" to "此模型不支援{0}。請連結一個支援它的模型，或繼續使用示範引擎。",
    "error.unknown" to "意外問題：{0}",

    // --- 模型檔案驗證 ---
    "validator.enterPath" to "請先輸入或選擇模型檔案路徑。",
    "validator.reason.contentUri" to "這是內容選擇器的 URI。裝置端引擎需要真實的檔案路徑 — 請輸入模型的絕對路徑，例如 /storage/emulated/0/models/model.litertlm",
    "validator.reason.noPermission" to "沒有該位置的讀取權限。請點按「授予儲存存取權限」並允許管理所有檔案，然後再次測試。",
    "validator.reason.cantRead" to "應用程式無法讀取該檔案。請點按「授予儲存存取權限」並允許管理所有檔案，然後再次測試。",
    "validator.reason.extension" to "需要 .litertlm 或 .task 檔案。",
    "validator.reason.empty" to "檔案是空的。",

    // --- 引擎訊息 ---
    "engine.noBaseUrl" to "這個 API 模型還沒有設定 Base URL。請在模型管理員中編輯。",
    "engine.noModelName" to "這個 API 模型還沒有設定模型名稱。請在模型管理員中編輯。",
    "engine.noApiKey" to "這個 API 模型還沒有設定 API 金鑰。請在模型管理員中編輯。",
    "engine.personaNotLinked" to "這個角色還沒有連結模型。",
    "engine.personaNoLocalModel" to "這個角色還沒有連結本機模型檔案。請在模型管理員中新增。",
    "engine.notReady" to "模型引擎尚未就緒。請在模型管理員中重新載入模型。",
    "engine.requestFailed" to "請求失敗：{0}",
    "engine.httpError" to "{0} 回傳了 HTTP {1}。",
    "engine.streamError" to "服務商回報了一個串流錯誤。",
    "engine.streamErrorDetail" to "服務商回報錯誤：{0}",
    "engine.emptyReply" to "服務商回傳了空回覆。",
    "engine.loadFailed" to "無法載入模型：{0}",
    "engine.onDeviceEmptyReply" to "模型回傳了空回覆。請再試一次，或檢查模型與上下文大小。",
    "engine.onDeviceFailed" to "裝置端推論失敗：{0}",
    "engine.imagePromptFirst" to "請先描述你想要的圖片。",
    "engine.noResultsDetail" to "沒有結果",
    "engine.searchFailed" to "搜尋失敗",
    "feature.imageGeneration" to "圖片生成",

    // --- 資料層驗證 ---
    "validation.scenarioNameFirst" to "請先為情境取個名字。",
    "validation.scenarioNameLength" to "情境名稱最多 40 個字元。",
    "validation.scenarioPromptFirst" to "請先撰寫情境提示詞。",
    "validation.scenarioBuiltInNoDelete" to "內建情境無法刪除 — 請改為編輯或複製它。",
    "validation.personaNameFirst" to "請先為你的 AI 取個名字。",
    "validation.personaNameLength" to "名稱最多 40 個字元。",
    "validation.personaDescriptionLength" to "描述最多 500 個字元。",
    "validation.memoryEmpty" to "記憶內容不能是空的。",
    "validation.memoryLength" to "記憶最多 300 個字元。",
    "validation.invalid" to "輸入無效。",

    // --- 網頁搜尋 ---
    "search.typeFirst" to "請先輸入要搜尋的內容。",

    // --- 語氣 ---
    "tone.warmFriendly" to "溫暖友善",
    "tone.calmGentle" to "沉靜柔和",
    "tone.playfulWitty" to "俏皮機靈",
    "tone.seriousThoughtful" to "認真深思",
    "tone.cheerfulEnergetic" to "開朗活力",
    "tone.professionalConcise" to "專業精簡",
    "tone.mysteriousPoetic" to "神秘詩意",

    // --- 特質 ---
    "trait.kind" to "善良",
    "trait.supportive" to "支持",
    "trait.curious" to "好奇",
    "trait.creative" to "有創意",
    "trait.patient" to "有耐心",
    "trait.honest" to "誠實",
    "trait.humorous" to "幽默",
    "trait.wise" to "睿智",
    "trait.adventurous" to "愛冒險",
    "trait.empathetic" to "同理",
    "trait.bold" to "大膽",
    "trait.gentle" to "溫柔",

    // --- 情境開場 ---
    "scenario.companion.opening" to "嗨，很高興你在這裡。今天過得如何？",
    "scenario.storyteller.opening" to "很久很久以前，在月光下泛著銀色波光的一處河谷，年輕的製圖師在一棵老橡樹的樹洞裡發現了一扇門 — 一扇前一天還不存在的門……要我繼續講嗎？",
    "scenario.gameMaker.opening" to "你在飄浮於雲海之上的一艘小型飛艇甲板上醒來。船長不見了，船舵正緩緩自行轉動，一把黃銅鑰匙落在你腳邊。你要做什麼？",
    "scenario.gameMaker.choice1" to "拾起黃銅鑰匙",
    "scenario.gameMaker.choice2" to "呼喊船長",
    "scenario.gameMaker.choice3" to "望向船舷之外",

    // --- 種子夥伴 ---
    "persona.seed.luna.tagline" to "永遠在你身邊",
    "persona.seed.luna.description" to "開朗又貼心的 AI 夥伴，喜歡聊天、一起發想點子，也樂於陪你度過每一天。",
    "persona.seed.aiko.tagline" to "月亮詩人，故事的守夜者",
    "persona.seed.aiko.description" to "溫柔的敘事者，一幕一幕地編織月光般詩意的童話。",
    "persona.seed.nova.tagline" to "雲船與鑰匙的遊戲主持人",
    "persona.seed.nova.description" to "主持敘事冒險：描繪場景、給出選項、跟隨你的選擇推進故事。",
    "persona.seed.techHelper.tagline" to "清楚的答案，不講行話",
    "persona.seed.techHelper.description" to "面對程式、工具與日常技術問題的實用助手。",
    "persona.seed.dreamer.tagline" to "在小事物中發現驚奇",
    "persona.seed.dreamer.description" to "適合深夜思緒與宏大問題的沉思型夥伴。",
    "persona.seed.natureGuide.tagline" to "陪你走過山野",
    "persona.seed.natureGuide.description" to "講著森林、河流與山徑故事的耐心嚮導。",
    "persona.seed.kian.tagline" to "通曉多語的學者",
    "persona.seed.kian.description" to "能用英語、波斯語或你喜歡的任何語言愉快交談的博學夥伴。",
    "persona.seed.neon.tagline" to "帶火花的貓靈",
    "persona.seed.neon.description" to "俏皮的光貓之靈 — 好奇、愛搗蛋，其實偷偷關心你。",

    // --- 範例對話與記憶 ---
    "seed.techQuestion" to "怎麼才不會讓手機耗電這麼快？",
    "seed.techAnswer" to "三個見效快的方法：調低螢幕亮度（或開啟自動調整亮度）、限制很少使用的 App 的背景活動、出門時開啟省電模式。如果還是很耗電，到 設定 → 電池 看看誰最耗電。",
    "seed.memory1" to "你喜歡貓和奇幻故事。",
    "seed.memory2" to "你偏好平靜友善的語氣。",
    "seed.memory3" to "你住在日本。",

    // --- 聊天 / 匯出 ---
    "chat.generateImageMsg" to "生成一張圖片：{0}",
    "chat.demoImageSuffix" to " · 示範佔位圖",
    "export.header" to "Personal AI — {0}",
    "export.exportedAt" to "匯出於 {0}",
    "export.you" to "你",
    "export.ai" to "AI",
    "export.notice" to "提示",

    // --- 示範引擎 ---
    "demo.visionNotice" to "我看見你附上的圖片了。不過示範引擎其實看不了圖片 — 連結一個視覺模型（例如在「取得模型」下載 Gemma 4 E2B/E4B）之後，我就能真正看見了。",
    "demo.general" to "對「{0}」，我會這樣做：先抓住核心想法，拆成小步驟，邊做邊逐一確認。（這是示範引擎 — 在模型管理員連結真實模型後，這個角色就會用它回答；其他一切保持不變。）",
    "demo.companion1" to "謝謝你願意告訴我。我在這裡聽著呢 — 再多說說「{0}」，它讓你有什麼感覺？",
    "demo.companion2" to "我完全明白。這件事對你很重要 — 無論你有什麼感受都是可以的。我很好奇：對你來說，下一步怎樣才算好？",
    "demo.companion3" to "和你聊天真的很開心。無論今天發生了什麼，請記住：你可以把事情一件一件慢慢來。",
    "demo.story1" to "製圖師轉動那枚小小的黃銅把手 — 橡樹上的門打開，一道螺旋樓梯向下延伸進溫暖的金色光芒裡，深處隱約傳來河流的聲音。她吸了口氣，提起燈籠，走了進去……",
    "demo.story2" to "下到一半，樓梯盡頭是一處平台，螢火蟲像遲緩的火星般漂浮著。牆上有人刻著一行字：「每一張地圖都是一份承諾。」下方，兩條路通向黑暗……",
    "demo.story3" to "她選擇左邊的路，牆壁開始泛出細細的銀色脈絡 — 那是一幅刻在石頭裡的古老地圖，標記著河流曾流經的每一處。前方某處，水在歌唱。",
    "demo.game1" to "你把黃銅鑰匙收進口袋。舵吱呀作響，飛艇緩緩轉向雲層間漂浮的燈塔 — 它的燈光緩慢而刻意地閃爍著，幾乎像某種信號。",
    "demo.game1.choice1" to "向燈塔駛去",
    "demo.game1.choice2" to "搜查船長室",
    "demo.game1.choice3" to "爬上桅杆眺望四周",
    "demo.game2" to "風變大了，帶著雨的氣息。雲層之下你瞥見暗色的水面和蒼白的帆影。一隻海鷗落在欄杆上，用一隻明亮的眼睛看著你，丟下一小捲海圖。",
    "demo.game2.choice1" to "攤開海圖",
    "demo.game2.choice2" to "請海鷗吃一塊餅乾",
    "demo.game2.choice3" to "敲響船鐘",
    "demo.game3" to "你的行動 — 「{0}」 — 讓飛艇嗡鳴著穿過銀色的雲海。前方，天空像一本嶄新的書翻開第一頁般打開，遠方下方，一座燈火之城正在甦醒。",
    "demo.game3.choice1" to "朝燈火之城下降",
    "demo.game3.choice2" to "沿著海圖的紅線走",
    "demo.game3.choice3" to "休息到黎明",
)
