package com.example.game.mafia

import com.example.R
import com.example.core.gameapi.ConfigValidationResult
import com.example.core.gameapi.GameCategory
import com.example.core.gameapi.GameConstants
import com.example.core.gameapi.GameGuideFa
import com.example.core.gameapi.GameMetadata
import com.example.core.gameapi.GameSettingSpec
import com.example.core.gameapi.GameUiSlotDescriptor
import com.example.core.gameapi.PlayerLimitSpec
import com.example.core.gameapi.PluginCapability
import com.example.core.gameapi.PluginReleaseStatus
import com.example.core.gameapi.SettingControlType
import com.example.game.core.EngineBackedGamePlugin
import com.example.game.core.GameCommandCodec
import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.GamePluginDescriptor
import com.example.game.core.GameSessionStateMachine
import com.example.game.core.HiddenStateSealerHook
import com.example.game.core.HpkeHiddenStateSealerHook
import com.example.game.core.toPluginDescriptor

/**
 * دوازدهمین پلاگین بازی واقعی «جمع‌بازی»: بازی استنتاج اجتماعی و نقش مخفی «مافیا» (بدون راوی)
 * با مهروموم‌سازی HPKE برای کارت‌های نقش، بسته‌های یکنواخت عمل شب و گزارش استعلام کارآگاه،
 * همراه با راستی‌آزمایی قطعی SHA-256 در پایان بازی.
 */
class MafiaGamePlugin : EngineBackedGamePlugin<MafiaMatchState, MafiaCommand> {

    override val metadata: GameMetadata = GameMetadata(
        id = MafiaConstants.GAME_ID,
        contractVersion = GameConstants.CORE_PLUGIN_CONTRACT_VERSION,
        configSchemaVersion = 1,
        stateSchemaVersion = 1,
        titleFa = "مافیا",
        shortDescriptionFa = "بازی استنتاج اجتماعی و نقش مخفی بدون راوی با پدرخوانده، دکتر، کارآگاه و تک‌تیرانداز، رمزنگاری کامل HPKE و داوری خودکار.",
        category = GameCategory.HIDDEN_ROLE,
        cardImageRes = R.drawable.img_mafia_game_1797855532510,
        playerLimit = PlayerLimitSpec(
            minPlayers = MafiaConstants.MIN_PLAYERS,
            maxPlayers = MafiaConstants.MAX_PLAYERS,
            modeRestrictionsFa = "قابل اجرا برای ۵ تا ۱۲ بازیکن فعال؛ نقش تک‌تیرانداز به‌طور پیش‌فرض برای ۷ نفر به بالا اضافه می‌شود."
        ),
        guide = GameGuideFa(
            summaryFa = "نسخه کاملاً بدون راوی بازی مافیا روی شبکه محلی: نقش‌ها، عملیات شب و استعلام کارآگاه با رمزنگاری HPKE جابه‌جا می‌شوند تا هیچ بازیکنی حتی از ترافیک شبکه اطلاعاتی نگیرد.",
            objectiveFa = "شهروندان باید تمام اعضای مافیا را حذف کنند و تیم مافیا باید تعداد خود را با شهروندان برابر یا بیشتر کند.",
            basicRulesFa = listOf(
                "هر بازیکن یک کارت نقش مهروموم‌شده با HPKE دریافت می‌کند؛ تنها اعضای مافیا فهرست هم‌تیمی‌های خود را می‌بینند.",
                "در روز، پس از گفتگو و رأی‌گیری، مظنون برتر (در صورت فعال بودن دفاعیه) دفاع می‌کند و با رأی حذف اکثریت از بازی خارج می‌شود.",
                "در شب، همه بازیکنان زنده (حتی شهروند ساده با بسته خواب) یک بسته یکنواخت رمزنگاری‌شده به پخش‌کننده می‌فرستند تا نقش‌ها لو نروند.",
                "پدرخوانده در استعلام کارآگاه منفی نشان داده می‌شود و در تساوی رأی شب مافیا تصمیم نهایی را می‌گیرد.",
                "تک‌تیرانداز (۷+ نفر) یک تیر شبانه دارد؛ شلیک به مافیا او را حذف می‌کند و شلیک به شهروند باعث حذف خود تک‌تیرانداز می‌شود."
            ),
            howPlayersParticipateFa = "در روز با رأی علنی، دفاعیه و رأی حذف مشارکت می‌کنید و در شب همه بازیکنان هم‌زمان بسته اقدام رمزنگاری‌شده خود را می‌فرستند.",
            winConditionFa = "شهروندان با حذف آخرین مافیا می‌برند و مافیا زمانی پیروز می‌شود که تعداد مافیاهای زنده برابر یا بیشتر از شهروندان زنده شود.",
            playerCountExplanationFa = "حداقل ۵ و حداکثر ۱۲ بازیکن فعال (پیشنهاد ایده‌آل: ۷ تا ۱۰ نفر با حضور تک‌تیرانداز)."
        ),
        settingSpecs = listOf(
            GameSettingSpec(
                key = MafiaConstants.KEY_DAY_DISCUSSION_SEC,
                titleFa = "مدت گفتگوی روز",
                whatItDoesFa = "زمان آزاد بحث و استنتاج در هر روز بازی را تعیین می‌کند.",
                gameplayEffectFa = "با پایان زمان (یا اکثریت رأی رد گفتگو) بازی به فاز رأی‌گیری روز می‌رود.",
                recommendedValueFa = "۱۲۰ ثانیه",
                constraintsFa = "از ۳۰ تا ۳۰۰ ثانیه.",
                controlType = SettingControlType.Stepper(
                    min = MafiaConstants.MIN_DAY_DISCUSSION_SEC,
                    max = MafiaConstants.MAX_DAY_DISCUSSION_SEC,
                    step = 15,
                    unitFa = "ثانیه"
                )
            ),
            GameSettingSpec(
                key = MafiaConstants.KEY_DAY_VOTING_SEC,
                titleFa = "مدت رأی‌گیری روز",
                whatItDoesFa = "مهلت ثبت رأی نامزدی و رأی حذف در هر روز را مشخص می‌کند.",
                gameplayEffectFa = "با اتمام مهلت، آرای ثبت‌شده به‌طور قطعی جمع‌بندی می‌شوند.",
                recommendedValueFa = "۳۰ ثانیه",
                constraintsFa = "از ۱۵ تا ۹۰ ثانیه.",
                controlType = SettingControlType.Stepper(
                    min = MafiaConstants.MIN_DAY_VOTING_SEC,
                    max = MafiaConstants.MAX_DAY_VOTING_SEC,
                    step = 5,
                    unitFa = "ثانیه"
                )
            ),
            GameSettingSpec(
                key = MafiaConstants.KEY_DEFENSE_SEC,
                titleFa = "مدت دفاعیه",
                whatItDoesFa = "مهلت صحبت متهم پیش از رأی‌گیری نهایی حذف را تعیین می‌کند.",
                gameplayEffectFa = "فرصت متقاعدسازی سایر بازیکنان پیش از حذف.",
                recommendedValueFa = "۴۵ ثانیه",
                constraintsFa = "از ۱۵ تا ۱۲۰ ثانیه.",
                controlType = SettingControlType.Stepper(
                    min = MafiaConstants.MIN_DEFENSE_SEC,
                    max = MafiaConstants.MAX_DEFENSE_SEC,
                    step = 5,
                    unitFa = "ثانیه"
                )
            ),
            GameSettingSpec(
                key = MafiaConstants.KEY_NIGHT_ACTIONS_SEC,
                titleFa = "مدت فاز شب",
                whatItDoesFa = "مهلت ارسال بسته‌های یکنواخت عمل شب توسط تمام بازیکنان زنده را تعیین می‌کند.",
                gameplayEffectFa = "پس از دریافت همه بسته‌ها یا پایان زمان، شب به‌صورت خودکار حل می‌شود.",
                recommendedValueFa = "۳۵ ثانیه",
                constraintsFa = "از ۱۵ تا ۹۰ ثانیه.",
                controlType = SettingControlType.Stepper(
                    min = MafiaConstants.MIN_NIGHT_ACTIONS_SEC,
                    max = MafiaConstants.MAX_NIGHT_ACTIONS_SEC,
                    step = 5,
                    unitFa = "ثانیه"
                )
            ),
            GameSettingSpec(
                key = MafiaConstants.KEY_ENABLE_DEFENSE_PHASE,
                titleFa = "فعال بودن فاز دفاعیه",
                whatItDoesFa = "مشخص می‌کند مظنون برتر پیش از رأی حذف، فرصت دفاعیه داشته باشد یا خیر.",
                gameplayEffectFa = "خاموش‌کردن آن سرعت بازی را بیشتر می‌کند.",
                recommendedValueFa = "روشن",
                constraintsFa = "قابل تغییر پیش از شروع بازی.",
                controlType = SettingControlType.Toggle(onLabelFa = "روشن", offLabelFa = "خاموش")
            ),
            GameSettingSpec(
                key = MafiaConstants.KEY_ENABLE_SNIPER,
                titleFa = "نقش تک‌تیرانداز (۷+ نفر)",
                whatItDoesFa = "در بازی‌های ۷ نفر به بالا یک تک‌تیرانداز با یک تیر شبانه اضافه می‌کند.",
                gameplayEffectFa = "هیجان و ریسک شب‌های بازی را افزایش می‌دهد.",
                recommendedValueFa = "روشن",
                constraintsFa = "موثر در بازی‌های ۷ تا ۱۲ نفره.",
                controlType = SettingControlType.Toggle(onLabelFa = "روشن", offLabelFa = "خاموش")
            ),
            GameSettingSpec(
                key = MafiaConstants.KEY_DOCTOR_MAX_SELF_SAVES,
                titleFa = "سقف خودنجاتی دکتر",
                whatItDoesFa = "حداکثر دفعاتی که دکتر می‌تواند خودش را در شب نجات دهد.",
                gameplayEffectFa = "تعادل میان ماندگاری دکتر و قدرت مافیا را تنظیم می‌کند.",
                recommendedValueFa = "۱ بار",
                constraintsFa = "از ۰ تا ۳ بار.",
                controlType = SettingControlType.Stepper(
                    min = MafiaConstants.MIN_DOCTOR_SELF_SAVES,
                    max = MafiaConstants.MAX_DOCTOR_SELF_SAVES,
                    step = 1,
                    unitFa = "بار"
                )
            ),
            GameSettingSpec(
                key = MafiaConstants.KEY_REVEAL_ELIMINATED_ROLE,
                titleFa = "افشای نقش بازیکن حذف‌شده",
                whatItDoesFa = "تعیین می‌کند پس از حذف در روز یا شب، نقش بازیکن حذف‌شده اعلام شود یا مخفی بماند.",
                gameplayEffectFa = "مخفی ماندن نقش‌ها بازی را استنتاجی‌تر و سخت‌تر می‌کند.",
                recommendedValueFa = "روشن",
                constraintsFa = "قابل تغییر پیش از شروع بازی.",
                controlType = SettingControlType.Toggle(onLabelFa = "روشن", offLabelFa = "خاموش")
            )
        ),
        capabilities = setOf(
            PluginCapability.HIDDEN_INFORMATION,
            PluginCapability.TIMED_PHASES
        ),
        releaseStatus = PluginReleaseStatus.PRODUCTION_READY
    )

    override val uiSlotDescriptor: GameUiSlotDescriptor = GameUiSlotDescriptor(
        hasRulesOverview = true,
        hasCustomSetupPanel = false,
        supportsLocalPrivateDrafts = false
    )

    override val descriptor: GamePluginDescriptor = metadata.toPluginDescriptor(
        titleEn = "Mafia",
        descriptionEn = "Narrator-free hidden-role social deduction game with Godfather, Mafia, Doctor, Detective, and optional Sniper, backed by HPKE sealed role cards, uniform night action packets, and SHA-256 reveal commitments.",
        commandSchemaVersion = MafiaBinaryCodec.schemaVersion,
        requiresPrivateSealing = true
    )

    override val commandCodec: GameCommandCodec<MafiaCommand> = MafiaBinaryCodec

    override val hiddenStateSealerHook: HiddenStateSealerHook = HpkeHiddenStateSealerHook()

    override fun defaultConfig(): Map<String, String> = MafiaConfig().toRawConfigMap()

    override fun validateConfig(
        config: Map<String, String>,
        playerCount: Int
    ): ConfigValidationResult {
        val parsed = MafiaConfig.fromRawConfigMap(config).getOrElse {
            return ConfigValidationResult.Invalid(
                listOf("مقادیر تنظیمات بازی «مافیا» قالب معتبر ندارند.")
            )
        }
        return parsed.validate(playerCount)
    }

    override fun createSessionStateMachine(
        rawConfig: Map<String, String>,
        participants: List<GameParticipantSnapshot>,
        matchSeed: ByteArray
    ): GameSessionStateMachine<MafiaMatchState, MafiaCommand> {
        val parsed = MafiaConfig.fromRawConfigMap(rawConfig).getOrElse { MafiaConfig() }
        val safeConfig = parsed.copy(
            dayDiscussionSeconds = parsed.dayDiscussionSeconds.coerceIn(
                MafiaConstants.MIN_DAY_DISCUSSION_SEC,
                MafiaConstants.MAX_DAY_DISCUSSION_SEC
            ),
            dayVotingSeconds = parsed.dayVotingSeconds.coerceIn(
                MafiaConstants.MIN_DAY_VOTING_SEC,
                MafiaConstants.MAX_DAY_VOTING_SEC
            ),
            defenseSeconds = parsed.defenseSeconds.coerceIn(
                MafiaConstants.MIN_DEFENSE_SEC,
                MafiaConstants.MAX_DEFENSE_SEC
            ),
            nightActionsSeconds = parsed.nightActionsSeconds.coerceIn(
                MafiaConstants.MIN_NIGHT_ACTIONS_SEC,
                MafiaConstants.MAX_NIGHT_ACTIONS_SEC
            ),
            doctorMaxSelfSaves = parsed.doctorMaxSelfSaves.coerceIn(
                MafiaConstants.MIN_DOCTOR_SELF_SAVES,
                MafiaConstants.MAX_DOCTOR_SELF_SAVES
            )
        )
        return MafiaStateMachine(
            config = safeConfig,
            initialParticipants = participants,
            matchSeed = matchSeed
        )
    }
}
