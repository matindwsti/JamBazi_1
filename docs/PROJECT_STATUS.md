# وضعیت فعلی پروژه «جمع‌بازی» (PROJECT_STATUS)

> آخرین هم‌گام‌سازی: **۲۰۲۶-۱۲-۲۳** — نسخه `1.2.0` (`versionCode = 3`, `minSdk = 24`, `targetSdk = 36`)

این سند تصویر دقیق و صادقانه کدبیس فعلی را ثبت می‌کند و به‌عنوان نقطه مرجع پیش از ادامه بازآرایی یا انتشار عمومی نگهداری می‌شود.

---

## ۱. ماتریس بازی‌های ثبت‌شده در `DefaultGameRegistry` (۱۲ بازی)

| # | شناسه (`GAME_ID`) | نام فارسی | ربات آفلاین (تک‌نفره / لابی) | محدوده بازیکن |
|---|---|---|---|---|
| ۱ | `hokm` | حکم | **بله** (`HokmBotAi`) | ۲ تا ۴ نفره |
| ۲ | `mensch` | منچ | **بله** (`MenschBotAi`) | ۲ تا ۴ نفره |
| ۳ | `chahar_barg` | چهاربرگ / پاسور | **بله** (`ChaharBargBotAi`) | ۲ تا ۴ نفره |
| ۴ | `haft_khabis` | هفت خبیث | **بله** (`HaftKhabisBotAi`) | ۲ تا ۱۰ نفره (تک‌نفره ۲ تا ۴) |
| ۵ | `uno` | اونو (۵ حالت) | **بله** (`UnoBotAi`) | ۲ تا ۱۰ نفره (تک‌نفره ۲ تا ۴) |
| ۶ | `dots_and_boxes` | نقطه و خط | **بله** (`DotsAndBoxesBotAi`) | ۲ تا ۶ نفره (تک‌نفره ۲ تا ۴) |
| ۷ | `esm_famil` | اسم فامیل | خیر (چندنفره انسانی) | ۲ تا ۱۲ نفره |
| ۸ | `spy` | جاسوس | خیر (چندنفره انسانی) | ۳ تا ۱۲ نفره |
| ۹ | `codenames` | کدنیمز | خیر (چندنفره انسانی) | ۲ تا ۱۲ نفره |
| ۱۰ | `khafashi` | خفاشی / Biss 20 | خیر (چندنفره انسانی) | ۲ تا ۱۲ نفره |
| ۱۱ | `yogi` | یوگی | خیر (چندنفره انسانی) | ۲ تا ۱۲ نفره |
| ۱۲ | `mafia` | مافیا بدون راوی | خیر (چندنفره انسانی) | ۵ تا ۱۲ نفره |

**خلاصه:** **۱۲ بازی** در `DefaultGameRegistry.create()` ثبت شده‌اند؛ **۶ بازی** دارای هوش مصنوعی آفلاین هستند و **۶ بازی** صرفاً چندنفره انسانی‌اند.

---

## ۲. بهبودهای اخیر UX تک‌نفره

- **انتخابگر ۶ بازی هوش مصنوعی (`app/src/main/java/com/example/ui/home/SoloAiGamePickerDialog.kt`):** کارت تک‌نفره در `HomeScreen` به‌جای بازکردن مستقیم «چهاربرگ»، پنجره پیمایشی فارسی شامل هر ۶ بازی دارای ربات (`حکم، منچ، چهاربرگ، هفت خبیث، اونو، نقطه و خط`) را نمایش می‌دهد و هر انتخاب مستقیم به دیالوگ راه‌اندازی تک‌نفره همان بازی می‌رود.
- **اصلاح بریدگی افقی در صفحه‌های باریک:** برچسب‌ها و چیدمان دکمه‌ها در `SoloChaharBargSetupDialog`، `SoloHokmSetupDialog`، `SoloMenschSetupDialog` و `SoloCardGameSetupDialog` برای عرض‌های فشرده گوشی (مثل `360dp`) اصلاح شده‌اند.

---

## ۳. وضعیت بازآرایی `LiveSessionRuntimeController` و فازهای ۲۵ تا ۳۷C

طول فعلی `app/src/main/java/com/example/session/LiveSessionRuntimeController.kt`: **۲٬۹۰۰ خط** (کاهش از ~**۶٬۵۰۳ خط**؛ بدون تغییر در پروتکل سیمی Raft، رمزنگاری HPKE/AEAD یا طرح Room). اکنون این کلاس صرفاً به‌عنوان نمای هماهنگ‌کننده (Actor/Transport/Governance Facade) عمل می‌کند.

### ماژول‌های استخراج‌شده، مافیا بدون راوی (فاز ۲۵) و ارتقای بصری (فاز ۲۶)
- `session/snapshot/SessionSnapshotBuilder.kt`: سازنده خالص و بدون اثر جانبی `LiveSessionUiSnapshot`.
- `session/social/SessionSocialManager.kt`: مدیریت actor-confined تاریخچه چت، واکنش‌های شناور، کل‌کل‌های رومیزی، انقضای TTL (`pruneExpired`) و کپی محافظتی در گترها.
- `session/games/SessionBotCoordinator.kt`: مدیریت actor-confined سرعت/تاخیر ربات، زمان‌بندی نوبت ربات (`isTurnReady`)، کول‌داون ایموت ربات و حذف قدیمی‌ترین کلیدهای `triggeredBotEmoteKeys` با سقف FIFO **۱۲۸**.
- `session/games/SessionGameCommandHandler.kt`: اعتبارسنجی، تولید `ActionId`، رمزگذاری باینری و صف‌بندی فرمان‌های هر ۱۲ بازی (۴۹ فرمان پیشین + **۷ فرمان جدید مافیا**: `acknowledgeMafiaRoleSeen`، `advanceMafiaDiscussion`، `castMafiaDayVote`، `finishMafiaDefense`، `castMafiaEliminationVote`، `submitMafiaNightAction`، `advanceMafiaMorningReport`).
- `session/runtime/SessionTimerCoordinator.kt`: محاسبه تایمرهای همگام‌شده (شامل `SyncedTimerKeys.MAFIA_PHASE`) و انقضای تایمرهای منطقی در رهبر.
- `session/games/lifecycle/CardGameBotPacing.kt`: زمان‌بندی مشترک تاخیر حرکت ربات در بازی‌های کارتی.
- **۹ درایور چرخه حیات بازی (`session/games/lifecycle/`):**
  - `DotsAndBoxesLifecycleDriver.kt`، `MenschLifecycleDriver.kt`، `UnoLifecycleDriver.kt`، `HaftKhabisLifecycleDriver.kt`، `ChaharBargLifecycleDriver.kt`، `HokmLifecycleDriver.kt`، `SpyLifecycleDriver.kt`، `CodenamesLifecycleDriver.kt` و **`MafiaLifecycleDriver.kt`** (جدید در فاز ۲۵).
- **فاز ۲۵ — «مافیا بدون راوی» (`game/mafia/*`, `ui/mafia/*`):**
  - ۵ تا ۱۲ بازیکن، نقش‌های مهروموم‌شده با HPKE، اقدامات شبانه هم‌اندازه مهروموم‌شده، گزارش‌های محرمانه کارآگاه و گذر خودکار مراحل راوی (`ROLE_REVEAL`، `DAY_DISCUSSION`، `DAY_VOTING`، `DEFENSE`، `ELIMINATION_VOTE`، `NIGHT_ACTIONS`، `MORNING_REPORT`).
  - اتصال به `SessionGateway`/`SessionGameCommandHandler` (۷ اکشن)، `SyncedTimerKeys.MAFIA_PHASE`، آزمون یکپارچه ۵ گره‌ای `MafiaLoopbackTcpIntegrationTest` و آزمون محرمانگی/بازیابی SQLite (`MafiaSqliteConfidentialityAndRecoveryRobolectricTest`).
- **فاز ۲۶ — کیت بصری مشترک میز بازی (`ui/components/GameTableVisuals.kt`):**
  - `GameTableAtmosphere`، `GameAtmosphericBackdrop`، `GameAtmosphereOverlay`، `GamePhaseTimerPill`، `CompactGamePhaseTimerPill`، `GameMomentBanner`، `HoldToRevealSecretCard`، `MatchVictoryHeader` و `Modifier.playableCardLift` (با انیمیشن‌های محدود و تست‌پذیر؛ بدون افزودن `rememberInfiniteTransition` — تنها مورد پیشین در `SyncedCountdown.kt:124` دست‌نخورده است).
  - اعمال‌شده روی **مافیا بدون راوی** و **۸ بازی اصلی**: فاز ۲۶A (`حکم`، `چهاربرگ`، `اونو`، `هفت خبیث`) و فاز ۲۶B (`منچ`، `نقطه و خط`، `جاسوس`، `کدنیمز`).
- **سخت‌سازی‌های هم‌زمانی و کیفیت:**
  - رد درخواست‌های بیرونی در `onActor()` بلافاصله پس از `isShutDown == true` با `CancellationException`، سقف FIFO **۲۵۶** برای `seenSocialEventIds` و مدیریت تمیز `CancellationException` در `leaveRoomGracefully()`.
  - رفع هشدار غیرضروری `report != null` در `MafiaPhasePanels.kt:1050` در جریان ممیزی نهایی (`compileReleaseKotlin` اکنون با **۰ هشدار**).

- **فاز ۲۷ — رفع اشکالات گیم‌پلی دستگاه واقعی و ریتم بازی‌های کارتی:**
  - رفع باگ آینه‌ای شدن لمس RTL در **منچ** با مختصات یکپارچه `LayoutDirection.Ltr` + `Alignment.TopStart` + `.absoluteOffset`.
  - رفع تراز راست‌چین کارت‌های وسط میز در **حکم** با چیدمان مرکزی LTR.
  - اصلاح ریتم حرکت ربات‌ها (`SLOW` / `NORMAL` / `FAST`)، برجسته‌سازی «آخرین حرکت» و افزودن نمایش نگهداشت کارت پایانی پیش از رفتن به صفحه نتایج (`rememberPostMatchResultsHold` و `PostMatchFinalCardHoldOverlay`) در حکم، چهاربرگ، اونو و هفت خبیث.
- **فاز ۲۸ — بازطراحی `HomeScreen`، `RoomLobbyScreen` و QR دعوت آفلاین:**
  - شبکه ۲×۲ بالایی در `HomeScreen` و کاتالوگ ۲×۲ به ترتیب محبوبیت برای ۱۲ بازی، به‌همراه ارتقای بصری `RoomLobbyScreen`.
  - مولد و کارت QR دعوت تمام‌کوتلین و بدون وابستگی خارجی مطابق ISO/IEC 18004 (نسخه‌های ۱ تا ۱۰، سطح تصحیح خطای M) در `RoomInviteQrCode`.
- **فاز ۲۹ — دورهمی تک‌گوشی آفلاین (`بازی روی یک گوشی` / Pass-and-Play):**
  - پشتیبانی اولیه آفلاین برای ۶ بازی (`mensch`، `dots_and_boxes`، `mafia`، `spy`، `khafashi`، `yogi`) — گسترش‌یافته به **۱۰ بازی** در فاز ۳۷C — با بازاستفاده مستقیم از `*StateMachine`ها و صفحات واقعی Compose.
  - استفاده از `PassAndPlaySessionController` و سپر حریم خصوصی (`PassDeviceHandoffOverlay`) با کلیدهای HPKE موقت درون‌حافظه‌ای (بدون هیچ تأثیر بر نشست‌های شبکه‌ای).
- **فاز ۳۰ (A و B) — بازطراحی بصری تمام‌برداری با `Compose Canvas`:**
  - **۳۰A:** بازطراحی **اونو** (کارت‌های بیضی مورب کلاسیک و دسته سه‌کارته) و **منچ** (تخته گردویی، مهره‌های براق سه‌بعدی و تاس لبه‌دار سه‌بعدی).
  - **۳۰B:** بازطراحی **اسم فامیل** (دفتر خط‌دار فارسی و مهر حرف)، **کدنیمز** (کارت‌های پرونده و مهر جاسوسی)، **یوگی** (کارت‌های رومیزی مصور) و **خفاشی** (فضای شبانه مهتابی و قاب‌های دقیق).
- **فاز ۳۱ — سطح هوش مصنوعی (`BotDifficulty`) و شخصی‌سازی زنده میز بازی:**
  - افزودن ۳ سطح قطعی و بذرپذیر `EASY` / `MEDIUM` / `HARD` به هر ۶ موتور ربات (`Hokm`، `ChaharBarg`، `Uno`، `HaftKhabis`، `Mensch` و `DotsAndBoxes`) همراه با `SessionBotCoordinator.currentBotDifficulty()`.
  - گسترش `AppPreferences` و `InGameQuickSettingsSheet` با `botDifficulty`، `tableThemeOverride` (با حفظ `VICTORY_GOLD` در صفحه نتایج)، `cardBackTheme` (`CLASSIC_PERSIAN` پیش‌فرض)، `largeCardMode`، سرعت، صدا و لرزش در گیم‌پلی، Pass-and-Play، `SoloAiGamePickerDialog` و `RoomLobbyScreen`.
- **فاز ۳۲ — سخت‌سازی انتشار، پاک‌سازی Lint و راستی‌آزمایی نهایی:**
  - تکمیل قواعد R8/ProGuard در `app/proguard-rules.pro` برای Tink shaded protobuf، `JamBaziDatabase`، `RoomRaftStorage`، `androidx.room.**` و `enum values()/valueOf()` در پکیج‌های `core`/`domain`/`session`/`game`.
  - رفع ایمن ۷ هشدار کد-محور Lint: `RedundantLabel` در `AndroidManifest.xml` و ۳ مورد `ApplySharedPref` + ۳ مورد `UseKtx` در `AndroidKeyStoreIdentityStore.kt` با `androidx.core.content.edit` (بدون تغییر رفتار دوام `commit()` در نوشتن‌های بحرانی کلید).
  - افزودن `clearSecrets()` روی `PassAndPlayMafiaDealer` و `PassAndPlaySpyDealer` و فراخوانی آن در `clearState()` / `clearSession()` برای پاک‌سازی کلیدهای HPKE موقت هنگام خروج از دورهمی تک‌گوشی.
- **فاز ۳۳A — دوام هم‌گام کلیدها، `PassAndPlayViewModel` و تایمرهای یکنواخت مافیا/جاسوس:**
  - بازگرداندن `commit()` هم‌گام و بررسی‌شده (همراه با `@SuppressLint("ApplySharedPref")` و توضیح علت) در `deleteIdentity()`، `deleteHpkeKeyPair()` و `createHardwareBackedEcdsaP256()` درون `AndroidKeyStoreIdentityStore.kt` برای جلوگیری از ریسک از دست رفتن حذف/متادیتای کلید با `apply()` غیرهم‌گام در فاز ۳۲.
  - انتقال `PassAndPlaySessionController` از `remember {}` به `PassAndPlayViewModel` با ذخیره تنها ۲ کلید غیرحساس در `SavedStateHandle` (`pnp_had_active_match`، `pnp_last_game_id`)، اعلان ایمن بازیابی پس از مرگ فرآیند (`pnp_process_death_notice`) بدون نشت راز و پاک‌سازی در `onCleared()`.
  - افزودن تیکینگ یکنواخت چرخه‌حیات‌محور (`repeatOnLifecycle(RESUMED)` با `SystemClock.elapsedRealtime()`) در `PassAndPlayHostScreen` و اجرای منقضی‌سازی قطعی و بدون تکرار ددلاین‌ها (`MAFIA_PHASE`، `SPY_DISCUSSION`، `SPY_VOTE`) در `PassAndPlaySessionController` با توقف تمیز در زمان قفل حریم خصوصی.
- **فاز ۳۳B — تفکیک بار QR دعوت، دیکودر مستقل ISO/IEC 18004 و سخت‌سازی CI:**
  - معرفی `sealed class RoomInviteQrPayload` (`CompactCode` در برابر `DirectEndpoint` با URI استاندارد `jambazi://join?host=...&port=...[&room=...]`) در `RoomInviteQrCode.kt`؛ برچسب و پیام کپی متمایز در `RoomLobbyScreen` و پنهان‌کردن دکمه QR هنگام نبود داده معتبر؛ ترجمه در `SessionViewModel.joinByManualCodeOrAddress` و راهنمای زنده پارس (`manual_join_parsed_hint`) در `CreateAndJoinRoomScreens`.
  - افزودن دیکودر مرجع کاملاً مستقل و بدون وابستگی خارجی ISO/IEC 18004 (`RoomInviteQrIndependentDecoderTest`) برای رمزگشایی و راستی‌آزمایی تمام نسخه‌های **۱ تا ۱۰** (همراه با آزمون خرابی بیت داده / سندروم RS، وارونه‌سازی بیت فرمت و متن UTF-8 فارسی).
  - اصلاح `.github/workflows/android-ci.yml`: جداسازی بررسی بدون امضای Release از ساخت امضاشده (گیت‌شده با `KEYSTORE_BASE64`، `STORE_PASSWORD`، `KEY_PASSWORD` و `keyAlias = "upload"`) و آپلود گزارش‌های XML/HTML آزمون‌ها با `if: always()`.

- **فاز ۳۴A — پروفایل آفلاین بازیکن، آمار، تاریخچه یکپارچه و دستاوردها:**
  - پیاده‌سازی `PlayerStatsAndAchievements.kt` و `PlayerProfileAndStatsScreen.kt` (سقف ۲۰۰ رکورد اخیر + شمارنده‌های مادام‌العمر در DataStore JSON بدون تغییر طرح Room) همراه با ۸ دستاورد آفلاین و ثبت خودکار مسابقات `SOLO_AI`، `LOCAL_NETWORK` و `PASS_AND_PLAY`.
  - اتصال به `HomeScreen`، `AppDestination`، `AppRoot`، `SessionViewModel`، `PassAndPlayViewModel` و `CompletedMatchRecordExtractor`.
- **فاز ۳۴B — رفع انتقال زنجیره برد، بنچمارک آماری و تنظیم تاکتیکی ۶ موتور ربات:**
  - افزودن `evictedTrailingWinStreak` (کلید `"ts"` با سازگاری عقب‌رو) به `PlayerLifetimeCounters` در `PlayerStatsAndAchievements.kt` تا زنجیره برد در مرز حذف رکورد ۲۰۰ام حفظ شود.
  - رفع باگ عدم قطعیت میان-JVM در `UnoBotAi.kt` (جایگزینی `e.card.hashCode()` با `e.card.color.ordinal * 41 + e.card.value.ordinal`) و تنظیم تاکتیکی سطوح `HARD` و `MEDIUM` در هر ۶ ربات (`DotsAndBoxes`، `Hokm`، `ChaharBarg`، `Uno`، `HaftKhabis`، `Mensch`) بدون شکستن تست‌های قطعی موجود.
  - افزودن مجموعه آزمون آماری خالص JVM (`BotDifficultyStatisticalBenchmarkTest` — ۶۰ بذر × ۲ جابه‌جایی صندلی = **۲٬۱۶۰ مسابقه واقعی**، ۰ حرکت غیرقانونی، **۶٫۸۹۶ ثانیه** در اجرای کامل و **۴٫۹۷ ثانیه** مستقل).
  - حذف بررسی اضافه `localPlayerId != null &&` در `CompletedMatchRecordExtractor.kt:129` برای حفظ `:app:compileReleaseKotlin` با **۰ هشدار**.
- **فاز ۳۵A — راهنمای سریع تصویری («آموزش سریع بازی») برای هر ۱۲ بازی:**
  - پیاده‌سازی `GameQuickGuideCatalog.kt` (۱۲/۱۲ بازی مطابق ماشین‌های وضعیت واقعی) و `GameQuickGuideSheet.kt` (مودال تمام‌فارسی RTL با نمودارهای `Compose Canvas`، گام‌به‌گام تعاملی و آزمونک تک‌سؤالی).
  - اتصال به `RoomLobbyScreen`، `PassAndPlaySetupSheet`، `InGameQuickSettingsSheet`، `LiveSessionScreen`، `PassAndPlayHostScreen` و `GameDetailScreen` با آیکون `Icons.AutoMirrored.Filled.MenuBook`.
- **فاز ۳۵B — ابزار هوشمند دورهمی (`Smart Party Organizer`):**
  - پیاده‌سازی `PartyOrganizerModels.kt` (کدک JSON فارسی UTF-8 بدون وابستگی برای ذخیره تا ۱۲ جمع در DataStore، موتور `PartyGamePickerEngine` بدون تکرار فوری و موتور قطعی `PartyShuffleEngine` برای بُر زدن و تیم‌بندی متوازن ۲ تا ۴ تیم).
  - پیاده‌سازی `PartyOrganizerSheet.kt` (تب «چه بازی‌ای بکنیم؟» متصل به آموزش سریع و شروع مستقیم + تب «قرعه‌کشی و تیم‌بندی» با افزودن/حذف بازیکن و کارت ذخیره درون‌صفحه‌ای بدون تداخل دیالوگ) و اتصال به `HomeScreen` (`home_party_organizer_button`)، `AppRoot`، `HomeViewModel` و `PassAndPlaySetupSheet` (`pnp_saved_rosters_row`، `pnp_shuffle_order_button`، `pnp_save_roster_button`).
  - نگه‌داشت بنرهای هشدار/حداقل بازیکن در `RoomLobbyScreen` مستقیماً زیر خلاصه بازی پیش از دکمه `lobby_quick_guide_button` تا چیدمان صفحه‌های باریک بدون جابه‌جایی حفظ شود.

- **فاز ۳۶A — ممیزی امنیت، ضدنشت و سخت‌سازی فریم‌بندی شبکه:**
  - اعتبارسنجی دقیق `UNEXPECTED_SEALED_CARD_KEYS` و `EMPTY_DEALER_REVEAL_ENVELOPE` در `MafiaStateMachine` و `SpyStateMachine`، صفرسازی بایت‌های `salt` در `clearSecrets()` (Pass-and-Play و درایورهای چرخه حیات)، و قفل فوری بدون انیمیشن سپر حریم خصوصی (`EnterTransition.None togetherWith ExitTransition.None`) در `PassAndPlayHostScreen`.
  - گاردهای طول قبل از تخصیص حافظه و رمزگشایی سخت‌گیرانه `UTF-8` (`CodingErrorAction.REPORT`) در `RaftRpcBinaryCodec`، `TransportWirePacketCodec`، `SecureFrameCodec`، `EncryptedSessionMessageCodec`، `LanDiscoveryPacketCodec`، `CompactJoinCode` (`MAX_INPUT_LENGTH = 256`)، `RoomInviteQrPayload` (`MAX_QR_INPUT_LENGTH = 512`) و `GameBinaryReader.readStringMap`.
  - افزودن `MafiaAndSpySecurityAuditTest` (**۴ آزمون**) و `NetworkFramingAndProtocolSecurityTest` (**۵ آزمون**).
- **فاز ۳۶B — پرچم اختیاری R8، اجرای واقعی `:app:minifyReleaseWithR8` و سخت‌سازی `proguard-rules.pro`:**
  - افزودن ویژگی Gradle `jambazi.enableMinify` (پیش‌فرض `false`) متصل به `isMinifyEnabled` و `isShrinkResources` در `buildTypes.release` داخل `app/build.gradle.kts` بدون تغییر در `applicationId`، وابستگی‌ها یا `signingConfigs`.
  - حذف `-dontwarn com.google.crypto.tink.**` غیرضروری و افزودن قواعد `keep` برای `enum` در پکیج‌های `governance`، `raft`، `security` و `transport` + قانون صریح `RaftLogEntryType { <fields>; }` (رفع شکاف واقعی `RaftRpcBinaryCodec.kt:188`).
  - اجرای موفق `:app:minifyReleaseWithR8 -Pjambazi.enableMinify=true`: بدون `missing_rules.txt`، `mapping.prt` (**۹٬۵۹۱٬۹۹۸ بایت**)، تک‌DEX `classes.dex` (**۸٬۷۰۲٬۷۹۲ بایت**).
- **فاز ۳۷A — بازطراحی واقعی دستگاه برای «اونو» و «هفت خبیث»:**
  - رفع کدر شدن رنگ کارت‌ها و پیاده‌سازی طراحی کلاسیک متل در **اونو** (بیضی مورب ۲۶- درجه، میز شعاعی بدون کادر، بادبزن تک‌ردیفه با `key(slotRef)`، نمایش بدون برش کارت‌های صندلی بالا در `TabletopTopPeripheralSeat` و رفع BiDi شمارش کارت/امتیاز).
  - انتقال **هفت خبیث** به فرش قرمز ایرانی مشترک (`bg_chahar_barg_crimson_carpet`)، اصلاح برچسب‌های فارسی (`راند ۱`، `برداشت کارت` / `۱۷ برگ`) و جای‌گذاری `specialTagFa` در پایین-وسط کارت.
  - اصلاح `SuspiciousIndentation` در `CardTabletopComponents.kt:233` و هم‌گام‌سازی انتظار اشتراک پس‌زمینه در `Phase19BackdropAndDealingTest.kt`.
- **فاز ۳۷B — اصلاحات واقعی دستگاه برای حکم، چهاربرگ، منچ، خفاشی، تنظیمات سریع و جزئیات بازی:**
  - **حکم (`HokmGameplayScreen.kt`):** جایگزینی اسکرول افقی با `FannedCardsRow` تک‌ردیفه و محاسبه عرض کارت بر اساس فرمول `W <= 2*available/(N+1) - 2dp` (عدم هم‌پوشانی مرکز لمس تمام ۱۳ کارت)، تغییر اتمسفر پیش‌فرض از `EMERALD_FELT (0.56f)` به `ROYAL_BURGUNDY (0.22f)`، حذف برش کارت‌های یار بالا، اجازه شکستن ۲ خطی نوار «آخرین حرکت» و افزودن کادرهای کم‌رنگ جایگاه‌های خالی وسط میز.
  - **چهاربرگ (`ChaharBargGameplayScreen.kt`):** حذف برش کارت‌های بالا، تفکیک `cb_wave_badge` به `دور ۱/۲` • `دست X` (رفع BiDi)، افزایش فاصله نشان سور از کارت امتیاز، کنتراست واضح برای دکمه غیرفعال «جمع (۰)» و تفکیک هایلایت آبی-فیروزه‌ای (`0xFF38BDF8`) «آخرین حرکت» از کادر طلایی انتخاب/جمع ۱۱.
  - **منچ (`MenschGameplayScreen.kt`):** انتقال `momentBannerInfo` به لایه شناور `zIndex(8f)` داخل باکس تخته برای حذف کامل پرش عمودی هنگام آوردن ۶ یا زدن مهره، با حفظ کامل مختصات لمس LTR.
  - **خفاشی (`KhafashiVisuals.kt`, `KhafashiGameplayScreen.kt`):** افزودن حاشیه بالای محتوا و کوچک/بالاتر بردن هلال ماه و بال برای عدم برخورد با حروف فارسی RTL، شفاف‌سازی متن «مأموریت بازشده: X از Y» و وسط‌چین‌سازی نوار بازیکنان.
  - **تنظیمات سریع و جزئیات بازی (`InGameQuickSettingsSheet.kt`, `GameDetailScreen.kt`, `AppRoot.kt`):** افزودن `navigationBarsPadding()` و فاصله انتهایی برای جلوگیری از برش ردیف آخر رنگ میز، و افزودن دکمه «بازی روی یک گوشی («نام بازی»)» (`game_detail_pass_and_play_button`) متصل به `PassAndPlaySetupSheet`.
- **فاز ۳۷C — گسترش Pass-and-Play آفلاین از ۶ به ۱۰ بازی:**
  - پیاده‌سازی رانرهای ماژولار `PassAndPlayCardAndCodenamesRunners.kt` (`SeatHandoffTracker` یکنواخت + `generateEphemeralPassAndPlayKeys`) با بازاستفاده از ماشین‌های وضعیت و صفحات واقعی فاز ۳۷A/37B: **کدنیمز** (`۴..۱۰` نفر، نمایش کلید سرگروه فقط در `SPYMASTER_CLUE` پس از بازگشایی و `null` سخت‌گیرانه در `OPERATIVE_GUESS`)، **اونو** (`۲..۸` نفر)، **هفت خبیث** (`۲..۶` نفر) و **چهاربرگ** (**دقیقاً ۲ یا ۴ نفر** با `allowedPlayerCounts = listOf(2, 4)` و اعتبارسنجی `IllegalArgumentException`).
  - حفظ کامل پرده حریم خصوصی آنی، صفرسازی `salt` در `clearSecrets()` و تأیید ثبت خودکار آمار مسابقه برای هر ۴ بازی در `PassAndPlayViewModel` و `CompletedMatchRecordExtractor` (بدون تغییر کد آمار).

---

## ۴. آمار دقیق آزمون‌ها و CI

- **فایل‌های آزمون واحد/Robolectric (`app/src/test/`):** **۱۳۱ فایل `.kt`** — **۵۷۰** متد `@Test` (**۵۷۰/۵۷۰ موفق** در **۱۳۰ suite XML**، ۰ خطا، ۰ ناموفق، ۰ ردشده)
- **فایل‌های آزمون ابزارمند (`app/src/androidTest/`):** **۱ فایل `.kt`** — **۱** متد `@Test`
- **کامپایل Release (`:app:compileReleaseKotlin`):** **۰ خطا، ۰ هشدار** (`:app:compileReleaseJavaWithJavac`، `:app:mergeDexRelease`، `:app:lintVitalRelease` و `:app:assembleDebug` موفق؛ بدون تغییر در وابستگی‌ها)
- **اجرای اختیاری R8 (`:app:minifyReleaseWithR8 -Pjambazi.enableMinify=true`):** **موفق** — `mapping.prt` (**۹٬۵۹۱٬۹۹۸ بایت**)، تک‌DEX `classes.dex` (**۸٬۷۰۲٬۷۹۲ بایت**)، `missing_rules.txt` ناموجود.
- **Android Lint (`:app:lintDebug`):** **۰ خطا، ۰ خطای بحرانی، ۷۴ هشدار غیربحرانی**
- **بررسی `rememberInfiniteTransition` در `app/src/main`:** صفر مورد جدید در فازهای ۲۵ تا ۳۷C (تنها مورد پیشین: `SyncedCountdown.kt:124`).
- **خروجی APK دیباگ:** `app/build/outputs/apk/debug/app-debug.apk` (**۴۹٬۳۵۲٬۲۵۱ بایت**)
- **CI (`.github/workflows/android-ci.yml`):**
  - اجرا: `:app:testDebugUnitTest :app:assembleDebug :app:lintDebug`
  - بررسی بدون امضای Release: `:app:compileReleaseKotlin :app:compileReleaseJavaWithJavac :app:mergeDexRelease :app:lintVitalRelease`
  - ساخت امضاشده Release (`:app:assembleRelease :app:bundleRelease`): تنها هنگام تأمین سکرت‌های `KEYSTORE_BASE64`، `STORE_PASSWORD` و `KEY_PASSWORD` (با `umask 077`، حذف خودکار keystore پس از اجرا و `keyAlias = "upload"`).
  - آپلود گزارش‌های XML و HTML آزمون‌های واحد با `if: always()` (موفقیت و شکست)، گزارش‌های Android Lint (`HTML`/`XML`/`TXT`)، `jambazi-debug-apk` و به‌صورت شرطی `jambazi-release-signed`.

---

## ۵. شکاف‌های شناخته‌شده و چک‌لیست پیش از انتشار عمومی

1. **`applicationId` موقت:** هنوز مقدار `com.aistudio.jambazi.kqvmpx` در `app/build.gradle.kts` قرار دارد و باید پیش از انتشار در استورها نهایی شود.
2. **کوچک‌سازی R8 پیش‌فرض غیرفعال است (اختیاری تأییدشده):** پرچم `jambazi.enableMinify` در `buildTypes.release` به‌صورت پیش‌فرض `false` است، اما اجرای خشک واقعی با `-Pjambazi.enableMinify=true` در فاز ۳۶B با **۰ `missing_rules.txt`** و تک‌DEX (`8,702,792` بایت) تأیید شد؛ پیش از فعال‌سازی پیش‌فرض، آزمون دودی روی دستگاه فیزیکی توصیه می‌شود.
3. **امضای Release:** فایل `my-upload-key.jks` در مخزن وجود ندارد؛ بنابراین ساخت امضاشده (`:app:assembleRelease` / `:app:bundleRelease`) در CI نیازمند تنظیم GitHub Secrets شامل `KEYSTORE_BASE64`، `STORE_PASSWORD` و `KEY_PASSWORD` (همراه با `keyAlias = "upload"` تعریف‌شده در `app/build.gradle.kts`) است.
4. **هشدارهای غیربحرانی باقی‌مانده Lint:** `:app:lintDebug` با **۰ خطا** و **۷۴ هشدار** (عمدتاً به‌روزرسانی وابستگی‌ها/آیکون‌ها/منابع استفاده نشده) عبور می‌کند.
5. **نام قالب پیش‌فرض مانیفست:** `Theme.MyApplication` در `AndroidManifest.xml` و `themes.xml` هنوز نام قالب اولیه پروژه است.
6. **آزمون دستگاه‌های فیزیکی متعدد:** آزمون شبکه واقعی چندگوشی (Wi-Fi/Hotspot/Bluetooth) با ۲ تا ۱۲ دستگاه واقعی خارج از محیط ابری است و باید پیش از انتشار عمومی کامل اجرا شود.

