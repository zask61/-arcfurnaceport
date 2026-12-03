package com.zhianshike.arcfurnaceport;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;

/**
 * 和沉浸工程有关、但不需要 IE 类型的小工具。
 * 这个类故意不引用任何 IE 的类，所以 IE 没装的时候也不会 NoClassDefFoundError。
 */
public final class IECompat
{
	/** IE 石墨电极的注册名。改名的魔改包可以往这个数组里加。 */
	private static final String[] ELECTRODE_IDS = {
			"immersiveengineering:graphite_electrode"
	};

	private static Boolean loaded;

	private IECompat()
	{
	}

	public static boolean isIEPresent()
	{
		if(loaded == null)
			loaded = ModList.get().isLoaded("immersiveengineering");
		return loaded;
	}

	public static boolean isElectrode(ItemStack stack)
	{
		if(stack == null || stack.isEmpty())
			return false;
		ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
		for(String candidate : ELECTRODE_IDS)
			if(candidate.equals(id.toString()))
				return true;
		return false;
	}
}
