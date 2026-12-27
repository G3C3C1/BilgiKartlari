# Bilgi Kartları (QuickCard)

KPSS Tarih için çevrimdışı bilgi kartı uygulaması. Android, Kotlin, XML layout (Compose yok), viewBinding açık ama ekranlar `findViewById` kullanıyor. Sunucu, veritabanı ve izin yok.

- Paket: `com.alge.quickcard` (Play'e ilk yüklemeden sonra değişmez)
- minSdk 24, compileSdk/targetSdk 36
- Sürüm ayarları: kök `build.gradle.kts` (AGP, Kotlin) ve `app/build.gradle.kts` (bağımlılıklar düz yazılı)
- `gradle/libs.versions.toml` şu an **kullanılmıyor**

## Dosya haritası (`app/src/main/java/com/alge/quickcard/`)

| Dosya | Görevi |
|---|---|
| `SplashActivity` | Açılış animasyonu, 1,7 sn sonra ana ekran |
| `MainActivity` | İlerleme özeti, çalışma modu, konu listesi, alt konular, iletişim penceresi |
| `FlashcardActivity` | Kart çevirme, ileri/geri, karıştırma, biliyorum/bilmiyorum, kaydetme, sıfırlama |
| `TopicAdapter` | Konu listesi satırları (RecyclerView) |
| `Flashcard.kt` | `Flashcard`, `CardTopic`, `CardRepository` (tüm konuların listesi) |
| `StatsStore` | SharedPreferences kayıtları |
| `ReviewScheduler` | Aralıklı tekrar ve günlük seri hesabı |
| `SystemBarInsets.kt` | İçeriği durum/gezinme çubuğunun dışında tutar |
| `cards/*.kt` | Konu başına bir `object`: `cards` listesi ve `topic` |

Arayüz: `app/src/main/res/layout/` (`activity_splash`, `activity_main`, `activity_flashcard`, `item_topic`), renkler `values/colors.xml`, arka planlar `drawable/bg_*.xml`. Ekran metinlerinin çoğu Kotlin ve layout içine yazılı; `strings.xml` yalnızca uygulama adını tutuyor.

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
- Konu: yeni `object` oluştur, `Flashcard.kt` içindeki `CardRepository.topics` listesine ekle, testteki konu sırasını güncelle.

## Derleme ve yayın

- Test: `./gradlew testDebugUnitTest`
- AAB: Android Studio → Build → Generate Signed App Bundle
- Her yeni yüklemede `versionCode` artmalı.
- `.jks` ve şifreler repoya konmaz.

## Bilinen eksikler

- İletişim maili (`MainActivity`) doğrulanmalı.
- Ad tutarsız: "Bilgi Kartları" ve "QuickCard".
- Ekran dönünce kart ekranı başa sarıyor.
- Gizlilik politikası sayfası yok.
