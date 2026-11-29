# WiFiRadar - ProGuard kurallari.
# Debug derlemede kullanilmaz; release derlemesi icin build.gradle.kts
# bu dosyayi referans alir, o yuzden dosyanin var olmasi gerekir.
-keep class com.ducknet53.wifiradar.** { *; }
