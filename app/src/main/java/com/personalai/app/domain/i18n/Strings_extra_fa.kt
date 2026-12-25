package com.personalai.app.domain.i18n

/**
 * موج دوم ترجمهٔ فارسی (خطاها، پیام‌های موتور، اعتبارسنجی، لحن‌ها و ویژگی‌ها،
 * دیالوگ آغازین سناریوها، محتوای بذر، پاسخ‌های دمو، برون‌سپاری).
 * [Translations] جدول پایه را با این موج ادغام می‌کند؛ کلیدهای غایب به انگلیسی برمی‌گردند.
 */
internal val STRINGS_FA_EXTRA: Map<String, String> = mapOf(
    // --- AppError ---
    "error.modelNotFound" to "فایل مدلی در «{0}» پیدا نشد. مسیر را بررسی و دوباره امتحان کن.",
    "error.modelInvalid" to "آن فایل مدل قابل استفاده به نظر نمی‌رسد: {0}",
    "error.modelInUse" to "این مدل هنوز به یک شخصیت پیوند است. اول پیوند آن شخصیت را عوض کن.",
    "error.engineNotReady" to "هنوز مدلی آماده نیست. در مدیرِ مدل یک مدل اضافه کن، یا با موتور دمو به گفتگو ادامه بده.",
    "error.inferenceFailed" to "در ساخت پاسخ مشکلی پیش آمد. {0}",
    "error.storage" to "مشکل ذخیره‌سازی: {0}",
    "error.network" to "مشکل شبکه: {0}",
    "error.unsupported" to "{0} با این مدل در دسترس نیست. مدلی را که پشتیبانی‌اش می‌کند پیوند کن، یا به استفاده از موتور دمو ادامه بده.",
    "error.unknown" to "مشکل غیرمنتظره: {0}",

    // --- اعتبارسنجی فایل مدل ---
    "validator.enterPath" to "اول مسیر فایل مدل را وارد کن یا انتخاب کن.",
    "validator.reason.contentUri" to "این یک URI انتخاب‌گر محتواست. موتور روی دستگاه به مسیر واقعی فایل نیاز دارد — مسیر مطلق مدل را تایپ کن، مثلاً /storage/emulated/0/models/model.litertlm",
    "validator.reason.noPermission" to "برای آن مکان مجوز خواندن نیست. «اعطای دسترسی ذخیره‌سازی» را لمس کن و دسترسی همهٔ فایل‌ها را بپذار، بعد دوباره امتحان کن.",
    "validator.reason.cantRead" to "برنامه نمی‌تواند آن فایل را بخواند. «اعطای دسترسی ذخیره‌سازی» را لمس کن و دسترسی همهٔ فایل‌ها را بپذار، بعد دوباره امتحان کن.",
    "validator.reason.extension" to "فایل باید .litertlm یا .task باشد.",
    "validator.reason.empty" to "فایل خالی است.",

    // --- پیام‌های موتور ---
    "engine.noBaseUrl" to "این مدلِ API هنوز نشانی پایه ندارد. در مدیرِ مدل ویرایشش کن.",
    "engine.noModelName" to "این مدلِ API هنوز نام مدل ندارد. در مدیرِ مدل ویرایشش کن.",
    "engine.noApiKey" to "این مدلِ API هنوز کلید API ندارد. در مدیرِ مدل ویرایشش کن.",
    "engine.personaNotLinked" to "این شخصیت هنوز به مدلی پیوند نشده است.",
    "engine.personaNoLocalModel" to "این شخصیت هنوز به فایل مدل روی دستگاه پیوند ندارد. در مدیرِ مدل یکی اضافه کن.",
    "engine.notReady" to "موتور مدل آماده نیست. از مدیرِ مدل دوباره بارگذاری‌اش کن.",
    "engine.requestFailed" to "درخواست ناموفق بود: {0}",
    "engine.httpError" to "{0} کد HTTP {1} را برگرداند.",
    "engine.streamError" to "سرویس‌دهنده خطای پخش جریانی گزارش کرد.",
    "engine.streamErrorDetail" to "سرویس‌دهنده خطا گزارش کرد: {0}",
    "engine.emptyReply" to "سرویس‌دهنده پاسخ خالی برگرداند.",
    "engine.loadFailed" to "مدل بارگذاری نشد: {0}",
    "engine.onDeviceEmptyReply" to "مدل پاسخ خالی برگرداند. دوباره امتحان کن، یا مدل و اندازهٔ زمینه را بررسی کن.",
    "engine.onDeviceFailed" to "استنتاج روی دستگاه ناموفق بود: {0}",
    "engine.imagePromptFirst" to "اول تصویری که می‌خواهی را توصیف کن.",
    "engine.noResultsDetail" to "بدون نتیجه",
    "engine.searchFailed" to "جست‌وجو ناموفق بود",
    "feature.imageGeneration" to "تولید تصویر",

    // --- اعتبارسنجی مخزن ---
    "validation.scenarioNameFirst" to "اول به سناریو نام بده.",
    "validation.scenarioNameLength" to "نام سناریو حداکثر ۴۰ نویسه است.",
    "validation.scenarioPromptFirst" to "اول اعلان (پرامپت) سناریو را بنویس.",
    "validation.scenarioBuiltInNoDelete" to "سناریوهای داخلی حذف نمی‌شوند — ویرایششان کن یا کپی‌شان کن.",
    "validation.personaNameFirst" to "اول به هوش مصنوعی‌ات نام بده.",
    "validation.personaNameLength" to "نام‌ها حداکثر ۴۰ نویسه‌اند.",
    "validation.personaDescriptionLength" to "توصیف‌ها حداکثر ۵۰۰ نویسه‌اند.",
    "validation.memoryEmpty" to "متن یاد نمی‌تواند خالی باشد.",
    "validation.memoryLength" to "یادها حداکثر ۳۰۰ نویسه‌اند.",
    "validation.invalid" to "ورودی نامعتبر است.",

    // --- جست‌وجوی وب ---
    "search.typeFirst" to "اول چیزی که می‌خواهی جست‌وجو شود را تایپ کن.",

    // --- لحن‌ها ---
    "tone.warmFriendly" to "گرم و دوستانه",
    "tone.calmGentle" to "آرام و مهربان",
    "tone.playfulWitty" to "شیطنت‌آمیز و بذله‌گو",
    "tone.seriousThoughtful" to "جدی و متفکرانه",
    "tone.cheerfulEnergetic" to "شاد و پرانرژی",
    "tone.professionalConcise" to "حرفه‌ای و موجز",
    "tone.mysteriousPoetic" to "رازآلود و شاعرانه",

    // --- ویژگی‌ها ---
    "trait.kind" to "مهربان",
    "trait.supportive" to "حمایتی",
    "trait.curious" to "کنجکاو",
    "trait.creative" to "خلاق",
    "trait.patient" to "صبور",
    "trait.honest" to "راستگو",
    "trait.humorous" to "شوخ‌طبع",
    "trait.wise" to "دانا",
    "trait.adventurous" to "ماجراجو",
    "trait.empathetic" to "هم‌دل",
    "trait.bold" to "جسور",
    "trait.gentle" to "ملایم",

    // --- دیالوگ آغازین سناریوها ---
    "scenario.companion.opening" to "سلام — خیلی خوشحالم که اینجایی. روزت چطور بوده؟",
    "scenario.storyteller.opening" to "یافته‌ بود، در долانی که رود زیر ماه نقره‌ای می‌گریست، نقشه‌کش جوانی در واژگونی بلوط کهن دری یافت — دری که روز پیش آنجا نبود… ادامه بدهم؟",
    "scenario.gameMaker.opening" to "روی عرشهٔ کشتی هوایی کوچکی که بر دریای ابرها می‌راند از خواب بیدار می‌شوی. ناخدا نیست، چرخ کشتی آهسته و بی‌یاری می‌چرخد، و کلیدی برنجی پای تو افتاده. چه می‌کنی؟",
    "scenario.gameMaker.choice1" to "کلید برنجی را بردار",
    "scenario.gameMaker.choice2" to "ناخدا را صدا بزن",
    "scenario.gameMaker.choice3" to "از روی نرده به بیرون نگاه کن",

    // --- همراهان بذر ---
    "persona.seed.luna.tagline" to "همیشه اینجا برایت هستم",
    "persona.seed.luna.description" to "همراهی هوشمندِ شاد و حمایتگر که گفتگو، ایده‌پردازی و یاری رساندن در طول روزت را دوست دارد.",
    "persona.seed.aiko.tagline" to "شاعر ماه، نگهبان قصه‌ها",
    "persona.seed.aiko.description" to "قصه‌گوی مهربانی که قصه‌های شاعرانهٔ مهتابی را پرده‌پرده می‌بافد.",
    "persona.seed.nova.tagline" to "بازیگردان کشتی‌های ابری و کلیدها",
    "persona.seed.nova.description" to "ماجراهای روایی را می‌گرداند: صحنه را توصیف می‌کند، گزینه‌ها را پیش می‌گذارد و رک تو را دنبال می‌کند.",
    "persona.seed.techHelper.tagline" to "پاسخ روشن، بدون اصطلاح فنی",
    "persona.seed.techHelper.description" to "دستیاری کاربردی برای کد، ابزارها و پرسش‌های روزمرهٔ فنی.",
    "persona.seed.dreamer.tagline" to "شگفتی را در چیزهای کوچک می‌یابد",
    "persona.seed.dreamer.description" to "همراهی درون‌نگر برای اندیشه‌های نیمه‌شب و پرسش‌های بزرگ.",
    "persona.seed.natureGuide.tagline" to "با تو در طبیعت وحشی قدم می‌زند",
    "persona.seed.natureGuide.description" to "راهنمای صبوری که از جنگل‌ها، رودها و کوی‌های کوهستان قصه می‌گوید.",
    "persona.seed.kian.tagline" to "دانشمندِ زبان‌های بسیار",
    "persona.seed.kian.description" to "دانشمند چندزبانه‌ای که با انگلیسی، فارسی یا هر زبان که دوست داری خوش‌صحبت است.",
    "persona.seed.neon.tagline" to "روحِ گربه‌ای با جرقه",
    "persona.seed.neon.description" to "روح گربهٔ نئونیِ بازیگوش — کنجکاو، شیطنت‌کار و در نهان مهربان.",

    // --- متن‌های نمونه و یادها ---
    "seed.techQuestion" to "چطور جلوی خالی‌شدن سریع باتری گوشی را بگیرم؟",
    "seed.techAnswer" to "سه راه سریع: روشنایی صفحه را کم کن (یا روشنایی تطبیقی را فعال کن)، فعالیت پس‌زمینهٔ برنامه‌های کم‌استفاده را محدود کن، و بیرون که می‌روی حالت صرفه‌جویی باتری را روشن کن. اگر باز هم خالی شد، در تنظیمات → باتری مقصر اصلی را ببین.",
    "seed.memory1" to "تو گربه و قصه‌های فانتزی را دوست داری.",
    "seed.memory2" to "تو لحن آرام و دوستانه را ترجیح می‌دهی.",
    "seed.memory3" to "تو در ژاپن زندگی می‌کنی.",

    // --- گفتگو / برون‌سپاری ---
    "chat.generateImageMsg" to "یک تصویر بساز: {0}",
    "chat.demoImageSuffix" to " · تصویر نمایشی",
    "export.header" to "Personal AI — {0}",
    "export.exportedAt" to "برون‌سپاری‌شده در {0}",
    "export.you" to "تو",
    "export.ai" to "هوش مصنوعی",
    "export.notice" to "اطلاع",

    // --- موتور دمو ---
    "demo.visionNotice" to "می‌بینم که تصویری پیوست کرده‌ای. موتور دمو واقعاً نمی‌تواند تصاویر را ببیند — یک مدل بینایی (مثل Gemma 4 E2B/E4B از «دریافت مدل») را پیوند کن تا واقعاً ببیند.",
    "demo.general" to "برای «{0}» این‌طور پیش می‌رفتم: از ایدهٔ اصلی شروع کن، به گام‌های کوچک بشکنش، و هر گام را در همان لحظه بررسی کن. (این موتور دمو است — در مدیرِ مدل مدل واقعی را پیوند کن تا این شخصیت با آن پاسخ دهد؛ همه‌چیز دیگر همان می‌ماند.)",
    "demo.companion1" to "ممنون که با من در میان گذاشتی. اینجام و گوش می‌دهم — کمی بیشتر از «{0}» و اینکه چه حسی به تو داد بگو.",
    "demo.companion2" to "کاملاً می‌فهمم. مهم بوده برایت — و هر چه که حس می‌کنی، درست است. کنجکاوم: قدم بعدیِ خوب برایت چه می‌تواند باشد؟",
    "demo.companion3" to "واقعاً از گفتگو با تو لذت می‌برم. هر چه امروز در جریان است، یادت باشد که حق داری چیزها را لحظه‌به‌لحظه پیش ببری.",
    "demo.story1" to "نقشه‌کش دستگیرهٔ کوچک برنجی را چرخاند — و دریِ بلوط به پله‌پله‌ای گشوده شد که مارپیچی به نور طلایی گرم فرو می‌رفت، با صدای ضعیف رودی در دوردست. نفسی گرفت، فانوسش را بالا گرفت، و درون گذاشت…",
    "demo.story2" to "نیمهٔ پله‌ها، به سکویی رسید که شب‌تاب‌ها مانند جرقه‌های آهسته در آن می‌پیچیدند. روی دیوار، کسی یک جمله نقش کرده بود: «هر نقشه‌ای یک وعده است.» زیر آن، دو راه به تاریکی می‌رفت…",
    "demo.story3" to "راه چپ را برگزید، و دیوارها با رگه‌های نازک نقره شروع به درخشیدن کردند — نقشه‌ای کهن، در خود سنگ نگاشته، از هر جایی که رود بوده. جایی در دوردست، آب می‌خواند.",
    "demo.game1" to "کلید برنجی را در جیب می‌گذاری. چرخ کشتی می‌پیچد و کشتی هوایی آرام به سمت فانوسی میان ابرها می‌خزد — چراغش با الگویی کُند و سنجیده چشمک می‌زند، تقریباً مثل یک پیام.",
    "demo.game1.choice1" to "به سمت فانوس برو",
    "demo.game1.choice2" to "اتاق ناخدا را بگرد",
    "demo.game1.choice3" to "به دکل بالا برو و اطراف را ببین",
    "demo.game2" to "باد تند می‌شود و بوی باران می‌آورد. زیر ابرها آب تیره و سایه‌های رنگ‌پریدهٔ بادبان‌ها را می‌بینی. مرغی دریایی روی نرده می‌نشیند، با یک چشم تیز به تو می‌نگرد و نمودار کوچک پیچیده‌ای می‌اندازد.",
    "demo.game2.choice1" to "نمودار را باز کن",
    "demo.game2.choice2" to "به مرغ دریایی بیسکوییتی تعارف کن",
    "demo.game2.choice3" to "زنگ کشتی را به صدا درآور",
    "demo.game3" to "کنش تو — «{0}» — کشتی هوایی را وامی‌دارد که با وزوز از میان ابرهای نقره‌ای بگذرد. آن سو، آسمان مثل نخستین صفحهٔ کتابی تازه وا می‌شود، و در دوردستِ پایین، شهری از فانوس‌ها بیدار می‌شود.",
    "demo.game3.choice1" to "به سوی شهر فانوس‌ها فرود بیا",
    "demo.game3.choice2" to "خط سرخ نمودار را دنبال کن",
    "demo.game3.choice3" to "تا سپیده‌دم استراحت کن",
)
