package dk.voicechunk;

import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import java.nio.file.Files;
import java.nio.file.Path;

public class Config {
    public static final String[][] LANGUAGES = {
        // navn, Whisper-kode, Minecraft-kode
        {"Dansk", "da", "da_dk"}, {"English", "en", "en_us"}, {"Deutsch", "de", "de_de"},
        {"Svenska", "sv", "sv_se"}, {"Norsk", "no", "no_no"}, {"Français", "fr", "fr_fr"},
        {"Español", "es", "es_es"}
    };

    public int chunks = 1;
    public int depth = 64;
    public int language = 0;
    public boolean mustStandOn = true;
    public boolean keepBedrock = true;
    public boolean micOn = true;
    public String micName = "";          // tom = standardmikrofon
    public int threshold = 5;            // 1-30, højere = kræver højere stemme

    public static Path dir() {
        return FabricLoader.getInstance().getConfigDir().resolve("voicechunk");
    }

    public static Config load() {
        try {
            Config c = new GsonBuilder().create()
                .fromJson(Files.readString(dir().resolve("config.json")), Config.class);
            if (c != null) {
                c.language = Math.floorMod(c.language, LANGUAGES.length);
                return c;
            }
        } catch (Exception ignored) { }
        return new Config();
    }

    public void save() {
        try {
            Files.createDirectories(dir());
            Files.writeString(dir().resolve("config.json"),
                new GsonBuilder().setPrettyPrinting().create().toJson(this));
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
