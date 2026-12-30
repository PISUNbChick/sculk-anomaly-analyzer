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
    static final java.util.Map<Direction,VoxelShape> SHAPES=OrientedShapes.fromNorth(
        new double[]{3.06,0,3.53,13.19,12.52,10.69},
        new double[]{1.83,12.51,3.17,14.17,14.31,11.22},
        new double[]{2.44,14.3,3.88,13.56,14.58,10.33},
        new double[]{5.53,14.48,5.49,10.23,16,9.08});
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
