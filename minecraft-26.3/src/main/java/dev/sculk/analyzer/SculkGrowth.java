package dev.sculk.analyzer;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Map;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.util.*;
import net.minecraft.world.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.server.level.ServerLevel;

/** Bounded, additive surface growth. No conversion of existing blocks, even player-placed stone. */
final class SculkGrowth {
    private static final Map<ServerLevel,SculkGrowth> WORLDS = new WeakHashMap<>();
    private static final int CAPACITY = 512;
    private static SpreadRules rules = SpreadRules.DEFAULT;
    private final ArrayDeque<BlockPos> queue = new ArrayDeque<>();
    private final HashSet<BlockPos> known = new HashSet<>();
    private double credit;

    static void register() {
        rules = SpreadRules.read(FabricLoader.getInstance().getConfigDir().resolve("sculk_analyzer.properties"));
        ServerTickEvents.END_LEVEL_TICK.register(world -> {
            if (!rules.enabled() || world.dimension() != Level.OVERWORLD) return;
            if (!world.players().isEmpty()) WORLDS.computeIfAbsent(world, w -> new SculkGrowth()).tick(world);
        });
    }

    static void seed(ServerLevel world, BlockPos pos) {
        if (rules.enabled() && world.dimension() == Level.OVERWORLD)
            WORLDS.computeIfAbsent(world, w -> new SculkGrowth()).offer(pos);
    }

    int pendingCount() { return queue.size(); }

    void offer(BlockPos pos) {
        if (known.add(pos)) {
            if (queue.size() == CAPACITY) known.remove(queue.removeFirst());
            queue.addLast(pos);
        }
    }

    void tick(ServerLevel world) {
        long dayTime = world.getOverworldClockTime();
        double rate = rules.rate(dayTime);
        if (rate == 0) { credit = 0; return; }
        var players = world.players();
        var random = world.getRandom();
        credit = Math.min(1 + rate, credit + rate);
        int checks = rules.checksPerTick();
        if (credit >= 1 && !queue.isEmpty()) {
            checks--;
            credit -= 1;
            var source = queue.removeFirst();
            known.remove(source);
            int dx = random.nextBoolean() ? 1 : -1;
            BlockPos target = random.nextBoolean() ? source.offset(dx,0,0) : source.offset(0,0,dx);
            if (FieldNetwork.loaded(world,source)) {
                Block block = world.getBlockState(source).getBlock();
                if (AnalyzerBlock.typeIndex(block) >= 0) {
                    if (block == Blocks.SCULK && random.nextBoolean()) target = target.above();
                    boolean grew = grow(world,source,target,dayTime);
                    if (grew || random.nextInt(12) != 0) offer(source);
                    if (grew) offer(target);
                }
            }
        }
        if (players.isEmpty()) return;
        // Probe only a handful of positions around one player. No section or world scans.
        for (int i=0; i<checks; i++) {
            var player = players.get(random.nextInt(players.size()));
            if (player.isSpectator()) continue;
            var pos = player.blockPosition().offset(random.nextInt(25)-12,random.nextInt(13)-8,random.nextInt(25)-12);
            if (FieldNetwork.loaded(world,pos) && AnalyzerBlock.typeIndex(world.getBlockState(pos).getBlock()) >= 0)
                offer(pos);
        }
    }

    static boolean grow(ServerLevel world, BlockPos source, BlockPos target, long dayTime) {
        int dy = target.getY() - source.getY();
        if (Math.abs(source.getX()-target.getX()) + Math.abs(source.getZ()-target.getZ()) != 1
                || dy < 0 || dy > 1 || rules.rate(dayTime) == 0 || !FieldNetwork.loaded(world,source) || !FieldNetwork.loaded(world,target)
                || !world.isInWorldBounds(target.below()) || !world.getWorldBorder().isWithinBounds(target)
                || AnalyzerBlock.typeIndex(world.getBlockState(source).getBlock()) < 0
                || !world.getBlockState(target).isAir() || world.getBlockEntity(target) != null
                || FieldNetwork.muted(world,source) || FieldNetwork.muted(world,target)) return false;
        var ground = world.getBlockState(target.below());
        if ((!ground.is(Blocks.STONE) && !ground.is(Blocks.DEEPSLATE) && !ground.is(Blocks.TUFF)
                && !ground.is(Blocks.DRIPSTONE_BLOCK)) || world.getBlockEntity(target.below()) != null) return false;
        // An edge update must never make the server request an absent neighbour.
        for (int offset : new int[]{-1,1})
            if (!FieldNetwork.loaded(world,target.offset(offset,0,0)) || !FieldNetwork.loaded(world,target.offset(0,0,offset)))
                return false;
        return world.setBlock(target,Blocks.SCULK_VEIN.defaultBlockState().setValue(BlockStateProperties.DOWN,true),
                Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }
}
