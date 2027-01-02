<div align="center">

# PadFont

[한국어](../README.md) | [English](README.en.md) | [简体中文](README.zh-CN.md) | [繁體中文](README.zh-TW.md) | [日本語](README.ja.md) | [Русский](README.ru.md) | **ไทย**

<img src="icon.png" width="120" alt="ไอคอน PadFont">

**แอปเปลี่ยนฟอนต์ระบบของ OPPO Pad Mini (OPD2515 · ColorOS 17) ด้วยไฟล์ TTF/OTF**

[![Latest release](https://img.shields.io/github/v/release/WaraGe/PadFont?label=release&color=B45309)](https://github.com/WaraGe/PadFont/releases/latest) [![License](https://img.shields.io/badge/license-GPL--3.0--only-blue)](../LICENSE) ![Android](https://img.shields.io/badge/Android-9%2B-3DDC84) ![Device](https://img.shields.io/badge/OPPO%20Pad%20Mini-OPD2515-B45309) ![Languages](https://img.shields.io/badge/languages-7-555)

[**⬇ ดาวน์โหลดเวอร์ชันล่าสุด (PadFont-2.0.2.apk)**](https://github.com/WaraGe/PadFont/releases/latest) · [ประวัติการเปลี่ยนแปลง (Releases)](https://github.com/WaraGe/PadFont/releases) · [คู่มือติดตั้งละเอียด (GUIDE-v1.0.md)](../GUIDE-v1.0.md)

เวอร์ชันปัจจุบัน **2.0.2** (versionCode 71) · แพ็กเกจ `dev.warage.padfont` · [คู่มือติดตั้งละเอียด](../GUIDE-v1.0.md)

</div>

---

<div align="center">

### ไอคอนแอป 5 แบบ

ไอคอนหน้าจอหลักที่เลือกได้ในการตั้งค่าแอป (ค่าเริ่มต้น **แอมเบอร์** · เปลี่ยนได้โดยไม่ต้องติดตั้งใหม่)

<table>
  <tr>
    <td align="center"><img src="../res/drawable-xxhdpi/ic_padfont_icon_amber.webp" width="88" alt="ไอคอนแอมเบอร์"><br><sub><b>แอมเบอร์</b> (ค่าเริ่มต้น)</sub></td>
    <td align="center"><img src="../res/drawable-xxhdpi/ic_padfont_icon_cobalt.webp" width="88" alt="ไอคอนโคบอลต์"><br><sub><b>โคบอลต์</b></sub></td>
    <td align="center"><img src="../res/drawable-xxhdpi/ic_padfont_icon_sage.webp" width="88" alt="ไอคอนเสจ"><br><sub><b>เสจ</b></sub></td>
    <td align="center"><img src="../res/drawable-xxhdpi/ic_padfont_icon_titanium.webp" width="88" alt="ไอคอนไทเทเนียม"><br><sub><b>ไทเทเนียม</b></sub></td>
    <td align="center"><img src="../res/drawable-xxhdpi/ic_padfont_icon_burgundy.webp" width="88" alt="ไอคอนเบอร์กันดี"><br><sub><b>เบอร์กันดี</b></sub></td>
  </tr>
</table>

</div>

---

## ฟีเจอร์หลัก

| ฟีเจอร์ | รายละเอียด |
|---|---|
| **เปลี่ยนฟอนต์** | เลือก `.ttf`/`.otf` ที่เก็บในแท็บเล็ต ดูตัวอย่างข้อความแล้วใช้เป็นฟอนต์ระบบ ขอบเขตเลือกได้ **เกาหลี + อังกฤษ / เกาหลีเท่านั้น / อังกฤษเท่านั้น** ฟอนต์ที่ไม่มีฮันกึลจะเตือนและบล็อกการใช้งาน |
| **ใช้รูทชั่วคราว (`su`) เท่านั้น** | ไม่ต้องใช้ฮุก Xposed·Zygisk·Vector·Ember และไม่แก้พาร์ทิชัน `/system` เพียงเขียนทับไฟล์ฟอนต์และ XML ฟอนต์ด้วย `mount --bind` ชั่วคราว |
| **กลับคืนอย่างปลอดภัย** | ล็อก/ปลดล็อกฟอนต์ที่ใช้ยังคงอยู่ และใช้งานผ่าน **รีบูตแบบซอฟต์** ในแอป ปิดเครื่องสนิทแล้วเปิดใหม่จะยกเลิกการใช้ชั่วคราวกลับเป็นฟอนต์เดิม และ **คืนค่าออร์จินัล → รีบูตแบบซอฟต์** กลับได้ทันที |
| **ตรวจสถานะและใช้ซ้ำ** | ดูสถานะรูทชั่วคราว·การเขียนโฟลเดอร์เมานต์·ฟอนต์/สำรองที่ใช้·SELinux บนหน้าแรก และหลังรีบูตเต็มใช้ **ใช้ฟอนต์ที่บันทึกไว้อีกครั้ง** |
| **ความสะดวก** | ไอคอน 5 แบบ (แอมเบอร์·โคบอลต์·เสจ·ไทเทเนียม·เบอร์กันดี), ธีม (อัตโนมัติ/สว่าง/มืด), UI Liquid Glass, 6 ภาษา (한국어·English·中文·日本語·Русский·ไทย) |
| **อัปเดตในแอป** | ตรวจ GitHub Releases ตรวจ SHA-256 แล้วติดตั้ง พร้อมสคริปต์ติดตั้งสำหรับ PC (`tools/setup-windows.ps1` · `tools/setup-unix.sh`) |

## สภาพแวดล้อมที่รองรับ

| รายการ | รายละเอียด |
|---|---|
| อุปกรณ์ | OPPO Pad Mini **OPD2515** · อ้างอิง ColorOS 17 CN01 (รอมจีน) · รอมโกลบอล (OPD2516 ฯลฯ) ยังไม่ได้ตรวจสอบ |
| Android | Android 9.0 ขึ้นไป (minSdk 28) |
| เตรียมการ | รูทชั่วคราว — Shizuku · Shark-en **v2.6.1** · KernelSU **v3.3.1** (ลิงก์ในส่วนย่อด้านล่าง) |
| สิทธิ์ | 2 รายการ (`INTERNET`, `REQUEST_INSTALL_PACKAGES`) |
| ไฟล์ฟอนต์ | `.ttf`/`.otf` เดี่ยวไม่เกิน 48 MB · ไม่รองรับคอลเลกชัน `.ttc` |

## ติดตั้งและใช้งาน

1. ดาวน์โหลด `PadFont-2.0.2.apk` จาก [Releases](https://github.com/WaraGe/PadFont/releases/latest) แล้วติดตั้ง ตรวจสอบความถูกต้องได้ด้วย `.sha256`
2. เตรียมรูทชั่วคราว: เริ่ม Shizuku → ใน Shark-en เลือก **Root manager → KernelSU** แล้วกด **[One-click root]** (รอ `DONE`) → อนุญาต PadFont ใน KernelSU **ซูเปอร์ยูสเซอร์** → กด **ตรวจสอบอีกครั้ง** ในหน้าแรก PadFont (ถ้ามีรูทชั่วคราวอยู่แล้วข้ามขั้นนี้ได้)
3. ใน **FONT** บนหน้าแรก เลือกไฟล์ `.ttf`/`.otf` เลือกขอบเขต แล้วกด **ใช้ฟอนต์** → **รีบูตแบบซอฟต์** (หน้าจออาจดับ 10~20 วินาที)
4. เมื่อเปิดขึ้นมา ตรวจฟอนต์ในตั้งค่าระบบ หลังรีบูตเต็มใช้ **ใช้ฟอนต์ที่บันทึกไว้อีกครั้ง → รีบูตแบบซอฟต์** และหากต้องการกลับเป็นฟอนต์เดิมใช้ **คืนค่าออร์จินัล → รีบูตแบบซอฟต์**

<details>
<summary><b>สิ่งที่ต้องเตรียมและการติดตั้งครั้งแรก (ทีละขั้น)</b></summary>

| รายการ | หน้าที่ | ลิงก์ |
|---|---|---|
| [Shizuku](https://github.com/RikkaApps/Shizuku/releases/latest) | เริ่มผ่านดีบักไร้สายหรือ ADB ของ PC เพื่อเตรียมเชื่อม Shark-en | [Play Store](https://play.google.com/store/apps/details?id=moe.shizuku.privileged.api) |
| [Shark-en v2.6.1](https://github.com/kpgc10kai/Shark-en/releases/tag/v2.6.1) | เปิดรูทชั่วคราวจนกว่าจะรีบูต (**ยึด v2.6.1** — 2.6.10 ค้างที่ขั้นติดตั้งบนแท็บเล็ต) | [Release](https://github.com/kpgc10kai/Shark-en/releases/tag/v2.6.1) |
| [KernelSU v3.3.1](https://github.com/tiann/KernelSU/releases/tag/v3.3.1) | ให้สิทธิ์ซูเปอร์ยูสเซอร์กับ PadFont (**ยึด v3.3.1** — v3.3.2 ขึ้นไปอาจไม่เข้ากับโมดูลเคอร์เนล) | [Release](https://github.com/tiann/KernelSU/releases/tag/v3.3.1) |

1. เปิด **ตัวเลือกนักพัฒนา → ดีบัก USB (หรือไร้สาย)** (ตั้งค่า → เกี่ยวกับแท็บเล็ต → หมายเลขบิลด์ 7 ครั้ง → ตัวเลือกนักพัฒนา)
2. ติดตั้ง Shizuku · KernelSU v3.3.1 · Shark-en v2.6.1 หากมีคำเตือนความปลอดภัยหรือปัดยืนยันของ ColorOS ให้ผ่านบนหน้าจอแท็บเล็ต **ไม่ต้องใช้ Zygisk Next · Vector · Ember**
3. เริ่ม Shizuku ยืนยัน `authorized` ใน Shark-en เลือก Root manager เป็น **KernelSU** แล้วกด **[One-click root]** หากล็อกขึ้น `DONE` ถือว่าสำเร็จ ถ้าล้มเหลวอย่ากดซ้ำในการบูตเดียวกัน ให้รีบูตแล้วลองอีกครั้งเดียว
4. ใน KernelSU → **ซูเปอร์ยูสเซอร์** อนุญาต PadFont แล้วดูที่ **ตรวจสอบอีกครั้ง** ว่า '루트ชั่วคราว (su)' เชื่อมต่ออยู่ หากใช้คู่กับ PadCTS ต้องอนุญาต **แยก لكلแอป**

**คำแนะนำ Shizuku บนรอมโกลบอล** — หาก Shizuku ล้มเหลวด้วย 'Permission limited' หรือการให้สิทธิ์ ADB ถูกปฏิเสธ ให้เปิดในตัวเลือกนักพัฒนา → 'ปิดการใช้การตรวจสอบสิทธิ์' บนรอมโกลบอล ColorOS 16.0.7+ จะเปลี่ยนชื่อเป็น 'Disable system optimization' และอาจซ่อนอยู่ ให้เปลี่ยนภาษาระบบเป็น English ค้นหาในการตั้งค่าแล้วเปิด ('Turn on anyway') จากนั้นเปลี่ยนภาษากลับ

หากต้องการติดตั้งหลายแอปจาก PC ดูคำสั่งและขั้นตอนสำหรับ Windows (รวม Linux) ใน [GUIDE-v1.0.md](../GUIDE-v1.0.md)

</details>

<details>
<summary><b>คำถามที่พบบ่อย · ข้อควรระวัง</b></summary>

- **อัปเดต KernelSU เป็นเวอร์ชันล่าสุดได้ไหม?** ไม่ได้ v3.3.2 ขึ้นไปอาจไม่เข้ากับ LKM ของเคอร์เนลและทำให้รีบูตซอฟต์เสียหาย ให้คง **v3.3.1** ไว้
- **เผลอรีบูตเต็มไปแล้ว** ทำรูทชั่วคราวด้วย Shark-en → อนุญาต PadFont ใน KernelSU → **ใช้ฟอนต์ที่บันทึกไว้อีกครั้ง → รีบูตแบบซอฟต์** แอปและการตั้งยังอยู่ครบ
- **ตัวอักษรเป็นสี่เหลี่ยม (□□□) หรือฟอนต์ผิดปกติ** **คืนค่าออร์จินัล → รีบูตแบบซอฟต์** เพื่อย้อนกลับ ฟอนต์ที่ไม่มีฮันกึลจะเตือนและล็อกปุ่มก่อนใช้
- **Shark-en [One-click root] ล้มเหลว** อย่ากดซ้ำในการบูตเดียวกัน ให้รีบูตแล้วลองอีกครั้งเดียว และตรวจว่า Shizuku เป็น `authorized`
- **ทำไมตัวอักษรใน Chrome·Gmail·Google Play ไม่เปลี่ยน?** แอปเหล่านั้นใช้ฟอนต์ของตัวเอง (`FontsProvider`) การเปลี่ยนฟอนต์ระบบจึงไม่สะท้อนในบางหน้าจอ
- **ใช้ร่วมกับ Ember ได้ไหม?** PadFont ใช้เฉพาะ `/data/adb/padfont/` จึงไม่ทับซ้อนกับ Ember (`/data/adb/oppopilot/`) หากมีแอปเปลี่ยนฟอนต์อื่น ให้คืนค่าออร์จินัลในแอปนั้นก่อนแล้วจึงใช้ PadFont
- **เปลี่ยนการตั้งค่า Breeno หรือผู้ช่วยเริ่มต้นไหม?** ไม่เปลี่ยน PadFont เปลี่ยนเฉพาะฟอนต์ระบบ (เป็นหน้าที่ของ PadCTS)
- **ข้อจำกัดไฟล์ฟอนต์** — `.ttf`/`.otf` เดี่ยวไม่เกิน 48 MB ไม่รองรับคอลเลกชัน `.ttc`
- **หากพบลายเซ็นไม่ตรงระหว่างอัปเดต** ให้คืนค่าออร์จินัลและรีบูตซอฟต์ก่อน การลบแอปจะทำให้ข้อมูลหาย จึงต้องอนุญาตใน KernelSU ใหม่หลังติดตั้งซ้ำ

</details>

<details>
<summary><b>สิทธิ์และความปลอดภัย</b></summary>

- ขอสิทธิ์เพียง **2 รายการ** — `INTERNET` (ตรวจและดาวน์โหลดอัปเดตในแอปจาก GitHub Releases อย่างเป็นทางการ), `REQUEST_INSTALL_PACKAGES` (เปิดหน้าติดตั้งอัปเดต) ไม่มีสิทธิ์พื้นที่จัดเก็บ·รายชื่อผู้ติดต่อ·ตำแหน่ง
- ใช้ root เฉพาะรันคำสั่ง `su -c` และมีฮุก 0 ตัว เขียนเฉพาะ `/data/adb/padfont/` และ `/data/adb/post-fs-data.d/padfont.sh` ทำงานได้แม้ SELinux เป็น Enforcing
- ไม่แก้ไฟล์ระบบต้นฉบับ เพียงเชื่อมชั่วคราว เมื่อปิดเครื่องสนิทจึงกลับเป็นฟอนต์เดิมเสมอ (ไม่เสี่ยงเป็นเครื่องอิฐ)
- การอัปเดตส่งเฉพาะ APK ที่ SHA-256 ตรงกันไปยังหน้าติดตั้ง และปุ่มเตรียมการเปิดเฉพาะหน้าทางการในเบราว์เซอร์

</details>

<details>
<summary><b>เอกสาร · สัญญาอนุญาต</b></summary>

- [คู่มือติดตั้งละเอียด (GUIDE-v1.0.md)](../GUIDE-v1.0.md) · [ซอฟต์แวร์ประกอบ (THIRD_PARTY_NOTICES.md)](../THIRD_PARTY_NOTICES.md)
- สัญญาอนุญาต: **GPL-3.0-only** ([LICENSE](../LICENSE))
- การยืนยันบนเครื่องจริง: ทดสอบการใช้ฟอนต์ + รีบูตซอฟต์บน OPD2515 (ColorOS 17) แล้ว ขั้นตอนอัปเดตในแอปและรอมโกลบอลยังไม่ได้ตรวจสอบ

</details>

## ประวัติการเปลี่ยนแปลง

ดูประวัติทั้งหมดได้ที่ **[GitHub Releases](https://github.com/WaraGe/PadFont/releases)** รายละเอียดรายเวอร์ชันอยู่ใน `docs/releases/`

## สัญญาอนุญาต

**GPL-3.0-only** · [LICENSE](../LICENSE) · ซอฟต์แวร์ประกอบ [THIRD_PARTY_NOTICES.md](../THIRD_PARTY_NOTICES.md)

Android, OPPO, OPPO Pad Mini และ ColorOS เป็นเครื่องหมายการค้าของเจ้าของแต่ละราย โปรเจกต์นี้ไม่มีความเกี่ยวข้องกับบริษัทเหล่านั้น
