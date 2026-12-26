package ni;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelExtractionEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.gizmos.TextGizmo;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.sdl.SDLScancode;
import java.util.*;

public class NightInferno implements ClientModInitializer {
    static Config config;
    private record Found(BlockPos pos, String name, int color, boolean spawner) {}
    private record Mark(AABB box, String label, int color) {}
    private final List<Found> blocks = new ArrayList<>();
    private int ticks;

    // Works only in your own world (including one you opened to LAN).
    private static boolean allowed(Minecraft mc) {
        return mc.player != null && mc.level != null && mc.getSingleplayerServer() != null;
    }

    private static KeyMapping key(String name, int code) {
        return KeyMappingHelper.registerKeyMapping(new KeyMapping("Night Inferno: " + name,
                InputConstants.Type.KEYBOARD, code, KeyMapping.Category.MISC));
    }

    @Override
    public void onInitializeClient() {
        config = Config.load();
        int none = InputConstants.UNKNOWN.getValue();
        KeyMapping menu = key("Open menu", SDLScancode.SDL_SCANCODE_RSHIFT);
        KeyMapping[] toggles = { key("Containers", none), key("Spawners", none), key("Players", none),
                key("Mobs", none), key("Tracers", none), key("Radar", none) };
        Runnable[] flips = { () -> config.containers ^= true, () -> config.spawners ^= true,
                () -> config.players ^= true, () -> config.mobs ^= true,
                () -> config.tracers ^= true, () -> config.radar ^= true };

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (menu.consumeClick()) if (allowed(mc)) mc.gui.setScreen(new Menu());
            for (int i = 0; i < toggles.length; i++)
                while (toggles[i].consumeClick()) { flips[i].run(); config.save(); }
            if (!allowed(mc)) blocks.clear();
            else if (++ticks % 20 == 0) scan(mc);
        });
        LevelExtractionEvents.END_EXTRACTION.register(ctx -> draw(Minecraft.getInstance()));
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("nightinferno", "radar"),
                (g, delta) -> radar(g, Minecraft.getInstance()));
    }

    // Reads block entities of loaded chunks only, once a second.
    private void scan(Minecraft mc) {
        blocks.clear();
        BlockPos me = mc.player.blockPosition();
        int r = (config.range >> 4) + 1;
        for (int x = (me.getX() >> 4) - r; x <= (me.getX() >> 4) + r; x++)
            for (int z = (me.getZ() >> 4) - r; z <= (me.getZ() >> 4) + r; z++) {
                if (!mc.level.hasChunk(x, z)) continue;
                for (BlockEntity be : mc.level.getChunk(x, z).getBlockEntities().values()) {
                    if (!be.getBlockPos().closerThan(me, config.range)) continue;
                    String id = BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(be.getType()).getPath();
                    int color = switch (id) {
                        case "chest" -> 0xFF1E5BFF;
                        case "trapped_chest" -> 0xFF00FFFF;
                        case "ender_chest" -> 0xFF8A2BE2;
                        case "shulker_box" -> shulker((ShulkerBoxBlockEntity) be);
                        case "mob_spawner", "trial_spawner" -> 0xFF39FF14;
                        case "barrel" -> 0xFFFF8C00;
                        case "hopper" -> 0xFF5BC8FF;
                        case "furnace", "blast_furnace", "smoker" -> 0xFF999999;
                        case "dispenser" -> 0xFFFFE000;
                        case "dropper" -> 0xFFFFFFFF;
                        default -> 0;
                    };
                    if (color != 0) blocks.add(new Found(be.getBlockPos().immutable(),
                            id.replace('_', ' '), color, id.endsWith("spawner")));
                }
            }
    }

    private static int shulker(ShulkerBoxBlockEntity box) {
        return box.getColor() == null ? 0xFFB070C0 : 0xFF000000 | box.getColor().getTextureDiffuseColor();
    }

    private List<Mark> marks(Minecraft mc) {
        List<Mark> out = new ArrayList<>();
        for (Found f : blocks)
            if (f.spawner ? config.spawners : config.containers)
                out.add(new Mark(new AABB(f.pos), f.name, f.color));
        for (Entity e : mc.level.entitiesForRendering()) {
            if (e == mc.player || e.distanceTo(mc.player) > config.range) continue;
            String name = e.getName().getString();
            if (e instanceof Player p) {
                if (config.players) out.add(new Mark(e.getBoundingBox(),
                        name + " " + (int) p.getHealth() + "HP",
                        config.friends.contains(name) ? 0xFF39FF14 : 0xFFFFFFFF));
            } else if (config.mobs && e instanceof Mob && e instanceof LivingEntity && !(e instanceof Enemy)) {
                int color = switch (BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath()) {
                    case "villager" -> 0xFF39FF14;
                    case "iron_golem" -> 0xFF00FFFF;
                    case "wolf" -> 0xFF90EE90;
                    case "cat" -> 0xFFFF69B4;
                    default -> 0xFFFFFFFF;
                };
                out.add(new Mark(e.getBoundingBox(), name, color));
            }
        }
        return out;
    }

    private void draw(Minecraft mc) {
        if (!allowed(mc)) return;
        float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
        Vec3 eye = mc.player.getEyePosition(partial);
        Vec3 origin = eye.add(mc.player.getViewVector(partial));
        for (Mark m : marks(mc)) {
            Vec3 center = m.box.getCenter();
            if (config.boxes)
                Gizmos.cuboid(m.box, GizmoStyle.stroke(m.color, config.lineWidth)).setAlwaysOnTop();
            if (config.tracers)
                Gizmos.line(origin, center, m.color, config.lineWidth).setAlwaysOnTop();
            if (config.labels)
                Gizmos.billboardText(m.label + " " + (int) eye.distanceTo(center) + "m",
                        new Vec3(center.x, m.box.maxY + 0.4, center.z),
                        TextGizmo.Style.forColorAndCentered(m.color)).setAlwaysOnTop();
        }
    }

    private void radar(GuiGraphicsExtractor g, Minecraft mc) {
        if (!config.radar || !allowed(mc)) return;
        int s = config.radarSize, cx = g.guiWidth() - s - 6, cy = s + 6;
        g.fill(cx - s, cy - s, cx + s, cy + s, 0xB0100818);
        double yaw = Math.toRadians(mc.player.getYRot()), sin = Math.sin(yaw), cos = Math.cos(yaw);
        for (Mark m : marks(mc)) {
            Vec3 c = m.box.getCenter();
            double dx = c.x - mc.player.getX(), dz = c.z - mc.player.getZ();
            double right = -dx * cos - dz * sin, ahead = -dx * sin + dz * cos;
            int x = cx + (int) (right * s / config.range), y = cy - (int) (ahead * s / config.range);
            if (Math.abs(x - cx) < s - 1 && Math.abs(y - cy) < s - 1) g.fill(x - 1, y - 1, x + 2, y + 2, m.color);
        }
        g.fill(cx - 1, cy - 4, cx + 1, cy + 1, 0xFF00E5FF);
        g.text(mc.font, "Range " + config.range + "m", cx - s, cy + s + 3, 0xFFFFFFFF);
    }
}
