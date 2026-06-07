# Remote PostgreSQL (192.168.2.17)

## Default (any laptop)

Evolution, live, and paper profiles **include `remote` automatically**. The default DB host is **`192.168.2.17`** (home Windows server), not `localhost`.

```properties
spring.datasource.url=jdbc:postgresql://192.168.2.17:5432/trading_signals
```

Username/password: `application-local.properties` or `DB_USERNAME` / `DB_PASSWORD`.

## Start

```bash
./start-evolution.sh    # evolution + remote DB (default)
./start-live.sh         # live + remote DB
./start-evolution-remote.sh   # same as start-evolution.sh (alias)
```

Or backend only:

```bash
SPRING_PROFILES_ACTIVE=evolution,remote mvn -q spring-boot:run
```

### Use local Postgres on one machine only

```bash
DB_HOST=localhost ./start-evolution.sh
```

Or in `application-local.properties`: `DB_HOST=localhost` (via env in a wrapper) or override `spring.datasource.url`.

With packaged JAR:

```bash
java -jar target/pktradingIBKR-*.jar --spring.profiles.active=evolution,remote
```

## Verify

```bash
curl -s http://localhost:8180/api/system/db-test | jq .
```

Startup logs should include:

```
[DB] Connected successfully to 192.168.2.17
[DB] PostgreSQL version: ...
[DB] Server time: ...
```

## Network requirements

- Host `192.168.2.17` must accept TCP **5432** from the backend machine.
- PostgreSQL `pg_hba.conf` must allow user `pk` from your client subnet.
- Same LAN or VPN required if the DB is not routable from your dev machine.

## Connection reset after a few minutes

If logs show `Connection reset` / `SQLSTATE(08006)` on async writes:

1. **Restart backend** after pulling latest `application-remote.properties` (Hikari keepalive + `tcpKeepAlive=true`).
2. On **Windows PostgreSQL**, check `postgresql.conf`:
   - `tcp_keepalives_idle = 60`
   - `tcp_keepalives_interval = 10`
   - `tcp_keepalives_count = 6`
3. Avoid router/firewall **idle TCP timeout** shorter than 5 minutes between Mac and `192.168.2.17`.
4. Verify DB still up: `curl -s http://localhost:8180/api/system/db-test | jq .`

Bearish/decision trace writes are non-critical; they log a warning and continue if DB drops.
