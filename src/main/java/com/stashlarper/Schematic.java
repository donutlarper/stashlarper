package com.stashlarper;

import net.minecraft.block.BlockState;
import net.minecraft.nbt.*;
import net.minecraft.registry.Registries;
import net.minecraft.util.math.BlockPos;

import java.io.IOException;
import java.nio.file.Path;
import java.util.*;

/** Reads a .litematic file. */
public class Schematic {
    public final Map<BlockPos, BlockState> blocks = new HashMap<>();
    public final Map<BlockPos, NbtCompound> data = new HashMap<>();

    public static Schematic load(Path file) throws IOException {
        NbtCompound regions = NbtIo.readCompressed(file, NbtSizeTracker.ofUnlimitedBytes()).getCompoundOrEmpty("Regions");
        Schematic s = new Schematic();
        for (String name : regions.getKeys()) s.readRegion(regions.getCompoundOrEmpty(name));
        if (s.blocks.isEmpty()) throw new IOException("No blocks found");
        return s;
    }

    private static BlockPos vec(NbtCompound c) {
        return new BlockPos(c.getInt("x", 0), c.getInt("y", 0), c.getInt("z", 0));
    }

    private void readRegion(NbtCompound r) throws IOException {
        BlockPos pos = vec(r.getCompoundOrEmpty("Position")), size = vec(r.getCompoundOrEmpty("Size"));
        int sx = Math.abs(size.getX()), sy = Math.abs(size.getY()), sz = Math.abs(size.getZ());
        if ((long) sx * sy * sz > 4_000_000L) throw new IOException("Schematic is too big");
        // Negative sizes mean the region extends backwards from its position.
        BlockPos min = pos.add(Math.min(0, size.getX() + 1), Math.min(0, size.getY() + 1), Math.min(0, size.getZ() + 1));

        List<BlockState> palette = new ArrayList<>();
        for (NbtElement e : r.getListOrEmpty("BlockStatePalette"))
            palette.add(NbtHelper.toBlockState(Registries.BLOCK, (NbtCompound) e));

        long[] longs = r.getLongArray("BlockStates").orElse(new long[0]);
        int bits = Math.max(2, 32 - Integer.numberOfLeadingZeros(palette.size() - 1));
        long mask = (1L << bits) - 1;
        for (int i = 0; i < sx * sy * sz; i++) {
            long bit = (long) i * bits;
            int at = (int) (bit >>> 6), off = (int) (bit & 63);
            long v = longs[at] >>> off;
            if (off + bits > 64) v |= longs[at + 1] << (64 - off);
            BlockState state = palette.get((int) (v & mask));
            if (!state.isAir()) blocks.put(min.add(i % sx, i / (sx * sz), (i / sx) % sz), state);
        }
        for (NbtElement e : r.getListOrEmpty("TileEntities"))
            data.put(min.add(vec((NbtCompound) e)), (NbtCompound) e);
    }
}
