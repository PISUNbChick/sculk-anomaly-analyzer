package dev.sculk.analyzer;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.util.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

final class ContainmentChamber extends BaseEntityBlock {
    static final Identifier ID = Identifier.fromNamespaceAndPath("sculk_analyzer","containment_chamber");
    static ContainmentChamber BLOCK;
    static ChamberTop TOP;
    private static final java.util.Map<Direction,VoxelShape> WIDE_LOWER = OrientedShapes.fromNorth(
            new double[]{.5,0,2,15.5,2,14},
            new double[]{1.375,2,2.375,14.625,5,13},
            new double[]{2,5,3,14,5.5,13},
            new double[]{2.375,5.5,2.875,13.625,16,13.25});
    private static final java.util.Map<Direction,VoxelShape> LEGACY = OrientedShapes.fromNorth(
            new double[]{.5,0.0,2,15.5,1.0,14},
            new double[]{1.375,1.0,2.375,14.625,2.5,13},
            new double[]{2,2.5,3,14,2.75,13},
            new double[]{2.375,2.75,2.875,13.625,8.0,13.25},
            new double[]{2.375,8.0,2.875,13.625,13.75,13.25},
            new double[]{2,13.75,3,14,14.0,13},
            new double[]{1.5,14.0,2.125,14.5,15.0,13.5},
            new double[]{2,15.0,3,14,15.25,13},
            new double[]{5.5,15.25,5.5,10.5,16.0,10.5});
    static final net.minecraft.world.level.block.state.properties.BooleanProperty TALL=net.minecraft.world.level.block.state.properties.BooleanProperty.create("tall");
    static BlockEntityType<Sample> TYPE;
    static MenuType<ChamberHandler> SCREEN;
    static Item register() {
        BLOCK=Registry.register(BuiltInRegistries.BLOCK,ID,new ContainmentChamber(
                AnalyzerMod.blockProps(ID).strength(3).noOcclusion().lightLevel(s->2).pushReaction(net.minecraft.world.level.material.PushReaction.IMMOVEABLE)));
        TOP=Registry.register(BuiltInRegistries.BLOCK,Identifier.fromNamespaceAndPath("sculk_analyzer","containment_chamber_top"),new ChamberTop());
        TYPE=Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,ID,new BlockEntityType<>(Sample::new,java.util.Set.of(BLOCK)));
        SCREEN=Registry.register(BuiltInRegistries.MENU,ID,new MenuType<>(ChamberHandler::new,net.minecraft.world.flag.FeatureFlags.VANILLA_SET));
        return Registry.register(BuiltInRegistries.ITEM,ID,new BlockItem(BLOCK,AnalyzerMod.itemProps(ID).useBlockDescriptionPrefix()));
    }
    private ContainmentChamber(Properties settings) {
        super(settings);registerDefaultState(defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.NORTH).setValue(TALL,false));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder){builder.add(BlockStateProperties.HORIZONTAL_FACING,TALL);}
    static boolean roomAbove(Level world,BlockPos pos,Direction facing){
        BlockPos top=pos.above();
        return world.isInWorldBounds(top)&&world.getBlockState(top).canBeReplaced()
            && world.isUnobstructed(null,ChamberTop.SHAPES.get(facing).move(top.getX(),top.getY(),top.getZ()))
            && world.isUnobstructed(null,WIDE_LOWER.get(facing).move(pos.getX(),pos.getY(),pos.getZ()));
    }
    @Override public BlockState getStateForPlacement(BlockPlaceContext ctx){
        Direction facing=ctx.getHorizontalDirection().getOpposite();
        return roomAbove(ctx.getLevel(),ctx.getClickedPos(),facing)?defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,facing):null;
    }
    static boolean extend(Level world,BlockPos pos,BlockState state){
        if(!state.is(BLOCK))return false;
        BlockState above=world.getBlockState(pos.above());
        if(!above.is(TOP)){
            if(!roomAbove(world,pos,state.getValue(BlockStateProperties.HORIZONTAL_FACING)))return false;
            if(!world.setBlock(pos.above(),TOP.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,state.getValue(BlockStateProperties.HORIZONTAL_FACING)),Block.UPDATE_ALL))return false;
        }
        if(!state.getValue(TALL))world.setBlock(pos,state.setValue(TALL,true),Block.UPDATE_ALL);
        return true;
    }
    @Override public void setPlacedBy(Level world,BlockPos pos,BlockState state,net.minecraft.world.entity.LivingEntity placer,ItemStack stack){
        if(!world.isClientSide())extend(world,pos,state);
    }
    @Override public BlockState rotate(BlockState state,Rotation rotation){return state.setValue(BlockStateProperties.HORIZONTAL_FACING,rotation.rotate(state.getValue(BlockStateProperties.HORIZONTAL_FACING)));}
    @Override public BlockState mirror(BlockState state,Mirror mirror){return rotate(state,mirror.getRotation(state.getValue(BlockStateProperties.HORIZONTAL_FACING)));}
    @Override public VoxelShape getShape(BlockState state,BlockGetter world,BlockPos pos,CollisionContext ctx){
        if(state.getValue(TALL))return WIDE_LOWER.get(state.getValue(BlockStateProperties.HORIZONTAL_FACING));
        return LEGACY.get(state.getValue(BlockStateProperties.HORIZONTAL_FACING));
    }
    @Override public RenderShape getRenderShape(BlockState state){return RenderShape.MODEL;}
    @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state){return new Sample(pos,state);}
    @Override protected InteractionResult useWithoutItem(BlockState state,Level world,BlockPos pos,Player player,BlockHitResult hit){
        if(!world.isClientSide() && world.getBlockEntity(pos) instanceof Sample sample){
            extend(world,pos,state);
            player.openMenu(sample);
        }
        return InteractionResult.SUCCESS;
    }
    @Override protected void affectNeighborsAfterRemoval(BlockState state,net.minecraft.server.level.ServerLevel world,BlockPos pos,boolean moved){
        {
            
            if(state.getValue(TALL) && world.getBlockState(pos.above()).is(TOP))
                world.setBlock(pos.above(),Blocks.AIR.defaultBlockState(),Block.UPDATE_ALL);
        }
        super.affectNeighborsAfterRemoval(state,world,pos,moved);
    }
    static int type(ItemStack stack){
        if(stack.is(Items.SCULK))return 0;
        if(stack.is(Items.SCULK_VEIN))return 1;
        if(stack.is(Items.SCULK_SENSOR))return 2;
        if(stack.is(Items.CALIBRATED_SCULK_SENSOR))return 3;
        if(stack.is(Items.SCULK_CATALYST))return 4;
        if(stack.is(Items.SCULK_SHRIEKER))return 5;
        return -1;
    }
    static final class Sample extends BlockEntity implements MenuProvider {
        private boolean loading;
        final SimpleContainer inventory=new SimpleContainer(1){
            @Override public void setChanged(){
                super.setChanged();
                if(loading || level==null || level.isClientSide())return;
                Sample.this.setChanged();
                level.sendBlockUpdated(worldPosition,getBlockState(),getBlockState(),Block.UPDATE_CLIENTS);
                if(level instanceof net.minecraft.server.level.ServerLevel server)server.getChunkSource().blockChanged(worldPosition);
            }
            @Override public int getMaxStackSize(){return 1;}
            @Override public boolean canPlaceItem(int slot,ItemStack stack){return slot==0 && type(stack)>=0;}
            @Override public boolean stillValid(Player player){
                return level!=null && level.getBlockEntity(worldPosition)==Sample.this && player.distanceToSqr(Vec3.atCenterOf(worldPosition))<=64;
            }
        };
        Sample(BlockPos pos,BlockState state){
            super(state.is(Microscope.BLOCK) ? Microscope.TYPE : TYPE,pos,state);

        }
        ItemStack specimen(){return inventory.getItem(0);}
        @Override public Component getDisplayName(){return Component.translatable(getType() == Microscope.TYPE ? "block.sculk_analyzer.microscope" : "block.sculk_analyzer.containment_chamber");}
        @Override public AbstractContainerMenu createMenu(int sync,Inventory player,Player entity){return new ChamberHandler(sync,player,inventory,getType() == Microscope.TYPE,entity);}
        @Override public void preRemoveSideEffects(BlockPos pos,BlockState state){if(level!=null&&!level.isClientSide())Containers.dropContents(level,pos,inventory);super.preRemoveSideEffects(pos,state);}
        @Override protected void saveAdditional(net.minecraft.world.level.storage.ValueOutput nbt){super.saveAdditional(nbt);nbt.store("Sample",ItemStack.OPTIONAL_CODEC,specimen());}
        @Override protected void loadAdditional(net.minecraft.world.level.storage.ValueInput nbt){
            super.loadAdditional(nbt);
            ItemStack item=nbt.read("Sample",ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
            if(type(item)<0)item=ItemStack.EMPTY;
            else item.setCount(1);
            loading=true;inventory.setItem(0,item);loading=false;
        }
        @Override public CompoundTag getUpdateTag(net.minecraft.core.HolderLookup.Provider registries){return saveWithoutMetadata(registries);}
        @Override public ClientboundBlockEntityDataPacket getUpdatePacket(){return ClientboundBlockEntityDataPacket.create(this);}
    }
}
