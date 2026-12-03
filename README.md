# J5PlayM3U (Android Auto Web/YouTube & M3U Player)

แอปพลิเคชัน Android (Kotlin) สำหรับเปิดเว็บ / YouTube และเล่นเพลย์ลิสต์ IPTV (`.m3u` / `.m3u8` / `rtsp://`) ขึ้นหน้าจอรถยนต์ผ่าน **Android Auto** (ออกแบบเพื่อใช้งานขณะจอดรถ / ระหว่างชาร์จไฟบนจอ **JAECOO 5 EV**)

> **คำแนะนำด้านความปลอดภัย**: แอปนี้สำหรับใช้งาน **ขณะจอดรถ (Parked)** หรือระหว่างรอชาร์จ EV เท่านั้น กรุณาไม่รับชมวิดีโอหรือใช้งานหน้าเว็บขณะขับขี่

---

## ฟีเจอร์และสถาปัตยกรรมของแอป

1. **ฝั่งหน้าจอมือถือ (Phone Companion UI — Jetpack Compose + Material 3)**
   - **แท็บเว็บ / YouTube**: ค้นหา YouTube ส่งขึ้นจอรถทันที, พิมพ์ลิงก์ URL, สลับโหมด Mobile/Desktop, ตัวกรองโฆษณาเว็บ (AdBlock), จัดการ Bookmark, ประวัติการเข้าชม และพรีวิวบนมือถือก่อนส่งหน้าปัจจุบันขึ้นจอรถ
   - **แท็บช่อง M3U**: นำเข้าเพลย์ลิสต์จากลิงก์ URL (`.m3u` / `.m3u8`), เลือกไฟล์ `.m3u` จากเครื่อง (ผ่าน Storage Access Framework พร้อมจำกัดขนาด 15 MB), เพิ่มช่องเดี่ยว (`http://`, `https://`, `rtsp://`), ค้นหาและกรองตามหมวดหมู่ (`group-title`), พรีวิวบนมือถือ และส่งขึ้นจอรถแบบเรียลไทม์
   - **แท็บรีโมทจอรถ**: ปุ่มควบคุมระยะไกลจากมือถือ (สลับโหมด Web/M3U, เล่น/หยุด, เปลี่ยนช่อง, ขยายเต็มจอวิดีโอ, Back/Forward/Reload/Home, ซูม +/-, สัดส่วนภาพ Fit/Zoom/Fill)
   - **แท็บตั้งค่า & คู่มือ**: อัปเดตแอปจาก Cloud (GitHub Releases), การ์ดตรวจสอบความพร้อม Android Auto อัตโนมัติ, ตั้งค่าหน้าแรก/ซูม/AdBlock/เต็มจออัตโนมัติ/บล็อกป๊อปอัป และคู่มือการเชื่อมต่อ

2. **ฝั่งหน้าจอรถยนต์ — โหมดเสียง M3U / วิทยุ / ทีวีสด (Android Auto Media3 `MediaLibraryService` — ใช้ฟรีบนรถจริงได้เลย!)**
   - ลงทะเบียน `J5MediaLibraryService` (`MediaBrowserService` + `<uses name="media" />`) ซึ่งรองรับ **Unknown sources** บน Android Auto แม้บน Android 14 / 15 / 16 โดยไม่ต้องใช้บัญชี Google Play Console
   - เลือกดู **ช่องทั้งหมด / หมวดหมู่ / เพลย์ลิสต์**, ค้นหาช่อง, จำช่องล่าสุดอัตโนมัติ, ปิดการถอดรหัสวิดีโอเพื่อประหยัดเน็ต/แบต และรองรับปุ่ม **ถัดไป/ก่อนหน้าบนพวงมาลัย** เพื่อเปลี่ยนช่อง M3U ทันที

3. **ฝั่งหน้าจอรถยนต์ — โหมดจอภาพ Video/Web (`androidx.car.app` `CarAppService`)**
   - `J5CarAppService` + `J5CarSession` + `CarPlayerScreen` ใช้ `NavigationTemplate` ร่วมกับ `SurfaceCallback` + `VirtualDisplay` + `CarPresentation`
   - เรนเดอร์ `WebView` (รองรับ HTML5 Fullscreen, โหมดเต็มจออัตโนมัติพร้อมรีเซ็ตเมื่อกด Back บน YouTube SPA, และ AdBlock) และ **Media3 ExoPlayer** (ใช้ `TextureView` + `WAKE_MODE_NETWORK`)
   - รองรับการทดสอบบน **DHU** บนคอมฯ, กล่อง **Android AI Box**, หรือผ่าน Google Play Internal Testing (`.aab`)

---

## วิธี Build โปรเจกต์

ในโฟลเดอร์ root ของโปรเจกต์:

```powershell
.\gradlew.bat testDebugUnitTest assembleDebug assembleRelease bundleRelease
```

หรือใช้สคริปต์ลัด `.\build_apk.ps1` (เติม `-Install` เพื่อติดตั้งลงมือถือผ่าน USB ทันที)

---

## ระบบอัปเดตผ่าน Cloud (GitHub Actions + In-App Updater)

โปรเจกต์นี้ผูกกับ GitHub Repository `https://github.com/phongthep-11/5PlayM3U` และมีระบบอัปเดตอัตโนมัติในตัวแอป:

1. **สร้าง Release Keystore ครั้งแรก (จำเป็นมากเพื่อให้ติดตั้งอัปเดตทับได้โดยข้อมูลไม่หาย และใช้กับ Play Console ได้)**
   ```powershell
   .\create_keystore.ps1
   ```
   แล้วนำค่าทั้ง 4 ตัว (`SIGNING_KEY_BASE64`, `SIGNING_KEY_ALIAS`, `SIGNING_STORE_PASSWORD`, `SIGNING_KEY_PASSWORD`) ไปใส่ใน **GitHub Repository → Settings → Secrets and variables → Actions**

2. **ปล่อยอัปเดตเวอร์ชันใหม่ขึ้น Cloud (1 คำสั่ง)**
   ```powershell
   .\release.ps1 -Version "1.1.1" -Message "แก้ไขการแบ่งหน้าจอรถ, YouTube SPA และเพิ่มตัวตรวจ Android Auto"
   ```
   GitHub Actions (`.github/workflows/build-and-release.yml`) จะรัน Unit Tests, คอมไพล์ทั้งไฟล์ `.apk` และ `.aab` และสร้าง **GitHub Release** ให้อัตโนมัติ

3. **อัปเดตบนมือถือ**
   - เปิดแอป **J5PlayM3U** → แอปจะตรวจสอบอัปเดตจาก GitHub Releases อัตโนมัติ (หรือกดปุ่ม **ตรวจอัปเดตตอนนี้** ในแท็บ **ตั้งค่า & คู่มือ**)
   - แตะ **อัปเดตเลย** เพื่อดาวน์โหลด `.apk` ผ่าน HTTPS และติดตั้งทับเวอร์ชันเดิมได้ทันที

---

## ข้อจำกัดสำคัญและการเชื่อมต่อ Android Auto (Android 14 / 15 / 16)

> **สำคัญมากสำหรับมือถือ Android 14 / 15 / 16**:  
> แม้เปิด **Unknown sources** ใน Android Auto Developer Settings แล้ว แต่ Google กำหนดให้ **Unknown sources ใช้ได้เฉพาะแอปสื่อเสียง (`MediaBrowserService`) และข้อความเท่านั้น** ส่วนแอปที่ใช้ **`CarAppService` (`<uses name="template" />`)** ที่ติดตั้งจากไฟล์ `.apk` โดยตรง (Sideload) จะถูก Android Auto **ซ่อนไอคอนบนจอรถจริง**

### วิธีทดสอบและใช้งานอย่างเป็นทางการ
1. **บนรถจริง (JAECOO 5 EV / Android Auto ผ่าน USB หรือ Wireless)**
   - ตั้งค่า Release Keystore Secrets ให้เรียบร้อย จากนั้นนำไฟล์ `J5PlayM3U-vX.Y.Z-release.aab` จาก GitHub Actions / Releases อัปโหลดขึ้น **Google Play Console → Internal Testing** หรือ **Internal App Sharing**
   - เพิ่มบัญชี Google ของคุณเป็นผู้ทดสอบ แล้วติดตั้งแอปผ่าน Google Play Store บนมือถือ (แอปจะได้รับการยืนยันแหล่งติดตั้งจาก `com.android.vending`)
2. **บนคอมพิวเตอร์ (Android Auto Desktop Head Unit — DHU)**
   - ติดตั้งไฟล์ `J5PlayM3U-vX.Y.Z-release.apk` หรือ `app-debug.apk` แล้วทดสอบบนคอมพิวเตอร์ผ่าน **Android Auto DHU** ได้ทันที
3. **การตั้งค่าในแอป Android Auto บนมือถือ**
   - เปิด **ตั้งค่ามือถือ → Android Auto** → แตะที่ **Version** ซ้ำ 10 ครั้งเพื่อเปิด **Developer settings**
   - แตะเมนู 3 จุดมุมขวาบน → **Developer settings** → ตั้ง **Application mode** เป็น **Developer** และติ๊กเปิด **Unknown sources**
   - ตรวจสอบใน **ปรับแต่งตัวเปิดแอป (Customize launcher)** ว่าติ๊กเปิด `J5PlayM3U` ไว้ และตั้งค่าแบตเตอรี่ของแอปเป็น **ไม่จำกัด (Unrestricted)**
   - สามารถตรวจสถานะความพร้อมได้ทันทีในการ์ด **ตรวจสอบความพร้อม Android Auto** ในแท็บ **ตั้งค่า & คู่มือ** ของตัวแอป
