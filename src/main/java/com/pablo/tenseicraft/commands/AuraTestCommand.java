package com.pablo.tenseicraft.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.pablo.tenseicraft.TenseiCraftMod;
import com.pablo.tenseicraft.data.ThreatLevel;
import com.pablo.tenseicraft.network.SyncEntityAuraPayload;
import com.pablo.tenseicraft.network.SyncManaZonePayload;
import com.pablo.tenseicraft.network.SyncOppressiveAuraPayload;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Comando de prueba exclusivo para operadores (OP nivel 2+) para previsualizar
 * las auras de Ki, Auras Opresivas, Zonas de Maná, rangos de amenaza y colores RGB custom.
 */
@EventBusSubscriber(modid = TenseiCraftMod.MOD_ID)
public class AuraTestCommand {

    private static final Map<String, Integer> COLOR_PRESETS = new LinkedHashMap<>();

    static {
        COLOR_PRESETS.put("gold", 0xFFD933);
        COLOR_PRESETS.put("ignis", 0xFF8014);
        COLOR_PRESETS.put("fulgur", 0xFFF22E);
        COLOR_PRESETS.put("glacies", 0x40E0FF);
        COLOR_PRESETS.put("umbra", 0xAD26FF);
        COLOR_PRESETS.put("sakura", 0xFFA6D9);
        COLOR_PRESETS.put("spiritual", 0x59D1FF);
        COLOR_PRESETS.put("divine", 0xFFF280);
        COLOR_PRESETS.put("crimson", 0xF22626);
        COLOR_PRESETS.put("void", 0x9E24FF);
        COLOR_PRESETS.put("emerald", 0x3CE66E);
        COLOR_PRESETS.put("primordial", 0xFFF2AA);
    }

    private static final SuggestionProvider<CommandSourceStack> PRESET_SUGGESTIONS =
            (ctx, builder) -> SharedSuggestionProvider.suggest(COLOR_PRESETS.keySet(), builder);

    private static final SuggestionProvider<CommandSourceStack> RANK_SUGGESTIONS =
            (ctx, builder) -> SharedSuggestionProvider.suggest(
                    new String[]{"f", "e", "d", "c", "b", "a", "hazard", "calamity", "disaster", "genesis"}, builder);

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        register(event.getDispatcher(), "auratest");
        register(event.getDispatcher(), "tcaura");
    }

    private static void register(CommandDispatcher<CommandSourceStack> dispatcher, String name) {
        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal(name)
                .requires(src -> src.hasPermission(2))
                .executes(ctx -> sendUsage(ctx.getSource()))
                .then(Commands.literal("list")
                        .executes(ctx -> sendPresetList(ctx.getSource())))
                .then(Commands.literal("clear")
                        .executes(ctx -> clearAll(ctx.getSource().getPlayerOrException())))
                .then(Commands.literal("ki")
                        .executes(ctx -> applyKi(ctx.getSource().getPlayerOrException(), "gold", 100.0f, 30))
                        .then(Commands.argument("preset", StringArgumentType.word())
                                .suggests(PRESET_SUGGESTIONS)
                                .executes(ctx -> applyKi(
                                        ctx.getSource().getPlayerOrException(),
                                        StringArgumentType.getString(ctx, "preset"),
                                        100.0f,
                                        30))
                                .then(Commands.argument("power", FloatArgumentType.floatArg(1.0f, 500.0f))
                                        .executes(ctx -> applyKi(
                                                ctx.getSource().getPlayerOrException(),
                                                StringArgumentType.getString(ctx, "preset"),
                                                FloatArgumentType.getFloat(ctx, "power"),
                                                30))
                                        .then(Commands.argument("seconds", IntegerArgumentType.integer(1, 300))
                                                .executes(ctx -> applyKi(
                                                        ctx.getSource().getPlayerOrException(),
                                                        StringArgumentType.getString(ctx, "preset"),
                                                        FloatArgumentType.getFloat(ctx, "power"),
                                                        IntegerArgumentType.getInteger(ctx, "seconds")))))))
                .then(Commands.literal("oppressive")
                        .executes(ctx -> applyOppressive(ctx.getSource().getPlayerOrException(), "void", 12.0f, 25))
                        .then(Commands.argument("preset", StringArgumentType.word())
                                .suggests(PRESET_SUGGESTIONS)
                                .executes(ctx -> applyOppressive(
                                        ctx.getSource().getPlayerOrException(),
                                        StringArgumentType.getString(ctx, "preset"),
                                        12.0f,
                                        25))
                                .then(Commands.argument("radius", FloatArgumentType.floatArg(2.0f, 32.0f))
                                        .executes(ctx -> applyOppressive(
                                                ctx.getSource().getPlayerOrException(),
                                                StringArgumentType.getString(ctx, "preset"),
                                                FloatArgumentType.getFloat(ctx, "radius"),
                                                25))
                                        .then(Commands.argument("seconds", IntegerArgumentType.integer(1, 300))
                                                .executes(ctx -> applyOppressive(
                                                        ctx.getSource().getPlayerOrException(),
                                                        StringArgumentType.getString(ctx, "preset"),
                                                        FloatArgumentType.getFloat(ctx, "radius"),
                                                        IntegerArgumentType.getInteger(ctx, "seconds")))))))
                .then(Commands.literal("manazone")
                        .executes(ctx -> applyManaZone(ctx.getSource().getPlayerOrException(), "spiritual", 14.0f, 25))
                        .then(Commands.argument("preset", StringArgumentType.word())
                                .suggests(PRESET_SUGGESTIONS)
                                .executes(ctx -> applyManaZone(
                                        ctx.getSource().getPlayerOrException(),
                                        StringArgumentType.getString(ctx, "preset"),
                                        14.0f,
                                        25))
                                .then(Commands.argument("radius", FloatArgumentType.floatArg(3.0f, 36.0f))
                                        .executes(ctx -> applyManaZone(
                                                ctx.getSource().getPlayerOrException(),
                                                StringArgumentType.getString(ctx, "preset"),
                                                FloatArgumentType.getFloat(ctx, "radius"),
                                                25))
                                        .then(Commands.argument("seconds", IntegerArgumentType.integer(1, 300))
                                                .executes(ctx -> applyManaZone(
                                                        ctx.getSource().getPlayerOrException(),
                                                        StringArgumentType.getString(ctx, "preset"),
                                                        FloatArgumentType.getFloat(ctx, "radius"),
                                                        IntegerArgumentType.getInteger(ctx, "seconds")))))))
                .then(Commands.literal("rank")
                        .then(Commands.argument("rank", StringArgumentType.word())
                                .suggests(RANK_SUGGESTIONS)
                                .executes(ctx -> applyRank(
                                        ctx.getSource().getPlayerOrException(),
                                        StringArgumentType.getString(ctx, "rank"),
                                        30))
                                .then(Commands.argument("seconds", IntegerArgumentType.integer(1, 300))
                                        .executes(ctx -> applyRank(
                                                ctx.getSource().getPlayerOrException(),
                                                StringArgumentType.getString(ctx, "rank"),
                                                IntegerArgumentType.getInteger(ctx, "seconds"))))))
                .then(Commands.literal("rgb")
                        .then(Commands.argument("hex", StringArgumentType.word())
                                .executes(ctx -> applyRgb(
                                        ctx.getSource().getPlayerOrException(),
                                        StringArgumentType.getString(ctx, "hex"),
                                        100.0f,
                                        30))
                                .then(Commands.argument("power", FloatArgumentType.floatArg(1.0f, 500.0f))
                                        .executes(ctx -> applyRgb(
                                                ctx.getSource().getPlayerOrException(),
                                                StringArgumentType.getString(ctx, "hex"),
                                                FloatArgumentType.getFloat(ctx, "power"),
                                                30))
                                        .then(Commands.argument("seconds", IntegerArgumentType.integer(1, 300))
                                                .executes(ctx -> applyRgb(
                                                        ctx.getSource().getPlayerOrException(),
                                                        StringArgumentType.getString(ctx, "hex"),
                                                        FloatArgumentType.getFloat(ctx, "power"),
                                                        IntegerArgumentType.getInteger(ctx, "seconds")))))));

        dispatcher.register(root);
    }

    private static int sendUsage(CommandSourceStack source) {
        source.sendSuccess(() -> Component.translatable("tenseicraft.command.auratest.usage"), false);
        return 1;
    }

    private static int sendPresetList(CommandSourceStack source) {
        String presets = String.join(", ", COLOR_PRESETS.keySet());
        source.sendSuccess(() -> Component.translatable("tenseicraft.command.auratest.presets", presets), false);
        return 1;
    }

    private static int applyKi(ServerPlayer player, String preset, float power, int seconds) {
        Integer rgb = resolvePresetColor(preset);
        if (rgb == null) {
            player.sendSystemMessage(Component.translatable("tenseicraft.command.auratest.invalid_preset", preset));
            return 0;
        }
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(
                player, new SyncEntityAuraPayload(player.getId(), seconds * 20L, power, rgb));
        player.sendSystemMessage(Component.translatable(
                "tenseicraft.command.auratest.applied_ki", preset.toLowerCase(Locale.ROOT), String.format(Locale.US, "%.0f", power), seconds));
        return 1;
    }

    private static int applyOppressive(ServerPlayer player, String preset, float radius, int seconds) {
        Integer rgb = resolvePresetColor(preset);
        if (rgb == null) {
            player.sendSystemMessage(Component.translatable("tenseicraft.command.auratest.invalid_preset", preset));
            return 0;
        }
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(
                player, new SyncOppressiveAuraPayload(player.getId(), seconds * 20L, radius, Math.max(80.0f, radius * 10.0f), rgb));
        player.sendSystemMessage(Component.translatable(
                "tenseicraft.command.auratest.applied_oppressive", preset.toLowerCase(Locale.ROOT), String.format(Locale.US, "%.1f", radius), seconds));
        return 1;
    }

    private static int applyManaZone(ServerPlayer player, String preset, float radius, int seconds) {
        Integer rgb = resolvePresetColor(preset);
        if (rgb == null) {
            player.sendSystemMessage(Component.translatable("tenseicraft.command.auratest.invalid_preset", preset));
            return 0;
        }
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(
                player, new SyncManaZonePayload(player.getId(), seconds * 20L, radius, rgb));
        player.sendSystemMessage(Component.translatable(
                "tenseicraft.command.auratest.applied_manazone", preset.toLowerCase(Locale.ROOT), String.format(Locale.US, "%.1f", radius), seconds));
        return 1;
    }

    private static int applyRank(ServerPlayer player, String rankInput, int seconds) {
        ThreatLevel threat = parseThreatLevel(rankInput);
        if (threat == null) {
            player.sendSystemMessage(Component.translatable("tenseicraft.command.auratest.invalid_rank", rankInput));
            return 0;
        }
        float power = getRankPower(threat);
        int rgb = getRankColorRgb(threat);
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(
                player, new SyncEntityAuraPayload(player.getId(), seconds * 20L, power, rgb));
        player.sendSystemMessage(Component.translatable(
                "tenseicraft.command.auratest.applied_rank", threat.getId(), String.format(Locale.US, "%.0f", power), seconds));
        return 1;
    }

    private static int applyRgb(ServerPlayer player, String hex, float power, int seconds) {
        String clean = hex.startsWith("#") ? hex.substring(1) : hex;
        if (clean.length() != 6) {
            player.sendSystemMessage(Component.translatable("tenseicraft.command.auratest.invalid_hex", hex));
            return 0;
        }
        int rgb;
        try {
            rgb = Integer.parseInt(clean, 16) & 0xFFFFFF;
        } catch (NumberFormatException e) {
            player.sendSystemMessage(Component.translatable("tenseicraft.command.auratest.invalid_hex", hex));
            return 0;
        }
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(
                player, new SyncEntityAuraPayload(player.getId(), seconds * 20L, power, rgb));
        player.sendSystemMessage(Component.translatable(
                "tenseicraft.command.auratest.applied_rgb", "#" + clean.toUpperCase(Locale.ROOT), String.format(Locale.US, "%.0f", power), seconds));
        return 1;
    }

    private static int clearAll(ServerPlayer player) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new SyncEntityAuraPayload(player.getId(), 0L, 0.0f, 0));
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new SyncOppressiveAuraPayload(player.getId(), 0L, 0.0f, 0.0f, 0));
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new SyncManaZonePayload(player.getId(), 0L, 0.0f, 0));
        player.sendSystemMessage(Component.translatable("tenseicraft.command.auratest.cleared"));
        return 1;
    }

    private static Integer resolvePresetColor(String preset) {
        return COLOR_PRESETS.get(preset.toLowerCase(Locale.ROOT));
    }

    private static ThreatLevel parseThreatLevel(String raw) {
        return switch (raw.toLowerCase(Locale.ROOT)) {
            case "f" -> ThreatLevel.F;
            case "e" -> ThreatLevel.E;
            case "d" -> ThreatLevel.D;
            case "c" -> ThreatLevel.C;
            case "b" -> ThreatLevel.B;
            case "a" -> ThreatLevel.A;
            case "hazard" -> ThreatLevel.HAZARD;
            case "calamity" -> ThreatLevel.CALAMITY;
            case "disaster" -> ThreatLevel.DISASTER;
            case "genesis" -> ThreatLevel.GENESIS;
            default -> null;
        };
    }

    private static float getRankPower(ThreatLevel threat) {
        return switch (threat) {
            case F -> 5.0f;
            case E -> 12.0f;
            case D -> 22.0f;
            case C -> 40.0f;
            case B -> 75.0f;
            case A -> 110.0f;
            case HAZARD -> 150.0f;
            case CALAMITY, DISASTER, GRAND_DISASTER -> 220.0f;
            default -> 300.0f;
        };
    }

    private static int getRankColorRgb(ThreatLevel threat) {
        return switch (threat) {
            case F -> 0xBFBFBF;
            case E -> 0x40E659;
            case D -> 0x26D9F2;
            case C -> 0x338CFF;
            case B -> 0xB326F2;
            case A -> 0xF233D9;
            case HAZARD -> 0xFFBF0D;
            case CALAMITY -> 0xF22626;
            case DISASTER, GRAND_DISASTER -> 0xA60000;
            default -> 0xFFF266;
        };
    }
}
