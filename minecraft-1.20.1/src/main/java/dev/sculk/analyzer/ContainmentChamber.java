package dev.sculk.analyzer;

import net.minecraft.block.*;
import net.minecraft.block.entity.*;
import net.minecraft.entity.player.*;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.*;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.registry.*;
import net.minecraft.screen.*;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.Properties;
import net.minecraft.text.Text;
import net.minecraft.util.*;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.*;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.*;

final class ContainmentChamber extends BlockWithEntity {
    static final Identifier ID = new Identifier("sculk_analyzer","containment_chamber");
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
    static final net.minecraft.state.property.BooleanProperty TALL=net.minecraft.state.property.BooleanProperty.of("tall");
    static BlockEntityType<Sample> TYPE;
    static ScreenHandlerType<ChamberHandler> SCREEN;
    static Item register() {
        BLOCK=Registry.register(Registries.BLOCK,ID,new ContainmentChamber(
                AbstractBlock.Settings.copy(Blocks.IRON_BLOCK).strength(3).nonOpaque().luminance(s->2).pistonBehavior(net.minecraft.block.piston.PistonBehavior.BLOCK)));
        TOP=Registry.register(Registries.BLOCK,new Identifier("sculk_analyzer","containment_chamber_top"),new ChamberTop());
        TYPE=Registry.register(Registries.BLOCK_ENTITY_TYPE,ID,BlockEntityType.Builder.create(Sample::new,BLOCK).build(null));
        SCREEN=Registry.register(Registries.SCREEN_HANDLER,ID,new ScreenHandlerType<>(ChamberHandler::new,net.minecraft.resource.featuretoggle.FeatureFlags.VANILLA_FEATURES));
        return Registry.register(Registries.ITEM,ID,new BlockItem(BLOCK,new Item.Settings()));
    }
    private ContainmentChamber(Settings settings) {
        super(settings);setDefaultState(getDefaultState().with(Properties.HORIZONTAL_FACING,Direction.NORTH).with(TALL,false));
    }
    @Override protected void appendProperties(StateManager.Builder<Block,BlockState> builder){builder.add(Properties.HORIZONTAL_FACING,TALL);}
    static boolean roomAbove(World world,BlockPos pos,Direction facing){
        BlockPos top=pos.up();
        return world.isInBuildLimit(top)&&world.getBlockState(top).isReplaceable()
            && world.doesNotIntersectEntities(null,ChamberTop.SHAPES.get(facing).offset(top.getX(),top.getY(),top.getZ()))
            && world.doesNotIntersectEntities(null,WIDE_LOWER.get(facing).offset(pos.getX(),pos.getY(),pos.getZ()));
    }
    @Override public BlockState getPlacementState(ItemPlacementContext ctx){
        Direction facing=ctx.getHorizontalPlayerFacing().getOpposite();
        return roomAbove(ctx.getWorld(),ctx.getBlockPos(),facing)?getDefaultState().with(Properties.HORIZONTAL_FACING,facing):null;
    }
    static boolean extend(World world,BlockPos pos,BlockState state){
        if(!state.isOf(BLOCK))return false;
        BlockState above=world.getBlockState(pos.up());
        if(!above.isOf(TOP)){
            if(!roomAbove(world,pos,state.get(Properties.HORIZONTAL_FACING)))return false;
            if(!world.setBlockState(pos.up(),TOP.getDefaultState().with(Properties.HORIZONTAL_FACING,state.get(Properties.HORIZONTAL_FACING)),Block.NOTIFY_ALL))return false;
        }
        if(!state.get(TALL))world.setBlockState(pos,state.with(TALL,true),Block.NOTIFY_ALL);
        return true;
    }
    @Override public void onPlaced(World world,BlockPos pos,BlockState state,net.minecraft.entity.LivingEntity placer,ItemStack stack){
        if(!world.isClient)extend(world,pos,state);
    }
    @Override public BlockState rotate(BlockState state,BlockRotation rotation){return state.with(Properties.HORIZONTAL_FACING,rotation.rotate(state.get(Properties.HORIZONTAL_FACING)));}
    @Override public BlockState mirror(BlockState state,BlockMirror mirror){return rotate(state,mirror.getRotation(state.get(Properties.HORIZONTAL_FACING)));}
    @Override public VoxelShape getOutlineShape(BlockState state,BlockView world,BlockPos pos,ShapeContext ctx){
        if(state.get(TALL))return WIDE_LOWER.get(state.get(Properties.HORIZONTAL_FACING));
        return LEGACY.get(state.get(Properties.HORIZONTAL_FACING));
    }
    @Override public BlockRenderType getRenderType(BlockState state){return BlockRenderType.MODEL;}
    @Override public BlockEntity createBlockEntity(BlockPos pos,BlockState state){return new Sample(pos,state);}
    @Override public ActionResult onUse(BlockState state,World world,BlockPos pos,PlayerEntity player,Hand hand,BlockHitResult hit){
        if(!world.isClient && world.getBlockEntity(pos) instanceof Sample sample){
            extend(world,pos,state);
            player.openHandledScreen(sample);
        }
        return ActionResult.success(world.isClient);
    }
    @Override public void onStateReplaced(BlockState state,World world,BlockPos pos,BlockState next,boolean moved){
        if(!state.isOf(next.getBlock()) && !world.isClient){
            if(world.getBlockEntity(pos) instanceof Sample sample)ItemScatterer.spawn(world,pos,sample.inventory);
            if(state.get(TALL) && world.getBlockState(pos.up()).isOf(TOP))
                world.setBlockState(pos.up(),Blocks.AIR.getDefaultState(),Block.NOTIFY_ALL);
        }
        super.onStateReplaced(state,world,pos,next,moved);
    }
    static int type(ItemStack stack){
        if(stack.isOf(Items.SCULK))return 0;
        if(stack.isOf(Items.SCULK_VEIN))return 1;
        if(stack.isOf(Items.SCULK_SENSOR))return 2;
        if(stack.isOf(Items.CALIBRATED_SCULK_SENSOR))return 3;
        if(stack.isOf(Items.SCULK_CATALYST))return 4;
        if(stack.isOf(Items.SCULK_SHRIEKER))return 5;
        return -1;
    }
    static final class Sample extends BlockEntity implements NamedScreenHandlerFactory {
        private boolean loading;
        final SimpleInventory inventory=new SimpleInventory(1){
            @Override public int getMaxCountPerStack(){return 1;}
            @Override public boolean isValid(int slot,ItemStack stack){return slot==0 && type(stack)>=0;}
            @Override public boolean canPlayerUse(PlayerEntity player){
                return world!=null && world.getBlockEntity(pos)==Sample.this && player.squaredDistanceTo(Vec3d.ofCenter(pos))<=64;
            }
        };
        Sample(BlockPos pos,BlockState state){
            super(state.isOf(Microscope.BLOCK) ? Microscope.TYPE : TYPE,pos,state);
            inventory.addListener(inv->{
                if(loading || world==null || world.isClient)return;
                markDirty();
                world.updateListeners(pos,getCachedState(),getCachedState(),Block.NOTIFY_LISTENERS);
                if(world instanceof net.minecraft.server.world.ServerWorld server)server.getChunkManager().markForUpdate(pos);
            });
        }
        ItemStack specimen(){return inventory.getStack(0);}
        @Override public Text getDisplayName(){return Text.translatable(getType() == Microscope.TYPE ? "block.sculk_analyzer.microscope" : "block.sculk_analyzer.containment_chamber");}
        @Override public ScreenHandler createMenu(int sync,PlayerInventory player,PlayerEntity entity){return new ChamberHandler(sync,player,inventory,getType() == Microscope.TYPE,entity);}
        @Override protected void writeNbt(NbtCompound nbt){super.writeNbt(nbt);nbt.put("Sample",specimen().writeNbt(new NbtCompound()));}
        @Override public void readNbt(NbtCompound nbt){
            super.readNbt(nbt);
            ItemStack item=ItemStack.fromNbt(nbt.getCompound("Sample"));
            if(type(item)<0)item=ItemStack.EMPTY;
            else item.setCount(1);
            loading=true;inventory.setStack(0,item);loading=false;
        }
        @Override public NbtCompound toInitialChunkDataNbt(){return createNbt();}
        @Override public BlockEntityUpdateS2CPacket toUpdatePacket(){return BlockEntityUpdateS2CPacket.create(this);}
    }
}
