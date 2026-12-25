package com.example.game.sheryadetnare

/**
 * ۳۰ بیت اصیل و شناخته‌شده از دیوان حافظ شیرازی (مالکیت عمومی / بدون حق نشر):
 * ۱۰ بیت ساده، ۱۰ بیت متوسط و ۱۰ بیت ادبی و چالشی.
 */
internal val HAFEZ_COUPLETS: List<PoetryCoupletEntry> = listOf(
    // --- EASY (10) ---
    PoetryCoupletEntry(
        id = "hf_e01",
        collection = PoetryCollection.HAFEZ,
        difficulty = PoetryDifficulty.EASY,
        poetNameFa = "حافظ",
        firstHemistichFa = "الا یا ایهاالساقی ادر کأسا و ناولها",
        secondHemistichFa = "که عشق آسان نمود اول ولی افتاد مشکل‌ها",
        missingPhraseFa = "مشکل‌ها",
        distractorsFa = listOf("فاصله‌ها", "سلسله‌ها", "غم‌ها"),
        hintTextFa = "مطلع دیوان حافظ درباره سختی راه عشق."
    ),
    PoetryCoupletEntry(
        id = "hf_e02",
        collection = PoetryCollection.HAFEZ,
        difficulty = PoetryDifficulty.EASY,
        poetNameFa = "حافظ",
        firstHemistichFa = "یوسف گمگشته بازآید به کنعان غم مخور",
        secondHemistichFa = "کلبه احزان شود روزی گلستان غم مخور",
        missingPhraseFa = "گلستان",
        distractorsFa = listOf("بهارستان", "شبستان", "خارستان"),
        hintTextFa = "مقابل کلبه احزان در امیدبخش‌ترین غزل حافظ."
    ),
    PoetryCoupletEntry(
        id = "hf_e03",
        collection = PoetryCollection.HAFEZ,
        difficulty = PoetryDifficulty.EASY,
        poetNameFa = "حافظ",
        firstHemistichFa = "اگر آن ترک شیرازی به دست آرد دل ما را",
        secondHemistichFa = "به خال هندویش بخشم سمرقند و بخارا را",
        missingPhraseFa = "سمرقند و بخارا",
        distractorsFa = listOf("شیراز و صفاهان", "ری و خراسان", "تخت و دارا"),
        hintTextFa = "دو شهر کهن آسیای میانه در بیت مشهور حافظ."
    ),
    PoetryCoupletEntry(
        id = "hf_e04",
        collection = PoetryCollection.HAFEZ,
        difficulty = PoetryDifficulty.EASY,
        poetNameFa = "حافظ",
        firstHemistichFa = "آسایش دو گیتی تفسیر این دو حرف است",
        secondHemistichFa = "با دوستان مروت با دشمنان مدارا",
        missingPhraseFa = "مدارا",
        distractorsFa = listOf("صفا", "وفا", "جفا"),
        hintTextFa = "نرمش و سازش در برابر دشمنان."
    ),
    PoetryCoupletEntry(
        id = "hf_e05",
        collection = PoetryCollection.HAFEZ,
        difficulty = PoetryDifficulty.EASY,
        poetNameFa = "حافظ",
        firstHemistichFa = "هرگز نمیرد آن که دلش زنده شد به عشق",
        secondHemistichFa = "ثبت است بر جریده عالم دوام ما",
        missingPhraseFa = "جریده",
        distractorsFa = listOf("سپیده", "صحیفه", "دریچه"),
        hintTextFa = "به معنای دفتر و کتاب ثبت جهان."
    ),
    PoetryCoupletEntry(
        id = "hf_e06",
        collection = PoetryCollection.HAFEZ,
        difficulty = PoetryDifficulty.EASY,
        poetNameFa = "حافظ",
        firstHemistichFa = "دل می‌رود ز دستم صاحبدلان خدا را",
        secondHemistichFa = "دردا که راز پنهان خواهد شد آشکارا",
        missingPhraseFa = "آشکارا",
        distractorsFa = listOf("ناپایدار", "بی‌صدا", "در مدارا"),
        hintTextFa = "متضاد «راز پنهان» در پایان مصراع دوم."
    ),
    PoetryCoupletEntry(
        id = "hf_e07",
        collection = PoetryCollection.HAFEZ,
        difficulty = PoetryDifficulty.EASY,
        poetNameFa = "حافظ",
        firstHemistichFa = "صلاح کار کجا و من خراب کجا",
        secondHemistichFa = "ببین تفاوت ره کز کجاست تا به کجا",
        missingPhraseFa = "تفاوت",
        distractorsFa = listOf("نهایت", "حکایت", "شرافت"),
        hintTextFa = "فاصله و فرق میان دو مسیر."
    ),
    PoetryCoupletEntry(
        id = "hf_e08",
        collection = PoetryCollection.HAFEZ,
        difficulty = PoetryDifficulty.EASY,
        poetNameFa = "حافظ",
        firstHemistichFa = "درخت دوستی بنشان که کام دل به بار آرد",
        secondHemistichFa = "نهال دشمنی برکن که رنج بی‌شمار آرد",
        missingPhraseFa = "نهال دشمنی",
        distractorsFa = listOf("گیاه کینه را", "بذر ناامیدی", "درخت بی‌وفا"),
        hintTextFa = "قرینه «درخت دوستی» در مصراع دوم."
    ),
    PoetryCoupletEntry(
        id = "hf_e09",
        collection = PoetryCollection.HAFEZ,
        difficulty = PoetryDifficulty.EASY,
        poetNameFa = "حافظ",
        firstHemistichFa = "شب تاریک و بیم موج و گردابی چنین هایل",
        secondHemistichFa = "کجا دانند حال ما سبکباران ساحل‌ها",
        missingPhraseFa = "سبکباران",
        distractorsFa = listOf("سفرکردگان", "خواب‌آلودگان", "رهگذران"),
        hintTextFa = "آنان که بی‌دغدغه و آسوده بر ساحل ایستاده‌اند."
    ),
    PoetryCoupletEntry(
        id = "hf_e10",
        collection = PoetryCollection.HAFEZ,
        difficulty = PoetryDifficulty.EASY,
        poetNameFa = "حافظ",
        firstHemistichFa = "بیا تا گل برافشانیم و می در ساغر اندازیم",
        secondHemistichFa = "فلک را سقف بشکافیم و طرحی نو دراندازیم",
        missingPhraseFa = "طرحی نو",
        distractorsFa = listOf("نقشی کهن", "راهی دراز", "بندی تازه"),
        hintTextFa = "آغاز کردن نقشه‌ای تازه در جهان."
    ),

    // --- MEDIUM (10) ---
    PoetryCoupletEntry(
        id = "hf_m01",
        collection = PoetryCollection.HAFEZ,
        difficulty = PoetryDifficulty.MEDIUM,
        poetNameFa = "حافظ",
        firstHemistichFa = "مزرع سبز فلک دیدم و داس مه نو",
        secondHemistichFa = "یادم از کشته خویش آمد و هنگام درو",
        missingPhraseFa = "داس مه نو",
        distractorsFa = listOf("جام می ناب", "شمع شب تار", "برق نگاه تو"),
        hintTextFa = "تشبیه هلال ماه تازه به ابزار دروکردن."
    ),
    PoetryCoupletEntry(
        id = "hf_m02",
        collection = PoetryCollection.HAFEZ,
        difficulty = PoetryDifficulty.MEDIUM,
        poetNameFa = "حافظ",
        firstHemistichFa = "صبا به لطف بگو آن غزال رعنا را",
        secondHemistichFa = "که سر به کوه و بیابان تو داده‌ای ما را",
        missingPhraseFa = "غزال رعنا",
        distractorsFa = listOf("نگار زیبا", "همای خوش‌رو", "پرنده‌ی شب"),
        hintTextFa = "استعاره از یار زیبا به آهوی خوش‌خرام."
    ),
    PoetryCoupletEntry(
        id = "hf_m03",
        collection = PoetryCollection.HAFEZ,
        difficulty = PoetryDifficulty.MEDIUM,
        poetNameFa = "حافظ",
        firstHemistichFa = "دوش دیدم که ملایک در میخانه زدند",
        secondHemistichFa = "گل آدم بسرشتند و به پیمانه زدند",
        missingPhraseFa = "در میخانه",
        distractorsFa = listOf("در کاشانه", "در بستان", "در پروانه"),
        hintTextFa = "فرشتگان شب گذشته بر در کدام جایگاه کوبیدند؟"
    ),
    PoetryCoupletEntry(
        id = "hf_m04",
        collection = PoetryCollection.HAFEZ,
        difficulty = PoetryDifficulty.MEDIUM,
        poetNameFa = "حافظ",
        firstHemistichFa = "حافظا می خور و رندی کن و خوش باش ولی",
        secondHemistichFa = "دام تزویر مکن چون دگران قرآن را",
        missingPhraseFa = "دام تزویر",
        distractorsFa = listOf("جام تردید", "بند تقدیر", "راه تقصیر"),
        hintTextFa = "استفاده ریاکارانه از کتاب مقدس مانند تله."
    ),
    PoetryCoupletEntry(
        id = "hf_m05",
        collection = PoetryCollection.HAFEZ,
        difficulty = PoetryDifficulty.MEDIUM,
        poetNameFa = "حافظ",
        firstHemistichFa = "در ازل پرتو حسنت ز تجلی دم زد",
        secondHemistichFa = "عشق پیدا شد و آتش به همه عالم زد",
        missingPhraseFa = "تجلی",
        distractorsFa = listOf("تمنی", "تبسم", "تحمل"),
        hintTextFa = "درخشش و آشکارشدن جمال ازلی."
    ),
    PoetryCoupletEntry(
        id = "hf_m06",
        collection = PoetryCollection.HAFEZ,
        difficulty = PoetryDifficulty.MEDIUM,
        poetNameFa = "حافظ",
        firstHemistichFa = "سال‌ها دل طلب جام جم از ما می‌کرد",
        secondHemistichFa = "وان چه خود داشت ز بیگانه تمنا می‌کرد",
        missingPhraseFa = "جام جم",
        distractorsFa = listOf("گنج نو", "ملک ری", "تخت زر"),
        hintTextFa = "جام جهان‌نمای جمشید در غزل مشهور حافظ."
    ),
    PoetryCoupletEntry(
        id = "hf_m07",
        collection = PoetryCollection.HAFEZ,
        difficulty = PoetryDifficulty.MEDIUM,
        poetNameFa = "حافظ",
        firstHemistichFa = "گفتم غم تو دارم گفتا غمت سرآید",
        secondHemistichFa = "گفتم که ماه من شو گفتا اگر برآید",
        missingPhraseFa = "ماه من",
        distractorsFa = listOf("جان من", "راه من", "یار من"),
        hintTextFa = "پاسخ شاعرانه معشوق: «اگر برآید»."
    ),
    PoetryCoupletEntry(
        id = "hf_m08",
        collection = PoetryCollection.HAFEZ,
        difficulty = PoetryDifficulty.MEDIUM,
        poetNameFa = "حافظ",
        firstHemistichFa = "ما را ز خیال تو چه پروای شراب است",
        secondHemistichFa = "خم گو سر خود گیر که خمخانه خراب است",
        missingPhraseFa = "خمخانه",
        distractorsFa = listOf("ویرانه", "کاشانه", "بتخانه"),
        hintTextFa = "جایی که خمره‌های می نگهداری می‌شود."
    ),
    PoetryCoupletEntry(
        id = "hf_m09",
        collection = PoetryCollection.HAFEZ,
        difficulty = PoetryDifficulty.MEDIUM,
        poetNameFa = "حافظ",
        firstHemistichFa = "سینه مالامال درد است ای دریغا مرهمی",
        secondHemistichFa = "دل ز تنهایی به جان آمد خدا را همدمی",
        missingPhraseFa = "همدمی",
        distractorsFa = listOf("محرمی", "عالمی", "آدمی"),
        hintTextFa = "یار و همراه دل در تنهایی."
    ),
    PoetryCoupletEntry(
        id = "hf_m10",
        collection = PoetryCollection.HAFEZ,
        difficulty = PoetryDifficulty.MEDIUM,
        poetNameFa = "حافظ",
        firstHemistichFa = "خوشا شیراز و وضع بی‌مثالش",
        secondHemistichFa = "خداوندا نگه دار از زوالش",
        missingPhraseFa = "زوالش",
        distractorsFa = listOf("خیالش", "ملالش", "کمالش"),
        hintTextFa = "نابودی و افول؛ دعای حافظ برای شیراز."
    ),

    // --- HARD (10) ---
    PoetryCoupletEntry(
        id = "hf_h01",
        collection = PoetryCollection.HAFEZ,
        difficulty = PoetryDifficulty.HARD,
        poetNameFa = "حافظ",
        firstHemistichFa = "جنگ هفتاد و دو ملت همه را عذر بنه",
        secondHemistichFa = "چون ندیدند حقیقت ره افسانه زدند",
        missingPhraseFa = "ره افسانه",
        distractorsFa = listOf("در میخانه", "سر پیمانه", "ره دیوانه"),
        hintTextFa = "رفتن در مسیر خیال و داستان‌پردازی به‌جای حقیقت."
    ),
    PoetryCoupletEntry(
        id = "hf_h02",
        collection = PoetryCollection.HAFEZ,
        difficulty = PoetryDifficulty.HARD,
        poetNameFa = "حافظ",
        firstHemistichFa = "آسمان بار امانت نتوانست کشید",
        secondHemistichFa = "قرعه کار به نام من دیوانه زدند",
        missingPhraseFa = "بار امانت",
        distractorsFa = listOf("تاج کرامت", "جام قیامت", "راز سلامت"),
        hintTextFa = "اشاره به آیه امانت الهی که آسمان تاب آوردنش را نداشت."
    ),
    PoetryCoupletEntry(
        id = "hf_h03",
        collection = PoetryCollection.HAFEZ,
        difficulty = PoetryDifficulty.HARD,
        poetNameFa = "حافظ",
        firstHemistichFa = "سر خدا که عارف سالک به کس نگفت",
        secondHemistichFa = "در حیرتم که باده فروش از کجا شنید",
        missingPhraseFa = "باده فروش",
        distractorsFa = listOf("محتسب شهر", "پیر مغان", "بلبل مست"),
        hintTextFa = "همان که راز ناگفته عارف را می‌دانست."
    ),
    PoetryCoupletEntry(
        id = "hf_h04",
        collection = PoetryCollection.HAFEZ,
        difficulty = PoetryDifficulty.HARD,
        poetNameFa = "حافظ",
        firstHemistichFa = "مقام امن و می بی‌غش و رفیق شفیق",
        secondHemistichFa = "گرت مدام میسر شود زهی توفیق",
        missingPhraseFa = "زهی توفیق",
        distractorsFa = listOf("خوشا تحقیق", "چه خوش تصدیق", "عجب تطبیق"),
        hintTextFa = "تحسین حافظ برای دست‌یابی به سه نعمت هم‌زمان."
    ),
    PoetryCoupletEntry(
        id = "hf_h05",
        collection = PoetryCollection.HAFEZ,
        difficulty = PoetryDifficulty.HARD,
        poetNameFa = "حافظ",
        firstHemistichFa = "بیا که قصر امل سخت سست‌بنیاد است",
        secondHemistichFa = "بیار باده که بنیاد عمر بر باد است",
        missingPhraseFa = "سست‌بنیاد",
        distractorsFa = listOf("تلخ‌فرجام", "دیربازآید", "دورپندار"),
        hintTextFa = "صفت کاخ آرزوها در مصراع نخست."
    ),
    PoetryCoupletEntry(
        id = "hf_h06",
        collection = PoetryCollection.HAFEZ,
        difficulty = PoetryDifficulty.HARD,
        poetNameFa = "حافظ",
        firstHemistichFa = "ما آزموده‌ایم در این شهر بخت خویش",
        secondHemistichFa = "بیرون کشید باید از این ورطه رخت خویش",
        missingPhraseFa = "ورطه",
        distractorsFa = listOf("کوچه", "شعله", "چاهک"),
        hintTextFa = "گرداب و جایگاه خطرناک که باید رخت از آن بیرون کشید."
    ),
    PoetryCoupletEntry(
        id = "hf_h07",
        collection = PoetryCollection.HAFEZ,
        difficulty = PoetryDifficulty.HARD,
        poetNameFa = "حافظ",
        firstHemistichFa = "فیض روح‌القدس ار باز مدد فرماید",
        secondHemistichFa = "دیگران هم بکنند آن چه مسیحا می‌کرد",
        missingPhraseFa = "مسیحا",
        distractorsFa = listOf("کلیما", "خضر را", "سلیمان"),
        hintTextFa = "پیامبر زنده و شفابخش با دم الهی."
    ),
    PoetryCoupletEntry(
        id = "hf_h08",
        collection = PoetryCollection.HAFEZ,
        difficulty = PoetryDifficulty.HARD,
        poetNameFa = "حافظ",
        firstHemistichFa = "در بیابان گر به شوق کعبه خواهی زد قدم",
        secondHemistichFa = "سرزنش‌ها گر کند خار مغیلان غم مخور",
        missingPhraseFa = "خار مغیلان",
        distractorsFa = listOf("باد بیابان", "سنگ زمانه", "گرگ بیابان"),
        hintTextFa = "تیغ درخت بیابانی در راه حجاز."
    ),
    PoetryCoupletEntry(
        id = "hf_h09",
        collection = PoetryCollection.HAFEZ,
        difficulty = PoetryDifficulty.HARD,
        poetNameFa = "حافظ",
        firstHemistichFa = "اگرچه باده فرح‌بخش و باد گل‌بیز است",
        secondHemistichFa = "به بانگ چنگ مخور می که محتسب تیز است",
        missingPhraseFa = "محتسب",
        distractorsFa = listOf("پاسبان", "واعظی", "شحنه را"),
        hintTextFa = "مامور نظارت بر بازار و شراب در شهر کهن."
    ),
    PoetryCoupletEntry(
        id = "hf_h10",
        collection = PoetryCollection.HAFEZ,
        difficulty = PoetryDifficulty.HARD,
        poetNameFa = "حافظ",
        firstHemistichFa = "سایه معشوق اگر افتاد بر عاشق چه شد",
        secondHemistichFa = "ما به او محتاج بودیم او به ما مشتاق بود",
        missingPhraseFa = "مشتاق",
        distractorsFa = listOf("محتاج", "همراز", "دلشاد"),
        hintTextFa = "دارای شوق و آرزومندی در برابر نیاز عاشق."
    )
)
