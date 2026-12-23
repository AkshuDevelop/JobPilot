# JobPilot Automation Layer

Complete Resume Tailor Engine + Gmail OAuth & Smart Apply automation for JobPilot.

## Architecture Overview

```
com.jobpilot.automation/
├── gemini/           # Gemini 2.5 Flash client with structured JSON I/O
├── benchmarker/      # Keyword benchmarking with 7-day cache + Serper search
├── tailor/           # ResumeTailorEngine - orchestrates full pipeline
├── pdf/              # PdfBuilder - on-device ATS PDF generation
├── gmail/            # GmailOAuthManager - gmail.send scope only
├── webview/          # SmartApplyWebView - JS field detection + AI fill
└── worker/           # ApplicationAutomationWorker - WorkManager integration
```

## Core Components

### 1. GeminiClient (`gemini/GeminiClient.kt`)
- Single-call token-efficient client using `gemini-2.5-flash`
- `responseMimeType = "application/json"` with strict JSON schema
- System prompt loaded from `assets/resume-tailor-skill.md`
- User prompt: structured JSON `{ masterResumeJson, targetJD, benchmarkKeywordsJson, roleMode }`
- Output schema: `{ tailoredResumeJson, coldEmailJson, referralDraftJson, keywordsMatched[], gaps[], changeLog[], jdRedFlags[] }`
- Exponential backoff retry + rate limit handling
- API key from `EncryptedPrefsVault`

### 2. KeywordBenchmarker (`benchmarker/KeywordBenchmarker.kt`)
- Input: `targetJD`, `roleFamily`
- Checks `KeywordBenchmarkCacheEntity` (7-day TTL) → returns cached if fresh
- Else: Serper search for 2-3 similar live postings (`site:linkedin.com/jobs`, `site:indeed.com`, etc.)
- Extracts 4 layers: Must-Have, Preferred, Hidden Verb+Skill Phrases, Exact Title/Domain Dialect
- Ranks by frequency across postings + importance (Must-Have > Responsibility > Preferred)
- Maps terms: Direct Match, Rephraseable Match (Developer Synonym Map), Genuine Gap
- Saves to `KeywordBenchmarkCacheEntity`, returns ranked keywords

### 3. ResumeTailorEngine (`tailor/ResumeTailorEngine.kt`)
- Orchestrates: `KeywordBenchmarker` → `GeminiClient` → `PdfBuilder`
- Input: `JobEntity`, `ResumeProfileEntity`
- Auto-detects Role-Mode (Intern/Fresher vs Full-Time vs AI/ML) from JD + background
- Runs Steps 1-5 from `resume-tailor-skill.md`
- Output: `TailoredResumeResult` (pdfPath, keywordsMatched, gaps, changeLog, jdRedFlags, coldEmail, referralDraft)

### 4. PdfBuilder (`pdf/PdfBuilder.kt`)
- On-device ATS PDF using `android.graphics.pdf.PdfDocument`
- Pure black-on-white, single-column linear layout
- Hard floor: body ≥ 10pt, margins ≥ 0.5in (uses 0.55-0.65in)
- Headings 11.5-13pt, Name 16-18pt
- Disabled ligatures, contact in body (not header/footer)
- Right-aligned dates (`Mon YYYY - Mon YYYY`), clickable `mailto:`/LinkedIn/GitHub
- 1-page trimming order (logs every cut):
  1. Drop score-0 and weakest score-1
  2. Tighten 3rd-line bullets by 1-3 words
  3. Trim older roles 4-5 bullets → 2-3
  4. Drop optional Summary/secondary Certs before core
  5. Adjust vertical spacing only as final polish
- Filename: `FirstName_LastName_TargetRole_Resume.pdf` (ASCII underscores)
- Saves to app files dir, returns `File`

### 5. GmailOAuthManager (`gmail/GmailOAuthManager.kt`)
- Google Sign-In with `gmail.send` scope **only**
- Stores `refresh_token` in `EncryptedPrefsVault`
- Auto-refreshes `access_token` before expiry
- MIME multipart builder: text/plain body + PDF attachment (`application/pdf`)
- Configurable daily cap (default 25/day from DataStore)
- Explicit user approval required for referral emails
- Sends via Gmail API (`users.messages.send`) with raw base64url MIME

### 6. SmartApplyWebView (`webview/SmartApplyWebView.kt`)
- WebView with JS injection for field detection
- Detects: `input`, `textarea`, `select`, `[contenteditable]`
- Maps fields to resume data (name, email, phone, linkedin, github, education, experience, skills, cover letter)
- "Auto-Fill with AI" button: calls `GeminiClient` for field-specific answers
- User taps final Submit manually (no auto-submit)
- Screenshot/PDF preview of filled form before submit

### 7. ApplicationAutomationWorker (`worker/ApplicationAutomationWorker.kt`)
- `OneTimeWorkRequest` for auto-apply
- Chains: `ResumeTailorEngine` → `SmartApplyWebView` (for forms) OR `GmailOAuthManager` (for emails)
- Updates `ApplicationEntity` segment: `ready` → `progress` → `sent`
- Respects daily cap, network constraints

## Data Entities

### ResumeProfileEntity
Stores parsed master resume JSON (`parsedJson`) - parse PDF only once.

### KeywordBenchmarkCacheEntity
7-day TTL cache for keyword benchmarks, keyed by `roleFamily_targetJdHash`.

### ApplicationEntity
Tracks application status: `ready` → `progress` → `sent` with delivery status.

## Security

- All secrets (Gemini API key, Serper API key, Gmail tokens) stored in `EncryptedPrefsVault` using `EncryptedSharedPreferences` with AES256-GCM
- Gmail scope limited to `gmail.send` only
- No hardcoded secrets anywhere

## Usage

### Initialize
```kotlin
val automationModule = AutomationModule(context)
val resumeTailorEngine = automationModule.getResumeTailorEngine()
```

### Tailor Resume
```kotlin
val request = ResumeTailorEngine.TailorRequest(job = jobEntity, resumeProfile = profileEntity)
val result = resumeTailorEngine.tailorResume(request)
// result.pdfPath, result.keywordsMatched, result.gaps, result.changeLog, result.jdRedFlags
// result.coldEmail, result.referralDraft
```

### Send Email Application
```kotlin
val gmailManager = automationModule.createGmailOAuthManager(activity)
// After user signs in:
gmailManager.sendEmail(
    to = recruiterEmail,
    subject = "Application: ${job.title}",
    bodyText = coldEmail,
    attachment = GmailOAuthManager.Attachment(pdfBytes, "application/pdf", "Resume.pdf")
)
```

### Web Form Application
```kotlin
val webView = findViewById<WebView>(R.id.webview)
val smartApply = automationModule.createSmartApplyWebView(activity, webView, resumeProfile)

smartApply.setOnFormDetected { fields ->
    // Show detected fields to user
}

smartApply.setOnFillComplete { success ->
    // Enable submit button
}

smartApply.loadUrl(applicationUrl)

// User taps "Auto-Fill with AI" button:
smartApply.autoFillWithAI(jobDescription)

// User reviews, then taps Submit manually
```

### Background Auto-Apply
```kotlin
ApplicationAutomationWorker.enqueue(
    context = context,
    jobId = jobId,
    resumeProfileId = profileId,
    applyMethod = "email", // or "webform"
    recruiterEmail = "recruiter@company.com",
    isReferral = false
)
```

## Critical Design Decisions

1. **Single structured Gemini call** per qualifying job (JD scoring + Resume Tailor + cold email + referral draft)
2. **Cache parsed Master Resume JSON locally** (`ResumeProfileEntity.parsedJson`) — parse PDF only once
3. **7-day keyword benchmark cache reuse** via `KeywordBenchmarkCacheEntity`
4. **Honesty trace**: every skill in Skills must appear in a bullet
5. **Anti-Slop Audit**: cut clichés, no consecutive same-verb bullets, replace vague claims
6. **Gmail**: `gmail.send` scope ONLY, explicit approval for referrals, daily cap enforced

## Dependencies Required

```gradle
// Core
implementation "androidx.room:room-runtime:2.6.1"
implementation "androidx.room:room-ktx:2.6.1"
kapt "androidx.room:room-compiler:2.6.1"

// Security
implementation "androidx.security:security-crypto:1.1.0-alpha06"

// Network
implementation "com.squareup.okhttp3:okhttp:4.12.0"
implementation "com.google.code.gson:gson:2.10.1"

// Google Auth & Gmail API
implementation "com.google.android.gms:play-services-auth:21.0.0"
implementation "com.google.api-client:google-api-client-android:2.3.0"
implementation "com.google.apis:google-api-services-gmail:v1-rev20231113-2.0.0"

// WorkManager
implementation "androidx.work:work-runtime-ktx:2.9.0"

// WebView
implementation "androidx.webkit:webkit:1.12.0"

// JavaMail for MIME
implementation "com.sun.mail:android-mail:1.6.7"
implementation "com.sun.mail:android-activation:1.6.7"

// Coroutines
implementation "org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3"
```

## Asset Files

- `app/src/main/assets/resume-tailor-skill.md` — System instruction for Gemini (copied from reference)

## Testing Checklist

- [ ] GeminiClient: JSON schema validation, retry logic, rate limit handling
- [ ] KeywordBenchmarker: Cache hit/miss, Serper search, 4-layer extraction, synonym mapping
- [ ] ResumeTailorEngine: Role-mode detection, full pipeline orchestration
- [ ] PdfBuilder: ATS layout, 1-page trimming order, filename convention, clickable links
- [ ] GmailOAuthManager: OAuth flow, token refresh, MIME building, daily cap, referral approval
- [ ] SmartApplyWebView: Field detection, classification, AI fill, manual submit
- [ ] ApplicationAutomationWorker: WorkManager chaining, status updates, constraints