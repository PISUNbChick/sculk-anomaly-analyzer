package dev.sculk.analyzer;

import net.minecraft.text.Text;
import java.util.Arrays;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.*;
import net.minecraft.block.entity.*;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.Properties;
import net.minecraft.util.*;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.*;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.*;
import net.minecraft.world.chunk.ChunkStatus;
import net.minecraft.world.event.*;
import net.minecraft.world.event.listener.GameEventListener;

final class SeismographBlock extends BlockWithEntity {
    private static final java.util.Map<Direction,VoxelShape> MODEL_SHAPES = OrientedShapes.fromNorth(
            new double[]{4.62609,0,4.5913,11.37391,6.95652,11.4087},
            new double[]{5.46087,6.95652,5.84348,10.26087,12.52174,9.8087},
            new double[]{6.50435,12.52174,6.81739,9.28696,16,8.90435});
    static final int RANGE = 10, SAMPLES = 24;
    static final Identifier ID = new Identifier("sculk_analyzer", "seismograph");
    static final Identifier READING = new Identifier("sculk_analyzer","seismograph_reading");
    static final Identifier REFRESH = new Identifier("sculk_analyzer","seismograph_refresh");
    static BlockEntityType<Recorder> TYPE;
    static SeismographBlock SENSOR;
    static Item SENSOR_ITEM;
    private static final java.util.Map<Direction,VoxelShape> RECORDER_SHAPES = OrientedShapes.fromNorth(
            new double[]{2.75,0,4.75,13.25,4,11.25},
            new double[]{3.5,.5,4.125,12.5,3.5,4.75},
            new double[]{4.625,4,5.75,11.375,4.875,10.5});
    private static final WeakHashMap<ServerPlayerEntity, Long> lastRead = new WeakHashMap<>();

    static Item register() {
        var block = Registry.register(Registries.BLOCK, ID, new SeismographBlock(
                AbstractBlock.Settings.copy(Blocks.IRON_BLOCK).strength(2).nonOpaque()
                        .luminance(s -> s.get(Properties.LIT) ? 4 : 1)));
        var sensorId = new Identifier("sculk_analyzer","remote_sensor");
        SENSOR = Registry.register(Registries.BLOCK, sensorId, new SeismographBlock(
                AbstractBlock.Settings.copy(Blocks.IRON_BLOCK).strength(2).nonOpaque()
                        .luminance(s -> s.get(Properties.LIT) ? 7 : 1)));
        SENSOR_ITEM = Registry.register(Registries.ITEM, sensorId, new BlockItem(SENSOR, new Item.Settings()));
        TYPE = Registry.register(Registries.BLOCK_ENTITY_TYPE, ID,
                BlockEntityType.Builder.create(Recorder::new, block, SENSOR).build(null));
        ServerPlayNetworking.registerGlobalReceiver(REFRESH, (server, player, handler, buffer, sender) -> {
            if (buffer.readableBytes() != 8) return;
            BlockPos pos = buffer.readBlockPos();
            server.execute(() -> sendReading(player, pos));
        });
        return Registry.register(Registries.ITEM, ID, new BlockItem(block,new Item.Settings()));
    }

    private SeismographBlock(Settings settings) {
        super(settings);
        setDefaultState(getDefaultState().with(Properties.HORIZONTAL_FACING, Direction.NORTH).with(Properties.LIT,false));
    }
    @Override protected void appendProperties(StateManager.Builder<Block,BlockState> builder) {
        builder.add(Properties.HORIZONTAL_FACING,Properties.LIT);
    }
    @Override public BlockState getPlacementState(ItemPlacementContext ctx) {
        return getDefaultState().with(Properties.HORIZONTAL_FACING,ctx.getHorizontalPlayerFacing().getOpposite());
    }
    @Override public BlockState rotate(BlockState state,BlockRotation rotation) {
        return state.with(Properties.HORIZONTAL_FACING,rotation.rotate(state.get(Properties.HORIZONTAL_FACING)));
    }
    @Override public BlockState mirror(BlockState state,BlockMirror mirror) {
        return rotate(state,mirror.getRotation(state.get(Properties.HORIZONTAL_FACING)));
    }
    @Override public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext ctx) {
        if (this == SENSOR) return MODEL_SHAPES.get(state.get(Properties.HORIZONTAL_FACING));
        return RECORDER_SHAPES.get(state.get(Properties.HORIZONTAL_FACING));
    }
    @Override public BlockRenderType getRenderType(BlockState state) { return BlockRenderType.MODEL; }
    @Override public BlockEntity createBlockEntity(BlockPos pos,BlockState state) { return new Recorder(pos,state); }
    @Override public <T extends BlockEntity> GameEventListener getGameEventListener(ServerWorld world,T entity) {
        return entity instanceof Recorder recorder ? recorder.listener : null;
    }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(World world,BlockState state,BlockEntityType<T> type) {
        return world.isClient ? null : checkType(type,TYPE,Recorder::tick);
    }
    @Override public ActionResult onUse(BlockState state,World world,BlockPos pos,PlayerEntity player,Hand hand,BlockHitResult hit) {
        if (player instanceof ServerPlayerEntity serverPlayer) sendReading(serverPlayer,pos);
        return ActionResult.success(world.isClient);
    }
    private static void sendReading(ServerPlayerEntity player,BlockPos pos) {
        ServerWorld world=player.getServerWorld();
        if (!player.isAlive() || player.isSpectator() || player.squaredDistanceTo(Vec3d.ofCenter(pos))>36
                || !world.isInBuildLimit(pos)) return;
        var chunk=world.getChunkManager().getChunk(pos.getX()>>4,pos.getZ()>>4,ChunkStatus.FULL,false);
        if (chunk==null || !(world.getBlockEntity(pos) instanceof Recorder recorder)) return;
        long tick=world.getTime();
        if (lastRead.getOrDefault(player,Long.MIN_VALUE)==tick) return;
        lastRead.put(player,tick);
        var data=PacketByteBufs.create();
        var snapshot=recorder.snapshot();
        if(snapshot.count()>0) JournalItem.record(player,ResearchProgress.VIBRATION,
                Text.translatable("research.sculk_analyzer.report.vibration",pos.toShortString(),snapshot.count()));
        snapshot.write(data);
        ServerPlayNetworking.send(player,READING,data);
    }

    record Snapshot(BlockPos pos,int count,String event,float distance,int[] history) {
        void write(PacketByteBuf buf) {
            buf.writeBlockPos(pos);buf.writeVarInt(count);buf.writeString(event,80);buf.writeFloat(distance);
            for (int value:history) buf.writeByte(value);
        }
        static Snapshot read(PacketByteBuf buf) {
            if (buf.readableBytes()<38 || buf.readableBytes()>150) return null;
            try {
                BlockPos pos=buf.readBlockPos();int count=buf.readVarInt();String event=buf.readString(80);float distance=buf.readFloat();
                if (count<0 || !Float.isFinite(distance) || distance<0 || distance>RANGE+1 || !event.matches("[a-z0-9_:.\\-/]*")) return null;
                int[] history=new int[SAMPLES];
                for(int i=0;i<SAMPLES;i++) {history[i]=buf.readUnsignedByte();if(history[i]>15)return null;}
                return buf.isReadable()?null:new Snapshot(pos,count,event,distance,history);
            } catch(RuntimeException malformed) {return null;}
        }
    }

    static final class Recorder extends BlockEntity implements Vibrations {
        private final Vibrations.ListenerData data=new Vibrations.ListenerData();
        private final Vibrations.VibrationListener listener=new Vibrations.VibrationListener(this);
        private final int[] history=new int[SAMPLES];
        private int count;
        private String event="";
        private float distance;
        private long lastTick=-100;
        private final Vibrations.Callback callback=new Vibrations.Callback() {
            @Override public int getRange(){return RANGE;}
            @Override public PositionSource getPositionSource(){return new BlockPositionSource(pos);}
            @Override public boolean accepts(ServerWorld world,BlockPos source,GameEvent gameEvent,GameEvent.Emitter emitter) {
                return !source.equals(pos) && !FieldNetwork.muted(world,pos) && !FieldNetwork.muted(world,source);
            }
            @Override public void accept(ServerWorld world,BlockPos source,GameEvent gameEvent,Entity sourceEntity,Entity owner,float distance) {
                if(distance>RANGE+1 || FieldNetwork.muted(world,pos) || FieldNetwork.muted(world,source))return;
                record(world,gameEvent,distance);
            }
        };
        Recorder(BlockPos pos,BlockState state){super(TYPE,pos,state);}
        @Override public Vibrations.ListenerData getVibrationListenerData(){return data;}
        @Override public Vibrations.Callback getVibrationCallback(){return callback;}
        private void record(ServerWorld world,GameEvent event,float distance) {
            System.arraycopy(history,1,history,0,SAMPLES-1);
            history[SAMPLES-1]=MathHelper.clamp(Vibrations.getSignalStrength(distance,RANGE),1,15);
            if(count<Integer.MAX_VALUE)count++;
            this.event=event.getId();this.distance=distance;lastTick=world.getTime();
            markDirty();
            BlockState current=world.getBlockState(pos);
            if (current.getBlock() instanceof SeismographBlock && !current.get(Properties.LIT))
                world.setBlockState(pos,current.with(Properties.LIT,true),Block.NOTIFY_LISTENERS);
        }
        static void tick(World world,BlockPos pos,BlockState state,Recorder recorder) {
            Vibrations.Ticker.tick(world,recorder.data,recorder.callback);
            BlockState current=world.getBlockState(pos);
            if(current.getBlock() instanceof SeismographBlock && current.get(Properties.LIT)
                    && world.getTime()-recorder.lastTick>=20)
                world.setBlockState(pos,current.with(Properties.LIT,false),Block.NOTIFY_LISTENERS);
        }
        Snapshot snapshot(){return new Snapshot(pos,count,event,distance,history.clone());}
        @Override public void readNbt(NbtCompound nbt) {
            super.readNbt(nbt);
            count=Math.max(0,nbt.getInt("SignalCount"));event=nbt.getString("LastEvent");
            if(event.length()>80 || !event.matches("[a-z0-9_:.\\-/]*"))event="";
            distance=nbt.getFloat("LastDistance");
            if(!Float.isFinite(distance)||distance<0||distance>RANGE+1)distance=0;
            int[] saved=nbt.getIntArray("History");
            Arrays.fill(history,0);
            for(int i=0;i<Math.min(SAMPLES,saved.length);i++)history[i]=MathHelper.clamp(saved[i],0,15);
        }
        @Override protected void writeNbt(NbtCompound nbt) {
            super.writeNbt(nbt);nbt.putInt("SignalCount",count);nbt.putString("LastEvent",event);
            nbt.putFloat("LastDistance",distance);nbt.putIntArray("History",history);
        }
    }
}
