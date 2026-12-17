package com.example.rfts;

import net.neoforged.neoforge.common.ModConfigSpec;

/** config/rfts-common.toml (แก้ได้โดยไม่ต้อง build ใหม่ รีสตาร์ตเกม/เซิร์ฟเวอร์เพื่อให้มีผล) */
public final class Config {
    private static final ModConfigSpec.Builder B = new ModConfigSpec.Builder();

    public static final ModConfigSpec.IntValue IDLE_INTERVAL = B
            .comment("recruit ที่ยังไม่มีเป้า สแกนหาเป้าทุกกี่ tick (ของเดิม 20) ยิ่งน้อยยิ่งเจอเป้าเร็วแต่ภาระมากขึ้น")
            .defineInRange("idleScanIntervalTicks", 10, 4, 200);

    public static final ModConfigSpec.IntValue ENGAGED_INTERVAL = B
            .comment("recruit ที่มีเป้าอยู่แล้ว สแกนเพื่อเลือกเป้าใหม่ทุกกี่ tick (ของเดิม 60) ถ้ามีศัตรูที่ใกล้กว่ามาประชิด จะเปลี่ยนเป้าภายในเวลานี้")
            .defineInRange("engagedScanIntervalTicks", 20, 4, 400);

    public static final ModConfigSpec.BooleanValue PICK_NEAREST_VISIBLE = B
            .comment("true = เลือกเป้าที่ใกล้ที่สุดที่ 'มองเห็น' (แก้อาการค้าง) | false = ใช้วิธีเดิมของ Recruits (สุ่มจาก 10 ตัวที่ใกล้ที่สุด แม้มองไม่เห็น)")
            .define("pickNearestVisible", true);

    public static final ModConfigSpec.IntValue CANDIDATE_POOL = B
            .comment("ตรวจสายตากับศัตรูที่ใกล้ที่สุดไม่เกินกี่ตัวต่อการสแกน (ของเดิมสุ่มจาก 10) ยิ่งมากยิ่งแน่ แต่ตรวจสายตามากขึ้นเฉพาะตอนที่ตัวใกล้ๆ มองไม่เห็น")
            .defineInRange("candidatePool", 10, 1, 30);

    public static final ModConfigSpec.IntValue MAX_SCANS_PER_TICK = B
            .comment("จำนวนการสแกนรวมของ recruit ทุกคนต่อ 1 tick ถ้าเกินจะเลื่อนไป tick ถัดไป (ไม่ข้ามรอบ) กัน TPS กระชากตอนมี recruit จำนวนมาก")
            .defineInRange("maxScansPerTick", 20, 1, 500);

    public static final ModConfigSpec.DoubleValue OVERLOAD_MSPT = B
            .comment("ถ้าเวลาเฉลี่ยต่อ tick ของเซิร์ฟเวอร์เกินค่านี้ (มิลลิวินาที, 50 = TPS 20 พอดี) มอดจะถอยกลับไปใช้ค่าเดิมของ Recruits (20/60) อัตโนมัติจนกว่าเซิร์ฟเวอร์จะกลับมาปกติ")
            .defineInRange("overloadMspt", 40.0, 10.0, 200.0);

    public static final ModConfigSpec SPEC = B.build();

    private Config() {}

    public static int idle() {
        try { return IDLE_INTERVAL.get(); } catch (Throwable t) { return 10; }
    }

    public static int engaged() {
        try { return ENGAGED_INTERVAL.get(); } catch (Throwable t) { return 20; }
    }

    public static boolean pickNearestVisible() {
        try { return PICK_NEAREST_VISIBLE.get(); } catch (Throwable t) { return true; }
    }

    public static int candidatePool() {
        try { return CANDIDATE_POOL.get(); } catch (Throwable t) { return 10; }
    }

    public static int maxScans() {
        try { return MAX_SCANS_PER_TICK.get(); } catch (Throwable t) { return 20; }
    }

    public static double overloadMspt() {
        try { return OVERLOAD_MSPT.get(); } catch (Throwable t) { return 40.0; }
    }
}
