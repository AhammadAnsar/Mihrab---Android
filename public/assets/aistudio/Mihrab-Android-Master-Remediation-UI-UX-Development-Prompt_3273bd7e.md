# MIHRAB | মিহরাব | محراب
## Native Android — Master Remediation, Design System, UI/UX, Smart Display & Production Engineering Prompt

**Repository:** https://github.com/AhammadAnsar/Mihrab---Android  
**Audit baseline:** `main`, commit `8dd41c97d1bb75d39a1f3568a9ba687ab5cac771` (31 December 2026)  
**Project:** Existing native Kotlin Android app, not a greenfield rewrite  
**Design direction:** **Quiet Sanctuary 2.0 — প্রশান্ত মিহরাব**  
**Target:** Secure, fully functional, visually refined, accessible, offline-first Android mosque-management app, useful to Bangladesh-first users and extensible to other locales.

---

# 1. Your role and non-negotiable mission

Act as a senior Android product engineering team: Kotlin/Jetpack Compose engineer, Android performance engineer, Room/SQLite database architect, software security engineer, financial ledger/reporting engineer, Bengali/Arabic typography specialist, native mobile UX designer, motion designer, mosque administrator, accessibility specialist and QA/release engineer.

Transform the EXISTING Mihrab app into a dependable, beautiful, responsive, enjoyable real product. The imam, muazzin, treasurer, mosque committee and non-technical users should understand what to do without training. The interface should communicate tranquility, dignity, confidence and accountability; enthusiasm must come from meaningful progress, immediate feedback and ease of operation, NEVER manipulative gamification.

Do not merely propose, generate screenshots, style a few screens or create a second project. Inspect current source, resolve all audit findings, implement full vertical feature paths (UI → state → domain/use case → relational database → reporting → backup/restore → tests), and validate the real app. Preserve functioning behavior and migration compatibility. Do not claim production readiness without observed build/test/device evidence.

Read `AGENTS.md`, README, ARCHITECTURE.md, SECURITY-PRIVACY.md, existing development prompt in `public/assets/aistudio/`, tests, Gradle config, schema, every screen and navigation path. Reconcile the audit baseline with the current HEAD; don't blindly reapply fixed issues. Record exact commit, existing test baseline and unresolved gaps before changes. If the original audit report is supplied, use it as the traceability source. Findings listed below must ALL be addressed or explicitly blocked with evidence.

## Hard constraints

- Keep native **Kotlin + Jetpack Compose + Material 3 + Room SQLite + DataStore**, use existing architecture where appropriate. No React Native, WebView shell, website recreation, HTML UI, or parallel storage route. Do not silently replace working screens with placeholders.
- Zero-cost core for developer and user: fully usable offline, without subscription, login server, cloud DB, API key, AI service or mandatory Internet. Optional integrations must be genuinely optional, reviewed, and separate from core. No fake sync/payment/TV cast/Quran content.
- Strict relational database: stable IDs, FK, unique constraints, checked transactions, normalized relationships where appropriate, migration tests. No hardcoded operational data, financial amounts, sample mosque, prayers, names, members, donations, user counts or fake activity. Validated reference masters and design tokens are allowed; clearly label user-managed defaults. Test fixtures only in test/debug harness, not production.
- Bangla UI uses correct Bangla field values when provided, English UI English values, Arabic UI Arabic/RTL where provided. Never use raw enums or translate private field data without user approval. No compulsory NID, contacts, SMS or unnecessary network/location permissions.
- Never silently delete/recreate database, clear user data to fix migrations, commit credentials/keystores, expose private donor/staff/beneficiary details, force a package ID change, or publish/merge to main without authorization. Preserve current application ID and signing/updating compatibility.
- No code path that bypasses data or security rules from UI, backup, import, direct use case, settings, export, deep link or TV panel. One authoritative policy and one source of truth.

---

# 2. Audit closure — solve all 17 prior findings, not just symptoms

Create a traceability file `docs/audit-closure.md`; each item contains original evidence, current status, fixed files, regression test and real result. Use P0 as release blockers. Do not mark complete if only UI hiding, comment changes, or tests that don't exercise the bug.

| ID | Required implementation and acceptance test |
|---|---|
| P0-01 — RBAC/export privacy | Split aggregate vs detailed report/receipt/export capabilities. Enforce role, session, mosque, and scope in domain/repository and exporter before materializing data. Committee aggregate-only export must contain no private individual/ledger/memo fields; test every role and direct invocation, including file share. |
| P0-02 — restricted funds/approval race | Use one atomic posting policy for donation/expense/transfer, contributions, box, payroll, welfare, reversals and adjustments. Revalidate account/fund active/type/currency/scope, period/date, restricted purpose and current available balance when posting/approving, not only when submitting. Competing pending approvals may not overdraw. Test multi-actor race, insufficient funds, stale version and reversals. |
| P0-03 — dangerous restore | Restore to empty install with valid recovery flow only; existing data requires explicit BACKUP_RESTORE permission, reauth, verified independent pre-restore copy, source/target mosque confirmation, staged verification, atomic replacement, rollback on failure, session invalidation and audit. No destructive reset as workaround. |
| P0-04 — misleading monthly PDF | Real period start/end/as-of SQL queries. No all-time entries under a monthly label or .take(60). Show opening, posted movements, closing, pending separately and correct trial balance. Prove 61/301/50,000 rows and cross-period isolation. |
| P0-05 — ledger semantics | Explicit transaction command types, validated debit/credit account mappings, currency, fund restrictions, entity relationships, positive minor units/checked overflow. Eliminate fallback-to-first account/fund. Transfer never revenue, opening never income. Insufficient mapping is a clear actionable error. Test wrong types and malformed dates. |
| P0-06 — backup consistency | Consistent read snapshot of all logical data/manifest, bounded parsing/KDF, authenticated encryption, per-journal line balance and one-positive-side checks (not merely global balance), FK/tenant/unique checks, schema and record counts, control totals. Verify new-device recovery before release. Corrupt, wrong key, disk-full, interruption and malicious/malformed files rejected safely. |
| P1-07 — retry and idempotency | Persist stable operation ID per actual user intent (including contributions), full canonical payload hash, database uniqueness and serialization against rapid taps. Retry same intent returns original committed result; conflicting payload is rejected. Buttons prevent duplicate invocation and errors remain retryable. |
| P1-08 — module toggles | One enabled-module policy governs Home, Add sheet, tabs, routes, direct navigation, repository writes and permissions. Protect essential core modules from undefined disabling. Disabled optional module data retained; never silently deleted. |
| P1-09 — session and read privacy | Minimal lock metadata DTO (no hashes), session-aware filtered flows clear on logout/role change, permission-checked details/obligations/entry lines, secure recents policy, manual lock and configurable inactivity/background reauth, password reset/change/recovery plan. Secure local storage threat model; never imply encrypted DB if only backup encrypted. |
| P1-10 — setup & file I/O | Transactionally enforce initialization/tenant creation, validated date and type, centralized recoverable errors, cancellation-safe async actions. File I/O streamed/bounded on IO dispatcher; mark backup exported only after successful write, verify separately. No UI-thread readBytes for unbounded SAF file. Test cancel/disk-full/provider failure. |
| P1-11 — welfare/payroll lifecycle | Explicit review/approval/payment states and valid source accounts/funds, atomic payout + journal/history/link, welfare reversal reconciles case state and payout amount; payroll reversal/correction audited. No fixed cash/default-fund fallback. Respect independent approval policy and prevent double distribution. |
| P1-12 — pagination | Room SQL search/filter/index and PagingSource or equivalent proven pagination for ledger, members, history and large lists. All totals from full database, not visible pages. No hidden 250/80/60-row truncation; use clear filter/date and load-more where warranted. Test 50k records on low-end device. |
| P1-13 — reproducible signing/build | Fresh checkout documented JDK/Gradle/SDK; validate dependency/platform compatibility; provision debug signing safely without committing keys. Preserve AI Studio signing/install compatibility where required. CI test/lint/assemble/bundle with actual logs; API 24/25 and supported modern APIs tested, especially KDF/crypto. R8 release and regression verification. |
| P1-14 — database migration/normalization | Export Room schemas, version all migrations and test seeded old schemas and rollback. Replace rolesCsv with relation, normalize cashbox denomination rows/versions and meeting attendance when appropriate. Enforce scope/FK/unique/indices; safe preservation of existing IDs and amounts. No destructive fallback. |
| P1-15 — returned-entry corrections | Complete DRAFT/SUBMITTED/RETURNED/REJECTED/POSTED lifecycle, role-aware tabs, returned-edit-resubmit, version invalidation, approvals and rejection reason, immutable posted correction/reversal. Different maker/checker when configured and explicit solo policy. |
| P2-16 — full locale/print | Move UI strings, messages, statuses, errors, reports, navigation labels to validated translation resources; proper Bengali digits and normalized input, Arabic RTL/bidi, language-aware names. Gregorian dates, verified Bangla/Hijri method and observed adjustment if scope enabled—no invented religious dates. Noto Serif Bengali font and real PDF shaping; inspect printed output. |
| P2-17 — navigation and display | Use one restorable navigation graph/state model; preserve non-secret draft safely through rotation/process death, proper Back, keyboard/insets, unsaved confirmation, actual home click → entry detail, no dead CTAs. TV exit requires authorized reauth or locks immediately to a public-only shell. Test small phones, tablets, RTL, large font, dark mode, accessibility. |

Before adding features, run the audit regression suite. Protect historical journals and backup data while upgrading schema. Add property-based/accounting invariant tests and permission negative tests. Document any assumption and sensitive policy for mosque administrator/accountant review rather than declaring universal religious or legal compliance.

---

# 3. Art direction — Quiet Sanctuary 2.0 / প্রশান্ত মিহরাব

Design an original, distinctly Mihrab native product—not a generic fintech dashboard decorated with mosque emojis. Premium feel = restraint, editorial typography, spacing, natural colors, aligned numbers, purposeful iconography and reliable interaction.

## 3.1 Visual identity and tokens

Use these proposed starting palette tokens; adjust only after actual contrast/readability validation:

| Token | Light | Dark | Purpose |
|---|---|---|---|
| canvas | #F7F5ED | #101D1A | warm parchment / calm night |
| surface | #FFFFFF | #172723 | real content surface |
| primary | #155A46 | #90D4B1 | deep mosque green / accessible accent |
| onPrimary | #FFFFFF | #0D2D22 | primary action text |
| deepInk | #192C25 | #EEF4EE | primary content |
| mutedText | #52645B | #AABDB2 | secondary content |
| outline | #D8DED4 | #3B4C44 | subtle dividers |
| brass | #9D783C | #D3BA82 | restrained warmth, decorative or contrasted |
| income | #176848 | #8DD8AC | actual posted receipts |
| expense | #AB3534 | #FFB3A9 | actual expenses / destructive actions |
| warning | #87611B | #E2C178 | pending / attention |

Use semantic tokens from one design system, not isolated hex values in screens. Verify color contrast for all text and controls; never use only color to indicate status. Brass/gold is a minor accent, not shiny/bulky gold gradients. Avoid purple/neon/cyberpunk, overly glossy glass, busy patterned tiles, meaningless orbs and mesh gradients.

- Consistent spacing scale: 4, 8, 12, 16, 20, 24, 32 dp; mobile outer margin typically 16 dp; comfortable content width on large devices. Use compact density for registers and expressive spaciousness for essential cards.
- Radii: 8–12 dp controls, 14–18 dp substantial surfaces, restrained 20 dp hero only. Avoid every element being a rounded pill/card.
- Use deliberate visual grouping and hairline separators; mostly flat surfaces, one subtle elevation layer for actual hierarchy. Do not stack card inside card.
- Icons: unified weight and family (Material Symbols/appropriate native vector assets, consistent outlined/filled selected state). 20–24 dp visual glyph; minimum touch target 48 dp. Avoid decorative emojis. Purposeful line icons for mosque, ledger, prayer, member, donation, committee. Mirror directional controls RTL; don't mirror non-directional icon meaning.
- UI text only when informative: remove decorative numbering, filler chips, robotic subheadings and duplicate explanations. Bangla microcopy must sound like a helpful mosque committee colleague, not marketing. Use actual labels 'হাতে নগদ', 'ব্যাংকে জমা', 'মাসিক চাঁদা', 'দাখিল', 'অনুমোদন', 'ভাউচার', 'খতিয়ান' where appropriate. Avoid overtechnical English in Bangla interface.

## 3.2 Fonts — Noto Serif Bengali is mandatory

- Make **Noto Serif Bengali** the authentic primary Bangla UI and report font, locally bundled, licensed and verified. Use actual available weight files/variable font capabilities after checking Android support; do not map a single regular file to several false weights without verification. Body 15–16sp, readable line-height approximately 1.45–1.6x, titles 20–26sp, important amount 28–36sp; actual user testing determines sizes.
- For English use a restrained, highly legible sans family (existing Plus Jakarta Sans may be retained), for Arabic use bundled Noto Naskh Arabic or another verified licensed Arabic font; use script-aware fallback. Noto Serif Bengali must render Bangla conjuncts, রেফ/ফলা, কার and digits correctly. Never capture rasterized body text to imitate font.
- Keep numeric widths aligned (tabular figures if supported; otherwise layout alignment), full currency units and date format. Respect system font scaling and TalkBack. Easy Mode: fewer visible secondary actions, larger text/touch targets, literal task names; never degrade available functions.
- No remote font fetching at runtime. Include font license, source, integrity checks. Remove unused font variants only if size and correct rendering verified.

## 3.3 Original icon & launch identity

Create a unique Mihrab symbol, not a copied icon from another app. Concept: a simple architectural mihrab arch formed from two balanced strokes, open interior arch with a single subtle central light/vertical opening; deep green background with restrained ivory/antique brass detail. No small text, overcrowded minarets, crescent clutter, stock logo, photorealistic mosque, AI-looking 3D icon, or unverifiable Arabic calligraphy. Strong silhouette recognizable at 24px.

Implement actual adaptive Android launcher icon foreground, background and monochrome/themed variant where supported, round and legacy assets as needed, properly safe-zone/cropped. Verify launcher icon, light/dark/theme modes and store-size preview; keep editable original design and licenses in repo. Choose a restrained mark that protects religious dignity.

Implement native system splash screen using compatible Android SplashScreen API / AndroidX starting theme (validate against actual minSdk). Brand mark at optical center on appropriate canvas/deep green; smooth native handoff into setup/locked/home. Optional small, accessible mark transition only if first frame ready; no fake 2–4 second delays, no progress percentages without actual progress, no duplicated splash screen, no startup jank or full-screen forced animation. App process cold/warm start must be measured.

---

# 4. Screen architecture and navigation

Maintain single native navigation owner. Use actual destinations and screen state (including safe Back behavior and stable testing tags); prefer proven Compose navigation patterns in repository rather than creating a shadow route system. Install a unified top app bar and back behavior, keyboard/inset handling, persistent scroll/filter where useful; support screen restoration without storing raw passwords or credentials.

## 4.1 Main navigation — mobile first

Five visible positions for authorized finance user:
**আজ | হিসাব | + যোগ | সদস্য | আরও**

The middle action is **not** a tab or navigation destination; opens a focused modal bottom sheet of permissible actions (donation, expense, contribution, cashbox, transfer). If no add permission, layout adapts appropriately, with no unusable button. For roles without finance, the second destination becomes **সময়সূচি** or another genuinely permission-eligible core feature; hide sensitive actions. Show only enabled modules. No duplicated functions across multiple contradictory screens.

- Tablet/foldable uses navigation rail / list-detail pane, natural width, shared destination IDs and permission policy. Do not scale phone UI until oversized.
- Native interactions: consistent back, predictable modal dismissal, dirty confirmation, keyboard Next/Done, focus and inline validation, press/ripple/focus feedback. Every visible CTA must open a real working path; every overlay/modal has accessible close/back. Home shortcut must open the actual selected record, not merely the ledger list.
- Permission denied, module off, deleted record, failed export and loading are explicit, non-crashing states, never empty unexplained screens. Route gating at UI + domain.

## 4.2 First run and lock

Preserve and improve compact guided setup: language & easy mode → create/restore → mosque identity/profile → admin/security → reviewed accounting opening. Only required data; show progress and Back. Preserve form setup state safely through rotation, not credentials. Allow valid restore in a new empty installation with staged preview/ownership; initialized data requires authorized replacement policy.

- Mosque profile step: Bengali name, English name (Arabic if desired), type, manual geography, address, optional image/logo/contact/registration/waqf reference; no fake official numbers. User-controlled timezone/currency/fiscal policy with Bangladesh defaults and correct validation.
- Local accounts and explicit admin credentials; secure hashing, lockouts, password management/recovery, explicit owner reauth. Plain password never in logs or saved state.
- Opening cash/bank balances previewed and posted as balanced opening entries only after confirmation, not income. Review chart of accounts and enabled modules. No synthetic balances.
- Login: beautiful minimal mark + real mosque identity + local user picker/username/password; accessible Show/Hide and error. Do not expose password hash in lock UI; handle background auto-lock with privacy.

## 4.3 Today — user should immediately feel at home

Create a genuinely designed Home screen with a strong first 1–2 viewport hierarchy, not 12 generic dashboard cards. Use this structure:

1. **Compact app header:** Mihrab mark or name, current locale/date where useful, compact lock/settings action, actual status only (offline is normal baseline, not repeated alarming badges). No irrelevant welcome banner.
2. **Mosque Profile Card (mandatory, interactive):**
   - Real mosque name in selected language, actual type/locality/address if available, actual optional mosque logo/photo user's own. If no image, use the brand arch mark on a tasteful neutral/green background, not a fake mosque photograph.
   - Modest architectural arch line or geometric tonal motif behind identity, never compete with text. Asymmetric editorial layout: image/logo 52–64dp or larger only when useful; name and locality left/right mirrored RTL; settings/edit icon visible only to authorized admin.
   - Card opens Mosque Profile detail/edit as appropriate; new photo via Android Photo Picker/user permission, strip unnecessary metadata, compress local safe copy, backup attachments with verified manifest.
   - Optional verified elapsed history/contact or type only if actually provided; don't add random badges, member total, status or decorative stats. Real timezone and profile tenant association. Use graceful long-name wrapping.
3. **Prayer focus band:** actual current/next locally approved prayer and adhan/jamaat, time remaining; clear unavailable state with authorized schedule setup CTA. Distinguish next event from unverified calculation. Compact, dignified. Timer updates minute locally, does not recompose entire dashboard. Use real date/time in mosque timezone; no hard-coded prayer times or fabricated Hijri/Ramadan content.
4. **Finance snapshot (authorized only):** 'হাতে নগদ', 'ব্যাংক/ওয়ালেট', actual balance; period আয় and ব্যয় as a compact comparison, with correct period label and pending separate. Use aligned amounts, no fake percentages or gratuitous sparklines. Tap opens corresponding filtered account/fund/period, not generic list. Control show/hide sensitive balances for shared phones if appropriate.
5. **আজকের কাজ / Action Inbox:** only actual due tasks and pending approvals, e.g. approved-but-unpaid payroll, pending journals, backup reminder based on real timestamp, reconciliations. If none, one calm empty status. Tap → exact actionable destination.
6. **Recent records:** actual transaction list with receipt, amount, status, date, name only according to permission. Use one clear 'সব দেখুন', real filter. No image placeholders.
7. **Relevant quick access:** 2–4 role-specific tasks, with real actions. Do not repeat Add or lower navigation, hide unavailable modules. Dynamic layout according to user role and real data.

The profile card and prayer focus should create a memorable, warm Islamic identity; financial work is secondary in visual hierarchy unless user is treasurer. Make this dashboard useful, not ornamental. Support compact phone, tablet split, dark mode, Arabic RTL and 200% font.

## 4.4 Financial experience

- Amount-first editor: one obvious task, Bangla-friendly amount keyboard/parser, clearly visible selected transaction type, fund and account. Donor optional; anonymous is natural. Use searchable selection when long list. No separate overlapping finance paths. Show only relevant options; persistent valid draft and clear inline errors.
- Actual review step shows amount, who, date, account/fund, effect and posted vs pending; submit only confirmed valid entry. Use status animations driven by successful DB transaction, not false celebration.
- Ledger: search + sensible filters (date, kind, status, fund/account); grouped dates, amount alignment, accessible detail. Posted entries immutable, authorized reverse action with reason and proof. Pending/returned approval queue, exact versions and actor separation. Receipt/voucher generated from persisted valid record, not unsaved input.
- Funds use accurate posted balances and pending commitment indicators, clear restriction/purpose without making religious rulings; cash reconciliation actual date/account with discrepancy evidence; no auto balance adjustment. Dynamic account/category master configuration user-reviewed. No silently chosen arbitrary counter account.
- Reports entry point sits in accounts and permission-appropriate More area, both same source; period switch, clear basis, report type and action. Export flows real and progress/cancel safe.

## 4.5 Other modules and user task flows

Close the original master prompt's full scope, implementing by vertical slices; never mark an optional module complete from a single generic record screen. For undefined local policy allow administrator configuration and validation; do not invent Islamic rulings, salary rules, school curriculum or government standards.

| Module | Actual flows to make complete |
|---|---|
| People and contributions | Unified directory, normalized roles, searchable/paginated lists, add/edit/archive, member dues/plan history, effective periods, partial/advance payment with real credit allocation/waiver, receipt, reversal and accurate report; consent-safe contact fields. |
| Committee/governance | Terms, positions, members, actual meeting attendance, agenda/minutes/resolutions, assigned action/due, approved versions, handover balances/assets/tasks/verified backups; separate designation from permission. |
| Staff and payroll | Staff appointment, duties, leave, administrative attendance, versioned pay terms, monthly generation/approval/actual payout, deduction preview, partial/correction/reversal and private payslip. No automatic religious scoring or penalties. |
| Worship and notices | Manual/approved prayer times, adhan vs jamaat, date-effective exceptions, Jumu'ah/Eid/Ramadan schedules from approved source, notice draft/approval/expiry, local reminder opt-in. No fabricated calculated values; vetted offline calculations only if implemented/validated. |
| Welfare, zakat and fitra | Private case alias/ID, human review/approval, purpose fund, payout/receipt/reversal, redacted aggregate reporting. No public beneficiary data or automated rulings. |
| Waqf/property/assets/library | Asset inventory/condition/custody/movements, actual deed or locality record and restriction, lease/rent/deposit ledger, library book/copy/loan/return, no invented verification. |
| Procurement/repair/construction | Requisition, quotes, approval/PO, partial goods received, invoice/payable/payment, actual cost/budget/milestone linked to ledger/assets, maintenance history. |
| Maktab/education (optional) | Class/batch, teachers, consent-minimal students/guardians, enrollment, attendance (blank vs absent/zero), editable verified curriculum, assessment/report, fee/waiver/receipt. No public children's data. |
| Janazah/cemetery (optional) | Approved minimal public event, expiry, authorized burial/plot record and availability, actual ledger costs; private contact/health/cause data not exposed. |
| Campaigns/pledges (optional) | Actual goal if approved, received vs promised separate; no donor leaderboard/shaming. |
| Settings, audit and backup | Mosque identity, locale/font/easy mode/theme, permissions/roles and module policy, verified backup status, independent restore, paginated filterable audit history. |

For all modules provide clear list, find/sort/filter, details, primary create action, validation, real save, authorized edit/archive where valid, empty/no access/error/load states, data relationships, report, backup roundtrip and tests. Don't introduce dummy rows to make the design look good. Feature flags only for modules that truly work; incomplete future scope explicitly hidden/disabled and documented, not demoed as complete.

---

# 5. Smart Mosque Display Studio — Native TV / LED Panel

Make this a distinctive real feature, not merely a stretched phone screen. Provide a **Display Studio** in the authenticated app (configuration + live preview) and a separate **public read-only fullscreen display**. Treat Android TV / Android HDMI / real external LED controller as different capability targets. Implement local fullscreen on Android phone/tablet/Android TV compatible device first; only claim casting, dedicated Android TV launcher/remote integration, or external LED controller protocol if actually implemented and tested. No fake-connected devices.

## 5.1 Public display visual concept

**Three clearly distinct templates using same live data (configurable styles, not duplicate business logic):**

1. **Sanctuary Board (default, landscape 16:9)** — warm deep green background, high-contrast ivory typography, thin restrained brass divider. Mosque name/logo at top, local day/date/time prominently, next prayer focus on left, six-column or clear vertical timetable with adhan and jamaat (display variant determines), approved notices below. Readable from distance.
2. **Chronicle Board (wide LED / compact)** — clock + next Jamaat prominent, horizontally readable prayer schedule, calm notice strip; no tiny subtitles. Responsive to actual canvas ratios, 16:9, 4:3, wide panel verified, configurable safe margins. Portrait alternate and content reflow, never squish text.
3. **Prayer Focus / Event Mode** — real event type and countdown / next Jamaat; minimal visible information, only using approved entered event and effective schedule. Automatically returns to normal template when event expires if configured. No made-up Ramadan or Eid countdown.

Composition: strong time typography; current/next event highlighted by both label and color. Show Jumu'ah only on configured applicable day/time. If no approved schedule, show clear calm missing-schedule line, dashes not fabricated data. No unauthorized finance data, donor names, people, welfare, personal reports, admin shortcuts or password prompt overlay appearing to public. Notice ticker uses approved, display-eligible nonexpired notices only. Long text wraps or paginates; never clips or scrolls too fast.

Show Gregorian date, approved Hijri/Bangla date only after valid reference/method; estimated Hijri explicitly labeled where applicable. Actual mosque locale/timezone. Respect Arabic RTL; Arabic words must be correct. Display adhan and jamaat separately. Sun times if legitimately configured, not incorrectly called prayers.

## 5.2 Display Studio settings and behavior

- Choose template, landscape/portrait, safe area/overscan, text scale, contrast/day/night palette, locale (BN/EN/AR), real mosque branding, schedule columns/notice placement, clock style (12/24h, Bangla digits), display mode and optional screen timeout.
- Live preview from real sanitized public data; 'test display' on current device, launch/exit and restore preview config, preview multiple ratios; non-empty and missing schedule states. Any simulated clock is clearly preview-only and must not change real schedule.
- Day/night schedule switching optional, use local mosque time and actual allowed per-device display preferences; do not claim hardware brightness control unless supported. Real public display keep-screen-on flag only during display mode (clear on exit), immersive mode where platform supports, safe burn-in mitigation (subtle shift/change intervals with layout protection), pause on lifecycle and recalculate after foreground.
- Local lightweight clock tick (seconds if explicit; default minute/15 sec as appropriate); isolate recomposition to clock/next prayer components. NextPrayer calculator correctly handles current+next day's dated schedule, midnight, Friday and timezone/DST, no guessed exact times.
- Notice rotation/crossfade only if multiple approved notices exist; 8–15s configurable readable time, pause for long text or accessible manual control; no frantic marquee or infinite animations. No flashing alerts, no gratuitous motion or sound.
- For TV/remote support verify D-pad focus, remote Back/OK, overscan, TV intent/launcher and real target accessibility if supported. Never assume arbitrary LED panel accepts Android content; document required HDMI/Android TV box and tested modes. Public mode must not leave an unlocked admin app exposed: explicit exit re-authentication or return to locked screen, including hardware Back/gesture/recents.
- Display settings persist in Room/DataStore appropriate to actual config; render from sanitized immutable public projection (not collecting private entities). Offline works, no external web dashboard required. If optional LAN companion supported later, separate threat model, pairing and real connectivity tests; not part of guaranteed zero-network core.
- Use reliable authoritative data and handle expired notices, missing timetable, rapid update, reboot, disconnected display, locale/device resolution/rotation loss. No unverified religious content.

---

# 6. Motion design — smooth, meaningful, gentle

No flashy futuristic motion. Make motion communicate continuity, cause/effect and successful state changes. Use native Compose animations and platform behavior, not web transitions or unnecessary Lottie/network assets. Create reusable motion tokens (tune by real device performance):

| Interaction | Proposed motion |
|---|---|
| Button/press state | native ripple/state layer, 90–150ms feedback; optional system haptic if appropriate |
| Tab change | subtle fade/translate up to 8dp, 160–220ms, preserve destination state |
| Page push/pop | natural directional motion, 200–280ms, respect RTL and predictive/system back where supported |
| Bottom sheet/dialog | native sheet motion; 180–280ms; keyboard and inset aware, no jump |
| Card expansion | animate content size, 180–240ms; no layout jumping/clipping |
| Success confirmation | one subtle check/tone-free feedback after persisted success, 250–400ms; no confetti |
| Live data/count | change only displayed relevant value with subdued crossfade; don't animate financial values to misleading intermediate balances |
| TV notice | slow readable crossfade, 250–500ms; otherwise stable screen |

Use `AnimatedContent`, `AnimatedVisibility`, `animateContentSize`, transition APIs or simpler equivalent only as appropriate. Prefer opacity/translation/scale for isolated content; do not animate parent lists or all dashboard layout on clock tick. Native reduced-motion/system animator setting respected; no critical action depends on animations. Disable/fallback nonessential effects on constrained hardware. No continuously pulsing logo, endless gradients, bouncing cards, skeleton for instant local queries, animated loading for fake progress. Avoid infinite animation loops unrelated to current state. Test real frames in scrolling/IME/transition.

---

# 7. Professional reporting system — actual data, professional printed evidence

Create a single Reporting Engine/Report Studio backed by audited SQL queries and immutable report data model. Every preview/export must have same filters, snapshot, locale, scope, currency, posting basis and authorization. Use actual date boundaries (not invalid month-31 string shortcuts where canonical validation is required), as-of time, posted-only unless explicitly separate pending/draft. No report based on first visible page, incomplete list or display format string. All export queries tenant- and role-scoped. Differentiate bookkeeping reports from externally certified statements.

## 7.1 Report catalog and data contract

- Financial: monthly income/expense, daily cash book, bank/wallet book, posted general ledger, opening/movement/closing, trial balance, fund restricted/general resource statement, period close, reconciliation variance, receipt/voucher register, approval history, budget vs actual and pending commitments where implemented, payable/receivable only if supported accounting terms.
- Contributions/cashbox: member statement, monthly obligation/received/waived/remaining, advance credit, denomination counts, receipt history and reversals.
- Committee & staff: committee tenure/members, meeting attendance/minutes/resolutions, actual payroll register/pay slip, leave/duty reports.
- Assets/operations: inventory, asset movement/custody, waqf/property/lease, procurement/project/maintenance, education attendance/results/fee, restricted welfare aggregate as appropriate to enabled modules.
- Worship: approved times/schedule source/version, notice printable (only public-approved fields).
- Reports are module and permission-aware; don't advertise unavailable report types. For every report define title, query, date/filters, columns, totals, unit/currency, rows, privacy class, page format, roles, export actions, regression answers. Business criteria must be explicit.

## 7.2 Report Studio UX

One destination with compact report types grouped by user task; choose period/account/fund/category/status/type and language/print layout if available. Useful presets (today, this month, last month, custom date; never misleading defaults), clear date range and summary. Display report preview from real data, totals immediately available, export/cancel progress, PDF/CSV page selection/sharing. Native actual PDF viewer or supported open intent, correct FileProvider/SAF. No fake buttons / generating screenshot instead of document.

## 7.3 A4/A5 document design and typography

- Crisp white paper print-first, simple institutional letterhead: actual mosque name/logo/address (optional), report title, precise reporting date range, currency, basis and status; restrained green/black header readable in grayscale. Do not force huge decorative cover or colored background. Signed document only if authorized evidence actually supplied; use designated signature labels and clear blank lines otherwise.
- Full Bengali typography with **Noto Serif Bengali** (verified licensed bundled font). Arabic report uses verified Arabic type with proper shaping/RTL and bidi; English uses coherent chosen font. Ensure Bengali conjuncts, ligatures, punctuation, numbers and mixed script render correctly and text selection/search where supported. Do not convert report text to a giant bitmap.
- Implement actual text measurement/shaping/wrapping with Android text layout (e.g., appropriate StaticLayout/TextPaint/Bidi) or licensed verified PDF solution. No manual naive char-width truncation, no `memo.take(38)`, no fixed positions that overlap. Actual report table layout respects column widths, long descriptions, headers repeat, account/fund group, proper totals, zebra/line rules restrained. Automatic rows/page breaks, don't split critical totals/signature block awkwardly, page number and total pages if implemented, footer date/metadata.
- Real A4 portrait/landscape where appropriate; A5 receipt/voucher; optional thermal only after real printer support and verification. Report preview dimensions true, correct scaling for print. No overlapping, clipping or tiny text. Support multi-page, long Bengali/Arabic names, thousands of rows, large amount widths. Use independent generation for authorized scope and consistent snapshot, streaming/bounded memory off main, cancellation, cleanup, disk-full/provider error, share revoked access.
- PDF with actual file signature and correct page count; embedded/available font verification, visual QA with real exported sample generated from isolated test records. CSV UTF-8 BOM where chosen for Bengali Excel compatibility, RFC 4180 quoting and formula injection neutralization, canonical numeric columns + localized display when useful; don't rename CSV as XLSX. XLSX only if real editable workbook implemented. Privacy-safe filenames, cache retention cleanup, scoped URI grants and no sharing credentials/beneficiary data.
- No AI-produced financial values, fabricated analytics, fake charts/balance or decoration. Charts only where data and question justify them—e.g., posted expense vs income by period, actual fund shares, budget vs posted/committed. Chart labels and accessible text totals match ledger exactly.

Acceptance: select month A and B with >61, >301, and 50k test records; compare all amounts against independent SQL ledger control totals; render actual PDF pages at full size, inspect first/middle/last, long names and bilingual/RTL; test preview vs exported bytes, printer scale, denied export and canceled output. Attach only non-sensitive QA samples.

---

# 8. Native architecture and performance engineering

- Follow existing module boundaries and unidirectional UI state. Refactor oversized ViewModel/screen files gradually to cohesive Feature UI State + use cases + repositories (avoid premature architecture duplication). Compose components stateless where appropriate; no direct DAOs from composables, no collecting sensitive rows before check. Use lifecycle-aware StateFlow and one authoritative state per task. Separate events from states.
- DAOs: explicit SQL projections, parameterized queries, FK/unique/indices by mosque/date/status/person/fund, relational joins, transaction boundaries, numeric Long minor units and checked addition/multiplication/validation. Period/locale/date model canonical and tested. Schema export, validated migration plan, no destructive migration. Data import/export uses same policy and snapshot. Derived totals never persisted as contradictory sources unless proven cache with invalidation.
- Android UI lazy lists with stable keys/content types, pagination for data-heavy lists, SQL search debounced appropriately, use stable immutable models and derived state, avoid reconstructing fonts/charts/formatters on every row. No huge bitmap/icon network libraries; downsample local photos with Android supported decoders, lifecycle-aware cache. No startup operation that can be deferred (unbounded database, backup, PDF, fonts heavy work); use IO/CPU dispatchers and structured concurrency.
- One app-wide error/result protocol; meaningful localized action messages; safe cancellation propagation (do not swallow CancellationException), no blanket try-catch hiding failures, no busy boolean race, no silent failures. Real operation IDs; retry semantics safe. Provide empty/failure/no access states without fake rows.
- Configurable lock and screen privacy, do not leak user hashes/PII into logs, exported caches, app switcher, TV, notification or test assets. Minimal merged manifest; permission features only when explicitly justified. Inspect dependencies/secret scan/license. Backup is not synchronization; do not imply device loss recovery without an independent verified copy.
- Reuse bundled fonts/icons and vector graphics; limit unnecessary dependencies, APK size, R8/keep rules verified. Validate minSdk crypto and supported SDK/AGP/Kotlin/Compose compatibility on actual available versions; pin versions/wrapper without unsupported version guessing. Preserve AI Studio compatibility if used.
- Measurement goals (targets, not marketing guarantees): on a representative low-end Android phone/controlled emulator, cold startup to usable first frame target around 2s (measure and report device/profile), continuous scrolling/transitions near device refresh rate, no ANR, stable memory with 50k journal rows, no unbounded IO on main. If hardware exceeds targets, document measured values and fix main bottlenecks. Macrobenchmark/Perfetto or available tools with reproducible traces, StrictMode debug, release build R8 test. Verify app resumes, airplane mode, device rotation, font scale, process restart, background/foreground and long session. Don't claim every device is lag-free.

## 8.1 Accessibility and everyday comfort

- Material minimum touch target 48dp, meaningful accessibility labels/state/order, TalkBack/keyboard/D-pad where applicable. Text scaling to 200%, 320dp small phones → 840dp+ large, landscape/RTL and split window. Scroll when necessary; no fixed heights clipping Bengali glyphs. Contrast normal text target WCAG AA 4.5:1 and meaningful controls 3:1 as applicable; test actual colors. Never rely on color or icon alone for critical actions, no tiny gray text or invisible focus.
- Clear primary action per screen, destructive actions differentiated and confirmed, undo only if technically safe. Focus first invalid field, show localized next step and preserve non-secret data. No dark patterns, regret nags, excessive success popups or religious coercion.
- Use user-friendly, respectful Bangla: not robotic filler. Real tasks make user enjoy app through confidence, speed, consistency, feedback, well-structured information and control.

---

# 9. Anti-AI-Slop acceptance rules (hard failure if violated)

- NO generic dashboard template, forced gradients, translucent glass overload, random decorative shapes, giant pill buttons, over-rounded card grids, meaningless sparkline, fake chart, placeholder widgets, arbitrary numbers, badge/tag spam, repeated section headings, welcome slogans, stock avatar/photo, emoji-as-icons, fake testimonials, AI-generated religious text, excessive animation, or fake progress.
- NO hard-coded operational values, dummy fixtures shipped to production, random visual stats, copy-paste screens, missing validation, pretend button, TODO feature, silent catch/fallback, disconnected preview, hidden duplicate routes, fake API calls, false success messages, false AI-generated screenshots, fake test logs.
- Design every screen around actual task: identity, hierarchy, action, meaningful content, state, error, and completion. Use shared tokens and original style, not identical styling for every list/detail/workflow. List rows are compact; editors focused; reports print-first; TV large type; Home memorable. Minimal visual density, intentional whitespace, aligned baselines.
- Do not use technical internal words like 'Atomic Payroll' or 'SQL aggregate' in normal user UI unless users need them. Use human Bangla labels. Don't label feature 'Smart/AI/Pro/Verified' when it adds no truthful information.
- Real images only when useful; user-owned mosque photos, actual logo. Use intentional native vector architecture mark rather than generic clip-art. No copyrighted competing app icon/interface replication. Use consistent art direction.
- Every visual must have reason. Every interface element has real function or information. If screenshot could represent any generic AI dashboard with swapped colors/name, redesign it.
- Run a design review on real device captures; fix clipping, overlaps, excessive empty/padded space, inconsistent typography/iconography, untranslated text, disorienting transitions, contrast and RTL defects. Screenshot does not equal functional pass.

---

# 10. Execution workflow & release gates — act, don't merely plan

Use a safe feature branch (e.g. `feature/mihrab-production-ux`) if permitted; never merge or publish without user request. Check git status, preserve uncommitted user work, document observed baseline. Work in small cohesive commits or safe atomic changes and run relevant tests continuously. Do not change package ID/signing/data identity or revert user work without explicit need/approval. If runtime environment lacks SDK/emulator, provide factual build limitation; never claim pass based on static code.

**Gate 0 — baseline:** verify HEAD, inspect prior audit and UI, establish reproducible build and baseline tests, inventory every route/button/schema, capture existing real screens if possible.
**Gate 1 — P0:** fix all critical data/security/report/backup issues; add regression tests proving before/after. No real data pilot before pass.
**Gate 2 — P1 and architecture:** stable IDs, flows, modules, permission/session, migration, payroll/welfare correction, pagination and build. Build from clean checkout and test migrations.
**Gate 3 — design foundation:** original icon/native splash/font/tokens/primitives/navigation, profile card/Home and all screen groups; every real flow remains intact. Implement role/locale/theme responsive behavior. Add real preview/tests; no placeholder.
**Gate 4 — complete functional modules + reporting + Smart Display Studio:** finish each vertical slice using real data, validated local workflows, report, permissions, backup/restore tests. Test public display isolation and exit.
**Gate 5 — device quality and release:** run all source/build/functional/visual/security/performance checks, record results and remaining blockers. No production certification unless gates pass; if new features are blocked, explicitly mark them not implemented, not 'complete'.

Required Gradle checks, adapt only when verified project tasks differ:
```bash
./gradlew --version
./gradlew :app:lintDebug :app:testDebugUnitTest :app:assembleDebug
./gradlew :app:connectedDebugAndroidTest
./gradlew :app:bundleRelease
```

Generate debug APK and only generate signed release artifact if authorized keys/environment exist. Use exact actual build result (clean install and upgrade); don't expose secrets. Add CI clean-checkout test workflow and emulator screenshot artifacts, upload actual test/lint reports and fail on check failure, no fake screenshots. GitHub Actions runner availability costs/quotas must be checked; no paid resource required without approval.

## 10.1 Required test matrix

| Area | Minimum acceptance tests |
|---|---|
| Auth/session | fresh/new/initialized setup, correct/wrong credentials, repeated attempts/lockout, inactive user, unauthorized use-case reads/writes/exports, role change clears data, owner recovery, background/restart. |
| Finance | Bangla/Arabic digit, negative/zero/overflow, wrong account type/currency/fund/tenant, posted/suspended/stale approvals, concurrent restricted fund race, repeat same/conflicting operation ID, transfer not income, opening not income, reversals and period close, cash/bank reconcile, full SQL report. |
| Contribution/cashbox | plan uniqueness/partial/advance/waiver/over-allocation, duplicate tap and reversal, denomination totals, count approval and no second income on deposit. |
| Staff/welfare | independent approval and actual pay, atomic rollback on failure, repeat/reverse/correction, restricted fund/category, private access and redacted exports. |
| Backup/import | encrypted independent backup, fresh device restore with counts/totals, old/new schema, corrupt/wrong key/size/KDF bound, interruption/disk-full, initialized DB authorization/rollback, new lock. |
| UI/UX | every screen and real CTA, system Back, keyboard, small width, scroll, dialog focus, rotation/process restoration without credential, 100%/200% fonts, BN/EN/AR RTL, dark/light/easy, tablet rail, TalkBack. |
| TV/LED | missing schedule; approved-only public snapshot, clock/day rollover/Jumu'ah/expiry, ratio reflow, remote if supported, keep-on lifecycle, public exit lock, confidential fields never rendered, no flicker/jank, offline. |
| Reports | period boundaries, permissions, 61/301/50k rows, correct totals, multiline and 3 scripts, actual PDF/A4/A5 pages no overflow, CSV escaping/formula-safe, cancel/storage error and share isolation. |
| Performance | low-end API device, cold/warm, scroll and nav frames, memory, large data, offline, interruption/restart, no ANR or main-thread I/O, release R8. |
| Security/license | merged permissions, no secrets/debug keys, SDKs/fonts licenses, session/URI/shared state privacy, no runtime AI/network unless opt-in. |

## 10.2 Real screenshot evidence (not image-generation mockups)

Use real Android device/emulator via instrumented Compose UI tests / UIAutomator / ADB. Create test-only isolated fixture setup, no real mosque data. Capture PNGs from actual app, name with commit/device/API/locale/theme/route/state; compare against intended workflow and visual behavior. Use screenshots for visual review, functional assertions for correctness.

Capture onboarding all steps/restore/login failed and success; Home empty/populated/role-specific/profile card; add sheet/donation-expense-transfer forms + review; cashbox/dues; ledger/detail/approval/reverse/funds/reconciliation/reports; people add/edit/detail; committee/meetings; staff and payroll states; prayer schedule/notice; Waqf/assets/library and welfare flow; all other newly completed modules; settings and user/role/module state; backup/restore/error/audit; real PDF first/middle/last pages and receipt; Smart Display Studio templates, portrait/landscape, 16:9/wide/4:3, notice/event/no-schedule; dark/English/Arabic RTL/easy mode, small screen enlarged font, tablet rail, low-end conditions. Include app launcher icon and real system splash capture if timing allows (screen recording/visual evidence where appropriate).

At least the existing 74 planned QA states plus newly implemented screens, supplemented by responsive/accessibility/role cases. Missing screen = SKIPPED/NOT IMPLEMENTED with reason; no fabricated images. Build exact SHA, screenshots manifest and test outputs. Inspect actual captured screens for hierarchy, genuine brand, text clipping, layout, font, contrast, motion continuity and route working state; fix and recapture after changes. Distinguish real app screenshot, design concept, and tests.

## 10.3 Required final delivery

1. Working modified Kotlin source in existing repo; exact branch/commit and concise changed-file inventory.
2. `docs/audit-closure.md` mapping all P0/P1/P2 findings to fixes, tests, results and unresolved blockers.
3. `docs/design-system.md`: design tokens, typography licensing, original icon rationale, UI component/interaction rules, motion and accessibility; locale data binding.
4. `docs/qa-report.md`: clean build commands and observed exit status/test totals, device/API/profile, test results, APK integrity, screenshot manifest, real PDF/CSV samples (QA data only), performance metrics and limitations.
5. APK/debug/release artifact only if actually built; release checklist and safe upgrade/migration notes. No claim of Play-ready/certified without validated platform requirements and device checks.
6. List all feature gaps with status, not marketing percentage. If environment blocks a test or build, state what was blocked and how to reproduce. Do not present speculation as success.

**Start now with repository and audit baseline, then implement Gate 1 onward. Work end-to-end, not a report-only response. Do not stop after changing styles. Preserve the existing Mihrab architecture and data. The result must be a genuinely usable, calm, human-designed, beautifully executed native Android mosque-management product.**
