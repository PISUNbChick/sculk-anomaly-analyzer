package dev.sculk.analyzer;

import net.minecraft.block.*;
import net.minecraft.block.entity.*;
import net.minecraft.entity.player.*;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.*;
import net.minecraft.registry.*;
import net.minecraft.screen.*;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.Properties;
import net.minecraft.text.Text;
import net.minecraft.util.*;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.*;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.*;

final class Microscope extends BlockWithEntity {
    private static final java.util.Map<Direction,VoxelShape> MODEL_SHAPES = OrientedShapes.fromNorth(
            new double[]{2,0,2,14,3,14},
            new double[]{9,3,8.28579,13,13,12.52843},
            new double[]{4.25736,8,4.47157,12,16,9},
            new double[]{3,3,4,11,6.5,9});
    static final Identifier ID = new Identifier("sculk_analyzer", "microscope");
    static Microscope BLOCK;
    static BlockEntityType<ContainmentChamber.Sample> TYPE;
    static ScreenHandlerType<ChamberHandler> SCREEN;

    private Microscope(Settings settings) {
        super(settings);
        setDefaultState(getDefaultState().with(Properties.HORIZONTAL_FACING, Direction.NORTH));
    }

    static Item register() {
        BLOCK = Registry.register(Registries.BLOCK, ID, new Microscope(
                AbstractBlock.Settings.copy(Blocks.IRON_BLOCK).strength(2).nonOpaque()
                        .pistonBehavior(net.minecraft.block.piston.PistonBehavior.BLOCK)));
        TYPE = Registry.register(Registries.BLOCK_ENTITY_TYPE, ID,
                BlockEntityType.Builder.create(ContainmentChamber.Sample::new, BLOCK).build(null));
        SCREEN = Registry.register(Registries.SCREEN_HANDLER, ID, new ScreenHandlerType<>(
                (sync, player) -> new ChamberHandler(sync, player, new SimpleInventory(1), true, null),
                net.minecraft.resource.featuretoggle.FeatureFlags.VANILLA_FEATURES));
        return Registry.register(Registries.ITEM, ID, new BlockItem(BLOCK, new Item.Settings()));
    }

    @Override protected void appendProperties(StateManager.Builder<Block,BlockState> builder) {
        builder.add(Properties.HORIZONTAL_FACING);
    }
    @Override public BlockState getPlacementState(ItemPlacementContext ctx) {
        return getDefaultState().with(Properties.HORIZONTAL_FACING,ctx.getHorizontalPlayerFacing().getOpposite());
    }
    @Override public VoxelShape getOutlineShape(BlockState state,BlockView world,BlockPos pos,ShapeContext ctx) {
        return MODEL_SHAPES.get(state.get(Properties.HORIZONTAL_FACING));
    }
    @Override public BlockRenderType getRenderType(BlockState state) { return BlockRenderType.MODEL; }
    @Override public BlockEntity createBlockEntity(BlockPos pos,BlockState state) {
        return new ContainmentChamber.Sample(pos,state);
    }
    @Override public ActionResult onUse(BlockState state,World world,BlockPos pos,PlayerEntity player,Hand hand,BlockHitResult hit) {
        if (!world.isClient && world.getBlockEntity(pos) instanceof ContainmentChamber.Sample sample)
            player.openHandledScreen(sample);
        return ActionResult.success(world.isClient);
    }
    @Override public void onStateReplaced(BlockState state,World world,BlockPos pos,BlockState next,boolean moved) {
        if (!state.isOf(next.getBlock()) && !world.isClient && world.getBlockEntity(pos) instanceof ContainmentChamber.Sample sample)
            ItemScatterer.spawn(world,pos,sample.inventory);
        super.onStateReplaced(state,world,pos,next,moved);
    }

    static Text detail(int type) {
        return Text.translatable(type < 0 ? "microscope.sculk_analyzer.help" : "microscope.sculk_analyzer.type." + type);
    }

    static boolean observe(PlayerEntity player, ItemStack sample) {
        int type = ContainmentChamber.type(sample);
        ItemStack book = JournalItem.heldBy(player);
        if (type < 0 || book.isEmpty()) return false;
        var page = Text.translatable("microscope.sculk_analyzer.entry", AnalyzerBlock.typeName(type), detail(type));
        if (JournalItem.pages(book).contains(page)) return false;
        boolean learned=JournalItem.discover(book,ResearchProgress.SAMPLE);
        boolean saved=JournalItem.append(book, page);
        if(learned||saved) player.getInventory().markDirty();
        if(!saved) return false;
        player.sendMessage(Text.translatable("microscope.sculk_analyzer.saved"), true);
        return true;
    }
}
