package com.example.rfts.mixin;

import java.util.List;

import com.example.rfts.Config;
import com.example.rfts.Load;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * ทำให้ recruit ค้นหาเป้าได้เร็วขึ้น โดยยังเบาและปลอดภัยต่อเซิร์ฟเวอร์
 *
 * วิธีทำงานเดิมของ Recruits: AbstractRecruitEntity.tick() เรียก searchForTargets() เมื่อ
 *   (tickCount + tickPhase) % getTargetSearchInterval() == 0   (tickPhase = entityId % 60 กระจายคิวอยู่แล้ว)
 *   getTargetSearchInterval() = 60 ถ้ามีเป้า / 20 ถ้าไม่มีเป้า
 *   searchForTargets() ค้นเอนทิตีในกล่อง inflate(40) (TargetingConditions ... .ignoreLineOfSight() คือ "ไม่เช็กสายตา")
 *   เรียงตามระยะ แล้ว "สุ่ม" เลือกจาก 10 ตัวที่ใกล้ที่สุด
 *   ทุก 10 tick tick() จะเช็กสายตา ถ้าเป้าที่ได้มองไม่เห็น -> ล้างเป้าทิ้ง
 * สาเหตุอาการค้างนาน: สุ่มได้ศัตรูที่มองไม่เห็น (หลังกำแพง/ใต้ดิน/ไกล) -> ถูกล้างเป้า -> รอสแกนใหม่ -> สุ่มอีก
 *   ซอมบี้ที่อยู่ตรงหน้าจึงถูกเลือกด้วยความน่าจะเป็นแค่ 1 ใน N ต่อรอบ เฉลี่ยหลายวินาที
 *
 * สิ่งที่แก้:
 *  0) การเลือกเป้า: เลือก "ตัวที่ใกล้ที่สุดที่มองเห็น" แทนการสุ่ม (ปิดได้ใน config)
 *  1) interval: ไม่มีเป้า = idleScanIntervalTicks (10), มีเป้า = engagedScanIntervalTicks (20)
 *     แต่ถ้าเซิร์ฟเวอร์หน่วง (เวลาต่อ tick เกิน overloadMspt) ใช้ค่าเดิมของ Recruits ทันที
 *  2) งบสแกนรวมต่อ tick (maxScansPerTick): ถ้าเต็ม ไม่ข้ามรอบ แต่เลื่อนไปสแกน tick ถัดไป
 *  ไม่แตะวิธีเลือกเป้า รัศมี หรือเงื่อนไขการโจมตีใด ๆ
 */
@Mixin(targets = "com.talhanation.recruits.entities.AbstractRecruitEntity", remap = false)
public abstract class RecruitTargetSearchMixin {

    @Unique
    private boolean rfts$retry;

    @Shadow
    public abstract void searchForTargets();

    @Inject(method = "getTargetSearchInterval", at = @At("HEAD"), cancellable = true, remap = false)
    private void rfts$interval(CallbackInfoReturnable<Integer> cir) {
        Mob mob = (Mob) (Object) this;
        if (Load.overloaded(mob.level())) return; // เซิร์ฟเวอร์หน่วง: ใช้ค่าเดิมของ Recruits
        LivingEntity target = mob.getTarget();
        boolean engaged = target != null && target.isAlive() && !target.isRemoved();
        cir.setReturnValue(engaged ? Config.engaged() : Config.idle());
    }

    /**
     * searchForTargetsSync เรียงรายชื่อศัตรูตามระยะแล้วเรียก list.get(random.nextInt(min(10, size)))
     * เปลี่ยนเป็น: ไล่จากตัวที่ใกล้ที่สุด เลือกตัวแรกที่มองเห็น ถ้าไม่มีใครมองเห็นเลย คืนตัวที่ใกล้ที่สุด (เหมือนเดิม)
     */
    @Redirect(method = "searchForTargetsSync",
            at = @At(value = "INVOKE", target = "Ljava/util/List;get(I)Ljava/lang/Object;", remap = false),
            remap = false)
    private Object rfts$pickNearestVisible(List<?> list, int originalIndex) {
        if (!Config.pickNearestVisible()) return list.get(originalIndex);
        Mob mob = (Mob) (Object) this;
        int n = Math.min(list.size(), Config.candidatePool());
        for (int i = 0; i < n; i++) {
            Object o = list.get(i);
            if (o instanceof Entity e && mob.getSensing().hasLineOfSight(e)) return o;
        }
        return list.get(0);
    }

    @Inject(method = "searchForTargets", at = @At("HEAD"), cancellable = true, remap = false)
    private void rfts$budget(CallbackInfo ci) {
        Mob mob = (Mob) (Object) this;
        if (mob.level().isClientSide()) return;
        if (!Load.takeScan(mob.level().getGameTime())) {
            rfts$retry = true; // tick นี้เต็มแล้ว ลองใหม่ tick ถัดไป
            ci.cancel();
        }
    }

    @Inject(method = "tick", at = @At("RETURN"), remap = false)
    private void rfts$retryScan(CallbackInfo ci) {
        if (!rfts$retry) return;
        rfts$retry = false;
        Mob mob = (Mob) (Object) this;
        if (mob.isAlive() && !mob.level().isClientSide()) {
            searchForTargets(); // ผ่านงบอีกครั้ง ถ้าเต็มอีกจะตั้งธงเลื่อนต่อ
        }
    }
}
