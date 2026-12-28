package com.cataclysm.realism.disaster;

import com.cataclysm.realism.config.CataclysmConfig;
import com.cataclysm.realism.entity.DebrisBlockEntity;
import com.cataclysm.realism.physics.EnhancedFujitaScale;
import com.cataclysm.realism.physics.VortexPhysicsModel;
import com.cataclysm.realism.util.MaterialResistance;
import com.cataclysm.realism.util.SimNoise;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Supercell Tornado / Waterspout using the analytical Burgers-Rott + multi-vortex suction model.
 * Realistic lifecycle: Wall cloud -> Rope touchdown -> Stovepipe/Wedge -> Waterspout -> Rope-out.
 * EF4/EF5 tornadoes perform authentic ground scouring and tree debarking (stripping bark to bare wood).
 */
public final class TornadoDisaster extends DisasterInstance {
    private final EnhancedFujitaScale efScale;
    private double headingRad;
    private boolean overWater = false;

    public TornadoDisaster(int intensity, Vec3 epicenter) {
        super(DisasterType.TORNADO, intensity, epicenter);
        this.efScale = EnhancedFujitaScale.fromIntensity(intensity);
        this.headingRad = Math.random() * Math.PI * 2.0;
    }

    public String getMorphologyStage() {
        DisasterPhase p = getPhase();
        if (p == DisasterPhase.PRECURSOR) return "Rotating Wall Cloud";
        if (p == DisasterPhase.AFTERMATH) return "Rope-Out Dissipation";
        if (overWater) return "Waterspout";
        if (intensity >= 4) return "Multi-Vortex Wedge";
        if (intensity == 3) return "Stovepipe Funnel";
        return "Cone Funnel";
    }

    @Override
    protected void onTick(ServerLevel level, DisasterDirector director, DisasterPhase phase, double envelope) {
        RandomSource rand = level.getRandom();
        double pathSpeed = (0.20 + 0.04 * intensity) * (phase == DisasterPhase.PRECURSOR ? 0.5 : 1.0);
        headingRad += SimNoise.fbm2D(ageTicks * 0.008, 3.1, 2, 701L) * 0.045;
        double nx = epicenter.x + Math.cos(headingRad) * pathSpeed;
        double nz = epicenter.z + Math.sin(headingRad) * pathSpeed;
        int surfaceY = level.getHeight(Heightmap.Types.WORLD_SURFACE, (int) Math.floor(nx), (int) Math.floor(nz));
        epicenter = new Vec3(nx, surfaceY, nz);

        BlockPos surfPos = new BlockPos((int) Math.floor(nx), Math.max(level.getMinY() + 1, surfaceY - 1), (int) Math.floor(nz));
        overWater = level.isLoaded(surfPos) && !level.getFluidState(surfPos).isEmpty();

        double funnelHeight = 86.0 + intensity * 14.0;
        VortexPhysicsModel vortex = new VortexPhysicsModel(
                epicenter.x, epicenter.y, epicenter.z,
                funnelHeight, efScale, envelope, ageTicks, overWater
        );
        director.getWindEngine().registerVortex(vortex);

        // Condensation sheath + turbulent debris collar + rear-flank downdraft curtain
        int rings = 12;
        for (int i = 0; i < rings; i++) {
            double hFrac = i / (double) (rings - 1);
            double h = hFrac * funnelHeight * (phase == DisasterPhase.PRECURSOR ? 0.60 : 1.0);
            double r = efScale.coreRadiusBlocks * (0.40 + 0.90 * hFrac * hFrac) * Math.max(0.28, envelope);
            if (phase == DisasterPhase.AFTERMATH) r *= 0.45; // Thinning rope-out
            double ang = ageTicks * 0.38 + i * 1.15;
            double px = epicenter.x + Math.cos(ang) * r;
            double pz = epicenter.z + Math.sin(ang) * r;
            level.sendParticles(
                    overWater ? ParticleTypes.SPLASH : (i < 3 ? ParticleTypes.CAMPFIRE_COSY_SMOKE : ParticleTypes.CLOUD),
                    px, epicenter.y + h, pz, 2, 0.85, 0.6, 0.85, 0.04
            );
        }

        // Physical ground scouring, tree debarking, and block lofting
        if (phase != DisasterPhase.PRECURSOR && CataclysmConfig.get().enableBlockDestruction && (ageTicks % 2 == 0)) {
            int rips = 3 + intensity * 2;
            double coreR = efScale.coreRadiusBlocks * Math.max(0.45, envelope);
            for (int r = 0; r < rips; r++) {
                double ang = rand.nextDouble() * Math.PI * 2.0;
                double dist = rand.nextDouble() * coreR * 1.2;
                int bx = (int) Math.floor(epicenter.x + Math.cos(ang) * dist);
                int bz = (int) Math.floor(epicenter.z + Math.sin(ang) * dist);
                int by = level.getHeight(Heightmap.Types.WORLD_SURFACE, bx, bz) - 1;
                BlockPos target = new BlockPos(bx, by, bz);
                if (!level.isLoaded(target)) continue;

                BlockState state = level.getBlockState(target);
                if (state.isAir() || !state.getFluidState().isEmpty()) continue;

                MaterialResistance.Props props = MaterialResistance.classify(state);
                if (props.indestructible()) continue;

                Vec3 localWind = vortex.sampleVelocityMs(bx + 0.5, by + 0.5, bz + 0.5);
                if (localWind.length() >= props.windLiftThresholdMs()) {
                    // Authentic EF4/EF5 tree debarking
                    if (intensity >= 4 && state.is(Blocks.OAK_LOG)) {
                        level.setBlock(target, Blocks.STRIPPED_OAK_LOG.defaultBlockState(), 3);
                    } else if (state.is(Blocks.GRASS_BLOCK) && intensity >= 3) {
                        level.setBlock(target, Blocks.COARSE_DIRT.defaultBlockState(), 3);
                    } else {
                        level.setBlock(target, Blocks.AIR.defaultBlockState(), 3);
                        DebrisBlockEntity debris = DebrisBlockEntity.create(
                                level, bx + 0.5, by + 0.7, bz + 0.5,
                                state, localWind.scale(0.024).add(0, 0.36, 0)
                        );
                        level.addFreshEntity(debris);
                        director.getStructuralEngine().enqueueNeighbors(target);
                    }
                }
            }
        }

        // Pull and loft nearby entities
        double inflR = efScale.outerInfluenceBlocks;
        AABB box = new AABB(epicenter.x - inflR, epicenter.y - 10, epicenter.z - inflR,
                            epicenter.x + inflR, epicenter.y + funnelHeight, epicenter.z + inflR);
        List<Entity> entities = level.getEntities((Entity) null, box);
        for (Entity e : entities) {
            Vec3 v = vortex.sampleVelocityMs(e.getX(), e.getY(), e.getZ());
            if (v.lengthSqr() > 1.0) {
                e.setDeltaMovement(e.getDeltaMovement().add(v.scale(0.0029)));
                e.hurtMarked = true;
            }
        }

        if (ageTicks % 28 == 0) {
            level.playSound(null, epicenter.x, epicenter.y + 8, epicenter.z,
                    SoundEvents.ENDER_DRAGON_FLAP, SoundSource.WEATHER,
                    (float) (2.5 * envelope + 0.6), 0.34f);
        }
    }

    public EnhancedFujitaScale getEfScale() { return efScale; }
    public boolean isOverWater() { return overWater; }
}
