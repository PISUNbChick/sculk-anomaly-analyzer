package dev.sculk.analyzer;

import net.minecraft.block.*;
import net.minecraft.block.piston.PistonBehavior;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.Properties;
import net.minecraft.util.*;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.*;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.*;

final class ChamberTop extends Block {
    static final java.util.Map<Direction,VoxelShape> SHAPES = OrientedShapes.fromNorth(
            new double[]{2.375,0,2.875,13.625,11.5,13.25},
            new double[]{2,11.5,3,14,12,13},
            new double[]{1.5,12,2.125,14.5,14,13.5},
            new double[]{2,14,3,14,14.5,13},
            new double[]{5.5,14.5,5.5,10.5,16,10.5});
    ChamberTop(){
        super(AbstractBlock.Settings.copy(Blocks.IRON_BLOCK).strength(3).nonOpaque().luminance(s->2).pistonBehavior(PistonBehavior.BLOCK));
        setDefaultState(getDefaultState().with(Properties.HORIZONTAL_FACING,Direction.NORTH));
    }
    @Override protected void appendProperties(StateManager.Builder<Block,BlockState> builder){builder.add(Properties.HORIZONTAL_FACING);}
    @Override public BlockState rotate(BlockState state,BlockRotation rotation){return state.with(Properties.HORIZONTAL_FACING,rotation.rotate(state.get(Properties.HORIZONTAL_FACING)));}
    @Override public BlockState mirror(BlockState state,BlockMirror mirror){return rotate(state,mirror.getRotation(state.get(Properties.HORIZONTAL_FACING)));}
    @Override public VoxelShape getOutlineShape(BlockState state,BlockView world,BlockPos pos,ShapeContext ctx){return SHAPES.get(state.get(Properties.HORIZONTAL_FACING));}
    @Override public ActionResult onUse(BlockState state,World world,BlockPos pos,PlayerEntity player,Hand hand,BlockHitResult hit){
        if(!world.isClient && world.getBlockEntity(pos.down()) instanceof ContainmentChamber.Sample sample)player.openHandledScreen(sample);
        return ActionResult.success(world.isClient);
    }
    @Override public void onBreak(World world,BlockPos pos,BlockState state,PlayerEntity player){
        if(!world.isClient && player.isCreative() && world.getBlockState(pos.down()).isOf(ContainmentChamber.BLOCK))
            world.setBlockState(pos.down(),Blocks.AIR.getDefaultState(),Block.NOTIFY_ALL);
        super.onBreak(world,pos,state,player);
    }
    @Override public void onStateReplaced(BlockState state,World world,BlockPos pos,BlockState next,boolean moved){
        if(!world.isClient && !next.isOf(this) && world.getBlockState(pos.down()).isOf(ContainmentChamber.BLOCK)
            && world.getBlockState(pos.down()).get(ContainmentChamber.TALL))world.breakBlock(pos.down(),true);
        super.onStateReplaced(state,world,pos,next,moved);
    }
}
