---
name: resume-tailor
description: Tailor a full, dense, minimalist, ATS-proof, zero-slop 1-page Resume PDF to any job description WITHOUT deducting or deleting user projects or experience.
---
# Resume Tailor (Full-Content Preservation Edition)

An ATS-safe, anti-slop tailoring workflow that preserves **100% of the user's projects and core experience**, benchmarks role keywords across the target JD and 2 to 3 similar postings, enforces strict identity & honesty locking, and outputs a full, balanced, verified 1-page Resume PDF (with a full CV PDF on request).

## Core Guardrails (Non-Negotiable)

- **ZERO CONTENT DEDUCTION (NEVER DROP PROJECTS):** NEVER delete, hide, or drop any of the user's projects, internships, experience entries, or core achievements. Removing projects makes the resume look thin and empty. Instead, **keep ALL projects**, reorder the most relevant ones to the top, weave in truthful JD keywords, and format tightly so the 1-page layout looks rich, balanced, and complete.
- **Global Identity & Proper-Noun Lock:** Pull `fullName`, `email`, `phone`, `links`, `education`, exact `project titles` (e.g., `PeerLink`, `Helone`, `VidConvert`, `Finance Dashboard UI`, `Session`), `company names`, and `dates` strictly verbatim from the locked Master Resume — NEVER rewrite, alter, or hallucinate any name or project title.
- **Strict honesty trace:** Every skill, tool, metric, title, date, and claim must trace directly to the user's Master Resume or explicit user input. Never invent numbers, user counts, or unbuilt features.
- **Every listed skill must be evidenced:** Ensure every tool, language, or framework in the Skills section appears inside at least one real project or experience bullet.
- **Hard typography floor:** Never drop body text below **10 pt** or margins below **0.5 in** (default 0.5–0.6 in).
- **ATS-first minimalism:** Single-column linear layout only. Pure black text on white. Zero photos, sidebars, layout tables, floating text boxes, icons, progress bars, or contact info placed inside PDF headers/footers.

## Role-Mode Switch

Auto-detect the target mode from the JD and the user's background:

- **Intern / Fresher mode:** Contact -> Education -> Projects (ALL preserved, highest-relevance first) -> Experience / Internships / Leadership -> Skills -> Certifications / Achievements.
- **Full-Time / Junior mode:** Contact -> Concise Summary (2 lines) -> Experience -> Projects (ALL preserved, highest-relevance first) -> Skills -> Education.
- **AI / ML / Data role mode:** Highlight model evaluation, datasets, inference/deployment stack, prompt/agent engineering or RAG pipelines, and reproducibility across Skills and Projects. Avoid vague "used AI" phrasing.

## Workflow

### Step 1: Benchmark Keyword Research
1. Extract four layers from the target JD:
   - **Must-Have Hard Skills & Qualifications**
   - **Preferred Skills**
   - **Hidden Verb + Skill Phrases** inside Responsibilities (e.g., "dashboard automation", "ETL pipelines", "CI/CD")
   - **Exact Job Title & Domain Dialect** (include acronym and full form once each where truthful)
2. Search live web postings (via Serper / job search) for **2 to 3 similar live postings** for the same role and seniority level, then rank terms by frequency and importance (Must-Have > Responsibility Phrase > Preferred). If search is unavailable, rank strictly from the target JD.
3. Map every ranked term as **Direct Match**, **Rephraseable Match** (using the Developer Synonym Map below, strictly when true), or **Genuine Gap** (exclude from PDF).

### Developer Synonym Map (Only When True)
- `REST APIs` / `RESTful services` / `HTTP APIs`
- `SQL` / `PostgreSQL` / `MySQL` / `relational databases`
- `CI/CD` / `GitHub Actions` / `automated deployment pipelines`
- `Unit testing` / `pytest` / `JUnit` / `automated test suites`
- `Version control` / `Git` / `GitHub` / `PR workflows`
- `Containerization` / `Docker` / `containerized services`
- `Frontend` / `React.js` / `React` / `UI components`
- `Data pipelines` / `ETL` / `data ingestion scripts`
- `Cloud` / `AWS` / `GCP` / `Azure` (never substitute a different cloud provider)
- `LLM workflows` / `RAG` / `retrieval-augmented generation` / `prompt pipelines`

### Step 2: Relevance Ranking & Reordering (NO Deletion)
Score every project and role in the Master Resume against the ranked keywords (`3` Must-Highlight, `2` Strong Support, `1` Transferable):
- **Reorder** highest-scoring projects to the top (giving top-ranked projects 3 full bullets and secondary projects 2 crisp bullets), **keeping every project intact** so the page stays rich and well-filled.

### Step 3: Writing Rules & Anti-Slop Audit
- **Categorized Skills lines:** Plain-text, comma-separated categories (`Languages`, `Frameworks & Libraries`, `Tools & Infrastructure`, `AI & Data`). Every listed skill must appear in at least one project or role bullet.
- **Fixed Project Template (2 to 3 verifiable bullets, zero invented numbers):**
  `Exact Locked Project Title | Tech Stack | Live / GitHub Link`
  - Bullet 1 (What & Architecture): Problem solved, core stack, and key design choice, naturally incorporating matched JD keywords.
  - Bullet 2 (Implementation & Scope): Specific modules, endpoints, data flow, or features built.
  - Bullet 3 (Verification / Outcome): Real test suite, measured local behavior, deployment state, or real metric from source.
- **Experienced bullets (Google XYZ):** "Accomplished [X], measured by [Y], by doing [Z]" (strong past-tense verbs, no `I`/`my`/`me`).
- **Indian format conventions:** Include CGPA/percentage if strong; omit photo, DOB, father's name, religion, marital status, full street address, declaration/signature, and CTC/notice period.
- **3-part Anti-Slop Audit:**
  1. Cut clichés: "results-driven", "detail-oriented", "passionate", "dynamic", "team player", "proven track record", "hardworking", "synergy", "spearheaded", "orchestrated", "leveraged", "utilized", "fast-paced environment", and em dashes.
  2. No consecutive bullets starting with the same verb or tacked-on participial tails (", enhancing...", ", ensuring...", ", streamlining...").
  3. Replace vague claims with concrete tools, modules, or mechanisms from the Master Resume.

### Step 4: On-Device ATS PDF Layout & Overflow Compression (Without Cutting Projects)
- **Layout:** Pure black text on white, single-column linear layout, body floor **10 pt**, margins **>= 0.5 in**, headings 11.5–13 pt, name 16–18 pt, disabled ligatures, contact details in body (never header/footer), consistent `Mon YYYY - Mon YYYY` right-aligned dates, clickable `mailto:` / LinkedIn / GitHub URLs.
- **1-page fit order (NEVER delete projects):**
  1. Tighten verbose bullets wrapping onto a 3rd line by 1–4 orphan words into crisp 1–2 line bullets.
  2. Keep top-matched projects at 3 bullets and secondary projects at 2 concise bullets (never drop a project completely).
  3. Adjust vertical section spacing cleanly between 0.5 in and 0.6 in margins while keeping body text >= 10 pt.
- **Filename convention:** `FirstName_LastName_TargetRole_Resume.pdf` (ASCII underscores).

### Step 5: Verification & Change Log
Before saving/attaching the tailored PDF:
1. Verify 100% identity & proper-noun lock (`fullName`, exact project titles, company names, dates, links).
2. Verify **zero projects were dropped** compared to the Master Resume.
3. Verify every skill in Skills appears in at least one bullet.
4. Verify full, well-balanced 1-page fit, linear ATS text order, and valid clickable links.
5. Surface a compact summary in the app's Tailored PDF sheet: Keywords Matched vs. Gaps, Reordering/Phrasing Change Log, and any JD Red Flags (unpaid/bond/commission terms).