package com.cataclysm.realism.network;

import com.cataclysm.realism.CataclysmMod;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * Typed client-server network payloads syncing:
 * 1. TelemetryPayload: live wind, pressure, temp, CAPE, SRH, feels-like, pressure trend, disaster status
 * 2. CameraShakePayload: real directional P-wave/S-wave trauma impulse
 *
 * Fabric API 0.169+ / Minecraft 26.x uses clientboundPlay() instead of playS2C().
 */
public final class NetworkPayloads {
    private NetworkPayloads() {}

    public record TelemetryPayload(
            float windX, float windY, float windZ,
            float pressureHpa, float tempC, float feelsLikeC,
            float capeJkg, float srh01M2s2, String pressureTrend,
            String disasterName, String phaseLabel, String scaleLabel,
            float intensityEnvelope, int themeColorArgb
    ) implements CustomPacketPayload {
        public static final Type<TelemetryPayload> TYPE =
                new Type<>(Identifier.fromNamespaceAndPath(CataclysmMod.MOD_ID, "telemetry"));

        public static final StreamCodec<RegistryFriendlyByteBuf, TelemetryPayload> CODEC = StreamCodec.of(
                (buf, p) -> {
                    buf.writeFloat(p.windX);
                    buf.writeFloat(p.windY);
                    buf.writeFloat(p.windZ);
                    buf.writeFloat(p.pressureHpa);
                    buf.writeFloat(p.tempC);
                    buf.writeFloat(p.feelsLikeC);
                    buf.writeFloat(p.capeJkg);
                    buf.writeFloat(p.srh01M2s2);
                    buf.writeUtf(p.pressureTrend);
                    buf.writeUtf(p.disasterName);
                    buf.writeUtf(p.phaseLabel);
                    buf.writeUtf(p.scaleLabel);
                    buf.writeFloat(p.intensityEnvelope);
                    buf.writeInt(p.themeColorArgb);
                },
                buf -> new TelemetryPayload(
                        buf.readFloat(), buf.readFloat(), buf.readFloat(),
                        buf.readFloat(), buf.readFloat(), buf.readFloat(),
                        buf.readFloat(), buf.readFloat(), buf.readUtf(),
                        buf.readUtf(), buf.readUtf(), buf.readUtf(),
                        buf.readFloat(), buf.readInt()
                )
        );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record CameraShakePayload(float trauma, float horizontalBias) implements CustomPacketPayload {
        public static final Type<CameraShakePayload> TYPE =
                new Type<>(Identifier.fromNamespaceAndPath(CataclysmMod.MOD_ID, "camera_shake"));

        public static final StreamCodec<RegistryFriendlyByteBuf, CameraShakePayload> CODEC = StreamCodec.of(
                (buf, p) -> {
                    buf.writeFloat(p.trauma);
                    buf.writeFloat(p.horizontalBias);
                },
                buf -> new CameraShakePayload(buf.readFloat(), buf.readFloat())
        );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public static void registerServerPayloads() {
        PayloadTypeRegistry.clientboundPlay().register(TelemetryPayload.TYPE, TelemetryPayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(CameraShakePayload.TYPE, CameraShakePayload.CODEC);
    }
}
