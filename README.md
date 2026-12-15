# OriginCare (初安)

**English** | [简体中文](README_zh.md)

> **Local-First Family Medical Records, Lab Trends & Health Vault for Android**  
> 100% Free & Open-Source · Zero Accounts · Zero Cloud Lock-in · Zero Ads

---

## The Story Behind OriginCare

Last year, my daughter **Lechu (乐初)** was born, and I stepped into a completely new role: becoming a father.

Over her first year, I took her through routine pediatric checkups, vaccinations, outpatient visits—and even a terrifying stretch when she caught Influenza A and had to stay in the NICU. Holding stacks of scattered paper reports and lab slips during those moments made one thing unmistakably clear: **a complete, well-organized health history truly matters.**

As adults, most of us missed the chance to record our health from day one—but a newborn doesn't have to. At the same time, it is never too late for adults to start today and take ownership of our own health.

Lechu just turned one recently. **OriginCare (初安)** is my first birthday gift to her—named after the *"Chu (初)"* in her name, wishing her to stay true to her original heart and grow up healthy, safe, and joyful.

---

## Why OriginCare?

Medical records, annual checkup PDFs, and lab histories are among the most private data a family owns. Yet most health apps require phone registration, upload everything to third-party servers, and charge recurring subscriptions.

**OriginCare** keeps your entire family's health history **100% on-device**—with offline OCR search, optional BYOK (Bring Your Own Key) AI structuring, standardized lab trend tracking, and AES-256-GCM encrypted backups.

---

## Screenshots

<p align="center">
  <img src="docs/screenshots/01_home_members.jpg" width="19%" alt="Family Profiles" />
  <img src="docs/screenshots/02_timeline.jpg" width="19%" alt="Medical Timeline" />
  <img src="docs/screenshots/03_lab_indicators.jpg" width="19%" alt="Lab Indicators Overview" />
  <img src="docs/screenshots/04_child_growth.jpg" width="19%" alt="Growth Curve" />
  <img src="docs/screenshots/05_settings.jpg" width="19%" alt="Encrypted Backup & Settings" />
</p>

---

## Core Features

- **100% Local-First & AES-256-GCM Backups**: All records, photos, and PDFs stay on your device. Export everything into a single encrypted `.medbak` archive—**no fixed or pre-set password required**; simply enter any custom password (4+ characters) on export and use the same password to decrypt on import (if Android appends `.bin` to the filename, it still imports normally).
- **Multi-Member Family Vault**: Manage independent profiles (allergies, blood type, visit history) with per-member toggles for **Pediatric Growth**, **Vision & Optometry**, and **Dental** records.
- **Offline OCR & Native PDF Support**: Built-in PDF viewer and on-device OCR for photos and multi-page checkup PDFs—searchable completely offline.
- **Optional BYOK AI Structuring**: Connect any OpenAI-compatible API (OpenAI, Qwen, GLM, SiliconFlow, etc.) to extract structured visits and lab panels from photos or checkup PDFs. Your API key never leaves your device.
- **Standardized Lab Dictionary & Trends**: 60+ normalized standard lab metrics prevent duplicate names across hospitals and years, with abnormal filtering, reference bands, and multi-year trend charts.
- **A4 PDF Export & Offline Reminders**: Export clean A4 medical/lab summary PDFs for doctor visits, and set local follow-up/checkup/vaccine notifications.
- **Bilingual & Dual Theme**: Supports English & Chinese, Light & Dark modes.

---

## Tech Stack

Kotlin · Jetpack Compose (Material 3) · Room (SQLite) · Google ML Kit Offline OCR · Android `PdfRenderer` / `PdfDocument` · AES-256-GCM · OkHttp3

---

## Download & Build

### Install APK
Download the signed `app-release.apk` from [Releases](../../releases) (Android 8.0 / API 26+).

### Build from Source
```bash
git clone https://github.com/zhouzhenyu01-star/OriginCare.git
cd OriginCare
./gradlew assembleDebug
```
For signed release builds, add a local `keystore.properties` (ignored by `.gitignore`):
```properties
storeFile=../your-release.jks
storePassword=your_store_password
keyAlias=your_alias
keyPassword=your_key_password
```
Then run `./gradlew assembleRelease`.

---

## Feedback & Suggestions

OriginCare is completely **free and open-source**. If you have ideas, feature requests, or run into any bugs, feel free to open an [Issue](../../issues) or start a [Discussion](../../discussions)—I read every message.

## Disclaimer

OriginCare is for personal and family health record organization only. OCR and AI outputs are for reference and **do not constitute medical advice, diagnosis, or treatment**.

## Author & License

Created by **Peter** · [MIT License](LICENSE)
