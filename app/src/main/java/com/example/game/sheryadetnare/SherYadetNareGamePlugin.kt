package com.example.game.sheryadetnare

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
 * پلاگین بازی دورهمی و ادبی «شعر یادت نره» (آماده برای ثبت در `DefaultGameRegistry` در فاز ۴۳B).
 */
class SherYadetNareGamePlugin(
    @DrawableRes cardImageRes: Int = R.drawable.bg_card_sher_yadet_nare
) : EngineBackedGamePlugin<SherYadetNareState, SherYadetNareCommand> {

    override val metadata: GameMetadata = GameMetadata(
        id = SherYadetNareConstants.GAME_ID,
        contractVersion = GameConstants.CORE_PLUGIN_CONTRACT_VERSION,
        configSchemaVersion = 1,
        stateSchemaVersion = 1,
        titleFa = "شعر یادت نره",
        shortDescriptionFa = "مسابقه یادآوری ابیات کلاسیک ادب فارسی در دو حالت ۴گزینه‌ای رقابتی و خواندن شفاهی دورهمی با ۱۵۰ بیت اصیل از حافظ، سعدی، مولوی، فردوسی و دیگر بزرگان.",
        category = GameCategory.WORD,
        cardImageRes = cardImageRes,
        playerLimit = PlayerLimitSpec(
            minPlayers = SherYadetNareConstants.MIN_PLAYERS,
            maxPlayers = SherYadetNareConstants.MAX_PLAYERS,
            modeRestrictionsFa = "قابل اجرا برای ۲ تا ۱۰ بازیکن در دو حالت ۴گزینه‌ای و دورهمی شفاهی."
        ),
        guide = GameGuideFa(
            summaryFa = "در هر نوبت یک بیت کلاسیک فارسی با یک جای خالی نمایش داده می‌شود. بازیکن فعال باید در مهلت تعیین‌شده عبارت جاافتاده را از میان ۴ گزینه بیابد یا در حالت شفاهی ادامه بیت را برای جمع بخواند.",
            objectiveFa = "کسب بیشترین امتیاز از طریق یادآوری درست ابیات، حفظ زنجیره پاسخ‌های صحیح و استفاده هوشمندانه از راهنما.",
            basicRulesFa = listOf(
                "هر بیت بر اساس سطح دشواری ۱۰ امتیاز (آشنا)، ۲۰ امتیاز (متوسط) یا ۳۰ امتیاز (چالشی) دارد.",
                "در دور نخست ابیات آشنا، در دور دوم ابیات متوسط و از دور سوم به بعد ابیات چالشی مطرح می‌شوند.",
                "استفاده از راهنما در حالت ۴گزینه‌ای ۲ گزینه نادرست را حذف می‌کند و در حالت شفاهی سرنخ ادبی و حرف نخست را نشان می‌دهد (با دریافت ۷۰٪ امتیاز بیت).",
                "از دومین پاسخ درست پیاپی به بعد، هر پاسخ درست ۵ امتیاز پاداش زنجیره می‌گیرد."
            ),
            howPlayersParticipateFa = "بازیکنان به‌نوبت روی صحنه می‌آیند؛ در حالت رقابتی با انتخاب گزینه و در حالت شفاهی با خواندن ادامه بیت و داوری جمع بازی پیش می‌رود.",
            winConditionFa = "بالاترین امتیاز کل پس از اتمام تمام دورها برنده است؛ در صورت برابری امتیاز، رتبه مشترک ثبت می‌شود.",
            playerCountExplanationFa = "مناسب برای ۲ تا ۱۰ بازیکن در دورهمی‌ها، شب‌نشینی‌ها و رقابت با ربات."
        ),
        settingSpecs = listOf(
            GameSettingSpec(
                key = SherYadetNareConstants.KEY_MODE,
                titleFa = "حالت بازی",
                whatItDoesFa = "شیوه پاسخ‌گویی به ابیات جاافتاده را مشخص می‌کند.",
                gameplayEffectFa = "حالت ۴گزینه‌ای رقابتی و دقیق است و حالت شفاهی برای جمع‌های پرهیجان مناسب‌تر است.",
                recommendedValueFa = "۴گزینه‌ای رقابتی",
                constraintsFa = "انتخاب یکی از دو حالت.",
                controlType = SettingControlType.SingleChoice(
                    options = listOf(
                        SettingOptionFa(
                            SherYadetNareMode.MISSING_WORD_CHOICE.wireCode,
                            SherYadetNareMode.MISSING_WORD_CHOICE.labelFa
                        ),
                        SettingOptionFa(
                            SherYadetNareMode.PARTY_RECITE.wireCode,
                            SherYadetNareMode.PARTY_RECITE.labelFa
                        )
                    )
                )
            ),
            GameSettingSpec(
                key = SherYadetNareConstants.KEY_ROUNDS_PER_PLAYER,
                titleFa = "تعداد دور هر بازیکن",
                whatItDoesFa = "تعیین می‌کند هر بازیکن چند بار نوبت پاسخ‌گویی داشته باشد.",
                gameplayEffectFa = "دورهای بیشتر ابیات ادبی و چالشی بیشتری وارد بازی می‌کند.",
                recommendedValueFa = "۳ دور",
                constraintsFa = "۲ تا ۵ دور.",
                controlType = SettingControlType.Stepper(
                    min = SherYadetNareConstants.MIN_ROUNDS_PER_PLAYER,
                    max = SherYadetNareConstants.MAX_ROUNDS_PER_PLAYER,
                    step = 1,
                    unitFa = "دور"
                )
            ),
            GameSettingSpec(
                key = SherYadetNareConstants.KEY_TURN_DURATION_SEC,
                titleFa = "مهلت هر نوبت",
                whatItDoesFa = "زمان مجاز برای یادآوری و پاسخ‌گویی به هر بیت را تعیین می‌کند.",
                gameplayEffectFa = "زمان کوتاه‌تر ریتم مسابقه را تندتر و هیجان‌انگیزتر می‌کند.",
                recommendedValueFa = "۳۰ ثانیه",
                constraintsFa = "۱۵ تا ۹۰ ثانیه.",
                controlType = SettingControlType.SingleChoice(
                    options = listOf(
                        SettingOptionFa("20", "۲۰ ثانیه (سریع)"),
                        SettingOptionFa("30", "۳۰ ثانیه (استاندارد)"),
                        SettingOptionFa("45", "۴۵ ثانیه (دورهمی)"),
                        SettingOptionFa("60", "۶۰ ثانیه (آرام)")
                    )
                )
            ),
            GameSettingSpec(
                key = SherYadetNareConstants.KEY_HINTS_PER_PLAYER,
                titleFa = "تعداد راهنما برای هر بازیکن",
                whatItDoesFa = "سقف استفاده از راهنمای ۵۰/۵۰ یا سرنخ ادبی را در کل مسابقه مشخص می‌کند.",
                gameplayEffectFa = "استفاده از راهنما امتیاز بیت را به ۷۰٪ کاهش می‌دهد.",
                recommendedValueFa = "۲ راهنما",
                constraintsFa = "۰ تا ۳ راهنما.",
                controlType = SettingControlType.Stepper(
                    min = SherYadetNareConstants.MIN_HINTS_PER_PLAYER,
                    max = SherYadetNareConstants.MAX_HINTS_PER_PLAYER,
                    step = 1,
                    unitFa = "راهنما"
                )
            )
        ),
        capabilities = setOf(PluginCapability.TIMED_PHASES),
        releaseStatus = PluginReleaseStatus.PRODUCTION_READY
    )

    override val uiSlotDescriptor: GameUiSlotDescriptor = GameUiSlotDescriptor(
        hasRulesOverview = true,
        hasCustomSetupPanel = true,
        supportsLocalPrivateDrafts = false
    )

    override val descriptor: GamePluginDescriptor = metadata.toPluginDescriptor(
        titleEn = "Sher Yadet Nare",
        descriptionEn = "2-10 player Iranian classical Persian poetry recall party game with 150 verified public-domain couplets across 5 collections, 4-choice and party-recite modes, hints, streaks, and deterministic binary codec.",
        commandSchemaVersion = SherYadetNareBinaryCodec.schemaVersion,
        requiresPrivateSealing = false
    )

    override val commandCodec: GameCommandCodec<SherYadetNareCommand> = SherYadetNareBinaryCodec

    override val hiddenStateSealerHook: HiddenStateSealerHook = OpenInformationNoOpSealerHook

    override fun defaultConfig(): Map<String, String> = SherYadetNareRulesConfig().toRawConfigMap()

    override fun validateConfig(
        config: Map<String, String>,
        playerCount: Int
    ): ConfigValidationResult {
        val parsed = SherYadetNareRulesConfig.fromRawConfigMap(config).getOrElse {
            return ConfigValidationResult.Invalid(listOf("تنظیمات بازی «شعر یادت نره» قالب معتبر ندارند."))
        }
        return parsed.validate(playerCount)
    }

    override fun createSessionStateMachine(
        rawConfig: Map<String, String>,
        participants: List<GameParticipantSnapshot>,
        matchSeed: ByteArray
    ): GameSessionStateMachine<SherYadetNareState, SherYadetNareCommand> {
        val parsed = SherYadetNareRulesConfig.fromRawConfigMap(rawConfig).getOrElse {
            SherYadetNareRulesConfig()
        }
        return SherYadetNareStateMachine(
            config = parsed,
            initialParticipants = participants,
            matchSeed = matchSeed
        )
    }
}
