package com.pablo.tenseicraft.data;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/**
 * Representa las 4 facciones/sendas principales de progresión en TenseiCraft:
 * - Gremio de Aventureros (Maestro del Gremio)
 * - Segadores Espirituales (Alice — cacerías de Voidborns en el Abismo desde Rango A)
 * - Magos de la Corte (Hechicero Anciano — cacería de Magos Fugitivos de Iron's Spells)
 * - Heraldos de los Dioses (Dios Patrón — encargos divinos y afinidad 0..200)
 */
public enum FactionType {
    ADVENTURERS_GUILD(
            "guild",
            "Gremio de Aventureros",
            "⚔",
            ChatFormatting.GOLD,
            0xFFD4AF37,
            "Maestro del Gremio",
            "Contratos diarios y misiones de rango para proteger asentamientos.",
            500
    ),
    SPIRITUAL_REAPERS(
            "reapers",
            "Segadores Espirituales",
            "☠",
            ChatFormatting.DARK_PURPLE,
            0xFFA855F7,
            "Alice (Rango A+ — Abismo)",
            "Orden sombría dedicada a purgar Voidborns y anomalías del Abismo.",
            500
    ),
    COURT_MAGES(
            "court",
            "Magos de la Corte",
            "✦",
            ChatFormatting.AQUA,
            0xFF60A5FA,
            "Hechicero Anciano",
            "Élite arcana que custodia los grimorios y persigue magos fugitivos.",
            500
    ),
    HERALDS_OF_GODS(
            "heralds",
            "Heraldos de los Dioses",
            "⚡",
            ChatFormatting.YELLOW,
            0xFFFACC15,
            "Dios Patrón Olímpico",
            "Fieles devotos que responden al llamado astral y cazan criaturas impuras.",
            200
    );

    private final String id;
    private final String displayName;
    private final String icon;
    private final ChatFormatting color;
    private final int accentColor;
    private final String emissary;
    private final String description;
    private final int maxStanding;

    FactionType(String id, String displayName, String icon, ChatFormatting color,
                int accentColor, String emissary, String description, int maxStanding) {
        this.id = id;
        this.displayName = displayName;
        this.icon = icon;
        this.color = color;
        this.accentColor = accentColor;
        this.emissary = emissary;
        this.description = description;
        this.maxStanding = maxStanding;
    }

    public String getId() {
        return id;
    }

    public MutableComponent getDisplayNameComponent() {
        return Component.translatable("tenseicraft.faction." + id + ".name");
    }

    public String getDisplayName() {
        return getDisplayNameComponent().getString();
    }

    public String getIcon() {
        return icon;
    }

    public ChatFormatting getColor() {
        return color;
    }

    public int getAccentColor() {
        return accentColor;
    }

    public MutableComponent getEmissaryComponent() {
        return Component.translatable("tenseicraft.faction." + id + ".emissary");
    }

    public String getEmissary() {
        return getEmissaryComponent().getString();
    }

    public MutableComponent getDescriptionComponent() {
        return Component.translatable("tenseicraft.faction." + id + ".desc");
    }

    public String getDescription() {
        return getDescriptionComponent().getString();
    }

    public int getMaxStanding() {
        return maxStanding;
    }

    public MutableComponent getBadge() {
        return Component.literal(icon + " ").append(getDisplayNameComponent()).withStyle(color, ChatFormatting.BOLD);
    }

    public String getRelationTierKey(int standing) {
        if (this == HERALDS_OF_GODS) {
            if (standing >= 200) return "tenseicraft.faction.heralds.tier.4";
            if (standing >= 100) return "tenseicraft.faction.heralds.tier.3";
            if (standing >= 50) return "tenseicraft.faction.heralds.tier.2";
            if (standing >= 25) return "tenseicraft.faction.heralds.tier.1";
            return "tenseicraft.faction.heralds.tier.0";
        }
        if (standing >= 400) return switch (this) {
            case ADVENTURERS_GUILD -> "tenseicraft.faction.guild.tier.4";
            case SPIRITUAL_REAPERS -> "tenseicraft.faction.reapers.tier.4";
            case COURT_MAGES -> "tenseicraft.faction.court.tier.4";
            default -> "tenseicraft.faction.generic.tier.4";
        };
        if (standing >= 250) return switch (this) {
            case ADVENTURERS_GUILD -> "tenseicraft.faction.guild.tier.3";
            case SPIRITUAL_REAPERS -> "tenseicraft.faction.reapers.tier.3";
            case COURT_MAGES -> "tenseicraft.faction.court.tier.3";
            default -> "tenseicraft.faction.generic.tier.3";
        };
        if (standing >= 120) return switch (this) {
            case ADVENTURERS_GUILD -> "tenseicraft.faction.guild.tier.2";
            case SPIRITUAL_REAPERS -> "tenseicraft.faction.reapers.tier.2";
            case COURT_MAGES -> "tenseicraft.faction.court.tier.2";
            default -> "tenseicraft.faction.generic.tier.2";
        };
        if (standing >= 40) return switch (this) {
            case ADVENTURERS_GUILD -> "tenseicraft.faction.guild.tier.1";
            case SPIRITUAL_REAPERS -> "tenseicraft.faction.reapers.tier.1";
            case COURT_MAGES -> "tenseicraft.faction.court.tier.1";
            default -> "tenseicraft.faction.generic.tier.1";
        };
        return "tenseicraft.faction.tier.neutral";
    }

    public MutableComponent getRelationTitleComponent(int standing) {
        return Component.translatable(getRelationTierKey(standing));
    }

    public String getRelationTitle(int standing) {
        return getRelationTitleComponent(standing).getString();
    }

    public int getNextTierThreshold(int standing) {
        if (this == HERALDS_OF_GODS) {
            if (standing < 25) return 25;
            if (standing < 50) return 50;
            if (standing < 100) return 100;
            return 200;
        }
        if (standing < 40) return 40;
        if (standing < 120) return 120;
        if (standing < 250) return 250;
        if (standing < 400) return 400;
        return 500;
    }

    public static FactionType fromId(String id) {
        if (id == null || id.isEmpty()) return null;
        for (FactionType f : values()) {
            if (f.id.equalsIgnoreCase(id) || f.name().equalsIgnoreCase(id)) {
                return f;
            }
        }
        return null;
    }
}
