package com.pablo.tenseicraft.client.gui;

import com.pablo.tenseicraft.network.NameSpiritualSwordPayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

public class SpiritualSwordNamingScreen extends Screen {

    private EditBox nameInput;
    private static final int GUI_WIDTH = 280;
    private static final int GUI_HEIGHT = 148;
    private int leftPos;
    private int topPos;

    public SpiritualSwordNamingScreen() {
        super(Component.translatable("tenseicraft.gui.sword_naming.title"));
    }

    @Override
    protected void init() {
        super.init();
        this.leftPos = (this.width - GUI_WIDTH) / 2;
        this.topPos = (this.height - GUI_HEIGHT) / 2;

        this.nameInput = new EditBox(
                this.font,
                leftPos + 30,
                topPos + 66,
                220,
                20,
                Component.translatable("tenseicraft.gui.sword_naming.input_label")
        );
        this.nameInput.setMaxLength(28);
        this.addRenderableWidget(this.nameInput);
        this.setInitialFocus(this.nameInput);

        this.addRenderableWidget(Button.builder(Component.translatable("tenseicraft.gui.sword_naming.confirm_btn"), b -> submitName())
                .bounds(leftPos + 30, topPos + 102, 105, 20)
                .build());

        this.addRenderableWidget(Button.builder(Component.translatable("tenseicraft.gui.naming.cancel_btn"), b -> this.onClose())
                .bounds(leftPos + 145, topPos + 102, 105, 20)
                .build());
    }

    private void submitName() {
        if (this.nameInput == null) return;
        String val = this.nameInput.getValue().trim();
        if (!val.isEmpty()) {
            PacketDistributor.sendToServer(new NameSpiritualSwordPayload(val));
            this.onClose();
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
            submitName();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void renderBackground(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        // Sin shader de fondo estándar
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        guiGraphics.fill(0, 0, this.width, this.height, 0xB8080A14);

        guiGraphics.fill(leftPos, topPos, leftPos + GUI_WIDTH, topPos + GUI_HEIGHT, 0xF212141F);
        guiGraphics.renderOutline(leftPos, topPos, GUI_WIDTH, GUI_HEIGHT, 0xFFD4AF37);
        guiGraphics.renderOutline(leftPos + 2, topPos + 2, GUI_WIDTH - 4, GUI_HEIGHT - 4, 0xFF7B3FA0);

        guiGraphics.drawCenteredString(this.font,
                Component.translatable("tenseicraft.gui.sword_naming.header"),
                leftPos + GUI_WIDTH / 2, topPos + 14, 0xFFFFAA00);
        guiGraphics.drawCenteredString(this.font,
                Component.translatable("tenseicraft.gui.sword_naming.subtitle"),
                leftPos + GUI_WIDTH / 2, topPos + 32, 0xFF7CE8FF);
        guiGraphics.drawCenteredString(this.font,
                Component.translatable("tenseicraft.gui.naming.subtitle2"),
                leftPos + GUI_WIDTH / 2, topPos + 46, 0xFFCCCCCC);

        super.render(guiGraphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
