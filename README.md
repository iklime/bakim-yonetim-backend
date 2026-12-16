# Akıllı Bakım Yönetim Sistemi – Backend

Spring Boot ile yazılmış REST API. Ekipman, arıza, iş talebi, stok, periyodik kontrol, bildirim, raporlama ve kalan ömür (RUL) tahmini işlemlerini yönetir; tahmin için ML servisini (FastAPI) çağırır.

> Sistemin diğer parçaları: [`bakim-yonetim-frontend`](https://github.com/iklime/bakim-yonetim-frontend) (React arayüzü) ve [`bakim-yonetim-ml`](https://github.com/iklime/bakim-yonetim-ml) (RUL tahmin servisi).

## Teknolojiler

| Teknoloji | Kullanım amacı |
| --- | --- |
| Java 17+, Spring Boot 4.1 | Uygulama çatısı |
| Spring Data JPA (Hibernate) | ORM, veritabanı erişimi |
| Spring Security + JWT (jjwt 0.12) | Kimlik doğrulama ve rol bazlı yetkilendirme |
| Spring Mail | Giriş doğrulama kodunun e-postayla gönderilmesi |
| Bean Validation | Gelen verinin doğrulanması |
| springdoc-openapi (Swagger) | API dokümantasyonu |
| Apache POI | Excel raporları |
| ZXing | Ekipman QR kodları |
| Lombok | Tekrarlayan kodun azaltılması |
| PostgreSQL | Veritabanı |

## Gereksinimler

- Java 17 veya üzeri (başlatma script'leri Java 21 kullanır)
- PostgreSQL (varsayılan: `localhost:5432`)
- Giriş için e-posta gönderebilen bir SMTP hesabı (ör. Gmail uygulama şifresi)
- Tahmin özelliği için çalışan ML servisi (`http://localhost:8000`)

## Kurulum ve çalıştırma

1. PostgreSQL'de bir veritabanı oluşturun (veya varsayılan `postgres` veritabanını kullanın):

   ```sql
   CREATE DATABASE <veritabani_adi>;
   ```

2. `src/main/resources/application.properties` dosyasındaki ayarları düzenleyin:

   ```properties
   spring.datasource.url=jdbc:postgresql://localhost:5432/<veritabani_adi>
   spring.datasource.username=<kullanici>
   spring.datasource.password=<sifre>
   spring.jpa.hibernate.ddl-auto=update

   spring.mail.username=<gonderen_eposta>
   spring.mail.password=<uygulama_sifresi>
   ```

   > Şifreleri ve JWT gizli anahtarını depoya açık yazmayın. Spring Boot bu değerleri ortam değişkenlerinden de okur: `SPRING_DATASOURCE_PASSWORD`, `SPRING_MAIL_USERNAME`, `SPRING_MAIL_PASSWORD`, `JWT_SECRET` (en az 32 karakter).

3. Uygulamayı başlatın:

   ```bash
   ./mvnw spring-boot:run
   ```

   Windows'ta: `mvnw.cmd spring-boot:run`

Uygulama `http://localhost:8080` adresinde çalışır, tüm uçlar `/api` altındadır. Tablolar ilk açılışta Hibernate tarafından entity sınıflarından otomatik oluşturulur (`ddl-auto=update`).

## API dokümantasyonu

Uygulama çalışırken tüm uçlar Swagger arayüzünde listelenir ve denenebilir:

```
http://localhost:8080/swagger-ui.html
```

## Proje yapısı

Katmanlı mimari kullanılmıştır:

```
Controller  →  Service (interface + impl)  →  Repository  →  Entity
                    ↕
                   DTO
```

- **controller/**: HTTP isteklerini karşılar (19 controller).
- **service/**: İş kuralları ve durum geçişleri; `ExcelExportService` raporları üretir.
- **repository/**: Spring Data JPA ile veritabanı sorguları.
- **entity/**: Veritabanı tablolarının karşılığı (19 entity + ortak alanlar için `BaseEntity`).
- **dto/**: API'ye giren ve çıkan veri.
- **security/**, **config/**: JWT filtresi, güvenlik ve CORS ayarları.
- **scheduler/**: Her sabah çalışan zamanlanmış görevler: 09:00'da periyodik bakımı yaklaşan ekipmanları, 09:30'da kritik stokları kontrol eder.

## REST uçları

| Uç | Açıklama |
| --- | --- |
| `/api/auth` | `send-code`, `verify-code`: iki adımlı giriş (herkese açık) |
| `/api/users` | Kullanıcı yönetimi (ADMIN, SEF, YONETICI; ekleme/düzenleme yalnızca ADMIN) |
| `/api/equipment` | Ekipmanlar; `/{id}/qr-code` ekipmanın QR kodunu PNG olarak döner |
| `/api/breakdown-reports` | Arıza raporları; `/{id}/start` (üstlen), `/{id}/close` (kapat) |
| `/api/work-requests` | İş talepleri: `/approve`, `/reject`, `/complete`, `/confirm` ve stok düşen `-with-stock` sürümleri |
| `/api/periodic-checks` | Periyodik kontroller; `/due-soon` ile yaklaşanlar, `/{id}/mark-completed` |
| `/api/maintenance-records` | Bakım geçmişi |
| `/api/stock-items` | Yedek parça stoğu; `/page` sayfalı arama |
| `/api/stock-movements` | Stok giriş/çıkış hareketleri |
| `/api/sensor-readings` | Ekipman sensör okumaları |
| `/api/predictions` | `/generate/{equipmentId}`: ML servisinden RUL tahmini alır ve kaydeder |
| `/api/dashboard/summary` | Dashboard özeti |
| `/api/analytics` | Rapor grafikleri için istatistikler |
| `/api/reports` | Excel raporları: `/is-istekleri/excel`, `/arizalar/excel` (`baslangicTarihi`, `bitisTarihi` parametreleri, `yyyy-MM-dd`), `/stok/excel` |
| `/api/notifications` | Bildirimler; `/unread`, `/{id}/read` |
| `/api/departments` | Bölümler |
| `/api/entities` | Fabrika / tesis yapısı |
| `/api/attachments` | Dosya yükleme (`/upload`) ve indirme (`/download/{dosyaAdi}`) |

Ayrıntılı istek/yanıt örnekleri için Swagger arayüzüne bakın.

## Kimlik doğrulama ve roller

Giriş şifresiz, e-posta doğrulama koduyla yapılır:

1. `POST /api/auth/send-code?kullaniciKodu=<kod>`: kullanıcının kayıtlı e-postasına 6 haneli, 5 dakika geçerli bir kod gönderilir.
2. `POST /api/auth/verify-code?kullaniciKodu=<kod>&kod=<6_haneli_kod>`: kod doğruysa yanıtta bir JWT döner (7 gün geçerli).
3. Sonraki her istekte başlığa eklenir: `Authorization: Bearer <token>`

| Rol | Yetki örnekleri |
| --- | --- |
| ADMIN | Tüm işlemler, kullanıcı yönetimi, silme işlemleri |
| SEF | İş taleplerinde ilk onay |
| YONETICI | İş taleplerinde ikinci onay |
| TEKNISYEN | Bakımı yürütme, arızayı üstlenme/kapatma, stok işlemleri |
| OPERATOR | Arıza raporu ve iş talebi oluşturma |

Kurallar `SecurityConfig` sınıfında ve controller'lardaki `@PreAuthorize` ifadelerinde tanımlıdır. CORS yalnızca `http://localhost:5173` için açıktır.

## Durum akışları

İş talebi:

```
BEKLEMEDE → SEF_ONAYLADI → YONETICI_ONAYLADI → BAKIMDA → ISTEK_SAHIBI_ONAY_BEKLIYOR → TAMAMLANDI
```

Yan durumlar: `REDDEDILDI` (şef veya yönetici reddederse), `TEKNISYENE_GERI_GONDERILDI` (talep sahibi işi onaylamazsa).

Diğer durumlar:

- Ekipman: `AKTIF`, `BAKIMDA`, `ARIZALI`, `DEVRE_DISI`
- Arıza raporu: `BEKLEMEDE`, `INCELENIYOR`, `ACIK`, `DEVAM_EDIYOR`, `COZULDU`

## Demo kullanıcıları

Şifre yoktur; giriş kullanıcı kodu ve e-postaya gelen kodla yapılır. Bu yüzden demo kullanıcılarının e-posta adresleri, kodu alabileceğiniz gerçek adresler olmalıdır. Kullanıcılar ADMIN tarafından arayüzdeki Admin Paneli'nden eklenir.

| Rol | Kullanıcı kodu |
| --- | --- |
| ADMIN | `<doldurun>` |
| OPERATOR | `<doldurun>` |
| SEF / YONETICI / TEKNISYEN | `<doldurun>` |

## Ekip

- Sinan Sarıtaş
- İklime Hatun Kurt

İnternet Programlama dersi dönem projesi, 2026.
