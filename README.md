(docker compose up -d, ./gradlew bootRun)
Endpoint-lər

POST /api/authors Müəllif yarat (eyni ad+soyad varsa – xəta)
GET /api/authors/{id} Müəllif
GET /api/authors?country=Azerbaijan Hamısı; country verilsə – filter
GET /api/authors/without-books Kitabı olmayan müəlliflər
GET /api/authors/{id}/books Müəllifin kitabları
PUT / DELETE /api/authors/{id} Yenilə / sil (kitablar qalmalıdır)
POST /api/books Kitab yarat (title unikal yoxlanılır)
GET /api/books/{id} Müəlliflər ilə birlikdə
GET /api/books?title=java Hamısı; title verilsə – axtarış
(ContainingIgnoreCase)

GET /api/books/cheaper-than?price=20 Qiyməti verilən məbləğə bərabər və ya aşağı

olanlar (qiymətə görə artan sıra)

PUT / DELETE /api/books/{id} Yenilə / sil

POST /api/books/{bookId}/authors/{authorId} Kitaba müəllif bağla (AuthorBook yarat)
DELETE /api/books/{bookId}/authors/{authorId} Əlaqəni sil


POST /api/students Tələbə yarat

GET /api/students/{id} Kurslar ilə birlikdə (left join fetch)
GET /api/students Hamısı
GET /api/students/without-courses Heç bir kursa yazılmayanlar (s.courses is

empty)

PUT / DELETE /api/students/{id} Yenilə / sil
POST /api/students/{studentId}/courses/{courseId} Kursa yaz (enroll)
DELETE /api/students/{studentId}/courses/{courseId} Kursdan çıxar (unenroll)
POST /api/courses Kurs yarat (title unikal)
GET /api/courses, /api/courses/{id} Hamısı / biri
GET /api/courses/student/{studentId} Tələbənin kursları
GET /api/courses/{id}/students Kursun tələbələri
GET /api/courses/{id}/students/count Kursdakı tələbə sayı
PUT / DELETE /api/courses/{id} Yenilə / sil




POST /api/departments Department yarat (ad unikal)
GET /api/departments/{id} İşçilər ilə birlikdə (JOIN FETCH)
GET /api/departments Hamısı (işçilərsiz)

GET /api/departments/without-employees İşçisi olmayan departamentlər
PUT /api/departments/{id} Yenilə (ad başqasında varsa – xəta)
DELETE /api/departments/{id} Sil – işçisi varsa silmək OLMAZ
POST /api/employees İşçi yarat (departmentId request-də gəlir)
GET /api/employees/{id} İşçi
GET /api/employees/department/{departmentId} Departamentin işçiləri
GET /api/employees/salary-range?min=500&amp;max=2000 Maaş aralığına görə

GET /api/employees/department/{id}/average- salary Orta maaş (JPQL avg)
PUT /api/employees/{id} Yenilə (departament dəyişə bilər)
DELETE /api/employees/{id} İşçini sil (departament qalmalıdır)




POST /api/users User yarat. Email artıq varsa – xəta
GET /api/users/{id} User-i passport ilə birlikdə qaytar (JOIN FETCH)
GET /api/users/by-email?email=... Email ilə axtarış
GET /api/users?gender=MALE Hamısı; gender verilsə – filter
GET /api/users/without-passport Passportu olmayan user-lər
PUT /api/users/{id} Yenilə. Email başqa user-də varsa – xəta (existsByEmailAndIdNot)
DELETE /api/users/{id} Sil (cascade ilə passport da silinir)
POST /api/users/{id}/passport Passport əlavə et
GET /api/users/{id}/passport User-in passportu
DELETE /api/users/{id}/passport Passportu sil – user.setPassport(null) (orphanRemoval işləməlidir)



## Liquibase

### Əmrlər
- `update` – hələ icra olunmamış changeSet-ləri bazaya tətbiq edir. Tətbiq işə düşəndə Spring Boot bunu özü edir.
- `rollback --tag=v1.0` – `v1.0` teqindən sonrakı changeSet-ləri geri qaytarır (`006`, `007`, `100`).
- `status` – hələ tətbiq olunmamış changeSet-lərin siyahısını göstərir.

### databasechangeloglock nə üçündür?
Bu cədvəl Liquibase-in kilidini saxlayır. Liquibase `update`-ə başlamazdan əvvəl kilidi götürür, bitəndə buraxır. Beləcə iki tətbiq nüsxəsi eyni anda bazanı dəyişə bilmir və bir changeSet iki dəfə işləmir. Tətbiq yarımçıq dayanarsa kilid ilişib qala bilər və əl ilə açmaq lazım gəlir.

### Niyə komanda ilə işləyəndə `ddl-auto: update` təhlükəlidir?
`ddl-auto: update` bazanı entity-lərə baxaraq avtomatik dəyişir, amma bunun heç bir tarixçəsi yoxdur. Hər developerin bazası fərqli ola bilər, kimin nəyi dəyişdiyi bilinmir və dəyişikliyi geri qaytarmaq olmur. Hibernate sütunu silmir və adını da düzgün dəyişmir, əvəzinə yenisini əlavə edir. Constraint-lər, seed data və data miqrasiyası kimi şeylər isə nəzarətdən kənarda qalır. Production-da gözlənilməz dəyişikliklər də riskdir.

Liquibase bu problemləri changeSet-lərlə həll edir. Dəyişikliklər faylda yazılır, git-də saxlanılır və hər mühitdə eyni ardıcıllıqla işləyir. `databasechangelog` cədvəli nəyin tətbiq olunduğunu göstərir. Checksum dəyişdirilmiş changeSet-i tutur, `rollback` ilə geri qayıtmaq olur. Bizdə `ddl-auto: validate` isə yalnız entity ilə bazanın uyğun olub-olmadığını yoxlayır, bazanı dəyişmir.


## Hissə B – Second-Level Cache

### First-level və second-level cache fərqi
First-level cache `Session`/`EntityManager`-ə aiddir, həmişə aktivdir və söndürmək olmur. O yalnız bir tranzaksiya (session) daxilində işləyir və session bağlananda silinir. Second-level cache `SessionFactory` səviyyəsindədir, bütün session-lar və tranzaksiyalar üçün ortaqdır və ayrıca konfiqurasiya olunur (bizdə Ehcache). Onun ömrü TTL bitənə, əl ilə təmizlənənə və ya tətbiq dayanana qədərdir.

### READ_ONLY, NONSTRICT_READ_WRITE, READ_WRITE fərqi
- `READ_ONLY` heç vaxt dəyişməyən data üçündür. Ən sürətlidir, amma entity update olunsa xəta verir.
- `NONSTRICT_READ_WRITE` kilid istifadə etmir. Entity dəyişəndən sonra (commit-dən sonra) cache-dəki yazı etibarsız sayılır. Çox qısa müddətdə köhnə data oxunma ehtimalı var.
- `READ_WRITE` yazı zamanı "soft lock" qoyur, ona görə köhnə data oxunmasının qarşısını alır. Daha təhlükəsizdir, amma bir qədər yavaşdır.

Book üçün `NONSTRICT_READ_WRITE` seçilə bilər, çünki kitab qiyməti nadir dəyişir, TTL-i qısadır (2 dəqiqə) və qısa müddətli köhnə datanın zərəri azdır. Bu strategiya soft lock-un əlavə xərcini də aradan qaldırır.

### Query cache niyə tək başına işləmir?
Query cache sorğunun nəticəsində entity-nin özünü yox, yalnız **id-ləri** saxlayır. Entity-ləri həmin id-lərlə second-level entity cache-dən oxuyur. Entity cache olmasa, hər id üçün bazaya ayrıca SELECT gedir (N+1 problemi), ona görə query cache fayda vermir, hətta əlavə yük yarada bilər. Həmçinin cədvələ yazı olanda update timestamps region-u sayəsində query cache nəticəsi etibarsız olur.

## Hissə C – Transaction Propagation

Bütün ssenarilər işçinin başqa departamentə köçürülməsi və maaş artımı axınında birlikdə işləyir. Propagation tətbiq olunan metodlar ayrı bean-lərdədir (`SalaryService`, `AuditLogService`, `EnrollmentService`), çünki eyni sinif daxilində `this.method()` çağırışı proxy-dən keçmir.

### Endpoint-lər

```
POST /api/employees/{id}/transfer      body: { "departmentId": 2, "raisePercent": 15 }   (C1 + C2)
POST /api/tx-demo/reserve-seat/{courseId}                                                 (C3, tranzaksiyasız çağırış)
POST /api/students/{studentId}/courses/{courseId}                                         (C3, enroll daxilində reserveSeat)
```

### C1 – REQUIRED (ortaq tranzaksiya)

`EmployeeService.transfer` (`@Transactional(propagation = REQUIRED)`) işçinin departamentini dəyişir və `SalaryService.raise(employee, percent)` çağırır (`REQUIRED`). `raise` yeni maaşı `BigDecimal` ilə hesablayır; maaş 10 000-dən çox olarsa `IllegalStateException` atır (409).

Gözlənilən nəticə: hər iki metod eyni tranzaksiyada işləyir. `raise` exception atanda tranzaksiya rollback-only işarələnir (`Participating transaction failed - marking existing transaction as rollback-only`) və departament dəyişikliyi də geri qaytarılır.

### C2 – REQUIRES_NEW (müstəqil audit)

`AuditLogService.log` (`REQUIRES_NEW`) xarici tranzaksiyanı dayandırır (`Suspending current transaction`), ayrı connection-da özünün tranzaksiyasını açıb dərhal commit edir, sonra xarici tranzaksiya davam edir (`Resuming suspended transaction`). `transfer` uğurlu olanda SUCCESS, xəta olanda `catch`-də FAILED audit yazılır və exception yenidən atılır.

Nəticə: əsas tranzaksiya rollback olsa da `audit_logs`-da FAILED sətri qalır. `log` müvəqqəti `REQUIRED` olanda isə audit əsas tranzaksiya ilə birlikdə geri qayıdır və FAILED sətri itir.

### C3 – MANDATORY

`EnrollmentService.reserveSeat` (`MANDATORY`) kursdakı tələbə sayını `capacity` ilə müqayisə edir və yer yoxdursa `IllegalStateException` ("Course is full") atır. Metod yalnız `StudentService.enroll` daxilindən, yəni mövcud tranzaksiyanın içindən çağırılır.

`POST /api/tx-demo/reserve-seat/{courseId}` metodu tranzaksiyasız çağırır. Spring `IllegalTransactionStateException` ("No existing transaction found for transaction marked with propagation 'mandatory'") atır; `GlobalExceptionHandler` onu 500 əvəzinə 409 kimi qaytarır.

### Self-invocation testi

`raise` müvəqqəti `EmployeeService`-in içinə köçürülüb `REQUIRES_NEW` verildi. `transfer`-dən `this` üzərindən çağırıldığı üçün Spring proxy-si keçilmədi: logda `raise` üçün `Getting transaction` və `Creating new transaction` sətri yoxdur, `raise` `transfer`-in tranzaksiyasının içində qaldı. Test sonunda kod geri qaytarıldı.

### Suallar

**REQUIRES_NEW hansı halda connection pool-u tükəndirə bilər?**
`REQUIRES_NEW` hər çağırışda xarici tranzaksiyanın connection-unu saxlayıb (suspend) yeni connection götürür. Yəni bir thread eyni anda iki connection tutur. Pool-un ölçüsü N olarsa və N thread eyni anda xarici tranzaksiyada `REQUIRES_NEW` metodunu çağırsa, hamısı birinci connection-u tutub ikinciyə gözləyir; pool boşalmır və deadlock yaranır (timeout-a qədər). Buna qarşı: pool-u böyütmək, `REQUIRES_NEW`-u çox çağırmamaq (məsələn, döngüdə), tranzaksiyaları qısa saxlamaq.

**Checked exception atılanda Spring default olaraq rollback edirmi? rollbackFor nə vaxt lazımdır?**
Xeyr. Spring default olaraq yalnız unchecked exception-larda (`RuntimeException`, `Error`) rollback edir; checked exception-da (məsələn, `IOException`, `Exception`) tranzaksiya commit olunur. Checked exception-da da rollback lazımdırsa, `@Transactional(rollbackFor = Exception.class)` (və ya konkret exception) yazılır.

**C1-də daxili metod exception atıb, xarici metod onu catch edib udarsa nə baş verir?**
Daxili metod (`REQUIRED`) eyni tranzaksiyaya qoşulub. O exception atanda tranzaksiya artıq rollback-only işarələnir. Xarici metod exception-u `catch` edib normal bitirsə də, `commit` zamanı Spring tranzaksiyanın rollback-only olduğunu görür, rollback edir və `UnexpectedRollbackException` ("Transaction silently rolled back because it has been marked as rollback-only") atır. Yəni exception-u udmaq tranzaksiyanı xilas etmir; ya ayrı tranzaksiya (`REQUIRES_NEW` və ya `NESTED`) lazımdır, ya da exception yenidən atılmalıdır.


## Hissə D – Isolation Level

### Endpoint-lər və Ssenarilər

* **D1 – Non-repeatable read:** `GET /api/isolation/departments/{id}/salary-report?isolation=...&delayMs=8000`
  Departamentin orta maaşını (`avg`) iki dəfə hesablayır, arada `delayMs` qədər gözləyir. Gözləmə vaxtı paralel sorğu ilə işçinin maaşını dəyişdikdə `READ_COMMITTED`-də iki fərqli, `REPEATABLE_READ`-də isə eyni nəticə qayıdır.
* **D2 – Lost update:** `POST /api/isolation/employees/{id}/raise?amount=100&isolation=...&delayMs=8000`
  Eyni işçiyə eyni anda iki dəfə `+100` maaş artımı göndərilir. `READ_COMMITTED`-də yeniləmələrdən biri itir (cəmi `+100` artır), `REPEATABLE_READ`-də isə ikinci sorğu `could not serialize access due to concurrent update` xətası ilə kəsilir və **409 Conflict** qayıdır.
* **D3 – Write skew:** `POST /api/isolation/courses/{courseId}/enroll/{studentId}?isolation=...&delayMs=8000`
  Tutumu `1` olan kursa eyni anda iki fərqli tələbə yazılır. `REPEATABLE_READ`-də hər ikisi yazılır (kurs tutumu aşılır), `SERIALIZABLE`-də isə biri **409 Conflict** alır.

### `scripts/isolation-demo.sh` skriptinin işlədilməsi

Paralel sorğuları eyni vaxtda göndərmək üçün terminalda layihənin kök qovluğundan bu əmrləri icra edin:

```bash
chmod +x scripts/isolation-demo.sh
./scripts/isolation-demo.sh


Suallar
1. PostgreSQL-də READ_UNCOMMITTED niyə əslində READ_COMMITTED kimi işləyir? Dirty read-i niyə göstərə bilmirik?
PostgreSQL MVCC (Multi-Version Concurrency Control) arxitekturası ilə işləyir: tranzaksiya məlumatı dəyişəndə köhnə sətrin üstündən yazmır, yeni versiya yaradır və həmin versiya COMMIT olunana qədər digər tranzaksiyalara görünmür. SQL standartına uyğunluq üçün READ_UNCOMMITTED qəbul edilsə də, PostgreSQL daxildə onu READ_COMMITTED kimi işlədir və commit olunmamış (dirty) datanı oxumağa icazə vermir.

2. PostgreSQL-in REPEATABLE_READ-i ANSI standartından nə ilə güclüdür (phantom read)?
ANSI standartında REPEATABLE_READ yalnız mövcud sətirlərin dəyişməsinin qarşısını alır, amma digər tranzaksiyanın yeni əlavə etdiyi sətirləri (phantom read) görə bilir. PostgreSQL-də isə REPEATABLE_READ Snapshot Isolation istifadə edir — tranzaksiya başladığı anda bazanın ümumi görüntüsünü (snapshot) götürür və bitənə qədər sonradan əlavə olunan yeni sətirləri də görmür, yəni phantom read də baş vermir.

3. D2-ni isolation dəyişmədən necə həll etmək olar? (@Version optimistic lock, PESSIMISTIC_WRITE) – qısa müqayisə.

@Version (Optimistic Lock): Entity-yə versiya sütunu əlavə olunur. Update zamanı versiya uyğun gəlmədikdə OptimisticLockException atılır. Bazada sətri kilidləmədiyi üçün oxuma çox olan yerlərdə sürətlidir, amma eyni sətrə paralel yazmalar çox olanda xəta verir və retry tələb edir.

PESSIMISTIC_WRITE (SELECT ... FOR UPDATE): Sətir oxunan kimi bazada kilidlənir, birinci tranzaksiya bitənə qədər ikincisi gözləyir. Məlumat itkisinin qarşısını gözlətməklə alır və retry lazım olmur, amma sorğular növbəyə düşdüyü üçün performansı azaldır və deadlock riski yaradır.

---

## Spring Security, JWT və DB Blacklist (Tapşırıq 24)

### Mühit dəyişənləri (`JWT_SECRET` və `ADMIN_PASSWORD`)

Real sirr dəyərləri kodda və git-də **saxlanılmır**. Tətbiqi işə salmazdan əvvəl mühit dəyişənlərini təyin edin (`.env` faylı `.gitignore`-dadır).

`JWT_SECRET` yaratmaq (ən azı 256 bit / 32 bayt Base64):
```bash
openssl rand -base64 32
```

PowerShell nümunəsi:
```powershell
$env:JWT_SECRET = "<base64-secret-buraya>"
$env:ADMIN_PASSWORD = "<guclu-admin-sifresi>"
.\gradlew.bat bootRun
```

Bash nümunəsi:
```bash
export JWT_SECRET="<base64-secret-buraya>"
export ADMIN_PASSWORD="<guclu-admin-sifresi>"
./gradlew bootRun
```

### Auth və Admin endpoint-ləri

| Metod | URL | İcazə | Təsvir |
|---|---|---|---|
| `POST` | `/api/auth/register` | Açıq | Qeydiyyat (həmişə `USER` rolu, 201) |
| `POST` | `/api/auth/login` | Açıq | `{login, password}` → access (15 dəq) + refresh (7 gün) |
| `POST` | `/api/auth/refresh` | Açıq | Rotation + reuse detection (`ERR-2706`) |
| `POST` | `/api/auth/logout` | Token | Cari sessiyanı ləğv et (204) |
| `POST` | `/api/auth/logout-all` | Token | Bütün sessiyaları ləğv et (204) |
| `GET` | `/api/auth/me` | Token | Cari hesab məlumatı |
| `GET` | `/api/auth/sessions` | Token | Aktiv sessiyalar (`current` sahəsi ilə) |
| `DELETE` | `/api/auth/sessions/{sessionId}` | Token | Seçilmiş sessiyanı ləğv et (204) |
| `PUT` | `/api/auth/password` | Token | Şifrə dəyiş + bütün tokenləri ləğv et (204) |
| `GET` | `/api/admin/accounts?role=...` | `ADMIN` | Hesab siyahısı (rol filteri optional) |
| `PATCH` | `/api/admin/accounts/{id}/role` | `ADMIN` | Rol dəyiş + tokenləri ləğv et |
| `PATCH` | `/api/admin/accounts/{id}/disable` | `ADMIN` | Hesabı deaktiv et + tokenləri ləğv et |
| `PATCH` | `/api/admin/accounts/{id}/enable` | `ADMIN` | Hesabı aktiv et |
| `POST` | `/api/admin/accounts/{id}/revoke-tokens` | `ADMIN` | Hesabın bütün tokenlərini ləğv et (204) |

### Bonus (+5) — Caffeine Cache ilə Blacklist Yoxlaması

`TokenBlacklistService.isBlacklisted(jti)` nəticəsi 1 dəqiqəlik TTL ilə Caffeine cache-də saxlanılır. Token ləğv edilən kimi `blacklistCache.put(jti, Boolean.TRUE)` çağırılır ki, logout eyni nüsxədə **dərhal** təsir etsin.

**Niyə "olmayan" (`false`) nəticəni uzun müddət cache-ləmək təhlükəlidir?**
- Əgər bir `jti`-nin blacklist-də olmadığı (`false`) nəticəsi uzun TTL ilə saxlanarsa, istifadəçi logout etdikdə, şifrəsini dəyişdikdə və ya admin hesabı deaktiv etdikdə digər tətbiq nüsxələrində (və ya cache-in yenilənmədiyi halda) köhnə token TTL bitənə qədər işləməyə davam edər.
- Bu, stateful JWT-nin əsas təhlükəsizlik zəmanətini ("ləğv olunan token dərhal etibarsız olmalıdır") pozur.
- Ona görə TTL qısa saxlanılır (1 dəqiqə) və ləğvetmə anında cache-ə dərhal `TRUE` yazılır.

### Bonus (+5) — Uğursuz Login Bloklanması

Ardıcıl **5 uğursuz login** cəhdindən sonra hesab **15 dəqiqəlik** bloklanır (`accounts.failed_login_attempts`, `accounts.locked_until`). Bloklanmış hesabla giriş cəhdi **423 `ERR-2709`** (`AUTH_ACCOUNT_LOCKED`) qaytarır. Uğurlu login sayğacı və bloklanma vaxtını sıfırlayır.

### Təhlükəsiz Loglama və Swagger

- Swagger UI-da (`bearerAuth`) **Authorize** düyməsi aktivdir; `register`, `login` və `refresh` endpoint-ləri `@SecurityRequirements()` ilə açıq göstərilir.
- `LoggingAspect` `password`, `oldPassword`, `newPassword`, `refreshToken`, `accessToken`, `secret`, `token`, `pin`, `authorization`, `jwt` parametr adlarını və `eyJ` / `Bearer ` ilə başlayan dəyərləri `***` ilə gizlədir.
- Şifrə və token saxlayan bütün DTO/record-larda (`RegisterRequest`, `LoginRequest`, `RefreshRequest`, `ChangePasswordRequest`, `AuthResponse`, `IssuedToken`) `toString()` override olunub.
