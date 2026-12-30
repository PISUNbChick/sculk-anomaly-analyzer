package dev.sculk.analyzer;

import java.util.Arrays;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.CraftingInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.recipe.RecipeType;
import net.minecraft.registry.Registries;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.state.property.Properties;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.event.GameEvent;

public final class SeismographGameTest implements FabricGameTest {
    @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, tickLimit = 100, batchId = "vibrations")
    public void detectsVibrationAndPersists(TestContext context) {
        BlockPos p=new BlockPos(2,2,2), absolute=context.getAbsolutePos(p);
        var world=context.getWorld();
        var block=Registries.BLOCK.get(SeismographBlock.ID);
        var item=Registries.ITEM.get(SeismographBlock.ID);
        var owner=new ScreenHandler(null,0) {
            @Override public ItemStack quickMove(PlayerEntity player,int slot){return ItemStack.EMPTY;}
            @Override public boolean canUse(PlayerEntity player){return true;}
        };
        var grid=new CraftingInventory(owner,3,3);
        var ingredients=new net.minecraft.item.Item[]{Items.IRON_INGOT,Items.GLASS_PANE,Items.IRON_INGOT,
                Items.IRON_INGOT,Items.SCULK_SENSOR,Items.IRON_INGOT,Items.COPPER_INGOT,Items.REDSTONE,Items.COPPER_INGOT};
        for(int i=0;i<9;i++)grid.setStack(i,new ItemStack(ingredients[i]));
        var recipe=world.getRecipeManager().getFirstMatch(RecipeType.CRAFTING,grid,world).orElseThrow();
        if(!recipe.craft(grid,world.getRegistryManager()).isOf(item))throw new AssertionError("Wrong seismograph recipe");
        context.setBlockState(p,block.getDefaultState());
        var recorder=(SeismographBlock.Recorder)world.getBlockEntity(absolute);
        if(recorder==null||recorder.snapshot().count()!=0)throw new AssertionError("Missing new recorder");
        var drops=Block.getDroppedStacks(block.getDefaultState(),world,absolute,recorder);
        if(drops.size()!=1||!drops.get(0).isOf(item))throw new AssertionError("Wrong seismograph drop");
        context.runAtTick(3,()->world.emitGameEvent(GameEvent.STEP,Vec3d.ofCenter(absolute.east(3)),
                GameEvent.Emitter.of(Blocks.STONE.getDefaultState())));
        context.runAtTick(15,()->{
            var data=recorder.snapshot();
            if(data.count()!=1||!data.event().contains("step")||Math.abs(data.distance()-3)>0.1
                    ||data.history()[23]<=0||!world.getBlockState(absolute).get(Properties.LIT))
                throw new AssertionError("Real game event not recorded: "+data);
            var saved=new SeismographBlock.Recorder(absolute,world.getBlockState(absolute));
            saved.readNbt(recorder.createNbt());
            if(!Arrays.equals(data.history(),saved.snapshot().history())||saved.snapshot().count()!=1)
                throw new AssertionError("NBT history lost");
            var buffer=PacketByteBufs.create();
            try{
                data.write(buffer);
                var decoded=SeismographBlock.Snapshot.read(buffer);
                if(decoded==null||decoded.count()!=1||!decoded.pos().equals(absolute)||!Arrays.equals(data.history(),decoded.history()))
                    throw new AssertionError("Snapshot wire format");
                buffer.clear();data.write(buffer);buffer.writeByte(0);
                if(SeismographBlock.Snapshot.read(buffer)!=null)throw new AssertionError("Invalid snapshot accepted");
            }finally{buffer.release();}
        });
        context.runAtTick(32,()->{
            if(world.getBlockState(absolute).get(Properties.LIT))throw new AssertionError("Screen did not return to idle");
            world.emitGameEvent(GameEvent.STEP,Vec3d.ofCenter(absolute.east(12)),GameEvent.Emitter.of(Blocks.STONE.getDefaultState()));
        });
        context.runAtTick(48,()->{
            if(recorder.snapshot().count()!=1)throw new AssertionError("Out-of-range event was recorded");
            context.setBlockState(p.east(),Blocks.WHITE_WOOL);
            world.emitGameEvent(GameEvent.STEP,Vec3d.ofCenter(absolute.east(3)),GameEvent.Emitter.of(Blocks.STONE.getDefaultState()));
        });
        context.runAtTick(66,()->{
            if(recorder.snapshot().count()!=1)throw new AssertionError("Wool occlusion ignored");
            context.complete();
        });
    }
}
