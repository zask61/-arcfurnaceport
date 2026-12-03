package com.zhianshike.arcfurnaceport;

import blusunrize.immersiveengineering.common.blocks.multiblocks.logic.arcfurnace.ArcFurnaceLogic;
import blusunrize.immersiveengineering.api.multiblocks.blocks.registry.MultiblockBlockEntityMaster;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.items.ItemStackHandler;

import java.util.function.Supplier;

/**
 * 真正碰沉浸工程内部数据的部分。
 *
 * 只有 IE 装了才会加载这个类（调用前先过 IECompat.isIEPresent()），
 * 所以 IE 被禁用 / 卸载时不会崩，输入口只是不干活。
 *
 * IE 1.21.1（12.x）的电弧炉：
 *  - 多方块每个部件方块都是 MultiblockBlockEntityMaster / Dummy；
 *  - 机器状态在 ArcFurnaceLogic.State 里，public ItemStackHandler inventory（26 格）；
 *  - 电极在 23/24/25 格（ArcFurnaceLogic.FIRST_ELECTRODE_SLOT / ELECTRODE_COUNT）；
 *  - 而且 23-25 这三格在 IE 自己的 capability 映射里没有对外接口，
 *    所以漏斗/管道永远塞不进去 —— 这就是本 mod 存在的意义。
 */
public final class IEFurnaceAccess
{
	private IEFurnaceAccess()
	{
	}

	/** 判断某个方块实体是不是“已经成型、且逻辑是电弧炉”的主方块。 */
	public static boolean isArcFurnaceMaster(Level level, BlockPos pos)
	{
		if(level == null || !level.isLoaded(pos))
			return false;
		BlockEntity be = level.getBlockEntity(pos);
		return be instanceof MultiblockBlockEntityMaster<?> master
				&& master.getHelper().getState() instanceof ArcFurnaceLogic.State;
	}

	/**
	 * 在 center 周围找一个电弧炉主方块。
	 * 电弧炉的主方块在 5x5x5 结构里的 (2,1,2)，所以贴在上面/旁边放输入口都能找到。
	 */
	public static BlockPos findArcFurnaceMaster(Level level, BlockPos center, int radius)
	{
		if(level == null)
			return null;
		BlockPos best = null;
		double bestDist = Double.MAX_VALUE;
		for(int dx = -radius; dx <= radius; dx++)
			for(int dy = -radius; dy <= radius; dy++)
				for(int dz = -radius; dz <= radius; dz++)
				{
					BlockPos p = center.offset(dx, dy, dz);
					if(!level.isLoaded(p))
						continue;
					BlockEntity be = level.getBlockEntity(p);
					if(!(be instanceof MultiblockBlockEntityMaster<?> master))
						continue;
					if(!(master.getHelper().getState() instanceof ArcFurnaceLogic.State))
						continue;
					double dist = p.distSqr(center);
					if(dist < bestDist)
					{
						bestDist = dist;
						best = p;
					}
				}
		return best;
	}

	/**
	 * 把 electrodeSupplier 提供的电极塞进空的电极格。
	 * 只补空格子 —— 旧电极就让它自己烧断（这是作者要的行为）。
	 *
	 * @return 是否真的改动过（改了就标脏，保证存档）
	 */
	public static boolean fillEmptyElectrodeSlots(Level level, BlockPos masterPos, Supplier<ItemStack> electrodeSupplier)
	{
		if(level == null || masterPos == null || !level.isLoaded(masterPos))
			return false;
		BlockEntity be = level.getBlockEntity(masterPos);
		if(!(be instanceof MultiblockBlockEntityMaster<?> master))
			return false;
		Object state = master.getHelper().getState();
		if(!(state instanceof ArcFurnaceLogic.State furnace))
			return false;

		ItemStackHandler inventory = furnace.inventory;
		boolean changed = false;
		for(int i = 0; i < ArcFurnaceLogic.ELECTRODE_COUNT; i++)
		{
			int slot = ArcFurnaceLogic.FIRST_ELECTRODE_SLOT+i;
			if(!inventory.getStackInSlot(slot).isEmpty())
				continue;
			ItemStack electrode = electrodeSupplier.get();
			if(electrode.isEmpty())
				break;
			inventory.setStackInSlot(slot, electrode);
			changed = true;
		}
		if(changed)
		{
			// IE 自己的 ItemStackHandler 不标脏，这里替它标一下，否则可能不存档
			be.setChanged();
			level.sendBlockUpdated(masterPos, be.getBlockState(), be.getBlockState(), 3);
		}
		return changed;
	}

	/** 当前电弧炉三根电极的状态，给聊天栏提示用。 */
	public static int[] readElectrodeCount(Level level, BlockPos masterPos)
	{
		int[] result = new int[]{0, 0};
		if(level == null || masterPos == null || !level.isLoaded(masterPos))
			return result;
		BlockEntity be = level.getBlockEntity(masterPos);
		if(!(be instanceof MultiblockBlockEntityMaster<?> master))
			return result;
		Object state = master.getHelper().getState();
		if(!(state instanceof ArcFurnaceLogic.State furnace))
			return result;
		for(int i = 0; i < ArcFurnaceLogic.ELECTRODE_COUNT; i++)
		{
			if(!furnace.inventory.getStackInSlot(ArcFurnaceLogic.FIRST_ELECTRODE_SLOT+i).isEmpty())
				result[0]++;
			result[1]++;
		}
		return result;
	}
}
