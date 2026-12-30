package dev.sculk.analyzer;

import java.util.UUID;
import com.mojang.authlib.GameProfile;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.CraftingInventory;
import net.minecraft.item.*;
import net.minecraft.recipe.RecipeType;
import net.minecraft.registry.Registries;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.test.*;
import net.minecraft.util.*;
import net.minecraft.util.math.*;

public final class EquipmentGameTest implements FabricGameTest {
    @GameTest(templateName=EMPTY_STRUCTURE, batchId="equipment")
    public void chamberAndScanner(TestContext ctx){
        BlockPos p=new BlockPos(1,2,1),absolute=ctx.getAbsolutePos(p);
        var world=ctx.getWorld();
        ctx.setBlockState(p,ContainmentChamber.BLOCK);
        var sample=(ContainmentChamber.Sample)world.getBlockEntity(absolute);
        PlayerEntity player=new PlayerEntity(world,absolute.west(),0,new GameProfile(UUID.randomUUID(),"Researcher")){
            @Override public boolean isSpectator(){return false;}
            @Override public boolean isCreative(){return false;}
        };
        var menu=new ChamberHandler(0,player.getInventory(),sample.inventory);
        var other=new ChamberHandler(1,player.getInventory(),sample.inventory);
        var variants=new Item[]{Items.SCULK,Items.SCULK_VEIN,Items.SCULK_SENSOR,Items.CALIBRATED_SCULK_SENSOR,Items.SCULK_CATALYST,Items.SCULK_SHRIEKER};
        if(!menu.canUse(player)||menu.getSlot(0).canInsert(new ItemStack(Items.DIRT)))throw new AssertionError("Invalid slot permissions");
        for(int i=0;i<variants.length;i++){
            player.getInventory().setStack(9,new ItemStack(variants[i],3));
            if(menu.quickMove(player,1).isEmpty() || sample.specimen().getCount()!=1 || player.getInventory().getStack(9).getCount()!=2)
                throw new AssertionError("Sample insertion failed "+i);
            if(ContainmentChamber.type(other.specimen())!=i || sample.toUpdatePacket()==null)
                throw new AssertionError("Sample not synchronized "+i);
            var cloned=new ContainmentChamber.Sample(absolute,sample.getCachedState());
            cloned.readNbt(sample.createNbt());
            if(!ItemStack.areEqual(cloned.specimen(),sample.specimen()))throw new AssertionError("Lost specimen NBT");
            if(!menu.quickMove(player,1).isEmpty())throw new AssertionError("Overfilled sample");
            if(other.quickMove(player,0).isEmpty()||!sample.specimen().isEmpty())throw new AssertionError("Failed removal");
            player.getInventory().clear();
        }
        menu.setCursorStack(new ItemStack(Items.SCULK,3)); menu.onSlotClick(0,0,net.minecraft.screen.slot.SlotActionType.PICKUP,player); if(sample.specimen().getCount()!=1||menu.getCursorStack().getCount()!=2)throw new AssertionError("Normal click did not limit sample"); menu.setCursorStack(ItemStack.EMPTY); menu.onSlotClick(0,0,net.minecraft.screen.slot.SlotActionType.PICKUP,player); if(!sample.specimen().isEmpty()||menu.getCursorStack().getCount()!=1)throw new AssertionError("Normal click removal failed"); menu.setCursorStack(ItemStack.EMPTY);
        player.getInventory().setStack(9,new ItemStack(Items.DIRT));
        if(!menu.quickMove(player,1).isEmpty()||!sample.specimen().isEmpty())throw new AssertionError("Non-sculk accepted");
        player.getInventory().setStack(9,new ItemStack(Items.SCULK_CATALYST));
        menu.quickMove(player,1);
        ctx.setBlockState(p.up(),Blocks.STONE);
        if(ContainmentChamber.extend(world,absolute,world.getBlockState(absolute)) || !sample.specimen().isOf(Items.SCULK_CATALYST))throw new AssertionError("Legacy upgrade must not replace obstruction");
        ctx.setBlockState(p.up(),Blocks.AIR);
        if(!ContainmentChamber.extend(world,absolute,world.getBlockState(absolute)) || world.getBlockEntity(absolute)!=sample ||
           !sample.specimen().isOf(Items.SCULK_CATALYST)||!world.getBlockState(absolute.up()).isOf(ContainmentChamber.TOP)
           ||!world.getBlockState(absolute).get(ContainmentChamber.TALL))throw new AssertionError("Legacy upgrade lost specimen or upper half");
        world.breakBlock(absolute.up(),true);
        var drops=world.getEntitiesByClass(ItemEntity.class,new Box(absolute).expand(2),e->e.getStack().isOf(Items.SCULK_CATALYST));
        if(drops.stream().mapToInt(e->e.getStack().getCount()).sum()!=1 || menu.canUse(player)
            ||world.getBlockState(absolute).isOf(ContainmentChamber.BLOCK)||countDrops(world,absolute,ContainmentChamber.BLOCK.asItem())!=1)
            throw new AssertionError("Upper removal or sample drop failed");
        // Actual item placement: require upper space and consume just one item.
        ctx.setBlockState(p.down(),Blocks.STONE);
        var chamberStack=new ItemStack(ContainmentChamber.BLOCK.asItem(),2);
        player.setStackInHand(Hand.MAIN_HAND,chamberStack);
        var hit=new net.minecraft.util.hit.BlockHitResult(Vec3d.ofCenter(absolute).subtract(0,.5,0),Direction.UP,absolute.down(),false);
        ctx.setBlockState(p.up(),Blocks.STONE);
        chamberStack.useOnBlock(new ItemUsageContext(player,Hand.MAIN_HAND,hit));
        if(chamberStack.getCount()!=2||!world.getBlockState(absolute.up()).isOf(Blocks.STONE)||world.getBlockState(absolute).isOf(ContainmentChamber.BLOCK))
            throw new AssertionError("Placement through ceiling");
        ctx.setBlockState(p.up(),Blocks.AIR);
        chamberStack.useOnBlock(new ItemUsageContext(player,Hand.MAIN_HAND,hit));
        if(chamberStack.getCount()!=1||!world.getBlockState(absolute).get(ContainmentChamber.TALL)||!world.getBlockState(absolute.up()).isOf(ContainmentChamber.TOP)
           ||world.getBlockState(absolute.up()).get(net.minecraft.state.property.Properties.HORIZONTAL_FACING)!=world.getBlockState(absolute).get(net.minecraft.state.property.Properties.HORIZONTAL_FACING)
           ||world.getBlockState(absolute.up()).getCollisionShape(world,absolute.up()).isEmpty())throw new AssertionError("Two-block placement");
        ((ContainmentChamber.Sample)world.getBlockEntity(absolute)).inventory.setStack(0,new ItemStack(Items.SCULK_SENSOR));
        world.breakBlock(absolute,true);
        if(world.getBlockState(absolute.up()).isOf(ContainmentChamber.TOP)||countDrops(world,absolute,ContainmentChamber.BLOCK.asItem())!=2||countDrops(world,absolute,Items.SCULK_SENSOR)!=1)
            throw new AssertionError("Lower removal or duplicate drops");
        var scanner=Registries.ITEM.get(FieldScanner.ID);
        player.setPosition(absolute.getX()+.5,absolute.getY(),absolute.getZ()+.5);
        player.setStackInHand(Hand.MAIN_HAND,new ItemStack(scanner));
        ItemStack journal=new ItemStack(AnalyzerMod.JOURNAL);player.setStackInHand(Hand.OFF_HAND,journal);
        ctx.setBlockState(p.east(3),Blocks.SCULK_SENSOR);
        ctx.setBlockState(p.south(6),Blocks.SCULK_CATALYST);
        // Player may stand inside a sculk vein. The origin must not overflow the scan packet.
        ctx.setBlockState(p,Blocks.SCULK);
        var small=AnalyzerBlock.scan(world,absolute,5); var large=AnalyzerBlock.scan(world,absolute,10); var near=new ScanResult.Hit(3,0,0,2); var far=new ScanResult.Hit(0,0,6,4); if(!small.hits().contains(near)||small.hits().contains(far)||!large.hits().containsAll(java.util.List.of(near,far))||large.hits().stream().anyMatch(h->h.squared()==0))
            throw new AssertionError("Portable scan range");
        if(FieldScanner.find(world,absolute).squared()!=0 || FieldScanner.pitch(0)!=2f || FieldScanner.pitch(10)!=.5f
            ||FieldScanner.pitch(2)<=FieldScanner.pitch(8)||FieldScanner.interval(2)>=FieldScanner.interval(8))
            throw new AssertionError("Detector proximity note mapping");
        ctx.setBlockState(p,Blocks.AIR);
        var nearest=FieldScanner.find(world,absolute);
        if(nearest==null || nearest.squared()>9)throw new AssertionError("No nearby sculk detection");
        scanner.use(world,player,Hand.MAIN_HAND);
        if(!FieldScanner.active(player.getMainHandStack())||!JournalItem.pages(journal).isEmpty()
            ||StationSession.act(player,4,-1,"",""))throw new AssertionError("Detector toggle or obsolete radar session");
        scanner.use(world,player,Hand.MAIN_HAND);
        if(FieldScanner.active(player.getMainHandStack()))throw new AssertionError("Detector toggle off");
        player.setStackInHand(Hand.MAIN_HAND,ItemStack.EMPTY);
        var owner=new ScreenHandler(null,0){
            @Override public ItemStack quickMove(PlayerEntity player,int slot){return ItemStack.EMPTY;}
            @Override public boolean canUse(PlayerEntity player){return true;}
        };
        var grid=new CraftingInventory(owner,3,3);
        Item[][] ingredients={{Items.IRON_INGOT,Items.GLASS_PANE,Items.IRON_INGOT,Items.GLASS_PANE,Items.AMETHYST_SHARD,Items.GLASS_PANE,Items.COPPER_INGOT,Items.REDSTONE,Items.COPPER_INGOT},
            {Items.AIR,Items.COPPER_INGOT,Items.GLASS_PANE,Items.REDSTONE,Items.SCULK_SENSOR,Items.IRON_INGOT,Items.COPPER_INGOT,Items.IRON_INGOT,Items.COPPER_INGOT}};
        Item[] outputs={ContainmentChamber.BLOCK.asItem(),scanner};
        for(int i=0;i<2;i++){
            grid.clear();for(int k=0;k<9;k++)grid.setStack(k,new ItemStack(ingredients[i][k]));
            var recipe=world.getRecipeManager().getFirstMatch(RecipeType.CRAFTING,grid,world).orElseThrow();
            if(!recipe.craft(grid,world.getRegistryManager()).isOf(outputs[i]))throw new AssertionError("Recipe mismatch "+i);
        }
        ctx.complete();
    }
    @GameTest(templateName=EMPTY_STRUCTURE, batchId="equipment")
    public void tableAndWideShapes(TestContext ctx){
        BlockPos p=new BlockPos(1,2,1),absolute=ctx.getAbsolutePos(p);
        var world=ctx.getWorld();
        ctx.setBlockState(p.down(),Blocks.STONE);
        PlayerEntity player=new PlayerEntity(world,absolute.west(2),0,new GameProfile(UUID.randomUUID(),"LabBuilder")){
            @Override public boolean isSpectator(){return false;}
            @Override public boolean isCreative(){return false;}
        };
        var owner=new ScreenHandler(null,0){
            @Override public ItemStack quickMove(PlayerEntity player,int slot){return ItemStack.EMPTY;}
            @Override public boolean canUse(PlayerEntity player){return true;}
        };
        var grid=new CraftingInventory(owner,3,3);
        Item[] ingredients={Items.OAK_PLANKS,Items.BOOK,Items.SPRUCE_PLANKS,Items.IRON_INGOT,Items.PAPER,Items.IRON_INGOT,Items.IRON_INGOT,Items.AIR,Items.IRON_INGOT};
        for(int i=0;i<9;i++)grid.setStack(i,new ItemStack(ingredients[i]));
        var recipe=world.getRecipeManager().getFirstMatch(RecipeType.CRAFTING,grid,world).orElseThrow();
        Item table=LaboratoryTable.BLOCK.asItem();
        if(!recipe.craft(grid,world.getRegistryManager()).isOf(table))throw new AssertionError("Laboratory table recipe");
        var states=net.minecraft.state.property.Properties.HORIZONTAL_FACING;
        var hit=new net.minecraft.util.hit.BlockHitResult(Vec3d.ofCenter(absolute).subtract(0,.5,0),Direction.UP,absolute.down(),false);
        int expectedDrops=0;
        // A table from the previous 1.8.0 keeps its single-cell model and drops normally.
        ctx.setBlockState(p,LaboratoryTable.BLOCK);
        if(world.getBlockState(absolute).get(LaboratoryTable.PART)!=0)throw new AssertionError("Legacy table part");
        world.breakBlock(absolute,true);
        if(countDrops(world,absolute,table)!=++expectedDrops)throw new AssertionError("Legacy table loot");
        int iteration=0;
        for(Direction facing:new Direction[]{Direction.NORTH,Direction.EAST,Direction.SOUTH,Direction.WEST}){
            player.setYaw(facing.getOpposite().asRotation());
            ItemStack stack=new ItemStack(table,2);
            player.setStackInHand(Hand.MAIN_HAND,stack);
            Direction width=facing.rotateYClockwise();
            BlockPos left=absolute.offset(width,-1),right=absolute.offset(width);
            // Obstructions on either side prevent placement without spending a table.
            for(BlockPos blocked:new BlockPos[]{left,right,right.up()}){
                world.setBlockState(blocked,Blocks.STONE.getDefaultState(),net.minecraft.block.Block.NOTIFY_ALL);
                stack.useOnBlock(new ItemUsageContext(player,Hand.MAIN_HAND,hit));
                if(stack.getCount()!=2||!world.getBlockState(absolute).isAir()||!world.getBlockState(blocked).isOf(Blocks.STONE))
                    throw new AssertionError("Blocked three-cell placement "+facing);
                world.setBlockState(blocked,Blocks.AIR.getDefaultState(),net.minecraft.block.Block.NOTIFY_ALL);
            }
            stack.useOnBlock(new ItemUsageContext(player,Hand.MAIN_HAND,hit));
            if(stack.getCount()!=1)throw new AssertionError("Exactly one item consumed "+facing);
            for(int part=1;part<=3;part++){
                BlockPos cell=absolute.offset(width,part-2);
                var state=world.getBlockState(cell);
                if(!state.isOf(LaboratoryTable.BLOCK)||state.get(states)!=facing||state.get(LaboratoryTable.PART)!=part)
                    throw new AssertionError("Three-cell placement "+facing+" part "+part);
                var bb=state.getCollisionShape(world,cell).getBoundingBox();
                double height=part==3?19.0/16:1.0;
                if(Math.abs(bb.maxY-height)>1e-6||bb.minX!=0||bb.maxX!=1||bb.minZ!=0||bb.maxZ!=1)
                    throw new AssertionError("Full-height table shape "+part+" "+facing);
                if(part!=3&&!state.isSideSolidFullSquare(world,cell,Direction.UP))
                    throw new AssertionError("Equipment support is not solid "+part+" "+facing);
                if(part==2){
                    double x=8.2/16,z=.25/16;
                    double[] point=switch(facing){
                        case NORTH -> new double[]{x,z};
                        case EAST -> new double[]{1-z,x};
                        case SOUTH -> new double[]{1-x,1-z};
                        case WEST -> new double[]{z,1-x};
                        default -> throw new AssertionError("Vertical facing");
                    };
                    if(state.getCollisionShape(world,cell).getBoundingBoxes().stream().anyMatch(b->b.contains(point[0],.25,point[1])))
                        throw new AssertionError("Invisible middle leg "+facing);
                }

            }
            // Use the ordinary item-on-block path exactly as a player would.
            var stationBlock=Registries.BLOCK.get(new Identifier("sculk_analyzer","analyzer"));
            var surface=new net.minecraft.util.hit.BlockHitResult(Vec3d.ofCenter(absolute).add(0,.5,0),Direction.UP,absolute,false);
            var deviceHit=new net.minecraft.util.hit.BlockHitResult(Vec3d.ofCenter(absolute.up()),Direction.UP,absolute.up(),false);
            int componentNumber=0;
            for(var component:AnalyzerBlock.COMPONENTS){
                Item item=Registries.ITEM.get(new Identifier("sculk_analyzer",component.getName()));
                var componentStack=new ItemStack(item,2);
                player.setStackInHand(Hand.MAIN_HAND,componentStack);
                componentStack.useOnBlock(new ItemUsageContext(player,Hand.MAIN_HAND,componentNumber==0?surface:deviceHit));
                if(componentStack.getCount()!=1||!world.getBlockState(absolute.up()).isOf(stationBlock)
                    ||!world.getBlockState(absolute.up()).get(component))throw new AssertionError("PC component on table "+component.getName()+" "+facing);
                componentNumber++;
            }
            var station=world.getBlockState(absolute.up());
            if(station.get(states)!=facing||AnalyzerBlock.COMPONENTS.stream().anyMatch(component->!station.get(component)))
                throw new AssertionError("Complete PC facing on tabletop");
            var seismo=Registries.ITEM.get(SeismographBlock.ID);
            var seismoStack=new ItemStack(seismo,2);
            player.setStackInHand(Hand.MAIN_HAND,seismoStack);
            var seismoHit=new net.minecraft.util.hit.BlockHitResult(Vec3d.ofCenter(left).add(0,.5,0),Direction.UP,left,false);
            seismoStack.useOnBlock(new ItemUsageContext(player,Hand.MAIN_HAND,seismoHit));
            if(seismoStack.getCount()!=1||!world.getBlockState(left.up()).isOf(Registries.BLOCK.get(SeismographBlock.ID))
                ||!(world.getBlockEntity(left.up()) instanceof SeismographBlock.Recorder)
                ||world.getBlockState(left.up()).get(states)!=facing)throw new AssertionError("Seismograph on table "+facing);
            if(!world.getBlockState(absolute.up()).isOf(stationBlock))throw new AssertionError("Equipment could not coexist");
            var upper=ContainmentChamber.TOP.getDefaultState().with(states,facing).getCollisionShape(world,absolute.up()).getBoundingBox();
            double widthBox=upper.maxX-upper.minX,depth=upper.maxZ-upper.minZ;
            if(facing.getAxis()==Direction.Axis.Z ? widthBox<.75||depth>.55 : depth<.75||widthBox>.55)
                throw new AssertionError("Wide chamber roof collision "+facing);
            var lower=ContainmentChamber.BLOCK.getDefaultState().with(states,facing).with(ContainmentChamber.TALL,true).getCollisionShape(world,absolute).getBoundingBox();
            if((facing.getAxis()==Direction.Axis.Z?lower.maxX-lower.minX:lower.maxZ-lower.minZ)<.98)
                throw new AssertionError("Wide chamber base collision "+facing);
            BlockPos target=iteration==0?left:iteration==1?absolute:right;
            boolean drops=iteration!=3;
            world.breakBlock(target,drops);
            if(drops)expectedDrops++;
            if(!world.getBlockState(left).isAir()||!world.getBlockState(absolute).isAir()||!world.getBlockState(right).isAir()
                ||countDrops(world,absolute,table)!=expectedDrops)throw new AssertionError("Three-cell removal or duplicate loot "+facing);
            if(!world.getBlockState(absolute.up()).isOf(stationBlock)||
                !world.getBlockState(left.up()).isOf(Registries.BLOCK.get(SeismographBlock.ID)))
                throw new AssertionError("Removing table destroyed independent equipment");
            world.setBlockState(absolute.up(),Blocks.AIR.getDefaultState(),net.minecraft.block.Block.NOTIFY_ALL);
            world.setBlockState(left.up(),Blocks.AIR.getDefaultState(),net.minecraft.block.Block.NOTIFY_ALL);
            iteration++;
        }
        ctx.complete();
    }

    @GameTest(templateName=EMPTY_STRUCTURE, batchId="equipment")
    public void recipeBookAndAssembledStation(TestContext ctx){
        var world=ctx.getWorld();var server=world.getServer();
        String[] names={"analyzer","containment_chamber","field_scanner","journal","keyboard","laboratory_table","monitor","mouse","pc","seismograph","microscope","remote_sensor","monitoring_station","vibration_suppressor"};
        for(String name:names){
            Identifier recipeId=new Identifier("sculk_analyzer",name);
            String path="recipes/"+(name.equals("journal")?"misc":name.equals("laboratory_table")?"building_blocks":"redstone")+"/"+name;
            var advancement=server.getAdvancementLoader().get(new Identifier("sculk_analyzer",path));
            if(world.getRecipeManager().get(recipeId).isEmpty()||advancement==null
                ||advancement.getRequirements().length!=1||advancement.getCriteria().size()<2
                ||!java.util.Arrays.asList(advancement.getRewards().getRecipes()).contains(recipeId))
                throw new AssertionError("Missing or invalid recipe book unlock "+name);
        }
        var owner=new ScreenHandler(null,0){
            @Override public ItemStack quickMove(PlayerEntity player,int slot){return ItemStack.EMPTY;}
            @Override public boolean canUse(PlayerEntity player){return true;}
        };
        var grid=new CraftingInventory(owner,3,3);
        String[] components={"monitor","pc","keyboard","mouse"};int[] slots={0,1,3,4};
        for(int i=0;i<4;i++)grid.setStack(slots[i],new ItemStack(Registries.ITEM.get(new Identifier("sculk_analyzer",components[i]))));
        var recipe=world.getRecipeManager().getFirstMatch(RecipeType.CRAFTING,grid,world).orElseThrow();
        Item resultItem=Registries.ITEM.get(new Identifier("sculk_analyzer","analyzer"));
        ItemStack result=recipe.craft(grid,world.getRegistryManager());
        if(!result.isOf(resultItem)||result.getCount()!=1)throw new AssertionError("Assembled PC recipe");
        BlockPos p=new BlockPos(1,2,1),absolute=ctx.getAbsolutePos(p);
        ctx.setBlockState(p.down(),Blocks.STONE);
        PlayerEntity player=new PlayerEntity(world,absolute.west(),0,new GameProfile(UUID.randomUUID(),"RecipeTester")){
            @Override public boolean isSpectator(){return false;}
            @Override public boolean isCreative(){return false;}
        };
        player.setStackInHand(Hand.MAIN_HAND,result);
        var hit=new net.minecraft.util.hit.BlockHitResult(Vec3d.ofCenter(absolute).subtract(0,.5,0),Direction.UP,absolute.down(),false);
        result.useOnBlock(new ItemUsageContext(player,Hand.MAIN_HAND,hit));
        var state=world.getBlockState(absolute);
        if(!result.isEmpty()||!state.isOf(Registries.BLOCK.get(new Identifier("sculk_analyzer","analyzer")))
            ||AnalyzerBlock.COMPONENTS.stream().anyMatch(component->!state.get(component)))throw new AssertionError("Crafted PC did not place fully assembled");
        ctx.complete();
    }
    private static int countDrops(net.minecraft.server.world.ServerWorld world,BlockPos pos,Item item){
        return world.getEntitiesByClass(ItemEntity.class,new Box(pos).expand(2),e->e.getStack().isOf(item)).stream().mapToInt(e->e.getStack().getCount()).sum();
    }
}
