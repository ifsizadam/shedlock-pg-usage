# lock-demo

Spring Boot uygulamasında **ShedLock** ile dağıtık (distributed) scheduled job kilitleme örneği.
Aynı uygulama birden fazla instance olarak çalışsa bile, her zamanlanmış job aynı anda
yalnızca **tek bir instance** üzerinde çalışır. Lock bilgisi PostgreSQL'de tutulur.

## Teknolojiler

- Java 21
- Spring Boot 4.0.6 (Web MVC, JDBC)
- ShedLock 6.3.0 (`shedlock-spring` + `shedlock-provider-jdbc-template`)
- PostgreSQL
- Lombok
- Docker / Docker Compose

## Proje yapısı

```
src/main/java/com/ifsizadam/lockdemo
├── LockDemoApplication.java        # @EnableScheduling
├── config/ShedLockConfig.java      # @EnableSchedulerLock + JdbcTemplateLockProvider
├── controller/DummyController.java # GET /api/dummy/ping
└── scheduler/DemoScheduler.java    # @Scheduled + @SchedulerLock job'ları
src/main/resources
├── application.yaml                # datasource + sql.init ayarları
└── schema.sql                      # shedlock tablosu (CREATE TABLE IF NOT EXISTS)
Dockerfile                          # multi-stage build (JDK 21 -> JRE 21)
docker-compose.yml                  # app1 (:8080) + app2 (:8081)
```

## Scheduled job'lar

`DemoScheduler` içinde iki job vardır; her ikisi de `@SchedulerLock` ile korunur:

| Job        | Periyot          | lockAtLeastFor | lockAtMostFor |
|------------|------------------|----------------|---------------|
| firstJob   | 1 dakika (PT1M)  | PT5S           | PT55S         |
| secondJob  | 2 dakika (PT2M)  | PT5S           | PT115S        |

- **lockAtMostFor**: Job takılırsa / instance çökerse lock en geç bu süre sonunda serbest kalır (deadlock koruması).
- **lockAtLeastFor**: Job çok hızlı bittiğinde bile lock en az bu kadar tutulur; saat farkları yüzünden başka instance'ın hemen tekrar tetiklemesini engeller.
- `@SchedulerLock(name = ...)` her job için **benzersiz** olmalıdır (tabloda primary key).

## Lock tablosu

ShedLock'un beklediği tablo `schema.sql` ile uygulama açılışında otomatik oluşturulur
(`spring.sql.init.mode: always`):

```sql
CREATE TABLE IF NOT EXISTS shedlock (
    name       VARCHAR(64)  NOT NULL,
    lock_until TIMESTAMP    NOT NULL,
    locked_at  TIMESTAMP    NOT NULL,
    locked_by  VARCHAR(255) NOT NULL,
    PRIMARY KEY (name)
);
```

## Çalıştırma

### 1. PostgreSQL'i ayağa kaldır (local, default ayarlar)

```bash
docker run --name lock-demo-postgres -e POSTGRES_PASSWORD=postgres -p 5432:5432 -d postgres
```

| Ayar      | Değer    |
|-----------|----------|
| Host      | localhost |
| Port      | 5432     |
| Database  | postgres |
| User      | postgres |
| Password  | postgres |

### 2a. Uygulamayı local çalıştır (tek instance)

```bash
./mvnw spring-boot:run
```

### 2b. İki instance'ı Docker ile çalıştır (dağıtık kilit testi)

```bash
docker compose up --build -d
```

- **app1** → http://localhost:8080
- **app2** → http://localhost:8081

App container'ları host'taki Postgres'e `host.docker.internal:5432` üzerinden bağlanır
(Docker Desktop / macOS). DB bağlantısı `docker-compose.yml` içinde environment değişkenleriyle
override edilir (`SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`).

## Dummy endpoint

```bash
curl http://localhost:8080/api/dummy/ping
# {"message":"pong","timestamp":"2026-06-04T20:20:53.61"}
```

## Kilitlemenin doğrulanması

Job loglarını izle (her log hangi instance'ın çalıştırdığını gösterir):

```bash
docker compose logs -f app1 app2 | grep çalıştı
```

Lock tablosunun anlık durumunu gör:

```bash
docker exec lock-demo-postgres psql -U postgres \
  -c "SELECT name, lock_until, locked_at, locked_by FROM shedlock;"
```

Beklenen davranış: Her job periyodunda iki instance da tetiklenir ama **yalnızca biri**
DB lock'unu alıp çalıştırır; diğeri sessizce atlar. Yani loglarda her tetikleme için tek bir
`çalıştı` satırı görürsün ve hangi instance'ın çalıştırdığı zamanla değişebilir.

## Durdurma

```bash
docker compose down              # app1 + app2'yi durdurur ve kaldırır
docker stop lock-demo-postgres   # postgres ayrı container; gerekiyorsa ayrıca durdur
```
