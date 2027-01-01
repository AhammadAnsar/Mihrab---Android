# MIHRAB — SANCTUARY UI 3.0
## Native Android Module-by-Module UI/UX Redesign & Implementation Master Prompt

**Primary target:** Mihrab Native Android (Kotlin, Jetpack Compose, Material 3, Room SQLite, DataStore)  
**Repository:** https://github.com/AhammadAnsar/Mihrab---Android  
**Audited reference:** c6024bd5224393d9d06808024445e017971483da (main, 31 December 2026, latest checked)  
**Secondary project:** https://github.com/AhammadAnsar/Mihrab (React/PWA, e50f379c5b1a723d572bbe3e8e2af3d6c18e89c0)  
**Prepared:** 1 January 2027, Bangladesh.

Give this entire file to the coding agent along with the user's ten reference screenshots if available. Implement the native app, not a mockup, website, WebView or cosmetic theme change. Individual module prompts below share the common design and engineering contract. Do not copy other apps' layouts or branding: use the references only as high-level interaction research.

---

# PART A — Mandatory design and engineering contract

## 1. Mission
Act as a senior native Android engineer, product designer, human-factors and accessibility specialist, Bengali localization expert, mosque-operations consultant and financial workflow designer.

Create Mihrab Sanctuary — an original premium, serene, contemporary Islamic application for real Bangladeshi mosque administrators, treasurers, committee members, imams, muazzins, collectors and staff, including elderly users and people with limited digital literacy.

Priorities: extremely clear daily work; evidence-based financial accuracy; comfortable native interaction; original Islamic identity; genuine offline functionality; low-end Android performance. Users should enjoy returning because the app is genuinely useful, comfortable and reliable, not because of addictive patterns.

The previous theme refresh is insufficient. Redesign the actual information hierarchy, component composition, interaction sequences, and navigation in every existing screen and nested workflow. Never certify completion based only on a beautiful dashboard.

## 2. Repository audit and design gap

Audit the checked-out revision, run available baseline tests, and inspect the live app on an emulator/device if available. The following source paths are relative to app/src/main/java/com/example in the audited Native commit.

| Existing source | UX remediation priority |
|---|---|
| MihrabRootApp.kt | Existing Today/Accounts-or-Schedule/Add/Members/More architecture is sound. OverlayRoute is a single remember state; use robust saveable route stack, parent restoration, permissions and back handling. |
| feature/home/HomeScreen.kt | Separate SanctuaryCard identity, prayer, finance, tasks and ledger; too much repeated card composition. Redesign clear first viewport. Dues count from obligations needs exact distinct-person/period semantics and exact deep-link. |
| feature/accounts/AccountsScreen.kt | Five horizontally scrollable tabs, complex detail dialog. Accessible grouping, compact filters, full detail/editor, role and module gating. |
| feature/accounts/AddEntryScreens.kt | Long form of account, counter-account, method, fund, memo, date and reference; purpose-first entry, hide technical accounting where safe; review and stable operation ID must stay. |
| feature/people/PeopleScreen.kt | List shows raw rolesCsv and nameBn irrespective of language; localize. Detail/long editor AlertDialogs, remember-only search/filter. Convert to focused routes and preserve context. |
| feature/governance/GovernanceAndStaffScreens.kt | Committee/staff/payroll long AlertDialogs and competing small action buttons. Create readable full-screen editors and lifecycle-based tasks. |
| feature/operations/AssetsAndWelfareScreens.kt | Long asset and welfare forms in dialogs. Use category-specific editors, privacy-first case handling. |
| feature/worship/WorshipAndDisplayScreens.kt | Top bar plus repeated inner title/TV action. One header, one action, real approved schedule. |
| feature/worship/DisplayStudioScreen.kt | Three real display templates and secure board. Refine preview/settings and preserve Studio on exit. |
| feature/reports/ReportStudioScreen.kt | Period selection, many radio controls, live preview. Make report itself primary; accessible type/period selector and real PDF/CSV. |
| feature/settings/MoreAndSettingsScreens.kt | Long descriptions, settings mixed with modules. Functional grouped list, clear account/backup states. |
| feature/onboarding/SetupAndLockScreens.kt | Existing five-step setup and lock; simplify copy, keyboard and field layout, preserve auth/recovery. |
| core/designsystem/MihrabPrimitives.kt, MihrabMotion.kt, MihrabStrings.kt, MihrabOutlinedIcons.kt, MihrabFilledIcons.kt, MosqueLogoAvatar.kt; ui/theme/* | Extend single design system, not another competing UI layer. SanctuaryCard is a selective primitive, not wrapper for every row. tr/trStatic may fall back from Arabic to English; complete actual translations and semantic labels. |
| feature/MihrabViewModel.kt, core/domain/*, core/database/*, core/security/*, core/reporting/* | Preserve existing data and real services; route every UI action through authorized, validated operations. |

Latest referenced Native CI run reported success (https://github.com/AhammadAnsar/Mihrab---Android/actions/runs/53000581635); do not mistake this for actual device usability validation. Native currently has 9 ModuleKey flags and 11 MoreDestination entries, plus root tabs and editor overlays. Confirm all current routes from source, including any newer additions. Create route + screen + state + action + permission + real domain operation coverage matrix. Every existing tested workflow must remain reachable. Follow AGENTS.md if present.

## 3. Reference screenshot analysis
- Dark reference: use the idea of an actionable, personalized task inbox with pending work and quick task initiation. Do not copy its giant greeting, sci-fi font, excessive blank gaps, dark card pile, bright outlined icon badges or mixed-language copy.
- Light mosque-accounting reference: use simple recognizable categories, approachable Bengali interface, useful mosque identity, member lookup, outstanding payment display, period reporting and grouped settings. Replace its emoji, thick shadows, repetitive stripes on rows, floating language/chat controls, oversaturated warnings, foreign-currency/demo assumptions and competing headers.
- Do not reproduce exact screenshot layout, typography, icons, text, branding, sample records, logos or competitor assets. Build original Mihrab compositions.

## 4. Signature visual system — Islamic architectural minimalism
Internal design name: **Mihrab Sanctuary 3.0 — Amanah by Design**. Do not show tagline or decorative version badges on every screen.

Set coordinated semantic design tokens in existing Color.kt, Theme.kt, Type.kt and design-system primitives. Keep user/system light/dark preference; default presentation direction is light warm limestone. Dark is botanical charcoal, not pure black. Avoid wallpaper dynamic-color overriding brand.

| Semantic token | Light | Dark |
|---|---|---|
| Canvas | #F6F4EE | #101916 |
| Surface | #FFFFFF | #182722 |
| Input/tonal surface | #F1F4EE | #21332C |
| Primary | #103B35 | #8FD5BB |
| On primary | #FFFFFF | #102A23 |
| Text | #182725 | #EBF2EC |
| Muted text | #53645B | #A7B9AF |
| Hairline | #E1E7DF | #31473D |
| Champagne brass | #BFA16A | #D7BA7E |
| Brass-readable text | #785A2C | #D7BA7E |
| Positive | #176D58 | #8FD5BB |
| Attention | #8A5B22 | #F0C682 |
| Critical | #A64E3C | #FFB4A5 |

Neutral surfaces dominate; restrained emerald and minimal architectural brass. Financial values always have semantic color plus clear labels. Red for true critical/error/reversal/rejection, amber/neutral for pending/dues without stigma. Gold is not low-contrast text on ivory. Check actual accessibility contrast.

Use original pointed mihrab arch geometry in icon/splash, one signature prayer hero and TV where appropriate. Thin outline, subtle architectural rhythm, no repeated crescent/moon/mosque symbols, no copied illustrations. Real mosque photo only when user selects it; optimized local storage, tasteful crop, own arch fallback. No ornamental photos behind numbers or in ledger/forms.

**Typography:** retain locally bundled Noto Serif Bengali as primary Bangla (headings, forms, body, actions, reports); Plus Jakarta Sans for EN; Noto Naskh Arabic for AR; Noto Sans Bengali for dense LED/utility where needed. Verify actual font weights and licenses. Bangla matra and juktakkhor must never clip. Use tabular numerals where supported. Target 22–24sp screen title, 17–19sp section, 15–17sp body, 13–14sp metadata, 30–36sp key balances/prayer time, 20–24sp secondary value, 15–16sp button, 12–13sp short nav. Bangla line height ~1.45–1.55. Easy Mode and system font scale reflow, not clip. No futuristic novelty typefaces, tiny gray text or random weights.

**Language:** complete Bangla/English/Arabic RTL, including error/success labels, enums, role/status labels, accessibility/PDF. Use actual localized persisted name values; do not invent translations. Follow user's Bengali digit preference; preserve phone/account IDs. BDT/৳ from actual configured currency, no Rs/JazzCash/Easypaisa unless real supported configuration. Current Native supports CASH/BANK/BKASH/NAGAD/ROCKET; do not represent online gateway, cheque or remote service unless actual code supports it.

**Layout anatomy:**
- 4dp baseline; 4/8/12/16/20/24/32dp spacing. Normal mobile horizontal 16dp. Compact 12–16dp panel spacing, 20–24 between sections. Adapt by width/font scale. Avoid empty giant gaps.
- Top app bar 56–64dp visual height plus proper system inset. Root: one meaningful title/action; sub-screen: back, title and one trailing action/overflow. No duplicate title inside body. Home identity belongs in content. Full long name available in profile.
- Bottom nav with safe-area/gesture insets, 24dp consistent vector icon family, short labels, active emerald tonal indicator. Central Add is action, not destination. No floating chat/language icons obscuring rows.
- Buttons: minimum 48dp actionable hit targets; 50–56dp primary button on editors, one solid primary per state, secondary tonal/outline, tertiary text action. Sticky above IME/system insets. Explicit destructive confirmation.
- Regular list: flat grouped rows with hairline dividers, typically 64–76dp when needed, adaptive height, leading icon/avatar only meaningful, label/meta left or logical start, amount/status/chevron end. Radius 12dp inputs, 14–16dp grouped panels, 18–20dp signature hero. No nesting, blanket shadows, every-row card or pills everywhere.
- Forms: visible labels, correct keyboard and input format, inline localized validation, searchable pickers, essential first, optional collapsed; review financial effects before save. No placeholder-only labels. Full-screen for long editors instead of cramped dialog.
- State: actual loading/empty/no results/permission/error/success/unsaved differentiated, one relevant next action. No fake progress, decorative badge or generic explanation. Never show no data as zero; real zero is acceptable.

**Motion:** existing MihrabMotion extended, subtle 120–160ms press/selection, 180–240ms sheet/nav, 300–380ms notice fade where appropriate. Respect animator scale/reduced motion, skip all forced delay/looping unnecessary decoration. Keep clocks isolated, no global recomposition every second. Meaningful optional haptic respecting system settings. Never animate money into false values or claim saved before durable result.

**Accessibility:** 48dp target, TalkBack focus/order and semantic headings, proper actionable icon descriptions, decorative icons silent, contrast/meaningful text independent of color, logical start/end RTL. Font scale 1.0/1.3/1.5/2.0; Easy Mode increases sizes/spacing and collapses optional fields using same data/routes. Keyboard never hides CTA. Safe insets, predictive/regular back, rotation, process death. Do not force tiny fixed layouts.

## 5. Navigation and psychology contract
Root phone with authorized finance access: **হোম | হিসাব | + যোগ | সদস্য | আরও**. Existing Today becomes Home, not duplicate destination. Worship actors may have Schedule instead of Accounts. Show only permitted and enabled tabs, no inaccessible data at direct routes. Tablet uses existing/adaptive rail and optional list/detail, not stretched mobile cards. Preserve one canonical destination stack; save state for root tab, filters, scroll, selected entity and draft as secure and appropriate. Clear incompatible state on logout/role/mosque change. No raw passwords in serialized state. Back returns to true parent, prompts discard only for dirty form, TV secure exit returns Studio where authorized.

Central Add opens existing canonical editors based on real Permission and ModuleKey: অনুদান/সাধারণ আয়, ব্যয়, মাসিক চাঁদা, জুমা/দানবাক্স, হিসাব স্থানান্তর; Add person if authorized via same directory editor. One workflow, one service. Task shortcuts may open the exact same route prefiltered; never separate competing screens for same job.

Home actionable inbox from real records only (pending approvals, relevant unpaid obligations, independent backup overdue/status, and other actually supported tasks). Show at most 2–3 rows then সব কাজ. Unique count semantics, actor-specific links to exact record/filter, no disabled module or fake task. Clear "আজ নতুন করণীয় নেই" when true. No compulsive notification design, religious gamification, leaderboards or public shame.

Role-based experience: president/secretary = approvals, governance, authorized summary; treasurer = cash/funds/receipts/contributions/reconciliation; imam = schedule/notices and authorized tasks; collector = donation/cashbox when allowed; welfare staff = private cases; viewer = read-only permitted. Enforce real role scopes in routes AND services, no merely hiding buttons. User sees only relevant tasks. Contextual shortcuts may reference one canonical destination.

---

# PART B — Individual screen & module implementation prompts

## 01 — Splash, first-run setup, onboarding, recovery
**Source:** MainActivity, SetupAndLockScreens.kt, AuthAndSetupService, launcher assets.
- Android platform splash with original arch mark and light/dark brand color; immediately continue when repository bootstrap succeeds, no artificial timer. Real error + retry when boot fails. Adaptive monochrome icon safe zone.
- First-run landing: one brand identity, short useful purpose; নতুন মসজিদ সেটআপ and ব্যাকআপ থেকে ফিরিয়ে আনুন using supported restore path. Language selection clear.
- Preserve five-step setup unless verified actual fields can safely consolidate: পরিচিতি → অবস্থান → প্রশাসক → হিসাব সেটিংস → পর্যালোচনা. One compact progress indicator e.g. ২/৫, one question block at a time, visible labels. Real profile/currency/timezone/fiscal defaults from settings; correct script. Real verified locality master if available; manual address when necessary. Optional opening balance/cash-bank, approval threshold and templates explained plainly, no sample data. Password visibility/error, no demo credential. Review actual values, confirm once. Previous/next keeps inputs; sticky action above keyboard. Setup and restore only finish on actual success, valid authentication afterwards. Test fresh offline install, back/rotate/retry, password, optional fields, opening entries, backup import.

## 02 — Unlock, identity and session
**Source:** LockScreen, SessionManager, RolePermissions.
Compact arch/avatar, actual mosque name, active user selector, password, primary প্রবেশ করুন; other user only if applicable. No default privileged user bypass, no exposed private data before valid authentication, no password logging. Preserve configured session/lock/inactivity policy. Profile shows actual active actor/role; lock is one canonical operation. Clear sensitive state on logout, role change or restore; Easy Mode and theme are preferences not security roles.

## 03 — Home / signature dashboard
**Source:** HomeScreen.kt, FinanceDashboardSnapshot, pendingApprovals, obligations, recentEntries, prayerSchedules.
A distinct original composition at 360–390dp (wireflow, not literal UI values):

    মিহরাব                                 [profile]
    [logo/photo] Mosque name + optional actual location
    Local date / verified Hijri date if available
    ╭─ Deep emerald quiet arch hero ─────────────╮
    │ পরবর্তী জামাত        [thin mihrab outline] │
    │ prayer name         exact approved time    │
    │ আজান ... • বাকি ...  [source]              │
    ╰───────────────────────────────────────────╯
    হাতে নগদ / appropriate cash-bank-wallet scope
    Large real balance           [period selector]
    আয় (actual)                 ব্যয় (actual)
    এখন যা করণীয়                         সব দেখুন
    [pending/actionable record]                >
    [pending/actionable record]                >
    সাম্প্রতিক লেনদেন                     সব দেখুন
    [date · purpose · real amount]
    হোম       হিসাব       +       সদস্য       আরও

Only hero and financial panel need distinct surfaces; identity/task/list areas predominantly flat grouped rows. First viewport should reveal identity, next prayer and financial summary or role priority, without fixed height clipping. Greeting optional once, short, localized, no huge welcome. Profile real data; optional user mosque photo via existing picker/mark fallback. Truthful local storage status separate from backup. No network-looking badge on offline-only app.

Prayer hero: correct mosque timezone, distinguish authorized/calculated; no time if unknown, authorized schedule setup action. Actual date incl Gregorian/Bangla/Hijri only where supported/verified. Do not invent calendar values. Finance: label as-of balance and period totals explicitly, cash/bank/mobile shown correctly, restricted funds not free spending money; posted aggregates only, no double-count donation/transfer. Period affects defined metrics, not silently all funds. Task inbox: up to 3 rows with actual count, distinct overdue persons vs obligation rows verified, deep-link exact selected month/dues, approved queue, backup. Offsets selection correct. Recent transactions lazy rows with clear status/amount; view all opens ledger filter. Non-finance actors see prayer/notices/tasks instead. No multiple duplicate Add controls or charts without data.

## 04 — Global Add + donation/ordinary income/expense/transfer
**Source:** GlobalAddBottomSheet, TransactionEditorScreen, MihrabViewModel.recordTransaction, AccountingService.
Sheet "কী যোগ করবেন?" with consistent outline icons and short labels, only actual permitted action list. Grid if fully readable, accessible list at large font. Tap opens canonical full-screen native editor.

Editor top bar transaction intent. Amount first with real currency and numeric IME, then payment (নগদ টাকা, ব্যাংক, বিকাশ, নগদ ওয়ালেট, রকেট as supported); category/fund from active valid DB records, donor/person or explicit anonymous option, date default actual mosque-local, short note. Optional ref/details collapsed. Technical debit/credit/internal IDs hidden in authorized হিসাবের বিস্তারিত. Do not silently choose incorrect fallback. Use real mapping or request selection. Expense explains available permitted fund; transfer from/to real different account, not income. Searchable selectors, native date picker, clear labels.

Sticky যাচাই করুন → review receipt/voucher details, amount, fund/account/method, date/person, actual approval path → সংরক্ষণ or অনুমোদনের জন্য পাঠান according to domain. Stable operation ID/payload, duplicate tap guard, retain form on failure, failure reason understandable. After committed success show exact status and issued receipt/voucher number only if applicable; pending !== paid. Actual রসিদ দেখুন, শেষ করুন, optional আরেকটি যোগ করুন. One path, no fictitious receipt. From Home Add → select editor within 2 taps, required verification retained.

## 05 — Friday collection / donation box
**Source:** CashboxCounterScreen, recordCashbox, CashboxCollectionEntity.
Title দানবাক্স / জুমার সংগ্রহ, actual date/box/event. Currency-driven validated denomination rows: নোট/কয়েন | সংখ্যা | মোট, +/- plus direct numeric input, live accurate total (integer minor units), no excess decoration. Notes/coins subtotal if useful. Use exact operator credentials and checker requirements per actual policy; don't call two typed names cryptographic signatures or claim two authenticated signatures unless supported. CountedBy/checkedBy, discrepancy note, account/fund review. Atomic record + journal, no duplicate collection on retry. Existing real cashbox history or filtered ledger; return to actual record. Never make fake history cards.

## 06 — Accounts / ledger / transaction detail
**Source:** AccountsScreen.kt, LedgerTab, EntryDetailDialog, VM filters/pagination.
Root header হিসাব with period and one filter/search. Replace cramped five-tab experience by accessible primary groups e.g. লেনদেন, তহবিল, অনুমোদন; actual চাঁদা and মেলানো/রিপোর্ট through visible scoped entry points or accessible section menu. All five existing workflows retained, role/module filtered. On mobile avoid hidden truncated tabs; adapt to wide.
Ledger: search + active period and filter count, chronological date sections and flat rows (localized type, memo/person only if allowed, signed amount and relevant status). Filter sheet for real supported date/type/fund/payment/status options; apply/clear. SQL/paged query, stable keys, preserve filter/scroll. Empty vs no results vs failure.
EntryDetail as full screen or wide list-detail, not giant AlertDialog. Show amount, status/date/voucher, fund/account/method and appropriate memo/party; expandable journal lines only allowed, actual audit history and receipt. Status-specific edit returned draft, approve, return/reject, reverse, export according to business rules. Reverse reason and cross link, never edit/delete posted record. No untrue canceled/paid label. Same receipt path from all links.

## 07 — Approvals and task inbox
**Source:** ApprovalsTab, reviewEntry(version...), Home tasks.
Compact queue pending and resolved only if actual query available; row amount/type/fund/creator/date and status, sorted by clear policy. Detail shows exact record, evidence/reference, requester, relevant permitted fund, actual impact. Primary approve with review, secondary return with reason; reject if supported; no default approval. Domain enforces policy on self approval and version staleness. Stale record refreshes; don't silently overwrite. Home counts update only from committed status and exact scoped records. Tap back preserves queue and item context.

## 08 — Funds, accounts, cash reconciliation and fiscal periods
**Source:** FundsTab, ReconcileAndReportsTab, createFund, reconcileCash, closeFiscalPeriod.
Fund landing one truthful overview then rows with fund name/purpose, balance, subtle restricted marker. Tap real fund detail: opening/receipts/expenses/current balance and actual scoped ledger, report via canonical Report Studio. Cash/bank/mobile asset balance vs restricted spending clear. Create fund via essential code/name/purpose/restriction with actual localized name and constraints; technical account catalog under finance settings.
Reconciliation: pick account/as-of → ledger balance vs physically counted amount → actual difference and note → explicit domain action with review, no hidden accounting adjustment. Fiscal periods sorted open/closed; close only authorized after real preconditions, confirm effect; no fake reopening. Existing accounting correctness retained. No duplicate report engine.

## 09 — Monthly contributions / dues
**Source:** ContributionsTab, ContributionCollectorScreen, generateMonthlyObligations/createContributionPlan/collectContribution/waiveObligation.
Title মাসিক চাঁদা; selected month, truthful required/collected/outstanding summary; historical arrears separately labeled. Actual unique person vs obligations counts, search and filters সব, বকেয়া, পরিশোধিত. Flat person row with name and real due amount/status, neutral amber, not red shame stripe. If obligations not generated, distinguish from fully paid; authorized actual generation idempotent.
Plan editor existing Person ID, fund, amount, effective/start date, notes; no rewriting past obligations. Tap member/count/collect opens canonical editor prefilled person and exact period. List months with actual required/paid/remaining; explicit allocation selection/valid default per policy, partial/multi-month as supported; payment amount/method/account/fund review. Advances, overpayment and waiver handled only by domain. Waiver requires reason and role, not payment. Unrelated donation never settles monthly dues. Success real receipt/status and updated due. No duplicate ledger posting or false counts.

## 10 — Members, donors and unified person profiles
**Source:** PeopleScreen.kt, PersonEntity, savePerson, getPersonObligations/getPersonEntries/archivePerson.
Header সদস্য ও ব্যক্তি, one add action when allowed; searchable by name/phone/area. Filter sheet or unclipped scope for সবাই, চাঁদা সদস্য, দাতা, কমিটি, জনবল, স্বেচ্ছাসেবক based on roles. Flat grouped rows, initial/photo if actual, correct name by locale and localized role labels. Contact only if authorized. No raw rolesCsv, no dummy avatars.
Full-screen person profile actual identity; sections পরিচিতি | চাঁদা | লেনদেন according to actor scope. Amounts/history accurate, contextual চাঁদা আদায় opens exact existing editor, one edit entry. Use OS dialer only on user action with valid number. Long editor full-screen for names/contact/area/role/notes; validate required script and warn possible duplicates without auto-merge. One relational person ID across donor/committee/staff roles. Archive per domain preserving history, never silently delete. Restore scroll/search/filter after back. No PII leak.

## 11 — Committee, term, office holders and meetings
**Source:** CommitteeScreen, createCommitteeTerm/addCommitteeMember/saveMeeting.
Landing current term/date/status and ordered real office holders, previous terms via selector; সভা ও সিদ্ধান্ত chronological list. Primary সভা যোগ করুন when term exists; if none create term. Other authorized create term/assign position in context/overflow rather than 3 cramped competing actions. Choose existing person ID and actual term, real position names/dates, no dummy schema.
Meeting editor full screen: actual meeting date/term/title/attendees fields/agenda/minutes/resolutions, review draft/approved where supported, retain dirty state. Detail readable long minutes, actual status. Never pretend voting/signatures/individual attendance/publication if unsupported. Share/print only if real gated implementation. Approval role and historical record preservation.

## 12 — Staff and payroll
**Source:** StaffPayrollScreen, addStaff/generateMonthlyPayroll/approvePayroll/payPayroll, payroll domain.
Title জনবল ও বেতন. Segments জনবল | মাসিক বেতন; month picker. Flat staff rows actual role/designation/status, profile/structure only permitted. Add from existing Person, designation BN/EN, base/allowance/join date. No public salaries.
Payroll summary real PENDING/APPROVED/PAID/REVERSED totals and counts; generate by month once, tap row for base/allowance/deduction/net and state. Separate approve review from pay editor; real source account/fund/method/date, single atomic actual journal-linked pay. Approved not paid, no fake receipt. Reversal consistent. Full-screen payroll editor, no oversize AlertDialog. Native reviewed UI does not expose dedicated HR attendance/leave workflows; avoid fake screen. If current repo adds them, date-first roster, status toggles with one save, leave request/review, actual permissions and payroll linkage only if implemented.

## 13 — Prayer times, notices, khutbah, event and janazah
**Source:** WorshipScheduleScreen, PrayerCode, savePrayerSchedule/saveNotice/updateNoticeStatus.
One header সময়সূচি; signature next jamaat band correct local timezone/date/source. Flat timetable নামাজ | আজান | জামাত; five daily rows + Jumu'ah as relevant, subtle next highlight. No default fabricated time; show নির্ধারিত নয় when missing. Authorized edit, native time picker or validated HH:mm manual; review source and approval, correct ranges/cross-midnight policy. Approved vs calculated explicit. Remove duplicate content title/TV action.
Notices section/tab with actual category/status/date; editor title/body/category/date/display opt-in, real draft → approval → display state as policy. Clear public/private distinction. Respect sensitive family information. Only supported announcements, no fake SMS/WhatsApp/email broadcast or live push. One TV route. Both board and timetable consume approved/configured source.

## 14 — Smart Mosque TV / LED Panel
**Source:** DisplayStudioScreen, MosqueDisplayBoardScreen, sanitized PublicDisplaySnapshot, DisplayTemplate.
Studio configuration vs board public read-only: top title টিভি ডিসপ্লে, aspect-correct live real-data preview; choose actual 3 templates with real render previews not static mock images. Simple clock, locale/digits, dark/light, rotation settings persisted from actual config. One save and actual fullscreen action. Preserve settings & parent route.
Board: landscape 720p/1080p/4K scalable, mosque name/date, large high contrast time and next approved jamaat, timetable and approved notice. No small finance cards, neon or rapidly scrolling text. SANCTUARY_BOARD = quiet architectural prayer hierarchy; CHRONICLE_LED = dominant clock and legible numbers; EVENT_FOCUS = approved event notice with compact timetable. Most important content legible from distance. Correct dates/timezone, no fictitious countdowns. Test portrait/landscape, missing timings, long notice.
Keep sanitized public snapshot (zero private finance/donor/welfare/staff). No casting claim unless actual supported. Keep-awake and secure exit, reduce burn-in via existing gentle shift, reduced motion. Authorized exit returns Studio when possible; otherwise lock. Lifecycle cleanup. Optional public financial aggregate not enabled until explicit secure policy exists.

## 15 — Waqf, mosque assets and library register
**Source:** AssetsWaqfScreen, AssetCategory, saveAsset.
Title ওয়াক্‌ফ ও সম্পদ, actual category picker (ওয়াক্‌ফ, ইনভেন্টরি, স্থাপনা, বই), search; count from DB not fabricated valuations. List flat rows name/type/quantity/location/condition. Tap detail code/location/ref/custodian/quantity/condition and actual fields. Editor category first then name/code and relevant schema-supported fields. Permission gated. No fake land deed, book loans, depreciation, repair, document upload or valuation workflow if unsupported. If future supported feature exists, use defined relational records/validation and same design.

## 16 — Welfare / zakat / fitra
**Source:** WelfareScreen, createWelfareCase/approveWelfare/disburseWelfare.
Privacy-first title কল্যাণ সহায়তা, actual queues আবেদন/অনুমোদন/বিতরণ and state counts. Minimal alias/case code, category/date, requested/approved/disbursed amounts; neutral status, no public shame, PII or ranking. Case full-screen essential alias/category/amount/optional fund/minimized note. Review request, eligible restricted fund, actual remaining. Approve amount, due payout editor from valid account/fund/date, review and commit; partial payout only if real model supports it, no fake allocation. Atomic ledger-linked distribution, reverse through correct domain. No recipient identity in public dashboard, TV, general reports. Never use automated AI eligibility decision.

## 17 — Report centre and PDF/CSV / receipts
**Source:** ReportStudioScreen, ReportService, ReportExporter, generateReceiptPdf.
Title রিপোর্ট; actual month default and period pill (this month, last month, year, custom). Type picker sheet for actual role-scoped summary, fund statement, trial balance, detailed statement/ledger, CSV. Selected scope visible; preview prominent before long settings. Real SQL values: প্রারম্ভিক স্থিতি → আয় → ব্যয় → সমাপনী স্থিতি, pending separately excluded where relevant; distinguish total funds from cash/bank, reconcile definitions. Fund list, balance check, optional meaningful chart only real data with units; deterministic short summary from actual facts if helpful. No fabricated numbers.
Sticky PDF তৈরি করুন and authorized CSV option. Use actual file generation/Android preview/share/save; completion only when valid file exists. Avoid leak of detailed records; permissions. A4 multipage print-friendly Noto Serif Bengali shaping, mosque/date/period/title, aligned editable data in source and readable emitted PDF, repeated headers, no cut rows, page numbers, appropriate signatory blanks (no fake signatures). A5 receipt/voucher with real unique number, status, amount, fund/payment/date and authorized role, actual reversal link. Print black-and-white usable. Test actual output in BN/EN/AR where supported, maintain CSV formula-neutralization. No foreign sample currency.

## 18 — More, profile, settings, modules and user management
**Source:** MoreScreen, SettingsAndUsersScreen, PreferencesRepository, updateMosqueSettings/updateMosqueLogoPath/toggleModule.
More root short title আরও, actual profile name/role and lock; grouped divider rows with concise useful names:
- পরিচালনা: কমিটি, জনবল ও বেতন, সম্পদ/ওয়াক্‌ফ, কল্যাণ.
- নামাজ ও ঘোষণা: সময়সূচি, নোটিশ, টিভি ডিসপ্লে.
- হিসাব ও ডাটা: রিপোর্ট, ব্যাকআপ, কার্যক্রমের ইতিহাস, reconciliation only as actual shortcut.
- সেটিংস: মসজিদ প্রোফাইল, ভাষা ও চেহারা, ব্যবহারকারী ও নিরাপত্তা, অ্যাপ তথ্য/সহায়তা.
Groups filtered by actual role/module; no giant redundant descriptions, floating external links, role-irrelevant rows.
Profile: mosque photo via existing Android Photo Picker with safe private app storage, actual Bangla/EN name/address/profile type and allowed contact. Read then edit, no raw technical IDs. Theme/digits/language/easy mode simple native selection; reflow immediately, preserve session/filter and RTL. Preview UI style labeled, not demo business data.
Module toggles: only supported ModuleKey flags, explain disable hides workflows not deletes data. Enforce route/action/dashboard plus domain permission. User list role/designation/status, readable role capability, password change/reveal, actual activation/deactivation and protection against unauthorized access. Never show hashes/passwords/log secrets. App info actual version and offline support guide, no unconfigured external communication.

## 19 — Backup, restore and audit/security
**Source:** BackupAndRestoreScreen, AuditLogScreen, BackupService, SAF.
Three honest states: সর্বশেষ স্থানীয় সংরক্ষণ; আলাদা ব্যাকআপ ফাইল; যাচাইকৃত পুনরুদ্ধার. Real timestamps and status with clear loss/uninstall impact, independent copy advice. No cloud claim. Primary create backup → secure passphrase entry/confirm per policy → OS destination picker → actual encrypted file verification/success. Cancel no success.
Restore: select → decrypt/verify → actual mosque/date/schema/count preview → explicit replacement warning & independent safe pre-restore copy where supported → confirmation → real restore + valid unlock. Wrong password, corrupt/mismatched file, insufficient storage/permission preserve original. No secrets/PII in logs. Distinguish fresh restore and existing overwrite. Audit: date group, localized action/actor/entity/status, query/paging/filter if supported; authorized read-only detail with link, no delete. No claim immutable unless actually ensured.

## 20 — Any extra existing modules and PWA parity
Native reference has nine modules, no dedicated Quran/Dua/Maktab/attendance/leave/budget screens in reviewed Native route inventory. Do not create unsupported buttons just because reference screens show them. Reaudit if newer commits add them. In the existing React PWA, HomeView, AccountsView, AddTransactionView, DirectoryView, HumanResourcesView, ModulesView, QuranView, DuaView, TvDisplayView, ProfileView, OnboardingWizard, LocationPicker, ReceiptModal, BackupRestoreModal, PWAInstall and ui.tsx/index.css/App.tsx are actual components. Apply same visual/interaction system in React/CSS if explicitly targeting PWA; do not combine database stacks or pretend PWA is Kotlin. Preserve current actual functionality. PWA's optional cloud sync must not be falsely treated as reliable; preserve local-first and disclose unverified capability.

For actual Quran/Dua screens use respectful, peaceful reading mode, real verified licensed texts/references, adjustable readable Arabic and translations, local bookmarks; clearly label incomplete offline packs, no AI-generated verses or claims. If newer Maktab, attendance/leave, procurement, budgets, library lending, asset repair or other modules exist, use actual distinct relational entity-specific workflow, list→detail→editor→review→status, real master data and permissions. No generic title/amount record masquerading as complete new module; if user explicitly requests feature additions design relational model, migrations, domain logic and tests first.

---

# PART C — Anti-AI-slop release requirements

## 26. Hard engineering and design rules
- No generic AI-generated SaaS UI, duplicate headings/actions/navigation, random gradients/neon/blur, decorative badges, emoji icons, repeated cards, excessive rounded shapes, stock Islamic motifs or visual noise. Not a recolor. Every screen has specific task hierarchy, at most one primary action per state.
- Zero production sample/demo business data, placeholder status/count, fabricated charts/dates, fake buttons, fake API/notifications/exports, TODO UI. Test fixtures allowed only isolated from actual production. Data comes from Room/repositories/DAO/domain, not static UI arrays for business records. Local enums/labels/design tokens acceptable.
- Keep kotlin/Compose/Room/DataStore, offline and zero mandatory cost, existing package identity and DB. Preserve exact minor-unit accounting, idempotency, maker-checker, reversal, role checks, backup crypto, migrations, contribution allocation, payroll/welfare linkage. No parallel architecture or duplicate posting paths; no unrequested analytics/ads/AI SDK/online dependencies/permissions.
- Compose lifecycle-aware flows, lazy stable-key lists, efficient image decoding, narrow state/recomposition, no DB queries or writes directly in Composables. Preserve service/VM operation and state; one route stack, no double inset/header. Only justified minimal migration, tested upgrade preserving existing data. No accidental wipe or signing identity change.
- Root and nested screens preserve navigation/back, rotation, process restoration, font scale, keyboard, list/filter/draft where appropriate. Fix every clipping, overflow, overlap. Keep secret state out of logs/saved state. Public display strictly sanitized. Actual errors/status accurately visible.
- Every missing feature documented rather than simulated. Every role/module-gated control is validated beneath UI too. No hidden destructive shortcut, no changing policy merely for UI convenience.

## 27. Screen coverage and measurable QA, not a cosmetic completion report
Before editing: inventory actual routes/screens/actions/permissions/domain linkage, inspect current running UI if device available and capture baseline sanitized screenshots. Document canonical design contract, update existing primitives.
After: report screen/action coverage including all state types (loading/error/empty/success/permission/disabled). Capture actual Compose running screenshots before/after for splash/setup, lock, home, accounts/detail, donation/review/receipt, cashbox, contributions, people/profile/editor, approval/reversal/funds/reconcile, committee, staff/payroll, prayer/notice, TV Studio/board, assets, welfare, reports, More/settings/users, backup/restore/audit. Light/night, Bangla/English/Arabic RTL. Do not fake screenshots or use generated mock as test evidence. Test on 320/360/390/412dp phone, 600/840+ tablet and landscape, Android API 24–36 per repository. Font scale 1–2, Easy Mode, TalkBack, contrast, long Bangla name/digits, RTL, keyboard/insets, one-hand touch. No overlay bars hiding content. Preserve state on back/rotation/background, and secure exit.

Common end-to-end flows: Home→Add donation (2 taps to editor)→review→receipt; person due→specific month allocation→ledger; approve/return→correct status; cashbox→correct total+record; reconciliation→real difference; payroll→approve/pay; welfare→approve/disburse; prayer→approved time→TV; report→correct PDF preview/real file; wrong backup password→original intact; restore/auth; filters/paging and role/module visibility. Test retry/double-tap, no arbitrary mapping, unauthorized direct route/actions, draft retention, no PII on public board, no network, low memory.

Run actual repository Gradle commands: ./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug ; add appropriate Compose instrumented tests and run when SDK/device available. Verify emitted APK and PDF artifacts when possible. Record exact command results, PASS / FAIL / BLOCKED / NOT TESTED. CI success alone not UI testing. Validate with representative treasurer, imam, collector and older committee member if feasible; if not done report NOT TESTED. Measure task taps/completion/confusion, not unsupported engagement percentages.

**Delivery:** working Kotlin code in existing repo, updated design tokens and shared primitives, route/screen/module coverage table with screenshot/test evidence, test/build/QA report and remaining issues. Do not push to main, publish, auto-release or change signing/version unless authorized. Do not stop at splash, dashboard or recolor. No user data or competitor assets in deliverables.

**Final standard:** simple enough that non-technical mosque users recognize every next step; refined enough to be memorable; reliable enough for amanah and transparent recordkeeping.

---

## Review scope and limitations (for reviewer; not UI copy)
Native main revision c6024bd5224393d9d06808024445e017971483da confirmed, its 106-file tree listed and 29 targeted UI, theme, design-system, permissions and architecture text files retrieved for source-focused UX audit. Latest CI metadata success verified; no independent Android Gradle/real-device/emulator run this turn. The prior React/PWA revision was confirmed unchanged from earlier audit. All ten supplied screenshots visually analyzed, not reproduced. Design tokens, hierarchy and module wireflows are proposed, not implemented or empirically user-tested. No repository writes.
