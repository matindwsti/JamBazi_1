package com.example.game.hokm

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
import com.example.game.core.HpkeHiddenStateSealerHook
import com.example.game.core.toPluginDescriptor

/**
 * دهمین پلاگین بازی واقعی «جمع‌بازی»: بازی محبوب و اصیل «حکم» (Hokm)
 * برای ۲، ۳ یا ۴ بازیکن (تیمی ۲ به ۲ شراکتی) با محرمانگی دست HPKE (RFC 9180) و قوانین کُت و حاکم‌کُت.
 */
class HokmGamePlugin : EngineBackedGamePlugin<HokmMatchState, HokmCommand> {

    override val metadata: GameMetadata = GameMetadata(
        id = HokmConstants.GAME_ID,
        contractVersion = GameConstants.CORE_PLUGIN_CONTRACT_VERSION,
        configSchemaVersion = 1,
        stateSchemaVersion = 1,
        titleFa = "حکم",
        shortDescriptionFa = "بازی کارتی کلاسیک حکم (۲، ۳ و ۴ نفره شراکتی) با انتخاب حاکم با آس، کُت، حاکم‌کُت و محرمانگی HPKE.",
        category = GameCategory.CARD,
        cardImageRes = R.drawable.img_chahar_barg_1797504497974,
        playerLimit = PlayerLimitSpec(
            minPlayers = HokmConstants.MIN_PLAYERS,
            maxPlayers = HokmConstants.MAX_PLAYERS,
            modeRestrictionsFa = "۲ نفره (۱۳ برگی)، ۳ نفره (۵۱ برگ بدون ۲ گشنیز؛ ۱۷ برگی) و ۴ نفره شراکتی ۲ به ۲ (۱۳ برگی)."
        ),
        guide = GameGuideFa(
            summaryFa = "در دست اول با کشیدن اولین آس، حاکم مشخص می‌شود. حاکم با دیدن ۵ کارت اول خال «حکم» را برمی‌گزیند و سپس بقیه کارت‌ها پخش می‌شوند.",
            objectiveFa = "کسب ۷ دست (دور) در هر دست برای بردن ۱ امتیاز و رسیدن به سقف امتیاز مسابقه (پیشنهادی ۷ دست) پیش از رقیب.",
            basicRulesFa = listOf(
                "ترتیب قدرت کارت‌ها از بالا به پایین: آس (A)، شاه (K)، بی‌بی (Q)، سرباز (J) و سپس ۱۰ تا ۲.",
                "رعایت خال زمینه: اگر خال کارت اول هر دور را در دست دارید، حتماً باید همان خال را بازی کنید؛ در غیر این صورت می‌توانید حکم ببرید یا کارت دیگری بیندازید.",
                "حکم بر همه خال‌ها برتری دارد؛ هر کس بالاترین کارت حکم (یا در نبود حکم، بالاترین کارت خال زمینه) را بزند آن دور را می‌برد.",
                "در حالت ۲ و ۴ نفره اولین تیم/بازیکن با ۷ دور برنده دست است. کُت (برد ۷–۰ حاکم) ۲ امتیاز و حاکم‌کُت (برد ۷–۰ علیه حاکم) ۳ امتیاز دارد.",
                "در حالت ۳ نفره کارت ۲ گشنیز حذف می‌شود (۱۷ برگ برای هر نفر)؛ بازی با برتری قطعی یا بیشترین دور پس از ۱۷ دست پایان می‌یابد."
            ),
            howPlayersParticipateFa = "در نوبت خود یکی از کارت‌های روشن (مجاز) دستتان را لمس کنید تا روی میز بازی شود. حاکم در آغاز هر دست از پنل چهار خال حکم را انتخاب می‌کند.",
            winConditionFa = "رسیدن به سقف امتیاز مسابقه (۳، ۵ یا ۷ دست) با امتیازهای عادی، کُت (+۲) و حاکم‌کُت (+۳).",
            playerCountExplanationFa = "۲ بازیکن: ۱ به ۱ با ۱۳ کارت؛ ۳ بازیکن: انفرادی ۱۷ کارتی (حذف ۲♣)؛ ۴ بازیکن: شراکتی ۲ به ۲ (صندلی‌های ۱ و ۳ مقابل ۲ و ۴)."
        ),
        settingSpecs = listOf(
            GameSettingSpec(
                key = HokmConstants.KEY_TARGET_MATCH_POINTS,
                titleFa = "تعداد دست لازم برای برد کل",
                whatItDoesFa = "مشخص می‌کند مسابقه حکم با کسب ۳، ۵ یا ۷ امتیاز به پایان برسد.",
                gameplayEffectFa = "امتیازهای کُت و حاکم‌کُت سرعت رسیدن به این سقف را چندبرابر می‌کنند.",
                recommendedValueFa = "۷ دست (استاندارد)",
                constraintsFa = "۳، ۵ یا ۷ دست.",
                controlType = SettingControlType.SingleChoice(
                    options = listOf(
                        SettingOptionFa("3", "۳ دست (سریع)"),
                        SettingOptionFa("5", "۵ دست (میانه)"),
                        SettingOptionFa("7", "۷ دست (اصلی)")
                    )
                )
            ),
            GameSettingSpec(
                key = HokmConstants.KEY_KOT_POINTS,
                titleFa = "امتیاز کُت (۷–۰ توسط حاکم)",
                whatItDoesFa = "امتیاز جایزه وقتی تیم یا بازیکن حاکم بدون از دست دادن حتی یک دور ۷–۰ پیروز شود.",
                gameplayEffectFa = "در حالت استاندارد ۲ امتیاز محسوب می‌شود.",
                recommendedValueFa = "۲ امتیاز",
                constraintsFa = "۱ تا ۳ امتیاز.",
                controlType = SettingControlType.SingleChoice(
                    options = listOf(
                        SettingOptionFa("1", "۱ امتیاز"),
                        SettingOptionFa("2", "۲ امتیاز (استاندارد)"),
                        SettingOptionFa("3", "۳ امتیاز")
                    )
                )
            ),
            GameSettingSpec(
                key = HokmConstants.KEY_HAKEM_KOT_POINTS,
                titleFa = "امتیاز حاکم‌کُت (۷–۰ علیه حاکم)",
                whatItDoesFa = "امتیاز جایزه وقتی رقیب بدون دادن یک دور، تیم حاکم را ۷–۰ شکست دهد.",
                gameplayEffectFa = "در حالت استاندارد ۳ امتیاز محسوب می‌شود.",
                recommendedValueFa = "۳ امتیاز",
                constraintsFa = "۲ تا ۴ امتیاز.",
                controlType = SettingControlType.SingleChoice(
                    options = listOf(
                        SettingOptionFa("2", "۲ امتیاز"),
                        SettingOptionFa("3", "۳ امتیاز (استاندارد)"),
                        SettingOptionFa("4", "۴ امتیاز")
                    )
                )
            ),
            GameSettingSpec(
                key = HokmConstants.KEY_TURN_TIMER_SEC,
                titleFa = "تایمر هر نوبت",
                whatItDoesFa = "محدودیت زمانی برای انتخاب خال حکم یا بازی کردن یک کارت.",
                gameplayEffectFa = "در صورت پایان وقت، کمترین کارت مجاز به‌صورت خودکار بازی می‌شود.",
                recommendedValueFa = "بدون تایمر",
                constraintsFa = "خاموش، ۲۰، ۳۰ یا ۴۵ ثانیه.",
                controlType = SettingControlType.SingleChoice(
                    options = listOf(
                        SettingOptionFa("0", "بدون تایمر"),
                        SettingOptionFa("20", "۲۰ ثانیه"),
                        SettingOptionFa("30", "۳۰ ثانیه"),
                        SettingOptionFa("45", "۴۵ ثانیه")
                    )
                )
            )
        ),
        capabilities = setOf(
            PluginCapability.HIDDEN_INFORMATION,
            PluginCapability.TEAMS,
            PluginCapability.TIMED_PHASES
        ),
        releaseStatus = PluginReleaseStatus.PRODUCTION_READY
    )

    override val uiSlotDescriptor: GameUiSlotDescriptor = GameUiSlotDescriptor(
        hasRulesOverview = true,
        hasCustomSetupPanel = true,
        supportsLocalPrivateDrafts = false
    )

    override val descriptor: GamePluginDescriptor = metadata.toPluginDescriptor(
        titleEn = "Hokm (Court Piece)",
        descriptionEn = "Classic Iranian trick-taking card game for 2, 3 (51-card without 2C), and 4 players (2v2 partnership) with HPKE confidentiality, follow-suit validation, Kot, and Hakem Kot.",
        commandSchemaVersion = HokmBinaryCodec.schemaVersion,
        requiresPrivateSealing = true
    )

    override val commandCodec: GameCommandCodec<HokmCommand> = HokmBinaryCodec

    override val hiddenStateSealerHook: HiddenStateSealerHook = HpkeHiddenStateSealerHook()

    override fun defaultConfig(): Map<String, String> = HokmConfig().toRawConfigMap()

    override fun validateConfig(
        config: Map<String, String>,
        playerCount: Int
    ): ConfigValidationResult {
        val parsed = HokmConfig.fromRawConfigMap(config).getOrElse {
            return ConfigValidationResult.Invalid(listOf("تنظیمات بازی «حکم» معتبر نیستند."))
        }
        return parsed.validate(playerCount)
    }

    override fun createSessionStateMachine(
        rawConfig: Map<String, String>,
        participants: List<GameParticipantSnapshot>,
        matchSeed: ByteArray
    ): GameSessionStateMachine<HokmMatchState, HokmCommand> {
        val parsed = HokmConfig.fromRawConfigMap(rawConfig).getOrElse { HokmConfig() }
        val safeTarget = if (parsed.targetMatchPoints in HokmConstants.ALLOWED_TARGET_MATCH_POINTS) {
            parsed.targetMatchPoints
        } else {
            HokmConstants.DEFAULT_TARGET_MATCH_POINTS
        }
        val safeKot = if (parsed.kotPoints in HokmConstants.ALLOWED_KOT_POINTS) {
            parsed.kotPoints
        } else {
            HokmConstants.DEFAULT_KOT_POINTS
        }
        val safeHakemKot = if (parsed.hakemKotPoints in HokmConstants.ALLOWED_HAKEM_KOT_POINTS && parsed.hakemKotPoints >= safeKot) {
            parsed.hakemKotPoints
        } else {
            maxOf(HokmConstants.DEFAULT_HAKEM_KOT_POINTS, safeKot)
        }
        val safeTimer = if (parsed.turnTimerSeconds in HokmConstants.ALLOWED_TURN_TIMERS_SEC) {
            parsed.turnTimerSeconds
        } else {
            HokmConstants.DEFAULT_TURN_TIMER_SEC
        }
        return HokmStateMachine(
            rawConfig = HokmConfig(
                targetMatchPoints = safeTarget,
                kotPoints = safeKot,
                hakemKotPoints = safeHakemKot,
                turnTimerSeconds = safeTimer
            ),
            initialParticipants = participants,
            matchSeed = matchSeed
        )
    }
}
