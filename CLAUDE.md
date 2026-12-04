# CLAUDE.md

แนวทางสำหรับ Claude และนักพัฒนาที่ทำงานในโปรเจกต์นี้ อ่านก่อนแก้โค้ดทุกครั้ง

## Tech stack

| ส่วน | ใช้ |
| --- | --- |
| แพลตฟอร์ม | Kotlin Multiplatform (Android + iOS) |
| UI | Compose Multiplatform |
| Network | Ktor Client + kotlinx.serialization |
| Caching | Store5 |
| Local DB | SQLDelight + SQLCipher (เข้ารหัส) |
| State management | MVIKotlin (coroutines extensions) |
| Navigation / Lifecycle | Decompose + Essenty |
| DI | Koin |
| Secure storage / Biometric | expect/actual ใน `core:security` |

## Commands

```bash
./gradlew build                      # build ทุกโมดูล
./gradlew allTests                   # unit test ทุก target (บน Windows = JVM host test ของทุกโมดูล)
./gradlew :androidApp:assembleDebug  # Android debug APK
./gradlew detekt ktlintCheck         # static analysis + format check
./gradlew compileKotlinIosSimulatorArm64  # type-check โค้ด iOS (ทำได้บน Windows แต่ link/run ไม่ได้)
```

- AGP 9 ไม่ให้โมดูล KMP เป็น Android app เอง: แอป Android คือ `androidApp` (shell บาง ๆ) ส่วนโค้ดรวมอยู่ที่ `shared`
- debug build ใช้ mock backend ในแอป (Ktor `MockEngine`) จนกว่า API Core จะพร้อม — scenario อยู่ใน `feature/auth/.../data/remote/mock/AuthMockRoutes.kt`

iOS: เปิด `iosApp/iosApp.xcodeproj` ใน Xcode แล้ว run (ต้องใช้ Mac)
- ครั้งแรก: เพิ่ม Swift Package `https://github.com/sqlcipher/SQLCipher.swift` แบบ Exact Version 4.20.0 ให้ target `iosApp` และต้องไม่มี `libsqlite3` ใน Link Binary With Libraries ถ้าขาดขั้นนี้ iOS จะ link ไม่ผ่าน (SQLDelight ตั้ง `linkSqlite = false`)

## โครงสร้างโปรเจกต์

```text
<root>/
├── shared/              # ตัวรวม: Koin graph (di/AppGraph.kt), RootComponent (Decompose stack), App(), iOS framework "Shared"
├── androidApp/          # Android app shell: Application + MainActivity
├── iosApp/              # Xcode project
├── build-logic/         # convention plugins: epolicy.kmp.library, epolicy.kmp.feature, epolicy.kmp.compose, epolicy.quality
├── config/detekt/       # detekt.yml
├── gradle/libs.versions.toml
├── core/
│   ├── common/          # AppResult, AppError, UseCase, FlowUseCase, Mapper, DispatcherProvider
│   ├── network/         # HttpClientFactory, BaseResponse<T>, safeApiCall, ApiErrorCode
│   ├── database/        # SQLDelight schema, DriverFactory (SQLCipher)
│   ├── cache/           # Store5 builders, Paginator<K, T>
│   ├── mvi/             # BaseExecutor, StoreFactory provider
│   ├── lifecycle/       # SessionManager, AppLifecycleObserver, UnitOfWork
│   ├── security/        # SecureStorage, PinHasher, BiometricAuthenticator
│   ├── navigation/      # navigation contracts ข้าม feature
│   ├── designsystem/    # theme, tokens, shared components
│   ├── resources/       # strings TH/EN
│   ├── featureflag/
│   └── testing/         # fakes, test helpers
└── feature/
    └── <feature-name>/  # หนึ่งโมดูลต่อหนึ่ง feature
```

โครงภายในหนึ่ง feature:

```text
feature/<feature-name>/src/commonMain/kotlin/<base.package>/feature/<featurename>/
├── domain/
│   ├── model/           # pure Kotlin ไม่มี @Serializable
│   ├── repository/      # interface
│   └── usecase/
├── data/
│   ├── remote/          # <Name>Api + dto/
│   ├── local/           # SQLDelight data source
│   ├── mapper/          # Dto ↔ Entity ↔ Domain
│   ├── store/           # Store5 factory (ถ้าต้อง cache)
│   └── repository/      # <Name>RepositoryImpl
├── presentation/
│   └── <screen>/        # <Screen>Store, <Screen>StoreFactory, <Screen>Component, ui/<Screen>Screen
└── di/<Feature>Module.kt
```

## กฎ dependency (ห้ามฝ่า)

- `feature:*` พึ่งได้แค่ `core:*` **ห้าม feature import feature อื่น** ข้าม feature ผ่าน contract ใน `core:navigation` เท่านั้น
- `core:*` ห้ามพึ่ง `feature:*`
- ใน feature: `presentation → domain ← data` domain ห้าม import Ktor, Store5, SQLDelight, Koin หรือ Compose
- `shared` เป็นที่เดียวที่รวมทุก feature เข้าด้วยกัน
- class ใน `data/` และ `domain/usecase/` ให้เป็น `internal` เปิดออกนอกโมดูลแค่ Koin module กับ Component

## Conventions

**Result และ error**
- ทุก layer คืน `AppResult<T>` ไม่ throw exception ข้าม layer
- error ใช้ `AppError` จาก `core:common` ถ้าต้องการชนิดใหม่ให้เพิ่มที่นั่น ไม่สร้าง error class ใน feature

**Network**
- ทุก API ห่อด้วย `BaseResponse<T>` เรียกผ่าน `safeApiCall<T> { ... }` (หรือ `safeApiCallNoData` เมื่อสำเร็จแล้วไม่มี data) ระบุแค่ type ของ `data`
- ห้ามอ่าน `HttpResponse` หรือ `BaseResponse` ใน repository หรือชั้นบน
- retry ทางธุรกิจตัดสินจาก `AppError.Api.retryable` ห้าม retry POST อัตโนมัติ ใช้ header `Idempotency-Key` แทน
- log `correlationId` ทุกครั้งที่ล้ม และแสดงเป็น "รหัสอ้างอิง" บนหน้าจอ error
- error code ใช้ค่าคงที่ใน `ApiErrorCode` สะกดตามที่ backend ส่ง

**Domain**
- UseCase สืบจาก `UseCase<P, R>` หรือ `FlowUseCase<P, R>` หนึ่ง class ต่อหนึ่ง action ชื่อขึ้นต้นด้วยกริยา (`GetXxx`, `ObserveXxx`, `SubmitXxx`)
- งานหลายขั้นที่ต้อง rollback (อัปโหลด + บันทึก, logout) ใช้ `UnitOfWork` งานขั้นเดียวไม่ต้องใช้

**Caching**
- ใช้ Store5 กับข้อมูลที่อ่านบ่อยและเปลี่ยนไม่บ่อย โดยมี SQLDelight เป็น Source of Truth
- ตั้ง lifetime: memory ผ่าน `MemoryPolicy`, DB ผ่านคอลัมน์ `fetched_at` + `Validator`
- รายการแบบ infinite scroll ใช้ `Paginator` ไม่ใช้ Store5
- mutation ไม่ cache หลังสำเร็จให้ `store.clear(key)` ของข้อมูลที่เกี่ยวข้อง
- key ของข้อมูลรายบุคคลต้องมี customer id และล้างทั้งหมดตอน logout

**Presentation (MVIKotlin + Decompose)**
- หนึ่งหน้าจอ = Component หนึ่งตัว ถือ Store ไม่เกินหนึ่งตัว
- Executor สืบจาก `BaseExecutor` เปลี่ยน state ผ่าน Reducer เท่านั้น
- State เป็น immutable UI model (format วันที่/เงินใน Executor ไม่ใช่ใน Composable)
- event ครั้งเดียว (navigate, snackbar) ส่งเป็น `Label` แล้ว Component เรียก navigation contract
- สร้าง Store ด้วย `instanceKeeper.getStore { }` เสมอ
- หน้าจอนิ่ง (ไม่มีฟอร์ม, ไม่มี async ที่มี loading/error) ไม่ต้องมี Store ให้ Component ถือ `StateFlow` เอง
- Screen composable เป็น stateless รับ `state` + `onIntent`
- ทุกหน้าจอต้องมี state loading, empty และ error

**UI**
- ใช้สี, typography และ component จาก `core:designsystem` เท่านั้น ห้าม hardcode สี
- ข้อความทั้งหมดอยู่ใน `core:resources` (TH/EN) ห้าม hardcode string
- touch target อย่างน้อย 44dp และ contrast ผ่าน WCAG AA

## เพิ่ม feature ใหม่

1. สร้างโมดูล `feature/<feature-name>/` แล้วใช้ convention plugin `epolicy.kmp.feature` ใน `build.gradle.kts` (`alias(libs.plugins.epolicy.kmpFeature)`)
2. เพิ่ม `include(":feature:<feature-name>")` ใน `settings.gradle.kts`
3. สร้าง package ตามโครงด้านบน เริ่มจาก `domain/` (model, repository interface, use case)
4. ทำ `data/`: DTO + `<Name>Api` ที่ใช้ `safeApiCall`, mapper, repository impl และ Store5 factory ถ้าต้อง cache
5. ทำ `presentation/`: Store (Intent, State, Label, Msg), StoreFactory, Component, Screen
6. ถ้า feature อื่นต้องเปิดมาที่ feature นี้ เพิ่ม contract ใน `core:navigation` แล้ว implement ใน `shared` (`RootComponent`)
7. สร้าง `di/<Feature>Module.kt` แล้วลงทะเบียนใน `appModules()` ของ `shared/.../di/AppGraph.kt`
8. เพิ่ม child ใน Decompose stack ของ parent component ที่เกี่ยวข้อง
9. เพิ่ม string ใน `core:resources` ทั้ง TH และ EN
10. เขียน test: Reducer, UseCase, mapper และ repository (ใช้ fake จาก `core:testing`)
11. ถ้า feature เปิด/ปิดตามแผน ให้ผูกกับ `core:featureflag`

## เพิ่มหน้าจอใน feature ที่มีอยู่

1. สร้างโฟลเดอร์ `presentation/<screen>/`
2. ตัดสินว่าต้องมี Store ไหม (ดูกฎหน้าจอนิ่งด้านบน)
3. เพิ่ม config ของหน้าจอใน child stack และเส้นทาง navigation
4. เพิ่ม string และ state loading / empty / error

## เพิ่ม API endpoint

1. เพิ่ม DTO ใน `data/remote/dto/` (`@Serializable`, ค่าที่อาจไม่มีให้มี default)
2. เพิ่มฟังก์ชันใน `<Name>Api` เรียกผ่าน `safeApiCall<DataType> { client.get(...) }`
3. เพิ่ม mapper DTO → domain ห้ามส่ง DTO ออกนอก `data/`
4. ถ้ามี error code ใหม่ที่ต้องจัดการต่างออกไป เพิ่มใน `ApiErrorCode` และ mapping ใน `toAppError`
5. เพิ่มใน repository interface และ UseCase

## เพิ่ม dependency

1. เพิ่มเวอร์ชันและ library ใน `gradle/libs.versions.toml` เท่านั้น ห้ามใส่เวอร์ชันใน `build.gradle.kts` ของโมดูล
2. ตรวจว่ารองรับ KMP (Android + iOS) ถ้าไม่รองรับให้ใส่ใน `androidMain` / `iosMain` แล้วห่อด้วย expect/actual ใน `core:*`
3. ใส่ใน source set ที่แคบที่สุดที่ใช้ (`commonMain`, `androidMain`, `iosMain`, `commonTest`)
4. ใส่ในโมดูลที่ใช้จริง ถ้าหลาย feature ใช้ให้ใส่ใน `core:*` ที่เกี่ยวข้อง หรือใน convention plugin
5. library ด้าน network, DB, cache ต้องอยู่ใน `core:*` และ `data/` เท่านั้น ห้ามเข้า domain
6. ระบุเวอร์ชันตายตัว ไม่ใช้ `+` หรือ range และเลือกเวอร์ชันที่ออกมาแล้วอย่างน้อย 2 สัปดาห์
7. ตรวจ license ให้ใช้เชิงพาณิชย์ได้ และดูผลต่อขนาดแอป (โดยเฉพาะ native library)
8. ถ้าเป็นการเปลี่ยนเครื่องมือหลักของ stack (network, cache, state, DI, DB) ต้องตกลงกับทีมก่อน ไม่เปลี่ยนเอง

## Testing

- test อยู่ใน `commonTest` เป็นหลัก ใช้ `kotlin.test` + Turbine
- Reducer เป็น pure function ต้องมี test ทุกตัว
- UseCase และ repository test กับ fake ไม่ยิง network จริง
- Store test ด้วย test `StoreFactory` และ `Dispatchers.setMain`

## ห้ามทำ

- ห้าม feature import feature อื่น
- ห้ามใช้ `GlobalScope` หรือสร้าง `CoroutineScope` ลอย ใช้ scope ของ Store / Component
- ห้าม log ข้อมูลส่วนบุคคล (เลขบัตร, เบอร์, token) แสดงแบบ mask เท่านั้น
- ห้ามเก็บ token หรือ PIN นอก `SecureStorage`
- ห้าม `!!` ในโค้ด production
- ห้ามแก้ไฟล์ที่ generate (SQLDelight, build output)
