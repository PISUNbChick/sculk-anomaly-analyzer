package dev.sculk.analyzer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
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

final class Microscope extends BaseEntityBlock {
    private static final java.util.Map<Direction,VoxelShape> MODEL_SHAPES = OrientedShapes.fromNorth(
            new double[]{2,0,2,14,3,14},
            new double[]{9,3,8.28579,13,13,12.52843},
            new double[]{4.25736,8,4.47157,12,16,9},
            new double[]{3,3,4,11,6.5,9});
    static final Identifier ID = Identifier.fromNamespaceAndPath("sculk_analyzer", "microscope");
    static Microscope BLOCK;
    static BlockEntityType<ContainmentChamber.Sample> TYPE;
    static MenuType<ChamberHandler> SCREEN;

    private Microscope(Properties settings) {
        super(settings);
        registerDefaultState(defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
    }

    static Item register() {
        BLOCK = Registry.register(BuiltInRegistries.BLOCK, ID, new Microscope(
                AnalyzerMod.blockProps(ID).strength(2).noOcclusion()
                        .pushReaction(net.minecraft.world.level.material.PushReaction.IMMOVEABLE)));
        TYPE = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, ID,
                new BlockEntityType<>(ContainmentChamber.Sample::new, java.util.Set.of(BLOCK)));
        SCREEN = Registry.register(BuiltInRegistries.MENU, ID, new MenuType<>(
                (sync, player) -> new ChamberHandler(sync, player, new SimpleContainer(1), true, null),
                net.minecraft.world.flag.FeatureFlags.VANILLA_SET));
        return Registry.register(BuiltInRegistries.ITEM, ID, new BlockItem(BLOCK, AnalyzerMod.itemProps(ID).useBlockDescriptionPrefix()));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) {
        builder.add(BlockStateProperties.HORIZONTAL_FACING);
    }
    @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,ctx.getHorizontalDirection().getOpposite());
    }
    @Override public VoxelShape getShape(BlockState state,BlockGetter world,BlockPos pos,CollisionContext ctx) {
        return MODEL_SHAPES.get(state.getValue(BlockStateProperties.HORIZONTAL_FACING));
    }
    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state) {
        return new ContainmentChamber.Sample(pos,state);
    }
    @Override protected InteractionResult useWithoutItem(BlockState state,Level world,BlockPos pos,Player player,BlockHitResult hit) {
        if (!world.isClientSide() && world.getBlockEntity(pos) instanceof ContainmentChamber.Sample sample)
            player.openMenu(sample);
        return InteractionResult.SUCCESS;
    }
    static Component detail(int type) {
        return Component.translatable(type < 0 ? "microscope.sculk_analyzer.help" : "microscope.sculk_analyzer.type." + type);
    }

    static boolean observe(Player player, ItemStack sample) {
        int type = ContainmentChamber.type(sample);
        ItemStack book = JournalItem.heldBy(player);
        if (type < 0 || book.isEmpty()) return false;
        var page = Component.translatable("microscope.sculk_analyzer.entry", AnalyzerBlock.typeName(type), detail(type));
        if (JournalItem.pages(book).contains(page)) return false;
        boolean learned=JournalItem.discover(book,ResearchProgress.SAMPLE);
        boolean saved=JournalItem.append(book, page);
        if(learned||saved) player.getInventory().setChanged();
        if(!saved) return false;
        player.sendOverlayMessage(Component.translatable("microscope.sculk_analyzer.saved"));
        return true;
    }
}
