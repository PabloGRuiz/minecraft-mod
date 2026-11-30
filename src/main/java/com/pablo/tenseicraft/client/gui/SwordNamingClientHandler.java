package com.pablo.tenseicraft.client.gui;

import net.minecraft.client.Minecraft;

public final class SwordNamingClientHandler {

    private SwordNamingClientHandler() {
    }

    public static void openNamingScreen() {
        Minecraft mc = Minecraft.getInstance();
        if (mc != null && mc.player != null) {
            mc.setScreen(new SpiritualSwordNamingScreen());
        }
    }
}
