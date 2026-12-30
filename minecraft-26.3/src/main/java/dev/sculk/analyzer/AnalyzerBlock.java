package dev.sculk.analyzer;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

final class AnalyzerBlock extends Block {

    static final BooleanProperty MONITOR = BooleanProperty.create("monitor");
    static final BooleanProperty PC = BooleanProperty.create("pc");
    static final BooleanProperty KEYBOARD = BooleanProperty.create("keyboard");
    static final BooleanProperty MOUSE = BooleanProperty.create("mouse");
    static final List<BooleanProperty> COMPONENTS = List.of(MONITOR, PC, KEYBOARD, MOUSE);
    private static final VoxelShape[][] SHAPES = new VoxelShape[4][16];

    static {
        VoxelShape[] parts = {
                Shapes.or(box(0.71, 0, 7.36, 6.1, 0.77, 15.06),
                        box(3.02, 0.77, 10.44, 4.56, 2.31, 12.75),
                        box(0.71, 2.31, 7.36, 8.41, 9.32, 15.06)),
                box(1.1, 0, 1, 9.1, 9, 5),
                box(9.8, 0, 7, 14.9, 1.15, 15),
                box(12.5, 0, 1.9, 15.5, 1.1, 3.9)
        };
        Direction facing = Direction.EAST;
        for (int step = 0; step < 4; step++, facing = facing.getClockWise()) {
            for (int mask = 0; mask < 16; mask++) {
                VoxelShape combined = Shapes.empty();
                for (int i = 0; i < parts.length; i++) {
                    if ((mask & (1 << i)) != 0) combined = Shapes.or(combined, parts[i]);
                }
                SHAPES[facing.get2DDataValue()][mask] = combined;
            }
            for (int i = 0; i < parts.length; i++) {
                VoxelShape rotated = Shapes.empty();
                for (var box : parts[i].toAabbs()) {
                    rotated = Shapes.or(rotated, Shapes.box(
                            1 - box.maxZ, box.minY, box.minX, 1 - box.minZ, box.maxY, box.maxX));
                }
                parts[i] = rotated;
            }
        }
    }

    AnalyzerBlock(Properties settings) {
        super(settings);
        BlockState legacy = defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST);
        for (BooleanProperty component : COMPONENTS) legacy = legacy.setValue(component, true);
        registerDefaultState(legacy);
    }

    static BlockState only(BlockState state, BooleanProperty installed) {
        for (BooleanProperty component : COMPONENTS) state = state.setValue(component, component == installed);
        return state;
    }

    private static int installed(BlockState state) {
        int mask = 0;
        for (int i = 0; i < COMPONENTS.size(); i++) {
            if (state.getValue(COMPONENTS.get(i))) mask |= 1 << i;
        }
        return mask;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.HORIZONTAL_FACING, MONITOR, PC, KEYBOARD, MOUSE);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(BlockStateProperties.HORIZONTAL_FACING, rotation.rotate(state.getValue(BlockStateProperties.HORIZONTAL_FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return rotate(state, mirror.getRotation(state.getValue(BlockStateProperties.HORIZONTAL_FACING)));
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        return SHAPES[state.getValue(BlockStateProperties.HORIZONTAL_FACING).get2DDataValue()][installed(state)];
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level world, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.getItem() instanceof ComponentItem) return InteractionResult.PASS;
        return InteractionResult.TRY_WITH_EMPTY_HAND;
    }
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level world, BlockPos pos, Player player,BlockHitResult hit) {
        if (player.getMainHandItem().isEmpty() && player.getOffhandItem().getItem() instanceof ComponentItem) return InteractionResult.PASS;
        if (installed(state) != 15) {
            if (!world.isClientSide()) {
                MutableComponent missing = Component.empty();
                for (BooleanProperty component : COMPONENTS) {
                    if (state.getValue(component)) continue;
                    if (!missing.getSiblings().isEmpty()) missing.append(", ");
                    missing.append(Component.translatable("item.sculk_analyzer." + component.getName()));
                }
                player.sendOverlayMessage(Component.translatable("scan.sculk_analyzer.missing", missing));
            }
            return InteractionResult.SUCCESS;
        }
        if (world instanceof ServerLevel server) StationSession.open(server, pos, player);
        return InteractionResult.SUCCESS;
    }

    static ScanResult measure(ServerLevel server, BlockPos pos, Player player, int radius) {
        ScanResult reading = scan(server, pos, radius);
        ItemStack journal = player.getOffhandItem();
        if (journal.is(AnalyzerMod.JOURNAL)) {
            Component page = Component.translatable("journal.sculk_analyzer.reading", JournalItem.nextReading(journal))
                    .append(" · R " + radius)
                    .append("\n").append(pos.toShortString())
                    .append("\n").append(server.dimension().identifier().getPath())
                    .append("\n").append(reading.summary()).append("\n").append(reading.composition())
                    .append("\n").append(reading.distance());
            JournalItem.append(journal, page);
            player.getInventory().setChanged();
        }
        server.sendParticles(ParticleTypes.SCULK_SOUL, pos.getX() + 0.5, pos.getY() + 1.1,
                pos.getZ() + 0.5, 4 + Math.min(reading.score(), 20), 0.28, 0.12, 0.28, 0.025);
        return reading;
    }

    private static final Block[] TYPES = {Blocks.SCULK, Blocks.SCULK_VEIN, Blocks.SCULK_SENSOR,
            Blocks.CALIBRATED_SCULK_SENSOR, Blocks.SCULK_CATALYST, Blocks.SCULK_SHRIEKER};
    static Component typeName(int type) { return TYPES[type].getName(); }
    static int typeIndex(Block block) { for(int i=0;i<TYPES.length;i++)if(TYPES[i]==block)return i;return -1; }

    static ScanResult scan(ServerLevel world, BlockPos center, int radius) {
        ScanResult reading = new ScanResult(center, radius);
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        int x0 = center.getX(), y0 = center.getY(), z0 = center.getZ();
        for (int cx = (x0 - radius) >> 4; cx <= (x0 + radius) >> 4; cx++) {
            for (int cz = (z0 - radius) >> 4; cz <= (z0 + radius) >> 4; cz++) {
                ChunkAccess chunk = world.getChunkSource().getChunk(cx, cz, ChunkStatus.FULL, false);
                if (chunk == null) continue;
                for (int x = Math.max(x0 - radius, cx << 4); x <= Math.min(x0 + radius, (cx << 4) + 15); x++) {
                    for (int z = Math.max(z0 - radius, cz << 4); z <= Math.min(z0 + radius, (cz << 4) + 15); z++) {
                        int horizontal = (x - x0) * (x - x0) + (z - z0) * (z - z0);
                        for (int y = Math.max(y0 - radius, world.getMinY());
                                y <= Math.min(y0 + radius, world.getMaxY()); y++) {
                            int distance = horizontal + (y - y0) * (y - y0);
                            if (distance > 0 && distance <= radius * radius) {
                                cursor.set(x, y, z);
                                Block block = chunk.getBlockState(cursor).getBlock();
                                for (int i = 0; i < TYPES.length; i++) {
                                    if (TYPES[i] == block) {
                                        reading.add(new ScanResult.Hit(x - x0, y - y0, z - z0, i));
                                        break;
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        return reading;
    }
}
