package com.pablo.tenseicraft.blocks;

import com.mojang.serialization.MapCodec;
import com.pablo.tenseicraft.data.ModAttachments;
import com.pablo.tenseicraft.data.PlayerRpgData;
import com.pablo.tenseicraft.items.RoyalTencItem;
import com.pablo.tenseicraft.items.WantedPosterItem;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.List;

/**
 * Bloque de pared para el Cartel de Se Busca único de cada jugador.
 * Se adhiere horizontalmente a cualquier muro sólido y renderiza rostro del jugador + recompensa.
 */
public class WantedPosterBlock extends BaseEntityBlock {

    public static final MapCodec<WantedPosterBlock> CODEC = simpleCodec(WantedPosterBlock::new);
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    private static final VoxelShape SHAPE_NORTH = Block.box(1.0, 0.5, 15.0, 15.0, 15.5, 16.0);
    private static final VoxelShape SHAPE_SOUTH = Block.box(1.0, 0.5, 0.0, 15.0, 15.5, 1.0);
    private static final VoxelShape SHAPE_WEST  = Block.box(15.0, 0.5, 1.0, 16.0, 15.5, 15.0);
    private static final VoxelShape SHAPE_EAST  = Block.box(0.0, 0.5, 1.0, 1.0, 15.5, 15.0);

    public WantedPosterBlock() {
        this(BlockBehaviour.Properties.of()
                .sound(SoundType.WOOD)
                .strength(0.4F)
                .noCollission()
                .noOcclusion());
    }

    public WantedPosterBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(FACING)) {
            case SOUTH -> SHAPE_SOUTH;
            case WEST -> SHAPE_WEST;
            case EAST -> SHAPE_EAST;
            default -> SHAPE_NORTH;
        };
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        Direction facing = state.getValue(FACING);
        BlockPos supportPos = pos.relative(facing.getOpposite());
        return level.getBlockState(supportPos).isSolid();
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        LevelReader level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Direction[] directions = context.getNearestLookingDirections();

        if (context.getClickedFace().getAxis().isHorizontal()) {
            BlockState direct = this.defaultBlockState().setValue(FACING, context.getClickedFace());
            if (direct.canSurvive(level, pos)) {
                return direct;
            }
        }

        for (Direction dir : directions) {
            if (dir.getAxis().isHorizontal()) {
                Direction opp = dir.getOpposite();
                BlockState candidate = this.defaultBlockState().setValue(FACING, opp);
                if (candidate.canSurvive(level, pos)) {
                    return candidate;
                }
            }
        }
        return null;
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState,
                                     LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        if (direction.getOpposite() == state.getValue(FACING) && !state.canSurvive(level, pos)) {
            return Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new WantedPosterBlockEntity(pos, state);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof WantedPosterBlockEntity posterBe) {
            String targetName = WantedPosterItem.getTargetName(stack);
            String targetUuid = WantedPosterItem.getTargetUuid(stack);
            long bounty = WantedPosterItem.getBounty(stack);

            if (targetName.isEmpty() && placer instanceof Player p) {
                targetName = p.getScoreboardName();
                targetUuid = p.getUUID().toString();
                PlayerRpgData data = p.getData(ModAttachments.PLAYER_RPG_DATA);
                bounty = (data != null && data.getBounty() > 0L) ? data.getBounty() : 1000L;
            }
            posterBe.setPosterDataRaw(targetUuid, targetName, bounty);
        }
    }

    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        BlockEntity be = params.getOptionalParameter(LootContextParams.BLOCK_ENTITY);
        if (be instanceof WantedPosterBlockEntity posterBe) {
            return Collections.singletonList(posterBe.toItemStack());
        }
        return super.getDrops(state, params);
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        if (level.getBlockEntity(pos) instanceof WantedPosterBlockEntity posterBe) {
            return posterBe.toItemStack();
        }
        return new ItemStack(this);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof WantedPosterBlockEntity posterBe) {
            String name = posterBe.getTargetName();
            long bounty = posterBe.getBounty();
            long royalTencs = bounty / RoyalTencItem.TENC_VALUE;
            player.sendSystemMessage(Component.translatable(
                    "tenseicraft.wanted_poster.inspect",
                    name.isEmpty() ? "Unknown" : name,
                    WantedPosterItem.formatTencs(bounty),
                    WantedPosterItem.formatTencs(royalTencs)
            ).withStyle(ChatFormatting.GOLD));
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }
}
