package com.example.game.sheryadetnare

/**
 * بانک آفلاین، اصیل و مالکیت‌عمومی شعر کلاسیک فارسی برای بازی «شعر یادت نره»:
 * - ۱۵۰ بیت یکتا در ۵ مجموعه (هر مجموعه دقیقاً ۳۰ بیت)
 * - توزیع کاملاً متوازن در هر مجموعه: ۱۰ ساده + ۱۰ متوسط + ۱۰ چالشی
 */
object PersianPoetryBank {

    val allCouplets: List<PoetryCoupletEntry> = buildList(150) {
        addAll(HAFEZ_COUPLETS)
        addAll(SAADI_COUPLETS)
        addAll(RUMI_COUPLETS)
        addAll(FERDOWSI_COUPLETS)
        addAll(CLASSICS_AND_PROVERBS_COUPLETS)
    }

    private val byId: Map<String, PoetryCoupletEntry> = allCouplets.associateBy { it.id }

    fun findById(id: String): PoetryCoupletEntry? = byId[id]

    fun coupletsIn(
        collections: Set<PoetryCollection>,
        difficulty: PoetryDifficulty? = null
    ): List<PoetryCoupletEntry> = allCouplets.filter { entry ->
        entry.collection in collections && (difficulty == null || entry.difficulty == difficulty)
    }

    /**
     * انتخاب قطعی یک بیت متناسب با دور بازی و مجموعه‌های فعال با جلوگیری از تکرار.
     * در صورت تمام شدن سطح دشواری هدف، به‌ترتیب از سایر سطوح مجموعه‌های فعال و در نهایت کل بانک استفاده می‌شود.
     */
    fun drawCouplet(
        enabledCollections: Set<PoetryCollection>,
        preferredDifficulty: PoetryDifficulty,
        usedCoupletIds: Set<String>,
        seed: Long
    ): PoetryCoupletEntry {
        val activeCollections = enabledCollections.ifEmpty { PoetryCollection.entries.toSet() }

        val targetPool = allCouplets.filter {
            it.collection in activeCollections && it.difficulty == preferredDifficulty
        }
        val unusedTarget = targetPool.filterNot { it.id in usedCoupletIds }
        if (unusedTarget.isNotEmpty()) {
            return pickDeterministic(unusedTarget, seed)
        }

        val fallbackCollectionPool = allCouplets.filter {
            it.collection in activeCollections && it.id !in usedCoupletIds
        }
        if (fallbackCollectionPool.isNotEmpty()) {
            return pickDeterministic(fallbackCollectionPool, seed)
        }

        val anyInCollection = allCouplets.filter { it.collection in activeCollections }
        if (anyInCollection.isNotEmpty()) {
            return pickDeterministic(anyInCollection, seed)
        }

        return pickDeterministic(allCouplets, seed)
    }

    private fun pickDeterministic(pool: List<PoetryCoupletEntry>, seed: Long): PoetryCoupletEntry {
        val index = (((seed ushr 1) % pool.size.toLong()).toInt()).coerceIn(0, pool.lastIndex)
        return pool[index]
    }
}
