#!/usr/bin/env python3
"""Generates res/values*/strings.xml for every supported language.

Single source of truth for every user-visible string. One row per string,
one column per language.

Adding a language:
  1. add a column (tag) to LANGUAGES below,
  2. add the translation to every row (same order),
  3. run `python3 scripts/gen_strings.py`.

Rows are (key, en, ja, fa, zh-CN, zh-TW). Android escapes are applied here,
so write plain text (apostrophes are fine).
"""
import os
import re
import sys

ROOT = os.path.join(os.path.dirname(__file__), "..", "app", "src", "main", "res")
LANGUAGES = ["en", "ja", "fa", "zh-CN", "zh-TW"]
DIRS = {"en": "values", "ja": "values-ja", "fa": "values-fa",
        "zh-CN": "values-zh-rCN", "zh-TW": "values-zh-rTW"}

ROWS = []


def add(key, en, ja, fa, zhs, zht):
    ROWS.append((key, en, ja, fa, zhs, zht))


# ---------------------------------------------------------------- common
add("app_name", "Personal AI", "パーソナルAI", "هوشمند شخصی", "个人AI", "個人AI")
add("ok", "OK", "OK", "تأیید", "确定", "確定")
add("cancel", "Cancel", "キャンセル", "لغو", "取消", "取消")
add("delete", "Delete", "削除", "حذف", "删除", "刪除")
add("save", "Save", "保存", "ذخیره", "保存", "儲存")
add("done", "Done", "完了", "انجام شد", "完成", "完成")
add("close", "Close", "閉じる", "بستن", "关闭", "關閉")
add("retry", "Retry", "再試行", "تلاش دوباره", "重试", "重試")
add("back", "Back", "戻る", "بازگشت", "返回", "返回")
add("copy", "Copy", "コピー", "کپی", "复制", "複製")
add("copied", "Copied to clipboard", "クリップボードにコピーしました", "در کلیپ‌بورد کپی شد", "已复制到剪贴板", "已複製到剪貼簿")
add("edit", "Edit", "編集", "ویرایش", "编辑", "編輯")
add("change", "Change", "変更", "تغییر", "更改", "變更")
add("loading", "Loading…", "読み込み中…", "در حال بارگذاری…", "加载中…", "載入中…")
add("refresh", "Refresh", "更新", "نوسازی", "刷新", "重新整理")
add("menu", "Menu", "メニュー", "منو", "菜单", "選單")

# ---------------------------------------------------------------- navigation
add("nav_new_chat", "New chat", "新しいチャット", "گفتگوی جدید", "新聊天", "新聊天")
add("nav_companions", "My companions", "マイコンパニオン", "همراهان من", "我的伙伴", "我的夥伴")
add("nav_models", "Model Manager", "モデル管理", "مدیریت مدل", "模型管理", "模型管理")
add("nav_memory", "Memory", "メモリ", "خاطرات", "记忆", "記憶")
add("nav_scenarios", "Scenario Maker", "シナリオ作成", "سازنده سناریو", "场景制作", "場景製作")
add("nav_settings", "Settings", "設定", "تنظیمات", "设置", "設定")
add("nav_about", "About", "このアプリについて", "درباره", "关于", "關於")
add("nav_profile", "Profile", "プロフィール", "پروفایل", "档案", "個人檔案")
add("nav_import_export", "Import / Export", "インポート / エクスポート", "دریافت / خروجی", "导入 / 导出", "匯入 / 匯出")
add("nav_import_export_notice", "Import/Export arrives in a later phase — memories export lives on the Memory screen.",
    "インポート/エクスポートは今後のフェーズで追加されます。メモリのエクスポートはメモリ画面にあります。",
    "وارد/برون‌بری در فاز بعدی اضافه می‌شود — برون‌بری خاطرات در صفحه خاطرات است.",
    "导入/导出将在后续版本加入——记忆导出在记忆页面。",
    "匯入/匯出將在後續版本加入——記憶匯出在記憶頁面。")
add("drawer_online", "Online", "オンライン", "آنلاین", "在线", "線上")

# ---------------------------------------------------------------- chat
add("chat_title", "Chat", "チャット", "گفتگو", "聊天", "聊天")
add("chat_hint", "Write a message…", "メッセージを入力…", "پیامی بنویسید…", "输入消息…", "輸入訊息…")
add("chat_send", "Send", "送信", "ارسال", "发送", "傳送")
add("chat_stop", "Stop", "停止", "توقف", "停止", "停止")
add("chat_attach", "Attach", "添付", "پیوست", "附件", "附加")
add("chat_attach_image", "Attach image", "画像を添付", "پیوست تصویر", "附加图片", "附加圖片")
add("chat_attach_file", "Attach text file", "テキストファイルを添付", "پیوست فایل متنی", "附加文本文件", "附加文字檔案")
add("chat_generate_image", "Generate an image", "画像を生成", "تولید تصویر", "生成图片", "產生圖片")
add("chat_dictate", "Dictate", "音声入力", "گفتار", "语音输入", "語音輸入")
add("chat_speak", "Read aloud", "読み上げる", "بلند بخوان", "朗读", "朗讀")
add("chat_copy_message", "Copy message", "メッセージをコピー", "کپی پیام", "复制消息", "複製訊息")
add("chat_copy_code", "Copy code", "コードをコピー", "کپی کد", "复制代码", "複製程式碼")
add("chat_scroll_to_bottom", "Scroll to latest", "最新へスクロール", "رفتن به پایین", "滚动到最新", "捲動到最新")
add("chat_export_title", "Export chat", "チャットの書き出し", "خروجی گفتگو", "导出聊天", "匯出聊天")
add("chat_export_copy", "Copy transcript", "文字起こしをコピー", "کپی رونوشت", "复制对话记录", "複製對話記錄")
add("chat_export_copied", "Chat transcript copied to clipboard.", "文字起こしをクリップボードにコピーしました。", "رونوشت گفتگو کپی شد.", "对话记录已复制到剪贴板。", "對話記錄已複製到剪貼簿。")
add("chat_image_dialog_title", "Generate an image", "画像を生成", "تولید تصویر", "生成图片", "產生圖片")
add("chat_image_dialog_body", "Describe the image you want. With the demo engine you get a labelled placeholder; real generation unlocks with an image-capable model.",
    "欲しい画像を説明してください。デモエンジンではラベル付きのプレースホルダーが返ります。実際の生成は画像対応モデルで使えます。",
    "تصویر مورد نظر را توصیف کنید. با موتور نمایشی، یک تصویر جایگزین برچسب‌دار می‌گیرید؛ تولید واقعی با مدل تصویرساز فعال می‌شود.",
    "描述你想要的图片。演示引擎会返回带标签的占位图；接入支持图像的模型后即可真正生成。",
    "描述你想要的圖片。示範引擎會回傳帶標籤的佔位圖；接入支援圖像的模型後即可真正生成。")
add("chat_image_request", "Generate an image: %1$s", "画像を生成: %1$s", "تولید تصویر: %1$s", "生成图片：%1$s", "產生圖片：%1$s")
add("chat_image_attached", "Image attached", "画像を添付しました", "تصویر پیوست شد", "已附加图片", "已附加圖片")
add("chat_remove_attachment", "Remove attachment", "添付を削除", "حذف پیوست", "移除附件", "移除附件")
add("chat_manage_models", "Manage models", "モデルを管理", "مدیریت مدل‌ها", "管理模型", "管理模型")
add("chat_waiting_engine", "Waiting for the model…", "モデルを待っています…", "در انتظار مدل…", "正在等待模型…", "正在等待模型…")
add("chat_loading_model", "Loading model — the first reply can take a while…", "モデルを読み込み中 — 最初の返信には時間がかかることがあります…", "در حال بارگذاری مدل — نخستین پاسخ ممکن است طول بکشد…", "正在加载模型——首条回复可能较慢…", "正在載入模型——首條回覆可能較慢…")
add("chat_thinking", "Thinking…", "考え中…", "در حال فکر کردن…", "思考中…", "思考中…")
add("chat_web_search", "Search the web", "ウェブを検索", "جستجو در وب", "搜索网页", "搜尋網頁")
add("chat_you", "You", "あなた", "شما", "你", "你")
add("chat_notice", "Notice", "お知らせ", "اطلاع", "提示", "提示")
add("chat_notice_image_attached", "Image attached — it will be sent with your message.", "画像を添付しました。メッセージと一緒に送信されます。", "تصویر پیوست شد — همراه پیام ارسال می‌شود.", "已附加图片——将随消息一起发送。", "已附加圖片——將隨訊息一起傳送。")
add("chat_notice_image_unreadable", "That image could not be read.", "その画像を読み込めませんでした。", "این تصویر قابل خواندن نبود.", "无法读取该图片。", "無法讀取該圖片。")
add("chat_notice_file_unreadable", "That file could not be read.", "そのファイルを読み込めませんでした。", "این فایل قابل خواندن نبود.", "无法读取该文件。", "無法讀取該檔案。")
add("chat_notice_mic_needed", "Microphone permission is needed for dictation.", "音声入力にはマイクの権限が必要です。", "برای گفتار، دسترسی میکروفون لازم است.", "语音输入需要麦克风权限。", "語音輸入需要麥克風權限。")
add("chat_notice_dictation_unavailable", "Dictation is not available on this device.", "この端末では音声入力を利用できません。", "گفتار روی این دستگاه در دسترس نیست.", "此设备不支持语音输入。", "此裝置不支援語音輸入。")
add("chat_notice_no_results", "No web results — answering without them.", "ウェブ結果がありません — 検索なしで回答します。", "نتیجه‌ای پیدا نشد — بدون جستجو پاسخ می‌دهیم.", "没有搜索结果——将直接回答。", "沒有搜尋結果——將直接回覆。")
add("chat_notice_search_unavailable", "Web search is not available for this model.", "このモデルではウェブ検索を利用できません。", "جستجوی وب برای این مدل در دسترس نیست.", "该模型不支持网页搜索。", "該模型不支援網頁搜尋。")
add("choices_suggested", "Suggested", "候補", "پیشنهادی", "建议", "建議")
add("game_choice_key", "Pick up the brass key", "真鍮の鍵を拾う", "کلید برنجی را بردار", "捡起黄铜钥匙", "撿起黃銅鑰匙")
add("game_choice_call", "Call out for the captain", "船長に声をかける", "ناخدا را صدا بزن", "呼喊船长", "呼喊船長")
add("game_choice_rail", "Climb to the ship's rail", "船の欄干によじ登る", "به نرده کشتی برس", "爬上船舷栏杆", "爬上船舷欄杆")
add("search_results_header", "Web results", "ウェブ検索結果", "نتایج وب", "网页结果", "網頁結果")

# ---------------------------------------------------------------- errors
add("err_empty_reply", "The reply came back empty. Tap Retry to try again.", "返信が空でした。「再試行」をタップしてもう一度お試しください。", "پاسخ خالی برگشت. برای تلاش دوباره «تلاش دوباره» را بزنید.", "回复为空。请点按「重试」再试一次。", "回覆為空。請點按「重試」再試一次。")
add("err_not_linked", "This companion isn't linked to a model yet. Add one in Model Manager.", "このコンパニオンにはまだモデルがリンクされていません。モデル管理で追加してください。", "این همراه هنوز به مدلی متصل نیست. در مدیریت مدل یکی اضافه کنید.", "该伙伴尚未关联模型。请在模型管理中添加。", "該夥伴尚未關聯模型。請在模型管理中新增。")
add("err_model_not_ready", "The model engine is not ready. Try loading it again from Model Manager.", "モデルエンジンの準備ができていません。モデル管理でもう一度読み込んでください。", "موتور مدل آماده نیست. از مدیریت مدل دوباره بارگذاری کنید.", "模型引擎未就绪。请在模型管理中重新加载。", "模型引擎未就緒。請在模型管理中重新載入。")
add("err_search_failed", "Web search failed — answering without it.", "ウェブ検索に失敗しました — 検索なしで回答します。", "جستجوی وب ناموفق بود — بدون جستجو پاسخ می‌دهیم.", "网页搜索失败——将直接回答。", "網頁搜尋失敗——將直接回覆。")
add("err_no_model_for_persona", "Link a model to this companion first.", "先にこのコンパニオンにモデルをリンクしてください。", "ابتدا یک مدل به این همراه متصل کنید.", "请先为此伙伴关联模型。", "請先為此夥伴關聯模型。")
add("error_with_detail", "Something went wrong: %1$s", "問題が発生しました: %1$s", "مشکلی پیش آمد: %1$s", "出现问题：%1$s", "出現問題：%1$s")
add("err_model_not_found", "We couldn't find a model file at \"%1$s\". Check the path and try again.", "モデルファイルが見つかりません（%1$s）。パスを確認してもう一度お試しください。", "فایل مدل در «%1$s» پیدا نشد. مسیر را بررسی کنید و دوباره تلاش کنید.", "找不到模型文件（%1$s）。请检查路径后重试。", "找不到模型檔案（%1$s）。請檢查路徑後重試。")
add("err_model_invalid", "That model file doesn't look usable: %1$s", "そのモデルファイルは利用できないようです: %1$s", "این فایل مدل قابل استفاده نیست: %1$s", "该模型文件似乎不可用：%1$s", "該模型檔案似乎無法使用：%1$s")
add("err_model_in_use", "This model is still linked to a companion. Re-link that companion first.", "このモデルはまだコンパニオンにリンクされています。先にリンクを切り替えてください。", "این مدل هنوز به یک همراه متصل است. ابتدا اتصال آن همراه را تغییر دهید.", "该模型仍关联着一个伙伴。请先为该伙伴更换模型。", "該模型仍關聯著一個夥伴。請先為該夥伴更換模型。")
add("err_engine_not_ready", "No model is ready yet. Add one in Model Manager, or keep chatting with the demo engine.", "まだモデルの準備ができていません。モデル管理で追加するか、デモエンジンで続けてください。", "هنوز مدلی آماده نیست. در مدیریت مدل یکی اضافه کنید یا با موتور نمایشی گفتگو را ادامه دهید.", "还没有可用的模型。请在模型管理中添加，或继续使用演示引擎。", "還沒有可用的模型。請在模型管理中新增，或繼續使用示範引擎。")
add("err_inference_failed", "Something went wrong while generating a reply. %1$s", "返信の生成中に問題が発生しました。%1$s", "هنگام تولید پاسخ مشکلی پیش آمد. %1$s", "生成回复时出现问题。%1$s", "生成回覆時出現問題。%1$s")
add("err_storage", "Storage problem: %1$s", "ストレージの問題: %1$s", "مشکل ذخیره‌سازی: %1$s", "存储问题：%1$s", "儲存問題：%1$s")
add("err_network", "Network problem: %1$s", "ネットワークの問題: %1$s", "مشکل شبکه: %1$s", "网络问题：%1$s", "網路問題：%1$s")
add("err_unknown", "Unexpected problem: %1$s", "予期しない問題: %1$s", "مشکل غیرمنتظره: %1$s", "意外问题：%1$s", "意外問題：%1$s")
add("err_unsupported_feature", "%1$s isn't available with this model. Link a model that supports it, or keep using the demo engine.", "このモデルでは%1$sを利用できません。対応するモデルをリンクするか、デモエンジンをご利用ください。", "%1$s با این مدل در دسترس نیست. یک مدل پشتیبان متصل کنید یا با موتور نمایشی ادامه دهید.", "该模型不支持%1$s。请关联支持该功能的模型，或继续使用演示引擎。", "該模型不支援%1$s。請關聯支援該功能的模型，或繼續使用示範引擎。")
add("err_feature_image", "image generation", "画像生成", "تولید تصویر", "图像生成", "圖像生成")
add("err_missing_base_url", "This API model has no base URL yet. Edit it in Model Manager.", "このAPIモデルにはベースURLがありません。モデル管理で編集してください。", "این مدل API هنوز آدرس پایه ندارد. در مدیریت مدل ویرایش کنید.", "该 API 模型尚未填写接口地址。请在模型管理中编辑。", "該 API 模型尚未填寫介面位址。請在模型管理中編輯。")
add("err_missing_model_name", "This API model has no model name yet. Edit it in Model Manager.", "このAPIモデルにはモデル名がありません。モデル管理で編集してください。", "این مدل API هنوز نام مدل ندارد. در مدیریت مدل ویرایش کنید.", "该 API 模型尚未填写模型名称。请在模型管理中编辑。", "該 API 模型尚未填寫模型名稱。請在模型管理中編輯。")
add("err_missing_api_key", "This API model has no API key yet. Edit it in Model Manager.", "このAPIモデルにはAPIキーがありません。モデル管理で編集してください。", "این مدل API هنوز کلید API ندارد. در مدیریت مدل ویرایش کنید.", "该 API 模型尚未填写 API 密钥。请在模型管理中编辑。", "該 API 模型尚未填寫 API 金鑰。請在模型管理中編輯。")
add("err_image_prompt_required", "Describe the image you want first.", "先に作りたい画像を説明してください。", "ابتدا تصویر مورد نظر را توصیف کنید.", "请先描述你想要的图片。", "請先描述你想要的圖片。")
add("err_model_path_required", "Enter or pick a model file path first.", "先にモデルファイルのパスを入力または選択してください。", "ابتدا مسیر فایل مدل را وارد یا انتخاب کنید.", "请先输入或选择模型文件路径。", "請先輸入或選擇模型檔案路徑。")
add("err_model_bad_type", "Expected a .litertlm or .task file.", ".litertlm または .task ファイルを指定してください。", "فایل باید .litertlm یا .task باشد.", "需要 .litertlm 或 .task 文件。", "需要 .litertlm 或 .task 檔案。")
add("err_model_empty", "The model file is empty.", "モデルファイルが空です。", "فایل مدل خالی است.", "模型文件为空。", "模型檔案是空的。")

# ---------------------------------------------------------------- engine labels
add("engine_demo", "Demo engine", "デモエンジン", "موتور نمایشی", "演示引擎", "示範引擎")
add("engine_on_device", "On-device", "端末内", "روی دستگاه", "本地运行", "本機執行")
add("engine_api", "API", "API", "API", "API", "API")

# ---------------------------------------------------------------- settings
add("settings_title", "Settings", "設定", "تنظیمات", "设置", "設定")
add("settings_general", "General", "一般", "عمومی", "通用", "一般")
add("settings_appearance", "Appearance", "外観", "ظاهر", "外观", "外觀")
add("settings_language", "Language", "言語", "زبان", "语言", "語言")
add("settings_global_prompt", "Global system prompt", "グローバルシステムプロンプト", "پیام سیستمی سراسری", "全局系统提示词", "全域系統提示詞")
add("settings_global_prompt_help", "Prepended before every companion's own prompt — rules for all your AIs.", "各コンパニオンのプロンプトの前に追加されます。すべてのAIへの共通ルールです。", "پیش از پیام هر همراه قرار می‌گیرد — قواعد مشترک همه هوشمندهای شما.", "添加在每个伙伴的提示词之前——对所有 AI 生效的规则。", "加在每個夥伴的提示詞之前——對所有 AI 生效的規則。")
add("settings_chat", "Chat", "チャット", "گفتگو", "聊天", "聊天")
add("settings_copy_mode", "Copy format", "コピー形式", "قالب کپی", "复制格式", "複製格式")
add("settings_copy_raw", "Raw Markdown", "生のMarkdown", "مارک‌داون خام", "原始 Markdown", "原始 Markdown")
add("settings_copy_rendered", "Rendered text", "整形済みテキスト", "متن نمایش‌داده‌شده", "渲染后的文本", "渲染後的文字")
add("settings_web_search", "Web search", "ウェブ検索", "جستجوی وب", "网页搜索", "網頁搜尋")
add("settings_web_search_desc", "Let the app fetch web results and feed them to the model.", "アプリがウェブ結果を取得してモデルに渡せるようにします。", "اجازه دهید برنامه نتایج وب را بگیرد و به مدل بدهد.", "允许应用获取网页结果并提供给模型。", "允許應用程式取得網頁結果並提供給模型。")
add("settings_auto_scroll", "Auto-scroll", "自動スクロール", "اسکرول خودکار", "自动滚动", "自動捲動")
add("settings_auto_scroll_desc", "Scroll to the newest message when a reply starts and ends.", "返信の開始時と終了時に最新メッセージへスクロールします。", "هنگام شروع و پایان پاسخ به newest پیام اسکرول می‌کند.", "回复开始和结束时滚动到最新消息。", "回覆開始和結束時捲動到最新訊息。")
add("settings_reply_feedback", "Reply feedback", "返信フィードバック", "بازخورد پاسخ", "回复反馈", "回覆回饋")
add("settings_sound", "Sound", "サウンド", "صدا", "提示音", "提示音")
add("settings_sound_desc", "Play a short tone when a reply arrives.", "返信が届いたときに短い音を鳴らします。", "با رسیدن پاسخ، یک صدای کوتاه پخش می‌شود.", "回复到达时播放短促提示音。", "回覆到達時播放短促提示音。")
add("settings_vibration", "Vibration", "振動", "لرزش", "震动", "震動")
add("settings_vibration_desc", "Vibrate briefly when a reply arrives.", "返信が届いたときに短く振動します。", "با رسیدن پاسخ، کوتاه لرزش می‌دهد.", "回复到达时短暂震动。", "回覆到達時短暫震動。")
add("settings_privacy", "Privacy & data", "プライバシーとデータ", "حریم خصوصی و داده", "隐私与数据", "隱私與資料")
add("settings_privacy_mode", "Privacy mode", "プライバシーモード", "حالت حریم خصوصی", "隐私模式", "隱私模式")
add("settings_privacy_mode_desc", "Hide message previews in the chat list.", "チャット一覧でメッセージプレビューを隠します。", "پیش‌نمایش پیام‌ها را در فهرست گفتگو پنهان می‌کند.", "在聊天列表中隐藏消息预览。", "在聊天列表中隱藏訊息預覽。")
add("settings_clear_data", "Clear all data", "すべてのデータを消去", "پاک کردن همه داده‌ها", "清除所有数据", "清除所有資料")
add("settings_clear_data_desc", "Deletes every chat, companion and memory on this device.", "この端末上のすべてのチャット、コンパニオン、メモリを削除します。", "همه گفتگوها، همراهان و خاطرات این دستگاه را حذف می‌کند.", "删除此设备上的所有聊天、伙伴和记忆。", "刪除此裝置上的所有聊天、夥伴和記憶。")
add("settings_clear", "Clear", "消去", "پاک کردن", "清除", "清除")
add("settings_clear_confirm", "This permanently deletes every chat, companion and memory. This cannot be undone.", "すべてのチャット、コンパニオン、メモリを完全に削除します。元に戻せません。", "همه گفتگوها، همراهان و خاطرات برای همیشه حذف می‌شوند. قابل بازگشت نیست.", "这将永久删除所有聊天、伙伴和记忆，且无法撤销。", "這將永久刪除所有聊天、夥伴和記憶，且無法復原。")
add("settings_security", "Security", "セキュリティ", "امنیت", "安全", "安全性")
add("settings_app_lock", "Lock the app", "アプリをロック", "قفل برنامه", "锁定应用", "鎖定應用程式")
add("settings_app_lock_desc", "Ask for your fingerprint, face or device PIN when you return.", "戻ったときに指紋・顔・端末のPINを要求します。", "هنگام بازگشت، اثر انگشت، چهره یا PIN دستگاه را بخواه.", "返回应用时要求指纹、面容或设备 PIN。", "返回應用程式時要求指紋、面孔或裝置 PIN。")
add("settings_app_lock_unavailable", "No screen lock is set up on this device.", "この端末には画面ロックが設定されていません。", "هیچ قفل صفحه‌ای روی این دستگاه تنظیم نشده است.", "此设备未设置屏幕锁定。", "此裝置未設定螢幕鎖定。")
add("settings_diagnostics", "Diagnostics", "診断", "عیب‌یابی", "诊断", "診斷")
add("settings_about", "About", "このアプリについて", "درباره", "关于", "關於")
add("lang_en", "English", "英語", "انگلیسی", "英语", "英語")
add("lang_ja", "Japanese", "日本語", "ژاپنی", "日语", "日語")
add("lang_fa", "Persian (فارسی)", "ペルシア語", "فارسی", "波斯语", "波斯語")
add("lang_zh_cn", "Chinese (Simplified)", "中国語（簡体字）", "چینی ساده‌شده", "简体中文", "簡體中文")
add("lang_zh_tw", "Chinese (Traditional)", "中国語（繁体字）", "چینی سنتی", "繁体中文", "繁體中文")

# ---------------------------------------------------------------- diagnostics
add("diag_section_device", "Device", "端末", "دستگاه", "设备", "裝置")
add("diag_section_memory", "Memory", "メモリ", "حافظه", "内存", "記憶體")
add("diag_section_storage", "Storage", "ストレージ", "ذخیره‌سازی", "存储", "儲存空間")
add("diag_section_battery", "Battery", "バッテリー", "باتری", "电池", "電池")
add("diag_section_cpu", "Processor", "プロセッサ", "پردازنده", "处理器", "處理器")
add("diag_section_network", "Network", "ネットワーク", "شبکه", "网络", "網路")
add("diag_section_model", "Model", "モデル", "مدل", "模型", "模型")
add("diag_section_app", "App", "アプリ", "برنامه", "应用", "應用程式")
add("diag_device_model", "Device: %1$s", "端末: %1$s", "دستگاه: %1$s", "设备：%1$s", "裝置：%1$s")
add("diag_android", "Android %1$s (API %2$d)", "Android %1$s（API %2$d）", "اندروید %1$s (API %2$d)", "Android %1$s（API %2$d）", "Android %1$s（API %2$d）")
add("diag_abi", "Architectures: %1$s", "アーキテクチャ: %1$s", "معماری‌ها: %1$s", "架构：%1$s", "架構：%1$s")
add("diag_screen", "Screen: %1$d × %2$d px, %3$d dpi", "画面: %1$d × %2$d px、%3$d dpi", "صفحه: %1$d × %2$d پیکسل، %3$d dpi", "屏幕：%1$d × %2$d 像素，%3$d dpi", "螢幕：%1$d × %2$d 像素，%3$d dpi")
add("diag_app_memory", "App memory: %1$d MB", "アプリのメモリ: %1$d MB", "حافظه برنامه: %1$d MB", "应用内存：%1$d MB", "應用程式記憶體：%1$d MB")
add("diag_device_memory", "Device memory: %1$d / %2$d MB free", "端末のメモリ: %1$d / %2$d MB 空き", "حافظه دستگاه: %1$d / %2$d MB آزاد", "设备内存：%1$d / %2$d MB 可用", "裝置記憶體：%1$d / %2$d MB 可用")
add("diag_memory_class", "Memory class: %1$d MB (large %2$d MB)", "メモリクラス: %1$d MB（ラージ %2$d MB）", "کلاس حافظه: %1$d MB (بزرگ %2$d MB)", "内存等级：%1$d MB（大内存 %2$d MB）", "記憶體等級：%1$d MB（大記憶體 %2$d MB）")
add("diag_storage", "Storage: %1$s free of %2$s", "ストレージ: %2$s 中 %1$s 空き", "ذخیره‌سازی: %1$s آزاد از %2$s", "存储：%2$s 中可用 %1$s", "儲存空間：%2$s 中可用 %1$s")
add("diag_app_data", "App data: %1$s", "アプリデータ: %1$s", "داده برنامه: %1$s", "应用数据：%1$s", "應用程式資料：%1$s")
add("diag_battery_level", "Battery %1$d%%", "バッテリー %1$d%%", "باتری %1$d%%", "电量 %1$d%%", "電量 %1$d%%")
add("diag_battery_charging", "charging", "充電中", "در حال شارژ", "充电中", "充電中")
add("diag_battery_full", "full", "満充電", "کامل", "已充满", "已充滿")
add("diag_battery_discharging", "on battery", "バッテリー駆動", "روی باتری", "使用电池", "使用電池")
add("diag_battery_temp", "Battery temperature: %1$d °C", "バッテリー温度: %1$d °C", "دمای باتری: %1$d °C", "电池温度：%1$d °C", "電池溫度：%1$d °C")
add("diag_battery_health", "Battery health: %1$s", "バッテリーの状態: %1$s", "سلامت باتری: %1$s", "电池健康状态：%1$s", "電池健康狀態：%1$s")
add("diag_health_good", "good", "良好", "خوب", "良好", "良好")
add("diag_health_overheat", "overheated", "過熱", "بیش‌ازحد گرم", "过热", "過熱")
add("diag_health_dead", "degraded", "劣化", "ازکارافتاده", "损坏", "損壞")
add("diag_health_over_voltage", "over voltage", "過電圧", "ولتاژ بالا", "电压过高", "電壓過高")
add("diag_health_cold", "cold", "低温", "سرد", "过冷", "過冷")
add("diag_health_unknown", "unknown", "不明", "نامشخص", "未知", "未知")
add("diag_thermal", "Thermal status: %1$s", "熱状態: %1$s", "وضعیت حرارتی: %1$s", "散热状态：%1$s", "散熱狀態：%1$s")
add("diag_thermal_none", "normal", "正常", "عادی", "正常", "正常")
add("diag_thermal_light", "light", "軽度", "سبک", "轻微", "輕微")
add("diag_thermal_moderate", "moderate", "中度", "متوسط", "中等", "中等")
add("diag_thermal_severe", "severe", "重度", "شدید", "严重", "嚴重")
add("diag_thermal_critical", "critical", "危険", "بحرانی", "危急", "危急")
add("diag_thermal_emergency", "emergency", "緊急", "اضطراری", "紧急", "緊急")
add("diag_thermal_shutdown", "shutdown", "シャットダウン", "خاموش‌شدن", "即将关机", "即將關機")
add("diag_cpu_cores", "Cores: %1$d", "コア数: %1$d", "هسته‌ها: %1$d", "核心数：%1$d", "核心數：%1$d")
add("diag_cpu_usage", "CPU usage: %1$d%%", "CPU使用率: %1$d%%", "استفاده CPU: %1$d%%", "CPU 占用：%1$d%%", "CPU 佔用：%1$d%%")
add("diag_cpu_freq", "Max frequency: %1$d MHz", "最大周波数: %1$d MHz", "بیشینه فرکانس: %1$d MHz", "最高频率：%1$d MHz", "最高頻率：%1$d MHz")
add("diag_network", "Network: %1$s", "ネットワーク: %1$s", "شبکه: %1$s", "网络：%1$s", "網路：%1$s")
add("diag_network_wifi", "Wi-Fi", "Wi-Fi", "وای‌فای", "Wi-Fi", "Wi-Fi")
add("diag_network_cellular", "cellular", "モバイル通信", "داده همراه", "移动数据", "行動數據")
add("diag_network_ethernet", "ethernet", "イーサネット", "اترنت", "以太网", "乙太網路")
add("diag_network_none", "offline", "オフライン", "آفلاین", "离线", "離線")
add("diag_model_none", "No model loaded", "モデル未読み込み", "مدلی بارگذاری نشده", "未加载模型", "未載入模型")
add("diag_model_loaded", "Model: %1$s", "モデル: %1$s", "مدل: %1$s", "模型：%1$s", "模型：%1$s")
add("diag_model_backend", "Backend: %1$s", "バックエンド: %1$s", "پس‌زمینه: %1$s", "后端：%1$s", "後端：%1$s")
add("diag_model_size", "Model file: %1$s", "モデルファイル: %1$s", "فایل مدل: %1$s", "模型文件：%1$s", "模型檔案：%1$s")
add("diag_model_context", "Context window: %1$d tokens", "コンテキスト: %1$d トークン", "پنجره متن: %1$d توکن", "上下文窗口：%1$d tokens", "上下文視窗：%1$d tokens")
add("diag_app_version", "Version: %1$s", "バージョン: %1$s", "نسخه: %1$s", "版本：%1$s", "版本：%1$s")
add("diag_app_language", "Language: %1$s", "言語: %1$s", "زبان: %1$s", "语言：%1$s", "語言：%1$s")
add("diag_hint", "A loaded model needs roughly its file size in free RAM. If replies fail to start, close other apps or use a smaller model.", "読み込んだモデルはファイルサイズと同程度の空きメモリを必要とします。返信が始まらない場合は、他のアプリを閉じるか小さいモデルを使ってください。", "مدل بارگذاری‌شده تقریباً به اندازه حجم فایلش حافظه آزاد نیاز دارد. اگر پاسخ‌ها شروع نمی‌شوند، برنامه‌های دیگر را ببندید یا مدل کوچک‌تری استفاده کنید.", "已加载的模型大约需要与其文件大小相当的空闲内存。如果回复无法开始，请关闭其他应用或使用更小的模型。", "已載入的模型大約需要與其檔案大小相當的可用記憶體。如果回覆無法開始，請關閉其他應用程式或使用較小的模型。")

# ---------------------------------------------------------------- models
add("models_title", "Model Manager", "モデル管理", "مدیریت مدل", "模型管理", "模型管理")
add("models_download", "Download a model", "モデルをダウンロード", "دانلود مدل", "下载模型", "下載模型")
add("models_add_manual", "Add model manually", "モデルを手動で追加", "افزودن دستی مدل", "手动添加模型", "手動新增模型")
add("models_empty", "No models yet", "モデルはまだありません", "هنوز مدلی نیست", "还没有模型", "還沒有模型")
add("models_download_starter", "Download a starter model", "starterモデルをダウンロード", "دانلود مدل شروع", "下载入门模型", "下載入門模型")
add("models_add_manual_hint", "Add a model or API manually", "モデルやAPIを手動で追加", "افزودن دستی مدل یا API", "手动添加模型或 API", "手動新增模型或 API")
add("models_delete_file_too", "Also delete the model file from storage", "ストレージからモデルファイルも削除", "فایل مدل را هم از حافظه حذف کن", "同时删除存储中的模型文件", "同時刪除儲存空間中的模型檔案")
add("models_demo_card_body", "Built in — no model file needed. Any companion without a linked model chats with the demo engine; pick \"Demo engine\" in a companion's AI Profile to use it.", "内蔵 — モデルファイルは不要です。モデルをリンクしていないコンパニオンはデモエンジンで応答します。使うにはコンパニオンのAIプロフィールで「デモエンジン」を選んでください。", "داخلی — بدون نیاز به فایل مدل. هر همراهی که مدل به آن متصل نشده باشد با موتور نمایشی گفتگو می‌کند؛ برای استفاده، در پروفایل هوشمند همراه «موتور نمایشی» را انتخاب کنید.", "内置——无需模型文件。未关联模型的伙伴会使用演示引擎回复；在伙伴的 AI 资料中选择“演示引擎”即可使用。", "內建——無需模型檔案。未關聯模型的夥伴會使用示範引擎回覆；在夥伴的 AI 資料中選擇「示範引擎」即可使用。")
add("models_loaded", "Loaded", "読み込み済み", "بارگذاری‌شده", "已加载", "已載入")
add("models_load", "Load", "読み込む", "بارگذاری", "加载", "載入")
add("models_unload", "Unload", "解除", "خالی کردن", "卸载", "卸載")
add("models_source_local", "Local", "ローカル", "محلی", "本地", "本機")
add("models_source_openai", "OpenAI-compatible", "OpenAI互換", "سازگار با OpenAI", "OpenAI 兼容", "OpenAI 相容")
add("models_source_anthropic", "Anthropic", "Anthropic", "Anthropic", "Anthropic", "Anthropic")
add("models_source_gemini", "Gemini", "Gemini", "Gemini", "Gemini", "Gemini")
add("models_get_title", "Get a Model", "モデルを入手", "دریافت مدل", "获取模型", "取得模型")
add("models_starter_section", "Starter models · verified downloads", "starterモデル · 検証済みダウンロード", "مدل‌های شروع · دانلود تأییدشده", "入门模型 · 已验证下载", "入門模型 · 已驗證下載")
add("models_pause", "Pause download", "ダウンロードを一時停止", "توقف موقت دانلود", "暂停下载", "暫停下載")
add("models_download_action", "Download", "ダウンロード", "دانلود", "下载", "下載")
add("models_resume", "Resume", "再開", "ادامه", "继续", "繼續")
add("download_paused", "Paused — tap to resume", "一時停止中 — タップで再開", "متوقف — برای ادامه بزنید", "已暂停——点按继续", "已暫停——點按繼續")
add("download_failed", "Download failed", "ダウンロードに失敗しました", "دانلود ناموفق بود", "下载失败", "下載失敗")

# ---------------------------------------------------------------- model editor
add("model_editor_add", "Add Model", "モデルを追加", "افزودن مدل", "添加模型", "新增模型")
add("model_editor_edit", "Edit Model", "モデルを編集", "ویرایش مدل", "编辑模型", "編輯模型")
add("model_section_source", "Model source", "モデルの種類", "منبع مدل", "模型来源", "模型來源")
add("model_source_local", "Local model file", "ローカルモデルファイル", "فایل مدل محلی", "本地模型文件", "本機模型檔案")
add("model_source_openai", "OpenAI-compatible API", "OpenAI互換API", "API سازگار با OpenAI", "OpenAI 兼容 API", "OpenAI 相容 API")
add("model_source_anthropic", "Anthropic Claude", "Anthropic Claude", "Anthropic Claude", "Anthropic Claude", "Anthropic Claude")
add("model_source_gemini", "Google Gemini", "Google Gemini", "Google Gemini", "Google Gemini", "Google Gemini")
add("model_source_other", "Other API", "その他のAPI", "سایر API", "其他 API", "其他 API")
add("model_name", "Model name", "モデル名", "نام مدل", "模型名称", "模型名稱")
add("model_browse", "Browse files", "ファイルを選択", "انتخاب فایل", "浏览文件", "瀏覽檔案")
add("model_remote_name", "Model name at the provider", "プロバイダーのモデル名", "نام مدل نزد ارائه‌دهنده", "服务商的模型名称", "服務商的模型名稱")
add("model_context", "Context size", "コンテキストサイズ", "اندازه زمینه", "上下文大小", "上下文大小")
add("model_history", "History turns", "履歴ターン数", "دورهای تاریخچه", "历史轮数", "歷史輪數")
add("model_temperature", "Temperature", "温度", "دما", "温度", "溫度")
add("model_section_capabilities", "Capabilities", "機能", "قابلیت‌ها", "能力", "能力")
add("model_cap_vision", "Vision input", "画像入力", "ورودی تصویر", "图像输入", "圖像輸入")
add("model_cap_image_gen", "Image generation", "画像生成", "تولید تصویر", "图像生成", "圖像生成")
add("model_cap_speech_in", "Speech input", "音声入力", "ورودی گفتار", "语音输入", "語音輸入")
add("model_cap_speech_out", "Speech output", "音声出力", "خروجی گفتار", "语音输出", "語音輸出")
add("model_cap_files", "File uploads", "ファイルアップロード", "بارگذاری فایل", "文件上传", "檔案上傳")
add("model_cap_web", "Web access", "ウェブアクセス", "دسترسی وب", "网页访问", "網頁存取")
add("model_cap_tools", "Tools / function calling", "ツール／関数呼び出し", "ابزارها / فراخوانی تابع", "工具/函数调用", "工具/函式呼叫")
add("model_test", "Test Model", "モデルをテスト", "آزمایش مدل", "测试模型", "測試模型")
add("model_test_loaded", "Model is ready to use", "モデルは利用可能です", "مدل آماده استفاده است", "模型已就绪", "模型已就緒")
add("model_test_config_ok", "Configuration is valid", "設定は有効です", "پیکربندی معتبر است", "配置有效", "設定有效")
add("model_ready_with_name", "%1$s is ready — link it to a companion in the AI Profile.", "%1$sの準備ができました。AIプロフィールでコンパニオンにリンクしてください。", "%1$s آماده است — در پروفایل AI به یک همراه متصل کنید.", "%1$s 已就绪——请在 AI 档案中关联到伙伴。", "%1$s 已就緒——請在 AI 檔案中關聯到夥伴。")
add("notice_model_imported", "Model copied into app storage — run Test Model to load it.", "モデルをアプリ内にコピーしました。テストモデルで読み込んでください。", "مدل در حافظه برنامه کپی شد — برای بارگذاری، مدل را آزمایش کنید.", "模型已复制到应用存储——请运行“测试模型”加载。", "模型已複製到應用程式儲存空間——請執行「測試模型」載入。")
add("notice_model_import_failed", "That file could not be imported as a model.", "そのファイルはモデルとして読み込めませんでした。", "این فایل به‌عنوان مدل وارد نشد.", "无法将该文件导入为模型。", "無法將該檔案匯入為模型。")
add("notice_model_removed", "%1$s removed (model file kept on disk).", "%1$sを削除しました（ファイルは保持）。", "%1$s حذف شد (فایل مدل نگه داشته شد).", "已移除 %1$s（模型文件保留）。", "已移除 %1$s（模型檔案保留）。")
add("notice_model_removed_file", "%1$s removed and its file deleted.", "%1$sとそのファイルを削除しました。", "%1$s و فایلش حذف شدند.", "已删除 %1$s 及其文件。", "已刪除 %1$s 及其檔案。")
add("notice_data_cleared", "All chats, companions and memories were cleared.", "すべてのチャット、コンパニオン、メモリを消去しました。", "همه گفتگوها، همراهان و خاطرات پاک شدند.", "已清除所有聊天、伙伴和记忆。", "已清除所有聊天、夥伴和記憶。")
add("notice_persona_deleted", "%1$s and their chats were removed.", "%1$sとそのチャットを削除しました。", "%1$s و گفتگوهایش حذف شدند.", "已删除 %1$s 及其聊天。", "已刪除 %1$s 及其聊天。")
add("notice_memory_saved", "Memory saved.", "メモリを保存しました。", "خاطره ذخیره شد.", "记忆已保存。", "記憶已儲存。")
add("notice_memory_reset", "Memories reset.", "メモリをリセットしました。", "خاطرات بازنشانی شدند.", "记忆已重置。", "記憶已重設。")
add("notice_scenario_saved", "Scenario saved.", "シナリオを保存しました。", "سناریو ذخیره شد.", "场景已保存。", "場景已儲存。")
add("notice_scenario_deleted", "Scenario deleted.", "シナリオを削除しました。", "سناریو حذف شد.", "场景已删除。", "場景已刪除。")

# ---------------------------------------------------------------- chats list
add("chats_title", "Chats", "チャット", "گفتگوها", "聊天", "聊天")
add("chats_empty", "No chats yet", "チャットはまだありません", "هنوز گفتگویی نیست", "还没有聊天", "還沒有聊天")
add("chats_empty_hint", "Open a companion from Explore to start talking.", "「探索」でコンパニオンを開いて会話を始めましょう。", "برای شروع گفتگو، یک همراه را از «کاوش» باز کنید.", "从“探索”打开一位伙伴开始聊天。", "從「探索」開啟一位夥伴開始聊天。")
add("chats_tap_continue", "Tap to continue the conversation", "タップして会話を続ける", "برای ادامه گفتگو بزنید", "点按继续对话", "點按繼續對話")
add("chats_pin", "Pin", "ピン留め", "سنجاق", "置顶", "置頂")
add("chats_unpin", "Unpin", "ピン留めを解除", "برداشتن سنجاق", "取消置顶", "取消置頂")
add("chats_favorite", "Add to favorites", "お気に入りに追加", "افزودن به علاقه‌مندی‌ها", "添加到收藏", "加入最愛")
add("chats_unfavorite", "Remove from favorites", "お気に入りから削除", "حذف از علاقه‌مندی‌ها", "从收藏中移除", "從最愛移除")
add("chats_delete", "Delete chat", "チャットを削除", "حذف گفتگو", "删除聊天", "刪除聊天")
add("chats_delete_confirm", "Delete this chat and all its messages?", "このチャットとすべてのメッセージを削除しますか？", "این گفتگو و همه پیام‌هایش حذف شود؟", "删除此聊天及其所有消息？", "刪除此聊天及其所有訊息？")
add("filter_all", "All", "すべて", "همه", "全部", "全部")
add("filter_favorites", "Favorites", "お気に入り", "علاقه‌مندی‌ها", "收藏", "最愛")
add("filter_pinned", "Pinned", "ピン留め", "سنجاق‌شده", "已置顶", "已置頂")
add("chats_no_search_results", "No chats match your search", "検索に一致するチャットはありません", "هیچ گفتگویی با جستجوی شما مطابقت ندارد", "没有符合搜索的聊天", "沒有符合搜尋的聊天")
add("chats_no_favorites", "No favorite chats yet", "お気に入りのチャットはまだありません", "هنوز گفتگوی مورد علاقه‌ای نیست", "还没有收藏的聊天", "還沒有收藏的聊天")
add("chats_no_pinned", "No pinned chats yet", "ピン留めしたチャットはまだありません", "هنوز گفتگوی سنجاق‌شده‌ای نیست", "还没有置顶的聊天", "還沒有置頂的聊天")
add("chats_filter_empty_hint", "Long-press a chat to pin it or add it to favorites.", "チャットを長押しするとピン留めやお気に入り登録ができます。", "برای سنجاق یا افزودن به مورد علاقه‌ها، یک گفتگو را نگه دارید.", "长按聊天即可置顶或收藏。", "長按聊天即可置頂或收藏。")
add("chats_pinned", "Pinned", "ピン留め済み", "سنجاق‌شده", "已置顶", "已置頂")

# ---------------------------------------------------------------- memory
add("memory_add", "Add Memory", "メモリを追加", "افزودن خاطره", "添加记忆", "新增記憶")
add("memory_reset", "Reset Memory", "メモリをリセット", "بازنشانی خاطرات", "重置记忆", "重設記憶")
add("memory_delete", "Delete memory", "メモリを削除", "حذف خاطره", "删除记忆", "刪除記憶")
add("memory_export", "Export memories", "メモリを書き出す", "برون‌بری خاطرات", "导出记忆", "匯出記憶")
add("memory_enabled", "Memory is enabled", "メモリは有効です", "خاطرات فعال است", "记忆已启用", "記憶已啟用")
add("memory_off", "Memory is off", "メモリは無効です", "خاطرات خاموش است", "记忆已关闭", "記憶已關閉")
add("memory_desc", "Your AI remembers important details about you for more personal chats.", "AIがあなたの大事なことを覚え、より個人的な会話ができます。", "هوشمند شما جزئیات مهم درباره‌تان را به یاد می‌آورد تا گفتگوها شخصی‌تر شوند.", "AI 会记住关于你的重要细节，让聊天更贴心。", "AI 會記住關於你的重要細節，讓聊天更貼心。")
add("memory_count", "Saved memories · %1$d items", "保存済みメモリ · %1$d件", "خاطرات ذخیره‌شده · %1$d مورد", "已保存记忆 · %1$d 条", "已儲存記憶 · %1$d 條")
add("memory_empty", "No memories yet", "メモリはまだありません", "هنوز خاطره‌ای نیست", "还没有记忆", "還沒有記憶")
add("memory_empty_hint", "Add short facts you want your AI to remember — favourite things, preferences, context.", "AIに覚えておいてほしい短い事実を追加しましょう。好きなもの、好み、状況など。", "واقعیت‌های کوتاهی را که می‌خواهید هوشمندتان به یاد بیاورد اضافه کنید — چیزهای محبوب، ترجیح‌ها، زمینه.", "添加你希望 AI 记住的简短事实——喜好、偏好、背景。", "新增你希望 AI 記住的簡短事實——喜好、偏好、背景。")

# ---------------------------------------------------------------- welcome
add("welcome_artwork", "Theme artwork", "テーマアートワーク", "تصویر تم", "主题背景图", "主題背景圖")
add("welcome_logo", "App logo", "アプリロゴ", "لوگوی برنامه", "应用图标", "應用程式圖示")
add("welcome_tagline", "Your AI friend, always with you", "あなたのAIフレンドは、いつもそばに", "دوست هوشمند شما، همیشه همراه", "你的 AI 伙伴，始终陪伴", "你的 AI 夥伴，始終陪伴")
add("welcome_chat", "Chat", "チャット", "گفتگو", "聊天", "聊天")
add("welcome_explore", "Explore", "探索", "کاوش", "探索", "探索")
add("welcome_create", "Create", "作成", "آفرینش", "创造", "創造")
add("welcome_inspired", "Be Inspired", "ひらめき", "الهام بگیر", "获得灵感", "獲得靈感")
add("get_started", "Get Started", "はじめる", "شروع کنید", "开始使用", "開始使用")

# ---------------------------------------------------------------- about + lock
add("about_title", "About", "このアプリについて", "درباره", "关于", "關於")
add("about_version", "Personal AI · Version %1$s", "Personal AI · バージョン %1$s", "هوشمند شخصی · نسخه %1$s", "Personal AI · 版本 %1$s", "Personal AI · 版本 %1$s")
add("about_tagline", "Chat · Explore · Create · Be inspired", "チャット · 探索 · 創作 · ひらめき", "گفتگو · کاوش · آفرینش · الهام", "聊天 · 探索 · 创造 · 获得灵感", "聊天 · 探索 · 創造 · 獲得靈感")
add("about_what_is_it", "A private, local-first AI companion: create characters with their own personality and voice, link each one to the model you choose — on-device or an API — and chat, write stories and play adventures.", "プライベートでローカルファーストのAIコンパニオン。個性と声を持つキャラクターを作り、端末内モデルやAPIなど選んだモデルをリンクして、チャット・物語・冒険を楽しみます。", "همراه هوشمند خصوصی و محلی: کاراکترهایی با شخصیت و لحن خود بسازید، هر کدام را به مدل دلخواه وصل کنید — روی دستگاه یا API — و گفتگو، داستان‌سرایی و ماجراجویی کنید.", "私密、本地优先的 AI 伙伴：创建拥有独特个性的角色，将每个角色关联到自选模型（本地或 API），聊天、写故事、玩冒险。", "私密、本機優先的 AI 夥伴：建立擁有獨特個性的角色，將每個角色關聯到自選模型（本機或 API），聊天、寫故事、玩冒險。")
add("about_local_first", "Local-first. Models are user-supplied under their own licenses.", "ローカルファースト。モデルはユーザーが各自のライセンスで用意します。", "محلی‌محور. مدل‌ها توسط کاربر و تحت مجوز خودشان تأمین می‌شوند.", "本地优先。模型由用户提供，遵循各自的许可协议。", "本機優先。模型由使用者提供，遵循各自的授權條款。")
add("about_copyright", "All code and bundled artwork are original work. Google AI Edge Gallery (Apache 2.0) was used as an architectural reference only; LiteRT-LM is used as a Maven dependency. Model weights are never bundled.", "すべてのコードと同梱アートワークはオリジナルです。Google AI Edge Gallery（Apache 2.0）はアーキテクチャの参考としてのみ使用し、LiteRT-LM はMaven依存関係として使用しています。モデルの重みは同梱していません。", "همه کدها و آثار داخلی اصلی هستند. Google AI Edge Gallery (Apache 2.0) فقط مرجع معماری بود؛ LiteRT-LM به‌عنوان وابستگی Maven استفاده می‌شود. وزن‌های مدل هرگز همراه برنامه نیستند.", "所有代码和内置素材均为原创。Google AI Edge Gallery（Apache 2.0）仅作架构参考；LiteRT-LM 作为 Maven 依赖使用。不捆绑任何模型权重。", "所有程式碼和內建素材均為原創。Google AI Edge Gallery（Apache 2.0）僅作架構參考；LiteRT-LM 作為 Maven 相依性使用。不捆綁任何模型權重。")
add("about_tribute_title", "In memory of Saber Rastikerdar", "Saber Rastikerdar氏を偲んで", "یادبود صابر راستی‌کردار", "纪念 Saber Rastikerdar", "紀念 Saber Rastikerdar")
add("about_tribute_body", "For everything you gave to the Persian language and its people, we are deeply grateful. Vazirmatn lives on in every Persian word on screen. May your soul rest in peace — your gift will never be forgotten.", "ペルシア語とその話者に尽くしてくださったことに、心から感謝します。Vazirmatnは画面のあらゆるペルシア語の中に生き続けます。ご冥福をお祈りします — あなたの贈り物は決して忘れられません。", "برای خدمتی که به زبان فارسی و جامعه فارسی‌زبان کردی، عمیقاً سپاسگزاریم. وزیرمتن در هر واژه فارسی روی صفحه زنده است. روحت شاد و یادت گرامی — هدیه‌ات هرگز فراموش نمی‌شود.", "你为波斯语和波斯语社区所做的一切，我们深表感谢。Vazirmatn 活在屏幕上的每一个波斯语词汇中。愿你安息——你的馈赠永远不会被遗忘。", "你為波斯語和波斯語社群所做的一切，我們深表感謝。Vazirmatn 活在螢幕上的每一個波斯語詞彙中。願你安息——你的饋贈永遠不會被遺忘。")
add("about_tribute_fa", "برای خدمتی که به زبان فارسی و جامعه فارسی‌زبان کردی، عمیقاً سپاسگزاریم. روحت شاد و یادت گرامی", "برای خدمتی که به زبان فارسی و جامعه فارسی‌زبان کردی، عمیقاً سپاسگزاریم. روحت شاد و یادت گرامی", "برای خدمتی که به زبان فارسی و جامعه فارسی‌زبان کردی، عمیقاً سپاسگزاریم. روحت شاد و یادت گرامی", "برای خدمتی که به زبان فارسی و جامعه فارسی‌زبان کردی، عمیقاً سپاسگزاریم. روحت شاد و یادت گرامی", "برای خدمتی که به زبان فارسی و جامعه فارسی‌زبان کردی، عمیقاً سپاسگزاریم. روحت شاد و یادت گرامی")
add("about_licenses", "Vazirmatn font: SIL Open Font License 1.1. Full record in docs/LICENSES.md.", "Vazirmatnフォント: SIL Open Font License 1.1。詳細はdocs/LICENSES.md。", "قلم وزیرمتن: SIL Open Font License 1.1. جزئیات در docs/LICENSES.md.", "Vazirmatn 字体：SIL Open Font License 1.1。完整记录见 docs/LICENSES.md。", "Vazirmatn 字型：SIL Open Font License 1.1。完整紀錄見 docs/LICENSES.md。")
add("lock_title", "Personal AI is locked", "Personal AIはロックされています", "هوشمند شخصی قفل است", "Personal AI 已锁定", "Personal AI 已鎖定")
add("lock_subtitle", "Confirm it's you to continue", "続行するには本人確認をしてください", "برای ادامه، هویت خود را تأیید کنید", "请确认是你本人以继续", "請確認是你本人以繼續")
add("lock_unlock", "Unlock", "ロック解除", "باز کردن قفل", "解锁", "解鎖")

# ---------------------------------------------------------------- paywall
add("paywall_title", "Unlock Personal AI", "Personal AIのロックを解除", "قفل هوشمند شخصی را باز کن", "解锁 Personal AI", "解鎖 Personal AI")
add("paywall_body", "This feature is part of Personal AI Pro — a single one-time purchase that unlocks everything, forever.", "この機能はPersonal AI Proの一部です。一度の購入ですべてが永久に使えます。", "این بخشی از Personal AI Pro است — یک خرید یک‌باره که همه‌چیز را برای همیشه باز می‌کند.", "该功能属于 Personal AI Pro——一次购买，永久解锁全部功能。", "該功能屬於 Personal AI Pro——一次購買，永久解鎖全部功能。")
add("paywall_feature_label", "Locked feature: %1$s", "ロック中の機能: %1$s", "قابلیت قفل‌شده: %1$s", "已锁定功能：%1$s", "已鎖定功能：%1$s")
add("paywall_unlock", "Unlock", "ロック解除", "باز کردن", "解锁", "解鎖")
add("paywall_later", "Not now", "後で", "الان نه", "暂不", "暫不")
add("paywall_feature_companions", "unlimited companions", "無制限のコンパニオン", "همراهان نامحدود", "无限伙伴", "無限夥伴")
add("paywall_feature_scenarios", "the Scenario Maker", "シナリオ作成", "سازنده سناریو", "场景制作", "場景製作")
add("paywall_feature_search", "web search", "ウェブ検索", "جستجوی وب", "网页搜索", "網頁搜尋")
add("paywall_feature_vision", "vision input", "画像入力", "ورودی تصویر", "图像输入", "圖像輸入")
add("paywall_feature_lock", "the app lock", "アプリロック", "قفل برنامه", "应用锁", "應用程式鎖定")
add("paywall_feature_export", "chat export", "チャットの書き出し", "برون‌بری گفتگو", "聊天导出", "聊天匯出")
add("paywall_feature_themes", "all themes", "すべてのテーマ", "همه تم‌ها", "全部主题", "全部主題")

# ---------------------------------------------------------------- persona editor
add("persona_editor_new", "New AI Profile", "新しいAIプロフィール", "پروفایل هوشمند جدید", "新建 AI 档案", "新增 AI 檔案")
add("persona_editor_edit", "AI Profile", "AIプロフィール", "پروفایل هوشمند", "AI 档案", "AI 檔案")
add("persona_section_identity", "Identity", "アイデンティティ", "هویت", "身份", "身份")
add("persona_section_personality", "Personality", "性格", "شخصیت", "性格", "性格")
add("persona_section_behaviour", "Scenario & behaviour", "シナリオと行動", "سناریو و رفتار", "场景与行为", "場景與行為")
add("persona_section_prompt", "Voice & prompt", "声とプロンプト", "لحن و پیام", "语气与提示词", "語氣與提示詞")
add("persona_name", "Name", "名前", "نام", "名称", "名稱")
add("persona_tagline", "Tagline", "タグライン", "شعار", "标语", "標語")
add("persona_description", "Description", "説明", "توضیحات", "描述", "描述")
add("persona_tone", "Tone", "トーン", "لحن", "语气", "語氣")
add("persona_scenario", "Scenario", "シナリオ", "سناریو", "场景", "場景")
add("persona_reply_language", "Reply language", "返信の言語", "زبان پاسخ", "回复语言", "回覆語言")
add("persona_language_app", "App language", "アプリの言語", "زبان برنامه", "应用语言", "應用程式語言")
add("persona_language_user", "Follow my message", "自分の言語に合わせる", "همان زبان من", "跟随我的消息", "跟隨我的訊息")
add("persona_model", "Linked model", "リンク済みモデル", "مدل متصل", "关联模型", "關聯模型")
add("persona_model_none", "No model linked", "モデル未リンク", "مدلی متصل نیست", "未关联模型", "未關聯模型")
add("persona_model_unlink", "Unlink", "リンク解除", "قطع اتصال", "取消关联", "取消關聯")
add("persona_scenario_prompt", "Scenario prompt", "シナリオプロンプト", "پیام سناریو", "场景提示词", "場景提示詞")
add("persona_scenario_prompt_help", "Exactly what the model receives for this companion. Edit it any time.", "このコンパニオンにモデルへ送られる内容そのものです。いつでも編集できます。", "دقیقاً همان چیزی که مدل برای این همراه دریافت می‌کند. هر زمان ویرایش کنید.", "该伙伴实际发送给模型的内容，可随时编辑。", "該夥伴實際傳送給模型的內容，可隨時編輯。")
add("persona_scenario_prompt_edit", "View & edit", "表示と編集", "نمایش و ویرایش", "查看并编辑", "檢視並編輯")
add("persona_scenario_prompt_editor", "Scenario prompt · %1$s", "シナリオプロンプト · %1$s", "پیام سناریو · %1$s", "场景提示词 · %1$s", "場景提示詞 · %1$s")
add("persona_scenario_prompt_reset", "Reset to default", "デフォルトに戻す", "بازگشت به پیش‌فرض", "恢复默认", "恢復預設")
add("persona_scenario_prompt_saved", "Scenario prompt saved.", "シナリオプロンプトを保存しました。", "پیام سناریو ذخیره شد.", "场景提示词已保存。", "場景提示詞已儲存。")
add("persona_system_prompt", "Character prompt", "キャラクタープロンプト", "پیام شخصیت", "角色提示词", "角色提示詞")
add("persona_greeting", "Custom opening line", "カスタム開始メッセージ", "پیام آغازین سفارشی", "自定义开场白", "自訂開場白")
add("persona_greeting_help", "Leave empty to use the scenario's default opening.", "空欄にするとシナリオの既定の開始メッセージになります。", "خالی بگذارید تا پیام آغازین پیش‌فرض سناریو استفاده شود.", "留空则使用场景默认开场白。", "留空則使用場景預設開場白。")
add("persona_pick_avatar", "Choose an avatar", "アバターを選択", "انتخاب آواتار", "选择头像", "選擇頭像")
add("persona_pick_background", "Choose a chat background", "チャット背景を選択", "انتخاب پس‌زمینه گفتگو", "选择聊天背景", "選擇聊天背景")
add("persona_avatar_default", "Default avatar", "デフォルトアバター", "آواتار پیش‌فرض", "默认头像", "預設頭像")
add("persona_background_theme", "Use theme background", "テーマの背景を使う", "پس‌زمینه تم", "使用主题背景", "使用主題背景")
add("persona_traits_hint", "Tap a suggestion or type your own.", "候補をタップするか、自分で入力してください。", "یک پیشنهاد را بزنید یا خودتان بنویسید.", "点按建议或输入你自己的。", "點按建議或輸入你自己的。")
add("persona_delete", "Delete this companion", "このコンパニオンを削除", "حذف این همراه", "删除此伙伴", "刪除此夥伴")
add("persona_delete_confirm_title", "Delete companion?", "コンパニオンを削除しますか？", "همراه حذف شود؟", "删除伙伴？", "刪除夥伴？")
add("persona_delete_confirm_body", "All chats and messages with this companion will be deleted too.", "このコンパニオンとのチャットとメッセージもすべて削除されます。", "همه گفتگوها و پیام‌های این همراه هم حذف می‌شوند.", "该伙伴的所有聊天和消息也将被删除。", "該夥伴的所有聊天和訊息也將被刪除。")

# ---------------------------------------------------------------- explore + scenarios
add("explore_title", "Explore", "探索", "کاوش", "探索", "探索")
add("explore_start_scenario", "Start a scenario", "シナリオを始める", "شروع یک سناریو", "开始一个场景", "開始一個場景")
add("explore_create_own", "Create your own AI", "自分だけのAIを作成", "هوشمند خود را بساز", "创建你自己的 AI", "建立你自己的 AI")
add("explore_create_own_tagline", "Personality, tone, avatar, model — fully yours", "性格、トーン、アバター、モデル — すべてあなた次第", "شخصیت، لحن، آواتار، مدل — کاملاً شما", "个性、语气、头像、模型——完全由你决定", "個性、語氣、頭像、模型——完全由你決定")
add("explore_my_companions", "My companions", "マイコンパニオン", "همراهان من", "我的伙伴", "我的夥伴")
add("explore_empty", "No companions yet — create one above and it will appear here.", "まだコンパニオンがいません。上から作成するとここに表示されます。", "هنوز همراهی نیست — یکی در بالا بسازید تا اینجا نمایش داده شود.", "还没有伙伴——在上方创建后会显示在这里。", "還沒有夥伴——在上方建立後會顯示在這裡。")
add("explore_chat", "Chat", "チャット", "گفتگو", "聊天", "聊天")
add("explore_edit", "Edit", "編集", "ویرایش", "编辑", "編輯")
add("scenario_maker_title", "Scenario Maker", "シナリオ作成", "سازنده سناریو", "场景制作", "場景製作")
add("scenario_maker_tagline", "Create and edit the experiences companions are built on", "コンパニオンの基盤となるシナリオを作成・編集", "تجربه‌هایی که همراهان بر پایه آن‌ها ساخته می‌شوند را بسازید و ویرایش کنید", "创建和编辑伙伴所基于的体验", "建立和編輯夥伴所基於的體驗")
add("scenarios_title", "Scenarios", "シナリオ", "سناریوها", "场景", "場景")
add("scenarios_new", "New scenario", "新しいシナリオ", "سناریوی جدید", "新建场景", "新增場景")
add("scenarios_builtin_section", "Built-in", "内蔵", "داخلی", "内置", "內建")
add("scenarios_custom_section", "Your scenarios", "あなたのシナリオ", "سناریوهای شما", "你的场景", "你的場景")
add("scenarios_empty", "Nothing here yet — create your first scenario.", "まだ何もありません。最初のシナリオを作成しましょう。", "هنوز چیزی اینجا نیست — اولین سناریو را بسازید.", "这里还没有内容——创建你的第一个场景。", "這裡還沒有內容——建立你的第一個場景。")
add("scenario_builtin_badge", "Built-in · read-only", "内蔵 · 読み取り専用", "داخلی · فقط خواندنی", "内置 · 只读", "內建 · 唯讀")
add("scenario_duplicate", "Duplicate & edit", "複製して編集", "کپی و ویرایش", "复制并编辑", "複製並編輯")
add("scenario_copy_suffix", "copy", "コピー", "کپی", "副本", "副本")
add("scenario_custom_badge", "Custom", "カスタム", "سفارشی", "自定义", "自訂")
add("scenarios_delete_confirm_title", "Delete scenario?", "シナリオを削除しますか？", "سناریو حذف شود؟", "删除场景？", "刪除場景？")
add("scenarios_delete_confirm_body", "Companions that use it will fall back to the General Chat behaviour.", "これを使うコンパニオンは「General Chat」の動作に戻ります。", "همراهانی که از آن استفاده می‌کنند به رفتار «گفتگوی عمومی» برمی‌گردند.", "使用该场景的伙伴将回退到“通用聊天”行为。", "使用該場景的夥伴將退回「通用聊天」行為。")
add("scenario_editor_new", "New scenario", "新しいシナリオ", "سناریوی جدید", "新建场景", "新增場景")
add("scenario_editor_edit", "Edit scenario", "シナリオを編集", "ویرایش سناریو", "编辑场景", "編輯場景")
add("scenario_name", "Name", "名前", "نام", "名称", "名稱")
add("scenario_tagline", "Short tagline", "短い説明", "شعار کوتاه", "简短标语", "簡短標語")
add("scenario_prompt", "Instructions for the AI", "AIへの指示", "دستورالعمل برای هوشمند", "给 AI 的指令", "給 AI 的指令")
add("scenario_prompt_help", "Describe how the AI should behave in this scenario.", "このシナリオでAIがどう振る舞うかを説明してください。", "توضیح دهید هوشمند در این سناریو چگونه رفتار کند.", "描述 AI 在此场景中的行为方式。", "描述 AI 在此場景中的行為方式。")
add("scenario_opening", "Opening line (optional)", "開始メッセージ（任意）", "پیام آغازین (اختیاری)", "开场白（可选）", "開場白（選填）")
add("scenario_opening_help", "Shown as the first message when a chat starts.", "チャット開始時に最初のメッセージとして表示されます。", "هنگام شروع گفتگو به‌عنوان نخستین پیام نمایش داده می‌شود.", "聊天开始时作为第一条消息显示。", "聊天開始時作為第一條訊息顯示。")

# ---------------------------------------------------------------- notices
add("notice_demo_engine", "Demo engine — replies are pre-written samples. Link a real model in Model Manager any time; everything else stays the same.", "デモエンジン — 返信は用意されたサンプルです。いつでもモデル管理で本物のモデルをリンクできます。それ以外は変わりません。", "موتور نمایشی — پاسخ‌ها نمونه‌های از پیش نوشته‌شده‌اند. هر زمان در مدیریت مدل یک مدل واقعی متصل کنید؛ بقیه‌چیز همان می‌ماند.", "演示引擎——回复为预写示例。随时可在模型管理中关联真实模型，其他功能保持不变。", "示範引擎——回覆為預寫範例。隨時可在模型管理中關聯真實模型，其他功能保持不變。")


# ---------------------------------------------------------------- writer
def esc(text: str) -> str:
    text = text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
    text = text.replace("'", "\\'").replace('"', '\\"')
    return text


def main() -> int:
    keys = [k for k, *_ in ROWS]
    dupes = {k for k in keys if keys.count(k) > 1}
    if dupes:
        print("Duplicate keys:", sorted(dupes), file=sys.stderr)
        return 1
    missing = [k for k in keys if len(k) == 0]
    for idx, lang in enumerate(LANGUAGES, start=1):
        out = ['<?xml version="1.0" encoding="utf-8"?>', '<resources>']
        for row in ROWS:
            key = row[0]
            value = row[idx]
            if not value:
                print("Missing translation:", key, lang, file=sys.stderr)
                return 1
            out.append(f'    <string name="{key}">{esc(value)}</string>')
        out.append('</resources>')
        path = os.path.join(ROOT, DIRS[lang], "strings.xml")
        os.makedirs(os.path.dirname(path), exist_ok=True)
        with open(path, "w", encoding="utf-8") as fh:
            fh.write("\n".join(out) + "\n")
        print("wrote", os.path.relpath(path), f"({len(ROWS)} strings)")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
