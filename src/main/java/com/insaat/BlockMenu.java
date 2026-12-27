package com.insaat;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

public class BlockMenu extends Screen {
    public BlockMenu() {
        super(Component.literal("Hangi blok?"));
    }

    @Override
    protected void init() {
        Block[] blocks = {
            Blocks.STONE, Blocks.COBBLESTONE, Blocks.STONE_BRICKS, Blocks.DEEPSLATE_BRICKS,
            Blocks.OAK_PLANKS, Blocks.SPRUCE_PLANKS, Blocks.BIRCH_PLANKS, Blocks.DARK_OAK_PLANKS,
            Blocks.OAK_LOG, Blocks.BRICKS, Blocks.SANDSTONE, Blocks.QUARTZ_BLOCK,
            Blocks.GLASS, Blocks.DIRT
        };
        int x = width / 2 - 154, y = height / 2 - 100;
        for (int i = 0; i < blocks.length; i++) {
            Block block = blocks[i];
            add(block.getName(), x + (i % 2) * 156, y + (i / 2) * 22, 152, block);
        }
        // listede yoksa elindeki bloğu kullan
        if (minecraft.player.getMainHandItem().getItem() instanceof BlockItem item) {
            add(Component.literal("Elimdeki blok"), x + 78, y + 160, 152, item.getBlock());
        }
    }

    private void add(Component label, int x, int y, int w, Block block) {
        addRenderableWidget(Button.builder(label, btn -> {
            Insaat.hidePreview();
            Insaat.chosen = block;
            Insaat.showPreview();
            onClose();
        }).bounds(x, y, w, 20).build());
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
