# J5PlayM3U — Car Browser & Pro M3U IPTV Player

แอปพลิเคชัน Android (Kotlin + Jetpack Compose) สำหรับเปิดเว็บ / YouTube, เล่นเพลย์ลิสต์ IPTV (`.m3u` / `.m3u8` / `rtsp://`) และเล่นไฟล์วิดีโอในเครื่อง (`MP4` / `MKV`) บนหน้าจอรถยนต์ผ่าน **Android Auto Parked App (`CAR_LAUNCHER`)** (ออกแบบเพื่อใช้งานขณะจอดรถ / ระหว่างชาร์จไฟบนจอ **JAECOO 5 EV**)

> **คำแนะนำด้านความปลอดภัย**: แอปนี้สำหรับใช้งาน **ขณะจอดรถอย่างปลอดภัย (เกียร์ P)** หรือระหว่างรอชาร์จ EV เท่านั้น กรุณาไม่รับชมวิดีโอหรือใช้งานหน้าเว็บขณะขับขี่

---

## ฟีเจอร์หลัก (`v2.3.2` — Dual Split View + GPS Maps & Custom Services)

1. **หน้าจอรถยนต์ (Car Browser & Dual Split View — `CarTheaterScreen` + `CarSplitViewPane`)**
   - **โหมดแบ่ง 2 จอบน–ล่าง (Dual Split View)**: ออกแบบพิเศษสำหรับจอแนวตั้ง (เช่น JAECOO 5 EV) และรองรับซ้าย–ขวาอัตโนมัติบนจอแนวนอน — จอบนเล่น YouTube / ทีวี M3U พอดีสัดส่วน 16:9, จอล่างเลือกเปิด **เว็บที่ 2** (เช่น Google Maps เว็บพร้อมจับพิกัด GPS, YouTube หาคลิปถัดไป, Google, ข่าว, TikTok), **ทีวี M3U** หรือ **ทางลัดแอป** พร้อมปุ่มปรับสัดส่วน (`42:58` / `50:50` / `60:40`), ปุ่มสลับตำแหน่งบน–ล่างแบบไม่โหลดหน้าใหม่ และปุ่มลัดเปิด **แอป Google Maps ตัวจริง** เพื่อนำทางทันทีเมื่อเตรียมออกรถ
   - **ศูนย์รวมเว็บ (Services Hub)**: ทางลัด YouTube, Google Maps, Spotify, YT Music, TikTok, ทีวีออนไลน์, เว็บโปรดพร้อมปุ่ม **`+ เพิ่มเว็บเอง`** บนหน้า Services โดยตรง, ช่องโปรด, ช่องดูล่าสุด และปุ่มเปิดหน้าเว็บล่าสุดต่อโดยไม่โหลดซ้ำ
   - **เว็บเบราว์เซอร์จอรถ (Browser)**: รองรับ Mobile/Desktop UA, AdBlock กรองโฆษณาและซ่อนแบนเนอร์, HTML5 & CSS Fullscreen อัตโนมัติ (ไม่บังครึ่งล่างเป็นพื้นดำบนจอแนวตั้ง และขยายเต็มกรอบจอบนอัตโนมัติในโหมด 2 จอ), รองรับ YouTube SPA และปุ่มย้อนกลับ, Widevine L3 Protected Media และปรับขนาด UI (`CarUiScale`)
   - **คลังวิดีโอ & ทีวี M3U (Video Library)**: เล่นสตรีม M3U/HLS/DASH/RTSP และไฟล์วิดีโอในเครื่องผ่าน **Media3 ExoPlayer**, สลับเต็มจอแบบไร้รอยต่อโดยไม่ตัดสตรีมหรือรีเซ็ตเวลา, แยกแท็บช่องทั้งหมด / ช่องโปรด ★ / ดูล่าสุด / วิดีโอในเครื่อง, โหลดโลโก้ช่อง (`tvg-logo`) พร้อม LRU Cache + Downsampling + Cooldown retry และเชื่อมต่อสตรีมใหม่อัตโนมัติ (Smart Exponential Backoff ที่แยก HTTP 4xx ถาวรออกจากปัญหาเครือข่ายชั่วคราว)

2. **หน้าจอมือถือ (Obsidian Glass Companion UI — `J5AppScreen`)**
   - **หน้าแรก (Home)**: ค้นหา YouTube / เปิด URL, พอร์ทัลทางลัด, จัดการเว็บโปรด (Bookmarks) และประวัติการเข้าชม พร้อมพรีวิวบนมือถือก่อนส่งขึ้นจอรถ
   - **คลังสื่อ (Library)**: นำเข้าเพลย์ลิสต์จากลิงก์ M3U, ไฟล์ `.m3u` (จำกัดขนาด 15 MB), เพิ่มช่องสตรีมเดี่ยว, นำเข้าวิดีโอ MP4/MKV จากเครื่อง, ค้นหา/กรองตามหมวดหมู่/ช่องโปรด/ดูล่าสุด โดยคงรายการโปรดและประวัติไว้ครบแม้อัปเดตเพลย์ลิสต์
   - **รีโมทจอรถ (Remote Deck)**: สลับโหมด Web/M3U, เล่น/หยุด, เปลี่ยนช่อง, Back/Forward/Reload/Home, ซูม +/-/รีเซ็ต 100%, สัดส่วนภาพ Fit/Zoom/Fill และแสดงแจ้งเตือนข้อผิดพลาดจากจอรถทันที
   - **ตั้งค่า (Settings)**: Cloud Auto-Updater จาก GitHub Releases, การ์ดตรวจสอบความพร้อม Android Auto, ปรับขนาดจอรถ (`CarUiScale`), ตั้งค่าหน้าแรก/ซูม/Desktop/AdBlock/บล็อกป๊อปอัป/เต็มจออัตโนมัติ/Auto-Reconnect และล้างข้อมูลเว็บ + แคช

3. **แชร์และเปิดลิงก์เข้าแอปทันที (`ShareReceiverActivity` & `ACTION_VIEW`)**
   - แชร์ลิงก์จากแอป YouTube หรือเบราว์เซอร์มายัง **J5PlayM3U** เพื่อบันทึกและเตรียมเปิดขึ้นจอรถได้ทันที หรือเปิดลิงก์ `http`/`https` เข้าหน้า Car Browser โดยตรง

---

## วิธี Build โปรเจกต์

ในโฟลเดอร์ root ของโปรเจกต์ (ต้องมี JDK 17 + Android SDK):

```powershell
.\gradlew.bat testDebugUnitTest assembleDebug assembleRelease bundleRelease
```

หรือใช้สคริปต์ลัด `.\build_apk.ps1` (เติม `-Install` เพื่อติดตั้งลงมือถือผ่าน USB ทันที)

---

## ระบบอัปเดตผ่าน Cloud (GitHub Actions + In-App Updater)

โปรเจกต์ผูกกับ GitHub Repository `https://github.com/phongthep-11/5PlayM3U` และอัปเดตได้จากในตัวแอป:

1. **ตั้งค่า Release Keystore ครั้งแรก (เพื่อให้ติดตั้งอัปเดตทับได้โดยข้อมูลไม่หาย)**
   ```powershell
   .\create_keystore.ps1
   ```
   นำค่าทั้ง 4 ตัว (`SIGNING_KEY_BASE64`, `SIGNING_KEY_ALIAS`, `SIGNING_STORE_PASSWORD`, `SIGNING_KEY_PASSWORD`) ไปตั้งใน **GitHub Repository → Settings → Secrets and variables → Actions**

2. **ปล่อยเวอร์ชันใหม่ขึ้น Cloud**
   ```powershell
   .\release.ps1 -Version "2.2.1" -Message "สรุปการแก้ไข"
   ```
   GitHub Actions (`.github/workflows/build-and-release.yml`) จะรัน Unit Tests, บิลด์ไฟล์ `.apk` และ `.aab` ที่เซ็นด้วย Release Keystore และสร้าง **GitHub Release** อัตโนมัติ

3. **อัปเดตบนมือถือ**
   - เปิดแอป **J5PlayM3U** → แอปจะตรวจสอบอัปเดตจาก GitHub Releases อัตโนมัติ หรือกดตรวจอัปเดตในแท็บ **ตั้งค่า**
   - แตะ **อัปเดตเลย** เพื่อดาวน์โหลด `.apk` ผ่าน HTTPS และติดตั้งทับเวอร์ชันเดิม

---

## การเชื่อมต่อ Android Auto

- รองรับโหมด **Android Auto Parked App** (`android:appCategory="game"` + `CAR_LAUNCHER` + `resizeableActivity="true"`) สำหรับใช้งานขณะรถจอดสนิท (เกียร์ P)
- ตรวจสอบสถานะ Android Auto, เวอร์ชัน และแหล่งติดตั้งได้จากเมนู **ตรวจสอบความพร้อม Android Auto** ในแท็บ **ตั้งค่า** ของแอป
