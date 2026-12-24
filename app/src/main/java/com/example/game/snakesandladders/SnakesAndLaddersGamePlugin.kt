package com.example.game.snakesandladders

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
 * پلاگین بازی «مار و پله» (بازی شماره ۱۴ کاتالوگ `DefaultGameRegistry`).
 */
class SnakesAndLaddersGamePlugin(
    @DrawableRes cardImageRes: Int = R.drawable.bg_card_snakes_and_ladders
) : EngineBackedGamePlugin<SnakesAndLaddersState, SnakesAndLaddersCommand> {

    override val metadata: GameMetadata = GameMetadata(
        id = SnakesAndLaddersConstants.GAME_ID,
        contractVersion = GameConstants.CORE_PLUGIN_CONTRACT_VERSION,
        configSchemaVersion = 1,
        stateSchemaVersion = 1,
        titleFa = "مار و پله",
        shortDescriptionFa = "بازی صفحه‌ای خاطره‌انگیز ۱۰×۱۰ با دو حالت کلاسیک و چالشی دورهمی (سپر ضد مار، تاس جایزه، جابه‌جایی تاکتیکی و توقف یک نوبت).",
        category = GameCategory.STRATEGY,
        cardImageRes = cardImageRes,
        playerLimit = PlayerLimitSpec(
            minPlayers = SnakesAndLaddersConstants.MIN_PLAYERS,
            maxPlayers = SnakesAndLaddersConstants.MAX_PLAYERS,
            modeRestrictionsFa = "قابل اجرا برای ۲ تا ۴ بازیکن."
        ),
        guide = GameGuideFa(
            summaryFa = "در صفحه مارپیچی ۱۰×۱۰ تاس بریزید، از پله‌ها بالا بروید، از مارها دوری کنید و پیش از بقیه به خانه ۱۰۰ برسید.",
            objectiveFa = "نخستین بازیکنی باشید که مهره خود را به خانه ۱۰۰ می‌رساند.",
            basicRulesFa = listOf(
                "فرود آمدن روی پایه پله شما را به بالای آن می‌برد و فرود آمدن روی سر مار شما را به دم آن برمی‌گرداند.",
                "با آوردن ۶ (در صورت فعال بودن) یک تاس جایزه می‌گیرید؛ اما ۳ تا ۶ پیاپی نوبت را می‌سوزاند.",
                "در قانون «برگشت از ۱۰۰»، اضافه‌آمدن عدد تاس مهره را به عقب برمی‌گرداند و در «توقف برای عدد دقیق» سر جای خود می‌مانید.",
                "در حالت «چالشی دورهمی»، ۸ خانه ویژه شامل سپر ضد مار، تاس جایزه، جابه‌جایی تاکتیکی و توقف یک نوبت فعال است."
            ),
            howPlayersParticipateFa = "در نوبت خود تاس بریزید و اگر روی خانه جابه‌جایی تاکتیکی افتادید، یکی از حریفان را انتخاب کنید یا از جابه‌جایی بگذرید.",
            winConditionFa = "اولین بازیکنی که به خانه ۱۰۰ برسد برنده مسابقه است.",
            playerCountExplanationFa = "مناسب برای ۲ تا ۴ بازیکن با رنگ‌های مجزا روی صفحه ۱۰×۱۰."
        ),
        settingSpecs = listOf(
            GameSettingSpec(
                key = SnakesAndLaddersConstants.KEY_MODE,
                titleFa = "حالت بازی",
                whatItDoesFa = "بین نسخه اصیل کلاسیک و نسخه هیجان‌انگیز چالشی دورهمی انتخاب کنید.",
                gameplayEffectFa = "حالت چالشی ۸ خانه ویژه با سپر، جایزه، جابه‌جایی و توقف اضافه می‌کند.",
                recommendedValueFa = "چالشی دورهمی",
                controlType = SettingControlType.SingleChoice(
                    options = listOf(
                        SettingOptionFa(SnakesAndLaddersMode.CLASSIC.wireCode, SnakesAndLaddersMode.CLASSIC.titleFa),
                        SettingOptionFa(SnakesAndLaddersMode.PARTY_CHALLENGE.wireCode, SnakesAndLaddersMode.PARTY_CHALLENGE.titleFa)
                    )
                )
            ),
            GameSettingSpec(
                key = SnakesAndLaddersConstants.KEY_FINISH_RULE,
                titleFa = "قانون خانه ۱۰۰",
                whatItDoesFa = "رفتار مهره هنگام اضافه‌آمدن عدد تاس از ۱۰۰ را مشخص می‌کند.",
                gameplayEffectFa = "برگشت از ۱۰۰ هیجان بیشتری دارد و توقف برای عدد دقیق ساده‌تر است.",
                recommendedValueFa = "برگشت از ۱۰۰",
                controlType = SettingControlType.SingleChoice(
                    options = listOf(
                        SettingOptionFa(SnakesAndLaddersFinishRule.BOUNCE_BACK.wireCode, SnakesAndLaddersFinishRule.BOUNCE_BACK.titleFa),
                        SettingOptionFa(SnakesAndLaddersFinishRule.EXACT_STAY.wireCode, SnakesAndLaddersFinishRule.EXACT_STAY.titleFa)
                    )
                )
            ),
            GameSettingSpec(
                key = SnakesAndLaddersConstants.KEY_EXTRA_TURN_ON_SIX,
                titleFa = "تاس جایزه با ۶",
                whatItDoesFa = "با آوردن عدد ۶ یک فرصت تاس‌ریختن دیگر به بازیکن می‌دهد.",
                gameplayEffectFa = "سرعت و هیجان بازی را افزایش می‌دهد.",
                recommendedValueFa = "روشن",
                controlType = SettingControlType.Toggle(onLabelFa = "روشن", offLabelFa = "خاموش")
            ),
            GameSettingSpec(
                key = SnakesAndLaddersConstants.KEY_TRIPLE_SIX_FORFEITS,
                titleFa = "سوختن نوبت با سه ۶ پیاپی",
                whatItDoesFa = "در صورت آوردن سومین ۶ پیاپی، نوبت بدون حرکت پایان می‌یابد.",
                gameplayEffectFa = "از طولانی‌شدن بیش‌ازحد یک نوبت جلوگیری می‌کند.",
                recommendedValueFa = "روشن",
                controlType = SettingControlType.Toggle(onLabelFa = "روشن", offLabelFa = "خاموش")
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
        titleEn = "Snakes and Ladders",
        descriptionEn = "2-4 player deterministic 10x10 serpentine Snakes and Ladders with Classic and Party Challenge modes, shields, bonus rolls, tactical swaps, freeze tiles, and JBSL binary codec.",
        commandSchemaVersion = SnakesAndLaddersBinaryCodec.schemaVersion,
        requiresPrivateSealing = false
    )

    override val commandCodec: GameCommandCodec<SnakesAndLaddersCommand> = SnakesAndLaddersBinaryCodec

    override val hiddenStateSealerHook: HiddenStateSealerHook = OpenInformationNoOpSealerHook

    override fun defaultConfig(): Map<String, String> = SnakesAndLaddersRulesConfig().toRawConfigMap()

    override fun validateConfig(
        config: Map<String, String>,
        playerCount: Int
    ): ConfigValidationResult {
        val parsed = SnakesAndLaddersRulesConfig.fromRawConfigMap(config).getOrElse {
            return ConfigValidationResult.Invalid(listOf("تنظیمات بازی «مار و پله» قالب معتبر ندارند."))
        }
        return parsed.validate(playerCount)
    }

    override fun createSessionStateMachine(
        rawConfig: Map<String, String>,
        participants: List<GameParticipantSnapshot>,
        matchSeed: ByteArray
    ): GameSessionStateMachine<SnakesAndLaddersState, SnakesAndLaddersCommand> {
        val parsed = SnakesAndLaddersRulesConfig.fromRawConfigMap(rawConfig)
            .getOrElse { SnakesAndLaddersRulesConfig() }
        return SnakesAndLaddersStateMachine(
            config = parsed,
            initialParticipants = participants,
            matchSeed = matchSeed
        )
    }
}
