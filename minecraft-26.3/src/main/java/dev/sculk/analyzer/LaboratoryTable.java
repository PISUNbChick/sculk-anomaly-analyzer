package dev.sculk.analyzer;

import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.*;
import net.minecraft.world.*;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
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
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

final class LaboratoryTable extends Block {
    static final Identifier ID=Identifier.fromNamespaceAndPath("sculk_analyzer","laboratory_table");
    // 0 preserves desks placed in 1.8.0; 1, 2 and 3 are the linked sections.
    static final IntegerProperty PART=IntegerProperty.create("part",0,3);
    static final List<Map<Direction,VoxelShape>> SHAPES=List.of(
        OrientedShapes.fromNorth(
            new double[]{11,0,8,16,8,16},new double[]{0,8,8,16,8.5,16},
            new double[]{0,0,15.8,11,8,16},new double[]{0,0,8,.4,8,8.5},
            new double[]{10.8,0,7.8,16,.3,16},new double[]{1,8.5,12.9,4.6,11.5,16},
            new double[]{4,8.5,14,7,11.5,16}),
        OrientedShapes.fromNorth(
            new double[]{0,15,0,16,16,16},
            new double[]{0,0,15.8,16,15,16},
            new double[]{0,0,0,0.4,15,0.5}),
        OrientedShapes.fromNorth(
            new double[]{0,15,0,16,16,16},
            new double[]{0,0,15.8,16,15,16}),
        OrientedShapes.fromNorth(
            new double[]{11,0.3,0,16,15,16},
            new double[]{0,15,0,16,16,16},
            new double[]{0,0,15.8,11,15,16},
            new double[]{10.8,0,0,16,0.3,16},
            new double[]{0.23463,16,5.5,3.77164,19,8.49581},
            new double[]{4,16,6.5,7,19,8.5},
            new double[]{8.29289,16,11.58579,11.82843,19,15.12132},
            new double[]{3,16,13,6,19,15}));
    static LaboratoryTable BLOCK;
    static Item register(){
        BLOCK=Registry.register(BuiltInRegistries.BLOCK,ID,new LaboratoryTable());
        return Registry.register(BuiltInRegistries.ITEM,ID,new BlockItem(BLOCK,AnalyzerMod.itemProps(ID).useBlockDescriptionPrefix()));
    }
    private LaboratoryTable(){
        super(AnalyzerMod.blockProps(ID).strength(2).noOcclusion().pushReaction(net.minecraft.world.level.material.PushReaction.IMMOVEABLE));
        registerDefaultState(defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.NORTH).setValue(PART,0));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder){builder.add(BlockStateProperties.HORIZONTAL_FACING,PART);}
    private static BlockPos cell(BlockPos center,Direction facing,int part){
        return center.relative(facing.getClockWise(),part-2);
    }
    private static boolean matches(BlockState state,Direction facing,int part){
        return state.is(BLOCK)&&state.getValue(PART)==part&&state.getValue(BlockStateProperties.HORIZONTAL_FACING)==facing;
    }
    @Override public BlockState getStateForPlacement(BlockPlaceContext ctx){
        Level world=ctx.getLevel();BlockPos center=ctx.getClickedPos();
        Direction facing=ctx.getHorizontalDirection().getOpposite();
        for(int part:new int[]{1,3}){
            BlockPos pos=cell(center,facing,part);
            if(!world.isInWorldBounds(pos)||!world.getWorldBorder().isWithinBounds(pos)
                ||!world.getBlockState(pos).canBeReplaced()
                ||part==3&&(!world.isInWorldBounds(pos.above())||!world.getBlockState(pos.above()).canBeReplaced())
                ||!world.isUnobstructed(null,SHAPES.get(part).get(facing).move(pos.getX(),pos.getY(),pos.getZ())))return null;
        }
        return defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,facing).setValue(PART,2);
    }
    @Override public void setPlacedBy(Level world,BlockPos pos,BlockState state,net.minecraft.world.entity.LivingEntity placer,ItemStack stack){
        if(!world.isClientSide()&&state.getValue(PART)==2){
            Direction facing=state.getValue(BlockStateProperties.HORIZONTAL_FACING);
            for(int part:new int[]{1,3}){
                BlockPos side=cell(pos,facing,part);
                // Placement was preflighted; never replace a non-replaceable block.
                if(world.getBlockState(side).canBeReplaced())
                    world.setBlock(side,state.setValue(PART,part),Block.UPDATE_ALL);
            }
        }
    }
    @Override protected void affectNeighborsAfterRemoval(BlockState state,net.minecraft.server.level.ServerLevel world,BlockPos pos,boolean moved){
        if(state.getValue(PART)!=0){
            int part=state.getValue(PART);Direction facing=state.getValue(BlockStateProperties.HORIZONTAL_FACING);
            BlockPos center=pos.relative(facing.getClockWise(),2-part);
            // The actually broken section drops the item. Siblings are removed without loot.
            for(int i=1;i<=3;i++){
                BlockPos sibling=cell(center,facing,i);
                if(!sibling.equals(pos)&&matches(world.getBlockState(sibling),facing,i))
                    world.setBlock(sibling,Blocks.AIR.defaultBlockState(),Block.UPDATE_ALL);
            }
        }
        super.affectNeighborsAfterRemoval(state,world,pos,moved);
    }
    @Override public BlockState rotate(BlockState state,Rotation rotation){return state.setValue(BlockStateProperties.HORIZONTAL_FACING,rotation.rotate(state.getValue(BlockStateProperties.HORIZONTAL_FACING)));}
    @Override public BlockState mirror(BlockState state,Mirror mirror){
        BlockState rotated=rotate(state,mirror.getRotation(state.getValue(BlockStateProperties.HORIZONTAL_FACING)));
        int part=state.getValue(PART);
        return part!=0&&mirror!=Mirror.NONE?rotated.setValue(PART,4-part):rotated;
    }
    @Override public VoxelShape getShape(BlockState state,BlockGetter world,BlockPos pos,CollisionContext ctx){
        return SHAPES.get(state.getValue(PART)).get(state.getValue(BlockStateProperties.HORIZONTAL_FACING));
    }
}
