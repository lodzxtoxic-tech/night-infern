package ni;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import java.util.function.*;

public class Menu extends Screen {
    private final Config c = NightInferno.config;
    private int slot;

    Menu() { super(Component.literal("NIGHT INFERNO")); }

    @Override
    protected void init() {
        slot = 0;
        toggle("Containers", () -> c.containers, v -> c.containers = v);
        toggle("Spawners", () -> c.spawners, v -> c.spawners = v);
        toggle("Players", () -> c.players, v -> c.players = v);
        toggle("Friendly mobs", () -> c.mobs, v -> c.mobs = v);
        toggle("Tracers", () -> c.tracers, v -> c.tracers = v);
        toggle("Radar", () -> c.radar, v -> c.radar = v);
        toggle("Boxes", () -> c.boxes, v -> c.boxes = v);
        toggle("Labels", () -> c.labels, v -> c.labels = v);
        button(() -> "Range: " + c.range + "m", () -> c.range = c.range >= 256 ? 32 : c.range + 32);
        button(() -> "Line width: " + (int) c.lineWidth, () -> c.lineWidth = c.lineWidth >= 5 ? 1 : c.lineWidth + 1);
        button(() -> "Radar size: " + c.radarSize, () -> c.radarSize = c.radarSize >= 75 ? 30 : c.radarSize + 15);
        button(() -> "Reset settings", () -> { NightInferno.config = new Config(); NightInferno.config.save(); onClose(); });
    }

    private void toggle(String name, BooleanSupplier get, Consumer<Boolean> set) {
        button(() -> name + ": " + (get.getAsBoolean() ? "ON" : "OFF"), () -> set.accept(!get.getAsBoolean()));
    }

    private void button(Supplier<String> text, Runnable action) {
        int x = width / 2 - 155 + (slot % 2) * 160;
        int y = height / 2 - 70 + (slot / 2) * 24;
        slot++;
        addRenderableWidget(Button.builder(Component.literal(text.get()), b -> {
            action.run();
            b.setMessage(Component.literal(text.get()));
        }).bounds(x, y, 150, 20).build());
    }

    @Override
    public void onClose() {
        if (c == NightInferno.config) c.save();
        super.onClose();
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
