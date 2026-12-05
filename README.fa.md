<div align="center">

# کیپ شیتس (Keep Sheets)

**یک ماشین تحریر برای یادداشت‌هایتان.** یک ورق کاغذ، یک کالسکه که مکان‌نما را دنبال می‌کند و پشتیبانی کامل از فارسی.

[![Build](https://github.com/KhodeMeity/KeepSheets/actions/workflows/build.yml/badge.svg)](https://github.com/KhodeMeity/KeepSheets/actions/workflows/build.yml)
[![Release](https://img.shields.io/github/v/release/KhodeMeity/KeepSheets)](https://github.com/KhodeMeity/KeepSheets/releases/latest)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)

[English](README.md) | فارسی

</div>

<div dir="rtl">

## چرا کیپ شیتس؟

بیشتر برنامه‌های یادداشت شبیه فرم هستند. کیپ شیتس شبیه نشستن پشت ماشین تحریر است: خط تایپ سر جایش می‌ماند،
کاغذ زیرش بالا می‌رود و یک کالسکه‌ی کوچک با میله‌ی حروف روی ریل می‌لغزد. برای کسانی ساخته شده که فارسی و انگلیسی
می‌نویسند و می‌خواهند حروف درست به هم وصل شوند.

## امکانات

- **نوشتن:** خط تایپ ثابت، چرخش کاغذ، صدا و لرزش اختیاری، لمس برای جابه‌جایی مکان‌نما، انتخاب با نگه‌داشتن، کپی/برش/چسباندن، Undo/Redo
- **فارسی در اولویت:** تشخیص جهت هر خط، وصل ماندن حروف، همسان شدن راهنما و سمت کالسکه با زبان کیبورد، شش فونت فارسی
- **عکس:** چسباندن عکس به برگه، جابه‌جایی و تغییر اندازه با اسلایدر
- **تاپیک:** دسته‌بندی یادداشت‌ها با `#` و فیلتر در صفحه‌ی اصلی
- **حالت خواندن:** صفحه به‌صورت یک ورق روان با امکان انتخاب و کپی
- **ظاهر:** حالت روز و شب، انواع کاغذ، پارازیت کاغذ و پیش‌نمایش زنده در Studio
- **اشتراک‌گذاری:** متن ساده یا کارت PNG که دقیقاً کپی چیزی است که در ویرایشگر می‌بینید
- **خصوصی:** همه‌چیز روی دستگاه می‌ماند و برنامه مجوز اینترنت ندارد

## دانلود

آخرین APK را از بخش **[Releases](https://github.com/KhodeMeity/KeepSheets/releases)** بگیرید:

- `vX.Y.Z`: نسخه‌ی شماره‌دار
- `Latest build` (پیش‌انتشار): هر بار که کد جدید ارسال شود، خودکار ساخته می‌شود

۱. فایل `KeepSheets-<version>.apk` را روی گوشی دانلود کنید.
۲. بازش کنید و اجازه‌ی نصب از این منبع را بدهید.

## ساخت از روی کد

نیاز: JDK 17 و Android SDK 35 (یا Android Studio).

</div>

```bash
git clone https://github.com/KhodeMeity/KeepSheets.git
cd KeepSheets
./gradlew assembleDebug
```

<div dir="rtl">

بدون ابزار محلی هم می‌توانید پروژه را Fork کنید؛ GitHub Actions با هر Push یک APK می‌سازد.

## مشارکت و مجوز

راهنمای مشارکت در [CONTRIBUTING.md](CONTRIBUTING.md) است. کد با مجوز [MIT](LICENSE) منتشر می‌شود؛ فونت‌ها و
صداها شرایط خودشان را دارند ([THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)).

</div>
