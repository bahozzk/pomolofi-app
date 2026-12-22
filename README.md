<div align="center">

# 🚄 Voyager — European Multi-Modal Travel Planner

**Avrupa genelinde tren ve otobüs rotalarını tek bir çatı altında planlayan, modern, çevrimdışı destekli Android uygulaması.**

[![Platform](https://img.shields.io/badge/Platform-Android-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://developer.android.com/)
[![Language](https://img.shields.io/badge/Kotlin-2.x-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![UI](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![Architecture](https://img.shields.io/badge/Architecture-Clean%20%2B%20MVVM-FF6F00?style=for-the-badge)](https://developer.android.com/topic/architecture)
[![Firebase](https://img.shields.io/badge/Backend-Firebase%20%26%20Firestore-FFCA28?style=for-the-badge&logo=firebase&logoColor=black)](https://firebase.google.com/)

*FlixBus, Itabus, RegioJet, Transitous ve OSRM entegrasyonlarıyla Avrupa’yı keşfedin.*

</div>

---

## 📖 Proje Hakkında

**Voyager**, Avrupa’daki demiryolu ve şehirlerarası otobüs ağlarını birleştirerek kullanıcıların en uygun rotaları bulmasını, aktarmalarını görselleştirmesini ve seyahat planlarını yönetmesini sağlayan modern bir Android uygulamasıdır.

**Clean Architecture** prensipleriyle modüler olarak tasarlanan uygulama; **Jetpack Compose** arayüzü, **Room** tabanlı çevrimdışı önbellekleme, **Firebase** kimlik doğrulama/senkronizasyon altyapısı ve özel çizilmiş **Avrupa Demiryolu Haritası (Canvas)** ile akıcı bir deneyim sunar.

---

## ✨ Öne Çıkan Özellikler

* **🗺️ Çoklu Ulaşım & Rota Planlama**
  * **Transitous API** ile Avrupa genelinde demiryolu ve toplu taşıma bağlantıları
  * **FlixBus**, **Itabus** ve **RegioJet** servis entegrasyonları ile otobüs rotaları ve fiyatlandırma altyapısı
  * **OSRM** desteği ile rota geometrisi ve `PolylineDecoder` ile harita üzerinde güzergah çizimi
* **🎨 Özel Görselleştirme & Harita Deneyimi**
  * `EuropeanRailMapCanvas`, `JourneyMapContent` ve `GlobalTripsMapContent` ile etkileşimli rota ve seyahat haritaları
  * Zengin tasarım token sistemi (`VoyagerTokens`, `VoyagerExtendedColors`, `VoyagerDimens`)
  * Gelişmiş **Tema Ayarları** (`ThemeSettingsScreen`) ve özel tarih/saat/ülke seçicileri
* **🧳 Seyahat Yönetimi & Çevrimdışı Destek**
  * Seyahat (Trip) oluşturma, yolculukları (Journey) gezilere kaydetme ve etap bazlı (`LegCard`) detay görüntüleme
  * **Room Database** (`VoyagerDatabase`) ile kaydedilen seyahatlere çevrimdışı erişim
  * `OfflineSettingsScreen` ve `PassSettingsScreen` ile özelleştirilebilir seyahat tercihleri
* **🔐 Kimlik Doğrulama & Bulut Senkronizasyonu**
  * Firebase Authentication tabanlı kullanıcı girişi ve profil yönetimi
  * Cloud Firestore (`FirestoreTripDto`) ile seyahat verilerini senkronize etme altyapısı
* **🌍 Çoklu Dil Desteği (7 Dil)**
  * Uygulama içi dil seçimi (`LanguageSettingsScreen` ve `locales_config.xml`) ile **İngilizce (Varsayılan)**, **Almanca (`de`)**, **İspanyolca (`es`)**, **Fransızca (`fr`)**, **İtalyanca (`it`)**, **Felemenkçe (`nl`)** ve **Lehçe (`pl`)** desteği.

---

## 🏗️ Mimari Yapı

Voyager, sürdürülebilirlik ve test edilebilirlik için **Clean Architecture (Presentation → Domain → Data)** katmanlarını benimser.

```text
app/src/main/java/com/bahoz/voyager/
├── core/                  # Uygulama geneli çekirdek bileşenler
│   ├── navigation/        # Compose Navigation (AppNavigation, Routes)
│   ├── theme/             # Material 3 tema, renkler, tipografi ve tokenlar
│   └── utils/             # Şehir kategorizasyonu, istasyon temizleyici, polyline çözücü vb.
├── data/                  # Veri katmanı
│   ├── local/             # Room veritabanı, DAO'lar, Entity'ler ve JSON dönüştürücüler
│   ├── remote/            # Retrofit API servisleri (FlixBus, Itabus, RegioJet, Transitous, OSRM), DTO'lar ve Firestore
│   └── repository/        # Repository implementasyonları
├── di/                    # Bağımlılık Enjeksiyonu modülleri (Auth, Database, Network)
├── domain/                # İş mantığı katmanı
│   ├── models/            # Uygulama modelleri (Journey, Leg, Station, Trip, UserProfile vb.)
│   ├── repository/        # Repository arayüzleri (Contract)
│   └── usecase/           # UseCase sınıfları (GetJourneyPlanUseCase, GetStationsUseCase)
└── presentation/          # Arayüz katmanı (Jetpack Compose + ViewModel)
    ├── auth/              # Giriş / Kayıt ekranları ve ViewModel
    ├── components/        # Paylaşılan UI bileşenleri (Harita Canvas, BottomBar, Picker'lar)
    ├── home/              # Ana keşif ekranı (HomeScreen)
    ├── planner/           # Seyahat planlayıcı, gezi ve rota detay ekranları
    ├── profile/           # Profil, tema, dil, pass ve çevrimdışı ayar ekranları
    └── search/            # İstasyon arama ve rota sonuç ekranları
```

---

## 🛠️ Kullanılan Teknolojiler

| Kategori | Teknoloji / Yapı |
| :--- | :--- |
| **Dil** | Kotlin |
| **UI Framework** | Jetpack Compose, Material 3, Custom Canvas |
| **Mimari** | Clean Architecture, MVVM |
| **Bağımlılık Enjeksiyonu** | Modüler DI (`AuthModule`, `DatabaseModule`, `NetworkModule`) |
| **Yerel Veritabanı** | Room (`VoyagerDatabase`, `SavedJourneyDao`, `TripDao`) |
| **Ağ / API** | Transitous, FlixBus, Itabus, RegioJet, OSRM |
| **Backend & Auth** | Firebase Authentication, Cloud Firestore |
| **Build Sistemi** | Gradle Kotlin DSL (`build.gradle.kts`) & Version Catalog (`libs.versions.toml`) |
| **Test** | JUnit Unit Testleri & Android Instrumented Testleri |

---

## 🚀 Kurulum ve Çalıştırma

Projeyi kendi bilgisayarınızda çalıştırmak için aşağıdaki adımları izleyebilirsiniz:

### 1. Gereksinimler
* **Android Studio** (güncel sürüm önerilir)
* **JDK 17+** (proje Gradle yapılandırmasıyla uyumlu)
* Geçerli bir **Firebase** projesi (kimlik doğrulama ve Firestore özellikleri için)

### 2. Depoyu Klonlayın
```bash
git clone https://github.com/bahozzk/voyager-app.git
cd voyager-app
```

### 3. Firebase Yapılandırmasını Ekleyin (`google-services.json`)
Güvenlik nedeniyle `app/google-services.json` dosyası bu public depoya **dahil edilmemiştir**.
1. [Firebase Console](https://console.firebase.google.com/) üzerinde kendi projenizi oluşturun veya mevcut projenizi açın.
2. **Project settings → General → Your apps** bölümünden Android uygulamanızı ekleyin (paket adı: `com.bahoz.voyager`).
3. İndirdiğiniz `google-services.json` dosyasını **`app/google-services.json`** konumuna yerleştirin.
4. *(İsteğe bağlı)* Google ile giriş kullanıyorsanız yerel bilgisayarınızın **debug SHA-1** parmak izini Firebase Console'a ekleyin.

### 4. Projeyi Derleyin ve Çalıştırın
* Projeyi **Android Studio** ile açın, Gradle senkronizasyonunun tamamlanmasını bekleyin ve bir emülatör veya fiziksel cihaz seçerek çalıştırın.
* Veya terminal üzerinden derlemek için:
```bash
./gradlew assembleDebug
```

---

## 🧪 Testler

Proje; şehir kategorizasyonu, istasyon adı temizleme/biçimlendirme, polyline çözümleme, ülke kodu yardımcıları ve otobüs entegrasyonları için kapsamlı birim testleri içerir:

* `BusIntegrationTest.kt`
* `CityCategorizationEngineTest.kt`
* `CountryCodeHelperTest.kt`
* `MatchDtoTest.kt`
* `PolylineDecoderTest.kt`
* `RegioJetLocationTest.kt`
* `StationNameCleanerTest.kt`
* `StationNameFormatterTest.kt`
* `TransportModeFormatterTest.kt`

Tüm birim testlerini çalıştırmak için:
```bash
./gradlew testDebugUnitTest
```

---

## 📱 Ekran Görüntüleri

*(Uygulamanın ekran görüntülerini `docs/screenshots/` klasörüne ekleyip aşağıdaki tabloyu güncelleyebilirsiniz.)*

| Ana Ekran | Arama & Sonuçlar | Seyahat & Harita | Profil & Tema |
| :---: | :---: | :---: | :---: |
| *Yakında* | *Yakında* | *Yakında* | *Yakında* |

---

## 🤝 Katkıda Bulunma

Katkılar, hata bildirimleri ve özellik önerileri memnuniyetle karşılanır!
1. Bu depoyu **fork**'layın.
2. Yeni bir dal oluşturun (`git checkout -b feature/yeni-ozellik`).
3. Değişikliklerinizi commit edin (`git commit -m "feat: yeni ozellik eklendi"`).
4. Dalınızı gönderin (`git push origin feature/yeni-ozellik`).
5. Bir **Pull Request** açın.

---

<div align="center">

Geliştiren: **[@bahozzk](https://github.com/bahozzk)**

</div>