# Changelog

All notable changes to JobPilot will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [0.1.0] - 2026-12-22

### Added
- **4-Tab Navigation**: Home (jobs + chat), Applications (3 segments), Referrals (5 statuses), Profile
- **Hidden Job Discovery**: Serper API integration for LinkedIn, Indeed, Glassdoor, company career pages
- **AI Resume Tailoring**: Gemini 1.5 Flash generates tailored 1-page resumes with honesty trace
- **Keyword Benchmarking**: 7-day cached benchmarks with synonym mapping for role families
- **Smart Apply**: One-tap tailored PDF generation + Gmail send with daily cap (50/day)
- **Referral Management**: Full lifecycle tracking (Ready → Progress → Sent → Replied → Declined)
- **Chat Interface**: Natural language commands ("Scan for backend roles in SF")
- **PDF Generation**: Built-in `android.graphics.pdf.PdfDocument` with smart trim order (projects → older experience → skills → education → certifications → achievements)
- **Encrypted Storage**: EncryptedSharedPreferences for API keys, Gmail tokens, daily counters
- **Gmail OAuth**: Secure token storage, MIME message building, scope validation (send/compose/modify)
- **User Preferences**: DataStore for appearance (Light/Dark/System), notifications, daily scan, app cap
- **Periodic Scanner**: WorkManager daily background job discovery (configurable keywords/locations)
- **Application Automation**: WorkManager for batch sending with segment transitions
- **Material3 Design**: Custom warm alabaster (light) / basalt (dark) theme with glassmorphism bottom bar
- **Manual DI**: AppContainer pattern — no Hilt/Koin overhead
- **Unit Tests**: 8 test suites covering all core functionality (MockK, Turbine, Robolectric)

### Technical Details
- **Min SDK**: 26 (Android 8.0)
- **Target SDK**: 35 (Android 14)
- **Compile SDK**: 35
- **Kotlin**: 1.9.22
- **Java**: 17
- **Compose BOM**: 2024.08.00
- **Room**: 2.6.1 (KSP)
- **WorkManager**: 2.9.0
- **OkHttp**: 4.12.0 + Moshi 1.15.1
- **Coil**: 2.5.0
- **Google Play Services Auth**: 20.7.0

### Database Schema (6 tables)
- `jobs` — Discovered job postings with deduplication via urlHash
- `applications` — Ready/Progress/Sent segments with delivery status
- `referrals` — Referral requests with 5 status states
- `chat_messages` — Conversation history
- `resume_profiles` — Parsed resume JSON with versioning
- `keyword_benchmark_cache` — 7-day TTL cached benchmarks

### Security
- No hardcoded secrets — all API keys via EncryptedSharedPreferences
- Gmail OAuth tokens encrypted at rest
- No cloud backend — all data stays on device
- ProGuard rules for release builds

### CI/CD
- GitHub Actions: build on version tags, run tests, upload APK to Release
- Gradle cache for faster builds

---

## [Unreleased]

### Planned
- [ ] LinkedIn Easy Apply automation (WebView-based)
- [ ] Cover letter generation (Gemini)
- [ ] Interview prep: company research + question generation
- [ ] Export applications to CSV/Sheets
- [ ] Widget for quick scan/status
- [ ] Backup/restore to Google Drive (encrypted)
- [ ] Multi-language support
- [ ] Accessibility improvements (TalkBack, switch access)