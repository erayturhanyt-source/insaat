package com.insaat;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class BuildMenu extends Screen {
    public BuildMenu() {
        super(Component.literal("Inşaat Menüsü"));
    }

    @Override
    protected void init() {
        int x = width / 2 - 100, y = height / 2 - 100;
        button("Köşe 1: " + text(Insaat.a), x, y, 200, () -> {
            Insaat.a = Insaat.lookedSpot();
            Insaat.rebuild();
            onClose();
        });
        button("Köşe 2: " + text(Insaat.b), x, y + 24, 200, () -> {
            Insaat.b = Insaat.lookedSpot();
            Insaat.rebuild();
            onClose();
        });
        button("Şekil: " + Insaat.SHAPES[Insaat.shape], x, y + 48, 200, () -> {
            Insaat.shape = (Insaat.shape + 1) % Insaat.SHAPES.length;
            changed();
        });
        button("Yükseklik -", x, y + 72, 98, () -> {
            Insaat.height = Math.max(1, Insaat.height - 1);
            changed();
        });
        button("Yükseklik + (" + Insaat.height + ")", x + 102, y + 72, 98, () -> {
            Insaat.height = Math.min(32, Insaat.height + 1);
            changed();
        });
        button(Insaat.building ? "Durdur" : "İnşaata başla (" + Insaat.plan.size() + " blok)", x, y + 104, 200, () -> {
            Insaat.building = !Insaat.building && !Insaat.plan.isEmpty();
            onClose();
        });
        button("Temizle", x, y + 128, 200, () -> {
            Insaat.a = Insaat.b = null;
            changed();
        });
        button("Kapat", x, y + 152, 200, this::onClose);
    }

    private void changed() {
        Insaat.rebuild();
        rebuildWidgets();
    }

    private void button(String label, int x, int y, int w, Runnable action) {
        addRenderableWidget(Button.builder(Component.literal(label), btn -> action.run()).bounds(x, y, w, 20).build());
    }

    private static String text(net.minecraft.core.BlockPos p) {
        return p == null ? "seçilmedi" : p.toShortString();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
