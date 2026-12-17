package com.example.rfts;

import java.lang.reflect.Method;

import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;

/** ตัวกันเซิร์ฟเวอร์ล้น: งบจำนวนสแกนต่อ tick และตรวจว่าเซิร์ฟเวอร์กำลังหน่วงอยู่หรือไม่ */
public final class Load {

    // งบการสแกนรวมต่อ tick
    private static long budgetTick = Long.MIN_VALUE;
    private static int budgetUsed;

    // ผลตรวจความหน่วง (ตรวจไม่เกิน 1 ครั้งต่อ tick)
    private static long checkedTick = Long.MIN_VALUE;
    private static boolean overloaded;
    private static boolean resolved;
    private static Method nanosMethod;
    private static Method millisMethod;

    private Load() {}

    /** ขอใช้งบ 1 การสแกน คืน false ถ้า tick นี้เต็มแล้ว */
    public static boolean takeScan(long gameTime) {
        if (gameTime != budgetTick) {
            budgetTick = gameTime;
            budgetUsed = 0;
        }
        if (budgetUsed >= Config.maxScans()) return false;
        budgetUsed++;
        return true;
    }

    /** เซิร์ฟเวอร์กำลังหน่วงหรือไม่ (เวลาเฉลี่ยต่อ tick เกินค่าที่ตั้ง) อ่านค่าไม่ได้ถือว่าไม่หน่วง */
    public static boolean overloaded(Level level) {
        long now = level.getGameTime();
        if (now == checkedTick) return overloaded;
        checkedTick = now;
        overloaded = false;
        MinecraftServer server = level.getServer();
        if (server == null) return false;
        try {
            if (!resolved) {
                resolved = true;
                try {
                    nanosMethod = MinecraftServer.class.getMethod("getAverageTickTimeNanos");
                } catch (NoSuchMethodException e) {
                    try {
                        millisMethod = MinecraftServer.class.getMethod("getAverageTickTime");
                    } catch (NoSuchMethodException ignored) {
                        // ไม่มีทั้งสองชื่อ: ปิดการตรวจความหน่วง
                    }
                }
            }
            double ms;
            if (nanosMethod != null) {
                ms = ((Number) nanosMethod.invoke(server)).doubleValue() / 1_000_000.0;
            } else if (millisMethod != null) {
                ms = ((Number) millisMethod.invoke(server)).doubleValue();
            } else {
                return false;
            }
            overloaded = ms > Config.overloadMspt();
        } catch (Throwable t) {
            overloaded = false;
        }
        return overloaded;
    }
}
