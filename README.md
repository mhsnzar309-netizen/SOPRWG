<p align="center"><img src="App/Assets/SOPRWG.png" width="128" alt="SOPRWG"></p>

# SOPRWG

مسیریابی انتخابی بازی و برنامه در ویندوز و اندروید • نسخهٔ دسکتاپ با رابط فارسی و انگلیسی

[دانلود نسخه‌های ویندوز](https://github.com/mhsnzar309-netizen/SOPRWG/releases)

فایل ZIP را کامل استخراج کنید و SOPRWG.exe را اجرا کنید. نسخهٔ قابل حمل x64 شامل دات‌نت و Xray است. برای WireGuard به [WireSock Secure Connect](https://wiresock.net/) و فایل تنظیمات شخصی نیاز دارید. در سرورها کانفیگ را وارد کنید، در بازی‌ها برنامه‌ها را انتخاب کنید و از خانه وصل شوید.

**هشدار حریم خصوصی** در نسخهٔ همراه Xray احتمال خروج مستقیم UDP یا DNS در ویندوز وجود دارد. [جزئیات](https://github.com/XTLS/Xray-core/issues/7533)

## امکانات

- تغییر رنگ نئون در تنظیمات بین Ion Cyan، Hot Pink و Matrix یا انتخاب تم روشن
- مقایسهٔ هشت تست آخر در تحلیل شبکه با نام پروفایل، زمان، مقصد، تعداد اتصال موفق، میانگین تأخیر و نوسان TCP روی پورت ۴۴۳. داده‌ها فقط در حافظه می‌مانند و پینگ بازی را نشان نمی‌دهند.
- کلیدهای Ctrl همراه با اعداد ۱ تا ۶ به ترتیب برای خانهٔ WireGuard، سرورها، بازی‌ها، تحلیل شبکه، گزارش‌ها و تنظیمات
- میان‌بر Ctrl+Alt+G برای اتصال و قطع، اسکن بازی‌ها و مدیریت اشتراک Xray

## Build with .NET 10 SDK

```sh
dotnet run --project Tests -c Release
dotnet publish App -c Release -r win-x64 --self-contained true -o product
```

For Xray, verify the archive and binaries against WireSock/InstallerReleases.json. Place xray.exe, wintun.dll, LICENSE and LICENSE-Wintun under product/xray. Include LICENSE and ThirdPartyNotices with distributions.

Based on [RouteDesk](https://github.com/hosseinpv1379/RouteDesk/tree/fba5e5215278db625ea148ded283b3197d5282f9) under the MIT license. Third-party components retain their own licenses.

## اندروید ۱۱ و بالاتر • نسخهٔ آزمایشی ۲

[دانلود APK](https://github.com/mhsnzar309-netizen/SOPRWG/raw/refs/heads/android-beta/SOPRWG-Android.apk) • [SHA-256](https://raw.githubusercontent.com/mhsnzar309-netizen/SOPRWG/android-beta/SHA256SUMS.txt)

کانفیگ را از فایل، متن یا لینک وارد کنید. برای اشتراک از HTTPS استفاده کنید. در «سرورها» پروفایل موردنظر را انتخاب و مسیر بازی‌ها و برنامه‌ها را پیش از اتصال بررسی کنید. فهرست خالی یعنی همهٔ برنامه‌ها مطابق مسیرهای کانفیگ. مسیرهای Xray برنامهٔ SOPRWG را برای جلوگیری از حلقه مستثنا می‌کنند. انتخاب بازی‌ها فهرست قبلی را جایگزین می‌کند. بعضی بازی‌ها در اندروید برچسب بازی ندارند و باید از فهرست کامل انتخاب شوند.

- WireGuard و Xray با لینک‌های VLESS، VMess، Trojan و Shadowsocks و برخی JSONهای خروجی Xray. وارد کردن JSON فقط تنظیمات سرور را می‌خواند. برخی گزینه‌های پیشرفته، لینک‌های افزونه‌دار و پروتکل‌ها پشتیبانی نمی‌شوند.
- رمزگذاری اطلاعات با AES-GCM و Android Keystore، حداکثر ۳۰۰ پروفایل، ۲۰۰ ورودی در هر بار و فایل تا ۱ مگابایت. فقط از منابع مطمئن استفاده کنید. هنگام به‌روزرسانی اشتراک، پروفایل‌های قبلی همان نشانی جایگزین می‌شوند و تنظیمات مسیر براساس نام یکسان منتقل می‌شوند.
- در حالت قطع، سه پینگ ICMP به سرور WireGuard یا سه درخواست HTTPS از طریق پراکسی Xray به www.gstatic.com انجام می‌شود. در تست خودکار میانگین امتیاز حداکثر پنج دور اخیر در همان هسته ملاک است. هشت نتیجهٔ آخر هر سرور در گزارش می‌ماند. امتیاز کمتر بهتر است.
- هشدار اختیاری هر ۱۲ ثانیه نمونه می‌گیرد و بعد از سه نمونهٔ متوالی حداقل ۱۵۰ میلی‌ثانیه، حداکثر یک بار در پنج دقیقه هشدار می‌دهد. برای دریافت اعلان مجوز بدهید. اجرای پس‌زمینه به محدودیت باتری و زنده بودن فرایند وابسته است. هنگام اتصال WireGuard اگر خود برنامه به شبکهٔ VPN دسترسی داشته باشد تست مقصد IP روی TCP 443 هم در دسترس است.
- سرور جایگزین فقط در خطای شروع تونل و هنگام باز بودن برنامه یک بار امتحان می‌شود و تنظیمات مسیر خودش را دارد. فعال شدن تونل تضمین دسترسی اینترنت نیست. این نسخه قطع خودکار همهٔ ترافیک در صورت اختلال را تضمین نمی‌کند.
- نمودار دریافت و ارسال، سابقهٔ ۲۰ اتصال، اشتراک گزارش بدون نام سرورها، تم روشن و سه رنگ نئون، اجرای برنامهٔ انتخابی و جست‌وجو. در صفحه‌کلید سخت‌افزاری Ctrl+F جست‌وجو و Ctrl+G تغییر اتصال است.
- این نسخه روی گوشی آزمایش نشده است. امکانات اختصاصی WireSock، اسکن مسیرهای ویندوز، مدیریت سرویس‌های ویندوز، برخی تنظیمات پیشرفته و به‌روزرسانی خودکار نصب‌کننده معادل کامل موبایل ندارند.

### ساخت اندروید

با JDK 17، Gradle 8.9 و Android SDK 35 از ریشهٔ مخزن اجرا کنید. اسکریپت ابتدا هش کتابخانهٔ اندروید Xray را بررسی می‌کند.

```sh
cd android
sh fetch-xray.sh
gradle :app:assembleDebug
```

AndroidLibXrayLite v26.12.11 (LGPL-3.0), Xray-core (MPL-2.0), WireGuard Android Tunnel (Apache-2.0). See android/app/src/main/assets/NOTICE. The beta is signed with a separate preview key. The smoke checks under android/checks cover sample parsing and ranking, without establishing a VPN.

## سنجش کیفیت ویندوز

در بخش سرورهای WireGuard، «تست و انتخاب خودکار» هنگام قطع بودن تونل بهترین پروفایل پاسخ‌گو را انتخاب می‌کند. امتیاز هر تست برابر مجموع میانگین تأخیر، نوسان و ده برابر درصد عدم پاسخ ICMP است. میانگین حداکثر پنج امتیاز اخیر هر پروفایل در اجرای فعلی ملاک است. سرورهایی که ICMP را مسدود کرده‌اند ممکن است همچنان کار کنند. بعد از سه نمونهٔ متوالی تأخیر تونل در حد ۱۵۰ میلی‌ثانیه یا بیشتر، حداکثر یک هشدار در پنج دقیقه نشان داده می‌شود.
