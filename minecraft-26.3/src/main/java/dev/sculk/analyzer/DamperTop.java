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

final class DamperTop extends Block {
    static final java.util.Map<Direction,VoxelShape> SHAPES = OrientedShapes.fromNorth(
            new double[]{3.33333,0,3.33333,12.66667,1.5,12.66667},
            new double[]{3.73333,1.5,3.33333,12.66667,14.66667,12.66667},
            new double[]{3.33333,14.66667,3.33333,12.66667,16,12.66667});
    DamperTop(){
        super(AnalyzerMod.blockProps(net.minecraft.resources.Identifier.fromNamespaceAndPath("sculk_analyzer","vibration_suppressor_top")).strength(2).noOcclusion().pushReaction(PushReaction.IMMOVEABLE));
        registerDefaultState(defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.NORTH));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder){builder.add(BlockStateProperties.HORIZONTAL_FACING,BlockStateProperties.LIT);}
    @Override public BlockState rotate(BlockState state,Rotation rotation){return state.setValue(BlockStateProperties.HORIZONTAL_FACING,rotation.rotate(state.getValue(BlockStateProperties.HORIZONTAL_FACING)));}
    @Override public BlockState mirror(BlockState state,Mirror mirror){return rotate(state,mirror.getRotation(state.getValue(BlockStateProperties.HORIZONTAL_FACING)));}
    @Override public VoxelShape getShape(BlockState state,BlockGetter world,BlockPos pos,CollisionContext ctx){return SHAPES.get(state.getValue(BlockStateProperties.HORIZONTAL_FACING));}
    @Override protected InteractionResult useWithoutItem(BlockState state,Level world,BlockPos pos,Player player,BlockHitResult hit){
        var base=world.getBlockState(pos.below());
        if(FieldNetwork.paired(base))
            return FieldNetwork.DAMPER.useWithoutItem(base,world,pos.below(),player,hit);
        return InteractionResult.SUCCESS;
    }
    @Override public BlockState playerWillDestroy(Level world,BlockPos pos,BlockState state,Player player){
        if(!world.isClientSide() && player.isCreative() && FieldNetwork.paired(world.getBlockState(pos.below())))
            world.setBlock(pos.below(),Blocks.AIR.defaultBlockState(),Block.UPDATE_ALL);
        return super.playerWillDestroy(world,pos,state,player);
    }
    @Override protected void affectNeighborsAfterRemoval(BlockState state,net.minecraft.server.level.ServerLevel world,BlockPos pos,boolean moved){
        if(FieldNetwork.paired(world.getBlockState(pos.below())))world.destroyBlock(pos.below(),true);
        super.affectNeighborsAfterRemoval(state,world,pos,moved);
    }
}
