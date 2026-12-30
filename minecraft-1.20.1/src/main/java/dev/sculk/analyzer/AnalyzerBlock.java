package dev.sculk.analyzer;

import net.minecraft.block.Block;
import net.minecraft.block.ShapeContext;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import java.util.List;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.BlockMirror;
import net.minecraft.item.ItemStack;
import net.minecraft.text.MutableText;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkStatus;

final class AnalyzerBlock extends Block {

    static final BooleanProperty MONITOR = BooleanProperty.of("monitor");
    static final BooleanProperty PC = BooleanProperty.of("pc");
    static final BooleanProperty KEYBOARD = BooleanProperty.of("keyboard");
    static final BooleanProperty MOUSE = BooleanProperty.of("mouse");
    static final List<BooleanProperty> COMPONENTS = List.of(MONITOR, PC, KEYBOARD, MOUSE);
    private static final VoxelShape[][] SHAPES = new VoxelShape[4][16];

    static {
        VoxelShape[] parts = {
                VoxelShapes.union(createCuboidShape(0.71, 0, 7.36, 6.1, 0.77, 15.06),
                        createCuboidShape(3.02, 0.77, 10.44, 4.56, 2.31, 12.75),
                        createCuboidShape(0.71, 2.31, 7.36, 8.41, 9.32, 15.06)),
                createCuboidShape(1.1, 0, 1, 9.1, 9, 5),
                createCuboidShape(9.8, 0, 7, 14.9, 1.15, 15),
                createCuboidShape(12.5, 0, 1.9, 15.5, 1.1, 3.9)
        };
        Direction facing = Direction.EAST;
        for (int step = 0; step < 4; step++, facing = facing.rotateYClockwise()) {
            for (int mask = 0; mask < 16; mask++) {
                VoxelShape combined = VoxelShapes.empty();
                for (int i = 0; i < parts.length; i++) {
                    if ((mask & (1 << i)) != 0) combined = VoxelShapes.union(combined, parts[i]);
                }
                SHAPES[facing.getHorizontal()][mask] = combined;
            }
            for (int i = 0; i < parts.length; i++) {
                VoxelShape rotated = VoxelShapes.empty();
                for (var box : parts[i].getBoundingBoxes()) {
                    rotated = VoxelShapes.union(rotated, VoxelShapes.cuboid(
                            1 - box.maxZ, box.minY, box.minX, 1 - box.minZ, box.maxY, box.maxX));
                }
                parts[i] = rotated;
            }
        }
    }

    AnalyzerBlock(Settings settings) {
        super(settings);
        BlockState legacy = getDefaultState().with(Properties.HORIZONTAL_FACING, Direction.EAST);
        for (BooleanProperty component : COMPONENTS) legacy = legacy.with(component, true);
        setDefaultState(legacy);
    }

    static BlockState only(BlockState state, BooleanProperty installed) {
        for (BooleanProperty component : COMPONENTS) state = state.with(component, component == installed);
        return state;
    }

    private static int installed(BlockState state) {
        int mask = 0;
        for (int i = 0; i < COMPONENTS.size(); i++) {
            if (state.get(COMPONENTS.get(i))) mask |= 1 << i;
        }
        return mask;
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(Properties.HORIZONTAL_FACING, MONITOR, PC, KEYBOARD, MOUSE);
    }

    @Override
    public BlockState getPlacementState(ItemPlacementContext context) {
        return getDefaultState().with(Properties.HORIZONTAL_FACING, context.getHorizontalPlayerFacing().getOpposite());
    }

    @Override
    public BlockState rotate(BlockState state, BlockRotation rotation) {
        return state.with(Properties.HORIZONTAL_FACING, rotation.rotate(state.get(Properties.HORIZONTAL_FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, BlockMirror mirror) {
        return rotate(state, mirror.getRotation(state.get(Properties.HORIZONTAL_FACING)));
    }

    @Override
    public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return SHAPES[state.get(Properties.HORIZONTAL_FACING).getHorizontal()][installed(state)];
    }

    @Override
    public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player,
                              Hand hand, BlockHitResult hit) {
        if (player.getStackInHand(hand).getItem() instanceof ComponentItem
                || hand == Hand.MAIN_HAND && player.getMainHandStack().isEmpty()
                && player.getOffHandStack().getItem() instanceof ComponentItem) return ActionResult.PASS;
        if (installed(state) != 15) {
            if (!world.isClient) {
                MutableText missing = Text.empty();
                for (BooleanProperty component : COMPONENTS) {
                    if (state.get(component)) continue;
                    if (!missing.getSiblings().isEmpty()) missing.append(", ");
                    missing.append(Text.translatable("item.sculk_analyzer." + component.getName()));
                }
                player.sendMessage(Text.translatable("scan.sculk_analyzer.missing", missing), true);
            }
            return ActionResult.success(world.isClient);
        }
        if (world instanceof ServerWorld server) StationSession.open(server, pos, player);
        return ActionResult.success(world.isClient);
    }

    static ScanResult measure(ServerWorld server, BlockPos pos, PlayerEntity player, int radius) {
        ScanResult reading = scan(server, pos, radius);
        ItemStack journal = player.getOffHandStack();
        if (journal.isOf(AnalyzerMod.JOURNAL)) {
            Text page = Text.translatable("journal.sculk_analyzer.reading", JournalItem.nextReading(journal))
                    .append(" · R " + radius)
                    .append("\n").append(pos.toShortString())
                    .append("\n").append(server.getRegistryKey().getValue().getPath())
                    .append("\n").append(reading.summary()).append("\n").append(reading.composition())
                    .append("\n").append(reading.distance());
            JournalItem.append(journal, page);
            player.getInventory().markDirty();
        }
        server.spawnParticles(ParticleTypes.SCULK_SOUL, pos.getX() + 0.5, pos.getY() + 1.1,
                pos.getZ() + 0.5, 4 + Math.min(reading.score(), 20), 0.28, 0.12, 0.28, 0.025);
        return reading;
    }

    private static final Block[] TYPES = {Blocks.SCULK, Blocks.SCULK_VEIN, Blocks.SCULK_SENSOR,
            Blocks.CALIBRATED_SCULK_SENSOR, Blocks.SCULK_CATALYST, Blocks.SCULK_SHRIEKER};
    static Text typeName(int type) { return TYPES[type].getName(); }
    static int typeIndex(Block block) { for(int i=0;i<TYPES.length;i++)if(TYPES[i]==block)return i;return -1; }

    static ScanResult scan(ServerWorld world, BlockPos center, int radius) {
        ScanResult reading = new ScanResult(center, radius);
        BlockPos.Mutable cursor = new BlockPos.Mutable();
        int x0 = center.getX(), y0 = center.getY(), z0 = center.getZ();
        for (int cx = (x0 - radius) >> 4; cx <= (x0 + radius) >> 4; cx++) {
            for (int cz = (z0 - radius) >> 4; cz <= (z0 + radius) >> 4; cz++) {
                Chunk chunk = world.getChunkManager().getChunk(cx, cz, ChunkStatus.FULL, false);
                if (chunk == null) continue;
                for (int x = Math.max(x0 - radius, cx << 4); x <= Math.min(x0 + radius, (cx << 4) + 15); x++) {
                    for (int z = Math.max(z0 - radius, cz << 4); z <= Math.min(z0 + radius, (cz << 4) + 15); z++) {
                        int horizontal = (x - x0) * (x - x0) + (z - z0) * (z - z0);
                        for (int y = Math.max(y0 - radius, world.getBottomY());
                                y <= Math.min(y0 + radius, world.getTopY() - 1); y++) {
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
