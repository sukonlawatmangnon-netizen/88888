# The Forgotten Great One — Forge 1.20.1 (47.x)

แกะขนเทา "อยากยิ่งใหญ่" เพื่อนคู่ใจ → ถ้าเจ้าทรยศ มันจะกลายเป็น "ผู้ยิ่งใหญ่ที่ถูกลืม" บอส 3 เฟส

> ⚠ ซอร์สนี้ถูกเขียนโดยไม่ได้คอมไพล์จริง (สภาพแวดล้อมที่สร้างไม่มี Java) อาจมี error เล็กน้อยตอน build
> ส่งข้อความ error จาก Gradle มาได้ แล้วแก้ต่อได้ทันที

## วิธี build เป็น .jar

1. ติดตั้ง **JDK 17** (เช่น Temurin 17)
2. ดาวน์โหลด **Forge MDK 1.20.1-47.3.0** จาก https://files.minecraftforge.net/net/minecraftforge/forge/index_1.20.1.html
   แล้วแตก zip
3. ในโฟลเดอร์ MDK:
   - ลบโฟลเดอร์ `src/` เดิมทิ้ง
   - คัดลอกโฟลเดอร์ `src/` ของมอดนี้ไปวางแทน
   - แก้ `gradle.properties` ของ MDK ให้ `mod_id=greatone`, `mod_group_id=com.greatone.forgotten`
     (หรือจะคัดลอก `gradle.properties` ของมอดนี้ทับเลยก็ได้)
4. รันคำสั่ง
   ```
   ./gradlew build        (Windows: gradlew.bat build)
   ```
5. ได้ไฟล์ที่ `build/libs/greatone-1.0.0.jar` → ใส่ในโฟลเดอร์ `mods` ของ Minecraft 1.20.1 + Forge 47.x

ทดสอบในโปรแกรม: `./gradlew runClient`

## สร้างเท็กซ์เจอร์ใหม่
`node tools/gen_textures.cjs` (สร้างเท็กซ์เจอร์/โมเดลไอเทม/ไฟล์ภาษาทั้งหมดใหม่)

## คำสั่งเทส (ต้องเป็น OP)
- `/greatone companion` เสกแกะคู่ใจ
- `/greatone boss <1|2|3>` เสกบอสที่เฟสนั้นๆ
- `/greatone kills <0-10>` ตั้งจำนวนครั้งที่ฆ่าแกะ
- `/greatone reset` รีเซ็ตข้อมูลมอด

## เพลงบอส
ค่าเริ่มต้นใช้เพลง vanilla (Pigstep / End Boss) ตั้งค่าใน `assets/greatone/sounds.json`
ใช้เพลงตัวเอง: วาง `boss_theme.ogg` ที่ `assets/greatone/sounds/` แล้วแก้ sounds.json เป็น
`{"name":"greatone:boss_theme","stream":true}`

## ปรับบาลานซ์
ไฟล์ `entity/GreatOneBoss.java` ด้านบน: `POOL` (เลือด), `CAP` (ดาเมจสูงสุดต่อการโจมตี), `SPEED`, `SIZE`
