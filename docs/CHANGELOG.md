# تاریخچه تغییرات (CHANGELOG)

## [1.3.0-phase46] — فاز ۴۶ (A و B): بهینه‌سازی منابع WebP، فعال‌سازی R8/Resource Shrinking و آماده‌سازی انتشار `v1.3.0`

### افزوده‌شده و اصلاح‌شده
- **فاز ۴۶A — بهینه‌سازی دارایی‌ها، R8، سخت‌سازی ProGuard و امضای ایمن:**
  - تبدیل ۱۰ تصویر `.jpg` حجیم به WebP (بدون تغییر نام `R.drawable.*`) و فشرده‌سازی مجدد ۲ فایل `.webp` در `app/src/main/res/` (**کاهش حجم منابع از `23.26 MB` به `2.84 MB` — صرفه‌جویی `20.42 MB`**).
  - ارتقای نسخه به `versionCode = 4` و `versionName = "1.3.0"` در `app/build.gradle.kts`، فعال‌سازی پیش‌فرض `jambazi.enableMinify = true` (`isMinifyEnabled` و `isShrinkResources`)، پشتیبانی از `keystore.properties` (اضافه‌شده به `.gitignore`) و متغیرهای محیطی CI با بازگشت ایمن برای `debugConfig`.
  - سخت‌سازی `app/proguard-rules.pro` برای enumها و مدل‌های فازهای ۴۳ تا ۴۵ (`sheryadetnare`، `tajershahr`، `transport.relay.RelayPacket`، `TransportKind` و `PeerEndpointAddress`).
  - **راستی‌آزمایی ساخت و Lint (در ۳ اجرای مجزا):** `app-release-unsigned.apk` (**۶.۹۷ MB**)، `app-release.aab` (**۱۳.۸۵ MB**)، `app-debug.apk` (**۲۶.۹۴ MB**)، `:app:lintDebug` (**۰ خطا، ۷۶ هشدار**)، و **۳۲/۳۲** آزمون رگرسیون UI/کاتالوگ/کدک موفق.
- **فاز ۴۶B — چک‌لیست انتشار و هم‌گام‌سازی مستندات:**
  - ایجاد `docs/RELEASE_CHECKLIST.md` (راهنمای `keytool`، `keystore.properties`، دستورهای مجزای Release/Lint، استقرار `JamBaziRelayServerCli` و چک‌لیست میدانی روی گوشی واقعی) و هم‌گام‌سازی `README.md`، `PROJECT_STATUS.md`، `CHANGELOG.md` و `TEST_PLAN.md`.
  - افزودن تسک بدون‌وابستگی `:app:packageRelayServerJar` (`3.25 MB`، خالص JVM) و بسته استقرار تولیدی `deploy/relay/` (Docker + Nginx TLS stream + systemd).

## [1.2.0-phase45] — فاز ۴۵ (A، B و C): اتاق‌های آنلاین اینترنتی با کد ۶رقمی و رله بدون دانش (`JBRL`)

### افزوده‌شده و اصلاح‌شده
- **فاز ۴۵A — پروتکل رله بدون دانش `JBRL`، سرور و انتقال `OnlineRelayPeerTransport`:**
  - افزودن `TransportKind.ONLINE_RELAY` و `PeerEndpointAddress.RelayRoomAddress` در `TransportModels.kt` و هم‌ترازسازی `LiveSessionRuntimeController.kt`، `TransportSelectorAndPermissions.kt` و `PermissionsAndTransportUi.kt`.
  - پیاده‌سازی `RelayProtocolCodec.kt` (`JBRL` نسخه ۱، ۱۲ بسته، سقف `512 KiB`، نرمال‌سازی ارقام فارسی/عربی/لاتین)، `RelayEndpointConfig.kt`، `JamBaziRelayServer.kt` (کد ۶رقمی امن `SecureRandom`، جلوگیری از جعل `peerSlotId`) و `OnlineRelayPeerTransport.kt` بدون هیچ وابستگی جدید Gradle.
  - افزودن `RelayProtocolCodecAndServerTest` (**۳/۳ موفق**) و `OnlineRelaySessionIntegrationTest` (**۲/۲ موفق** — نشست ۲ و ۳ گره‌ای زنده `LiveSessionRuntimeController` با دست‌دادن کامل `Ed25519/X25519 + SAS + HPKE + Raft` روی رله کور).
- **فاز ۴۵B — پایداری DataStore، CLI مستقل سرور و رابط کاربری اتاق آنلاین:**
  - افزودن کلید `online_relay_endpoint` در DataStore و راه‌انداز مستقل `JamBaziRelayServerCli.kt` (`--host`, `--port`, `--max-rooms`).
  - اتصال `createOnlineRoom` و `joinOnlineRoom` در `JamBaziSessionManager.kt` و `SessionViewModel.kt` (با شناسه اتاق یکسان `online-$code` برای انطباق AAD).
  - افزودن انتخابگر حالت آنلاین/محلی، فیلد آدرس سرور رله، ورودی کد ۶رقمی و نشان امنیتی HPKE در `CreateAndJoinRoomScreens.kt`، نمایش کد ۶رقمی با دکمه‌های کپی و اشتراک‌گذاری در `RoomLobbyScreen.kt`، اتصال در `AppRoot.kt` و زیرعنوان در `HomeScreen.kt`.
  - افزودن `OnlineRoomUiRobolectricTest` (**۳/۳ موفق** در `360×640dp`, RTL).
- **راستی‌آزمایی فاز ۴۵C (ویندوز آفلاین):** **۱۵۱ فایل `.kt` آزمون واحد/Robolectric / ۶۷۴ متد `@Test` در ۱۵۰ suite XML (۶۵۰/۶۵۰ آزمون غیرSQLite موفق؛ ۲۴ آزمون SQLite Robolectric با خطای محیطی `SQLiteCantOpenDatabaseException`؛ هر ۸ آزمون جدید فاز ۴۵ با ۸/۸ موفق)**، `:app:compileReleaseKotlin` (**۰ خطا، ۰ هشدار**)، **۰** مورد `rememberInfiniteTransition`، **۰** وابستگی جدید Gradle.

## [1.2.0-phase44] — فاز ۴۴ (A، B، C و D): بازی شانزدهم «تاجرشهر» (کاتالوگ ۱۵→۱۶، Pass-and-Play ۱۳→۱۴، Solo-AI ۸→۹)

### افزوده‌شده و اصلاح‌شده
- **فاز ۴۴A — هسته خالص، صفحه ۲۴‌خانه‌ای ایران، کارت‌های شانس/خزانه، ربات ۳ سطحی و کدک `JBTS`:**
  - پیاده‌سازی `TajerShahrModels`، `TajerShahrBoardAndDecks` (صفحه متقارن ۲۴‌خانه‌ای با ۱۶ شهر ایران در ۸ جفت رنگی + ۱۲ کارت شانس + ۱۲ کارت خزانه بازار)، `TajerShahrCommandCodec` (`JBTS`، ۱۲ فرمان، ۹ تا ۱۳ بایت)، `TajerShahrStateMachine` (قانون جفت و ۳ جفت پیاپی زندان، جریمه ۵۰ سکه‌ای/کارت آزادی/آزادی پس از ۳ تلاش ناموفق، اجاره ۲ برابری انحصار، ساخت متوازن تا کاروانسرا، رهن/فک رهن دقیق ۱۱۰٪، تسویه بدهی، ورشکستگی و رتبه‌بندی ۱، ۱، ۳ بر اساس `netWorth`)، ربات ۳ سطحی `TajerShahrBot` و `TajerShahrGamePlugin`.
  - افزودن `TajerShahrEngineAndBotTest` (**۹/۹ موفق**).
- **فاز ۴۴B — رابط تخته ۷×۷ تمام‌فارسی، اثر هنری، راهنمای سریع ۱۶ بازی، Solo-AI #9، Pass-and-Play #14 و تورنمنت:**
  - افزودن `bg_card_tajer_shahr.xml`، راهنمای سریع ۱۶ بازی (`PERSIAN_BAZAAR_BOARD`)، `TajerShahrVisuals.kt`، `TajerShahrGameplayScreen.kt` (شامل بررسی‌گر خانه و مدیریت املاک)، `SoloTajerShahrSetupDialog.kt` و `PassAndPlayTajerShahrRunner.kt`.
  - ثبت `tajer_shahr` به‌عنوان بازی #۱۶ در `DefaultGameRegistry`، #۹ در `SOLO_AI_GAME_OPTIONS` و #۱۴ در `PASS_AND_PLAY_GAME_SPECS` با اتصال به «جام دورهمی» و `CompletedMatchRecordExtractor` و هم‌ترازسازی آزمون‌های کاتالوگ/تورنمنت/بازیابی.
  - افزودن `TajerShahrUiRobolectricTest` (**۵/۵ موفق** در `360×640dp`, `@Config(sdk = [36])`).
- **فاز ۴۴C — اتصال کامل LAN، بسته `TajerShahrLanActions` و آزمون TCP دو گره‌ای:**
  - اتصال کامل ۱۲ فرمان `TajerShahrCommand` در `SessionGameCommandHandler.kt` (با اعتبارسنجی نوبت بازیکن فعال و `ActionId` یکنواخت)، `LiveSessionRuntimeController.kt`، `SessionSnapshotBuilder.kt`، `JamBaziSessionManager.kt`، `SessionViewModel.kt`، `RoomLobbyScreen.kt` (شبکه ۴×۴ شانزده بازی و خلاصه لابی)، `LiveSessionScreen.kt` و `AppRoot.kt` (`TajerShahrLanActions`).
  - افزودن `TajerShahrLanIntegrationTest` (**۱/۱ موفق** — ۲ گره زنده `LiveSessionRuntimeController` روی TCP واقعی با رد دستور خارج از نوبت و همگرایی دو نوبت کامل).
- **راستی‌آزمایی فاز ۴۴D (ویندوز آفلاین):** **۱۴۸ فایل `.kt` آزمون واحد/Robolectric / ۶۶۶ متد `@Test` در ۱۴۷ suite XML (۶۴۲/۶۶۶ موفق؛ ۲۴ آزمون SQLite Robolectric روی ویندوز با خطای محیطی `SQLiteCantOpenDatabaseException` مواجه شدند؛ هر ۱۵ آزمون جدید تاجرشهر ۱۵/۱۵ موفق)**، `:app:compileReleaseKotlin` (**۰ خطا، ۰ هشدار**)، **۰** مورد `rememberInfiniteTransition` در پکیج‌های `tajershahr/`.

## [1.2.0-phase43] — فاز ۴۳ (A، B و C): بازی پانزدهم «شعر یادت نره» (کاتالوگ ۱۴→۱۵، Pass-and-Play ۱۲→۱۳، Solo-AI ۷→۸)

### افزوده‌شده و اصلاح‌شده
- **فاز ۴۳A — هسته خالص، بانک ۱۵۰ بیت فارسی، ربات ۳ سطحی و کدک `JBSY`:**
  - پیاده‌سازی `SherYadetNareModels`، `PersianPoetryBank` (**۱۵۰ بیت و ضرب‌المثل منظوم کلاسیک فارسی بدون کپی‌رایت**: ۵ مجموعه × ۳ سطح دشواری × ۱۰ بیت)، `SherYadetNareCommandsAndCodec` (`JBSY`)، `SherYadetNareStateMachine` (حالت `MISSING_WORD_CHOICE` ۳۰ ثانیه‌ای با راهنمای ۵۰/۵۰ و پاداش +۵ رگه برد، و حالت `PARTY_RECITE` ۴۵ ثانیه‌ای با راهنمای سرنخ و امتیازدهی داور)، ربات ۳ سطحی `SherYadetNareBot` و `SherYadetNareGamePlugin`.
  - افزودن `SherYadetNareEngineAndBankTest` (**۷/۷ موفق**).
- **فاز ۴۳B — رابط تذهیب فارسی، اثر هنری، راهنمای سریع ۱۵ بازی، Solo-AI #8، Pass-and-Play #13 و تورنمنت:**
  - افزودن `bg_card_sher_yadet_nare.xml`، پس‌زمینه `ILLUMINATED_POETRY_DIVAN`، راهنمای سریع ۱۵ بازی، `SherYadetNareVisuals.kt`، `SherYadetNareGameplayScreen.kt`، `SoloSherYadetNareSetupDialog.kt` و `PassAndPlaySherYadetNareRunner.kt`.
  - ثبت `sher_yadet_nare` به‌عنوان بازی #۱۵ در `DefaultGameRegistry`، #۸ در `SOLO_AI_GAME_OPTIONS` و #۱۳ در `PASS_AND_PLAY_GAME_SPECS` با اتصال به «جام دورهمی» و `CompletedMatchRecordExtractor` و هم‌ترازسازی ۱۲ فایل تست (از جمله ۷ آزمون بازیابی SQLite).
  - افزودن `SherYadetNareUiRobolectricTest` (**۴/۴ موفق**).
- **فاز ۴۳C — اتصال کامل LAN، تایمر همگام و آزمون TCP دو گره‌ای:**
  - افزودن هوک‌های حداقلی LAN و تایمر همگام در `SessionSnapshotBuilder.kt`، `SessionTimerCoordinator.kt` (`SyncedTimerKeys.SHER_YADET_NARE_TURN` و فرمان رهبرمحور `SherYadetNareCommand.ExpireTurnTimer`)، `LiveSessionRuntimeController.kt`، `JamBaziSessionManager.kt`، `SessionViewModel.kt`، `AppRoot.kt` (`LiveSessionScreenRoute`) و `RoomLobbyScreen.kt` (`lobby_sher_yadet_nare_summary`، مخفی‌سازی دکمه تنظیمات برای `sher_yadet_nare` و شبکه `chunked(4)` ۱۵ بازی).
  - افزودن `SherYadetNareLanSessionTest` (**۱/۱ موفق** — ۲ گره زنده `LiveSessionRuntimeController` روی TCP واقعی با تایمر همگام، همگام‌سازی راهنما، انتخاب‌ها، همگرایی، استخراج `PartyMatchRecord`/`PlayerMatchRecord` و بازگشت به لابی).
- **راستی‌آزمایی:** **۱۴۵ فایل `.kt` آزمون واحد/Robolectric / ۶۵۱ متد `@Test` (۶۵۱/۶۵۱ موفق در ۱۴۴ suite XML، ۰ خطا، ۰ ناموفق، ۰ ردشده)** + **۱ فایل `androidTest` / ۱ `@Test`**، `:app:compileReleaseKotlin` (**۰ خطا، ۰ هشدار**)، `:app:lintVitalRelease` (**موفق، ۰ خطا**)، `:app:lintDebug` (**۰ خطا، ۷۷ هشدار غیربحرانی**، ۰ هشدار جدید روی فایل‌های فاز ۴۳ شامل `bg_card_sher_yadet_nare.xml`)، `app-debug.apk` (**۵۱٬۴۷۶٬۴۶۲ بایت**)، **۰** مورد `rememberInfiniteTransition` در فایل‌های فاز ۴۳.

## [1.2.0-phase42] — فاز ۴۲ (A و B): حالت راوی اختیاری مافیا (God-Mode)

### افزوده‌شده و اصلاح‌شده
- **فاز ۴۲A — هسته خالص حالت راوی مافیا:**
  - پیاده‌سازی `MafiaNarratorModels.kt` و `MafiaNarratorEngine.kt` برای ۵ تا ۱۲ بازیکن (توزیع متوازن پدرخوانده/مافیا/دکتر/کارآگاه/تک‌تیرانداز اختیاری/شهروند، بذر پیش‌فرض `SecureRandom` و بذر قطعی آزمون، عبور خودکار نقش‌های شبانه حذف‌شده، سقف خودنجاتی دکتر، استعلام منفی پدرخوانده برای کارآگاه، قانون خطای شلیک تک‌تیرانداز، تفکیک گزارش صبح عمومی و یادداشت محرمانه راوی، رأی‌گیری روز و تشخیص برنده).
  - افزودن `MafiaNarratorEngineTest` (**۱۰/۱۰ موفق**) بدون تغییر در `MafiaStateMachine` بدون راوی، `LiveSessionRuntimeController`، Raft یا HPKE.
- **فاز ۴۲B — داشبورد Noir-Crimson، انتخابگر حالت Pass-and-Play و پل آمار/تورنمنت:**
  - پیاده‌سازی `MafiaNarratorVisuals.kt` و `MafiaNarratorScreen.kt` (۹ فاز کامل با کشوی نقش‌های `narrator_roles_peek_toggle` و یادداشت محرمانه صبح `narrator_private_notes_toggle` پنهان به‌صورت پیش‌فرض، ادغام معنایی `narrator_detective_result_badge`، شمارنده رأی ۴۸dp+ و بازپخش/خروج).
  - افزودن `PassAndPlayMafiaNarratorRunner.kt` (پرده حریم خصوصی هر صندلی در پخش نقش + یک پرده تحویل یک‌باره به راوی در ورود به شب ۱ + عبور خودکار در انصراف استعلام کارآگاه + تایمر منطقی گفتگو/دفاعیه)، اتصال به `PassAndPlayModelsAndDealers`، `PassAndPlaySessionController`، `PassAndPlayViewModel`، `PassAndPlayHostScreen` و `AppRoot`.
  - افزودن انتخابگر حالت مافیا در `PassAndPlaySetupSheet` (پیش‌فرض «بدون راوی (خودکار)»)، نکته راهنمای سریع `"mafia"` در `GameQuickGuideCatalog.kt` و استخراج رکوردهای گروهی (`PASS_AND_PLAY` / `GROUP_SHARED`) در `CompletedMatchRecordExtractor` برای «جام دورهمی».
  - افزودن `MafiaNarratorUiRobolectricTest` (**۴/۴ موفق** در `360×640dp`, `@Config(sdk = [36])`).
- **راستی‌آزمایی:** **۱۴۲ فایل `.kt` آزمون واحد/Robolectric / ۶۳۹ متد `@Test` (۶۳۹/۶۳۹ موفق در ۱۴۱ suite XML، ۰ خطا، ۰ ناموفق، ۰ ردشده)** + **۱ فایل `androidTest` / ۱ `@Test`**، `:app:compileReleaseKotlin` (**۰ خطا، ۰ هشدار**)، `:app:lintVitalRelease` (**موفق**)، `:app:lintDebug` (**۰ خطا، ۷۷ هشدار غیربحرانی**، ۰ هشدار جدید روی فایل‌های فاز ۴۲)، `app-debug.apk` (**۴۹٬۱۲۹٬۶۹۳ بایت**)، **۰** مورد `rememberInfiniteTransition` در فایل‌های فاز ۴۲.

## [1.2.0-phase41] — فاز ۴۱ (A، B و C): بازی چهاردهم «مار و پله» (کاتالوگ ۱۳→۱۴، Pass-and-Play ۱۱→۱۲، Solo-AI ۶→۷)

### افزوده‌شده و اصلاح‌شده
- **فاز ۴۱A — هسته خالص، تخته ۱۰×۱۰، ربات و کدک `JBSL`:**
  - پیاده‌سازی `SnakesAndLaddersStateMachine`، `SnakesAndLaddersBoard` (هندسه مارپیچی ۱۰×۱۰، ۸ پله، ۸ مار و ۸ خانه ویژه مجزا در حالت چالشی دورهمی: سپر ضد مار، تاس جایزه، جابه‌جایی تاکتیکی، توقف یک نوبت)، حالت‌های `CLASSIC` و `PARTY_CHALLENGE`، قوانین پایان `BOUNCE_BACK` / `EXACT_STAY`، سوختن نوبت با سه ۶ پیاپی، ربات ۳ سطحی قطعی `SnakesAndLaddersBot` و کدک باینری سخت‌گیرانه `JBSL`.
- **فاز ۴۱B — رابط تخته ۱۰×۱۰، اثر هنری، Solo-AI، Pass-and-Play، راهنمای سریع و تورنمنت:**
  - افزودن `bg_card_snakes_and_ladders.xml`، پس‌زمینه رومیزی، راهنمای سریع ۱۴ بازی، تخته ۱۰×۱۰ قفل‌شده LTR با `Compose Canvas` (`SnakesAndLaddersVisuals`، `SnakesAndLaddersGameplayScreen` با بنر شناور `zIndex(8f)` و پنجره جابه‌جایی تاکتیکی)، `SoloSnakesAndLaddersSetupDialog` و `PassAndPlaySnakesAndLaddersRunner`.
  - ثبت `snakes_and_ladders` به‌عنوان بازی #۱۴ در `DefaultGameRegistry`، #۱۲ در `PASS_AND_PLAY_GAME_SPECS` و #۷ در `SOLO_AI_GAME_OPTIONS` با اتصال به «جام دورهمی» و `CompletedMatchRecordExtractor`.
- **فاز ۴۱C — اتصال کامل LAN، خلاصه لابی و آزمون TCP واقعی:**
  - افزودن هوک‌های حداقلی LAN در `LiveSessionRuntimeController`، `SessionSnapshotBuilder`، `JamBaziSessionManager`، `SessionViewModel` و `AppRoot` (`LiveSessionScreenRoute`)، افزودن خلاصه فارسی `lobby_snakes_and_ladders_summary` در `RoomLobbyScreen` (و مخفی‌سازی دکمه ناسازگار تنظیمات اسم‌فامیل برای مار و پله)، و رفع هشدار `!!` غیرضروری در `MenschStateMachineTest.kt:292`.
  - افزودن `SnakesAndLaddersLanSessionTest` (**۱/۱ موفق** — ۲ گره زنده TCP در حالت `PARTY_CHALLENGE` با `RollDice`، `ChooseSwapTarget`، همگرایی `MATCH_FINISHED`، استخراج آمار و بازگشت به لابی).
- **راستی‌آزمایی:** **۱۴۰ فایل `.kt` آزمون واحد/Robolectric / ۶۲۵ متد `@Test` (۶۲۵/۶۲۵ موفق در ۱۳۹ suite XML، ۰ خطا، ۰ ناموفق، ۰ ردشده)**، `:app:compileReleaseKotlin` (**۰ خطا، ۰ هشدار**)، `:app:lintVitalRelease` (**موفق**)، `:app:lintDebug` (**۰ خطا، ۷۷ هشدار غیربحرانی**، بدون هیچ هشدار جدید در فاز ۴۱)، `app-debug.apk` (**۵۱٬۸۰۲٬۰۴۵ بایت**)، **۰** مورد `rememberInfiniteTransition` در فایل‌های فاز ۴۱.

## [1.2.0-phase40] — فاز ۴۰ (A، B و C): بازی سیزدهم «پانتومیم» (کاتالوگ ۱۲→۱۳ و Pass-and-Play ۱۰→۱۱)

### افزوده‌شده و اصلاح‌شده
- **فاز ۴۰A — هسته خالص، بانک واژگان و کدگذار `JBPM`:**
  - پیاده‌سازی `PantomimeModels.kt`، `PantomimeWordBank.kt` (**۲۴۰ عبارت فارسی یکتا و قابل اجرا** در ۸ دسته‌بندی × ۳ سطح دشواری ۱/۲/۳ امتیاز با تایمر هوشمند ۶۰/۹۰/۱۲۰ ثانیه)، `PantomimeCommandsAndCodec.kt` (کدک باینری `JBPM` با بررسی سخت‌گیرانه طول/مرز)، `PantomimeStateMachine.kt` و `PantomimeGamePlugin.kt`.
- **فاز ۴۰B — رابط تئاتر، Pass-and-Play، راهنمای سریع و اتصال به تورنمنت/آمار:**
  - افزودن تصویر اختصاصی تئاتر `bg_card_pantomime.xml`، پس‌زمینه مخملی و نورافکن، راهنمای سریع ۱۳ بازی، رابط کاربری ۶ مرحله‌ای RTL (`PantomimeVisuals.kt`، `PantomimeGameplayScreen.kt`)، و رانر `PassAndPlayPantomimeRunner.kt` با پرده حریم خصوصی و دکمه مخفی پیش‌فرض مشاهده واژه توسط مجری.
  - ثبت `pantomime` به‌عنوان بازی #۱۳ در `DefaultGameRegistry` و #۱۱ در `PASS_AND_PLAY_GAME_SPECS` با اتصال به «جام دورهمی» و `CompletedMatchRecordExtractor`.
- **فاز ۴۰C — اتصال کامل LAN، آزمون TCP ۴ گره‌ای و رفع رگرسیون‌ها:**
  - افزودن هوک‌های LAN در `LiveSessionRuntimeController`، `SessionSnapshotBuilder`، `SessionTimerCoordinator` (`SyncedTimerKeys.PANTOMIME_TURN`)، `SessionGameCommandHandler`، `JamBaziSessionManager` و `SessionViewModel`، به‌همراه استخراج `LiveSessionScreenRoute` در `AppRoot.kt` برای ماندن زیر سقف بایت‌کد ۶۴KB.
  - افزودن `PantomimeLanSessionTest` (**۱/۱ موفق** — ۴ گره واقعی TCP روی `127.0.0.1` با تأیید SAS، تعویض واژه، تایمر همگام، خطای غیر-مجری و استخراج آمار).
  - رفع رگرسیون نمایش خلاصه بازی در `RoomLobbyScreen.kt` (تفکیک `item("game_card")` از `item("game_summary_card")` با افزایش ردیف‌های ۱۳ بازی) و هم‌ترازسازی اسکرول در `HaftKhabisUiRobolectricTest`، `UnoUiRobolectricTest` و `ChaharBargUiRobolectricTest`.
  - رفع ۲ هشدار کامپایل Release در `PantomimeGamePlugin.kt:30` (`@DrawableRes`) و `PantomimeGameplayScreen.kt:633` (حذف `?.` اضافه).
- **راستی‌آزمایی:** **۱۳۷ فایل `.kt` آزمون واحد/Robolectric / ۶۰۹ متد `@Test` (۶۰۹/۶۰۹ موفق در ۱۳۶ suite XML، ۰ خطا، ۰ ناموفق، ۰ ردشده)**، `:app:compileReleaseKotlin` (**۰ خطا، ۰ هشدار**)، `:app:lintVitalRelease` (**موفق**)، `:app:lintDebug` (**۰ خطا، ۷۷ هشدار غیربحرانی**؛ +۱ پیشنهاد `VectorRaster` روی `bg_card_pantomime.xml`)، `app-debug.apk` (**۵۱٬۲۲۵٬۹۲۰ بایت**)، **۰** مورد `rememberInfiniteTransition` در فایل‌های فاز ۴۰.

## [1.2.0-phase39] — فاز ۳۹ (A و B): «جام دورهمی» (موتور، ذخیره‌سازی DataStore، رابط کاربری و اتصال Pass-and-Play)

### افزوده‌شده و اصلاح‌شده
- **فاز ۳۹A — موتور دامنه، امتیازدهی، سریال‌سازی و دوام DataStore:**
  - ایجاد `PartyTournamentModels.kt` و `PartyTournamentEngine.kt` با بازاستفاده از `PASS_AND_PLAY_GAME_SPECS` (`PassAndPlayGamePickerDialog.kt`) برای فیلتر دقیق سازگاری تعداد بازیکنان در ترکیب تورنمنت، تولید تصادفی ترکیب با `java.security.SecureRandom` و محاسبه رتبه‌بندی و سکوی قهرمانی.
  - افزودن ذخیره‌سازی اتمی آرشیو تورنمنت در `AppPreferencesKeys.kt`، `AppPreferences.kt`، `AppPreferencesRepository.kt`، `DataStoreAppPreferencesRepository.kt` و `InMemoryAppPreferencesRepository.kt` (بدون تغییر طرح Room یا وابستگی‌های Gradle).
  - افزودن `PartyTournamentEngineTest` (**۱۰/۱۰ موفق**).
- **فاز ۳۹B — رابط کاربری Compose و پل رفت‌وبرگشت Pass-and-Play:**
  - ایجاد `TournamentSharedUi.kt`، `TournamentRecordLegDialog.kt`، `PartyTournamentSetupScreen.kt` و `PartyTournamentHubScreen.kt` به‌همراه مسیرهای `TournamentSetup` و `TournamentHub` در `AppDestination.kt`.
  - اتصال بنر ورود «جام دورهمی» در `HomeScreen.kt` (`home_tournament_tile` و `home_tournament_active_badge` با `semantics(mergeDescendants = true) {}` و حفظ شبکه ۲×۲ `RoomActionsGrid`) و همگام‌سازی آرشیو در `HomeUiState.kt` / `HomeViewModel.kt`.
  - افزودن `lastFinishedMatchRecord` و `captureCurrentFinishedMatchRecord()` در `PassAndPlayViewModel.kt`، پارامترهای `isTournamentLeg` / `tournamentLegBadgeFa` و متن خروج «بازگشت به جدول جام» در `PassAndPlayHostScreen.kt` و هماهنگی رفت‌وبرگشت مراحل پایان‌یافته/نیمه‌تمام در `AppRoot.kt`.
  - افزودن `PartyTournamentUiRobolectricTest` (**۵/۵ موفق**).
- **راستی‌آزمایی:** **۱۳۴ فایل `.kt` آزمون واحد/Robolectric / ۵۹۷ متد `@Test` (۵۹۷/۵۹۷ موفق در ۱۳۳ suite XML، ۰ خطا، ۰ ناموفق، ۰ ردشده)**، `:app:compileReleaseKotlin` (**۰ خطا، ۰ هشدار**)، `:app:lintVitalRelease` (**`No issues found.`**)، `:app:lintDebug` (**۰ خطا، ۷۶ هشدار غیربحرانی**، بدون هشدار جدید)، `app-debug.apk` (**۴۹٬۲۰۰٬۱۰۲ بایت**).

## [1.2.0-phase38] — فاز ۳۸ (A و B): تفکیک آمار دورهمی، سخت‌سازی حذف `AndroidKeyStore` و راستی‌آزمایی ZXing برای QR

### افزوده‌شده و اصلاح‌شده
- **فاز ۳۸A — آمار دقیق تک‌گوشی، هم‌زمانی ثبت مسابقه و ظرفیت/بذر تصادفی ابزار دورهمی:**
  - افزودن `MatchOutcomeAttribution` (`PERSONAL_WIN` / `PERSONAL_LOSS` / `GROUP_SHARED`) و `participantNames` در `PlayerStatsAndAchievements.kt` و `CompletedMatchRecordExtractor.kt` با شمارنده‌های جداگانه شخصی/دورهمی و سازگاری عقب‌رو با JSON قدیمی؛ به‌روزرسانی ردیف تاریخچه و افزودن `Modifier.semantics(mergeDescendants = true) {}` روی نشان نتیجه در `PlayerProfileAndStatsScreen.kt`.
  - جایگزینی `collectLatest` با `collect` به‌همراه `Mutex` و `NonCancellable` در `PassAndPlayViewModel.kt` و `SessionViewModel.kt` تا ثبت آمار در خروج/شروع مجدد فوری بدون از دست رفتن یا تکرار تکمیل شود.
  - هم‌ترازسازی دقیق ظرفیت بازیکنان به تفکیک حالت اجرا در `SoloAiGamePickerDialog.kt`، `PartyOrganizerModels.kt` و `PartyOrganizerSheet.kt` (چهاربرگ تک‌نفره/تک‌گوشی فقط `{2, 4}`) و استفاده از بذر پیش‌فرض `SecureRandom` (`resolvePartyRandomSeed`) در ابزار دورهمی و `PassAndPlaySetupSheet`.
- **فاز ۳۸B — سخت‌سازی حذف کلید در `AndroidKeyStoreIdentityStore`، دقت ادبیات امنیتی و آزمون مستقل ZXing:**
  - افزودن `AndroidKeyStoreProvider` و `KeyDeletionResult` (`Deleted`، `MetadataDeletedKeyStoreUnavailable`، `MetadataDeleteFailed`، `HardwareDeleteFailed`) در `AndroidKeyStoreIdentityStore.kt` برای تفکیک صریح نبود ارائه‌دهنده در JVM/Robolectric (`NoSuchProviderException` / `KeyStoreException` ناشی از `NoSuchAlgorithmException`) از خطای واقعی حذف یا باقی‌ماندن alias سخت‌افزاری، همراه با متدهای `suspend` خارج از رشته UI (`*OffMain` روی `Dispatchers.IO`) و حفظ `commit()` هم‌گام و سازگاری فراخوان‌های پیشین.
  - شفاف‌سازی تفاوت صفرسازی بایت‌های خام (`seed`/`ephPriv`/`sharedSecret`/`salt`) با قطع مرجع `KeysetHandle` در `docs/SECURITY.md`.
  - افزودن وابستگی صرفاً تستی `testImplementation("com.google.zxing:core:3.5.3")` (بدون هیچ تغییر در وابستگی‌های تولیدی) و ایجاد `RoomInviteQrZxingTest` برای تأیید رمزگشایی کدهای فشرده `JB1-...`، متن‌های UTF-8 فارسی و آدرس‌های مستقیم LAN.
- **راستی‌آزمایی:** **۱۳۲ فایل `.kt` آزمون واحد/Robolectric / ۵۸۲ متد `@Test` (۵۸۲/۵۸۲ موفق در ۱۳۱ suite XML، ۰ خطا، ۰ ناموفق، ۰ ردشده)**، `:app:compileReleaseKotlin` (**۰ خطا، ۰ هشدار**)، `:app:lintVitalRelease` (**`No issues found.`**)، `:app:lintDebug` (**۰ خطا، ۷۶ هشدار غیربحرانی**؛ +۲ اطلاعیه صرفاً برای `zxing:core:3.5.3` تستی)، `app-debug.apk` (**۴۸٬۷۹۲٬۴۵۷ بایت**).

## [1.2.0-phase37c] — فاز ۳۷C: گسترش Pass-and-Play آفلاین از ۶ به ۱۰ بازی (کدنیمز، اونو، هفت خبیث و چهاربرگ)

### افزوده‌شده و اصلاح‌شده
- **رانرهای ماژولار (`PassAndPlayCardAndCodenamesRunners.kt`) و اتصال به میزبان (`PassAndPlaySessionController.kt`, `PassAndPlayHostScreen.kt`, `PassAndPlayGamePickerDialog.kt`):**
  - افزودن **کدنیمز** (`۴..۱۰` نفر؛ قفل حریم خصوصی فقط در `SPYMASTER_CLUE` و مقدار سخت‌گیرانه `localCodenamesKeycard = null` در `OPERATIVE_GUESS`)، **اونو** (`۲..۸` نفر)، **هفت خبیث** (`۲..۶` نفر) و **چهاربرگ** (**دقیقاً ۲ یا ۴ نفر** با `allowedPlayerCounts = listOf(2, 4)` و رد صریح هر تعداد دیگر با `IllegalArgumentException`).
  - بازاستفاده کامل از ماشین‌های وضعیت، مهروموم‌کننده HPKE و صفحات واقعی فاز ۳۷A/37B، همراه با `SeatHandoffTracker` یکنواخت، دست‌های کاملاً خالی هنگام قفل و صفرسازی `salt` در `clearSecrets()`.
  - رفع ۲ هشدار smart-cast در `PassAndPlayCardAndCodenamesRunners.kt` (خطوط ۳۳۰ و ۶۰۳) و ۱ هشدار در `PassAndPlayExpandedGamesTest.kt:130`؛ تأیید پشتیبانی پیشین ثبت آمار هر ۴ بازی در `PassAndPlayViewModel` و `CompletedMatchRecordExtractor`.
- **آزمون‌ها:** افزودن `PassAndPlayExpandedGamesTest` (**۶/۶**) و گسترش `PassAndPlayUiRobolectricTest` (**۷/۷**) و `HomeShellRobolectricTest` (**۱۱/۱۱**).
- **راستی‌آزمایی:** **۱۳۱ فایل `.kt` آزمون واحد/Robolectric / ۵۷۰ متد `@Test` (۵۷۰/۵۷۰ موفق در ۱۳۰ suite XML، ۰ خطا، ۰ ناموفق، ۰ ردشده)**، `:app:compileReleaseKotlin` (**۰ خطا، ۰ هشدار**)، `:app:lintDebug` (**۰ خطا، ۷۴ هشدار**)، `:app:compileReleaseJavaWithJavac` / `:app:mergeDexRelease` / `:app:lintVitalRelease` / `:app:assembleDebug` (**موفق**)، `app-debug.apk` (**۴۹٬۳۵۲٬۲۵۱ بایت**).

## [1.2.0-phase37] — فاز ۳۷ (A و B): اصلاحات واقعی دستگاه در اونو، هفت خبیث، حکم، چهاربرگ، منچ، خفاشی، تنظیمات سریع و جزئیات بازی

### اصلاح‌شده و بهبودیافته
- **فاز ۳۷A — اونو و هفت خبیث (`Uno*`, `HaftKhabis*`, `CardTabletopComponents.kt`, `GameBackdropScaffold.kt`):**
  - رفع کدرشدن رنگ کارت‌های اونو و بازطراحی کلاسیک متل (بیضی مورب ۲۶- درجه، میز شعاعی بدون کادر، بادبزن تک‌ردیفه با `key(slotRef)`، نمایش بدون برش کارت‌های صندلی بالا و رفع BiDi شمارش کارت/امتیاز).
  - انتقال هفت خبیث به فرش قرمز ایرانی مشترک (`bg_chahar_barg_crimson_carpet`)، اصلاح برچسب‌های فارسی (`راند ۱`، `برداشت کارت` / `۱۷ برگ`) و جای‌گذاری `specialTagFa` در پایین-وسط کارت.
  - هم‌گام‌سازی انتظار پس‌زمینه مشترک در `Phase19BackdropAndDealingTest.kt` و رفع خطای تورفتگی Lint (`SuspiciousIndentation`) در `CardTabletopComponents.kt:233`.
- **فاز ۳۷B — حکم، چهاربرگ، منچ، خفاشی، تنظیمات سریع و جزئیات بازی:**
  - **حکم (`HokmGameplayScreen.kt`):** جایگزینی اسکرول افقی با `FannedCardsRow` تک‌ردیفه با اندازه پویا (`W <= 2*available/(N+1) - 2dp` برای حفظ مرکز لمس آزاد روی تمام ۱۳ کارت)، تغییر اتمسفر پیش‌فرض به `ROYAL_BURGUNDY (0.22f)` برای حفظ فرش قرمز، حذف برش کارت‌های بالا، شکستن ۲ خطی نوار «آخرین حرکت» و افزودن جایگاه‌های کم‌رنگ ۴ صندلی وسط میز.
  - **چهاربرگ (`ChaharBargGameplayScreen.kt`):** حذف برش کارت‌های بالا، تفکیک متن `cb_wave_badge` (`دور ۱/۲` • `دست X`) برای رفع BiDi، افزایش فاصله نشان سور از کارت امتیاز، کنتراست واضح برای دکمه غیرفعال «جمع (۰)» و تفکیک هایلایت آبی-فیروزه‌ای (`0xFF38BDF8`) «آخرین حرکت» از کادر طلایی جمع ۱۱.
  - **منچ (`MenschGameplayScreen.kt`):** انتقال `momentBannerInfo` به لایه شناور `zIndex(8f)` داخل باکس تخته برای حذف پرش عمودی هنگام آوردن ۶ یا زدن مهره، با حفظ مختصات لمس LTR.
  - **خفاشی (`KhafashiVisuals.kt`, `KhafashiGameplayScreen.kt`):** افزایش فضای بالای محتوای `KhafashiCardFrame` و کوچک/بالاتر بردن هلال ماه و بال برای جلوگیری از برخورد با متن RTL، شفاف‌سازی «مأموریت بازشده: X از Y» و تراز مرکزی نوار بازیکنان.
  - **تنظیمات سریع و جزئیات بازی (`InGameQuickSettingsSheet.kt`, `GameDetailScreen.kt`, `AppRoot.kt`):** افزودن `navigationBarsPadding()` و فاصله انتهایی در شیت تنظیمات، و افزودن دکمه «بازی روی یک گوشی («نام بازی»)» (`game_detail_pass_and_play_button`) متصل به `PassAndPlaySetupSheet` برای هر ۶ بازی Pass-and-Play.
- **راستی‌آزمایی:** **۱۳۰ فایل `.kt` آزمون واحد/Robolectric (۲۷۵ `main` + ۱۳۰ `test` = ۴۰۵ کل) / ۵۶۰ متد `@Test` (۵۶۰/۵۶۰ موفق در ۱۲۹ suite XML، ۰ خطا، ۰ ناموفق، ۰ ردشده)**، `:app:compileReleaseKotlin` (**۰ خطا، ۰ هشدار**)، `:app:lintDebug` (**۰ خطا، ۷۴ هشدار**)، `:app:compileReleaseJavaWithJavac` / `:app:mergeDexRelease` / `:app:lintVitalRelease` / `:app:assembleDebug` (**موفق**)، `app-debug.apk` (**۴۹٬۳۴۸٬۸۷۱ بایت**).

## [1.2.0-phase36] — فاز ۳۶ (A و B): ممیزی امنیت و فریم‌بندی شبکه، پرچم اختیاری R8 و راستی‌آزمایی واقعی ProGuard

### اصلاح‌شده و افزوده‌شده
- **فاز ۳۶A — ممیزی امنیت، ضدنشت و سخت‌سازی فریم‌بندی شبکه:**
  - اعتبارسنجی `UNEXPECTED_SEALED_CARD_KEYS` در `MafiaStateMachine` و `SpyStateMachine` به‌همراه `EMPTY_DEALER_REVEAL_ENVELOPE` در جاسوس و کپی انحصاری `activeIds`.
  - صفرسازی بایت‌های `salt` در `clearSecrets()` (`PassAndPlayModelsAndDealers.kt`)، `MafiaLifecycleDriver.kt` و `SpyLifecycleDriver.kt`.
  - قفل فوری و بدون انیمیشن سپر حریم خصوصی (`EnterTransition.None togetherWith ExitTransition.None`) هنگام ورود به `targetState == true` در `PassAndPlayHostScreen.kt`.
  - افزودن گاردهای طول پیش از تخصیص حافظه (`bais.available()` / `buffer.remaining()`) و رمزگشایی سخت‌گیرانه UTF-8 (`CodingErrorAction.REPORT`) در `RaftRpcBinaryCodec.kt`، `LengthPrefixedFrameStream.kt` (`TransportWirePacketCodec`)، `SecureFrameAndChannel.kt` (`SecureFrameCodec`)، `SessionModelsAndWire.kt` (`EncryptedSessionMessageCodec`)، `LanDiscoveryAdapters.kt` (`LanDiscoveryPacketCodec`)، `TransportModels.kt` (`CompactJoinCode` با سقف ۲۵۶ کاراکتر)، `RoomInviteQrCode.kt` (`RoomInviteQrPayload` با سقف ۵۱۲ کاراکتر) و `GameSessionEngine.kt` (`GameBinaryReader.readStringMap`).
  - افزودن `MafiaAndSpySecurityAuditTest` (**۴ آزمون**) و `NetworkFramingAndProtocolSecurityTest` (**۵ آزمون**).
- **فاز ۳۶B — پرچم اختیاری R8، اجرای واقعی `:app:minifyReleaseWithR8` و سخت‌سازی `app/proguard-rules.pro`:**
  - افزودن ویژگی Gradle `jambazi.enableMinify` (پیش‌فرض `false`) متصل به `isMinifyEnabled` و `isShrinkResources` در `buildTypes.release` داخل `app/build.gradle.kts` بدون دست‌زدن به `applicationId`، وابستگی‌ها یا `signingConfigs`.
  - حذف قاعده بیش‌ازحد گسترده `-dontwarn com.google.crypto.tink.**` و افزودن قواعد `keep` برای `enum` در پکیج‌های `com.example.governance.**`، `com.example.raft.**`، `com.example.security.**` و `com.example.transport.**` به‌همراه `-keepclassmembers enum com.example.raft.model.RaftLogEntryType { <fields>; }` (جهت پوشش واقعی `RaftLogEntryType.valueOf(...)` در `RaftRpcBinaryCodec.kt:188`).
  - راستی‌آزمایی واقعی `:app:minifyReleaseWithR8 -Pjambazi.enableMinify=true`: موفق، بدون `missing_rules.txt`، `mapping.prt` (**۹٬۵۹۱٬۹۹۸ بایت**) و تک‌DEX `classes.dex` (**۸٬۷۰۲٬۷۹۲ بایت**).
- **راستی‌آزمایی:** **۱۳۰ فایل `.kt` آزمون واحد/Robolectric / ۵۵۸ متد `@Test` (۵۵۸/۵۵۸ موفق در ۱۲۹ suite XML، ۰ خطا، ۰ ناموفق، ۰ ردشده)**، `:app:compileReleaseKotlin` (**۰ خطا، ۰ هشدار**)، `:app:lintDebug` (**۰ خطا، ۷۴ هشدار**)، `app-debug.apk` (**۴۹٬۶۷۵٬۵۷۶ بایت**)، **۰** مورد جدید `rememberInfiniteTransition`.

## [1.2.0-phase35] — فاز ۳۵ (A و B): آموزش سریع تصویری ۱۲ بازی و ابزار هوشمند دورهمی

### افزوده‌شده و اصلاح‌شده
- **فاز ۳۵A — آموزش سریع تصویری («آموزش سریع بازی»):**
  - افزودن `GameQuickGuideCatalog.kt` (۱۲ بازی با ۳ تا ۴ گام، مثال، نکته حرفه‌ای و آزمونک تک‌سؤالی منطبق با ماشین‌های وضعیت واقعی) و `GameQuickGuideSheet.kt` (مودال تمام‌فارسی RTL با نمودارهای برداری `Compose Canvas`).
  - افزودن ورودی با آیکون `Icons.AutoMirrored.Filled.MenuBook` در `RoomLobbyScreen`، `PassAndPlaySetupSheet`، `InGameQuickSettingsSheet`، `LiveSessionScreen`، `PassAndPlayHostScreen` و `GameDetailScreen`.
  - افزودن `GameQuickGuideCatalogTest` (۲ آزمون) و `GameQuickGuideRobolectricTest` (۵ آزمون).
- **فاز ۳۵B — ابزار هوشمند دورهمی (`Smart Party Organizer`):**
  - افزودن `PartyOrganizerModels.kt` شامل `SavedPartyRoster`، کدک JSON فارسی بدون وابستگی خارجی (`SavedPartyRostersJsonCodec` با سقف ۱۲ جمع و بازیابی ایمن)، `PartyGamePickerEngine` (فیلتر تعداد بازیکن و حالت اجرا بدون تکرار فوری) و `PartyShuffleEngine` (بُر زدن قطعی Fisher-Yates، انتخاب شروع‌کننده و تیم‌بندی متوازن ۲ تا ۴ تیم).
  - اتصال ذخیره‌سازی جمع‌ها در `AppPreferencesKeys`، `AppPreferences`، `AppPreferencesRepository` (متدهای پیش‌فرض سازگار با عقب)، `DataStoreAppPreferencesRepository`، `InMemoryAppPreferencesRepository`، `HomeUiState` و `HomeViewModel` (بدون هیچ تغییر در طرح Room).
  - افزودن `PartyOrganizerSheet.kt` (تب «چه بازی‌ای بکنیم؟» با پیوند مستقیم به آموزش سریع و شروع بازی + تب «قرعه‌کشی و تیم‌بندی» با کارت ذخیره درون‌صفحه‌ای بدون تداخل دیالوگ) و اتصال به `HomeScreen` (`home_party_organizer_button` در `FlowRow` ایمن برای عرض `360dp`)، `AppRoot` و `PassAndPlaySetupSheet` (`pnp_saved_rosters_row`، `pnp_shuffle_order_button`، `pnp_save_roster_button`).
  - جابه‌جایی `lobby_quick_guide_button` به زیر بنر هشدار/حداقل بازیکن در `RoomLobbyScreen` برای حفظ دیدپذیری هم‌زمان خلاصه بازی و پیام راهنما در صفحه‌های باریک.
  - افزودن `PartyOrganizerModelsTest` (۵ آزمون خالص JVM) و `PartyOrganizerRobolectricTest` (۴ آزمون `360×640` RTL).
- **راستی‌آزمایی:** **۱۲۸ فایل `.kt` آزمون واحد/Robolectric / ۵۴۹ متد `@Test` (۵۴۹/۵۴۹ موفق در ۱۲۷ suite XML، ۰ خطا، ۰ ناموفق، ۰ ردشده)**، `:app:compileReleaseKotlin` (**۰ خطا، ۰ هشدار**)، `:app:lintDebug` (**۰ خطا، ۰ بحرانی، ۷۴ هشدار**)، `app-debug.apk` (**۴۸٬۹۶۹٬۳۱۳ بایت**)، **۰** مورد جدید `rememberInfiniteTransition`.

## [1.2.0-phase34] — فاز ۳۴ (A و B): پروفایل و دستاوردهای آفلاین، رفع انتقال زنجیره برد و بنچمارک آماری ۶ موتور ربات

### افزوده‌شده و اصلاح‌شده
- **فاز ۳۴A — پروفایل آفلاین بازیکن، آمار، تاریخچه یکپارچه و ۸ دستاورد:**
  - افزودن `PlayerStatsAndAchievements.kt` و `PlayerProfileAndStatsScreen.kt` با ذخیره‌سازی سبک JSON در DataStore (بدون هیچ تغییر در طرح Room)، پشتیبانی از حالت‌های `SOLO_AI`، `LOCAL_NETWORK` و `PASS_AND_PLAY` و سقف نگهداری ۲۰۰ رکورد اخیر به‌همراه شمارنده‌های مادام‌العمر.
  - افزودن `PlayerStatsAndAchievementsTest` و `PlayerProfileAndStatsRobolectricTest` و اتصال به `HomeScreen`، `AppDestination`، `AppRoot`، `SessionViewModel`، `PassAndPlayViewModel` و `CompletedMatchRecordExtractor`.
- **فاز ۳۴B — رفع مرز حذف ۲۰۰ رکورد، رفع باگ قطعیت اونو و تنظیم تاکتیکی ربات‌ها:**
  - افزودن `evictedTrailingWinStreak` (فیلد JSON `"ts"` با مقدار پیش‌فرض `0`) به `PlayerLifetimeCounters` جهت حفظ زنجیره برد در مرز حذف رکورد ۲۰۰ام + آزمون مرزی در `PlayerStatsAndAchievementsTest`.
  - رفع عدم قطعیت میان-JVM در `UnoBotAi.kt` (`e.card.hashCode()` ← `e.card.color.ordinal * 41 + e.card.value.ordinal`).
  - تنظیم تاکتیکی `HARD` و `MEDIUM` در هر ۶ ربات (`DotsAndBoxesBotAi`، `HokmBotAi`، `ChaharBargBotAi`، `UnoBotAi`، `HaftKhabisBotAi`، `MenschBotAi`) به‌طوری که در تمام ۶ بازی `HARD > MEDIUM > EASY` باشد و آزمون‌های قبلی بدون تغییر پاس شوند.
  - افزودن `BotDifficultyStatisticalBenchmarkTest` (**۲٬۱۶۰ مسابقه واقعی** جابه‌جایی صندلی، ۰ حرکت غیرقانونی، **۶٫۸۹۶ ثانیه** در مجموعه کامل):
    - `dots_and_boxes`: `100.0%` / `100.0%` / `100.0%`
    - `hokm`: `80.8%` / `75.0%` / `61.7%`
    - `chahar_barg`: `84.2%` / `80.0%` / `65.0%`
    - `uno`: `79.2%` / `72.5%` / `57.5%`
    - `haft_khabis`: `70.0%` / `61.7%` / `56.7%`
    - `mensch`: `68.3%` / `63.3%` / `67.5%`
  - رفع تنها هشدار کامپایل Release (`localPlayerId != null &&` اضافه در `CompletedMatchRecordExtractor.kt:129`).
- **راستی‌آزمایی:** **۱۲۴ فایل `.kt` آزمون واحد/Robolectric / ۵۳۳ متد `@Test` (۵۳۳/۵۳۳ موفق در ۱۲۳ suite XML، ۰ خطا، ۰ ناموفق، ۰ ردشده)**، `:app:compileReleaseKotlin` (**۰ خطا، ۰ هشدار**)، `:app:lintDebug` (**۰ خطا، ۰ بحرانی، ۷۴ هشدار**)، `app-debug.apk` (**۴۸٬۹۶۹٬۳۱۳ بایت**).

## [1.2.0-phase33] — فاز ۳۳ (A و B): دوام هم‌گام کلیدها، `PassAndPlayViewModel`، تفکیک QR دعوت، دیکودر مستقل ISO/IEC 18004 و سخت‌سازی CI

### اصلاح‌شده و افزوده‌شده
- **فاز ۳۳A — پایداری، امنیت و تایمرهای Pass-and-Play:**
  - بازگرداندن ذخیره هم‌گام و بررسی‌شده `commit()` (با `@SuppressLint("ApplySharedPref")` و توضیح فنی) در `deleteIdentity()`، `deleteHpkeKeyPair()` و `createHardwareBackedEcdsaP256()` داخل `AndroidKeyStoreIdentityStore.kt` برای تضمین دوام فوری حذف و متادیتای کلید.
  - انتقال `PassAndPlaySessionController` از Compose `remember {}` به `PassAndPlayViewModel` با ثبت حداقل متادیتای غیرحساس در `SavedStateHandle`، دیالوگ اطلاع‌رسانی پس از مرگ فرآیند (`pnp_process_death_notice`) و پاک‌سازی در `onCleared()`.
  - افزودن تیکینگ یکنواخت مبتنی بر چرخه‌حیات (`repeatOnLifecycle(RESUMED)` و `SystemClock.elapsedRealtime()`) در `PassAndPlayHostScreen` و اجرای محدود/بدون تکرار انقضای ددلاین‌های مافیا و جاسوس (`MAFIA_PHASE`، `SPY_DISCUSSION`، `SPY_VOTE`) در `PassAndPlaySessionController` با توقف هنگام قفل حریم خصوصی.
- **فاز ۳۳B — پروتکل QR دعوت، راستی‌آزمایی مستقل و CI:**
  - تفکیک `RoomInviteQrPayload` به دو نوع `CompactCode` (`JB1-...`) و `DirectEndpoint` (`jambazi://join?host=...&port=...[&room=...]`) در `RoomInviteQrCode.kt`، نمایش برچسب و اسنک‌بار متمایز و پنهان‌کردن دکمه QR در نبود داده معتبر در `RoomLobbyScreen`، ترجمه آدرس در `SessionViewModel.joinByManualCodeOrAddress` و راهنمای زنده پارس (`manual_join_parsed_hint`) در `CreateAndJoinRoomScreens`.
  - افزودن دیکودر مستقل تمام‌کوتلین و بدون وابستگی خارجی ISO/IEC 18004 (`RoomInviteQrIndependentDecoderTest` — ۶ آزمون) شامل رمزگشایی تمام نسخه‌های **۱ تا ۱۰** (کمینه و بیشینه ظرفیت، فارسی UTF-8، آزمون خرابی داده و وارونه‌سازی فرمت) به‌همراه ۳ آزمون جدید در `RoomLobbyQrRobolectricTest`.
  - اصلاح `.github/workflows/android-ci.yml`: جداسازی بررسی‌های بدون امضای Release از ساخت امضاشده (`KEYSTORE_BASE64`، `STORE_PASSWORD`، `KEY_PASSWORD` با `keyAlias = "upload"` و حذف امن keystore موقت) و آپلود گزارش‌های XML/HTML آزمون‌ها با `if: always()`.
- **راستی‌آزمایی:** **۱۲۱ فایل `.kt` آزمون واحد/Robolectric / ۵۲۱ متد `@Test` (۵۲۱/۵۲۱ موفق در ۱۲۰ suite XML، ۰ خطا، ۰ ناموفق، ۰ ردشده)**، `:app:compileReleaseKotlin` (**۰ خطا، ۰ هشدار**)، `:app:lintDebug` (**۰ خطا، ۷۴ هشدار، ۰ `ApplySharedPref`**).

## [1.2.0-phase27-32] — فازهای ۲۷ تا ۳۲ (اصلاحات دستگاه واقعی، QR آفلاین، Pass-and-Play، Canvas، هوش مصنوعی و سخت‌سازی انتشار)

### افزوده‌شده و بهبودیافته
- **فاز ۲۷ — رفع اشکالات واقعی گیم‌پلی و ریتم بازی‌های کارتی:**
  - رفع باگ آینه‌ای شدن لمس RTL در **منچ** با مختصات یکپارچه `LayoutDirection.Ltr` + `Alignment.TopStart` + `.absoluteOffset`.
  - رفع تراز راست‌چین کارت‌های وسط میز در **حکم** با وسط‌چین LTR.
  - تنظیم ریتم ربات‌های کارتی (`SLOW`/`NORMAL`/`FAST`)، برجسته‌سازی «آخرین حرکت» و افزودن نگهداشت کارت پایانی پیش از صفحه نتایج (`rememberPostMatchResultsHold` و `PostMatchFinalCardHoldOverlay`) در حکم، چهاربرگ، اونو و هفت خبیث.
- **فاز ۲۸ — بازطراحی `HomeScreen`، `RoomLobbyScreen` و QR دعوت آفلاین:**
  - چیدمان ۲×۲ بالای `HomeScreen` و کاتالوگ ۲×۲ به ترتیب محبوبیت ۱۲ بازی، ارتقای بصری `RoomLobbyScreen` و افزودن مولد/کارت QR تمام‌کوتلین و بدون وابستگی خارجی مطابق ISO/IEC 18004 (نسخه‌های ۱ تا ۱۰، سطح EC-M) در `RoomInviteQrCode`.
- **فاز ۲۹ — دورهمی تک‌گوشی آفلاین (`بازی روی یک گوشی` / Pass-and-Play):**
  - پشتیبانی آفلاین بدون شبکه برای ۶ بازی (`mensch`، `dots_and_boxes`، `mafia`، `spy`، `khafashi`، `yogi`) با بازاستفاده کامل از `*StateMachine`ها و صفحات Compose واقعی به‌همراه سپر حریم خصوصی HPKE درون‌حافظه‌ای (`PassDeviceHandoffOverlay`).
- **فاز ۳۰ (A و B) — بازطراحی بصری تمام‌برداری با `Compose Canvas`:**
  - بازطراحی اونو (کارت‌های بیضی مورب و دسته سه‌کارته) و منچ (تخته گردویی، مهره‌های براق سه‌بعدی و تاس لبه‌دار سه‌بعدی) در فاز ۳۰A؛ اسم فامیل (دفتر خط‌دار فارسی و مهر حرف)، کدنیمز (کارت‌های پرونده و مهر جاسوسی)، یوگی (کارت‌های مصور رومیزی) و خفاشی (قاب‌های شبانه مهتابی) در فاز ۳۰B.
- **فاز ۳۱ — سطح هوش مصنوعی قطعی (`BotDifficulty`) و شخصی‌سازی زنده میز بازی:**
  - افزودن ۳ سطح `EASY` / `MEDIUM` / `HARD` بذرپذیر روی هر ۶ بازی ربات‌دار (`Hokm`، `ChaharBarg`، `Uno`، `HaftKhabis`، `Mensch` و `DotsAndBoxes`).
  - گسترش `AppPreferences` و `InGameQuickSettingsSheet` (سرعت، سطح هوش مصنوعی، `TableThemeOverride` با حفظ `VICTORY_GOLD`، `GlobalCardBackTheme`، `largeCardMode`، صدا و لرزش) در گیم‌پلی، Pass-and-Play، `SoloAiGamePickerDialog` و `RoomLobbyScreen`.
  - افزودن `BotDifficultyDeterministicTest` (۶ آزمون) و `CustomizationAndBotDifficultyRobolectricTest` (۵ آزمون).
- **فاز ۳۲ — سخت‌سازی انتشار، پاک‌سازی Lint و راستی‌آزمایی نهایی:**
  - سخت‌سازی `app/proguard-rules.pro` (Tink shaded protobuf، `JamBaziDatabase`، `RoomRaftStorage`، `androidx.room.**` و `enum values()/valueOf()`).
  - رفع ۷ هشدار ایمن Lint (`RedundantLabel` در `AndroidManifest.xml` و `ApplySharedPref:3` + `UseKtx:3` در `AndroidKeyStoreIdentityStore.kt`) — کاهش هشدارها از **۸۱ → ۷۴** با **۰ خطا**.
  - پاک‌سازی کلیدهای HPKE موقت و کش نقش‌ها در `PassAndPlayMafiaDealer.clearSecrets()` / `PassAndPlaySpyDealer.clearSecrets()` هنگام خروج/بازنشانی (`clearState()` / `clearSession()`).
  - راستی‌آزمایی کامل: **۱۱۹ فایل `.kt` آزمون واحد/Robolectric / ۵۰۴ متد `@Test` (۵۰۴/۵۰۴ موفق در ۱۱۸ suite XML)** + **۱ `androidTest` / ۱ متد `@Test`**، `:app:compileReleaseKotlin` با **۰ خطا و ۰ هشدار**، موفقیت `compileReleaseJavaWithJavac`، `mergeDexRelease`، `lintVitalRelease` و `assembleDebug` (`48,591,257` بایت). طول `LiveSessionRuntimeController.kt`: **۲٬۹۰۰ خط**.

## [1.2.0-phase25-26] — فاز ۲۵ («مافیا بدون راوی») و فاز ۲۶ (کیت بصری مشترک میز بازی)

### افزوده‌شده و بهبودیافته
- **فاز ۲۵ — بازی دوازدهم «مافیا بدون راوی» (`com.example.game.mafia.*`, `MafiaLifecycleDriver.kt`, `com.example.ui.mafia.*`):**
  - ثبت `MafiaGamePlugin` در `DefaultGameRegistry.create()` (مجموع **۱۲ بازی**: ۶ بازی ربات‌دار + ۶ بازی چندنفره انسانی) برای **۵ تا ۱۲ بازیکن**.
  - پیاده‌سازی موتور قطعی، کدگذار باینری و تولید قرعه با نقش‌های مهروموم‌شده با **HPKE**، اقدامات شبانه هم‌اندازه مهروموم‌شده، گزارش‌های محرمانه کارآگاه و گذر خودکار مراحل راوی.
  - اتصال به نشست زنده: `MafiaLifecycleDriver` (نهمین درایور چرخه حیات)، `SyncedTimerKeys.MAFIA_PHASE` در `SessionTimerCoordinator`، **۷ اکشن جدید** در `SessionGateway`/`SessionGameCommandHandler` (`acknowledgeMafiaRoleSeen`، `advanceMafiaDiscussion`، `castMafiaDayVote`، `finishMafiaDefense`، `castMafiaEliminationVote`، `submitMafiaNightAction`، `advanceMafiaMorningReport`) — طول `LiveSessionRuntimeController.kt`: **۲٬۸۹۵ خط**.
  - افزودن ۵ مجموعه آزمون جامع مافیا: `MafiaStateMachineAndConfidentialityTest` (۷)، `MafiaLifecycleDriverTest` (۳)، `MafiaSqliteConfidentialityAndRecoveryRobolectricTest` (۲)، `MafiaLoopbackTcpIntegrationTest` (۱ — خوشه ۵ گره‌ای TCP) و `MafiaUiRobolectricTest` (۹).
- **فاز ۲۶ — کیت بصری مشترک میز بازی (`app/src/main/java/com/example/ui/components/GameTableVisuals.kt`):**
  - افزودن و یکپارچه‌سازی `GameTableAtmosphere`، `GameAtmosphericBackdrop`، `GameAtmosphereOverlay`، `GamePhaseTimerPill`، `CompactGamePhaseTimerPill`، `GameMomentBanner`، `HoldToRevealSecretCard`، `MatchVictoryHeader` و `Modifier.playableCardLift` (همگی با انیمیشن‌های محدود؛ صفر مورد جدید `rememberInfiniteTransition`).
  - **فاز ۲۶A:** ارتقای بصری ۴ بازی کارتی اصلی (`حکم`، `چهاربرگ`، `اونو` و `هفت خبیث`).
  - **فاز ۲۶B:** ارتقای بصری ۴ بازی تخته‌ای و دورهمی (`منچ`، `نقطه و خط`، `جاسوس` و `کدنیمز`) و بهینه‌سازی ارتفاع `MatchVictoryHeader` و کارت خلاصه افشای `جاسوس` برای صفحه‌های فشرده.
- **ممیزی و راستی‌آزمایی نهایی:**
  - رفع هشدار اضافه `&& report != null` در `MafiaPhasePanels.kt:1050` — اکنون `:app:compileReleaseKotlin` با **۰ خطا و ۰ هشدار**.
  - راستی‌آزمایی کامل مخزن: **۱۱۲ فایل `.kt` آزمون واحد/Robolectric / ۴۷۰ متد `@Test` (۴۷۰/۴۷۰ موفق در ۱۱۱ suite XML)** + **۱ `androidTest` / ۱ متد `@Test`**، `:app:lintDebug` با **۰ خطا و ۷۷ هشدار غیربحرانی**، و ساخت موفق `compileReleaseJavaWithJavac`، `mergeDexRelease`، `lintVitalRelease` و `assembleDebug` (`48,192,166` بایت).

## [1.2.0-maintenance] — بازآرایی کنترلر نشست، انتخابگر ۶ بازی هوش مصنوعی، سخت‌سازی CI و هم‌گام‌سازی مستندات

### افزوده‌شده و بهبودیافته
- **کاتالوگ ۱۱ بازی و انتخابگر تک‌نفره (`SoloAiGamePickerDialog.kt`, `HomeScreen.kt`, `AppRoot.kt`):** جایگزینی اکشن مستقیم «چهاربرگ» با انتخابگر پیمایشی هر ۶ بازی دارای هوش مصنوعی (`حکم، منچ، چهاربرگ، هفت خبیث، اونو، نقطه و خط`) و اصلاح بریدگی افقی دکمه‌ها در دیالوگ‌های تک‌نفره برای عرض‌های باریک گوشی.
- **بازآرایی کنترلر نشست (`com.example.session.*` — کاهش `LiveSessionRuntimeController.kt` از ~۶٬۵۰۳ به ۲٬۸۱۰ خط):**
  - استخراج `session/snapshot/SessionSnapshotBuilder.kt` (ساخت خالص و بدون اثر جانبی `LiveSessionUiSnapshot`).
  - استخراج `session/social/SessionSocialManager.kt` (مدیریت actor-confined چت، واکنش‌ها، کل‌کل‌های رومیزی و انقضای TTL).
  - استخراج `session/games/SessionBotCoordinator.kt` (زمان‌بندی نوبت ربات، کول‌داون ایموت و حذف قدیمی‌ترین کلیدهای `triggeredBotEmoteKeys` با سقف FIFO ۱۲۸).
  - استخراج `session/games/SessionGameCommandHandler.kt` (اعتبارسنجی، تولید `ActionId` و رمزگذاری باینری ۴۹ فرمان بازی‌ها).
  - استخراج `session/runtime/SessionTimerCoordinator.kt` (محاسبه تایمرهای همگام‌شده و انقضای تایمرهای منطقی در رهبر).
  - استخراج `session/games/lifecycle/CardGameBotPacing.kt` و ۸ درایور چرخه حیات بازی (`DotsAndBoxes`, `Mensch`, `Uno`, `HaftKhabis`, `ChaharBarg`, `Hokm`, `Spy`, `Codenames`).
- **سخت‌سازی هم‌زمانی، شبکه و رفع هشدارها:**
  - بستن پنجره رقابت `shutdown()` / `onActor()` با رد فوری درخواست‌های بیرونی پس از `isShutDown == true` و جداسازی مسیر پاک‌سازی `onActorForShutdown()`.
  - جایگزینی `.clear()` یک‌باره `seenSocialEventIds` با حذف FIFO (سقف ۲۵۶).
  - مدیریت ایمن `CancellationException` در `leaveRoomGracefully()` هنگام تداخل با `shutdown()` هم‌زمان.
  - رفع تنها خطای Lint (`NewApi` در `LanDiscoveryAdapters.kt` روی `extractHotspotInfo`) با `@RequiresApi(Build.VERSION_CODES.O)`.
  - رفع ۳ هشدار خفیف Kotlin در `compileReleaseKotlin` (`ChaharBargGameplayScreen.kt:966`، `HaftKhabisGameplayScreen.kt:413`، `UnoGameplayAndResultsScreens.kt:1142`) — اکنون **۰ هشدار کامپایل Release**.
- **CI و مستندات (`.github/workflows/android-ci.yml`, `README.md`, `docs/PROJECT_STATUS.md`, `docs/ARCHITECTURE.md`, `docs/TEST_PLAN.md`):**
  - افزودن `:app:lintDebug`، آپلود گزارش‌های HTML/XML/TXT Lint و بررسی ساخت Release (اجرای `:app:assembleRelease` در صورت وجود keystore، و در غیر این صورت `compileReleaseKotlin` + `compileReleaseJavaWithJavac` + `mergeDexRelease` + `lintVitalRelease`).
  - هم‌گام‌سازی مستندات با وضعیت واقعی ۱۱ بازی، ۶ بازی ربات‌دار و آمار دقیق مخزن (**۱۰۷ فایل تست واحد/Robolectric / ۴۴۶ متد `@Test` — ۴۴۶/۴۴۶ موفق** + **۱ `androidTest` / ۱ متد `@Test`**).

## [1.2.0-phase18] — فاز ۱۸ (A تا C — نسخه ۱.۲.۰): آواتارها، صدا و لرزش، پیش‌تنظیم‌ها، چت و واکنش‌ها، و جام دورهمی

### افزوده‌شده و بهبودیافته
- **پاک‌سازی پیش از فاز ۱۸ (`chore/pre-phase18-cleanup`):**
  - نمایش پویا و فارسی نسخه برنامه در `SettingsScreen` از `BuildConfig.VERSION_NAME`.
  - افزودن پاک‌سازی خودکار دیتابیس‌های منقضی `jambazi_raft_*.db` در `JamBaziSessionManager`.
  - برطرف‌کردن حلقه تکراری توقف `JamBaziSessionForegroundService` با `EXTRA_PROGRAMMATIC_STOP`.
  - تبدیل ۱۰ تصویر حجیم `.jpg` به `.webp` (کاهش ~۶٫۵ مگابایتی حجم APK) و حذف بقایای مرده فاز ۱.
- **فاز ۱۸A — آواتار و قاب پروفایل، افکت‌های صوتی/لمسی و پیش‌تنظیم‌های بازی:**
  - کاتالوگ ۱۰ آواتار برداری و ۶ قاب رنگی (`PlayerAvatarCatalog`, `PlayerAvatarComponents.kt`) متصل به `LocalPlayerProfile.avatarToken` و متادیتای اختیاری `PeerHelloMetadata`/`JoinClusterRequest` بدون تغییر در ساختار پایه سیم.
  - کنترلر سبک صدا (`SoundPool`) و بازخورد لمسی (`JamBaziFeedbackController.kt`) با ۴ فایل WAV در `res/raw/` متصل به سوییچ‌های `soundEffectsEnabled` و `hapticsEnabled` در `SettingsScreen`.
  - رابط کاربری `GameConfigPresetsCard` متصل به `RoomGameConfigPresetRepository` در صفحات تنظیمات تمام ۹ بازی.
- **فاز ۱۸B — چت و واکنش‌های ایموجی محدودشده روی کانال `JBS1` و انیمیشن‌های کم‌مصرف:**
  - پیام `EncryptedSessionMessage.RoomSocialEvent` (`TYPE_ROOM_SOCIAL = 6`) بدون ورود به لاگ Raft و دارای Rate-Limit دوطرفه، سقف ۵۰ پیام در RAM و انقضای ۲٫۸ ثانیه‌ای واکنش‌های شناور (`SessionChatAndReactionsOverlay.kt`).
  - انیمیشن‌های کم‌مصرف `activeTurnGlow` و `VictoryCelebrationOverlay` در `TabletopMotion.kt`.
- **فاز ۱۸C — «جام دورهمی و آمار» محلی (Room v2)، تست‌های جدید، GitHub Actions CI و انتشار `v1.2.0`:**
  - ارتقای `JamBaziDatabase` به نسخه `2` با `MIGRATION_1_2` صریح و غیرمخرب (جداول `party_match_history` و `party_match_player_scores` با کلید یکتای `match_key` برای جلوگیری از ثبت تکراری).
  - ثبت خودکار نتایج در پایان هر بازی از طریق `CompletedMatchRecordExtractor` و نمایش در صفحه «جام دورهمی و آمار» (`PartyStatsScreen.kt`) از صفحه اصلی و لابی اتاق.
  - افزودن آزمون‌های `Phase18SocialAndAvatarCodecTest` و `PartyStatsAndMigrationTest`، فایل گردش‌کار `.github/workflows/android-ci.yml`، راهنمای `README.md` و ارتقای نسخه به `1.2.0` (`versionCode = 3`).

## [1.1.0-phase17c] — فاز ۱۷ (A تا C — نسخه ۱.۱.۰): اصلاحات دستگاه فیزیکی، بازطراحی بصری بازی‌های کارتی و یوگی، و همگام‌سازی تایمرها

### افزوده‌شده و بهبودیافته
- **فاز ۱۷C — همگام‌سازی تایمر بین دستگاه‌ها با ساعت یکنواخت، بازطراحی ۵۴ تصویر اختصاصی یوگی و نوار چندبازیکنه غیرپیمایشی (`LiveSessionRuntimeController.kt`, `SessionModelsAndWire.kt`, `SyncedCountdown.kt`, `YogiCardCatalog.kt`, `YogiPoseCanvasDrawers.kt`, `YogiCardVisuals.kt`, `YogiGameplayScreen.kt`, `YogiResultsAndDialogs.kt`):**
  - حذف مقایسه مستقیم مهر زمانی دوردست رهبر با `System.currentTimeMillis()` محلی در پیروها و افزودن لنگرزنی محلی `localAnchoredRemainingMs` مبتنی بر ساعت یکنواخت (`SystemClock.elapsedRealtime()`) به‌همراه نقشه `syncedTimerRemainingMsByKey` و قطعه Compose تیکر `rememberSyncedCountdownRemainingMs` + `SyncedCountdownPill` + `SyncedCountdownProgressBar` روی تمام تایمرهای فعال («یوگی»، «اسم فامیل»، «خفاشی»، «نقطه و خط»، «جاسوس»، «کدنیمز»، «اونو»، «هفت خبیث»، «چهاربرگ» و بنر رأی‌گیری پایان زودهنگام) با تغییر رنگ نرم به سرخ و پالس ملایم در ۳ ثانیه پایانی.
  - جایگزینی نوار افقی پیمایشی بازیکنان در `YogiGameplayScreen` با چیدمان شبکه‌ای غیرپیمایشی `YogiPlayersStripGrid` (`۲–۳` نفر یک ردیف، `۴` نفر شبکه ۲×۲ و `۵+` نفر ردیف‌های ۳تایی فشرده).
  - بازطراحی کامل و اختصاصی ۱ به ۱ تمام ۵۴ کارت `YogiCardCatalog` (`yg_01..yg_28`, `yo_01..yo_15`, `yp_01..yp_11`) در `YogiPoseCanvasDrawers` با پیکره خطی خوانا در هر دو پوسته روشن و تاریک، برجسته‌سازی اندام فعال، نقاط تماس طلایی، فلش‌های راهنما و نشان کارت واقعی، همراه با ممیزی کنتراست روشن/تاریک در «یوگی»، «چهاربرگ»، «هفت خبیث»، «اونو»، «خفاشی» و «نقطه و خط».
- **فاز ۱۷B — بازطراحی میز بازی‌های کارتی و دست بادبزنی (`PersianCarpetTableSurface`, `UnoRadialPartyTable`, `FannedCardsRow`, `PlayingCardVisuals.kt`, `UnoCardVisuals.kt`, `ChaharBargGameplayScreen.kt`, `HaftKhabisGameplayScreen.kt`, `UnoGameplayAndResultsScreens.kt`):**
  - بازطراحی میز «چهاربرگ» و «هفت خبیث» با بافت فرش ایرانی لاکی و لاجوردی ترنج، میز دایره‌ای پارتی «اونو»، دست بادبزنی بدون اسکرول افقی، انتخاب دومرحله‌ای با جهش عمودی کارت، حاشیه طلایی/زمردی و چیپ‌های جمع ۱۱ در «چهاربرگ».
- **فاز ۱۷A — رفع باگ ورودی فارسی RTL، اصلاح مختصات «نقطه و خط»، بانک واژگان اصیل «کدنیمز» و پاک‌سازی سرتاسری UI:**
  - حذف بازنویسی ناهم‌زمان مکان‌نما (`TextFieldValue` / وضعیت هم‌زمان محلی) در `EsmFamilWritingScreen` و ممیزی تمام ورودی‌های فارسی برای جلوگیری از جابه‌جایی حرف اول هنگام تایپ روی دستگاه فیزیکی؛ رفع تراز لمس «نقطه و خط» و جایگزینی واژگان اصیل فارسی در `CodenamesWordBank`.
- **نسخه‌گذاری نسخه ۱.۱.۰ (`app/build.gradle.kts`):**
  - ارتقای `versionCode` به `2` و `versionName` به `"1.1.0"` بدون تغییر `applicationId`، `signingConfigs`، `secrets` یا افزونه `google.services`.
- **آزمون‌های جدید و دو بار راستی‌آزمایی متوالی آفلاین (مجموع ۳۰۹ آزمون موفق در ۷۶ مجموعه، ۰ خطا، ۰ ناموفق، ۰ ردشده، ۰ هشدار کامپایل Kotlin، حجم `app-debug.apk` برابر `29,974,684` بایت):**
  - افزودن آزمون یکپارچه TCP ناهم‌ترازی ساعت دستگاه‌ها (`skewedDeviceClocksOverTcp_synchronizeYogiPoseCountdownWithoutPrematureTimeout`) در `YogiLoopbackTcpIntegrationTest` و ۳ آزمون UI در `YogiUiRobolectricTest` (تیکر هم‌زمان ناظر/بازیکن تا ۳ ثانیه پایانی، نوار غیرپیمایشی ۴ و ۶ نفره در `320×470dp`، و رندر تمام ۵۴ تصویر اختصاصی یوگی در هر دو پوسته روشن و تاریک).
  - به‌روزرسانی مستندات `CHANGELOG.md`، `BUGS.md`، `GAMES.md` و `TEST_PLAN.md`.

## [1.0.0-phase16] — فاز ۱۶ (نسخه ۱.۰.۰): سخت‌سازی پیش از دستگاه و یکدست‌سازی بصری

### افزوده‌شده و بهبودیافته
- **قابلیت اطمینان کشف محلی Wi-Fi در دستگاه فیزیکی (`AndroidManifest.xml`, `LanDiscoveryAdapters.kt`, `JamBaziSessionManager.kt`):**
  - افزودن مجوز `CHANGE_WIFI_MULTICAST_STATE` در مانیفست برای دریافت پایدار بسته‌های mDNS/UDP در گوشی‌های فیزیکی.
  - پیاده‌سازی `WifiMulticastLockGuard` با `setReferenceCounted(false)`، ردیابی توکن‌های فعال (`advertise` و `discovery`)، محافظت در برابر `WifiManager` تهی یا `SecurityException` در محیط JVM، و رهاسازی تضمینی در `stop()` و `shutdown()` برای `UdpLanDiscoveryBeacon` و `AndroidNsdDiscoveryAdapter` به‌همراه تزریق `appContext` در `JamBaziSessionManager`.
- **هم‌روندسازی ایمن ذخیره‌ساز هویت و HPKE (`AndroidKeyStoreIdentityStore.kt`):**
  - محافظت از متدهای `getOrCreateIdentity`، `loadIdentity`، `hasIdentity`، `deleteIdentity`، `getOrCreateHpkeKeyPair`، `loadHpkeKeyPair` و `deleteHpkeKeyPair` با `@Synchronized` جهت جلوگیری از رقابت داده بین کوروتین‌های موازی راه‌اندازی، با حفظ کامل رفتار strict fail-closed هنگام خطا یا دستکاری AEAD.
- **یکدست‌سازی تصویر کارت‌های ۴:۳ برای «اونو» و «خفاشی» (`UnoGamePlugin.kt`, `KhafashiGamePlugin.kt`):**
  - تولید تصویرهای مصور ۴:۳ باکیفیت در `res/drawable/img_uno_game_1797531895971.jpg` و `res/drawable/img_khafashi_game_1797531896429.jpg`، اتصال آن‌ها به پلاگین‌های مربوطه و حذف فایل‌های برداری جایگزین قبلی (`img_uno_game_1797435012738.xml` و `img_khafashi_game_1797509033334.xml`).
- **نسخه‌گذاری نسخه ۱.۰.۰ و قواعد دفاعی R8/ProGuard (`app/build.gradle.kts`, `app/proguard-rules.pro`):**
  - ارتقای `versionName` به `"1.0.0"` بدون دست‌زدن به `isMinifyEnabled = false`، `signingConfigs`، `applicationId` و افزونه‌ها، و افزودن قواعد دفاعی ProGuard برای Room، Google Tink، Kotlin Coroutines و DataStore Preferences.
- **آزمون‌های جدید و دو بار راستی‌آزمایی متوالی (مجموع ۳۰۰ آزمون موفق در ۷۶ مجموعه، ۰ خطا، ۰ ناموفق، ۰ ردشده، ۰ هشدار کامپایل Kotlin، حجم `app-debug.apk` برابر `29,876,380` بایت):**
  - افزودن آزمون چرخه دریافت/رهاسازی `MulticastLock` و بررسی مجوز `CHANGE_WIFI_MULTICAST_STATE` در `ForegroundServiceAndManifestRobolectricTest` و آزمون هم‌روندسازی ۱۶ نخی کلیدسازی در `AndroidKeyStoreIdentityStoreRobolectricTest`.
  - اجرای دو دور متوالی کامل (عادی و `--rerun-tasks`) بدون خطا و هشدار.
- **مستندات:** به‌روزرسانی `NETWORKING.md`، `SECURITY.md`، `TEST_PLAN.md`، `CHANGELOG.md` و `PHASES.md`.

### عمداً بدون تغییر
- تمام ۹ موتور بازی، هسته اجماع Raft، پروتکل رمزنگاری `JBS1`/`HPKE`، قوانین بازی و تنظیمات ساخت/امضای `app/build.gradle.kts` کاملاً دست‌نخورده باقی ماندند.

## [0.15.0-phase15] — فاز ۱۵: پلاگین بازی نهم و پایانی («یوگی» / Yogi — ۵۴ کارت مصور، ۳ حالت و تکمیل شبکه ۹ بازی)

### افزوده‌شده و متصل‌شده
- **پلاگین و موتور کامل بازی نهم — «یوگی / Yogi» (`com.example.game.yogi.*`):**
  - `YogiCardCatalog.kt` (۵۴ کارت حرکتی مصور فارسی شامل ۲۸ کارت سبز وضعیت ثابت، ۱۵ کارت نارنجی تماس بدنی با گوشی و ۱۱ کارت نارنجی اختیاری با برچسب `نیاز به کارت واقعی 🃏` + پشتیبانی تا ۱۵ کارت سفارشی)، `YogiModels.kt`، `YogiCommandsAndCodec.kt` (`JBYG` = `0x4A425947` با ۸ فرمان باینری Big-Endian)، `YogiStateMachine.kt` و `YogiGamePlugin.kt` ثبت‌شده در `DefaultGameRegistry.create()` با تصویر اختصاصی `res/drawable/img_yogi_game_1797515805672_1797530231913.jpg`.
  - پشتیبانی کامل از `۲..۱۲` بازیکن، ۳ حالت `CLASSIC_ELIMINATION` (حذفی کلاسیک)، `GURU_DOUBLE` (کشیدن ۲ کارت هم‌زمان در هر نوبت) و `PARTY_LIVES` (۲ یا ۳ جان با حذف تنها جدیدترین کارت هنگام خطا)، تایمر منطقی اجرای حرکت (`۱۰ / ۱۵ / ۲۰` ثانیه یا خاموش)، داوری `VIOLATION_REVIEW`، چالش پایداری مشترک `SUDDEN_DEATH_HOLD` و تکمیل شبکه ۳×۳ (`۹` بازی فعال) در `RoomLobbyScreen`.
- **اتصال کنترلر نشست زنده و رابط کاربری مصور فارسی RTL (`LiveSessionRuntimeController.kt`, `JamBaziSessionManager.kt`, `SessionViewModel.kt`, `RoomLobbyScreen.kt`, `LiveSessionScreen.kt`, `AppRoot.kt`, `Color.kt`, `com.example.ui.yogi.*`):**
  - افزودن انقضای خودکار تایمر منطقی حرکت در رهبر (`autoExpireYogiTimerIfNeeded`) و ۷ اکشن بازیکن در `JamBaziSessionManager` و `SessionViewModel`، توکن‌های رنگی معنایی «یوگی» در `Color.kt` و صفحات `YogiCardVisuals` (تصویرسازی بومی `Canvas` و نشان کارت واقعی)، `YogiSettingsSheet`، `YogiGameplayScreen` و `YogiResultsAndDialogs`.
- **۱۲ آزمون جدید در ۴ مجموعه (مجموع ۲۹۸ آزمون موفق در ۷۶ مجموعه، ۰ هشدار کامپایل، حجم APK دیباگ `28,306,456` بایت):**
  - `YogiStateMachineAndCodecTest` (۵ آزمون)، `YogiSqliteCrashRecoveryRobolectricTest` (۲ آزمون شامل تأیید رجیستری ۹ بازی و بازیابی کرش WAL)، `YogiLoopbackTcpIntegrationTest` (۱ آزمون سرتاسری ۳ گره‌ای روی TCP واقعی `127.0.0.1` با شلیک واقعی تایمر منطقی) و `YogiUiRobolectricTest` (۴ آزمون Compose Robolectric در نمای `320×470dp`) به‌همراه هم‌ترازسازی آزمون‌های کاتالوگ ۹ بازی.
- **مستندات:** به‌روزرسانی `GAMES.md`، `SECURITY.md`، `FEATURES.md`، `ARCHITECTURE.md`، `TEST_PLAN.md`، `BUGS.md`، `CHANGELOG.md` و `PHASES.md`.

### عمداً بدون تغییر
- تمام ۸ بازی پیشین، اجماع Raft، لایه امنیت `JBS1`/`HPKE` و ماژول `carddeck` بدون هیچ شکستگی و تغییر ناسازگار حفظ شدند.

## [0.14.0-phase14] — فاز ۱۴: پلاگین بازی هشتم («خفاشی» / Biss 20 — ۴ سطح، ۳۵ جنگولک و تایمر منطقی ۳ ثانیه)

### افزوده‌شده و متصل‌شده
- **پلاگین و موتور کامل بازی هشتم — «خفاشی / Biss 20» (`com.example.game.khafashi.*`):**
  - `KhafashiMissionCatalog.kt` (۳۵ مأموریت جنگولک یکتای فارسی + پشتیبانی تا ۱۵ مأموریت سفارشی تا ۶۴ نویسه)، `KhafashiModels.kt`، `KhafashiCommandsAndCodec.kt` (`JBKH` = `0x4A424B48` با ۷ فرمان باینری Big-Endian)، `KhafashiStateMachine.kt` و `KhafashiGamePlugin.kt` ثبت‌شده در `DefaultGameRegistry.create()` با تصویر اختصاصی `res/drawable/img_khafashi_game_1797509033334.jpg`.
  - پشتیبانی کامل از `۲..۱۲` بازیکن و ۴ سطح دشواری (`BACHE_SHODI` ۶، `NAGHI_MAMOOLI` ۱۰، `DARE_DARDAM_MIGIRE` ۱۴ و `MARD_AFKAN` ۱۸ مأموریتی با درگیری کامل هر ۲۰ عدد بدون هیچ هم‌پوشانی)، قرعه قطعی `SHA-256`، مخفی‌شدن حافظه‌ای قوانین قبلی پس از هر دور `۱..۲۰`، تایمر کوتاه منطقی هر شماره (`۳` ثانیه پیش‌فرض، `۵` ثانیه یا خاموش)، داوری شفاف (`MISTAKE_REVIEW` با نمایش پاسخ دقیق و فهرست بازشونده قوانین پیشین) و دو حالت پایان `COMPETITIVE` و `FRIENDLY` با سقف خطای `۳ / ۴ / ۵`.
- **اتصال کنترلر نشست زنده و رابط کاربری فارسی RTL (`LiveSessionRuntimeController.kt`, `JamBaziSessionManager.kt`, `SessionViewModel.kt`, `RoomLobbyScreen.kt`, `LiveSessionScreen.kt`, `AppRoot.kt`, `Color.kt`, `com.example.ui.khafashi.*`):**
  - افزودن انقضای خودکار تایمر منطقی نوبت در رهبر (`autoExpireKhafashiTimerIfNeeded`)، ۷ اکشن بازیکن در `JamBaziSessionManager` و `SessionViewModel`، خلاصه تنظیمات زنده در شبکه ۳ ستونی لابی، و صفحات `KhafashiSettingsSheet`، `KhafashiGameplayScreen` و `KhafashiResultsAndDialogs`.
- **۱۳ آزمون جدید در ۴ مجموعه (مجموع ۲۸۶ آزمون موفق در ۷۲ مجموعه، ۰ هشدار کامپایل، حجم APK دیباگ `27,504,820` بایت):**
  - `KhafashiStateMachineAndCodecTest` (۶ آزمون)، `KhafashiSqliteCrashRecoveryRobolectricTest` (۲ آزمون شامل تأیید رجیستری ۸ بازی و بازیابی کرش WAL)، `KhafashiLoopbackTcpIntegrationTest` (۱ آزمون سرتاسری ۳ گره‌ای روی TCP واقعی `127.0.0.1` با شلیک واقعی تایمر ۳ ثانیه توسط `OffsettableSessionClock`) و `KhafashiUiRobolectricTest` (۴ آزمون Compose Robolectric).
- **مستندات:** به‌روزرسانی `GAMES.md`، `SECURITY.md`، `FEATURES.md`، `ARCHITECTURE.md`، `TEST_PLAN.md`، `BUGS.md`، `CHANGELOG.md` و `PHASES.md`.

### عمداً خارج از این نسخه (فاز ۱۵+)
- بازی نهم (**یوگی**) و تغییر در ماژول‌های `CardDeckHpkeEngine`، Raft، امنیت، انتقال یا ۷ بازی پیشین.

## [0.13.0-phase13] — فاز ۱۳: پلاگین بازی هفتم («چهاربرگ / پاسور» — کلاسیک ۶۲، رقابتی ۱۰۴ و روباز)

### افزوده‌شده و متصل‌شده
- **پلاگین و موتور کامل بازی هفتم — «چهاربرگ / پاسور» (`com.example.game.chaharbarg.*`):**
  - بازاستفاده مستقیم از `StandardPlayingCard` و `CardDeckHpkeEngine` (`JBCD`) در کنار `ChaharBargModels.kt`، `ChaharBargCommandsAndCodec.kt` (`JBCB` = `0x4A424342` برای ۷ فرمان باینری Big-Endian)، `ChaharBargDealGenerator.kt`، `ChaharBargStateMachine.kt` و `ChaharBargGamePlugin.kt` ثبت‌شده در `DefaultGameRegistry.create()` با تصویر اختصاصی `res/drawable/img_chahar_barg_1797504497974.jpg`.
  - پشتیبانی کامل از `۲، ۳ یا ۴` بازیکن (حالت تیمی ۲ به ۲ ضربدری برای صندلی‌های ۱ و ۳ در برابر ۲ و ۴)، پخش ۴ کارت اولیه میز **بدون سرباز**، پخش موج‌به‌موج ۴کارتی با `HPKE (RFC 9180)` (`۶` موج دو نفره / `۴` موج سه نفره / `۳` موج چهار نفره)، سه حالت `CLASSIC_62` (توقف سور از امتیاز ۵۰+)، `COMPETITIVE_104` و `OPEN_FACE` (چهاربرگ روباز با فاز `WAVE_ROUBAZ_EXPOSE`)، قوانین کامل جمع ۱۱، بی‌بی/شاه، جاروی سرباز، سقف اختیاری ۳ کارت، سور `+۵` (و اختیاری `+۱۰` سرباز) و امتیازدهی ۲۰ امتیازی (از جمله انتقال ۷ امتیاز خاج به نفر سوم هنگام تساوی دو نفر در بازی ۳ نفره).
- **اتصال کنترلر نشست زنده و رابط کاربری فارسی RTL (`LiveSessionRuntimeController.kt`, `JamBaziSessionManager.kt`, `SessionViewModel.kt`, `RoomLobbyScreen.kt`, `LiveSessionScreen.kt`, `AppRoot.kt`, `Color.kt`, `com.example.ui.chaharbarg.*`):**
  - پیاده‌سازی `driveChaharBargLifecycleOnActor` برای قرعه اولیه بدون سرباز، پخش خودکار موج‌های ۲..۶ با HPKE، انقضای تایمر منطقی و نگهداری دست محرمانه (`localChaharBargHand`) صرفاً در RAM با پاک‌سازی در پایان/لابی؛ به‌همراه `ChaharBargSettingsSheet`، `ChaharBargGameplayScreen` (بازاستفاده از `PlayingCardVisuals`، برجسته‌سازی جمع ۱۱ و نشان سور/روباز) و `ChaharBargResultsAndDialogs`.
- **۱۲ آزمون جدید در ۴ مجموعه (مجموع ۲۷۳ آزمون موفق در ۶۸ مجموعه، ۰ هشدار کامپایل، حجم APK دیباگ `27,323,482` بایت):**
  - `ChaharBargStateMachineAndCryptoTest` (۶ آزمون)، `ChaharBargSqliteConfidentialityAndRecoveryRobolectricTest` (۲ آزمون با بازرسی بایت‌به‌بایت `raft_log_entries`)، `ChaharBargLoopbackTcpIntegrationTest` (۱ آزمون سرتاسری ۴ گره‌ای ۲ به ۲ روی TCP واقعی `127.0.0.1` برای کل ۳ موج / ۴۸ حرکت / ۵۲ کارت) و `ChaharBargUiRobolectricTest` (۳ آزمون Compose Robolectric).
- **مستندات:** به‌روزرسانی `GAMES.md`، `SECURITY.md`، `FEATURES.md`، `ARCHITECTURE.md`، `TEST_PLAN.md`، `BUGS.md`، `CHANGELOG.md` و `PHASES.md`.

### عمداً خارج از این نسخه (فاز ۱۴+)
- بازی هشتم (**خفاشی / Biss 20**) و بازی نهم (**یوگی**) و تغییر در ماژول‌های `CardDeckHpkeEngine`، Raft، امنیت یا ۶ بازی پیشین.

## [0.12.0-phase12] — فاز ۱۲: ماژول مشترک دسته‌کارت ۵۲ برگی و بازی ششم («هفت خبیث» / Haft Khabis)

### افزوده‌شده و متصل‌شده
- **ماژول قابل استفاده مجدد دسته‌کارت استاندارد ۵۲ برگی (`StandardPlayingCard.kt` در `com.example.game.carddeck` و `PlayingCardVisuals.kt` در `com.example.ui.carddeck`):**
  - مدل کامل خال‌های چهارگانه (`دل / خشت / پیک / گشنیز`)، رتبه‌های `آس..شاه`، کدگذاری کانونیکال و سازنده‌های ۵۲ و ۱۰۴ کارتی برای اشتراک‌گذاری با بازی هفتم («چهاربرگ») در فاز ۱۳، همراه با کارت‌های لمسی و توکن‌های رنگی معنایی در `Color.kt`.
- **پلاگین و موتور کامل بازی ششم — «هفت خبیث» (`com.example.game.haftkhabis.*`):**
  - `HaftKhabisModels.kt`، `HaftKhabisCommandsAndCodec.kt` (`JBHK` = `0x4A42484B`)، `HaftKhabisDealGenerator.kt`، `HaftKhabisStateMachine.kt` و `HaftKhabisGamePlugin.kt` ثبت‌شده در `DefaultGameRegistry.create()` با تصویر اختصاصی `res/drawable/img_haft_khabis_game_1797499963161.jpg`.
  - پشتیبانی کامل از `۲..۱۰` بازیکن (۱ یا ۲ دسته‌کارت خودکار)، هر ۶ کارت ویژه (`7` انباشتی +۲/+۴/+۶، `8` نوبت جایزه، `10` برعکس، `A` پرش، `J` تغییر خال وحشی + **ضریب ۲× جریمه پایانی**، `2` جریمه هدفمند `+۱`)، فریاد و مچ‌گیری «تک کارت!»، بازچینی دوره دسته، تایمر منطقی نوبت و مهروموم کامل با `HPKE (RFC 9180)` + تعهد `SHA-256`.
- **اتصال کنترلر نشست زنده و رابط کاربری فارسی RTL (`LiveSessionRuntimeController.kt`, `JamBaziSessionManager.kt`, `SessionViewModel.kt`, `RoomLobbyScreen.kt`, `LiveSessionScreen.kt`, `AppRoot.kt`, `com.example.ui.haftkhabis.*`):**
  - پیاده‌سازی `driveHaftKhabisLifecycleOnActor` برای قرعه اولیه HPKE، برآورده‌سازی تک‌کارت/دسته‌ای کشیدن کارت و بازچینی، انقضای تایمر منطقی نوبت و نگهداری دست رمزگشایی‌شده صرفاً در RAM؛ همراه با `HaftKhabisSettingsSheet`، `HaftKhabisGameplayScreen` (میز نمدی، دیالوگ‌های خال سرباز و هدف کارت ۲، نوار تصمیم فوری) و `HaftKhabisResultsScreen` (نشان ۲× سرباز و تاییدیه `SHA-256`).
- **۱۰ آزمون جدید در ۴ مجموعه (مجموع ۲۶۱ آزمون موفق در ۶۴ مجموعه، ۰ هشدار کامپایل، حجم APK دیباگ `26,230,374` بایت):**
  - `HaftKhabisStateMachineAndCryptoTest` (۴ آزمون)، `HaftKhabisSqliteConfidentialityAndRecoveryRobolectricTest` (۲ آزمون با بازرسی بایت‌به‌بایت `raft_log_entries`)، `HaftKhabisLoopbackTcpIntegrationTest` (۱ آزمون سرتاسری ۳ گره‌ای روی TCP واقعی `127.0.0.1`) و `HaftKhabisUiRobolectricTest` (۳ آزمون Compose Robolectric).
- **مستندات:** به‌روزرسانی `GAMES.md`، `SECURITY.md`، `FEATURES.md`، `ARCHITECTURE.md`، `TEST_PLAN.md`، `BUGS.md`، `CHANGELOG.md` و `PHASES.md`.

### عمداً خارج از این نسخه (فاز ۱۳+)
- بازی هفتم («چهاربرگ / پاسور») و بازی‌های بعدی («خفاشی»، «یوگی») و تغییر ماژول‌های `CardDeckHpkeEngine`، Raft، امنیت یا ۵ بازی قبلی.

## [0.11.2-phase11c] — فاز ۱۱C: نسخه‌های ویژه «اونو» (اونو فلیپ، اونو بی‌رحم و اونو آل وایلد)

### افزوده‌شده و ارتقایافته
- **موتور و کدگذار `JBUN` v2 برای سه نسخه محبوب «اونو» (`com.example.game.uno.*`):**
  - **`FLIP` (اونو فلیپ / دوطرفه — ۱۱۲/۲۲۴ کارت):** کدگذاری دووجهی روشن/تیره (`"FLIP|light|dark"`) با حفظ کامل تعهد `SHA-256` و محرمانگی SQLite؛ سمت روشن (`RED/BLUE/YELLOW/GREEN` + `+۱/Flip/WildDrawTwo`) و سمت تیره (`PINK/TEAL/ORANGE/PURPLE` + `+۵/SkipEveryone/WildDrawColor`).
  - **`NO_MERCY` (اونو بی‌رحم — ۱۴۴/۲۸۸ کارت):** حد ترحم قابل پیکربندی (`۲۰ / ۲۵ / ۳۰` کارت) با حذف خودکار بازیکن و پیروزی «آخرین نفر ایستاده»، انباشتن `+۲ -> +۴ -> +۶ -> +۱۰`، `PlayDiscardAll` (کد فرمان ۱۹)، `WildReverseDrawFour` و `WildColorRoulette` (کد فرمان ۲۰).
  - **`ALL_WILD` (اونو آل وایلد / تمام‌وحشی — ۱۱۲/۲۲۴ کارت):** بازی مستقیم کارت‌های وحشی بدون انتخاب رنگ، `WildSkipTwo`، `WildTargetedDrawTwo` و `WildForcedSwap` با بازمهروموم‌کردن دست‌ها روی HPKE.
  - حفظ ۱۰۰٪ سازگاری عقب‌رو کدگذار `JBUN` نسخه ۱ و تمام قواعد پیشین `CLASSIC` / `PARTY_STACKING`.
- **اتصال کنترلر نشست زنده و رابط کاربری متل (`LiveSessionRuntimeController.kt`, `JamBaziSessionManager.kt`, `SessionViewModel.kt`, `Color.kt`, `com.example.ui.uno.*`):**
  - افزودن توکن‌های رنگی سمت تیره در `Color.kt` (`UnoPink*`, `UnoTeal*`, `UnoOrange*`, `UnoPurple*`, `UnoFlipDarkArena*`)، انتخاب ۵ حالت و حد ترحم در `UnoSettingsSheet`، نشان سمت روشن/تیره و پیش‌نمای پشت کارت در `FLIP`، پالت تاریک در انتخاب‌گر رنگ، نشان حد ترحم و بازیکن حذف‌شده + نوار فوری `ColorRoulette` و `PlayDiscardAll` در `NO_MERCY`، و دیالوگ هدف برای `TargetedDrawTwo` / `ForcedSwap`.
- **۱۱ آزمون جدید در ۳ مجموعه (مجموع ۲۵۱ آزمون موفق در ۶۰ مجموعه، ۰ هشدار کامپایل، حجم APK دیباگ `24,921,501` بایت):**
  - `UnoVariantsStateMachineAndCryptoTest` (۵ آزمون)، `UnoVariantsSqliteAndTcpIntegrationTest` (۲ آزمون شامل بازرسی بایت‌به‌بایت SQLite در `NO_MERCY` و خوشه ۳ گره‌ای TCP واقعی `FLIP` + `ALL_WILD`) و `UnoVariantsUiRobolectricTest` (۴ آزمون Compose Robolectric).
- **مستندات:** به‌روزرسانی `GAMES.md`، `FEATURES.md`، `TEST_PLAN.md`، `BUGS.md`، `CHANGELOG.md` و `PHASES.md`.

### عمداً خارج از این نسخه (فاز ۱۲+)
- بازی‌های کارتی و گروهی آینده (هفت خبیث / ۱۱ برگ، چهاربرگ، خفاشی، یوگی) و تغییر ماژول‌های `carddeck`، Raft، امنیت یا ۴ بازی دیگر.

## [0.11.1-phase11b] — فاز ۱۱B: اتصال نشست زنده، رابط کاربری متل فارسی RTL و ۴ مجموعه آزمون جامع «اونو»

### افزوده‌شده و متصل‌شده
- **اتصال کامل نشست زنده و کنترلر Actor (`SessionModelsAndWire.kt`, `LiveSessionRuntimeController.kt`, `JamBaziSessionManager.kt`, `SessionViewModel.kt`, `RoomLobbyScreen.kt`, `LiveSessionScreen.kt`, `AppRoot.kt`):**
  - پیاده‌سازی ارکستراسیون خودکار پخش‌کننده در `driveUnoLifecycleOnActor` برای قرعه اولیه HPKE پس از تأیید کلیدهای عمومی همتایان، برآورده‌سازی `FulfillSealedDraw` (تک‌کارت یا دسته‌ای) صرفاً برای گیرنده مجاز، بازبسته‌بندی `FulfillHandTransfer` برای قانون `۷-۰`، راستی‌آزمایی چالش بلوف `+۴ وحشی`، افشای پایان راند و انقضای تایمر منطقی نوبت در Raft، به‌همراه نگهداری دست رمزگشایی‌شده (`localUnoHand`) صرفاً در RAM و پاک‌سازی فوری هنگام پایان یا خروج.
  - افزودن متدهای دروازه نشست و ViewModel برای تمام ۱۱ فرمان تعاملی بازیکن در «اونو» و نمایش خلاصه تنظیمات زنده + دکمه بازکردن شیت تنظیمات «اونو» در `RoomLobbyScreen`؛ همچنین افزودن `equals`/`hashCode` مبتنی بر محتوای `ByteArray` در `UnoMatchState`.
- **رابط کاربری فارسی RTL با الهام از `UNO!` متل (`Color.kt` و `com.example.ui.uno.*`):**
  - افزودن توکن‌های رنگی معنایی متل در `Color.kt` (`UnoRedVivid`، `UnoBlueVivid`، `UnoGreenVivid`، `UnoYellowVivid`، `UnoObsidianBack` و ... بدون هیچ کد رنگ خام در صفحات Compose).
  - ایجاد `UnoSettingsSheet.kt`، `UnoCardVisuals.kt` (`MattelUnoCardFace` با بیضی کج کلاسیک و `MattelUnoCardBack` + نشان جریمه انباشته)، `UnoDialogsAndModals.kt` (انتخاب رنگ وحشی، انتخاب هدف تعویض ۷ و چالش بلوف `+۴`) و `UnoGameplayAndResultsScreens.kt` (نوار حریفان + «مچ‌گیری تک‌کارت!»، میدان مرکزی واکنش‌گرا، بادبزن دست محرمانه HPKE، دکمه «تک کارت!»، نتائج راند/مسابقه و تاییدیه `SHA-256`).
- **۱۱ آزمون جدید در ۴ مجموعه (مجموع ۲۴۰ آزمون موفق در ۵۷ مجموعه، ۰ هشدار کامپایل، حجم APK دیباگ `24,872,349` بایت):**
  - `UnoStateMachineAndCryptoTest` (۵ آزمون)، `UnoSqliteConfidentialityAndRecoveryRobolectricTest` (۲ آزمون با بازرسی بایت‌به‌بایت `raft_log_entries`)، `UnoLoopbackTcpIntegrationTest` (۱ آزمون سرتاسری ۳ گره‌ای روی TCP واقعی `127.0.0.1` + تغییر بازی از اسم فامیل به اونو) و `UnoUiRobolectricTest` (۳ آزمون Compose Robolectric).
- **مستندات:** به‌روزرسانی `GAMES.md`، `SECURITY.md`، `FEATURES.md`، `ARCHITECTURE.md`، `TEST_PLAN.md`، `BUGS.md`، `CHANGELOG.md` و `PHASES.md`.

### عمداً خارج از این نسخه (فاز ۱۱C+)
- نسخه‌های توسعه‌یافته اونو (`UNO Flip`، `UNO No Mercy` و `UNO All Wild` — موکول به فاز ۱۱C) و بازی‌های کارتی بعدی (هفت خبیث، چهاربرگ، خفاشی، یوگی).

## [0.11.0-phase11a] — فاز ۱۱A: ماژول دسته‌کارت مخفی مشترک (`carddeck`) و هسته بازی پنجم («اونو» / UNO)

### افزوده‌شده و اصلاح‌شده
- **ماژول قابل استفاده مجدد دسته‌کارت مخفی (`com.example.game.carddeck.*`):**
  - پیاده‌سازی `DeckSlotRef`، `SecretCardSlotEntry`، `CardDeckContext`، تعهد اسلات‌به‌اسلات و کل دسته `CardDeckCommitment` (`SHA-256`)، کدگذار باینری `CardDeckBinaryCodec` (`JBCD` = `0x4A424344`)، `DeckShuffleUtil` و `CardDeckHpkeEngine` روی `HPKE RFC 9180` برای دست اولیه، کشیدن کارت، بازچینی و انتقال/چرخش دست (۷-۰).
- **هسته کامل و پلاگین بازی پنجم — «اونو» (`com.example.game.uno.*`):**
  - `UnoModels.kt`، `UnoCommandsAndCodec.kt` (`JBUN` = `0x4A42554E` برای ۱۸ فرمان باینری)، `UnoDealGenerator.kt`، `UnoStateMachine.kt` و `UnoGamePlugin.kt` ثبت‌شده در `DefaultGameRegistry.create()` با تصویر برداری `res/drawable/img_uno_game_1797435012738.xml` (۲ تا ۱۰ بازیکن با دسته‌کارت خودکار ۱۰۸/۲۱۶ تایی، حالت‌های `PARTY_STACKING` و `CLASSIC`، انباشتن +۲/+۴/پرش، قانون ۷-۰، چالش بلوف +۴ و فریاد «تک کارت!»).
- **بهینه‌سازی لابی چندبازی و تثبیت ساخت/آزمون (`RoomLobbyScreen.kt`، `VersionedPayloadEnvelope.kt`):**
  - تبدیل انتخاب‌گر بازی در `RoomLobbyScreen` به شبکه ۳ ستونی فشرده (`48.dp`) برای جلوگیری از سرریز عمودی کارت لابی با ۵ تا ۹ بازی؛ افزودن `cause` اختیاری به `PayloadEnvelopeCodecException`، افزودن `.env.example` و هم‌ترازسازی آزمون‌های رجیستری ۵ بازی (`229/229` آزمون موفق در ۵۳ مجموعه در دو اجرای متوالی بدون هشدار کامپایل).
- **مستندات:** به‌روزرسانی `GAMES.md`، `SECURITY.md`، `FEATURES.md`، `ARCHITECTURE.md`، `TEST_PLAN.md`، `BUGS.md`، `CHANGELOG.md` و `PHASES.md`.

### عمداً خارج از این نسخه (فاز ۱۱B+)
- صفحات رابط کاربری زنده و شیت تنظیمات «اونو» و آزمون‌های اختصاصی UI/TCP/SQLite «اونو» (فاز ۱۱B) و بازی‌های کارتی بعدی (هفت خبیث، چهاربرگ، خفاشی، یوگی).

## [0.10.0-phase10] — فاز ۱۰: پلاگین بازی چهارم («کدنیمز» / Codenames — کلاسیک تیمی و دوتایی دوئت)

### افزوده‌شده
- **پلاگین و موتور کامل «کدنیمز» (`com.example.game.codenames.*`):**
  - `CodenamesWordCatalog.kt`: بیش از ۲۲۰ واژه تک‌کلمه‌ای فارسی به‌همراه مدیریت کلمات سفارشی.
  - `CodenamesModels.kt`، `CodenamesCommandsAndCodec.kt` (`JBCN` = `0x4A42434E` برای ۱۳ فرمان + `CodenamesPrivateKeycardCodec` / `CodenamesFullRevealPayloadCodec` / `CodenamesDealerSecretBundleCodec`)، `CodenamesStateMachine.kt` و `CodenamesGamePlugin.kt` ثبت‌شده با `R.drawable.img_codenames_game_1797433966922`.
  - پشتیبانی از **کلاسیک تیمی (`۴..۱۲` نفر)** و **دوتایی همکاری (`۲..۴` نفر با ۱۵ مأمور سبز و ۳ قاتل)** روی نقشه کلید مهروموم‌شده با HPKE و تعهد `SHA-256` کارت‌به‌کارت.
- **رابط کاربری فارسی RTL (`com.example.ui.codenames.*`) و ۱۴ آزمون جدید (مجموع ۲۲۹ آزمون در ۵۳ مجموعه):**
  - `CodenamesTeamSetupScreen.kt`، `CodenamesBoardScreen.kt` و `CodenamesSettingsSheet.kt`، همراه با `CodenamesStateMachineAndCryptoTest` (۷ آزمون)، `CodenamesSqliteConfidentialityAndRecoveryRobolectricTest` (۳ آزمون)، `CodenamesLoopbackTcpIntegrationTest` (۱ آزمون) و `CodenamesUiRobolectricTest` (۳ آزمون).

## [0.9.2-phase9.2] — فاز ۹٫۲: حالت‌های محبوب بازی «جاسوس» (جاسوس سیاه، جاسوس کور / هویت مخفی، مستر وایت)

### افزوده‌شده و ارتقایافته
- **۵ حالت انتخاب‌پذیر بازی «جاسوس» (`SpyVariantMode` در `SpyModels.kt`):** افزودن `BLACK_SPY` (کلانتر، جوکر، راهنمای دسته)، `BLIND_SPY` (کارت خنثی و هم‌شکل با کلمه مشابه + خبرچین اختیاری) و `MR_WHITE` (حذف مرحله‌ای چندگانه + نفوذی اختیاری + حدس کلمه فارسی نرمال‌شده) در کنار حفظ کامل `SIMPLE_LOCATION` و `CLASSIC_ROLES`.
- **کاتالوگ ۴۰ جفت کلمه مشابه فارسی (`SpySimilarWordCatalog.kt`):** ۴۰ جفت کلمه نزدیک موضوعی به‌همراه افزودن/حذف تا ۳۰ جفت کلمه سفارشی و پشتیبانی مستقیم از تطبیق نرمال‌شده `PersianWordNormalizer` برای حدس مستر وایت.
- **کدگذار و ماشین وضعیت ارتقایافته (`JBSP` نسخه ۲ در `SpyCommandsAndCodec.kt` و `SpyStateMachine.kt`):** افزودن ۵ فرمان جدید (`SheriffShoot`، `ResolveSheriffShotElimination`، `OpenMrWhiteGuess`، `SubmitMrWhiteWordGuess`، `ResolveMultiEliminationStep`) و ارتقای `SpyPrivateRoleCardCodec` / `SpyRevealPayloadCodec` به نسخه ۲ با حفظ کامل سازگاری عقب‌رو با پیام‌های نسخه ۱.
- **رابط کاربری ضدنشت فارسی RTL (`SpySettingsSheet.kt`, `SpyGameplayAndRevealScreens.kt`, `LiveSessionRuntimeController.kt`):** انتخاب‌گر ۵ حالت و ویرایش جفت کلمه‌های مشابه، هم‌شکلی ۱۰۰٪ کارت شهروند و جاسوس کور در `BLIND_SPY`، دکمه شلیک کلانتر با دیالوگ تأیید، فهرست بازیکنان حذف‌شده، صفحه حدس متنی مستر وایت و نمایش تفکیک نقش‌ها در افشای پایان راند.
- **۱۳ آزمون جدید فاز ۹٫۲ (مجموع ۲۱۵ آزمون موفق در ۴۹ مجموعه در دو اجرای متوالی بدون هشدار کامپایل):**
  - `SpyVariantsStateMachineAndCryptoTest` (۶ آزمون)، `SpyVariantsSqliteRecoveryRobolectricTest` (۱ آزمون بازرسی SQLite و بازیابی کرش حذف مرحله‌ای)، `SpyVariantsLoopbackTcpIntegrationTest` (۲ آزمون سرتاسری ۴ گره‌ای روی TCP واقعی `127.0.0.1` برای `BLACK_SPY` و `MR_WHITE`) و `SpyVariantsUiRobolectricTest` (۴ آزمون Compose Robolectric شامل اثبات هم‌شکلی کارت `BLIND_SPY`).
- **مستندات:** به‌روزرسانی `GAMES.md`، `FEATURES.md`، `TEST_PLAN.md`، `BUGS.md`، `CHANGELOG.md` و `PHASES.md`.

### عمداً خارج از این نسخه (فاز ۱۰+)
- بازی‌های بعدی (اونو، ۱۱ برگ، کدنیمز، خفاشی، یوگی) و تغییر معماری هسته Raft/Transport/Security/اسـم فامیل/نقطه و خط.

## [0.9.0-phase9] — فاز ۹: خط‌لوله واقعی وضعیت مخفی HPKE و پلاگین بازی سوم («جاسوس» / Spy)

### افزوده‌شده
- **خط‌لوله قابل استفاده مجدد توزیع وضعیت مخفی با HPKE + تعهد `SHA-256` (`HiddenStateDistribution.kt` در `com.example.game.core`):**
  - تعریف `HiddenDealContext` مقید به `(roomId, gameId, matchId, roundIndex, recipientPlayerId)`، `SealedHiddenDealEnvelope` با کدگذار باینری Big-Endian اختصاصی `JBH1` (`0x4A424831`)، `HiddenStateCommitment` (`SHA-256("JAMBAZI-HIDDEN-COMMIT-V1" || ...)` با نمک `16..64` بایتی) و `HiddenStateDealer`.
  - افزودن تبادل کلید عمومی HPKE امضاشده (`HpkeKeyBindingAuth` با کلید هویت بلندمدت) در پیام‌های `PeerHelloMetadata` و `JoinClusterRequest` (`JBSM`) درون کانال رمزنگاری‌شده `JBS1`، همراه با ذخیره رمزنگاری‌شده جفت‌کلید HPKE در `AndroidKeyStoreIdentityStore` (`HPKE_X25519` با AAD مقید به `alias`).
- **پلاگین کامل بازی سوم — «جاسوس» (`com.example.game.spy.*`):**
  - `SpyLocationCatalog.kt`: ۳۲ مکان فارسی در دسته‌بندی‌های متنوع هر یک همراه با ۶ تا ۸ نقش موضوعی و پشتیبانی از تا ۳۰ مکان سفارشی.
  - `SpyModels.kt` و `SpyCommandsAndCodec.kt`: پیکربندی `SpyConfig` (`۳..۱۲` بازیکن، `۱..۳` جاسوس اکیداً کمتر از نصف بازیکنان، `۱..۱۰` راند، زمان گفتگو `۳/۵/۷/۱۰` دقیقه، حالت کلاسیک با نقش در برابر ساده، شناخت جاسوس‌ها از هم، فرصت حدس نهایی) و کدگذار باینری `SpyBinaryCodec` (`JBSP` = `0x4A425350`, نسخه ۱) به‌علاوه کدگذارهای `SpyPrivateRoleCardCodec`، `SpyRevealPayloadCodec` و `SpyDealerSecretBundleCodec`.
  - `SpyStateMachine.kt`: ماشین وضعیت کاملاً قطعی (`DEALING_PENDING -> ROLE_REVEAL -> DISCUSSION -> VOTING/FINAL_VOTING -> SPY_GUESS -> ROUND_REVEAL -> MATCH_FINISHED`) بدون هیچ بایت متن ساده پیش از `CommitRoundReveal`، راستی‌آزمایی زمان‌ثابت `revealCommitmentHash`، امتیازدهی `{+2, +1, +4}`، رتبه‌بندی مسابقه‌ای (`1, 1, 3`) و لغو ایمن راند هنگام خروج دائمی پخش‌کننده (`CancelRoundDealerUnavailable`).
  - `SpyGamePlugin.kt` و دارایی محلی `res/drawable/img_spy_game_1797365335240.jpg`: ثبت با وضعیت `PRODUCTION_READY` در `DefaultGameRegistry.create()` در کنار «اسم فامیل» و «نقطه و خط».
- **یکپارچه‌سازی نشست زنده و رابط کاربری فارسی RTL (`LiveSessionRuntimeController`, `SessionViewModel`, `com.example.ui.spy.*`):**
  - خودکارسازی تولید/افشای قرعه HPKE و بازیابی بسته پخش‌کننده با محافظ هم‌زمانی `proposedSpyDealActionIds` و ارسال متقابل `helloReceivedFromPeers` در SAS ناهم‌زمان.
  - `SpySettingsSheet.kt` و `SpyGameplayAndRevealScreens.kt`: تنظیمات کامل، سپر ضدنگاه‌کردن روی کارت مخفی نقش، جدول خط‌زدن شخصی مکان‌ها، اتهام میان‌راند و رأی‌گیری نهایی، صفحه حدس ۳۰ ثانیه‌ای جاسوس و افشای پایان راند با نشان تایید رمزنگاری `SHA-256`.
- **۱۲ آزمون جدید فاز ۹ (مجموع ۲۰۲ آزمون موفق در ۴۵ مجموعه در دو اجرای متوالی بدون هشدار کامپایل):**
  - `SpyStateMachineAndCryptoTest` (۵ آزمون)، `SpySqliteConfidentialityAndRecoveryRobolectricTest` (۳ آزمون با بازرسی بایت‌به‌بایت جدول SQLite `raft_log_entries`)، `SpyLoopbackTcpIntegrationTest` (۱ آزمون سرتاسری ۳ گره‌ای روی TCP واقعی `127.0.0.1`) و `SpyUiRobolectricTest` (۳ آزمون Compose Robolectric).
- **مستندات:** به‌روزرسانی `GAMES.md`، `SECURITY.md`، `FEATURES.md`، `ARCHITECTURE.md`، `TEST_PLAN.md`، `BUGS.md`، `CHANGELOG.md` و `PHASES.md`.

### عمداً خارج از این نسخه (فاز ۱۰+)
- بازی‌های بعدی (اونو، ۱۱ برگ، کدنیمز، خفاشی، یوگی) به فاز ۱۰+ موکول شده‌اند و از `HiddenStateDistribution` بهره‌برداری خواهند کرد.

## [0.8.0-phase8] — فاز ۸: تغییر بازی در اتاق فعال و پلاگین بازی دوم («نقطه و خط» / Dots and Boxes)

### افزوده‌شده
- **پلاگین کامل بازی دوم — «نقطه و خط» (`com.example.game.dotsandboxes.*`):**
  - `DotsAndBoxesModels.kt`: پیکربندی `DotsAndBoxesConfig` (`2..6` بازیکن، ۵ پیش‌تنظیم صفحه `4×4` تا `8×8` نقطه، تایمر اختیاری `15/30/45/60` ثانیه)، مدل‌های `BoardEdge`، `BoardBox`، `DotsAndBoxesPhase` و `DotsAndBoxesMatchState`.
  - `DotsAndBoxesCommandsAndCodec.kt`: کدگذار باینری Big-Endian با جادوی اختصاصی `JBDB` (`0x4A424442`، بدون تداخل با کدگذارهای قبلی) برای `StartTurnClock`، `ClaimEdge` و `ExpireTurnTimer`.
  - `DotsAndBoxesStateMachine.kt`: ماشین وضعیت ۱۰۰٪ قطعی خالص Kotlin با ترتیب نوبت Fisher-Yates مبتنی بر `SHA-256(matchSeed)`، نوبت جایزه روی تکمیل ۱ یا ۲ خانه هم‌زمان، تایمر نوبت با واگذاری خودکار قطعی (`Auto-Pass`)، تحویل بدون بن‌بست نوبت در خروج میانه نوبت، پایان زودهنگام و رتبه‌بندی مسابقه‌ای (`1, 1, 3`).
  - `DotsAndBoxesGamePlugin.kt` و دارایی تولیدشده `res/drawable/img_dots_and_boxes_1797363045051.jpg`: ثبت با وضعیت `PRODUCTION_READY` در `DefaultGameRegistry.create()` در کنار «اسم فامیل».
- **تعمیم چندبازی در همان اتاق آفلاین (`LiveSessionRuntimeController`, `JamBaziSessionManager`, `SessionViewModel`, `RoomLobbyScreen`, `LiveSessionScreen`):**
  - افزودن انتخابگر بازی در `RoomLobbyScreen` برای جابه‌جایی میان «اسم فامیل» و «نقطه و خط» درون همان اتاق فعال بدون قطع اتصال، بدون تغییر عضویت Raft و بدون تأیید مجدد SAS (از طریق `UpdateLobbySettings` با بازنشانی Ready-Lock در حالت الف و بررسی سقف بازیکن `2..6`).
  - تعمیم `LiveSessionUiSnapshot` (`activeGameId`, `activeDotsAndBoxesState`)، `completeMatchReturnToLobby(gameId: String? = null)`، پیش‌درخواست پیکربندی پیش‌فرض بازی انتخاب‌شده در `CreateRoomScreen` و رفع برخورد پیشوند ۶ کاراکتری `ActionId` (`take(6)` -> `take(20)`).
- **رابط کاربری فارسی RTL بازی «نقطه و خط» (`com.example.ui.dotsandboxes.*`):**
  - `DotsAndBoxesSettingsSheet.kt`: انتخاب اندازه صفحه (`۴×۴` تا `۸×۸`) و تایمر اختیاری نوبت.
  - `DotsAndBoxesGameplayAndResultsScreens.kt`: تخته تعاملی Canvas واکنش‌گرا با پالت ۶ رنگ متمایز، چسباندن هوشمند لمس + نواحی لمسی دسترس‌پذیر، بنر نوبت و نشان نوبت جایزه، نوار امتیاز ۶ نفره، بنر رأی‌گیری پایان زودهنگام و صفحه نتایج رتبه‌بندی‌شده با دکمه «بازگشت به لابی / انتخاب بازی بعدی».
- **۱۳ آزمون جدید فاز ۸ (مجموع ۱۹۰ آزمون موفق در دو اجرای متوالی بدون هشدار کامپایل):**
  - `DotsAndBoxesStateMachineAndCodecTest` (۷ آزمون)، `DotsAndBoxesSqliteCrashRecoveryRobolectricTest` (۲ آزمون روی SQLite واقعی)، `MultiGameLoopbackTcpIntegrationTest` (۱ آزمون سرتاسری ۳ گره‌ای چندبازی روی TCP واقعی `127.0.0.1`) و `DotsAndBoxesAndGameSwitcherUiRobolectricTest` (۳ آزمون Compose Robolectric).
- **مستندات:** به‌روزرسانی `GAMES.md`، `FEATURES.md`، `ARCHITECTURE.md`، `TEST_PLAN.md`، `BUGS.md`، `CHANGELOG.md` و `PHASES.md`.

### عمداً خارج از این نسخه (فاز ۹+)
- بازی‌های بعدی (اونو، جاسوس، ۱۱ برگ، کدنیمز، خفاشی، یوگی) به فاز ۹+ موکول شده‌اند.

## [0.7.1-phase7b] — فاز ۷B: اتصال تولیدی نشست اندروید، UI لابی/SAS، گیم‌پلی زنده «اسم فامیل» و آمادگی APK مستقل

### افزوده‌شده
- **اتصال تولیدی اندروید و تشخیص IPv4 محلی (`LocalNetworkAddressProvider`, `JamBaziSessionManager`):**
  - `LocalNetworkAddressProvider.kt`: تشخیص اولویت‌دار IPv4 فعال روی هات‌اسپات (`ap*`/`swlan*`/`softap*`/`tether*`/`192.168.43.*`) سپس وای‌فای (`wlan*`) و حذف رابط‌های سیم‌کارت/VPN/حلقوی به همراه راهنمای فارسی آفلاین در نبود شبکه.
  - `JamBaziSessionManager.kt` و اتصال به `DefaultAppContainer`: پیاده‌سازی `SessionGateway` متصل به `RoomRaftStorage` واقعی (`RaftLogDatabase` v2 WAL + `synchronous=FULL`)، `AndroidKeyStoreIdentityStore`، `TransportOrchestrator` (لایه ۱ TCP + NSD/UDP + لایه ۲ Bluetooth RFCOMM)، `DefaultGameRegistry.create()` و مدیریت خودکار شروع/توقف `JamBaziSessionForegroundService` همراه با دکمه «پایان نشست» اعلان.
  - قلاب‌های حداقلی و سازگار با گذشته در `SessionModelsAndWire.kt` و `LiveSessionRuntimeController.kt` برای `SecurityAlertInfo`، `updateLobbySettings`، `kickPlayer`، `transferHumanHost`، `completeMatchReturnToLobby` و حل خودکار مهلت‌های منطقی (رأی ۲۰ ثانیه‌ای پایان زودهنگام، تایمر راند، پنجره جمع‌آوری پس از قفل) توسط رهبر Raft.
- **صفحات کامل Jetpack Compose فارسی RTL (`com.example.ui.session.*` و `com.example.ui.esmfamil.*`):**
  - اتصال واقعی دکمه‌های «ساخت اتاق»، «پیوستن به اتاق» و «ساخت اتاق برای اسم فامیل» در `AppDestination`، `HomeViewModel`، `GameDetailScreen` و `AppRoot` همراه با `SessionViewModel`.
  - `PermissionsAndTransportUi.kt`: انتخابگر حالت انتقال (`خودکار`/`وای‌فای و هات‌اسپات`/`بلوتوث`)، بنر وضعیت شبکه محلی و درخواست مجوز زمان اجرا (`RequestMultiplePermissions`) با بازگشت ایمن بدون GMS.
  - `CreateAndJoinRoomScreens.kt`: ساخت اتاق (حالت الف/ب، ظرفیت ۲..۱۲) و پیوستن (فهرست کشف خودکار NSD/UDP + ورودی دستی `JB1-...` یا `IP:Port`).
  - `SecurityVerificationOverlays.kt`: دیالوگ تأیید ۶ رقمی فارسی SAS (`PendingSasVerificationDialog`) و هشدار امنیتی قرمز `KEY_MISMATCH` (`KeyMismatchSecurityAlertDialog`).
  - `RoomLobbyScreen.kt`: کپی کد پیوستن/IP، فهرست شرکت‌کنندگان با نشان‌های وضعیت، حالت الف (Ready-Lock)، حالت ب (اخراج/انتقال میزبانی)، تنظیمات بازی و دیالوگ تأیید خروج امن.
  - صفحات زنده «اسم فامیل»: `EsmFamilSettingsSheet.kt` (`۱..۱۵` ستون، راند، آستانه استاپ، تایمر)، `EsmFamilWritingScreen.kt` (`WRITING` + `LOCKED_COLLECTING`)، `EsmFamilReviewAndResultsScreens.kt` (`REVIEW_AND_SCORING` با چیپ‌های `{۰، ۵، ۱۰، ۲۰}`، `ROUND_RESULTS` / `MATCH_FINISHED` و بنر رأی‌گیری ۲۰ ثانیه‌ای پایان زودهنگام) و `LiveSessionScreen.kt`.
- **۱۱ آزمون جدید فاز ۷B (مجموع ۱۷۷ آزمون موفق در دو اجرای متوالی بدون هشدار کامپایل):**
  - `LocalNetworkAndSessionWiringTest` (۳ آزمون)، `OfflineLobbyAndSecurityUiRobolectricTest` (۵ آزمون)، `LiveEsmFamilGameplayUiRobolectricTest` (۳ آزمون) و به‌روزرسانی `HomeShellRobolectricTest`.
- **مستندات:** به‌روزرسانی `FEATURES.md`، `ARCHITECTURE.md`، `NETWORKING.md` (شامل چک‌لیست آزمون ۲ تا ۴ گوشی فیزیکی)، `GAMES.md`، `TEST_PLAN.md`، `BUGS.md`، `CHANGELOG.md` و `PHASES.md`.

### عمداً خارج از این نسخه (فاز ۸+)
- افزودن بازی‌های جدید (اونو، نقطه و خط، جاسوس، ۱۱ برگ، کدنیمز، خفاشی، یوگی) به فاز ۸+ موکول شده است.

## [0.7.0-phase7a] — فاز ۷A: شبکه محلی کاملاً آفلاین، هماهنگ‌کننده انتقال و کنترلر نشست زنده

### افزوده‌شده
- **لایه انتقال چندبستری ۱۰۰٪ آفلاین (`com.example.transport.*` — بدون اینترنت و بدون وابستگی اجباری GMS):**
  - `TransportModels.kt`: قرارداد `LocalPeerTransport`، مدل‌های `TransportMode`/`TransportKind`/`PeerEndpointAddress`/`DiscoveredRoom`/`TransportEvent`، سیاست بازتلاش نمایی محدود `ReconnectBackoffPolicy` و کد پیوستن فشرده `CompactJoinCode` (`JB1-...` با Base64URL خالص سازگار با API 24+ و قالب مستقیم `IP:Port`).
  - `LengthPrefixedFrameStream.kt`: فریم‌بندی طول‌پیشوندی ضد OOM (`JBFW`, بررسی سقف طول پیش از تخصیص) و بسته سیمی `TransportWirePacket` (`JBTW`: صرفاً Handshake + `EncryptedJbs1Frame` + `KeepAlive` بدون امکان ساختاری ارسال متن‌ساده Raft/بازی).
  - `TcpLocalPeerTransport.kt`: لایه ۱ اصلی روی `ServerSocket`/`Socket` (Wi-Fi LAN / هات‌اسپات موبایل / Loopback) با مهلت اتصال/خواندن، `keepAlive` و پاک‌سازی تمیز سوکت‌ها.
  - `LanDiscoveryAdapters.kt`: کشف دوگانه `AndroidNsdDiscoveryAdapter` (`_jambazi._tcp.`) + `UdpLanDiscoveryBeacon` (`JBD1`) + `CompositeLanDiscoveryBackend` + `LocalOnlyHotspotAdapter`.
  - `BluetoothAndOptionalTransports.kt`: لایه ۲ پشتیبان آفلاین `BluetoothRfcommTransport` (UUID ثابت SDP + همان فریم‌بندی `JBFW` و امنیت `JBS1`)، `WifiDirectCapabilityAdapter` و `OptionalNearbyAvailabilityProbe` (بدون وابستگی GMS).
  - `TransportSelectorAndPermissions.kt`: `TransportPermissionChecker` (API 24..36)، `TransportSelector` (زنجیره پشتیبان خودکار + انتخاب دستی کاربر) و `TransportOrchestrator`.
- **کنترلر تک‌نخی نشست زنده و سرویس پیش‌زمینه (`com.example.session.*`):**
  - `SessionModelsAndWire.kt`: `MonotonicSessionClock`، تصویر واکنش‌گرا `LiveSessionUiSnapshot` و کدگذار پیام‌های درون `JBS1` (`JBSM`).
  - `SessionSecurityManager.kt`: اجرای fail-closed دست‌دادن فاز ۵، SAS فارسی، `PeerAdmissionSecurityGate`، شکست تساوی قطعی `SIMULTANEOUS_OPEN_TIEBREAKER` و اتصال مجدد X25519 برای کلید پین‌شده.
  - `LiveSessionRuntimeController.kt`: کنترلر تک‌نخی (Actor) متصل‌کننده `LocalPeerTransport` -> امنیت فاز ۵ -> `RaftNode` -> `RoomAndGameStateMachine` -> `EsmFamilGamePlugin` + تخلیه خودکار `LocalPrivateDraftController` و خروج باوقار رهبر (§3.10).
  - `JamBaziSessionForegroundService.kt` و `AndroidManifest.xml`: سرویس پیش‌زمینه `connectedDevice` غیرصادرشونده با اعلان فارسی دائمی و مجوزهای استاندارد Google Play (`neverForLocation`، سقف `maxSdkVersion="30"` برای بلوتوث قدیمی، صفر مجوز ممنوعه).
- **۱۲ آزمون جدید فاز ۷A (مجموع ۱۶۶ آزمون موفق در دو اجرای متوالی بدون هشدار کامپایل):**
  - `TcpLocalTransportTest` (۵ آزمون)، `TransportSelectorAndPermissionsTest` (۳ آزمون)، `LiveSessionLoopbackTcpIntegrationTest` (۱ آزمون سرتاسری ۳ گره‌ای روی TCP واقعی `127.0.0.1`) و `ForegroundServiceAndManifestRobolectricTest` (۳ آزمون Robolectric).
- **مستندات:** ایجاد `docs/NETWORKING.md` و به‌روزرسانی `ARCHITECTURE.md`، `TEST_PLAN.md`، `BUGS.md`، `CHANGELOG.md` و `PHASES.md`.

### عمداً خارج از این نسخه (فاز ۷B و فاز ۸+)
- صفحات کامل Jetpack Compose برای لابی زنده، تأیید SAS، جریان مجوزها و گیم‌پلی زنده «اسم فامیل» (فاز ۷B) و بازی‌های بعدی (فاز ۸+).

## [0.6.0-phase6] — فاز ۶: معماری ماژولار موتور بازی، کاتالوگ واقعی و نخستین بازی («اسم فامیل»)

### افزوده‌شده
- **معماری توسعه‌پذیر موتور بازی (`com.example.game.core.*`):**
  - `GameSessionEngine.kt`: تعریف `GamePluginDescriptor`، `EngineBackedGamePlugin<S, C>`، `GameSessionStateMachine`، `GameCommandCodec`، قاب مسیریابی باینری قطعی `GameCommandWireCodec` (`JGM1`, Big-Endian) داخل `VersionedPayloadEnvelope` (`jambazi/game-cmd`) و ابزارهای خواندن/نوشتن باینری بدون سریال‌سازی Java/Kotlin.
  - `RoomGameRaftBridge.kt`: پیاده‌سازی `RoomAndGameStateMachine` و `RoomGameCoordinator` با اشتقاق بذر ۳۲ بایتی قطعی از مدخل تعهدشده Raft، همگام‌سازی کامل با Ready-Lock `StartMatch`، تغییر وضعیت شرکت‌کنندگان، رأی‌گیری پایان زودهنگام فاز ۴ و فرمان سازگار با گذشته `CompleteMatch` (کد عملیات `14` در `JBG1`) برای بازگشت تمیز به `LOBBY`.
  - `HiddenStateBoundary.kt`: مرز پیش‌رو `HiddenStateSealerHook` و `HpkeHiddenStateSealerHook` متصل مستقیم به `PrivatePayloadSealer` (HPKE فاز ۵) برای بازی‌های دارای وضعیت مخفی آینده، همراه با `OpenInformationNoOpSealerHook`.
  - `LocalPrivateDraftLifecycle.kt`: کنترلر ۴ مرحله‌ای پیش‌نویس محلی خصوصی (`LOCAL_TYPING -> LOCK_FLUSHING -> COMMITTED_REVEALED -> CLEARED`).
- **نخستین پلاگین بازی واقعی — «اسم فامیل» (`com.example.game.esmfamil.*`):**
  - `PersianWordNormalizer.kt`: الفبای استاندارد ۲۷ حرفی فارسی، نرمال‌سازی قطعی (`ي/ی`، `ك/ک`، `آ/ا`، نیم‌فاصله، اعراب، کشیده) و پیشنهاد امتیاز `{0, 5, 10, 20}`.
  - `EsmFamilModels.kt`، `EsmFamilCommandsAndCodec.kt` (`JBF1`)، `EsmFamilStateMachine.kt` و `EsmFamilGamePlugin.kt`: ۱۱ ستون پیش‌فرض فارسی قابل سفارشی‌سازی، حروف غیرتکراری قطعی، قفل هم‌زمان استاپ با آستانه پویا در قطع اتصال، پنجره مهلت محدود منطقی `LOCKED_COLLECTING`، اعتبارسنجی صریح امتیاز در `{0, 5, 10, 20}`، پشتیبانی کامل از `PLAYER_HOST` و `HOSTLESS_READY_LOCK` (تأیید اکثریت قاطع) و رتبه‌بندی مسابقه‌ای (`1, 1, 3`).
- **فعال‌سازی کاتالوگ واقعی و تصویر محلی کارت بازی:**
  - تولید تصویر محلی کارت بازی `res/drawable/img_esm_famil_1797354172028.jpg` و ثبت `EsmFamilGamePlugin` (`PRODUCTION_READY`) در `DefaultGameRegistry.create()`.
- **۱۷ آزمون جدید فاز ۶ (مجموع ۱۵۴ آزمون موفق در دو اجرای متوالی بدون هشدار کامپایل):**
  - `PersianWordNormalizerAndScoringTest` (۵ آزمون)، `EsmFamilStateMachineAndCodecTest` (۷ آزمون)، `EsmFamilSqliteCrashRecoveryRobolectricTest` (۲ آزمون روی SQLite واقعی)، `EncryptedRaftEsmFamilIntegrationTest` (۲ آزمون خوشه رمزنگاری‌شده ۴ و ۳ گره‌ای)، به‌علاوه ۱ آزمون جدید کاتالوگ واقعی در `HomeShellRobolectricTest` و به‌روزرسانی هم‌تراز `GameRegistryTest`.
- **مستندات:** ایجاد `docs/GAMES.md` و به‌روزرسانی `ARCHITECTURE.md`، `TEST_PLAN.md`، `BUGS.md`، `CHANGELOG.md` و `PHASES.md`.

### بررسی امنیتی پشتیبان‌گیری (Phase 5 Spot-Check)
- تأیید شد که `AndroidManifest.xml` (`android:allowBackup="false"`)، `res/xml/backup_rules.xml` و `res/xml/data_extraction_rules.xml` (`cloud-backup` و `device-transfer`) تمام ۵ دامنه شامل `sharedpref` (`jambazi_encrypted_identity_store`) را به‌طور واقعی از پشتیبان ابری و انتقال بین دستگاهی مستثنا کرده‌اند.

### عمداً خارج از این نسخه (فازهای ۷ تا ۸)
- بدون شبکه واقعی آفلاین (Wi-Fi LAN / Hotspot / Wi-Fi Direct / Nearby / Bluetooth)، بدون صفحه کامل لابی/تأیید SAS/گیم‌پلی زنده (فاز ۷) و بدون پیاده‌سازی سایر بازی‌ها (فاز ۸+).

## [0.5.0-phase5] — فاز ۵: امنیت محلی، رمزنگاری E2E و حریم خصوصی (`Google Tink 1.16.0` + `AndroidKeyStore`)

### افزوده‌شده
- **وابستگی رمزنگاری معتبر:** افزودن `com.google.crypto.tink:tink-android:1.16.0` (`tinkAndroid = "1.16.0"`) در `gradle/libs.versions.toml` و `app/build.gradle.kts`.
- **هویت رمزنگاری، TOFU + SAS Pinning و مقایسه زمان‌ثابت (`SecurityModels.kt`, `IdentityCryptoAndStore.kt`):**
  - پشتیبانی دوگانه از `Ed25519` (Tink) و `ECDSA P-256` (`secp256r1` / `SHA256withECDSA`)، اشتقاق قطعی و غیرقابل‌جعل `PeerId` از کلید عمومی (`SHA-256`)، مقایسه زمان‌ثابت `ConstantTime` و مخزن اعتماد `PeerTrustStore` با شکست بسته `KEY_MISMATCH` هنگام جایگزینی کلید ایستا.
- **پروتکل دست‌دادن احراز هویت متقابل و SAS (`HandshakeAndSasProtocol.kt`):**
  - دست‌دادن ۳ پیامی (`ClientHello` / `ServerHello` / `ClientFinish`) با کلید موقت `X25519` (محرمانگی پیش‌رو و صفرسازی فوری اسرار موقت)، امضای رونوشت کانونیکال، اشتقاق کلیدهای جهتی مجزا (`i2r` / `r2i`) و کد ۶ رقمی فارسی SAS از طریق `HKDF-SHA256`، کنترل مهلت ۳۰ ثانیه بر حسب ساعت منطقی و مسدودسازی ترافیک پیش از تأیید صریح SAS.
- **کانال AEAD با قالب باینری `JBS1` و ضدبازپخش (`SecureFrameAndChannel.kt`):**
  - رمزنگاری سرتاسری `AES-256-GCM` (`Tink AesGcmJce`) با قید AAD روی تمام فیلدهای سرایند (`magic`, `version`, `direction`, `roomId`, `sessionId`, `senderPeerId`, `receiverPeerId`, `sequenceNumber`)، پنجره لغزان ۱۲۸ بسته‌ای (`SlidingWindowReplayFilter` با گارد خواندنی پیش از AEAD)، دفع بازتاب (`INVALID_DIRECTION`)، جداسازی اتاق/نشست و گارد سقف پیام/Nonce (`RekeyRequired`).
- **بسته‌بندی محموله‌های خصوصی با HPKE و دروازه پذیرش خوشه (`PrivatePayloadSealer.kt`):**
  - پیاده‌سازی `HPKE (RFC 9180)` با `DHKEM_X25519_HKDF_SHA256_HKDF_SHA256_AES_256_GCM` مقید به `(roomId, purpose, recipientPeerId)` و دروازه `PeerAdmissionSecurityGate` برای مسدودسازی گره‌های `UNVERIFIED`، `SAS_PENDING`، `REJECTED` و `KEY_MISMATCH`.
- **ادغام رمزنگاری با شبیه‌ساز Raft و حاکمیت اتاق (`RaftRpcBinaryCodec.kt`, `SecureFaultyTransportBridge.kt`, `DeterministicRaftCluster.kt`):**
  - کدگذار باینری قطعی `JBR1` برای تمام ۱۰ پیام `RaftMessage` و پل انتقال رمزنگاری‌شده روی `InMemoryFaultyTransport` با قلاب مهاجم فعال روی سیم.
- **آداپتور ذخیره‌سازی امن اندروید (`AndroidKeyStoreIdentityStore.kt`):**
  - پشتیبانی از نگهداری سخت‌افزاری مستقیم `ECDSA_P256` در `AndroidKeyStore` و پیچیدن بذر `ED25519` با کلید اصلی AEAD (`AndroidKeystoreKmsClient`) همراه با AAD مقید به `alias`، بدون ذخیره متن ساده روی دیسک.
- **۱۸ آزمون جدید فاز ۵ (مجموع ۱۳۷ آزمون موفق در دو اجرای متوالی بدون هشدار کامپایل):**
  - `HandshakeSasAndIdentityTest` (۸ آزمون)، `SecureFrameAndReplayTest` (۵ آزمون)، `SecureRaftAndGovernanceIntegrationTest` (۲ آزمون شامل مسدودی همتایان تأییدنشده/ردشده و آشوب کامل رمزنگاری‌شده با پیوستن/خروج پویا، Ready-Lock، انتقال رهبری، کرش/ری‌استارت، پایان زودهنگام و مهاجم فعال) و `AndroidKeyStoreIdentityStoreRobolectricTest` (۳ آزمون).
- **مستندات:** ایجاد `docs/SECURITY.md` و به‌روزرسانی `ARCHITECTURE.md`، `TEST_PLAN.md`، `BUGS.md`، `CHANGELOG.md` و `PHASES.md`.

### عمداً خارج از این نسخه (فازهای ۶ تا ۸)
- بدون کاتالوگ بازی‌های واقعی و بازی «اسم فامیل» (فاز ۶)، بدون UI تأیید SAS/لابی و بدون شبکه واقعی Wi-Fi LAN / Hotspot / Wi-Fi Direct / Nearby / Bluetooth (فاز ۷).

## [0.4.1-phase4-audit] — ممیزی فنی فاز ۴ (دروازه پیش از فاز ۵)

### اصلاح‌شده و آزموده‌شده
- **اصلاح گارد عضویت پیش از تغییر دوره در `RaftNode` (§4.2.3 / §3.10):** جابه‌جایی بررسی `!clusterConfig.isVoter(nodeId) || !clusterConfig.isVoter(request.candidateId)` در `handleRequestVoteRequest` و `!clusterConfig.isVoter(nodeId) || !clusterConfig.isVoter(request.leaderId)` در `handleTimeoutNowRequest` به **پیش از** `stepDownToFollower`؛ بدین‌ترتیب گره حذف‌شده یا غیررأی‌دهنده با ارسال `RequestVoteRequest(isLeadershipTransfer = true)` یا `TimeoutNowRequest` با دوره بالاتر دیگر نمی‌تواند `currentTerm` را بالا ببرد یا رهبر سالم خوشه را برکنار کند.
- **۵ آزمون جدید ممیزی (مجموع ۱۱۹ آزمون موفق در دو اجرای متوالی بدون هشدار کامپایل):**
  - استقلال قطعی تایمرهای ۲۰ ثانیه و ۳۰ ثانیه `RoomGovernanceStateMachine` هنگام بازپخش لاگ واحد در دو آفست ساعت محلی متفاوت (`RoomGovernanceAndRaftIntegrationTest`).
  - بازپخش `isDurableStateMachine = false` همراه با `ActionId` تکراری تعهدشده در دو اندیس متفاوت لاگ + ترکیب `JBC1` و `JBG1` + رأی فعال و کول‌داون در بازگشایی کامل SQLite (`RoomRaftStorageRobolectricTest`).
  - رفت‌وبرگشت کامل پیکربندی متعهدشده `JBC1:` در `RaftSnapshotMetadata.configurationPlaceholder` پس از بستن و بازگشایی SQLite (`RoomRaftStorageRobolectricTest`).
  - اثبات عدم احتساب خود رهبر در اکثریت `C_new` هنگام خودحذفی رهبر (§4.2.2) در خوشه ۳ به ۲ گره‌ای (`RaftDynamicMembershipTest`).
  - آزمون گارد `isLeadershipTransfer = true` و `TimeoutNowRequest` در برابر گره حذف‌شده، غیررأی‌دهنده، دوره قدیمی و لاگ قدیمی §5.4.1 (`RaftLeadershipTransferTest`).

## [0.4.0-phase4] — فاز ۴: عضویت تک‌سروری (§4.1–4.2)، انتقال رهبری (§3.10) و حاکمیت اتاق

### افزوده‌شده
- **عضویت پویا تک‌سروری Raft (§4.1–4.2):** افزودن `RaftLogEntryType.CONFIGURATION`، کدگذار باینری `ClusterConfigCodec` (`JBC1`) داخل `VersionedPayloadEnvelope`، فعال‌سازی فوری هنگام append، بازگشت قطعی هنگام کوتاه‌سازی، پیش‌شرط تعهد `NO_OP` دوره جاری، رد تغییر هم‌زمان دوم (`ConcurrentChangeInProgress`)، همگام‌سازی غیررأی‌دهنده پیش از ارتقا (`AddNonVoter` -> `isLearnerCaughtUp` -> `PromoteToVoter`)، خروج ایمن رهبر (§4.2.2)، مهار رأی‌خواهی مزاحم گره حذف‌شده (§4.2.3) و اعمال سقف ۱۲ گره.
- **انتقال رهبری (§3.10):** افزودن `TimeoutNowRequest/Response`، `transferLeadership(targetId)` با توقف موقت پیشنهادها، همگام‌سازی سریع هدف، دور زدن کنترل‌شده `PreVote` و انصراف تمیز در تایم‌اوت.
- **لایه حاکمیت اتاق خالص و قطعی (`com.example.governance`):** `RoomGovernanceModels`، `RoomGovernanceCommand` + کدگذار باینری `RoomGovernanceCodec` (`JBG1`)، `RoomGovernanceStateMachine` و `RoomGovernanceCoordinator` با جداسازی رهبر فنی Raft از میزبان انسانی، حالت الف (Ready-Lock)، حالت ب (ارتقای قطعی میزبان با `min(joinOrder)` / `min(playerId)`)، اتصال مجدد، خروج باوقار رهبر و رأی‌گیری اکثریت قاطع پایان زودهنگام (مهلت ۲۰ ثانیه، انتظار ۳۰ ثانیه و بازمحاسبه پویا در قطع بازیکن).
- **گسترش شبیه‌ساز و راستی‌آزمای ایمنی:** پشتیبانی از `addNode` و تزریق ماشین وضعیت در `DeterministicRaftCluster` و ارتقای `RaftSafetyInvariantChecker` به ۱۰ ناوردای ایمنی (شامل اکثریت پویا و ایمنی انتقال تک‌سروری §4.1).
- **۲۴ آزمون جدید فاز ۴ (مجموع ۱۱۴ آزمون موفق در دو اجرای متوالی بدون هشدار کامپایل):** `RaftDynamicMembershipTest` (۱۰ آزمون)، `RaftLeadershipTransferTest` (۴ آزمون)، `RoomGovernanceAndRaftIntegrationTest` (۸ آزمون شامل آشوب ۳ بذری) و ۲ آزمون جدید کرش SQLite واقعی در `RoomRaftStorageRobolectricTest`.
- **مستندات:** افزودن `docs/GOVERNANCE.md` و به‌روزرسانی `RAFT.md`، `ARCHITECTURE.md`، `TEST_PLAN.md`، `BUGS.md`، `CHANGELOG.md` و `PHASES.md`.

### عمداً خارج از این نسخه (فازهای ۵ تا ۸)
- بدون شبکه واقعی (LAN/Hotspot/Wi-Fi Direct/Nearby/Bluetooth)، بدون رمزنگاری Tink/SAS، بدون نصب جریانی `InstallSnapshot`، بدون UI تولیدی لابی/اتاق و بدون بازی‌های واقعی.

## [0.3.1-phase3-hardening] — ممیزی و سخت‌سازی فنی فاز ۳ (دروازه پیش از فاز ۴)

### افزوده‌شده و سخت‌سازی‌شده
- **یکتایی‌سازی پایدار در پنجره کرش بین Commit و Apply:** افزودن جدول `raft_applied_actions` (`RaftAppliedActionEntity`)، ارتقای `RaftLogDatabase` به نسخه ۲ همراه با مهاجرت صریح و غیرمخرب `MIGRATION_1_2` (`1.json -> 2.json`)، اجرای اتمیک `delegate.apply` + ثبت `ActionId` در `IdempotentActionExecutor` از طریق `RaftStorage.runAtomically`، و تراکنش‌های صریح `database.runInTransaction` در `RoomRaftStorage`.
- **`CheckQuorum` (§6.2):** پایش پیوسته تازگی تماس اکثریت در `RaftNode.tick()` و عقب‌نشینی خودکار رهبر منزوی در بازه `minElectionTimeoutMs` برای جلوگیری از اقتدار کهنه رهبر.
- **`PreVote` (§9.6):** افزودن نقش `PRE_CANDIDATE` و پیام‌های `PreVoteRequest`/`PreVoteResponse` با گارد تماس فعال رهبر تا گره جداشده هنگام بازگشت دوره رهبر سالم را مختل نکند.
- **سخت‌سازی `PayloadEnvelopeCodec`:** افزودن `PayloadEnvelopeCodecException`، محدوده نسخه پشتیبانی‌شده (`1..2`)، رد صریح نسخه‌های ناشناخته/بایت اضافی/ناقص و متد ایمن `decodeResult`.
- **۷ آزمون جدید سخت‌سازی (مجموع ۹۰ آزمون موفق در دو اجرای متوالی بدون هشدار کامپایل):** `RaftCheckQuorumAndPreVoteTest` (۴ آزمون) و ۳ آزمون جدید در `RoomRaftStorageRobolectricTest` (مهاجرت `1->2` و هر دو پنجره کرش بین `durableCommitIndex` و `lastApplied` روی SQLite واقعی).

## [0.3.0-phase3] — فاز ۳: موتور خالص اجماع Raft و شبیه‌ساز قطعی خطا

### افزوده‌شده
- **هسته خالص و مستقل از اندروید Raft (`com.example.raft.*`):** مدل‌ها (`RaftNodeId`، `ActionId`، `RaftRole`، `RaftClusterConfig` با تفکیک `voters`/`nonVoters`، `MembershipChangeBoundary`، `VersionedPayloadEnvelope` + کدگذار باینری صریح `PayloadEnvelopeCodec`، `RaftLogEntry`، `RaftHardState`، `RaftSnapshotMetadata`، `RaftMessage`) و ماشین وضعیت کامل `RaftNode` (انتخابات §5.2، قید به‌روز بودن لاگ §5.4.1، قانون تعهد دوره جاری §5.4.2 و `NO_OP` ابتدای رهبری، جایگزینی اتمیک پسوند متعارض، ترتیب اجباری دوام و یکتایی‌سازی فرمان‌ها با `IdempotentActionExecutor`).
- **ذخیره‌سازی دوگانه (`RaftStorage`):** پیاده‌سازی خالص `InMemoryRaftStorage` (با ممیزی رخدادهای پایدارسازی و قلاب تزریق کرش) و آداپتور Room اختصاصی `RaftLogDatabase` (`jambazi_raft_log.db`, `version = 1`, `exportSchema = true`, طرح صادرشده در `app/schemas/com.example.data.local.raft.RaftLogDatabase/1.json`) + `RoomRaftStorage` با دوام `WAL` و `PRAGMA synchronous = FULL` بدون دستکاری `JamBaziDatabase` فاز ۲.
- **شبیه‌ساز قطعی خطا و راستی‌آزمای ۹ ناوردای ایمنی (`com.example.raft.testing`):** `InMemoryFaultyTransport`، `DeterministicRaftCluster` و `RaftSafetyInvariantChecker` برای آزمون قطعی بدون نخ/خواب واقعی.
- **۳۷ آزمون جدید فاز ۳ (مجموع ۸۳ آزمون موفق):** پوشش تمام ۳۰ سناریوی انتخابات، تکرار، §5.4.2، پارتیشن، کرش پس از پایدارسازی و خطاهای حمل‌ونقل، مرزهای کدگذار/اسنپ‌شات/غیررأی‌دهنده، دوام و بازیابی Room WAL، خوشه ۱۲ گره‌ای و آزمون‌های آشوب بذرپذیر (`1001`, `2002`, `3003`, `4004`, `5005`, `6006`, `1212`).
- **مستندات:** افزودن `docs/RAFT.md` و به‌روزرسانی `ARCHITECTURE.md`، `TEST_PLAN.md`، `BUGS.md`، `CHANGELOG.md` و `PHASES.md`.

### اصلاح‌شده
- رفع تایم‌اوت گاه‌به‌گاه ناشی از مسدود شدن `MainLooper` در `ThemePersistenceIntegrationTest` روی Robolectric بدون تغییر کد تولیدی یا تضعیف ادعاها.

### عمداً خارج از این نسخه (فازهای ۴ تا ۸)
- بدون شبکه واقعی (Wi-Fi LAN/Hotspot/Bluetooth/Nearby/Wi-Fi Direct)، بدون رمزنگاری Tink/SAS، بدون عضویت پویا (§4.1)، PreVote، CheckQuorum، انتقال رهبری، بدون Ready-Lock/ارتقای میزبان/پایان زودهنگام، بدون تغییر UI و بدون بازی واقعی.

## [0.2.0-phase2] — فاز ۲: زیرساخت ذخیره‌سازی آفلاین (Room، SQLite WAL و DataStore)

### افزوده‌شده
- **پایگاه‌داده Room (`2.7.0`) با KSP و صدور طرح:** ایجاد `JamBaziDatabase` (`version = 1`, `exportSchema = true`) و صدور فایل طرح `app/schemas/com.example.data.local.database.JamBaziDatabase/1.json`.
- **جداول پایه و روابط:** `local_player_profile` (`LocalPlayerProfileEntity`)، `saved_game_config_presets` (`SavedGameConfigPresetEntity` با ایندکس یکتا) و `saved_game_config_entries` (`SavedGameConfigEntryEntity` با کلید خارجی `ON DELETE CASCADE`) همراه با `LocalPlayerProfileDao` و `SavedGameConfigPresetDao` و تراکنش اتمیک `savePresetWithEntries`.
- **دوام SQLite WAL + `PRAGMA synchronous = FULL`:** پیاده‌سازی `DurableWalSQLiteOpenHelperFactory` و `DatabaseDurabilityStatus` برای اعمال مداوم `WAL`، `synchronous = FULL` و `foreign_keys = ON` و تأیید اجرایی از طریق `readDurabilityStatus()`.
- **مهاجرت صریح و غیرمخرب:** ایجاد `JamBaziDatabaseMigrations` بدون هیچ `fallbackToDestructiveMigration()` و آزمون کامل طرح و مسیر واقع‌گرایانه `1 -> 2` با `MigrationTestHelper`.
- **DataStore Preferences (`1.1.7`):** افزودن `AppPreferencesKeys`، `jamBaziPreferencesDataStore` (singleton)، `DataStoreAppPreferencesRepository` و ادغام پایدار حالت پوسته در `HomeViewModel` و `AppRoot`.
- **تزریق وابستگی و مخازن:** افزودن `AppContainer`، `DefaultAppContainer`، `JamBaziApplication` و مدل‌ها/مخازن مجزای لایه `domain` و `data`.
- **مستندات و آزمون‌ها:** افزودن `docs/PERSISTENCE.md`، به‌روزرسانی مستندات زنده و افزودن ۱۳ آزمون جدید برای Room، دوام، مهاجرت، DataStore و یکپارچگی پوسته (مجموع ۴۶ آزمون موفق).

### عمداً خارج از این نسخه (فازهای ۳ تا ۸)
- بدون Raft، بدون شبکه محلی/بلوتوث/Nearby/Wi-Fi Direct، بدون رمزنگاری Tink/SAS، بدون همگام‌سازی اتاق و بدون بازی واقعی.

## [0.1.1-phase1-stabilization] — تثبیت و اصلاحات کیفی فاز ۱

### اصلاح‌شده و بهبودیافته
- **Gradle Wrapper کامل (ویندوز و یونیکس):** بازیابی فایل رسمی `gradlew.bat` و هم‌ترازسازی کامل مجموعه Wrapper برای Gradle `9.3.1` (`gradlew` اجرایی، `gradlew.bat`، `gradle/wrapper/gradle-wrapper.jar`، `gradle/wrapper/gradle-wrapper.properties`).
- **اعتبارسنجی کامل تعداد بازیکنان در `PluginVerifier`:** بررسی `validateConfig(defaultConfig, playerCount)` برای **تمام** تعداد بازیکنان پشتیبانی‌شده از `minPlayers` تا `maxPlayers` به همراه گزارش دقیق `affectedPlayerCount` در خطا.
- **اعتبارسنجی ایمن منبع تصویر و جایگزین بدون کرش:** افزودن `DrawableResourceValidator` (مستقل از UI)، پیاده‌سازی اندرویدی `AndroidDrawableResourceValidator`، کد خطای `INVALID_CARD_IMAGE_RESOURCE` در `PluginVerifier` و کامپوننت `SafeGameArtworkImage` در `HomeScreen` و `GameDetailScreen`.
- **اصلاح صادقانه وزن فونت `Vazirmatn`:** حذف ثبت‌های تکراری غیرواقعی در `Type.kt` پس از بررسی هدر OpenType (`OS/2 usWeightClass = 400`، بدون `fvar`) و ثبت صرفاً `FontWeight.Normal`.
- **سیاست ایمن پشتیبان‌گیری اندروید (`STRICT_PRIVACY`):** تنظیم `android:allowBackup="false"` در `AndroidManifest.xml` و پیکربندی صریح `<exclude>` برای تمام دامنه‌ها در `backup_rules.xml` (API 24..30) و `data_extraction_rules.xml` (`cloud-backup` و `device-transfer` برای API 31+).
- **آزمون‌های رگرسیون و نقطه ذخیره Git:** افزودن آزمون‌های واحد و Robolectric برای تمام اصلاحات، تکمیل `.gitignore` و ایجاد نقطه ذخیره Git برای فاز ۱ تثبیت‌شده.

## [0.1.0-phase1] — فاز ۱: زیرساخت پایه و قرارداد ماژولار پلاگین

### افزوده‌شده
- هویت رسمی برنامه با نام «جمع‌بازی»، شناسه یکتا (`com.aistudio.jambazi.kqvmpx`) و آیکون تطبیقی اختصاصی با پس‌زمینه لاجوردی ایرانی (`#1B2A4A`).
- فونت محلی فارسی `Vazirmatn` (`res/font/vazirmatn.ttf`) و تصویر بنر محلی WebP (`res/drawable/img_hub_hero.webp`).
- پوسته Material 3 روشن و تیره با قفل دائمی چیدمان راست‌به‌چپ (`LayoutDirection.Rtl`) و ابزار تبدیل ارقام فارسی (`PersianDigits`).
- صفحه اصلی فارسی، صفحه تنظیمات بدون انتخابگر زبان، دیالوگ شفاف‌ساز محدوده فاز ۱ و صفحه خودتوصیف جزئیات بازی (`GameDetailScreen`).
- قرارداد کامل ماژولار پلاگین (`core/gameapi`): `GameConstants`، `GameCategory`، `GameMetadata`، `GamePlugin`، `PluginVerifier` و `GameRegistry`.
- یک پلاگین صرفاً آزمایشی (`TestOnlySampleGamePlugin`) در `src/test` همراه با آزمون‌های واحد و Robolectric.
- مستندات زنده پروژه در پوشه `/docs/` شامل `ARCHITECTURE.md`، `FEATURES.md`، `TEST_PLAN.md`، `BUGS.md`، `CHANGELOG.md` و `PHASES.md`.

### عمداً خارج از این نسخه (فازهای ۲ تا ۸)
- بدون Room/DataStore، بدون Raft، بدون شبکه محلی/بلوتوث/Nearby، بدون رمزنگاری Tink و بدون پیاده‌سازی بازی واقعی.
