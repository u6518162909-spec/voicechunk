package dk.voicechunk;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import java.util.ArrayDeque;

/** Fjerner ét lag (16x16) ad gangen, så spillet ikke fryser. Kører kun på servertråden. */
public class ChunkRemover {
    private record Layer(ServerLevel level, ChunkPos chunk, int y, boolean keepBedrock) { }

    private static final ArrayDeque<Layer> QUEUE = new ArrayDeque<>();
    private static final int LAYERS_PER_TICK = 40;

    public static void start(ServerPlayer player, Config cfg) {
        if (!QUEUE.isEmpty()) return;
        ServerLevel level = player.serverLevel();
        ChunkPos center = player.chunkPosition();
        int top = player.blockPosition().getY() - 1;
        int bottom = Math.max(level.getMinBuildHeight(), top - cfg.depth + 1);

        // Spiral ud fra spillerens chunk
        int x = 0, z = 0, dx = 1, dz = 0, leg = 1, steps = 0, turns = 0;
        ChunkPos[] chunks = new ChunkPos[cfg.chunks];
        for (int i = 0; i < cfg.chunks; i++) {
            chunks[i] = new ChunkPos(center.x + x, center.z + z);
            x += dx;
            z += dz;
            if (++steps == leg) {
                steps = 0;
                int old = dx;
                dx = -dz;
                dz = old;
                if (++turns % 2 == 0) leg++;
            }
        }
        for (int y = top; y >= bottom; y--)
            for (ChunkPos c : chunks)
                QUEUE.add(new Layer(level, c, y, cfg.keepBedrock));
    }

    public static void tick() {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int i = 0; i < LAYERS_PER_TICK && !QUEUE.isEmpty(); i++) {
            Layer l = QUEUE.poll();
            for (int x = 0; x < 16; x++) {
                for (int z = 0; z < 16; z++) {
                    pos.set(l.chunk.getMinBlockX() + x, l.y, l.chunk.getMinBlockZ() + z);
                    var state = l.level.getBlockState(pos);
                    if (state.isAir() || (l.keepBedrock && state.is(Blocks.BEDROCK))) continue;
                    l.level.setBlock(pos, Blocks.AIR.defaultBlockState(),
                        Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                }
            }
        }
    }

    public static void clear() {
        QUEUE.clear();
    }
}
