package com.example.game.yogi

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
 * نهمین و آخرین پلاگین بازی واقعی «جمع‌بازی»: بازی پرخنده و حرکتی «یوگی» (Yogi)
 * برای ۲ تا ۱۲ بازیکن با ۵۴ کارت حرکتی سبز و نارنجی، ۳ حالت بازی و داوری عادلانه.
 */
class YogiGamePlugin : EngineBackedGamePlugin<YogiMatchState, YogiCommand> {

    override val metadata: GameMetadata = GameMetadata(
        id = YogiConstants.GAME_ID,
        contractVersion = GameConstants.CORE_PLUGIN_CONTRACT_VERSION,
        configSchemaVersion = 1,
        stateSchemaVersion = 1,
        titleFa = "یوگی",
        shortDescriptionFa = "کارت‌های حرکتی سبز و نارنجی با چالش انباشت محدودیت‌ها و داوری خطا برای ۲ تا ۱۲ نفر.",
        category = GameCategory.PARTY_ACTION,
        cardImageRes = R.drawable.img_yogi_game_1797515805672_1797530231913,
        playerLimit = PlayerLimitSpec(
            minPlayers = YogiConstants.MIN_PLAYERS,
            maxPlayers = YogiConstants.MAX_PLAYERS,
            modeRestrictionsFa = "قابل اجرا در هر دو حالت بدون میزبان و با میزبان انسانی برای ۲ تا ۱۲ بازیکن."
        ),
        guide = GameGuideFa(
            summaryFa = "در هر نوبت، بازیکن یک کارت سبز (وضعیت ثابت) یا نارنجی (تماس یا تعادل) می‌کشد و باید هم‌زمان تمام کارت‌های قبلی خود را هم حفظ کند! با افزایش کارت‌ها بدن‌ها در هم گره می‌خورند تا وقتی کسی تعادلش بشکند.",
            objectiveFa = "انجام و نگه‌داشتن هم‌زمان همه کارت‌های حرکتی بدون شکستن هیچ محدودیتی تا باقی ماندن به‌عنوان آخرین قهرمان یوگی.",
            basicRulesFa = listOf(
                "کارت سبز (وضعیت ثابت): مثل «دست چپ روی سر» یا «انگشت روی بینی» — بدون نیاز به هیچ وسیله اضافی.",
                "کارت نارنجی (تماس و تعادل): تماس دو بخش بدن با هم (یا تعادل با کارت واقعی در صورت روشن بودن گزینه کارت واقعی).",
                "انباشت محدودیت‌ها: کارت‌های قبلی شما حذف نمی‌شوند؛ هر نوبت باید تمام کارت‌های قبلی + کارت جدید را هم‌زمان نگه دارید!",
                "حالت گورو (۲ کارته): در حالت حرفه‌ای هر بازیکن در هر نوبت ۲ کارت هم‌زمان می‌کشد.",
                "داوری خطا: هر بازیکن با دیدن شکستن یک وضعیت دکمه «خطا! وضعیتش شکست» را می‌زند تا جمع روی تمام کارت‌های او قضاوت کند.",
                "چندجانه یا حذفی: در حالت کلاسیک با اولین خطا حذف می‌شوید؛ در حالت چندجانه یک جان کم می‌شود و جدیدترین کارت کنار گذاشته می‌شود."
            ),
            howPlayersParticipateFa = "در نوبت خود کارت حرکتی را بکشید، وضعیت را روی بدن اجرا کنید و پیش از پایان مهلت دکمه «انجام دادم!» را بزنید. حواستان به تعادل بقیه هم باشد!",
            winConditionFa = "آخرین بازیکنی که تمام محدودیت‌هایش را حفظ کند برنده است؛ اگر کل دسته‌کارت تمام شود، بازماندگان وارد چالش پایداری نهایی می‌شوند.",
            playerCountExplanationFa = "مناسب جمع‌های ۲ تا ۱۲ نفره؛ بدون نیاز به کارت کاغذی مگر اینکه گزینه اختیاری «کارت واقعی» را روشن کنید."
        ),
        settingSpecs = listOf(
            GameSettingSpec(
                key = YogiConstants.KEY_MODE,
                titleFa = "حالت بازی یوگی",
                whatItDoesFa = "تعداد کارت در هر نوبت و قانون حذف یا از دست دادن جان را تعیین می‌کند.",
                gameplayEffectFa = "حالت کلاسیک حذفی استاندارد، گورو ۲ کارته بسیار سریع و دورهمی چندجانه طولانی‌تر و صمیمی‌تر است.",
                recommendedValueFa = "کلاسیک حذفی",
                constraintsFa = "کلاسیک حذفی، حرفه‌ای / گورو یا دورهمی چندجانه.",
                controlType = SettingControlType.SingleChoice(
                    options = YogiMode.entries.map { SettingOptionFa(it.wireCode, "${it.titleFa} (${it.subtitleFa})") }
                )
            ),
            GameSettingSpec(
                key = YogiConstants.KEY_LIVES_PER_PLAYER,
                titleFa = "تعداد جان هر بازیکن",
                whatItDoesFa = "مشخص می‌کند هر بازیکن با چند اشتباه تاییدشده از بازی حذف شود.",
                gameplayEffectFa = "با جان ۲ یا ۳ در اولین خطا حذف نمی‌شوید و تنها جدیدترین کارت شما حذف می‌شود.",
                recommendedValueFa = "۱ جان (کلاسیک) / ۲ جان (چندجانه)",
                constraintsFa = "۱، ۲ یا ۳ جان.",
                controlType = SettingControlType.SingleChoice(
                    options = listOf(
                        SettingOptionFa("1", "۱ جان (حذف فوری)"),
                        SettingOptionFa("2", "۲ جان"),
                        SettingOptionFa("3", "۳ جان")
                    )
                )
            ),
            GameSettingSpec(
                key = YogiConstants.KEY_POSE_TIMER_SEC,
                titleFa = "مهلت اجرای حرکت جدید",
                whatItDoesFa = "تایمر منطقی برای تطبیق دادن بدن با کارت تازه‌کشیده‌شده.",
                gameplayEffectFa = "اگر زمان تمام شود بازی به داوری می‌رود.",
                recommendedValueFa = "۱۵ ثانیه",
                constraintsFa = "۱۰، ۱۵، ۲۰ ثانیه یا بدون تایمر.",
                controlType = SettingControlType.SingleChoice(
                    options = listOf(
                        SettingOptionFa("10", "۱۰ ثانیه (سریع)"),
                        SettingOptionFa("15", "۱۵ ثانیه (پیشنهادی)"),
                        SettingOptionFa("20", "۲۰ ثانیه (آرام)"),
                        SettingOptionFa("0", "بدون تایمر")
                    )
                )
            ),
            GameSettingSpec(
                key = YogiConstants.KEY_INCLUDE_PHYSICAL_CARDS,
                titleFa = "کارت‌های نیازمند کارت/کاغذ واقعی",
                whatItDoesFa = "کارت‌های تعادلی که نیاز به نگه داشتن یک کارت یا تکه کاغذ واقعی دارند را به دسته‌کارت اضافه می‌کند.",
                gameplayEffectFa = "در حالت خاموش، بازی ۱۰۰٪ بدون وسیله اضافی و فقط با گوشی اجرا می‌شود.",
                recommendedValueFa = "خاموش (فقط با گوشی)",
                constraintsFa = "روشن یا خاموش.",
                controlType = SettingControlType.Toggle(
                    onLabelFa = "شامل کارت‌های نیازمند کارت واقعی 🃏",
                    offLabelFa = "فقط با گوشی (بدون وسیله اضافی)"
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
        titleEn = "Yogi",
        descriptionEn = "2-12 player Persian party pose-stacking game with 54 Green & Orange illustrated constraint cards, optional Physical-Card challenges, Classic/Guru/Party-Lives modes, logical pose timer, and live refereeing.",
        commandSchemaVersion = YogiBinaryCodec.schemaVersion,
        requiresPrivateSealing = false
    )

    override val commandCodec: GameCommandCodec<YogiCommand> = YogiBinaryCodec

    override val hiddenStateSealerHook: HiddenStateSealerHook = OpenInformationNoOpSealerHook

    override fun defaultConfig(): Map<String, String> = YogiConfig().toRawConfigMap()

    override fun validateConfig(
        config: Map<String, String>,
        playerCount: Int
    ): ConfigValidationResult {
        val parsed = YogiConfig.fromRawConfigMap(config).getOrElse {
            return ConfigValidationResult.Invalid(listOf("تنظیمات بازی «یوگی» قالب معتبر ندارند."))
        }
        return parsed.validate(playerCount)
    }

    override fun createSessionStateMachine(
        rawConfig: Map<String, String>,
        participants: List<GameParticipantSnapshot>,
        matchSeed: ByteArray
    ): GameSessionStateMachine<YogiMatchState, YogiCommand> {
        val parsed = YogiConfig.fromRawConfigMap(rawConfig).getOrElse { YogiConfig() }
        val safeLives = if (parsed.livesPerPlayer in YogiConstants.ALLOWED_LIVES) {
            parsed.livesPerPlayer
        } else {
            parsed.mode.defaultLives
        }
        val safeTimer = if (parsed.poseAdoptTimerSeconds in YogiConstants.ALLOWED_POSE_TIMERS_SEC) {
            parsed.poseAdoptTimerSeconds
        } else {
            YogiConstants.DEFAULT_POSE_TIMER_SEC
        }
        return YogiStateMachine(
            config = parsed.copy(
                livesPerPlayer = safeLives,
                poseAdoptTimerSeconds = safeTimer,
                customCards = parsed.sanitizedCustomCards()
            ),
            initialParticipants = participants,
            matchSeed = matchSeed
        )
    }
}
