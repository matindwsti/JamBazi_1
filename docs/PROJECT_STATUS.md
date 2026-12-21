# وضعیت فعلی پروژه «جمع‌بازی» (PROJECT_STATUS)

> آخرین هم‌گام‌سازی: **۲۰۲۶-۱۲-۲۱** — نسخه `1.2.0` (`versionCode = 3`, `minSdk = 24`, `targetSdk = 36`)

این سند تصویر دقیق و صادقانه کدبیس فعلی را ثبت می‌کند و به‌عنوان نقطه مرجع پیش از ادامه بازآرایی یا انتشار عمومی نگهداری می‌شود.

---

## ۱. ماتریس بازی‌های ثبت‌شده در `DefaultGameRegistry` (۱۱ بازی)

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

**خلاصه:** **۱۱ بازی** در `DefaultGameRegistry.create()` ثبت شده‌اند؛ **۶ بازی** دارای هوش مصنوعی آفلاین هستند و **۵ بازی** صرفاً چندنفره انسانی‌اند.

---

## ۲. بهبودهای اخیر UX تک‌نفره

- **انتخابگر ۶ بازی هوش مصنوعی (`app/src/main/java/com/example/ui/home/SoloAiGamePickerDialog.kt`):** کارت تک‌نفره در `HomeScreen` به‌جای بازکردن مستقیم «چهاربرگ»، پنجره پیمایشی فارسی شامل هر ۶ بازی دارای ربات (`حکم، منچ، چهاربرگ، هفت خبیث، اونو، نقطه و خط`) را نمایش می‌دهد و هر انتخاب مستقیم به دیالوگ راه‌اندازی تک‌نفره همان بازی می‌رود.
- **اصلاح بریدگی افقی در صفحه‌های باریک:** برچسب‌ها و چیدمان دکمه‌ها در `SoloChaharBargSetupDialog`، `SoloHokmSetupDialog`، `SoloMenschSetupDialog` و `SoloCardGameSetupDialog` برای عرض‌های فشرده گوشی (مثل `360dp`) اصلاح شده‌اند.

---

## ۳. وضعیت بازآرایی `LiveSessionRuntimeController`

طول فعلی `app/src/main/java/com/example/session/LiveSessionRuntimeController.kt`: **۲٬۸۱۰ خط** (کاهش از ~**۶٬۵۰۳ خط**؛ بدون تغییر در پروتکل سیمی Raft، رمزنگاری HPKE/AEAD، طرح Room یا موتورهای بازی). اکنون این کلاس صرفاً به‌عنوان نمای هماهنگ‌کننده (Actor/Transport/Governance Facade) عمل می‌کند.

### ماژول‌های استخراج‌شده و سخت‌سازی‌های انجام‌شده
- `session/snapshot/SessionSnapshotBuilder.kt`: سازنده خالص و بدون اثر جانبی `LiveSessionUiSnapshot` (حذف pruning از مسیر ساخت اسنپ‌شات).
- `session/social/SessionSocialManager.kt`: مدیریت actor-confined تاریخچه چت، واکنش‌های شناور، کل‌کل‌های رومیزی، انقضای TTL (`pruneExpired`) و کپی محافظتی در گترها.
- `session/games/SessionBotCoordinator.kt`: مدیریت actor-confined سرعت/تاخیر ربات، زمان‌بندی نوبت ربات (`isTurnReady`)، کول‌داون ایموت ربات و حذف قدیمی‌ترین کلیدهای `triggeredBotEmoteKeys` با سقف FIFO **۱۲۸**.
- `session/games/SessionGameCommandHandler.kt`: اعتبارسنجی، تولید `ActionId`، رمزگذاری باینری و صف‌بندی ۴۹ فرمان بازی‌ها برای هر ۱۱ بازی با حفظ کامل پیام‌های خطا و API عمومی.
- `session/runtime/SessionTimerCoordinator.kt`: محاسبه تایمرهای همگام‌شده و انقضای تایمرهای منطقی در رهبر.
- `session/games/lifecycle/CardGameBotPacing.kt`: زمان‌بندی مشترک تاخیر حرکت ربات در بازی‌های کارتی.
- **۸ درایور چرخه حیات بازی (`session/games/lifecycle/`):**
  - `DotsAndBoxesLifecycleDriver.kt`
  - `MenschLifecycleDriver.kt`
  - `UnoLifecycleDriver.kt`
  - `HaftKhabisLifecycleDriver.kt`
  - `ChaharBargLifecycleDriver.kt`
  - `HokmLifecycleDriver.kt`
  - `SpyLifecycleDriver.kt`
  - `CodenamesLifecycleDriver.kt`
- سخت‌سازی هم‌زمانی و شبکه:
  - رد درخواست‌های بیرونی در `onActor()` بلافاصله پس از `isShutDown == true` با `CancellationException` (در حالی که پاک‌سازی خود `shutdown()` از طریق `onActorForShutdown()` اجرا می‌شود).
  - جایگزینی `.clear()` یک‌باره `seenSocialEventIds` با حذف قدیمی‌ترین شناسه (FIFO `LinkedHashSet`، سقف **۲۵۶**).
  - مدیریت تمیز `CancellationException` در `leaveRoomGracefully()` هنگام تداخل با `shutdown()` هم‌زمان.
- رفع خطای تنها `NewApi` در `LanDiscoveryAdapters.kt` با `@RequiresApi(Build.VERSION_CODES.O)` روی `extractHotspotInfo(...)` و رفع ۳ هشدار خفیف Kotlin در `compileReleaseKotlin` (`ChaharBargGameplayScreen.kt:966`، `HaftKhabisGameplayScreen.kt:413`، `UnoGameplayAndResultsScreens.kt:1142`).

---

## ۴. آمار دقیق آزمون‌ها و CI

- **فایل‌های آزمون واحد/Robolectric (`app/src/test/`):** **۱۰۷ فایل `.kt`** — **۴۴۶** متد `@Test` (**۴۴۶/۴۴۶ موفق** در ۱۰۶ suite XML، ۰ خطا، ۰ ناموفق، ۰ ردشده)
- **فایل‌های آزمون ابزارمند (`app/src/androidTest/`):** **۱ فایل `.kt`** — **۱** متد `@Test`
- **کامپایل Release (`:app:compileReleaseKotlin`):** **۰ خطا، ۰ هشدار** (`compileReleaseJavaWithJavac`، `mergeDexRelease`، `lintVitalRelease` و `assembleDebug` همگی موفق)
- **CI (`.github/workflows/android-ci.yml`):**
  - اجرا: `:app:testDebugUnitTest :app:assembleDebug :app:lintDebug`
  - بررسی Release: `:app:assembleRelease` هنگام موجود بودن keystore امضای انتشار، و در غیر این صورت `:app:compileReleaseKotlin :app:compileReleaseJavaWithJavac :app:mergeDexRelease :app:lintVitalRelease` (به دلیل الزام عدم تغییر `signingConfigs.release` در `app/build.gradle.kts`).
  - آپلود گزارش‌های Android Lint (`HTML`/`XML`/`TXT`) در هر اجرا و آپلود `jambazi-debug-apk`.

---

## ۵. شکاف‌های شناخته‌شده و موارد پیش از انتشار عمومی

1. **`applicationId` موقت:** هنوز مقدار `com.aistudio.jambazi.kqvmpx` در `app/build.gradle.kts` قرار دارد و باید پیش از انتشار در استورها تصمیم‌گیری شود.
2. **کوچک‌سازی R8 غیرفعال است:** `isMinifyEnabled = false` در `buildTypes.release`. قوانین اولیه در `app/proguard-rules.pro` نوشته شده‌اند اما یک ساخت Release با `isMinifyEnabled = true` هنوز روی Tink، Compose، Room و کدگذارها راستی‌آزمایی نشده است.
3. **امضای Release:** فایل `my-upload-key.jks` در مخزن/CI وجود ندارد؛ بنابراین `:app:packageRelease` نیازمند تأمین keystore واقعی از طریق متغیرهای محیطی `KEYSTORE_PATH`، `STORE_PASSWORD` و `KEY_PASSWORD` است.
4. **هشدارهای غیربحرانی باقی‌مانده Lint:** `:app:lintDebug` با **۰ خطا** و **۷۶ هشدار** عبور می‌کند (بیشتر `GradleDependency`، `IconLocation`، `NewerVersionAvailable`، `UnusedResources`، `InlinedApi`، `IconLauncherShape`، `ApplySharedPref`، `UseKtx`، `AndroidGradlePluginVersion`، `MonochromeLauncherIcon`، `OldTargetApi`، `RedundantLabel`). کامپایل Release Kotlin (**۰ هشدار**) پاک است.
5. **نام قالب پیش‌فرض مانیفست:** `Theme.MyApplication` در `AndroidManifest.xml` و `themes.xml` هنوز نام قالب اولیه پروژه است.
6. **آزمون دستگاه‌های فیزیکی متعدد:** آزمون شبکه واقعی چندگوشی (Wi-Fi/Hotspot/Bluetooth) با بیش از چند دستگاه همچنان خارج از محیط ابری است و باید پیش از انتشار عمومی کامل اجرا شود.
