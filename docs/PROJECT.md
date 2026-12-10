# Moka: dokumen proyek

Dec 10, 2026 · @Gilang

## Ringkasan

Moka ("Mobile Klip-Klop") adalah aplikasi Android native yang melakukan semua hal yang dilakukan Klip-Klop web, tetapi sepenuhnya di HP: tempel atau bagikan link YouTube, TikTok, atau Instagram, tonton, pilih awal dan akhir, lalu simpan potongannya sebagai MP4 atau audio (MP3, M4A, OGG, OPUS). Tidak ada server, tidak ada akun, tidak ada kredit, dan tidak butuh proxy, karena semua request keluar dari IP HP sendiri.

Status per 10 Des 2026: perencanaan. Dokumen ini dan mockup sedang dibuat, kode belum ditulis, repo belum ada.

| Hal | Nilai |
| --- | --- |
| Nama app | Moka |
| Package | `dev.pambudi.moka` |
| Repo (rencana) | `GilangPambudi/moka` |
| Platform | Android 10 (API 29) ke atas, arm64-v8a |
| Bahasa UI | Inggris (default), Indonesia tersedia |
| Sumber fitur | Klip-Klop web, repo `GilangPambudi/klip-klop` commit `d16d166` (10 Des 2026) |
| Distribusi | APK dari GitHub Actions dan GitHub Release, bukan Play Store |

Keputusan Master (10 Des 2026):

1. Jalur A: persis Klip-Klop, mendukung YouTube, TikTok, dan Instagram, walau APK lebih besar.
2. Nama app Moka, package `dev.pambudi.moka`.
3. Bahasa default Inggris, Indonesia tersedia.
4. Login Instagram di dalam app masuk versi pertama, cookie disimpan hanya di HP.
5. Gaya visual belum dipilih: dibuat dua versi mockup (Violet GDDS dan Mono ala Klip-Klop), Master memilih setelah melihat keduanya.
6. YouTube untuk Klip-Klop web tetap lewat HP M23 dengan Protol; Moka tidak memakai Protol sama sekali.

Cara membaca dokumen ini: PRD menjelaskan apa dan kenapa, SRS menjelaskan bagaimana, FR dan NFR adalah daftar yang harus lulus uji, lalu Spesifikasi UI adalah acuan mockup dan kode. Kalau ada yang bertentangan, urutan yang menang: ucapan Master terbaru, lalu dokumen ini, lalu mockup.

## PRD (Product Requirements)

### Latar belakang

Klip-Klop web (klip.pambudi.dev) jalan di VPS Sumopod. IP datacenter diblokir YouTube, jadi semua request YouTube harus lewat proxy di HP M23 (Protol). Download juga butuh login Discord dan kredit, karena server dipakai orang lain. Untuk pemakaian pribadi Master di HP, semua lapisan itu hanya menambah titik gagal.

### Masalah

1. Di HP, Master harus buka browser, login Discord, dan bergantung pada VPS, proxy HP, serta kuota kredit untuk memotong satu video.
2. Kalau VPS atau proxy mati, Klip-Klop tidak bisa dipakai sama sekali.
3. Hasil potongan harus diunduh dua kali: server mengunduh dari YouTube, lalu HP mengunduh dari server.

### Tujuan

1. Memotong dan menyimpan klip dari YouTube, TikTok, dan Instagram sepenuhnya di HP, tanpa server.
2. Alur dari "Bagikan" di app YouTube sampai file tersimpan: paling banyak 4 ketukan.
3. Semua fitur pemotongan Klip-Klop web ada (lihat peta fitur).
4. Ringan saat jalan: diam di latar belakang tidak memakai CPU, tidak ada service yang hidup kalau tidak ada download.

### Bukan tujuan (v1)

- Akun, login Discord atau Google, kredit, batas kuota, panel admin.
- Link share sementara dan Open Graph (diganti tombol Bagikan bawaan Android).
- Download playlist, siaran langsung, atau banyak video sekaligus.
- Edit video lanjutan (teks, filter, gabung klip).
- Rilis di Play Store (kebijakan Play hampir pasti menolak app pengunduh YouTube).
- iOS.

### Pengguna

Master sendiri, di Samsung Galaxy M23 dan S21 FE. Paham teknis, sering memotong video YouTube miliknya sendiri (termasuk unlisted, karena file asli Doksli hilang) dan video TikTok atau Instagram untuk konten.

### Skenario utama

1. **Bagikan dari YouTube.** Master menonton di app YouTube, ketuk Bagikan lalu Moka. Moka terbuka di layar Klip, video langsung dimuat, Master menggeser penanda awal dan akhir, ketuk Unduh. Notifikasi menunjukkan progres, lalu file muncul di Riwayat dan galeri.
2. **Tempel link.** Master menyalin link TikTok, membuka Moka. Chip "Tempel link dari clipboard" muncul, satu ketukan memuat video.
3. **Ambil audio.** Master memilih format MP3, kualitas otomatis "Terbaik", nama file berakhiran `-audio`. File masuk ke folder Musik.
4. **Link dengan waktu.** Link `youtu.be/...?t=754` dimuat, snackbar menawarkan "Pakai 12:34 sebagai Awal" dengan Urungkan, sama seperti Klip-Klop web.
5. **Instagram privat atau minta login.** Moka menampilkan error "Instagram minta login" dengan tombol Masuk. Master login lewat WebView di dalam app sekali, lalu video dimuat ulang.
6. **yt-dlp rusak karena YouTube berubah.** Master membuka Setelan, Mesin, ketuk Perbarui yt-dlp. Tanpa perlu APK baru.

### Metrik sukses

| Metrik | Target |
| --- | --- |
| Klip YouTube 1 menit 720p, dari ketuk Unduh sampai tersimpan, WiFi rumah | di bawah 30 detik di M23 |
| Muat info video (probe) setelah link masuk | di bawah 6 detik untuk YouTube, 8 detik untuk TikTok/IG |
| Keberhasilan download 20 link uji (10 YouTube, 5 TikTok, 5 IG) | minimal 19 dari 20 |
| Akurasi potong | awal dan akhir meleset paling banyak 0,1 detik dari yang dipilih |
| Ukuran APK arm64-v8a | di bawah 60 MB (target 45 MB) |
| Ketukan dari Bagikan sampai Unduh | paling banyak 4 |

### Ruang lingkup v1

Masuk: muat dari link atau Bagikan, deteksi platform otomatis dan manual, pemutar dengan kontrol khas Klip-Klop, pilih rentang (slider, tiga kotak HH:MM:SS, tombol ambil dari posisi pemutar), tawaran waktu dari link, nama file otomatis, format dan kualitas, pratinjau rentang, download di latar belakang dengan notifikasi, riwayat (putar, bagikan, buka dengan, hapus), login Instagram, perbarui yt-dlp, setelan tampilan (tema, warna, gaya navbar, urutan tab, sembunyikan navbar, bahasa).

### Peta fitur Klip-Klop web ke Moka

| Fitur Klip-Klop web | Di Moka | Alasan |
| --- | --- | --- |
| Tempel URL, auto-load saat link valid | Tetap | Ditambah chip clipboard dan intent Bagikan |
| Deteksi platform otomatis + pilih manual (YouTube, TikTok, Instagram) | Tetap | Logika `parseLink` diport ke Kotlin, termasuk pola link pendek |
| Probe yt-dlp: judul, durasi, daftar resolusi, URL pratinjau | Tetap | Jalan di HP, bukan di server |
| Pratinjau non-YouTube diunduh ke server dulu | Berubah | ExoPlayer memutar URL langsung dengan header dari yt-dlp, tidak perlu file pratinjau |
| Pemutar: play besar di tengah, mundur 5 dtk, stop, maju 5 dtk, waktu, bisu, layar penuh, pita rentang | Tetap | Ditulis ulang dengan Media3 ExoPlayer |
| Awal dan Akhir tiga kotak HH:MM:SS, pilih semua saat fokus | Tetap | Ditambah slider dua pegangan dan tombol "Ambil dari pemutar" |
| Auto-pause di waktu Akhir | Tetap |  |
| Tawaran `t=` dari link + Urungkan | Tetap |  |
| Nama file otomatis `Judul-75s-1080p` / `-audio`, bisa diubah | Tetap | Aturan sanitasi yang sama |
| Format MP4, MP3, M4A, OGG, OPUS | Tetap |  |
| Kualitas: daftar resolusi, "Terbaik" untuk audio, default dari setelan | Tetap | Default resolusi pindah ke Setelan |
| Tombol Preview (putar dari Awal) | Tetap |  |
| Download dengan `--download-sections` | Berubah | yt-dlp ambil potongan dengan bantalan, lalu Media3 Transformer memotong tepat (lihat SRS) |
| Tab Downloads: nama, ukuran, kedaluwarsa, Preview, Copy link, Download, Delete | Berubah | Riwayat lokal: Putar, Bagikan, Buka dengan, Hapus. Tidak ada kedaluwarsa |
| Open folder | Berubah | "Lihat di galeri" / buka folder Moka di app File |
| Login Discord/Google, kredit, unlimited/banned/admin, riwayat per akun | Dibuang | Tidak ada server dan hanya satu pengguna |
| Link share sementara `/api/d/[token]` | Dibuang | Diganti sheet Bagikan Android |
| Halaman config admin, proxy, cookie YouTube, IP diblokir, maintenance, rate limit | Dibuang | Urusan server |
| Endpoint internal untuk Sarah | Dibuang | Tetap di versi web |
| Tema mono dan neon | Berubah | Dua kandidat skin (Violet GDDS, Mono), Master memilih |
| Gambar OG | Dibuang | Tidak ada halaman publik |

## SRS (Software Requirements)

Moka adalah satu app Kotlin + Jetpack Compose yang membawa mesinnya sendiri: Python 3.13 (lewat Chaquopy) untuk menjalankan yt-dlp, QuickJS untuk tantangan JavaScript YouTube, ffmpeg kecil untuk audio, dan Media3 untuk memutar serta memotong video. Semua berjalan di dalam proses app; tidak ada server.

### Arsitektur

Empat lapisan, dari atas ke bawah:

1. **UI (Compose).** Tiga tab: Klip, Riwayat, Setelan. Satu `MainActivity` dengan `HorizontalPager` untuk swipe antar tab, plus layar penuh untuk pemutar dan WebView login Instagram.
2. **ViewModel dan state.** `ClipViewModel` (link, info video, rentang, format), `HistoryViewModel`, `SettingsViewModel`. State berbentuk `StateFlow`, tahan rotasi dan proses mati.
3. **Domain.** `LinkParser` (port `parseLink`), `Prober`, `ClipJobRunner`, `FilenameBuilder`, `EngineUpdater`, `InstagramSession`.
4. **Mesin dan sistem.** Chaquopy + yt-dlp + yt-dlp-ejs, QuickJS-ng, ffmpeg, Media3 ExoPlayer dan Transformer, WorkManager, Room, DataStore, MediaStore.

&#91;embedded content: arsitektur Moka · 4 lapisan dalam satu app\]

Lapisan mesin (bawah) menggantikan server Klip-Klop; setiap lapisan hanya memanggil lapisan di bawahnya.

### Kenapa bukan youtubedl-android

Library youtubedl-android (dipakai Seal dan YTDLnis) masih membawa Python 3.8 menurut README-nya, sedangkan yt-dlp sekarang butuh Python 3.10 ke atas dan sudah membuang 3.9. Selain itu, sejak yt-dlp 2025.11.12, YouTube butuh runtime JavaScript eksternal plus komponen yt-dlp-ejs; tanpa itu muncul "No supported JavaScript runtime could be found" dan banyak format hilang. Fork Seal yang masih jalan di Oktober 2026 menyelesaikannya dengan membawa QuickJS-ng sebagai `libqjs.so` dan mengopernya lewat `--js-runtimes`. Moka memakai pola yang sama, tetapi menjalankan yt-dlp di Python 3.13 lewat Chaquopy (pola app `zencd/yt-dlp-android`).

Keputusan ini diuji dulu di Iterasi 0. Kalau ternyata youtubedl-android versi terbaru sudah membawa Python modern, Moka boleh pindah ke sana; kriteria pilihnya ada di Rencana iterasi.

### Komponen

| Komponen | Tugas |
| --- | --- |
| `LinkParser` | Port `parseLink` Klip-Klop: kenali host YouTube, TikTok, Instagram, ambil kunci video (`youtube:<11 char>`, `tiktok:<id>`, `instagram:<shortcode>`), dan baca `t=` YouTube. Murni Kotlin, diuji unit dengan kasus dari `scripts/platforms.test.mjs` dan `youtube.test.mjs` |
| `PyEngine` | Satu-satunya pintu ke Python. Menjalankan `moka_engine.py` (probe, download, versi) di thread `Dispatchers.IO`, mengubah progress hook menjadi `Flow<Progress>`, dan membatalkan dengan menaikkan flag yang dicek di hook |
| `moka_engine.py` | Skrip Python kecil di `app/src/main/python`. Memanggil `yt_dlp.YoutubeDL` dengan opsi dict, bukan baris perintah. Mengembalikan JSON |
| `Prober` | Probe sekali per link: judul, durasi, thumbnail, daftar tinggi video, format pratinjau, header HTTP. Hasil di-cache di memori 30 menit per kunci video |
| `PreviewSourceFactory` | Membuat `MediaSource` ExoPlayer: progresif MP4 bila ada, kalau tidak gabungan video-saja + audio-saja (`MergingMediaSource`), selalu dengan header dari yt-dlp |
| `ClipJobRunner` | `CoroutineWorker` WorkManager. Jalankan download, potong tepat, konversi audio, simpan ke MediaStore, tulis Room. Foreground dengan notifikasi progres |
| `Trimmer` | Media3 Transformer: potong tepat dari file berbantalan, trim optimization untuk H.264, keluaran MP4 H.264 + AAC |
| `AudioEncoder` | ffmpeg: potong tepat dan encode ke MP3 (libmp3lame), OGG (libvorbis), OPUS (libopus), atau salin ke M4A |
| `FilenameBuilder` | Port `buildFilename` dan `sanitizeFilename`: `Judul_Pakai_Garis-75s-1080p`, `-full`, `-audio`, maksimal 200 karakter, tambah `  (2) ` kalau nama sudah ada |
| `EngineUpdater` | Unduh wheel yt-dlp dan yt-dlp-ejs terbaru dari PyPI ke `files/py-updates/<versi>`, diprioritaskan di `sys.path` saat Python mulai berikutnya. APK tidak berubah |
| `InstagramSession` | WebView login Instagram, ambil cookie dari `CookieManager`, tulis `cookies.txt` format Netscape di `noBackupFilesDir`, hapus saat keluar |
| `ClipRepository` | Room (`clips`, `jobs`) + MediaStore |
| `SettingsStore` | DataStore Preferences |

### Alur kerja utama: dari link sampai file

1. **Link masuk** lewat intent Bagikan (`ACTION_SEND`, `text/plain`), tempel manual, atau chip clipboard. `LinkParser` menolak link yang tidak didukung dengan pesan di bawah kolom.
2. **Probe.** `Prober` memanggil `extract_info(url, download=False)` dengan `--js-runtimes quickjs:<path libqjs.so>`, cookie Instagram bila ada, dan `noplaylist`. Hasil: judul, durasi, `heights` urut turun, format pratinjau, header.
3. **Pratinjau.** ExoPlayer memutar sumber dari langkah 2. Pita rentang di progress bar mengikuti Awal dan Akhir. Saat diputar dan posisi melewati Akhir, pemutar berhenti (cek tiap 250 ms).
4. **Unduh ditekan.** ViewModel membuat baris `jobs` lalu mengantrekan `ClipJobRunner` (unik per kunci video + rentang + format, `ExistingWorkPolicy.KEEP`).
5. **Ambil potongan berbantalan.** yt-dlp `download_ranges` dari `max(0, Awal − 3 dtk)` sampai `min(durasi, Akhir + 3 dtk)`, tanpa `force_keyframes_at_cuts`, jadi tidak ada encode ulang di yt-dlp. Format video: `bv*[vcodec^=avc1][height<=H]+ba[ext=m4a]/bv*[height<=H]+ba/b[height<=H]`, digabung ke MP4. Audio: `ba[ext=m4a]/ba/b` (catatan Klip-Klop: opus webm mengabaikan waktu Awal saat dipotong).
6. **Potong tepat.**
   1. Video: Transformer dengan `ClippingConfiguration` (Awal − awal bantalan sampai Akhir − awal bantalan) dan trim optimization. Bila video sumber bukan H.264 (VP9, AV1), Transformer decode lalu encode H.264 dengan encoder hardware.
   2. Audio: ffmpeg `-ss` dan `-to` sesudah `-i` (akurat), encode sesuai format, kualitas tertinggi (`-q:a 0` MP3, `-q:a 8` Vorbis, `-b:a 160k` Opus, salin untuk M4A).
   3. Awal dan Akhir sama-sama 0: unduh penuh tanpa bantalan dan tanpa langkah potong.
7. **Simpan.** File ditulis ke MediaStore dengan `IS_PENDING=1`, lalu 0 setelah selesai. Video ke `Movies/Moka`, audio ke `Music/Moka`. File sementara di `cacheDir/jobs/<jobId>` dihapus.
8. **Catat.** Baris `clips` dibuat, `jobs` ditandai selesai, notifikasi berubah menjadi "Tersimpan" dengan tombol Putar dan Bagikan.

&#91;embedded content: alur download · 8 langkah, 1 percabangan\]

Langkah 1–3 terjadi di layar; mulai langkah 4 semuanya jalan di latar, jadi app boleh ditutup.

### Antarmuka eksternal

| Antarmuka | Detail |
| --- | --- |
| Intent masuk | `ACTION_SEND` `text/plain` (Bagikan dari YouTube, TikTok, Instagram, browser). Teks diambil URL pertamanya. `ACTION_PROCESS_TEXT` (Could) |
| Intent keluar | `ACTION_SEND` dengan `content://` MediaStore untuk Bagikan; `ACTION_VIEW` untuk Buka dengan |
| Clipboard | Dibaca saat app di depan (`onResume`), hanya kalau isinya link yang didukung dan berbeda dari link terakhir. Android 12+ menampilkan toast sistem "Moka menempel dari clipboard" |
| MediaStore | `MediaStore.Video` dan `MediaStore.Audio`, `RELATIVE_PATH`. Hapus file milik sendiri langsung; file lama setelah install ulang memakai `createDeleteRequest` (API 30+) |
| Jaringan | yt-dlp ke situs sumber dan PyPI (hanya saat Perbarui), ExoPlayer ke URL stream. Tidak ada server Moka |
| Notifikasi | Channel `downloads` (progres, prioritas rendah) dan `results` (selesai atau gagal) |

### Batasan Android

| Batasan | Dampak ke Moka |
| --- | --- |
| minSdk 29 (Android 10) | Scoped storage penuh, tidak perlu izin penyimpanan. Sama dengan Protol |
| targetSdk 36, compileSdk 37 | Sama dengan StreakTok dan Protol |
| Foreground service `dataSync` dan `mediaProcessing` dibatasi total 6 jam per 24 jam di Android 15+ (dihitung terpisah) | Download memakai `dataSync`, langkah Transformer memakai `mediaProcessing` di API 35+. Jauh di bawah batas untuk pemakaian normal. Tangani `onTimeout` dengan menghentikan job dan menandainya gagal |
| Service hanya boleh dimulai dari aksi langsung pengguna | Job hanya dimulai dari tombol Unduh atau aksi notifikasi Coba lagi |
| `POST_NOTIFICATIONS` di Android 13+ | Diminta saat Unduh pertama, bukan saat onboarding. Ditolak tetap boleh download, hanya tanpa notifikasi |
| Binary native harus bisa dieksekusi | `libqjs.so`, `libffmpeg.so`, `libffprobe.so` ditaruh di `jniLibs/arm64-v8a`, `extractNativeLibs=true`, dijalankan dari `nativeLibraryDir`. Semua dibangun dengan alignment 16 KB |
| Clipboard hanya bisa dibaca saat app punya fokus | Chip clipboard dicek di `onResume` dan saat jendela mendapat fokus |
| Hanya arm64-v8a | M23 dan S21 FE sama-sama arm64. APK lebih kecil |

### Izin

| Izin | Kapan | Kalau ditolak |
| --- | --- | --- |
| `INTERNET` | Otomatis | - |
| `POST_NOTIFICATIONS` | Unduh pertama | Download tetap jalan, progres hanya di app |
| `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_DATA_SYNC`, `FOREGROUND_SERVICE_MEDIA_PROCESSING` | Otomatis | - |
| Penyimpanan | Tidak dipakai | - |

### Tech stack

| Bagian | Pilihan | Alasan |
| --- | --- | --- |
| Bahasa, build | Kotlin 2.4.20, AGP 9.5.3, Gradle version catalog | Sama dengan StreakTok, CI sudah terbukti |
| UI | Jetpack Compose, Material 3 1.5.0, Navigation Compose | Material 3 Expressive, sama dengan app Master lain |
| Python | Chaquopy 17.2.0 (CPython 3.13), lisensi MIT | yt-dlp modern butuh Python 3.10+ |
| Pengunduh | yt-dlp (dipin di build, bisa diperbarui di app) + yt-dlp-ejs | Mendukung YouTube, TikTok, Instagram |
| JavaScript | QuickJS-ng (`libqjs.so`) | Runtime JS kecil untuk tantangan YouTube, tanpa Deno |
| ffmpeg | Build statis minimal: demuxer, muxer, bitstream filter, decoder audio, encoder AAC, libmp3lame, libvorbis, libopus. Tanpa codec video, build LGPL | Hanya untuk audio dan gabung, supaya kecil |
| Pemutar dan pemotong | Media3 1.11.1: `exoplayer`, `exoplayer-dash`, `transformer`, `ui-compose-material3` | Hardware, tanpa ffmpeg video |
| Background | WorkManager | Bertahan saat app ditutup |
| Data | Room, DataStore Preferences | Standar dan ringan |
| Gambar | Coil 3 untuk thumbnail |  |
| CI | GitHub Actions: build APK arm64-v8a tiap push ke `main`, rilis untuk tag `v*` | Pola StreakTok dan Protol |

## Functional requirements

Ada 46 FR: 38 Must, 6 Should, 2 Could. Setiap FR punya kriteria terima yang bisa dites di HP, dan menyebut layar tempatnya (kode layar ada di Spesifikasi UI).

### A. Masukan link

| ID | Prioritas | Kebutuhan | Kriteria terima | Layar |
| --- | --- | --- | --- | --- |
| FR-01 | Must | Kolom URL di atas layar Klip. Link yang valid langsung dimuat tanpa tombol | Tempel `https://youtu.be/dQw4w9WgXcQ` → dalam 300 ms pemutar masuk status memuat, keyboard tertutup | K1 |
| FR-02 | Must | Menerima link dari Bagikan (`ACTION_SEND`) | Dari app YouTube, Bagikan → Moka: app terbuka di tab Klip dan memuat video itu, walau app sedang di tab lain atau sedang memuat video lain (video lama diganti) | K1 |
| FR-03 | Must | Chip "Tempel link dari clipboard" | Clipboard berisi link didukung yang belum dimuat → chip muncul di bawah kolom URL dengan animasi masuk 250 ms; ketuk → dimuat; chip tidak muncul untuk link yang sama dua kali | K1 |
| FR-04 | Must | Deteksi platform otomatis memakai aturan `parseLink` Klip-Klop | Semua kasus uji `platforms.test.mjs` lulus di unit test Kotlin; ikon platform di kolom URL berubah sesuai link | K1 |
| FR-05 | Must | Pilih platform manual (Otomatis, YouTube, TikTok, Instagram) | Ketuk ikon platform → menu 4 pilihan dengan tanda centang; link yang jelas milik platform lain mengembalikan pilihan ke platform link itu (perilaku Klip-Klop) | K1 menu |
| FR-06 | Must | Pesan untuk link tidak didukung | Link dengan host lain dan path → teks bantuan merah "This link is not supported" di bawah kolom, tidak ada probe | K1 |
| FR-07 | Should | Tombol hapus isi kolom (ikon X) | Muncul saat kolom berisi; ketuk mengosongkan kolom dan mengembalikan layar ke status kosong | K1 |
| FR-08 | Could | Tampil di menu teks terpilih (`ACTION_PROCESS_TEXT`) | Pilih teks berisi link di app lain → "Moka" ada di menu | Sistem |

### B. Info video dan pemutar

| ID | Prioritas | Kebutuhan | Kriteria terima | Layar |
| --- | --- | --- | --- | --- |
| FR-09 | Must | Probe sekali per link: judul, durasi, thumbnail, daftar resolusi, sumber pratinjau | Selama probe, area pemutar menampilkan indikator bentuk berubah (morph) dan teks "Loading video…"; sukses → snackbar "Video loaded"; kartu info menampilkan judul 2 baris, platform, durasi | K1, K2 |
| FR-10 | Must | Pemutar ExoPlayer 16:9 dengan kontrol khas Klip-Klop | Tombol play bulat besar di tengah saat jeda; ketuk video = play/pause; bar bawah: play/pause, mundur 5 dtk, stop, maju 5 dtk, `posisi / durasi`, bisu, layar penuh; kontrol hilang 3 dtk setelah sentuhan terakhir saat memutar | K2 |
| FR-11 | Must | Pita rentang di progress bar | Bagian Awal–Akhir tampil sebagai pita terang dengan tanda di kedua ujung; bergerak langsung saat Awal atau Akhir diubah | K2 |
| FR-12 | Must | Auto-pause di Akhir | Saat diputar dan posisi ≥ Akhir (Akhir > 0), pemutar berhenti dalam 250 ms | K2 |
| FR-13 | Must | Layar penuh | Ketuk ikon layar penuh → layar penuh landscape dengan kontrol yang sama, tombol kembali sistem keluar dari layar penuh | K6 |
| FR-14 | Should | Gestur ketuk dua kali di sisi kiri/kanan video = mundur/maju 5 dtk | Riak setengah lingkaran dan label "− 5 s" atau "+ 5 s" muncul 600 ms | K2 |

### C. Rentang potong

| ID | Prioritas | Kebutuhan | Kriteria terima | Layar |
| --- | --- | --- | --- | --- |
| FR-15 | Must | Slider rentang dua pegangan di bawah pemutar, memakai durasi video | Geser pegangan Awal → pemutar seek ke titik itu dan kotak Awal ikut berubah; pegangan tidak bisa melewati satu sama lain (jarak minimal 1 dtk); slider otomatis diperbesar ke jendela 3× panjang klip (minimal 60 dtk) dengan label waktu di kedua ujung, tombol "Whole video" / "Zoom" untuk berganti, supaya klip pendek di video panjang tetap bisa digeser | K2 |
| FR-16 | Must | Awal dan Akhir sebagai tiga kotak HH : MM : SS (aturan DESIGN.md Klip-Klop) | Fokus ke kotak memilih seluruh isinya; keyboard angka; nilai di luar durasi dipotong ke durasi saat fokus lepas | K2 |
| FR-17 | Must | Tombol "Ambil dari pemutar" untuk Awal dan Akhir | Ketuk → nilai menjadi posisi pemutar saat ini dibulatkan ke bawah ke detik | K2 |
| FR-18 | Must | Akhir 0 berarti sampai habis; Awal dan Akhir 0 berarti video penuh | Label panjang klip menampilkan "Full video" bila keduanya 0, dan "to the end" bila hanya Akhir 0 | K2 |
| FR-19 | Must | Tawaran waktu dari link YouTube (`t=`, `start=`) | Link `?t=754` → snackbar 12 dtk "This link starts at 12:34" dengan aksi "Use as Start"; diketuk → Awal = 12:34, Akhir direset ke 0 bila ≤ Awal, lalu snackbar "Start set to 12:34" dengan "Undo" 8 dtk | K2 |
| FR-20 | Must | Tombol Pratinjau rentang | Ketuk → seek ke Awal dan putar; berhenti di Akhir (FR-12) | K2 |
| FR-21 | Should | Tombol geser halus ±1 dtk di samping tiap waktu | Tekan sekali = 1 dtk; tahan = ulang tiap 100 ms setelah 400 ms | K2 |
| FR-22 | Must | Validasi rentang | Akhir ≤ Awal (dan Akhir ≠ 0) → kotak Akhir bergaris merah, teks "End must be after Start", tombol Unduh nonaktif | K2 |

### D. Keluaran

| ID | Prioritas | Kebutuhan | Kriteria terima | Layar |
| --- | --- | --- | --- | --- |
| FR-23 | Must | Nama file otomatis dari judul, panjang klip, resolusi | Judul "Rapat Akhir Tahun 2025!", 75 dtk, 1080p → `Rapat_Akhir_Tahun_2025-75s-1080p`; audio → `...-75s-audio`; penuh → `-full-`; nama ikut berubah sampai pengguna mengetik sendiri | K2 |
| FR-24 | Must | Nama file bisa diubah, disanitasi seperti `sanitizeFilename` | Karakter di luar `A-Z a-z 0-9 _ -` menjadi `_`; maksimal 200 karakter; kosong → `clip`; nama yang sudah ada → `  (2) `, `  (3) ` | K2 |
| FR-25 | Must | Format: MP4 (Video), MP3, M4A, OGG, OPUS (Audio) | Pilihan dalam segmented/menu dengan dua grup Video dan Audio; mengganti format memperbarui nama file | K2 |
| FR-26 | Must | Kualitas: daftar resolusi dari probe, terurut tinggi ke rendah, plus "Best" | Default = setelan "Default quality" atau resolusi terdekat di bawahnya, atau yang terendah bila tidak ada; format audio → kualitas terkunci "Best" | K2 |
| FR-27 | Must | Perkiraan ukuran file | Teks "≈ 18 MB" di samping tombol Unduh dihitung dari bitrate format × panjang klip; "Unknown size" bila bitrate tidak ada | K2 |

### E. Download dan proses

| ID | Prioritas | Kebutuhan | Kriteria terima | Layar |
| --- | --- | --- | --- | --- |
| FR-28 | Must | Unduh di latar belakang dengan notifikasi progres | Ketuk Unduh → kartu progres muncul di K2 dan notifikasi "Downloading… 34%"; menutup app tidak menghentikan proses | K3, notifikasi |
| FR-29 | Must | Tahap progres terlihat | Kartu progres menampilkan tahap: Downloading (persen, kecepatan, sisa waktu), Cutting, Converting (audio), Saving | K3 |
| FR-30 | Must | Batalkan | Tombol Batal di kartu dan di notifikasi; file sementara dihapus; snackbar "Download cancelled" | K3 |
| FR-31 | Must | Potongan tepat | Klip MP4 dimulai dan berakhir paling jauh 0,1 dtk dari Awal dan Akhir yang dipilih; diputar normal di Galeri Samsung dan WhatsApp | - |
| FR-32 | Must | Simpan ke galeri | Video ke `Movies/Moka`, audio ke `Music/Moka`, langsung terlihat di Galeri dan app musik | - |
| FR-33 | Must | Selesai: snackbar dan notifikasi dengan aksi Putar dan Bagikan | Snackbar "Saved Rapat\_Akhir...mp4" dengan aksi "Play" | K2, notifikasi |
| FR-34 | Should | Antrean | Unduh kedua saat yang pertama berjalan → masuk antrean, terlihat di Riwayat bagian "In progress"; berjalan satu per satu | R1 |
| FR-35 | Must | Gagal: pesan yang bisa dipahami + Coba lagi | Lihat tabel error; notifikasi gagal punya aksi "Retry" | K3, notifikasi |

### F. Riwayat

| ID | Prioritas | Kebutuhan | Kriteria terima | Layar |
| --- | --- | --- | --- | --- |
| FR-36 | Must | Daftar klip tersimpan, terbaru di atas, dikelompokkan Today, Yesterday, Earlier | Tiap baris: thumbnail 16:9 dengan durasi, nama file, platform, format, ukuran, waktu | R1 |
| FR-37 | Must | Putar klip | Ketuk baris → layar detail R2 dengan pemutar memutar file lokal (tanpa pita rentang) | R2 |
| FR-38 | Must | Bagikan, Buka dengan, Hapus | Bagikan → sheet Android; Buka dengan → pemilih app; Hapus → dialog konfirmasi "Delete this clip?" lalu file dan baris hilang, snackbar dengan "Undo" 5 dtk (hapus file ditunda sampai snackbar hilang) | R1 menu, R2 |
| FR-39 | Should | Filter chip: All, Video, Audio | Hitungan di tiap chip; empty state khusus bila filter kosong | R1 |
| FR-40 | Must | File hilang dari luar app | Baris klip yang file-nya sudah dihapus dari Galeri ditandai "File missing" dan hanya bisa dihapus | R1 |
| FR-41 | Should | Buka lagi di editor | Di R2, "Cut again" memuat link asli di K2 dengan rentang yang sama | R2 |

### G. Setelan dan mesin

| ID | Prioritas | Kebutuhan | Kriteria terima | Layar |
| --- | --- | --- | --- | --- |
| FR-42 | Must | Login dan keluar Instagram | S1 "Instagram" → WebView instagram.com; setelah login, baris menampilkan "Signed in as @nama"; Keluar menghapus cookie | S2 |
| FR-43 | Must | Perbarui yt-dlp dari app | S1 "Engine" menampilkan versi yt-dlp, yt-dlp-ejs, QuickJS, ffmpeg; "Update yt-dlp" mengunduh versi terbaru dan menampilkan "Updated to 2026.12.08"; "Reset to bundled" kembali ke versi bawaan APK | S3 |
| FR-44 | Must | Setelan tampilan: tema (System, Light, Dark), warna (Violet, Wallpaper), gaya navbar (4 gaya), urutan tab (seret), sembunyikan navbar saat scroll, bahasa (English, Indonesia) | Setiap perubahan langsung terlihat tanpa restart | S1, sheet |
| FR-45 | Must | Setelan klip: kualitas default (Best, 1080p, 720p, 480p, 360p), format default, bantalan potong (lihat NFR), simpan ke (Movies/Moka atau Download/Moka) | Nilai dipakai untuk link berikutnya | S1 |
| FR-46 | Could | Hapus cache (thumbnail, file sementara, cache probe) | Menampilkan ukuran cache dan menghapusnya | S1 |

## Non-functional requirements

Semua angka diukur di Samsung Galaxy M23 (Snapdragon 750G, 6 GB RAM, Android 14 atau lebih baru), build release arm64-v8a.

| ID | Area | Kebutuhan | Target dan cara ukur |
| --- | --- | --- | --- |
| NFR-01 | Ukuran | APK arm64-v8a kecil | ≤ 60 MB, target 45 MB. Diukur dari artefak CI. Ukuran per komponen dicatat di log checkpoint |
| NFR-02 | Ukuran terpasang | Setelah Python dibongkar | ≤ 200 MB termasuk data app (Pengaturan → Aplikasi → Moka) |
| NFR-03 | Mulai dingin | Layar Klip tampil | ≤ 1,0 dtk ke frame pertama. Python tidak dimulai saat app dibuka, baru saat probe pertama |
| NFR-04 | Mulai Python | Probe pertama setelah app dibuka | Python siap ≤ 2,5 dtk; probe berikutnya tanpa biaya ini |
| NFR-05 | Persiapan pertama | Bongkar Python saat pertama kali | ≤ 15 dtk, dijalankan di layar Selamat datang dengan progres |
| NFR-06 | Diam | Tidak ada kerja di latar belakang tanpa download | 0 service aktif, 0 wakelock, tidak ada job berkala. Dicek dengan `adb shell dumpsys activity services` |
| NFR-07 | RAM | Saat edit dan memutar 1080p | PSS ≤ 350 MB; saat Python aktif ≤ 450 MB |
| NFR-08 | Baterai | Download klip 1 menit 720p | ≤ 1% baterai M23 |
| NFR-09 | Kecepatan | Lihat Metrik sukses PRD | Klip 1 menit 720p ≤ 30 dtk di WiFi rumah |
| NFR-10 | Akurasi potong | Awal dan Akhir | ± 0,1 dtk, dicek dengan `ffprobe` pada 10 klip uji |
| NFR-11 | Bantalan | Ambil potongan berbantalan sebelum potong tepat | Default 3 dtk tiap sisi, setelan 1–10 dtk. Cukup untuk keyframe YouTube yang umumnya ≤ 2–5 dtk |
| NFR-12 | Kualitas | Tidak ada encode ulang yang tidak perlu | Sumber H.264 + AAC hanya di-encode ulang di GOP pertama (trim optimization). Audio M4A disalin tanpa encode |
| NFR-13 | Offline | Tanpa internet | Riwayat, putar, bagikan, hapus, dan setelan tetap jalan. Muat link menampilkan error jaringan yang jelas |
| NFR-14 | Privasi | Tidak ada data keluar selain ke situs sumber dan PyPI | Tanpa analitik, tanpa crash reporter pihak ketiga. Cookie Instagram di `noBackupFilesDir`, tidak ikut backup, dihapus saat Keluar |
| NFR-15 | Keandalan | Proses mati di tengah download | Job tercatat di Room. Saat app dibuka lagi, job ditandai "Interrupted" dengan Coba lagi; file sementara dibersihkan |
| NFR-16 | Keandalan | Mesin rusak setelah update yt-dlp | "Reset to bundled" selalu tersedia dan tidak butuh internet |
| NFR-17 | Aksesibilitas | TalkBack dan ukuran target | Semua tombol ikon punya `contentDescription`; target sentuh ≥ 48 dp; kontras teks ≥ 4,5:1 di kedua tema |
| NFR-18 | Gerak | Hormati "Hapus animasi" sistem | Bila `ANIMATOR_DURATION_SCALE` = 0, semua transisi langsung |
| NFR-19 | Lokalisasi | Inggris default, Indonesia lengkap | Semua string di `values/` dan `values-in/`, dihasilkan dari satu sumber seperti `tools/gen_strings.py` StreakTok; tidak ada string tertanam di kode |
| NFR-20 | Layar | Ukuran layar | Rapi di 360 dp sampai 412 dp lebar, tema terang dan gelap, font sistem sampai 1,3×. Android 17 tidak boleh mengunci orientasi, jadi layout landscape untuk K2 tetap disediakan |
| NFR-21 | Keamanan | Binary native | `libqjs.so` dan `libffmpeg.so` dibangun dari sumber di CI dengan skrip yang bisa diulang; hash dicatat di README |
| NFR-22 | Lisensi | Kepatuhan | Moka MIT. ffmpeg build LGPL (tanpa GPL), QuickJS-ng MIT, Chaquopy MIT, yt-dlp Unlicense. Halaman "Open source licenses" di Setelan |

## Model data

Moka menyimpan tiga jenis data: riwayat dan job di Room (`moka.db`), setelan di DataStore, dan file hasil di MediaStore. Tidak ada data di luar HP.

### Room: tabel `clips`

Satu baris per file yang berhasil disimpan.

| Kolom | Tipe | Catatan |
| --- | --- | --- |
| `id` | INTEGER PK autoincrement |  |
| `video_key` | TEXT NOT NULL | `youtube:dQw4w9WgXcQ`, dari `LinkParser` |
| `source_url` | TEXT NOT NULL | URL yang dinormalisasi |
| `platform` | TEXT NOT NULL | `youtube`, `tiktok`, `instagram` |
| `title` | TEXT NOT NULL | Judul asli dari probe |
| `file_name` | TEXT NOT NULL | Nama tampil dengan ekstensi, mis. `Rapat_Akhir-75s-1080p.mp4` |
| `media_uri` | TEXT NOT NULL | `content://media/external/video/media/1234` |
| `relative_path` | TEXT NOT NULL | `Movies/Moka/` atau `Music/Moka/` |
| `format` | TEXT NOT NULL | `mp4`, `mp3`, `m4a`, `ogg`, `opus` |
| `height` | INTEGER NULL | Tinggi video nyata hasil, null untuk audio |
| `start_ms` | INTEGER NOT NULL | 0 bila dari awal |
| `end_ms` | INTEGER NOT NULL | 0 bila sampai akhir |
| `duration_ms` | INTEGER NOT NULL | Panjang file hasil |
| `size_bytes` | INTEGER NOT NULL |  |
| `thumbnail_path` | TEXT NULL | `files/thumbs/<id>.webp`, 320 × 180 |
| `created_at` | INTEGER NOT NULL | epoch ms |
| `missing` | INTEGER NOT NULL DEFAULT 0 | 1 bila file tidak ditemukan saat dicek (FR-40) |

Indeks: `created_at DESC`, `video_key`.

### Room: tabel `jobs`

Satu baris per permintaan Unduh, termasuk yang gagal. Dipakai untuk antrean, pemulihan setelah proses mati, dan Coba lagi.

| Kolom | Tipe | Catatan |
| --- | --- | --- |
| `id` | TEXT PK | UUID, sama dengan id WorkManager |
| `video_key`, `source_url`, `platform`, `title` | TEXT | Seperti `clips` |
| `start_ms`, `end_ms` | INTEGER |  |
| `format` | TEXT |  |
| `height` | INTEGER NULL | null = Best |
| `file_base` | TEXT | Nama tanpa ekstensi, sudah disanitasi |
| `state` | TEXT | `queued`, `downloading`, `cutting`, `converting`, `saving`, `done`, `failed`, `cancelled`, `interrupted` |
| `progress` | REAL | 0.0–1.0 untuk tahap saat ini |
| `error_code` | TEXT NULL | Kode dari tabel error, mis. `E_LOGIN_REQUIRED` |
| `error_detail` | TEXT NULL | Baris terakhir log yt-dlp, untuk "Copy details" |
| `clip_id` | INTEGER NULL | FK ke `clips.id` saat selesai |
| `created_at`, `updated_at` | INTEGER |  |

Job `done` dan `cancelled` dihapus otomatis setelah 7 hari; `failed` disimpan sampai pengguna menghapus atau mencoba lagi.

### DataStore: `settings`

| Kunci | Tipe | Default | Dipakai oleh |
| --- | --- | --- | --- |
| `theme` | enum | `system` | FR-44 |
| `palette` | enum | `violet` (`violet`, `wallpaper`) | FR-44 |
| `skin` | enum | belum diputuskan (`gdds`, `mono`) | Keputusan Master |
| `language` | enum | `en` (`en`, `in`) | FR-44 |
| `nav_style` | enum | `pill` (`classic`, `pill`, `pill_label`, `pill_center`) | FR-44 |
| `tab_order` | string list | `clip,history,settings` | FR-44 |
| `nav_autohide` | boolean | `true` | FR-44 |
| `default_height` | int | `1080` (0 = Best) | FR-26, FR-45 |
| `default_format` | enum | `mp4` | FR-45 |
| `cut_padding_s` | int | `3` | NFR-11 |
| `video_dir` | enum | `movies` (`movies`, `download`) | FR-45 |
| `engine_override` | string | kosong (= bawaan APK) | FR-43 |
| `ig_username` | string | kosong | FR-42 |
| `last_loaded_url` | string | kosong | FR-03 |
| `onboarded` | boolean | `false` | O1 |

### File

| Lokasi | Isi | Umur |
| --- | --- | --- |
| `Movies/Moka/` atau `Download/Moka/` | Klip MP4 | Sampai dihapus pengguna |
| `Music/Moka/` | Klip audio | Sampai dihapus pengguna |
| `cacheDir/jobs/<jobId>/` | Potongan berbantalan, file antara | Dihapus saat job selesai, gagal, atau batal; disapu saat app dibuka |
| `cacheDir/probe/` | JSON probe per kunci video | 30 menit |
| `files/thumbs/` | Thumbnail riwayat | Ikut terhapus bersama klip |
| `files/py-updates/<versi>/` | Wheel yt-dlp dan yt-dlp-ejs hasil Perbarui | Versi lama dihapus setelah versi baru lolos tes probe |
| `noBackupFilesDir/ig_cookies.txt` | Cookie Instagram format Netscape | Dihapus saat Keluar |

Nama file mengikuti FR-23 dan FR-24. Bila nama sudah ada di folder tujuan, ditambah `  (2) `, `  (3) `, sama dengan `uniqueBase` Klip-Klop tetapi tanpa awalan pemilik.

## Spesifikasi UI

Moka punya tiga tab (Clip, History, Settings) dalam pager yang bisa di-swipe, satu layar sambutan saat pertama dibuka, dua halaman dorong (detail klip, mesin), satu halaman login Instagram, dan layar penuh pemutar. Pola mengikuti Protol: hierarki dan tata letak gaya StreakTok, navigasi swipe gaya Sheesh, navbar pill gaya Rivy.

### Dua skin (menunggu pilihan Master)

| Aspek | Skin A: Violet GDDS | Skin B: Mono ala Klip-Klop |
| --- | --- | --- |
| Font | Figtree 400–800 | IBM Plex Mono 400, 600 |
| Warna utama | Violet `#6B3FD4` (terang), `#D0BCFF` (gelap) | Hitam `#000000` (terang), putih `#FFFFFF` (gelap) |
| Permukaan | Tonal M3 (`surface`, `surfaceContainer` 5 tingkat) | Datar: latar dan satu tingkat permukaan |
| Bentuk | Kartu 28 dp, baris grup 24/6 dp, tombol penuh bulat | Kartu 8 dp, baris 8 dp, tombol 8 dp |
| Garis | Tanpa garis, pemisah tonal | Garis 2 dp abu (border) di kartu, kolom, tombol sekunder |
| Bayangan | Tidak ada | Tidak ada |
| Pilihan Warna Wallpaper | Ada | Tidak ada (mono tidak ikut wallpaper) |
| Gerak | Sama di kedua skin | Sama di kedua skin |

Tata letak, komponen, teks, dan gerak sama persis di kedua skin; hanya token yang berbeda. Di mockup, skin bisa diganti di Settings → Appearance → Style.

### Daftar layar

| Kode | Layar | Masuk dari |
| --- | --- | --- |
| O1 | Welcome: sambutan + persiapan mesin | Pertama kali dibuka |
| O2 | Share to Moka: cara pakai Bagikan | O1 Next |
| K1 | Clip, kosong | Tab Clip |
| K1m | Menu platform | Ikon platform di kolom URL |
| K2 | Clip, editor (video dimuat) | Link valid, Bagikan, Cut again |
| K3 | Clip, job berjalan | Download |
| K4 | Clip, error | Probe atau job gagal |
| K5 | Sheet format dan kualitas | Baris Output |
| K6 | Layar penuh | Ikon layar penuh |
| R1 | History | Tab History |
| R1m | Menu baris klip | Ikon titik tiga |
| R2 | Clip details | Ketuk baris klip |
| S1 | Settings | Tab Settings |
| S2 | Instagram sign-in | S1 Instagram |
| S3 | Engine | S1 Engine |
| Sheet | Navbar style, Tab order | S1 |
| Dialog | Delete clip, Cut padding, Default quality, Language, Clear cache | Berbagai |

&#91;embedded content: peta navigasi · 3 tab, 9 layar di atasnya\]

Link yang dibagikan selalu membuka tab Clip; halaman lain dibuka di atas tab asalnya dan kembali ke sana dengan tombol Back.

### Kerangka layar utama

Atas ke bawah: status bar sistem (24 dp), isi tab di pager, navbar melayang 16 dp dari bawah dengan handle gestur sistem di bawahnya. Isi bisa di-scroll; navbar sembunyi saat scroll ke bawah bila setelan aktif. Snackbar muncul 12 dp di atas navbar.

### O1 Welcome

- Bentuk "cookie" 120 dp warna `primaryContainer` dengan ikon kurung potong `[ ▶ ]` (logo Moka, turunan logo Klip-Klop).
- Judul "Welcome to Moka" 32/40 sp tebal 700. Isi: "Cut clips from YouTube, TikTok and Instagram right on your phone. No server, no account."
- Tiga baris fitur dalam grup (sudut 24/6): "Share a link from any app", "Exact cuts, video or audio", "Only the download leaves your phone".
- Kartu persiapan mesin: "Preparing engine… 64%" dengan progress linear bergelombang; berubah jadi "Engine ready" dengan centang.
- Tombol bawah: Next (penuh). Aktif walau mesin belum siap; persiapan lanjut di latar.

### O2 Share to Moka

- Ilustrasi mini: kartu meniru sheet Bagikan dengan ikon Moka di baris app.
- Judul "Share, then cut", isi "In YouTube, TikTok or Instagram tap Share, then Moka. Or copy a link and open Moka."
- Tombol: Back (tonal), Get started (penuh). Get started → K1, `onboarded = true`.

### K1 Clip, kosong

1. Header: logo kecil 32 dp + "Moka" 28 sp tebal, sub "Cut a clip" warna `onSurfaceVariant`.
2. Kolom URL (outlined, 56 dp, sudut 16): ikon platform di kiri (tombol menu K1m), placeholder "Paste a YouTube, TikTok or Instagram link", tombol kanan: Paste (ikon) saat kosong, X saat berisi.
3. Chip clipboard (FR-03): "Paste youtu.be/dQw4… from clipboard" dengan ikon clipboard.
4. Kartu kosong 16:9, `surfaceContainer`, ikon gunting-film 48 dp, "Paste or share a link", sub "The video plays here so you can pick a start and an end."
5. Baris "Works with": tiga chip ikon YouTube, TikTok, Instagram (warna netral, bukan logo resmi).
6. "Recent": 3 klip terakhir (thumbnail kecil + nama), ketuk membuka R2.

### K2 Clip, editor

1. Kolom URL tetap di atas (sticky saat scroll? tidak; ikut scroll).
2. Pemutar 16:9 sudut 28 (FR-10, FR-11, FR-12, FR-14).
3. Info: judul 2 baris 18 sp 600, baris meta: chip platform · durasi · "1080p max".
4. Kartu Range: slider dua pegangan selebar kartu dengan pita warna `primary` di antara pegangan dan label waktu di atas pegangan saat diseret; baris Start: label, tiga kotak `00 : 12 : 34`, tombol −1 dan +1, tombol ikon "Use current position"; baris End sama; baris bawah "Clip length 1:15" kiri, tombol teks "Preview" kanan.
5. Kartu Output: kolom Filename (outlined, tombol reset ke otomatis), baris Format (chip MP4 · MP3 · M4A · OGG · OPUS, dua grup dengan pemisah tipis), baris Quality (menu: Best, 1080p, 720p, 480p, 360p; "Best" terkunci untuk audio), teks perkiraan ukuran.
6. Bar aksi lengket di atas navbar: Preview (tonal, ikon + label), Download (penuh, ikon + label, sisa lebar) dengan sub-label "≈ 18 MB".

### K3 Clip, job berjalan

- Kartu progres muncul di bawah pemutar (masuk dari atas 300 ms): ikon tahap, nama tahap ("Downloading", "Cutting", "Converting", "Saving"), progress bergelombang, "34% · 6.2 MB/s · 8 s left", tombol Cancel.
- Tombol Download berubah jadi "Downloading…" nonaktif. Rentang dan Output terkunci (opacity 0.6).
- Selesai: kartu berubah hijau tonal "Saved" 1,5 dtk lalu hilang; snackbar "Saved Rapat\_Akhir-75s-1080p.mp4" dengan aksi "Play".

### K4 Clip, error

Area pemutar berisi ikon peringatan, judul error, pesan, dan tombol sesuai kasus (lihat tabel error): Retry, Sign in to Instagram, Update engine, Copy details.

### K5 Sheet Output (alternatif cepat)

Sheet bawah berisi Format (daftar radio dengan deskripsi: "MP4 · video", "MP3 · works everywhere", "M4A · no re-encode", "OGG · Vorbis", "OPUS · smallest") dan Quality. Dibuka dari ketukan lama tombol Download.

### K6 Layar penuh

Landscape, latar hitam, kontrol putih di atas gradasi, slider rentang tipis di atas bar kontrol, tombol keluar layar penuh.

### R1 History

1. Header "History", sub "12 clips · 486 MB".
2. Chip filter: All 12 · Video 9 · Audio 3.
3. Bagian "In progress" (bila ada job): baris dengan progress melingkar dan Cancel.
4. Grup Today, Yesterday, Earlier. Baris (sudut grup 24/6): thumbnail 96 × 54 sudut 12 dengan badge durasi, nama file 1 baris, meta "YouTube · MP4 1080p · 18.2 MB", jam di kanan atas, ikon titik tiga (R1m: Share, Open with, Cut again, Delete).
5. Empty: ikon riwayat, "No clips yet", "Clips you save show up here."

### R2 Clip details

Top bar: Back, judul "Clip", ikon Delete. Pemutar file lokal (tanpa pita rentang). Nama file 20 sp. Tabel info: Source (judul asli + platform), Range ("12:34 – 13:49"), Format ("MP4 · 1080p · H.264"), Size, Saved to ("Movies/Moka"), Saved ("Today at 14:32"). Tombol: Share (penuh), Open with (tonal), Cut again (tonal).

### S1 Settings

Grup (sudut 24/6), urutan:

1. **Clips**: Default quality (1080p), Default format (MP4), Cut padding (3 s), Save videos to (Movies/Moka).
2. **Accounts**: Instagram ("Not signed in" / "Signed in as @gilang.pambudi").
3. **Engine**: yt-dlp 2026.11.20 · "Up to date" atau "Update available" → S3.
4. **Appearance**: Style (Violet / Mono, hanya selama skin belum diputuskan), Theme (segmented System, Light, Dark), Colours (Violet, Wallpaper), Navbar style (sheet), Tab order (sheet), Hide navbar on scroll (switch), Language.
5. **Storage**: Clear cache (42 MB).
6. **About**: Version 0.1.0 (build 1), Open source licenses, Source code (GitHub).

### S2 Instagram sign-in

Top bar dengan Close dan alamat `instagram.com/accounts/login`, progress tipis saat memuat, WebView penuh. Setelah cookie `sessionid` terdeteksi, halaman tertutup sendiri dan snackbar "Signed in as @nama".

### S3 Engine

Daftar versi: yt-dlp, yt-dlp-ejs, QuickJS-ng, ffmpeg, Python, sumber (Bundled / Updated). Tombol: Check for updates (penuh) → "Checking…" → "Update to 2026.12.08" → progres → "Updated". Test engine: probe link uji, hasil "Works · 1.8 s". Reset to bundled (teks merah, dengan dialog).

### Gerak

| Elemen | Pemicu | Transisi | Durasi | Easing |
| --- | --- | --- | --- | --- |
| Pager tab | Seret jari | Isi mengikuti jari 1:1, indikator pill ikut bergeser dan berubah lebar | Langsung | - |
| Pager tab | Lepas jari atau ketuk tab | Mengunci ke tab terdekat (lewat 30% lebar atau kecepatan > 0,4 px/ms) | 350 ms | `cubic-bezier(.2,.9,.3,1)` |
| Halaman dorong (R2, S2, S3) | Buka | Shared axis X: masuk dari +30% dan fade in, lama ke −30% dan fade out | 300 ms | `cubic-bezier(.05,.7,.1,1)` |
| Halaman dorong | Kembali | Kebalikan | 250 ms | `cubic-bezier(.3,0,.8,.15)` |
| Sheet bawah | Buka / tutup | Geser dari bawah + scrim 0 → 32% / kebalikan; bisa diseret turun | 350 / 250 ms | emphasized decelerate / accelerate |
| Dialog | Buka / tutup | Skala 0,8 → 1 + fade | 200 / 150 ms | `cubic-bezier(.2,0,0,1)` |
| Menu | Buka | Skala 0,9 → 1 dari titik jangkar + fade | 150 ms | standard |
| Snackbar | Muncul / hilang | Naik 16 dp + fade | 250 ms | standard |
| Memuat video | Probe | Bentuk berubah (lingkaran → kelopak → kotak membulat) sambil berputar | 2,4 dtk berulang | linear |
| Progress job | Job berjalan | Garis bergelombang bergerak; nilai beranimasi | 1 dtk berulang | linear |
| Kartu progres | Muncul / hilang | Turun 14 dp + fade / tinggi menyusut | 300 ms | emphasized |
| Daftar riwayat | Masuk tab | Tiap baris naik 12 dp + fade, jeda 40 ms per baris | 300 ms | emphasized decelerate |
| Navbar | Scroll turun / naik | Geser keluar / masuk | 200 ms | standard |
| Tombol | Tekan | Skala 0,96 + gelap 8% | 100 ms | standard |
| Kontrol pemutar | Diam 3 dtk | Fade out | 200 ms | standard |
| Ketuk dua kali video | Gestur | Riak setengah lingkaran + label ±5 s | 600 ms | standard |
| Ganti tema / bahasa / skin | Setelan | Warna crossfade | 350 ms | standard |

Semua gerak mati bila animasi sistem dimatikan (NFR-18).

### Token Skin A (Violet GDDS)

Terang: primary `#6B3FD4`, onPrimary `#FFFFFF`, primaryContainer `#E9DDFF`, onPrimaryContainer `#23005C`, surface `#FDF7FF`, onSurface `#1D1B20`, onSurfaceVariant `#49454F`, surfaceContainerLow `#F7F2FA`, surfaceContainer `#F3EDF7`, surfaceContainerHigh `#ECE6F0`, surfaceContainerHighest `#E6E0E9`, outlineVariant `#CAC4D0`, error `#B3261E`. Gelap: primary `#D0BCFF`, surface `#141218`, onSurface `#E6E0E9`, surfaceContainer `#211F26`. Sama persis dengan token Protol.

### Token Skin B (Mono)

Diambil dari `src/app/globals.css` Klip-Klop (tema `mono-light` dan `mono-dark`). Terang: background `#FAF9F9`, secondaryBackground `#FFFFFF`, foreground `#1A1C1C`, mutedForeground `#6B6766`, main `#000000`, mainForeground `#FFFFFF`, border `#CFC4C5`, ring `#000000`. Gelap: background `#171717`, secondaryBackground `#1F1F1F`, foreground `#E8E6E3`, mutedForeground `#9B9893`, main `#FFFFFF`, mainForeground `#000000`, border `#2F2F2F`, ring `#FFFFFF`. Sudut dasar 5 px di web, dinaikkan ke 8 dp di Android supaya target sentuh tidak terasa tajam. Error memakai `#B3261E` / `#F2B8B5` karena Klip-Klop mono tidak punya token error sendiri.

### Teks utama (EN / ID)

| Kunci | English | Indonesia |
| --- | --- | --- |
| tab\_clip | Clip | Klip |
| tab\_history | History | Riwayat |
| tab\_settings | Settings | Setelan |
| url\_hint | Paste a YouTube, TikTok or Instagram link | Tempel link YouTube, TikTok, atau Instagram |
| clip\_chip | Paste %s from clipboard | Tempel %s dari clipboard |
| empty\_title | Paste or share a link | Tempel atau bagikan link |
| loading | Loading video… | Memuat video… |
| loaded | Video loaded | Video dimuat |
| start / end | Start / End | Awal / Akhir |
| use\_current | Use current position | Pakai posisi sekarang |
| clip\_length | Clip length %s | Panjang klip %s |
| full\_video | Full video | Video penuh |
| to\_end | to the end | sampai habis |
| preview | Preview | Pratinjau |
| download | Download | Unduh |
| filename | Filename | Nama file |
| format / quality | Format / Quality | Format / Kualitas |
| best | Best | Terbaik |
| stage\_download | Downloading | Mengunduh |
| stage\_cut | Cutting | Memotong |
| stage\_convert | Converting | Mengonversi |
| stage\_save | Saving | Menyimpan |
| saved | Saved %s | Tersimpan %s |
| play | Play | Putar |
| cancel | Cancel | Batal |
| link\_start | This link starts at %s | Link ini mulai di %s |
| use\_as\_start | Use as Start | Jadikan Awal |
| start\_set | Start set to %s | Awal diatur ke %s |
| undo | Undo | Urungkan |
| end\_after\_start | End must be after Start | Akhir harus setelah Awal |
| not\_supported | This link is not supported | Link ini tidak didukung |
| history\_empty | No clips yet | Belum ada klip |
| delete\_title | Delete this clip? | Hapus klip ini? |
| delete\_body | The file is removed from your phone. | File akan dihapus dari HP. |
| share / open\_with / cut\_again | Share / Open with / Cut again | Bagikan / Buka dengan / Potong lagi |
| ig\_signed\_out | Not signed in | Belum masuk |
| ig\_signed\_in | Signed in as %s | Masuk sebagai %s |
| engine\_ok | Up to date | Versi terbaru |
| engine\_update | Update available | Ada pembaruan |

### Ketertelusuran FR ke layar dan mockup

| FR | Layar | State di mockup |
| --- | --- | --- |
| FR-01, FR-06, FR-07 | K1 | Ketik atau tempel link di kolom URL |
| FR-02 | K1 → K2 | Tombol "Simulate share from YouTube" di catatan cara pakai dan di O2 |
| FR-03 | K1 | Chip clipboard di K1 |
| FR-04, FR-05 | K1m | Ikon platform berubah; menu platform |
| FR-09 | K1 → K2 | Morph loading 1,6 dtk lalu editor |
| FR-10–FR-14 | K2, K6 | Pemutar simulasi dengan waktu berjalan |
| FR-15–FR-22 | K2 | Slider, kotak waktu, ±1, pakai posisi, validasi |
| FR-19 | K2 | Link contoh dengan `?t=754` memunculkan snackbar |
| FR-23–FR-27 | K2, K5 | Nama file berubah saat format dan rentang berubah |
| FR-28–FR-33, FR-35 | K3, K4 | Download berjalan lewat 4 tahap; tombol "Simulate error" di catatan |
| FR-34 | R1 | Unduh dua kali → bagian In progress |
| FR-36–FR-41 | R1, R1m, R2 | Daftar, filter, menu, detail, hapus + Urungkan |
| FR-42 | S2 | Halaman login tiruan dengan tombol "Simulate sign-in" |
| FR-43 | S3 | Cek dan perbarui mesin |
| FR-44, FR-45 | S1, sheet, dialog | Semua setelan berfungsi |
| FR-08, FR-46 | - | Tidak di mockup (sistem / sepele) |

## Penanganan error dan kasus tepi

Setiap error punya kode tetap, teks yang dilihat pengguna (Inggris, terjemahan Indonesia di `values-in`), dan aksi. Kode dipetakan dari pesan yt-dlp di `moka_engine.py`, bukan dari teks bebas di UI. "Copy details" selalu tersedia dan menyalin kode, versi mesin, dan 20 baris terakhir log.

| Kode | Kasus | Yang dilihat pengguna | Yang dilakukan app | FR |
| --- | --- | --- | --- | --- |
| `E_UNSUPPORTED` | Link bukan YouTube, TikTok, atau Instagram | Teks bantuan "This link is not supported" | Tidak probe | FR-06 |
| `E_OFFLINE` | Tidak ada internet | "You're offline. Connect and try again." + Retry | Retry otomatis sekali saat jaringan kembali bila layar masih terbuka | FR-35 |
| `E_NOT_FOUND` | Video dihapus atau link salah | "This video isn't available." | - | FR-35 |
| `E_PRIVATE` | Video privat YouTube | "This video is private." | - | FR-35 |
| `E_AGE` | Butuh login untuk usia | "This video needs a signed-in account." | v1 tidak mendukung login YouTube; dicatat di pertanyaan | FR-35 |
| `E_LOGIN_REQUIRED` | Instagram minta login, atau cookie kedaluwarsa | "Instagram asks you to sign in." + Sign in | Buka S2, lalu probe ulang otomatis | FR-42 |
| `E_LIVE` | Siaran langsung sedang berjalan | "Live streams can't be cut yet." | - | Bukan tujuan |
| `E_PLAYLIST` | Link playlist tanpa video | "Open a single video, not a playlist." | Link `watch?v=...&list=...` tetap diterima sebagai video tunggal | FR-04 |
| `E_FORBIDDEN` | HTTP 403 atau tantangan JS gagal | "YouTube blocked this request. Updating the engine usually fixes it." + Update engine | Buka S3 | FR-43 |
| `E_RATE` | HTTP 429 | "Too many requests. Wait a minute and try again." | Retry dinonaktifkan 60 dtk dengan hitung mundur | FR-35 |
| `E_FORMAT` | Resolusi pilihan tidak ada lagi | "That quality isn't available. Using 720p instead." | Pakai resolusi terdekat di bawahnya | FR-26 |
| `E_STORAGE` | Ruang kurang (cek sebelum mulai: perkiraan × 3) | "Not enough space. Free up 420 MB and try again." | Tidak mulai | FR-28 |
| `E_TRIM` | Transformer gagal (encoder tidak tersedia) | "Couldn't cut this video. Saved the full range instead." | Simpan file berbantalan tanpa potong tepat, tandai di Riwayat | FR-31 |
| `E_ENGINE` | Python atau yt-dlp crash | "The engine stopped. Reset it in Settings → Engine." + Open engine | - | NFR-16 |
| `E_TIMEOUT` | Batas foreground service tercapai (Android 15+) | "Android paused this download. Open Moka to continue." | Job jadi `interrupted`, Retry saat app dibuka | NFR-15 |
| `E_CANCELLED` | Dibatalkan pengguna | Snackbar "Download cancelled" | Hapus file sementara | FR-30 |

### Kasus tepi

| Kasus | Perilaku |
| --- | --- |
| Link baru masuk lewat Bagikan saat job berjalan | Editor memuat link baru; job lama tetap berjalan dan terlihat di Riwayat |
| Link sama dibagikan dua kali | Tidak probe ulang bila cache < 30 menit; editor langsung tampil |
| Rentang mencakup seluruh video | Diperlakukan sebagai "Full video": unduh tanpa bantalan, tanpa potong |
| Awal di detik terakhir video | Slider tetap menjaga jarak minimal 1 dtk; Awal digeser mundur |
| Video lebih dari 3 jam | Probe jalan; peringatan "Long video. Downloads may take a while." di bawah judul |
| TikTok foto atau slideshow | `E_NOT_FOUND` versi khusus: "Photo posts aren't supported." |
| Judul berisi emoji atau huruf non-Latin | Nama file otomatis memakai karakter yang lolos sanitasi; bila kosong → `clip-<kunci video>` |
| Nama file sudah ada | Tambah `  (2) `, `  (3) ` |
| File di Riwayat dihapus dari Galeri | Baris ditandai "File missing" saat tab dibuka (cek `ContentResolver.query`) |
| App dipasang ulang | Riwayat hilang (data app), file tetap di Galeri; tidak ada impor otomatis di v1 |
| Rotasi layar di editor | State tetap; layout landscape menaruh pemutar di kiri, kontrol di kanan |
| Mesin sedang dipersiapkan (O1 belum selesai) dan link dibagikan | Editor menampilkan "Preparing engine…" lalu probe otomatis setelah siap |
| Update yt-dlp gagal di tengah | Versi lama tetap dipakai; snackbar "Update failed. Still using 2026.11.20." |

## Rencana iterasi

Delapan iterasi. Iterasi 0 menguji risiko terbesar (mesin bisa jalan di HP) sebelum ada UI. Setiap iterasi selesai dengan APK dari GitHub Actions yang dites Master di M23, lalu satu entri di Log checkpoint. Iterasi berikutnya tidak dimulai sebelum checkpoint sebelumnya disetujui.

| Iterasi | Tujuan | FR / NFR | Selesai bila | Tes di HP |
| --- | --- | --- | --- | --- |
| 0. Spike mesin | Buktikan yt-dlp + QuickJS + ffmpeg jalan di M23 | NFR-01, NFR-04, NFR-05 | APK uji tanpa UI (satu tombol + log) berhasil probe dan unduh potongan 10 dtk dari 3 link YouTube, 1 TikTok, 1 IG publik; ukuran APK dan waktu mulai Python dicatat; keputusan Chaquopy vs youtubedl-android tertulis | Pasang APK, ketuk Test, kirim screenshot log |
| 1. Kerangka | Proyek, tema, navbar pill + swipe, Settings tampilan, CI | FR-44, NFR-17–20 | Tiga tab bisa di-swipe, 4 gaya navbar, urutan tab, sembunyi saat scroll, tema, warna, bahasa, skin terpilih; CI rilis APK tiap push | Coba semua setelan tampilan |
| 2. Link dan pemutar | Kolom URL, Bagikan, clipboard, deteksi platform, probe, pemutar | FR-01–FR-14 | Bagikan dari YouTube membuka video di editor dan bisa diputar dengan kontrol lengkap | Bagikan 3 video berbeda platform |
| 3. Rentang dan keluaran | Slider, kotak waktu, ±1, pakai posisi, `t=`, nama file, format, kualitas, ukuran | FR-15–FR-27 | Semua kriteria FR-15–FR-27 lulus; unit test `FilenameBuilder` dan `LinkParser` hijau | Atur rentang, cek nama file |
| 4. Download | Job WorkManager, potong tepat, konversi audio, MediaStore, notifikasi | FR-28–FR-33, FR-35, NFR-09–12, NFR-15 | 10 klip uji tersimpan dengan akurasi ±0,1 dtk (dicek `ffprobe` di laptop); audio 4 format bisa diputar | Unduh 10 klip, matikan app di tengah satu download |
| 5. Riwayat | Daftar, filter, detail, bagikan, buka dengan, hapus + Urungkan, antrean | FR-34, FR-36–FR-41 | Semua aksi Riwayat jalan; file yang dihapus dari Galeri ditandai | Hapus satu file dari Galeri, buka Riwayat |
| 6. Instagram dan mesin | Login IG, update yt-dlp, reset, tes mesin, hapus cache | FR-42, FR-43, FR-45, FR-46, NFR-16 | Reel IG yang butuh login berhasil setelah masuk; update yt-dlp dan reset jalan tanpa APK baru | Login IG, unduh reel, perbarui mesin |
| 7. Poles dan rilis | Gerak sesuai tabel, aksesibilitas, lisensi, ukuran, README, tag `v0.1.0` | Semua NFR | Semua FR Must lulus; 19 dari 20 link uji berhasil; APK ≤ 60 MB | Uji 20 link, uji TalkBack singkat |

### Keputusan di Iterasi 0

Pakai Chaquopy bila salah satu benar: youtubedl-android terbaru masih Python < 3.10, atau tidak bisa memakai QuickJS lewat `--js-runtimes`. Pakai youtubedl-android bila Python ≥ 3.10, QuickJS bisa dipasang, dan APK lebih kecil minimal 10 MB. Hasil dan angka ditulis di log checkpoint.

**Hasil (10 Des 2026):** dipilih youtubedl-android 0.18.1. Rilis itu sudah membawa Python 3.12, QuickJS (dipasang otomatis lewat --js-runtimes), dan FFmpeg build Termux; README-nya yang masih menyebut Python 3.8 sudah ketinggalan. Workflow terpisah untuk membangun Python, QuickJS, dan FFmpeg tidak diperlukan. yt-dlp bawaan diperbarui dari rilis GitHub saat pertama jalan.

**Keputusan iterasi 7 (10 Des 2026):** lisensi Moka diganti ke GPL-3.0 karena APK membawa youtubedl-android (GPL-3.0) dan FFmpeg (GPL); pemotongan tetap cara Klip-Klop sampai ada hasil tes di M23 (pindah ke Transformer bila klip 1 menit 720p > 30 dtk); target ukuran APK menjadi ≤ 60 MB (v0.1.0 = 59,6 MB); dev di-merge ke main dan v0.1.0 dirilis lewat workflow (bukan push tag), sebelum dites di HP atas pilihan Master.

### Definisi selesai (berlaku di semua iterasi)

- [ ] Build CI hijau, APK terlampir di rilis pratinjau
- [ ] Semua FR iterasi lulus kriteria terimanya di M23
- [ ] String baru ada di Inggris dan Indonesia
- [ ] Tidak ada warna atau ukuran tertanam di luar token tema
- [ ] Dokumen ini diperbarui bila ada perubahan perilaku
- [ ] Entri baru di Log checkpoint

### Template checkpoint

Salin ke Log checkpoint, isi, taruh paling atas.

```markdown
### Checkpoint <nomor> — <tanggal>
Iterasi: <0–7> <nama>
Build: <tag atau nomor build CI> · commit <hash pendek>
Selesai: FR-xx, FR-yy
Belum: FR-zz (alasan)
Angka: APK <MB>, mulai dingin <dtk>, Python siap <dtk>, klip 1 menit 720p <dtk>
Tes Master di M23: <lulus / catatan>
Keputusan baru: <isi atau "tidak ada">
Masalah terbuka: <isi atau "tidak ada">
Lanjut ke: <iterasi berikutnya>
```

## Log checkpoint

| Tanggal | Checkpoint | Isi |
| --- | --- | --- |
| 10 Des 2026 | 1–7 — Build di branch dev | Semua iterasi dibangun dan di-push ke branch dev, satu commit per iterasi, semua build CI hijau (unit test + APK). APK release 59,6 MB (batas 60 MB, target 45 MB). Belum ada satu pun yang dites di M23. Penyimpangan dari dokumen ini: mesin memakai youtubedl-android 0.18.1 (Python 3.12, QuickJS, FFmpeg sudah bawaan, tanpa Chaquopy); pemotongan memakai cara Klip-Klop (--download-sections + --force-keyframes-at-cuts), bukan bantalan + Transformer, jadi setelan bantalan tidak dibuat; riwayat dan job disimpan di library.json, bukan Room; setelan di SharedPreferences, bukan DataStore; login Instagram menampilkan "Sudah masuk" tanpa @username. Lanjut ke: tes Master di M23, jawaban pertanyaan iterasi 7, lalu merge ke main dan tag v0.1.0. |
| 10 Des 2026 | 0 — Perencanaan | Master memilih jalur A (persis Klip-Klop: YouTube, TikTok, Instagram), nama Moka, package `dev.pambudi.moka`, bahasa default Inggris, login Instagram di v1, dan meminta dua versi mockup (Violet GDDS dan Mono) untuk dipilih. Dokumen ini dan mockup dibuat. Kode dan repo belum ada. Lanjut ke: pilihan skin dari Master, lalu Iterasi 0 (spike mesin). |

## Risiko

| Risiko | Peluang | Dampak | Mitigasi | Cadangan |
| --- | --- | --- | --- | --- |
| YouTube mengubah sistem dan yt-dlp rusak | Tinggi (beberapa kali setahun) | Download YouTube gagal | Perbarui yt-dlp dari app (FR-43) tanpa APK baru | Tunggu rilis yt-dlp; sementara pakai Klip-Klop web |
| YouTube minta PO token dari IP HP | Sedang | 403 atau format hilang | IP rumahan jarang diminta; pantau di Iterasi 0 | Tambah penyedia PO token (pola BgUtils di YTDLnis) sebagai iterasi tambahan |
| QuickJS tidak cukup untuk tantangan JS di masa depan | Rendah–sedang | YouTube gagal | QuickJS-ng terbukti dipakai fork Seal Okt 2026 | Bawa Deno arm64 (sudah dicoba komunitas di Android 16) dengan biaya ukuran |
| Chaquopy menaikkan ukuran APK melewati target | Sedang | NFR-01 gagal | Ukur di Iterasi 0, buang modul stdlib yang tidak dipakai | Longgarkan target ke 80 MB setelah persetujuan Master |
| Encoder hardware M23 menolak resolusi atau profil tertentu | Rendah | `E_TRIM` | Transformer fallback ke resolusi yang didukung | Simpan file berbantalan apa adanya (sudah di tabel error) |
| Instagram memblokir login dari WebView | Sedang | IG yang butuh login gagal | User agent WebView standar Chrome Android | Impor `cookies.txt` manual dari laptop (Could) |
| Batas 6 jam foreground service | Sangat rendah | Download panjang terhenti | Job pendek, tangani `onTimeout` | Retry saat app dibuka |
| Samsung mematikan proses di latar | Sedang | Download berhenti saat layar mati | WorkManager + foreground; catatan di O2 bila sering terjadi | Retry otomatis saat app dibuka |
| Kebijakan situs dan hak cipta | Sedang | Masalah hukum bila disebar | App pribadi, tidak di Play Store, repo boleh publik tanpa rilis publik | Repo privat |
| Lingkup melebar (fitur web lain ikut masuk) | Sedang | Tertunda | Peta fitur PRD jadi pagar; fitur baru masuk FR baru dengan persetujuan | - |

## Glosarium dan referensi

| Istilah | Arti |
| --- | --- |
| yt-dlp | Program Python yang membaca dan mengunduh video dari ribuan situs. Inti Klip-Klop dan Moka |
| yt-dlp-ejs | Komponen yt-dlp yang menjalankan skrip tantangan JavaScript YouTube di runtime eksternal |
| QuickJS-ng | Mesin JavaScript kecil (beberapa MB) yang dipakai sebagai pengganti Deno di Android |
| Chaquopy | Plugin Gradle yang menanam Python asli ke app Android dan memanggilnya dari Kotlin |
| ffmpeg | Alat konversi audio dan video; di Moka hanya bagian audio dan penggabung |
| Media3 ExoPlayer | Pemutar video resmi Android Jetpack |
| Media3 Transformer | API Jetpack untuk memotong dan mengonversi video memakai hardware HP |
| Keyframe / GOP | Gambar utuh dalam video; potongan tanpa encode ulang hanya bisa mulai di keyframe, makanya ada bantalan + potong tepat |
| Trim optimization | Fitur Transformer yang hanya meng-encode ulang potongan sampai keyframe pertama, sisanya disalin |
| Probe | Membaca info video tanpa mengunduh |
| Bantalan (padding) | Detik ekstra sebelum Awal dan setelah Akhir yang ikut diunduh supaya potong tepat bisa dilakukan |
| MediaStore | Basis data media Android; file di sini terlihat di Galeri |
| Scoped storage | Aturan Android 10+: app hanya boleh menulis ke folder media lewat MediaStore, tanpa izin penyimpanan |
| Foreground service | Proses latar yang wajib menampilkan notifikasi; dipakai saat download |
| PO token | Token "bukti asal" YouTube yang kadang diminta untuk klien tertentu |
| Skin | Set token visual (warna, font, sudut, garis). Moka punya dua kandidat |
| GDDS | Global Dashboard Design System, design system violet milik Master |

### Sumber

- [Repo Klip-Klop](https://github.com/GilangPambudi/klip-klop): README, DESIGN.md, `src/lib/downloader.ts`, `src/lib/platforms.ts`, `src/lib/filenames.ts`, `src/components/video-editor/useVideoEditor.ts`, `src/app/globals.css` (commit `d16d166`)
- [yt-dlp: pengumuman runtime JavaScript eksternal (#15012)](https://github.com/yt-dlp/yt-dlp/issues/15012)
- [yt-dlp: berhenti mendukung Python 3.9 (#13858)](https://github.com/yt-dlp/yt-dlp/issues/13858)
- [youtubedl-android](https://github.com/yausername/youtubedl-android)
- [zencd/yt-dlp-android](https://github.com/zencd/yt-dlp-android): pola Chaquopy + Python 3.13 + ffmpeg minimal
- [Seal + QuickJS, rilis build-17](https://github.com/CxAxin/Seal/releases/tag/build-17)
- [Seal issue #2640: membawa Deno ke Android](https://github.com/JunkFood02/Seal/issues/2640)
- [YTDLnis](https://github.com/deniscerri/ytdlnis): runtime JS, PO token, cookie lewat browser bawaan
- [Chaquopy di Maven](https://mvnrepository.com/artifact/com.chaquo.python/gradle)
- [Rilis Media3](https://developer.android.com/jetpack/androidx/releases/media3)
- [Media3 Transformer: transformasi dan trim](https://developer.android.com/media/media3/transformer/transformations)
- [Batas waktu foreground service](https://developer.android.com/develop/background-work/services/fgs/timeout)
- [Tipe foreground service Android 15](https://developer.android.com/about/versions/15/changes/foreground-service-types)
- [FFmpegKit pensiun](https://dev.to/lucquebec/ffmpegkit-is-retired-heres-how-to-fix-your-android-build-ndk-r26c-patch-35j0)
- Referensi internal: dokumen dan mockup Protol (10 Des 2026), repo StreakTok (versi library)

## Pertanyaan dan unek-unek Claudia

### Pertanyaan untuk Master

1. **Skin mana: Violet GDDS atau Mono?** Rekomendasi Claudia: Violet, supaya Moka sekeluarga dengan Protol dan StreakTok. Mono cocok kalau Master mau Moka terasa "Klip-Klop versi HP".
2. **Video disimpan ke `Movies/Moka` atau `Download/Moka`?** Rekomendasi: Movies, supaya langsung muncul sebagai album di Galeri Samsung.
3. **Bantalan potong default 3 dtk oke?** Lebih besar = lebih aman untuk video dengan keyframe jarang, tapi unduhan sedikit lebih lama.
4. **Login YouTube (untuk video umur atau member) perlu?** Rekomendasi: tidak di v1. Video unlisted milik Master tidak butuh login.
5. **Repo publik atau privat?** Rekomendasi: privat sampai v0.1.0, lalu putuskan.
6. **Riwayat ikut backup Google?** Rekomendasi: tidak (Room tidak ikut backup), file di Galeri tetap aman.
7. **Logo Moka:** turunan `[ ▶ ]` Klip-Klop, atau logo baru? Rekomendasi: turunan, supaya jelas saudaranya.

### Asumsi yang Claudia ambil (tolong koreksi bila salah)

- A-01: Hanya arm64-v8a, karena M23 dan S21 FE arm64.
- A-02: minSdk 29 seperti Protol.
- A-03: Tab urutan default Clip, History, Settings; gaya navbar default Pill.
- A-04: Gaya "Pill, aksi di tengah" memakai tombol Tempel link sebagai aksi tengah (Protol memakai tombol daya).
- A-05: Kualitas default 1080p, format default MP4.
- A-06: Tidak ada batas panjang klip atau ukuran file (beda dengan Klip-Klop web yang membatasi tamu).
- A-07: Ikon platform di app memakai ikon netral sendiri, bukan logo resmi.

### Unek-unek

1. **Bagian yang paling mungkin bikin repot adalah mesin, bukan UI.** Python + QuickJS + ffmpeg di Android sudah terbukti jalan di app lain, tapi kombinasi persisnya untuk Moka belum. Makanya Iterasi 0 tanpa UI dulu. Kalau gagal, lebih baik ketahuan di hari pertama.
2. **"Ringan" di sini artinya ringan saat jalan, bukan APK kecil.** Perkiraan 45–60 MB. Saat diam Moka tidak menjalankan apa pun.
3. **YouTube bisa rusak kapan saja**, sama seperti di web. Bedanya, di web Master memperbarui yt-dlp di VPS; di Moka cukup tombol Update di Settings → Engine.
4. **Potong tepat beda caranya dengan web.** Klip-Klop web memakai `--force-keyframes-at-cuts` (encode ulang penuh di ffmpeg). Di HP itu berat dan butuh encoder video di ffmpeg. Moka mengunduh dengan bantalan lalu memotong dengan encoder hardware, hasilnya sama tepat tapi jauh lebih ringan.
5. **Login Instagram lewat WebView kadang ditolak Instagram.** Kalau terjadi, cadangannya impor `cookies.txt` dari laptop.
6. **Klip-Klop web dan Moka akan jalan berdampingan.** Endpoint internal untuk Sarah dan demo portofolio tetap di web; Moka murni untuk HP Master.
