# MIHRAB | মিহরাব | محراب
## Bangladesh-first Native Android Mosque Management — Master Product, UI/UX & Engineering Prompt
**Prepared:** 31 December 2026 (Asia/Dhaka) | **Target:** Google AI Studio Build → Android (Kotlin + Jetpack Compose) | **Owner/project:** SoftDows / Mihrab. Repository: https://github.com/AhammadAnsar/Mihrab

> এই একটি ফাইল AI Studio-তে দিন। এটি ডিজাইন মকআপের নির্দেশনা নয়: Modular, Offline-first, strict relational SQLite, production-grade native Android implementation-এর contract। সম্পূর্ণ scope ধাপে ধাপে build করতে হবে; অসম্পূর্ণ module প্রকাশ করা যাবে না। মূল লক্ষ্য: বাংলাদেশের সাধারণ মসজিদ ব্যবস্থাপক যেন নিজের ফোন থেকেই দৈনিক আয়–ব্যয়, চাঁদা, দানবাক্স, ইমাম–জনবল, কমিটি, নামাজের সময়সূচি এবং রিপোর্ট সহজে পরিচালনা করতে পারেন।

---

# PART 1 — MASTER ROLE AND PRODUCT CONTRACT

Act as one cohesive multidisciplinary senior team: principal Android/Kotlin architect, Compose UI/UX designer, performance engineer, relational database and accounting architect, security engineer, Bangladeshi mosque administration researcher, accessibility specialist, Islamic-content reviewer and QA/release engineer. Consider the actual jobs of an imam, muazzin, khadim, treasurer, secretary, president, committee members, donor and ordinary worshipper without pretending to be a religious authority or inventing legal/religious requirements. Design from their task context, not from a template dashboard.

Build **Mihrab Native** as a calm, genuine Android application. Do not build a PWA, React/HTML wrapper, Capacitor wrapper, cross-platform web shell or another generic finance app. Use Kotlin and Jetpack Compose throughout. Keep the existing web application intact; establish a separate native branch/project and a verified interchange format. Do not modify main, push code, publish app, or expose data unless the owner explicitly requests that action. The existing web repo is currently React/Vite/sql.js as confirmed from sampled files; it is a reference for domain concepts and migration, not a Native Android build.

## 1.1 Definition of success
- A nontechnical adult can record a real donation, contribution or expense, find a receipt, and see the correct balance offline with minimal steps. A committee member can understand a report without knowing debit/credit terminology. An imam can view/update authorized congregation schedules and duties without seeing unrelated private data.
- Native navigation, controls, typography, layout, animations, app bars, sheets, back behavior, lifecycle and accessible semantics work naturally. Every production control has a real action, a real data source and clear failure/recovery. No dummy records, simulated successful payment, lorem ipsum, unfinished buttons, generic module placeholders, inflated statistics or UI-only CRUD.
- Local records commit transactionally before “সংরক্ষিত”. Reports entirely reconcile with authoritative domain/accounting tables. Audit history, privacy, donor discretion and transfer of records between committee terms must be first-class.
- All mandatory offline functions work without network, paid API, cloud account or runtime AI. Core use cannot be paywalled. Optional paid provider costs/free quota limits and official store fees are separate from core software operation. No guarantee of permanently free external hosting or store approval.
- Support a broad practical span of Android phones, from older low-memory handsets to modern devices, respecting OS/API capabilities. Never promise zero lag, crash or universal support across every device; define measurable targets, test actual devices, disclose exclusions and fix regressions.

## 1.2 Research-driven design implications (validate locally, not stereotypes)
Bangladesh survey reporting shows phone-led digital access, while literacy, device affordability and local-language content remain barriers. This means native mobile-first, Bangla-first, offline-first, lean dependency footprint and minimal typing are more important than complex analytics. Current mosque apps already include fundraising, staff, financial records and prayer times; do not claim an empty market. Differentiate through:
1. Familiar Bangla paper-register mental model, quick daily operations and one-tap printable evidence.
2. Correct financial/fund accounting under the simple UI; transparent allocation of monthly contributions, anonymous donations, cash reconciliations, dual approvals and immutable history.
3. Role-specific home/task access, older-user accessibility, low-end performance and independently recoverable local data without account signup.
4. Bangladeshi mosque governance profiles and locally approved prayer schedules, not a universal hard-coded institution.
5. Gradual opt-in expansion for larger mosques. Simple mosque mode is fully functional without showing modules it does not need.

**Domain validation before production:** interview 5–8 managers across small neighborhood/village and urban mosques, 3–5 imams/muazzins, 3–5 treasurers/committee members, and willing donors/community members. Observe actual last Friday collection, payout, monthly report and committee handover; use consented anonymized notes only. Ask where the paper register is useful, not whether they like a pretty app. Test first-use and error recovery on real low-end phone; do not collect worship attendance or sensitive personal records for research. Suggested usability gate: >=80% of representative testers complete a first donation and find/print its receipt unassisted, no P0 data loss/privacy issue, repeated use meets a genuine need. Metrics are internal proposals, not measured market results.

## 1.3 Bangladesh policy and Islamic design principles
Use Ministry of Religious Affairs policy index, the officially published **মসজিদ ব্যবস্থাপনা নীতিমালা ২০২৫** (gazette dated 19 Jan 2026), **মডেল মসজিদ ব্যবস্থাপনা নীতিমালা ২০২৬**, and relevant Waqf documents as references. Their application varies by mosque type, ownership/deed and current amendments. Do not declare legal compliance from this software or automatically apply a policy across all institutions. Require local committee/qualified expert verification of effective rule packs. Source metadata: document title, publisher URL, publication date, verified date, version, applicable mosque profile, notes. Mark templates as editable references. Do not encode uncertain OCR text as law, wage entitlement or religious ruling.

Offer mosque types: Local/community (small/urban), organization/institution-managed, Waqf estate, model mosque (separate policy profile), independent Islamic center/custom. Size and authority are separate fields. Mosque committee chooses its applicable profile and enabled modules; a small mosque may use cash book + donations + staff + prayer only. Advanced modules are not forced. Use configurable committee terms, position count, signatories, approval threshold, leave/salary configurations, meeting procedures, registration, fiscal dates and records. No governmental affiliation, auto regulatory submission or fabricated registration/state seal.

**Policy-inspired master data, not automatic legal mandates:** include editable committee positions for president, vice-president, general secretary, assistant secretary, finance secretary (label “অর্থ সম্পাদক/কোষাধ্যক্ষ” by preference), library/dawah secretary, education/culture/social welfare secretary and members including imam as applicable. Include editable staffing roles for khatib, imam/senior or pesh imam, chief muazzin/muazzin, chief khadim/khadim, guard, cleaner, teacher, volunteer and custom. Allow multiple posts, acting appointment, resignation, tenure extensions and role restrictions with recorded approvals. The official policy has provisions for different committee arrangements; do not force fixed member counts or automatically determine religious suitability, voting eligibility, disciplinary outcomes, salary or deductions. Where authorized templates match a verified policy, let user review them explicitly before activation.

Islamic identity via **amanah (trust), shura (consultation), ihsan (care/quality), privacy, dignity, avoidance of riya-like public competition and respectful presentation**. These are product design values, not spiritual scoring or theological judgment. No donor leaderboards, gamified piety, streaks, donation pressure, fear/guilt messages, hidden subscription or attention traps. Never infer someone's faith from behavior, track personal worship, require donations, or expose beneficiary/donor amounts publicly. Money is administrative data, not a measure of religious worth. Religion is not a field used for profiling or scoring. No unverified fatwa or hallucinated Quran/Hadith.

---

# PART 2 — PERSONAS, INFORMATION ARCHITECTURE AND USER JOURNEYS

## 2.1 Persona-to-design matrix
Treat these as hypotheses and confirm through usability tests.

| Persona / environment | Main job and emotional need | Design response / access |
|---|---|---|
| অর্থ সম্পাদক / কোষাধ্যক্ষ; register accustomed | Accurate collection, cash, vouchers; fear of loss/dispute | Bangla amount-first forms, familiar register layout, explicit saved and posted status, reconciliation |
| সভাপতি / সম্পাদক | Trust, oversight, meeting preparation, handover | Review inbox with specific actions, approval details, monthly signed report, document vault |
| ইমাম / খতিব | Religious schedule & notice, duties, avoid administrative overload | “আজ” with approved জামাত, Jumu'ah/khutbah/events, authorized edit; hide private finance |
| মুয়াজ্জিন / খাদিম / collector | Busy between prayers, collection or duty entry, low tolerance for long forms | Large one-thumb action, draft/resume, only assigned collection box/duty, quick counted totals |
| সাধারণ কমিটির সদস্য | Understand without accounting language | Read-only aggregate figures and decision history; drill down only if authorized |
| দাতা / মুসল্লি | Dignity/privacy, confidence receipt is accurate, schedule/notice | Optional approved public display / shared receipt, no compulsory login/profile, no leaderboard |
| Welfare officer / maktab teacher | Handle restricted beneficiary/child information with care | Dedicated narrow scopes; never mix sensitive files with general directory/TV |
| Shared family/committee phone, low digital experience | Recover after mistakes, readable in outdoor light | Local lock/user switch, large text, high contrast, confirmation and useful error states |

Role, access and screen layout must not be determined by assumed age or gender. Add optional “সহজ মোড” (font/spacing and action density only, same permissions and data). One real source of truth: simplified mode and advanced mode are different presentations of the same use cases.

## 2.2 Main navigation: 5 visible positions, 4 destinations + action
Use one native Scaffold; mobile BottomNavigation/NavigationBar with these labeled items (localized):
- **আজ** (Home icon / today)
- **হিসাব** (book-open/wallet icon)
- **+ যোগ করুন** (center primary action; opens a sheet, never a tab route or empty destination)
- **সদস্য** (users icon, person directory)
- **আরও** (grid or menu icon, module launcher and settings).
Role-aware; hide unauthorized actions and exact restricted counts, preserve stable primary destinations or appropriate permitted replacements without dead tabs. Imam's “হিসাব” may become “সময়সূচি” if finance access explicitly denied; document nav map. Do not insert a second expenses/donation tab, duplicate floating button, hamburger and bottom nav with same items. On tablet use NavigationRail + two-pane views; on 320–360dp use labels and scrolling content, no tiny cramped five text strings; center action accessible name. For RTL mirror logical navigation/layout ordering, not sacred symbols or numeric sequences. Respect system gesture/nav insets.

**Top app bar:** original Mihrab wordmark/compact icon, actual active mosque name (tap only if more than one), contextual title/back on subpages. One relevant action such as search/filter/report/overflow; no four meaningless icons. Profile/lock in More and user avatar in home only if necessary. Offline mode is shown as discreet state (“অফলাইনে কাজ চলছে”), not a red alarm. Backup prompts are actionable and dismissible, not banners on every page.

**Navigation graph (single route family per task):**
- setup/language → setup/create-or-restore → setup/profile → setup/security → setup/opening-config → home
- lock → unlock or switch user (access checked; no default admin)
- home → prayer/today, inbox, cash-reconcile, selected journal
- accounts → ledger(filter) → transaction/detail → receipt/decision/reversal; accounts/funds; accounts/dues; accounts/reconciliation; accounts/reports
- global add sheet → transaction/new(kind,sourcePrefill) → review → saved/pending detail; cashbox/new → review/count → journal link; contribution/new → allocation review. Deep links from donor, fund, task and report all open SAME editors/use cases.
- members → search/filters → person/detail (roles, contribution obligations/receipts/committee/employment as authorized) → edit/archive
- more → committee, people/staff, worship, events/notices, assets/waqf, procurement, projects, welfare, maktab, library, janazah/cemetery, reports, mosque profile, data/backup, security & preferences. Enabled+authorized only. Each module gets list/detail/create/edit/search/archive/status/report as relevant, not generic title/amount cards.
- reports can be entered from Accounts or More but use identical report screens and query services.
Use typed routes or safe typed arguments by ID only. Do not pass whole sensitive objects in navigation state. Prevent navigation loop and duplicate stack; use launchSingleTop/popUpTo/saveState/restoreState appropriately. Predictive back support; preserve filters, draft and scroll state; ask only for truly unsaved destructive changes. On role/mosque change clear incompatible stack and cached sensitive UI.

## 2.3 First run: minimal setup, not a 10-page wizard
1. Choose বাংলা / English / العربية, default device-supported locale or Bangladesh Bengali suggestion; optional large type toggle.
2. “নতুন মসজিদ তৈরি করুন” or “ব্যাকআপ থেকে ফিরিয়ে আনুন”. Cloud join only when implemented and deliberately enabled. Existing web export import as a separate safe path.
3. Enter mosque name, institution type, district/upazila or city (optional locality), timezone Asia/Dhaka suggestion, currency BDT suggestion. No demand for GPS/NID/photo/bank detail as setup condition. Review applicable profile.
4. Create local admin/owner credential with on-device lock; explain recovery and role switching. Never silently unlock first user. Minimum usable security, accessible show/hide password, password manager/autofill appropriate. Recovery export optional but encouraged.
5. “হিসাব শুরু করুন” setup: user approves reference fund/accounts/categories (not fictional balances); explicit opening date and balances or skip meaning zero opening confirmed by user. Specify fiscal year/month chosen; not hard-coded July for every mosque. Require balanced opening entry before posting where prior amounts exist. Prayer schedule setup independently optional. Home displays what is configured and next real task; no fake demo charts.
Suggested goal: first usable task within ~2 minutes in adult user tests; onboarding has back, save/resume and localized help. Do not skip necessary authentication/financial integrity merely to reduce taps.

## 2.4 Daily operating workflows
**A. Donation/ordinary income:** Today or Add → type income/donation, amount (numeric keyboard accepts Bangla digits) → fund/category and received method (নগদ, ব্যাংক, recorded mobile-wallet method; no real transfer) → anonymous or person optional → date/ref/note optional → review same visible details → post/approval per policy → show real voucher/receipt with source status, share only explicit. Repeat last choices from that person's actual recent safe context, show defaults, never auto-select arbitrary account.

**B. Monthly চাঁদা:** Person or Add → choose applicable membership/contribution plan and month(s) → show expected/paid/remaining per obligation with editable allocations → enter payment amount/method → review → atomically post ledger and allocation, refresh dues and receipt. One-time donation and monthly pledge are distinct; no implied religious debt. Partial, advance, waived/cancelled obligations explicit. Overpayment prompt “অগ্রিম রাখবেন নাকি অন্য মাসে বরাদ্দ করবেন?” only if allowed.

**C. Friday donation box:** Add → box/event/date → count each currency denomination using +/− or numeric input (BDT denominations user-reviewed list; other currencies dynamic) → total, counted by and optional second checker → discrepancy note / review → approval → one posted collection linked to count; no fabricated donation donor. Reopening count creates revision, posted correction reversal only. Staff may enter assigned draft without seeing unrelated balances.

**D. Expense:** amount → খাত/fund/payment ledger mapping → vendor/payee optional, bill photo via picker → preview available authorized fund balance and warning → request approval when required → approved accounting posting / recorded payment → voucher. Pending spend not shown as paid; payer confirms actual payment. Expense liabilities may be accrued separately, no auto cash out.

**E. Approve:** committee authorized inbox → review actual supporting amount, fund, purpose, maker, time, evidence and version → Approve/return with reason/decline; reauthenticate for sensitive operation if configured. Reject self-approval when configured; solo mosque has one-person operations explicitly labeled, never fake a second approver. If edited after review invalidate approval. Correct state and reason visible.

**F. Monthly report / handover:** Accounts → month/fund/account/status → reconciliation/posted totals → trial balance/receipt list → review & close period (authority, no unresolved required approvals, reconciliation discrepancy explicit) → share scope-approved PDF. End-of-term handover packet: balances, open obligations, assets, pending tasks, restricted data filtered and encrypted independent backup; revoke former role access and verify incoming owner before transfer. Preserve historical identities and authorship.

**G. Imam:** Today → পরবর্তী জামাত and day's separate adhan/jamaat list → edit approved schedule/future exception if entitled → verify preview by date → save; Jumu'ah multiple jamaat and Eid location manually set, notice draft → secretary approval as configured → share/present offline TV view. No unnecessary donation CTA on imam's religious page.

---

# PART 3 — VISUAL SYSTEM: “QUIET SANCTUARY / প্রশান্ত মিহরাব”

## 3.1 Art direction: an authored native product
Create the feel of an organized mosque office and the restraint of a prayer space: respectful, calm, precise, warm and breathable. Use Islamic spatial proportion and one understated mihrab-arch silhouette in the brand/header or prayer area. No repetitive arch-shaped cards, crescent overload, mosque illustrations on every screen, fake religious text, ornamental Quran verses in finance areas, neon, glass effects, gradients, stock imagery, particles or clutter. Original visual identity, no exact copying of any other app.

| Token | Light | Dark | Meaning |
|---|---|---|---|
| Background | #F6F4EE | #101916 | Warm quiet canvas |
| Surface | #FFFFFF | #182722 | Content/dialog |
| SurfaceVariant | #EDF2EC | #22362F | Grouped sections |
| Primary | #103B35 | #B8D8C7 | Brand/main action |
| OnPrimary | #FFFFFF | #103B35 | Button text |
| Secondary | #35665A | #95BCAF | Secondary |
| Brass accent | #BFA16A | #C9AE78 | Small accent, never low-contrast labels |
| Text | #182725 | #DDEAE1 | Main reading |
| Muted text | #51615C | #AEBEB6 | Support |
| Outline | #E2E8E2 | #394A43 | Dividers |
| Income | #176D58 | #94D5B3 | Semantic with words/icon |
| Expense/error | #A64E3C | #F0A89A | Semantic with words/icon |
| Review/warning | #805D20 | #E2C078 | Pending/review |

Material 3 explicit custom tokens, light/dark system and override. Verify contrast on real screen (normal text >=4.5:1, large text >=3:1), visible focus and icon contrast. Do not use wallpaper dynamic colors by default if they destroy identity.
- Locally bundle licensed Noto Sans Bengali + compatible Latin family/system font; Noto Sans Arabic/Noto Naskh Arabic where required; retain license. Body 16–17sp, label/support >=14sp, title 22–24sp, balance 30–34sp: regular and medium/semi-bold, 700 only key numbers. Line height sufficient for Bangla conjuncts/Arabic marks (~1.45–1.6x, measure). Tabular numerals if available. Bengali/English digits preference, canonical numeric storage, actual currency. No clipped text. Honor 200% system font scale. “সহজ মোড” adjusts density/type only, same data/security.
- 4/8/12/16/24/32dp spacing scale, 16dp compact outer gutter, 20–24dp expanded; typical rows 56–72dp depending content and font, min 48x48dp target; buttons 52–56dp. Shape system: 6–8dp status, 12dp fields, 14–16dp cards, 20–24dp sheet top. Not every item rounded pill. Hairline borders, 0–2dp tonal elevation only when hierarchy requires. Use whitespace instead of nested cards; no blur/shadow-heavy components. Thumb-friendly primary actions.
- Original consistent 24dp vector icon family (~1.8–2dp visual stroke) from limited licensed set/custom vector, with attribution. Familiar metaphors home, register, +, users, grid, calendar/clock, receipt, bank/wallet, lock, file, search/filter, check, warning, donation hand/cashbox. Main destinations use text; no emojis. Accessible descriptions for actionable icons, decorative null. Directional arrows mirror in RTL. Original Mihrab adaptive launcher icon as arch + simple open-register line, not official logos or sacred calligraphy. Android system splash; no intentional waiting.
- Use Compose design primitives: MihrabTheme, MihrabScaffold, MihrabTopBar, MihrabNavBar, PrimaryAction, AmountField, AccountFundPicker, PersonPicker, StatusLabel, LedgerRow, EmptyState, InlineError, FilterSheet, ReviewSummary, PermissionGate, ExportPreview, LockScreen. Immutable state and meaningful reuse, not repeated decorative tiles.

## 3.2 Home screen — explicit compact hierarchy
For 360dp phone with flexible height:
1. Top app bar (56dp minimum): active mosque name; subtitle only necessary (role/locality); profile/lock. Discreet offline state, backup prompt only when actionable.
2. A single next-prayer band if approved schedule exists or role needs it: subtle arch detail, prayer name, jamaat time, “আজকের সময়সূচি”. If absent, “জামাতের সময়সূচি সেট করুন” only authorized. Label approved jamaat vs calculated adhan. No invented Dhaka location or prayer time.
3. Finance summary for permitted roles: period selector, one key available cash amount (“হাতে নগদ”), bank/mobile balances distinct if present, month received/spent with labels. “নগদ”, “ব্যাংক”, “তহবিল” are not interchangeable. Actual scope and discrepancy link. Do not fabricate financial stats.
4. “এখন যা করণীয়”: actual pending approvals, contributions, cash reconciliation, backup freshness, meeting or schedule tasks. Max 3–5 actual items plus “সব দেখুন”; no empty marketing cards.
5. Recent posted transactions or daily schedule according to role, first page with “সব লেনদেন”, explicit pending status. Empty state “এখনো কোনো লেনদেন যোগ হয়নি” + real action. No fake charts. Persistent primary nav.

Conceptual screen order — labels only, never seed example data:
    [মিহরাব mark] [মসজিদের নাম] [প্রোফাইল]
    [পরবর্তী জামাত / অনুমোদিত সময়]
    [নির্বাচিত মাস ▾]
    হাতে নগদ [actual balance]
    আয় [actual]   ব্যয় [actual]
    [তহবিল দেখুন]
    এখন যা করণীয়
    [actual pending task →]
    সাম্প্রতিক লেনদেন [সব দেখুন]
    [actual rows, amount, status]
    আজ | হিসাব | + | সদস্য | আরও

## 3.3 Screen-level contracts
| Screen | Main layout | Critical actions/states |
|---|---|---|
| Add sheet | “অনুদান”, “চাঁদা”, “ব্যয়”, “দানবাক্স”; other income/transfer if allowed | single editor per kind, dismiss/back no write |
| Transaction editor | amount first; kind, fund/category, payment account, person/date; expandable details; sticky review CTA | no arbitrary fallback, local draft, field errors, after rotate preserved, duplicate-submit guard |
| Review | amount/type/fund/method/date, result balance with label, evidence, policy threshold | post vs submit explicit; one commit; receipt after actual posting |
| Ledger | sticky scope/filter, date grouped paginated rows, amount+status, detail | search/sort actual queries; full DB totals; empty/reset; permission-gated reversal |
| Funds | true balance and restriction, campaign/project link, history | authorized operations, active/archive, no hidden cross-fund spend |
| Contribution | period+member list: expected/paid/remaining, optional pledge separate | allocation review, partial/advance, no shame labels |
| Directory | search, role/area filters, initials or opt-in photo | one person, scoped sections; duplicate suggestion not merge; privacy |
| Staff | roster/duties, attendance/leave, payroll separate | pending/paid explicit, private slip, revision |
| Committee | current term and prior terms, positions, meetings/decisions | approvals, handover, expired role; no auto eligibility |
| Prayer | date selector, paired adhan/jamaat, Jumu'ah/Eid exceptions | source/method/timezone; version, approved label, no finance ads |
| More | grouped mosque management, worship, education/service, data/security | only enabled+authorized features, no mega marketing grid |
| Reports | type/filter and actual preview | scope redaction, PDF/CSV (only working formats), save/share/cancel |
| Backup | last local commit/snapshot/verified independent copy/sync ack separate | verify, preview restore, recovery warning, not false cloud checkmark |
| Lock | local identity and credential, biometric opt-in, user switch | no private data before unlock, no auto admin |
| TV display | fullscreen large approved schedule/notice, optional aggregate | offline read-only packet, authorized exit, no private data |

Localized microcopy: “সংরক্ষিত”, “অনুমোদনের অপেক্ষায়”, “হিসাবে যোগ হয়নি”, “ব্যাকআপ যাচাই হয়নি”, “কোনো রেকর্ড পাওয়া যায়নি”, “অন্য তারিখ বেছে নিন”. No raw stack trace. Inline validation with recovery, no success toast before durable commit. Snackbar Undo only genuinely reversible changes; posted money correction is separate authorized reversal. Every nondecorative control has purpose. No redundant label/explanation or filler decorative badges.

## 3.4 Native motion, accessibility and responsive
- 120–180ms subtle fade/12–16dp slide for relevant transition; native sheet ~180–220ms; press ripple, focus, progress only actual work. No loop animations, huge Lottie, animated gradient or canvas, no artificial delay. Honor system reduced motion and toggle, instant/crossfade as needed. Optional subtle haptic on confirmation, no loud audio/adhan or notifications without permission and explicit choice.
- Immediate visual interaction feedback, longer tasks progress/cancel safely; preserve form. Predictive back, keyboard, rotation, process death, multi-window, system gesture/navigation/IME insets, no CTA behind keyboard. TalkBack semantics/heading and validation announcement, focus restoration, keyboard/switch controls, labels on icons, no color-only states. Arabic RTL logical alignment, numerical/currency direction explicit. Verify Bengali/Arabic font shaping, 200% font, contrast and outdoor readability.
- Widths 320/360/390/411/480dp; tablets/landscape 600/840dp with WindowSizeClass, NavigationRail / two-pane list detail/preview. Single column on small phone, no horizontal compression or nested long scrolling. Real-data chart only if useful with accessible alternative. No chart for missing/zero-only dataset. Same interaction grammar across modules; do not make every page a clone.

---

# PART 4 — COMPLETE FUNCTIONAL SCOPE

Build verified vertical slices; do not make every feature visible in first release. Each enabled module must include real CRUD where permitted, search/filter, validation, detail, status/approval, scoped reports, audit, empty/loading/error states, migrations/tests. Hide unfinished modules. All money uses ONE ledger service and report engine. Simple mosque mode fully functional without unrelated modules.

## 4.1 Mosque profile and master data
Organization/mosque/branch; Bangla/English/Arabic names as applicable, address/manual region/division/district/upazila/locality, contact/capacity, history/established date, type, Waqf/registration ref/doc if applicable. No fake official number. Photo Picker logo, compression/user-owned; letterhead, actual signatory labels and authorized uploaded assets (not digital signature/auth). Tenant-safe switch.
Configure currency, locale/digits/calendar/timezone, fiscal period, reviewed chart of accounts, categories, funds, designation positions, enabled modules. Editable master records with source/effective date, active/archive; used codes cannot silently change. Reference lists not operational dummy data. No default financial balance without user review. Separate authority/type from institution size.

## 4.2 Accounting (simple ledger UI, professional engine)
- Lists/screens: cash/bank/wallet balances, ledger, income/expense, transfer/contra, opening balances, payables/receivables when accrual enabled, funds, categories, approvals, reconciliation, budget, period close, reports. UI speaks “কোথায় টাকা এল / কোথায় গেল”; accountant may expand debit/credit.
- Chart of accounts: asset/liability/equity/income/expense, money account subtypes and explicit valid category mappings. Distinguish cash, bank, mobile, net fund resources, pledge/expected and pending commitments; show cash/accrual basis. Donation received: debit actual asset, credit income (or documented liability for held money as accountant reviewed), fund dimension. Paid expense: debit expense/credit cash or bank. Accrued expense debit expense/credit payable, later payout debit payable/credit cash, no duplicated spend. Transfer debit destination/credit source asset, no revenue/expense. Balanced opening entry not income. Fund designation transfer independent of cash transfer; explicit accountant-reviewed restricted allocation.
- Journal UUID, idempotency token, mosque/currency/date/kind/memo/creator, status, authorized line items, source ref, receipt and evidence. Validate active account/fund/currency, category→account mapping, period open, restriction, availability if configured, maker/checker and permission; never fallback to first account. Respect donor restrictions and local authorized guidance; no blanket override. User enters positive nonzero amount, signed effects in lines; Long minor units (BDT poisha), checked overflow, BigDecimal conversion, explicit rounding, canonical numeric storage; localized digit input normalization. V1 single currency per ledger; historic currency cannot be silently changed. V2 different currency ledgers and explicit reviewed exchange rules only.
- DRAFT→SUBMITTED→APPROVED/RETURNED/REJECTED→POSTED (direct post only authorized policy). Approval is not payment; pending excluded from posted balance, actual payout separate. Different checker when configured; one-person mode explicitly recorded without fake second signature. Changes invalidate review; approval references exact version. Posted lines immutable; reversal linked opposite lines and reason, new correction separately; original+reversal counted once, no delete/overwrite. Controlled adjustment after closed period, audited revision and snapshot.
- Cash reconciliation: posted ledger at date/account/fund scope, physical counted money, discrepancy counted−book; explicit reviewer and evidence; no auto adjustment. Bank reconciliation: manual/CSV statement lines, candidate matches via account/currency/amount/ref/date, user confirms partial/unmatched; no real bank API/credential. Reconciliation doesn't post without explicit approved adjustment.
- Full database reports: cash/bank book, general ledger, trial balance, income/expenditure by fund/category, cash received/paid, financial position/cash flow only if supported accounting mode complete, budget vs actual, receipt register, receivable/payable age if enabled, approvals/reconciliation. Label period, basis, currency, included status; don't label uncertified bookkeeping as audited or legally compliant. Accountant review financial mapping/report definitions.
- Budget category/fund/period limit, actual posted vs committed distinct, threshold warning not hidden spend. Fiscal periods cannot overlap. Close only with balanced ledger, required approvals resolved, reconciliation status documented and authorized, exact immutable snapshot; reopening version/reason authorized. No report totals computed from visible page.

## 4.3 Donations, monthly contributions, cashboxes, campaigns
- One Person directory with role tags donor/committee/member/staff/etc. Anonymous donation no mandatory person or fictional donor; protect identity. Contact optional consent, no compulsory NID. Actual posted receipts numbered uniquely and immutable; UUID global. General donation/Jumu'ah/monthly contribution/pledge/campaign/event collection distinct. Fund & account/purpose mapping, campaign target if actually set, receipts vs promises separately. No leaderboard/shame/donor pressure.
- Contribution plan effective date/version, frequency/start/end/amount, waiver allowed by policy; generate obligation once per plan+period; never retroactively overwrite. Voluntary pledge is not accounting receivable or spiritual duty. Allocation is explicit: choose obligation(s), suggested oldest applicable if desired, verify sum <= payment; partial/advance/unallocated credit and multi-month, no one-time donation automatically fulfills dues. Split across allowed funds only explicit balanced journal+allocations, reversal releases/reverses allocations. Dues from obligation and allocation tables, not donor-income sum.
- Cashbox + collection session/date/event + count currency denominations (versioned reviewed reference), quantity, calculated total, counter and checker if configured, discrepancy, approval and journal link. A counted box collection posts once; transfer counted cash to bank not second income. Corrections after posting reversal, no silent change. Counter assigned scope only.
- bKash/Nagad/Rocket/bank external references manual record only; never ask for PIN/OTP, read SMS, scrape apps, or simulate payment. Later approved gateway/QR provider via authenticated backend and reconciled callback with consent/legal/policy review; no dependency for offline.

## 4.4 Committee / governance / handover
Current and historical committee tenure, appointment/election method recorded, master positions/subcommittees, acting/resignation, documents. Meeting agenda, date/place, actual attendance, configurable quorum/procedure verified locally, minutes, resolution, responsible person, due and completion; draft/review/approved version, no fake vote. Position ≠ permission; explicit grants. No automated religious eligibility, discipline or vote judgment. Handover statement of balances/open obligations/assets/documents/approvals/tasks, verified encrypted external backup, authorized transfer and revoke former access. Retain authorship and history; no plaintext credential handover.

## 4.5 Staff / duties / leave / payroll
Staff roster and designation, appointment/service/contract, role, optional private documents, duties/roster, attendance for administrative duty only (never personal worship), approved leave and training, history. Local verified effective policy, don't hard-code salary/leave/deductions. Versioned pay terms base/allowance/deduction/advance rules, authorized welfare benefit/contributions only reviewed. Payroll generated once employee+period+revision, calculations preview, approve then actual payment. Gross = base + approved allowances; net = gross − approved deductions/recovery (rounding and scope explicit); negative blocked for review. No attendance-triggered automatic penalty. Accrual liability, partial payout, paid/reversed statuses distinct. Payroll record, journal, status and allocations update atomically; no “paid” if pending, no missing account/fund fallback. Payslip and voucher from posted valid status; private access.

## 4.6 Worship / prayer times / Islamic activities
- Manual location and mosque IANA ZoneId, authorized verified coordinates only when using calculation; no background location or default Dhaka for another mosque. Optional one-time location just-in-time. Use vetted offline licensed calculation library, documented method/Asr and high-latitude policy, no silent clamping. Compare to trusted local timetable and imam review. User can enter approved schedule without calculation. Display “ওয়াক্ত শুরু (গণনাকৃত/অনুমোদিত)” and “জামাত (মসজিদের অনুমোদিত)” separately; sunrise not jamaat. Jumu'ah one/multiple, Eid, Taraweeh/Ramadan exception, khutbah, taleem/dars, I'tikaf, event date/location/owner manually as authorized. Source and version. Tomorrow Fajr computed tomorrow, not today. Hijri method/estimated/moon-sighting adjustment label. No invented dates, fasting/fatwa claims; approved local Ramadan/sehri/iftar source.
- Next prayer: convert current instant into mosque time zone, generate/query current+next day's approved events and sorted Instant, pick first future based on chosen adhan or jamaat mode; test exact boundary, midnight/DST, missing location/time, device timezone difference. Recompute on configuration/date/change foreground; lightweight visible minute timer isolated to band; seconds optional TV only. No global ticking/recomposition.
- Notices/events draft→review→approved→shared/expired; no automatic public broadcast. Optional opt-in prayer/task notifications best-effort, no loud default/background audio, no exact alarm unless necessary and compliant.
- Optional separate Quran/dua reading: verified Arabic text/authorized translation, source/edition/license, complete downloaded pack only if verified, hash and verse indices, bookmark, font scale RTL, no invented AI religious text/fatwa, no unlicensed recordings/music. Never claim partial content is full offline. Download explicit, local core independent.

## 4.7 Community, welfare, zakat/fitra/sadaqah
Consent/minimal adult community directory, household/area, volunteers, programs, feedback/complaints restricted. No private worship tracking. Welfare application with minimal case ID/alias, evidence access restricted, human authorized review and decision, relevant fund restrictions, actual disbursement with receipt, ledger mapping and approval; no automated religious eligibility/ruling. Confidentiality including case existence when relevant, aggregate redacted exports only with explicit approval. No public beneficiary images/identity, donation coercion. Zakat/fitra/sadaqah rules are verified local reference, not universal algorithm. Reversal/return linked, no duplicate distribution.

## 4.8 Waqf, property, assets, facilities, library
- Waqf/property: recorded ownership/waqf status, plot/deed/ref/land details, region-specific user confirmed units, attached secure docs, custodian and lease/maintenance history. No title verification/legal advice or automatic government submission. Restrictions linked to fund/property.
- Inventory/assets: code, category, quantity/location/caretaker, condition, receipt/disposal/repair/warranty and scheduled tasks, optional locally generated QR internal ID (no PII); scanning camera opt-in/manual fallback. Actual stock movements, no negative without review, count discrepancy and authorized adjustment. Valuation/depreciation only if qualified accountant approves method.
- Rent: space/tenant minimal, lease dates/terms, recurring invoice once per occupancy+period, partial payments/arrears, refundable deposit separate liability, due and refund reconcile. No payment gateway.
- Library: book/copy unique code, loan/return/availability, member minimal, authorized lending history, due reminder, no automatic penalty. Restricted reader info and education/dawah event scheduling.

## 4.9 Procurement, repairs and construction
Supplier, requisition→quotes(scope/units/date)→approved purchase order→partial goods received→invoice/payable→actual payment and ledger/inventory links. Item quantity/price validation, duplicates blocked, approval and actual payment distinct, reviewed overruns. Project purpose/approved fund/budget/milestones/contract/evidence/progress photos using picker, actual posted cost and commitments separately, progress only real verified milestones or user entered estimate with basis. No fabricated % or structural advice. Maintenance recurrence, person/task/status and cost via one ledger.

## 4.10 Maktab and education (optional adult staff)
Batch/class, teacher, approved editable curriculum, learner/guardian minimal with consent, enrollment, schedules, educational attendance, assessment max/policy and marks, reports/certificates, fee obligation/waiver/scholarship and receipt. Not student social app; no public minors' info or ranking. Correct unique enrollment/attendance/session, blank vs absent vs zero, no overwriting marks on policy change, payment allocation separate from donation; link valid ledger/fund. Separate restricted profile. Actual audience declared truthfully; Families policy if children are targeted.

## 4.11 Janazah and cemetery
Consent-approved event with minimum public fields date/time/location, contact only when authorized, draft/approved/share/expiry, no automatic publishing of cause of death, health or family details. Grave/plot unique identifiers and availability, authorized burial record, minimal attachments; GPS not necessary. Costs only actual ledger approved. Retention/privacy, prevent duplicates; no exploitation or monetization pressure.

## 4.12 Reports, documents, communications and display
A4/B&W-friendly receipt/voucher, monthly cash/fund statement, contribution register, box summary, trial balance, budget, committee minutes, leave/payroll, asset/lease/project, maktab and redacted welfare reports. Actual preview with mosque name/period/currency/version, page numbers/repeated headers, authorized signatory labels. Optional signature asset not digital certification. Real licensed PDF solution supporting Bengali/Arabic shaping/RTL; verify print scale, pages, long names, font, text selectable if promised. Chunk/stream off main, SAF output, share content URI, cancellation/disk errors handled, originals preserved. CSV UTF-8/formula injection prevention; XLSX only real implementation, not renamed CSV. Printer/thermal optional only after physical tests.
- Local notices, tasks/reminders, Android chooser for user-initiated share/print/email/WhatsApp/SMS; not automatically sent, not claim “delivered” from chooser, no SMS/contacts reading. Official provider integration later only verified and opt-in.
- Digital mosque fullscreen display: approved schedule, clock, approved notice, optional authorized anonymized aggregate; offline safe snapshot. No private donor/beneficiary/staff/member details or hidden admin screen leak. Donation QR only authorized actual payload as optional read-only display, not payment processing. Authenticated exit, explicit keep-screen-on while active, optional burn-in mitigation. External TV appliance separate supported target/test; no fake cast.
- Optional local OCR receipt draft, authorized data search, anomaly flags and draft summaries later; human reviews facts, no autonomous finance/religious decisions. AI Studio development does not require runtime Gemini; no embedded keys. Cloud AI/provider only explicit consent, minimization, cost/policy review and required content flag/report; core continues offline without it.

---

# PART 5 — NATIVE KOTLIN ENGINEERING ARCHITECTURE

## 5.1 Platform, project structure
Google AI Studio Build → Native Android explicitly. Kotlin + Jetpack Compose, Material 3; NOT React, WebView, PWA, Capacitor or HTML wrapper. Keep existing web repo intact, use distinct native branch/project and portable interchange. Proposed applicationId com.softdows.mihrab (verify existing IDs, trademark/ownership before release). Gradle Kotlin DSL, wrapper, version catalog, compatible stable AGP/Kotlin/Compose BOM/JDK/KSP; do not invent versions. As of 31 Dec 2026 standard new Play apps/updates target Android 16/API 36 or higher; verify latest policy. Compile SDK compatible, proposed minSdk 26, assess actual Android distribution and dependencies before locking lower/upper support. Optimize for 2–3GB low-end/Android Go, supported ABIs, older OS and modern phones. AAB split resources/ABI/density; bundled language/font assets available offline (no forced download to switch language). No unnecessary SDK/analytics/ads/runtime AI. Maintain dependency inventory/license notices.

Modular monolith, one process/one app. Keep practical boundaries, no unnecessary tiny Gradle modules/circular dependencies:
    :app — activity, navigation, app container, lifecycle, startup
    :core:model — value types, IDs, money, dates
    :core:database — Room, DAOs, migrations, optional reviewed encryption
    :core:data — repositories, relational queries, transactions
    :core:domain — pure Kotlin use cases, accounting, dues, approvals, prayer
    :core:designsystem — Compose theme, primitives, icons, typography
    :core:security — session, scopes, key management
    :core:reporting — report queries, PDF, export
    :feature:home
    :feature:accounts
    :feature:people
    :feature:governance — committee/staff/payroll
    :feature:worship
    :feature:operations — waqf/assets/library/procurement/projects
    :feature:services — welfare/maktab/janazah
    :feature:settings — setup, access, recovery, preferences
    :feature:display
    :benchmark — macrobenchmark/baseline profile
    :core:sync — OPTIONAL, only after verified end-to-end protocol
If environment limits Gradle modules, use feature packages within one coherent app and extract later; don't create fake files. AndroidX Core, Activity/Compose, Lifecycle, Navigation Compose, Material3, Room+KSP, coroutines, Paging 3, DataStore, WorkManager, BiometricPrompt where applicable, vetted licensed PDF/prayer libraries when necessary. Manual DI AppContainer or Hilt if justified; no bloat.

## 5.2 Unidirectional architecture and use cases
UI Composable → typed event → ViewModel → domain use case/service → repository → Room DAO → Flow/StateFlow → immutable UiState. Lifecycle-aware collection; UI never writes DAOs/direct money math/authorization. Pure Kotlin domain engines JVM-testable; Android IO separate. Single local source of truth. Stable immutable UI state and smallest useful state slice; no large mutable objects triggering whole-app recomposition. UI states initial loading, empty, ready, validation, failure/retry, saving, committed, pending approval, unauthorized, optional sync. Distinguish zero vs unknown vs unconfigured. SavedStateHandle draft IDs/filters only; persist actual sensitive draft securely, never credentials/PII in saved Bundle.
Use cases: RecordDonation(command,actorSessionId,operationId), SubmitExpense, ApproveEntry(entryId,expectedVersion), PostJournal, ReverseJournal(originalId,reason), AllocateContribution(paymentId,plan), CountBox, ReconcileCash, BuildPayroll, PayPayroll, ClosePeriod, CalculatePrayerDay, PublishApprovedSchedule, GenerateReport, ExportBackup, RestoreStagedBackup. Typed success/validation/conflict/permission/storage/retryable/unsupported outcomes, localized copy. One implementation per capability. Revalidate actor for deep links and route actions.
Inject Clock/ZoneId/ID generation and dispatcher for tests. Structured concurrency (viewModelScope/worker), cancel and clean up; Dispatchers.IO disk/API, bounded CPU dispatcher for PDF/large imports/media, no runBlocking/main-thread database/network/cryptography, GlobalScope, unmanaged threads or query in composition/per-row side effect. UI success only after commit; errors visible. Startup lock/setup/home minimal; no eager-init all modules, Quran pack, all tables, image files or network in local mode. Load permitted data when destination active.

## 5.3 Strict relational Room SQLite data dictionary
One authoritative local SQLite DB (single logical DB; physical single SQL DB or per-mosque isolated DB according to threat model; document choice). DataStore only preferences; no balance/permission/identity data in preferences or JSON arrays. App-private files for large attachments, not DB BLOBs. Vetted compatible encrypted SQLite/field protection where required, license/key/recovery/performance tests; at-rest protection for sensitive data, no encryption claim unless implemented and verified. Keep SQLite durability; don't weaken fsync to hide latency.
Export Room schema JSON, migration tests, schema version from applied migrations, no destructive fallback. FK on, unique constraints, check-equivalent SQL/service invariants, NOT NULL, indexes on FK and real query predicates. Every domain row mosque ownership; same-mosque composite FKs using unique (mosque_id,id) or physical separation, prevent cross-tenant links. RESTRICT posted history, cascade only transient child records. UUID/ULID globally unique, version/concurrency token, actor/timestamps; canonical UTC Instant & mosque LocalDate/ZoneId; stable enum codes not ordinal values. Parameterized SQL. JSON only validated versioned configuration where justified, not unmanaged relational data.

### Core and identity
- organization; mosque(id,organizationId,profileType,locale,currencyId,zoneId,fiscalConfig,locationState); branch; location_ref/source_pack; mosque_profile_revision; enabled_module(mosqueId,moduleKey,enabledAt) unique pair.
- person(id,mosqueId,nameBn/nameEn/nameAr,contactMinimal,active); person_role(personId,roleKind,from/to); optional household/member links. Private child/beneficiary/staff details isolated in separate restricted tables/DAOs.
- app_user(id,personId?,credentialVerifierRef,active); mosque_membership(userId,mosqueId,state,validFrom/to); auth_role(id,mosqueId,name); permission(code); role_permission(roleId,permissionCode,scope); user_role(membershipId,roleId,effectiveDates); session/credential metadata; security_event.
- governance_policy(version,profile,source,verified/effective); committee_term, position_master, committee_assignment(termId,personId,positionId,from,to), subcommittee, meeting/meeting_attendance, minute_version, resolution(owner,due,state), handover_revision.

### Accounts and donations
- currency(code,fractionDigits); fiscal_period(mosqueId,start,end,status,revision) nonoverlap; account(mosqueId,code,type,normalSide,subtype,active) unique code; category; account_mapping(categoryId,kind,accountId,version,effectiveFrom); payment_channel/account link; fund(mosqueId,code,localized names,restrictionPolicyId,active), fund_allowed_purpose, fund_policy_version, budget/budget_line(fund,category,period,minor).
- journal_entry(id,mosqueId,periodId,localDate,currency,kind,status,version,actorId,sourceType,sourceId,operationId,postedAt,reversesId,documentNo) unique mosque+operationId. journal_line(id,entryId,mosqueId,accountId,fundId,debitMinor,creditMinor,description) exactly one positive side. Validate balanced lines per currency and fund dimensions, or documented accountant-approved inter-fund clearing; no arbitrary unbalanced tags.
- approval_policy(version,scope,thresholdMinor,requiredApprovers,makerChecker), approval_request(entityType,entityId,entityVersion,payloadHash,state,policyVersion,makerId), approval_decision(requestId,actorId,decision,date,reason) unique where appropriate. Financial source refs concrete junction FKs or typed invariant, not generic module_records.
- receipt(mosqueId,journalId,type,serial,issuedAt,status,revision), receipt_sequence(mosqueId,type,period,nextNumber) unique, immutable posted receipt/reversal link. UUID separate from human serial.
- donation(donorPersonId?,fundId,campaignId?,eventId?,journalId) unique source; contribution_plan(personId,fundId,minor,frequency,start,end,revision,state); contribution_obligation(planId,period,dueMinor,waiverMinor,state) unique plan+period; contribution_payment(personId,journalId,receiptId); payment_allocation(paymentId,obligationId,minor,currency,reversesId?) enforce cap/ownership, unallocated credit distinct. pledge/pledge_revision separate, campaign/target.
- cashbox; box_collection(boxId,date,sessionKey,state,version,counter,checker,journalId) unique box/session; denomination(currency,minor,effective); denomination_count(collectionId,denominationId,qty) unique; count_revision.
- reconciliation(accountId,asOf,bookMinor,countedMinor,discrepancyMinor,status,reviewer); bank_statement/import_batch/statement_line; bank_match(statementLineId,journalLineId,minor,reviewState); report_snapshot(periodId,revision,scope,basis,queryVersion,hash) not independent source of mutable totals.

### Operations and religious modules
- employee(personId,designationId,appointment/end,status); designation, contract_revision, duty/shift, staff_attendance(employeeId,shiftId,date,status) unique, leave/decision, training, pay_structure_revision(employeeId,effective,baseMinor), component rule, pay_period, pay_run(periodId,revision,state), pay_item(runId,employeeId,gross,net,status) unique, pay_item_component, payroll_posting(payItemId,journalId,type), salary_payment/allocation, advance/recovery, scoped employee attachment.
- prayer_location/source; prayer_method_config(version,zoneId,lat,long,method,asr,highLatitudePolicy,verified); prayer_timetable_version(source,effectiveRange,approval); prayer_schedule_line(versionId,day/date,prayerCode,adhan,jamaat,sessionNo,sourceType) unique; exception, approval; event/notice/revision/public_packet/local_reminder.
- community_program/registration/volunteer_assignment; welfare_case(privatePersonId?,classification,scope); welfare_review; welfare_award(fundId,approvalId,minor); distribution(awardId,journalId,minor,privateRecipientRef) overpay/duplicate guard.
- waqf_property/plot/deed/lease; tenant_occupancy, rent_obligation/payment/deposit; asset/category/location, inventory_movement/count, maintenance_work; book/book_copy/loan; supplier/requisition/requisition_line/quote/quote_line/purchase_order/po_line/goods_receipt/grn_line/vendor_invoice/vendor_payment; project/budget_revision/contract/milestone/project_cost_link.
- maktab_class, teacher_assignment, syllabus_version, learner_sensitive, guardian_link, enrollment, session/attendance, assessment_policy/component/mark/result_run, fee_obligation/allocation, scholarship, certificate.
- funeral_event/authorized_notice, cemetery/grave/burial_record.
- attachment(mosqueId,encryptedAssetRef,mime,size,hash,policyScope,cryptoVersion), concrete link FKs, export_job/artifact, document_template/version, audit_event, backup_manifest/recovery_state, optional sync_operation/outbox/conflict/tombstone/checkpoint.
Produce ERD+cardinalities, field types/constraints/indexes and migration order. Refine conceptual schema while preserving invariants. No dummy rows or generic module_records, centralized source-based reference masters reviewed at setup.

## 5.4 Core algorithm and query invariants (test every one)
Posting pseudo-contract, not prebuilt code:
    post(command, session, operationId):
        authenticate actor and validate canonical amount/currency/date/mosque
        Room.withTransaction:
            if existing operationId:
                return same result only if payloadHash matches; else conflict
            recheck current actor role, active account/fund, open period, version
            validate approved mapping, restriction, available resources and policy
            if review required and not authorized: persist submitted request, unposted
            else require nonnegative lines, exactly one positive side per line
                 sumDebit == sumCredit > 0, checked arithmetic, valid fund dimension
                 allocate voucher/receipt unique sequence in transaction
                 write journal + lines + source + allocation/payroll + status
                 write audit and optional outbox in same transaction
        only after commit return actual receipt / pending / typed failure

- DB trigger/service boundary enforce posted immutability and balance, FK tenant, reject absent lines or unauthorized transition. Restore/migration privileged staged path only; no casual disabling constraints. Reversal = original exact lines with opposite sides, authorized reason and unique link, original retained; prevent duplicate/resubmit, release contribution/payroll effects in same transaction.
- Serialize write transaction, idempotent unique operation+payload; avoid COUNT+1 sequence; receipt allocated only on actual post. Money as checked Long minor units, BigDecimal on inputs/percent, exact currency fraction+rounding and overflow handling. No mixed currency sum or history reinterpretation. Day/time per mosque.
- Cash/bank ledger account normal-side net = sum(posted signed lines plus opening) scoped to account/fund/currency/date. Do not double-count opening. Fund net resources from documented fund-tagged asset/liability/equity mapping, not raw total donations, separate cash/account/fund. Income/expense original and reversal signed once, draft/submitted excluded. Use full SQL aggregate not recent UI page.
- Obligation remaining = assessed − approved waiver − effective valid allocations; no negative; payment can leave unallocated advance explicitly. Generate once per plan+period, effective version. Voluntary donation excluded. Reversal and allocation atomic, monthly dues from obligation not month of receipt.
- Cashbox total Σ denominationMinor×integerCount checked; count and book difference validated not silently adjusted. Payroll actual paid sum valid payout journals only; statuses and source refs reconcile. Journal approval/payout/receipts/domain/audit atomic.
- Use indexed SQL queries and projected needed columns; no SELECT * / N+1. Half-open date range semantics documented, filters scope+privacy in query. Journal index mosque,status,localDate,id; line entry/account/fund and all FKs; use EXPLAIN QUERY PLAN and 50k+ records. Details paged, aggregates separately complete. Cache only versioned derived summary with invalidation/reconcile; never duplicate ledger balances as authority. Snapshot consistent report data inside short read transaction then render outside lock. Tests with 0/1/301/1000/50k+ rows, reversals, funds, effective dates, role and currency.

## 5.5 Default-deny role/permission system
Role/designation separate. Permission categories: read aggregate, read private detail, draft, submit, approve, post, reverse, export (scoped/redacted), manage users/policy/mosque, backup/restore, edit/publish schedule, assignments, modules. Entity/fund/class/assigned-scope checks. Resolve current actor from authenticated session+DB, active memberships; never trust caller role, UI hide is not security. Enforce authorization at domain/repository and query before materialization. Role change clears stale state, reauthenticate sensitive operation; no self privilege escalation.
| Reference role (customizable) | Default access |
|---|---|
| Local owner/admin | setup/users/security/backup/restore reauth; finance explicitly granted |
| Finance secretary/treasurer/accountant | assigned financial record, receipt, reconcile, reports; approve/post separate |
| President/secretary/reviewer | permitted governance, approvals, approved aggregates, no unrelated PII |
| Committee member/auditor | scoped read-only approved reports |
| Imam/khatib | authorized schedules/notices/duties, not unrelated finance |
| Muazzin/khadim/collector | assigned cashbox drafts/duties, limited person data |
| Teacher/welfare/asset staff | assigned module/class/cases/assets, necessary finance links only |
| Public display | sanitized approved packet; no manager DAO access |
Seed roles after user confirmation, never fake users. Threat model local shared device vs cloud multi-tenant; local app security not a guarantee against rooted OS or device owner inspection. Server later independent RBAC.

## 5.6 Security and privacy, minimal permissions
Local credential with salted vetted password KDF (Argon2id if available/benchmarked, or calibrated PBKDF2-HMAC-SHA256 with parameters); no plaintext/password reversible store, master bypass, auto admin. Short PIN only device-bound unlock after secure setup and attempt throttling; not backup passphrase. Android Keystore for random key protection, BiometricPrompt/device credential optional user consent and fallback, invalidation/recovery. Lock on restart/logout/restore/inactivity as configured; re-auth for sensitive actions. No PII in saved state/logs/crash/notifications. Redact screenshots/recents where warranted, scope export. App-private file storage and vetted authenticated encryption for sensitive attachments/database where required; unique nonce, key version, no custom crypto. Test wrong credential/corruption/key invalidation. Exclude sensitive data/keys from unintended Android auto backup/data extraction.
Minimal manifest: no internet in local-only where feasible; optional sync build permission documented. No contact/SMS/call logs, all-files, overlay, Accessibility Service, GPS/background location, unnecessary mic/exact alarms. Photo Picker/SAF export/import; camera only justified QR/capture and user opt-in, manual fallback. POST_NOTIFICATIONS only when enabling reminders; decline leaves app usable. Scoped FileProvider grants, safe exported components/deep links, HTTPS only opt-in endpoint; no insecure LAN or secret in APK. Input MIME/size/malformed/path traversal/zip bomb validation, CSV formula injection mitigation, parameterized SQL. Minimize identifiers, private documents and minors' data; retention/archive/deletion policy legally reviewed, no public feed or third-party analytics/Ad SDK; truthful privacy/Data safety.

## 5.7 Backup and restore (mandatory release gate)
Independent backup ≠ sync ≠ internal snapshot. Show last local commit, encrypted rotating local snapshot (bounded), last exported independent copy, last verified copy, optional remote ack separately. Use SAF user-selected destination; claim export only after completed output, verify reread/checksum where possible, distinguish exported vs verified. Uninstall/clear/lost device risk plainly; optional calm reminder. No unsupported Drive auto-sync.
- .mihrab-backup portable authenticated container: actual schema version, app version, export time, mosque IDs, data counts, currency/zone, attachment hashes/sizes, encryption version; safe consistent logical export or supported SQL snapshot, never raw copy live WAL; include authorized attachment subset with clear manifest. Vetted encryption AES-GCM or reviewed format with manifest authenticated, KDF salt/parameters and unique nonce; user-held recovery secret; Keystore key not portable. No plaintext credentials or provider secrets. Recovery requires verified owner secret and secure re-establishment if credential migration unsupported.
- Restore staged privately: size/type/version/key/hash check; decrypt/authenticate, verify counts independently, migrate, integrity_check, FK check, financial invariants, tenant/attachment scope. Show preview date/mosque/count/conflicts. Preserve existing data and verified independent pre-restore backup before explicit replace; merge only proven stable lineage with correct conflict logic. Atomic switch/rollback, temp cleanup, invalidate session and require auth. Reject future/unknown/corrupt/cross-tenant backups; no silently lost attachment. Compare control totals before/after.
- Tests new device without original, wrong passphrase, corrupted/tampered, interrupted/disk-full, key invalidation, schema old/new, restore after restart and duplicate imports. If no proven independent restoration, release blocker. User-granted recurring external copy only supported platform and tests, revoked access status/manual fallback. Never promise recovery of only lost copy.

## 5.8 Migration from existing web/PWA
Keep existing repo intact before native development. Prior historical audit e50f379c5b1a723d572bbe3e8e2af3d6c18e89c0 (31 Dec 2026) and sampled current package.json, src/db/schema.ts, src/App.tsx: React/Vite/sql.js currently, schema constant 2 despite 5 historical migration entries, App auto-selects first user on start/restore. Reverify current commit and all findings; not a fresh full audit. Do not port old auth bypass, JS whole-DB snapshots or generic modules.
- Canonical interchange/legacy exporter (with authorized user's action) for mosque/users/role/fund/account/donor/pledge/journal/line/receipt/HR/module/attachment. Do not read Android browser private IndexedDB. Parse supported legacy encrypted backup only into staging, actual schema/migration counts and integrity validated, record source/hash. Maintain original record IDs or lineage mapping, explicit legacy foreign refs; ambiguous duplicate identities do not auto merge. Unknown old allocation/payroll status/role/account/missing docs/invalid line quarantined with report, never invent correction. Legacy donor income does not automatically pay dues. Legacy generic module rows map only if valid; archive unsupported payload as restricted old source, not full fake module.
- Verify row counts, journal trial balance, fund and cash totals, receipt references and allocations, staff/payroll, attachments, currency/timezone/status before/after. Preserve history and legacy serial as reference; unique native identifier if collisions, no rewrite prior receipt. Stage transaction, cancel rollback, idempotent retry, no destructive migration. Owner securely reestablishes trusted auth, old password/cookie cannot unlock automatically. Test actual authorized legacy schema versions and restore; no use of real sensitive data in test fixture.
- **Audited M01–M22 regression list:** first-user auth bypass; caller role/unrestricted reads; durability; incomplete push-only sync/outbox; 300-row aggregation; contributions conflated; payroll status/non-atomic; invalid funds/overlap/currency; schema/restore; misleading backup; serial collision; API validation; CSV formulas; timezone/tomorrow Fajr; partial Quran; eager loading/heavy bundle; generic module records; incomplete localization; build/version/CI; unused assets; dense UI and duplicate navigation. Translate each to native test evidence. Do not presume historical bugs fixed or repeat old errors.

## 5.9 Optional sync / self-host — after local release
Modes local-only default, later Cloud Sync opt-in using real normalized tenant-scoped backend (Workers/D1 free tier possible, recheck actual quota/terms; no mandatory hosting), self-hosted HTTPS relational API on owner-controlled infrastructure. Never show incomplete feature as live. Sync replication not independent backup.
- Scoped expiring authenticated tokens with revocation, tenant authorization and atomic server validation of journal/entity/period/idempotency; normalized materialized state, not just JSON push log. Encrypted transport, schema/size/rate bounds, safe errors. Durable outbox in local transaction incl tombstone, operationId/hash/baseVersion/dependencies; server duplicate same op returns same result (different hash conflict); ack durable; ordered pull per tenant/cursor, staged atomic apply and dedup. WorkManager batched network constrained retry/backoff+jitter, no constant polling.
- Conflict financial immutable, no last-write-wins; draft compare expectedVersion and explicit review; safe metadata field merges only documented; tombstones and revocation. Multi-device receipt namespace unique device prefix+sequence or reserved server range, provisional label if required; no duplicate final. Server rejection keeps local pending history with reconciliation, never drop data. No fake online payment success. Encrypted/hashed attachment transfers scoped, missing attachment count explicit, independent verified backup. Two-device offline races, duplicate, delete, revoke, cursor, 429/5xx, quota, network interruption, new device recovery tests. No auto upgrade/billable overages; optional providers after consent.

---

# PART 6 — LOW-END ANDROID PERFORMANCE: NON-NEGOTIABLE RELEASE GATE

Design for limited RAM, slower storage, old CPUs, unstable internet and older Android, not just a flagship emulator. No universal “lag-free all phones” promise. Use observable requirements and actual hardware test.

## 6.1 Startup, rendering and memory
- Android system splash and minimal boot: load presentation prefs, lock/profile selection, encrypted DB open after required unlock, essential scoped small queries, then render Home. Don't block on validating full backup, loading all data/font weights, network, QR/PDF, sync or remote config. Run startup migrations safely once with clear progress and rollback, never perform a large migration on main thread. Use lazy DI/feature initialization; release optimize R8/resource shrink and version-specific rules verified; benchmark release build not debug.
- Compose stability: immutable UI models, use stable keys and contentType for LazyColumn/LazyVerticalGrid, PagingSource/PagingData (first ~30–50 rows, tuned prefetch/max cache using measured data), stable item identity; avoid nested lazy measurements, large Column with full datasets, global state recomposing screens. Use remember for expensive stable computation, derivedStateOf only when inputs change frequently and measured benefit, defer reads to draw/layout only as appropriate; never do DB/calculation/formatting in Composable repeated body. Memoize formatting locale scope, avoid creating formatters per item per frame. No unnecessary equality/diff of entire history, no unbounded Flow emission.
- Keep list rows lightweight: no complex animated cards/gradient/blur, no bitmap backgrounds; vector icons compiled resources. Use thumbnails resized at decode dimensions, memory/disk cache bounded, EXIF rotation, limited parallel image loading, never decode full-size multi-MB photo in list. Strip location EXIF on derivative if appropriate, retain originals only necessary private docs. Background workers use chunked processing and return typed result; on low-memory trim caches. Use streaming report/import/backup, don't load full DB or 50k page bitmaps into RAM. Large Quran text pack optional lazy/incremental read; no startup memory load.
- Countdown/time changes isolated from Home entire state; visible only, tick per minute except explicit TV seconds, pause offscreen. WorkManager for deferrable reminder/backup and optional sync, bounded tasks, backoff; no persistent polling, unnecessary exact alarms or foreground service, no battery-hungry background update. Offline database operations do not depend on connectivity probe.
- Press feedback immediately; debounce search (~200–300ms) outside main, cancel stale query with flatMapLatest or equivalent; collect lifecycle. Prevent repeated click/double posting via disabled UI and DB idempotency; avoid holding global DB lock during I/O, images/PDF. Handle process death/relaunch/disk full with durable status, no false saved indication, no spinning forever. Network timeout/status if enabled.

## 6.2 Performance engineering tools / budgets
Implement Macrobenchmark and app-specific Baseline Profile for start→unlock→Home, first add flow, ledger scroll/search, contribution and receipt preview. Profile release on actual low-tier hardware and representative mid-tier/modern phones; R8 and profile tested, no fabricated timings. Developer profiling tools: Android Studio CPU/memory profiler, Perfetto/System Trace, JankStats or supported frame metrics, StrictMode debug (no disk/network main), Room query plan, Android Vitals and pre-launch report after release test. Use baseline first then compare after optimizations, rather than arbitrary dependency removal. Include measurement method and percentile (cold vs warm, data size, CPU/RAM/OS, release build, storage state).

Suggested internal budgets (goals not measured facts; calibrate on chosen baseline low-end device):
| Path / metric | Target & evaluation |
|---|---|
| Locked app cold start to usable lock/setup | median <=2s and p95 <=3s excluding deliberate user authentication/migration; measure actual |
| Warm start/return | p95 <=1s if no heavy recovery |
| Home after successful unlock (50k ledger lines) | first usable ~<=1s; optional summaries progressively load; no full table fetch |
| Tap feedback | next available frame; no long blocking; route transition typically 120–180ms |
| Simple save | aim p95 <=500ms durable local commit on target hardware, otherwise honest progress/retry; never compromise integrity to meet budget |
| Ledger search/filter | first visible result p95 <=500ms for 50k lines on baseline device; debounce and index |
| Scrolling | 60Hz aim 16.7ms frame budget; track P95 frames/jank, target <5% janky frames in tested core journeys; high-refresh adaptive, no claimed universal fps |
| Memory | aim typical PSS <=180–220MB on 2–3GB device during core route; profile and adjust; no unbounded leaks, OOM, excessive retained bitmaps |
| Install/download | keep lean; target initial compressed base ~<=30MB for core where practical; verify AAB per-device size, optional Quran/huge packs separate; do not sacrifice necessary localization/security |
| Export 1k rows/PDF | progress and cancellation, no ANR/UI stall; report time/memory and actual output size; use pagination |
| Reliability | zero observed crash/ANR/data loss in predefined test runs; Android Vitals tracked after closed test, not a guarantee of zero production incidents |
Use 30 repetitions for representative startup/benchmarks where feasible (document if fewer), long scroll, repeat 100 saves/double taps, lifecycle/process-death stress, one-hour realistic workflow sessions, low storage and airplane mode. Test small empty/fresh account, 301 journals (historical bug), 1k, 50k+ lines with multiple funds/people and date range. Synthetic records only in isolated tests. Fix regressions before release; if budget unmet, report measured shortfall, investigate bottleneck, retest. Avoid lying about testing tools not available in AI Studio—export to Android Studio/Gradle and real device.

## 6.3 Localization and calendar
100% user strings/reports/errors/notifications resource-based, bn-BD, en, ar including RTL, device locale suggestion + manual override persists, no mandatory GPS. Actual Bengali data fields Bangla script and English fields English as applicable, do not show English address in BN UI if BN value exists; don't force multi-entry where unnecessary, fallback explicitly. Unicode normalization safely for search, canonical numeric database, Bangla digit typing accepted, date/currency localized. No hardcoded BDT denominations when non-BDT. Arabic type and mirrored layout tested. Dates stored LocalDate or UTC timestamp + mosque zone; Gregorian and verified revised Bangladesh Bangla calendar conversion only after reference validation; Hijri clearly estimated/approved observed adjustment, tested boundaries. Islamic content source and license; date correctness prioritized over feature claims.

---

# PART 7 — BUILD SEQUENCE, RELEASE AND TEST ACCEPTANCE

## 7.1 Execute vertically, preserve working state
Make each phase independently buildable and functional. No “full application completed” if features are only stubs. Start with core operational release; add remaining modules before claiming complete scope.
1. **Foundation:** inspect existing repo/AGENTS/instructions, document current commit+legacy mapping, architecture/ERD, permission matrix, design tokens, nav graph, source policy packs. Native scaffold, Gradle build early, Compose local auth/setup/security/Room, localization, real empty state, App UI shell and unit test baseline. No public cloud dependency.
2. **Financial vertical slice:** local setup/COA/funds + person + donation/receipt + expense/approval/post/reversal + cashbox + contributions/allocations + SQL dashboard/ledger/report. Actual PDF/CSV, reconciliation, budget/period close; backup and restore proven; test financial correctness and P0 audit defects. Release core only once functional.
3. **Administration/worship:** committee terms/meeting/approval/handover, staff duty/leave/payroll atomic, prayer/jamaat approval/notice and role-specific home, offline approved digital display, reports; no fake templates. Validate local mosque manager workflow.
4. **Optional operations:** waqf/property/rent, inventory/assets/library/maintenance, project/procurement; real cross-links and privacy.
5. **Optional services:** welfare/zakat cases, maktab (adult interface), janazah/cemetery, communication via chooser, verified reading pack only if licensed; privacy and enabled modules.
6. **Hardening:** measure low-end performance, all roles/permission/backup/migrations, reports/font, accessibility, real device and closed test. Complete all advertised enabled capabilities. Polish native motion/navigation using screen-level acceptance criteria. Update localization/source packs and check current policies.
7. **Later optional:** verified interoperable sync/self-host/public portal and real provider integrations with explicit approval, backend tests, consent and pricing/quotas verification. No unsupported feature tiles or forced connectivity; core remains local.

## 7.2 Mandatory acceptance test suite
Unit tests (JUnit/kotlin.test) for pure domain algorithms; Room instrumented migration/FK/unique and atomic transaction tests; ViewModel/repository coroutine tests; Compose UI semantics/navigation and accessibility, macrobenchmark release, physical device usability. CI actual Gradle commands with wrapper version and environment (e.g. test, lint, assembleDebug, bundleRelease where possible, connectedAndroidTest and benchmark on devices). Use synthetic fixtures only in test code; never seed demo in release. Test result must be observed, no made-up logs.
- Finance: zero/negative/overflow, Bangla input, wrong currency, unbalanced, inactive account/fund and unauthorized restriction, period overlap/closed, cross-mosque, duplicate operation same/different hash, rapid double tap, approval different actor or explicit solo mode, stale version, rejection and no paid status, reversal original+opposite net, historical receipts unique, 301/50k reports full SQL, transfer not income, opening not income, accrued expense payout not twice, discrepancy/reconcile, budget compare and period reopen. Property-based test generated balanced journal/reversal and totals.
- Contribution: recurring obligation idempotent, partial/multi-month/advance, waiver, one-off donation excluded, over-allocation blocked, edited effective plan historical preserved, reverse receipt allocation and dues reconcile. Cashbox count denominations/currency and double checker, duplicate session, count vs posted. Payroll: pending and approved not paid; partial payout/reversal, missing mapping, duplicate pay run, atomicity failure simulation, confidentiality.
- Committee: term overlap controlled, role distinct from designation, former user revoked, minutes revision, handover with verified backup and no credential disclosure. Staff: duty/leave conflict, role/privacy, no religious scoring. Welfare and maktab: only assigned case/class, unauthorized query/export denied, anonymous donation privacy, no minors in public dataset, no negative/duplicate distribution or fee, attendance missing vs absent. Property/asset/loan/procurement/project: unique, stock count, return, partial GRN and payment, deposit liability, budget actual. Funeral: approval and expire, redacted contact.
- Prayer: Bangladesh different locations, manual approved vs calculated distinction, no coords, midnight/tomorrow Fajr, same mosque instant across device time zones, Asr config, DST/high-latitude fallback explained, multiple Jumu'ah/exceptions, Ramadan observed Hijri adjustment, missing approval no fabricated count, timer lifecycle, notification disabled/no permission, no fake full Quran.
- UX: first run/lock/recovery, local guest public packet not data leak, apply roles, center + opens actual editor, back/IME/rotate/draft restore, large font 200%/TalkBack, 320–840dp/RTL/bn-en-ar/dark, empty/loading/zero/offline/permission/storage errors, tap all enabled CTA routes, real output open PDF exact A4 long Bangla/Arabic, CSV formula injection and privacy.
- Security: app fresh start/restore cannot auto admin, deactivated user denied via direct call/deep route, cross-tenant IDs, role changes clear cache, log/screenshot/notification leakage, temp file/URI access, brute attempts, secret scan/license/SDK review, correct backup auth and key invalidation, malformed file/oversized/zip, no hidden internet. Encryption claim verified against actual storage. Test migration from authorized legacy schema and rollback; check real counts/totals not only import success.
- Reliability/performance: airplane mode full core, force stop/reboot and process death during write/export, interrupted transaction no partial, disk full/permissions revoked, 50k list/filter, PDF memory, ANR/jank benchmarks on actual low-end and moderate hardware, R8 release. Optional sync two devices and quota tests in §5.9. Accessibility test no clipping or invisible actions. Do not claim all phones work without coverage.

## 7.3 Play Store readiness
AI Studio Android can generate and preview Native Kotlin/Compose, browser emulator, install/test workflow, internal testing support; actual release AAB and signing and production review require verified owner/toolchain/Play Console. If unavailable export project to Android Studio/Gradle/GitHub; no fake APK/AAB. Gradle wrapper, pinned dependency versions, proper package/versionCode/versionName (owner-selected semver), debug/release manifest, signing secrets outside repo, build reproducible, protect key. Android App Bundle and applicable target SDK verified at submission, 64-bit/native dependency compatibility, permission review, icon/screenshot real UI, prelaunch tests.

- Public active app-specific Privacy Policy link inside app and listing; accurate Data safety incl SDKs and optional network, no claim “no data collected/shared” if not true. Actual audience declared, content rating, ads/financial features declarations accurately evaluated (mosque accounting records funds but does not process transactions in core), no restricted permissions, government/religious affiliation clarity. For runtime generative AI later, Google Play AI content policy/safety/reporting if applicable. No real user data in screenshots. No copyrighted template/media/fonts without license. No unsolicited messages, account deletion requirements if cloud account implementation added as applicable.
- New personal developer accounts created after Nov 13 2023 require closed test with >=12 testers continuously opted in >=14 days before apply for production access; actual review can take seven days or longer. Do not promise fast approval. Official Play account costs may apply; no mandatory store/hosting fee for using signed permitted standalone local distribution. Do not direct users to unsafe sideload behavior; explain verified signature/source if distribution outside Play is chosen.
- Deliver owner review checklist, privacy draft tailored to *actual* data flow, permissions and Data Safety matrix, store title/description truthful and screenshots actual, version/changelog, supported OS/device limitations, backup/recovery quick guide in Bangla, test plan and recent results. No publish automatically. 
- Core release blocker: auth/RBAC bypass, unbalanced/duplicate/undurable record, hidden sensitive export, false backups or ledger totals, failed migrations/restore, fabricated prayer status, advertised dead feature, crash/ANR in tested core flow, inaccessible critical action. Critical security and accounting correctness before decorative polish. Performance miss is documented and corrected where possible; no invented test evidence.

## 7.4 Output contract for Google AI Studio
Deliver actual source tree, not only advice or UI preview. Include:
- README.md: Bangla/English setup, supported modes, run/build/export/restore, limitations.
- ARCHITECTURE.md, ERD/data dictionary, native migration and legacy interchange spec, design tokens/screen route inventory, use cases and permission matrix; actual feature → source → tests → status; no mock production data.
- SECURITY-PRIVACY.md + threat model, data map/permissions/retention, license notices, verified backup recovery guide; migration/contribution/payroll/reconciliation tests.
- TEST-PLAN.md, test evidence/build commands and observed output, BENCHMARKS.md device/OS/dataset/samples/jank/startup/memory/download size, RELEASE-CHECKLIST.md, CHANGELOG. List failing/untested/blocked tooling and next step. Do not fake code execution or files, approval, encryption, or performance.
- Every enabled screen/function has test cases and real implementation. Optional future feature absent from release UI unless production ready. Ensure native components accessible and correct actual user workflow. No separate fake design-only route. If tool environment cannot support required capability, make safe verified partial implementation, clearly mark incomplete and export to Android Studio; never substitute a simulated success.

---

# PART 8 — FOLLOW-UP PROMPTS (PASTE ONE AT A TIME AFTER MAIN BUILD)

**1. Android architecture and audit:** “Inspect existing project and current commit, not only screen preview. Ensure true native Kotlin + Jetpack Compose, Room SQLite, strict relational FK/index and migrations, real app identity/Gradle. Preserve legacy web branch and existing data; implement staging/verified interchange instead of destructive rewrite. Map M01–M22 historical problems to native fixes/tests. Run build/tests, report observed results, fix P0.”

**2. Human designer pass:** “Act as an experienced Bangladeshi mosque product designer. Walk through each role's real tasks and all navigation. Implement Quiet Sanctuary tokens, simple Bangla language, real data and permissions. Remove default AI slop, repeated cards, redundant text/headings, generic gradients, duplicate paths, tiny labels and bad back behavior. Ensure 48dp touch, 200% font scale/RTL/light-dark/mobile/tablet, one-handed entry, actual feedback/error recovery. Do not break existing domain logic. Show actual preview/QA evidence for every screen.”

**3. Domain correctness pass:** “Exercise real donation, contribution, count, approval, receipt, reversal, staff payroll and reports from UI to DAO. Check financial invariants, idempotency, fund restrictions, allocation, pending vs posted, exact balances, no hidden fallback. Check 50k rows, migrations/restoration, permission scoping, prayer timezone and tomorrow, real PDF Bangla shaping. Test unit/instrumentation cases, fix failures, report uncovered cases. No new modules until core correct.”

**4. Low-end performance pass:** “Use release R8, app-specific Baseline Profiles and Macrobenchmark as available on actual low-end/mid-range hardware. Measure cold/warm startup, DB unlock, save, ledger scroll/filter, jank/memory, export; StrictMode and query plan. Fix main-thread operations, eager initialization, unstable recompositions, huge images, unbounded caches, repeated queries. No disabling durability/validation/encryption for speed. Record real measurement environment, before/after and unresolved budget misses.”

**5. Release/security pass:** “Act as independent QA/security team. Verify every enabled route and CTA, role authorization, lock/restore, sensitive storage, backup independent recovery, malformed input, lifecycle, permission denial, offline, localization, reports, and AAB signing/build. Review latest official Google Play policies and exact Data Safety/permissions, license, target SDK, test track. Remove unfinished/pretend features, fix P0/P1 and prepare honest owner-review release checklist. Do not publish, fabricate logs, or claim approval.”

---

# PART 9 — RESEARCH REFERENCES AND DECISIONS (checked 31 Dec 2026)

## Bangladesh context, policy, competition
- Ministry of Religious Affairs official policies/guidelines index: https://mora.gov.bd/pages/static-pages/694032e935ce18e1c0564327 — mosque policy 2025, model mosque policy 2026, personnel honorarium/welfare policy; validate applicability/amendments with local authority.
- Official gazette dated Jan 19 2026, mosque management policy: https://www.dpp.gov.bd/upload_file/gazettes/59852_81782.pdf — different management types, committee and staff roles, administration, contributions/records. OCR may be imperfect; review actual official PDF and applicable Waqf deed/current rules before encoding specific requirements, not legal advice.
- Model mosque policy published by Islamic Foundation: https://objectstorage.ap-dcc-gazipur-1.oraclecloud15.com/n/axvjbnqprylg/b/V2Ministry/o/office-islamicfoundation/2026/11/7634466d-ddff-4820-9be0-605f5a26b28a.pdf — separate model-mosque scope; not general default.
- Bangladesh phone-led ICT access (BBS/BTRC reported by BSS): https://www.bssnews.net/special-stories/435476 ; digital literacy/affordability/Bangla barriers (ADB report coverage): https://www.tbsnews.net/tech/bangladesh-lags-behind-south-asia-digital-progress-skills-affordability-major-barriers-adb
- Competing product listings (claims by developers, illustrative not exhaustive): Mosjid Admin https://play.google.com/store/apps/details?id=com.muzahidul190.mosjid.admin ; Mosjid Manager https://play.google.com/store/apps/details?id=com.angur.mosjid ; MasjidHisaab https://play.google.com/store/apps/details?id=com.masjidhisaab.app ; Masjid Platform https://play.google.com/store/apps/details?id=com.twelvemonday.masjidplatform ; Ahsan https://play.google.com/store/apps/details?id=com.mouliqe.ahsan . These show existing competition; actual adoption/usability/gap needs interviews and review testing. Do not clone interfaces or assets.
- Existing Mihrab: https://github.com/AhammadAnsar/Mihrab ; previous saved engineering prompt and technical audit (historical source audit e50f379c5b1a723d572bbe3e8e2af3d6c18e89c0); sampled current package.json blob 759eb0506da31f45a307fef719e13beb05c3f99e, src/db/schema.ts b2bf8aec7d442f245346699861de8fc653b18d7c, src/App.tsx 0e4e115cca9af4d64f50637f7f3ffb782e6bfdde. Existing main not changed. README fetch did not resolve. No new full repository build/audit or real-device test in this planning task.

## Android and Play implementation references
- AI Studio Build native Android: https://ai.google.dev/gemini-api/docs/aistudio-build-mode
- Offline-first architecture: https://developer.android.com/topic/architecture/data-layer/offline-first ; Room: https://developer.android.com/training/data-storage/room
- Compose performance: https://developer.android.com/develop/ui/compose/performance ; Baseline profiles: https://developer.android.com/topic/performance/baselineprofiles/create-baselineprofile ; Macrobenchmark: https://developer.android.com/topic/performance/benchmarking/macrobenchmark-overview
- Accessibility: https://developer.android.com/guide/topics/ui/accessibility/apps ; Photo Picker: https://developer.android.com/training/data-storage/shared/photo-picker
- Play target API: https://developer.android.com/google/play/requirements/target-sdk ; app quality: https://support.google.com/googleplay/android-developer/answer/13965279 ; prepare review: https://support.google.com/googleplay/android-developer/answer/9859455 ; Data safety: https://support.google.com/googleplay/android-developer/answer/10787469 ; testing requirements: https://support.google.com/googleplay/android-developer/answer/14151465 ; publishing: https://support.google.com/googleplay/android-developer/answer/9859751 ; financial features: https://support.google.com/googleplay/android-developer/answer/9876821 ; AI content: https://support.google.com/googleplay/android-developer/answer/13985936
- Prayer source/method/library, official local date/holiday data, Quran/translation licenses and any government form templates MUST be verified independently before inclusion; no particular dataset/library assumed verified here.

## Decisions & limits
Proposed Quiet Sanctuary palette/navigation, minSdk, package identity, schema, security architecture, phase order and performance budgets are design proposals, not implemented or user-tested. Prior audit used as reference; sampled code confirms some relevant legacy conditions but not a complete fresh code audit. No actual Android code generated/build/benchmarks, no tester interviews, no legal/accounting/Sharia certification, no store approval. Every claimed feature/result must be demonstrated by implementation and real tests. Re-review current official guidance and local authority/accountant/imam before rollout. No guarantee to support all hardware, permanently free providers, or zero crashes. The full product can be built and tested incrementally without shipping placeholder modules.
