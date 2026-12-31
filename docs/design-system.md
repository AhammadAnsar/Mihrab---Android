# Mihrab Android — Quiet Sanctuary 2.0 Design System

## 1. Visual Identity & Tone
**Quiet Sanctuary 2.0** pairs refined Bangladesh Islamic architectural restraint with high-legibility financial precision. It replaces generic dashboard clutter and developer jargon ("Atomic Payroll", "Sync Engine") with calm Bangla-first mosque terminology, crisp hairline borders, generous breathing room, and tactile tonal elevation.

---

## 2. Color System (`app/src/main/java/com/example/ui/theme/Color.kt`, `Theme.kt`)

### Light Palette (Daylight Sanctuary)
| Token | Hex | Usage |
| :--- | :--- | :--- |
| `Primary` (Deep Mihrab Emerald) | `#0D5C46` | Primary CTAs, active tabs, arch mark, key status accents |
| `PrimaryContainer` (Soft Jade Wash) | `#DCEFE6` | Active pills, tonal icon wells, primary banner accents |
| `Secondary` (Muted Architectural Brass) | `#8B6B2E` | Secondary accents, restricted fund highlights, ceremonial indicators |
| `SecondaryContainer` (Warm Parchment Gold) | `#F4E9D2` | Subtle badge backgrounds, mosque metadata chips |
| `Background` (Warm Limestone Paper) | `#F8F7F3` | Primary screen canvas |
| `Surface` / `SurfaceContainerLowest` | `#FFFFFF` | Elevated financial cards & dialogs |
| `SurfaceContainerLow` | `#F3F1EA` | Grouped form cards, soft summary tiles |
| `SurfaceContainer` | `#ECEAE0` | Input fields, inactive pills, hairline dividers |
| `OnSurface` (Deep Slate Ink) | `#18201D` | Primary Bangla & numeric typography |
| `OnSurfaceVariant` (Warm Muted Ink) | `#53615C` | Captions, timestamps, helper copy |
| `Error` (Muted Crimson) | `#B3261E` | Outflows, rejections, destructive confirmations |
| `PositiveEmerald` | `#126E4D` | Inflows, verified balances, balanced trial balance |

### Dark Palette (Night Prayer Sanctuary)
| Token | Hex | Usage |
| :--- | :--- | :--- |
| `Background` (Deep Mosque Night) | `#0E1513` | Primary dark screen canvas & Display Board dark mode |
| `SurfaceContainerLow` | `#15201C` | Elevated cards in dark mode |
| `SurfaceContainer` | `#1C2A25` | Interactive controls & secondary panels |
| `Primary` (Luminous Sanctuary Jade) | `#6ED4B1` | High-contrast actions on dark surfaces |
| `Secondary` (Soft Lantern Brass) | `#DEC07C` | Prayer time highlights & ceremonial borders |
| `OnSurface` | `#EFF3F0` | Primary light ink |
| `OnSurfaceVariant` | `#A6B5AE` | Muted dark-mode labels |

---

## 3. Typography (`app/src/main/java/com/example/ui/theme/Type.kt`)
- **Primary Bengali Script Font:** Bundled **Noto Serif Bengali** (`res/font/noto_serif_bengali.ttf`) — used across headings, body text, cards, receipts, and printed PDFs for authentic editorial Bengali legibility.
- **English / Latin UI Font:** Bundled **Plus Jakarta Sans** (`res/font/plus_jakarta_sans.ttf`) for clean English labels and codes.
- **Arabic Script Font:** Bundled **Noto Naskh Arabic** (`res/font/noto_naskh_arabic.ttf`) for Arabic titles and greetings.
- **Tabular Numerals (`fontFeatureSettings = "tnum"`):** Enforced on all currency totals, ledger amounts, prayer clocks, and cashbox counters so columns align vertically without jitter.
- **Strict Readability:** Minimum accessible touch targets of `48.dp`, generous line heights for Bengali diacritics (*kar* / *juktakkhor*), and full support for system font scaling.

---

## 4. Motion Tokens (`app/src/main/java/com/example/core/designsystem/MihrabMotion.kt`)
- **Fast micro-interaction:** `140ms` (`FastOutSlowInEasing`) — selection chips, toggles, filter switches.
- **Standard transition:** `240ms` — dialog reveals, screen transitions, progress bars.
- **Calm sanctuary transition:** `380ms` — Display Board notice crossfades and template switches.
- **Reduced Motion Support:** Respects system animator duration scale (`Settings.Global.ANIMATOR_DURATION_SCALE == 0f`) via `rememberReducedMotion()`, collapsing transitions to instant snaps when reduced motion is enabled.

---

## 5. Launcher Icon & Architectural Mark
- **Refined `MihrabArchMark` (`MihrabComponents.kt`):** Clean vector geometry depicting a pointed Bangladeshi Mihrab niche with subtle geometric dome framing and inner lantern accent.
- **Adaptive Launcher Icon:**
  - `res/drawable/ic_launcher_background.xml` (Deep Sanctuary Emerald gradient + subtle geometric frame)
  - `res/drawable/ic_launcher_foreground.xml` (Centered pointed Mihrab arch within the 72dp safe zone)
  - `res/drawable/ic_launcher_monochrome.xml` (Material You themed icon support for Android 13+)
  - `res/mipmap-anydpi-v26/ic_launcher.xml` & `ic_launcher_round.xml`
  - Regenerated legacy PNGs across `mdpi`, `hdpi`, `xhdpi`, `xxhdpi`, `xxxhdpi` (`ic_launcher.png` & `ic_launcher_round.png`).

---

## 6. Signature Surfaces

### Mosque Profile Card (`HomeScreen.kt` + `MosqueLogoAvatar.kt`)
- Prominent sanctuary header card on Home displaying the mosque's local photo (picked via zero-permission Android Photo Picker `ActivityResultContracts.PickVisualMedia` and stored privately in `filesDir/mosque_branding/`) or the `MihrabArchMark` emblem fallback.
- Shows Bengali & English mosque name, location, active operator role, and direct quick access to **Report Studio** and **Settings**.

### Report Studio (`ReportStudioScreen.kt` + `ReportExporter.kt`)
- Period preset chips (This Month, Last Month, This Quarter, This Year, Custom `YYYY-MM-DD` range) with real SQL period aggregation.
- Interactive live preview cards showing **Opening Balance -> Period Income & Expense -> Closing Balance**, separated **Pending Approval** count, Fund breakdown, and Trial Balance verification badge.
- Role-aware report types (`COMMITTEE_SUMMARY` aggregate vs `DETAILED_STATEMENT`, `FUND_SUMMARY`, `TRIAL_BALANCE`, `LEDGER_CSV`).
- Print-ready A4 statements & A5 receipts rendered via Android `StaticLayout` + `Noto Serif Bengali` with automatic multi-page headers, footers, page numbers, and signatory blocks.

### Smart Mosque Display Studio (`DisplayStudioScreen.kt`)
- **Three Distinct Templates:**
  1. `SANCTUARY_BOARD` — Balanced architectural hall board with live clock, next jamaat countdown, 6-prayer grid, and rotating notice band.
  2. `CHRONICLE_LED` — High-contrast digital mosque clock layout optimized for distance viewing on hall TVs and landscape tablets.
  3. `EVENT_FOCUS` — Spotlight announcement layout highlighting approved mosque events/notices alongside compact prayer timings.
- **Studio Configuration (Room-persisted in `display_settings`):** Live inline preview, 12h/24h toggle, Bangla/Latin digit toggle, notice rotation duration slider (`8s–20s`), and dark/light board polarity.
- **Public Kiosk Safety:** Feeds exclusively from a sanitized `PublicDisplaySnapshot` (zero financial, donor, welfare, or staff data), keeps screen awake (`FLAG_KEEP_SCREEN_ON`), applies gentle pixel shift to reduce OLED burn-in, and gates exit behind a **Secure Exit Dialog** requiring either active user password verification or immediate **Lock & Exit**.
