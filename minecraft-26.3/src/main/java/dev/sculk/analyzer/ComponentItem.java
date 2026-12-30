package dev.sculk.analyzer;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

final class ComponentItem extends BlockItem {
    final BooleanProperty component;

    ComponentItem(Block block, BooleanProperty component) {
        super(block, AnalyzerMod.itemProps(net.minecraft.resources.Identifier.fromNamespaceAndPath("sculk_analyzer",component.getName())).useItemDescriptionPrefix());
        this.component = component;
    }

    @Override
    protected BlockState getPlacementState(BlockPlaceContext context) {
        BlockState full = getBlock().getStateForPlacement(context);
        return AnalyzerBlock.only(full, component);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        var world = context.getLevel();
        var pos = context.getClickedPos();
        BlockState state = world.getBlockState(pos);
        if (!state.is(getBlock())) return super.useOn(context);
        if (state.getValue(component)) return InteractionResult.FAIL;
        BlockState added = state.setValue(component, true);
        if (!world.isUnobstructed(null, added.getCollisionShape(world, pos).move(pos.getX(), pos.getY(), pos.getZ()))) {
            return InteractionResult.FAIL;
        }
        if (!world.isClientSide() && world.setBlock(pos, added, Block.UPDATE_ALL)
                && (context.getPlayer() == null || !context.getPlayer().isCreative())) {
            context.getItemInHand().shrink(1);
        }
        return InteractionResult.SUCCESS;
    }
}
