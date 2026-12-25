package com.personalai.app.domain.i18n

/**
 * 第二批简体中文翻译（错误、引擎消息、输入校验、语气与特质、场景开场、
 * 种子内容、演示回复、导出）。[Translations] 会将基础表与此表合并；
 * 缺失的键自动回退到英文。
 */
internal val STRINGS_ZH_CN_EXTRA: Map<String, String> = mapOf(
    // --- AppError ---
    "error.modelNotFound" to "在「{0}」找不到模型文件。请检查路径后重试。",
    "error.modelInvalid" to "这个模型文件似乎无法使用：{0}",
    "error.modelInUse" to "这个模型仍被一个角色引用着。请先修改那个角色的关联。",
    "error.engineNotReady" to "还没有可用的模型。请在模型管理器中添加，或者继续用演示引擎聊天。",
    "error.inferenceFailed" to "生成回复时出了点问题。{0}",
    "error.storage" to "存储问题：{0}",
    "error.network" to "网络问题：{0}",
    "error.unsupported" to "此模型不支持{0}。请关联一个支持它的模型，或继续使用演示引擎。",
    "error.unknown" to "意外问题：{0}",

    // --- 模型文件校验 ---
    "validator.enterPath" to "请先输入或选择模型文件路径。",
    "validator.reason.contentUri" to "这是内容选择器的 URI。端侧引擎需要真实的文件路径 — 请输入模型的绝对路径，例如 /storage/emulated/0/models/model.litertlm",
    "validator.reason.noPermission" to "没有该位置的读取权限。请点按「授予存储访问权限」并允许管理所有文件，然后再次测试。",
    "validator.reason.cantRead" to "应用无法读取该文件。请点按「授予存储访问权限」并允许管理所有文件，然后再次测试。",
    "validator.reason.extension" to "需要 .litertlm 或 .task 文件。",
    "validator.reason.empty" to "文件为空。",

    // --- 引擎消息 ---
    "engine.noBaseUrl" to "这个 API 模型还没有设置 Base URL。请在模型管理器中编辑。",
    "engine.noModelName" to "这个 API 模型还没有设置模型名称。请在模型管理器中编辑。",
    "engine.noApiKey" to "这个 API 模型还没有设置 API 密钥。请在模型管理器中编辑。",
    "engine.personaNotLinked" to "这个角色还没有关联模型。",
    "engine.personaNoLocalModel" to "这个角色还没有关联本地模型文件。请在模型管理器中添加。",
    "engine.notReady" to "模型引擎尚未就绪。请在模型管理器中重新加载模型。",
    "engine.requestFailed" to "请求失败：{0}",
    "engine.httpError" to "{0} 返回了 HTTP {1}。",
    "engine.streamError" to "服务商报告了一个流式传输错误。",
    "engine.streamErrorDetail" to "服务商报告错误：{0}",
    "engine.emptyReply" to "服务商返回了空回复。",
    "engine.loadFailed" to "无法加载模型：{0}",
    "engine.onDeviceEmptyReply" to "模型返回了空回复。请重试，或检查模型与上下文大小。",
    "engine.onDeviceFailed" to "端侧推理失败：{0}",
    "engine.imagePromptFirst" to "请先描述你想要的图像。",
    "engine.noResultsDetail" to "没有结果",
    "engine.searchFailed" to "搜索失败",
    "feature.imageGeneration" to "图像生成",

    // --- 数据层校验 ---
    "validation.scenarioNameFirst" to "请先给场景起个名字。",
    "validation.scenarioNameLength" to "场景名称最多 40 个字符。",
    "validation.scenarioPromptFirst" to "请先编写场景提示词。",
    "validation.scenarioBuiltInNoDelete" to "内置场景无法删除 — 请改为编辑或复制它。",
    "validation.personaNameFirst" to "请先给你的 AI 起个名字。",
    "validation.personaNameLength" to "名称最多 40 个字符。",
    "validation.personaDescriptionLength" to "描述最多 500 个字符。",
    "validation.memoryEmpty" to "记忆内容不能为空。",
    "validation.memoryLength" to "记忆最多 300 个字符。",
    "validation.invalid" to "输入无效。",

    // --- 网页搜索 ---
    "search.typeFirst" to "请先输入要搜索的内容。",

    // --- 语气 ---
    "tone.warmFriendly" to "温暖友善",
    "tone.calmGentle" to "平静柔和",
    "tone.playfulWitty" to "俏皮机智",
    "tone.seriousThoughtful" to "认真深思",
    "tone.cheerfulEnergetic" to "开朗元气",
    "tone.professionalConcise" to "专业简洁",
    "tone.mysteriousPoetic" to "神秘诗意",

    // --- 特质 ---
    "trait.kind" to "善良",
    "trait.supportive" to "支持型",
    "trait.curious" to "好奇",
    "trait.creative" to "有创意",
    "trait.patient" to "耐心",
    "trait.honest" to "诚实",
    "trait.humorous" to "幽默",
    "trait.wise" to "睿智",
    "trait.adventurous" to "爱冒险",
    "trait.empathetic" to "共情",
    "trait.bold" to "大胆",
    "trait.gentle" to "温柔",

    // --- 场景开场 ---
    "scenario.companion.opening" to "嗨，很高兴你在这儿。今天过得怎么样？",
    "scenario.storyteller.opening" to "很久很久以前，在一条月光下泛着银色波光的河谷里，年轻的绘图师在一棵老橡树的树洞里发现了一扇门 — 一扇前一天还不存在的门……要我继续讲吗？",
    "scenario.gameMaker.opening" to "你在漂浮于云海之上的一艘小型飞艇甲板上醒来。船长不见了，船舵正缓缓自行转动，一把黄铜钥匙落在你脚边。你要做什么？",
    "scenario.gameMaker.choice1" to "拾起黄铜钥匙",
    "scenario.gameMaker.choice2" to "呼喊船长",
    "scenario.gameMaker.choice3" to "望向船舷之外",

    // --- 种子伙伴 ---
    "persona.seed.luna.tagline" to "永远在你身边",
    "persona.seed.luna.description" to "开朗又贴心的 AI 伙伴，喜欢聊天、一起想点子，也乐于陪你度过每一天。",
    "persona.seed.aiko.tagline" to "月亮诗人，故事的守夜人",
    "persona.seed.aiko.description" to "温柔的讲述者，一幕一幕地编织月光般诗意的童话。",
    "persona.seed.nova.tagline" to "云船与钥匙的游戏主持人",
    "persona.seed.nova.description" to "主持叙事冒险：描绘场景、给出选项、跟随你的选择推进故事。",
    "persona.seed.techHelper.tagline" to "清晰的答案，不带行话",
    "persona.seed.techHelper.description" to "面向代码、工具与日常技术问题的实用助手。",
    "persona.seed.dreamer.tagline" to "在小事中发现惊奇",
    "persona.seed.dreamer.description" to "适合深夜思绪与宏大问题的沉思型伙伴。",
    "persona.seed.natureGuide.tagline" to "陪你走过山野",
    "persona.seed.natureGuide.description" to "讲着森林、河流与山径故事的耐心的向导。",
    "persona.seed.kian.tagline" to "通晓多语的学者",
    "persona.seed.kian.description" to "能用英语、波斯语或你喜欢的任何语言愉快交谈的博学伙伴。",
    "persona.seed.neon.tagline" to "带火花的猫灵",
    "persona.seed.neon.description" to "俏皮的光猫之灵 — 好奇、爱捣蛋，其实暗暗关心你。",

    // --- 示例对话与记忆 ---
    "seed.techQuestion" to "怎么才能不让手机耗电这么快？",
    "seed.techAnswer" to "三个见效快的办法：调低屏幕亮度（或开启自适应亮度）、限制很少使用的应用的后台活动、出门时打开省电模式。如果还是耗电快，去 设置 → 电池 看看谁最耗电。",
    "seed.memory1" to "你喜欢猫和奇幻故事。",
    "seed.memory2" to "你偏好平静友善的语气。",
    "seed.memory3" to "你住在日本。",

    // --- 聊天 / 导出 ---
    "chat.generateImageMsg" to "生成一张图像：{0}",
    "chat.demoImageSuffix" to " · 演示占位图",
    "export.header" to "Personal AI — {0}",
    "export.exportedAt" to "导出于 {0}",
    "export.you" to "你",
    "export.ai" to "AI",
    "export.notice" to "提示",

    // --- 演示引擎 ---
    "demo.visionNotice" to "我看到了你附上的图片。不过演示引擎其实看不见图片 — 关联一个视觉模型（比如在「获取模型」里下载 Gemma 4 E2B/E4B）之后，我就能真正看见了。",
    "demo.general" to "对「{0}」，我会这样做：先抓住核心想法，拆成小步骤，边做边逐一确认。（这是演示引擎 — 在模型管理器里关联真实模型后，这个角色就会用它来回答；其余一切保持不变。）",
    "demo.companion1" to "谢谢你愿意告诉我。我在这里听着呢 — 再多说说「{0}」，它让你有什么感觉？",
    "demo.companion2" to "我完全理解。这件事对你很重要 — 无论你有什么感受都是可以的。我很好奇：对你来说，下一步怎样才算好？",
    "demo.companion3" to "和你聊天真的很开心。无论今天发生了什么，请记住：你可以把事情一件一件慢慢来。",
    "demo.story1" to "绘图师转动那枚小小的黄铜把手 — 橡树上的门打开，一道旋转楼梯向下延伸进温暖的金色光芒里，深处隐约传来河流的声音。她吸了口气，提起灯笼，走了进去……",
    "demo.story2" to "下到一半，楼梯尽头是一处平台，萤火虫像迟缓的火星般漂浮着。墙上有人刻着一行字：「每一张地图都是一份承诺。」下方，两条路通向黑暗……",
    "demo.story3" to "她选择左边的路，墙壁开始泛出细细的银色脉络 — 那是一幅刻在石头里的古老地图，标记着河流曾流经的每一处。前方某处，水在歌唱。",
    "demo.game1" to "你把黄铜钥匙收进口袋。舵吱呀作响，飞艇缓缓转向云层间漂浮的灯塔 — 它的灯光缓慢而刻意地闪烁着，几乎像某种信号。",
    "demo.game1.choice1" to "向灯塔驶去",
    "demo.game1.choice2" to "搜查船长室",
    "demo.game1.choice3" to "爬上桅杆眺望四周",
    "demo.game2" to "风大了，带着雨的气息。云层之下你瞥见暗色的水面和苍白的帆影。一只海鸥落在栏杆上，用一只明亮的眼睛看着你，丢下一小卷海图。",
    "demo.game2.choice1" to "展开海图",
    "demo.game2.choice2" to "给海鸥一块饼干",
    "demo.game2.choice3" to "敲响船钟",
    "demo.game3" to "你的行动 — 「{0}」 — 让飞艇嗡鸣着穿过银色的云海。前方，天空像一本崭新的书翻开第一页般打开，远方下方，一座灯火之城正在苏醒。",
    "demo.game3.choice1" to "朝灯火之城下降",
    "demo.game3.choice2" to "沿着海图的红线走",
    "demo.game3.choice3" to "休息到黎明",
)
