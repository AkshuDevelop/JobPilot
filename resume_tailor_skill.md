---
name: resume-tailor
description: Tailor a minimalist, ATS-proof, zero-slop Resume PDF (and CV PDF on request) to any job description.
---
# Resume Tailor

An ATS-safe, anti-slop tailoring workflow that treats the user's background as a Master Resume, benchmarks role keywords across the target JD and 2 to 3 similar postings, enforces strict honesty traceability, and outputs a clean, verified 1-page Resume PDF.

## Core Guardrails

- **Resume-only default:** Generate the tailored 1-page **Resume PDF** by default. Generate a comprehensive **CV PDF** only when explicitly requested.
- **Strict honesty trace:** Every skill, tool, metric, title, date, and claim must trace directly to the user's original Master Resume or explicit user input. Rephrasing must reflect work actually done, never inflated ownership or unbuilt features. Never invent numbers, user counts, or percentages.
- **Every listed skill must be evidenced:** Do not put any tool, language, or framework in the Skills section unless it appears inside at least one real project, internship, or experience bullet.
- **Hard typography floor:** Never drop body text below **10 pt** or margins below **0.5 in**. If content exceeds 1 page, cut using the trimming order and log every cut openly rather than shrinking silently.
- **ATS-first minimalism:** Single-column linear layout only. Zero photos, sidebars, layout tables, floating text boxes, icons, progress bars, or contact info placed inside PDF headers/footers.

## Role-Mode Switch

Auto-detect the target mode from the JD and the user's background:

- **Intern / Fresher mode:** Contact -> Education -> Projects -> Experience / Internships -> Skills -> Certifications / Achievements. Omit Summary unless switching domains.
- **Full-Time / Junior mode:** Contact -> Summary (2 to 3 lines) -> Experience (or top Projects if work history is under 1 year) -> Projects -> Skills -> Education.
- **AI / ML / Data role mode:** Highlight model evaluation, datasets, baselines, error analysis, deployment/inference stack, prompt/agent engineering or RAG pipelines, and reproducibility in Skills and Projects. Avoid vague "used AI" phrasing.

## Workflow

### Step 1: Benchmark Keyword Research
1. Extract four layers from the target JD:
   - **Must-Have Hard Skills & Qualifications**
   - **Preferred Skills**
   - **Hidden Verb + Skill Phrases** inside Responsibilities (e.g., "dashboard automation", "ETL pipelines", "CI/CD")
   - **Exact Job Title & Domain Dialect** (include acronym and full form once each where truthful)
2. Search live web postings (via Serper / job search) for **2 to 3 similar live postings** for the same role and seniority level, then rank terms by frequency across postings and importance (Must-Have > Responsibility Phrase > Preferred). If search is unavailable, fall back to ranking strictly from the target JD.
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

### Step 2: Relevance Scoring & Selection
Score every role, project, and bullet in the Master Resume against ranked keywords:
- **3 (Must Keep):** Directly proves a Must-Have skill or core responsibility.
- **2 (Strong Support):** Proves a Preferred skill or related technical workflow.
- **1 (Transferable):** Indirect foundational value.
- **0 (Cut from Resume):** Unrelated to target role (retained in Master Resume).
Order highest-scoring items first, breaking ties by recency.

### Step 3: Writing Rules & Anti-Slop Audit
- **Categorized Skills lines:** Plain-text, comma-separated categories (`Languages`, `Frameworks & Libraries`, `Tools & Infrastructure`, `AI & Data`). Every listed skill must appear in at least one project or role bullet.
- **Fixed Project Template (2 to 3 verifiable bullets, zero invented numbers):**
  `Project Title | Tech Stack | Live / GitHub Link`
  - Bullet 1 (What & Architecture): Problem solved, core stack, and key design choice.
  - Bullet 2 (Implementation & Scope): Specific modules, endpoints, data flow, or features built.
  - Bullet 3 (Verification / Outcome): Real test suite, measured local behavior, deployment state, or real metric from source.
- **Experienced bullets (Google XYZ):** "Accomplished [X], measured by [Y], by doing [Z]" (10 to 40 words, 1 to 2 lines, strong past-tense verbs, no `I`/`my`/`me`).
- **Indian format conventions:** Include CGPA/percentage if strong; omit photo, DOB, father's name, religion, marital status, full street address, declaration/signature, and CTC/notice period.
- **3-part Anti-Slop Audit:**
  1. Cut clichés: "results-driven", "detail-oriented", "passionate", "dynamic", "team player", "proven track record", "hardworking", "synergy", "spearheaded", "orchestrated", "leveraged", "utilized", "fast-paced environment", and em dashes.
  2. No consecutive bullets starting with the same verb or tacked-on participial tails (", enhancing...", ", ensuring...", ", streamlining...").
  3. Replace vague claims with concrete tools, modules, or mechanisms from the Master Resume.

### Step 4: On-Device ATS PDF Layout & 1-Page Trimming Order
- **Layout:** Pure black text on white, single-column linear layout, body floor **10 pt**, margins **>= 0.5 in** (default 0.55–0.65 in), headings 11.5–13 pt, name 16–18 pt, disabled ligatures, contact details in body (never header/footer), consistent `Mon YYYY - Mon YYYY` right-aligned dates, clickable `mailto:` / LinkedIn / GitHub URLs.
- **1-page trimming order (log every cut):**
  1. Drop score-0 and weakest score-1 items.
  2. Tighten bullets wrapping onto a 3rd line by 1–3 orphan words.
  3. Trim older roles from 4–5 bullets down to 2–3.
  4. Drop optional Summary or secondary Certifications before touching core Education/Experience.
  5. Adjust vertical section spacing only as a final polish (never below 10 pt body / 0.5 in margins).
- **Filename convention:** `FirstName_LastName_TargetRole_Resume.pdf` (ASCII underscores).

### Step 5: Verification & Change Log
Before saving/attaching the tailored PDF:
1. Verify 100% honesty trace against Master Resume.
2. Verify every skill in Skills appears in at least one bullet.
3. Verify exact 1-page fit, linear ATS text order, and valid clickable links.
4. Surface a compact summary in the app's Tailored PDF sheet: Keywords Matched vs. Gaps, Trimming/Change Log, and any JD Red Flags (unpaid/bond/commission terms).
