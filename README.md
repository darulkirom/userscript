# streak-tiktok

Aplikasi Android untuk kirim DM TikTok otomatis harian ke satu teman (menjaga streak).

- Pengiriman lewat WebView desktop (tiktok.com/messages) dengan cookie akun sendiri.
- Jadwal harian pakai WorkManager, ada retry 2x (tiap 30 menit) kalau gagal.
- Selector elemen halaman bisa diubah di aplikasi kalau TikTok mengubah tampilan.
- Build: GitHub Actions (artifact `streak-tiktok-debug`).
