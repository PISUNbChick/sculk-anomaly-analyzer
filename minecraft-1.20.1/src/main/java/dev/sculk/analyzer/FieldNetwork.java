package dev.sculk.analyzer;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerBlockEntityEvents;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.*;
import net.minecraft.block.entity.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.registry.*;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.Properties;
import net.minecraft.text.Text;
import net.minecraft.util.*;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.*;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.*;

/** Server-thread index. Never retain a world in the values or ask a remote chunk to load. */
class FieldNetwork extends BlockWithEntity {
    private static final java.util.Map<Direction,VoxelShape> STATION_SHAPES = OrientedShapes.fromNorth(
            new double[]{0,0,.75,16,3,15.25},
            new double[]{1,3,1.5,15,4,14},
            new double[]{.5,4,4.875,15.5,15.125,12},
            new double[]{1.5,4.5,12,14.5,14.5,14},
            new double[]{3,5,14,13,13.5,15.25});
    private static final java.util.Map<Direction,VoxelShape> MODEL_SHAPES = OrientedShapes.fromNorth(
            new double[]{2.66667,0,2.66667,13.33333,2.0,13.33333},
            new double[]{3.73333,1.33333,3.33333,12.66667,14.66667,12.66667},
            new double[]{3.33333,14.66667,3.33333,12.66667,16,12.66667});
    static final int LINK = 64, SHIELD = 8;
    static final net.minecraft.state.property.BooleanProperty TALL=net.minecraft.state.property.BooleanProperty.of("tall");
    static DamperTop TOP;
    static FieldNetwork STATION, DAMPER;
    static BlockEntityType<Node> NODE;
    private static final Map<ServerWorld,Index> WORLDS = new WeakHashMap<>();
    private record Cell(int x, int z) {
        Cell(BlockPos p) { this(p.getX() >> 4, p.getZ() >> 4); }
    }

    private static final class Index {
        final Map<Cell,Set<BlockPos>> sensors = new HashMap<>(), dampers = new HashMap<>();

        void update(BlockEntity entity, boolean add) {
            Block block = entity.getCachedState().getBlock();
            if (block != SeismographBlock.SENSOR && block != DAMPER) return;
            var map = block == DAMPER ? dampers : sensors;
            var pos = entity.getPos();
            Cell cell = new Cell(pos);
            if (add) map.computeIfAbsent(cell, k -> new HashSet<>()).add(pos);
            else {
                var entries = map.get(cell);
                if (entries != null && entries.remove(pos) && entries.isEmpty()) map.remove(cell);
            }
        }
    }

    static List<Item> register() {
        var station = new Identifier("sculk_analyzer", "monitoring_station");
        var damper = new Identifier("sculk_analyzer", "vibration_suppressor");
        STATION = Registry.register(Registries.BLOCK, station, new FieldNetwork(
                AbstractBlock.Settings.copy(Blocks.IRON_BLOCK).strength(2).nonOpaque().luminance(s -> 3)));
        DAMPER = Registry.register(Registries.BLOCK, damper, new Damper(
                AbstractBlock.Settings.copy(Blocks.IRON_BLOCK).strength(2).nonOpaque().luminance(s -> s.get(Properties.LIT) ? 5 : 0).pistonBehavior(net.minecraft.block.piston.PistonBehavior.BLOCK)));
        TOP=Registry.register(Registries.BLOCK,new Identifier("sculk_analyzer","vibration_suppressor_top"),new DamperTop());
        NODE = Registry.register(Registries.BLOCK_ENTITY_TYPE, station,
                BlockEntityType.Builder.create(Node::new, STATION, DAMPER).build(null));
        ServerBlockEntityEvents.BLOCK_ENTITY_LOAD.register((entity, world) -> {
            if (entity instanceof Node || entity instanceof SeismographBlock.Recorder)
                WORLDS.computeIfAbsent(world, w -> new Index()).update(entity, true);
            else if (AnalyzerBlock.typeIndex(entity.getCachedState().getBlock()) >= 0)
                SculkGrowth.seed(world, entity.getPos());
        });
        ServerBlockEntityEvents.BLOCK_ENTITY_UNLOAD.register((entity, world) -> {
            var index = WORLDS.get(world);
            if (index != null && (entity instanceof Node || entity instanceof SeismographBlock.Recorder))
                index.update(entity, false);
        });
        return List.of(Registry.register(Registries.ITEM, station, new BlockItem(STATION, new Item.Settings())),
                Registry.register(Registries.ITEM, damper, new BlockItem(DAMPER, new Item.Settings())));
    }

    static final class Node extends BlockEntity {
        Node(BlockPos pos, BlockState state) { super(NODE, pos, state); }
    }

    private FieldNetwork(Settings settings) {
        super(settings);
        setDefaultState(getDefaultState().with(Properties.HORIZONTAL_FACING,Direction.NORTH).with(Properties.LIT,true));
    }
    @Override protected void appendProperties(StateManager.Builder<Block,BlockState> builder) {
        builder.add(Properties.HORIZONTAL_FACING,Properties.LIT);
    }
    @Override public BlockState getPlacementState(ItemPlacementContext ctx) {
        return getDefaultState().with(Properties.HORIZONTAL_FACING,ctx.getHorizontalPlayerFacing().getOpposite());
    }
    @Override public VoxelShape getOutlineShape(BlockState state,BlockView world,BlockPos pos,ShapeContext ctx) {
        return this == DAMPER ? MODEL_SHAPES.get(state.get(Properties.HORIZONTAL_FACING)) : STATION_SHAPES.get(state.get(Properties.HORIZONTAL_FACING));
    }
    @Override public BlockRenderType getRenderType(BlockState state) { return BlockRenderType.MODEL; }
    @Override public BlockEntity createBlockEntity(BlockPos pos,BlockState state) { return new Node(pos,state); }

    static boolean loaded(ServerWorld world, BlockPos pos) {
        return world.isInBuildLimit(pos) && world.getChunkManager().getWorldChunk(pos.getX()>>4,pos.getZ()>>4) != null;
    }

    private static long distance(BlockPos a, BlockPos b) {
        long x = a.getX()-b.getX(), y = a.getY()-b.getY(), z = a.getZ()-b.getZ();
        return x*x + y*y + z*z;
    }

    static boolean muted(ServerWorld world, BlockPos center) {
        var index = WORLDS.get(world);
        if (index == null || index.dampers.isEmpty()) return false;
        int checked = 0;
        for (int x=(center.getX()-SHIELD)>>4; x<=(center.getX()+SHIELD)>>4; x++)
            for (int z=(center.getZ()-SHIELD)>>4; z<=(center.getZ()+SHIELD)>>4; z++) {
                for (BlockPos pos : index.dampers.getOrDefault(new Cell(x,z), Set.of())) {
                    if (++checked > 128) return true; // Fail closed in overloaded cells.
                    if (distance(center,pos) > SHIELD*SHIELD || !loaded(world,pos)) continue;
                    var state = world.getBlockState(pos);
                    if (state.isOf(DAMPER) && state.get(Properties.LIT)) return true;
                }
            }
        return false;
    }

    static List<Text> report(ServerWorld world, BlockPos station) {
        var index = WORLDS.get(world);
        var candidates = new ArrayList<BlockPos>();
        int checked = 0;
        if (index != null) {
            cells:
            for (int x=(station.getX()-LINK)>>4; x<=(station.getX()+LINK)>>4; x++)
                for (int z=(station.getZ()-LINK)>>4; z<=(station.getZ()+LINK)>>4; z++)
                    for (BlockPos pos : index.sensors.getOrDefault(new Cell(x,z), Set.of())) {
                        if (++checked > 512) break cells;
                        if (distance(station,pos) <= LINK*LINK) candidates.add(pos);
                    }
        }
        candidates.sort(Comparator.comparingLong(p -> distance(station,p)));
        var pages = new ArrayList<Text>();
        for (var pos : candidates) {
            if (pages.size() == 8) break;
            if (!loaded(world,pos) || !world.getBlockState(pos).isOf(SeismographBlock.SENSOR)
                    || !(world.getBlockEntity(pos) instanceof SeismographBlock.Recorder recorder)) continue;
            var snap = recorder.snapshot();
            String event = snap.event().substring(snap.event().indexOf(':')+1);
            var label = event.isEmpty() ? Text.translatable("network.sculk_analyzer.waiting")
                    : Text.translatableWithFallback("seismograph.sculk_analyzer.event."+event,event.replace('_',' '));
            pages.add(Text.translatable("network.sculk_analyzer.report", pages.size()+1, pos.toShortString(),
                    snap.count(), label, snap.history()[SeismographBlock.SAMPLES-1],
                    Text.translatable("network.sculk_analyzer."+(muted(world,pos) ? "muted" : "live"))));
        }
        if (pages.isEmpty()) pages.add(Text.translatable("network.sculk_analyzer.empty", LINK));
        return pages;
    }

    @Override public ActionResult onUse(BlockState state,World world,BlockPos pos,PlayerEntity player,Hand hand,BlockHitResult hit) {
        if (world instanceof ServerWorld server && player instanceof ServerPlayerEntity user && !player.isSpectator()) {
            if (this == DAMPER) {
                boolean on = !state.get(Properties.LIT);
                toggle(world,pos,state);
                if(on) JournalItem.record(player,ResearchProgress.CONTAINMENT,
                    Text.translatable("research.sculk_analyzer.report.containment",pos.toShortString()));
                player.sendMessage(Text.translatable("network.sculk_analyzer."+(on ? "on" : "off")),true);
            } else if (ServerPlayNetworking.canSend(user, JournalItem.OPEN)) {
                var pages = report(server,pos);
                if(!pages.isEmpty() && JournalItem.pageKey(pages.get(0)).equals("network.sculk_analyzer.report"))
                    JournalItem.record(player,ResearchProgress.NETWORK,pages.get(0));
                var buf = PacketByteBufs.create();
                buf.writeVarInt(pages.size());
                for (Text page : pages) buf.writeText(page);
                ServerPlayNetworking.send(user,JournalItem.OPEN,buf);
            }
        }
        return ActionResult.success(world.isClient);
    }

    static BlockState topState(BlockState state) {
        return TOP.getDefaultState().with(Properties.HORIZONTAL_FACING,state.get(Properties.HORIZONTAL_FACING))
                .with(Properties.LIT,state.get(Properties.LIT));
    }
    static boolean paired(BlockState state) {
        return state.isOf(DAMPER) && state.get(TALL);
    }
    static void toggle(World world,BlockPos pos,BlockState state) {
        var next=state.with(Properties.LIT,!state.get(Properties.LIT));
        world.setBlockState(pos,next,Block.NOTIFY_ALL);
        if(paired(state) && world.getBlockState(pos.up()).isOf(TOP))
            world.setBlockState(pos.up(),topState(next),Block.NOTIFY_ALL);
    }
    private static final class Damper extends FieldNetwork {
        Damper(Settings settings) {
            super(settings);
            setDefaultState(getDefaultState().with(TALL,false));
        }
        @Override protected void appendProperties(StateManager.Builder<Block,BlockState> builder) {
            super.appendProperties(builder);
            builder.add(TALL);
        }
        static boolean roomAbove(World world,BlockPos pos,Direction facing){
            BlockPos top=pos.up();
            return (!(world instanceof ServerWorld server) || loaded(server,top))
                && world.isInBuildLimit(top)&&world.getBlockState(top).isAir()
                && world.doesNotIntersectEntities(null,DamperTop.SHAPES.get(facing).offset(top.getX(),top.getY(),top.getZ()))
                && world.doesNotIntersectEntities(null,MODEL_SHAPES.get(facing).offset(pos.getX(),pos.getY(),pos.getZ()));
        }
        @Override public BlockState getPlacementState(ItemPlacementContext ctx){
            Direction facing=ctx.getHorizontalPlayerFacing().getOpposite();
            return roomAbove(ctx.getWorld(),ctx.getBlockPos(),facing)?getDefaultState().with(Properties.HORIZONTAL_FACING,facing):null;
        }
        @Override public void onPlaced(World world,BlockPos pos,BlockState state,net.minecraft.entity.LivingEntity placer,ItemStack stack){
            if(!world.isClient && roomAbove(world,pos,state.get(Properties.HORIZONTAL_FACING))){
                if(world.setBlockState(pos.up(),topState(state),Block.NOTIFY_ALL))
                    world.setBlockState(pos,state.with(TALL,true),Block.NOTIFY_ALL);
            }
        }
        @Override public BlockState rotate(BlockState state,BlockRotation rotation){return state.with(Properties.HORIZONTAL_FACING,rotation.rotate(state.get(Properties.HORIZONTAL_FACING)));}
        @Override public BlockState mirror(BlockState state,BlockMirror mirror){return rotate(state,mirror.getRotation(state.get(Properties.HORIZONTAL_FACING)));}
        @Override public void onStateReplaced(BlockState state,World world,BlockPos pos,BlockState next,boolean moved){
            if(!world.isClient && !next.isOf(this) && state.get(TALL) && world.getBlockState(pos.up()).isOf(TOP))
                world.setBlockState(pos.up(),Blocks.AIR.getDefaultState(),Block.NOTIFY_ALL);
            super.onStateReplaced(state,world,pos,next,moved);
        }
    }
}
