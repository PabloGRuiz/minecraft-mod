package com.pablo.tenseicraft.data;

import com.pablo.tenseicraft.mobs.BossScalingHandler;
import com.pablo.tenseicraft.mobs.IrregularMobHandler;
import com.pablo.tenseicraft.mobs.RareMobHandler;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.entity.monster.breeze.Breeze;
import net.minecraft.world.entity.monster.CaveSpider;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Drowned;
import net.minecraft.world.entity.monster.ElderGuardian;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.monster.Endermite;
import net.minecraft.world.entity.monster.Evoker;
import net.minecraft.world.entity.monster.Ghast;
import net.minecraft.world.entity.monster.Guardian;
import net.minecraft.world.entity.monster.Illusioner;
import net.minecraft.world.entity.monster.MagmaCube;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.entity.monster.Pillager;
import net.minecraft.world.entity.monster.Ravager;
import net.minecraft.world.entity.monster.Shulker;
import net.minecraft.world.entity.monster.Silverfish;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.entity.monster.Stray;
import net.minecraft.world.entity.monster.Vex;
import net.minecraft.world.entity.monster.Vindicator;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.entity.monster.WitherSkeleton;
import net.minecraft.world.entity.monster.Zoglin;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.monster.hoglin.Hoglin;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.entity.monster.piglin.PiglinBrute;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.player.Player;

/**
 * Scale of Threat Levels (Niveles de Amenaza) inspired by Tensura.
 * Clasifica monstruos y jefes por sus capacidades reales y define las
 * estadísticas
 * objetivo por rango (HP, Daño, Armadura, Dureza, Resistencia al empuje y
 * Velocidad).
 */
public enum ThreatLevel {
    F("F", "Rango F", ChatFormatting.GRAY, false,
            0.0, 0.0, 16.0, 3.0, 0.0, 0.0, 0.0, 0.0, 0xBFBFBF),
    E("E", "Rango E", ChatFormatting.GREEN, false,
            24.0, 4.5, 28.0, 5.5, 2.0, 0.0, 0.05, 0.03, 0x40E659),
    D("D", "Rango D", ChatFormatting.AQUA, false,
            38.0, 7.0, 46.0, 8.0, 4.0, 0.5, 0.12, 0.06, 0x26D9F2),
    C("C", "Rango C", ChatFormatting.BLUE, false,
            60.0, 10.0, 72.0, 11.5, 6.0, 1.0, 0.22, 0.10, 0x338CFF),
    B("B", "Rango B", ChatFormatting.DARK_PURPLE, false,
            90.0, 14.0, 110.0, 16.0, 9.0, 2.0, 0.35, 0.13, 0xB326F2),
    A("A", "Rango A", ChatFormatting.LIGHT_PURPLE, false,
            140.0, 19.0, 175.0, 22.0, 12.0, 4.0, 0.48, 0.16, 0xF233D9),
    HAZARD("Hazard", "Hazard / Alerta", ChatFormatting.GOLD, true,
            240.0, 26.0, 290.0, 30.0, 15.0, 6.0, 0.62, 0.19, 0xFFBF0D),
    CALAMITY("Calamity", "Calamity / Calamidad", ChatFormatting.RED, true,
            420.0, 36.0, 520.0, 40.0, 18.0, 8.0, 0.75, 0.22, 0xF22626),
    DISASTER("Disaster", "Disaster / Desastre", ChatFormatting.DARK_RED, true,
            800.0, 48.0, 1050.0, 54.0, 22.0, 10.0, 0.85, 0.24, 0xB30000),
    GRAND_DISASTER("Grand Disaster", "Grand Disaster / Gran Desastre", ChatFormatting.LIGHT_PURPLE, true,
            1600.0, 65.0, 2100.0, 72.0, 26.0, 12.0, 0.92, 0.26, 0xD933FF),
    CATASTROPHE("Catastrophe", "Catastrophe / Catástrofe", ChatFormatting.DARK_AQUA, true,
            3200.0, 85.0, 4000.0, 95.0, 30.0, 15.0, 1.0, 0.28, 0x1AD9E6),
    GENESIS("Genesis", "Genesis / Génesis", ChatFormatting.YELLOW, true,
            6000.0, 120.0, 6500.0, 125.0, 30.0, 18.0, 1.0, 0.30, 0xFFF266);

    private final String id;
    private final String displayName;
    private final ChatFormatting color;
    private final boolean bold;
    private final double minHp;
    private final double minDamage;
    private final double targetHp;
    private final double targetDamage;
    private final double targetArmor;
    private final double targetToughness;
    private final double targetKbResistance;
    private final double targetSpeedBonus;
    private final int auraColorRgb;

    ThreatLevel(
            String id,
            String displayName,
            ChatFormatting color,
            boolean bold,
            double minHp,
            double minDamage,
            double targetHp,
            double targetDamage,
            double targetArmor,
            double targetToughness,
            double targetKbResistance,
            double targetSpeedBonus,
            int auraColorRgb) {
        this.id = id;
        this.displayName = displayName;
        this.color = color;
        this.bold = bold;
        this.minHp = minHp;
        this.minDamage = minDamage;
        this.targetHp = targetHp;
        this.targetDamage = targetDamage;
        this.targetArmor = targetArmor;
        this.targetToughness = targetToughness;
        this.targetKbResistance = targetKbResistance;
        this.targetSpeedBonus = targetSpeedBonus;
        this.auraColorRgb = auraColorRgb;
    }

    public String getId() {
        return id;
    }

    public String getTranslationKey() {
        return "tenseicraft.threat." + name().toLowerCase(java.util.Locale.ROOT);
    }

    public MutableComponent getDisplayNameComponent() {
        return Component.translatable(getTranslationKey());
    }

    public String getDisplayName() {
        return getDisplayNameComponent().getString();
    }

    public ChatFormatting getColor() {
        return color;
    }

    public boolean isBold() {
        return bold;
    }

    public double getMinHp() {
        return minHp;
    }

    public double getMinDamage() {
        return minDamage;
    }

    public double getTargetHp() {
        return targetHp;
    }

    public double getTargetDamage() {
        return targetDamage;
    }

    public double getTargetArmor() {
        return targetArmor;
    }

    public double getTargetToughness() {
        return targetToughness;
    }

    public double getTargetKbResistance() {
        return targetKbResistance;
    }

    public double getTargetSpeedBonus() {
        return targetSpeedBonus;
    }

    public int getAuraColorRgb() {
        return auraColorRgb;
    }

    public ThreatLevel promote(int steps) {
        ThreatLevel[] vals = values();
        int idx = Math.max(0, Math.min(vals.length - 1, this.ordinal() + steps));
        return vals[idx];
    }

    public MutableComponent getBadge() {
        MutableComponent comp = Component.translatable("tenseicraft.threat.badge", getDisplayNameComponent())
                .withStyle(color);
        if (bold) {
            comp = comp.withStyle(ChatFormatting.BOLD);
        }
        return comp;
    }

    public MutableComponent getShortBadge() {
        MutableComponent comp = Component.literal("[" + id + "]").withStyle(color);
        if (bold) {
            comp = comp.withStyle(ChatFormatting.BOLD);
        }
        return comp;
    }

    /**
     * Determina el Rango de Amenaza final de cualquier entidad viva.
     * Prioridad: Rare / Impure / Irregular > máx(rango por capacidades base, rango
     * medido por stats).
     */
    public static ThreatLevel determineThreatLevel(LivingEntity entity) {
        if (entity == null)
            return F;

        if (RareMobHandler.isRare(entity)) {
            return RareMobHandler.getRareThreat(entity);
        }

        if (entity.getPersistentData().contains("ImpureThreatOrdinal")) {
            int ord = entity.getPersistentData().getInt("ImpureThreatOrdinal");
            ThreatLevel[] vals = ThreatLevel.values();
            return vals[Math.max(0, Math.min(vals.length - 1, ord))];
        }

        // Irregular mobs scale between B and A, with HAZARD as absolute maximum
        if (IrregularMobHandler.isIrregular(entity)) {
            double irrHp = entity.getMaxHealth();
            double irrDmg = 0.0;
            AttributeInstance dmgAttr = entity.getAttribute(Attributes.ATTACK_DAMAGE);
            if (dmgAttr != null)
                irrDmg = dmgAttr.getValue();

            if (irrHp >= HAZARD.minHp || irrDmg >= HAZARD.minDamage)
                return HAZARD;
            if (irrHp >= A.minHp || irrDmg >= A.minDamage)
                return A;
            return B;
        }

        ThreatLevel fixedBoss = getFixedLoreThreat(entity);
        if (fixedBoss != null) {
            return fixedBoss;
        }

        ThreatLevel capabilityBase = determineBaseThreatLevel(entity);
        ThreatLevel statMeasured = measureThreatFromStats(entity);
        return statMeasured.ordinal() > capabilityBase.ordinal() ? statMeasured : capabilityBase;
    }

    private static ThreatLevel getFixedLoreThreat(LivingEntity entity) {
        ResourceLocation typeLoc = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType());
        if (typeLoc != null && "cataclysm".equals(typeLoc.getNamespace())) {
            String path = typeLoc.getPath();
            if (BossScalingHandler.isCataclysmBossOrMiniboss(path)) {
                return BossScalingHandler.getCataclysmThreat(path);
            }
        }
        if (typeLoc != null && "irons_spellbooks".equals(typeLoc.getNamespace())) {
            if (BossScalingHandler.isIronsSpellbooksBossPath(typeLoc.getPath())) {
                return A;
            }
        }

        if (entity instanceof EnderDragon)
            return GRAND_DISASTER;
        if (entity instanceof Warden)
            return GRAND_DISASTER;
        if (entity instanceof WitherBoss)
            return DISASTER;
        if (entity instanceof ElderGuardian)
            return CALAMITY;

        if (entity instanceof com.pablo.tenseicraft.entities.WindMasterBossEntity boss) {
            return boss.isEmpowered() ? D : E;
        }
        if (entity instanceof com.pablo.tenseicraft.entities.UndeadAdventurerBossEntity)
            return B;
        if (entity instanceof com.pablo.tenseicraft.entities.CultistBossEntity)
            return HAZARD;
        if (entity instanceof com.pablo.tenseicraft.entities.ReimuBossEntity)
            return CALAMITY;
        if (entity instanceof com.pablo.tenseicraft.entities.TrueHeroLeoEntity)
            return CATASTROPHE;
        if (entity instanceof com.pablo.tenseicraft.entities.ColossalVoidbornEntity colossal) {
            return colossal.isElite() ? DISASTER : CALAMITY;
        }
        if (entity instanceof com.pablo.tenseicraft.entities.VoidbornExecutorEntity)
            return CALAMITY;
        if (entity instanceof com.pablo.tenseicraft.entities.OutlawEntity outlaw) {
            return outlaw.isHazardTier() ? HAZARD : A;
        }
        if (entity instanceof com.pablo.tenseicraft.entities.VoidbornLeechEntity leech) {
            return leech.isRankB() ? B : C;
        }
        if (entity instanceof com.pablo.tenseicraft.entities.VoidbornEntity voidborn) {
            if (voidborn.isExecutor())
                return HAZARD;
            if (voidborn.isRankA())
                return A;
            return B;
        }
        if (entity instanceof com.pablo.tenseicraft.entities.HornlessVoidbornEntity
                || entity instanceof com.pablo.tenseicraft.entities.HornedVoidbornEntity) {
            return B;
        }
        return null;
    }

    /**
     * Clasifica cada criatura por sus capacidades reales de combate (mecánicas,
     * movilidad, peligro táctico).
     * Sirve de base tanto para su rango normal + stats mínimos como para calcular
     * promociones Raras (+2 rangos).
     */
    public static ThreatLevel determineBaseThreatLevel(LivingEntity entity) {
        if (entity == null)
            return F;

        ThreatLevel fixed = getFixedLoreThreat(entity);
        if (fixed != null) {
            return fixed;
        }

        // Bandits de TenseiCraft
        if (entity instanceof com.pablo.tenseicraft.entities.BanditEntity bandit) {
            return bandit.isLeader() ? C : D;
        }

        // Rango B (Asedio / Mini-jefe natural / Ilusionista)
        if (entity instanceof Ravager || entity instanceof Illusioner) {
            return B;
        }

        // Rango C (Bestias pesadas, teletransporte, magia evocadora, brutos)
        if (entity instanceof Hoglin
                || entity instanceof Zoglin
                || entity instanceof EnderMan
                || entity instanceof Evoker
                || entity instanceof PiglinBrute) {
            return C;
        }
        if (entity instanceof MagmaCube magma && magma.getSize() >= 3) {
            return C;
        }

        // Rango D (Explosivos, alquimia/magia, proyectiles pesados, tridente, vuelo con
        // ataque, wither)
        if (entity instanceof Creeper
                || entity instanceof Witch
                || entity instanceof Blaze
                || entity instanceof Breeze
                || entity instanceof Guardian
                || entity instanceof Ghast
                || entity instanceof Shulker
                || entity instanceof WitherSkeleton
                || entity instanceof Vindicator) {
            return D;
        }
        if (entity instanceof Drowned drowned && (drowned.getMainHandItem().is(net.minecraft.world.item.Items.TRIDENT)
                || drowned.getOffhandItem().is(net.minecraft.world.item.Items.TRIDENT))) {
            return D;
        }

        // Rango F (Enjambres pequeños, Vex, Slimes pequeños/medianos, animales pasivos)
        if (entity instanceof Silverfish || entity instanceof Endermite || entity instanceof Vex) {
            return F;
        }
        if (entity instanceof Slime slime && !(entity instanceof MagmaCube) && slime.getSize() <= 2) {
            return F;
        }

        // Rango E (Hostiles comunes: Zombie, Skeleton, Spider, CaveSpider, Phantom,
        // Pillager, Piglin, Bogged, Slimes grandes)
        if (entity instanceof Zombie
                || entity instanceof Skeleton
                || entity instanceof Stray
                || entity instanceof net.minecraft.world.entity.monster.Bogged
                || entity instanceof Spider
                || entity instanceof CaveSpider
                || entity instanceof Phantom
                || entity instanceof Pillager
                || entity instanceof Piglin
                || entity instanceof MagmaCube
                || entity instanceof Slime) {
            return E;
        }

        if (entity instanceof net.minecraft.world.entity.monster.Enemy
                || entity instanceof net.minecraft.world.entity.monster.Monster) {
            return measureThreatFromStats(entity);
        }

        return F;
    }

    private static ThreatLevel measureThreatFromStats(LivingEntity entity) {
        double hp = entity.getMaxHealth();
        AttributeInstance maxHpAttr = entity.getAttribute(Attributes.MAX_HEALTH);
        if (maxHpAttr != null) {
            hp = Math.max(hp, maxHpAttr.getValue());
        }

        double damage = 0.0;
        AttributeInstance dmgAttr = entity.getAttribute(Attributes.ATTACK_DAMAGE);
        if (dmgAttr != null) {
            damage = dmgAttr.getValue();
        }

        if (hp >= GENESIS.minHp || damage >= GENESIS.minDamage)
            return GENESIS;
        if (hp >= CATASTROPHE.minHp || damage >= CATASTROPHE.minDamage)
            return CATASTROPHE;
        if (hp >= GRAND_DISASTER.minHp || damage >= GRAND_DISASTER.minDamage)
            return GRAND_DISASTER;
        if (hp >= DISASTER.minHp || damage >= DISASTER.minDamage)
            return DISASTER;
        if (hp >= CALAMITY.minHp || damage >= CALAMITY.minDamage)
            return CALAMITY;
        if (hp >= HAZARD.minHp || damage >= HAZARD.minDamage)
            return HAZARD;
        if (hp >= A.minHp || damage >= A.minDamage)
            return A;
        if (hp >= B.minHp || damage >= B.minDamage)
            return B;
        if (hp >= C.minHp || damage >= C.minDamage)
            return C;
        if (hp >= D.minHp || damage >= D.minDamage)
            return D;
        if (hp >= E.minHp || damage >= E.minDamage)
            return E;
        return F;
    }

    public int getRankIndex() {
        return this.ordinal();
    }

    public boolean isAtLeast(ThreatLevel other) {
        return this.ordinal() >= other.ordinal();
    }

    public static boolean isRankDOrHigher(LivingEntity entity) {
        if (entity == null)
            return false;
        ThreatLevel level = determineThreatLevel(entity);
        return level.ordinal() >= D.ordinal();
    }

    /**
     * Calculates threat level for a player with negative reputation (outlaws /
     * villains)
     * based on their RPG level, stat power and negative reputation depth.
     */
    public static ThreatLevel getThreatForPlayer(Player player, PlayerRpgData data) {
        if (player == null || data == null)
            return F;

        int rep = data.getReputationScore();
        if (rep >= 0)
            return F; // Only negative reputation players get threat levels

        int level = player.experienceLevel;
        int totalStats = data.getTotalStatPoints(player, StatType.FORTITUDE)
                + data.getTotalStatPoints(player, StatType.DEXTERITY)
                + data.getTotalStatPoints(player, StatType.SPIRIT)
                + data.getTotalStatPoints(player, StatType.LUCK);

        // Infamy depth: rep ranges from -1 to -100
        int infamy = Math.abs(rep); // 1 to 100

        // High end threats
        if (level >= 90 && infamy >= 80 && totalStats >= 160) {
            return CATASTROPHE;
        }
        if (level >= 75 && infamy >= 65 && totalStats >= 120) {
            return GRAND_DISASTER;
        }
        if (level >= 60 && infamy >= 50 && totalStats >= 90) {
            return DISASTER;
        }
        if (level >= 45 && infamy >= 35 && totalStats >= 60) {
            return CALAMITY;
        }
        if (level >= 30 && infamy >= 25 && totalStats >= 40) {
            return HAZARD;
        }
        if (level >= 25 || totalStats >= 32) {
            return A;
        }
        if (level >= 20 || totalStats >= 25) {
            return B;
        }
        if (level >= 12 || totalStats >= 15) {
            return C;
        }
        if (level >= 6 || totalStats >= 8) {
            return D;
        }
        if (level >= 2) {
            return E;
        }
        return F;
    }
}
