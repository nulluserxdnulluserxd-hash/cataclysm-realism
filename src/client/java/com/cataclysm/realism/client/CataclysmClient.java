package com.cataclysm.realism.client;

import com.cataclysm.realism.CataclysmMod;
import com.cataclysm.realism.client.hud.ClientTelemetryState;
import com.cataclysm.realism.client.hud.MeteorologicalHud;
import com.cataclysm.realism.client.shader.AtmosphericSkyController;
import com.cataclysm.realism.network.NetworkPayloads;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.resources.Identifier;

/**
 * Client entrypoint (Minecraft 26.4 / Fabric API 0.169.x):
 * Uses HudElementRegistry (modern replacement for deprecated HudRenderCallback),
 * receives live atmospheric telemetry & directional camera shake payloads,
 * and updates dynamic sky/fog grading.
 */
public final class CataclysmClient implements ClientModInitializer {
    private static final Identifier HUD_ID =
            Identifier.fromNamespaceAndPath(CataclysmMod.MOD_ID, "doppler_hud");

    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(NetworkPayloads.TelemetryPayload.TYPE, (payload, context) ->
                context.client().execute(() -> {
                    ClientTelemetryState.windX = payload.windX();
                    ClientTelemetryState.windY = payload.windY();
                    ClientTelemetryState.windZ = payload.windZ();
                    ClientTelemetryState.pressureHpa = payload.pressureHpa();
                    ClientTelemetryState.tempC = payload.tempC();
                    ClientTelemetryState.feelsLikeC = payload.feelsLikeC();
                    ClientTelemetryState.capeJkg = payload.capeJkg();
                    ClientTelemetryState.srh01M2s2 = payload.srh01M2s2();
                    ClientTelemetryState.pressureTrend = payload.pressureTrend();
                    ClientTelemetryState.disasterName = payload.disasterName();
                    ClientTelemetryState.phaseLabel = payload.phaseLabel();
                    ClientTelemetryState.scaleLabel = payload.scaleLabel();
                    ClientTelemetryState.intensityEnvelope = payload.intensityEnvelope();
                    ClientTelemetryState.themeColorArgb = payload.themeColorArgb();
                }));

        ClientPlayNetworking.registerGlobalReceiver(NetworkPayloads.CameraShakePayload.TYPE, (payload, context) ->
                context.client().execute(() ->
                        ClientTelemetryState.addTrauma(payload.trauma(), payload.horizontalBias())));

        HudElementRegistry.addLast(HUD_ID, (guiGraphics, tickCounter) -> {
            AtmosphericSkyController.update();
            MeteorologicalHud.render(guiGraphics);
        });
    }
}
