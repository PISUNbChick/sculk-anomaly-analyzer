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

final class DamperTop extends Block {
    static final java.util.Map<Direction,VoxelShape> SHAPES = OrientedShapes.fromNorth(
            new double[]{3.33333,0,3.33333,12.66667,1.5,12.66667},
            new double[]{3.73333,1.5,3.33333,12.66667,14.66667,12.66667},
            new double[]{3.33333,14.66667,3.33333,12.66667,16,12.66667});
    DamperTop(){
        super(AbstractBlock.Settings.copy(Blocks.IRON_BLOCK).strength(2).nonOpaque().pistonBehavior(PistonBehavior.BLOCK));
        setDefaultState(getDefaultState().with(Properties.HORIZONTAL_FACING,Direction.NORTH));
    }
    @Override protected void appendProperties(StateManager.Builder<Block,BlockState> builder){builder.add(Properties.HORIZONTAL_FACING,Properties.LIT);}
    @Override public BlockState rotate(BlockState state,BlockRotation rotation){return state.with(Properties.HORIZONTAL_FACING,rotation.rotate(state.get(Properties.HORIZONTAL_FACING)));}
    @Override public BlockState mirror(BlockState state,BlockMirror mirror){return rotate(state,mirror.getRotation(state.get(Properties.HORIZONTAL_FACING)));}
    @Override public VoxelShape getOutlineShape(BlockState state,BlockView world,BlockPos pos,ShapeContext ctx){return SHAPES.get(state.get(Properties.HORIZONTAL_FACING));}
    @Override public ActionResult onUse(BlockState state,World world,BlockPos pos,PlayerEntity player,Hand hand,BlockHitResult hit){
        var base=world.getBlockState(pos.down());
        if(FieldNetwork.paired(base))
            return FieldNetwork.DAMPER.onUse(base,world,pos.down(),player,hand,hit);
        return ActionResult.success(world.isClient);
    }
    @Override public void onBreak(World world,BlockPos pos,BlockState state,PlayerEntity player){
        if(!world.isClient && player.isCreative() && FieldNetwork.paired(world.getBlockState(pos.down())))
            world.setBlockState(pos.down(),Blocks.AIR.getDefaultState(),Block.NOTIFY_ALL);
        super.onBreak(world,pos,state,player);
    }
    @Override public void onStateReplaced(BlockState state,World world,BlockPos pos,BlockState next,boolean moved){
        if(!world.isClient && !next.isOf(this) && FieldNetwork.paired(world.getBlockState(pos.down())))world.breakBlock(pos.down(),true);
        super.onStateReplaced(state,world,pos,next,moved);
    }
}
