package com.euphony.better_client.mixin;

import com.euphony.better_client.service.AmbientEffectVisibility;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
    @Shadow
    @Final
    private static EntityDataAccessor<List<ParticleOptions>> DATA_EFFECT_PARTICLES;

    @Shadow
    @Final
    private static EntityDataAccessor<Boolean> DATA_EFFECT_AMBIENCE_ID;

    @WrapOperation(
            method = "tickEffects",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/network/syncher/SynchedEntityData;get(Lnet/minecraft/network/syncher/EntityDataAccessor;)Ljava/lang/Object;"))
    private Object better_client$filterAmbientEffectParticles(
            SynchedEntityData entityData,
            EntityDataAccessor<?> accessor,
            Operation<Object> original) {
        Object value = original.call(entityData, accessor);
        if (accessor != DATA_EFFECT_PARTICLES || !(value instanceof List<?>)) {
            return value;
        }

        @SuppressWarnings("unchecked")
        List<ParticleOptions> particles = (List<ParticleOptions>) value;
        if (particles.isEmpty() || !AmbientEffectVisibility.shouldHideParticles()) {
            return value;
        }

        LivingEntity self = (LivingEntity) (Object) this;
        if (!self.level().isClientSide() || self != Minecraft.getInstance().player) {
            return value;
        }

        boolean allSyncedAmbient = Boolean.TRUE.equals(entityData.get(DATA_EFFECT_AMBIENCE_ID));
        return AmbientEffectVisibility.filterParticles(
                particles,
                allSyncedAmbient,
                self.getActiveEffects(),
                MobEffectInstance::isVisible,
                MobEffectInstance::isAmbient,
                MobEffectInstance::getParticleOptions);
    }
}
