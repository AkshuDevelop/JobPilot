# JobPilot

A free, personal, BYO-API Android job-search assistant inspired by Hopin — **zero subscriptions, zero paywalls, zero dummy data**. Everything runs locally on your phone using your own API keys.

## What It Does

- **4 clean tabs**:
  - **Home**: Quick-paste composer for LinkedIn/X posts or raw JDs, live dashboard counters, assistant chat, and one-tap scan.
  - **Jobs**: Deduplicated job discovery feed (Serper Google dorks + free public Remotive/Arbeitnow feeds) with Remote/NCR filters, match scores, red-flag alerts, and Smart Apply.
  - **Applications**: Pipeline board (`READY` / `PROGRESS` / `SENT`), 1-page ATS-safe PDF preview/share, email draft review, and daily send-cap enforcement.
  - **Referrals & Settings**: Referral drafts requiring explicit user approval before sending, BYO API key vault, Gmail OAuth connection, Master Resume upload, appearance mode, and scan preferences.
- **Resume Tailor Engine**: Loads `app/src/main/assets/resume-tailor-skill.md` as the Gemini system instruction (`gemini-2.5-flash`, structured JSON output). Combines JD scoring, Role-Mode switching (`INTERN_FRESHER` / `FULL_TIME` / `AI_ML`), red-flag detection, keyword benchmarking (7-day Room cache), Anti-Slop Audit, and email/referral drafts into **one single Gemini call** per qualifying job.
- **ATS-Proof 1-Page PDF**: Generated entirely on-device using `android.graphics.pdf.PdfDocument` — single-column, pure black-on-white, hard floor of `>= 10 pt` body font and `>= 0.5 in` (`36 pt`) margins, with deterministic trimming logged if content overflows.
- **Smart Apply WebView**: In-app browser with JS form-field detection and AI-assisted autofill. **Never auto-clicks Submit** — you always review and tap Submit yourself.
- **Security & Privacy**:
  - API keys stored in `EncryptedSharedPreferences` (AES-256-GCM MasterKey).
  - Jobs, applications, referrals, chat history, cached resume profile, and 7-day keyword benchmarks stored locally in **Room DB**.
  - Periodic background scanning via **WorkManager** (every 12 hours when connected and enabled).
  - Gmail integration requests the **minimal `gmail.send` scope only**.

## Setup (BYO Keys)

All keys are entered inside the app under **Settings**. Nothing is hardcoded or shipped in the APK.

### 1. Gemini API Key (`GEMINI_API_KEY`)
1. Go to [Google AI Studio](https://aistudio.google.com/apikey).
2. Create an API key (free tier works with `gemini-2.5-flash`).
3. Open **JobPilot -> Settings -> API Keys** and paste it into **Gemini API Key**.

### 2. Serper API Key (`SERPER_API_KEY`)
1. Go to [serper.dev](https://serper.dev) and sign up for a free API key.
2. Paste it into **JobPilot -> Settings -> API Keys -> Serper API Key**.
3. Enables Google dork discovery (`linkedin.com/posts`, `x.com`, `docs.google.com/forms`, Greenhouse, Lever, Ashby) and 7-day cached keyword benchmarking.
4. *Optional*: Without a Serper key, JobPilot still scans free public feeds (Remotive and Arbeitnow) and accepts manually pasted posts.

### 3. Gmail OAuth (`gmail.send` scope only)
To send applications and approved referrals directly from your Gmail account:

1. In [Google Cloud Console](https://console.cloud.google.com/):
   - Create or select a project.
   - Enable the **Gmail API**.
   - Configure the **OAuth consent screen** (External, add your email as a Test User).
   - Add the single scope: `https://www.googleapis.com/auth/gmail.send`.
2. Create an **OAuth Client ID** of type **Android**:
   - Package name: `com.jobpilot.app`
   - Get your **debug SHA-1 fingerprint**:
     ```bash
     keytool -list -v -keystore ~/.android/debug.keystore \
       -alias androiddebugkey -storepass android -keypass android | grep SHA1
     ```
   - For a release keystore, replace the keystore path/alias:
     ```bash
     keytool -list -v -keystore /path/to/your-release.jks -alias your-alias | grep SHA1
     ```
   - Paste the `SHA-1` value into the Android OAuth Client in Google Cloud Console.
3. In **JobPilot -> Settings -> Gmail**, enter the OAuth Client ID (if required) and tap **Connect Gmail**.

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
