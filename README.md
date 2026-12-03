# Arc Furnace Electrode Port

[![Minecraft](https://img.shields.io/badge/Minecraft-1.21.1-green)](https://minecraft.net)
[![NeoForge](https://img.shields.io/badge/NeoForge-21.1.x-orange)](https://neoforged.net)
[![License](https://img.shields.io/badge/License-MIT-blue)](LICENSE)

An electrode input port for **Immersive Engineering's Arc Furnace**.
Feed it graphite electrodes with hoppers, conveyor belts or pipes and it keeps the
furnace running — no more manual refills every time an electrode burns out.

> Unofficial addon. Not affiliated with the Immersive Engineering team.

![icon](docs/icon.png)

---

## The problem

Immersive Engineering's Arc Furnace stores its three electrodes in inventory slots
**23 / 24 / 25**, but its item handler only exposes four positions:

```java
// ArcFurnaceLogic#registerCapabilities  (IE 12.x)
if (MAIN_CAP_POS.equals(pos))                                    return state.outputHandler;    // output
else if (SLAG_CAP_POS.equals(pos))                               return state.slagHandler;      // slag
else if (new BlockPos(1, 3, 2).equals(pos.posInMultiblock()))    return state.insertionHandler; // input
else if (new BlockPos(3, 3, 2).equals(pos.posInMultiblock()))    return state.additiveHandler;  // additives
else return null;
```

The electrode slots have **no item handler at all**, so no hopper, conveyor or pipe
can ever insert an electrode. As soon as one electrode wears out the machine stops.

## What this mod does

Adds a single block: the **Electrode Port**. It scans for a formed Arc Furnace nearby
and refills empty electrode slots every 5 ticks.

- Accepts **graphite electrodes only** (any item handler can insert)
- Insert-only: pipes cannot pull electrodes back out
- 3 buffer slots × 16 electrodes
- Worn-out electrodes are **not** recovered — they burn out and the port simply feeds a new one
- Right-click with an empty hand to print the current status in chat

## Usage

1. Build and form the Arc Furnace multiblock.
2. Place the Electrode Port **directly above the gap between the two input ports**
   on top of the furnace (any block adjacent to the multiblock works, that spot just looks right).
3. Feed graphite electrodes into it with your logistics mod of choice.

### Recipe

```
Iron Ingot   Hopper        Iron Ingot
Iron Ingot   Iron Block    Iron Ingot
Iron Ingot   Redstone      Iron Ingot
```

## Why isn't it part of the multiblock?

Because IE overwrites every position of the structure when forming:

```java
// IETemplateMultiblock#replaceStructureBlock
BlockState newState = ((MultiblockPartBlock) this.logic.block().get()).defaultBlockState();
world.setBlock(actualPos, newState, 0);
```

Every block inside the 5×5×5 footprint (including the middle slot at `(2,3,2)`) is
replaced by IE's own multiblock part. A foreign block placed there would be either
overwritten on formation, break the multiblock, or be deleted on disassembly.
Making it a real structure position would require patching IE itself, which breaks
on every IE update. So the port stays a standalone block.

## Requirements

| | |
|---|---|
| Minecraft | 1.21.1 |
| Loader | NeoForge 21.1.x |
| Dependency | Immersive Engineering 12.x (**required**) |

## Building

```bash
# put ImmersiveEngineering-1.21.1-<version>.jar into libs/
./gradlew build
# output: build/libs/arcfurnaceport-1.21.1-<version>.jar
```

Requires JDK 21 and access to `maven.neoforged.net`.

## 中文说明

给沉浸工程（Immersive Engineering 12.x）的电弧炉加一个**电极输入口**。

IE 的电弧炉有 3 个电极格（物品栏 23/24/25），但这三格**没有任何对外物品接口**，
漏斗、传送带、导管都塞不进去；只要一根电极烧断，机器立刻停工。

这个方块放在电弧炉顶部两个输入口中间那格的**正上方**，用漏斗/传送带送入石墨电极，
它每 5 tick 检查一次，哪个电极格空了就补一根。旧电极不回收，烧断就没了。

- 只接受石墨电极
- 只进不出，管道抽不走
- 缓冲区 3 格 × 16 根
- 空手右键显示状态

## Credits & Attribution

This is an **unofficial addon** for **Immersive Engineering** by BluSunrize and Damien A.W. Hazard.

| | |
|---|---|
| Original project | https://www.curseforge.com/minecraft/mc-mods/immersive-engineering |
| Original source | https://github.com/BluSunrize/ImmersiveEngineering |
| Original license | Blu's License of Common Sense |

This project does **not** contain, copy or redistribute any code, texture, model or other
asset from Immersive Engineering. It only references IE's public Java API at runtime
(`ArcFurnaceLogic.State`, `MultiblockBlockEntityMaster`) and registers one new block whose
assets were created specifically for this project.

Nothing in Immersive Engineering is modified, patched or overwritten. Removing this mod
leaves IE completely unchanged. It is an addon, not a fork.

## License

MIT — see [LICENSE](LICENSE).
