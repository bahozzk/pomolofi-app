# 🎧 PomoLofi — Focus Timer, Lo-Fi Soundscapes & Zen Mode

**Pomodoro odaklanma zamanlayıcısını, özelleştirilebilir Lo-Fi/doğa ses mikserini, Zen Modu’nu ve ana ekran widget’larını tek bir çatıda birleştiren modern Android uygulaması.**

*Odaklanın, arka plan sesleriyle kendi atmosferinizi oluşturun ve verimlilik istatistiklerinizi takip edin.*

## 📖 Proje Hakkında

**PomoLofi**, derin odaklanma ve verimlilik için tasarlanmış modern bir Android uygulamasıdır. Klasik Pomodoro tekniğini; kesintisiz arka plan servisi (`TimerService`), dikkat dağıtıcı uygulamaları engelleyen **Zen Modu** (`ZenService`), 12 farklı yerleşik ortam sesiyle çalışan **Soundscape Mixer** ve etkileşimli **ana ekran widget’ları** ile birleştirir.

**Jetpack Compose** ile geliştirilen arayüz; dinamik ortam arka planları, **Inter** tipografi ailesi, **Room** tabanlı yerel istatistik veritabanı (şema geçiş geçmişiyle birlikte) ve **11 dilde** tam yerelleştirme desteği sunar.

## ✨ Öne Çıkan Özellikler

* **⏱️ Gelişmiş Zamanlayıcı & Hızlı Erişim**
  * `TimerService` ve `TimerStateManager` ile arka planda ve ekran kapalıyken kesintisiz çalışan odaklanma/mola zamanlayıcısı
  * **Quick Settings Tile** (`TimerTileService`) ile bildirim panelinden hızlı erişim
  * `FuseStartButton`, `ModeToggle` ve `CycleProgressIndicator` ile akıcı odaklanma deneyimi

* **🌧️ Yerleşik Ses Mikseri (Soundscape Mixer)**
  * Uygulama içinde hazır bulunan 12 yüksek kaliteli ses dosyası: `lofi`, `beats`, `chill`, `calm`, `monume`, `rain`, `fire`, `night`, `beach`, `birds`, `library` ve `alarm`
  * `SoundOrbs` ve `SoundscapeMixerSheet` ile birden fazla ortam sesini aynı anda karıştırma ve `EqualizerIndicator` görselleştirmesi

* **🧘 Zen Modu & Odak Koruması**
  * `ZenService` ve `ZenOverlayActivity` ile odaklanma sırasında dikkat dağıtıcı unsurları en aza indiren Zen Modu
  * `WhitelistedAppsScreen` ile izin verilen uygulamaları özelleştirme

* **📊 Verimlilik İstatistikleri & Isı Haritası**
  * **Room Database** (`AppDatabase`, `SessionDao`, `SessionEntity`) ile tüm odaklanma oturumlarının yerel kaydı ve şema geçmişi (`1.json`, `2.json`, `3.json`)
  * `ProductivityHeatmap`, `WeeklyChart`, `TagDistributionChart`, `DayStreak` ve `InsightCards` ile detaylı ilerleme analizi

* **📱 Ana Ekran Widget’ları (3 Farklı Widget)**
  * **Live Session Pill Widget** (`LiveSessionPillWidget`): Devam eden oturumu doğrudan ana ekrandan takip etme
  * **Mini Streak Widget** (`MiniStreakWidget`): Günlük seri (streak) takibi
  * **Weekly Dashboard Widget** (`WeeklyDashboardWidget`): Haftalık odaklanma özeti

* **🎨 Tema, Abonelik & Gelir Modeli**
  * Dinamik arka planlar (`DynamicAmbientBackground`, `ZenCanvasBackground`) ve özelleştirilebilir tema ayarları
  * `BillingManager` ve `SubscriptionPage` ile abonelik/premium altyapısı
  * `AdManager` ve `NativeAdView` (`ad_compact.xml`, `ad_unified.xml`) ile yerel reklam entegrasyonu

* **🌍 Çoklu Dil Desteği (11 Dil)**
  * `locales_config.xml` ve `LanguagePicker` ile **İngilizce (Varsayılan)**, **Türkçe (`tr`)**, **Arapça (`ar`)**, **Almanca (`de`)**, **İspanyolca (`es`)**, **Fransızca (`fr`)**, **İtalyanca (`it`)**, **Japonca (`ja`)**, **Rusça (`ru`)**, **Ukraynaca (`uk`)** ve **Çince (`zh`)** desteği.

## 🏗️ Proje Yapısı

```text
app/src/main/java/com/bahoz/pomolofi/
├── billing/               # Uygulama içi satın alma ve abonelik (BillingManager)
├── data/                  # Room veritabanı, DAO ve Entity (AppDatabase, SessionDao, SessionEntity)
├── monetization/          # Reklam ve oturum yönetimi (AdManager, NativeAdView, SessionManager)
├── repository/            # Tercih, ayar, tema ve istatistik repository'leri
├── service/               # Arka plan servisleri (TimerService, ZenService, TimerTileService)
├── ui/
│   ├── components/        # Paylaşılan UI bileşenleri (Equalizer, ZenDialog, TagSelector vb.)
│   └── theme/             # Renkler, tipografi (Inter) ve tema tanımları
├── view/
│   ├── home/              # Ana ekran, ses küreleri (SoundOrbs) ve mikser paneli
│   ├── onboard_login/     # Onboarding, giriş ve kayıt ekranları
│   ├── profile/           # Hesap ve abonelik ekranları
│   ├── session/           # Aktif oturum zamanlayıcısı ve özet ekranı
│   ├── settings/          # Dil, tema, ses, etiket, davranış ve izinli uygulama ayarları
│   └── statics/           # Isı haritası, haftalık grafik, etiket dağılımı ve seri kartları
├── viewmodel/             # HomeViewModel, StatisticsViewModel, WhitelistedAppsViewModel
└── widget/                # Ana ekran widget'ları ve durum yöneticisi (WidgetStateManager)
```

## 🛠️ Kullanılan Teknolojiler

| Kategori | Teknoloji / Yapı |
| :--- | :--- |
| **Dil** | Kotlin |
| **UI Framework** | Jetpack Compose, Material 3, Custom Canvas |
| **Mimari** | MVVM + Repository Pattern |
| **Yerel Veritabanı** | Room (`AppDatabase`, şema geçmişi `app/schemas/` altında) |
| **Arka Plan & Sistem** | Foreground Service (`TimerService`, `ZenService`), Quick Settings Tile |
| **Widget'lar** | Android App Widgets (`LiveSessionPill`, `MiniStreak`, `WeeklyDashboard`) |
| **Gelir & Abonelik** | Google Play Billing (`BillingManager`), Native Ads (`AdManager`) |
| **Tipografi** | Yerleşik `Inter` font ailesi (`app/src/main/res/font/`) |
| **Build Sistemi** | Gradle Kotlin DSL (`build.gradle.kts`) & Version Catalog (`libs.versions.toml`) |

## 🚀 Kurulum ve Çalıştırma

### 1. Gereksinimler
* **Android Studio** (güncel sürüm önerilir)
* **JDK 17+** (proje Gradle yapılandırmasıyla uyumlu)

### 2. Depoyu Klonlayın
```bash
git clone https://github.com/bahozzk/pomolofi-app.git
cd pomolofi-app
```

### 3. Firebase Yapılandırması (İsteğe Bağlı / Kullanıyorsanız)
Güvenlik nedeniyle `app/google-services.json` dosyası bu public depoya **dahil edilmemiştir**. Projenizde Firebase servislerini kullanıyorsanız:
1. [Firebase Console](https://console.firebase.google.com/) üzerinden kendi projenizi açın.
2. **Project settings → General → Your apps** bölümünden Android uygulamanızı seçip `google-services.json` dosyasını indirin (paket adı: `com.bahoz.pomolofi`).
3. İndirdiğiniz dosyayı **`app/google-services.json`** konumuna yerleştirin.

### 4. Derleyin ve Çalıştırın
* Projeyi **Android Studio** ile açın, Gradle senkronizasyonunun tamamlanmasını bekleyin ve bir emülatör veya fiziksel cihaz seçerek çalıştırın.
* Veya terminal üzerinden debug APK derlemek için:
```bash
./gradlew assembleDebug
```

## 🧪 Testler

```bash
./gradlew testDebugUnitTest
```

## 📱 Ekran Görüntüleri

*(Uygulamanın ekran görüntülerini `docs/screenshots/` klasörüne ekleyip aşağıdaki tabloyu güncelleyebilirsiniz.)*

| Ana Ekran & Ses Mikseri | Aktif Oturum & Zen Modu | İstatistikler & Isı Haritası | Widget'lar & Ayarlar |
| :---: | :---: | :---: | :---: |
| *Yakında* | *Yakında* | *Yakında* | *Yakında* |

## 🤝 Katkıda Bulunma

1. Bu depoyu **fork**'layın.
2. Yeni bir dal oluşturun (`git checkout -b feature/yeni-ozellik`).
3. Değişikliklerinizi commit edin (`git commit -m "feat: yeni ozellik eklendi"`).
4. Dalınızı gönderin (`git push origin feature/yeni-ozellik`).
5. Bir **Pull Request** açın.

---

Geliştiren: [**@bahozzk**](https://github.com/bahozzk)