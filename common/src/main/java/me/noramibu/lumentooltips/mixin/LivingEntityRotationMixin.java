package me.noramibu.lumentooltips.mixin;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class LivingEntityRotationMixin {
    @Unique
    private static final float MAX_ROTATION = 1_048_576.0F;

    @Unique
    private static final double MAX_ROTATION_DELTA = 3_600.0;

    @Inject(
            method = "tick",
            at =
                    @At(
                            value = "INVOKE_STRING",
                            target = "Lnet/minecraft/util/profiling/ProfilerFiller;push(Ljava/lang/String;)V",
                            args = "ldc=rangeChecks",
                            shift = At.Shift.AFTER))
    private void lumenTooltips$guardRotation(CallbackInfo callback) {
        LivingEntity entity = (LivingEntity) (Object) this;
        float yaw = entity.getYRot();
        float pitch = entity.getXRot();
        float body = entity.yBodyRot;
        float head = entity.yHeadRot;
        entity.yRotO = lumenTooltips$previousRotation(yaw, entity.yRotO);
        entity.xRotO = lumenTooltips$previousRotation(pitch, entity.xRotO);
        entity.yBodyRotO = lumenTooltips$previousRotation(body, entity.yBodyRotO);
        entity.yHeadRotO = lumenTooltips$previousRotation(head, entity.yHeadRotO);

        float safeYaw = lumenTooltips$normalizeRotation(yaw);
        float safePitch = lumenTooltips$normalizeRotation(pitch);
        if (safeYaw != yaw) {
            entity.setYRot(safeYaw);
        }
        if (safePitch != pitch) {
            entity.setXRot(safePitch);
        }
        entity.yBodyRot = lumenTooltips$normalizeRotation(body);
        entity.yHeadRot = lumenTooltips$normalizeRotation(head);
    }

    @Unique
    private static float lumenTooltips$previousRotation(float current, float previous) {
        float normalized = lumenTooltips$normalizeRotation(current);
        double delta = (double) current - previous;
        // Preserve vanilla interpolation for up to ten turns per tick.
        if (!Double.isFinite(delta) || Math.abs(delta) > MAX_ROTATION_DELTA) {
            return normalized;
        }
        return current == normalized ? previous : (float) (normalized - delta);
    }

    @Unique
    private static float lumenTooltips$normalizeRotation(float rotation) {
        if (!Float.isFinite(rotation)) {
            return 0.0F;
        }
        return Math.abs(rotation) > MAX_ROTATION ? Mth.wrapDegrees(rotation) : rotation;
    }
}
