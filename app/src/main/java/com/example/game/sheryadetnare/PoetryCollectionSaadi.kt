package com.example.game.sheryadetnare

/**
 * ۳۰ بیت اصیل و شناخته‌شده از سعدی شیرازی (گلستان، بوستان و غزلیات — مالکیت عمومی):
 * ۱۰ بیت ساده، ۱۰ بیت متوسط و ۱۰ بیت ادبی و چالشی.
 */
internal val SAADI_COUPLETS: List<PoetryCoupletEntry> = listOf(
    // --- EASY (10) ---
    PoetryCoupletEntry(
        id = "sd_e01",
        collection = PoetryCollection.SAADI,
        difficulty = PoetryDifficulty.EASY,
        poetNameFa = "سعدی",
        firstHemistichFa = "بنی‌آدم اعضای یکدیگرند",
        secondHemistichFa = "که در آفرینش ز یک گوهرند",
        missingPhraseFa = "گوهرند",
        distractorsFa = listOf("پیکرند", "بسترند", "آذرند"),
        hintTextFa = "نشانگر یک‌پارچگی سرشت همه انسان‌ها."
    ),
    PoetryCoupletEntry(
        id = "sd_e02",
        collection = PoetryCollection.SAADI,
        difficulty = PoetryDifficulty.EASY,
        poetNameFa = "سعدی",
        firstHemistichFa = "چو عضوی به درد آورد روزگار",
        secondHemistichFa = "دگر عضوها را نماند قرار",
        missingPhraseFa = "قرار",
        distractorsFa = listOf("وقار", "بهار", "شمار"),
        hintTextFa = "آرامش و تاب‌وتوان دیگر اعضای بدن."
    ),
    PoetryCoupletEntry(
        id = "sd_e03",
        collection = PoetryCollection.SAADI,
        difficulty = PoetryDifficulty.EASY,
        poetNameFa = "سعدی",
        firstHemistichFa = "سعدیا مرد نکونام نمیرد هرگز",
        secondHemistichFa = "مرده آن است که نامش به نکویی نبرند",
        missingPhraseFa = "نکونام",
        distractorsFa = listOf("پرهیزگار", "گران‌مایه", "خوش‌آواز"),
        hintTextFa = "کسی که از او با خوبی یاد می‌شود."
    ),
    PoetryCoupletEntry(
        id = "sd_e04",
        collection = PoetryCollection.SAADI,
        difficulty = PoetryDifficulty.EASY,
        poetNameFa = "سعدی",
        firstHemistichFa = "تو کز محنت دیگران بی‌غمی",
        secondHemistichFa = "نشاید که نامت نهند آدمی",
        missingPhraseFa = "محنت",
        distractorsFa = listOf("ثروت", "شهرت", "عادت"),
        hintTextFa = "رنج و گرفتاری دیگر انسان‌ها."
    ),
    PoetryCoupletEntry(
        id = "sd_e05",
        collection = PoetryCollection.SAADI,
        difficulty = PoetryDifficulty.EASY,
        poetNameFa = "سعدی",
        firstHemistichFa = "سلسله موی دوست حلقه دام بلاست",
        secondHemistichFa = "هر که در این حلقه نیست فارغ از این ماجراست",
        missingPhraseFa = "دام بلاست",
        distractorsFa = listOf("موج صفاست", "راه خداست", "رنگ وفاست"),
        hintTextFa = "تشبیه زلف معشوق به تله سختی و عاشقی."
    ),
    PoetryCoupletEntry(
        id = "sd_e06",
        collection = PoetryCollection.SAADI,
        difficulty = PoetryDifficulty.EASY,
        poetNameFa = "سعدی",
        firstHemistichFa = "به راه بادیه رفتن به از نشستن باطل",
        secondHemistichFa = "که گر مراد نیابم به قدر وسع بکوشم",
        missingPhraseFa = "نشستن باطل",
        distractorsFa = listOf("گریستن بیجا", "خفتن کوتاه", "گفتن بسیار"),
        hintTextFa = "بیکار و بی‌حرکت ماندن در گلستان سعدی."
    ),
    PoetryCoupletEntry(
        id = "sd_e07",
        collection = PoetryCollection.SAADI,
        difficulty = PoetryDifficulty.EASY,
        poetNameFa = "سعدی",
        firstHemistichFa = "درویش را نباشد برگ سرای سلطان",
        secondHemistichFa = "ماییم و کهنه‌دلقی کآتش در آن توان زد",
        missingPhraseFa = "کهنه‌دلقی",
        distractorsFa = listOf("تاج و تختی", "سقف و بامی", "تیر و تیغی"),
        hintTextFa = "جامه ساده و وصله‌دار درویشان."
    ),
    PoetryCoupletEntry(
        id = "sd_e08",
        collection = PoetryCollection.SAADI,
        difficulty = PoetryDifficulty.EASY,
        poetNameFa = "سعدی",
        firstHemistichFa = "ابر و باد و مه و خورشید و فلک در کارند",
        secondHemistichFa = "تا تو نانی به کف آری و به غفلت نخوری",
        missingPhraseFa = "غفلت",
        distractorsFa = listOf("عجلت", "حسرت", "شادی"),
        hintTextFa = "بی‌خبری و ناسپاسی هنگام روزی‌خوردن."
    ),
    PoetryCoupletEntry(
        id = "sd_e09",
        collection = PoetryCollection.SAADI,
        difficulty = PoetryDifficulty.EASY,
        poetNameFa = "سعدی",
        firstHemistichFa = "تن آدمی شریف است به جان آدمیت",
        secondHemistichFa = "نه همین لباس زیباست نشان آدمیت",
        missingPhraseFa = "لباس زیباست",
        distractorsFa = listOf("گنج و زر است", "نام و نسب است", "شکل و سیماست"),
        hintTextFa = "ظاهر و پوشاک که معیار واقعی انسانیت نیست."
    ),
    PoetryCoupletEntry(
        id = "sd_e10",
        collection = PoetryCollection.SAADI,
        difficulty = PoetryDifficulty.EASY,
        poetNameFa = "سعدی",
        firstHemistichFa = "باران که در لطافت طبعش خلاف نیست",
        secondHemistichFa = "در باغ لاله روید و در شوره بوم خس",
        missingPhraseFa = "شوره بوم",
        distractorsFa = listOf("کوهسار", "جویبار", "سبزه‌زار"),
        hintTextFa = "زمین نمک‌زار که تنها خس در آن می‌روید."
    ),

    // --- MEDIUM (10) ---
    PoetryCoupletEntry(
        id = "sd_m01",
        collection = PoetryCollection.SAADI,
        difficulty = PoetryDifficulty.MEDIUM,
        poetNameFa = "سعدی",
        firstHemistichFa = "ای که دستت می‌رسد کاری بکن",
        secondHemistichFa = "پیش از آن کز تو نیاید هیچ کار",
        missingPhraseFa = "هیچ کار",
        distractorsFa = listOf("اعتبار", "یادگار", "اختیار"),
        hintTextFa = "هشدار به غنیمت‌شمردن فرصت توانایی."
    ),
    PoetryCoupletEntry(
        id = "sd_m02",
        collection = PoetryCollection.SAADI,
        difficulty = PoetryDifficulty.MEDIUM,
        poetNameFa = "سعدی",
        firstHemistichFa = "ای که پنجاه رفت و در خوابی",
        secondHemistichFa = "مگر این پنج روزه دریابی",
        missingPhraseFa = "پنج روزه",
        distractorsFa = listOf("یک نفس را", "نیمه شب را", "روز فردا"),
        hintTextFa = "پند سعدی در دیباچه گلستان درباره غنیمت‌شمردن باقی عمر."
    ),
    PoetryCoupletEntry(
        id = "sd_m03",
        collection = PoetryCollection.SAADI,
        difficulty = PoetryDifficulty.MEDIUM,
        poetNameFa = "سعدی",
        firstHemistichFa = "زبان در دهان ای خردمند چیست",
        secondHemistichFa = "کلید در گنج صاحب‌هنر",
        missingPhraseFa = "کلید در گنج",
        distractorsFa = listOf("شمع شب تار", "برگ و بر باغ", "سنگ سر راه"),
        hintTextFa = "تشبیه سخنوری به گشاینده خزانه دانش."
    ),
    PoetryCoupletEntry(
        id = "sd_m04",
        collection = PoetryCollection.SAADI,
        difficulty = PoetryDifficulty.MEDIUM,
        poetNameFa = "سعدی",
        firstHemistichFa = "دوست مشمار آن که در نعمت زند",
        secondHemistichFa = "لاف یاری و برادرخواندگی",
        missingPhraseFa = "لاف یاری",
        distractorsFa = listOf("عهد پایدار", "نام نیکی", "روی شادی"),
        hintTextFa = "ادعای دوستی در روزگار آسایش و فراوانی."
    ),
    PoetryCoupletEntry(
        id = "sd_m05",
        collection = PoetryCollection.SAADI,
        difficulty = PoetryDifficulty.MEDIUM,
        poetNameFa = "سعدی",
        firstHemistichFa = "دشمن دانا که غم جان بود",
        secondHemistichFa = "بهتر از آن دوست که نادان بود",
        missingPhraseFa = "دشمن دانا",
        distractorsFa = listOf("رهبر بینا", "یار شکیبا", "پیر خردمند"),
        hintTextFa = "آغاز مثل معروف سعدی درباره دوستی و خرد."
    ),
    PoetryCoupletEntry(
        id = "sd_m06",
        collection = PoetryCollection.SAADI,
        difficulty = PoetryDifficulty.MEDIUM,
        poetNameFa = "سعدی",
        firstHemistichFa = "ای ساربان آهسته ران کآرام جانم می‌رود",
        secondHemistichFa = "وآن دل که با خود داشتم با دلستانم می‌رود",
        missingPhraseFa = "ساربان",
        distractorsFa = listOf("باغبان", "کاروان", "پاسبان"),
        hintTextFa = "خطاب سعدی به راهنمای کاروان در غزل وداع."
    ),
    PoetryCoupletEntry(
        id = "sd_m07",
        collection = PoetryCollection.SAADI,
        difficulty = PoetryDifficulty.MEDIUM,
        poetNameFa = "سعدی",
        firstHemistichFa = "دو چیز طیره عقل است دم فرو بستن",
        secondHemistichFa = "به وقت گفتن و گفتن به وقت خاموشی",
        missingPhraseFa = "طیره عقل",
        distractorsFa = listOf("مایه صبر", "پرده مهر", "پایه عدل"),
        hintTextFa = "نشانه سستی و بی‌خردی در سخن‌گفتن."
    ),
    PoetryCoupletEntry(
        id = "sd_m08",
        collection = PoetryCollection.SAADI,
        difficulty = PoetryDifficulty.MEDIUM,
        poetNameFa = "سعدی",
        firstHemistichFa = "گل همین پنج روز و شش باشد",
        secondHemistichFa = "وین گلستان همیشه خوش باشد",
        missingPhraseFa = "پنج روز و شش",
        distractorsFa = listOf("یک فصل و دو", "صد سال و بیش", "چند ماه و سال"),
        hintTextFa = "تأکید سعدی بر کوتاهی عمر گل تازه و جاودانگی گلستان."
    ),
    PoetryCoupletEntry(
        id = "sd_m09",
        collection = PoetryCollection.SAADI,
        difficulty = PoetryDifficulty.MEDIUM,
        poetNameFa = "سعدی",
        firstHemistichFa = "هر چه از دوست می‌رسد نیکوست",
        secondHemistichFa = "بر من از هر که هست زیباتر",
        missingPhraseFa = "دوست",
        distractorsFa = listOf("بخت", "چرخ", "روز"),
        hintTextFa = "پذیرش هر رویدادی که از جانب محبوب می‌آید."
    ),
    PoetryCoupletEntry(
        id = "sd_m10",
        collection = PoetryCollection.SAADI,
        difficulty = PoetryDifficulty.MEDIUM,
        poetNameFa = "سعدی",
        firstHemistichFa = "برگ درختان سبز در نظر هوشیار",
        secondHemistichFa = "هر ورقش دفتریست معرفت کردگار",
        missingPhraseFa = "معرفت کردگار",
        distractorsFa = listOf("حکمت روزگار", "زینت نوبهار", "قصه شهریار"),
        hintTextFa = "شناخت آفریدگار از نگاه هوشیار."
    ),

    // --- HARD (10) ---
    PoetryCoupletEntry(
        id = "sd_h01",
        collection = PoetryCollection.SAADI,
        difficulty = PoetryDifficulty.HARD,
        poetNameFa = "سعدی",
        firstHemistichFa = "درخت غنچه برآورد و بلبلان مستند",
        secondHemistichFa = "جهان جوان شد و یاران به عیش بنشستند",
        missingPhraseFa = "غنچه",
        distractorsFa = listOf("ریشه", "سایه", "شاخه"),
        hintTextFa = "نشان آغاز شکوفایی در بهار."
    ),
    PoetryCoupletEntry(
        id = "sd_h02",
        collection = PoetryCollection.SAADI,
        difficulty = PoetryDifficulty.HARD,
        poetNameFa = "سعدی",
        firstHemistichFa = "خلاف رای سلطان رای جستن",
        secondHemistichFa = "به خون خویش باشد دست شستن",
        missingPhraseFa = "دست شستن",
        distractorsFa = listOf("روی بستن", "راه جستن", "پای خستن"),
        hintTextFa = "کنایه از گذشتن از جان خود."
    ),
    PoetryCoupletEntry(
        id = "sd_h03",
        collection = PoetryCollection.SAADI,
        difficulty = PoetryDifficulty.HARD,
        poetNameFa = "سعدی",
        firstHemistichFa = "مشک آن است که خود ببوید",
        secondHemistichFa = "نه آن که عطار بگوید",
        missingPhraseFa = "عطار",
        distractorsFa = listOf("بازار", "گلزار", "دیوار"),
        hintTextFa = "فروشنده عطر و گیاهان دارویی."
    ),
    PoetryCoupletEntry(
        id = "sd_h04",
        collection = PoetryCollection.SAADI,
        difficulty = PoetryDifficulty.HARD,
        poetNameFa = "سعدی",
        firstHemistichFa = "تا مرد سخن نگفته باشد",
        secondHemistichFa = "عیب و هنرش نهفته باشد",
        missingPhraseFa = "نهفته",
        distractorsFa = listOf("شکفته", "گرفته", "سپرده"),
        hintTextFa = "پوشیده و پنهان پیش از سخن‌گفتن."
    ),
    PoetryCoupletEntry(
        id = "sd_h05",
        collection = PoetryCollection.SAADI,
        difficulty = PoetryDifficulty.HARD,
        poetNameFa = "سعدی",
        firstHemistichFa = "بسا نام نیکوی پنجاه سال",
        secondHemistichFa = "که یک نام زشتش کند پایمال",
        missingPhraseFa = "پایمال",
        distractorsFa = listOf("برقرار", "بی‌زوال", "آشکار"),
        hintTextFa = "نابود و زیرپاگذاشتن اعتبار سال‌ها."
    ),
    PoetryCoupletEntry(
        id = "sd_h06",
        collection = PoetryCollection.SAADI,
        difficulty = PoetryDifficulty.HARD,
        poetNameFa = "سعدی",
        firstHemistichFa = "عبادت به جز خدمت خلق نیست",
        secondHemistichFa = "به تسبیح و سجاده و دلق نیست",
        missingPhraseFa = "دلق",
        distractorsFa = listOf("قصر", "تاج", "سنگ"),
        hintTextFa = "جامه درویشی در برابر خدمت به مردم."
    ),
    PoetryCoupletEntry(
        id = "sd_h07",
        collection = PoetryCollection.SAADI,
        difficulty = PoetryDifficulty.HARD,
        poetNameFa = "سعدی",
        firstHemistichFa = "آن را که حساب پاک است",
        secondHemistichFa = "از محاسبه چه باک است",
        missingPhraseFa = "محاسبه",
        distractorsFa = listOf("معامله", "مجامله", "مقابله"),
        hintTextFa = "رسیدگی به حساب کارها."
    ),
    PoetryCoupletEntry(
        id = "sd_h08",
        collection = PoetryCollection.SAADI,
        difficulty = PoetryDifficulty.HARD,
        poetNameFa = "سعدی",
        firstHemistichFa = "کمال همنشین در من اثر کرد",
        secondHemistichFa = "وگرنه من همان خاکم که هستم",
        missingPhraseFa = "همنشین",
        distractorsFa = listOf("رهگذر", "نازنین", "مهربان"),
        hintTextFa = "تأثیر دوست و همراه در حکایت گل خوشبوی گلستان."
    ),
    PoetryCoupletEntry(
        id = "sd_h09",
        collection = PoetryCollection.SAADI,
        difficulty = PoetryDifficulty.HARD,
        poetNameFa = "سعدی",
        firstHemistichFa = "چو دخلت نیست خرج آهسته‌تر کن",
        secondHemistichFa = "که می‌گویند ملاحان سرودی",
        missingPhraseFa = "آهسته‌تر",
        distractorsFa = listOf("بیشتر", "سریع‌تر", "آسان‌تر"),
        hintTextFa = "پند میانه‌روی در خرج‌کردن هنگام نبود درآمد."
    ),
    PoetryCoupletEntry(
        id = "sd_h10",
        collection = PoetryCollection.SAADI,
        difficulty = PoetryDifficulty.HARD,
        poetNameFa = "سعدی",
        firstHemistichFa = "بگذار تا بگریم چون ابر در بهاران",
        secondHemistichFa = "کز سنگ ناله خیزد روز وداع یاران",
        missingPhraseFa = "وداع یاران",
        distractorsFa = listOf("وصال دوستان", "نبرد گردان", "شروع باران"),
        hintTextFa = "لحظه جدایی دوستان که حتی سنگ را به ناله می‌آورد."
    )
)
