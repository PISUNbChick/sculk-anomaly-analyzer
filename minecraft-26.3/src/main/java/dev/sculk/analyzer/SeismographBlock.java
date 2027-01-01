package dev.sculk.analyzer;

import net.minecraft.network.chat.Component;
import java.util.Arrays;
import java.util.WeakHashMap;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.gameevent.BlockPositionSource;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gameevent.GameEventListener;
import net.minecraft.world.level.gameevent.PositionSource;
import net.minecraft.world.level.gameevent.vibrations.VibrationSystem;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

final class SeismographBlock extends BaseEntityBlock {
    private static final java.util.Map<Direction,VoxelShape> MODEL_SHAPES = OrientedShapes.fromNorth(
            new double[]{4.62609,0,4.5913,11.37391,6.95652,11.4087},
            new double[]{5.46087,6.95652,5.84348,10.26087,12.52174,9.8087},
            new double[]{6.50435,12.52174,6.81739,9.28696,16,8.90435});
    static final int RANGE = 10, SAMPLES = 24;
    static final Identifier ID = Identifier.fromNamespaceAndPath("sculk_analyzer", "seismograph");
    static final Identifier READING = Identifier.fromNamespaceAndPath("sculk_analyzer","seismograph_reading");
    static final Identifier REFRESH = Identifier.fromNamespaceAndPath("sculk_analyzer","seismograph_refresh");
    static BlockEntityType<Recorder> TYPE;
    static SeismographBlock SENSOR;
    static Item SENSOR_ITEM;
    private final boolean remoteSensor;
    private static final java.util.Map<Direction,VoxelShape> RECORDER_SHAPES = OrientedShapes.fromNorth(
            new double[]{2.75,0,4.75,13.25,4,11.25},
            new double[]{3.5,.5,4.125,12.5,3.5,4.75},
            new double[]{4.625,4,5.75,11.375,4.875,10.5});
    private static final WeakHashMap<ServerPlayer, Long> lastRead = new WeakHashMap<>();

    static Item register() {
        var block = Registry.register(BuiltInRegistries.BLOCK, ID, new SeismographBlock(
                AnalyzerMod.blockProps(ID).strength(2).noOcclusion()
                        .lightLevel(s -> s.getValue(BlockStateProperties.LIT) ? 4 : 1), false));
        var sensorId = Identifier.fromNamespaceAndPath("sculk_analyzer","remote_sensor");
        SENSOR = Registry.register(BuiltInRegistries.BLOCK, sensorId, new SeismographBlock(
                AnalyzerMod.blockProps(sensorId).strength(2).noOcclusion()
                        .lightLevel(s -> s.getValue(BlockStateProperties.LIT) ? 7 : 1), true));
        SENSOR_ITEM = Registry.register(BuiltInRegistries.ITEM, sensorId,
                new BlockItem(SENSOR, AnalyzerMod.itemProps(sensorId).useBlockDescriptionPrefix()));
        TYPE = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, ID,
                new BlockEntityType<>(Recorder::new,java.util.Set.of(block,SENSOR)));
        ServerPlayNetworking.registerGlobalReceiver(Wire.type(REFRESH), (payload, context) -> {
            BlockPos pos=Wire.read(payload,b->b.readableBytes()==8?b.readBlockPos():null);
            if(pos!=null)context.server().execute(() -> sendReading(context.player(), pos));
        });
        return Registry.register(BuiltInRegistries.ITEM, ID, new BlockItem(block,AnalyzerMod.itemProps(ID).useBlockDescriptionPrefix()));
    }

    private SeismographBlock(Properties settings, boolean remoteSensor) {
        super(settings);
        this.remoteSensor = remoteSensor;
        registerDefaultState(defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH).setValue(BlockStateProperties.LIT,false));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) {
        builder.add(BlockStateProperties.HORIZONTAL_FACING,BlockStateProperties.LIT);
    }
    @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,ctx.getHorizontalDirection().getOpposite());
    }
    @Override public BlockState rotate(BlockState state,Rotation rotation) {
        return state.setValue(BlockStateProperties.HORIZONTAL_FACING,rotation.rotate(state.getValue(BlockStateProperties.HORIZONTAL_FACING)));
    }
    @Override public BlockState mirror(BlockState state,Mirror mirror) {
        return rotate(state,mirror.getRotation(state.getValue(BlockStateProperties.HORIZONTAL_FACING)));
    }
    @Override public VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext ctx) {
        if (remoteSensor) return MODEL_SHAPES.get(state.getValue(BlockStateProperties.HORIZONTAL_FACING));
        return RECORDER_SHAPES.get(state.getValue(BlockStateProperties.HORIZONTAL_FACING));
    }
    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state) { return new Recorder(pos,state); }
    @Override public <T extends BlockEntity> GameEventListener getListener(ServerLevel world,T entity) {
        return entity instanceof Recorder recorder ? recorder.listener : null;
    }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level world,BlockState state,BlockEntityType<T> type) {
        return world.isClientSide() ? null : createTickerHelper(type,TYPE,(level,pos,st,rec)->{if(level instanceof ServerLevel server)Recorder.tick(server,pos,st,rec);});
    }
    @Override protected InteractionResult useWithoutItem(BlockState state,Level world,BlockPos pos,Player player,BlockHitResult hit) {
        if (player instanceof ServerPlayer serverPlayer) sendReading(serverPlayer,pos);
        return InteractionResult.SUCCESS;
    }
    private static void sendReading(ServerPlayer player,BlockPos pos) {
        ServerLevel world=(ServerLevel)player.level();
        if (!player.isAlive() || player.isSpectator() || player.distanceToSqr(Vec3.atCenterOf(pos))>36
                || !world.isInWorldBounds(pos)) return;
        var chunk=world.getChunkSource().getChunk(pos.getX()>>4,pos.getZ()>>4,ChunkStatus.FULL,false);
        if (chunk==null || !(world.getBlockEntity(pos) instanceof Recorder recorder)) return;
        long tick=world.getGameTime();
        if (lastRead.getOrDefault(player,Long.MIN_VALUE)==tick) return;
        lastRead.put(player,tick);
        var data=Wire.buffer();
        var snapshot=recorder.snapshot();
        if(snapshot.count()>0) JournalItem.record(player,ResearchProgress.VIBRATION,
                Component.translatable("research.sculk_analyzer.report.vibration",pos.toShortString(),snapshot.count()));
        snapshot.write(data);
        ServerPlayNetworking.send(player,Wire.pack(READING,data));
    }

    record Snapshot(BlockPos pos,int count,String event,float distance,int[] history) {
        void write(FriendlyByteBuf buf) {
            buf.writeBlockPos(pos);buf.writeVarInt(count);buf.writeUtf(event,80);buf.writeFloat(distance);
            for (int value:history) buf.writeByte(value);
        }
        static Snapshot read(FriendlyByteBuf buf) {
            if (buf.readableBytes()<38 || buf.readableBytes()>150) return null;
            try {
                BlockPos pos=buf.readBlockPos();int count=buf.readVarInt();String event=buf.readUtf(80);float distance=buf.readFloat();
                if (count<0 || !Float.isFinite(distance) || distance<0 || distance>RANGE+1 || !event.matches("[a-z0-9_:.\\-/]*")) return null;
                int[] history=new int[SAMPLES];
                for(int i=0;i<SAMPLES;i++) {history[i]=buf.readUnsignedByte();if(history[i]>15)return null;}
                return buf.isReadable()?null:new Snapshot(pos,count,event,distance,history);
            } catch(RuntimeException malformed) {return null;}
        }
    }

    static final class Recorder extends BlockEntity implements VibrationSystem {
        private final VibrationSystem.Data data=new VibrationSystem.Data();
        private final VibrationSystem.Listener listener=new VibrationSystem.Listener(this);
        private final int[] history=new int[SAMPLES];
        private int count;
        private String event="";
        private float distance;
        private long lastTick=-100;
        private final VibrationSystem.User callback=new VibrationSystem.User() {
            @Override public int getListenerRadius(){return RANGE;}
            @Override public PositionSource getPositionSource(){return new BlockPositionSource(worldPosition);}
            @Override public boolean canReceiveVibration(ServerLevel world,BlockPos source,net.minecraft.core.Holder<GameEvent> gameEvent,GameEvent.Context emitter) {
                return !source.equals(worldPosition) && !FieldNetwork.muted(world,worldPosition) && !FieldNetwork.muted(world,source);
            }
            @Override public void onReceiveVibration(ServerLevel world,BlockPos source,net.minecraft.core.Holder<GameEvent> gameEvent,Entity sourceEntity,Entity owner,float distance) {
                if(distance>RANGE+1 || FieldNetwork.muted(world,worldPosition) || FieldNetwork.muted(world,source))return;
                record(world,gameEvent.value(),distance);
            }
        };
        Recorder(BlockPos pos,BlockState state){super(TYPE,pos,state);}
        @Override public VibrationSystem.Data getVibrationData(){return data;}
        @Override public VibrationSystem.User getVibrationUser(){return callback;}
        private void record(ServerLevel world,GameEvent event,float distance) {
            System.arraycopy(history,1,history,0,SAMPLES-1);
            history[SAMPLES-1]=Mth.clamp(VibrationSystem.getRedstoneStrengthForDistance(distance,RANGE),1,15);
            if(count<Integer.MAX_VALUE)count++;
            this.event=BuiltInRegistries.GAME_EVENT.getKey(event).toString();this.distance=distance;lastTick=world.getGameTime();
            setChanged();
            BlockState current=world.getBlockState(worldPosition);
            if (current.getBlock() instanceof SeismographBlock && !current.getValue(BlockStateProperties.LIT))
                world.setBlock(worldPosition,current.setValue(BlockStateProperties.LIT,true),Block.UPDATE_CLIENTS);
        }
        static void tick(ServerLevel world,BlockPos pos,BlockState state,Recorder recorder) {
            VibrationSystem.Ticker.tick(world,recorder.data,recorder.callback);
            BlockState current=world.getBlockState(pos);
            if(current.getBlock() instanceof SeismographBlock && current.getValue(BlockStateProperties.LIT)
                    && world.getGameTime()-recorder.lastTick>=20)
                world.setBlock(pos,current.setValue(BlockStateProperties.LIT,false),Block.UPDATE_CLIENTS);
        }
        Snapshot snapshot(){return new Snapshot(worldPosition,count,event,distance,history.clone());}
        @Override protected void loadAdditional(net.minecraft.world.level.storage.ValueInput nbt) {
            super.loadAdditional(nbt);
            count=Math.max(0,nbt.getIntOr("SignalCount",0));event=nbt.getStringOr("LastEvent","");
            if(event.length()>80 || !event.matches("[a-z0-9_:.\\-/]*"))event="";
            distance=nbt.getFloatOr("LastDistance",0);
            if(!Float.isFinite(distance)||distance<0||distance>RANGE+1)distance=0;
            int[] saved=nbt.getIntArray("History").orElse(new int[0]);
            Arrays.fill(history,0);
            for(int i=0;i<Math.min(SAMPLES,saved.length);i++)history[i]=Mth.clamp(saved[i],0,15);
        }
        @Override protected void saveAdditional(net.minecraft.world.level.storage.ValueOutput nbt) {
            super.saveAdditional(nbt);nbt.putInt("SignalCount",count);nbt.putString("LastEvent",event);
            nbt.putFloat("LastDistance",distance);nbt.putIntArray("History",history);
        }
    }
}
