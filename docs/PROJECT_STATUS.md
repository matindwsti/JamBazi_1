# وضعیت فعلی پروژه «جمع‌بازی» (PROJECT_STATUS)

> آخرین هم‌گام‌سازی: **۲۰۲۶-۱۲-۲۲** — نسخه `1.2.0` (`versionCode = 3`, `minSdk = 24`, `targetSdk = 36`)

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

## ۳. وضعیت بازآرایی `LiveSessionRuntimeController` و فازهای ۲۵ و ۲۶

طول فعلی `app/src/main/java/com/example/session/LiveSessionRuntimeController.kt`: **۲٬۸۹۵ خط** (کاهش از ~**۶٬۵۰۳ خط**؛ بدون تغییر در پروتکل سیمی Raft، رمزنگاری HPKE/AEAD یا طرح Room). اکنون این کلاس صرفاً به‌عنوان نمای هماهنگ‌کننده (Actor/Transport/Governance Facade) عمل می‌کند.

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

---

## ۴. آمار دقیق آزمون‌ها و CI

- **فایل‌های آزمون واحد/Robolectric (`app/src/test/`):** **۱۱۲ فایل `.kt`** — **۴۷۰** متد `@Test` (**۴۷۰/۴۷۰ موفق** در **۱۱۱ suite XML**، ۰ خطا، ۰ ناموفق، ۰ ردشده؛ `MafiaUiRobolectricTest` نیز پس از اصلاح `MafiaPhasePanels.kt:1050` مجدداً ۹/۹ تأیید شد)
- **فایل‌های آزمون ابزارمند (`app/src/androidTest/`):** **۱ فایل `.kt`** — **۱** متد `@Test`
- **کامپایل Release (`:app:compileReleaseKotlin`):** **۰ خطا، ۰ هشدار** (`compileReleaseJavaWithJavac`، `mergeDexRelease`، `lintVitalRelease` و `assembleDebug` همگی موفق)
- **Android Lint (`:app:lintDebug`):** **۰ خطا، ۷۷ هشدار غیربحرانی** (`GradleDependency:24, IconLocation:13, NewerVersionAvailable:10, UnusedResources:7, InlinedApi:6, IconLauncherShape:5, ApplySharedPref:3, UseKtx:3, AndroidGradlePluginVersion:2, MonochromeLauncherIcon:2, OldTargetApi:1, RedundantLabel:1`)
- **خروجی APK دیباگ:** `app/build/outputs/apk/debug/app-debug.apk` (**۴۸٬۱۹۲٬۱۶۶ بایت** / ~۴۶٫۰ مگابایت)
- **CI (`.github/workflows/android-ci.yml`):**
  - اجرا: `:app:testDebugUnitTest :app:assembleDebug :app:lintDebug`
  - بررسی Release: `:app:assembleRelease` هنگام موجود بودن keystore امضای انتشار، و در غیر این صورت `:app:compileReleaseKotlin :app:compileReleaseJavaWithJavac :app:mergeDexRelease :app:lintVitalRelease` (به دلیل الزام عدم تغییر `signingConfigs.release` در `app/build.gradle.kts`).
  - آپلود گزارش‌های Android Lint (`HTML`/`XML`/`TXT`) در هر اجرا و آپلود `jambazi-debug-apk`.

---

## ۵. شکاف‌های شناخته‌شده و موارد پیش از انتشار عمومی

1. **`applicationId` موقت:** هنوز مقدار `com.aistudio.jambazi.kqvmpx` در `app/build.gradle.kts` قرار دارد و باید پیش از انتشار در استورها تصمیم‌گیری شود.
2. **کوچک‌سازی R8 غیرفعال است:** `isMinifyEnabled = false` در `buildTypes.release`. قوانین اولیه در `app/proguard-rules.pro` نوشته شده‌اند اما یک ساخت Release با `isMinifyEnabled = true` هنوز روی Tink، Compose، Room و کدگذارها راستی‌آزمایی نشده است.
3. **امضای Release:** فایل `my-upload-key.jks` در مخزن/CI وجود ندارد؛ بنابراین `:app:packageRelease` نیازمند تأمین keystore واقعی از طریق متغیرهای محیطی `KEYSTORE_PATH`، `STORE_PASSWORD` و `KEY_PASSWORD` است.
4. **هشدارهای غیربحرانی باقی‌مانده Lint:** `:app:lintDebug` با **۰ خطا** و **۷۷ هشدار** عبور می‌کند. کامپایل Release Kotlin (**۰ هشدار**) پاک است.
5. **نام قالب پیش‌فرض مانیفست:** `Theme.MyApplication` در `AndroidManifest.xml` و `themes.xml` هنوز نام قالب اولیه پروژه است.
6. **آزمون دستگاه‌های فیزیکی متعدد:** آزمون شبکه واقعی چندگوشی (Wi-Fi/Hotspot/Bluetooth) با بیش از چند دستگاه همچنان خارج از محیط ابری است و باید پیش از انتشار عمومی کامل اجرا شود.
