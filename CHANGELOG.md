# Changelog

All notable changes to **JobPilot** will be documented in this file.

## [0.1.0] - 2026-12-22

### Added
- Initial native Android (Kotlin + Jetpack Compose Material 3) release of **JobPilot** (`com.jobpilot.app`, minSdk 26 / targetSdk 35).
- **4-tab UI shell**: Home (quick-paste composer, dashboard counters, AI assistant chat), Jobs (discovery feed, filters, red flags, Smart Apply), Applications (`READY` / `PROGRESS` / `SENT` pipeline + PDF preview/share), and Referrals & Settings (approval-gated referrals, BYO key vault, Gmail OAuth, Master Resume upload, appearance mode).
- **Zero dummy data**: App starts completely clean until the user provides API keys, uploads a Master Resume, or pastes a job post.
- **Room Database** with deduplicated jobs (`normalizedUrlHash` unique index), applications, referrals, chat history, cached Master Resume profile, and 7-day keyword benchmark cache.
- **Security & Preferences**: `EncryptedSharedPreferences` vault for BYO `GEMINI_API_KEY`, `SERPER_API_KEY`, and Gmail OAuth metadata; DataStore Preferences for filters, daily email cap (default 25/day), target roles, min match score, auto-scan toggle, and appearance mode.
- **Job Discovery**:
  - `SerperClient` for Google dork searches (`linkedin.com/posts`, `x.com`, `docs.google.com/forms`, Greenhouse/Lever/Ashby) and live benchmark posting lookups.
  - `FeedScanner` for free zero-key public JSON job feeds (Remotive and Arbeitnow).
  - `ManualPostParser` for pasting LinkedIn/X posts or raw JDs directly into the app.
  - `JobScanWorker` (WorkManager) for periodic 12-hour background scanning.
- **Resume Tailor Engine**:
  - `GeminiClient` loading `assets/resume-tailor-skill.md` as `system_instruction` with `gemini-2.5-flash` structured JSON output (single combined call for scoring, tailoring, red flags, email draft, and referral draft).
  - `ResumeParser` for on-device PDF text extraction (including `FlateDecode` streams) and one-time caching into Room DB.
  - `KeywordBenchmarker` with 7-day Room cache and JD fallback.
  - `AtsPdfBuilder` generating ATS-safe 1-page single-column pure black-on-white PDFs (`>= 10 pt` body / `>= 0.5 in` margin floor) with deterministic trimming log.
  - `TailoringPipeline` orchestrating end-to-end tailoring and creating pending referral drafts when recruiter contacts are found.
- **Gmail OAuth & Sending**:
  - `GmailAuthManager` requesting the minimal `https://www.googleapis.com/auth/gmail.send` scope only.
  - `GmailSender` building RFC 2822 MIME `multipart/mixed` emails with PDF attachments, enforcing daily send caps and requiring explicit `APPROVED` status before sending referrals.
- **Smart Apply WebView**: In-app Compose `WebView` with JS form-field scanning and AI-assisted autofill that never auto-clicks Submit.
- **CI/CD**: GitHub Actions workflow (`.github/workflows/release-apk.yml`) running unit tests, building the debug APK, and publishing tagged GitHub Releases (`JobPilot-v*.apk`).
- **Unit Tests**: JUnit tests covering URL normalization/hashing/deduplication, manual post parsing, and `kotlinx.serialization` round-trips for AI/resume models.
