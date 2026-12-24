# PadFont

[한국어](../README.md) | [English](README.en.md) | [中文](README.zh.md) | [日本語](README.ja.md) | [Русский](README.ru.md) | **ไทย**

<img src="icon.png" width="108" align="right" alt="ไอคอน PadFont" style="border-radius:24px;">

แอป Android ขนาดเบาที่เปลี่ยน**ฟอนต์ระบบ**บน OPPO Pad Mini (OPD2515 · ColorOS 17) โดยใช้**รูทชั่วคราว (`su`) เท่านั้น**

- **ไม่ต้องใช้ Xposed · Vector · Zygisk หรือฮุกของ Ember เลย** — ตัดโค้ดฮุกทั้งหมดที่เป็นสาเหตุของแครช `system_server` (`oplus.fg`) `DeadObjectException` ตอนรีบูตแบบซอฟต์ใน Ember (`wolfdate25/ember`) ออกจนหมด
- **มีสิทธิ์เพียง 2 รายการ ทั้งคู่สำหรับอัปเดตในแอป** — `INTERNET` และ `REQUEST_INSTALL_PACKAGES` ใช้เฉพาะตรวจสอบ ดาวน์โหลด และติดตั้งรีลีสทางการบน GitHub จากในแอปเท่านั้น ใช้루ทเฉพาะการรันคำสั่ง `su -c` ไม่มีฮุก
- **UI Liquid Glass 3 แท็บ** — แถบนำทางแคปซูล Liquid Glass ลอยด้านล่าง แบ่งเป็น **หน้าแรก (ใช้งาน) · ตั้งค่า · คู่มือ** มีการลงสีโปร่งใส ไฮไลต์ sheen ขอบกระจกไล่เฉด 1dp เงานุ่ม และตัวเลือกเลื่อน 200ms (API 33+ RuntimeShader gloss พร้อม fallback ปลอดภัย) เขียนด้วย Android API ล้วน
- **อัปเดตในแอป** — แท็บตั้งค่าตรวจสอบรีลีสทางการล่าสุดบน GitHub (อัตโนมัติวันละครั้งตอนเปิดแอป + ตรวจเอง) ป็อปอัป Liquid Glass มีปุ่ม `[อัปเดต]` ดาวน์โหลด APK ตรวจสอบ **SHA-256** แล้วเปิดหน้าติดตั้งของระบบ
- **ไม่แก้ไขพาร์ทิชัน `/system`** — เพียงทับไฟล์ฟอนต์และ XML ฟอนต์ที่แพตช์ด้วย `mount --bind` ชั่วคราว **รีบูตเต็มรูปแบบแล้วจะกลับเป็นฟอนต์เดิมอัตโนมัติเสมอ** จึงไม่มีความเสี่ยง bootloop
- **คู่มือละเอียดในแอป (`GUIDE`)** — ปุ่มทางลัดไปยังสิ่งที่ต้องเตรียม 8 ปุ่ม (เปิดหน้าทางการในเบราว์เซอร์), ขั้นตอนผู้เริ่มต้น 6 ขั้น, ปุ่มคัดลอกคำสั่ง PowerShell·CMD, ตัวอย่าง `-Lang` และ FAQ รองรับ 6 ภาษา
- **สคริปต์ติดตั้งอัตโนมัติบน Windows (`tools/setup-windows.ps1`)** — ดาวน์โหลด ADB ให้ถ้าไม่มี, ดาวน์โหลดและติดตั้ง KernelSU v3.3.1 · Shizuku · Shark-en · PadFont ให้อัตโนมัติ, เปิด Google Play บนแท็บเล็ตเมื่อจำเป็น และแสดงตารางตรวจสอบ `PASS / FAIL / SKIP / UNKNOWN` ข้อความรองรับ 6 ภาษา (`ko`/`en`/`zh`/`ja`/`ru`/`th`)
- **ไอคอนตัวเรียกแอป 5 แบบ** — แอมเบอร์ (ค่าเริ่มต้น) · โคบอลต์ · เสจ · ไทเทเนียม · เบอร์กันดี
- **รองรับ 6 ภาษา** — 한국어 · English · 中文 · 日本語 · Русский · ไทย (ตามภาษาอุปกรณ์อัตโนมัติ ภาษาอื่นใช้ English และเลือกเองได้)

เวอร์ชัน: **v1.0.0** (รุ่นทางการ · **ตรวจสอบบน OPD2515 · ColorOS 17 เครื่องจริงแล้ว: ใช้ฟอนต์ + รีบูตแบบซอฟต์สำเร็จ** · Liquid Glass UI · อัปเดตในแอป · สิทธิ์ 2 รายการ · ประวัติทั้งหมดที่ [CHANGELOG.md](../CHANGELOG.md))

---

## สรุปใน 5 นาที

| ลำดับ | สิ่งที่ต้องทำ | ที่ไหน |
|---|---|---|
| 1 | (ไม่บังคับ) รัน**คำสั่งบรรทัดเดียว**ใน PowerShell หรือ CMD เพื่อติดตั้ง KernelSU v3.3.1 · Shizuku · Shark-en · PadFont อัตโนมัติ | คอมพิวเตอร์ |
| 2 | เปิด Shizuku (การดีบักไร้สาย / ADB จากคอมพิวเตอร์) → Shark-en `Root manager: KernelSU` → **[One-click root]** → อนุญาต PadFont ใน KernelSU `[ซูเปอร์ยูสเซอร์]` | แท็บเล็ต (ต้องแตะเอง) |
| 3 | ใน PadFont เลือกฟอนต์ → เลือกขอบเขต → **[ใช้ฟอนต์]** → **[รีบูตแบบซอฟต์]** | แท็บเล็ต |

> ⚠️ **อย่าใช้การรีบูตปกติ (ปิดแล้วเปิดใหม่)** เพราะจะยกเลิกรูทชั่วคราวและคืนฟอนต์เป็นแบบเดิม
> หลังใช้ฟอนต์ให้ใช้ **[รีบูตแบบซอฟต์]** (ไอคอนด้านบนหรือปุ่มในการ์ดการทำงาน) เท่านั้น
> หลังทำรูทชั่วคราวอีกครั้ง แตะ **[ใช้ฟอนต์ที่บันทึกไว้อีกครั้ง]** เพื่อกลับไปใช้ฟอนต์ที่บันทึกไว้

---

## ① PadFont เทียบกับ Ember

| รายการ | PadFont | Ember (`wolfdate25/ember`) |
|---|---|---|
| โมดูลฮุก | **ไม่มี** (ไม่ต้องใช้ Zygisk Next · Vector) | ต้องใช้ Zygisk Next · Vector (ตามคู่มือต้นฉบับ DCInside) |
| การใช้루ท | รันคำสั่ง `su` เท่านั้น | เดมอน Vector · ฮุกตัวเรียกแอป |
| สิทธิ์ Android | **2** (`INTERNET` · `REQUEST_INSTALL_PACKAGES` สำหรับอัปเดตในแอปเท่านั้น) | — |
| พาร์ทิชันระบบ | ไม่แก้ไข (ใช้ `mount --bind` ชั่วคราว) | — |
| หลังรีบูตเต็มรูปแบบ | รูทชั่วคราวและฟอนต์หลุด → กลับเป็นฟอนต์เดิม (แอปและค่าตั้งยังอยู่) | — |
| ใช้งานอีกครั้ง | ทำ Shark-en → KernelSU → PadFont อีกครั้ง | — |
| คู่มือในแอป | **แท็บคู่มือ** (ป้ายตรวจสอบบนเครื่องจริง · ปุ่มเตรียมของ · 6 ขั้น · FAQ) | — |

PadFont เปลี่ยนฟอนต์ระบบด้วย `su` (KernelSU) อย่างเดียว โดยไม่ต้องใช้ Zygisk Next · Vector หรือฮุกของ Ember เบากว่ามากและไม่มีแครชจากฮุก แต่ถ้ารีบูตเต็มรูปแบบ รูทชั่วคราวและฟอนต์จะหลุด แค่ทำตามลำดับ Shark-en → KernelSU → PadFont อีกครั้ง (แอปและค่าที่ตั้งไว้ยังอยู่ครบ)

### สิ่งที่ PadFont ไม่ทำเด็ดขาด (ขอบเขตความปลอดภัย)

- **ไม่ปิด Breeno ไม่เปลี่ยนผู้ช่วยดิจิทัลเริ่มต้น และไม่แก้ `safecenter_system_optimization` เด็ดขาด** นั่นเป็นหน้าที่ของ [`PadCTS`](https://github.com/WaraGe/PadCTS/releases/latest)
- ไม่แตะการตั้งค่าอื่นนอกเหนือจากฟอนต์ระบบ (เปิด/ปิดแพ็กเกจ, `settings put`, การช่วยการเข้าถึง ฯลฯ)

---

## ② สิ่งที่ต้องเตรียม (ลิงก์ทางการเท่านั้น)

| รายการ | 用途 | ดาวน์โหลด |
|---|---|---|
| **Shizuku** | ใช้เชื่อม Shark-en (การดีบักไร้สาย / ADB จากคอมพิวเตอร์) | [Play สโตร์](https://play.google.com/store/apps/details?id=moe.shizuku.privileged.api) · [GitHub ล่าสุด](https://github.com/RikkaApps/Shizuku/releases/latest) |
| **KernelSU v3.3.1** (ล็อกเวอร์ชัน) | จัดการสิทธิ์ `su` **ห้ามอัปเดตเป็น v3.3.2 ขึ้นไป** | [รีลีส v3.3.1](https://github.com/tiann/KernelSU/releases/tag/v3.3.1) |
| **Shark-en v2.6.1 (ล็อกเวอร์ชัน)** | รูทชั่วคราว (`One-click root`) — **ล็อกที่ v2.6.1** (v2.6.10 ติดตอนติดตั้งบนแท็บเล็ต) | [GitHub v2.6.1](https://github.com/kpgc10kai/Shark-en/releases/tag/v2.6.1) |
| **PadFont** (แอปนี้) | เปลี่ยนฟอนต์ระบบ | [รีลีสล่าสุดบน GitHub](https://github.com/WaraGe/PadFont/releases/latest) |
| **PadCTS** (ไม่บังคับ · แอปคู่หู) | Circle to Search · Gemini | [GitHub ล่าสุด](https://github.com/WaraGe/PadCTS/releases/latest) |
| **Google Platform Tools (ADB)** | ต้องใช้เมื่อติดตั้งจาก Windows (สคริปต์ดาวน์โหลดให้) | [zip ทางการ](https://dl.google.com/android/repository/platform-tools-latest-windows.zip) |
| อ้างอิง: คู่มือต้นฉบับ DCInside | คู่มือรูทชั่วคราว OPD2515 ColorOS 17.0.1.201 CN | [dcinside andtabcus #26504](https://gall.dcinside.com/mgallery/board/view/?id=andtabcus&no=26504) |

> **ไม่ต้องใช้ Zygisk Next · Vector · Ember** เตรียมแค่รูทชั่วคราว (`Shark-en` + `KernelSU`) ก็พอ

---

## ③ ติดตั้งอัตโนมัติจาก Windows ในคลิกเดียว

### Windows PowerShell (แนะนำ)

```powershell
irm https://raw.githubusercontent.com/WaraGe/PadFont/main/tools/setup-windows.ps1 | iex
```

### Command Prompt (CMD)

```cmd
powershell -NoProfile -Command "irm https://raw.githubusercontent.com/WaraGe/PadFont/main/tools/setup-windows.ps1 | iex"
```

เปิด PowerShell (หรือ CMD) วางบรรทัดด้านบนแล้วกด Enter สคริปต์จะ:

1. **ตรวจสอบรุ่น** — KernelSU **v3.3.1** (ล็อก), Shizuku (ล่าสุด), Shark-en **v2.6.1** (แท็กล็อก), PadFont (ล่าสุด รวม pre-release) และ PadCTS เมื่อใส่ `-InstallPadCTS`
2. **เตรียม ADB** — ถ้าไม่มี `adb` จะดาวน์โหลด **Platform Tools ทางการของ Google** และแตกไฟล์ไปที่ `%LOCALAPPDATA%\PadTools\platform-tools`
3. **รออุปกรณ์และติดตั้ง** — รออุปกรณ์ที่อนุญาตการดีบัก USB (`adb devices` และแนะนำป๊อปอัป `unauthorized` บนแท็บเล็ต) แล้วติดตั้งด้วย `adb install -r`
4. **เปิด Google Play อัตโนมัติ** — ถ้าติดตั้ง Shizuku ไม่สำเร็จและแท็บเล็ตมี Google Play (`com.android.vending`) จะเปิดหน้า Play ของ Shizuku บนแท็บเล็ตทันทีด้วย `am start -a android.intent.action.VIEW -d market://details?id=moe.shizuku.privileged.api -p com.android.vending` (ถ้าใส่ `-UsePlayStore` จะใช้วิธีนี้ตั้งแต่ต้น)
5. **ตารางตรวจสอบสุดท้าย** — ตรวจแพ็กเกจที่ติดตั้งแล้ว แสดงตาราง `PASS / FAIL / SKIP / UNKNOWN` (adb · การเชื่อมต่อแท็บเล็ต · KernelSU v3.3.1 · Shizuku · Shark-en v2.6.1 · PadFont · PadCTS) พร้อมสรุป `PASS n / FAIL n / SKIP n / UNKNOWN n`
6. **ขั้นต่อไป** — 3 ขั้นตอนที่ต้องแตะบนแท็บเล็ตเอง

### ภาษาเอาต์พุต (`-Lang`)

ข้อความ แจ้งเตือน ข้อผิดพลาด รายการในตาราง และสถานะทั้งหมดแสดงเป็น **6 ภาษา (ko · en · zh · ja · ru · th)** ถ้าไม่ใส่ `-Lang` จะตรวจภาษาของหน้าจอคอมพิวเตอร์ (`Get-UICulture`) อัตโนมัติ และภาษาอื่นนอก 6 ภาษาจะใช้ English แทน

```powershell
# บังคับภาษาไทย (ภาษาอื่น: -Lang ko | en | zh | ja | ru, ค่าเริ่มต้น: -Lang auto)
iex "& { $(irm https://raw.githubusercontent.com/WaraGe/PadFont/main/tools/setup-windows.ps1) } -Lang th"
```

### ตัวเลือก

ใส่ตัวเลือกด้วยรูปแบบ `iex "& { $(irm <ที่อยู่สคริปต์>) } -ตัวเลือก"` เช่น `iex "& { $(irm https://raw.githubusercontent.com/WaraGe/PadFont/main/tools/setup-windows.ps1) } -DryRun -Lang th"`

| ตัวเลือก | คำอธิบาย |
|---|---|
| `-Lang auto\|ko\|en\|zh\|ja\|ru\|th` | ภาษาเอาต์พุต (ค่าเริ่มต้น `auto` = ภาษาของหน้าจอคอมพิวเตอร์, อื่น ๆ เป็น `en`) |
| `-InstallPadCTS` | ติดตั้งแอปคู่หู PadCTS ด้วย |
| `-SkipKernelSU` / `-SkipShizuku` / `-SkipShark` | ข้ามการติดตั้งแอปนั้น (แสดง `SKIP` ในตาราง) |
| `-IncludeShark` | ระบุให้รวม Shark-en (รวมอยู่แล้วโดยค่าเริ่มต้น) |
| `-UsePlayStore` | ไม่ติดตั้ง APK ของ Shizuku แต่เปิดหน้า Google Play บนแท็บเล็ตแทน |
| `-DryRun` | ดูตัวอย่างว่าจะติดตั้งรุ่น/ไฟล์ใด โดยไม่ดาวน์โหลดหรือติดตั้ง |

### สิ่งที่สคริปต์ทำให้อัตโนมัติไม่ได้ (ต้องแตะบนแท็บเล็ตเอง)

เพราะความปลอดภัยของ Android สิ่งต่อไปนี้ต้องแตะบนแท็บเล็ตเอง สคริปต์helpsได้เพียงการติดตั้งแอป

1. ป๊อปอัปอนุญาตการดีบัก USB → **อนุญาต**
2. เปิด **Shizuku** (การดีบักไร้สายหรือ ADB จากคอมพิวเตอร์) ให้ขึ้น `authorized`
3. ใน **Shark-en**: `Root manager: KernelSU` → **[One-click root]** → รอล็อกขึ้น `DONE` (ถ้าล้มเหลว อย่ากดซ้ำในการบูตเดิม ให้รีบูตแล้วลองใหม่อีกครั้งเดียว)
4. อนุญาต PadFont ใน KernelSU **[ซูเปอร์ยูสเซอร์]** → ใช้ฟอนต์ใน PadFont → **[รีบูตแบบซอฟต์]**

### เมื่อลายเซ็นชนกัน

ถ้าขึ้น `INSTALL_FAILED_UPDATE_INCOMPATIBLE` แปลว่ามีแอปเดียวกันที่ลายเซ็นต่างกัน (หรือเวอร์ชันใหม่กว่า) ติดตั้งอยู่แล้ว ให้ถอนการติดตั้งหนึ่งครั้งแล้วรันใหม่

```powershell
adb uninstall me.weishu.kernelsu         # KernelSU
adb uninstall moe.shizuku.privileged.api # Shizuku
adb uninstall dev.warage.padfont         # PadFont
adb uninstall dev.warage.padcts          # PadCTS (ถ้าติดตั้ง)
```

---

## ④ ติดตั้งเอง · ขั้นตอนทีละขั้น (สำหรับมือใหม่)

เนื้อหาเดียวกันอยู่ในแท็บ **คู่มือ (`GUIDE`)** ของแอปเป็น 6 ภาษา

1. **เปิดตัวเลือกนักพัฒนา · การดีบัก USB (หรือไร้สาย)** — การตั้งค่า → เกี่ยวกับอุปกรณ์ → แตะ `หมายเลขบิลด์` 7 ครั้ง → ตัวเลือกนักพัฒนา → เปิด **การดีบัก USB** เชื่อมต่อสายกับคอมพิวเตอร์ หรือเปิดการดีบักไร้สายบน Wi-Fi เดียวกัน (จำเป็นเมื่อใช้การติดตั้งอัตโนมัติจากคอมพิวเตอร์)
2. **ติดตั้ง Shizuku · KernelSU v3.3.1 · Shark-en v2.6.1** — ดาวน์โหลดจากลิงก์ในตารางด้านบน หรือใช้การติดตั้งอัตโนมัติจากคอมพิวเตอร์ ถ้าหน้าจอแท็บเล็ตแสดงคำเตือนความปลอดภัยของ ColorOS (แหล่งที่มาไม่รู้จัก ฯลฯ) หรือการยืนยันแบบเลื่อน ให้กดผ่านบนหน้าจอได้เลย ต้องใช้ KernelSU **v3.3.1** เท่านั้น และ Shark-en **v2.6.1** (เวอร์ชันล็อก)
3. **เปิด Shizuku + Shark-en [One-click root]** — เปิด Shizuku ผ่านการดีบักไร้สาย (หรือ ADB จากคอมพิวเตอร์) ให้ขึ้น `authorized` ใน Shark-en ตรวจสอบว่า Shizuku เชื่อมต่อ (`authorized`) แล้วเลือก `Root manager` เป็น **KernelSU** และแตะ **[One-click root]** → ถ้าล็อกขึ้น `DONE` แปลว่าสำเร็จ ถ้าล้มเหลว อย่ากดซ้ำในการบูตเดิม ให้รีบูตแล้วลองใหม่อีกครั้งเดียว
4. **อนุญาต PadFont ใน KernelSU** — KernelSU Manager → แท็บ **[ซูเปอร์ยูสเซอร์]** → อนุญาต PadFont กลับมาที่ PadFont แตะ **[ตรวจสอบอีกครั้ง]** ด้านบน แล้วดูว่า '루ทชั่วคราว (su)' เปลี่ยนเป็นเชื่อมต่อแล้ว
5. **เลือกและใช้งานฟอนต์ใน PadFont** — ในการ์ด `FONT` เลือก `.ttf`/`.otf` → เลือกขอบเขต (`เกาหลี + อังกฤษ` / `เกาหลีเท่านั้น` / `อังกฤษเท่านั้น`) → **[ใช้ฟอนต์]**
6. **รีบูตแบบซอฟต์** — แตะ **[รีบูตแบบซอฟต์]** แล้วฟอนต์จะถูกใช้ทั่วทั้งระบบใน 10–20 วินาที **ห้ามรีบูตปกติ!**

> ต้นฉบับอ้างอิง: [오패미 임시 루팅 + 서클 투 서치 — dcinside andtabcus #26504](https://gall.dcinside.com/mgallery/board/view/?id=andtabcus&no=26504) (OPD2515 · ColorOS 17.0.1.201 CN ต้นฉบับเป็นของ Ember/CTS ซึ่งมีการติดตั้ง Zygisk Next · Vector · Ember แต่ **PadFont ไม่จำเป็นต้องใช้**)

---

## ⑤ ข้อควรระวัง · คำถามที่พบบ่อย

- **ถาม: อัปเดต KernelSU เป็นเวอร์ชันล่าสุดได้ไหม** — ไม่ได้ เวอร์ชัน v3.3.2 ขึ้นไปจะไม่ตรงกับ LKM ของเคอร์เนลและรีบูตแบบซอฟต์อาจไม่ทำงาน ให้ใช้ **v3.3.1** ต่อไป
- **ถาม: เผลอรีบูตเต็มรูปแบบไปแล้ว** — รูทชั่วคราวด้วย Shark-en → อนุญาต PadFont ใน KernelSU → **[ใช้ฟอนต์ที่บันทึกไว้อีกครั้ง]** → **[รีบูตแบบซอฟต์]** แอปและค่าที่ตั้งไว้ยังอยู่ครบ
- **ถาม: ฟอนต์แสดงผลแปลก ๆ หรือใช้งานไม่ได้** — **[คืนค่าเป็นแบบเดิม]** → **[รีบูตแบบซอฟต์]** จะย้อนกลับได้ทันที ถ้าใช้ฟอนต์ที่ไม่มีภาษาเกาหลีกับขอบเขตภาษาเกาหลีจะเห็นเป็น `□□□` แอปจึงเตือนล่วงหน้าและล็อกปุ่มไว้
- **ถาม: Shark-en [One-click root] ล้มเหลว** — อย่ากดซ้ำในการบูตเดิม ให้รีบูตแล้วลองใหม่อีกครั้งเดียว และตรวจสอบว่า Shizuku ขึ้น `authorized` อีกครั้ง
- **ถาม: ทำไมข้อความใน Google Play · Chrome · Gmail ยังเหมือนเดิม** — แอปเหล่านี้ใช้ฟอนต์ที่ดาวน์โหลดเอง (`FontsProvider`) ไม่ผ่านฟอนต์ระบบ จึงเป็นปกติ
- **ถาม: ถ้าติดตั้ง Ember ไว้แล้วจะได้ไหม** — ได้ PadFont ใช้เฉพาะ `/data/adb/padfont/` จึงไม่ปนกับ Ember (`/data/adb/oppopilot/`) แต่ไม่จำเป็นต้องใช้ทั้งสองพร้อมกัน
- **ถาม: PadFont เปลี่ยน Breeno ผู้ช่วยเริ่มต้น หรือการตั้งค่า safecenter ด้วยไหม** — **ไม่** PadFont เปลี่ยนเฉพาะฟอนต์ระบบ ไม่ปิด Breeno ไม่เปลี่ยนผู้ช่วยเริ่มต้น และไม่แก้ `safecenter_system_optimization` (นั่นเป็นหน้าที่ของ PadCTS)
- **ถาม: กดปุ่มเตรียมของแล้วทำไมแอปไม่ดาวน์โหลดไฟล์ให้** — ปุ่มเตรียมของจะเปิดหน้าทางการในเบราว์เซอร์เท่านั้น (ถ้าเปิดไม่ได้จะคัดลอกลิงก์ให้) `INTERNET` ใช้เฉพาะ **อัปเดตในแอป** ที่แท็บตั้งค่า (ตรวจรีลีสทางการบน GitHub + ดาวน์โหลด APK) และ APK ที่ดาวน์โหลดจะส่งไปหน้าติดตั้งเมื่อ **SHA-256** ตรงกันเท่านั้น

---

## ⑥ PadCTS (แอปคู่หู)

[`PadCTS`](https://github.com/WaraGe/PadCTS/releases/latest) ดูแล **Circle to Search (CTS) · การเรียก Gemini** บนรูทชั่วคราว (`su`) เดียวกัน PadFont ดูแลแค่ฟอนต์ ส่วน PadCTS ดูแลแค่การเรียกผู้ช่วย

- ติดตั้งพร้อมกัน: `iex "& { $(irm https://raw.githubusercontent.com/WaraGe/PadFont/main/tools/setup-windows.ps1) } -InstallPadCTS"`
- PadCTS จัดการแอป Google ผู้ช่วยเริ่มต้น และการปิด Breeno โดยโฟลเดอร์เก็บข้อมูลแยกจาก PadFont ทั้งหมด

---

## ⑦ สิทธิ์ 2 รายการ · ความปลอดภัย

- **สิทธิ์ Android มี 2 รายการเท่านั้น** — `INTERNET` และ `REQUEST_INSTALL_PACKAGES` ทั้งคู่ใช้เฉพาะ **อัปเดตในแอป**: `INTERNET` ตรวจรีลีสทางการล่าสุดของ `WaraGe/PadFont` ที่ `api.github.com` และดาวน์โหลดไฟล์รีลีส (`PadFont-*.apk` · `.sha256`) จาก `github.com` ส่วน `REQUEST_INSTALL_PACKAGES` เปิดหน้าติดตั้งของระบบเฉพาะหลังผู้ใช้แตะ `[อัปเดต]` ไม่มีสิทธิ์พื้นที่จัดเก็บ ผู้ติดต่อ หรือการแจ้งเตือน
- **ตรวจสอบ SHA-256** — APK ที่ดาวน์โหลดจะถูกเทียบกับไฟล์ `.sha256` ของรีลีส (หรือ `digest` จาก GitHub API) ส่งไปหน้าติดตั้งเมื่อตรงกันเท่านั้น ถ้าไม่ตรงจะลบไฟล์และแจ้งข้อผิดพลาด
- **ไม่มีฮุก** — ไม่มีโค้ด Xposed · Zygisk Next · Vector · ฮุกตัวเรียกแอป
- **ไม่แตะ `/system`** — ใช้ `mount --bind` ชั่วคราวเท่านั้น รีบูตเต็มรูปแบบแล้วกลับเป็นค่าเดิมเสมอ
- **ขอบเขตการเขียน** — ใช้เฉพาะ `/data/adb/padfont/` และ (ไม่บังคับ) `/data/adb/post-fs-data.d/padfont.sh` ส่วนอัปเดตในแอปเขียนเฉพาะ `cache/updates/*.apk` และส่งเฉพาะไฟล์นั้นให้ตัวติดตั้งผ่าน `ContentProvider` Java ล้วนที่ไม่ exported (`UpdateFileProvider`) พร้อมสิทธิ์อ่านชั่วคราว
- **ไม่มีบริการพื้นหลังหรือการแจ้งเตือน** — การตรวจอัปเดตจะลองอย่างเงียบ ๆ วันละครั้งเมื่อเปิดแอป และข้ามโดยไม่เกิดข้อผิดพลาดเมื่อออฟไลน์
- **สคริปต์บนคอมพิวเตอร์** — เขียนเฉพาะ `%TEMP%` และ `%LOCALAPPDATA%\PadTools` ติดต่อเฉพาะโฮสต์ https ทางการ (`api.github.com` · `github.com` · `raw.githubusercontent.com` · `dl.google.com` · `play.google.com`) ไม่แตะ Breeno ผู้ช่วย `safecenter_system_optimization` หรือ `settings put` เด็ดขาด

---


## หมายเหตุและข้อควรระวัง

- **ห้ามรีบูตปกติ** — รีบูตเต็มรูปแบบจะยกเลิกรูทชั่วคราวและคืนฟอนต์เป็นแบบเดิม รีบูตเต็มรูปแบบหนึ่งครั้งก็กู้สถานะที่พังได้เสมอ
- **แอปที่มีฟอนต์ของตัวเอง** — Google Play, Chrome, Gmail ฯลฯ ใช้ `FontsProvider` ข้อความในแอปเหล่านั้นอาจไม่เปลี่ยน
- **ข้อจำกัดฟอนต์** — ไฟล์เดียว `.ttf` / `.otf` สูงสุด 48 MB ไม่รองรับ `.ttc`
- **SELinux** — ทำงานใน Enforcing ได้ (chcon เป็น `system_file` ก่อนเมานต์) ถ้า Permissive/Disabled จะแสดงคำเตือน
- **ไม่ขัดกับ Ember** — PadFont ใช้เฉพาะ `/data/adb/padfont/` และ `/data/adb/post-fs-data.d/padfont.sh`
- **สัญญาอนุญาต** — GPL-3.0-only อ้างอิง [`wolfdate25/ember`](https://github.com/wolfdate25/ember) ดู [THIRD_PARTY_NOTICES.md](../THIRD_PARTY_NOTICES.md)

## ตรวจสอบบนเครื่องจริงแล้ว

- **OPD2515 · ColorOS 17**: ยืนยันความสำเร็จของการใช้ฟอนต์ + รีบูตแบบซอฟต์แล้ว (รวมถึงการแก้ EBUSY ใน v0.2.10) — เป็นเหตุผลของรุ่นทางการ v1.0.0
- **ยังไม่ได้ตรวจสอบ**: ขั้นตอนอัปเดตในแอปบนเครื่องจริง (ดาวน์โหลด ตรวจ SHA-256 หน้า "ติดตั้งแอปที่ไม่รู้จัก" และหน้าติดตั้ง), การรัน `tools/setup-windows.ps1` บน Windows PowerShell 5.1 / 7 จริง (ไม่มี `pwsh` ในสภาพแวดล้อมสร้าง), ปุ่มในคู่มือเปิดเบราว์เซอร์/คัดลอกคลิปบอร์ด, ความกว้างข้อความและการตัดบรรทัดของ 6 ภาษาบนเครื่องจริง และ UI smoke บนอีมูเลเตอร์ (ไม่มี `/dev/kvm`)
- **ประวัติการเปลี่ยนแปลง**: ดูทั้งหมดที่ [CHANGELOG.md](../CHANGELOG.md) และบันทึกรุ่น v1.0.0 ที่ [docs/releases/v1.0.0.md](releases/v1.0.0.md)

ภาษาอื่นของเอกสารนี้: [한국어](../README.md) · [English](README.en.md) · [中文](README.zh.md) · [日本語](README.ja.md) · [Русский](README.ru.md).
