package com.example.game.yogi

/**
 * دو رنگ نمادین کارت‌های بازی «یوگی» (Yogi):
 * - [GREEN]: کارت سبز — وضعیت ثابت بدن یا دست (بدون نیاز به کارت فیزیکی).
 * - [ORANGE]: کارت نارنجی — تماس دو عضو بدن یا تعادل کارت واقعی.
 */
enum class YogiCardColor(
    val wireCode: String,
    val titleFa: String,
    val subtitleFa: String
) {
    GREEN(
        wireCode = "green",
        titleFa = "وضعیت ثابت",
        subtitleFa = "کارت سبز"
    ),
    ORANGE(
        wireCode = "orange",
        titleFa = "تماس و تعادل",
        subtitleFa = "کارت نارنجی"
    );

    companion object {
        fun fromWireCode(code: String?): YogiCardColor? =
            entries.firstOrNull { it.wireCode == code }
    }
}

/**
 * ناحیه بدنی درگیر در هر کارت «یوگی» برای نمایش تگ و دسته‌بندی خوانا.
 */
enum class YogiBodyZone(val titleFa: String) {
    HAND("دست"),
    HEAD_FACE("سر و صورت"),
    ARM_SHOULDER("بازو و شانه"),
    POSTURE("تعادل")
}

/**
 * نوع تصویرسازی حرکتی اختصاصی هر کارت برای رسم در `YogiCardVisuals`.
 */
enum class YogiPoseGraphic {
    // ۱۶ مقدار پایه (برای سازگاری کامل کارت‌های سفارشی و تست‌ها حفظ می‌شوند)
    HAND_ON_HEAD,
    FINGER_ON_NOSE,
    CHIN_ON_FIST,
    ELBOW_TUCKED,
    HAND_ABOVE_HEAD,
    FIST_CLOSED,
    HAND_ON_SHOULDER,
    FINGERS_PINCH,
    HEAD_TILT,
    HAND_ON_KNEE,
    THUMB_UP,
    VICTORY_FINGERS,
    EAR_HOLD,
    TWO_HANDS_TOUCH,
    PHYSICAL_CARD_BALANCE,
    POSTURE_STANCE,

    // ژست‌های تفکیک‌شده کارت‌های سبز
    FINGER_UNDER_CHIN,
    RIGHT_HAND_ON_LEFT_SHOULDER,
    LEFT_HAND_ON_RIGHT_SHOULDER,
    THUMB_PINKY_PINCH,
    HEAD_TILT_RIGHT,
    HEAD_TILT_LEFT,
    ELBOW_ON_KNEE,
    RIGHT_HAND_HOLD_LEFT_EAR,
    FINGER_ON_EAR,
    HAND_ON_FOREHEAD,
    ANKLE_ON_KNEE,
    BACK_HAND_ON_CHEEK,
    HAND_BEHIND_NECK,
    OPEN_PALM_FORWARD,
    LEFT_ELBOW_TUCKED,
    PINKY_UP,
    HEEL_RAISED,
    HAND_ON_STOMACH,

    // ژست‌های تماس دو عضو (کارت‌های نارنجی بدنی)
    TWO_INDEX_FINGERS_TOUCH,
    PALMS_TOGETHER,
    BOTH_ELBOWS_TUCKED,
    WRISTS_TOUCH,
    BACKS_OF_HANDS_TOUCH,
    TWO_THUMBS_TOUCH,
    KNEES_TOGETHER,
    FOREHEAD_AND_STOMACH,
    TWO_FISTS_TOUCH,
    ARMS_CROSSED_ON_SHOULDERS,
    PINKIES_HOOKED,
    ANKLES_TOGETHER,
    TWO_HANDS_ON_EARS,
    ELBOW_TO_OPPOSITE_KNEE,
    FINGERTIPS_TENT,

    // ژست‌های تعادل کارت واقعی (کارت‌های نارنجی فیزیکی)
    CARD_ON_BACK_OF_HAND,
    CARD_BETWEEN_FINGERS,
    CARD_ON_HEAD,
    CARD_CHIN_SHOULDER,
    CARD_ON_ELBOW,
    CARD_BETWEEN_PALMS,
    CARD_ON_FOREHEAD,
    CARD_ON_KNEE,
    CARD_ON_FOREARM,
    CARD_BETWEEN_THUMBS,
    CARD_ON_SHOULDER
}

/**
 * تعریف یک کارت حرکتی یا تعادلی در بازی «یوگی».
 */
data class YogiCard(
    val id: String,
    val color: YogiCardColor,
    val bodyZone: YogiBodyZone,
    val poseIconType: YogiPoseGraphic,
    val requiresPhysicalCard: Boolean,
    val titleFa: String,
    val instructionFa: String,
    val isCustom: Boolean = false
)

/**
 * کارت سفارشی تعریف‌شده توسط بازیکنان در تنظیمات لابی.
 */
data class YogiCustomCardSpec(
    val titleFa: String,
    val color: YogiCardColor = YogiCardColor.GREEN,
    val requiresPhysicalCard: Boolean = false
)

/**
 * کاتالوگ رسمی ۵۴ کارت حرکتی فارسی و ایمن برای بازی «یوگی»:
 * - ۲۸ کارت سبز («وضعیت ثابت»، بدون نیاز به کارت واقعی)
 * - ۱۵ کارت نارنجی فقط-با-موبایل («تماس و تعادل»، بدون نیاز به کارت واقعی)
 * - ۱۱ کارت نارنجی با چالش کارت/کاغذ واقعی («نیاز به کارت واقعی 🃏»، فعال با گزینه اختیاری تنظیمات)
 */
object YogiCardCatalog {

    val GREEN_CARDS: List<YogiCard> = listOf(
        YogiCard("yg_01", YogiCardColor.GREEN, YogiBodyZone.HEAD_FACE, YogiPoseGraphic.HAND_ON_HEAD, false, "دست چپ روی سر", "کف دست چپت را صاف روی سرت نگه دار."),
        YogiCard("yg_02", YogiCardColor.GREEN, YogiBodyZone.HEAD_FACE, YogiPoseGraphic.FINGER_ON_NOSE, false, "انگشت اشاره راست روی بینی", "نوک انگشت اشاره دست راستت را روی نوک بینی بگذار."),
        YogiCard("yg_03", YogiCardColor.GREEN, YogiBodyZone.HEAD_FACE, YogiPoseGraphic.CHIN_ON_FIST, false, "چانه روی مشت چپ", "دست چپت را مشت کن و چانه‌ات را روی آن تکیه بده."),
        YogiCard("yg_04", YogiCardColor.GREEN, YogiBodyZone.ARM_SHOULDER, YogiPoseGraphic.ELBOW_TUCKED, false, "آرنج راست چسبیده به پهلو", "آرنج راستت را محکم به پهلوی راست بچسبان و تکان نده."),
        YogiCard("yg_05", YogiCardColor.GREEN, YogiBodyZone.HEAD_FACE, YogiPoseGraphic.FINGER_UNDER_CHIN, false, "یک انگشت زیر چانه", "انگشت اشاره دست چپت را زیر چانه‌ات نگه دار."),
        YogiCard("yg_06", YogiCardColor.GREEN, YogiBodyZone.ARM_SHOULDER, YogiPoseGraphic.HAND_ABOVE_HEAD, false, "دست راست بالای سر", "بازوی راستت را صاف به سمت بالا بالای سرت ببر."),
        YogiCard("yg_07", YogiCardColor.GREEN, YogiBodyZone.HAND, YogiPoseGraphic.FIST_CLOSED, false, "مشت چپ کاملاً بسته", "انگشتان دست چپت را محکم مشت کن و باز نکن."),
        YogiCard("yg_08", YogiCardColor.GREEN, YogiBodyZone.ARM_SHOULDER, YogiPoseGraphic.RIGHT_HAND_ON_LEFT_SHOULDER, false, "کف دست راست روی شانه چپ", "دست راستت را روی شانه چپت بگذار."),
        YogiCard("yg_09", YogiCardColor.GREEN, YogiBodyZone.HAND, YogiPoseGraphic.THUMB_PINKY_PINCH, false, "شست و انگشت کوچک چسبیده", "در دست راست، نوک شست و انگشت کوچک را به هم بچسبان."),
        YogiCard("yg_10", YogiCardColor.GREEN, YogiBodyZone.HEAD_FACE, YogiPoseGraphic.HEAD_TILT_RIGHT, false, "سر کج به سمت راست", "سرت را به وضوح به طرف شانه راست کج نگه دار."),
        YogiCard("yg_11", YogiCardColor.GREEN, YogiBodyZone.POSTURE, YogiPoseGraphic.HAND_ON_KNEE, false, "دست چپ روی زانوی چپ", "کف دست چپت را کاملاً روی زانوی چپ قرار بده."),
        YogiCard("yg_12", YogiCardColor.GREEN, YogiBodyZone.HAND, YogiPoseGraphic.THUMB_UP, false, "شست دست چپ بالا (لایک)", "دست چپت را ببند و فقط شست را به نشانه لایک بالا بگیر."),
        YogiCard("yg_13", YogiCardColor.GREEN, YogiBodyZone.HAND, YogiPoseGraphic.VICTORY_FINGERS, false, "علامت پیروزی با دست راست", "دو انگشت اشاره و میانی دست راست را به شکل V باز نگه دار."),
        YogiCard("yg_14", YogiCardColor.GREEN, YogiBodyZone.POSTURE, YogiPoseGraphic.ELBOW_ON_KNEE, false, "آرنج چپ روی زانو", "آرنج چپت را روی زانو یا لبه میز تکیه بده."),
        YogiCard("yg_15", YogiCardColor.GREEN, YogiBodyZone.HEAD_FACE, YogiPoseGraphic.RIGHT_HAND_HOLD_LEFT_EAR, false, "گرفتن گوش چپ با دست راست", "با دست راست نرمه گوش چپت را آرام بگیر و رها نکن."),
        YogiCard("yg_16", YogiCardColor.GREEN, YogiBodyZone.HEAD_FACE, YogiPoseGraphic.HAND_ON_FOREHEAD, false, "کف دست راست روی پیشانی", "کف دست راستت را صاف روی پیشانی بگذار."),
        YogiCard("yg_17", YogiCardColor.GREEN, YogiBodyZone.HEAD_FACE, YogiPoseGraphic.HEAD_TILT_LEFT, false, "سر کج به سمت چپ", "سرت را به طرف شانه چپ کج نگه دار."),
        YogiCard("yg_18", YogiCardColor.GREEN, YogiBodyZone.ARM_SHOULDER, YogiPoseGraphic.LEFT_HAND_ON_RIGHT_SHOULDER, false, "کف دست چپ روی شانه راست", "کف دست چپت را روی شانه راست بگذار."),
        YogiCard("yg_19", YogiCardColor.GREEN, YogiBodyZone.HEAD_FACE, YogiPoseGraphic.FINGER_ON_EAR, false, "انگشت اشاره چپ روی گوش چپ", "نوک انگشت اشاره چپت را روی لبه گوش چپ نگه دار."),
        YogiCard("yg_20", YogiCardColor.GREEN, YogiBodyZone.HAND, YogiPoseGraphic.FINGERS_PINCH, false, "حلقه شست و اشاره چپ", "در دست چپ، نوک شست و اشاره را مثل حلقه به هم بچسبان."),
        YogiCard("yg_21", YogiCardColor.GREEN, YogiBodyZone.POSTURE, YogiPoseGraphic.ANKLE_ON_KNEE, false, "قوزک راست روی زانوی چپ", "در حالت نشسته، پای راست را روی زانوی چپ بینداز."),
        YogiCard("yg_22", YogiCardColor.GREEN, YogiBodyZone.HEAD_FACE, YogiPoseGraphic.BACK_HAND_ON_CHEEK, false, "پشت دست راست روی گونه راست", "پشت دست راستت را به گونه راست بچسبان."),
        YogiCard("yg_23", YogiCardColor.GREEN, YogiBodyZone.POSTURE, YogiPoseGraphic.HAND_BEHIND_NECK, false, "دست راست پشت گردن", "کف دست راستت را پشت گردنت نگه دار."),
        YogiCard("yg_24", YogiCardColor.GREEN, YogiBodyZone.HAND, YogiPoseGraphic.OPEN_PALM_FORWARD, false, "کف دست چپ کاملاً باز رو به جلو", "تمام پنج انگشت دست چپ را باز و صاف رو به جمع نگه دار."),
        YogiCard("yg_25", YogiCardColor.GREEN, YogiBodyZone.ARM_SHOULDER, YogiPoseGraphic.LEFT_ELBOW_TUCKED, false, "آرنج چپ چسبیده به پهلو", "آرنج چپت را کاملاً به پهلوی چپ بچسبان."),
        YogiCard("yg_26", YogiCardColor.GREEN, YogiBodyZone.HAND, YogiPoseGraphic.PINKY_UP, false, "انگشت کوچک راست بالا", "دست راست را ببند و فقط انگشت کوچک را بالا نگه دار."),
        YogiCard("yg_27", YogiCardColor.GREEN, YogiBodyZone.POSTURE, YogiPoseGraphic.HEEL_RAISED, false, "پاشنه پای راست کمی بالا", "پنجه پای راست روی زمین بماند و پاشنه را بالا نگه دار."),
        YogiCard("yg_28", YogiCardColor.GREEN, YogiBodyZone.HEAD_FACE, YogiPoseGraphic.HAND_ON_STOMACH, false, "دستی روی شکم", "کف دست چپت را کاملاً روی شکم بگذار و برندار.")
    )

    val ORANGE_BODY_CARDS: List<YogiCard> = listOf(
        YogiCard("yo_01", YogiCardColor.ORANGE, YogiBodyZone.HAND, YogiPoseGraphic.TWO_INDEX_FINGERS_TOUCH, false, "دو انگشت اشاره به هم چسبیده", "نوک انگشت اشاره هر دو دست را در تماس با هم نگه دار."),
        YogiCard("yo_02", YogiCardColor.ORANGE, YogiBodyZone.HAND, YogiPoseGraphic.PALMS_TOGETHER, false, "کف دو دست به هم چسبیده", "کف دست چپ و راستت را مثل سلام روی هم بگذار."),
        YogiCard("yo_03", YogiCardColor.ORANGE, YogiBodyZone.ARM_SHOULDER, YogiPoseGraphic.BOTH_ELBOWS_TUCKED, false, "هر دو آرنج چسبیده به بدن", "هر دو آرنجت را هم‌زمان به پهلوهای بدنت بچسبان."),
        YogiCard("yo_04", YogiCardColor.ORANGE, YogiBodyZone.HAND, YogiPoseGraphic.WRISTS_TOUCH, false, "مچ دو دست به هم چسبیده", "مچ هر دو دستت را در تماس کامل با هم نگه دار."),
        YogiCard("yo_05", YogiCardColor.ORANGE, YogiBodyZone.HAND, YogiPoseGraphic.BACKS_OF_HANDS_TOUCH, false, "پشت دو دست به هم چسبیده", "پشت دست چپ و راست را به هم بچسبان."),
        YogiCard("yo_06", YogiCardColor.ORANGE, YogiBodyZone.HAND, YogiPoseGraphic.TWO_THUMBS_TOUCH, false, "دو انگشت شست به هم چسبیده", "نوک هر دو شست را در تماس مستقیم با هم نگه دار."),
        YogiCard("yo_07", YogiCardColor.ORANGE, YogiBodyZone.POSTURE, YogiPoseGraphic.KNEES_TOGETHER, false, "دو زانو چسبیده به هم", "زانوهایت را کاملاً به هم بچسبان و باز نکن."),
        YogiCard("yo_08", YogiCardColor.ORANGE, YogiBodyZone.HEAD_FACE, YogiPoseGraphic.FOREHEAD_AND_STOMACH, false, "دست چپ روی پیشانی، راست روی شکم", "کف دست چپ روی پیشانی و کف دست راست هم‌زمان روی شکم باشد."),
        YogiCard("yo_09", YogiCardColor.ORANGE, YogiBodyZone.HAND, YogiPoseGraphic.TWO_FISTS_TOUCH, false, "دو مشت چسبیده به هم", "هر دو دست را مشت کن و بند انگشتان را به هم بچسبان."),
        YogiCard("yo_10", YogiCardColor.ORANGE, YogiBodyZone.ARM_SHOULDER, YogiPoseGraphic.ARMS_CROSSED_ON_SHOULDERS, false, "دست‌ها ضربدری روی شانه‌ها", "دست راست روی شانه چپ و دست چپ روی شانه راست بماند."),
        YogiCard("yo_11", YogiCardColor.ORANGE, YogiBodyZone.HAND, YogiPoseGraphic.PINKIES_HOOKED, false, "دو انگشت کوچک به هم قلاب", "دو انگشت کوچک چپ و راستت را به هم قلاب کن."),
        YogiCard("yo_12", YogiCardColor.ORANGE, YogiBodyZone.POSTURE, YogiPoseGraphic.ANKLES_TOGETHER, false, "دو مچ پا چسبیده به هم", "هر دو مچ پا را روی زمین کنار هم بچسبان."),
        YogiCard("yo_13", YogiCardColor.ORANGE, YogiBodyZone.HEAD_FACE, YogiPoseGraphic.TWO_HANDS_ON_EARS, false, "دو دست روی دو گوش", "کف هر دو دستت را آرام روی گوش‌هایت نگه دار."),
        YogiCard("yo_14", YogiCardColor.ORANGE, YogiBodyZone.ARM_SHOULDER, YogiPoseGraphic.ELBOW_TO_OPPOSITE_KNEE, false, "آرنج راست در تماس با زانوی چپ", "آرنج راستت را به زانوی چپ بچسبان و نگه دار."),
        YogiCard("yo_15", YogiCardColor.ORANGE, YogiBodyZone.HAND, YogiPoseGraphic.FINGERTIPS_TENT, false, "نوک همه انگشتان دو دست به هم", "نوک تمام پنج انگشت هر دو دست را مثل خیمه به هم بچسبان.")
    )

    val ORANGE_PHYSICAL_CARDS: List<YogiCard> = listOf(
        YogiCard("yp_01", YogiCardColor.ORANGE, YogiBodyZone.POSTURE, YogiPoseGraphic.CARD_ON_BACK_OF_HAND, true, "کارت روی پشت دست راست", "یک کارت بازی یا تکه کاغذ را روی پشت دست راستت متعادل نگه دار."),
        YogiCard("yp_02", YogiCardColor.ORANGE, YogiBodyZone.HAND, YogiPoseGraphic.CARD_BETWEEN_FINGERS, true, "کارت بین اشاره و میانی", "یک کارت/کاغذ را بین انگشت اشاره و میانی دست چپ نگه دار."),
        YogiCard("yp_03", YogiCardColor.ORANGE, YogiBodyZone.HEAD_FACE, YogiPoseGraphic.CARD_ON_HEAD, true, "کارت متعادل روی سر", "یک کارت/کاغذ را صاف بالای سرت بگذار تا نیفتد."),
        YogiCard("yp_04", YogiCardColor.ORANGE, YogiBodyZone.HEAD_FACE, YogiPoseGraphic.CARD_CHIN_SHOULDER, true, "کارت بین چانه و شانه", "کارت/کاغذ را بین چانه و شانه راستت نگه دار."),
        YogiCard("yp_05", YogiCardColor.ORANGE, YogiBodyZone.ARM_SHOULDER, YogiPoseGraphic.CARD_ON_ELBOW, true, "کارت روی آرنج خم‌شده", "بازوی راستت را خم کن و کارت را روی آرنج متعادل نگه دار."),
        YogiCard("yp_06", YogiCardColor.ORANGE, YogiBodyZone.HAND, YogiPoseGraphic.CARD_BETWEEN_PALMS, true, "کارت بین دو کف دست", "یک کارت/کاغذ را بین دو کف دستت فشار داده و نگه دار."),
        YogiCard("yp_07", YogiCardColor.ORANGE, YogiBodyZone.HEAD_FACE, YogiPoseGraphic.CARD_ON_FOREHEAD, true, "کارت روی پیشانی کج‌شده", "سرت را کمی بالا بگیر و کارت را روی پیشانی نگه دار."),
        YogiCard("yp_08", YogiCardColor.ORANGE, YogiBodyZone.POSTURE, YogiPoseGraphic.CARD_ON_KNEE, true, "کارت روی زانوی راست", "یک کارت/کاغذ را روی زانوی راستت بگذار تا نلغزد."),
        YogiCard("yp_09", YogiCardColor.ORANGE, YogiBodyZone.ARM_SHOULDER, YogiPoseGraphic.CARD_ON_FOREARM, true, "کارت روی ساعد چپ", "ساعد چپت را افقی نگه دار و کارت را روی آن متعادل کن."),
        YogiCard("yp_10", YogiCardColor.ORANGE, YogiBodyZone.HAND, YogiPoseGraphic.CARD_BETWEEN_THUMBS, true, "کارت بین دو انگشت شست", "کارت/کاغذ را فقط با فشار دو انگشت شستت نگه دار."),
        YogiCard("yp_11", YogiCardColor.ORANGE, YogiBodyZone.ARM_SHOULDER, YogiPoseGraphic.CARD_ON_SHOULDER, true, "کارت روی شانه چپ", "یک کارت/کاغذ را صاف روی شانه چپت قرار بده تا نیفتد.")
    )

    val ALL_CURATED_CARDS: List<YogiCard> = GREEN_CARDS + ORANGE_BODY_CARDS + ORANGE_PHYSICAL_CARDS

    fun resolveDeck(
        includePhysicalCardChallenges: Boolean,
        customCards: List<YogiCustomCardSpec>
    ): List<YogiCard> {
        val base = ALL_CURATED_CARDS.filter { includePhysicalCardChallenges || !it.requiresPhysicalCard }
        val custom = customCards.mapIndexedNotNull { idx, spec ->
            val cleanedTitle = spec.titleFa.replace('\r', ' ').replace('\n', ' ').trim()
            if (cleanedTitle.isEmpty()) return@mapIndexedNotNull null
            if (!includePhysicalCardChallenges && spec.requiresPhysicalCard) return@mapIndexedNotNull null
            YogiCard(
                id = "yc_${idx + 1}",
                color = spec.color,
                bodyZone = if (spec.requiresPhysicalCard) YogiBodyZone.POSTURE else if (spec.color == YogiCardColor.GREEN) YogiBodyZone.HAND else YogiBodyZone.POSTURE,
                poseIconType = if (spec.requiresPhysicalCard) YogiPoseGraphic.PHYSICAL_CARD_BALANCE else if (spec.color == YogiCardColor.GREEN) YogiPoseGraphic.HAND_ON_HEAD else YogiPoseGraphic.TWO_HANDS_TOUCH,
                requiresPhysicalCard = spec.requiresPhysicalCard,
                titleFa = cleanedTitle,
                instructionFa = "قانون سفارشی جمع: $cleanedTitle",
                isCustom = true
            )
        }
        return base + custom
    }
}
