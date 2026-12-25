package com.example.game.sheryadetnare

/**
 * ۳۰ بیت اصیل و شناخته‌شده از خیام، پروین اعتصامی، عطار، باباطاهر، نظامی و ضرب‌المثل‌های منظوم فارسی (مالکیت عمومی):
 * ۱۰ بیت ساده، ۱۰ بیت متوسط و ۱۰ بیت ادبی و چالشی.
 */
internal val CLASSICS_AND_PROVERBS_COUPLETS: List<PoetryCoupletEntry> = listOf(
    // --- EASY (10) ---
    PoetryCoupletEntry(
        id = "pc_e01",
        collection = PoetryCollection.PROVERBS_CLASSICS,
        difficulty = PoetryDifficulty.EASY,
        poetNameFa = "مولوی",
        firstHemistichFa = "بیا تا قدر یکدیگر بدانیم",
        secondHemistichFa = "که تا ناگه ز یکدیگر نمانیم",
        missingPhraseFa = "قدر یکدیگر",
        distractorsFa = listOf("راه یکدیگر", "رنج یکدیگر", "نام یکدیگر"),
        hintTextFa = "دعوت به غنیمت‌شمردن هم‌نشینی پیش از جدایی."
    ),
    PoetryCoupletEntry(
        id = "pc_e02",
        collection = PoetryCollection.PROVERBS_CLASSICS,
        difficulty = PoetryDifficulty.EASY,
        poetNameFa = "خیام",
        firstHemistichFa = "این قافله عمر عجب می‌گذرد",
        secondHemistichFa = "دریاب دمی که با طرب می‌گذرد",
        missingPhraseFa = "قافله عمر",
        distractorsFa = listOf("ساحل صبر", "سایه ابر", "قصه دهر"),
        hintTextFa = "تشبیه شتاب گذر زندگی به کاروانی در راه."
    ),
    PoetryCoupletEntry(
        id = "pc_e03",
        collection = PoetryCollection.PROVERBS_CLASSICS,
        difficulty = PoetryDifficulty.EASY,
        poetNameFa = "ضرب‌المثل منظوم",
        firstHemistichFa = "نابرده رنج گنج میسر نمی‌شود",
        secondHemistichFa = "مزد آن گرفت جان برادر که کار کرد",
        missingPhraseFa = "رنج گنج",
        distractorsFa = listOf("بخت تخت", "سود جود", "نام کام"),
        hintTextFa = "پاداش و گنجینه که تنها با تلاش به دست می‌آید."
    ),
    PoetryCoupletEntry(
        id = "pc_e04",
        collection = PoetryCollection.PROVERBS_CLASSICS,
        difficulty = PoetryDifficulty.EASY,
        poetNameFa = "نظامی گنجوی",
        firstHemistichFa = "در نومیدی بسی امید است",
        secondHemistichFa = "پایان شب سیه سپید است",
        missingPhraseFa = "شب سیه",
        distractorsFa = listOf("راه دراز", "بام بلند", "ابر سیاه"),
        hintTextFa = "وعده روشنایی پس از تاریکی در بیت مشهور نظامی."
    ),
    PoetryCoupletEntry(
        id = "pc_e05",
        collection = PoetryCollection.PROVERBS_CLASSICS,
        difficulty = PoetryDifficulty.EASY,
        poetNameFa = "ضرب‌المثل منظوم",
        firstHemistichFa = "هر که بامش بیش برفش بیشتر",
        secondHemistichFa = "هر که بارش بیش رنجش بیشتر",
        missingPhraseFa = "برفش بیشتر",
        distractorsFa = listOf("بادش تندتر", "سقفش پست‌تر", "روزش بهتر"),
        hintTextFa = "هرچه دارایی و بزرگی بیشتر شود، دغدغه هم افزون‌تر است."
    ),
    PoetryCoupletEntry(
        id = "pc_e06",
        collection = PoetryCollection.PROVERBS_CLASSICS,
        difficulty = PoetryDifficulty.EASY,
        poetNameFa = "خیام",
        firstHemistichFa = "برخیز و مخور غم جهان گذران",
        secondHemistichFa = "بنشین و دمی به شادمانی گذران",
        missingPhraseFa = "شادمانی",
        distractorsFa = listOf("پریشانی", "ناتوانی", "سایه‌بانی"),
        hintTextFa = "پیشنهاد خیام برای گذراندن این دم گذرا."
    ),
    PoetryCoupletEntry(
        id = "pc_e07",
        collection = PoetryCollection.PROVERBS_CLASSICS,
        difficulty = PoetryDifficulty.EASY,
        poetNameFa = "باباطاهر",
        firstHemistichFa = "به صحرا بنگرم صحرا ته وینم",
        secondHemistichFa = "به دریا بنگرم دریا ته وینم",
        missingPhraseFa = "دریا ته وینم",
        distractorsFa = listOf("فردا ته وینم", "بالا ته وینم", "تنها ته وینم"),
        hintTextFa = "دوبیتی عاشقانه باباطاهر با گویش لری/پهلوی."
    ),
    PoetryCoupletEntry(
        id = "pc_e08",
        collection = PoetryCollection.PROVERBS_CLASSICS,
        difficulty = PoetryDifficulty.EASY,
        poetNameFa = "پروین اعتصامی",
        firstHemistichFa = "روزی گذشت پادشهی از گذرگهی",
        secondHemistichFa = "فریاد شوق بر سر هر کوی و بام خاست",
        missingPhraseFa = "فریاد شوق",
        distractorsFa = listOf("بانگ نبرد", "آوای غم", "باد خزان"),
        hintTextFa = "آغاز قصیده نامدار «اشک یتیم» پروین اعتصامی."
    ),
    PoetryCoupletEntry(
        id = "pc_e09",
        collection = PoetryCollection.PROVERBS_CLASSICS,
        difficulty = PoetryDifficulty.EASY,
        poetNameFa = "ضرب‌المثل منظوم",
        firstHemistichFa = "با هر که نشستیم از او رنگ گرفتیم",
        secondHemistichFa = "از یار نکو نام و ز بد ننگ گرفتیم",
        missingPhraseFa = "رنگ گرفتیم",
        distractorsFa = listOf("گنج گرفتیم", "سنگ گرفتیم", "چنگ گرفتیم"),
        hintTextFa = "اثرپذیری از هم‌نشین در ضرب‌المثل‌های منظوم."
    ),
    PoetryCoupletEntry(
        id = "pc_e10",
        collection = PoetryCollection.PROVERBS_CLASSICS,
        difficulty = PoetryDifficulty.EASY,
        poetNameFa = "نظامی گنجوی",
        firstHemistichFa = "هست کلید در گنج حکیم",
        secondHemistichFa = "بسم الله الرحمن الرحیم",
        missingPhraseFa = "گنج حکیم",
        distractorsFa = listOf("راه مستقیم", "عهد قدیم", "باغ نسیم"),
        hintTextFa = "آغاز مخزن‌الاسرار نظامی گنجوی."
    ),

    // --- MEDIUM (10) ---
    PoetryCoupletEntry(
        id = "pc_m01",
        collection = PoetryCollection.PROVERBS_CLASSICS,
        difficulty = PoetryDifficulty.MEDIUM,
        poetNameFa = "خیام",
        firstHemistichFa = "از دی که گذشت هیچ از او یاد مکن",
        secondHemistichFa = "فردا که نیامده است فریاد مکن",
        missingPhraseFa = "فریاد مکن",
        distractorsFa = listOf("آباد مکن", "بر باد مکن", "ایراد مکن"),
        hintTextFa = "رباعی خیام درباره رهاکردن دیروز و فردای نیامده."
    ),
    PoetryCoupletEntry(
        id = "pc_m02",
        collection = PoetryCollection.PROVERBS_CLASSICS,
        difficulty = PoetryDifficulty.MEDIUM,
        poetNameFa = "خیام",
        firstHemistichFa = "بر نامده و گذشته بنیاد مکن",
        secondHemistichFa = "حالی خوش باش و عمر بر باد مکن",
        missingPhraseFa = "بر باد مکن",
        distractorsFa = listOf("از یاد مکن", "فریاد مکن", "آزاد مکن"),
        hintTextFa = "پند دوم همان رباعی مشهور خیام."
    ),
    PoetryCoupletEntry(
        id = "pc_m03",
        collection = PoetryCollection.PROVERBS_CLASSICS,
        difficulty = PoetryDifficulty.MEDIUM,
        poetNameFa = "عطار نیشابوری",
        firstHemistichFa = "هفت شهر عشق را عطار گشت",
        secondHemistichFa = "ما هنوز اندر خم یک کوچه‌ایم",
        missingPhraseFa = "خم یک کوچه",
        distractorsFa = listOf("در یک خانه", "سر یک بام", "پی یک سایه"),
        hintTextFa = "تواضع در برابر گستردگی راه عرفان."
    ),
    PoetryCoupletEntry(
        id = "pc_m04",
        collection = PoetryCollection.PROVERBS_CLASSICS,
        difficulty = PoetryDifficulty.MEDIUM,
        poetNameFa = "پروین اعتصامی",
        firstHemistichFa = "آن کس که به قرآن و خبر زو خبری نیست",
        secondHemistichFa = "آن است که در عالم او جز اثری نیست",
        missingPhraseFa = "خبری نیست",
        distractorsFa = listOf("هنری نیست", "سفری نیست", "ثمری نیست"),
        hintTextFa = "قافیه مصراع نخست در بیت پندآموز."
    ),
    PoetryCoupletEntry(
        id = "pc_m05",
        collection = PoetryCollection.PROVERBS_CLASSICS,
        difficulty = PoetryDifficulty.MEDIUM,
        poetNameFa = "پروین اعتصامی",
        firstHemistichFa = "دید موسی یک شبانی را به راه",
        secondHemistichFa = "کای خدا و ای گزیده پادشاه",
        missingPhraseFa = "شبانی",
        distractorsFa = listOf("جوانی", "روانی", "سوار"),
        hintTextFa = "حکایت آشنای چوپان در ادب کهن فارسی."
    ),
    PoetryCoupletEntry(
        id = "pc_m06",
        collection = PoetryCollection.PROVERBS_CLASSICS,
        difficulty = PoetryDifficulty.MEDIUM,
        poetNameFa = "نظامی گنجوی",
        firstHemistichFa = "مرو کوی بدنامی و کج‌روی",
        secondHemistichFa = "که از راستی روی دولت شوی",
        missingPhraseFa = "راستی",
        distractorsFa = listOf("کاستی", "سستی", "پستی"),
        hintTextFa = "خصلتی که خوشبختی و دولت را به همراه دارد."
    ),
    PoetryCoupletEntry(
        id = "pc_m07",
        collection = PoetryCollection.PROVERBS_CLASSICS,
        difficulty = PoetryDifficulty.MEDIUM,
        poetNameFa = "رودکی",
        firstHemistichFa = "بوی جوی مولیان آید همی",
        secondHemistichFa = "یاد یار مهربان آید همی",
        missingPhraseFa = "جوی مولیان",
        distractorsFa = listOf("رود جیحون", "کوه آلپ", "باغ ریحان"),
        hintTextFa = "جویبار پرخاطره بخارا در سروده پدر شعر فارسی."
    ),
    PoetryCoupletEntry(
        id = "pc_m08",
        collection = PoetryCollection.PROVERBS_CLASSICS,
        difficulty = PoetryDifficulty.MEDIUM,
        poetNameFa = "رودکی",
        firstHemistichFa = "ریگ آموی و درشتی راه او",
        secondHemistichFa = "زیر پایم پرنیان آید همی",
        missingPhraseFa = "پرنیان",
        distractorsFa = listOf("ارغوان", "آسمان", "کهکشان"),
        hintTextFa = "پارچه نرم ابریشمی در قصیده رودکی."
    ),
    PoetryCoupletEntry(
        id = "pc_m09",
        collection = PoetryCollection.PROVERBS_CLASSICS,
        difficulty = PoetryDifficulty.MEDIUM,
        poetNameFa = "ناصرخسرو",
        firstHemistichFa = "درخت تو گر بار دانش بگیرد",
        secondHemistichFa = "به زیر آوری چرخ نیلوفری را",
        missingPhraseFa = "چرخ نیلوفری",
        distractorsFa = listOf("باغ سرسبز", "قصر مرمرین", "سایه ابری"),
        hintTextFa = "آسمان آبی‌رنگ در قصیده نامدار ناصرخسرو."
    ),
    PoetryCoupletEntry(
        id = "pc_m10",
        collection = PoetryCollection.PROVERBS_CLASSICS,
        difficulty = PoetryDifficulty.MEDIUM,
        poetNameFa = "ضرب‌المثل منظوم",
        firstHemistichFa = "چو کاری بی‌فضول من برآید",
        secondHemistichFa = "مرا در وی سخن گفتن نشاید",
        missingPhraseFa = "بی‌فضول",
        distractorsFa = listOf("بی‌دلیل", "بی‌اصول", "بی‌قبول"),
        hintTextFa = "بیتی از نظامی درباره دخالت‌نکردن بی‌جا در کار دیگران."
    ),

    // --- HARD (10) ---
    PoetryCoupletEntry(
        id = "pc_h01",
        collection = PoetryCollection.PROVERBS_CLASSICS,
        difficulty = PoetryDifficulty.HARD,
        poetNameFa = "خیام",
        firstHemistichFa = "هر سبزه که بر کنار جویی رسته است",
        secondHemistichFa = "گویی ز لب فرشته‌خویی رسته است",
        missingPhraseFa = "فرشته‌خویی",
        distractorsFa = listOf("شکرگویی", "سیاه‌مویی", "نیکورویی"),
        hintTextFa = "صفت زیبارویی که سبزه کنار جوی از یاد او می‌روید."
    ),
    PoetryCoupletEntry(
        id = "pc_h02",
        collection = PoetryCollection.PROVERBS_CLASSICS,
        difficulty = PoetryDifficulty.HARD,
        poetNameFa = "خیام",
        firstHemistichFa = "پا بر سر سبزه تا به خواری ننهی",
        secondHemistichFa = "کان سبزه ز خاک لاله‌رویی رسته است",
        missingPhraseFa = "به خواری",
        distractorsFa = listOf("به یاری", "به زاری", "به شادی"),
        hintTextFa = "هشدار خیام به لگدمال نکردن سبزه با بی‌احترامی."
    ),
    PoetryCoupletEntry(
        id = "pc_h03",
        collection = PoetryCollection.PROVERBS_CLASSICS,
        difficulty = PoetryDifficulty.HARD,
        poetNameFa = "باباطاهر",
        firstHemistichFa = "دل عاشق به پیغامی بسازد",
        secondHemistichFa = "خمار آلوده با جامی بسازد",
        missingPhraseFa = "خمار آلوده",
        distractorsFa = listOf("سفر‌کرده", "بهارآورده", "جوان‌مرده"),
        hintTextFa = "تشنه و مشتاقی که با یک جام آرام می‌گیرد."
    ),
    PoetryCoupletEntry(
        id = "pc_h04",
        collection = PoetryCollection.PROVERBS_CLASSICS,
        difficulty = PoetryDifficulty.HARD,
        poetNameFa = "باباطاهر",
        firstHemistichFa = "مرا کیفیت چشم تو کافیست",
        secondHemistichFa = "ریاضت‌کش به بادامی بسازد",
        missingPhraseFa = "ریاضت‌کش",
        distractorsFa = listOf("طبیعت‌گر", "سیاست‌گر", "حقیقت‌جو"),
        hintTextFa = "زاهدی که به اندک غذایی قانع است."
    ),
    PoetryCoupletEntry(
        id = "pc_h05",
        collection = PoetryCollection.PROVERBS_CLASSICS,
        difficulty = PoetryDifficulty.HARD,
        poetNameFa = "پروین اعتصامی",
        firstHemistichFa = "محتسب مستی به ره دید و گریبانش گرفت",
        secondHemistichFa = "مست گفت ای دوست این پیراهن است افسار نیست",
        missingPhraseFa = "افسار نیست",
        distractorsFa = listOf("دیوار نیست", "بازار نیست", "خار نیست"),
        hintTextFa = "پاسخ ظریف مست به مامور شهر در مناظره مشهور پروین."
    ),
    PoetryCoupletEntry(
        id = "pc_h06",
        collection = PoetryCollection.PROVERBS_CLASSICS,
        difficulty = PoetryDifficulty.HARD,
        poetNameFa = "خیام",
        firstHemistichFa = "یک چند به کودکی به استاد شدیم",
        secondHemistichFa = "یک چند به استادی خود شاد شدیم",
        missingPhraseFa = "به استاد",
        distractorsFa = listOf("به بازار", "به گلزار", "به دیدار"),
        hintTextFa = "آغاز رباعی نامدار خیام درباره گذر عمر و دانش."
    ),
    PoetryCoupletEntry(
        id = "pc_h07",
        collection = PoetryCollection.PROVERBS_CLASSICS,
        difficulty = PoetryDifficulty.HARD,
        poetNameFa = "عطار نیشابوری",
        firstHemistichFa = "از آن پس ره نبردم سوی خویش",
        secondHemistichFa = "که در سیمرغ دیدم روی خویش",
        missingPhraseFa = "سیمرغ",
        distractorsFa = listOf("عنقا", "هما", "طوطی"),
        hintTextFa = "پرنده اسطوره‌ای منطق‌الطیر عطار که آینه سی مرغ بود."
    ),
    PoetryCoupletEntry(
        id = "pc_h08",
        collection = PoetryCollection.PROVERBS_CLASSICS,
        difficulty = PoetryDifficulty.HARD,
        poetNameFa = "نظامی گنجوی",
        firstHemistichFa = "ای نام تو بهترین سرآغاز",
        secondHemistichFa = "بی نام تو نامه کی کنم باز",
        missingPhraseFa = "سرآغاز",
        distractorsFa = listOf("هم‌راز", "آواز", "پرواز"),
        hintTextFa = "مطلع مشهور لیلی و مجنون نظامی."
    ),
    PoetryCoupletEntry(
        id = "pc_h09",
        collection = PoetryCollection.PROVERBS_CLASSICS,
        difficulty = PoetryDifficulty.HARD,
        poetNameFa = "صائب تبریزی",
        firstHemistichFa = "تا توانی در جهان یکرنگ باش",
        secondHemistichFa = "قالی از بسیاررنگی زیر پا افتاده است",
        missingPhraseFa = "قالی",
        distractorsFa = listOf("جامه", "پرده", "لاله"),
        hintTextFa = "تمثیل زیبای صائب و ادب کلاسیک درباره یکرنگی."
    ),
    PoetryCoupletEntry(
        id = "pc_h10",
        collection = PoetryCollection.PROVERBS_CLASSICS,
        difficulty = PoetryDifficulty.HARD,
        poetNameFa = "صائب تبریزی",
        firstHemistichFa = "ریشه نخل کهن سال از جوان افزون‌تر است",
        secondHemistichFa = "بیشتر دلبستگی باشد به دنیا پیر را",
        missingPhraseFa = "ریشه نخل",
        distractorsFa = listOf("شاخه سرو", "برگ چنار", "سایه بید"),
        hintTextFa = "تک‌بیت نامدار صائب درباره دلبستگی سالخوردگان به دنیا."
    )
)
