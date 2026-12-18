# 🍎 Food Tracker

Yemeğinin fotoğrafını çek; uygulama yemeği **cihaz üzerinde çalışan bir yapay zekâ modeliyle** tanısın, kalorisini hesaplasın ve sağlıklı olup olmadığını söylesin. Günlük kalori ve su hedefini takip et, haftalık raporunu gör, hatırlatmalarla düzenini koru.

Kotlin ve XML arayüzlerle geliştirilmiş bir Android uygulamasıdır. İnternet bağlantısı gerektirmez; tüm veriler ve yemek tanıma işlemi telefonda gerçekleşir.

## Ekran Görüntüleri

| Bugün | Yemek Tanıma | Porsiyon ve Sağlık |
|:---:|:---:|:---:|
| <img src="screenshots/today.png" width="220"> | <img src="screenshots/add.png" width="220"> | <img src="screenshots/health.png" width="220"> |
| **Haftalık Rapor** | **Profil** | **Hatırlatmalar** |
| <img src="screenshots/report.png" width="220"> | <img src="screenshots/profile.png" width="220"> | <img src="screenshots/reminders.png" width="220"> |

## Özellikler

- **Yemek tanıma:** Galeriden fotoğraf seç ya da kamerayla çek; model yemeği tanır ve tüm olasılıkları yüzde olarak gösterir.
- **Porsiyon ve kalori:** Küçük, orta ve büyük porsiyon seçeneklerine göre gram ve kalori otomatik hesaplanır.
- **Sağlık kartı:** Her yemek *Sağlıklı*, *Dikkatli* veya *Sağlıksız* olarak etiketlenir; öneri ve daha sağlıklı bir alternatif sunulur.
- **Öğün türü:** Kahvaltı, öğle, akşam ve ara öğün; saate göre otomatik seçilir.
- **Günlük takip:** Kalori halkası, kalan kalori ve öğün listesi. Öğünler sola kaydırılarak silinebilir, silme işlemi geri alınabilir.
- **Su takibi:** Tek dokunuşla 250 ml ekleme, son bardağı geri alma ve kişiye özel günlük su hedefi.
- **Haftalık rapor:** Son 7 günün kalori ve su grafikleri, ortalamalar, hedefte kalınan gün sayısı ve sağlık dağılımı.
- **Hatırlatmalar:** Öğün ve su bildirimleri. Öğün zaten eklendiyse ya da su hedefine ulaşıldıysa bildirim gönderilmez.
- **Açılış ekranı, koyu tema** desteği ve Material 3 tasarım.

## Nasıl Çalışır?

### Yemek tanıma
1. Seçilen fotoğraf 224×224 boyutuna küçültülür.
2. TensorFlow Lite (LiteRT) modeli fotoğrafı 5 sınıftan birine atar: **hamburger, pizza, makarna, mercimek çorbası, salata**.
3. Modelin güveni **%90'ın altındaysa** kullanıcıya uyarı gösterilir.
4. Model yanılırsa kullanıcı **"Değiştir"** düğmesiyle doğru yemeği elle seçebilir.
5. Yemeğin porsiyon gramajı, 100 gramdaki kalorisi ve sağlık bilgisi `nutrition.json` dosyasından okunur.

### Günlük kalori hedefi
Bazal metabolizma hızı **Mifflin-St Jeor** formülüyle hesaplanır:

- Kadın: `BMR = 10 × kilo + 6,25 × boy − 5 × yaş − 161`
- Erkek: `BMR = 10 × kilo + 6,25 × boy − 5 × yaş + 5`

Sonuç, hareket düzeyine göre bir katsayıyla çarpılır (1,2 – 1,375 – 1,55 – 1,725 – 1,9) ve en yakın 10'a yuvarlanır. Profil ekranında Beden Kitle İndeksi (BKİ) de gösterilir.

### Günlük su hedefi
`kilo × 35 ml`, en yakın 100 ml'ye yuvarlanır. Profil yoksa varsayılan hedef 2000 ml'dir.

## Kullanılan Teknolojiler

| Alan | Teknoloji |
|---|---|
| Dil | Kotlin |
| Arayüz | XML, View Binding, Material 3 |
| Veritabanı | Room (Flow ile anlık güncelleme) |
| Yapay zekâ | LiteRT (TensorFlow Lite) |
| Grafikler | Canvas ile çizilen özel `View` sınıfları |
| Bildirimler | AlarmManager, BroadcastReceiver |
| Açılış ekranı | AndroidX SplashScreen |
| Eşzamanlılık | Kotlin Coroutines |

## Proje Yapısı

```
app/src/main/java/com/elffgkce/foodtracker/
├── data/        Room varlıkları, DAO'lar, veritabanı ve hesaplamalar
├── ml/          Görüntü yükleme ve yemek sınıflandırıcı
├── reminder/    Hatırlatma zamanlayıcı ve bildirim alıcısı
├── ui/          Ekranlar (Bugün, Ekle, Rapor, Profil) ve grafik bileşenleri
└── MainActivity.kt

app/src/main/assets/
├── food_model.tflite   Yemek tanıma modeli
├── labels.txt          Sınıf adları
└── nutrition.json      Porsiyon, kalori ve sağlık bilgileri
```

## Bilinen Kısıtlar

- Model yalnızca **5 yemek türünü** tanır. Bu beş yemekten biri olmayan bir fotoğraf da en çok benzediği sınıfa atanır. Bu yüzden düşük güven uyarısı ve elle düzeltme seçeneği eklenmiştir.
- Kalori değerleri ortalama porsiyonlara dayanan **tahminlerdir**; tarife ve malzemeye göre değişebilir.
- Uygulama tıbbi tavsiye yerine geçmez.

## Kurulum

1. Depoyu klonlayın:
   ```
   git clone https://github.com/elffgkce/food-tracker-android.git
   ```
2. Projeyi **Android Studio** ile açın ve Gradle senkronizasyonunun bitmesini bekleyin.
3. Bir emülatör ya da gerçek cihaz seçip **Run** ile çalıştırın.

**Gereksinimler:** Android 7.0 (API 24) ve üzeri.

## Test

Uygulama Android Studio emülatöründe (Pixel 8, API 37) ve gerçek bir cihazda (**Xiaomi 14T Pro**) test edilmiştir.