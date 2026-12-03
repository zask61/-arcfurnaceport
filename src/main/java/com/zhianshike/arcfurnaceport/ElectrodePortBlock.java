package com.zhianshike.arcfurnaceport;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * 电极输入口方块。
 *
 * 放在电弧炉顶上的空位（两个输入口中间那格的正上方），
 * 用漏斗 / IE 传送带 / 管道往里塞石墨电极，它会自动补进电弧炉。
 */
public class ElectrodePortBlock extends BaseEntityBlock
{
	public static final MapCodec<ElectrodePortBlock> CODEC = simpleCodec(ElectrodePortBlock::new);

	public ElectrodePortBlock(Properties properties)
	{
		super(properties);
	}

	@Override
	protected MapCodec<? extends BaseEntityBlock> codec()
	{
		return CODEC;
	}

	@Override
	public RenderShape getRenderShape(BlockState state)
	{
		return RenderShape.MODEL;
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state)
	{
		return new ElectrodePortBlockEntity(pos, state);
	}

	@Override
	public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type)
	{
		if(level.isClientSide)
			return null;
		return (lvl, pos, st, be) ->
		{
			if(be instanceof ElectrodePortBlockEntity port)
				port.serverTick();
		};
	}

	@Override
	protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
											  Player player, InteractionHand hand, BlockHitResult hit)
	{
		BlockEntity be = level.getBlockEntity(pos);
		if(!(be instanceof ElectrodePortBlockEntity port))
			return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;

		if(!level.isClientSide)
		{
			if(IECompat.isElectrode(stack))
			{
				int stored = port.insertFromHand(stack);
				if(stored > 0)
					player.displayClientMessage(Component.translatable("chat.arcfurnaceport.stored", port.countElectrodes()), true);
				else
					player.displayClientMessage(Component.translatable("chat.arcfurnaceport.bufferfull"), true);
			}
			else
			{
				// 空手 / 非电极右键：报状态，方便排错
				port.sendStatus(player);
			}
		}
		return ItemInteractionResult.sidedSuccess(level.isClientSide);
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit)
	{
		BlockEntity be = level.getBlockEntity(pos);
		if(be instanceof ElectrodePortBlockEntity port && !level.isClientSide)
			port.sendStatus(player);
		return InteractionResult.SUCCESS;
	}

	@Override
	public void playerDestroy(Level level, Player player, BlockPos pos, BlockState state, BlockEntity be, ItemStack tool)
	{
		if(!level.isClientSide && be instanceof ElectrodePortBlockEntity port)
			port.dropContents(level, pos);
		super.playerDestroy(level, player, pos, state, be, tool);
	}
}
