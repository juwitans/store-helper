# UX Specification — Store Helper (Android App)

**App:** A simple store-management app for a small shop owner (non-technical, possibly older, low digital literacy).
**Platform:** Android only, phone first (portrait). Single user, no login. Offline-first.
**Product data per product:** Name, Barcode (optional), Price, Quantity in stock, Category (optional), Notes (optional).

---

## 1. Design Principles (applied everywhere)

| Principle | How it's enforced |
|---|---|
| Extreme simplicity | Max 3 taps from Home to any main task. No settings maze, no hidden gestures. |
| Big tap targets | All buttons/list rows ≥ 56dp tall. Nothing smaller than 48dp. |
| Readable text | Base body 18sp, titles 22sp. High-contrast dark text on light background. |
| Icon + label always | Every button shows an icon AND a text label. No icon-only buttons anywhere. |
| Minimal taps | Home screen puts all three main actions (View Products, Add Product, Scan) on one screen. |
| Safe deletes | Deleting always requires a big, explicit confirmation dialog. "Delete" is red, "Cancel" is the default focus. |
| Friendly language | No jargon. Say "Save", not "Submit"; "Product not found", not "404 / no record". |
| Clear empty states | Every list has a helpful empty message with the next action spelled out. |
| Forgiving | Unsaved changes prompt "Leave without saving?" instead of silently discarding. |
| Offline-first | Everything works without internet. No error screens about connectivity. |

---

## 2. App Structure Overview

```
Home
 ├── "My Products"  → Product List
 │      ├── tap a product → Product Details
 │      │      ├── "Edit" → Edit Product
 │      │      └── "Delete" → Delete Confirmation dialog
 │      └── "+" (Add Product) → Add Product form
 │              └── "Scan barcode to fill in" → Barcode Scanner (fill mode)
 ├── "Add Product" → Add Product form
 │      └── "Scan barcode to fill in" → Barcode Scanner (fill mode)
 └── "Scan Barcode" → Barcode Scanner (lookup mode)
        ├── product found → Product Details
        └── not found → "Not found" screen → offer "Add it now" → Add Product (barcode pre-filled)
```

**Navigation pattern:** Simple back-stack. The Android back button always goes to the previous screen, exactly as the user expects. No tabs, no drawer menu — the app is small enough to live on 5 screens.

---

## 3. Screens

### Screen 1 — Home ("My Store")

**Purpose:** The launchpad. Everything starts here, in one glance.

**UI elements:**
- **Title bar:** App name "My Store" (large, 24sp). No other clutter.
- **Big button 1 — "📦 My Products"** (full width, ~72dp tall, icon + label)
  - Tap → **Product List**
- **Big button 2 — "➕ Add Product"** (full width, ~72dp tall, icon + label, primary accent color)
  - Tap → **Add Product** (blank form)
- **Big button 3 — "📷 Scan Barcode"** (full width, ~72dp tall, icon + label)
  - Tap → **Barcode Scanner (lookup mode)**
- **Small summary line (optional, non-interactive):** "12 products in your store" — reassuring, informational only.

**No other elements.** No menu, no settings, no login prompt.

---

### Screen 2 — Product List ("My Products")

**Purpose:** See everything in the store and find one item fast.

**UI elements:**
- **Title bar:** "My Products" + back arrow (←, labeled behavior: returns to Home).
- **Search box** (top, full width, 56dp tall, placeholder: "Type a product name…")
  - Typing filters the list instantly, letter by letter.
  - An "✕ Clear" text-button appears inside the box when there is text; tap → clears the search.
- **Product list** (scrollable). Each row is ≥ 64dp tall and shows:
  - Product **name** (large, bold)
  - **Price** and **quantity** underneath (e.g. "Rp 5,000 · 8 in stock")
  - Low-stock hint: if quantity ≤ 3, show "⚠ Only X left" in orange text on the row.
  - Tap a row → **Product Details**
- **Floating "➕ Add Product" button** (bottom-right, circular, 64dp, icon + small "Add" label beneath)
  - Tap → **Add Product** (blank form)

**Empty state (no products yet):**
- Big friendly message centered on screen: "No products yet."
- Sub-text: "Tap ➕ Add Product to add your first one."
- The ➕ button is still visible.

**Empty search result:** "No product matches '___'. Check the spelling or add it as new." + button "➕ Add Product".

---

### Screen 3 — Add Product / Edit Product (same form, two modes)

**Purpose:** Enter or change a product's information. One shared screen keeps things simple; only the title and button label change.

**Title:** "Add Product" (mode A) or "Edit Product" (mode B, opened from Product Details with fields pre-filled).

**UI elements (top to bottom):**
- **Big button — "📷 Scan barcode to fill in"** (full width, 56dp, icon + label, outlined style)
  - Tap → **Barcode Scanner (fill mode)**. After scanning, returns here with Barcode (and Name, if known) auto-filled.
- **Name field** — labeled "Product name", large single-line input (56dp), required. Hint: "e.g. Indomie Goreng".
- **Barcode field** — labeled "Barcode (optional)", numeric-friendly keyboard, 56dp. Shown as read-only-looking text with a "✕ Remove" text-button if it was filled by scanning.
- **Price field** — labeled "Price", numeric keyboard with decimal, 56dp. Hint: "e.g. 5000". (Plain number; the app formats it when displaying.)
- **Quantity field** — labeled "How many in stock?", numeric keyboard, 56dp. Large "−" and "+" stepper buttons (56dp each) beside it so she never has to type if she doesn't want to.
- **Category field (optional)** — labeled "Category (optional)". A simple dropdown of existing categories plus "➕ New category…" at the bottom. Not required; collapsed/unobtrusive.
- **Notes field (optional)** — labeled "Notes (optional)", two lines max.
- **Big primary button at bottom — "💾 Save Product"** (full width, 64dp, accent color, icon + label)
  - If required fields are missing → the field turns red with plain message under it: "Please enter a product name." Focus jumps to that field. Nothing is lost.
  - On success → brief toast "Product saved ✓" → returns to previous screen (Product List or Product Details).

**Unsaved-changes guard:** Pressing back with changes → dialog: "Leave without saving?" with two big buttons: "Keep editing" (default) / "Leave" (red).

**Field rules:** Only "Product name" is strictly required. Price and quantity default to empty but are strongly encouraged via labels. This keeps the form short — 6 fields max, most optional.

---

### Screen 4 — Product Details

**Purpose:** Look at one product; the hub for Edit and Delete. Also the landing screen after a successful barcode lookup.

**UI elements:**
- **Title bar:** Product name (large) + back arrow.
- **Info card**, each row labeled in plain words, large text:
  - "Price" — Rp 5,000
  - "In stock" — 8 (with "⚠ Only a few left" in orange if ≤ 3)
  - "Barcode" — 8991234567890 (or "No barcode")
  - "Category" — Snacks (or hidden if none)
  - "Notes" — shown only if present
- **Big button — "✏️ Edit Product"** (full width, 56dp, icon + label)
  - Tap → **Add/Edit Product form** in Edit mode (fields pre-filled).
- **Big button — "🗑 Delete Product"** (full width, 56dp, red text + red icon, outlined, placed below Edit with clear spacing)
  - Tap → **Delete Confirmation dialog** (never deletes immediately).

---

### Screen 5 — Barcode Scanner (two modes)

**Purpose:** Point the camera at a barcode. Used in two ways — the mode only changes what happens *after* a successful scan:
- **Lookup mode** (from Home "Scan Barcode" or Product List): find and show the product.
- **Fill mode** (from the Add/Edit form): fill in the barcode (and name if known) on the form.

**UI elements:**
- **Title:** "Scan a Barcode" + back arrow (back returns to wherever the user came from).
- **Camera view** fills most of the screen with a bright **target frame** in the center and the instruction in large text: "Point the camera at the barcode."
- **Big toggle button — "🔦 Light on/off"** (icon + label, 56dp) at the bottom for dim shops.
- **Fallback button — "⌨️ Type barcode instead"** (full width, 56dp, icon + label)
  - Tap → simple dialog with one large numeric field + "OK" button. Treated exactly like a successful scan.
- When a code is detected: phone **vibrates once + beep**, scan happens automatically (no extra tap to confirm).

**After a scan:**
- **Lookup mode, product found** → **Product Details** screen.
- **Lookup mode, not found** → **"Product not found" screen** (below).
- **Fill mode** → returns to the Add/Edit form with the barcode filled in; toast: "Barcode added ✓".

**Camera permission:** First time only, a plain-language prompt: "The app needs the camera to scan barcodes." with "Allow" / "Not now". If denied, the scanner screen shows the "Type barcode instead" option prominently.

---

### Screen 6 — Product Not Found (lookup mode only)

**Purpose:** A dead-end that isn't a dead end — turn an unknown barcode into a new product in one tap.

**UI elements:**
- Large friendly message: "This barcode isn't in your store yet."
- Shows the scanned barcode number (large, so she can read it back).
- **Big primary button — "➕ Add it now"** (full width, 64dp)
  - Tap → **Add Product** form with the barcode already filled in.
- **Secondary button — "🔍 Scan again"** (full width, 56dp)
  - Tap → back to **Barcode Scanner**.
- Back arrow → Home.

---

### Dialog — Delete Confirmation

- **Title:** "Delete this product?"
- **Body:** "You are about to delete **[Product name]**. This can't be undone."
- **Buttons** (both ≥ 56dp, stacked full-width for easy tapping):
  - "Cancel" — default, neutral color, top button.
  - "🗑 Yes, delete" — red, bottom button.
- On confirm → toast "Product deleted" → returns to **Product List** (item gone).
- Tapping outside the dialog = Cancel.

---

## 4. Primary User Flows

### Flow A — Add a product manually
1. Home → tap **"➕ Add Product"**
2. Fill in name, price, quantity (barcode/category/notes optional)
3. Tap **"💾 Save Product"** → toast "Product saved ✓" → back to Home (or Product List)

**Taps: 3 + typing.**

### Flow B — Add a product via barcode scan
1. Home → tap **"➕ Add Product"**
2. Tap **"📷 Scan barcode to fill in"**
3. Point at barcode → auto-scan (vibration + beep) → returns to form with barcode filled
4. Fill name/price/quantity → tap **"💾 Save Product"**

**Taps: 4 + typing.**

### Flow C — Scan to find a product
1. Home → tap **"📷 Scan Barcode"**
2. Point at barcode → auto-scan
3. **Found:** Product Details opens. **Not found:** "Product not found" screen → tap **"➕ Add it now"** to create it on the spot.

**Taps: 2 to find; 3 to find-and-add.**

### Flow D — Edit a product
1. Home → **"📦 My Products"** → tap the product (or search, then tap)
2. Tap **"✏️ Edit Product"**
3. Change fields → **"💾 Save Product"** → toast → back to Product Details

### Flow E — Delete a product
1. Home → **"📦 My Products"** → tap the product
2. Tap **"🗑 Delete Product"**
3. Confirm in dialog: **"🗑 Yes, delete"** → toast "Product deleted" → back to Product List

### Flow F — Find a product by name
1. Home → **"📦 My Products"** → type in the search box → tap the matching row → Product Details

---

## 5. Error, Empty & Edge States (checklist)

| Situation | What the user sees |
|---|---|
| Product list empty | "No products yet. Tap ➕ Add Product to add your first one." |
| Search finds nothing | "No product matches '___'." + ➕ Add Product button |
| Scanned barcode unknown | "This barcode isn't in your store yet." + Add it now / Scan again |
| Save with no name | Field turns red: "Please enter a product name." Nothing lost. |
| Back with unsaved changes | "Leave without saving?" — Keep editing (default) / Leave |
| Delete tapped | Always the confirmation dialog; never instant. |
| Camera denied | Scanner shows explanation + prominent "Type barcode instead". |
| No internet | Nothing changes. App is fully offline; no error ever shown. |

---

## 6. Visual & Accessibility Notes

- **Colors:** Light background, dark text, one warm accent color (e.g. green) for primary actions; red reserved exclusively for delete/destructive.
- **Typography:** 18sp body minimum, 22–24sp headings, bold labels on form fields.
- **Touch:** 56dp minimum buttons, generous spacing (16dp+) between tappable elements to avoid mis-taps.
- **Feedback:** Every action gives feedback — toast on save/delete, vibration + beep on scan, button press states.
- **Orientation:** Portrait only (simpler; avoids layout confusion).
- **No:** login, accounts, ads, hamburger menus, swipe gestures, long-press menus, or onboarding tour. The Home screen *is* the tutorial.
