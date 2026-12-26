package com.stashlarper;

import net.minecraft.block.*;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.enums.ChestType;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.item.Item;
import net.minecraft.storage.NbtReadView;
import net.minecraft.util.ErrorReporter;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.item.ItemStack;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.state.property.Properties;
import net.minecraft.state.property.Property;
import net.minecraft.util.BlockMirror;
import net.minecraft.util.BlockRotation;
import java.nio.file.Path;
import net.minecraft.nbt.*;
import net.minecraft.registry.Registries;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

import java.util.*;

/** Everything here only changes what YOUR game shows. */
public class FakeBase {
    private static final int FLAGS = Block.NOTIFY_LISTENERS | Block.FORCE_STATE;
    private static final Map<BlockPos, BlockState> fake = new HashMap<>();
    private static final Map<BlockPos, BlockState> original = new HashMap<>();
    private static final Map<BlockPos, List<ItemStack>> chests = new HashMap<>();
    private static final Map<BlockPos, NbtCompound> data = new HashMap<>();
    private static final Set<ItemStack> fakeItems = Collections.newSetFromMap(new WeakHashMap<>());
    private static final Deque<BlockPos> queue = new ArrayDeque<>();
    private static ClientWorld world;
    private static BlockPos mining;
    private static float progress;
    private static int cooldown, timer;

    public static boolean isFake(BlockPos pos) { return original.containsKey(pos); }
    public static boolean isFake(ItemStack s) {
        for (ItemStack f : fakeItems) if (f == s) return !s.isEmpty();
        return false;
    }

    private static final Set<BlockPos> mined = new HashSet<>();
    private static int perTick = 20000;

    public static String place() {
        MinecraftClient mc = MinecraftClient.getInstance();
        String server = mc.getCurrentServerEntry() != null ? mc.getCurrentServerEntry().address
                : mc.getServer() != null ? mc.getServer().getSaveProperties().getLevelName() : "?";
        return server + "|" + mc.world.getRegistryKey().getValue();
    }

    public static Config.Base lastBase() {
        String here = place();
        for (int i = Config.c.bases.size() - 1; i >= 0; i--)
            if (Config.c.bases.get(i).place.equals(here)) return Config.c.bases.get(i);
        return null;
    }

    /** Adds a new base centred on the player. */
    public static void add(Path file) {
        MinecraftClient mc = MinecraftClient.getInstance();
        Config.Base b = new Config.Base();
        b.file = file.toString();
        b.place = place();
        BlockPos me = mc.player.getBlockPos();
        b.x = me.getX(); b.y = me.getY(); b.z = me.getZ();
        Config.c.bases.add(b);
        rebuild(true);
        Config.save();
    }

    /** Removes the blocks and draws every saved base for this world again. */
    public static void rebuild(boolean animate) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null) return;
        restore();
        world = mc.world;
        String here = place();
        for (Config.Base base : Config.c.bases) {
            if (!base.place.equals(here)) continue;
            try { put(base); }
            catch (Exception e) { Hud.notify("Could not load a base: " + e.getMessage()); }
        }
        mined.forEach(fake::remove);
        List<BlockPos> order = new ArrayList<>(fake.keySet());
        int mode = animate ? Config.c.appear : 0;
        if (mode == 1) order.sort(Comparator.comparingInt(BlockPos::getY));
        if (mode == 2) Collections.shuffle(order);
        perTick = mode == 0 ? 20000 : Math.max(1, order.size() / 60);
        queue.addAll(order);
    }

    private static void put(Config.Base base) throws Exception {
        Schematic s = Schematic.load(Path.of(base.file));
        BlockMirror mirror = base.mirror ? BlockMirror.FRONT_BACK : BlockMirror.NONE;
        BlockRotation turn = BlockRotation.values()[Math.floorMod(base.turns, 4)];
        int minX = Integer.MAX_VALUE, minY = minX, minZ = minX, maxX = Integer.MIN_VALUE, maxZ = maxX;
        for (BlockPos p : s.blocks.keySet()) {
            minX = Math.min(minX, p.getX()); maxX = Math.max(maxX, p.getX());
            minY = Math.min(minY, p.getY());
            minZ = Math.min(minZ, p.getZ()); maxZ = Math.max(maxZ, p.getZ());
        }
        BlockPos centre = new BlockPos((minX + maxX) / 2, minY, (minZ + maxZ) / 2);
        BlockPos at = new BlockPos(base.x, base.y, base.z);
        s.blocks.forEach((p, state) -> {
            BlockPos w = turned(p.subtract(centre), base.mirror, turn).add(at);
            fake.put(w, state.mirror(mirror).rotate(turn));
        });
        s.data.forEach((p, nbt) -> {
            BlockPos w = turned(p.subtract(centre), base.mirror, turn).add(at);
            data.put(w, nbt);
            if (nbt.contains("Items") && !chests.containsKey(w))
                chests.put(w, readItems(nbt.getListOrEmpty("Items")));
        });
    }

    private static BlockPos turned(BlockPos p, boolean mirror, BlockRotation turn) {
        if (mirror) p = new BlockPos(-p.getX(), p.getY(), p.getZ());
        return p.rotate(turn);
    }

    public static void move(int dx, int dy, int dz, int turns, boolean flip) {
        Config.Base b = lastBase();
        if (b == null) return;
        b.x += dx; b.y += dy; b.z += dz; b.turns += turns;
        if (flip) b.mirror = !b.mirror;
        mined.clear(); chests.clear();
        rebuild(false);
        Config.save();
    }

    public static void removeAll() {
        if (MinecraftClient.getInstance().world == null) return;
        String here = place();
        Config.c.bases.removeIf(b -> b.place.equals(here));
        restore();
        chests.clear(); mined.clear();
        clearItems();
        Config.save();
    }

    /** Forget everything when leaving a world. */
    public static void forget() {
        fake.clear(); original.clear(); chests.clear(); data.clear(); queue.clear(); mined.clear();
        fakeItems.clear();
        mining = null; world = null;
    }

    private static List<ItemStack> randomLoot() {
        List<ItemStack> pool = new ArrayList<>();
        for (String part : Config.c.loot.split(",")) {
            String[] bits = part.trim().split(":");
            try {
                Item item = Registries.ITEM.get(Identifier.of("minecraft", bits[0].trim()));
                ItemStack stack = new ItemStack(item);
                int n = bits.length > 1 ? Integer.parseInt(bits[1].trim()) : 1;
                stack.setCount(Math.max(1, Math.min(n, stack.getMaxCount())));
                if (!stack.isEmpty()) pool.add(stack);
            } catch (Exception ignored) { }
        }
        List<ItemStack> out = new ArrayList<>(Collections.nCopies(27, ItemStack.EMPTY));
        if (pool.isEmpty()) return out;
        Random r = new Random();
        for (int i = 0; i < Math.min(27, Config.c.fillSlots); i++) out.set(i, pool.get(r.nextInt(pool.size())).copy());
        Collections.shuffle(out);
        return out;
    }

    /** Opens or closes a fake door, trapdoor, gate or lever. */
    public static boolean toggle(BlockPos pos) {
        if (!Config.c.doors) return false;
        BlockState state = world.getBlockState(pos);
        Property<Boolean> prop = state.contains(Properties.OPEN) ? Properties.OPEN
                : state.getBlock() instanceof LeverBlock ? Properties.POWERED : null;
        if (prop == null || container(pos) != null) return false;
        set(pos, state.cycle(prop));
        if (state.getBlock() instanceof DoorBlock) {
            BlockPos other = state.get(DoorBlock.HALF) == DoubleBlockHalf.LOWER ? pos.up() : pos.down();
            if (isFake(other)) set(other, world.getBlockState(other).cycle(prop));
        }
        return true;
    }

    private static void set(BlockPos pos, BlockState state) {
        fake.put(pos.toImmutable(), state);
        world.setBlockState(pos, state, FLAGS);
    }

    private static List<ItemStack> readItems(NbtList list) {
        List<ItemStack> out = new ArrayList<>(Collections.nCopies(27, ItemStack.EMPTY));
        for (NbtElement e : list) {
            NbtCompound c = (NbtCompound) e;
            int slot = c.getByte("Slot", (byte) 0) & 255;
            ItemStack stack = ItemStack.CODEC.parse(world.getRegistryManager().getOps(NbtOps.INSTANCE), c).result().orElseGet(() -> {
                Identifier id = Identifier.tryParse(c.getString("id", "")); // older schematics
                int count = c.getInt("count", c.getByte("Count", (byte) 1));
                return id == null ? ItemStack.EMPTY : new ItemStack(Registries.ITEM.get(id), Math.max(1, count));
            });
            if (slot < 27) out.set(slot, stack);
        }
        return out;
    }

    private static void apply(BlockPos pos) {
        if (!world.isChunkLoaded(pos.getX() >> 4, pos.getZ() >> 4)) return;
        BlockState want = fake.get(pos), now = world.getBlockState(pos);
        if (want == null || now == want) return;
        original.put(pos, now);
        world.setBlockState(pos, want, FLAGS);
        BlockEntity be = world.getBlockEntity(pos);
        if (be != null && data.containsKey(pos)) {
            try { be.read(NbtReadView.create(ErrorReporter.EMPTY, world.getRegistryManager(), data.get(pos))); } catch (Exception ignored) { }
        }
    }

    private static void restore() {
        stopMining();
        if (world != null && world == MinecraftClient.getInstance().world)
            original.forEach((p, st) -> world.setBlockState(p, st, FLAGS));
        fake.clear(); original.clear(); data.clear(); queue.clear();
    }

    public static void clearItems() {
        var player = MinecraftClient.getInstance().player;
        if (player != null)
            for (int i = 0; i < player.getInventory().size(); i++)
                if (isFake(player.getInventory().getStack(i))) player.getInventory().setStack(i, ItemStack.EMPTY);
        fakeItems.clear();
    }

    public static void tick(MinecraftClient mc) {
        if (cooldown > 0) cooldown--;
        if (world != null && mc.world != world) forget();
        if (mc.world == null || mc.player == null) return;
        if (world == null) {
            if (Config.c.remember && mc.player.age > 40) rebuild(false);
            return;
        }
        if (fake.isEmpty()) return;
        // Gently put blocks back if the game refreshed a chunk.
        if (queue.isEmpty() && ++timer >= 40) { timer = 0; queue.addAll(fake.keySet()); }
        for (int i = 0; i < perTick && !queue.isEmpty(); i++) apply(queue.poll());
        if (queue.isEmpty()) perTick = 20000;
    }

    /** Called while you hold left click on a fake block. */
    public static void mine(BlockPos pos) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (cooldown > 0) return;
        if (!pos.equals(mining)) { stopMining(); mining = pos.toImmutable(); }
        BlockState state = world.getBlockState(pos);
        boolean creative = mc.player.isCreative();
        progress += creative ? 1 : state.calcBlockBreakingDelta(mc.player, world, pos);
        if (progress < 1) {
            world.setBlockBreakingInfo(mc.player.getId(), mining, (int) (progress * 10));
            return;
        }
        BlockPos done = mining;
        stopMining();
        var sound = state.getSoundGroup();
        if (Config.c.breakSounds) world.playSound(mc.player, done, sound.getBreakSound(), SoundCategory.BLOCKS, 1f, 0.8f);
        if (Config.c.particles) for (int i = 0; i < 24; i++)
            world.addParticleClient(new BlockStateParticleEffect(ParticleTypes.BLOCK, state),
                    done.getX() + Math.random(), done.getY() + Math.random(), done.getZ() + Math.random(), 0, 0, 0);
        List<ItemStack> inside = chests.remove(done);
        if (inside != null) inside.forEach(s -> give(s.copy()));
        give(new ItemStack(state.getBlock()));
        fake.remove(done);
        mined.add(done);
        data.remove(done);
        BlockState before = original.remove(done);
        world.setBlockState(done, before == null ? Blocks.AIR.getDefaultState() : before, FLAGS);
        cooldown = creative ? 5 : 2;
    }

    public static void stopMining() {
        if (mining != null && world != null)
            world.setBlockBreakingInfo(MinecraftClient.getInstance().player.getId(), mining, -1);
        mining = null;
        progress = 0;
    }

    /** Puts a look-alike item in your inventory. */
    public static void give(ItemStack stack) {
        if (stack.isEmpty()) return;
        var inv = MinecraftClient.getInstance().player.getInventory();
        for (int i = 0; i < 36; i++) {
            ItemStack s = inv.getStack(i);
            if (isFake(s) && ItemStack.areItemsAndComponentsEqual(s, stack)
                    && s.getCount() + stack.getCount() <= s.getMaxCount()) {
                s.increment(stack.getCount());
                return;
            }
        }
        for (int i = 0; i < 36; i++) {
            if (inv.getStack(i).isEmpty()) {
                inv.setStack(i, stack);
                fakeItems.add(stack);
                return;
            }
        }
    }

    /** Returns the fake chest contents (both halves for a double chest), or null. */
    public static List<List<ItemStack>> container(BlockPos pos) {
        BlockState state = fake.get(pos);
        if (state == null) return null;
        Block b = state.getBlock();
        if (!(b instanceof ChestBlock || b instanceof BarrelBlock || b instanceof ShulkerBoxBlock)) return null;
        List<List<ItemStack>> out = new ArrayList<>();
        if (Config.c.chestLoot && (!chests.containsKey(pos) || chests.get(pos).stream().allMatch(ItemStack::isEmpty))
                && !data.containsKey(pos)) chests.put(pos, randomLoot());
        out.add(chests.computeIfAbsent(pos, p -> new ArrayList<>(Collections.nCopies(27, ItemStack.EMPTY))));
        if (b instanceof ChestBlock && state.get(ChestBlock.CHEST_TYPE) != ChestType.SINGLE) {
            BlockPos other = pos.offset(ChestBlock.getFacing(state));
            if (isFake(other)) out.add(chests.computeIfAbsent(other, p -> new ArrayList<>(Collections.nCopies(27, ItemStack.EMPTY))));
            if (state.get(ChestBlock.CHEST_TYPE) == ChestType.LEFT) Collections.reverse(out);
        }
        return out;
    }
}
