# WiFiRadar

Wi-Fi ağ tarayıcı ve hız testi uygulaması. Kotlin + Jetpack Compose (Material 3, koyu tema).

## Özellikler

- **Ağ Tarayıcı:** Bağlı olunan Wi-Fi ağının alt ağını tarar, aktif cihazların IP adresini, ana bilgisayar adını, MAC adresini ve üretici tahminini (OUI) listeler. Açık portları da gösterir.
- **Hız & Ping Testi:** Tek tuşla ping (ms), indirme (Mbps) ve yükleme (Mbps) hızını ölçer. Testler Cloudflare hız testi uç noktalarına karşı yapılır.
- **Neon Radar Animasyonu:** Tarama sırasında dönen, parlayan radar animasyonu; bulunan cihazlar radarda nokta olarak belirir.
- **Hız İbresi (Gauge):** Hız testi sırasında akıcı hareket eden dijital gösterge.

## İzinler

- `INTERNET`, `ACCESS_NETWORK_STATE`, `ACCESS_WIFI_STATE`
- `ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION` — Android 10+ cihazlarda Wi-Fi ağ adını (SSID) okumak için gereklidir.

## Derleme

GitHub Actions, her `main` push'unda debug APK derler. APK, Actions sayfasındaki Artifacts bölümünden veya Releases bölümünden indirilebilir.
