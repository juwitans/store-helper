# SPEC — Store Helper (Android App)

> Single source of truth. Merged from `specs/ux.md` (UI/UX) and `specs/tech.md` (engineering),
> plus the signed-off decisions below. Working title "Store Helper" — rename later.

---

## 1. Overview

A simple Android app to help a **non-tech-savvy mom run her small store**. Everything is
designed for extreme simplicity: big buttons, plain language, few taps, no jargon.

- **Platform:** Android only, portrait, phone-first.
- **User:** single user, no login/accounts.
- **Network:** fully **offline-first** — no internet needed for day-to-day use.
- **Language:** UI in **Bahasa Indonesia**; currency **Rupiah (Rp)**. Full on-screen strings localized in `specs/strings-id.md`.

## 2. Goals

1. Let her maintain a product directory (add / edit / delete / find) with minimal effort.
2. Let her scan a barcode to instantly find a product she already has.
3. Never let her lose her data (backup/export built in from v1).

## 3. Features

| # | Feature | Notes |
|---|---|---|
| F1 | **Product directory** (CRUD) | Add by typing, or **scan → auto-fill barcode**. Edit, delete, read, search. |
| F2 | **Barcode scan → lookup** | Scan a barcode to find the matching product in the **local** database. |
| F3 | **Backup / Export** | One-tap export of all products to a CSV file (see §9). |

**Out of scope (v1):** online barcode/product lookup, restore-from-file, multi-store, accounts, ads.

## 4. Product Data Model

| Field | Type | Required | Notes |
|---|---|---|---|
| `id` | Long (PK, auto) | — | Internal only |
| `name` | String | ✅ | Only required field; trimmed, non-blank |
| `barcode` | String | optional | Stored as **string** (leading zeros); `null` = "no barcode"; **unique** |
| `price` | Long (Rupiah) | optional (default 0) | Whole-Rupiah integer, **no decimals** (D3) |
| `quantity` | Int | optional (default 0) | Drives "⚠ Only X left" when ≤ 3 |
| `category` | String | optional | Free-text (D2) |
| `notes` | String | optional | Max ~2 lines |
| `createdAt` / `updatedAt` | Long (epoch ms) | — | For future sorting/backup |

## 5. Screens (6 + 1 dialog)

1. **Home ("My Store")** — three big buttons: 📦 My Products / ➕ Add Product / 📷 Scan Barcode (+ optional count line).
2. **Product List** — search box, product rows (name, "Rp 5.000 · 8 in stock", low-stock warning), ➕ FAB, empty state. **Backup button lives here.**
3. **Add / Edit Product** — one shared form; "📷 Scan barcode to fill in" → scanner (fill mode); name/price/quantity/category/notes; quantity −/+ steppers; big Save; unsaved-changes guard.
4. **Product Details** — info card + ✏️ Edit + 🗑 Delete (red, always confirms first).
5. **Barcode Scanner** — camera + torch + "⌨️ Type barcode instead" fallback; two modes (LOOKUP / FILL).
6. **Product Not Found** — "This barcode isn't in your store yet" + ➕ Add it now (barcode pre-filled) + 🔍 Scan again.
7. **Delete Confirmation dialog** — Cancel (default) / 🗑 Yes, delete (red).

## 6. Primary User Flows

- **A — Add manually:** Home → Add → type → Save (3 taps + typing)
- **B — Add via scan:** Home → Add → Scan → auto-fill barcode → type rest → Save (4 taps + typing)
- **C — Scan to find:** Home → Scan → found = Details / not found = Add it now (2–3 taps)
- **D — Edit:** Products → tap product → Edit → change → Save
- **E — Delete:** Products → tap product → Delete → confirm
- **F — Find by name:** Products → type in search → tap result
- **G — Backup:** Product List → Backup → share/save CSV (new, D4)

## 7. Design Principles (non-negotiable)

- Max **3 taps** from Home to any main task; Home *is* the tutorial.
- **≥56dp** tap targets; body text **≥18sp**; high contrast (dark text, light background).
- **Icon + text label** on every button — never icon-only.
- Safe deletes: always a confirmation dialog; red reserved only for destructive.
- Friendly, jargon-free language; helpful empty/error states; no dead ends.
- Portrait only; no tabs, drawers, hamburger menus, or swipe gestures.

## 8. Tech Stack & Architecture

| Layer | Choice |
|---|---|
| Language | Kotlin |
| UI | Jetpack Compose (Material 3) |
| Architecture | MVVM, single Activity, unidirectional data flow |
| Local DB | **Room (SQLite)** — one `products` table |
| Async/state | Coroutines + StateFlow |
| Navigation | Jetpack Navigation Compose (plain back stack) |
| Barcode | **CameraX + ML Kit Barcode Scanning** (bundled model) |
| DI | None (manual wiring) |
| SDK | minSdk 26 / targetSdk 34 |

```
Compose Screen ← StateFlow ← ViewModel ← Repository ← Room DAO ← SQLite
```

- Barcode column has a **unique index** → O(log n) lookup. Duplicate barcode on save → friendly message, not a crash.
- Name search: `LIKE '%q%' COLLATE NOCASE` — no FTS needed at this scale.

## 9. Barcode Scanning

- **Google ML Kit Barcode Scanning** (bundled, on-device) on **CameraX** — 100% offline, free, no API key. Formats: EAN-13/8, UPC-A/E, Code 39/93/128, ITF, QR.
- Scan = **single vibration + beep**, auto (no confirm tap), debounced.
- Torch toggle for dim shops.
- **"Type barcode instead"** fallback feeds the *same* result pipeline as a camera scan.
- Camera permission: requested only when scanner opens; plain-language rationale; denial → prominent type-instead fallback (never dead-ends).

## 10. Backup / Export (v1 — D4 upgraded)

- A small **"💾 Backup"** button on the Product List screen.
- Exports all products to **CSV** (`produk-backup-YYYYMMDD.csv`) with columns:
  `name, barcode, price, quantity, category, notes`.
- Opens the Android **share sheet** so she can save to Drive / send to WhatsApp — friendlier than a raw file path.
- **Restore-from-file = v2** (export-only in v1; flagged so it's not forgotten).

## 11. Decisions Log (signed off)

| # | Decision | Outcome |
|---|---|---|
| D1 | Barcode uniqueness | ✅ Enforce one barcode = one product |
| D2 | Category storage | ✅ Free-text, `DISTINCT` dropdown (one table) |
| D3 | Price decimals | ✅ Integer Rupiah only, no sen |
| D4 | Backup/export | ✅ **Upgraded to v1** (was deferred to v2) |
| D5 | ML Kit bundled model | ✅ Accept ~2–4 MB APK increase |
| D6 | minSdk 26 | ✅ Accept (~97% device coverage) |

## 12. Future / Backlog

- **Online barcode lookup** (optional): query OpenFoodFacts/paid UPC DB for unknown barcodes to pre-fill Name. Strictly optional + silent-fail; never required for daily use.
- **Restore-from-file** (completes the backup loop).
- FTS index if catalog ever grows to tens of thousands of rows.

---

**Source docs:** `specs/ux.md` · `specs/tech.md` · `specs/strings-id.md` · `IDEA.md`
