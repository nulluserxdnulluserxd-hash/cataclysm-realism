package com.cataclysm.realism.client.mixin;

import com.cataclysm.realism.client.hud.ClientTelemetryState;
import com.cataclysm.realism.config.CataclysmConfig;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Applies real quadratic exponential-decay directional camera trauma shake
 * separating vertical P-wave jolt and horizontal S-wave shear oscillation.
 */
@Mixin(Camera.class)
public abstract class CameraShakeMixin {
    @Shadow public abstract float getYRot();
    @Shadow public abstract float getXRot();
    @Shadow protected abstract void setRotation(float yRot, float xRot);

    @Inject(method = "setup", at = @At("RETURN"))
    private void cataclysm$applyTraumaShake(CallbackInfo ci) {
        float trauma = ClientTelemetryState.cameraTrauma;
        if (trauma <= 0.005f) return;
        float shake = trauma * trauma * CataclysmConfig.get().cameraShakeScale;
        float bias = ClientTelemetryState.horizontalShakeBias;
        double t = System.nanoTime() * 1.0e-7;

        float yawOffset = (float) (Math.sin(t * 1.9) * 0.7 + Math.sin(t * 4.3) * 0.3) * shake * 2.6f * bias;
        float pitchOffset = (float) (Math.cos(t * 2.5) * 0.65 + Math.cos(t * 5.1) * 0.35) * shake * 1.8f;

        this.setRotation(this.getYRot() + yawOffset, this.getXRot() + pitchOffset);
        ClientTelemetryState.decayTrauma();
    }
}
