# UI Strings — Bahasa Indonesia (Store Helper)

> Complete user-facing text for the app, localized to Bahasa Indonesia for a non-technical
> small-shop owner. Pair with `ux.md` (screens) and `tech.md` (implementation).
> Currency uses Indonesian formatting: **Rp 5.000** (period = thousands separator).

## Terminology notes (choices made)

| English | Chosen Indonesian | Notes |
|---|---|---|
| barcode | **barcode** | Universally understood from packaging; formal synonym is "kode batang" (used in government/business docs). Kept "barcode" for clarity. |
| scan | **pindai** | Standard consumer term (QRIS apps say "Pindai"). "scan" is an acceptable colloquial fallback. |
| stock | **stok** | Everyday retail term ("persediaan" is the formal equivalent). |
| backup | **cadangkan** | Proper Indonesian ("backup" is common colloquial; can show as "Cadangkan (Backup)" if preferred). |
| delete | **hapus** | Reserved for destructive actions. Clearing a search box uses **kosongkan** (empty) to avoid confusion. |
| edit | **ubah** | "Edit" is also common; "Ubah" is clearer for older users. |

---

## Screen 1 — Home ("Toko Saya")

| English | Indonesian |
|---|---|
| My Store (app title) | **Toko Saya** |
| 📦 My Products | 📦 **Produk Saya** |
| ➕ Add Product | ➕ **Tambah Produk** |
| 📷 Scan Barcode | 📷 **Pindai Barcode** |
| {n} products in your store | **{n} produk di toko Anda** |

## Screen 2 — Product List ("Produk Saya")

| English | Indonesian |
|---|---|
| My Products (title) | **Produk Saya** |
| Type a product name… | **Ketik nama produk…** |
| ✕ Clear | ✕ **Kosongkan** |
| {price} · {n} in stock | **{harga} · Stok {n}**  *(e.g. "Rp 5.000 · Stok 8")* |
| ⚠ Only {n} left | ⚠ **Tinggal {n}** |
| ➕ Add Product (FAB) | ➕ **Tambah Produk** |
| No products yet. | **Belum ada produk.** |
| Tap ➕ Add Product to add your first one. | **Ketuk ➕ Tambah Produk untuk menambah produk pertama.** |
| No product matches '{query}'. | **Tidak ada produk yang cocok dengan "{query}".** |
| Check the spelling or add it as new. | **Periksa ejaannya atau tambahkan sebagai produk baru.** |
| 💾 Backup | 💾 **Cadangkan** |

## Screen 3 — Add / Edit Product

| English | Indonesian |
|---|---|
| Add Product (title) | **Tambah Produk** |
| Edit Product (title) | **Ubah Produk** |
| 📷 Scan barcode to fill in | 📷 **Pindai barcode untuk mengisi** |
| Product name | **Nama produk** |
| e.g. Indomie Goreng | **mis. Indomie Goreng** |
| Barcode (optional) | **Barcode (tidak wajib)** |
| ✕ Remove | ✕ **Hapus** |
| Price | **Harga** |
| e.g. 5000 | **mis. 5000** |
| How many in stock? | **Jumlah stok** |
| − / + (quantity steppers) | **− / +** |
| Category (optional) | **Kategori (tidak wajib)** |
| ➕ New category… | ➕ **Kategori baru…** |
| Notes (optional) | **Catatan (tidak wajib)** |
| 💾 Save Product | 💾 **Simpan Produk** |
| Please enter a product name. | **Mohon isi nama produk.** |
| Product saved ✓ | **Produk tersimpan ✓** |
| Leave without saving? | **Keluar tanpa menyimpan?** |
| Keep editing | **Lanjut mengisi** |
| Leave | **Keluar** |

## Screen 4 — Product Details

| English | Indonesian |
|---|---|
| Price | **Harga** |
| In stock | **Stok** |
| ⚠ Only a few left | ⚠ **Tinggal sedikit** |
| Barcode | **Barcode** |
| No barcode | **Tidak ada barcode** |
| Category | **Kategori** |
| Notes | **Catatan** |
| ✏️ Edit Product | ✏️ **Ubah Produk** |
| 🗑 Delete Product | 🗑 **Hapus Produk** |

## Screen 5 — Barcode Scanner

| English | Indonesian |
|---|---|
| Scan a Barcode (title) | **Pindai Barcode** |
| Point the camera at the barcode. | **Arahkan kamera ke barcode.** |
| 🔦 Light on/off | 🔦 **Lampu nyala/mati** |
| ⌨️ Type barcode instead | ⌨️ **Ketik barcode saja** |
| The app needs the camera to scan barcodes. | **Aplikasi memerlukan kamera untuk memindai barcode.** |
| Allow | **Izinkan** |
| Not now | **Nanti saja** |
| Open app settings | **Buka pengaturan aplikasi** |
| Barcode added ✓ | **Barcode ditambahkan ✓** |

## Screen 6 — Product Not Found

| English | Indonesian |
|---|---|
| This barcode isn't in your store yet. | **Barcode ini belum ada di toko Anda.** |
| ➕ Add it now | ➕ **Tambahkan sekarang** |
| 🔍 Scan again | 🔍 **Pindai lagi** |

## Delete Confirmation dialog

| English | Indonesian |
|---|---|
| Delete this product? | **Hapus produk ini?** |
| You are about to delete "{name}". This can't be undone. | **Anda akan menghapus "{name}". Ini tidak bisa dibatalkan.** |
| Cancel | **Batal** |
| 🗑 Yes, delete | 🗑 **Ya, hapus** |
| Product deleted | **Produk dihapus** |

## Backup / Export (F3)

| English | Indonesian |
|---|---|
| 💾 Backup | 💾 **Cadangkan** |
| Save backup (share-sheet action) | **Simpan cadangan** |
| produk-backup-YYYYMMDD.csv | (file name — unchanged) |

---

## Implementation note

All strings externalized in `res/values/strings.xml` (default = Indonesian). Currency via
`NumberFormat` with `Locale("id","ID")` → thousands with period, no decimals (`Rp 5.000`).
