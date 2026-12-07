package com.pablo.tenseicraft.blocks;

import com.pablo.tenseicraft.init.ModBlockEntities;
import com.pablo.tenseicraft.items.WantedPosterItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Datos persistentes y sincronizados al cliente de cada Cartel de Se Busca colocado en el mundo.
 */
public class WantedPosterBlockEntity extends BlockEntity {

    private String targetName = "";
    private String targetUuid = "";
    private long bounty = 1000L;

    public WantedPosterBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.WANTED_POSTER.get(), pos, state);
    }

    public String getTargetName() {
        return targetName != null ? targetName : "";
    }

    public String getTargetUuid() {
        return targetUuid != null ? targetUuid : "";
    }

    @Nullable
    public UUID getTargetUuidParsed() {
        if (targetUuid == null || targetUuid.isBlank()) return null;
        try {
            return UUID.fromString(targetUuid);
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    public long getBounty() {
        return Math.max(0L, bounty);
    }

    public void setPosterData(@Nullable UUID uuid, String name, long bounty) {
        this.targetUuid = (uuid != null) ? uuid.toString() : "";
        this.targetName = (name != null && !name.isBlank()) ? name : "Unknown";
        this.bounty = Math.max(0L, bounty);
        setChanged();
        if (this.level != null && !this.level.isClientSide()) {
            this.level.sendBlockUpdated(this.worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    public void setPosterDataRaw(String uuidStr, String name, long bounty) {
        this.targetUuid = (uuidStr != null) ? uuidStr : "";
        this.targetName = (name != null && !name.isBlank()) ? name : "Unknown";
        this.bounty = Math.max(0L, bounty);
        setChanged();
        if (this.level != null && !this.level.isClientSide()) {
            this.level.sendBlockUpdated(this.worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    public ItemStack toItemStack() {
        return WantedPosterItem.createForPlayer(getTargetUuidParsed(), getTargetName(), getBounty());
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putString(WantedPosterItem.TAG_TARGET_NAME, getTargetName());
        tag.putString(WantedPosterItem.TAG_TARGET_UUID, getTargetUuid());
        tag.putLong(WantedPosterItem.TAG_BOUNTY, getBounty());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains(WantedPosterItem.TAG_TARGET_NAME)) {
            this.targetName = tag.getString(WantedPosterItem.TAG_TARGET_NAME);
        }
        if (tag.contains(WantedPosterItem.TAG_TARGET_UUID)) {
            this.targetUuid = tag.getString(WantedPosterItem.TAG_TARGET_UUID);
        }
        if (tag.contains(WantedPosterItem.TAG_BOUNTY)) {
            this.bounty = Math.max(0L, tag.getLong(WantedPosterItem.TAG_BOUNTY));
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
