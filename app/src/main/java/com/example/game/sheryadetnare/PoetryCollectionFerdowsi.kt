package com.example.game.sheryadetnare

/**
 * ۳۰ بیت اصیل و شناخته‌شده از شاهنامه حکیم ابوالقاسم فردوسی (مالکیت عمومی):
 * ۱۰ بیت ساده، ۱۰ بیت متوسط و ۱۰ بیت ادبی و چالشی.
 */
internal val FERDOWSI_COUPLETS: List<PoetryCoupletEntry> = listOf(
    // --- EASY (10) ---
    PoetryCoupletEntry(
        id = "fd_e01",
        collection = PoetryCollection.FERDOWSI,
        difficulty = PoetryDifficulty.EASY,
        poetNameFa = "فردوسی",
        firstHemistichFa = "به نام خداوند جان و خرد",
        secondHemistichFa = "کزین برتر اندیشه برنگذرد",
        missingPhraseFa = "جان و خرد",
        distractorsFa = listOf("گنج و هنر", "تخت و کلاه", "تیغ و سپر"),
        hintTextFa = "مطلع جاودان شاهنامه حکیم توس."
    ),
    PoetryCoupletEntry(
        id = "fd_e02",
        collection = PoetryCollection.FERDOWSI,
        difficulty = PoetryDifficulty.EASY,
        poetNameFa = "فردوسی",
        firstHemistichFa = "توانا بود هر که دانا بود",
        secondHemistichFa = "ز دانش دل پیر برنا بود",
        missingPhraseFa = "برنا بود",
        distractorsFa = listOf("تنها بود", "بینا بود", "شیدا بود"),
        hintTextFa = "جوان و سرحال ماندن دل پیر از دانش."
    ),
    PoetryCoupletEntry(
        id = "fd_e03",
        collection = PoetryCollection.FERDOWSI,
        difficulty = PoetryDifficulty.EASY,
        poetNameFa = "فردوسی",
        firstHemistichFa = "چو ایران نباشد تن من مباد",
        secondHemistichFa = "بدین بوم و بر زنده یک تن مباد",
        missingPhraseFa = "بوم و بر",
        distractorsFa = listOf("کوه و در", "دشت و زر", "سنگ و سر"),
        hintTextFa = "سرزمین و دیار مادری در حماسه شاهنامه."
    ),
    PoetryCoupletEntry(
        id = "fd_e04",
        collection = PoetryCollection.FERDOWSI,
        difficulty = PoetryDifficulty.EASY,
        poetNameFa = "فردوسی",
        firstHemistichFa = "بسی رنج بردم در این سال سی",
        secondHemistichFa = "عجم زنده کردم بدین پارسی",
        missingPhraseFa = "سال سی",
        distractorsFa = listOf("راه دراز", "بوم کهن", "کار بزرگ"),
        hintTextFa = "مدت‌زمان سرودن شاهنامه توسط فردوسی."
    ),
    PoetryCoupletEntry(
        id = "fd_e05",
        collection = PoetryCollection.FERDOWSI,
        difficulty = PoetryDifficulty.EASY,
        poetNameFa = "فردوسی",
        firstHemistichFa = "میازار موری که دانه‌کش است",
        secondHemistichFa = "که جان دارد و جان شیرین خوش است",
        missingPhraseFa = "دانه‌کش",
        distractorsFa = listOf("پادشاه", "بی‌نوا", "خاموش"),
        hintTextFa = "صفت مورچه‌ای که در پی روزی خود است."
    ),
    PoetryCoupletEntry(
        id = "fd_e06",
        collection = PoetryCollection.FERDOWSI,
        difficulty = PoetryDifficulty.EASY,
        poetNameFa = "فردوسی",
        firstHemistichFa = "جهان یادگار است و ما رفتنی",
        secondHemistichFa = "به گیتی نماند به جز مردمی",
        missingPhraseFa = "مردمی",
        distractorsFa = listOf("پادشاهی", "زر و سیم", "جوانی"),
        hintTextFa = "تنها خصلتی که در جهان باقی می‌ماند."
    ),
    PoetryCoupletEntry(
        id = "fd_e07",
        collection = PoetryCollection.FERDOWSI,
        difficulty = PoetryDifficulty.EASY,
        poetNameFa = "فردوسی",
        firstHemistichFa = "فریدون فرخ فرشته نبود",
        secondHemistichFa = "ز مشک و ز عنبر سرشته نبود",
        missingPhraseFa = "مشک و ز عنبر",
        distractorsFa = listOf("خاک و ز آهن", "آب و ز آتش", "سنگ و ز مرمر"),
        hintTextFa = "دو عطر گران‌بها که فریدون از آن‌ها سرشته نشده بود."
    ),
    PoetryCoupletEntry(
        id = "fd_e08",
        collection = PoetryCollection.FERDOWSI,
        difficulty = PoetryDifficulty.EASY,
        poetNameFa = "فردوسی",
        firstHemistichFa = "به داد و دهش یافت آن نیکویی",
        secondHemistichFa = "تو داد و دهش کن فریدون تویی",
        missingPhraseFa = "داد و دهش",
        distractorsFa = listOf("رزم و سپر", "تخت و کمر", "بزم و شراب"),
        hintTextFa = "عدالت و بخشندگی؛ راز بزرگی فریدون."
    ),
    PoetryCoupletEntry(
        id = "fd_e09",
        collection = PoetryCollection.FERDOWSI,
        difficulty = PoetryDifficulty.EASY,
        poetNameFa = "فردوسی",
        firstHemistichFa = "همه سر به سر تن به کشتن دهیم",
        secondHemistichFa = "از آن به که کشور به دشمن دهیم",
        missingPhraseFa = "کشور به دشمن",
        distractorsFa = listOf("سایه به ابر", "نامه به پیک", "تاج به شاه"),
        hintTextFa = "فداکاری برای حفظ میهن در برابر بیگانه."
    ),
    PoetryCoupletEntry(
        id = "fd_e10",
        collection = PoetryCollection.FERDOWSI,
        difficulty = PoetryDifficulty.EASY,
        poetNameFa = "فردوسی",
        firstHemistichFa = "نمیرم از این پس که من زنده‌ام",
        secondHemistichFa = "که تخم سخن را پراکنده‌ام",
        missingPhraseFa = "تخم سخن",
        distractorsFa = listOf("بذر طلا", "خاک دیار", "نام سپهر"),
        hintTextFa = "بذر شعر و کلام که جاودانگی می‌آورد."
    ),

    // --- MEDIUM (10) ---
    PoetryCoupletEntry(
        id = "fd_m01",
        collection = PoetryCollection.FERDOWSI,
        difficulty = PoetryDifficulty.MEDIUM,
        poetNameFa = "فردوسی",
        firstHemistichFa = "درختی که تلخ است وی را سرشت",
        secondHemistichFa = "گرش برنشانی به باغ بهشت",
        missingPhraseFa = "باغ بهشت",
        distractorsFa = listOf("دشت و دمن", "کوه بلند", "کنار جوی"),
        hintTextFa = "حتی اگر درخت تلخ را در بهترین باغ بنشانی."
    ),
    PoetryCoupletEntry(
        id = "fd_m02",
        collection = PoetryCollection.FERDOWSI,
        difficulty = PoetryDifficulty.MEDIUM,
        poetNameFa = "فردوسی",
        firstHemistichFa = "خداوند نام و خداوند جای",
        secondHemistichFa = "خداوند روزی‌ده رهنمای",
        missingPhraseFa = "روزی‌ده",
        distractorsFa = listOf("فرمان‌بر", "پاینده", "آفرینش"),
        hintTextFa = "بخشی از ستایش آغازین شاهنامه."
    ),
    PoetryCoupletEntry(
        id = "fd_m03",
        collection = PoetryCollection.FERDOWSI,
        difficulty = PoetryDifficulty.MEDIUM,
        poetNameFa = "فردوسی",
        firstHemistichFa = "جهان را بلندی و پستی تویی",
        secondHemistichFa = "ندانم چه ای هر چه هستی تویی",
        missingPhraseFa = "بلندی و پستی",
        distractorsFa = listOf("سپیدی و مستی", "درخشش و سختی", "بهار و درشتی"),
        hintTextFa = "مناجات مشهور آغاز شاهنامه با آفریدگار."
    ),
    PoetryCoupletEntry(
        id = "fd_m04",
        collection = PoetryCollection.FERDOWSI,
        difficulty = PoetryDifficulty.MEDIUM,
        poetNameFa = "فردوسی",
        firstHemistichFa = "ز گهواره تا گور دانش بجوی",
        secondHemistichFa = "به پیری مکن تکیه بر شست‌وشوی",
        missingPhraseFa = "دانش بجوی",
        distractorsFa = listOf("شادی بجوی", "ثروت بجوی", "راحت بجوی"),
        hintTextFa = "تأکید بر دانش‌آموزی در تمام طول زندگی."
    ),
    PoetryCoupletEntry(
        id = "fd_m05",
        collection = PoetryCollection.FERDOWSI,
        difficulty = PoetryDifficulty.MEDIUM,
        poetNameFa = "فردوسی",
        firstHemistichFa = "سخن بهتر از گوهر شاهوار",
        secondHemistichFa = "به گنجور گیتی بماند به کار",
        missingPhraseFa = "گوهر شاهوار",
        distractorsFa = listOf("تاج و نگین", "تیغ دو‌سر", "رخش دوان"),
        hintTextFa = "برتری سخن نیکو بر جواهر سلطنتی."
    ),
    PoetryCoupletEntry(
        id = "fd_m06",
        collection = PoetryCollection.FERDOWSI,
        difficulty = PoetryDifficulty.MEDIUM,
        poetNameFa = "فردوسی",
        firstHemistichFa = "دریغ است ایران که ویران شود",
        secondHemistichFa = "کنام پلنگان و شیران شود",
        missingPhraseFa = "پلنگان و شیران",
        distractorsFa = listOf("کلاغان و بومان", "موران و ماران", "آهوی دشت"),
        hintTextFa = "داغ ویرانی ایران در سخن پهلوانان شاهنامه."
    ),
    PoetryCoupletEntry(
        id = "fd_m07",
        collection = PoetryCollection.FERDOWSI,
        difficulty = PoetryDifficulty.MEDIUM,
        poetNameFa = "فردوسی",
        firstHemistichFa = "خرد چشم جان است چون بنگری",
        secondHemistichFa = "تو بی‌چشم شادان جهان نسپری",
        missingPhraseFa = "چشم جان",
        distractorsFa = listOf("نور راه", "گنج شاه", "تخت کام"),
        hintTextFa = "ستایش خرد در دیباچه شاهنامه."
    ),
    PoetryCoupletEntry(
        id = "fd_m08",
        collection = PoetryCollection.FERDOWSI,
        difficulty = PoetryDifficulty.MEDIUM,
        poetNameFa = "فردوسی",
        firstHemistichFa = "چو رستم ز دشت آمدی نزد شاه",
        secondHemistichFa = "ببوسید خاک و برآمد به گاه",
        missingPhraseFa = "نزد شاه",
        distractorsFa = listOf("روی راه", "سوی ماه", "بر سپاه"),
        hintTextFa = "ادب پهلوانی رستم هنگام ورود به بارگاه."
    ),
    PoetryCoupletEntry(
        id = "fd_m09",
        collection = PoetryCollection.FERDOWSI,
        difficulty = PoetryDifficulty.MEDIUM,
        poetNameFa = "فردوسی",
        firstHemistichFa = "هر آن کس که دارد هوش و رای و دین",
        secondHemistichFa = "پس از مرگ بر من کند آفرین",
        missingPhraseFa = "آفرین",
        distractorsFa = listOf("سرزنش", "داوری", "نافرین"),
        hintTextFa = "پاداش معنوی فردوسی از آیندگان خردمند."
    ),
    PoetryCoupletEntry(
        id = "fd_m10",
        collection = PoetryCollection.FERDOWSI,
        difficulty = PoetryDifficulty.MEDIUM,
        poetNameFa = "فردوسی",
        firstHemistichFa = "پی افکندم از نظم کاخی بلند",
        secondHemistichFa = "که از باد و باران نیابد گزند",
        missingPhraseFa = "کاخی بلند",
        distractorsFa = listOf("شهری کهن", "دژی استوار", "باغی قشنگ"),
        hintTextFa = "استعاره فردوسی از جاودانگی شاهنامه."
    ),

    // --- HARD (10) ---
    PoetryCoupletEntry(
        id = "fd_h01",
        collection = PoetryCollection.FERDOWSI,
        difficulty = PoetryDifficulty.HARD,
        poetNameFa = "فردوسی",
        firstHemistichFa = "سیاه اندرون باشد و سنگدل",
        secondHemistichFa = "که خواهد که موری شود تنگدل",
        missingPhraseFa = "سنگدل",
        distractorsFa = listOf("سخت‌جان", "کندرو", "دیر‌خشم"),
        hintTextFa = "صفت کسی که آزار مورچه‌ای را بخواهد."
    ),
    PoetryCoupletEntry(
        id = "fd_h02",
        collection = PoetryCollection.FERDOWSI,
        difficulty = PoetryDifficulty.HARD,
        poetNameFa = "فردوسی",
        firstHemistichFa = "ز روز گذر کردن اندیشه کن",
        secondHemistichFa = "پرستیدن دادگر پیشه کن",
        missingPhraseFa = "دادگر",
        distractorsFa = listOf("نامور", "دادخواه", "پهلوان"),
        hintTextFa = "پند فردوسی درباره یاد مرگ و پرستش آفریدگار عادل."
    ),
    PoetryCoupletEntry(
        id = "fd_h03",
        collection = PoetryCollection.FERDOWSI,
        difficulty = PoetryDifficulty.HARD,
        poetNameFa = "فردوسی",
        firstHemistichFa = "زمانه چو بنمود روی دژم",
        secondHemistichFa = "نباید فزودن بر این بار غم",
        missingPhraseFa = "روی دژم",
        distractorsFa = listOf("روی خوش", "باد سرد", "شب تیره"),
        hintTextFa = "چهره خشمگین و اندوهگین روزگار."
    ),
    PoetryCoupletEntry(
        id = "fd_h04",
        collection = PoetryCollection.FERDOWSI,
        difficulty = PoetryDifficulty.HARD,
        poetNameFa = "فردوسی",
        firstHemistichFa = "ور از جوی خلدش به هنگام آب",
        secondHemistichFa = "به بیخ انگبین ریزی و شهد ناب",
        missingPhraseFa = "انگبین",
        distractorsFa = listOf("ارغوان", "یاسمن", "آسمان"),
        hintTextFa = "واژه کهن فارسی به معنای عسل."
    ),
    PoetryCoupletEntry(
        id = "fd_h05",
        collection = PoetryCollection.FERDOWSI,
        difficulty = PoetryDifficulty.HARD,
        poetNameFa = "فردوسی",
        firstHemistichFa = "سرانجام گوهر به کار آورد",
        secondHemistichFa = "همان میوه تلخ بار آورد",
        missingPhraseFa = "میوه تلخ",
        distractorsFa = listOf("برگ زرین", "شاخه خشک", "گل زیبا"),
        hintTextFa = "سرنوشت درختی که سرشتش تلخ است."
    ),
    PoetryCoupletEntry(
        id = "fd_h06",
        collection = PoetryCollection.FERDOWSI,
        difficulty = PoetryDifficulty.HARD,
        poetNameFa = "فردوسی",
        firstHemistichFa = "اگر چرخ گردان کشد زین تو",
        secondHemistichFa = "سرانجام خاک است بالین تو",
        missingPhraseFa = "بالین تو",
        distractorsFa = listOf("تاج و نگین", "آیین تو", "تضمین تو"),
        hintTextFa = "پایان کار همه بزرگان در گردش روزگار."
    ),
    PoetryCoupletEntry(
        id = "fd_h07",
        collection = PoetryCollection.FERDOWSI,
        difficulty = PoetryDifficulty.HARD,
        poetNameFa = "فردوسی",
        firstHemistichFa = "به پیش سپاه اندرون پهلوان",
        secondHemistichFa = "همی‌تاخت بر رخش تیزدوان",
        missingPhraseFa = "رخش تیزدوان",
        distractorsFa = listOf("اسپ سیه", "زره گران", "تیغ بران"),
        hintTextFa = "نام اسب افسانه‌ای رستم دستان."
    ),
    PoetryCoupletEntry(
        id = "fd_h08",
        collection = PoetryCollection.FERDOWSI,
        difficulty = PoetryDifficulty.HARD,
        poetNameFa = "فردوسی",
        firstHemistichFa = "اگر تندبادی برآید ز کنج",
        secondHemistichFa = "به خاک افکند نارسیده ترنج",
        missingPhraseFa = "نارسیده ترنج",
        distractorsFa = listOf("شاخه سپیدار", "غنچه لاله", "پیکر پیر"),
        hintTextFa = "میوه‌ای که در سوگ سهراب زود هنگام بر خاک می‌افتد."
    ),
    PoetryCoupletEntry(
        id = "fd_h09",
        collection = PoetryCollection.FERDOWSI,
        difficulty = PoetryDifficulty.HARD,
        poetNameFa = "فردوسی",
        firstHemistichFa = "به نیکی گرای و میازار کس",
        secondHemistichFa = "که ره رستگاری همین است و بس",
        missingPhraseFa = "رستگاری",
        distractorsFa = listOf("شهریاری", "پایداری", "کامگاری"),
        hintTextFa = "کوتاه‌ترین و کامل‌ترین پند اخلاقی فردوسی."
    ),
    PoetryCoupletEntry(
        id = "fd_h10",
        collection = PoetryCollection.FERDOWSI,
        difficulty = PoetryDifficulty.HARD,
        poetNameFa = "فردوسی",
        firstHemistichFa = "نگه کن سحرگاه تا بشنوی",
        secondHemistichFa = "ز بلبل سخن گفتن پهلوی",
        missingPhraseFa = "پهلوی",
        distractorsFa = listOf("معنوی", "خسروی", "آشنا"),
        hintTextFa = "زبان کهن ایرانی که بلبل به آن سخن می‌گوید."
    )
)
