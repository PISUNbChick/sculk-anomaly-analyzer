package dev.sculk.analyzer;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.util.ActionResult;

final class ComponentItem extends BlockItem {
    final BooleanProperty component;

    ComponentItem(Block block, BooleanProperty component) {
        super(block, new Settings());
        this.component = component;
    }

    @Override
    public String getTranslationKey() {
        return "item.sculk_analyzer." + component.getName();
    }

    @Override
    public String getTranslationKey(net.minecraft.item.ItemStack stack) {
        return getTranslationKey();
    }

    @Override
    protected BlockState getPlacementState(ItemPlacementContext context) {
        BlockState full = getBlock().getPlacementState(context);
        return AnalyzerBlock.only(full, component);
    }

    @Override
    public ActionResult useOnBlock(ItemUsageContext context) {
        var world = context.getWorld();
        var pos = context.getBlockPos();
        BlockState state = world.getBlockState(pos);
        if (!state.isOf(getBlock())) return super.useOnBlock(context);
        if (state.get(component)) return ActionResult.FAIL;
        BlockState added = state.with(component, true);
        if (!world.doesNotIntersectEntities(null, added.getCollisionShape(world, pos).offset(pos.getX(), pos.getY(), pos.getZ()))) {
            return ActionResult.FAIL;
        }
        if (!world.isClient && world.setBlockState(pos, added, Block.NOTIFY_ALL)
                && (context.getPlayer() == null || !context.getPlayer().isCreative())) {
            context.getStack().decrement(1);
        }
        return ActionResult.success(world.isClient);
    }
}
