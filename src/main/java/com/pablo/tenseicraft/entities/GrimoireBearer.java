package com.pablo.tenseicraft.entities;

import com.pablo.tenseicraft.items.SpiritualSwordItem;

/**
 * Interfaz compartida para entidades humanoides (Magos de la Corte, Forajidos, etc.)
 * que invocan un Grimorio flotante orbital de TenseiCraft y reciclan skins de jugador.
 */
public interface GrimoireBearer {

    SpiritualSwordItem.BladeElement getGrimoireElement();

    boolean isGrimoireFloatingActive();

    int getSkinVariant();
}
