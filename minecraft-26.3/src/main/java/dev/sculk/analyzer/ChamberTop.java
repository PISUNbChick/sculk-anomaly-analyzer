package dev.sculk.analyzer;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

final class ChamberTop extends Block {
    static final java.util.Map<Direction,VoxelShape> SHAPES=OrientedShapes.fromNorth(
        new double[]{3.06,0,3.53,13.19,12.52,10.69},
        new double[]{1.83,12.51,3.17,14.17,14.31,11.22},
        new double[]{2.44,14.3,3.88,13.56,14.58,10.33},
        new double[]{5.53,14.48,5.49,10.23,16,9.08});
    ChamberTop(){
        super(AnalyzerMod.blockProps(net.minecraft.resources.Identifier.fromNamespaceAndPath("sculk_analyzer","containment_chamber_top")).strength(3).noOcclusion().lightLevel(s->2).pushReaction(PushReaction.IMMOVEABLE));
        registerDefaultState(defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.NORTH));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder){builder.add(BlockStateProperties.HORIZONTAL_FACING);}
    @Override public BlockState rotate(BlockState state,Rotation rotation){return state.setValue(BlockStateProperties.HORIZONTAL_FACING,rotation.rotate(state.getValue(BlockStateProperties.HORIZONTAL_FACING)));}
    @Override public BlockState mirror(BlockState state,Mirror mirror){return rotate(state,mirror.getRotation(state.getValue(BlockStateProperties.HORIZONTAL_FACING)));}
    @Override public VoxelShape getShape(BlockState state,BlockGetter world,BlockPos pos,CollisionContext ctx){return SHAPES.get(state.getValue(BlockStateProperties.HORIZONTAL_FACING));}
    @Override protected InteractionResult useWithoutItem(BlockState state,Level world,BlockPos pos,Player player,BlockHitResult hit){
        if(!world.isClientSide() && world.getBlockEntity(pos.below()) instanceof ContainmentChamber.Sample sample)player.openMenu(sample);
        return InteractionResult.SUCCESS;
    }
    @Override public BlockState playerWillDestroy(Level world,BlockPos pos,BlockState state,Player player){
        if(!world.isClientSide() && player.isCreative() && world.getBlockState(pos.below()).is(ContainmentChamber.BLOCK))
            world.setBlock(pos.below(),Blocks.AIR.defaultBlockState(),Block.UPDATE_ALL);
        return super.playerWillDestroy(world,pos,state,player);
    }
    @Override protected void affectNeighborsAfterRemoval(BlockState state,net.minecraft.server.level.ServerLevel world,BlockPos pos,boolean moved){
        if(world.getBlockState(pos.below()).is(ContainmentChamber.BLOCK)
            && world.getBlockState(pos.below()).getValue(ContainmentChamber.TALL))world.destroyBlock(pos.below(),true);
        super.affectNeighborsAfterRemoval(state,world,pos,moved);
    }
}
