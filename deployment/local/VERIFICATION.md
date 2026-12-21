# Local Deployment Verification Record

Verification date: 2026-10-05. Scope: a standalone local environment on the current development Mac; no cloud servers were touched.

## Environment

macOS 15.6 / Apple Silicon; Java 17.0.6; Node 22.23.2 / npm 10.9.8; Python 3.10.16; Docker Engine 27.5.1; Android SDK 34, Build Tools 35.0.0. Downloading dependencies requires a network connection. Most tools were already installed on this machine; installing everything from a bare operating system was not verified.

## Results of what was actually run

| Check | Result and limits |
|---|---|
| `prepare.py` | Generates private external config, random passwords and SQL; existing values are kept; no credentials are written into the repository |
| Docker Compose `up -d --wait` | MariaDB 11.4, Redis 7 and Nginx 1.28 start normally; ports 13306/16402/18081 |
| Separate Python virtual environment | Inference dependencies installed on 3.10.16; `pip check` shows no conflicts; actually installed versions are pinned in requirements-verified.txt |
| `run.py recognition` | Models and OCR load; listening on 6000; SetModel returns Res=ok |
| `/RunImage` | Real model inference succeeded on the project's AudioLabs/Audio/P3/s.jpg sample, returning 4 groups of beat rows; preview image 404,596 bytes. The sample is not included in the repository |
| `npm ci` | Succeeded, installed 94 packages |
| `npm test` | 2 test files, 4 test cases passed; they only cover the download dialog and beat scheduling |
| `npm run build` | Vite succeeded and copied the web static assets into the backend |
| `bash ./mvnw -o -DskipTests clean package` | BUILD SUCCESS using cached dependencies; Java tests were skipped. A first-time setup should not rely on an offline cache |
| `run.py backend` | Correctly loads the external dependencies in target/lib and the generated config; Java started successfully on 18080 |
| `check.py --image` | UP, web HTML, 401 when not logged in, admin login, user/work pagination; async recognition of a real image/PDF reached status Complete with beats; soft delete and restore passed |
| Android `:app:assembleDebug` | Built successfully using the real LAN IP:18080; the API/static addresses in the DEX are correct |
| APK `apksigner verify` | v2 signature verified, 1 signer; default Debug signature |
| APK download | Downloaded through the 18081 proxy; SHA256 matches the actual APK in the external download directory |

The Android test command used `--offline --no-daemon` and `-PapiBaseUrl=http://<this machine's LAN IP>:18080/api/`, and set the four `wuxianpu.debug.*` properties to empty so this Mac's private signing config would not be reused. Offline mode only works on a verification machine that already has a cache; a first-time install should not use `--offline`.

## Startup requirements found while troubleshooting

1. Running with plain `java -jar` fails with a missing LoggerFactory class: this project is a thin JAR, so target/lib must be kept; run.py passes the absolute dependency path.
2. MariaDB JSON columns appear as LONGTEXT over JDBC, so Hibernate validate reports a type mismatch. The new local config uses ddl-auto=none with explicit initialization SQL, and real reads/writes were verified.
3. The old initial SQL is missing user_music.type; prepare.py adds it for a fresh standalone database. The old SQL contains DROP TABLE and must not be run directly against an existing database.
4. After Docker started, other projects were found using 8080/8081, so the local setup uses 18080/18081; the other projects were not stopped.

## Not yet accepted

- The ADB device list was empty: the app was not installed on a physical phone, and phone Wi-Fi connectivity, permissions and USB drivers were not verified.
- Actual browser audio output, full mobile interaction and full recognition accuracy were not verified; passing HTTP checks and unit tests does not mean these pass.
- Windows/Linux were only checked by reviewing commands and code compatibility; they still need a real run.
- The Android app has no NSD/mDNS auto-discovery; the compile-in-the-LAN-IP approach passed a build check, but auto-discovery is not implemented.
- Not verified: starting on boot, production concurrency, or every PDF and image format.

To verify again on another computer, run `check.py` and try the app on a real phone. Tests on a new database leave behind test users and works; this is intentional and not hidden. Verification logs and generated passwords are not stored in the repository.
