Recruits Fast Targeting (NeoForge 1.21.1)  [modId rfts]   ใช้แทน recruits-target-interval (ลบ jar เก่าออก)

กลไกเดิมของ Recruits (อ่านจากมอดต้นฉบับ):
  - tick() เรียก searchForTargets() เมื่อ (tickCount + tickPhase) % getTargetSearchInterval() == 0   (tickPhase = entityId % 60)
  - getTargetSearchInterval() = 60 ถ้ามีเป้า, 20 ถ้าไม่มีเป้า
  - searchForTargets() ค้นเอนทิตีในรัศมี 40 บล็อก โดย TargetingConditions ตั้ง ignoreLineOfSight() = ไม่เช็กสายตา
    เรียงตามระยะ แล้ว "สุ่ม" เลือกจาก 10 ตัวที่ใกล้ที่สุด
  - ทุก 10 tick ถ้าเป้าที่ได้ "มองไม่เห็น" (hasLineOfSight = false) จะล้างเป้าทิ้ง

สาเหตุอาการ "ค้าง/งง" ราว 10 วินาทีทั้งที่ซอมบี้อยู่ตรงหน้า:
  สุ่มได้ศัตรูที่มองไม่เห็น (หลังกำแพง ใต้ดิน ไกลๆ) -> 10 tick ต่อมาถูกล้างเป้า -> รอสแกนรอบใหม่ (20 tick) -> สุ่มอีก
  ซอมบี้ตรงหน้าถูกเลือกแค่ ~1 ใน N ต่อรอบ ต้องวนหลายรอบ (รอบละ ~25 tick) จึงรวมเป็นหลายวินาที

ที่แก้:
  0) เลือกเป้าที่ "ใกล้ที่สุดที่มองเห็น" แทนการสุ่ม (pickNearestVisible) ถ้าไม่มีใครมองเห็น ใช้ตัวที่ใกล้ที่สุดเหมือนเดิม
  1) ช่วงสแกน: ไม่มีเป้า 10 tick (เดิม 20), มีเป้า 20 tick (เดิม 60) มีศัตรูใกล้กว่ามาประชิดจะเปลี่ยนเป้าภายใน 1 วินาที
  2) งบสแกนรวมต่อ tick (maxScansPerTick=20): เต็มแล้วเลื่อนไป tick ถัดไป ไม่ข้ามรอบ
  3) ตัวกันเซิร์ฟเวอร์ล้น: ถ้าเวลาเฉลี่ยต่อ tick เกิน overloadMspt (40 ms) ถอยกลับไปใช้ช่วงสแกนเดิมของ Recruits (20/60) เอง
  ไม่แตะ: รัศมีค้นหา เงื่อนไขการโจมตี TargetBlackList และสถานะของ recruit

ตั้งค่า: config/rfts-common.toml (idleScanIntervalTicks, engagedScanIntervalTicks, pickNearestVisible, candidatePool, maxScansPerTick, overloadMspt)
ต้องมี: Recruits 1.15.2+
Build: push ขึ้น GitHub แล้วดูแท็บ Actions -> Artifacts   ยังไม่ได้ compile/ทดสอบในเกม
ถ้าไม่ทำงาน: ดู latest.log ว่ามีข้อความ mixin ของ rfts ล้มเหลวหรือไม่
