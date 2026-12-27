package dk.voicechunk;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import java.util.List;
import java.util.function.Supplier;

public class SettingsScreen extends Screen {
    private static final int[] CHUNKS = {1, 2, 4, 9, 16, 25};
    private static final int[] DEPTHS = {16, 32, 64, 128, 384};
    private static final int[] THRESHOLDS = {1, 2, 3, 5, 8, 12, 20, 30};
    private List<String> mics;
    private int row;

    public SettingsScreen() {
        super(Component.literal("Voice Chunk"));
    }

    private static int next(int[] values, int current) {
        for (int v : values) if (v > current) return v;
        return values[0];
    }

    private void option(Supplier<String> label, Runnable click) {
        addRenderableWidget(Button.builder(Component.literal(label.get()), b -> {
            click.run();
            b.setMessage(Component.literal(label.get()));
        }).bounds(width / 2 - 130, 30 + row++ * 21, 260, 20).build());
    }

    @Override
    protected void init() {
        Config c = VoiceChunk.config;
        mics = Voice.microphones();
        row = 0;
        option(() -> "Antal chunks: " + c.chunks, () -> c.chunks = next(CHUNKS, c.chunks));
        option(() -> "Dybde: " + c.depth + " blokke", () -> c.depth = next(DEPTHS, c.depth));
        option(() -> "Sprog: " + Config.LANGUAGES[c.language][0],
            () -> c.language = (c.language + 1) % Config.LANGUAGES.length);
        option(() -> c.mustStandOn ? "Ord: blokken du står på" : "Ord: enhver blok",
            () -> c.mustStandOn = !c.mustStandOn);
        option(() -> "Behold bedrock: " + (c.keepBedrock ? "ja" : "nej"),
            () -> c.keepBedrock = !c.keepBedrock);
        option(() -> "Mikrofon: " + (c.micOn ? "til" : "fra"), () -> {
            c.micOn = !c.micOn;
            VoiceChunk.voice.restart(c);
        });
        option(() -> font.plainSubstrByWidth("Enhed: " + (c.micName.isEmpty() ? "Standard" : c.micName), 250), () -> {
            c.micName = mics.get((mics.indexOf(c.micName) + 1) % mics.size());
            VoiceChunk.voice.restart(c);
        });
        option(() -> "Stemmetærskel: " + c.threshold, () -> c.threshold = next(THRESHOLDS, c.threshold));
        option(() -> "Færdig", this::onClose);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        g.drawCenteredString(font, title, width / 2, 12, 0xFFFFFF);
        int y = 30 + row * 21 + 4;
        boolean loud = Voice.level >= VoiceChunk.config.threshold;
        g.drawCenteredString(font, "Niveau: " + Voice.level + "  |  " + Voice.status,
            width / 2, y, loud ? 0x55FF55 : 0xAAAAAA);
    }

    @Override
    public void onClose() {
        VoiceChunk.config.save();
        VoiceChunk.voice.restart(VoiceChunk.config);
        super.onClose();
    }
}
