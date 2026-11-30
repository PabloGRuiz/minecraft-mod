package com.pablo.tenseicraft.entities;

import com.pablo.tenseicraft.data.ModAttachments;
import com.pablo.tenseicraft.data.ThreatLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import org.jetbrains.annotations.Nullable;

/**
 * Voidborn Leech (Sanguijuela del Vacío - Voidborn Inicial de Entrenamiento):
 * - Mucho menos agresivo y más débil que el resto de Voidborns (Rango E).
 * - Solo ataca si lo provocan o si un jugador se acerca demasiado a su territorio (~6 bloques).
 * - Pequeña mordida con leve drenaje de vida (1.5 HP) y animación de fauces al atacar.
 */
public class VoidbornLeechEntity extends Monster {

    private static final EntityDataAccessor<Integer> DATA_BITE_TICKS =
            SynchedEntityData.defineId(VoidbornLeechEntity.class, EntityDataSerializers.INT);

    public VoidbornLeechEntity(EntityType<? extends Monster> entityType, Level level) {
        super(entityType, level);
        this.xpReward = 18;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_BITE_TICKS, 0);
    }

    public int getBiteTicks() {
        return this.entityData.get(DATA_BITE_TICKS);
    }

    public void setBiteTicks(int ticks) {
        this.entityData.set(DATA_BITE_TICKS, ticks);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 28.0D) // 14 corazones: ideal como Voidborn inicial
                .add(Attributes.MOVEMENT_SPEED, 0.24D)
                .add(Attributes.ATTACK_DAMAGE, 4.0D)
                .add(Attributes.ARMOR, 2.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.05D)
                .add(Attributes.FOLLOW_RANGE, 14.0D);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.05D, false));
        this.goalSelector.addGoal(3, new WaterAvoidingRandomStrollGoal(this, 0.85D));
        this.goalSelector.addGoal(4, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(5, new RandomLookAroundGoal(this));

        // Menos agresivo: responde si lo golpean o si un jugador invade muy cerca (~6 bloques)
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(
                this,
                Player.class,
                10,
                true,
                false,
                target -> target != null && this.distanceToSqr(target) <= 36.0D
        ));
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType, @Nullable SpawnGroupData spawnGroupData) {
        SpawnGroupData data = super.finalizeSpawn(level, difficulty, spawnType, spawnGroupData);
        updateNameAndThreatTitle();
        return data;
    }

    public void updateNameAndThreatTitle() {
        ThreatLevel threat = ThreatLevel.E;
        this.setData(ModAttachments.MOB_RANK, threat.getRankIndex());

        MutableComponent name = Component.empty()
                .append(threat.getBadge())
                .append(" §5Voidborn Leech");
        this.setCustomName(name);
        this.setCustomNameVisible(true);
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide()) {
            int bite = getBiteTicks();
            if (bite > 0) {
                setBiteTicks(bite - 1);
            }
            // Partículas sutiles del Vacío de vez en cuando
            if (this.tickCount % 24 == 0 && this.level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.PORTAL, this.getX(), this.getY() + 0.25, this.getZ(), 1, 0.25, 0.1, 0.25, 0.02);
            }
        }
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit) {
            setBiteTicks(10);
            // Pequeño drenaje de vida temático de sanguijuela (1.5 HP)
            this.heal(1.5F);
            if (this.level() instanceof ServerLevel sl) {
                sl.playSound(null, this.getX(), this.getY(), this.getZ(),
                        SoundEvents.SILVERFISH_HURT, SoundSource.HOSTILE, 0.7F, 0.75F);
                sl.sendParticles(ParticleTypes.WITCH, target.getX(), target.getY() + 0.5, target.getZ(), 4, 0.2, 0.2, 0.2, 0.03);
            }
        }
        return hit;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.SILVERFISH_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.SILVERFISH_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.SILVERFISH_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return 0.65F + (this.random.nextFloat() - 0.5F) * 0.15F;
    }
}
