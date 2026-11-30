package com.pablo.tenseicraft.world.city;

/**
 * Los 5 distritos de la Ciudad Real (cuadrícula 9x9, celdas de 20x20 bloques = 180x180).
 */
public enum CityDistrict {
    GUILD_CENTER("Distrito del Gremio", "§6"),
    ARCANE_COURT("Distrito Arcano (Corte)", "§b"),
    ARTISAN_MARKET("Distrito Artesanal", "§e"),
    SHADOW_QUARTER("Distrito de las Sombras", "§5"),
    RESIDENTIAL("Distrito Residencial", "§a");

    private final String displayName;
    private final String colorCode;

    CityDistrict(String displayName, String colorCode) {
        this.displayName = displayName;
        this.colorCode = colorCode;
    }

    public net.minecraft.network.chat.MutableComponent getDisplayNameComponent() {
        String key = switch (this) {
            case GUILD_CENTER -> "guild_center";
            case ARCANE_COURT -> "arcane_court";
            case ARTISAN_MARKET -> "artisan_market";
            case SHADOW_QUARTER -> "shadow_quarter";
            case RESIDENTIAL -> "residential";
        };
        return net.minecraft.network.chat.Component.translatable("tenseicraft.district." + key);
    }

    public String getDisplayName() {
        return getDisplayNameComponent().getString();
    }

    public String getColoredName() {
        return colorCode + getDisplayName();
    }

    public static CityDistrict fromRelativeCell(int gx, int gz) {
        if (Math.abs(gx) <= 1 && Math.abs(gz) <= 1) {
            return GUILD_CENTER;
        }
        if (gx <= 0 && gz <= 0) {
            return ARCANE_COURT;
        }
        if (gx > 0 && gz <= 0) {
            return ARTISAN_MARKET;
        }
        if (gx <= 0 && gz > 0) {
            return SHADOW_QUARTER;
        }
        return RESIDENTIAL;
    }

    public static CityDistrict fromWorldOffset(int dx, int dz) {
        int gx = Math.round(dx / (float) CapitalCityPieces.CELL_SIZE);
        int gz = Math.round(dz / (float) CapitalCityPieces.CELL_SIZE);
        gx = Math.max(-CapitalCityPieces.GRID_HALF, Math.min(CapitalCityPieces.GRID_HALF, gx));
        gz = Math.max(-CapitalCityPieces.GRID_HALF, Math.min(CapitalCityPieces.GRID_HALF, gz));
        return fromRelativeCell(gx, gz);
    }
}
