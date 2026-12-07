# ComPOS (Composed Point of Sale) — Kopi Kenangan (Client-Tier Phase 1)

Fondasi aplikasi desktop **Java Swing** berbasis arsitektur **3-Tier Realtime (MVC + SwingWorker + FlatLaf + MigLayout + WebSocket)** untuk kebutuhan Tugas Besar Pemrograman Berorientasi Objek.

## Struktur Paket Modular (Anti-Konflik Git)
- `src/ComPosApp.java` — Entry point aplikasi (FlatLaf + ThemeConfig + MainFrame/LoginFrame).
- `src/common/` — Konfigurasi (`AppConfig`), tema Sand/Terracotta/Cobalt (`ThemeConfig`, `RoundedPanel`), `WrapLayout`, `UserSession`, serta klien HTTP & WebSocket (`ApiClient`, `WebSocketClientHandler`).
- `src/model/`, `src/view/`, `src/controller/`, `src/worker/`, `src/api/` — Dipisahkan per peran (`auth`, `kasir`, `barista`, `manager`) sehingga rekan tim Barista & Manager dapat bekerja paralel pada paket masing-masing tanpa konflik merge.

## Cara Compile & Menjalankan
### Melalui Terminal (PowerShell)
```powershell
if (Test-Path bin) { Remove-Item -Recurse -Force bin }
New-Item -ItemType Directory -Path bin | Out-Null
$files = Get-ChildItem -Path src -Filter *.java -Recurse | ForEach-Object { $_.FullName }
javac -encoding UTF-8 -cp "lib/*" -d bin $files
java -cp "bin;lib/*" ComPosApp
```

Untuk memulai dari form login:
```powershell
java -cp "bin;lib/*" ComPosApp --login
```

## Akun Demo (Sesuai Studi Kasus Excel)
- **Kasir:** `kasir` / `kasir123` (`Neza Shendio Nugraha`)
- **Barista:** `barista` / `barista123` (`Yasy'fa Syaidul Al Mubin`)
- **Manager:** `manager` / `manager123` (`Naufal Nur Adli Hidayat`)

## Fitur Kasir (Phase 1 Utuh)
- **Terminal Kasir:** 12 menu Kopi Kenangan sesuai dataset Excel (`Coffee`, `Non-Coffee`, `Freezy`, `Food`), pencarian cepat (`F2`), filter kategori, badge stok dinamis, modal kustomisasi adaptif (`Regular`/`Large` harga eksak per menu, `Ice`/`Hot` untuk minuman, `Standard` untuk makanan), keranjang belanja, pembayaran **Tunai** (kalkulasi kembalian real-time) & **QRIS** (nominal pas), tombol **Bayar & Kirim ke Barista** (`F9`), dan dialog cetak/simpan struk.
- **Riwayat Transaksi:** Memuat 3 transaksi awal Excel + transaksi baru dari kasir, filter Nomor Nota, Metode Pembayaran, Rentang Tanggal (`dd/MM/yyyy`), pagination, dan aksi lihat/cetak ulang Struk.
