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
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** Server-thread index. Never retain a world in the values or ask a remote chunk to load. */
class FieldNetwork extends BaseEntityBlock {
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
    static final net.minecraft.world.level.block.state.properties.BooleanProperty TALL=net.minecraft.world.level.block.state.properties.BooleanProperty.create("tall");
    static DamperTop TOP;
    static FieldNetwork STATION, DAMPER;
    private final boolean suppressor;
    static BlockEntityType<Node> NODE;
    private static final Map<ServerLevel,Index> WORLDS = new WeakHashMap<>();
    private record Cell(int x, int z) {
        Cell(BlockPos p) { this(p.getX() >> 4, p.getZ() >> 4); }
    }

    private static final class Index {
        final Map<Cell,Set<BlockPos>> sensors = new HashMap<>(), dampers = new HashMap<>();

        void update(BlockEntity entity, boolean add) {
            Block block = entity.getBlockState().getBlock();
            if (block != SeismographBlock.SENSOR && block != DAMPER) return;
            var map = block == DAMPER ? dampers : sensors;
            var pos = entity.getBlockPos();
            Cell cell = new Cell(pos);
            if (add) map.computeIfAbsent(cell, k -> new HashSet<>()).add(pos);
            else {
                var entries = map.get(cell);
                if (entries != null && entries.remove(pos) && entries.isEmpty()) map.remove(cell);
            }
        }
    }

    static List<Item> register() {
        var station = Identifier.fromNamespaceAndPath("sculk_analyzer", "monitoring_station");
        var damper = Identifier.fromNamespaceAndPath("sculk_analyzer", "vibration_suppressor");
        STATION = Registry.register(BuiltInRegistries.BLOCK, station, new FieldNetwork(
                AnalyzerMod.blockProps(station).strength(2).noOcclusion().lightLevel(s -> 3), false));
        DAMPER = Registry.register(BuiltInRegistries.BLOCK, damper, new Damper(
                AnalyzerMod.blockProps(damper).pushReaction(net.minecraft.world.level.material.PushReaction.IMMOVEABLE).strength(2).noOcclusion().lightLevel(s -> s.getValue(BlockStateProperties.LIT) ? 5 : 0)));
        TOP=Registry.register(BuiltInRegistries.BLOCK,Identifier.fromNamespaceAndPath("sculk_analyzer","vibration_suppressor_top"),new DamperTop());
        NODE = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, station,
                new BlockEntityType<>(Node::new, Set.of(STATION, DAMPER)));
        ServerBlockEntityEvents.BLOCK_ENTITY_LOAD.register((entity, world) -> {
            if (entity instanceof Node || entity instanceof SeismographBlock.Recorder)
                WORLDS.computeIfAbsent(world, w -> new Index()).update(entity, true);
            else if (AnalyzerBlock.typeIndex(entity.getBlockState().getBlock()) >= 0)
                SculkGrowth.seed(world, entity.getBlockPos());
        });
        ServerBlockEntityEvents.BLOCK_ENTITY_UNLOAD.register((entity, world) -> {
            var index = WORLDS.get(world);
            if (index != null && (entity instanceof Node || entity instanceof SeismographBlock.Recorder))
                index.update(entity, false);
        });
        return List.of(Registry.register(BuiltInRegistries.ITEM, station, new BlockItem(STATION, AnalyzerMod.itemProps(station).useBlockDescriptionPrefix())),
                Registry.register(BuiltInRegistries.ITEM, damper, new BlockItem(DAMPER, AnalyzerMod.itemProps(damper).useBlockDescriptionPrefix())));
    }

    static final class Node extends BlockEntity {
        Node(BlockPos pos, BlockState state) { super(NODE, pos, state); }
    }

    private FieldNetwork(Properties settings, boolean suppressor) {
        super(settings);
        this.suppressor = suppressor;
        registerDefaultState(defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.NORTH).setValue(BlockStateProperties.LIT,true));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) {
        builder.add(BlockStateProperties.HORIZONTAL_FACING,BlockStateProperties.LIT);
    }
    @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,ctx.getHorizontalDirection().getOpposite());
    }
    @Override public VoxelShape getShape(BlockState state,BlockGetter world,BlockPos pos,CollisionContext ctx) {
        return suppressor ? MODEL_SHAPES.get(state.getValue(BlockStateProperties.HORIZONTAL_FACING)) : STATION_SHAPES.get(state.getValue(BlockStateProperties.HORIZONTAL_FACING));
    }
    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state) { return new Node(pos,state); }

    static boolean loaded(ServerLevel world, BlockPos pos) {
        return world.isInWorldBounds(pos) && world.getChunkSource().getChunkNow(pos.getX()>>4,pos.getZ()>>4) != null;
    }

    private static long distance(BlockPos a, BlockPos b) {
        long x = a.getX()-b.getX(), y = a.getY()-b.getY(), z = a.getZ()-b.getZ();
        return x*x + y*y + z*z;
    }

    static boolean muted(ServerLevel world, BlockPos center) {
        var index = WORLDS.get(world);
        if (index == null || index.dampers.isEmpty()) return false;
        int checked = 0;
        for (int x=(center.getX()-SHIELD)>>4; x<=(center.getX()+SHIELD)>>4; x++)
            for (int z=(center.getZ()-SHIELD)>>4; z<=(center.getZ()+SHIELD)>>4; z++) {
                for (BlockPos pos : index.dampers.getOrDefault(new Cell(x,z), Set.of())) {
                    if (++checked > 128) return true; // Fail closed in overloaded cells.
                    if (distance(center,pos) > SHIELD*SHIELD || !loaded(world,pos)) continue;
                    var state = world.getBlockState(pos);
                    if (state.is(DAMPER) && state.getValue(BlockStateProperties.LIT)) return true;
                }
            }
        return false;
    }

    static List<Component> report(ServerLevel world, BlockPos station) {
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
        var pages = new ArrayList<Component>();
        for (var pos : candidates) {
            if (pages.size() == 8) break;
            if (!loaded(world,pos) || !world.getBlockState(pos).is(SeismographBlock.SENSOR)
                    || !(world.getBlockEntity(pos) instanceof SeismographBlock.Recorder recorder)) continue;
            var snap = recorder.snapshot();
            String event = snap.event().substring(snap.event().indexOf(':')+1);
            var label = event.isEmpty() ? Component.translatable("network.sculk_analyzer.waiting")
                    : Component.translatableWithFallback("seismograph.sculk_analyzer.event."+event,event.replace('_',' '));
            pages.add(Component.translatable("network.sculk_analyzer.report", pages.size()+1, pos.toShortString(),
                    snap.count(), label, snap.history()[SeismographBlock.SAMPLES-1],
                    Component.translatable("network.sculk_analyzer."+(muted(world,pos) ? "muted" : "live"))));
        }
        if (pages.isEmpty()) pages.add(Component.translatable("network.sculk_analyzer.empty", LINK));
        return pages;
    }

    @Override protected InteractionResult useWithoutItem(BlockState state,Level world,BlockPos pos,Player player,BlockHitResult hit) {
        if (world instanceof ServerLevel server && player instanceof ServerPlayer user && !player.isSpectator()) {
            if (this == DAMPER) {
                boolean on = !state.getValue(BlockStateProperties.LIT);
                toggle(world,pos,state);
                if(on) JournalItem.record(player,ResearchProgress.CONTAINMENT,
                    Component.translatable("research.sculk_analyzer.report.containment",pos.toShortString()));
                player.sendOverlayMessage(Component.translatable("network.sculk_analyzer."+(on ? "on" : "off")));
            } else if (ServerPlayNetworking.canSend(user, JournalItem.OPEN)) {
                var pages = report(server,pos);
                if(!pages.isEmpty() && JournalItem.pageKey(pages.get(0)).equals("network.sculk_analyzer.report"))
                    JournalItem.record(player,ResearchProgress.NETWORK,pages.get(0));
                var buf = Wire.buffer();
                buf.writeVarInt(pages.size());
                for (Component page : pages) net.minecraft.network.chat.ComponentSerialization.TRUSTED_CONTEXT_FREE_STREAM_CODEC.encode(buf,page);
                ServerPlayNetworking.send(user,Wire.pack(JournalItem.OPEN,buf));
            }
        }
        return InteractionResult.SUCCESS;
    }

    static BlockState topState(BlockState state) {
        return TOP.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,state.getValue(BlockStateProperties.HORIZONTAL_FACING))
                .setValue(BlockStateProperties.LIT,state.getValue(BlockStateProperties.LIT));
    }
    static boolean paired(BlockState state) {
        return state.is(DAMPER) && state.getValue(TALL);
    }
    static void toggle(Level world,BlockPos pos,BlockState state) {
        var next=state.setValue(BlockStateProperties.LIT,!state.getValue(BlockStateProperties.LIT));
        world.setBlock(pos,next,Block.UPDATE_ALL);
        if(paired(state) && world.getBlockState(pos.above()).is(TOP))
            world.setBlock(pos.above(),topState(next),Block.UPDATE_ALL);
    }
    private static final class Damper extends FieldNetwork {
        Damper(Properties settings) {
            super(settings, true);
            registerDefaultState(defaultBlockState().setValue(TALL,false));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(TALL);
        }
        static boolean roomAbove(Level world,BlockPos pos,Direction facing){
            BlockPos top=pos.above();
            return (!(world instanceof ServerLevel server) || loaded(server,top))
                && world.isInWorldBounds(top)&&world.getBlockState(top).isAir()
                && world.isUnobstructed(null,DamperTop.SHAPES.get(facing).move(top.getX(),top.getY(),top.getZ()))
                && world.isUnobstructed(null,MODEL_SHAPES.get(facing).move(pos.getX(),pos.getY(),pos.getZ()));
        }
        @Override public BlockState getStateForPlacement(BlockPlaceContext ctx){
            Direction facing=ctx.getHorizontalDirection().getOpposite();
            return roomAbove(ctx.getLevel(),ctx.getClickedPos(),facing)?defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,facing):null;
        }
        @Override public void setPlacedBy(Level world,BlockPos pos,BlockState state,net.minecraft.world.entity.LivingEntity placer,ItemStack stack){
            if(!world.isClientSide() && roomAbove(world,pos,state.getValue(BlockStateProperties.HORIZONTAL_FACING))){
                if(world.setBlock(pos.above(),topState(state),Block.UPDATE_ALL))
                    world.setBlock(pos,state.setValue(TALL,true),Block.UPDATE_ALL);
            }
        }
        @Override public BlockState rotate(BlockState state,Rotation rotation){return state.setValue(BlockStateProperties.HORIZONTAL_FACING,rotation.rotate(state.getValue(BlockStateProperties.HORIZONTAL_FACING)));}
        @Override public BlockState mirror(BlockState state,Mirror mirror){return rotate(state,mirror.getRotation(state.getValue(BlockStateProperties.HORIZONTAL_FACING)));}
        @Override protected void affectNeighborsAfterRemoval(BlockState state,net.minecraft.server.level.ServerLevel world,BlockPos pos,boolean moved){
            if(state.getValue(TALL) && world.getBlockState(pos.above()).is(TOP))
                world.setBlock(pos.above(),Blocks.AIR.defaultBlockState(),Block.UPDATE_ALL);
            super.affectNeighborsAfterRemoval(state,world,pos,moved);
        }
    }
}
