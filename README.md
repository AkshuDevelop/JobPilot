<div align="center">

# JobPilot

**Your free, personal, BYO-API Android job-search copilot.**
*Zero subscriptions. Zero paywalls. Zero dummy data. 100% local-first.*

[![Kotlin](https://img.shields.io/badge/Kotlin-2.3.0-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack_Compose-Material_3-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)](https://developer.android.com/compose)
[![minSdk](https://img.shields.io/badge/Android-API_26%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://developer.android.com)
[![Release](https://img.shields.io/badge/Release-v0.26.0-15803D?style=for-the-badge&logo=github&logoColor=white)](https://github.com/AkshuDevelop/JobPilot/releases/tag/v0.26.0)
[![License](https://img.shields.io/badge/License-Open_Source-181817?style=for-the-badge)](LICENSE)

[**Download JobPilot v0.26.0 APK**](https://github.com/AkshuDevelop/JobPilot/releases/latest) · [Changelog](CHANGELOG.md) · [Report Issue](https://github.com/AkshuDevelop/JobPilot/issues)

> **v0.26.0 Highlights:** Token-bucket `AiRateLimiter` (32 RPM, `Retry-After` backoff), `BatchJobScorer` with `url+jdHash` LRU cache, Code-Mode compact DOM (<4K chars) + batched Smart Apply via `STRUCTURED_FAST`, Gmail `BOUNCED`/`AUTO_REPLY`/`REPLIED_IN_SPAM`/`FOLLOW_UP_DUE` classifier, pure JVM `Boundaries.kt` interfaces, 10 MB HTTP cache, orphaned PDF pruning, and full Chromium WebView teardown.

</div>

---

## Features

| Area | What You Get |
| --- | --- |
| **4-Tab Native UI** | **Home** (discovery feed, quick-paste, saved/verified pills), **Apps** (`Ready [N]` / `In Progress [N]` / `Sent [N]` pipeline with count bubbles), **Referrals** (3-tier contact finder + LinkedIn DM flow), and **Profile** (NVIDIA NIM + Gemini keys, Connected Portals, live SHA-1, locations). |
| **NVIDIA NIM + Gemini Router** | Primary provider toggle (**NVIDIA NIM** default `nvidia/llama-3.3-nemotron-super-49b-v1.5` \| **Google Gemini** `gemini-3.5-flash-lite`) with searchable live model picker, encrypted keys, and automatic cross-provider fallback on error or rate limit. |
| **Immutable Entity Lock** | `ResumeEntityLock` locks identity, education, project titles/links/stacks, and experience companies/dates verbatim; auto-corrects proper-noun typos (`PeerLing` → `PeerLink`); and strips unevidenced skills not backed by rendered bullets. |
| **Connected Portals & Logins** | Dedicated full-screen hub (`PortalLoginsScreen`) with persistent WebView cookies & real `PortalCookieHelper` verification (`Signed in` / `Session expired` / `Not signed in`) for all 7 portals: **LinkedIn, Naukri, Internshala, Wellfound, Instahyre, Unstop, and Indeed** — plus **`Sign in to all portals`** guided flow and offscreen `PortalCrawler`. |
| **Universal Smart Apply** | Persistent cookies, automatic tailored PDF attachment via `onShowFileChooser`, structured field schema scanning, React/Vue/Angular native setter autofill, non-submit **`Next Step`** navigation, and pre-populated **Send Email** drafts. |
| **Strict Leaf-URL Firewall & Purge** | `JobUrlFilter` uses a positive single-job leaf-URL whitelist (default **REJECT**), blocks aggregator/directory pages (`"jobs in"`, `"Top 10"`, `"167 jobs"`), `purgeInvalidSearchJobs()` clears stale invalid rows on scan, and `JdPageFetcher` + WebView fallback hydrate full JDs. |
| **Geo + Seniority Gates** | Hard-rejects foreign-only remote roles (US/EU/UK/Canada/LATAM/EMEA) for India users and `Senior`/`Staff`/`Lead`/`3+ yrs` roles when targeting `Student / Intern` or `Fresher (0–1 yr)`. |
| **Redesigned Multi-Facet Filters** | Country selector, Preferred Cities, separate multi-select **Job Type** & **Seniority**, searchable 19-domain catalog with **`+ Add custom domain`**, and honest **Sources** badges (`Connected` / `Sign in` / `Active`). |
| **3-Tier Referral Finder** | Live hiring/referral post search, verbatim JD email extraction, and 1-tap **Find Referrers on LinkedIn** with auto-copied human DM drafts (zero hallucinated emails). |
| **5-Hour Alerts & Pre-Gen** | Periodic **WorkManager** scanning every 5 hours with rich Android notifications + `PreGenerationWorker` preparing tailored PDFs and drafts in the background. |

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
<summary><b>0. NVIDIA NIM API Key (Recommended Primary Provider)</b></summary>

1. Visit [build.nvidia.com](https://build.nvidia.com/) and generate a free API key (`nvapi-...`).
2. Open **JobPilot -> Profile -> API Keys**, choose **NVIDIA NIM** as the Primary Provider, and paste it into **NVIDIA API Key**.
3. Tap **Fetch Live Models** (endpoint: `integrate.api.nvidia.com/v1/models`) — Nemotron models are pinned at the top (default: `nvidia/llama-3.3-nemotron-super-49b-v1.5`).
4. Keep **Auto-Fallback** enabled so JobPilot transparently falls back to Google Gemini if a provider rate-limits or errors.

</details>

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
