package com.zhianshike.arcfurnaceport;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Arc Furnace Electrode Port —— 给沉浸工程（Immersive Engineering）的电弧炉
 * 加一个“电极输入口”，让石墨电极可以用漏斗/传送带/管道自动补充。
 *
 * 面向 Minecraft 1.21.1 + NeoForge 21.1.x + Immersive Engineering 12.x。
 */
@Mod(ArcFurnacePortMod.MODID)
public class ArcFurnacePortMod
{
	public static final String MODID = "arcfurnaceport";

	public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MODID);
	public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
	public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
			DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MODID);

	public static final DeferredBlock<Block> ELECTRODE_PORT = BLOCKS.register("electrode_port",
			() -> new ElectrodePortBlock(BlockBehaviour.Properties.of()
					.mapColor(MapColor.METAL)
					.strength(3.0F, 10.0F)
					.sound(SoundType.METAL)
					.requiresCorrectToolForDrops()));

	public static final DeferredItem<net.minecraft.world.item.BlockItem> ELECTRODE_PORT_ITEM =
			ITEMS.registerSimpleBlockItem("electrode_port", ELECTRODE_PORT);

	public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ElectrodePortBlockEntity>> ELECTRODE_PORT_BE =
			BLOCK_ENTITIES.register("electrode_port",
					() -> BlockEntityType.Builder.of(ElectrodePortBlockEntity::new, ELECTRODE_PORT.get()).build(null));

	public ArcFurnacePortMod(IEventBus modBus, ModContainer container)
	{
		BLOCKS.register(modBus);
		ITEMS.register(modBus);
		BLOCK_ENTITIES.register(modBus);
		modBus.addListener(this::registerCapabilities);
		modBus.addListener(this::addCreativeTabItems);
	}

	private void registerCapabilities(RegisterCapabilitiesEvent event)
	{
		event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ELECTRODE_PORT_BE.get(),
				(be, side) -> be.getInventory());
	}

	private void addCreativeTabItems(BuildCreativeModeTabContentsEvent event)
	{
		if("redstone_blocks".equals(event.getTabKey().location().getPath()))
			event.accept(ELECTRODE_PORT_ITEM.get());
	}

	public static Component translate(String key, Object... args)
	{
		return Component.translatable(key, args);
	}
}
