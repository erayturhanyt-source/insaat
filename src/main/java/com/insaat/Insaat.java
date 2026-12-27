package com.insaat;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class Insaat implements ClientModInitializer {
    static final String[] SHAPES = {"Duvar", "Zemin", "Oda (4 duvar)", "Dolu kutu"};
    static int shape = 0, height = 3;
    static BlockPos a, b;
    static boolean building = false;
    static List<BlockPos> plan = new ArrayList<>(); // alttan üste sıralı
    static Block chosen = null; // önizlemede ve inşaatta kullanılacak blok
    static final Map<BlockPos, BlockState> fake = new LinkedHashMap<>(); // sahte blokların altındaki asıl haller
    private int ticks = 0;

    @Override
    public void onInitializeClient() {
        KeyMapping menu = KeyMappingHelper.registerKeyMapping(
            new KeyMapping("Insaat Menusu", InputConstants.KEY_G, KeyMapping.Category.MISC));

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (mc.level == null || mc.player == null) {
                a = b = null;
                building = false;
                plan.clear();
                fake.clear();
                return;
            }
            while (menu.consumeClick()) {
                hidePreview();
                mc.gui.setScreen(new BuildMenu());
            }
            if (building && mc.gui.screen() == null && ++ticks % 4 == 0) placeNext(mc);
        });

        // hayalet blok önizlemesi
        LevelRenderEvents.BEFORE_GIZMOS.register(context -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level == null || mc.player == null) return;
            if (a != null) Gizmos.cuboid(new AABB(a), GizmoStyle.stroke(0xFF33FF33)).setAlwaysOnTop();
            if (b != null) Gizmos.cuboid(new AABB(b), GizmoStyle.stroke(0xFFFF3333)).setAlwaysOnTop();
            BlockPos me = mc.player.blockPosition();
            for (BlockPos p : plan) {
                if (p.distSqr(me) > 48 * 48 || !mc.level.getBlockState(p).canBeReplaced()) continue;
                Gizmos.cuboid(new AABB(p).deflate(0.05), GizmoStyle.stroke(0xFF55BBFF));
            }
        });
    }

    // blokları sadece bu bilgisayarda koyulmuş gibi göster, sunucu bilmez
    static void showPreview() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || chosen == null) return;
        building = false;
        for (BlockPos p : plan) {
            BlockState old = mc.level.getBlockState(p);
            if (!old.canBeReplaced() || mc.player.getBoundingBox().intersects(new AABB(p))) continue;
            fake.put(p, old);
            mc.level.setBlock(p, chosen.defaultBlockState(), 18);
        }
    }

    static void hidePreview() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null) {
            fake.forEach((p, old) -> {
                if (mc.level.getBlockState(p).is(chosen)) mc.level.setBlock(p, old, 18);
            });
        }
        fake.clear();
    }

    static boolean wanted(net.minecraft.world.item.ItemStack stack) {
        return stack.getItem() instanceof BlockItem item && (chosen == null || item.getBlock() == chosen);
    }

    static void rebuild() {
        hidePreview();
        plan = new ArrayList<>();
        building = false;
        if (a == null || b == null) return;
        int x0 = Math.min(a.getX(), b.getX()), x1 = Math.max(a.getX(), b.getX());
        int z0 = Math.min(a.getZ(), b.getZ()), z1 = Math.max(a.getZ(), b.getZ());
        if ((long) (x1 - x0 + 1) * (z1 - z0 + 1) > 4096) return; // çok büyük

        int y = a.getY();
        int h = shape == 1 ? 1 : height;
        for (int j = 0; j < h; j++) {
            if (shape == 0) { // düz çizgi şeklinde duvar
                int dx = b.getX() - a.getX(), dz = b.getZ() - a.getZ();
                int n = Math.max(Math.abs(dx), Math.abs(dz));
                for (int i = 0; i <= n; i++) {
                    double t = n == 0 ? 0 : (double) i / n;
                    plan.add(new BlockPos((int) Math.round(a.getX() + dx * t), y + j, (int) Math.round(a.getZ() + dz * t)));
                }
                continue;
            }
            for (int x = x0; x <= x1; x++) {
                for (int z = z0; z <= z1; z++) {
                    if (shape == 2 && x != x0 && x != x1 && z != z0 && z != z1) continue;
                    plan.add(new BlockPos(x, y + j, z));
                }
            }
        }
    }

    private void placeNext(Minecraft mc) {
        if (!wanted(mc.player.getMainHandItem()) && !takeBlock(mc)) {
            building = false;
            mc.player.sendSystemMessage(Component.literal("§cSeçtiğin blok hotbar'da yok"));
            return;
        }
        Vec3 eye = mc.player.getEyePosition();
        double reach = mc.player.blockInteractionRange();
        boolean left = false;
        for (BlockPos p : plan) {
            if (!mc.level.getBlockState(p).canBeReplaced()) continue;
            left = true;
            if (mc.player.getBoundingBox().intersects(new AABB(p))) continue;

            // yaslanacak komşu blok bul
            for (Direction d : Direction.values()) {
                BlockPos n = p.relative(d);
                BlockState s = mc.level.getBlockState(n);
                if (s.canBeReplaced() || s.hasBlockEntity() || s.is(Blocks.CRAFTING_TABLE)) continue;
                Direction face = d.getOpposite();
                Vec3 hit = Vec3.atCenterOf(n).add(face.getStepX() * 0.5, face.getStepY() * 0.5, face.getStepZ() * 0.5);
                if (eye.distanceTo(hit) > reach) continue;

                double dx = hit.x - eye.x, dy = hit.y - eye.y, dz = hit.z - eye.z;
                mc.player.setYRot((float) Math.toDegrees(Math.atan2(dz, dx)) - 90);
                mc.player.setXRot((float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz))));
                mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, new BlockHitResult(hit, face, n, false));
                return;
            }
        }
        if (!left) {
            building = false;
            mc.player.sendSystemMessage(Component.literal("§aİnşaat bitti!"));
        }
    }

    private boolean takeBlock(Minecraft mc) {
        for (int i = 0; i < 9; i++) {
            if (wanted(mc.player.getInventory().getItem(i))) {
                mc.player.getInventory().setSelectedSlot(i);
                return true;
            }
        }
        return false;
    }

    static BlockPos lookedSpot() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
            return hit.getBlockPos().relative(hit.getDirection()); // bloğun koyulacağı yer
        }
        return null;
    }
}
