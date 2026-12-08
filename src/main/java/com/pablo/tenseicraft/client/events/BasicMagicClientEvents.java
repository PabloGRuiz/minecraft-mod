package com.pablo.tenseicraft.client.events;

import com.pablo.tenseicraft.TenseiCraftMod;
import com.pablo.tenseicraft.network.CastBasicMagicPayload;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Detecta en el cliente el gesto de agacharse + manos vacías + clic derecho en el aire
 * para disparar el ataque mágico básico (enviando CastBasicMagicPayload al servidor).
 */
@EventBusSubscriber(modid = TenseiCraftMod.MOD_ID, value = Dist.CLIENT)
public class BasicMagicClientEvents {

    @SubscribeEvent
    public static void onRightClickEmpty(PlayerInteractEvent.RightClickEmpty event) {
        if (event.getHand() != InteractionHand.MAIN_HAND) return;
        Player player = event.getEntity();
        if (player == null || !player.level().isClientSide()) return;
        if (!player.isCrouching()) return;
        if (!player.getMainHandItem().isEmpty() || !player.getOffhandItem().isEmpty()) return;

        PacketDistributor.sendToServer(new CastBasicMagicPayload());
    }
}
