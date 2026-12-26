package ni;

import com.google.gson.Gson;
import net.fabricmc.loader.api.FabricLoader;
import java.nio.file.*;
import java.util.*;

public class Config {
    public boolean containers = true, spawners = true, players = true, mobs = true,
            tracers = true, radar = true, boxes = true, labels = true;
    public int range = 128, radarSize = 45;
    public float lineWidth = 2f;
    public Set<String> friends = new HashSet<>();

    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("nightinferno.json");

    static Config load() {
        try {
            if (Files.exists(FILE)) {
                Config c = new Gson().fromJson(Files.readString(FILE), Config.class);
                if (c != null) return c;
            }
        } catch (Exception e) { System.err.println("[NightInferno] bad config: " + e); }
        return new Config();
    }

    void save() {
        try { Files.writeString(FILE, new Gson().toJson(this)); }
        catch (Exception e) { System.err.println("[NightInferno] save failed: " + e); }
    }
}
