package dev.sculk.analyzer;

import java.util.List;
import java.util.Map;
import net.minecraft.block.*;
import net.minecraft.item.*;
import net.minecraft.registry.*;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.IntProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.*;

final class LaboratoryTable extends Block {
    static final Identifier ID=new Identifier("sculk_analyzer","laboratory_table");
    // 0 preserves desks placed in 1.8.0; 1, 2 and 3 are the linked sections.
    static final IntProperty PART=IntProperty.of("part",0,3);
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
        BLOCK=Registry.register(Registries.BLOCK,ID,new LaboratoryTable());
        return Registry.register(Registries.ITEM,ID,new BlockItem(BLOCK,new Item.Settings()));
    }
    private LaboratoryTable(){
        super(AbstractBlock.Settings.copy(Blocks.IRON_BLOCK).strength(2).nonOpaque().pistonBehavior(net.minecraft.block.piston.PistonBehavior.BLOCK));
        setDefaultState(getDefaultState().with(Properties.HORIZONTAL_FACING,Direction.NORTH).with(PART,0));
    }
    @Override protected void appendProperties(StateManager.Builder<Block,BlockState> builder){builder.add(Properties.HORIZONTAL_FACING,PART);}
    private static BlockPos cell(BlockPos center,Direction facing,int part){
        return center.offset(facing.rotateYClockwise(),part-2);
    }
    private static boolean matches(BlockState state,Direction facing,int part){
        return state.isOf(BLOCK)&&state.get(PART)==part&&state.get(Properties.HORIZONTAL_FACING)==facing;
    }
    @Override public BlockState getPlacementState(ItemPlacementContext ctx){
        World world=ctx.getWorld();BlockPos center=ctx.getBlockPos();
        Direction facing=ctx.getHorizontalPlayerFacing().getOpposite();
        for(int part:new int[]{1,3}){
            BlockPos pos=cell(center,facing,part);
            if(!world.isInBuildLimit(pos)||!world.getWorldBorder().contains(pos)
                ||!world.getBlockState(pos).isReplaceable()
                ||part==3&&(!world.isInBuildLimit(pos.up())||!world.getBlockState(pos.up()).isReplaceable())
                ||!world.doesNotIntersectEntities(null,SHAPES.get(part).get(facing).offset(pos.getX(),pos.getY(),pos.getZ())))return null;
        }
        return getDefaultState().with(Properties.HORIZONTAL_FACING,facing).with(PART,2);
    }
    @Override public void onPlaced(World world,BlockPos pos,BlockState state,net.minecraft.entity.LivingEntity placer,ItemStack stack){
        if(!world.isClient&&state.get(PART)==2){
            Direction facing=state.get(Properties.HORIZONTAL_FACING);
            for(int part:new int[]{1,3}){
                BlockPos side=cell(pos,facing,part);
                // Placement was preflighted; never replace a non-replaceable block.
                if(world.getBlockState(side).isReplaceable())
                    world.setBlockState(side,state.with(PART,part),Block.NOTIFY_ALL);
            }
        }
    }
    @Override public void onStateReplaced(BlockState state,World world,BlockPos pos,BlockState next,boolean moved){
        if(!world.isClient&&!state.isOf(next.getBlock())&&state.get(PART)!=0){
            int part=state.get(PART);Direction facing=state.get(Properties.HORIZONTAL_FACING);
            BlockPos center=pos.offset(facing.rotateYClockwise(),2-part);
            // The actually broken section drops the item. Siblings are removed without loot.
            for(int i=1;i<=3;i++){
                BlockPos sibling=cell(center,facing,i);
                if(!sibling.equals(pos)&&matches(world.getBlockState(sibling),facing,i))
                    world.setBlockState(sibling,Blocks.AIR.getDefaultState(),Block.NOTIFY_ALL);
            }
        }
        super.onStateReplaced(state,world,pos,next,moved);
    }
    @Override public BlockState rotate(BlockState state,BlockRotation rotation){return state.with(Properties.HORIZONTAL_FACING,rotation.rotate(state.get(Properties.HORIZONTAL_FACING)));}
    @Override public BlockState mirror(BlockState state,BlockMirror mirror){
        BlockState rotated=rotate(state,mirror.getRotation(state.get(Properties.HORIZONTAL_FACING)));
        int part=state.get(PART);
        return part!=0&&mirror!=BlockMirror.NONE?rotated.with(PART,4-part):rotated;
    }
    @Override public VoxelShape getOutlineShape(BlockState state,BlockView world,BlockPos pos,ShapeContext ctx){
        return SHAPES.get(state.get(PART)).get(state.get(Properties.HORIZONTAL_FACING));
    }
}
