# J5PlayM3U (Android Auto Web/YouTube & M3U Player)

แอปพลิเคชัน Android (Kotlin) สำหรับเปิดเว็บ / YouTube และเล่นเพลย์ลิสต์ IPTV (`.m3u` / `.m3u8`) ขึ้นหน้าจอรถยนต์ผ่าน **Android Auto** (ออกแบบเพื่อใช้งานขณะจอดรถ / ระหว่างชาร์จไฟบนจอ **JAECOO 5 EV**)

> **คำแนะนำด้านความปลอดภัย**: แอปนี้สำหรับใช้งาน **ขณะจอดรถ (Parked)** หรือระหว่างรอชาร์จ EV เท่านั้น กรุณาไม่รับชมวิดีโอหรือใช้งานหน้าเว็บขณะขับขี่

---

## สถาปัตยกรรมของแอป

1. **ฝั่งหน้าจอมือถือ (Phone Companion UI — Jetpack Compose + Material 3)**
   - **แท็บเว็บ / YouTube**: พิมพ์ลิงก์ URL ส่งขึ้นจอรถทันที, สลับโหมด Mobile/Desktop, จัดการ Bookmark และพรีวิวบนมือถือก่อนส่งขึ้นจอรถ
   - **แท็บช่อง M3U**: นำเข้าเพลย์ลิสต์จากลิงก์ URL (`.m3u` / `.m3u8`), เลือกไฟล์ `.m3u` จากเครื่อง (ผ่าน Storage Access Framework ไม่ต้องขอสิทธิ์เข้าถึงไฟล์ทั้งหมด), เพิ่มช่องเดี่ยว, ค้นหาและกรองตามหมวดหมู่ (`group-title`), พรีวิวบนมือถือ และส่งขึ้นจอรถแบบเรียลไทม์
   - **แท็บรีโมทจอรถ**: ปุ่มควบคุมระยะไกลจากมือถือ (สลับโหมด Web/M3U, เล่น/หยุด, เปลี่ยนช่อง, Back/Forward/Reload/Home, ซูม +/-, สัดส่วนภาพ Fit/Zoom/Fill)
   - **แท็บตั้งค่า & คู่มือ**: ตั้งค่าหน้าแรกเว็บ, ขนาดซูม, และคู่มือการเชื่อมต่อ Android Auto

2. **ฝั่งหน้าจอรถยนต์ (Android Auto — `androidx.car.app`)**
   - `J5CarAppService` + `J5CarSession` + `CarPlayerScreen` ใช้ `NavigationTemplate` ร่วมกับ `SurfaceCallback`
   - สร้าง `VirtualDisplay` + `CarPresentation` ผูกกับ `Surface` ของ Android Auto โดยตรง (**ไม่ต้องขอสิทธิ์ `MediaProjection` หรือ `SYSTEM_ALERT_WINDOW`**)
   - เรนเดอร์ `WebView` (รองรับ HTML5 Fullscreen Video) และ **Media3 ExoPlayer** (ใช้ `TextureView` เพื่อป้องกันปัญหาจอดำบน `VirtualDisplay`)
   - รองรับการสัมผัสหน้าจอรถ (`onClick`, `onScroll`, `onFling`, `onScale` ผ่าน `Action.PAN`) และมีหน้า `ChannelListScreen`, `BookmarkListScreen`, `CarControlsScreen` ที่รองรับการแบ่งหน้าอัตโนมัติตาม `ConstraintManager`

---

## วิธี Build โปรเจกต์

ในโฟลเดอร์ `d:\j5`:

```powershell
.\gradlew.bat testDebugUnitTest assembleDebug assembleRelease
```

หรือใช้สคริปต์ลัด `.\build_apk.ps1` (เติม `-Install` เพื่อติดตั้งลงมือถือผ่าน USB ทันที)

---

## ระบบอัปเดตผ่าน Cloud (GitHub Actions + In-App Updater)

โปรเจกต์นี้ผูกกับ GitHub Repository `https://github.com/phongthep-11/5PlayM3U` และมีระบบอัปเดตอัตโนมัติในตัวแอป:

1. **สร้าง Release Keystore ครั้งแรก (แนะนำเพื่อให้ติดตั้งอัปเดตทับได้โดยข้อมูลไม่หาย)**
   ```powershell
   .\create_keystore.ps1
   ```
   แล้วนำค่าทั้ง 4 ตัว (`SIGNING_KEY_BASE64`, `SIGNING_KEY_ALIAS`, `SIGNING_STORE_PASSWORD`, `SIGNING_KEY_PASSWORD`) ไปใส่ใน **GitHub Repository → Settings → Secrets and variables → Actions**

2. **ปล่อยอัปเดตเวอร์ชันใหม่ขึ้น Cloud (1 คำสั่ง)**
   ```powershell
   .\release.ps1 -Version "1.0.1" -Message "ปรับปรุงการเล่น M3U"
   ```
   GitHub Actions (`.github/workflows/build-and-release.yml`) จะรัน Unit Tests, คอมไพล์ไฟล์ `.apk` และสร้าง **GitHub Release** ให้อัตโนมัติ

3. **อัปเดตบนมือถือ**
   - เปิดแอป **J5PlayM3U** → แอปจะตรวจสอบอัปเดตจาก GitHub Releases อัตโนมัติ (หรือกดปุ่ม **ตรวจอัปเดตตอนนี้** ในแท็บ **ตั้งค่า & คู่มือ**)
   - แตะ **อัปเดตเลย** เพื่อดาวน์โหลด `.apk` และติดตั้งทับเวอร์ชันเดิมได้ทันทีโดยไม่ต้องต่อสายคอมฯ

---

## วิธีติดตั้งและเปิดใช้งานบน Android Auto (JAECOO 5 EV)

1. ติดตั้งไฟล์ `app-debug.apk` ลงมือถือ Android (ผ่าน `adb install app\build\outputs\apk\debug\app-debug.apk` หรือคัดลอกไฟล์ APK ไปติดตั้งบนมือถือ)
2. เปิดแอป **Android Auto** (หรือเข้าผ่าน **การตั้งค่ามือถือ -> Android Auto**):
   - เลื่อนลงล่างสุด แตะที่ **Version** ซ้ำ 10 ครั้งเพื่อเปิด **Developer settings**
   - แตะเมนู 3 จุดมุมขวาบน -> **Developer settings** -> ติ๊กเปิด **Unknown sources**
3. เชื่อมต่อมือถือกับหน้าจอ **JAECOO 5 EV** ผ่าน Android Auto (USB หรือ Wireless) แล้วเลือกเปิดแอป **J5PlayM3U**
4. สำหรับการทดสอบบนคอมพิวเตอร์ สามารถทดสอบผ่าน **Android Auto Desktop Head Unit (DHU)** ได้ทันที
