package com.zhianshike.arcfurnaceport;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * 电极输入口的方块实体。
 *
 * 只有一件事：盯着旁边的电弧炉，哪个电极格空了就往里塞一根。
 * 不回收旧电极 —— 旧电极烧断就没了，机器继续跑。
 */
public class ElectrodePortBlockEntity extends BlockEntity
{
	/** 每 5 tick 检查一次。 */
	private static final int TICK_INTERVAL = 5;
	/** 搜索电弧炉主方块的半径（电弧炉主方块在结构内部，放宽一点）。 */
	private static final int SCAN_RADIUS = 8;
	/** 缓冲格数。 */
	public static final int BUFFER_SLOTS = 3;

	private final ItemStackHandler buffer = new ItemStackHandler(BUFFER_SLOTS)
	{
		@Override
		protected void onContentsChanged(int slot)
		{
			ElectrodePortBlockEntity.this.setChanged();
		}

		@Override
		public boolean isItemValid(int slot, ItemStack stack)
		{
			return IECompat.isElectrode(stack);
		}

		@Override
		public int getSlotLimit(int slot)
		{
			return 16;
		}
	};

	/** 只允许插入、不允许抽走（免得漏斗把电极又抽回去）。 */
	private final IItemHandler insertOnly = new IItemHandler()
	{
		@Override
		public int getSlots()
		{
			return buffer.getSlots();
		}

		@Override
		public ItemStack getStackInSlot(int slot)
		{
			return buffer.getStackInSlot(slot);
		}

		@Override
		public ItemStack insertItem(int slot, ItemStack stack, boolean simulate)
		{
			return buffer.insertItem(slot, stack, simulate);
		}

		@Override
		public ItemStack extractItem(int slot, int amount, boolean simulate)
		{
			return ItemStack.EMPTY;
		}

		@Override
		public int getSlotLimit(int slot)
		{
			return buffer.getSlotLimit(slot);
		}

		@Override
		public boolean isItemValid(int slot, ItemStack stack)
		{
			return buffer.isItemValid(slot, stack);
		}
	};

	private BlockPos furnacePos;
	private int tickCounter;

	public ElectrodePortBlockEntity(BlockPos pos, BlockState state)
	{
		super(ArcFurnacePortMod.ELECTRODE_PORT_BE.get(), pos, state);
	}

	public IItemHandler getInventory()
	{
		return insertOnly;
	}

	public int countElectrodes()
	{
		int n = 0;
		for(int i = 0; i < BUFFER_SLOTS; i++)
			n += buffer.getStackInSlot(i).getCount();
		return n;
	}

	// ------------------------------------------------------------------
	//  每 tick
	// ------------------------------------------------------------------

	public void serverTick()
	{
		if(level == null || level.isClientSide)
			return;
		if(++tickCounter < TICK_INTERVAL)
			return;
		tickCounter = 0;
		if(!IECompat.isIEPresent())
			return;

		if(furnacePos == null || !IEFurnaceAccess.isArcFurnaceMaster(level, furnacePos))
			furnacePos = IEFurnaceAccess.findArcFurnaceMaster(level, worldPosition, SCAN_RADIUS);

		if(furnacePos == null)
			return;

		IEFurnaceAccess.fillEmptyElectrodeSlots(level, furnacePos, this::takeOneElectrode);
	}

	/** 从缓冲区拿一根电极（拿不到返回 EMPTY）。 */
	private ItemStack takeOneElectrode()
	{
		for(int i = 0; i < BUFFER_SLOTS; i++)
		{
			ItemStack here = buffer.getStackInSlot(i);
			if(here.isEmpty() || !IECompat.isElectrode(here))
				continue;
			return buffer.extractItem(i, 1, false);
		}
		return ItemStack.EMPTY;
	}

	/** 玩家手持电极右键：塞一根进去，返回实际放入数量。 */
	public int insertFromHand(ItemStack held)
	{
		if(held.isEmpty() || !IECompat.isElectrode(held))
			return 0;
		ItemStack one = held.copyWithCount(1);
		for(int i = 0; i < BUFFER_SLOTS; i++)
		{
			ItemStack rest = buffer.insertItem(i, one, false);
			if(rest.isEmpty())
			{
				held.shrink(1);
				return 1;
			}
		}
		return 0;
	}

	public void sendStatus(Player player)
	{
		if(!IECompat.isIEPresent())
		{
			player.displayClientMessage(Component.translatable("chat.arcfurnaceport.no_ie"), false);
			return;
		}
		if(furnacePos == null || !IEFurnaceAccess.isArcFurnaceMaster(level, furnacePos))
		{
			player.displayClientMessage(Component.translatable("chat.arcfurnaceport.unbound"), false);
			return;
		}
		int[] electrodes = IEFurnaceAccess.readElectrodeCount(level, furnacePos);
		player.displayClientMessage(Component.translatable("chat.arcfurnaceport.status",
				countElectrodes(), electrodes[0], electrodes[1],
				furnacePos.getX()+", "+furnacePos.getY()+", "+furnacePos.getZ()), false);
	}

	// ------------------------------------------------------------------
	//  存档
	// ------------------------------------------------------------------

	@Override
	protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries)
	{
		super.saveAdditional(tag, registries);
		tag.put("buffer", buffer.serializeNBT(registries));
		if(furnacePos != null)
			tag.putLong("furnacePos", furnacePos.asLong());
	}

	@Override
	protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries)
	{
		super.loadAdditional(tag, registries);
		if(tag.contains("buffer"))
			buffer.deserializeNBT(registries, tag.getCompound("buffer"));
		furnacePos = tag.contains("furnacePos") ? BlockPos.of(tag.getLong("furnacePos")) : null;
	}

	/** 方块被打掉时把缓冲区里的电极吐出来。 */
	public void dropContents(Level level, BlockPos pos)
	{
		for(int i = 0; i < BUFFER_SLOTS; i++)
		{
			ItemStack stack = buffer.getStackInSlot(i);
			if(!stack.isEmpty())
				net.minecraft.world.Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack);
		}
	}
}
