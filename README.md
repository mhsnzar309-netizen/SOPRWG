<p align="center"><img src="App/Assets/SOPRWG.png" width="128" alt="SOPRWG"></p>

# SOPRWG

مسیریابی انتخابی بازی و برنامه در ویندوز، با رابط فارسی و انگلیسی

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
