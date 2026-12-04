# T Life — Electronic Policy (Kotlin Multiplatform)

Android + iOS app with Compose Multiplatform, built as a feature-module clean architecture
(see [CLAUDE.md](CLAUDE.md) for the rules every change must follow).

| Module | What it holds |
| --- | --- |
| `androidApp` | Android shell: `TLifeApplication` (starts Koin) + `MainActivity` |
| `iosApp` | Xcode project; calls `MainViewControllerKt.MainViewController()` from the `Shared` framework |
| `shared` | Assembles everything: Koin graph (`di/AppGraph.kt`), `RootComponent` (Decompose stack), `App()` |
| `core/*` | Shared building blocks: `common`, `network`, `database`, `cache`, `mvi`, `lifecycle`, `security`, `navigation`, `designsystem`, `resources`, `featureflag`, `testing` |
| `feature/consent` | 02 ข้อตกลงและเงื่อนไข |
| `feature/auth` | 01 ยินดีต้อนรับ, 03 ยืนยันตัวตน, 04 OTP, 05 ตั้ง PIN, 05b ถามเปิดสแกนใบหน้า |
| `build-logic` | Convention plugins `epolicy.kmp.library`, `epolicy.kmp.feature`, `epolicy.kmp.compose`, `epolicy.quality` |

## Commands

```bash
./gradlew build                           # build every module
./gradlew allTests                        # unit tests (JVM host tests on Windows)
./gradlew :androidApp:assembleDebug       # Android debug APK
./gradlew detekt ktlintCheck              # static analysis + formatting
./gradlew compileKotlinIosSimulatorArm64  # type-check iOS code (works on Windows; linking needs a Mac)
```

## Mock backend (debug builds)

Debug builds talk to an in-app Ktor `MockEngine` until API Core is available:

| Input | Result |
| --- | --- |
| mobile `0800000000` | `ATTEMP_EXCEED` |
| mobile `0899999999` | `CUSTOMER_NOT_FOUND` |
| any other valid citizen id + mobile | OTP sent (ref `K7Q2`, valid 5 min, resend after 45 s) |
| OTP `000000` / `999999` | `OTP_INVALID` / `OTP_EXPIRED` |
| any other OTP | success |

A valid sample citizen id is `1-1017-00203-45-0`. Main / Unlock placeholders have a debug "reset" to re-run onboarding.

## iOS first run (Mac)

1. In Xcode add the Swift package `https://github.com/sqlcipher/SQLCipher.swift`, rule **Exact Version 4.20.0**,
   to the `iosApp` target.
2. Make sure `libsqlite3` is **not** in Link Binary With Libraries (SQLCipher must be the only SQLite).
3. Run the `iosApp` scheme.
