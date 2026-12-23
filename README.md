# JobPilot

**Free, personal, BYO-API job hunting automation for Android.**

JobPilot automates your job search: discovers hidden roles, tailors your resume with AI, generates 1-page PDFs, sends applications via Gmail, and manages referral requests — all running locally on your phone with your own API keys.

## 🎯 Features

| Feature | Description |
|---------|-------------|
| **Hidden Job Discovery** | Scrapes LinkedIn, Indeed, Glassdoor, company career pages via Serper API |
| **AI Resume Tailoring** | Gemini 1.5 Flash rewrites your resume to match each job (1-page, honesty trace) |
| **Smart Apply** | Generates tailored PDF + email, sends via Gmail API with daily cap |
| **Referral Management** | Track referral requests through Ready → Progress → Sent → Replied |
| **Chat Interface** | Natural language commands: "Scan for backend roles in SF" |
| **4-Tab UI** | Home (jobs + chat), Applications (3 segments), Referrals (5 statuses), Profile |
| **Local-First** | Room DB, EncryptedSharedPreferences, WorkManager — no cloud backend |
| **BYO API Keys** | Your Gemini & Serper keys stored encrypted on device |
| **Gmail OAuth** | Secure token storage, daily send limits, scope validation |

## 🏗 Architecture

```
┌─────────────────────────────────────────────────────────────┐
│                        JobPilot App                          │
├─────────────────────────────────────────────────────────────┤
│  UI Layer (Compose)                                          │
│  ├── HomeScreen (Job List + Chat Composer)                  │
│  ├── ApplicationsScreen (Ready/Progress/Sent segments)      │
│  ├── ReferralsScreen (5 status columns)                     │
│  └── ProfileScreen (Stats, Preferences, API Keys, Gmail)    │
├─────────────────────────────────────────────────────────────┤
│  ViewModels (State + Business Logic)                         │
│  ├── HomeViewModel      │  ApplicationsViewModel            │
│  ├── ReferralsViewModel │  ProfileViewModel                 │
├─────────────────────────────────────────────────────────────┤
│  Repository Layer                                            │
│  ├── JobRepository       │  ApplicationRepository           │
│  ├── ReferralRepository  │  ResumeRepository                │
│  └── KeywordBenchmarkRepository                             │
├─────────────────────────────────────────────────────────────┤
│  Data Layer                                                  │
│  ├── Room Database (6 tables)                               │
│  ├── EncryptedSharedPreferences (API keys, tokens)          │
│  ├── DataStore (user preferences)                           │
│  └── WorkManager (periodic scanner, application sender)     │
├─────────────────────────────────────────────────────────────┤
│  Network Layer                                               │
│  ├── GeminiClient (resume tailor, chat)                     │
│  ├── SerperClient (job search)                              │
│  └── GmailOAuthManager (OAuth + send)                       │
├─────────────────────────────────────────────────────────────┤
│  Utilities                                                   │
│  ├── PdfBuilder (1-page PDF with trim logic)                │
│  └── JobDiscoveryService (scraper orchestration)            │
└─────────────────────────────────────────────────────────────┘
```

### Tech Stack

- **Language**: Kotlin 1.9.22
- **UI**: Jetpack Compose (Material3), Compose BOM 2024.08.00
- **Database**: Room 2.6.1 (KSP)
- **Background**: WorkManager 2.9.0
- **Storage**: DataStore (preferences), EncryptedSharedPreferences (secrets)
- **Network**: OkHttp 4.12 + Moshi, Google Play Services Auth
- **PDF**: `android.graphics.pdf.PdfDocument` (built-in)
- **Images**: Coil 2.5.0
- **DI**: Manual (AppContainer) — no Hilt/Koin
- **Testing**: JUnit 4, MockK, Turbine, Robolectric 4.11

## 🚀 Setup

### Prerequisites

- Android Studio Koala+ / JDK 17
- Android device/emulator (API 26+)
- Firebase project for Google Services (OAuth)

### 1. Clone & Configure

```bash
git clone https://github.com/yourusername/JobPilot.git
cd JobPilot
```

### 2. Add Google Services Config

1. Create a Firebase project at [console.firebase.google.com](https://console.firebase.google.com)
2. Add Android app with package name `com.jobpilot`
3. Download `google-services.json`
4. Place at `app/google-services.json`

```bash
cp app/google-services.json.template app/google-services.json
# Edit with your Firebase config
```

### 3. Build & Install

```bash
# Debug build
./gradlew assembleDebug

# Run unit tests
./gradlew testDebugUnitTest

# Install via ADB (with smoke test)
./scripts/adb_install_test.sh
```

## 🔑 BYO Keys Setup

### Gemini API Key (Required for resume tailoring & chat)
1. Get key from [Google AI Studio](https://aistudio.google.com/apikey)
2. Open JobPilot → Profile → API Keys
3. Enter Gemini API Key → Save

### Serper API Key (Required for job discovery)
1. Get key from [Serper.dev](https://serper.dev)
2. Open JobPilot → Profile → API Keys
3. Enter Serper API Key → Save

### Gmail OAuth (Required for sending applications)
1. Open JobPilot → Profile → Gmail
2. Tap "Connect Gmail"
3. Select your Google account
4. Grant Gmail send/compose permissions

## 📱 Wireless ADB (Optional)

```bash
# On device: Settings → Developer Options → Wireless debugging
adb tcpip 5555
adb connect <device-ip>:5555

# Then run install script
./scripts/adb_install_test.sh
```

## 🏃 Running

### Development
```bash
# Build debug APK
./gradlew assembleDebug

# Run unit tests
./gradlew testDebugUnitTest

# Run connected tests (requires device)
./gradlew connectedAndroidTest
```

### Release
```bash
# Tag a version
git tag v0.1.0
git push origin v0.1.0

# GitHub Action builds APK and attaches to Release
```

## 📁 Project Structure

```
JobPilot/
├── app/
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/com/jobpilot/
│   │   │   │   ├── JobPilotApplication.kt      # Manual DI container
│   │   │   │   ├── MainActivity.kt             # Compose + NavHost + BottomBar
│   │   │   │   ├── automation/                 # WorkManager workers
│   │   │   │   ├── data/
│   │   │   │   │   ├── db/                     # Room entities, DAOs, database
│   │   │   │   │   ├── network/                # Gemini, Serper, Gmail clients
│   │   │   │   │   ├── preferences/            # EncryptedPrefsVault, DataStore
│   │   │   │   │   └── repository/             # Repositories
│   │   │   │   ├── ui/
│   │   │   │   │   ├── components/             # BottomBar, ChatComposer, StatusBar
│   │   │   │   │   ├── home/                   # HomeScreen, HomeViewModel
│   │   │   │   │   ├── applications/           # ApplicationsScreen, ViewModel
│   │   │   │   │   ├── referrals/              # ReferralsScreen, ViewModel
│   │   │   │   │   ├── profile/                # ProfileScreen, ViewModel
│   │   │   │   │   └── theme/                  # Theme, colors, typography
│   │   │   │   └── util/                       # PdfBuilder
│   │   │   ├── res/                            # Resources
│   │   │   └── AndroidManifest.xml
│   │   └── test/                               # Unit tests
│   ├── build.gradle.kts
│   └── google-services.json.template
├── scripts/
│   └── adb_install_test.sh
├── build.gradle.kts
├── settings.gradle.kts
└── README.md
```

## 🧪 Testing

```bash
# All unit tests
./gradlew testDebugUnitTest

# Specific test class
./gradlew testDebugUnitTest --tests "com.jobpilot.ResumeTailorEngineTest"

# With coverage
./gradlew testDebugUnitTestCoverage
```

### Test Coverage Targets
- ResumeTailorEngineTest: Gemini mock, 1-page PDF, honesty trace, keyword matching
- KeywordBenchmarkerTest: Cache hit/miss, 7-day TTL, synonym mapping
- PdfBuilderTest: Margins ≥0.5in, body ≥10pt, 1-page trim order, filename convention
- JobDiscoveryRepositoryTest: Deduplication by urlHash, scraper integration
- EncryptedPrefsVaultTest: Put/get/clear, encryption verified
- GmailOAuthManagerTest: MIME building, daily cap enforcement, scope validation
- ApplicationAutomationWorkerTest: Segment transitions, daily cap
- UserPreferencesTest: DataStore persistence, Appearance enum

## 🔄 CI/CD

GitHub Actions workflow (`.github/workflows/release-apk.yml`):
- Triggers on version tags (`v*.*.*`)
- Sets up JDK 17 + Android SDK
- Caches Gradle
- Builds debug APK
- Runs unit tests
- Uploads APK to GitHub Release with auto-generated notes

## 📋 Changelog

See [CHANGELOG.md](CHANGELOG.md)

### v0.1.0 (Initial Release)
- 4-tab navigation (Home, Applications, Referrals, Profile)
- Hidden job discovery via Serper (LinkedIn, Indeed, Glassdoor, company sites)
- AI resume tailoring with Gemini 1.5 Flash (honesty trace, keyword matching)
- 1-page PDF generation with smart trim order
- Smart Apply: tailored PDF + Gmail send with daily cap
- Referral tracking (Ready → Progress → Sent → Replied → Declined)
- Chat interface for natural language commands
- Encrypted API key storage, Gmail OAuth, DataStore preferences
- Periodic background scanner (WorkManager)
- Material3 design with custom warm alabaster/basalt theme

## 🤝 Contributing

1. Fork the repository
2. Create a feature branch
3. Make your changes
4. Run tests: `./gradlew testDebugUnitTest`
5. Submit a PR

## 📄 License

MIT License — see [LICENSE](LICENSE) for details.

## ⚠️ Disclaimer

JobPilot is a personal productivity tool. Use responsibly:
- Respect job board Terms of Service
- Don't spam recruiters
- Review all AI-generated content before sending
- Your API keys never leave your device

---

**Built with ❤️ for job seekers who want to automate the grind, not the human touch.**