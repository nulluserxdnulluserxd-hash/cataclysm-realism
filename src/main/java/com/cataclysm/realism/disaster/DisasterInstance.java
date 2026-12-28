package com.cataclysm.realism.disaster;

import com.cataclysm.realism.config.CataclysmConfig;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

/**
 * Base class for every multi-stage natural disaster.
 * Implements the unified state machine:
 *   CALM -> PRECURSOR -> ACTIVE_PEAK -> AFTERMATH -> done
 */
public abstract class DisasterInstance {
    protected final DisasterType type;
    protected final int intensity; // 1..5
    protected Vec3 epicenter;
    protected long ageTicks = 0;

    protected final long precursorEndTick;
    protected final long peakEndTick;
    protected final long totalTicks;
    protected boolean finished = false;

    protected DisasterInstance(DisasterType type, int intensity, Vec3 epicenter) {
        this.type = type;
        this.intensity = Math.max(1, Math.min(5, intensity));
        this.epicenter = epicenter;
        CataclysmConfig cfg = CataclysmConfig.get();
        this.precursorEndTick = Math.max(100L, cfg.defaultPrecursorSeconds * 20L);
        this.peakEndTick = this.precursorEndTick + Math.max(200L, cfg.defaultPeakSeconds * 20L);
        this.totalTicks = this.peakEndTick + Math.max(100L, cfg.defaultAftermathSeconds * 20L);
    }

    public DisasterPhase getPhase() {
        if (ageTicks < precursorEndTick) return DisasterPhase.PRECURSOR;
        if (ageTicks < peakEndTick) return DisasterPhase.ACTIVE_PEAK;
        return DisasterPhase.AFTERMATH;
    }

    /** Normalized 0..1 envelope peaking smoothly during ACTIVE_PEAK and decaying during AFTERMATH. */
    public double getEnvelope() {
        if (ageTicks < precursorEndTick) {
            return (ageTicks / (double) precursorEndTick) * 0.35;
        }
        if (ageTicks < peakEndTick) {
            double p = (ageTicks - precursorEndTick) / (double) (peakEndTick - precursorEndTick);
            return 0.35 + 0.65 * Math.sin(Math.min(1.0, p) * Math.PI * 0.5 + 0.0);
        }
        double a = (ageTicks - peakEndTick) / (double) (totalTicks - peakEndTick);
        return Math.max(0.0, 1.0 - a);
    }

    public final void tick(ServerLevel level, DisasterDirector director) {
        if (finished) return;
        ageTicks++;
        onTick(level, director, getPhase(), getEnvelope());
        if (ageTicks >= totalTicks) {
            onFinish(level, director);
            finished = true;
        }
    }

    protected abstract void onTick(ServerLevel level, DisasterDirector director, DisasterPhase phase, double envelope);

    protected void onFinish(ServerLevel level, DisasterDirector director) {}

    public boolean isFinished() { return finished; }
    public DisasterType getType() { return type; }
    public int getIntensity() { return intensity; }
    public Vec3 getEpicenter() { return epicenter; }
    public long getAgeTicks() { return ageTicks; }
    public float getProgress() { return Math.min(1.0f, ageTicks / (float) totalTicks); }
    public String getScaleLabel() { return type.scalePrefix + intensity; }
}
