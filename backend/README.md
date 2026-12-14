# Akıllı Bakım Yönetim Sistemi – Backend

Spring Boot ile yazılmış REST API. Ekipman, arıza, iş talebi, stok, periyodik kontrol, bildirim ve arıza tahmini işlemlerini yönetir; tahmin için ML servisini (FastAPI) çağırır.

> Sistemin diğer parçaları: `frontend/` (React arayüzü) ve `ml-service/` (arıza tahmin servisi).

## Teknolojiler

| Teknoloji | Kullanım amacı |
| --- | --- |
| Java 17, Spring Boot 4.1 | Uygulama çatısı |
| Spring Data JPA (Hibernate) | ORM, veritabanı erişimi |
| Spring Security + JWT (jjwt 0.12) | Kimlik doğrulama ve rol bazlı yetkilendirme |
| Bean Validation | Gelen verinin doğrulanması |
| springdoc-openapi (Swagger) | API dokümantasyonu |
| Lombok | Tekrarlayan kodun azaltılması |
| PostgreSQL | Veritabanı |

## Gereksinimler

- Java 17
- PostgreSQL (varsayılan: `localhost:5432`)
- Tahmin özelliği için çalışan ML servisi (`http://localhost:8000`)

## Kurulum ve çalıştırma

1. PostgreSQL'de bir veritabanı oluşturun:

   ```sql
   CREATE DATABASE <veritabani_adi>;
   ```

2. `src/main/resources/application.properties` dosyasındaki bağlantı bilgilerini düzenleyin:

   ```properties
   spring.datasource.url=jdbc:postgresql://localhost:5432/<veritabani_adi>
   spring.datasource.username=<kullanici>
   spring.datasource.password=<sifre>
   spring.jpa.hibernate.ddl-auto=update
   ```

   > Şifreyi ve JWT gizli anahtarını depoya açık yazmayın; ortam değişkeni olarak verin.

3. Uygulamayı başlatın:

   ```bash
   ./mvnw spring-boot:run
   ```

   Windows'ta: `mvnw.cmd spring-boot:run`

Uygulama `http://localhost:8080/api` adresinde çalışır. Tablolar ilk açılışta Hibernate tarafından entity sınıflarından otomatik oluşturulur (`ddl-auto=update`).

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

- **Controller:** HTTP isteklerini karşılar (14 controller).
- **Service:** İş kuralları ve durum geçişleri.
- **Repository:** Spring Data JPA ile veritabanı sorguları.
- **Entity:** Veritabanı tablolarının karşılığı (19 entity).
- **DTO:** API'ye giren ve çıkan veri; entity'ler doğrudan dışarı açılmaz.

## REST uçları

| Uç | Açıklama |
| --- | --- |
| `/api/auth` | Giriş, JWT üretimi (herkese açık) |
| `/api/users` | Kullanıcı yönetimi (yalnızca ADMIN) |
| `/api/equipment` | Ekipmanlar |
| `/api/breakdown-reports` | Arıza raporları |
| `/api/work-requests` | İş talepleri: `/approve`, `/reject`, `/complete`, `/confirm` |
| `/api/periodic-checks` | Periyodik kontroller, `/due-soon` ile yaklaşanlar |
| `/api/stock-items` | Yedek parça stoğu |
| `/api/stock-movements` | Stok giriş/çıkış hareketleri |
| `/api/predictions` | Arıza tahmini (ML servisine iletilir, sonuç kaydedilir) |
| `/api/dashboard/summary` | Dashboard özeti |
| `/api/notifications` | Bildirimler, `/unread` ve `/read` |
| `/api/departments` | Departmanlar |
| `/api/entities` | Fabrika yapısı |
| `/api/attachments` | Dosya yükleme ve indirme |

Ayrıntılı istek/yanıt örnekleri için Swagger arayüzüne bakın.

## Kimlik doğrulama ve roller

1. `POST /api/auth/login` ile giriş yapılır, yanıtta bir JWT döner.
2. Sonraki her istekte başlığa eklenir: `Authorization: Bearer <token>`

| Rol | Yetki örnekleri |
| --- | --- |
| ADMIN | Tüm işlemler, kullanıcı yönetimi, silme işlemleri |
| SEF | İş taleplerinde ilk onay |
| YONETICI | İş taleplerinde ikinci onay |
| TEKNISYEN | Bakımı yürütme, stok işlemleri |
| OPERATOR | Arıza raporu ve iş talebi oluşturma |

Kurallar `SecurityConfig` sınıfında tanımlıdır. CORS yalnızca `http://localhost:5173` için açıktır.

## İş talebi onay akışı

```
BEKLEMEDE → SEF_ONAYLADI → YONETICI_ONAYLADI → BAKIMDA → ISTEK_SAHIBI_ONAY_BEKLIYOR → TAMAMLANDI
```

Yan durumlar: `REDDEDILDI` (şef veya yönetici reddederse), `TEKNISYENE_GERI_GONDERILDI` (talep sahibi işi onaylamazsa).

Diğer durumlar:

- Ekipman: `AKTIF`, `BAKIMDA`, `ARIZALI`, `DEVRE_DISI`
- Arıza raporu: `BEKLEMEDE`, `INCELENIYOR`, `ACIK`, `COZULDU`

## Demo kullanıcıları

| Rol | Kullanıcı adı | Şifre |
| --- | --- | --- |
| ADMIN | `<doldurun>` | `<doldurun>` |
| OPERATOR | `<doldurun>` | `<doldurun>` |
| SEF / YONETICI / TEKNISYEN | `<doldurun>` | `<doldurun>` |

## Ekip

- Sinan Sarıtaş
- İklime Hatun Kurt

İnternet Programlama dersi dönem projesi, 2026.
