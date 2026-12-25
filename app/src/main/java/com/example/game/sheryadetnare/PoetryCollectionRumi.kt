package com.example.game.sheryadetnare

/**
 * ۳۰ بیت اصیل و شناخته‌شده از مولوی (مثنوی معنوی و دیوان شمس — مالکیت عمومی):
 * ۱۰ بیت ساده، ۱۰ بیت متوسط و ۱۰ بیت ادبی و چالشی.
 */
internal val RUMI_COUPLETS: List<PoetryCoupletEntry> = listOf(
    // --- EASY (10) ---
    PoetryCoupletEntry(
        id = "rm_e01",
        collection = PoetryCollection.RUMI,
        difficulty = PoetryDifficulty.EASY,
        poetNameFa = "مولوی",
        firstHemistichFa = "بشنو از نی چون حکایت می‌کند",
        secondHemistichFa = "از جدایی‌ها شکایت می‌کند",
        missingPhraseFa = "جدایی‌ها",
        distractorsFa = listOf("آشنایی‌ها", "بی‌وفایی‌ها", "تاریکی‌ها"),
        hintTextFa = "آغاز نی‌نامه مثنوی و موضوع شکایت نی."
    ),
    PoetryCoupletEntry(
        id = "rm_e02",
        collection = PoetryCollection.RUMI,
        difficulty = PoetryDifficulty.EASY,
        poetNameFa = "مولوی",
        firstHemistichFa = "ای قوم به حج رفته کجایید کجایید",
        secondHemistichFa = "معشوق همین جاست بیایید بیایید",
        missingPhraseFa = "معشوق",
        distractorsFa = listOf("مقصود", "محبوب", "خورشید"),
        hintTextFa = "آن‌که مولوی می‌گوید در همین نزدیکی و درون دل است."
    ),
    PoetryCoupletEntry(
        id = "rm_e03",
        collection = PoetryCollection.RUMI,
        difficulty = PoetryDifficulty.EASY,
        poetNameFa = "مولوی",
        firstHemistichFa = "آب در کوزه و ما تشنه‌لبان می‌گردیم",
        secondHemistichFa = "یار در خانه و ما گرد جهان می‌گردیم",
        missingPhraseFa = "گرد جهان",
        distractorsFa = listOf("پشت زمان", "سوی آسمان", "توی بیابان"),
        hintTextFa = "سرگردانی در جست‌وجوی آن‌چه در خانه است."
    ),
    PoetryCoupletEntry(
        id = "rm_e04",
        collection = PoetryCollection.RUMI,
        difficulty = PoetryDifficulty.EASY,
        poetNameFa = "مولوی",
        firstHemistichFa = "هر کسی از ظن خود شد یار من",
        secondHemistichFa = "از درون من نجست اسرار من",
        missingPhraseFa = "اسرار من",
        distractorsFa = listOf("گفتار من", "آزار من", "کردار من"),
        hintTextFa = "رازهای درونی که از ظاهر دیده نمی‌شود."
    ),
    PoetryCoupletEntry(
        id = "rm_e05",
        collection = PoetryCollection.RUMI,
        difficulty = PoetryDifficulty.EASY,
        poetNameFa = "مولوی",
        firstHemistichFa = "من از برای وصل کردن آمدم",
        secondHemistichFa = "نی از برای فصل کردن آمدم",
        missingPhraseFa = "فصل کردن",
        distractorsFa = listOf("ترک کردن", "قصد کردن", "صبر کردن"),
        hintTextFa = "جدایی انداختن؛ در مقابل «وصل کردن»."
    ),
    PoetryCoupletEntry(
        id = "rm_e06",
        collection = PoetryCollection.RUMI,
        difficulty = PoetryDifficulty.EASY,
        poetNameFa = "مولوی",
        firstHemistichFa = "چون که گل رفت و گلستان درگذشت",
        secondHemistichFa = "نشنوی زان پس ز بلبل سرگذشت",
        missingPhraseFa = "بلبل",
        distractorsFa = listOf("قمری", "طوطی", "لاله"),
        hintTextFa = "پرنده نغمه‌خوان عاشق گل."
    ),
    PoetryCoupletEntry(
        id = "rm_e07",
        collection = PoetryCollection.RUMI,
        difficulty = PoetryDifficulty.EASY,
        poetNameFa = "مولوی",
        firstHemistichFa = "ای برادر تو همان اندیشه‌ای",
        secondHemistichFa = "مابقی تو استخوان و ریشه‌ای",
        missingPhraseFa = "اندیشه‌ای",
        distractorsFa = listOf("پرده و سایه‌ای", "نغمه و بانگی", "برگ و خزانی"),
        hintTextFa = "گوهر واقعی انسان از نگاه مولوی در مثنوی."
    ),
    PoetryCoupletEntry(
        id = "rm_e08",
        collection = PoetryCollection.RUMI,
        difficulty = PoetryDifficulty.EASY,
        poetNameFa = "مولوی",
        firstHemistichFa = "آفتاب آمد دلیل آفتاب",
        secondHemistichFa = "گر دلیلت باید از وی رو متاب",
        missingPhraseFa = "دلیل آفتاب",
        distractorsFa = listOf("فروغ ماهتاب", "نشان آب ناب", "امید بی‌حساب"),
        hintTextFa = "روشنی خورشید که خودش گواه خویش است."
    ),
    PoetryCoupletEntry(
        id = "rm_e09",
        collection = PoetryCollection.RUMI,
        difficulty = PoetryDifficulty.EASY,
        poetNameFa = "مولوی",
        firstHemistichFa = "سخت‌گیری و تعصب خامی است",
        secondHemistichFa = "تا جنینی کار خون‌آشامی است",
        missingPhraseFa = "تعصب",
        distractorsFa = listOf("تحمل", "تفکر", "تواضع"),
        hintTextFa = "پافشاری خشک و بی‌مدارا که نشانه ناپختگی است."
    ),
    PoetryCoupletEntry(
        id = "rm_e10",
        collection = PoetryCollection.RUMI,
        difficulty = PoetryDifficulty.EASY,
        poetNameFa = "مولوی",
        firstHemistichFa = "تا در طلب گوهر کانی کانی",
        secondHemistichFa = "تا در هوس لقمه نانی نانی",
        missingPhraseFa = "لقمه نانی",
        distractorsFa = listOf("جام شرابی", "نغمه‌ی سازی", "قطره‌ی آبی"),
        hintTextFa = "اگر در پی خوراک دنیوی باشی، همان‌قدر ارزش داری."
    ),

    // --- MEDIUM (10) ---
    PoetryCoupletEntry(
        id = "rm_m01",
        collection = PoetryCollection.RUMI,
        difficulty = PoetryDifficulty.MEDIUM,
        poetNameFa = "مولوی",
        firstHemistichFa = "کز نیستان تا مرا ببریده‌اند",
        secondHemistichFa = "در نفیرم مرد و زن نالیده‌اند",
        missingPhraseFa = "نفیرم",
        distractorsFa = listOf("ضمیرم", "مسیرم", "حریرم"),
        hintTextFa = "بانگ و ناله بلند نی پس از جدایی از نیستان."
    ),
    PoetryCoupletEntry(
        id = "rm_m02",
        collection = PoetryCollection.RUMI,
        difficulty = PoetryDifficulty.MEDIUM,
        poetNameFa = "مولوی",
        firstHemistichFa = "در نیابد حال پخته هیچ خام",
        secondHemistichFa = "پس سخن کوتاه باید والسلام",
        missingPhraseFa = "هیچ خام",
        distractorsFa = listOf("اهل شام", "نام و کام", "پیر عام"),
        hintTextFa = "آدم ناآزموده که حال پخته را درنمی‌یابد."
    ),
    PoetryCoupletEntry(
        id = "rm_m03",
        collection = PoetryCollection.RUMI,
        difficulty = PoetryDifficulty.MEDIUM,
        poetNameFa = "مولوی",
        firstHemistichFa = "از محبت تلخ‌ها شیرین شود",
        secondHemistichFa = "از محبت مس‌ها زرین شود",
        missingPhraseFa = "زرین",
        distractorsFa = listOf("سیمین", "رنگین", "سنگین"),
        hintTextFa = "تبدیل فلز کم‌ارزش به طلا با کیمیای مهر."
    ),
    PoetryCoupletEntry(
        id = "rm_m04",
        collection = PoetryCollection.RUMI,
        difficulty = PoetryDifficulty.MEDIUM,
        poetNameFa = "مولوی",
        firstHemistichFa = "هر که را جامه ز عشقی چاک شد",
        secondHemistichFa = "او ز حرص و عیب کلی پاک شد",
        missingPhraseFa = "حرص و عیب",
        distractorsFa = listOf("خواب و خور", "رنج و درد", "بیم و مرگ"),
        hintTextFa = "دو آلودگی که با عشق از دل زدوده می‌شوند."
    ),
    PoetryCoupletEntry(
        id = "rm_m05",
        collection = PoetryCollection.RUMI,
        difficulty = PoetryDifficulty.MEDIUM,
        poetNameFa = "مولوی",
        firstHemistichFa = "سیر نمی‌شوم ز تو نیست جز این گناه من",
        secondHemistichFa = "سیر مشو ز رحمتم ای دو جهان پناه من",
        missingPhraseFa = "پناه من",
        distractorsFa = listOf("نگاه من", "گواه من", "تباه من"),
        hintTextFa = "تکیه‌گاه شاعر در هر دو جهان."
    ),
    PoetryCoupletEntry(
        id = "rm_m06",
        collection = PoetryCollection.RUMI,
        difficulty = PoetryDifficulty.MEDIUM,
        poetNameFa = "مولوی",
        firstHemistichFa = "هست مهمانخانه این تن ای جوان",
        secondHemistichFa = "هر صباحی ضیف نو آید دوان",
        missingPhraseFa = "مهمانخانه",
        distractorsFa = listOf("ویرانخانه", "آتشخانه", "شکرخانه"),
        hintTextFa = "تشبیه وجود انسان به سرایی که اندیشه‌ها در آن وارد می‌شوند."
    ),
    PoetryCoupletEntry(
        id = "rm_m07",
        collection = PoetryCollection.RUMI,
        difficulty = PoetryDifficulty.MEDIUM,
        poetNameFa = "مولوی",
        firstHemistichFa = "بند بگسل باش آزاد ای پسر",
        secondHemistichFa = "چند باشی بند سیم و بند زر",
        missingPhraseFa = "سیم و بند زر",
        distractorsFa = listOf("آب و باد تر", "تخت و تاج سر", "رنج بی‌ثمر"),
        hintTextFa = "وابستگی به نقره و طلا در پند مثنوی."
    ),
    PoetryCoupletEntry(
        id = "rm_m08",
        collection = PoetryCollection.RUMI,
        difficulty = PoetryDifficulty.MEDIUM,
        poetNameFa = "مولوی",
        firstHemistichFa = "آتش است این بانگ نای و نیست باد",
        secondHemistichFa = "هر که این آتش ندارد نیست باد",
        missingPhraseFa = "بانگ نای",
        distractorsFa = listOf("سوز دل", "رای پیر", "موج آب"),
        hintTextFa = "صدای نی که از آتش عشق می‌دمد نه از هوای ساده."
    ),
    PoetryCoupletEntry(
        id = "rm_m09",
        collection = PoetryCollection.RUMI,
        difficulty = PoetryDifficulty.MEDIUM,
        poetNameFa = "مولوی",
        firstHemistichFa = "پای استدلالیان چوبین بود",
        secondHemistichFa = "پای چوبین سخت بی‌تمکین بود",
        missingPhraseFa = "چوبین",
        distractorsFa = listOf("آهنین", "سنگین", "رنگین"),
        hintTextFa = "تشبیه تکیه‌گاه عقل خشک به پای مصنوعی بی‌استواری."
    ),
    PoetryCoupletEntry(
        id = "rm_m10",
        collection = PoetryCollection.RUMI,
        difficulty = PoetryDifficulty.MEDIUM,
        poetNameFa = "مولوی",
        firstHemistichFa = "مرده بودم زنده شدم گریه بودم خنده شدم",
        secondHemistichFa = "دولت عشق آمد و من دولت پاینده شدم",
        missingPhraseFa = "دولت پاینده",
        distractorsFa = listOf("شاهد آینده", "بخت فریبنده", "نور درخشنده"),
        hintTextFa = "خوشبختی جاودان با آمدن عشق در دیوان شمس."
    ),

    // --- HARD (10) ---
    PoetryCoupletEntry(
        id = "rm_h01",
        collection = PoetryCollection.RUMI,
        difficulty = PoetryDifficulty.HARD,
        poetNameFa = "مولوی",
        firstHemistichFa = "سر من از ناله من دور نیست",
        secondHemistichFa = "لیک چشم و گوش را آن نور نیست",
        missingPhraseFa = "آن نور",
        distractorsFa = listOf("آن شور", "آن زور", "آن راه"),
        hintTextFa = "روشنایی باطنی که حواس ظاهر از آن محروم‌اند."
    ),
    PoetryCoupletEntry(
        id = "rm_h02",
        collection = PoetryCollection.RUMI,
        difficulty = PoetryDifficulty.HARD,
        poetNameFa = "مولوی",
        firstHemistichFa = "تن ز جان و جان ز تن مستور نیست",
        secondHemistichFa = "لیک کس را دید جان دستور نیست",
        missingPhraseFa = "دستور نیست",
        distractorsFa = listOf("مقدور نیست", "مسرور نیست", "رنجور نیست"),
        hintTextFa = "اجازه و رخصت دیدن روح با چشم سر."
    ),
    PoetryCoupletEntry(
        id = "rm_h03",
        collection = PoetryCollection.RUMI,
        difficulty = PoetryDifficulty.HARD,
        poetNameFa = "مولوی",
        firstHemistichFa = "عشق آن شعله است کو چون برفروخت",
        secondHemistichFa = "هر چه جز معشوق باقی جمله سوخت",
        missingPhraseFa = "جمله سوخت",
        distractorsFa = listOf("باز دوخت", "برفروخت", "برافراخت"),
        hintTextFa = "همه‌چیز را جز یار خاکستر کردن."
    ),
    PoetryCoupletEntry(
        id = "rm_h04",
        collection = PoetryCollection.RUMI,
        difficulty = PoetryDifficulty.HARD,
        poetNameFa = "مولوی",
        firstHemistichFa = "دی شیخ با چراغ همی‌گشت گرد شهر",
        secondHemistichFa = "کز دیو و دد ملولم و انسانم آرزوست",
        missingPhraseFa = "دیو و دد",
        distractorsFa = listOf("جور و بد", "رنج و حد", "خواب و رد"),
        hintTextFa = "موجودات وحشی و ناهنجار در غزل مشهور مولوی."
    ),
    PoetryCoupletEntry(
        id = "rm_h05",
        collection = PoetryCollection.RUMI,
        difficulty = PoetryDifficulty.HARD,
        poetNameFa = "مولوی",
        firstHemistichFa = "گفتند یافت می‌نشود جسته‌ایم ما",
        secondHemistichFa = "گفت آن که یافت می‌نشود آنم آرزوست",
        missingPhraseFa = "آنم آرزوست",
        distractorsFa = listOf("جانم آرزوست", "راهم آرزوست", "نامم آرزوست"),
        hintTextFa = "پاسخ شگفت مولوی درباره انسان راستین."
    ),
    PoetryCoupletEntry(
        id = "rm_h06",
        collection = PoetryCollection.RUMI,
        difficulty = PoetryDifficulty.HARD,
        poetNameFa = "مولوی",
        firstHemistichFa = "ای که در کشتن ما هیچ مدارا نکنی",
        secondHemistichFa = "سود و سرمایه بسوزی و محابا نکنی",
        missingPhraseFa = "محابا نکنی",
        distractorsFa = listOf("مدارا نکنی", "تماشا نکنی", "تقاضا نکنی"),
        hintTextFa = "پروا و دریغ‌نداشتن معشوق در دیوان شمس."
    ),
    PoetryCoupletEntry(
        id = "rm_h07",
        collection = PoetryCollection.RUMI,
        difficulty = PoetryDifficulty.HARD,
        poetNameFa = "مولوی",
        firstHemistichFa = "رو سر بنه به بالین تنها مرا رها کن",
        secondHemistichFa = "ترک من خراب شبگرد مبتلا کن",
        missingPhraseFa = "شبگرد مبتلا",
        distractorsFa = listOf("خاموش بی‌صدا", "آواره خدا", "دلسوخته رضا"),
        hintTextFa = "توصیف شاعر بی‌خواب در غزل معروف وداع شبانه."
    ),
    PoetryCoupletEntry(
        id = "rm_h08",
        collection = PoetryCollection.RUMI,
        difficulty = PoetryDifficulty.HARD,
        poetNameFa = "مولوی",
        firstHemistichFa = "ما ز بالاییم و بالا می‌رویم",
        secondHemistichFa = "ما ز دریاییم و دریا می‌رویم",
        missingPhraseFa = "دریا می‌رویم",
        distractorsFa = listOf("صحرا می‌رویم", "فردا می‌رویم", "تنها می‌رویم"),
        hintTextFa = "بازگشت قطره به اقیانوس اصلی خویش."
    ),
    PoetryCoupletEntry(
        id = "rm_h09",
        collection = PoetryCollection.RUMI,
        difficulty = PoetryDifficulty.HARD,
        poetNameFa = "مولوی",
        firstHemistichFa = "چشم بندم در جهان رنگ و بو",
        secondHemistichFa = "تا ببینم روی آن دلدار کو",
        missingPhraseFa = "رنگ و بو",
        distractorsFa = listOf("جست‌وجو", "گفت‌وگو", "شست‌وشو"),
        hintTextFa = "ظواهر محسوس و گذرای دنیا."
    ),
    PoetryCoupletEntry(
        id = "rm_h10",
        collection = PoetryCollection.RUMI,
        difficulty = PoetryDifficulty.HARD,
        poetNameFa = "مولوی",
        firstHemistichFa = "هله نومید نباشی که تو را یار براند",
        secondHemistichFa = "گرت امروز براند نه که فردات بخواند",
        missingPhraseFa = "فردات بخواند",
        distractorsFa = listOf("تنها بنشاند", "از سر برهاند", "غم‌دیده بماند"),
        hintTextFa = "وعده امیدبخش مولوی به بازخوانده‌شدن دوباره."
    )
)
