package com.example.game.tajershahr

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
 * پلاگین بازی صفحه‌ای اقتصادی «تاجرشهر» (مونوپولی ایرانی ۲۴‌خانه‌ای — ثبت در کاتالوگ در فاز ۴۴B).
 */
class TajerShahrGamePlugin(
    @DrawableRes cardImageRes: Int = R.drawable.bg_card_tajer_shahr
) : EngineBackedGamePlugin<TajerShahrState, TajerShahrCommand> {

    override val metadata: GameMetadata = GameMetadata(
        id = TajerShahrConstants.GAME_ID,
        contractVersion = GameConstants.CORE_PLUGIN_CONTRACT_VERSION,
        configSchemaVersion = 1,
        stateSchemaVersion = 1,
        titleFa = "تاجرشهر",
        shortDescriptionFa = "بازی صفحه‌ای اقتصادی و دورهمی ۲ تا ۶ نفره با ۲۴ خانه و ۱۶ شهر اصیل ایران، ساخت خانه و کاروانسرا، کارت‌های شانس و خزانه بازار، رهن و مدیریت سرمایه.",
        category = GameCategory.STRATEGY,
        cardImageRes = cardImageRes,
        playerLimit = PlayerLimitSpec(
            minPlayers = TajerShahrConstants.MIN_PLAYERS,
            maxPlayers = TajerShahrConstants.MAX_PLAYERS,
            modeRestrictionsFa = "قابل اجرا برای ۲ تا ۶ بازیکن."
        ),
        guide = GameGuideFa(
            summaryFa = "تاس بریزید، شهرهای ایران را خریداری کنید، هر دو شهر یک گروه رنگی را به انحصار درآورید، خانه و کاروانسرا بسازید و با مدیریت رهن و اجاره از رقبا پیشی بگیرید.",
            objectiveFa = "باقی ماندن به‌عنوان آخرین تاجر یا کسب بیشترین دارایی خالص در پایان سقف دورهای بازی.",
            basicRulesFa = listOf(
                "صفحه شامل ۲۴ خانه متقارن (۴ گوشه، ۴ خانه ویژه میانی و ۸ جفت شهر ایرانی هم‌رنگ) است.",
                "با در اختیار داشتن هر دو شهر یک گروه رنگی، اجاره پایه ۲ برابر می‌شود و می‌توانید به‌صورت متوازن خانه و کاروانسرا بسازید.",
                "جفت‌آوردن یک تاس جایزه می‌دهد اما ۳ جفت پیاپی بازیکن را مستقیم به زندان می‌فرستد.",
                "در صورت کمبود نقدینگی باید از طریق فروش ساختمان یا رهن املاک بدهی را تسویه کنید یا اعلام ورشکستگی نمایید."
            ),
            howPlayersParticipateFa = "در هر نوبت بازیکن فعال تاس می‌ریزد، درباره خرید شهرهای آزاد تصمیم می‌گیرد، مدیریت ساختمان/رهن را انجام می‌دهد و نوبت را تحویل می‌دهد.",
            winConditionFa = "آخرین تاجر باقی‌مانده یا دارنده بالاترین دارایی خالص در پایان دور نهایی برنده است (رتبه‌بندی مشترک ۱، ۱، ۳ در تساوی).",
            playerCountExplanationFa = "مناسب برای ۲ تا ۶ بازیکن در دورهمی‌ها، Pass-and-Play و رقابت با ربات‌های هوشمند."
        ),
        settingSpecs = listOf(
            GameSettingSpec(
                key = TajerShahrConstants.KEY_STARTING_CASH,
                titleFa = "سرمایه اولیه",
                whatItDoesFa = "مقدار سکه اولیه هر بازیکن در شروع مسابقه را تعیین می‌کند.",
                gameplayEffectFa = "سرمایه بالاتر خریدهای اولیه را سریع‌تر و بازی را رقابتی‌تر می‌کند.",
                recommendedValueFa = "۱٬۵۰۰ سکه",
                constraintsFa = "۵۰۰ تا ۵٬۰۰۰ سکه.",
                controlType = SettingControlType.SingleChoice(
                    options = listOf(
                        SettingOptionFa("1000", "۱٬۰۰۰ سکه (تند و پرریسک)"),
                        SettingOptionFa("1500", "۱٬۵۰۰ سکه (استاندارد)"),
                        SettingOptionFa("2000", "۲٬۰۰۰ سکه (مرفه‌تر)")
                    )
                )
            ),
            GameSettingSpec(
                key = TajerShahrConstants.KEY_MAX_ROUNDS,
                titleFa = "سقف دورهای بازی",
                whatItDoesFa = "تعیین می‌کند بازی پس از چند دور کامل پایان یابد یا تا ورشکستگی بقیه ادامه پیدا کند.",
                gameplayEffectFa = "سقف دور برای دورهمی‌های سریع عالی است و حالت نامحدود کلاسیک‌تر است.",
                recommendedValueFa = "۱۵ دور",
                constraintsFa = "۰ (نامحدود) یا ۶ تا ۴۰ دور.",
                controlType = SettingControlType.SingleChoice(
                    options = listOf(
                        SettingOptionFa("10", "۱۰ دور (سریع)"),
                        SettingOptionFa("15", "۱۵ دور (استاندارد)"),
                        SettingOptionFa("25", "۲۵ دور (طولانی)"),
                        SettingOptionFa("0", "نامحدود (تا آخرین تاجر)")
                    )
                )
            ),
            GameSettingSpec(
                key = TajerShahrConstants.KEY_GO_SALARY,
                titleFa = "پاداش عبور از شروع",
                whatItDoesFa = "مبلغ دریافتی هنگام عبور یا فرود روی میدان آزادی را مشخص می‌کند.",
                gameplayEffectFa = "پاداش بالاتر جریان نقدینگی بازی را روان‌تر نگه می‌دارد.",
                recommendedValueFa = "۲۰۰ سکه",
                constraintsFa = "۵۰ تا ۵۰۰ سکه.",
                controlType = SettingControlType.SingleChoice(
                    options = listOf(
                        SettingOptionFa("150", "۱۵۰ سکه"),
                        SettingOptionFa("200", "۲۰۰ سکه (استاندارد)"),
                        SettingOptionFa("300", "۳۰۰ سکه")
                    )
                )
            )
        ),
        capabilities = emptySet(),
        releaseStatus = PluginReleaseStatus.PRODUCTION_READY
    )

    override val uiSlotDescriptor: GameUiSlotDescriptor = GameUiSlotDescriptor(
        hasRulesOverview = true,
        hasCustomSetupPanel = true,
        supportsLocalPrivateDrafts = false
    )

    override val descriptor: GamePluginDescriptor = metadata.toPluginDescriptor(
        titleEn = "TajerShahr",
        descriptionEn = "2-6 player Iranian Monopoly-style board game with 24 symmetric tiles, 16 Iranian cities, Chance/Treasury decks, even building, mortgages, JBTS binary codec, and 3-tier deterministic bot.",
        commandSchemaVersion = TajerShahrCommandCodec.schemaVersion,
        requiresPrivateSealing = false
    )

    override val commandCodec: GameCommandCodec<TajerShahrCommand> = TajerShahrCommandCodec

    override val hiddenStateSealerHook: HiddenStateSealerHook = OpenInformationNoOpSealerHook

    override fun defaultConfig(): Map<String, String> = TajerRulesConfig().toRawConfigMap()

    override fun validateConfig(
        config: Map<String, String>,
        playerCount: Int
    ): ConfigValidationResult {
        val parsed = TajerRulesConfig.fromRawConfigMap(config).getOrElse {
            return ConfigValidationResult.Invalid(listOf("تنظیمات بازی «تاجرشهر» قالب معتبر ندارند."))
        }
        return parsed.validate(playerCount)
    }

    override fun createSessionStateMachine(
        rawConfig: Map<String, String>,
        participants: List<GameParticipantSnapshot>,
        matchSeed: ByteArray
    ): GameSessionStateMachine<TajerShahrState, TajerShahrCommand> {
        val parsed = TajerRulesConfig.fromRawConfigMap(rawConfig)
            .getOrElse { TajerRulesConfig() }
        return TajerShahrStateMachine(
            config = parsed,
            initialParticipants = participants,
            matchSeed = matchSeed
        )
    }
}
