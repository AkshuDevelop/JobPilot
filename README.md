<div align="center">

# JobPilot

**Your free, personal, BYO-API Android job-search copilot.**
*Zero subscriptions. Zero paywalls. Zero dummy data. 100% local-first.*

[![Kotlin](https://img.shields.io/badge/Kotlin-2.3.0-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack_Compose-Material_3-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)](https://developer.android.com/compose)
[![minSdk](https://img.shields.io/badge/Android-API_26%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://developer.android.com)
[![Release](https://img.shields.io/badge/Release-v0.4.0-15803D?style=for-the-badge&logo=github&logoColor=white)](https://github.com/AkshuDevelop/JobPilot/releases/tag/v0.4.0)
[![License](https://img.shields.io/badge/License-Open_Source-181817?style=for-the-badge)](LICENSE)

[**Download JobPilot v0.4.0 APK**](https://github.com/AkshuDevelop/JobPilot/releases/latest) · [Changelog](CHANGELOG.md) · [Report Issue](https://github.com/AkshuDevelop/JobPilot/issues)

</div>

---

## Features

| Area | What You Get |
| --- | --- |
| **4-Tab Native UI** | **Home** (discovery feed, quick-paste, saved/verified pills), **Apps** (`Ready [N]` / `In Progress [N]` / `Sent [N]` pipeline with count bubbles), **Referrals** (auto-ranked contact finder), and **Profile** (BYO keys, live SHA-1, locations, preferences). |
| **AI Resume Tailor Engine** | Loads `assets/resume-tailor-skill.md` as Gemini's system instruction (default `gemini-3.5-flash-lite`, **Fetch Live Models**, auto-retry + fallback on `503`/`429`). Preserves up to 4 projects & 3 bullets before trimming and enforces a **Hard Identity Guard** so your real name/email are never hallucinated. |
| **ATS-Proof 1-Page PDF** | Generated on-device with `android.graphics.pdf.PdfDocument` — single-column, pure black-on-white, hard `>= 10 pt` body and `>= 0.5 in` (`36 pt`) margin floor with logged trimming. |
| **Full-Screen Smart Apply** | Smooth scrollable full-screen `Dialog` hosting an HTTPS-only WebView (auto-tailors if needed, never auto-clicks Submit) + **Send Email** tab always pre-populated with human-sounding drafts via `EmailDraftBuilder`. |
| **Automated Referral Finder** | Combines job contact metadata, optional **Apollo.io**, Serper LinkedIn dorks, and zero-key DuckDuckGo LinkedIn discovery — auto-ranked by role relevance with 1-tap **Draft Referral** and explicit approval gating. |
| **Swipe-to-Delete** | Bi-directional left/right swipe with smooth red gradient reveal on both **Home** and **Applications**. |
| **Data-Aware Assistant** | Full-screen keyboard-safe (`imePadding()`) copilot grounded in your live Room DB jobs, scores, Master Resume, and filters — with instant local categorization fallback when offline or rate-limited. |
| **India & Startup Discovery** | Direct ATS boards (Greenhouse, Lever, Ashby), zero-key search across **YC (`workatastartup.com`)**, **Instahyre**, **Internshala**, **Wellfound**, **Naukri**, **Unstop**, **LinkedIn Jobs**, plus **Remotive**, **Arbeitnow**, **Jobicy**, and **RemoteOK**. |
| **Smart Filtering & Safety** | Strict non-tech role exclusion (`isRelevantToTargetRoles`), scam/validity checker (`Verified` / `Caution` / `Likely Scam`), nearby metro-cluster amalgamation (`Delhi → Gurgaon, Noida, NCR`), and multi-facet `FilterSheet` (domain, seniority, source, sort, min score). |
| **5-Hour Job Alerts** | Periodic **WorkManager** background scanning every 5 hours with rich Android `BigTextStyle` notifications (non-destructive Room DB `MIGRATION_1_2` preserves all user data). |

---

## Design System Palette

Crafted in **Architectural Alabaster × Liquid Glass** (light) and **Warm Basalt** (dark):

| Token | Light Mode | Dark Mode | Role |
| --- | :---: | :---: | --- |
| **Canvas** | `#FBF9F5` | `#121210` | Primary screen backdrop |
| **Surface / Card** | `#F3F1EC` | `#1C1C19` | Elevated cards, pills & dock |
| **Ink / Primary** | `#181817` | `#F4F2ED` | Headlines, buttons & body ink |
| **Emerald Accent** | `#15803D` | `#4ADE80` | Verified badges, connected status & high match |

---

## Architecture

```mermaid
flowchart LR
    Sources["ATS Boards + Free Feeds\n(Greenhouse, Lever, Ashby,\nRemotive, Jobicy, RemoteOK,\nYC, Instahyre, Internshala, Wellfound)"] --> Filter["Location Clusters &\nRelevance / Scam Checker"]
    Manual["Manual Post Paste\n(LinkedIn / X / JD)"] --> Filter
    Filter --> DB[("Room DB v2\n(MIGRATION_1_2)")]
    DB --> UI["Compose Material 3 UI\n(Home, Apps, Referrals, Profile)"]
    DB --> Worker["WorkManager\n(5-Hour Auto-Scan\n+ Rich Alerts)"]
    Vault["EncryptedSharedPreferences\n(BYO API Keys)"] --> AI["Gemini Client\n(Live Models + 503 Fallback\n+ Hard Identity Guard)"]
    AI --> PDF["AtsPdfBuilder\n(1-Page Black/White PDF)"]
    PDF --> Apply["Smart Apply\n(WebView + Gmail API /\nOpen in Gmail App)"]
    AI --> Assistant["Data-Aware Assistant\n(Live Context + Local Fallback)"]
    DB --> Assistant
```

---

## BYO Setup Guide

All API keys are stored locally in `EncryptedSharedPreferences` (AES-256-GCM MasterKey). Nothing is hardcoded or shipped in the APK.

<details>
<summary><b>1. Gemini API Key (Google AI Studio)</b></summary>

1. Visit [Google AI Studio](https://aistudio.google.com/apikey) and create a key (free tier works).
2. Open **JobPilot -> Profile -> API Keys** and paste it into **Gemini API Key**.
3. Tap **Fetch Live Models** to load every model enabled for your key (default: `gemini-3.5-flash-lite`), or enter a custom model ID.
4. Tap **Test Gemini Key** to confirm connectivity. Automatic retry & fallback handle temporary `503`/`429` spikes.

</details>

<details>
<summary><b>2. Serper API Key (Optional — Google Dorks & Benchmarks)</b></summary>

1. Sign up at [serper.dev](https://serper.dev) for a free API key.
2. Paste it into **JobPilot -> Profile -> API Keys -> Serper API Key**.
3. Unlocks Google dork discovery across job boards, nearby-city queries, LinkedIn referral people search, and 7-day cached keyword benchmarking.
4. Without it, JobPilot still scans public ATS boards, Remotive/Arbeitnow/Jobicy/RemoteOK, and zero-key DuckDuckGo web search.

</details>

<details>
<summary><b>3. Apollo.io API Key (Optional — Referral Emails)</b></summary>

1. Optionally paste an **Apollo.io** API key in **JobPilot -> Profile -> API Keys** to enrich referral contact results with verified work emails.
2. Without it, the Referral Finder still runs automatic LinkedIn discovery (zero-key + Serper if configured).

</details>

<details>
<summary><b>4. Master Resume PDF</b></summary>

1. Open **JobPilot -> Profile -> Master Resume** and pick your existing PDF.
2. JobPilot extracts the text on-device, parses it once into structured JSON, and caches it locally in Room DB.
3. Your real name, email, projects, and links serve as the **Hard Identity Guard** for every tailored PDF, cold email, and referral draft.

</details>

<details>
<summary><b>5. Gmail OAuth (<code>gmail.send</code> only) & Zero-Setup Fallback</b></summary>

1. Open **JobPilot -> Profile -> Gmail OAuth** and copy both:
   - Package name: `com.jobpilot.app`
   - Live signing **SHA-1** fingerprint (one-tap copy button inside the app!)
2. In [Google Cloud Console](https://console.cloud.google.com/):
   - Enable the **Gmail API**.
   - Configure the **OAuth consent screen** (External, add your email as a Test User, scope: `https://www.googleapis.com/auth/gmail.send`).
   - Go to **Credentials -> Create OAuth client ID -> Android**, paste `com.jobpilot.app` and your **SHA-1** fingerprint.
3. Wait 2–5 minutes and tap **Connect Gmail**.

> **Skip setup entirely:** Tap **Open in Gmail App** inside **Smart Apply -> Send Email** or **Referral Review** to launch Gmail directly with the recipient, human-sounding draft, and tailored PDF already attached!

*(CLI alternative for debug SHA-1:)*
```bash
keytool -list -v -keystore ~/.android/debug.keystore \
  -alias androiddebugkey -storepass android -keypass android | grep SHA1
```

</details>

---

## Build & Install

### Run Unit Tests & Build Debug APK
```bash
./gradlew testDebugUnitTest assembleDebug
```
> Note: AGP 9.0.1 requires **JDK 17 or 21** (e.g. `JAVA_HOME="$HOME/.jdks/temurin-21"`).

### Install via Wireless ADB
```bash
adb connect <device-ip>:<connect-port>
adb devices -l
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n com.jobpilot.app/.MainActivity
```

---

## Project Structure

```text
app/src/main/java/com/jobpilot/app/
├── core/        # AppContainer DI graph, Application class
├── data/        # Models, Room DB (v2 + MIGRATION_1_2), EncryptedSharedPreferences,
│                # DataStore, ATS & FeedScanner, SerperClient, ManualPostParser,
│                # LocationClusterHelper, JobValidityChecker, WorkManager & Notifications
├── automation/  # GeminiClient, ResumeParser, KeywordBenchmarker, AtsPdfBuilder,
│                # TailoringPipeline, EmailDraftBuilder, AssistantHelper,
│                # ReferralFinder, GmailAuthManager, GmailSender, EmailIntentHelper, SmartApplyWebView
└── ui/          # Compose Material 3 theme, 4-tab shell, Swipe-to-Delete, FilterSheet,
                 # Full-screen SmartApplySheet, AssistantSheet & ReferralFinderSheet
```

---

<div align="center">
<sub>Personal, free, open-source project. Always review tailored resumes, emails, referrals, and application forms before submitting.</sub>
</div>
