# Changelog

All notable changes to **JobPilot** will be documented in this file.

## [0.31.0] - 2026-12-30

### Fixed
- **Milestone 1 — PDFBox, Tailoring & Token Efficiency:**
  - Added `pdfbox-android:2.0.27.0` (`PDFBoxResourceLoader.init` in `JobPilotApplication`), replacing raw CMap/stream parsing as primary extractor with `PDDocument` + `PDFTextStripper(sortByPosition = true)` + per-page `PDAnnotationLink`/`PDActionURI` extraction. Fixed wrapped bullet continuations in `parseStructuredSectionsLocally` and removed hardcoded `"AKSHAT"` trigger from legacy CID repair helper.
  - Hardened `TailoringPipeline` (`ensureTailoredApplication` deserializes `TailoredResumeOutput` + checks `length() > 1024L`; passes `cleanRawText` to `sanitizeEducation`/`ResumeEntityLock`; removes hardcoded `"Ankush"` replace; aligns timeout message).
  - Hardened `AtsPdfBuilder` (per-job `resumes/job_${jobId}/` dirs, `paint.breakText` URL wrapping, non-overlapping `drawLeftRightLine`, Page 2 overflow handling instead of clipping, `40pt` default / `36pt` min margin).
  - Hardened `ResumeEntityLock` (word-boundary regex so `Git`≠`digital` and `Java`≠`JavaScript`, stricter Levenshtein thresholds with tie rejection, similarity-ranked `findBestLockedProject`).
  - Wired `AiRateLimiter` into `GeminiClient`, skipped redundant `masterResumeRawText` when projects/skills already exist, added `finish_reason == "length"` truncation retry in `NvidiaNimClient`, and pinned `PINNED_MODELS` only when present in `/v1/models`.
- **Milestone 2 — Referral Policy & Human-Only Outreach:**
  - Split `EmailRecipientValidator` with subdomain matching (`mail.linkedin.com` blocked), `isRoleOrCareersMailbox`, `isBlockedForReferral`, and `isBlockedForDirectApplication`.
  - Stopped `ReferralFinder` from fabricating `careers@`/`hr@` inside human `candidates` (returned separately as `companyCareersFallbackEmail`), added real Google DoH DNS MX check (`hasMxRecordViaDoH`), fixed `.co.in`/multi-part suffix domain extraction, and ranked verified named humans above pattern guesses.
  - Passed `candidateName` from `JobPilotApp` into `findContacts(...)`, prevented `SmartApplySheet` from silently auto-filling role/careers/MX-suggested emails, split multi-recipient checks & added `ClipData` in `EmailIntentHelper`, and cleaned empty bullet em-dash in `EmailDraftBuilder`.
- **Milestone 3 — Code-Mode Smart Apply & DataTransfer Auto-Upload:**
  - Wired `controller.activePdfFile` into `executeAgentAction("attach_pdf")` calling `uploadResumeViaDataTransfer` before falling back to native picker.
  - Ignored passive reCAPTCHA v3 badges in `hasLoginOrCaptcha`, added 6s timeout disposal on `onCreateWindow` throwaway popup WebViews, and aligned Internshala playbook to return `done` before final Submit.
- **Milestone 4 — Data Loss Prevention, Filtering & State Sync:**
  - Protected user-saved jobs and jobs with `ApplicationEntity` rows from `purgeInvalidSearchJobs()`.
  - Fixed `ASSIGNMENT_TRAP_KEYWORDS` (no longer flags `"coding test"`/`"assignment"` as scams), anchored `US_STATE_LOC_REGEX`, fixed `JobNotificationHelper` count (`highScoreJobs.size`), split `Pune`/`Mysore`/`Coimbatore` clusters, routed `sendAssistantMessage` through `aiRouter`, and cleared `hunterApiKey` in `onClearKeys`.

## [0.30.0] - 2026-12-30

### Fixed
- **Live Tailoring Timeout (`30s`):** `NvidiaNimClient.evaluateAndTailorJob` now explicitly sends `enableThinking = false` with `maxTokens = 4096` so Nemotron returns full tailored resume JSON in ~2–4s instead of burning >30s in reasoning tokens.
- **Line-by-Line CID Spacing Collapse:** Fixed `ResumeParser.collapseInterCharSpaces` (which previously swallowed newlines via `\s{2,}` leaving `P R O J E C T S J o b P i l o t` spaced), now splitting cleanly by line, restoring section headers (`SUMMARY`, `EDUCATION`, `PROJECTS`, `EXPERIENCE`, `SKILLS`), and recovering every project/experience/skill from existing Room DB resumes.
- **Never Reuse Cached Empty PDFs:** `TailoringPipeline.ensureTailoredApplication` now rejects cached `ApplicationEntity` PDFs whose `tailoredJson` has zero projects and zero skill lines so tapping Tailor automatically regenerates the full resume.

## [0.29.0] - 2026-12-30

### Fixed
- **Root Cause of Empty Tailored Resume (CID-Shifted `-29` PDF Text!):** Live on-device DB inspection proved `resume_profile.rawText` was decoded `-29` ASCII-shifted with single-character spacing (`"$ . 6 + $ 7"` instead of `"AKSHAT"`, `"3 5 2 - ( & 7 6"` instead of `"PROJECTS"`), causing both local parsing and AI tailoring to see 0 projects, 0 skills, and 0 experience!
  - Added `ResumeParser.normalizeCidShiftedText(raw)` auto-detecting and repairing `-29` CID-shifted + spaced PDF text cleanly on import AND on existing Room DB resumes inside `TailoringPipeline.kt` (no re-upload required!).
  - Live-tested all 3 pinned NVIDIA NIM models against the live API (`nemotron-3.5-super-vl-120b-a12b`: **0.44s OK**, `nemotron-3-nano-omni-30b-a3b-reasoning`: **0.45s OK**, `nemotron-3.5-lightning-30b-a3b`: **0.48s OK**; confirmed old `llama-3.3-nemotron-super-49b-v1.5` returns `410 Gone`).

## [0.28.0] - 2026-12-30

### Fixed
- **Empty Tailored Resume Root Cause (Projects/Experience/Skills Deleted):**
  - Added deterministic zero-AI `ResumeParser.parseStructuredSectionsLocally(rawText, uris)` so **Projects**, **Experience**, **Skills**, **Education**, and **Summary** are always parsed during Onboarding AND used as fallback during Profile import (never stripping resumes down to just name/phone/education).
  - Wired `ResumeParser.aiProviderOverride = aiRouter` in `AppContainer.kt` so Profile Master Resume import works with NVIDIA NIM (not just Gemini).
  - Added automatic `rawText` re-hydration in `TailoringPipeline.kt` so existing resumes already saved in Room DB immediately recover all projects, experience, and skills without even re-uploading.
  - Added a zero-project-deletion safety net in `TailoringPipeline.kt` restoring any projects/experience/skills dropped by an LLM.
- **Smart Apply Missing Form Controls Fix:** Updated `CAPTURE_COMPACT_DOM_JS` to prioritize active dialog/form controls (`input`, `textarea`, `select`, `combobox`, `radio`, `checkbox`, `contenteditable`) **before** header/footer `<a>` links, relaxed `opacity: 0` filtering for custom-styled form inputs, and raised the control cap from `60` → `90`.

## [0.27.0] - 2026-12-30

### Fixed
- **NVIDIA NIM `"did not contain text"` Root Cause:**
  - `AiTaskProfile.STRUCTURED_FAST` now sends `"chat_template_kwargs": { "enable_thinking": false }` (gracefully stripped on HTTP 400 retry) with `max_tokens = 1536`, `temperature = 0.0`.
  - `AiTaskProfile.REASONING` raised to `max_tokens = 4096` so Nemotron reasoning models never truncate mid-thought.
  - Added resilient `extractMessageText(...)` reading `message.content` first and extracting JSON from `message.reasoning_content` if `content` is null/blank, plus automatic single retry with `enable_thinking = false` and `max_tokens = 4096`.
  - Pinned verified live models at the top of the picker (default: `nvidia/nemotron-3.5-super-vl-120b-a12b`, backup: `nvidia/nemotron-3-nano-omni-30b-a3b-reasoning`, fallback: `nvidia/nemotron-3.5-lightning-30b-a3b`) and filtered out broken preview models (`nemotron-3-ultra-550b-a55b`, `kimi-k3.1-pro`).
- **Single-Shot `ApplicationBundleGenerator` & Hard 30s Tailoring Timeout:** Added `ApplicationBundleGenerator` combining tailored resume JSON (all projects preserved & locked via `ResumeEntityLock`), Hook-Proof-Ask cold email, LinkedIn DM, and cover note. Wrapped AI tailoring in a hard `30s` timeout with a deterministic locked-Master-Resume fallback (JD-reordered projects) so tailoring never hangs.
- **Direct JS `DataTransfer` Resume Upload:** Added `SmartApplyModalHelper.buildDataTransferUploadJs` and `SmartApplyController.uploadResumeViaDataTransfer` to inject tailored PDF bytes directly into `<input type="file">` without picker crashes.

## [0.26.0] - 2026-12-30

### Added
- **AI Rate Limiter, Task Profiles & Batch Scoring:** Added thread-safe token-bucket `AiRateLimiter` (32 RPM default, coroutine `delay()`, `Retry-After` aware exponential backoff) and `AiTaskProfile` (`STRUCTURED_FAST` temp `0.0` / `768` tokens, `REASONING` temp `0.25` / `2048` tokens) wired into `AiRouter` and `NvidiaNimClient` with JSON auto-repair retry. Added `BatchJobScorer` (5–8 jobs/call + `url+SHA-256(jd)` LRU cache) wired directly into `JobPilotRepository.scanAllSources()` and `AppContainer`.
- **Fakeable Boundary Interfaces (`Boundaries.kt`):** Added pure JVM `Clock`, `HttpFetcher`, `DomBridge`, `GmailClient`, `AiClient`, and `BoundaryResult` contracts wired into `SmartApplyAgent` and `GmailReplyTracker` for fast sub-second JVM testing.
- **Code-Mode Compact DOM & Batched Smart Apply:** Added `CAPTURE_COMPACT_DOM_JS` / `captureCompactDomMap()` (stripped compact JSON under ~4,000 chars), `executeBatchedPlan(...)`, and crisp `BatchExecutionDiff` summaries inside `SmartApplyWebView` & `SmartApplyAgent` (routed through `AiTaskProfile.STRUCTURED_FAST`).
- **Gmail Reply Classification & Follow-Up Tracking:** Added pure JVM `classifyInboundMessage` (self-sent ignore, `BOUNCED`, `AUTO_REPLY`, `REPLIED_IN_SPAM`, `REPLIED`) and day-5 `isFollowUpDue` pass wired into `GmailReplyTracker` with battery-not-low + exponential backoff scheduling.
- **Storage Pruning, HTTP Caching & Chromium Teardown:** Added `10 MB` disk `Cache` + `ConnectionPool(5, 5m)` to `AppContainer.httpClient`, `StoragePruner.pruneOrphanedPdfs(...)` (>30d unreferenced PDFs) and battery-not-low/backoff scheduling in `JobScanWorker`, and full Chromium teardown (`stopLoading`, `loadUrl("about:blank")`, `clearHistory`, `removeAllViews`, `destroy`) across `SmartApplyWebView`, `PlatformInboxChecker`, `PortalCrawler`, and `PortalLoginSheet`.

## [0.25.0] - 2026-12-30

### Added
- **Gmail Readonly Reply Tracking & Platform Alerts:** Extended `GmailAuthManager` to request `gmail.readonly` alongside `gmail.send` with actionable re-auth handling. Upgraded `GmailReplyTracker` with periodic 90-minute WorkManager polling (`includeSpamTrash=true`, `maxResults=40`) matching sent referrals (saving `replySnippet`/`replyUpdatedAt`), sent applications, and platform alert emails (`Internshala`, `LinkedIn`, `Naukri`, `Wellfound`, `Unstop`, `Instahyre`). Added `PlatformInboxChecker` (offscreen WebView reusing `PortalCookieHelper` cookies) and `JobNotificationHelper.notifyPlatformMessages(...)` with `[SPAM]` badge support.
- **Additive Room v3 -> v4 Migration:** Added `MIGRATION_3_4` (no `DROP TABLE`, no destructive migration) adding `replySnippet`/`replyUpdatedAt` on `referrals`, `platform_alerts` table + indices, and performance indices on `jobs` (`isSaved`, `validityStatus`, `matchScore`, `updatedAt`).
- **Universal Smart Apply Agent v2:** Enhanced `CAPTURE_SNAPSHOT_JS` with `validationErrors`, `hasLoginOrCaptcha`, and `hasVisibleFinalSubmit`; made `waitForPageChange(...)` wake early on validation errors. `SmartApplyAgent` now pauses immediately on login/CAPTCHA/OTP walls, injects validation errors at the top of prompts, pauses after 3 consecutive unchanged `pageHash` steps, and pauses cleanly when final `Submit` is visible with no unfilled required fields. Added generic multi-page career site fallback guidance in `SmartApplyPlaybook`.

### Performance & Reliability
- **Faster Cold Start & Crash Resilience:** Converted 16 heavy dependencies in `AppContainer` to `by lazy` so `Application.onCreate()` avoids synchronous crypto/Keystore/DB/client work on the main thread. Installed a non-swallowing `UncaughtExceptionHandler` (`JobPilotCrash`) and pre-warmed `database`, `keyVault`, and periodic Gmail reply tracking on `Dispatchers.IO`.
- **Smooth 60fps Search in `HomeScreen`:** Split monolithic filtering into `gateFilteredJobs` (runs only when jobs/settings/filters change) and a `120ms` debounced `filteredJobs` substring search.

## [0.24.0] - 2026-12-25

### Fixed
- **Smart Apply Popup Window Crash (`IllegalArgumentException`):** Fixed `onCreateWindow` in `SmartApplyWebView.kt` assigning `transport.webView = view` (the parent WebView), which crashed Chromium on `target="_blank"` / `window.open(...)` popups (`Parent WebView cannot host its own popup window`). Now uses a throwaway temporary `WebView` with `shouldOverrideUrlLoading` / `onPageStarted` forwarding validated `http`/`https` URLs (`SmartApplyModalHelper.sanitizePopupUrl`) into the parent WebView and destroying the temp WebView immediately.
- **Defensive WebView Hardening (`SmartApplyWebView.kt` & `PortalLoginSheet.kt`):** Added `safeEvalJs` guard for `evaluateJavascript` on detached/destroyed WebViews in `SmartApplyController` (preventing both crashes and hung coroutines during autopilot), wrapped `onCreateWindow` transport dispatch in `try/catch`, guarded `onShowFileChooser` / `pendingCallback` / `onRelease` / `destroy()` / `goBack()` / `loadUrl()` / `CookieManager.flush()` calls against lifecycle races.

## [0.23.0] - 2026-12-25

### Fixed
- **Strict Non-Delhi In-Office Filtration:** Added `JobValidityChecker.detectConflictingOfficeCity(...)` and tightened `isStrictCityMatch(...)` to reject in-office / on-site / hybrid roles located in other Indian cities (Mumbai, Bengaluru, Pune, Hyderabad, Chennai, Kolkata, etc.) even when `location` is `"India"`, blank, or tagged remote. Upgraded `purgeInvalidSearchJobs()` to re-run `passesDeterministicGate(...)` against the user's current filters on startup and before scans.
- **Autonomous Multi-Page Smart Apply Agent (Full HTML + Wait-For-Page-Change):**
  - Removed the `portalPlatform != null` gate in `SmartApplySheet` so **all** job URLs (including Instahyre, Google Forms, Workday, and external company career pages) run the autonomous multi-page agent.
  - Added compact stripped `formHtmlSummary`, `pageHash`, `hasVisibleNextOrApply`, `value`/`checked`/`required` attributes, and deeper parent question lookup in `CAPTURE_SNAPSHOT_JS` (90 controls, 14,000-char prompt budget).
  - Added `waitForPageChange(prevHash, prevUrl, 7500L)` after every `click` so the agent actively waits until the next page/modal renders before analyzing and filling it.
  - Raised default `maxSteps` to `25` and prevented premature `done` exits whenever a `Next`/`Continue`/`Apply` button is still visible without confirmation text.

## [0.22.0] - 2026-12-25

### Fixed
- **Auto-Fill Agent Loop & Live Step Bar:** Replaced stale Compose cancellation check with `AtomicBoolean`, added `extractDomElementCount` with live `"Step X/Y · <N> controls · <detail>"` status bar, added retry-once + deterministic `SmartApplyAutofillHelper` fallback on malformed/empty AI JSON, and broadened `CAPTURE_SNAPSHOT_JS` across open `shadowRoot`s and same-origin `iframe`s.
- **Dynamic SPA Modal Visibility:** Upgraded `SmartApplyModalHelper.buildModalVisibilityJs()` with an idempotent `MutationObserver` and automatic re-injection after every agent action so LinkedIn Easy Apply / Wellfound / Internshala modals stay opaque (`#FFFFFF`), elevated (`z-index: 9999`), scrollable, and scroll `Submit` into view.
- **Free 4-Stage Contact & Referral Waterfall:** Resolved real company domains from JD URL/links/free search, crawled `/`, `/careers`, `/jobs`, `/contact`, `/about`, `/team` extracting both `mailto:` and text emails (allowing `hr@`, `careers@`, `jobs@`, `talent@` while strictly blocking `complaints@internshala.com` / portal domains), added free GitHub org email lookup, and invoked DNS/domain-verified pattern fallbacks (`"MX Verified Domain · Suggested"`) directly inside `findContacts(...)`.
- **Banned Placeholder `"Company"` & Closed Listings:** Added `JdPageFetcher` JSON-LD `hiringOrganization.name` extraction, HTTP `404`/`410` + redirected search page + closed-marker detection (`"no longer accepting applications"`, `"job expired"`, `"position filled"`, etc.), and `isPlaceholderCompany` filtering/startup DB purge across `jobs` and blocked portal emails.

## [0.21.0] - 2026-12-25

### Fixed
- **Smart Apply WebView Modal Visibility & Submit Scroll:** Added `SmartApplyModalHelper` injecting opaque background, `z-index: 9999`, scrollable modal bodies (`overflow-y: auto`), and automatic `scrollIntoView` + outline on visible `Submit` / `Submit application` / `Next` buttons.
- **Compact & Expandable Smart Apply Chrome:** Collapsed stacked control rows into one compact header + one action bar with an **Expand Full-Screen WebView** toggle, auto-collapsing extra chrome when the agent completes so the form occupies ~80–85% of the screen.
- **Conditional Submit Review Banner:** Only displays `"Review filled fields and tap Submit yourself."` when >= 1 real field was filled or a visible `Submit` button is confirmed via `getBoundingClientRect()`.
- **Deduplicated Smart Apply Titles & Non-Truncated Referral Buttons:** Deduplicated repeated job titles and replaced the truncated 3-button row with full-width **`Find HR Email`** + 2-column **`LinkedIn HR`** and **`Copy DM`**.
- **Crash-Safe `onShowFileChooser` & `onCreateWindow`:** Added `ActivityResultContracts.OpenDocument()` fallback with `FLAG_GRANT_READ_URI_PERMISSION`, guaranteed `onReceiveValue(null)` on cancel/error, hardware layer acceleration, `target="_blank"` handling inside the same WebView, and an **`Attach / Change PDF`** button on both Smart Apply tabs.
- **Alphanumeric Company Initials:** Fixed `computeCompanyInitials` so hyphenated/punctuated names never yield `"C-"`/`"H-"`.

## [0.20.0] - 2026-12-24

### Added
- **Ghost-Job & Scam Guard (Area 8b)**: `JobValidityChecker.isGhostJob()` flags roles >21 days stale; `flagAssignmentTrapAndCourseFee()` detects unpaid assignment traps and course-fee/commission scams; ghost job badge shown on Home cards.
- **Hook-Proof-Ask Emails (Area 8c)**: `EmailDraftBuilder.buildHookProofAskEmail()` generates ultra-short cold outreach (<150 words, subject <50 chars); `buildFollowUpEmail()` generates Day 5-7 / Day 14 follow-up drafts; Referrals cards show follow-up due badges and 1-tap "Copy LinkedIn DM" button.
- **Score >= 80 notifications**: New job notifications now only fire for high-match roles (score >= 80).
- **Freshness badge (<=24h)**: Newly discovered roles show a "Fresh <24h" pill on Home cards (from v0.19.0).

### Added
- **Ask Job Markdown & Tone**: Assistant replies render via Compose [AnnotatedString] with **bold**, *italic*, `code`, [links](url) and • bullets instead of raw markdown characters.
- **Freshness badge (<=24h)**: Newly discovered roles (<=24h old) show a "Fresh <24h" pill on Home cards; Room schema preserves `createdAt` at first discovery.

## [0.18.0] - 2026-12-24

### Added
- **Swipe-to-Delete + Bulk Delete**: Reusable `SwipeToDeleteContainer` (red gradient #D9383A→#9E1B1E, white trash icon, "Delete" label, haptic tick, Undo snackbar) wired identically into Home, Applications, and Referrals. Long-press-free "Select" mode with per-item tap toggle, "Select All"/"Deselect All", "Delete (N)" and "Done", plus bulk Undo. Works on both Applications and Referrals.
- **Start of v0.18.0 UI hardening** — all filter cards use uniform 16.dp cards/gutters, 12.dp gap, 8.dp chip spacing.

## [0.17.0] - 2026-12-24

### Added
- **Gmail Reply Tracking (Inbox + Spam)**: `ReferralEntity` now carries `threadId`, `messageId`, `sentToEmail`, `companyDomain`, and `replyStatus` (SENT / REPLIED / REPLIED_IN_SPAM / BOUNCED / AUTO_REPLY / FOLLOW_UP_DUE). Room migrated to schema v3 via `MIGRATION_2_3`. `GmailSender` captures the Gmail messageId/threadId at send time and stores them via `markReferralSentWithIds`. New `GmailReplyTracker` WorkManager worker polls the Gmail API with `includeSpamTrash=true` (Inbox + Spam), matches inbound messages to sent referrals by threadId / In-Reply-To/References / company domain, classifies replies (spam vs inbox, auto-reply/bounce), and updates `replyStatus`. Replies trigger a high-priority notification flagging Spam replies. Referrals cards show a status badge, reply preview, and Spam warning.
- **Startup email purge extended**: `purgeJobBoardEmails()` now also blanks cached job-board/generic role emails stored on pending referrals.

## [0.16.0] - 2026-12-24

### Added
- **Smart Apply contact hardening**: Only labels "BEST REFERRAL CONTACT" for real named humans (HR, Recruiter, Talent Acquisition, Hiring Manager, peer SWE). Otherwise shows "No direct contact found yet" with "Find HR Email", "Search HR on LinkedIn", and "Copy DM" buttons. Auto-suggests company-domain emails (careers@, hr@, jobs@, talent@) verified via domain resolution, labeled "Suggested (unverified)".
- **ResumeEntityLock on email drafts**: Applies proper-noun autocorrect (e.g. "JobPlot" → "JobPilot") and locks exact project titles from Master Resume to generated email subject/body.
- **Title-cased display name**: User name normalized to Title Case (`Akshat Kumar`) across the `From:` pill and `Message (written as ...)` label.
- **Company domain email suggestion**: `ReferralFinder.suggestCompanyEmails()` + `extractCompanyDomainFromUrl()` extract candidate domains from job URLs and suggest careers@/hr@/jobs@/talent@ patterns verified via MX proxy.

## [0.15.0] - 2026-12-24

### Added
- **Email leak fix end-to-end**: `EmailRecipientValidator` now enforced at every layer — `JdPageFetcher` (blocks job-board/generic emails before DB insert), `ReferralFinder` (known/JD/Apollo/Hunter emails filtered), `JobPilotRepository` (DB insert + manual post leave blocked emails blank; startup purge `purgeJobBoardEmails()` clears cached board/support emails), `TailoringPipeline` (recipient blocked → blank), `GmailSender` (pre-send block). Leaves blank instead of falling back to a portal email.
- **HR-first referral targeting**: `ReferralFinder` ranking prioritizes Talent Acquisition / Campus / HR / People Ops / Hiring Manager, then peer SWE/Android, then VIPS/GGSIPU alumni, and demotes CEO/Founder/CTO/VP/Director. Adds `patternFallbackEmail()` ("Pattern (unverified)") and `domainResolves()` MX-proxy helpers.
- **Uniform Filters UI**: All cards use `fillMaxWidth()`, `RoundedCornerShape(16.dp)`, `16.dp` padding, `16.dp` screen gutters, `12.dp` vertical gap; filter chips use `8.dp` spacing.
- **Reusable `SwipeToDeleteContainer`**: Red gradient (#D9383A→#9E1B1E), white trash icon + "Delete" label, haptic tick, optional Undo snackbar; wired into Home and Applications (swipe + restore-last undo preserved).

### Fixed
- Stipend parser prefix backtracking (e.g. `₹30k` no longer collapses to ₹3).

## [0.14.0] - 2026-12-24

### Added
- **Email Recipient Validator (`EmailRecipientValidator`)**: Hard-blocks job-board domains (`internshala.com`, `naukri.com`, `linkedin.com`, `indeed.com`, `unstop.com`, `wellfound.com`, `instahyre.com`, `glassdoor.com`) and generic role mailboxes (`complaints@`, `support@`, `noreply@`, `no-reply@`, `privacy@`, `legal@`, `grievance@`, `help@`), demotes `info@`/`contact@`, and is enforced inside `GmailSender` before any application or referral email is sent.
- **Paid / Unpaid & Stipend Floor Gate**: `DiscoveredJob` now carries `isPaid`, `minStipendMonthlyInr`, `maxStipendMonthlyInr`, `compensationLabel`, and `postedAtMillis`; `JobValidityChecker.parseCompensation` parses stipend from cards/JD text (detects "Unpaid", "₹0", "No stipend", "Performance based only"); `FilterSheet` adds **Paid Only** (default ON) + **Minimum Monthly Stipend (₹)**; enforced in `JobPilotRepository` before AI scoring so unpaid/below-floor roles never reach the tailor.
- **Unit tests**: `EmailRecipientValidatorTest`, `StipendPaidGateTest`, extended `ResumeEntityLockTest` (zero project deduction + "Ankush Yadav" identity lock), extended `GeoSeniorityGateTest` (non-remote Chennai rejected for Delhi; NCR nearby-cluster match).

### Fixed
- Stipend parser prefix backtracking (e.g. `₹30k` no longer collapses to ₹3).

## [0.13.0] - 2026-12-22

### Added
- **Autonomous Multi-Step AI Browser Agent (`SmartApplyAgent`)**: Drives `SmartApplyWebView` step-by-step using compact interactive DOM snapshots (`capturePageSnapshot`), executing `click`, React/Vue/Angular `fill`, native + custom ARIA listbox `select_option`, and `attach_pdf` actions (`executeAgentAction`) with live step progress, repeated-click loop detection, and an immediate **`Stop`** button.
- **Multi-Source Referral Email Finder (`ReferralFinder`)**: Added optional encrypted **Hunter.io** BYO API key (`hunterApiKey` in `SecureKeyVault` & `ApiKeysSheet`), zero-key company page email scraping (`/about`, `/team`, `/contact`, `/careers`), public web email search, generic non-human email filtering (`info@`, `support@`, `noreply@`, etc.), and verified-email-first ranking.
- **Strict City & Internship-Seniority Gate (`JobValidityChecker.isStrictCityMatch`)**: Strictly rejects non-remote cities outside your selected city + nearby cluster (e.g. non-remote Chennai when only Delhi is selected) across both scanning and `HomeScreen`, and enforces early-career seniority blocking whenever `Internship` is selected without explicit Mid/Senior.
- **Multi-Query Authenticated Portal Crawling (`PortalCrawler`)**: Crawls up to 2 target roles per signed-in portal for broader leaf-URL coverage.

## [0.12.2] - 2026-12-22

### Fixed
- **False `Session expired` on Unstop & Wellfound:** `PortalCookieHelper.resolveSessionStatus(...)` now trusts confirmed portal sessions (`previouslyConnected == true`) instead of falsely flipping them back to `Session expired` when portals use rotated/`localStorage` auth tokens.
- **Indeed / Google Auto-Login Reset:** Added an always-visible **`Switch Google`** button right in the `PortalLoginSheet` bottom bar and wired `Sign out` to also clear `accounts.google.com` cookies so signing out lets you pick which Google account to use next.

## [0.12.1] - 2026-12-22

### Fixed
- **Resume File Upload Inside Portal WebView:** Added `WebChromeClient.onShowFileChooser` + `ActivityResultContracts.OpenMultipleDocuments()` inside `PortalLoginSheet` (both main and popup WebViews) so users can attach/upload any PDF/DOCX resume directly on LinkedIn, Naukri, Internshala, Wellfound, Indeed, and Unstop.
- **Google Account Switching:** Added `PortalCookieHelper.clearGoogleSessionCookies()` + a **Switch Google** button in `PortalLoginSheet` so users with multiple Google accounts are no longer silently logged into the default account.
- **Login Confirmation & Re-Login:** Tapping **I'm signed in** now persists your confirmed login immediately even when portals rotate cookie names, auto-close waits until leaving `/login` pages, and **Re-login** opens the portal login flow directly to redo sign-in cleanly.

## [0.12.0] - 2026-12-22

### Fixed
- **Google SSO Popup & `disallowed_useragent` Handling:** Enabled `setSupportMultipleWindows(true)` with `onCreateWindow`/`onCloseWindow` child popup `WebView` overlay in `PortalLoginSheet`, added inline guidance when Google blocks embedded WebView OAuth, and added an optional **Paste Cookie** dialog.
- **Full Per-Portal Logout (Fixed Naukri):** Added `logoutUrl` to all 7 `PortalType`s, wildcard subdomain + `Secure` + `HttpOnly` cookie expiry headers in `PortalCookieHelper`, `localStorage`/`sessionStorage`/`IndexedDB` clearing, `WebStorage.deleteOrigin(...)`, and logout-URL navigation before returning to the fresh login page.

## [0.11.1] - 2026-12-22

### Fixed
- **Blank White Login WebView on ColorOS / Realme / Chromium 159:** Replaced the transparent `Dialog` wrapper and `RoundedCornerShape` clip around the login `WebView` in `PortalLoginSheet` with an in-window full-screen `Box` overlay (`MATCH_PARENT` layout params + hardware layer + `BackHandler`), eliminating the blank white/transparent compositor surface.

## [0.11.0] - 2026-12-22

### Fixed
- **Duplicate Connected Portals Removed:** Removed the legacy inline `Connected Portals` block from `ProfileScreen` so only the single `Connected Portals & Logins` hub card remains under `Look`.
- **White Page on Portal Sign-In Fixed:** Updated `PortalLoginSheet` with `loadWithOverviewMode`, `useWideViewPort`, `javaScriptCanOpenWindowsAutomatically`, custom-scheme blocking (`linkedin://`/`intent://`), white background initialization, and an inline error/reload banner.
- **Zero-Login Leaf-Listing Unpackers Restored Volume:** Added concurrent **LinkedIn Guest Job API**, **Unstop Public JSON API**, and **Internshala Jsoup Card Unpacker** inside `FeedScanner` so search pages unpack directly into verified individual leaf job URLs instead of leaving the feed sparse.
- **Non-Destructive Startup Purge:** `purgeInvalidSearchJobs()` now removes only invalid search/aggregator URLs on startup without deleting real individual listings when filters change.

## [0.10.0] - 2026-12-22

### Added
- **Authenticated Offscreen Portal Crawler (`PortalCrawler`)**: Crawls signed-in portals (**LinkedIn, Naukri, Internshala, Wellfound, Instahyre, Unstop, Indeed**) using shared persistent WebView cookies to extract up to 15 real individual job cards per portal and hydrate JS-shell JDs (`fetchRenderedJdText`).
- **Dedicated Connected Portals & Logins Hub (`PortalLoginsScreen`)**: Full-screen hub for all 7 portals (now including **Indeed**) with real cookie verification (`Signed in` / `Session expired` / `Not signed in`), guided **`Sign in to all portals`** flow, per-portal **`Re-verify` / `Sign out`**, and Home scan-prompt banner when a portal needs login.
- **Strict Positive Leaf-URL Firewall (`JobUrlFilter`) & Startup Purge (`purgeInvalidSearchJobs`)**: Defaults to **REJECT** unless a URL explicitly matches an individual job listing pattern, blocks `"jobs in"`, `"internships in"`, `"Top 10"`, and aggregator titles, and automatically purges stale search/directory/gate-failing rows before scanning.
- **Cookie Session Verifier (`PortalCookieHelper`)**: Fixed double-`https://` cookie lookup bug in `PortalLoginSheet`, verifies exact non-empty non-deleted auth cookie values, and auto-closes login sheets cleanly once authenticated.

## [0.9.0] - 2026-12-22

### Added
- **NVIDIA NIM AI Provider & Smart Router (`AiProvider`, `AiRouter`, `NvidiaNimClient`)**: Added first-class NVIDIA NIM support (`integrate.api.nvidia.com/v1`, default `nvidia/llama-3.3-nemotron-super-49b-v1.5`) with live `/v1/models` picker pinning Nemotron models, search filter, encrypted `nvidiaApiKey` vault entry, Primary Provider toggle (`NVIDIA NIM` | `Google Gemini`), and automatic cross-provider fallback on error/rate limit.
- **Zero-Hallucination Resume Entity Lock (`ResumeEntityLock`)**: Force-locks identity, contact line, education, project titles/links/tech stacks, and experience companies/roles/dates from your Master Resume; auto-corrects proper-noun typos within edit distance 1–2 (e.g. `PeerLing` -> `PeerLink`); and strips unevidenced skills not backed by rendered bullets.
- **Connected Portals In-App Login (`PortalLoginSheet`)**: Persistent WebView cookie sessions for LinkedIn, Internshala, Naukri, Wellfound, Instahyre, and Unstop with automatic auth-cookie detection, manual confirmation, and Sign Out/Clear controls.
- **Strict Individual Listing URL Filter & Full JD Fetcher (`JobUrlFilter` + `JdPageFetcher`)**: Rejects search/aggregator/directory URLs and `"167 jobs in ..."` titles before DB insert; fetches full job descriptions with Jsoup (including portal cookies) and extracts verbatim emails and required years of experience.
- **Deterministic Geo + Seniority Gate (`JobValidityChecker.passesDeterministicGate`)**: Hard-rejects US/EU/UK/Canada/Australia/LATAM/EMEA-only remote roles for India users and `Senior`/`Sr.`/`Staff`/`Principal`/`Lead`/`Architect`/`Manager` or `3+` yrs JDs when targeting `Student / Intern` or `Fresher (0–1 yr)`.
- **Background Pre-Generation (`PreGenerationWorker`)**: Queues background tailoring/draft generation when qualifying jobs are discovered so Smart Apply opens instantly.
- **Redesigned Multi-Facet Filters**: Removed `Minimum match score` slider; added Country selector, Preferred Cities chips, separate multi-select **Job Type** and **Seniority** sections, searchable 19-domain catalog with **`+ Add custom domain`**, and honest **Sources** badges (`Connected` / `Sign in` / `Active`).
- **Universal Smart Apply WebView**: Persistent cookies, automatic tailored PDF attachment via `onShowFileChooser`, structured field schema scanning (`scanStructuredFields`), React/Vue/Angular native setter autofill, and non-submit **`Next Step`** navigation button.
- **3-Tier Reliable Referral Finder**: Searches live hiring/referral posts, extracts recruiter emails from full JDs, and provides 1-tap **Find Referrers on LinkedIn** with auto-copied human DM drafts (never hallucinates emails).

## [0.8.0] - 2026-12-22

### Changed
- **2026 Gemini Model List (Removed Gemini 2.0/2.5 Legacy):** Replaced `SUPPORTED_MODELS` and `FALLBACK_CHAIN` with verified live 2026 models: `gemini-3.5-flash-lite` (default, fastest), `gemini-3.1-flash-lite`, `gemini-3.6-flash`, `gemini-3.8-flash`, `gemini-3-pro-preview`, `gemini-3.1-pro-preview`, and `gemini-flash-latest`. Auto-migrates any saved `gemini-2.0-*` or `gemini-2.5-flash*` prefs.
- **Faster Tailoring:** Tightened prompt budgets (`MAX_JD_CHARS = 5000`, `MAX_BENCHMARK_CHARS = 2500`, `MAX_RESUME_CHARS = 10000`) while keeping full raw resume content.

### Fixed
- **Zero Hallucinated Bounce Emails:** Hard email-provenance guard in `TailoringPipeline` + `GeminiClient` ensures `emailTo` is ONLY populated when the exact email appears verbatim in the job post (never inventing `careers@` or `hr@` addresses!).
- **Referral Recipient Clarity & Name Guard:** Added a prominent **`RECIPIENT (TO)`** card at the top of `ReferralReviewSheet` showing exact name, company, and verified email (or warning when missing), and sanitized hallucinated `"Ankush"` references inside referral drafts.

## [0.7.2] - 2026-12-22

### Fixed
- **Education Graduation Date Guard:** Post-processes `tailoredResume.education` inside `TailoringPipeline` so bare `"Expected Graduation"` without a year is replaced with the candidate's real graduation year or date range from `ApplicantProfile` or raw resume text (e.g., `2024 - 2027` / `Expected Graduation: 2027`).

## [0.7.1] - 2026-12-22

### Fixed
- **Blank Tailored PDF Root Cause:** `TailoringPipeline` now passes the full `ResumeProfileEntity.rawText` directly into `GeminiClient.evaluateAndTailorJob(...)` as the authoritative source of real projects, experiences, skills, and education (preventing empty-body PDFs when the Master Resume was imported via zero-AI local regex in Onboarding).
- **Blank PDF Guard:** Refuses to save a tailored PDF with empty `projects`, `experiences`, and `skillLines`, showing an actionable prompt instead of silently generating a header-only resume.

## [0.7.0] - 2026-12-22

### Fixed
- **Strict Seniority & Experience Blocking (`JobValidityChecker`)**: Strictly rejects `Senior`, `Sr.`, `Lead`, `Staff`, `Principal`, `Architect`, `Manager`, `Head`, `Director`, `VP`, `Chief`, `Founding`, `III`/`IV`/`V`/`L4–L6` titles and JDs requiring `3+` years of experience when `targetRoles` are early-career (`intern`/`fresher`/`junior`/`entry`/`student`/`trainee`/`graduate`).
- **Expanded Foreign-Only Filtering (`FeedScanner`)**: Filters out Argentina, Brazil, Mexico, LATAM, North America, European countries, UK, US, Canada, Australia, New Zealand, Japan, Korea, and Singapore-only postings unless explicitly open to India, worldwide, anywhere, global, APAC, or a user preferred location.

### Added
- **Multi-Select Seniority & Domain Filter Chips (`FilterSheet` + `HomeScreen`)**: Upgraded `JobFilterState` to `selectedSeniorities: Set<String>` and `selectedDomains: Set<String>` so you can toggle any combination (e.g. `Internship` + `Fresher`) independently, with `All` resetting each group.
- **Resume-Driven Job Scoring & Bing RSS Discovery (`FeedScanner` + `JobPilotRepository`)**: Added curated `extractResumeKeywords(resume, profile)` (~80 tech skills) weighted heavily into job match scores, zero-key **Bing RSS** Indian job-board search (`internshala.com`, `unstop.com`, `wellfound.com`, `linkedin.com/jobs`, `naukri.com`, `instahyre.com`, `workatastartup.com`), and expanded Greenhouse/Lever/Ashby ATS boards (35/board, 250 total cap).
- **Resume-Matched Rationale Display**: Home job cards now show up to 2 lines of match rationale explaining why each role fits your resume.

## [0.6.2] - 2026-12-22

### Fixed
- **Per-Font `ToUnicode` CMap Resolution (`ResumeParser`)**: Fixed the colliding merged CMap bug where subsetted PDF fonts overwrote each other's glyph IDs (causing gibberish names/emails on Overleaf/LaTeX/Docs PDFs). Now resolves indirect `/Font` -> `/ToUnicode` mappings per object number and tracks the active `/Fx ... Tf` font inside every content stream.
- **Portfolio Link Precision**: Excludes project demo links (`vercel.app`, `netlify.app`, `onrender.com`, `herokuapp.com`, `railway.app`) unless clearly personal/header links, so project "Live" demos are never misclassified as your portfolio URL.
- **GitHub & LinkedIn Profile Normalization**: Always prefers/derives the root profile URL (`https://github.com/<username>`) over repo subpaths and extracts full `linkedin.com/in/<slug>` with or without `https://` / `www.`.
- **Header Name & Email Cleanliness**: Cleanly extracts ALL-CAPS or Title-Case human names from the top header (e.g. `AKSHAT KUMAR` -> `Akshat Kumar`) and strict printable ASCII emails prioritizing `mailto:` annotations.

## [0.6.1] - 2026-12-22

### Fixed
- **PDF `/URI` Link Annotations & `ToUnicode` CMap Decoding (`ResumeParser`)**: Extracts `mailto:` emails, full `linkedin.com/in/...`, `github.com/<user>`, and portfolio links directly from PDF link annotations (raw & `/FlateDecode` streams), and decodes `beginbfchar`/`beginbfrange` `ToUnicode` CMaps to fix gibberish emails/text on Overleaf/LaTeX/Google Docs/Canva PDFs.
- **Zero-AI Deterministic Resume Field Extraction**: Added `parseProfileFieldsLocally(rawText, uris)` and `extractApplicantProfileFromUri(uri)` with robust Indian/international phone, email, URL, name, and education/marks regexes. **Onboarding -> Upload Master Resume PDF** now fills every field instantly with zero AI wait, and verified `/URI` + `mailto:` values are never overwritten by Gemini.

## [0.6.0] - 2026-12-22

### Added
- **First-Run Onboarding Wizard (`OnboardingScreen`)**: 3-step setup flow (Identity & Links with optional Master Resume upload, Education & Marks including CGPA / 12th / 10th, and Work & Application Q&A) stored non-destructively in DataStore (`ApplicantProfile`) and editable anytime from **Profile -> Personal & Autofill Profile**.
- **System PDF Viewer Integration (`PdfViewerHelper`)**: Opens tailored PDFs in the phone's default PDF viewer via `FileProvider` from **`Open PDF`** buttons in `TailoredPdfSheet`, `ApplicationsScreen`, and clickable PDF chips inside `SmartApplySheet`.
- **Upgraded Smart Apply Autofill (`SmartApplyAutofillHelper` + `SmartApplyWebView`)**: Walks `document` and open `shadowRoot`s, reads `aria-labelledby` / Google Forms `data-params` / headings, resets React's `_valueTracker`, supports `<select>` / `contenteditable` / radio Yes-No answers, and runs immediate rich synonym mapping plus optional Gemini AI second-pass fill.

### Fixed
- **Eliminated `"Your Name"` / `"Your_Name_..."` Placeholders**: `EmailDraftBuilder`, `TailoringPipeline`, and `AtsPdfBuilder` now prioritize `ApplicantProfile` -> `ResumeProfileData` -> email-derived name (and fall back cleanly to `"Candidate"` for PDF filenames).

## [0.5.0] - 2026-12-22

### Fixed
- **Eliminated Legacy `gemini-2.5-flash` HTTP 404**: Auto-migrates stored `gemini-2.5-flash` (or blank) model preference to **`gemini-3.5-flash-lite`** in `AppPreferences` and `GeminiClient`, removes `gemini-2.5-flash` from `SUPPORTED_MODELS` and static fallbacks, and adds dynamic live-model fallback via `fetchAvailableModels()` when static candidates return `404`/`503`/`429`.
- **Accidental Swipe-to-Delete Sensitivity (`CommonCards.kt`)**: Raised `SwipeToDismissBox` positional threshold to **62%** of card width and hides the red gradient background until drag leaves `Settled`, preventing accidental deletes and red flashes while vertically scrolling.
- **Stricter US-Only / Foreign-Restricted Filtering (`FeedScanner` & `LocationClusterHelper`)**: Filters out US-only, Canada-only, UK/EU/Germany-only, EMEA/LATAM-only, and foreign-city remote postings across location, title, and description unless they explicitly include India, worldwide/anywhere/global/APAC/Asia, or a user preferred location.

### Added
- **Undo / Restore Deleted Jobs & Applications**: Added `Undo` snackbar action (`SnackbarDuration.Long`) plus a compact **`Restore Last`** pill chip on both **Home** and **Applications** backed by `restoreJob` / `restoreApplication`.
- **Auto-Find Recipient / Best Referral Contact in Smart Apply**: Opening **Send Email** with a blank `emailTo` automatically searches contacts (checking existing referrals + `ReferralFinder`), auto-fills the email when found, and shows a compact **Best Referral Contact** card with 1-tap `Use Email` or `LinkedIn` action.

## [0.4.0] - 2026-12-22

### Added
- **Swipe-to-Delete (`HomeScreen` & `ApplicationsScreen`)**: Bi-directional (`StartToEnd` & `EndToStart`) `SwipeToDismissBox` with smooth animated red gradient reveal and instant Room deletion + snackbar confirmation.
- **Count Bubbles in Applications Segments**: `SegmentedPillControl` now shows crisp numeric bubbles directly on **`Ready [N]`**, **`In Progress [N]`**, and **`Sent [N]`**.
- **Full-Screen Data-Aware AI Assistant (`AssistantSheet` + `AssistantHelper`)**: Replaced passive chat history with a full-screen dialog using `.imePadding()` (fixes keyboard overlap on both Home composer and Assistant), smart quick-prompt chips, live Room DB context summary, and deterministic local categorization fallback when Gemini is unavailable or hits 503.
- **Rich Multi-Facet Filter Sheet (`JobFilterState`)**: Added Domain chips (`AI / ML`, `Android`, `Backend`, `Full-Stack`, `Data`, `DevOps`), Type/Seniority chips (`Internship`, `Fresher`, `Full-Time`), Source chips (`LinkedIn`, `Internshala`, `Instahyre`, `Wellfound`, `YC`, `Naukri`, `Unstop`, `ATS`, `Remote`), Sort By (`Best Match`, `Newest`, `Verified First`), Min Match Score slider, Reset All button, and active filter count badge.
- **Strict Target-Role Relevance Filtering (`JobValidityChecker.isRelevantToTargetRoles`)**: Hard-excludes non-tech/executive mismatches (e.g. Marketing, PR, Communications, Sales, HR, Legal, Finance, Support) unless explicitly requested in `targetRoles`, and penalizes senior/VP/Director titles when targeting internships/fresher roles.
- **Expanded India & Startup Job Sources**: Added explicit discovery coverage for **Y Combinator (`workatastartup.com`)**, **Instahyre**, **Internshala**, **Wellfound**, **Naukri**, **Unstop**, and **LinkedIn Jobs** alongside concurrent Greenhouse/Lever/Ashby ATS boards.
- **Expandable Gmail OAuth Setup Guide**: Added an inline 3-step guide on the amber `Gmail Not Connected` card with one-tap copy for both `com.jobpilot.app` and the live signing SHA-1 fingerprint, plus zero-setup **Open in Gmail App** note.

### Improved
- **Preserve Relevant Resume Content (`AtsPdfBuilder` + `GeminiClient`)**: Tightened compact 1-page spacing (`10 pt` body / `36 pt` margin floor, crisp line spacing) before trimming so up to 4 projects and 3 bullets per project/experience are preserved whenever they fit on 1 page.

## [0.3.0] - 2026-12-22

### Added
- **India-Focused Public ATS Boards & Zero-Key Web Search (`FeedScanner`)**: Added direct, zero-API-key concurrent scanning for Greenhouse, Lever, and Ashby job boards of India & India-hiring tech companies, plus zero-key DuckDuckGo HTML public search (`linkedin.com/jobs`, `internshala.com`, `wellfound.com`, `naukri.com`, `unstop.com`) using expanded metro clusters.
- **Smart Location Noise Filter**: Filters out strictly Germany/EU/Canada/US-only postings that aren't worldwide remote and don't match preferred locations.
- **5-Hour Auto-Scan & Rich Job Notifications (`JobScanWorker` + `JobNotificationHelper`)**: Upgraded background scanning from every 12 hours to every **5 hours** with rich Android notifications (channel `jobpilot_new_jobs`, `BigTextStyle` top 3 matches, runtime `POST_NOTIFICATIONS` request on Android 13+).
- **Hard Identity Guard (`GeminiClient` + `TailoringPipeline`)**: Enforces the authoritative user identity strictly from Master Resume / connected Gmail account — prevents hallucinated names/emails in tailored resumes, cold emails, and referral drafts.
- **Live Gemini Model Discovery + 503 Auto-Retry/Fallback**: Added **`Fetch Live Models`** (`GET /v1beta/models`) showing all models available to your API key, automatic retry with backoff on HTTP `503`/`429`/`500`/`502`/`504`, and automatic fallback across healthy fast models so Smart Apply stays resilient.
- **Human-Sounding Deterministic Fallback Draft Builder (`EmailDraftBuilder`)**: Ensures **Send Email** and referral drafts are never blank even when offline or if Gemini returns 503 — generates natural first-person drafts referencing real matching projects/skills and signing off with your real name.
- **Fully Automated Referral Finder (`ReferralFinder` + `WebPeopleSearch`)**: Automatically combines job contact metadata, optional Apollo.io, Serper LinkedIn dorks, and zero-key DuckDuckGo public LinkedIn search, auto-ranking contacts by role relevance with one-tap **Draft Referral**.
- **Header Save Icon + `Open Link` Tile**: Moved Save/Saved to a compact header bookmark icon on job cards; the 3 action tiles are now **`Smart Apply`** | **`Referral`** | **`Open Link`**.
- **Full-Screen Scrollable Smart Apply**: Replaced `ModalBottomSheet` drag wrapper with a full-screen `Dialog` and proper WebView touch handling so scrolling inside job portals is smooth; always pre-populates recipient, subject, and body in **Send Email**.
- **Gmail Connection Status Clarity**: Explicit emerald `Connected: <email>` vs amber `Not Connected` card with live `SHA-1` copy and `com.jobpilot.app` registration note.

### Fixed
- **Database Preservation**: Added non-destructive `MIGRATION_1_2` so existing installs migrate cleanly without wiping Master Resume, saved jobs, applications, or referrals.

## [0.2.0] - 2026-12-22

### Added
- **Location + Nearby Cities Amalgamation (`LocationClusterHelper`)**: Replaced rigid `Remote only` / `NCR only` silos with `preferredLocations` (default: Bangalore, Delhi, Hyderabad, Mumbai, Pune), `includeRemote`, and `expandNearbyCities` metro cluster expansion (e.g. Delhi ↔ Gurgaon/Gurugram/Noida/Greater Noida/Faridabad/Ghaziabad/NCR, Bangalore ↔ Whitefield/Electronic City/Mysore, Mumbai ↔ Navi Mumbai/Thane/Pune, Hyderabad ↔ Secunderabad/HITEC City/Gachibowli, Chennai ↔ OMR/Coimbatore, Kolkata ↔ Salt Lake/New Town, Chandigarh ↔ Mohali/Panchkula).
- **Local Scam/Validity Checker & Baseline Auto-Scorer (`JobValidityChecker`)**: Zero-API-key heuristic running automatically on every ingested job and on demand via **Score All** — flags unpaid/volunteer bait, registration fees, training bonds, WhatsApp/Telegram-only recruiters, MLM/commission-only offers, suspicious URL shorteners, and missing-company free-email posts; classifies jobs as `VERIFIED`, `CAUTION`, or `LIKELY_SCAM` with baseline match scores against your Master Resume and target roles.
- **Saved Jobs & Validity Filter**: Added 3-segment `All` | `Saved (N)` | `Verified` pill bar and validity badges on `HomeScreen`.
- **Wider Job Discovery**: Added free zero-key **Jobicy** and **RemoteOK** feeds alongside Remotive and Arbeitnow; expanded Serper Google dorks to include `linkedin.com/jobs`, `internshala.com`, `wellfound.com`, and `naukri.com` with nearby-city queries.
- **Referral Finder (`ReferralFinder` & `ReferralFinderSheet`)**: Discovers contacts via LinkedIn Serper dorks, optional **Apollo.io** API key (`apolloApiKey` in `EncryptedSharedPreferences`), direct LinkedIn People Search fallback, or manual contact entry.
- **One-Tap Smart Apply**: Auto-runs `ensureTailoredApplication(job)` when needed, with a 2-segment **`Fill Form`** | **`Send Email`** toggle inside `SmartApplySheet`.
- **Selectable Gemini Models & Test Key**: Updated default model to **`gemini-3.5-flash-lite`** (fixing HTTP 404 on `gemini-2.5-flash`) with selectable chips (`gemini-3.5-flash-lite`, `gemini-3.5-flash`, `gemini-2.5-flash-lite`, `gemini-2.0-flash`), custom model ID support, and a live **Test Gemini Key** check.
- **Human-Sounding Outreach Prompts**: Updated Gemini email and referral draft prompts to write first-person, project-specific developer outreach without AI clichés or em dashes.
- **Gmail OAuth Diagnostics & App Fallback (`EmailIntentHelper`)**: Displays the APK's live signing **SHA-1 fingerprint** with one-tap copy (to fix `DEVELOPER_ERROR 10`), clearer error messages for codes `10`/`12500`/`12501`/`7`, and an **Open in Gmail App** fallback button attaching the tailored PDF directly.

### Changed
- Bumped Room database version to `2` (adds `validityStatus` to `JobEntity`).
- Updated default `targetRoles` to include AI/ML Intern, GenAI/LLM Intern, Data Science Intern, Android Developer, Software Engineer Intern, Backend Intern, and Full-Stack Developer.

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
