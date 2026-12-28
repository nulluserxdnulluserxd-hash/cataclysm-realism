package com.cataclysm.realism.command;

import com.cataclysm.realism.CataclysmMod;
import com.cataclysm.realism.config.CataclysmConfig;
import com.cataclysm.realism.disaster.DisasterDirector;
import com.cataclysm.realism.disaster.DisasterInstance;
import com.cataclysm.realism.disaster.DisasterType;
import com.cataclysm.realism.physics.MeteorologyEngine;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Optional;

/**
 * Brigadier command suite:
 *   /cataclysm start <type> [intensity 1-5]
 *   /cataclysm random [intensity 1-5]
 *   /cataclysm stop
 *   /cataclysm status
 *   /cataclysm forecast
 *   /cataclysm preset <LOW|MEDIUM|HIGH|ULTRA>
 *   /cataclysm autocycle <true|false>
 */
public final class DisasterCommands {
    private DisasterCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("cataclysm")
                .then(Commands.literal("start")
                        .then(Commands.argument("type", StringArgumentType.word())
                                .suggests((ctx, builder) -> {
                                    for (DisasterType t : DisasterType.values()) builder.suggest(t.id);
                                    return builder.buildFuture();
                                })
                                .executes(ctx -> start(ctx.getSource(), StringArgumentType.getString(ctx, "type"), 3))
                                .then(Commands.argument("intensity", IntegerArgumentType.integer(1, 5))
                                        .executes(ctx -> start(ctx.getSource(),
                                                StringArgumentType.getString(ctx, "type"),
                                                IntegerArgumentType.getInteger(ctx, "intensity"))))))
                .then(Commands.literal("random")
                        .executes(ctx -> startRandom(ctx.getSource(), 3))
                        .then(Commands.argument("intensity", IntegerArgumentType.integer(1, 5))
                                .executes(ctx -> startRandom(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "intensity")))))
                .then(Commands.literal("stop")
                        .executes(ctx -> {
                            int n = CataclysmMod.getDirector().stopAll();
                            ctx.getSource().sendSuccess(() -> Component.literal("Stopped " + n + " active disaster(s)."), true);
                            return n;
                        }))
                .then(Commands.literal("status")
                        .executes(ctx -> status(ctx.getSource())))
                .then(Commands.literal("forecast")
                        .executes(ctx -> forecast(ctx.getSource())))
                .then(Commands.literal("preset")
                        .then(Commands.argument("tier", StringArgumentType.word())
                                .suggests((ctx, builder) -> {
                                    builder.suggest("LOW").suggest("MEDIUM").suggest("HIGH").suggest("ULTRA");
                                    return builder.buildFuture();
                                })
                                .executes(ctx -> {
                                    String tier = StringArgumentType.getString(ctx, "tier").toUpperCase();
                                    CataclysmConfig.get().applyPreset(tier);
                                    ctx.getSource().sendSuccess(() -> Component.literal("Cataclysm quality preset set to " + tier), true);
                                    return 1;
                                })))
                .then(Commands.literal("autocycle")
                        .then(Commands.argument("enabled", BoolArgumentType.bool())
                                .executes(ctx -> {
                                    boolean en = BoolArgumentType.getBool(ctx, "enabled");
                                    CataclysmConfig.get().autoCycleDisasters = en;
                                    CataclysmConfig.save();
                                    ctx.getSource().sendSuccess(() -> Component.literal("Auto-cycle disasters: " + (en ? "ON" : "OFF")), true);
                                    return 1;
                                })))
        );
    }

    private static int start(CommandSourceStack src, String typeId, int intensity) {
        Optional<DisasterType> opt = DisasterType.byId(typeId);
        if (opt.isEmpty()) {
            src.sendFailure(Component.literal("Unknown disaster type: " + typeId));
            return 0;
        }
        ServerLevel level = src.getLevel();
        Vec3 pos = src.getPosition();
        DisasterInstance inst = CataclysmMod.getDirector().startDisaster(level, opt.get(), intensity, pos);
        src.sendSuccess(() -> Component.literal("Triggered " + opt.get().displayName + " (" + inst.getScaleLabel() + ")"), true);
        return 1;
    }

    private static int startRandom(CommandSourceStack src, int intensity) {
        DisasterType[] all = DisasterType.values();
        DisasterType pick = all[src.getLevel().getRandom().nextInt(all.length)];
        return start(src, pick.id, intensity);
    }

    private static int status(CommandSourceStack src) {
        DisasterDirector dir = CataclysmMod.getDirector();
        List<DisasterInstance> list = dir.getActiveDisasters();
        double p = dir.getWindEngine().getAmbientPressureHpa();
        double t = dir.getWindEngine().getAmbientTempC();
        double w = dir.getWindEngine().getBaseWindMs().length();
        src.sendSuccess(() -> Component.literal(String.format(
                "Atmosphere: %.1f hPa | %.1f C | Wind %.1f m/s | Active Disasters: %d | Pending Structural: %d | Active Flood: %d | Active Fire: %d",
                p, t, w, list.size(),
                dir.getStructuralEngine().getPendingCount(),
                dir.getWaterEngine().getPendingCount(),
                dir.getFireEngine().getActiveCount()
        )), false);
        for (DisasterInstance d : list) {
            src.sendSuccess(() -> Component.literal(String.format(
                    " - %s [%s] Phase: %s (%.0f%%)",
                    d.getType().displayName, d.getScaleLabel(), d.getPhase().label, d.getProgress() * 100f
            )), false);
        }
        return 1;
    }

    private static int forecast(CommandSourceStack src) {
        DisasterDirector dir = CataclysmMod.getDirector();
        double p = dir.getWindEngine().getAmbientPressureHpa();
        double t = dir.getWindEngine().getAmbientTempC();
        double rh = dir.getWindEngine().getAmbientHumidity();
        double w = dir.getWindEngine().getBaseWindMs().length();
        boolean storm = !dir.getActiveDisasters().isEmpty();
        MeteorologyEngine.SoundingMetrics m = dir.getMeteorologyEngine().compute(t, rh, p, w, Math.max(2.0, w * 0.65), storm);
        src.sendSuccess(() -> Component.literal(String.format(
                "Atmospheric Sounding: CAPE %.0f J/kg | CIN %.0f J/kg | SRH(0-1km) %.0f m2/s2 | STP %.2f | LCL %.0f m | DewPt %.1f C | Feels %.1f C | Pressure: %s",
                m.capeJkg(), m.cinJkg(), m.srh01M2s2(), m.stpIndex(), m.lclMeters(), m.dewPointC(), m.feelsLikeC(), m.pressureTrend()
        )), false);
        return 1;
    }
}
