# TarihKart (Bilgi Kartları)

KPSS Tarih için çevrimdışı bilgi kartı uygulaması. Android, Kotlin, XML layout (Compose yok), viewBinding açık ama ekranlar `findViewById` kullanıyor. Sunucu, veritabanı ve izin yok.

- Paket: `com.alge.quickcard` (Play'e ilk yüklemeden sonra değişmez)
- minSdk 24, compileSdk/targetSdk 36
- Sürüm ayarları: kök `build.gradle.kts` (AGP, Kotlin) ve `app/build.gradle.kts` (bağımlılıklar düz yazılı)
- `gradle/libs.versions.toml` şu an **kullanılmıyor**

## Dosya haritası (`app/src/main/java/com/alge/quickcard/`)

| Dosya | Görevi |
|---|---|
| `SplashActivity` | Açılış animasyonu, 1,9 sn sonra ana ekran |
| `MainActivity` | İlerleme özeti, çalışma modu, konu listesi, alt konular, iletişim penceresi |
| `FlashcardActivity` | Kart çevirme, kaydırma, karıştırma, biliyorum/bilmiyorum, kaydetme, sıfırlama |
| `TopicAdapter` | Konu listesi satırları (RecyclerView) |
| `TopicStyle` | Konu adı → listedeki simge |
| `ThemedViews.kt` | Temadan bağımsız görünümler: arka plan, kart yüzü, amblem, logo, mühür |
| `Ornament.kt` | **Temaya özel çizimler** (giyoş deseni, kart yüzü, damga) |
| `HeroScene.kt` | Ana ekranın üst sahnesi: Atatürk portresi (`drawable-nodpi/hero.webp`) ve arkasında dönen rozet (yalnızca bu uygulamada) |
| `Flashcard.kt` | `Flashcard`, `CardTopic`, `CardRepository` (tüm konuların listesi) |
| `StatsStore` | SharedPreferences kayıtları |
| `ReviewScheduler` | Aralıklı tekrar ve günlük seri hesabı |
| `SystemBarInsets.kt` | Arka planı tam ekran yapar, `contentRoot` içeriğini sistem çubuklarının dışında tutar |
| `cards/*.kt` | Konu başına bir `object`: `cards` listesi ve `topic` |

Arayüz: `app/src/main/res/layout/` (`activity_splash`, `activity_main`, `activity_flashcard`, `item_topic`), yatay kart ekranı `layout-land/`, renkler `values/colors.xml`, buton biçimleri `values/styles.xml`, fontlar `font/` (başlık: Jost, metin: PT Serif). Ekran metinlerinin çoğu Kotlin ve layout içine yazılı; `strings.xml` uygulama adını, ekrandaki marka adını ve iletişim mailini tutuyor. Font ve ikon lisansları `licenses/` içinde.

## Vatandaşlık uygulamasıyla ortaklık

`VatandaslikQuickCard` aynı ekranları ve aynı mantığı kullanır. Paket adı dışında **birebir aynı** dosyalar: `MainActivity`, `FlashcardActivity`, `SplashActivity`, `TopicAdapter`, `ThemedViews`, `SystemBarInsets`, `StatsStore`, `ReviewScheduler` ve `main_hero` dışındaki layoutlar. Birinde yapılan düzeltme diğerine de kopyalanmalı. Görünüş farkı yalnızca `Ornament.kt`, `TopicStyle.kt`, `HeroScene.kt`, `main_hero.xml`, `values/`, `font/` ve ikonlardadır.

## Akış

`Splash → Main → Flashcard`. Flashcard'a iki Intent değeri gider:

- `TOPIC`: konu adı, grup adı ya da `RANDOM` (tüm kartlar)
- `MODE`: `NORMAL`, `KNOWN`, `UNKNOWN`, `SAVED`, `DUE` (bugün tekrar edilecekler)

Gruplar (`Osmanlı`, `Atatürk Dönemi`) `CardTopic.parentName` ile kurulur. Sabitler `CardTopic` içinde.

## Kayıtlar

Kart anahtarı: `"<card.topic>::<card.question>"`.

> **Dikkat:** Soru metnini ya da karttaki konu adını değiştirirsen kullanıcının o karttaki ilerlemesi ve yıldızı kaybolur.

| Prefs | İçerik |
|---|---|
| `flashcard_stats` | biliyor / bilmiyor |
| `flashcard_favorites` | yıldızlı kartlar |
| `flashcard_review` | tekrar zamanı, başarılı tekrar sayısı, günlük seri |

Tekrar aralıkları: 1, 3, 7, 14, 30, 60 gün. Bilinmeyen kart 1 güne döner.

## Kart / konu ekleme

- Kart: ilgili `cards/*.kt` listesine `Flashcard("soru", "cevap", "konu adı")`.
- Konu: yeni `object` oluştur, `Flashcard.kt` içindeki `CardRepository.topics` listesine ve `TopicStyle.kt` içine ekle, testteki konu sırasını güncelle.

## Derleme ve yayın

- Test: `./gradlew testDebugUnitTest`
- Deneme APK'sı: GitHub → Actions → **Test APK** → Run workflow
- AAB: Android Studio → Build → Generate Signed App Bundle
- Her yeni yüklemede `versionCode` artmalı.
- `.jks` ve şifreler repoya konmaz.

## Bilinen eksikler

- Ad tutarsız: ekranda "TarihKart", telefondaki uygulama adı "Bilgi Kartları".
- Gizlilik politikası sayfası yok.
