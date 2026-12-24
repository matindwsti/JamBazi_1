package com.example.game.pantomime

/**
 * بانک آفلاین و اصیل واژگان و عبارات فارسی بازی «پانتومیم».
 * شامل ۲۴۰ عبارت منحصربه‌فرد، خانوادگی و کاملاً قابل اجرا (۸ دسته × ۳ سطح × دقیقاً ۱۰ عبارت در هر خانه).
 */
object PantomimeWordBank {

    val ALL_WORDS: List<PantomimeWordEntry> = listOf(
        // ==================== ۱. اشیا و روزمره (GENERAL_OBJECTS) ====================
        // ساده (۱۰)
        PantomimeWordEntry("obj_e01", "مسواک", PantomimeCategory.GENERAL_OBJECTS, PantomimeDifficulty.EASY, "بهداشت"),
        PantomimeWordEntry("obj_e02", "چتر", PantomimeCategory.GENERAL_OBJECTS, PantomimeDifficulty.EASY, "باران"),
        PantomimeWordEntry("obj_e03", "قیچی", PantomimeCategory.GENERAL_OBJECTS, PantomimeDifficulty.EASY, "برش"),
        PantomimeWordEntry("obj_e04", "عینک آفتابی", PantomimeCategory.GENERAL_OBJECTS, PantomimeDifficulty.EASY, "صورت"),
        PantomimeWordEntry("obj_e05", "ساعت مچی", PantomimeCategory.GENERAL_OBJECTS, PantomimeDifficulty.EASY, "زمان"),
        PantomimeWordEntry("obj_e06", "جاروبرقی", PantomimeCategory.GENERAL_OBJECTS, PantomimeDifficulty.EASY, "خانه"),
        PantomimeWordEntry("obj_e07", "آینه جیبی", PantomimeCategory.GENERAL_OBJECTS, PantomimeDifficulty.EASY, "کیف"),
        PantomimeWordEntry("obj_e08", "سشوار", PantomimeCategory.GENERAL_OBJECTS, PantomimeDifficulty.EASY, "مو"),
        PantomimeWordEntry("obj_e09", "چکش", PantomimeCategory.GENERAL_OBJECTS, PantomimeDifficulty.EASY, "ابزار"),
        PantomimeWordEntry("obj_e10", "کیبورد", PantomimeCategory.GENERAL_OBJECTS, PantomimeDifficulty.EASY, "رایانه"),
        // متوسط (۱۰)
        PantomimeWordEntry("obj_m01", "قوری سماور", PantomimeCategory.GENERAL_OBJECTS, PantomimeDifficulty.MEDIUM, "چای"),
        PantomimeWordEntry("obj_m02", "منگنه", PantomimeCategory.GENERAL_OBJECTS, PantomimeDifficulty.MEDIUM, "اداری"),
        PantomimeWordEntry("obj_m03", "درب‌بازکن کنسرو", PantomimeCategory.GENERAL_OBJECTS, PantomimeDifficulty.MEDIUM, "آشپزخانه"),
        PantomimeWordEntry("obj_m04", "ترازوی حمام", PantomimeCategory.GENERAL_OBJECTS, PantomimeDifficulty.MEDIUM, "وزن"),
        PantomimeWordEntry("obj_m05", "گیره لباس", PantomimeCategory.GENERAL_OBJECTS, PantomimeDifficulty.MEDIUM, "رخت‌آویز"),
        PantomimeWordEntry("obj_m06", "تلسکوپ", PantomimeCategory.GENERAL_OBJECTS, PantomimeDifficulty.MEDIUM, "ستاره"),
        PantomimeWordEntry("obj_m07", "شیشه پاک‌کن", PantomimeCategory.GENERAL_OBJECTS, PantomimeDifficulty.MEDIUM, "نظافت"),
        PantomimeWordEntry("obj_m08", "آچار فرانسه", PantomimeCategory.GENERAL_OBJECTS, PantomimeDifficulty.MEDIUM, "ابزار"),
        PantomimeWordEntry("obj_m09", "قفل رمزدار چمدان", PantomimeCategory.GENERAL_OBJECTS, PantomimeDifficulty.MEDIUM, "سفر"),
        PantomimeWordEntry("obj_m10", "میکروسکوپ", PantomimeCategory.GENERAL_OBJECTS, PantomimeDifficulty.MEDIUM, "آزمایشگاه"),
        // سخت (۱۰)
        PantomimeWordEntry("obj_h01", "چراغ نفتی گردسوز", PantomimeCategory.GENERAL_OBJECTS, PantomimeDifficulty.HARD, "قدیمی"),
        PantomimeWordEntry("obj_h02", "ماشین تحریر قدیمی", PantomimeCategory.GENERAL_OBJECTS, PantomimeDifficulty.HARD, "تایپ"),
        PantomimeWordEntry("obj_h03", "نوار کاست و خودکار", PantomimeCategory.GENERAL_OBJECTS, PantomimeDifficulty.HARD, "نوستالژی"),
        PantomimeWordEntry("obj_h04", "ساعت شنی", PantomimeCategory.GENERAL_OBJECTS, PantomimeDifficulty.HARD, "زمان"),
        PantomimeWordEntry("obj_h05", "چرخ خیاطی پدالی", PantomimeCategory.GENERAL_OBJECTS, PantomimeDifficulty.HARD, "خیاطی"),
        PantomimeWordEntry("obj_h06", "تلفن سکه‌ای خیابانی", PantomimeCategory.GENERAL_OBJECTS, PantomimeDifficulty.HARD, "نوستالژی"),
        PantomimeWordEntry("obj_h07", "چراغ‌قوه دینامی دستی", PantomimeCategory.GENERAL_OBJECTS, PantomimeDifficulty.HARD, "نور"),
        PantomimeWordEntry("obj_h08", "چرتکه حسابداری", PantomimeCategory.GENERAL_OBJECTS, PantomimeDifficulty.HARD, "حساب"),
        PantomimeWordEntry("obj_h09", "دمنده‌ آتش منقل", PantomimeCategory.GENERAL_OBJECTS, PantomimeDifficulty.HARD, "پیک‌نیک"),
        PantomimeWordEntry("obj_h10", "ماسک جوشکاری", PantomimeCategory.GENERAL_OBJECTS, PantomimeDifficulty.HARD, "کارگاه"),

        // ==================== ۲. حیوانات و طبیعت (ANIMALS_NATURE) ====================
        // ساده (۱۰)
        PantomimeWordEntry("ani_e01", "پنگوئن", PantomimeCategory.ANIMALS_NATURE, PantomimeDifficulty.EASY, "پرنده"),
        PantomimeWordEntry("ani_e02", "کانگورو", PantomimeCategory.ANIMALS_NATURE, PantomimeDifficulty.EASY, "جهنده"),
        PantomimeWordEntry("ani_e03", "زرافه", PantomimeCategory.ANIMALS_NATURE, PantomimeDifficulty.EASY, "گردن"),
        PantomimeWordEntry("ani_e04", "میمون", PantomimeCategory.ANIMALS_NATURE, PantomimeDifficulty.EASY, "جنگل"),
        PantomimeWordEntry("ani_e05", "فیل", PantomimeCategory.ANIMALS_NATURE, PantomimeDifficulty.EASY, "خرطوم"),
        PantomimeWordEntry("ani_e06", "مار کبری", PantomimeCategory.ANIMALS_NATURE, PantomimeDifficulty.EASY, "خزنده"),
        PantomimeWordEntry("ani_e07", "قورباغه", PantomimeCategory.ANIMALS_NATURE, PantomimeDifficulty.EASY, "برکه"),
        PantomimeWordEntry("ani_e08", "عقاب", PantomimeCategory.ANIMALS_NATURE, PantomimeDifficulty.EASY, "آسمان"),
        PantomimeWordEntry("ani_e09", "لاک‌پشت", PantomimeCategory.ANIMALS_NATURE, PantomimeDifficulty.EASY, "آرام"),
        PantomimeWordEntry("ani_e10", "زنبور عسل", PantomimeCategory.ANIMALS_NATURE, PantomimeDifficulty.EASY, "حشره"),
        // متوسط (۱۰)
        PantomimeWordEntry("ani_m01", "آفتاب‌پرست", PantomimeCategory.ANIMALS_NATURE, PantomimeDifficulty.MEDIUM, "استتار"),
        PantomimeWordEntry("ani_m02", "اختاپوس", PantomimeCategory.ANIMALS_NATURE, PantomimeDifficulty.MEDIUM, "دریا"),
        PantomimeWordEntry("ani_m03", "اسب آبی", PantomimeCategory.ANIMALS_NATURE, PantomimeDifficulty.MEDIUM, "رودخانه"),
        PantomimeWordEntry("ani_m04", "طاووس", PantomimeCategory.ANIMALS_NATURE, PantomimeDifficulty.MEDIUM, "پر"),
        PantomimeWordEntry("ani_m05", "خرچنگ", PantomimeCategory.ANIMALS_NATURE, PantomimeDifficulty.MEDIUM, "ساحل"),
        PantomimeWordEntry("ani_m06", "جغد شب‌گرد", PantomimeCategory.ANIMALS_NATURE, PantomimeDifficulty.MEDIUM, "پرنده"),
        PantomimeWordEntry("ani_m07", "فلامینگو", PantomimeCategory.ANIMALS_NATURE, PantomimeDifficulty.MEDIUM, "مرداب"),
        PantomimeWordEntry("ani_m08", "کوالا روی اکالیپتوس", PantomimeCategory.ANIMALS_NATURE, PantomimeDifficulty.MEDIUM, "خواب‌آلو"),
        PantomimeWordEntry("ani_m09", "دارکوب", PantomimeCategory.ANIMALS_NATURE, PantomimeDifficulty.MEDIUM, "درخت"),
        PantomimeWordEntry("ani_m10", "آتشفشان فعال", PantomimeCategory.ANIMALS_NATURE, PantomimeDifficulty.MEDIUM, "طبیعت"),
        // سخت (۱۰)
        PantomimeWordEntry("ani_h01", "گیاه گوشت‌خوار", PantomimeCategory.ANIMALS_NATURE, PantomimeDifficulty.HARD, "طبیعت"),
        PantomimeWordEntry("ani_h02", "پلاتیپوس", PantomimeCategory.ANIMALS_NATURE, PantomimeDifficulty.HARD, "کمیاب"),
        PantomimeWordEntry("ani_h03", "گردباد صحرایی", PantomimeCategory.ANIMALS_NATURE, PantomimeDifficulty.HARD, "آب‌وهوا"),
        PantomimeWordEntry("ani_h04", "آخوندک نیایشگر", PantomimeCategory.ANIMALS_NATURE, PantomimeDifficulty.HARD, "حشره"),
        PantomimeWordEntry("ani_h05", "شفق قطبی", PantomimeCategory.ANIMALS_NATURE, PantomimeDifficulty.HARD, "آسمان"),
        PantomimeWordEntry("ani_h06", "خورشیدگرفتگی کامل", PantomimeCategory.ANIMALS_NATURE, PantomimeDifficulty.HARD, "نجوم"),
        PantomimeWordEntry("ani_h07", "ماهی مرکب", PantomimeCategory.ANIMALS_NATURE, PantomimeDifficulty.HARD, "دریا"),
        PantomimeWordEntry("ani_h08", "اسب دریایی", PantomimeCategory.ANIMALS_NATURE, PantomimeDifficulty.HARD, "اقیانوس"),
        PantomimeWordEntry("ani_h09", "بهمن برفی کوهستان", PantomimeCategory.ANIMALS_NATURE, PantomimeDifficulty.HARD, "زمستان"),
        PantomimeWordEntry("ani_h10", "کوه‌نوردی بز کوهی", PantomimeCategory.ANIMALS_NATURE, PantomimeDifficulty.HARD, "صخره"),

        // ==================== ۳. غذا و خوراکی (FOOD_DRINK) ====================
        // ساده (۱۰)
        PantomimeWordEntry("food_e01", "هندوانه", PantomimeCategory.FOOD_DRINK, PantomimeDifficulty.EASY, "میوه"),
        PantomimeWordEntry("food_e02", "اسپاگتی", PantomimeCategory.FOOD_DRINK, PantomimeDifficulty.EASY, "شام"),
        PantomimeWordEntry("food_e03", "پیتزا", PantomimeCategory.FOOD_DRINK, PantomimeDifficulty.EASY, "فست‌فود"),
        PantomimeWordEntry("food_e04", "بستنی قیفی", PantomimeCategory.FOOD_DRINK, PantomimeDifficulty.EASY, "دسر"),
        PantomimeWordEntry("food_e05", "چای داغ نعلبکی", PantomimeCategory.FOOD_DRINK, PantomimeDifficulty.EASY, "نوشیدنی"),
        PantomimeWordEntry("food_e06", "ذرت بو داده", PantomimeCategory.FOOD_DRINK, PantomimeDifficulty.EASY, "تنقلات"),
        PantomimeWordEntry("food_e07", "آناناس", PantomimeCategory.FOOD_DRINK, PantomimeDifficulty.EASY, "میوه"),
        PantomimeWordEntry("food_e08", "تخمه آفتابگردان", PantomimeCategory.FOOD_DRINK, PantomimeDifficulty.EASY, "آجیل"),
        PantomimeWordEntry("food_e09", "سوپ داغ", PantomimeCategory.FOOD_DRINK, PantomimeDifficulty.EASY, "غذا"),
        PantomimeWordEntry("food_e10", "خیار شور", PantomimeCategory.FOOD_DRINK, PantomimeDifficulty.EASY, "چاشنی"),
        // متوسط (۱۰)
        PantomimeWordEntry("food_m01", "قورمه‌سبزی", PantomimeCategory.FOOD_DRINK, PantomimeDifficulty.MEDIUM, "خورش"),
        PantomimeWordEntry("food_m02", "دیزی سنگی", PantomimeCategory.FOOD_DRINK, PantomimeDifficulty.MEDIUM, "سنتی"),
        PantomimeWordEntry("food_m03", "آش رشته داغ", PantomimeCategory.FOOD_DRINK, PantomimeDifficulty.MEDIUM, "ایرانی"),
        PantomimeWordEntry("food_m04", "کباب کوبیده", PantomimeCategory.FOOD_DRINK, PantomimeDifficulty.MEDIUM, "کباب"),
        PantomimeWordEntry("food_m05", "فالوده شیرازی", PantomimeCategory.FOOD_DRINK, PantomimeDifficulty.MEDIUM, "دسر"),
        PantomimeWordEntry("food_m06", "نودل با چوب‌دستی", PantomimeCategory.FOOD_DRINK, PantomimeDifficulty.MEDIUM, "آسیایی"),
        PantomimeWordEntry("food_m07", "پشمک چوبی", PantomimeCategory.FOOD_DRINK, PantomimeDifficulty.MEDIUM, "شیرینی"),
        PantomimeWordEntry("food_m08", "سوشی", PantomimeCategory.FOOD_DRINK, PantomimeDifficulty.MEDIUM, "ژاپنی"),
        PantomimeWordEntry("food_m09", "انار دون‌شده", PantomimeCategory.FOOD_DRINK, PantomimeDifficulty.MEDIUM, "یلدا"),
        PantomimeWordEntry("food_m10", "بلال کبابی", PantomimeCategory.FOOD_DRINK, PantomimeDifficulty.MEDIUM, "تابستان"),
        // سخت (۱۰)
        PantomimeWordEntry("food_h01", "ته‌چین زعفرانی", PantomimeCategory.FOOD_DRINK, PantomimeDifficulty.HARD, "مجلسی"),
        PantomimeWordEntry("food_h02", "فسنجان گردو", PantomimeCategory.FOOD_DRINK, PantomimeDifficulty.HARD, "شمالی"),
        PantomimeWordEntry("food_h03", "گوش‌فیل و دوغ", PantomimeCategory.FOOD_DRINK, PantomimeDifficulty.HARD, "اصفهان"),
        PantomimeWordEntry("food_h04", "زولبیا و بامیه", PantomimeCategory.FOOD_DRINK, PantomimeDifficulty.HARD, "شیرینی"),
        PantomimeWordEntry("food_h05", "نان سنگک کنجدی", PantomimeCategory.FOOD_DRINK, PantomimeDifficulty.HARD, "نانوایی"),
        PantomimeWordEntry("food_h06", "کشک‌بادمجان مجلسی", PantomimeCategory.FOOD_DRINK, PantomimeDifficulty.HARD, "پیش‌غذا"),
        PantomimeWordEntry("food_h07", "خلال پسته و زرشک", PantomimeCategory.FOOD_DRINK, PantomimeDifficulty.HARD, "تزیین"),
        PantomimeWordEntry("food_h08", "تیرامیسو", PantomimeCategory.FOOD_DRINK, PantomimeDifficulty.HARD, "ایتالیایی"),
        PantomimeWordEntry("food_h09", "شربت سکنجبین خیار", PantomimeCategory.FOOD_DRINK, PantomimeDifficulty.HARD, "نوشیدنی"),
        PantomimeWordEntry("food_h10", "پاستیل کرمی ترش", PantomimeCategory.FOOD_DRINK, PantomimeDifficulty.HARD, "تنقلات"),

        // ==================== ۴. مشاغل و ورزش (JOBS_SPORTS) ====================
        // ساده (۱۰)
        PantomimeWordEntry("job_e01", "دندان‌پزشک", PantomimeCategory.JOBS_SPORTS, PantomimeDifficulty.EASY, "پزشکی"),
        PantomimeWordEntry("job_e02", "آتش‌نشان", PantomimeCategory.JOBS_SPORTS, PantomimeDifficulty.EASY, "امداد"),
        PantomimeWordEntry("job_e03", "نانوا", PantomimeCategory.JOBS_SPORTS, PantomimeDifficulty.EASY, "شغل"),
        PantomimeWordEntry("job_e04", "دروازه‌بان", PantomimeCategory.JOBS_SPORTS, PantomimeDifficulty.EASY, "فوتبال"),
        PantomimeWordEntry("job_e05", "وزنه‌بردار", PantomimeCategory.JOBS_SPORTS, PantomimeDifficulty.EASY, "المپیک"),
        PantomimeWordEntry("job_e06", "بوکسور", PantomimeCategory.JOBS_SPORTS, PantomimeDifficulty.EASY, "رزمی"),
        PantomimeWordEntry("job_e07", "شناگر پروانه", PantomimeCategory.JOBS_SPORTS, PantomimeDifficulty.EASY, "آبی"),
        PantomimeWordEntry("job_e08", "پلیس راهنمایی", PantomimeCategory.JOBS_SPORTS, PantomimeDifficulty.EASY, "ترافیک"),
        PantomimeWordEntry("job_e09", "خیاط", PantomimeCategory.JOBS_SPORTS, PantomimeDifficulty.EASY, "هنر"),
        PantomimeWordEntry("job_e10", "تنیس‌باز", PantomimeCategory.JOBS_SPORTS, PantomimeDifficulty.EASY, "راکت"),
        // متوسط (۱۰)
        PantomimeWordEntry("job_m01", "رهبر ارکستر", PantomimeCategory.JOBS_SPORTS, PantomimeDifficulty.MEDIUM, "موسیقی"),
        PantomimeWordEntry("job_m02", "داور وی‌ای‌آر", PantomimeCategory.JOBS_SPORTS, PantomimeDifficulty.MEDIUM, "فوتبال"),
        PantomimeWordEntry("job_m03", "عکاس حیات‌وحش", PantomimeCategory.JOBS_SPORTS, PantomimeDifficulty.MEDIUM, "رسانه"),
        PantomimeWordEntry("job_m04", "شمشیرباز", PantomimeCategory.JOBS_SPORTS, PantomimeDifficulty.MEDIUM, "المپیک"),
        PantomimeWordEntry("job_m05", "کماندار", PantomimeCategory.JOBS_SPORTS, PantomimeDifficulty.MEDIUM, "تیراندازی"),
        PantomimeWordEntry("job_m06", "اسکیت‌سوار نمایشی", PantomimeCategory.JOBS_SPORTS, PantomimeDifficulty.MEDIUM, "زمستانی"),
        PantomimeWordEntry("job_m07", "کشتی‌گیر آزاد", PantomimeCategory.JOBS_SPORTS, PantomimeDifficulty.MEDIUM, "تشک"),
        PantomimeWordEntry("job_m08", "مجری هواشناسی", PantomimeCategory.JOBS_SPORTS, PantomimeDifficulty.MEDIUM, "تلویزیون"),
        PantomimeWordEntry("job_m09", "کوهنورد صخره‌ای", PantomimeCategory.JOBS_SPORTS, PantomimeDifficulty.MEDIUM, "ارتفاع"),
        PantomimeWordEntry("job_m10", "پینگ‌پنگ‌باز", PantomimeCategory.JOBS_SPORTS, PantomimeDifficulty.MEDIUM, "میز"),
        // سخت (۱۰)
        PantomimeWordEntry("job_h01", "بندباز سیرک", PantomimeCategory.JOBS_SPORTS, PantomimeDifficulty.HARD, "نمایش"),
        PantomimeWordEntry("job_h02", "مجسمه‌ساز با قلم", PantomimeCategory.JOBS_SPORTS, PantomimeDifficulty.HARD, "هنر"),
        PantomimeWordEntry("job_h03", "شطرنج‌باز ساعت‌دار", PantomimeCategory.JOBS_SPORTS, PantomimeDifficulty.HARD, "فکری"),
        PantomimeWordEntry("job_h04", "چشم‌پزشک با تابلوی دید", PantomimeCategory.JOBS_SPORTS, PantomimeDifficulty.HARD, "مطب"),
        PantomimeWordEntry("job_h05", "قاضی با چکش دادگاه", PantomimeCategory.JOBS_SPORTS, PantomimeDifficulty.HARD, "حقوق"),
        PantomimeWordEntry("job_h06", "فضانورد بی‌وزن", PantomimeCategory.JOBS_SPORTS, PantomimeDifficulty.HARD, "فضا"),
        PantomimeWordEntry("job_h07", "باستان‌شناس حفاری", PantomimeCategory.JOBS_SPORTS, PantomimeDifficulty.HARD, "تاریخ"),
        PantomimeWordEntry("job_h08", "کمانچه‌نواز", PantomimeCategory.JOBS_SPORTS, PantomimeDifficulty.HARD, "سنتی"),
        PantomimeWordEntry("job_h09", "شیرجه‌زن سکو", PantomimeCategory.JOBS_SPORTS, PantomimeDifficulty.HARD, "استخر"),
        PantomimeWordEntry("job_h10", "مترجم هم‌زمان", PantomimeCategory.JOBS_SPORTS, PantomimeDifficulty.HARD, "کنفرانس"),

        // ==================== ۵. فیلم، هنر و سرگرمی (MOVIES_CULTURE) ====================
        // ساده (۱۰)
        PantomimeWordEntry("mov_e01", "مرد عنکبوتی", PantomimeCategory.MOVIES_CULTURE, PantomimeDifficulty.EASY, "ابرقهرمان"),
        PantomimeWordEntry("mov_e02", "پینوکیو", PantomimeCategory.MOVIES_CULTURE, PantomimeDifficulty.EASY, "انیمیشن"),
        PantomimeWordEntry("mov_e03", "چارلی چاپلین", PantomimeCategory.MOVIES_CULTURE, PantomimeDifficulty.EASY, "کلاسیک"),
        PantomimeWordEntry("mov_e04", "کلاه قرمزی", PantomimeCategory.MOVIES_CULTURE, PantomimeDifficulty.EASY, "ایرانی"),
        PantomimeWordEntry("mov_e05", "هری پاتر", PantomimeCategory.MOVIES_CULTURE, PantomimeDifficulty.EASY, "جادو"),
        PantomimeWordEntry("mov_e06", "تایتانیک", PantomimeCategory.MOVIES_CULTURE, PantomimeDifficulty.EASY, "سینما"),
        PantomimeWordEntry("mov_e07", "بتمن", PantomimeCategory.MOVIES_CULTURE, PantomimeDifficulty.EASY, "ابرقهرمان"),
        PantomimeWordEntry("mov_e08", "تام و جری", PantomimeCategory.MOVIES_CULTURE, PantomimeDifficulty.EASY, "کارتون"),
        PantomimeWordEntry("mov_e09", "شیرشاه", PantomimeCategory.MOVIES_CULTURE, PantomimeDifficulty.EASY, "انیمیشن"),
        PantomimeWordEntry("mov_e10", "پانتومیم در سینما", PantomimeCategory.MOVIES_CULTURE, PantomimeDifficulty.EASY, "نمایش"),
        // متوسط (۱۰)
        PantomimeWordEntry("mov_m01", "جدایی نادر از سیمین", PantomimeCategory.MOVIES_CULTURE, PantomimeDifficulty.MEDIUM, "اسکار"),
        PantomimeWordEntry("mov_m02", "بچه‌های آسمان", PantomimeCategory.MOVIES_CULTURE, PantomimeDifficulty.MEDIUM, "ایرانی"),
        PantomimeWordEntry("mov_m03", "اجاره‌نشین‌ها", PantomimeCategory.MOVIES_CULTURE, PantomimeDifficulty.MEDIUM, "کمدی"),
        PantomimeWordEntry("mov_m04", "مهمان مامان", PantomimeCategory.MOVIES_CULTURE, PantomimeDifficulty.MEDIUM, "ایرانی"),
        PantomimeWordEntry("mov_m05", "دزدان دریایی کارائیب", PantomimeCategory.MOVIES_CULTURE, PantomimeDifficulty.MEDIUM, "ماجرایی"),
        PantomimeWordEntry("mov_m06", "پدرخوانده", PantomimeCategory.MOVIES_CULTURE, PantomimeDifficulty.MEDIUM, "کلاسیک"),
        PantomimeWordEntry("mov_m07", "ماتریکس", PantomimeCategory.MOVIES_CULTURE, PantomimeDifficulty.MEDIUM, "علمی‌تخیلی"),
        PantomimeWordEntry("mov_m08", "شرلوک هلمز", PantomimeCategory.MOVIES_CULTURE, PantomimeDifficulty.MEDIUM, "کارآگاهی"),
        PantomimeWordEntry("mov_m09", "نقاش روی بوم", PantomimeCategory.MOVIES_CULTURE, PantomimeDifficulty.MEDIUM, "هنر"),
        PantomimeWordEntry("mov_m10", "سیرک و شعبده‌بازی", PantomimeCategory.MOVIES_CULTURE, PantomimeDifficulty.MEDIUM, "صحنه"),
        // سخت (۱۰)
        PantomimeWordEntry("mov_h01", "طعم گیلاس", PantomimeCategory.MOVIES_CULTURE, PantomimeDifficulty.HARD, "جشنواره"),
        PantomimeWordEntry("mov_h02", "سفر به چزابه", PantomimeCategory.MOVIES_CULTURE, PantomimeDifficulty.HARD, "ایرانی"),
        PantomimeWordEntry("mov_h03", "هامون", PantomimeCategory.MOVIES_CULTURE, PantomimeDifficulty.HARD, "کلاسیک"),
        PantomimeWordEntry("mov_h04", "تلقین در خواب", PantomimeCategory.MOVIES_CULTURE, PantomimeDifficulty.HARD, "معمایی"),
        PantomimeWordEntry("mov_h05", "رستگاری در شاوشنک", PantomimeCategory.MOVIES_CULTURE, PantomimeDifficulty.HARD, "درام"),
        PantomimeWordEntry("mov_h06", "درباره الی", PantomimeCategory.MOVIES_CULTURE, PantomimeDifficulty.HARD, "ایرانی"),
        PantomimeWordEntry("mov_h07", "خیمه‌شب‌بازی سنتی", PantomimeCategory.MOVIES_CULTURE, PantomimeDifficulty.HARD, "نمایش"),
        PantomimeWordEntry("mov_h08", "عکاسی تاریک‌خانه", PantomimeCategory.MOVIES_CULTURE, PantomimeDifficulty.HARD, "هنر"),
        PantomimeWordEntry("mov_h09", "میان‌ستاره‌ای", PantomimeCategory.MOVIES_CULTURE, PantomimeDifficulty.HARD, "فضایی"),
        PantomimeWordEntry("mov_h10", "سایه‌بازی با دست", PantomimeCategory.MOVIES_CULTURE, PantomimeDifficulty.HARD, "سرگرمی"),

        // ==================== ۶. مکان‌ها و سفر (PLACES_TRAVEL) ====================
        // ساده (۱۰)
        PantomimeWordEntry("plc_e01", "فرودگاه", PantomimeCategory.PLACES_TRAVEL, PantomimeDifficulty.EASY, "سفر"),
        PantomimeWordEntry("plc_e02", "شهربازی", PantomimeCategory.PLACES_TRAVEL, PantomimeDifficulty.EASY, "تفریح"),
        PantomimeWordEntry("plc_e03", "کتابخانه", PantomimeCategory.PLACES_TRAVEL, PantomimeDifficulty.EASY, "سکوت"),
        PantomimeWordEntry("plc_e04", "ساحل دریا", PantomimeCategory.PLACES_TRAVEL, PantomimeDifficulty.EASY, "تابستان"),
        PantomimeWordEntry("plc_e05", "آرایشگاه", PantomimeCategory.PLACES_TRAVEL, PantomimeDifficulty.EASY, "شهر"),
        PantomimeWordEntry("plc_e06", "مترو شلوغ", PantomimeCategory.PLACES_TRAVEL, PantomimeDifficulty.EASY, "حمل‌ونقل"),
        PantomimeWordEntry("plc_e07", "پمپ بنزین", PantomimeCategory.PLACES_TRAVEL, PantomimeDifficulty.EASY, "جاده"),
        PantomimeWordEntry("plc_e08", "داروخانه", PantomimeCategory.PLACES_TRAVEL, PantomimeDifficulty.EASY, "درمان"),
        PantomimeWordEntry("plc_e09", "باغ‌وحش", PantomimeCategory.PLACES_TRAVEL, PantomimeDifficulty.EASY, "گردش"),
        PantomimeWordEntry("plc_e10", "چادر مسافرتی", PantomimeCategory.PLACES_TRAVEL, PantomimeDifficulty.EASY, "کمپینگ"),
        // متوسط (۱۰)
        PantomimeWordEntry("plc_m01", "برج میلاد", PantomimeCategory.PLACES_TRAVEL, PantomimeDifficulty.MEDIUM, "تهران"),
        PantomimeWordEntry("plc_m02", "سی‌وسه‌پل", PantomimeCategory.PLACES_TRAVEL, PantomimeDifficulty.MEDIUM, "اصفهان"),
        PantomimeWordEntry("plc_m03", "تخت جمشید", PantomimeCategory.PLACES_TRAVEL, PantomimeDifficulty.MEDIUM, "شیراز"),
        PantomimeWordEntry("plc_m04", "برج ایفل", PantomimeCategory.PLACES_TRAVEL, PantomimeDifficulty.MEDIUM, "اروپا"),
        PantomimeWordEntry("plc_m05", "اهرام مصر", PantomimeCategory.PLACES_TRAVEL, PantomimeDifficulty.MEDIUM, "تاریخ"),
        PantomimeWordEntry("plc_m06", "بازار سنتی مسگرها", PantomimeCategory.PLACES_TRAVEL, PantomimeDifficulty.MEDIUM, "بازار"),
        PantomimeWordEntry("plc_m07", "تله‌کابین در مه", PantomimeCategory.PLACES_TRAVEL, PantomimeDifficulty.MEDIUM, "شمال"),
        PantomimeWordEntry("plc_m08", "صف نوبت بانک", PantomimeCategory.PLACES_TRAVEL, PantomimeDifficulty.MEDIUM, "روزمره"),
        PantomimeWordEntry("plc_m09", "رستوران گردان", PantomimeCategory.PLACES_TRAVEL, PantomimeDifficulty.MEDIUM, "ارتفاع"),
        PantomimeWordEntry("plc_m10", "آسانسور شیشه‌ای", PantomimeCategory.PLACES_TRAVEL, PantomimeDifficulty.MEDIUM, "برج"),
        // سخت (۱۰)
        PantomimeWordEntry("plc_h01", "برج کج پیزا", PantomimeCategory.PLACES_TRAVEL, PantomimeDifficulty.HARD, "ایتالیا"),
        PantomimeWordEntry("plc_h02", "دیوار بزرگ چین", PantomimeCategory.PLACES_TRAVEL, PantomimeDifficulty.HARD, "آسیا"),
        PantomimeWordEntry("plc_h03", "آبشار نیاگارا", PantomimeCategory.PLACES_TRAVEL, PantomimeDifficulty.HARD, "طبیعت"),
        PantomimeWordEntry("plc_h04", "رصدخانه نجوم", PantomimeCategory.PLACES_TRAVEL, PantomimeDifficulty.HARD, "علمی"),
        PantomimeWordEntry("plc_h05", "بازرسی گمرک فرودگاه", PantomimeCategory.PLACES_TRAVEL, PantomimeDifficulty.HARD, "سفر"),
        PantomimeWordEntry("plc_h06", "کاروانسرای کویری", PantomimeCategory.PLACES_TRAVEL, PantomimeDifficulty.HARD, "تاریخ"),
        PantomimeWordEntry("plc_h07", "بادگیرهای یزد", PantomimeCategory.PLACES_TRAVEL, PantomimeDifficulty.HARD, "ایران"),
        PantomimeWordEntry("plc_h08", "موزه مجسمه‌های مومی", PantomimeCategory.PLACES_TRAVEL, PantomimeDifficulty.HARD, "دیدنی"),
        PantomimeWordEntry("plc_h09", "زیردریایی تحقیقاتی", PantomimeCategory.PLACES_TRAVEL, PantomimeDifficulty.HARD, "اعماق"),
        PantomimeWordEntry("plc_h10", "پاساژ بدون پله‌برقی", PantomimeCategory.PLACES_TRAVEL, PantomimeDifficulty.HARD, "خرید"),

        // ==================== ۷. ضرب‌المثل و اصطلاحات (PROVERBS_IDIOMS) ====================
        // ساده (۱۰)
        PantomimeWordEntry("prv_e01", "آب در هاون کوبیدن", PantomimeCategory.PROVERBS_IDIOMS, PantomimeDifficulty.EASY, "اصطلاح"),
        PantomimeWordEntry("prv_e02", "دست‌پیش گرفتن", PantomimeCategory.PROVERBS_IDIOMS, PantomimeDifficulty.EASY, "اصطلاح"),
        PantomimeWordEntry("prv_e03", "چشم‌چرانی کردن", PantomimeCategory.PROVERBS_IDIOMS, PantomimeDifficulty.EASY, "اصطلاح"),
        PantomimeWordEntry("prv_e04", "سر به هوا بودن", PantomimeCategory.PROVERBS_IDIOMS, PantomimeDifficulty.EASY, "اصطلاح"),
        PantomimeWordEntry("prv_e05", "دست‌ودل‌بازی", PantomimeCategory.PROVERBS_IDIOMS, PantomimeDifficulty.EASY, "اصطلاح"),
        PantomimeWordEntry("prv_e06", "گوش‌به‌زنگ بودن", PantomimeCategory.PROVERBS_IDIOMS, PantomimeDifficulty.EASY, "اصطلاح"),
        PantomimeWordEntry("prv_e07", "دل‌تنگ شدن", PantomimeCategory.PROVERBS_IDIOMS, PantomimeDifficulty.EASY, "حس"),
        PantomimeWordEntry("prv_e08", "پشت گوش انداختن", PantomimeCategory.PROVERBS_IDIOMS, PantomimeDifficulty.EASY, "تنبلی"),
        PantomimeWordEntry("prv_e09", "چوب لای چرخ گذاشتن", PantomimeCategory.PROVERBS_IDIOMS, PantomimeDifficulty.EASY, "مانع"),
        PantomimeWordEntry("prv_e10", "دست‌به‌نقد بودن", PantomimeCategory.PROVERBS_IDIOMS, PantomimeDifficulty.EASY, "اصطلاح"),
        // متوسط (۱۰)
        PantomimeWordEntry("prv_m01", "شتر دیدی ندیدی", PantomimeCategory.PROVERBS_IDIOMS, PantomimeDifficulty.MEDIUM, "مثل"),
        PantomimeWordEntry("prv_m02", "کلاه گذاشتن سر کسی", PantomimeCategory.PROVERBS_IDIOMS, PantomimeDifficulty.MEDIUM, "زرنگی"),
        PantomimeWordEntry("prv_m03", "موش و گربه بازی", PantomimeCategory.PROVERBS_IDIOMS, PantomimeDifficulty.MEDIUM, "اصطلاح"),
        PantomimeWordEntry("prv_m04", "از این گوش گرفتن از آن گوش درکردن", PantomimeCategory.PROVERBS_IDIOMS, PantomimeDifficulty.MEDIUM, "بی‌توجهی"),
        PantomimeWordEntry("prv_m05", "پایش را در یک کفش کردن", PantomimeCategory.PROVERBS_IDIOMS, PantomimeDifficulty.MEDIUM, "لجاجت"),
        PantomimeWordEntry("prv_m06", "لقمه بزرگ‌تر از دهان برداشتن", PantomimeCategory.PROVERBS_IDIOMS, PantomimeDifficulty.MEDIUM, "مثل"),
        PantomimeWordEntry("prv_m07", "دم به تله ندادن", PantomimeCategory.PROVERBS_IDIOMS, PantomimeDifficulty.MEDIUM, "هوشیاری"),
        PantomimeWordEntry("prv_m08", "زیر کاسه نیم‌کاسه بودن", PantomimeCategory.PROVERBS_IDIOMS, PantomimeDifficulty.MEDIUM, "شک"),
        PantomimeWordEntry("prv_m09", "آش کشک خالته", PantomimeCategory.PROVERBS_IDIOMS, PantomimeDifficulty.MEDIUM, "مثل"),
        PantomimeWordEntry("prv_m10", "توی زرد از آب درآمدن", PantomimeCategory.PROVERBS_IDIOMS, PantomimeDifficulty.MEDIUM, "ناامیدی"),
        // سخت (۱۰)
        PantomimeWordEntry("prv_h01", "از هول حلیم افتادن توی دیگ", PantomimeCategory.PROVERBS_IDIOMS, PantomimeDifficulty.HARD, "مثل"),
        PantomimeWordEntry("prv_h02", "کوه به کوه نمی‌رسد آدم به آدم می‌رسد", PantomimeCategory.PROVERBS_IDIOMS, PantomimeDifficulty.HARD, "مثل"),
        PantomimeWordEntry("prv_h03", "گربه‌رقصانی کردن", PantomimeCategory.PROVERBS_IDIOMS, PantomimeDifficulty.HARD, "اصطلاح"),
        PantomimeWordEntry("prv_h04", "مرغ همسایه غاز است", PantomimeCategory.PROVERBS_IDIOMS, PantomimeDifficulty.HARD, "مثل"),
        PantomimeWordEntry("prv_h05", "فیلش یاد هندوستان کرده", PantomimeCategory.PROVERBS_IDIOMS, PantomimeDifficulty.HARD, "مثل"),
        PantomimeWordEntry("prv_h06", "چراغی که به خانه رواست به مسجد حرام است", PantomimeCategory.PROVERBS_IDIOMS, PantomimeDifficulty.HARD, "مثل"),
        PantomimeWordEntry("prv_h07", "با یک تیر دو نشان زدن", PantomimeCategory.PROVERBS_IDIOMS, PantomimeDifficulty.HARD, "مثل"),
        PantomimeWordEntry("prv_h08", "آب زیر کاه بودن", PantomimeCategory.PROVERBS_IDIOMS, PantomimeDifficulty.HARD, "اصطلاح"),
        PantomimeWordEntry("prv_h09", "تخم‌مرغ‌ها را در یک سبد گذاشتن", PantomimeCategory.PROVERBS_IDIOMS, PantomimeDifficulty.HARD, "مثل"),
        PantomimeWordEntry("prv_h10", "نعل وارونه زدن", PantomimeCategory.PROVERBS_IDIOMS, PantomimeDifficulty.HARD, "فریب"),

        // ==================== ۸. موقعیت‌های خنده‌دار (FUNNY_ACTIONS) ====================
        // ساده (۱۰)
        PantomimeWordEntry("fun_e01", "عطسه کردن در سکوت", PantomimeCategory.FUNNY_ACTIONS, PantomimeDifficulty.EASY, "بامزه"),
        PantomimeWordEntry("fun_e02", "لغزیدن روی پوست موز", PantomimeCategory.FUNNY_ACTIONS, PantomimeDifficulty.EASY, "کمدی"),
        PantomimeWordEntry("fun_e03", "سلفی گرفتن با چند زاویه", PantomimeCategory.FUNNY_ACTIONS, PantomimeDifficulty.EASY, "روزمره"),
        PantomimeWordEntry("fun_e04", "نخ‌کردن سوزن با دست لرزان", PantomimeCategory.FUNNY_ACTIONS, PantomimeDifficulty.EASY, "دقت"),
        PantomimeWordEntry("fun_e05", "دویدن دنبال اتوبوس", PantomimeCategory.FUNNY_ACTIONS, PantomimeDifficulty.EASY, "عجله"),
        PantomimeWordEntry("fun_e06", "خوردن فلفل تند", PantomimeCategory.FUNNY_ACTIONS, PantomimeDifficulty.EASY, "واکنش"),
        PantomimeWordEntry("fun_e07", "خمیازه‌کشیدن مخفیانه", PantomimeCategory.FUNNY_ACTIONS, PantomimeDifficulty.EASY, "خواب"),
        PantomimeWordEntry("fun_e08", "گیرکردن زیپ کاپشن", PantomimeCategory.FUNNY_ACTIONS, PantomimeDifficulty.EASY, "کلافه"),
        PantomimeWordEntry("fun_e09", "پشه‌کشی در تاریکی", PantomimeCategory.FUNNY_ACTIONS, PantomimeDifficulty.EASY, "تابستان"),
        PantomimeWordEntry("fun_e10", "تلاش برای بیدار ماندن", PantomimeCategory.FUNNY_ACTIONS, PantomimeDifficulty.EASY, "جلسه"),
        // متوسط (۱۰)
        PantomimeWordEntry("fun_m01", "تعارف‌کردن پای در مهمانی", PantomimeCategory.FUNNY_ACTIONS, PantomimeDifficulty.MEDIUM, "ایرانی"),
        PantomimeWordEntry("fun_m02", "دزدکی خوردن شیرینی نیمه‌شب", PantomimeCategory.FUNNY_ACTIONS, PantomimeDifficulty.MEDIUM, "خوراکی"),
        PantomimeWordEntry("fun_m03", "پیداکردن گوشی گم‌شده زیر مبل", PantomimeCategory.FUNNY_ACTIONS, PantomimeDifficulty.MEDIUM, "استرس"),
        PantomimeWordEntry("fun_m04", "برف‌پاک‌کن شیشه ماشین خراب", PantomimeCategory.FUNNY_ACTIONS, PantomimeDifficulty.MEDIUM, "رانندگی"),
        PantomimeWordEntry("fun_m05", "راه رفتن روی کاشی داغ استخر", PantomimeCategory.FUNNY_ACTIONS, PantomimeDifficulty.MEDIUM, "تابستان"),
        PantomimeWordEntry("fun_m06", "بازکردن شیشه ترشی سفت", PantomimeCategory.FUNNY_ACTIONS, PantomimeDifficulty.MEDIUM, "زورآزمایی"),
        PantomimeWordEntry("fun_m07", "لباس‌پوشیدن سریع وقتی زنگ می‌زنند", PantomimeCategory.FUNNY_ACTIONS, PantomimeDifficulty.MEDIUM, "مهمانی"),
        PantomimeWordEntry("fun_m08", "چسبیدن آدامس به کفش", PantomimeCategory.FUNNY_ACTIONS, PantomimeDifficulty.MEDIUM, "خیابان"),
        PantomimeWordEntry("fun_m09", "تست کردن عینک دودی جلوی آینه", PantomimeCategory.FUNNY_ACTIONS, PantomimeDifficulty.MEDIUM, "ژست"),
        PantomimeWordEntry("fun_m10", "نگه‌داشتن خریدهای زیاد با یک دست", PantomimeCategory.FUNNY_ACTIONS, PantomimeDifficulty.MEDIUM, "خرید"),
        // سخت (۱۰)
        PantomimeWordEntry("fun_h01", "جواب سلام کسی که با تو نبود", PantomimeCategory.FUNNY_ACTIONS, PantomimeDifficulty.HARD, "خجالت"),
        PantomimeWordEntry("fun_h02", "بستن بند کفش بدون خم‌شدن زیاد", PantomimeCategory.FUNNY_ACTIONS, PantomimeDifficulty.HARD, "چالش"),
        PantomimeWordEntry("fun_h03", "نصفه شب پا به اسباب‌بازی خوردن", PantomimeCategory.FUNNY_ACTIONS, PantomimeDifficulty.HARD, "درد"),
        PantomimeWordEntry("fun_h04", "تظاهر به خواندن پیام مهم جلوی جمع", PantomimeCategory.FUNNY_ACTIONS, PantomimeDifficulty.HARD, "نقش"),
        PantomimeWordEntry("fun_h05", "مرتب‌کردن فوری اتاق قبل از آمدن مهمان", PantomimeCategory.FUNNY_ACTIONS, PantomimeDifficulty.HARD, "اضطراری"),
        PantomimeWordEntry("fun_h06", "سکسکه گرفتن وسط سخنرانی جدی", PantomimeCategory.FUNNY_ACTIONS, PantomimeDifficulty.HARD, "کمدی"),
        PantomimeWordEntry("fun_h07", "تلاش برای گرفتن عکس دسته‌جمعی با تایمر", PantomimeCategory.FUNNY_ACTIONS, PantomimeDifficulty.HARD, "دورهمی"),
        PantomimeWordEntry("fun_h08", "دورزدن چاله آب با حرکت ژیمناستیک", PantomimeCategory.FUNNY_ACTIONS, PantomimeDifficulty.HARD, "باران"),
        PantomimeWordEntry("fun_h09", "پوف‌کردن چای داغ با زبان سوخته", PantomimeCategory.FUNNY_ACTIONS, PantomimeDifficulty.HARD, "واکنش"),
        PantomimeWordEntry("fun_h10", "فراموش‌کردن رمز کارت در صف صندوق", PantomimeCategory.FUNNY_ACTIONS, PantomimeDifficulty.HARD, "استرس")
    )

    private val BY_BUCKET: Map<Pair<PantomimeCategory, PantomimeDifficulty>, List<PantomimeWordEntry>> =
        ALL_WORDS.groupBy { it.category to it.difficulty }

    val TOTAL_COUNT: Int get() = ALL_WORDS.size

    fun entriesFor(
        category: PantomimeCategory,
        difficulty: PantomimeDifficulty
    ): List<PantomimeWordEntry> = BY_BUCKET[category to difficulty].orEmpty()

    fun countByCategory(): Map<PantomimeCategory, Int> =
        PantomimeCategory.entries.associateWith { cat -> ALL_WORDS.count { it.category == cat } }

    fun countByDifficulty(): Map<PantomimeDifficulty, Int> =
        PantomimeDifficulty.entries.associateWith { diff -> ALL_WORDS.count { it.difficulty == diff } }

    /**
     * انتخاب قطعی یک واژه از خانه `(category, difficulty)`.
     * تا زمانی که واژه‌های استفاده‌نشده باقی مانده باشند هرگز تکراری برنمی‌گرداند؛
     * در صورت تمام‌شدن استخر آن خانه، به‌طور امن از کل همان خانه (با پرهیز از `excludeWordId` در صورت امکان) انتخاب می‌کند.
     */
    fun drawWord(
        category: PantomimeCategory,
        difficulty: PantomimeDifficulty,
        usedWordIds: Set<String>,
        seed: Long,
        excludeWordId: String? = null
    ): PantomimeWordEntry {
        val bucket = entriesFor(category, difficulty)
        require(bucket.isNotEmpty()) { "Empty pantomime word bucket: $category / $difficulty" }

        val unused = bucket.filter { it.id !in usedWordIds && it.id != excludeWordId }
        val pool = when {
            unused.isNotEmpty() -> unused
            excludeWordId != null && bucket.size > 1 -> bucket.filter { it.id != excludeWordId }
            else -> bucket
        }
        val index = deterministicIndex(seed, pool.size)
        return pool[index]
    }

    private fun deterministicIndex(seed: Long, boundExclusive: Int): Int {
        if (boundExclusive <= 1) return 0
        // SplitMix64 mixing — fast, allocation-free, identical across all JVMs
        var z = seed + -7046029254386353131L
        z = (z xor (z ushr 30)) * -4658895280553007687L
        z = (z xor (z ushr 27)) * -7723592293110705685L
        z = z xor (z ushr 31)
        val unsigned = z ushr 1
        return (unsigned % boundExclusive.toLong()).toInt()
    }
}
