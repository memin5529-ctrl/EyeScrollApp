# Gözle Kaydır (EyeScrollApp)

Sol gözünüzü kapattığınızda sayfayı **aşağı**, sağ gözünüzü kapattığınızda sayfayı **yukarı** kaydıran Android uygulaması.

## Özellikler
- **Cihaz İçi ML Kit Yüz Algılama + CameraX:** İnternet bağlantısı gerekmeden ön kameradan göz açıklık oranını gerçek zamanlı ölçer.
- **Sistem Geneli Kaydırma (`AccessibilityService`):** Tarayıcı, Instagram, PDF okuyucu veya herhangi bir uygulamada sayfayı yukarı/aşağı kaydırır.
- **Doğal Göz Kırpma Koruması:** İki göz aynı anda kapandığında (normal göz kırpma) tetiklenmez; yalnızca tek göz kapatıldığında kaydırma yapar.
- **Özelleştirilebilir Ayarlar:** Kaydırma bekleme süresi (cooldown) ve kamera yönüne göre sol/sağ göz ters çevirme anahtarı.

## Kurulum (Android Studio)
1. Bu klasörü Android Studio ile **Open** diyerek açın.
2. Gradle senkronizasyonunun tamamlanmasını bekleyin (minSdk 26 / Android 8.0+, targetSdk 34).
3. Fiziksel bir Android telefonda çalıştırın (ön kamera gereklidir).
4. Uygulama içinde:
   - **Kamera ve Bildirim İzni Ver** butonuna dokunun.
   - **Erişilebilirlik Ayarlarını Aç** diyerek **Gözle Kaydır Erişilebilirlik Servisi**'ni etkinleştirin.
   - **Göz Takibini Başlat** butonuna dokunun ve test alanında veya başka bir uygulamada deneyin.
