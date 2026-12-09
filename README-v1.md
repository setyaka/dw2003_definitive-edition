# Perubahan branch v1

Dokumen ini merangkum perubahan fitur yang ada pada working tree branch `v1` dibanding HEAD
`8c8066e` (setelah sync dengan `main`). Ini bukan catatan rilis final. Berkas lokal yang tidak terlacak, seperti
`android/local.properties`, tidak termasuk dalam rangkuman.

## Checkpoint Guardromon dan inn

- Checkpoint runtime dibuat setelah save memory card dimuat.
- Checkpoint diperbarui saat pemain menyimpan di Guardromon, setelah teleport sampai ke map
  tujuan, dan setelah selesai menginap di inn.
- Saat kalah, checkpoint inn terakhir mengembalikan pemain ke posisi saat istirahat.
- Data checkpoint mencatat party, level/EXP, Blast Gauge, map, dan posisi field untuk inn. Ini
  bukan salinan lengkap seluruh save dan bukan fitur untuk membatalkan semua progres.

## Load, pesan recovery, dan kalah battle

- Load memory card mengantrekan pesan recovery setelah field siap.
- Saat kalah dalam battle biasa, pesan kekalahan ditampilkan lebih dahulu; sesudahnya pemain
  dipulihkan ke checkpoint terbaru (Guardromon, teleport, atau inn).
- HP/MP party selalu dipulihkan ke nilai sebelum battle. Blast Gauge menggunakan nilai saat
  party tumbang, bukan nilai checkpoint.
- Jika checkpoint tidak tersedia, alur kembali ke game-over map lama. Beberapa battle
  khusus/story tetap menggunakan alur kekalahan mereka sendiri.

## KO points

- Counter party-wide bertambah hanya setelah seluruh party tumbang dan pemain berhasil
  respawn ke checkpoint: +3 jika membawa 3 Digimon, atau +1 jika membawa 1–2 Digimon.
- KO biasa pada satu Digimon tidak menambah poin. Counter tidak dibatasi dan tetap ada antar-battle.
- Saat musuh berhasil memakai efek KO terhadap party, peluang roll tersebut mendapat bonus
  +8/128 per poin, maksimal tiga poin (+24/128). Resist KO, resist Dark, dan Wisdom target
  tetap dihitung; peluang akhir tetap dibatasi seperti sebelumnya.
- Roll musuh yang sukses menghabiskan 3 poin, atau sisa poin jika kurang dari 3. Roll gagal
  tidak menghabiskan poin. Counter direset saat New Game atau load memory card; counter
  runtime disertakan dalam save-state emulator.

## Forget Training

- Hasil training kini menawarkan pilihan untuk menerima hasil atau melupakannya.
- Forget mengembalikan stats dan TP Digimon ke snapshot sebelum sesi training dengan biaya
  100G. Jika Gold kurang, pilihan tersebut tidak dapat dipilih.
- Perlindungan biaya dan pemulihan stats/TP diuji pada helper training; alur menu di game
  belum memiliki tes integrasi khusus.

## Memory card lokal Android

- Layar SAVES pada launcher Android menyediakan ekspor/backup dan penggantian/import
  `card1.mcd` melalui Android document picker.
- File harus berupa raw memory card 128 KiB dengan header `MC`. Import ditulis ke file staging
  dan divalidasi sebelum mengganti kartu aktif.
- Sebelum penggantian, kartu lokal yang valid diputar ke backup lokal launcher. File expansion
  lama dipindahkan ke `.prev` agar tidak dipasangkan dengan kartu baru.
- Fitur ini mengelola `card1.mcd`; jangan menganggapnya sebagai backup semua file atau slot
  lain.

## Layout portrait Android

- Menu Android `VIDEO > WIDESCREEN` menyediakan pilihan `OFF`, `AUTO`, dan `PORTRAIT`.
  Pilihan portrait diterapkan saat bermain, bukan saat launcher dibuka.
- Dalam mode `PORTRAIT`, game 4:3 ditampilkan di bagian atas tanpa stretch atau crop.
  Touch pad memakai ruang aman yang tersisa di bawahnya; kontrol multi-touch tetap mendukung
  arah dan tombol aksi bersamaan.
- Ukuran default kontrol portrait memakai tinggi landscape-equivalent (100% ukuran landscape,
  dibatasi tinggi ruang kontrol yang tersedia); area sentuh mengikuti ukuran tombol.
- Layout tersimpan terpisah: `touch_layout_portrait.cfg` untuk `PORTRAIT`, dan
  `touch_layout.cfg` dipakai bersama oleh `OFF` dan `AUTO`. File lama tetap menjadi layout
  landscape; layout portrait baru memakai default sampai disimpan lewat editor.
- Perubahan viewport dan orientasi dibatasi ke Android. Resolusi internal game dan filter
  tidak diubah.

## Perubahan lain pada branch

- Multiplier battle experience untuk form digivolution diturunkan dari 14x menjadi 4x.
- Teks English untuk recovery, defeat, dan training ditambahkan.
- Jalur rendering khusus untuk clipping model portrait battle diubah; hasil visual perlu
  diperiksa pada layar yang terdampak.
- Ada penyesuaian build Android lokal. Submodule `psxstack` saat ini dipin ke `5ae9380`,
  sesuai pointer di repo utama setelah sync dengan `main`.

## Peta commit dan file perubahan utama

Setiap file dicantumkan satu kali. Jika file yang sama disentuh oleh beberapa perubahan,
penjelasannya digabung. Perubahan working tree saat ini direncanakan sebagai satu commit
per file, dengan README pada commit terakhir.

| File | Perubahan |
|---|---|
| `include/stgtrain.h` | Menambahkan snapshot training yang hanya ada pada build `PC_PORT`. |
| `port/game/definitive_travel.c` | Memperbarui checkpoint saat save di Guardromon dan setelah teleport selesai. |
| `port/game/definitive_progression.c` | Memulihkan snapshot stats/TP training dan memotong biaya 100G hanya jika Gold cukup. |
| `port/game/definitive_text.c` | Menyediakan tabel hasil generator untuk teks baru. |
| `port/game/definitive_text_lang.inc` | Menyediakan data bahasa untuk teks baru dan fallback override. |
| `tools/text_override/en.txt` | Menyediakan sumber English untuk recovery, defeat, dan pilihan Forget Training. |
| `src/stgmcard/stgmcard_80082CD0.c` | Menginisialisasi checkpoint setelah data save dan record tambahan selesai dimuat. |
| `src/wfightmn/wfightmn_800A6440.c` | Menangkap HP/MP sebelum battle dan Blast Gauge saat KO; menampilkan pesan kalah sebelum respawn. |
| `src/main/message.c` | Mendukung argumen pesan defeat. |
| `src/fieldstg/fieldstg_80087DB0.c` | Menjalankan pesan recovery setelah field siap dan menjaga dialog recovery mengambil alih field. |
| `src/stgtrain/stgtrain_80083058.c` | Membatalkan snapshot lama saat sesi training baru dimulai. |
| `src/stgtrain/stgtrain_800861BC.c` | Menambahkan pilihan Keep/Forget pada hasil training dan memanggil pemulihan berbayar. |
| `src/stgtrain/stgtrain_80088100.c` | Mengambil snapshot stats/TP sebelum biaya training dibayar. |
| `src/stfgtrep/stfgtrep_80082E70.c` | Menyesuaikan keterangan batas XP form dengan multiplier baru. |
| `tests/port/definitive_train_loss.py` | Menjalankan tes biaya dan pemulihan training. |
| `tests/port/definitive_train_loss_driver.c` | Menguji Gold kurang/cukup, pemulihan stats/TP, dan biaya training. |
| `tests/port/mods.py` | Memperbarui keterangan skenario XP form pada tes mod. |
| `android/app/src/main/java/com/al4xdev/dw2003/Dw3Activity.java` | Membuka document picker, mengekspor kartu, memvalidasi import, dan menerapkan orientasi portrait hanya saat bermain. |
| `android/android_entry.c` | Menjembatani callback Java ke launcher/native import dan menerapkan orientasi game. |
| `launcher/main_android.c` | Menambahkan pilihan SAVES, backup dan validasi kartu lokal, serta pilihan mode Widescreen Android. |
| `launcher/i18n.h` | Menambahkan label, status, dan progres ekspor/import untuk bahasa launcher yang tersedia. |
| `src/fightstg/fightstg_model.c` | Memotong geometri portrait di batas frame horizontal pada renderer widescreen. |
| `.ci-cd/android/build_android.sh` | Memperbarui panduan prasyarat build lokal ke Gradle 8.7, JDK 17, Android SDK/NDK, dan SDL3. |
| `include/port.h` | Mendeklarasikan hook field-frame untuk pesan recovery dan hook checkpoint setelah istirahat di inn. |
| `port/game/definitive.h` | Mendefinisikan API/struktur checkpoint, biaya Forget Training dan multiplier XP form 4x; menambahkan posisi checkpoint inn dan deklarasi API KO points. |
| `port/game/definitive.c` | Menyimpan/memulihkan checkpoint, mengatur pesan recovery dan fallback English; menangani posisi checkpoint inn serta penambahan, bonus, konsumsi, reset, dan save-state KO points. |
| `src/main/inn.c` | Memperbarui checkpoint dan menyimpan posisi setelah pemain selesai menginap. |
| `src/fightstg/fightstg_8008D3B4.c` | Mendukung dialog raw recovery dan argumen pesan defeat; menambahkan bonus peluang KO musuh serta konsumsi poin setelah roll sukses. |
| `tests/port/definitive_buffs_stub.c` | Menyediakan stub field/dialog yang dibutuhkan driver tes saat menautkan `definitive.c`. |
| `tests/port/definitive_buffs_driver.c` | Menguji penambahan, batas bonus, konsumsi, dan reset KO points. |
| `launcher/cfg.c` | Menyimpan mode Widescreen Android `OFF` / `AUTO` / `PORTRAIT`. |
| `launcher/cfg.h` | Mendefinisikan enum mode Widescreen Android. |
| `android/touch_pad.c` | Menata touch pad portrait sesuai safe area dan memisahkan penyimpanan layout portrait dari Off/Auto. |
| `android/touch_pad.h` | Mendeklarasikan hook safe-area touch pad. |
| `psxstack/runtime/video.c` | Mengatur orientasi dan viewport 4:3 di atas khusus Android portrait. |
| `README-v1.md` | Mencatat cakupan branch, layout portrait Android, fallback bahasa, verifikasi dan tes manual; merangkum checkpoint inn serta KO points. |

## Bahasa dan fallback text override

- Bahasa terpilih tetap memakai override lokal jika key-nya tersedia.
- Jika key tidak ada pada bahasa tersebut—termasuk saat file sumber bahasa tidak tersedia—runtime mencoba key yang sama dari override English.
- Jika override English juga tidak memiliki key itu, teks asli disc tetap digunakan. Jadi fallback hanya mengganti entri override yang hilang, bukan memaksa seluruh game ke English.
- `tools/text_override/pt.txt` dan sumber bahasa `fr`, `de`, `it`, serta `es` tidak diubah. `tools/gen_text_override.py` menganggap file bahasa yang tidak ditemukan sebagai daftar kosong; tabel generated tetap dapat dibangun.

## Verifikasi

Yang berhasil dijalankan:

- `python3 tests/port/definitive_train_loss.py` — lulus untuk konfigurasi default dan opsi
  training dimatikan; tes memeriksa penolakan saat Gold kurang serta pemulihan stats/TP dan
  potongan 100G.
- `python3 tools/gen_text_override.py --check` dan `python3 tests/port/text_override.py` — lulus.
- Host compile probe setelah perubahan fallback — 388/388 unit berhasil dikompilasi.
- `git diff --check` — tidak menemukan whitespace error.
- Build Android lokal dengan Gradle 8.7 — berhasil; APK arm64-v8a `0.9.12-dev` lolos
  verifikasi tanda tangan APK. Version override dipakai karena perangkat sudah memiliki
  `0.9.11-dev` (versionCode 911), sedangkan fallback dev build adalah 906.
- `adb install -r` — berhasil pada perangkat `I2407`; paket terpasang sebagai versionCode 912
  (`0.9.12-dev`). Aplikasi berhasil dijalankan dan proses tetap aktif tanpa `FATAL EXCEPTION`
  pada logcat yang diperiksa. APK ini ditandatangani dengan debug key.
- Self-test launcher Android — lulus, termasuk siklus mode `OFF` → `AUTO` → `PORTRAIT` serta
  penyimpanan dan pemuatan ulang pilihan portrait.
- Build Android lokal terbaru dengan Gradle 8.12 dan SDL3 lokal — berhasil; APK `0.9.13-dev`
  lolos pemeriksaan arsip dan berhasil dipasang pada perangkat `I2407`.
- Build Android lokal `0.9.17-dev` — berhasil dan terpasang pada perangkat `I2407` (versionCode 917).
  File layout lama direset; kedua profil memakai default saat game dibuka lagi.
- `cmake --build build/port --target dw2003` — berhasil setelah perubahan renderer Android.

`scripts/test.sh --layer 1` belum selesai seluruhnya: census dan host compile probe lulus,
tetapi golden tests berhenti karena emulator `tools/redux/pcsx-redux` tidak tersedia.
Belum ada tes integrasi otomatis untuk respawn/checkpoint maupun Android document picker dan
penggantian file di perangkat. Build, install, dan startup berhasil, tetapi itu belum
membuktikan alur fitur dalam game bebas bug.

## Cek manual yang masih disarankan

1. Muat save lama dan baru, lalu pastikan recovery dialog tampil setelah map siap.
2. Simpan di Guardromon, teleport ke Guardromon lain, kalah dalam battle biasa, dan pastikan
   map, posisi, HP/MP, serta Blast Gauge sesuai aturan di atas.
3. Uji defeat pada battle khusus/story untuk memastikan checkpoint tidak mengambil alih alur
   khusus.
4. Selesaikan training, pilih Keep dan Forget, lalu ulangi dengan Gold di bawah 100G.
5. Di Android, ekspor kartu valid; impor kartu valid; lalu coba file terlalu kecil, terlalu
   besar, atau tanpa header `MC`. Pastikan kegagalan import tidak mengganti kartu aktif dan
   backup kartu lama tetap tersedia.
6. Di perangkat, uji ekspor/impor memory card dan alur checkpoint/training dalam game; periksa
   juga clipping portrait battle pada rasio layar yang relevan. Build/install hanya memverifikasi
   APK dan startup, bukan seluruh perilaku fitur.
