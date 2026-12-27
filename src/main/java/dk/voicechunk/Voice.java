package dk.voicechunk;

import io.github.givimad.whisperjni.WhisperContext;
import io.github.givimad.whisperjni.WhisperFullParams;
import io.github.givimad.whisperjni.WhisperJNI;
import javax.sound.sampled.*;
import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

public class Voice {
    private static final AudioFormat FORMAT = new AudioFormat(16000, 16, 1, true, false);
    public static volatile int level = 0;
    public static volatile String status = "Stoppet";

    private final Consumer<String> onText;
    private Session session;

    public Voice(Consumer<String> onText) {
        this.onText = onText;
    }

    public static List<String> microphones() {
        List<String> names = new ArrayList<>();
        names.add("");
        DataLine.Info wanted = new DataLine.Info(TargetDataLine.class, FORMAT);
        for (Mixer.Info info : AudioSystem.getMixerInfo())
            if (AudioSystem.getMixer(info).isLineSupported(wanted)) names.add(info.getName());
        return names;
    }

    public synchronized void restart(Config cfg) {
        if (session != null) session.running = false;
        session = null;
        level = 0;
        status = "Mikrofon slået fra";
        if (!cfg.micOn) return;
        session = new Session(cfg.micName, Config.LANGUAGES[cfg.language][1], cfg);
        thread(session::record, "voicechunk-mic");
        thread(session::transcribe, "voicechunk-whisper");
    }

    private static void thread(Runnable r, String name) {
        Thread t = new Thread(r, name);
        t.setDaemon(true);
        t.start();
    }

    private class Session {
        volatile boolean running = true;
        final ArrayBlockingQueue<float[]> queue = new ArrayBlockingQueue<>(2);
        final String mic, language;
        final Config cfg;

        Session(String mic, String language, Config cfg) {
            this.mic = mic;
            this.language = language;
            this.cfg = cfg;
        }

        private TargetDataLine open() throws Exception {
            for (Mixer.Info info : AudioSystem.getMixerInfo())
                if (info.getName().equals(mic))
                    return AudioSystem.getTargetDataLine(FORMAT, info);
            return AudioSystem.getTargetDataLine(FORMAT);
        }

        void record() {
            try (TargetDataLine line = open()) {
                line.open(FORMAT);
                line.start();
                byte[] buf = new byte[3200]; // 0,1 sekund
                ByteArrayOutputStream speech = new ByteArrayOutputStream();
                int silence = 0;
                while (running) {
                    int n = line.read(buf, 0, buf.length);
                    var samples = ByteBuffer.wrap(buf, 0, n).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer();
                    double sum = 0;
                    int count = samples.remaining();
                    while (samples.hasRemaining()) {
                        double s = samples.get() / 32768.0;
                        sum += s * s;
                    }
                    int now = (int) (Math.sqrt(sum / Math.max(1, count)) * 200);
                    if (running) level = now;
                    boolean loud = now >= cfg.threshold;
                    if (!loud && speech.size() == 0) continue;
                    speech.write(buf, 0, n);
                    silence = loud ? 0 : silence + 1;
                    // Stop efter 0,6 sek. stilhed eller 4 sek. tale
                    if (silence >= 6 || speech.size() >= 16000 * 2 * 4) {
                        queue.offer(toFloats(speech.toByteArray()));
                        speech.reset();
                        silence = 0;
                    }
                }
            } catch (Exception e) {
                if (running) status = "Mikrofonfejl: " + e.getMessage();
            }
        }

        private float[] toFloats(byte[] pcm) {
            var s = ByteBuffer.wrap(pcm).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer();
            // Whisper skal have mindst 1 sekunds lyd
            float[] out = new float[Math.max(s.remaining(), 20000)];
            for (int i = 0; s.hasRemaining(); i++) out[i] = s.get() / 32768f;
            return out;
        }

        void transcribe() {
            Path model = Config.dir().resolve("ggml-small.bin");
            if (!Files.exists(model)) model = Config.dir().resolve("ggml-base.bin");
            if (!Files.exists(model)) {
                status = "Sprogmodel mangler i config/voicechunk";
                return;
            }
            try {
                status = "Indlæser sprogmodel...";
                WhisperJNI.loadLibrary();
                WhisperJNI whisper = new WhisperJNI();
                try (WhisperContext ctx = whisper.init(model)) {
                    status = "Lytter";
                    while (running) {
                        float[] audio = queue.poll(200, TimeUnit.MILLISECONDS);
                        if (audio == null) continue;
                        WhisperFullParams p = new WhisperFullParams();
                        p.language = language;
                        p.printProgress = false;
                        if (whisper.full(ctx, p, audio, audio.length) != 0) continue;
                        StringBuilder text = new StringBuilder();
                        for (int i = 0; i < whisper.fullNSegments(ctx); i++)
                            text.append(whisper.fullGetSegmentText(ctx, i));
                        if (running) onText.accept(text.toString());
                    }
                }
            } catch (Throwable e) {
                status = "Talefejl: " + e.getMessage();
                e.printStackTrace();
            }
        }
    }
}
