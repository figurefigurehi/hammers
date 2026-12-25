package dev.hammers;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

public class Hammers implements ModInitializer {
    public static Item IRON, GOLDEN, DIAMOND, NETHERITE;
    private Direction face;
    private boolean breaking;

    private static Item register(String name, ToolMaterial material, boolean fireproof) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM,
                Identifier.fromNamespaceAndPath("hammers", name));
        Item.Properties properties = new Item.Properties().setId(key).pickaxe(material, 1.0f, -2.8f);
        if (fireproof) properties.fireResistant();
        return Registry.register(BuiltInRegistries.ITEM, key, new Item(properties));
    }

    public static boolean isHammer(ItemStack stack) {
        return stack.is(IRON) || stack.is(GOLDEN) || stack.is(DIAMOND) || stack.is(NETHERITE);
    }

    public static boolean hasIronHammer(Player player) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            if (player.getInventory().getItem(i).is(IRON)) return true;
        }
        return false;
    }

    @Override
    public void onInitialize() {
        IRON = register("iron_hammer", ToolMaterial.IRON, false);
        GOLDEN = register("golden_hammer", ToolMaterial.GOLD, false);
        DIAMOND = register("diamond_hammer", ToolMaterial.DIAMOND, false);
        NETHERITE = register("netherite_hammer", ToolMaterial.NETHERITE, true);

        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(entries -> {
            entries.accept(IRON);
            entries.accept(GOLDEN);
            entries.accept(DIAMOND);
            entries.accept(NETHERITE);
        });

        // remember which side of the block is being mined, while the block is still there
        PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, blockEntity) -> {
            if (!breaking) {
                HitResult hit = player.pick(player.blockInteractionRange() + 1, 1.0f, false);
                face = hit instanceof BlockHitResult block && block.getBlockPos().equals(pos)
                        ? block.getDirection() : null;
            }
            return true;
        });
        PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, blockEntity) -> {
            if (breaking || face == null || !(player instanceof ServerPlayer miner)) return;
            if (miner.isShiftKeyDown() || !isHammer(miner.getMainHandItem())) return;
            if (!state.is(BlockTags.MINEABLE_WITH_PICKAXE)) return;
            breaking = true;
            try {
                breakAround(level, miner, pos, state, face.getAxis());
            } finally {
                breaking = false;
            }
        });
    }

    private static void breakAround(Level level, ServerPlayer player, BlockPos centre, BlockState mined,
            Direction.Axis axis) {
        float limit = mined.getDestroySpeed(level, centre) * 3 + 1;
        for (int a = -1; a <= 1; a++) {
            for (int b = -1; b <= 1; b++) {
                if (a == 0 && b == 0) continue;
                BlockPos pos = switch (axis) {
                    case X -> centre.offset(0, a, b);
                    case Y -> centre.offset(a, 0, b);
                    case Z -> centre.offset(a, b, 0);
                };
                if (!isHammer(player.getMainHandItem())) return;
                BlockState state = level.getBlockState(pos);
                float hardness = state.getDestroySpeed(level, pos);
                if (state.isAir() || state.hasBlockEntity() || hardness < 0 || hardness > limit) continue;
                if (!state.is(BlockTags.MINEABLE_WITH_PICKAXE)) continue;
                if (state.requiresCorrectToolForDrops()
                        && !player.getMainHandItem().isCorrectToolForDrops(state)) continue;
                player.gameMode.destroyBlock(pos);
            }
        }
    }
}
