package com.example.game.tajershahr

/**
 * صفحه ۲۴‌خانه‌ای متقارن «تاجرشهر» (۴ گوشه + ۸ جفت شهر ایرانی هم‌رنگ + ۴ خانه ویژه میانی)
 * به‌همراه ۱۲ کارت شانس و ۱۲ کارت خزانه بازار با حال‌وهوای اصیل تجاری و مسافرتی ایران.
 */
object TajerShahrBoardAndDecks {

    val boardTiles: List<TajerBoardTile> = listOf(
        TajerBoardTile(index = 0, nameFa = "شروع (میدان آزادی)", type = TajerTileType.START),
        TajerBoardTile(
            index = 1,
            nameFa = "رشت",
            type = TajerTileType.PROPERTY,
            colorGroup = TajerColorGroup.BROWN,
            price = 60,
            houseCost = 50,
            rentLevels = listOf(6, 30, 90, 160, 250, 350)
        ),
        TajerBoardTile(
            index = 2,
            nameFa = "ساری",
            type = TajerTileType.PROPERTY,
            colorGroup = TajerColorGroup.BROWN,
            price = 80,
            houseCost = 50,
            rentLevels = listOf(8, 40, 100, 180, 280, 400)
        ),
        TajerBoardTile(index = 3, nameFa = "شانس", type = TajerTileType.CHANCE),
        TajerBoardTile(
            index = 4,
            nameFa = "زاهدان",
            type = TajerTileType.PROPERTY,
            colorGroup = TajerColorGroup.SKY,
            price = 100,
            houseCost = 50,
            rentLevels = listOf(10, 50, 130, 220, 320, 450)
        ),
        TajerBoardTile(
            index = 5,
            nameFa = "بیرجند",
            type = TajerTileType.PROPERTY,
            colorGroup = TajerColorGroup.SKY,
            price = 120,
            houseCost = 50,
            rentLevels = listOf(12, 60, 150, 250, 360, 500)
        ),
        TajerBoardTile(index = 6, nameFa = "زندان", type = TajerTileType.JAIL),
        TajerBoardTile(
            index = 7,
            nameFa = "نیشابور",
            type = TajerTileType.PROPERTY,
            colorGroup = TajerColorGroup.MAGENTA,
            price = 140,
            houseCost = 100,
            rentLevels = listOf(14, 70, 180, 300, 420, 580)
        ),
        TajerBoardTile(
            index = 8,
            nameFa = "مشهد",
            type = TajerTileType.PROPERTY,
            colorGroup = TajerColorGroup.MAGENTA,
            price = 160,
            houseCost = 100,
            rentLevels = listOf(16, 80, 200, 330, 460, 640)
        ),
        TajerBoardTile(index = 9, nameFa = "خزانه بازار", type = TajerTileType.TREASURY),
        TajerBoardTile(
            index = 10,
            nameFa = "کاشان",
            type = TajerTileType.PROPERTY,
            colorGroup = TajerColorGroup.ORANGE,
            price = 180,
            houseCost = 100,
            rentLevels = listOf(18, 90, 220, 360, 500, 700)
        ),
        TajerBoardTile(
            index = 11,
            nameFa = "یزد",
            type = TajerTileType.PROPERTY,
            colorGroup = TajerColorGroup.ORANGE,
            price = 200,
            houseCost = 100,
            rentLevels = listOf(20, 100, 250, 400, 550, 760)
        ),
        TajerBoardTile(index = 12, nameFa = "پارکینگ رایگان", type = TajerTileType.FREE_PARKING),
        TajerBoardTile(
            index = 13,
            nameFa = "کرمان",
            type = TajerTileType.PROPERTY,
            colorGroup = TajerColorGroup.RED,
            price = 220,
            houseCost = 150,
            rentLevels = listOf(22, 110, 280, 440, 600, 820)
        ),
        TajerBoardTile(
            index = 14,
            nameFa = "بندرعباس",
            type = TajerTileType.PROPERTY,
            colorGroup = TajerColorGroup.RED,
            price = 240,
            houseCost = 150,
            rentLevels = listOf(24, 120, 300, 480, 650, 880)
        ),
        TajerBoardTile(index = 15, nameFa = "شانس", type = TajerTileType.CHANCE),
        TajerBoardTile(
            index = 16,
            nameFa = "ارومیه",
            type = TajerTileType.PROPERTY,
            colorGroup = TajerColorGroup.YELLOW,
            price = 260,
            houseCost = 150,
            rentLevels = listOf(26, 130, 330, 520, 700, 940)
        ),
        TajerBoardTile(
            index = 17,
            nameFa = "تبریز",
            type = TajerTileType.PROPERTY,
            colorGroup = TajerColorGroup.YELLOW,
            price = 280,
            houseCost = 150,
            rentLevels = listOf(28, 140, 360, 560, 750, 1000)
        ),
        TajerBoardTile(index = 18, nameFa = "برو به زندان", type = TajerTileType.GO_TO_JAIL),
        TajerBoardTile(
            index = 19,
            nameFa = "شیراز",
            type = TajerTileType.PROPERTY,
            colorGroup = TajerColorGroup.EMERALD,
            price = 300,
            houseCost = 200,
            rentLevels = listOf(30, 150, 390, 600, 800, 1060)
        ),
        TajerBoardTile(
            index = 20,
            nameFa = "اصفهان",
            type = TajerTileType.PROPERTY,
            colorGroup = TajerColorGroup.EMERALD,
            price = 320,
            houseCost = 200,
            rentLevels = listOf(32, 160, 420, 640, 850, 1120)
        ),
        TajerBoardTile(
            index = 21,
            nameFa = "مالیات دارایی",
            type = TajerTileType.TAX,
            taxAmount = 150
        ),
        TajerBoardTile(
            index = 22,
            nameFa = "کیش",
            type = TajerTileType.PROPERTY,
            colorGroup = TajerColorGroup.ROYAL_BLUE,
            price = 360,
            houseCost = 200,
            rentLevels = listOf(36, 180, 460, 700, 920, 1220)
        ),
        TajerBoardTile(
            index = 23,
            nameFa = "تهران",
            type = TajerTileType.PROPERTY,
            colorGroup = TajerColorGroup.ROYAL_BLUE,
            price = 400,
            houseCost = 200,
            rentLevels = listOf(40, 200, 500, 760, 1000, 1350)
        )
    )

    private val tilesByGroup: Map<TajerColorGroup, List<TajerBoardTile>> =
        boardTiles
            .filter { it.type == TajerTileType.PROPERTY && it.colorGroup != null }
            .groupBy { requireNotNull(it.colorGroup) }

    val chanceCards: List<TajerCard> = listOf(
        TajerCard(
            id = "chance_01",
            deck = TajerCardDeckType.CHANCE,
            titleFa = "پرواز مستقیم به تهران",
            descriptionFa = "به میدان مرکزی پایتخت (تهران) بروید؛ اگر از خانه شروع عبور کردید حقوق بگیرید.",
            effect = TajerCardEffect.AdvanceToTile(tileIndex = 23, collectGoIfPassed = true)
        ),
        TajerCard(
            id = "chance_02",
            deck = TajerCardDeckType.CHANCE,
            titleFa = "بازگشت به میدان آزادی",
            descriptionFa = "مستقیم به خانه شروع (میدان آزادی) بروید و پاداش عبور را دریافت کنید.",
            effect = TajerCardEffect.AdvanceToTile(tileIndex = 0, collectGoIfPassed = true)
        ),
        TajerCard(
            id = "chance_03",
            deck = TajerCardDeckType.CHANCE,
            titleFa = "سفر تجاری به اصفهان",
            descriptionFa = "راهی نصف جهان (اصفهان) شوید؛ در صورت عبور از شروع حقوق دریافت می‌کنید.",
            effect = TajerCardEffect.AdvanceToTile(tileIndex = 20, collectGoIfPassed = true)
        ),
        TajerCard(
            id = "chance_04",
            deck = TajerCardDeckType.CHANCE,
            titleFa = "قرارداد پرسود زعفران",
            descriptionFa = "محموله صادراتی شما با سود عالی به فروش رفت؛ ۱۵۰ سکه دریافت کنید.",
            effect = TajerCardEffect.GainCash(150)
        ),
        TajerCard(
            id = "chance_05",
            deck = TajerCardDeckType.CHANCE,
            titleFa = "هزینه گمرک بندرعباس",
            descriptionFa = "بابت ترخیص فوری بار تجاری خود ۱۰۰ سکه به بانک بپردازید.",
            effect = TajerCardEffect.PayCash(100)
        ),
        TajerCard(
            id = "chance_06",
            deck = TajerCardDeckType.CHANCE,
            titleFa = "تضمین‌نامه آزادی",
            descriptionFa = "یک کارت آزادی رایگان از زندان دریافت کنید و در زمان نیاز استفاده نمایید.",
            effect = TajerCardEffect.GetOutOfJailFree
        ),
        TajerCard(
            id = "chance_07",
            deck = TajerCardDeckType.CHANCE,
            titleFa = "سفر به عقب",
            descriptionFa = "برای سرکشی به دفتر قبلی خود ۲ خانه به عقب برگردید.",
            effect = TajerCardEffect.MoveRelative(-2)
        ),
        TajerCard(
            id = "chance_08",
            deck = TajerCardDeckType.CHANCE,
            titleFa = "باد موافق در جاده ابریشم",
            descriptionFa = "کاروان شما سریع‌تر حرکت کرد؛ ۳ خانه به جلو بروید.",
            effect = TajerCardEffect.MoveRelative(3)
        ),
        TajerCard(
            id = "chance_09",
            deck = TajerCardDeckType.CHANCE,
            titleFa = "بازرسی مالیاتی",
            descriptionFa = "مستقیم به زندان بروید؛ از خانه شروع عبور نمی‌کنید و پاداشی نمی‌گیرید.",
            effect = TajerCardEffect.GoToJail
        ),
        TajerCard(
            id = "chance_10",
            deck = TajerCardDeckType.CHANCE,
            titleFa = "بازسازی سراها و خانه‌ها",
            descriptionFa = "برای هر خانه ۲۵ سکه و برای هر کاروانسرا ۱۰۰ سکه هزینه مرمت بپردازید.",
            effect = TajerCardEffect.PropertyRepairs(perHouse = 25, perHotel = 100)
        ),
        TajerCard(
            id = "chance_11",
            deck = TajerCardDeckType.CHANCE,
            titleFa = "ضیافت اتاق بازرگانی",
            descriptionFa = "میزبان نشست تجار شهر شدید؛ به هر بازیکن دیگر ۵۰ سکه بپردازید.",
            effect = TajerCardEffect.PayToAll(50)
        ),
        TajerCard(
            id = "chance_12",
            deck = TajerCardDeckType.CHANCE,
            titleFa = "تور گردشگری کیش",
            descriptionFa = "به جزیره کیش سفر کنید؛ اگر از خانه شروع عبور کردید حقوق بگیرید.",
            effect = TajerCardEffect.AdvanceToTile(tileIndex = 22, collectGoIfPassed = true)
        )
    )

    val treasuryCards: List<TajerCard> = listOf(
        TajerCard(
            id = "treasury_01",
            deck = TajerCardDeckType.TREASURY,
            titleFa = "سود سهام بازار بزرگ",
            descriptionFa = "حساب سالانه بازار تسویه شد؛ ۲۰۰ سکه سود دریافت کنید.",
            effect = TajerCardEffect.GainCash(200)
        ),
        TajerCard(
            id = "treasury_02",
            deck = TajerCardDeckType.TREASURY,
            titleFa = "فروش فرش دستباف تبریز",
            descriptionFa = "معامله پرسود در تیمچه بازار؛ ۱۰۰ سکه دریافت کنید.",
            effect = TajerCardEffect.GainCash(100)
        ),
        TajerCard(
            id = "treasury_03",
            deck = TajerCardDeckType.TREASURY,
            titleFa = "پاداش نمایشگاه صنایع دستی",
            descriptionFa = "غرفه شما برترین غرفه سال شد؛ ۵۰ سکه جایزه بگیرید.",
            effect = TajerCardEffect.GainCash(50)
        ),
        TajerCard(
            id = "treasury_04",
            deck = TajerCardDeckType.TREASURY,
            titleFa = "عیدی و شیرینی معامله",
            descriptionFa = "بابت پیشگامی در شراکت، از هر بازیکن دیگر ۵۰ سکه دریافت کنید.",
            effect = TajerCardEffect.CollectFromAll(50)
        ),
        TajerCard(
            id = "treasury_05",
            deck = TajerCardDeckType.TREASURY,
            titleFa = "بیمه آتش‌سوزی انبار",
            descriptionFa = "حق بیمه سالانه انبارهای کالا را پرداخت کنید (۱۰۰ سکه).",
            effect = TajerCardEffect.PayCash(100)
        ),
        TajerCard(
            id = "treasury_06",
            deck = TajerCardDeckType.TREASURY,
            titleFa = "جریمه تأخیر در تحویل بار",
            descriptionFa = "خسارت تأخیر ناوگان حمل‌ونقل را به بانک بپردازید (۷۵ سکه).",
            effect = TajerCardEffect.PayCash(75)
        ),
        TajerCard(
            id = "treasury_07",
            deck = TajerCardDeckType.TREASURY,
            titleFa = "سفر زیارتی به مشهد",
            descriptionFa = "به مشهد بروید؛ در صورت عبور از خانه شروع حقوق دریافت می‌کنید.",
            effect = TajerCardEffect.AdvanceToTile(tileIndex = 8, collectGoIfPassed = true)
        ),
        TajerCard(
            id = "treasury_08",
            deck = TajerCardDeckType.TREASURY,
            titleFa = "بازگشت به خانه شروع",
            descriptionFa = "به میدان آزادی برگردید و پاداش عبور از شروع را دریافت کنید.",
            effect = TajerCardEffect.AdvanceToTile(tileIndex = 0, collectGoIfPassed = true)
        ),
        TajerCard(
            id = "treasury_09",
            deck = TajerCardDeckType.TREASURY,
            titleFa = "بخشش‌نامه دیوان",
            descriptionFa = "یک کارت آزادی رایگان از زندان دریافت کنید.",
            effect = TajerCardEffect.GetOutOfJailFree
        ),
        TajerCard(
            id = "treasury_10",
            deck = TajerCardDeckType.TREASURY,
            titleFa = "نگهداری کوچه‌ها و کاروانسراها",
            descriptionFa = "برای هر خانه ۴۰ سکه و برای هر کاروانسرا ۱۲۰ سکه به بانک بپردازید.",
            effect = TajerCardEffect.PropertyRepairs(perHouse = 40, perHotel = 120)
        ),
        TajerCard(
            id = "treasury_11",
            deck = TajerCardDeckType.TREASURY,
            titleFa = "اختلاف در حساب دفتری",
            descriptionFa = "مستقیم به زندان بروید؛ هیچ پاداش عبوری تعلق نمی‌گیرد.",
            effect = TajerCardEffect.GoToJail
        ),
        TajerCard(
            id = "treasury_12",
            deck = TajerCardDeckType.TREASURY,
            titleFa = "سود صادرات پسته کرمان",
            descriptionFa = "درآمد ارزی برداشت پسته واریز شد؛ ۱۲۰ سکه دریافت کنید.",
            effect = TajerCardEffect.GainCash(120)
        )
    )

    private val cardsById: Map<String, TajerCard> =
        (chanceCards + treasuryCards).associateBy { it.id }

    fun tileAt(index: Int): TajerBoardTile {
        require(index in 0 until TajerShahrConstants.BOARD_SIZE) {
            "Tile index out of bounds: $index"
        }
        return boardTiles[index]
    }

    fun tilesInGroup(group: TajerColorGroup): List<TajerBoardTile> =
        tilesByGroup[group].orEmpty()

    fun partnerTileIndex(tileIndex: Int): Int? {
        val tile = boardTiles.getOrNull(tileIndex) ?: return null
        val group = tile.colorGroup ?: return null
        return tilesInGroup(group).firstOrNull { it.index != tileIndex }?.index
    }

    fun cardById(id: String): TajerCard? = cardsById[id]
}
