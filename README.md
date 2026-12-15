# userscript

Userscript (format Tampermonkey/Violentmonkey) untuk kirim 1 DM TikTok otomatis ke satu teman, maksimal 1x per hari — dipakai di browser yang punya fitur custom script (misalnya lewat ekstensi Tampermonkey/Violentmonkey, atau fitur "custom script" di browser seperti 1DM kalau tersedia).

## Cara pakai

1. **Install user script manager** di browser kamu (kalau browsernya sendiri belum punya fitur ini bawaan):
   - Tampermonkey (paling umum, tersedia untuk sebagian besar browser Chromium/Firefox)
   - Violentmonkey (alternatif open-source)
   - Kalau pakai 1DM dan punya fitur custom script sendiri, cek dokumentasi/menu custom script di 1DM — formatnya kemungkinan kompatibel karena ini pakai header standar `==UserScript==`.

2. **Buka file `tiktok-dm.user.js`**, salin isinya, buat script baru di manager tadi, paste, lalu **edit bagian KONFIGURASI** di atas:
   ```js
   const FRIEND_USERNAME = 'username_teman'; // tanpa @
   const MESSAGES = ['🔥'];
   const RANDOM = false;
   ```

3. **Harus sudah login TikTok di browser yang sama** (cookie session browser itu sendiri yang dipakai, bukan cookie yang ditempel manual) — ini beda dari pendekatan WebView sebelumnya yang butuh suntik cookie manual.

4. Simpan script, aktifkan.

## Cara kerja

- Script jalan otomatis tiap kali halaman `tiktok.com` dibuka (`@match https://www.tiktok.com/*`).
- Cek dulu lewat `localStorage` apakah hari ini sudah pernah kirim — kalau sudah, tidak ngapa-ngapain (jadi aman dibuka berkali-kali sehari, tidak akan double-send).
- Kalau belum dan kamu sedang di halaman profil teman, otomatis klik tombol "Message".
- Kalau belum di halaman profil teman sama sekali, otomatis diarahkan ke sana dulu.
- Setelah di halaman chat, otomatis ketik pesan dan klik kirim.
- Semua proses tercatat di Console browser (buka DevTools → Console, cari log berawalan `[stk-userscript]`) buat debug kalau macet.

## PENTING — soal "otomatis setiap hari"

Userscript **hanya berjalan kalau halaman TikTok benar-benar dibuka** di browser tersebut. Scriptnya sendiri tidak bisa membuka browser atau membuka tab dengan sendirinya. Jadi supaya benar-benar jalan tanpa kamu pencet apa-apa tiap hari, salah satu dari ini harus terjadi:

- Browser/app (1DM dll) punya fitur jadwal buka-URL otomatis → arahkan ke `https://www.tiktok.com/@username_teman` setiap hari, script ini yang ambil alih begitu halaman kebuka.
- Atau kamu buka tiktok.com sendiri sekali sehari (semi-otomatis) — script yang urus sisanya (ketik + kirim), kamu tidak perlu ngetik manual.

Kalau butuh yang 100% jalan sendiri tanpa perlu halaman dibuka sama sekali, itu butuh background service asli (seperti app Android dengan WorkManager yang dipakai sebelumnya), bukan userscript.

## Kalau selector berubah

TikTok bisa ganti atribut `data-e2e` sewaktu-waktu. Kalau script berhenti kerja, buka DevTools → Console, cek log terakhir sebelum macet, lalu cari selector baru lewat Elements/inspect element di browser, update bagian `PROFILE_BTN_SEL`, `INPUT_SEL`, atau `SEND_SEL` di script.
