# Beranda

Layar native Android XML + Material, mengikuti mockup beranda. Font Outfit sudah
dibundel beserta lisensinya; tidak memerlukan koneksi internet saat dijalankan.

## Membuka di HP

Build dan instal aplikasi, lalu masuk dengan akun Warga berikut:

- Username: `wargademo12`
- Kata sandi: `WARGADEMO12345` (huruf besar/kecil harus tepat)

Aplikasi terhubung ke backend live `https://pad-1-backend.wasmer.app/`.
Aplikasi ini dikhususkan untuk akun dengan role **Warga**. Jika login menggunakan
akun dengan role selain Warga (misalnya Admin atau Panitia), aplikasi akan menolak
dan menampilkan pesan: *"Aplikasi hanya untuk warga."*

Kredensial yang benar membuka Beranda; yang salah menampilkan error pada form.
Layar login ditutup setelah berhasil masuk sehingga tombol Back tidak membuka form
login lagi. Token sesi Sanctum disimpan di local preferences untuk auto-login saat
aplikasi dibuka kembali, dan dapat diakhiri melalui tombol Logout di halaman Profil.

```bash
./gradlew :app:assembleDebug
~/Android/Sdk/platform-tools/adb -d install -r app/build/outputs/apk/debug/app-debug.apk
```

## Tipografi

Semua teks login dan beranda memakai Outfit, termasuk field, tombol, dan dialog.
Bobot font asli dibundel sebagai TTF statis untuk mendukung Android API 24 tanpa
bergantung pada font sistem atau unduhan saat runtime.

- Bold 700: judul utama, judul bagian, identitas acara.
- Semibold 600: judul kartu, tombol, navigasi aktif.
- Medium 500: label input, badge, lokasi, nama regu.
- Regular 400: teks isi, petunjuk, waktu, dan subtitle.

Skala ukuran dan bobot terpusat di `res/values/typography.xml`: judul 20–28sp,
isi dan tombol 14sp, label/keterangan 12sp, label navigasi 10sp. Teks pendukung
menggunakan warna yang lebih gelap agar lebih terbaca. Font bersumber dari
Google Fonts (`https://github.com/google/fonts/tree/main/ofl/outfit`), dengan
lisensi di `app/src/main/assets/licenses/outfit.txt`.

## Aset logo dan profil

Logo SVG yang diberikan sudah dipasang. Tidak ada aset tambahan yang diperlukan
untuk placeholder profil.

| Aset | Lokasi | Keterangan |
| --- | --- | --- |
| SVG logo asli | `design-assets/hut_ri_81.svg` | Sumber yang bisa diedit, dipindahkan dari `res/drawable-nodpi/` |
| Logo Android | `app/src/main/res/drawable/hut_ri_81.xml` | VectorDrawable hasil konversi SVG; warna, bentuk, dan slogan dipertahankan |
| Placeholder profil | `app/src/main/res/drawable/ic_home_profile.xml` | Lingkaran krem dengan ikon orang merah, tidak memerlukan foto |

Referensi logo dan profil berada di `app/src/main/res/values/home_assets.xml`.
Logo ditampilkan dengan `fitCenter` pada area 74 × 42 dp agar rasio logo horizontal
beserta slogan tidak terpotong. Sumber SVG tetap disimpan di luar `res`, karena
SVG mentah tidak bisa dipakai langsung sebagai drawable Android.

Jika SVG sumber diganti, konversi ulang menjadi VectorDrawable sebelum mengganti
`res/drawable/hut_ri_81.xml`. Perubahan SVG saja tidak mengubah tampilan aplikasi.

Ikon navigasi, notifikasi, kalender, lokasi, kartu, dan angka dekoratif 81 sudah
dibuat dengan XML. Tidak perlu aset gambar untuk elemen tersebut. Status bar
memakai milik sistem Android, bukan gambar status bar iPhone pada mockup.

## Struktur

- `res/layout/activity_home.xml`: header, area scroll, banner, pengumuman, navigasi.
- `res/layout/item_home_match.xml`: kartu pertandingan yang dipakai ulang.
- `home/HomeActivity.kt`: binding, inset sistem, ukuran kartu, interaksi.
- `home/HomeDemoData.kt`: model dan sumber data contoh, terpisah dari layar.
- `res/values/home_*.xml`: teks, warna, style, dan alias aset.

Tanggal 15 Agustus 2026 dan pengumuman mengikuti mockup, bukan data langsung.
Pertandingan kedua serta lanjutan teks pengumuman adalah contoh. Notifikasi dan
Lihat Detail membuka pengumuman; kartu pertandingan membuka detail regu/lokasi.
Lima tujuan navigasi lain menampilkan keterangan bahwa halamannya belum tersedia,
dan tidak mengubah indikator Beranda menjadi seolah halaman lain sudah terbuka.

## Verifikasi

XML dan bobot font statis Outfit sudah diperiksa; seluruh resource berhasil
dikompilasi dengan AAPT2. Tes unit untuk kredensial dummy dan tes UI login
benar/salah sudah ditambahkan. Build APK, lint, dan eksekusi tes belum diverifikasi
pada perubahan ini karena akses Gradle tidak disetujui. Jalankan sebelum memakai
hasilnya:

```bash
./gradlew :app:assembleDebug :app:lintDebug :app:testDebugUnitTest
```

Cek juga portrait, landscape, ukuran font besar, gesture navigation, pengguliran
kartu, tombol detail, serta alur login benar/salah. Autentikasi/API dan halaman
navigasi lain masih merupakan pekerjaan terpisah sebelum rilis produksi.
