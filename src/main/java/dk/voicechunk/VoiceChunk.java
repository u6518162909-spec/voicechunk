package dk.voicechunk;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.ClientLanguage;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Block;
import org.lwjgl.glfw.GLFW;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public class VoiceChunk implements ClientModInitializer {
    public static Config config;
    public static Voice voice;
    private static ClientLanguage names;
    private static String namesCode = "";

    @Override
    public void onInitializeClient() {
        config = Config.load();
        voice = new Voice(text -> Minecraft.getInstance().execute(() -> heard(text)));

        KeyMapping key = KeyBindingHelper.registerKeyBinding(new KeyMapping(
            "Voice Chunk indstillinger", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_K, "Voice Chunk"));

        boolean[] started = {false};
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (!started[0]) {
                started[0] = true;
                voice.restart(config);
            }
            // Vis status over hotbaren, indtil modet lytter
            if (mc.player != null && mc.screen == null && mc.player.tickCount % 20 == 0
                    && config.micOn && !Voice.status.equals("Lytter")) {
                mc.player.displayClientMessage(Component.literal("Voice Chunk: " + Voice.status), true);
            }
            while (key.consumeClick()) mc.setScreen(new SettingsScreen());
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> ChunkRemover.tick());
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> ChunkRemover.clear());
    }

    private static String clean(String s) {
        return s.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L} ]", " ").replaceAll(" +", " ").trim();
    }

    private static boolean said(String text, Block block) {
        String key = block.getDescriptionId();
        if (!names.has(key)) return false;
        String name = clean(names.getOrDefault(key));
        if (name.isEmpty()) return false;
        // Whisper deler nogle gange sammensatte ord ("græs blok")
        return (" " + text + " ").contains(" " + name + " ")
            || text.replace(" ", "").equals(name.replace(" ", ""));
    }

    private static void heard(String raw) {
        Minecraft mc = Minecraft.getInstance();
        var server = mc.getSingleplayerServer();
        if (mc.player == null || mc.level == null || server == null || mc.screen != null) return;

        String code = Config.LANGUAGES[config.language][2];
        if (!code.equals(namesCode)) {
            names = ClientLanguage.loadFrom(mc.getResourceManager(), List.of(code), false);
            namesCode = code;
        }

        String text = clean(raw);
        if (text.isEmpty()) return;
        mc.player.displayClientMessage(Component.literal("Hørte: " + text), true);

        boolean match = false;
        if (config.mustStandOn) {
            var state = mc.level.getBlockState(mc.player.getOnPos());
            match = !state.isAir() && said(text, state.getBlock());
        } else {
            for (Block b : BuiltInRegistries.BLOCK) {
                if (!b.defaultBlockState().isAir() && said(text, b)) {
                    match = true;
                    break;
                }
            }
        }
        if (!match) return;

        UUID id = mc.player.getUUID();
        server.execute(() -> {
            var player = server.getPlayerList().getPlayer(id);
            if (player != null) ChunkRemover.start(player, config);
        });
    }
}
