# X50 TV

App Android Auto yang tukar skrin Proton X50 (facelift 2025+) jadi macam Android TV:
YouTube, YouTube Music, Tonton, Dailymotion, Twitch dan browser.
App jalan dalam telefon, skrin kereta cuma paparkan. Kereta tak diubah langsung.

## Cara kerja

```
Telefon (app X50 TV)
  └─ WebView dilukis atas VirtualDisplay
       └─ Android Auto hantar sebagai video ──► Skrin X50
Sentuhan di skrin X50 ──► dihantar balik ke telefon ──► WebView
```

App didaftarkan sebagai app "navigasi" supaya Android Auto beri akses lukis penuh
pada skrin. Sebab itu ia perlu "Unknown sources" (tak boleh masuk Play Store).

## 1. Dapatkan APK

**Cara A: GitHub (tak perlu install apa-apa)**

1. Buat repo baru di github.com, upload semua fail dalam folder ini.
2. Pergi tab **Actions**. Build "Build APK" akan jalan sendiri (~5 minit).
3. Bila siap (tanda hijau), klik build tu, turun ke **Artifacts**, muat turun `X50TV-apk`.
4. Unzip, dapat `app-debug.apk`.

**Cara B: Android Studio**

1. Buka folder ini dalam Android Studio.
2. Tunggu Gradle sync siap.
3. Menu **Build > Build App Bundle(s) / APK(s) > Build APK(s)**.
4. APK ada di `app/build/outputs/apk/debug/`.

## 2. Pasang di telefon

1. Hantar `app-debug.apk` ke telefon, buka dan pasang (benarkan "install unknown apps").
2. Buka app **X50 TV** sekali, benarkan permission kalau diminta.

## 3. Hidupkan dalam Android Auto

1. Buka app **Android Auto** di telefon (Settings > Connected devices > Android Auto).
2. Scroll bawah, ketik **Version** 10 kali sampai keluar mesej developer.
3. Menu titik tiga (atas kanan) > **Developer settings** > hidupkan **Unknown sources**.
4. Sambung telefon ke X50. Di skrin kereta, buka senarai app, pilih **X50 TV**.

## Cara guna

- Sentuh skrin kereta macam biasa untuk tekan butang/video.
- Butang tepi: Undur, Menu utama, Muat semula.
- Butang peta: ✋ (mod seret/scroll), ▲ ▼ (scroll halaman).
- Nak cari: taip di app X50 TV dalam telefon, tekan **Hantar ke skrin kereta**.
  Atau dari app YouTube: **Share > X50 TV**.

## Had

- **Netflix / Disney+ / Viu tak boleh.** Video dilindungi DRM, Android tak benarkan
  ia dipapar pada skrin lain, jadi keluar hitam.
- **Tiada papan kekunci di skrin kereta.** Taip melalui telefon.
- **Video dijeda bila kereta bergerak** (lebih 5 km/j), kalau Android Auto beri
  data laju. Guna hanya semasa berhenti atau untuk penumpang.
- Update Android Auto kadang-kadang boleh buat app jenis ini berhenti berfungsi sementara.
- Hanya untuk X50 yang ada Android Auto (facelift 2025+).

## Struktur kod

| Fail | Fungsi |
|---|---|
| `TvCarAppService.java` | Pintu masuk Android Auto |
| `TvScreen.java` | Butang di kereta, terima sentuhan, jeda bila bergerak |
| `WebRenderer.java` | VirtualDisplay + WebView, tukar sentuhan jadi MotionEvent |
| `MainActivity.java` | App di telefon: cari / hantar link |
| `CarBridge.java` | Hubungkan telefon dengan skrin kereta |
| `assets/home.html` | Menu utama (jubin besar) |
