package com.example.game.pantomime

import androidx.annotation.DrawableRes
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
import com.example.core.gameapi.SettingOptionFa
import com.example.game.core.EngineBackedGamePlugin
import com.example.game.core.GameCommandCodec
import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.GamePluginDescriptor
import com.example.game.core.GameSessionStateMachine
import com.example.game.core.HiddenStateSealerHook
import com.example.game.core.OpenInformationNoOpSealerHook
import com.example.game.core.toPluginDescriptor

/**
 * پلاگین بازی دورهمی «پانتومیم» (آماده برای ثبت در `DefaultGameRegistry` در فاز ۴۰B).
 */
class PantomimeGamePlugin(
    @DrawableRes cardImageRes: Int = R.drawable.bg_card_pantomime
) : EngineBackedGamePlugin<PantomimeState, PantomimeCommand> {

    override val metadata: GameMetadata = GameMetadata(
        id = PantomimeConstants.GAME_ID,
        contractVersion = GameConstants.CORE_PLUGIN_CONTRACT_VERSION,
        configSchemaVersion = 1,
        stateSchemaVersion = 1,
        titleFa = "پانتومیم",
        shortDescriptionFa = "نبرد پرخنده تیمی اجرای بی‌کلام واژگان و ضرب‌المثل‌های فارسی در ۸ دسته، ۳ سطح امتیازی و تایمر هوشمند برای ۴ تا ۱۲ نفر.",
        category = GameCategory.PARTY_ACTION,
        cardImageRes = cardImageRes,
        playerLimit = PlayerLimitSpec(
            minPlayers = PantomimeConstants.MIN_PLAYERS,
            maxPlayers = PantomimeConstants.MAX_PLAYERS,
            modeRestrictionsFa = "قابل اجرا با ۲ تا ۴ تیم متوازن (حداقل ۲ بازیکن در هر تیم)."
        ),
        guide = GameGuideFa(
            summaryFa = "در هر نوبت یک بازیکن از تیم فعال، دسته و سطح سختی (۱، ۲ یا ۳ امتیاز) را انتخاب کرده و واژه مخفی را بدون صحبت‌کردن با حرکات بدن و چهره اجرا می‌کند تا هم‌تیمی‌هایش پیش از اتمام زمان آن را حدس بزنند.",
            objectiveFa = "کسب بیشترین امتیاز تیمی در پایان دورهای تعیین‌شده از طریق اجرای سریع و دقیق واژگان ساده، متوسط و سخت.",
            basicRulesFa = listOf(
                "هر واژه بر اساس سختی ۱ امتیاز (ساده)، ۲ امتیاز (متوسط) یا ۳ امتیاز (سخت) دارد.",
                "اجراکننده پیش از شروع تایمر می‌تواند در صورت فعال‌بودن قانون، یک بار واژه را تعویض کند.",
                "در زمان اجرا، صحبت‌کردن یا نوشتن خطا محسوب می‌شود و پرشدن سقف خطا نوبت را می‌سوزاند.",
                "با اتمام دورهای همه تیم‌ها، تیم با بیشترین امتیاز برنده و بهترین اجراکننده (MVP) معرفی می‌شود."
            ),
            howPlayersParticipateFa = "بازیکنان به ۲ تا ۴ تیم تقسیم می‌شوند و اعضای هر تیم به‌نوبت و عادلانه نقش اجراکننده را بر عهده می‌گیرند.",
            winConditionFa = "کسب بالاترین امتیاز کل تیمی پس از اتمام تمام دورهای مسابقه؛ در صورت برابری، تساوی ثبت می‌شود.",
            playerCountExplanationFa = "مناسب برای جمع‌های ۴ تا ۱۲ نفره با تیم‌بندی خودکار یا دستی ۲ تا ۴ تیم."
        ),
        settingSpecs = listOf(
            GameSettingSpec(
                key = PantomimeConstants.KEY_ROUNDS_PER_TEAM,
                titleFa = "تعداد دور هر تیم",
                whatItDoesFa = "مشخص می‌کند هر تیم چند بار نوبت اجرا داشته باشد.",
                gameplayEffectFa = "دورهای بیشتر بازی را طولانی‌تر و رقابتی‌تر می‌کند.",
                recommendedValueFa = "۳ دور",
                constraintsFa = "۲ تا ۵ دور.",
                controlType = SettingControlType.Stepper(
                    min = PantomimeConstants.MIN_ROUNDS_PER_TEAM,
                    max = PantomimeConstants.MAX_ROUNDS_PER_TEAM,
                    step = 1,
                    unitFa = "دور"
                )
            ),
            GameSettingSpec(
                key = PantomimeConstants.KEY_TURN_DURATION_SEC,
                titleFa = "زمان پایه هر نوبت",
                whatItDoesFa = "مدت زمان پیش‌فرض اجرای واژه را تعیین می‌کند (یا در حالت مقیاس‌بندی‌شده: ۶۰/۹۰/۱۲۰ ثانیه).",
                gameplayEffectFa = "زمان کمتر هیجان و ریتم بازی را بالاتر می‌برد.",
                recommendedValueFa = "۹۰ ثانیه",
                constraintsFa = "۴۵ تا ۱۸۰ ثانیه.",
                controlType = SettingControlType.SingleChoice(
                    options = listOf(
                        SettingOptionFa("60", "۶۰ ثانیه (سریع)"),
                        SettingOptionFa("90", "۹۰ ثانیه (استاندارد)"),
                        SettingOptionFa("120", "۱۲۰ ثانیه (آرام)")
                    )
                )
            ),
            GameSettingSpec(
                key = PantomimeConstants.KEY_SCALE_TIMER_BY_DIFFICULTY,
                titleFa = "تنظیم خودکار زمان بر اساس سختی",
                whatItDoesFa = "برای کلمات ساده ۶۰ ثانیه، متوسط ۹۰ ثانیه و سخت ۱۲۰ ثانیه در نظر می‌گیرد.",
                gameplayEffectFa = "تعادل منصفانه‌تری بین کلمات ۱، ۲ و ۳ امتیازی ایجاد می‌کند.",
                recommendedValueFa = "روشن",
                constraintsFa = "روشن یا خاموش.",
                controlType = SettingControlType.Toggle(onLabelFa = "روشن", offLabelFa = "خاموش")
            ),
            GameSettingSpec(
                key = PantomimeConstants.KEY_MAX_FOULS_PER_TURN,
                titleFa = "سقف خطای هر نوبت",
                whatItDoesFa = "حداکثر تعداد خطای مجاز پیش از سوختن نوبت را تعیین می‌کند.",
                gameplayEffectFa = "با رسیدن به این عدد نوبت بلافاصله تمام می‌شود.",
                recommendedValueFa = "۳ خطا",
                constraintsFa = "۱ تا ۵ خطا.",
                controlType = SettingControlType.Stepper(
                    min = PantomimeConstants.MIN_MAX_FOULS_PER_TURN,
                    max = PantomimeConstants.MAX_MAX_FOULS_PER_TURN,
                    step = 1,
                    unitFa = "خطا"
                )
            ),
            GameSettingSpec(
                key = PantomimeConstants.KEY_ALLOW_ONE_WORD_SWAP,
                titleFa = "تعویض یک‌باره واژه",
                whatItDoesFa = "به اجراکننده اجازه می‌دهد پیش از شروع تایمر یک بار واژه خود را عوض کند.",
                gameplayEffectFa = "شانس افتادن روی واژه ناآشنا را کاهش می‌دهد.",
                recommendedValueFa = "روشن",
                constraintsFa = "حداکثر ۱ بار در هر نوبت.",
                controlType = SettingControlType.Toggle(onLabelFa = "روشن", offLabelFa = "خاموش")
            )
        ),
        capabilities = setOf(
            PluginCapability.TEAMS,
            PluginCapability.TIMED_PHASES,
            PluginCapability.HIDDEN_INFORMATION
        ),
        releaseStatus = PluginReleaseStatus.PRODUCTION_READY
    )

    override val uiSlotDescriptor: GameUiSlotDescriptor = GameUiSlotDescriptor(
        hasRulesOverview = true,
        hasCustomSetupPanel = true,
        supportsLocalPrivateDrafts = false
    )

    override val descriptor: GamePluginDescriptor = metadata.toPluginDescriptor(
        titleEn = "Pantomime",
        descriptionEn = "4-12 player Iranian party charades across 2-4 balanced teams with 240+ Persian words, 8 categories, 3 scoring tiers, logical timers, fouls, and one-time word swap.",
        commandSchemaVersion = PantomimeBinaryCodec.schemaVersion,
        requiresPrivateSealing = false
    )

    override val commandCodec: GameCommandCodec<PantomimeCommand> = PantomimeBinaryCodec

    override val hiddenStateSealerHook: HiddenStateSealerHook = OpenInformationNoOpSealerHook

    override fun defaultConfig(): Map<String, String> = PantomimeRulesConfig().toRawConfigMap()

    override fun validateConfig(
        config: Map<String, String>,
        playerCount: Int
    ): ConfigValidationResult {
        val parsed = PantomimeRulesConfig.fromRawConfigMap(config).getOrElse {
            return ConfigValidationResult.Invalid(listOf("تنظیمات بازی «پانتومیم» قالب معتبر ندارند."))
        }
        return parsed.validate(playerCount)
    }

    override fun createSessionStateMachine(
        rawConfig: Map<String, String>,
        participants: List<GameParticipantSnapshot>,
        matchSeed: ByteArray
    ): GameSessionStateMachine<PantomimeState, PantomimeCommand> {
        val parsed = PantomimeRulesConfig.fromRawConfigMap(rawConfig).getOrElse { PantomimeRulesConfig() }
        val safeConfig = parsed.copy(
            roundsPerTeam = parsed.roundsPerTeam.coerceIn(
                PantomimeConstants.MIN_ROUNDS_PER_TEAM,
                PantomimeConstants.MAX_ROUNDS_PER_TEAM
            ),
            turnDurationSec = parsed.turnDurationSec.coerceIn(
                PantomimeConstants.MIN_TURN_DURATION_SEC,
                PantomimeConstants.MAX_TURN_DURATION_SEC
            ),
            maxFoulsPerTurn = parsed.maxFoulsPerTurn.coerceIn(
                PantomimeConstants.MIN_MAX_FOULS_PER_TURN,
                PantomimeConstants.MAX_MAX_FOULS_PER_TURN
            ),
            teamCount = parsed.teamCount.coerceIn(
                PantomimeConstants.MIN_TEAMS,
                PantomimeConstants.MAX_TEAMS
            ),
            enabledCategories = parsed.enabledCategories.ifEmpty { PantomimeCategory.entries.toSet() }
        )
        return PantomimeStateMachine(
            config = safeConfig,
            initialParticipants = participants,
            matchSeed = matchSeed
        )
    }
}
