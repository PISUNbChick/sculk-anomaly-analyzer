package dev.sculk.analyzer;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.state.property.Properties;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.event.GameEvent;

public final class ResearchGameTest implements FabricGameTest {
    private static void check(boolean condition, String reason) {
        if (!condition) throw new AssertionError(reason);
    }

    @GameTest(templateName=EMPTY_STRUCTURE, batchId="research")
    public void suppressorPair(TestContext h) {
        var world=h.getWorld();
        var pos=h.getAbsolutePos(new BlockPos(2,2,2));
        var top=pos.up();
        var block=FieldNetwork.DAMPER;
        var base=block.getDefaultState();
        world.setBlockState(pos,base,Block.NOTIFY_ALL);
        world.setBlockState(top,Blocks.STONE.getDefaultState(),Block.NOTIFY_ALL);
        block.onPlaced(world,pos,base,null,ItemStack.EMPTY);
        FieldNetwork.toggle(world,pos,base);
        check(world.getBlockState(top).isOf(Blocks.STONE) && !FieldNetwork.paired(world.getBlockState(pos)), "Blocked legacy unit");
        world.setBlockState(top,Blocks.AIR.getDefaultState(),Block.NOTIFY_ALL);
        int expected=0;
        for(var dir:new net.minecraft.util.math.Direction[]{net.minecraft.util.math.Direction.NORTH,net.minecraft.util.math.Direction.WEST,net.minecraft.util.math.Direction.SOUTH,net.minecraft.util.math.Direction.EAST}){
            base=base.with(Properties.HORIZONTAL_FACING,dir);
            world.setBlockState(pos,base,Block.NOTIFY_ALL);
            block.onPlaced(world,pos,base,null,ItemStack.EMPTY);
            var state=world.getBlockState(pos);
            check(FieldNetwork.paired(state) && world.getBlockState(top)==FieldNetwork.topState(state),"Pair orientation");
            check(world.getBlockEntity(top)==null && world.getBlockEntity(pos) instanceof FieldNetwork.Node,"Single network node");
            check(!world.getBlockState(top).getCollisionShape(world,top).isEmpty(),"Upper collision");
            FieldNetwork.toggle(world,pos,state);
            check(!world.getBlockState(pos).get(Properties.LIT) && !world.getBlockState(top).get(Properties.LIT),"Toggle parity");
            world.breakBlock(expected%2==0?top:pos,true);
            check(world.getBlockState(top).isAir() && world.getBlockState(pos).isAir(),"Remove both halves");
            expected++;
            int drops=0;
            for(var item:world.getEntitiesByClass(net.minecraft.entity.ItemEntity.class,new net.minecraft.util.math.Box(pos).expand(2),e->true))
                if(item.getStack().isOf(block.asItem())) drops+=item.getStack().getCount();
            check(drops==expected,"Exactly one suppressor per break");
        }
        h.complete();
    }

    @GameTest(templateName=EMPTY_STRUCTURE, batchId="research")
    public void instrumentBoundsAndGrowthLimits(TestContext h) {
        var world=h.getWorld();
        var pos=h.getAbsolutePos(new BlockPos(2,2,2));
        var devices=new Block[]{FieldNetwork.STATION, net.minecraft.registry.Registries.BLOCK.get(SeismographBlock.ID),
                ContainmentChamber.BLOCK, ContainmentChamber.BLOCK, ContainmentChamber.TOP};
        // North-facing bounds in model units, followed by clockwise rotations.
        double[][] bounds={{0,.75,16,15.25,15.125},{2.75,4.125,13.25,11.25,4.875},
                {.5,2,15.5,14,16},{.5,2,15.5,14,16},{1.5,2.125,14.5,13.5,16}};
        for (int i=0;i<devices.length;i++) {
            double[] v=bounds[i];
            for (var dir:new net.minecraft.util.math.Direction[]{net.minecraft.util.math.Direction.NORTH,net.minecraft.util.math.Direction.EAST,net.minecraft.util.math.Direction.SOUTH,net.minecraft.util.math.Direction.WEST}) {
                var state=devices[i].getDefaultState().with(Properties.HORIZONTAL_FACING,dir);
                if (i==2 || i==3) state=state.with(ContainmentChamber.TALL,i==3);
                var bb=state.getCollisionShape(world,pos).getBoundingBox();
                check(bb.minX*16==v[0] && bb.minY==0 && bb.minZ*16==v[1] && bb.maxX*16==v[2]
                        && bb.maxZ*16==v[3] && bb.maxY*16==v[4], "Instrument bounds "+i+" "+dir+" "+bb);
                v=new double[]{16-v[3],v[0],16-v[1],v[2],v[4]};
            }
        }
        var rules=SpreadRules.DEFAULT;
        check(rules.rate(239999)==0 && rules.rate(240000)==.01 && Math.abs(rules.rate(264000)-.0104)<1e-10
                && rules.rate(Long.MAX_VALUE)==.08, "Growth schedule");
        var outside=new BlockPos(pos.getX(),100000,pos.getZ());
        check(!FieldNetwork.loaded(world,outside) && !SculkGrowth.grow(world,outside,outside.east(),240000), "Build height");
        var growth=new SculkGrowth();
        for (int i=0;i<8192;i++) growth.offer(outside.add(i,0,0));
        check(growth.pendingCount()==512, "Growth backlog");
        growth.offer(outside.add(8191,0,0));
        check(growth.pendingCount()==512, "Duplicate source");
        h.complete();
    }

    @GameTest(templateName=EMPTY_STRUCTURE, batchId="research")
    public void updatedDeviceShapes(TestContext h) {
        var world=h.getWorld();
        var pos=h.getAbsolutePos(new BlockPos(2,2,2));
        for (var block : new Block[]{Microscope.BLOCK, SeismographBlock.SENSOR, FieldNetwork.DAMPER}) {
            for (var dir : net.minecraft.util.math.Direction.Type.HORIZONTAL) {
                var state=block.getDefaultState().with(Properties.HORIZONTAL_FACING,dir);
                var bb=state.getCollisionShape(world,pos).getBoundingBox();
                check(bb.minX>=0 && bb.minY==0 && bb.minZ>=0 && bb.maxX<=1 && bb.maxY==1 && bb.maxZ<=1,
                      "updated model must fit one block: "+block+" "+dir);
            }
        }
        h.complete();
    }

    @GameTest(templateName=EMPTY_STRUCTURE, batchId="research")
    public void microscopeJournal(TestContext h) {
        var world=h.getWorld();
        var p=new BlockPos(2,2,2);
        var abs=h.getAbsolutePos(p);
        h.setBlockState(p,Microscope.BLOCK);
        var sample=(ContainmentChamber.Sample) world.getBlockEntity(abs);
        var user=new PlayerEntity(world,abs.west(),0,new GameProfile(UUID.randomUUID(),"Researcher")) {
            @Override public boolean isSpectator(){return false;}
            @Override public boolean isCreative(){return false;}
        };
        var book=new ItemStack(AnalyzerMod.JOURNAL);
        user.setStackInHand(Hand.OFF_HAND,book);
        var menu=(ChamberHandler) sample.createMenu(1,user.getInventory(),user);
        check(menu.microscope && !menu.getSlot(0).canInsert(new ItemStack(Items.STONE)),"filter");
        var types=new net.minecraft.item.Item[]{Items.SCULK,Items.SCULK_VEIN,Items.SCULK_SENSOR,
                Items.CALIBRATED_SCULK_SENSOR,Items.SCULK_CATALYST,Items.SCULK_SHRIEKER};
        for (int i=0;i<types.length;i++) {
            user.getInventory().setStack(9,new ItemStack(types[i],2));
            menu.quickMove(user,1);
            check(sample.specimen().getCount()==1 && user.getInventory().getStack(9).getCount()==1,"single sample");
            check(JournalItem.pages(book).size()==i+1,"missing observation "+i);
            check(!Microscope.observe(user,sample.specimen()),"duplicate");
            check(JournalItem.noteText(JournalItem.pages(book).get(0))==null,"editable observation");
            var copy=new ContainmentChamber.Sample(abs,world.getBlockState(abs));
            copy.readNbt(sample.createNbt());
            check(copy.specimen().isOf(types[i]),"persistence");
            menu.quickMove(user,0);
            check(sample.specimen().isEmpty(),"sample extraction");
        }
        check(JournalItem.note(book,"manual") && JournalItem.edit(book,0,"manual","ok"),"manual edits");
        h.complete();
    }

    @GameTest(templateName=EMPTY_STRUCTURE, batchId="growth")
    public void dayBoundaryAndSafety(TestContext h) {
        var world=h.getWorld();
        var p=new BlockPos(2,2,2);
        var abs=h.getAbsolutePos(p);
        var target=abs.east();
        var rules=SpreadRules.DEFAULT;
        check(rules.rate(239999)==0 && rules.rate(240000)==.01,"day boundary");
        check(Math.abs(rules.rate(288000)-.010816)<1e-10,"compound growth");
        check(rules.rate(Long.MAX_VALUE)==.08 && new SpreadRules(false,10,.04,100,8,4).rate(240000)==0,"limits");
        h.setBlockState(p,Blocks.SCULK);
        h.setBlockState(p.east().down(),Blocks.DEEPSLATE);
        check(!SculkGrowth.grow(world,abs,target,239999),"growth on day 9");
        check(SculkGrowth.grow(world,abs,target,240000),"day 10");
        check(world.getBlockState(target).isOf(Blocks.SCULK_VEIN) && world.getBlockState(target.down()).isOf(Blocks.DEEPSLATE),"non-destructive");
        h.setBlockState(p.east(),Blocks.CHEST);
        check(!SculkGrowth.grow(world,abs,target,240000) && world.getBlockEntity(target)!=null,"block entity");
        h.setBlockState(p.east(),Blocks.AIR);
        h.setBlockState(p.east().down(),Blocks.OAK_PLANKS);
        check(!SculkGrowth.grow(world,abs,target,240000),"player construction");
        h.setBlockState(p.east().down(),Blocks.STONE);
        h.setBlockState(p.south(),FieldNetwork.DAMPER);
        check(!SculkGrowth.grow(world,abs,target,240000),"shield");
        h.setBlockState(p.south(),Blocks.AIR);
        check(!FieldNetwork.muted(world,abs),"stale shield");
        h.complete();
    }

    @GameTest(templateName=EMPTY_STRUCTURE, batchId="remote",tickLimit=90)
    public void remoteAndSuppression(TestContext h) {
        var world=h.getWorld();
        var p=new BlockPos(2,2,2);
        var abs=h.getAbsolutePos(p);
        h.setBlockState(p,SeismographBlock.SENSOR);
        h.setBlockState(p.south(),FieldNetwork.DAMPER);
        h.setBlockState(p.west(),FieldNetwork.STATION);
        var sensor=(SeismographBlock.Recorder)world.getBlockEntity(abs);
        Runnable pulse=()->world.emitGameEvent(GameEvent.STEP,Vec3d.ofCenter(abs.east(2)),
                GameEvent.Emitter.of(Blocks.STONE.getDefaultState()));
        h.runAtTick(4,pulse);
        h.runAtTick(16,()->{
            check(FieldNetwork.muted(world,abs) && sensor.snapshot().count()==0,"muted vibration");
            var report=FieldNetwork.report(world,abs.west());
            check(report.get(0).getString().contains(abs.toShortString()),"sensor not linked");
            world.setBlockState(abs.south(),FieldNetwork.DAMPER.getDefaultState().with(Properties.LIT,false),Block.NOTIFY_LISTENERS);
        });
        h.runAtTick(22,pulse);
        h.runAtTick(36,()->{
            check(!FieldNetwork.muted(world,abs) && sensor.snapshot().count()>0,"signal after unmute");
            h.setBlockState(p,Blocks.AIR);
            check(!FieldNetwork.report(world,abs.west()).get(0).getString().contains(abs.toShortString()),"stale link");
            h.complete();
        });
    }

    @GameTest(templateName=EMPTY_STRUCTURE, batchId="research")
    public void instrumentCrafts(TestContext h) {
        var world=h.getWorld();
        var owner=new net.minecraft.screen.ScreenHandler(null,0){
            @Override public ItemStack quickMove(PlayerEntity player,int slot){return ItemStack.EMPTY;}
            @Override public boolean canUse(PlayerEntity player){return true;}
        };
        var grid=new net.minecraft.inventory.CraftingInventory(owner,3,3);
        var registry=net.minecraft.registry.Registries.ITEM;
        var monitor=registry.get(new net.minecraft.util.Identifier("sculk_analyzer","monitor"));

        var names=new String[]{"containment_chamber","microscope","remote_sensor","monitoring_station","vibration_suppressor"};
        var patterns=new String[]{"IGIGAGCRC"," GA ICIII"," A CSCIRI","GMGCRCIII","WWWCACIRI"};
        for (int i=0;i<names.length;i++) {
            var slots=new java.util.ArrayList<ItemStack>();
            for (char key : patterns[i].toCharArray()) {
                slots.add(switch (key) {
                    case 'I' -> new ItemStack(Items.IRON_INGOT);
                    case 'G' -> new ItemStack(Items.GLASS_PANE);
                    case 'C' -> new ItemStack(Items.COPPER_INGOT);
                    case 'A' -> new ItemStack(Items.AMETHYST_SHARD);
                    case 'R' -> new ItemStack(Items.REDSTONE);
                    case 'S' -> new ItemStack(Items.SCULK_SENSOR);
                    case 'W' -> new ItemStack(Items.WHITE_WOOL);
                    case 'M' -> new ItemStack(monitor);
                    default -> ItemStack.EMPTY;
                });
            }

            for (int j=0;j<9;j++) grid.setStack(j,slots.get(j));
            var recipe=world.getRecipeManager().getFirstMatch(net.minecraft.recipe.RecipeType.CRAFTING,grid,world).orElseThrow();
            var expected=registry.get(new net.minecraft.util.Identifier("sculk_analyzer",names[i]));
            check(recipe.craft(grid,world.getRegistryManager()).isOf(expected),names[i]);
        }
        h.complete();
    }

    @GameTest(templateName=EMPTY_STRUCTURE, batchId="clock")
    public void actualClockAndUnloadedChunks(TestContext h) {
        var world=h.getWorld();
        var p=new BlockPos(2,2,2);
        var abs=h.getAbsolutePos(p);
        var remote=abs.east(100000);
        check(!world.getChunkManager().isChunkLoaded(remote.getX()>>4,remote.getZ()>>4),"fixture already loaded");
        check(!FieldNetwork.loaded(world,remote) && !SculkGrowth.grow(world,remote,remote.east(),240000),"unloaded source");
        check(!world.getChunkManager().isChunkLoaded(remote.getX()>>4,remote.getZ()>>4),"loaded distant chunk");
        var starts=java.util.List.of(abs.east(),abs.west(),abs.north(),abs.south());
        world.setBlockState(abs.down(),Blocks.STONE.getDefaultState(),Block.NOTIFY_ALL);
        world.setBlockState(abs,Blocks.SCULK_SENSOR.getDefaultState(),Block.NOTIFY_ALL);
        for (var target:starts) {
            world.setBlockState(target.down(),Blocks.STONE.getDefaultState(),Block.NOTIFY_ALL);
            world.setBlockState(target,Blocks.AIR.getDefaultState(),Block.NOTIFY_ALL);
        }
        var growth=new SculkGrowth();
        growth.offer(abs);
        long before=world.getTimeOfDay();
        try {
            world.setTimeOfDay(239999);
            for (int i=0;i<200;i++) growth.tick(world);
            check(starts.stream().allMatch(pos->world.getBlockState(pos).isAir()),"day nine");
            world.setTimeOfDay(240000);
            for (int i=0;i<99;i++) growth.tick(world);
            check(starts.stream().allMatch(pos->world.getBlockState(pos).isAir()),"premature tick");
            growth.tick(world);
            check(starts.stream().filter(pos->world.getBlockState(pos).isOf(Blocks.SCULK_VEIN)).count()==1,"day ten rate");
        } finally {
            world.setTimeOfDay(before);
        }
        h.complete();
    }

    @GameTest(templateName=EMPTY_STRUCTURE, batchId="rules")
    public void configFile(TestContext h) throws java.io.IOException {
        var folder=java.nio.file.Files.createTempDirectory("saa-rules-");
        var file=folder.resolve("growth.properties");
        try {
            check(SpreadRules.read(file).equals(SpreadRules.DEFAULT),"config creation");
            java.nio.file.Files.writeString(file,"enabled=false\n");
            check(SpreadRules.read(file).rate(480000)==0,"disabled config");
            java.nio.file.Files.writeString(file,"startDay=12\nintervalTicks=2\nmaxMultiplier=200\nchecksPerTick=9999\n");
            var rules=SpreadRules.read(file);
            check(rules.rate(240000)==0 && rules.rate(288000)==.05 && rules.rate(Long.MAX_VALUE)==1
                    && rules.checksPerTick()==16,"runtime caps");
        } finally {
            java.nio.file.Files.deleteIfExists(file);
            java.nio.file.Files.deleteIfExists(folder);
        }
        h.complete();
    }

    @GameTest(templateName=EMPTY_STRUCTURE, batchId="research") public void notebookArchive(TestContext h) {
        var journal=new net.minecraft.item.ItemStack(AnalyzerMod.JOURNAL);
        check(ResearchProgress.unlocked(0,0)&&!ResearchProgress.unlocked(0,6),"fresh archive must be locked");
        JournalItem.append(journal,net.minecraft.text.Text.translatable("journal.sculk_analyzer.reading",1));
        check(ResearchProgress.unlocked(JournalItem.discoveries(journal),1),"legacy scan recovered");
        check(JournalItem.discover(journal,ResearchProgress.SAMPLE),"sample milestone");
        check(!JournalItem.discover(journal,ResearchProgress.SAMPLE),"milestone duplicated");
        JournalItem.discover(journal,ResearchProgress.VIBRATION);
        JournalItem.discover(journal,ResearchProgress.NETWORK);
        JournalItem.discover(journal,ResearchProgress.CONTAINMENT);
        check(ResearchProgress.unlocked(JournalItem.discoveries(journal),6),"archive conclusion unlock");
        check(JournalItem.note(journal,"original note"),"note write");
        for(int i=1;i<JournalItem.MAX_PAGES;i++){
            check(JournalItem.note(journal,"note "+i),"note capacity");
        }
        check(JournalItem.pages(journal).size()==JournalItem.MAX_PAGES,"page cap");
        check(!JournalItem.note(journal,"one too many")&&!JournalItem.append(journal,net.minecraft.text.Text.literal("new instrument reading")),"all-handwritten notebook must not silently erase notes");
        var copy=journal.copy();
        check(JournalItem.discoveries(copy)==ResearchProgress.ALL,"milestones persisted through stack copy and report eviction");
        int last=JournalItem.MAX_PAGES-1;
        check("original note".equals(JournalItem.noteText(JournalItem.pages(copy).get(last))),"original note lost");
        check(!JournalItem.removeNote(copy,last,"stale")&&JournalItem.removeNote(copy,last,"original note"),"delete must validate previous text");
        check(JournalItem.note(copy,"replacement"),"deleted slot reusable");
        var data=net.fabricmc.fabric.api.networking.v1.PacketByteBufs.create();
        data.writeLong(42);data.writeByte(0);data.writeString("Ж".repeat(JournalItem.MAX_NOTE));
        var request=JournalSession.decode(data);
        check(request!=null&&request.value().length()==JournalItem.MAX_NOTE,"bounded unicode note packet");
        data.release();
        data=net.fabricmc.fabric.api.networking.v1.PacketByteBufs.create();data.writeLong(42);data.writeByte(2);data.writeVarInt(JournalItem.MAX_PAGES);
        data.writeString("bad");
        check(JournalSession.decode(data)==null,"invalid journal index");
        data.release();
        h.complete();
    }
}
