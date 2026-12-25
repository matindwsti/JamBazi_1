# راهنمای راه‌اندازی سرور رله آنلاین «جمع‌بازی» (`JBRL`)

این بسته شامل فایل‌های لازم برای اجرای مستقل سرور رله بدون دانش (Zero-Knowledge) «جمع‌بازی» روی کامپیوتر شخصی یا سرور VPS است. سرور رله هرگز متن ساده بازی یا پیام‌های رمزنگاری‌شده `HPKE / AEAD JBS1` را نمی‌بیند.

---

## ۱. ساخت فایل اجرایی JAR (آفلاین)

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
$env:ANDROID_HOME = "C:\Users\user\AppData\Local\Android\Sdk"
.\gradlew.bat :app:packageRelayServerJar --offline --console=plain
```

خروجی ساخته می‌شود در:
- `app/build/libs/jambazi-relay-server.jar`

---

## ۲. اجرای سریع روی کامپیوتر / شبکه محلی (برای تست فوری با گوشی)

```powershell
java -jar app/build/libs/jambazi-relay-server.jar --host 0.0.0.0 --port 7443
```

سپس در اپلیکیشن جمع‌بازی ← **ساخت/پیوستن اتاق ← اتاق آنلاین (کد ۶رقمی)**، آدرس سرور را به این شکل وارد کنید:
- `tcp://<PC_LOCAL_IP>:7443` (مثلاً `tcp://192.168.1.10:7443`)

---

## ۳. استقرار نهایی روی VPS با Docker + TLS (`tls://<your-domain>:7443`)

1. فایل `jambazi-relay-server.jar` را کنار فایل‌های پوشه `deploy/relay/` کپی کنید.
2. در `nginx-stream-tls.conf` عبارت `<DOMAIN>` را با نام دامنه خود جایگزین کنید (گواهی Let's Encrypt در `/etc/letsencrypt/live/<DOMAIN>/`).
3. پورت `7443/tcp` را در فایروال باز کنید (`ufw allow 7443/tcp`).
4. سرویس را اجرا کنید:
```bash
docker compose up -d --build
```
5. در اپلیکیشن جمع‌بازی آدرس `tls://<your-domain>:7443` را وارد کنید.

---

## ۴. اجرای مستقیم بدون Docker (`systemd`)

1. کاربر `jambazi` را بسازید و فایل `jambazi-relay-server.jar` را در `/opt/jambazi-relay/` قرار دهید.
2. فایل `jambazi-relay.service` را در `/etc/systemd/system/` کپی کنید.
3. فعال‌سازی:
```bash
sudo systemctl daemon-reload
sudo systemctl enable --now jambazi-relay
```
*(پیشنهاد می‌شود در حالت systemd، `RELAY_HOST=127.0.0.1` بماند و Nginx/Caddy روی پورت عمومی `7443` لایه TLS را پایان دهد.)*
