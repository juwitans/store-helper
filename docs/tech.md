# Technical Specification — Store Helper (Android App)

**Companion to:** `ux.md` (read that first — this document only maps it to implementation; it does not redesign anything).
**Scope:** Android only, portrait, single user, no login, fully offline. Barcode lookup searches the **local** product database only.

---

## 1. Recommended Tech Stack

| Layer | Choice | Justification |
|---|---|---|
| Language | **Kotlin** | First-class Android language; coroutines/Flow make offline-first state trivial. |
| UI toolkit | **Jetpack Compose** (Material 3) | Declarative UI = fewer screens/files for a 5-screen app; easy big-touch-target, high-contrast layouts the UX spec demands; Material 3 gives us 56dp+ buttons, dialogs, and toasts (snackbars) out of the box. |
| Architecture | **MVVM + single Activity** | Industry standard, small learning surface, easy to maintain or hand off. |
| Local DB | **Room** (SQLite) | Google's ORM over SQLite — reliable, offline by definition, compile-time-checked SQL, built-in indexing. |
| Async / state | **Kotlin Coroutines + StateFlow** | Product list and search react to DB changes automatically (Room returns `Flow`). |
| Navigation | **Jetpack Navigation for Compose** (single activity, back stack) | Matches the spec's "simple back-stack, no tabs, no drawer" exactly. |
| Camera + barcode scan | **CameraX + ML Kit Barcode Scanning** | See §3 — fully on-device, offline, free, no API key. |
| DI | **None (manual `ViewModelProvider.Factory`)** or Hilt if the team prefers | A 5-screen app does not need a DI framework; manual wiring keeps APK small and builds simple. Hilt is acceptable if we expect growth. |
| Min/target SDK | **minSdk 26 (Android 8.0), targetSdk 34** | Covers ~97%+ of active devices while keeping CameraX/ML Kit support; avoids legacy-SDK edge cases for an older user's likely device. |
| Build | Gradle (KTS), version catalog, minify+R8 for release | Standard. |

**Rejected alternatives:** Flutter/React Native (team is native-Android; ML Kit + Room are simpler natively), Realm (extra dependency, Room is enough), ZXing alone (more manual camera code than CameraX+ML Kit).

---

## 2. Local Data Model

### Storage choice
**Room (SQLite)** — one database, one table. No server, no sync, no accounts. DB file lives in app-private storage; survives app updates; cleared only by uninstall/clear-data (acceptable for v1; see Risks).

### Entity: `Product`

| Field (Kotlin) | Type | Null? | Notes |
|---|---|---|---|
| `id` | `Long` (PK, autoGenerate) | no | Internal only, never shown. |
| `name` | `String` | no | Required (only required field per UX spec). Trimmed; validate non-blank. |
| `barcode` | `String` | yes | Optional. Stored as **string, not number** (leading zeros, EAN-13/UPC/QR lengths). `null` or `""` = "No barcode". |
| `price` | `Long` (rupiah, integer) | no, default `0` | Store in **whole Rupiah as integer** — no floating-point money bugs. UX hint says "e.g. 5000" (plain number); thousands separators are display-only (`NumberFormat` with `id` locale → "Rp 5.000"). |
| `quantity` | `Int` | no, default `0` | Drives the "⚠ Only X left" hint when ≤ 3. |
| `category` | `String` | yes | Optional free-text for v1 (see decision D2 below). |
| `notes` | `String` | yes | Optional, max ~2 lines displayed. |
| `createdAt` / `updatedAt` | `Long` (epoch ms) | no | Cheap to add now, useful for future sorting/backup. |

### Barcode indexing (fast local lookup)
```kotlin
@Entity(
    tableName = "products",
    indices = [Index(value = ["barcode"], unique = true)]
)
```
- `barcode` gets a **unique index** → scan lookup is an O(log n) indexed seek, instant even with thousands of products.
- **Unique = one barcode maps to one product.** If a scan/save would duplicate an existing barcode, we catch the constraint violation and show a friendly message ("A product with this barcode already exists: [name]") instead of crashing. (Decision D1 — needs PM sign-off; alternative is allowing duplicates.)
- SQLite allows multiple `NULL`s in a unique column, so barcode-less products are unaffected. We normalize empty string → `null` on save.
- Name search (Product List search box): `WHERE name LIKE '%' || :query || '%'` with `COLLATE NOCASE`. For a single-store inventory (hundreds–low thousands of rows) a full scan per keystroke is <5 ms; **no FTS table needed for v1** (noted as an option if catalogs grow huge).

### DAO surface (what the app actually calls)
- `observeAll(): Flow<List<Product>>` — list screen (sorted by name).
- `search(query: String): Flow<List<Product>>` — instant filter.
- `findByBarcode(barcode: String): Product?` — lookup mode (suspend, one-shot).
- `getById(id: Long): Flow<Product?>` — details/edit pre-fill.
- `count(): Flow<Int>` — Home's "12 products in your store" line.
- `insert / update / delete`.

### Category handling (v1)
UX wants "dropdown of existing categories + ➕ New category…". Implementation: **no separate table** — `SELECT DISTINCT category FROM products WHERE category IS NOT NULL ORDER BY category` feeds the dropdown; "New category…" just lets the user type into the same field. Keeps the model to one table. (Decision D2.)

---

## 3. Barcode Scanning Approach

### Library
**Google ML Kit Barcode Scanning (`com.google.mlkit:barcode-scanning:17.x`) on top of CameraX (`androidx.camera:camera-camera2/lifecycle/view:1.3.x`).**

Why this pair:
- **100% on-device / offline.** The bundled model ships with the app (declare `com.google.mlkit.vision.DEPENDENCIES` = `barcode` in the manifest so it installs with the APK — no Play Services download, no internet, no API key, free). This satisfies the hard offline constraint.
- Supports all common retail formats: **EAN-13, EAN-8, UPC-A, UPC-E, Code 39/93/128, ITF, QR**, etc. Enable the common formats explicitly to speed detection.
- CameraX handles the camera lifecycle, preview, torch, and device quirks — far less code than Camera2/ZXing custom views.

### Scan flow (implements UX Screen 5)
1. `PreviewView` fills most of the screen; a bright **target-frame overlay** (custom `View`/Compose overlay) + the large instruction text "Point the camera at the barcode."
2. `ImageAnalysis` use case streams frames to ML Kit's `BarcodeScanner`.
3. On first confident detection: **single vibration + short beep** (`Vibrator`/`ToneGenerator`), then stop analysis and fire the result callback (debounced so one physical scan = one event).
4. **Torch toggle** = `camera.cameraControl.enableTorch(bool)` behind the "🔦 Light on/off" button.
5. **"⌨️ Type barcode instead"** opens a dialog with a large numeric field; the typed value is passed through the *exact same* result path as a camera scan (spec: "treated exactly like a successful scan").

### Camera permission handling
- Runtime permission `CAMERA` requested **only when the scanner screen opens** (not at app start) — matches the spec's "first time only, plain-language prompt."
- Before the system dialog, show our own one-line rationale: "The app needs the camera to scan barcodes."
- **Granted** → camera starts.
- **Denied (once)** → scanner screen shows the explanation + the "Type barcode instead" fallback prominently; camera area replaced with a message.
- **Denied permanently** ("Don't ask again") → same fallback screen plus a small "Open app settings" link. Typing keeps working regardless — the app never dead-ends.
- `RECORD_AUDIO` is **not** needed (CameraX preview/analysis only).

---

## 4. App Architecture + Navigation

### Architecture
Single-Activity **MVVM** with unidirectional data flow:

```
Compose Screen ← StateFlow ← ViewModel ← Repository ← Room DAO ← SQLite
                     ↑
              user events ↓
```
- One `AppDatabase` singleton, one `ProductRepository` (thin pass-through — no network layer at all).
- One ViewModel per screen that has state (`HomeViewModel` [count], `ProductListViewModel` [list+search query], `ProductFormViewModel` [field state, add/edit mode, unsaved-changes flag], `ProductDetailViewModel`, `ScannerViewModel` [permission/torch/scan-result]).
- All DB access off the main thread via coroutines; UI observes `Flow` → list updates automatically after add/edit/delete.

### Navigation pattern (matches UX §2 exactly)
**Jetpack Navigation Compose**, one `NavHost`, plain back stack. Routes:

| Route | Screen |
|---|---|
| `home` | Screen 1 |
| `products` | Screen 2 |
| `product/{id}` | Screen 4 (details) |
| `productForm?id={id}&barcode={barcode}` | Screen 3 (id absent = Add mode; barcode param pre-fills from "Add it now") |
| `scanner?mode={LOOKUP\|FILL}` | Screen 5 |
| `notFound/{barcode}` | Screen 6 |

Key behaviors:
- **Back = system back stack**, exactly as the spec demands. No tabs, no drawer, no deep links.
- **Scanner result passing:** the scanner sets its result on the *previous* back-stack entry's `SavedStateHandle` (`navController.previousBackStackEntry.savedStateHandle["scannedBarcode"] = code` then `popBackStack()`); the form/lookup caller observes it. This cleanly handles both Fill mode (return to form) and Lookup mode (which instead *navigates forward* to `product/{id}` or `notFound/{barcode}`).
- **Unsaved-changes guard (Screen 3):** `BackHandler` in Compose intercepts back when the form is dirty → shows the "Leave without saving?" dialog.
- **Portrait only:** `android:screenOrientation="portrait"` on the activity.

---

## 5. UX Screen → Implementation Mapping

| UX screen | Compose screen / file | ViewModel | Components & notes |
|---|---|---|---|
| **1. Home ("My Store")** | `HomeScreen.kt` | `HomeViewModel` (product count) | `Column` of three full-width 72dp `Button`s with `Icon`+`Text` (spec: icon **and** label, never icon-only). Optional count line from `dao.count()`. |
| **2. Product List** | `ProductListScreen.kt` | `ProductListViewModel` (query + `Flow<List<Product>>`, debounced ~150 ms for instant-feel filtering) | `OutlinedTextField` (56dp, trailing "✕ Clear" when non-empty); `LazyColumn` of ≥64dp rows (name bold; "Rp 5.000 · 8 in stock"; orange "⚠ Only X left" when qty ≤ 3); FAB with "Add" label. Empty-state and no-search-result composables per spec. |
| **3. Add/Edit Product** (one screen, two modes) | `ProductFormScreen.kt` | `ProductFormViewModel` (field states; loads product when `id` present; `isDirty` flag) | Outlined "📷 Scan barcode to fill in" button → `scanner?mode=FILL`; 56dp text fields (numeric keyboards for price/quantity/barcode); barcode shown read-only with "✕ Remove" when scan-filled; quantity **− / + steppers** (56dp) beside the field; category dropdown fed by `DISTINCT category` query with "➕ New category…" item; notes field (2 lines); 64dp "💾 Save Product" button. Validation: blank name → red field + "Please enter a product name." + focus. Save → toast "Product saved ✓" → popBackStack. `BackHandler` + dirty flag → "Leave without saving?" dialog ("Keep editing" default / "Leave" red). Price input parsed to `Long` rupiah; displayed formatted elsewhere. |
| **4. Product Details** | `ProductDetailScreen.kt` | `ProductDetailViewModel` (`Flow<Product?>` by id — auto-refreshes after edit) | Info card rows (Price formatted `Rp #.###`; "In stock" with orange warning ≤3; barcode or "No barcode"; category/notes shown only if present); "✏️ Edit Product" button → `productForm?id=…`; red outlined "🗑 Delete Product" → delete dialog. |
| **5. Barcode Scanner (two modes)** | `ScannerScreen.kt` | `ScannerViewModel` (permission state, torch on/off, one-shot scan event) | CameraX `PreviewView` via `AndroidView` + target-frame overlay + instruction text; "🔦 Light on/off" toggle; "⌨️ Type barcode instead" dialog (numeric input → same result pipeline); ML Kit analyzer; vibration + beep on detect. Mode enum (`LOOKUP`/`FILL`) from nav args decides the post-scan action per UX §5. Permission-denied state shows explanation + prominent type-instead. |
| **6. Product Not Found** | `NotFoundScreen.kt` | none (barcode via nav args) | Message "This barcode isn't in your store yet."; scanned code in large text; 64dp "➕ Add it now" → `productForm?barcode={code}`; "🔍 Scan again" → pops back to scanner; back arrow → Home (popUpTo). |
| **Delete Confirmation dialog** | `DeleteDialog.kt` (reusable `AlertDialog`) | — | Stacked full-width ≥56dp buttons: "Cancel" (top, default focus) / "🗑 Yes, delete" (red, bottom). Dismiss-on-outside-tap = Cancel. Confirm → `dao.delete` → toast "Product deleted" → pop back to Product List. |
| **Toasts / feedback** | Material `Snackbar` or `Toast` | — | "Product saved ✓", "Product deleted", "Barcode added ✓". Scan feedback: `Vibrator` + `ToneGenerator` beep. |
| **Localization** | `res/values-in/strings.xml` (default = Bahasa Indonesia) | — | All labels from strings.xml in Indonesian; `Locale("in","ID")` `NumberFormat` for "Rp" currency display. No English fallback needed for v1 but keep strings externalized anyway. |

---

## 6. Optional Future: Online Barcode Lookup (out of scope for v1)

Currently, scanning an unknown barcode lands on "Product not found" and the user types the name herself. A later version could — **only as an optional enhancement** — query a free product API (e.g. OpenFoodFacts / Open Beauty Facts, or a paid UPC database) when a scanned barcode isn't in the local DB, and pre-fill the **Name** field on the Add form. Notes for later:
- Must remain strictly optional and silent-fail: if offline or no result, behavior is identical to today. Day-to-day app use never requires internet.
- Adds `INTERNET` permission, a small network layer (Retrofit/OkHttp or Ktor), and caching — the first non-offline code in the app.
- Coverage for Indonesian local products is spotty in open databases, so expectations should be low; it saves typing, it doesn't replace it.

---

## 7. Decisions & Risks for PM Sign-off

| # | Decision / risk | Recommendation | Needs sign-off |
|---|---|---|---|
| D1 | **Barcode uniqueness:** enforce one barcode = one product (unique index), or allow duplicates? | Enforce unique + friendly error message. Simpler lookup semantics ("scan finds THE product"). | ✅ |
| D2 | **Category as free-text with DISTINCT-dropdown** vs. separate category table. | Free-text for v1 (one table total, less code); normalize later if needed. | ✅ |
| D3 | **Price stored as whole-Rupiah integer.** No sen/decimals — matches how warung pricing actually works. | Integer `Long`. | ✅ (confirm no decimal prices needed) |
| D4 | **Backup/export in v1.** Data lives only on the phone; uninstall = data loss. | **UPGRADED by PM (2026-08-24):** add a one-tap CSV export (via share sheet) to v1; restore-from-file deferred to v2. | ✅ signed off |
| D5 | **ML Kit bundled model** increases APK size (~2–4 MB). | Accept — guarantees offline scanning on first install. | informational |
| D6 | **minSdk 26.** | Accept (~97% device coverage). | informational |
