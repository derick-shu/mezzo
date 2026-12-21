"""Prepare isolated local settings. Does not install software or delete data."""
from pathlib import Path
import json
import os
import secrets

HERE = Path(__file__).resolve().parent
ROOT = HERE.parent.parent
RUNTIME = HERE / ".runtime"
RUNTIME.mkdir(exist_ok=True)
env_file = HERE / ".env"
if not env_file.exists():
    settings = {
        "LOCAL_DB_PASSWORD": secrets.token_hex(24),
        "LOCAL_DB_ROOT_PASSWORD": secrets.token_hex(24),
        "LOCAL_ADMIN_PASSWORD": secrets.token_hex(12),
        "LOCAL_TOKEN_SECRET": secrets.token_hex(64),
    }
    env_file.write_text("".join(f"{k}={v}\n" for k, v in settings.items()), encoding="utf-8")
    if os.name != "nt":
        env_file.chmod(0o600)
settings = dict(line.split("=", 1) for line in env_file.read_text(encoding="utf-8").splitlines() if "=" in line and not line.startswith("#"))
required = ["LOCAL_DB_PASSWORD", "LOCAL_DB_ROOT_PASSWORD", "LOCAL_ADMIN_PASSWORD", "LOCAL_TOKEN_SECRET"]
if any(not settings.get(k) for k in required):
    raise SystemExit("Incomplete .env; restore required settings without changing an existing database password.")
data = RUNTIME / "data"
for p in [data / "upload" / "jpg", data / "upload" / "pdf", data / "download", data / "avatar", data / "import"]:
    p.mkdir(parents=True, exist_ok=True)
q = lambda value: json.dumps(str(value), ensure_ascii=False)
redis_file = RUNTIME / "redisson-local.yaml"
redis_file.write_text('singleServerConfig:\n  address: "redis://127.0.0.1:16402"\n  database: 15\nthreads: 4\nnettyThreads: 4\n', encoding="utf-8")
config_file = RUNTIME / "application-local.yaml"
config_file.write_text(f'''server:
  port: 18080
  address: 0.0.0.0
  servlet:
    context-path: /api
spring:
  datasource:
    driverClassName: com.p6spy.engine.spy.P6SpyDriver
    url: "jdbc:p6spy:mariadb://127.0.0.1:13306/ai_music_beat"
    username: ai_music_beat
    password: {q(settings['LOCAL_DB_PASSWORD'])}
  jpa:
    hibernate:
      ddl-auto: none
  redis:
    redisson:
      file: {q(redis_file.as_uri())}
token:
  secret: {q(settings['LOCAL_TOKEN_SECRET'])}
project:
  static-path: {q(data.as_posix())}
imageRec:
  serverUrl: "http://127.0.0.1:6000"
wuxianpu:
  admin:
    password: {q(settings['LOCAL_ADMIN_PASSWORD'])}
''', encoding="utf-8")
if os.name != "nt":
    config_file.chmod(0o600)
# Only executed by MariaDB against a brand-new named volume.
base = (ROOT / "backend/sql/1.0.0.sql").read_text(encoding="utf-8")
admin = (ROOT / "backend/sql/1.0.1-admin-console.sql").read_text(encoding="utf-8")
extra = "\nALTER TABLE user_music ADD COLUMN type TINYINT NOT NULL DEFAULT 1;\n"
(RUNTIME / "init.sql").write_text(base + "\n" + admin + extra, encoding="utf-8")
print("Local settings ready. Passwords remain in deployment/local/.env; values were not printed.")
print("API port 18080; Web port 18081; database 13306; Redis 16402; recognition 6000.")
