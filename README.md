# JobPilot

A free, personal, BYO-API Android job-search assistant inspired by Hopin — **zero subscriptions, zero paywalls, zero dummy data**. Everything runs locally on your phone using your own API keys.

## What It Does

- **4 clean tabs**:
  - **Home**: Quick-paste composer for LinkedIn/X posts or raw JDs, **`All` | `Saved (N)` | `Verified (N)`** filter bar, **Score All** local scam/validity re-scorer, header **Save** bookmark icon, 3-tile actions (**`Smart Apply`** | **`Referral`** | **`Open Link`**), validity badges (`Verified` / `Caution` / `Likely Scam`), assistant chat, and one-tap scan.
  - **Applications**: Pipeline board (`READY` / `PROGRESS` / `SENT`), 1-page ATS-safe PDF preview/share, email draft review, and daily send-cap enforcement.
  - **Referrals**: Automated contact finder (job contact metadata, optional **Apollo.io**, Serper LinkedIn dorks, and zero-key public LinkedIn search) auto-ranked by role relevance with one-tap **Draft Referral** and explicit approval before sending.
  - **Profile & Settings**: BYO API key vault (Gemini + **`Fetch Live Models`** selector + 503 auto-retry/fallback, Serper, optional Apollo.io), clear Gmail OAuth status card with live APK **SHA-1** copy, **Open in Gmail App** fallback, Master Resume upload, **Preferred Locations + Nearby Cities amalgamation**, appearance mode, and 5-hour scan preferences.
- **Resume Tailor Engine & Hard Identity Guard**: Loads `app/src/main/assets/resume-tailor-skill.md` as the Gemini system instruction (default **`gemini-3.5-flash-lite`**, live model discovery via **`Fetch Live Models`**, automatic retry + model fallback on HTTP `503`/`429`, structured JSON output). Enforces your real name/email from Master Resume (never hallucinating another name) and includes `EmailDraftBuilder` so cold emails and referral drafts are never blank.
- **Local Scam/Validity Checker**: Zero-API-key heuristic automatically checks every ingested job for unpaid/fee/bond/WhatsApp/MLM red flags and trusted ATS domains, computing `VERIFIED` / `CAUTION` / `LIKELY_SCAM` and a baseline match score against your Master Resume and target roles.
- **India-Focused & Wider Job Discovery**: Direct public ATS JSON boards (Greenhouse, Lever, Ashby) for India & India-hiring tech companies, zero-key DuckDuckGo HTML search (`linkedin.com/jobs`, `internshala.com`, `wellfound.com`, `naukri.com`, `unstop.com`), Serper Google dorks with nearby-city expansion, and free public feeds (**Remotive**, **Arbeitnow**, **Jobicy**, **RemoteOK**) with smart EU/Germany/Canada noise filtering.
- **ATS-Proof 1-Page PDF**: Generated entirely on-device using `android.graphics.pdf.PdfDocument` — single-column, pure black-on-white, hard floor of `>= 10 pt` body font and `>= 0.5 in` (`36 pt`) margins, with deterministic trimming logged if content overflows.
- **Full-Screen One-Tap Smart Apply**: Opens in a full-screen dialog with smooth WebView scrolling, automatically tailors a resume if needed, and offers a 2-segment **`Fill Form`** (never auto-clicks Submit) | **`Send Email`** (always pre-populated with human-sounding draft; send via Gmail API or **Open in Gmail App** with attached PDF) flow.
- **Security & Privacy**:
  - API keys stored in `EncryptedSharedPreferences` (AES-256-GCM MasterKey).
  - Jobs, applications, referrals, chat history, cached resume profile, and 7-day keyword benchmarks stored locally in **Room DB** (v2, non-destructive `MIGRATION_1_2`).
  - Periodic background scanning via **WorkManager** every **5 hours** with rich job-match notifications (`POST_NOTIFICATIONS` on Android 13+).
  - Gmail integration requests the **minimal `gmail.send` scope only**.

## Setup (BYO Keys)

All keys are entered inside the app under **Profile -> API Keys**. Nothing is hardcoded or shipped in the APK.

### 1. Gemini API Key (`GEMINI_API_KEY`)
1. Go to [Google AI Studio](https://aistudio.google.com/apikey).
2. Create an API key (free tier works with **`gemini-3.5-flash-lite`**).
3. Open **JobPilot -> Profile -> API Keys**, paste your key, pick your model (`gemini-3.5-flash-lite` default, `gemini-3.5-flash`, `gemini-2.5-flash-lite`, `gemini-2.0-flash`, or custom ID), and tap **Test Gemini Key**.

### 2. Serper API Key (`SERPER_API_KEY`)
1. Go to [serper.dev](https://serper.dev) and sign up for a free API key.
2. Paste it into **JobPilot -> Profile -> API Keys -> Serper API Key**.
3. Enables Google dork discovery across Indian & global job boards, nearby-city queries, LinkedIn referral people search, and 7-day cached keyword benchmarking.
4. *Optional*: Without a Serper key, JobPilot still scans free public feeds (Remotive, Arbeitnow, Jobicy, RemoteOK) and accepts manually pasted posts.

### 3. Apollo.io API Key (Optional)
1. Optionally add an **Apollo.io** API key in **Profile -> API Keys** to enrich referral contact discovery with work emails.
2. Without it, the Referral Finder still searches LinkedIn via Serper (if configured) and always provides a one-tap **Open LinkedIn People Search** link + manual entry form.

### 4. Gmail OAuth (`gmail.send` scope only) & Gmail App Fallback
To send applications and approved referrals directly from your Gmail account via API:

1. In [Google Cloud Console](https://console.cloud.google.com/):
   - Create or select a project.
   - Enable the **Gmail API**.
   - Configure the **OAuth consent screen** (External, add your email as a Test User).
   - Add the single scope: `https://www.googleapis.com/auth/gmail.send`.
2. Create an **OAuth Client ID** of type **Android**:
   - Package name: `com.jobpilot.app`
   - **Easiest**: Copy the live signing **SHA-1** fingerprint directly inside **JobPilot -> Profile -> Gmail OAuth -> Copy SHA-1** (fixes `DEVELOPER_ERROR 10`).
   - Or get it from the command line:
     ```bash
     keytool -list -v -keystore ~/.android/debug.keystore \
       -alias androiddebugkey -storepass android -keypass android | grep SHA1
     ```
   - Paste the `SHA-1` value into the Android OAuth Client in Google Cloud Console.
3. *Zero-OAuth Fallback*: Even before setting up Google Cloud OAuth, tap **Open in Gmail App** in **Smart Apply -> Send Email** or **Referral Review** to launch Gmail with the recipient, human-sounding draft, and tailored PDF already attached.

### 4. Master Resume PDF
1. Open **JobPilot -> Settings -> Master Resume**.
2. Pick your existing resume PDF.
3. JobPilot extracts the text on-device, parses it once into structured JSON (using Gemini if configured, or local regex fallback), and caches it in Room DB so subsequent job tailoring never re-uploads your raw PDF.

## Build & Install

### Prerequisites
- JDK 17 or 21
- Android SDK (API 35)
- Gradle (or `./gradlew` if wrapper is generated)

### Run Unit Tests & Build Debug APK
```bash
./gradlew testDebugUnitTest assembleDebug
```
Output APK: `app/build/outputs/apk/debug/app-debug.apk`

### Install via Wireless ADB
1. Enable **Wireless debugging** on your Android phone (`Developer options -> Wireless debugging`).
2. Pair and connect (if not already connected):
   ```bash
   adb pair <device-ip>:<pair-port>
   adb connect <device-ip>:<connect-port>
   ```
3. Verify connection and install:
   ```bash
   adb devices -l
   adb install -r app/build/outputs/apk/debug/app-debug.apk
   adb shell am start -n com.jobpilot.app/.MainActivity
   ```

## Download Prebuilt APK

Prebuilt debug APKs are published automatically on [GitHub Releases](https://github.com/AkshuDevelop/JobPilot/releases) whenever a `v*` tag is pushed. Download `JobPilot-vX.Y.Z.apk` and install it directly on your Android device (Android 8.0 / API 26+).

## Architecture Overview

```text
app/src/main/java/com/jobpilot/app/
├── core/        # AppContainer DI graph, Application class
├── data/        # Models, Room DB & DAOs, EncryptedSharedPreferences, DataStore,
│                # SerperClient, FeedScanner, ManualPostParser, Repository, WorkManager
├── automation/  # GeminiClient, ResumeParser, KeywordBenchmarker, AtsPdfBuilder,
│                # TailoringPipeline, GmailAuthManager, GmailSender, SmartApplyWebView
└── ui/          # Compose Material 3 theme, navigation shell (4 tabs), screens & ViewModels
```

## License

Personal, free, open-source project. Use responsibly and always review tailored resumes, cold emails, referrals, and application forms before submitting.
