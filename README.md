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

## اندروید ۱۱ و بالاتر

[دانلود APK آزمایشی](https://github.com/mhsnzar309-netizen/SOPRWG/raw/refs/heads/android-beta/SOPRWG-Android.apk)

فایل WireGuard را وارد کنید. برای عبور ترافیک برنامه‌های مشخص، دکمهٔ مسیریابی را بزنید و آن‌ها را انتخاب کنید. فهرست خالی یعنی تمام برنامه‌ها مطابق AllowedIPs کانفیگ مسیریابی می‌شوند. اگر کانفیگ استثنا داشته باشد همان استثناها حفظ می‌شوند. پس از تأیید مجوز VPN، فعال شدن تونل و حجم ترافیک را بررسی کنید. فعال بودن تونل به‌تنهایی دسترسی اینترنت را تضمین نمی‌کند.

اندروید یک پروفایل در حافظه نگه می‌دارد. بعد از پایان فرایند باید فایل مجدداً وارد شود. این نسخه Xray، رتبه‌بندی سرورها و هشدار ویندوز را ندارد. امضا آزمایشی است و ممکن است برای نسخهٔ بعدی به حذف برنامه نیاز باشد.

برای ساخت از سورس، پوشهٔ android را با Android Studio، JDK 17، Gradle 8.9 و SDK 35 باز کنید. هستهٔ رسمی WireGuard Android Tunnel و کتابخانهٔ AndroidX Collection تحت مجوز Apache 2.0 استفاده شده‌اند.

## سنجش کیفیت ویندوز

در بخش سرورهای WireGuard، «تست و انتخاب خودکار» هنگام قطع بودن تونل بهترین پروفایل پاسخ‌گو را انتخاب می‌کند. امتیاز هر تست برابر مجموع میانگین تأخیر، نوسان و ده برابر درصد عدم پاسخ ICMP است. میانگین حداکثر پنج امتیاز اخیر هر پروفایل در اجرای فعلی ملاک است. سرورهایی که ICMP را مسدود کرده‌اند ممکن است همچنان کار کنند. بعد از سه نمونهٔ متوالی تأخیر تونل در حد ۱۵۰ میلی‌ثانیه یا بیشتر، حداکثر یک هشدار در پنج دقیقه نشان داده می‌شود.
