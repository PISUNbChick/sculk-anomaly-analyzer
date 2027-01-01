package dev.sculk.analyzer;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.GameType;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;
import net.minecraft.network.chat.Component;
public class PortGameTest {
 static Identifier id(String path){return Identifier.fromNamespaceAndPath("sculk_analyzer",path);}
 static void check(GameTestHelper h,boolean condition,String reason){if(!condition)throw h.assertionException(reason);}

    @GameTest
    public void suppressorPair(GameTestHelper h) {
        var world=h.getLevel();
        var pos=h.absolutePos(new BlockPos(2,2,2));
        var top=pos.above();
        var block=FieldNetwork.DAMPER;
        var base=block.defaultBlockState();
        world.setBlock(pos,base,Block.UPDATE_ALL);
        world.setBlock(top,Blocks.STONE.defaultBlockState(),Block.UPDATE_ALL);
        block.setPlacedBy(world,pos,base,null,ItemStack.EMPTY);
        FieldNetwork.toggle(world,pos,base);
        check(h,world.getBlockState(top).is(Blocks.STONE) && !FieldNetwork.paired(world.getBlockState(pos)), "Blocked legacy unit");
        world.setBlock(top,Blocks.AIR.defaultBlockState(),Block.UPDATE_ALL);
        int expected=0;
        for(var dir:new Direction[]{Direction.NORTH,Direction.WEST,Direction.SOUTH,Direction.EAST}){
            base=base.setValue(BlockStateProperties.HORIZONTAL_FACING,dir);
            world.setBlock(pos,base,Block.UPDATE_ALL);
            block.setPlacedBy(world,pos,base,null,ItemStack.EMPTY);
            var state=world.getBlockState(pos);
            check(h,FieldNetwork.paired(state) && world.getBlockState(top)==FieldNetwork.topState(state),"Pair orientation");
            check(h,world.getBlockEntity(top)==null && world.getBlockEntity(pos) instanceof FieldNetwork.Node,"Single network node");
            check(h,!world.getBlockState(top).getCollisionShape(world,top).isEmpty(),"Upper collision");
            FieldNetwork.toggle(world,pos,state);
            check(h,!world.getBlockState(pos).getValue(BlockStateProperties.LIT) && !world.getBlockState(top).getValue(BlockStateProperties.LIT),"Toggle parity");
            world.destroyBlock(expected%2==0?top:pos,true);
            check(h,world.getBlockState(top).isAir() && world.getBlockState(pos).isAir(),"Remove both halves");
            expected++;
            int drops=0;
            for(var item:world.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,new net.minecraft.world.phys.AABB(pos).inflate(2),e->true))
                if(item.getItem().is(block.asItem())) drops+=item.getItem().getCount();
            check(h,drops==expected,"Exactly one suppressor per break");
        }
        h.succeed();
    }

    @GameTest
    public void instrumentBoundsAndGrowthLimits(GameTestHelper h) {
        var world=h.getLevel();
        var pos=h.absolutePos(new BlockPos(2,2,2));
        var devices=new Block[]{FieldNetwork.STATION, BuiltInRegistries.BLOCK.getValue(SeismographBlock.ID),
                ContainmentChamber.BLOCK, ContainmentChamber.BLOCK, ContainmentChamber.TOP};
        // North-facing bounds in model units, followed by clockwise rotations.
        double[][] bounds={{0,.75,16,15.25,15.125},{2.75,4.125,13.25,11.25,4.875},
                {.5,2,15.5,14,16},{.5,2,15.5,14,16},{1.5,2.125,14.5,13.5,16}};
        for (int i=0;i<devices.length;i++) {
            double[] v=bounds[i];
            for (var dir:new Direction[]{Direction.NORTH,Direction.EAST,Direction.SOUTH,Direction.WEST}) {
                var state=devices[i].defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,dir);
                if (i==2 || i==3) state=state.setValue(ContainmentChamber.TALL,i==3);
                var bb=state.getCollisionShape(world,pos).bounds();
                check(h,bb.minX*16==v[0] && bb.minY==0 && bb.minZ*16==v[1] && bb.maxX*16==v[2]
                        && bb.maxZ*16==v[3] && bb.maxY*16==v[4], "Instrument bounds "+i+" "+dir+" "+bb);
                v=new double[]{16-v[3],v[0],16-v[1],v[2],v[4]};
            }
        }
        try {
            var dir=java.nio.file.Files.createTempDirectory("sculk-growth-test");
            var file=dir.resolve("sculk_analyzer.properties");
            check(h,SpreadRules.read(file).dailyGrowth()==.06,"fresh config defaults to 6 percent");
            String oldDefault=java.nio.file.Files.readString(file).replace("0.06","0.04");
            java.nio.file.Files.writeString(file,oldDefault);
            check(h,SpreadRules.read(file).dailyGrowth()==.06,"stock 2.2 config migrated");
            var backup=dir.resolve("sculk_analyzer.properties.pre-2.3.0");
            check(h,java.nio.file.Files.readString(backup).equals(oldDefault),"migration backup exists");
            java.nio.file.Files.writeString(file,"# custom\ndailyGrowth=0.04\n");
            check(h,SpreadRules.read(file).dailyGrowth()==.04,"custom rate preserved");
            java.nio.file.Files.delete(file);java.nio.file.Files.delete(backup);java.nio.file.Files.delete(dir);
        } catch(java.io.IOException e){throw new AssertionError(e);}
        var rules=SpreadRules.DEFAULT;
        check(h,rules.rate(239999)==0 && rules.rate(240000)==.01 && Math.abs(rules.rate(264000)-.0106)<1e-10
                && rules.rate(Long.MAX_VALUE)==.08, "Growth schedule");
        var outside=new BlockPos(pos.getX(),100000,pos.getZ());
        check(h,!FieldNetwork.loaded(world,outside) && !SculkGrowth.grow(world,outside,outside.east(),240000), "Build height");
        var growth=new SculkGrowth();
        for (int i=0;i<8192;i++) growth.offer(outside.offset(i,0,0));
        check(h,growth.pendingCount()==512, "Growth backlog");
        growth.offer(outside.offset(8191,0,0));
        check(h,growth.pendingCount()==512, "Duplicate source");
        h.succeed();
    }

 @GameTest public void updatedDeviceShapes(GameTestHelper h){
  var world=h.getLevel(); var pos=h.absolutePos(new BlockPos(2,2,2));
  for(var block:new Block[]{Microscope.BLOCK,SeismographBlock.SENSOR,FieldNetwork.DAMPER}){
   for(var dir:new Direction[]{Direction.NORTH,Direction.EAST,Direction.SOUTH,Direction.WEST}){
    var state=block.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,dir);
    var bb=state.getCollisionShape(world,pos).bounds();
    check(h,bb.minX>=-1e-6 && Math.abs(bb.minY)<1e-6 && bb.minZ>=-1e-6 && bb.maxX<=1+1e-6 && Math.abs(bb.maxY-1)<1e-6 && bb.maxZ<=1+1e-6,"updated model must fit one block: "+block+" "+dir+" "+bb);
   }
  }
  h.succeed();
 }
 @GameTest public void recipesAndJournal(GameTestHelper h){
  var recipes=h.getLevel().getServer().getRecipeManager();
  for(String name:new String[]{"analyzer","pc","monitor","keyboard","mouse","journal","seismograph","containment_chamber","field_scanner","laboratory_table","microscope","remote_sensor","monitoring_station","vibration_suppressor"}){
   check(h,recipes.byKey(ResourceKey.create(Registries.RECIPE,id(name))).isPresent(),"Missing recipe "+name);
  }
  var book=new ItemStack(AnalyzerMod.JOURNAL);
  check(h,JournalItem.note(book,"test note"),"note write");
  check(h,JournalItem.noteText(JournalItem.pages(book).getFirst()).equals("test note"),"note read");
  check(h,JournalItem.edit(book,0,"test note","edited"),"note edit");
  check(h,JournalItem.nextReading(book)==1&&JournalItem.nextReading(book)==2,"reading counter");
  h.succeed();
 }
 @GameTest public void scanAndPacket(GameTestHelper h){
  BlockPos pos=new BlockPos(1,2,1);var world=h.getLevel();var absolute=h.absolutePos(pos);
  h.setBlock(pos, BuiltInRegistries.BLOCK.getValue(id("analyzer")).defaultBlockState());
  h.setBlock(pos.east(),Blocks.SCULK);h.setBlock(pos.east(3),Blocks.SCULK_SENSOR);
  var scan=AnalyzerBlock.scan(world,absolute,5);
  check(h,scan.count(0)>=1&&scan.count(2)>=1,"scan counts");
  check(h,scan.nearest()!=null&&scan.nearest().squared()==1,"nearest");
  var buf=Wire.buffer();scan.write(buf);var decoded=ScanResult.read(buf);buf.release();
  check(h,decoded!=null&&decoded.total()==scan.total(),"radar round-trip");
  h.succeed();
 }
 @GameTest public void chamberAndTable(GameTestHelper h){
  BlockPos pos=new BlockPos(1,2,1);var abs=h.absolutePos(pos);var world=h.getLevel();
  h.setBlock(pos,ContainmentChamber.BLOCK.defaultBlockState());
  check(h,ContainmentChamber.extend(world,abs,world.getBlockState(abs)),"chamber extend");
  check(h,world.getBlockState(abs.above()).is(ContainmentChamber.TOP),"top present");
  var block=(ContainmentChamber.Sample)world.getBlockEntity(abs);
  block.inventory.setItem(0,new ItemStack(Items.SCULK));
  check(h,block.specimen().is(Items.SCULK),"specimen");
  check(h,block.getUpdateTag(world.registryAccess()).contains("Sample"),"serialized specimen");
  world.destroyBlock(abs.above(),true);
  check(h,world.getBlockState(abs).isAir(),"linked chamber removal");
  var desk=LaboratoryTable.BLOCK.defaultBlockState().setValue(LaboratoryTable.PART,2).setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.NORTH);
  world.setBlock(abs,desk,Block.UPDATE_ALL);
  LaboratoryTable.BLOCK.setPlacedBy(world,abs,desk,null,ItemStack.EMPTY);
  check(h,world.getBlockState(abs.east()).is(LaboratoryTable.BLOCK)&&world.getBlockState(abs.west()).is(LaboratoryTable.BLOCK),"table sides");
  world.destroyBlock(abs,true);
  check(h,world.getBlockState(abs.east()).isAir()&&world.getBlockState(abs.west()).isAir(),"linked table removal");
  h.succeed();
 }
 @GameTest(maxTicks=100) public void vibration(GameTestHelper h){
  var pos=new BlockPos(1,2,1);var abs=h.absolutePos(pos);var world=h.getLevel();
  h.setBlock(pos,BuiltInRegistries.BLOCK.getValue(id("seismograph")).defaultBlockState());
  h.runAtTickTime(3,()->world.gameEvent(GameEvent.STEP,Vec3.atCenterOf(abs.east(2)),GameEvent.Context.of(Blocks.STONE.defaultBlockState())));
  h.runAtTickTime(20,()->{
   var r=(SeismographBlock.Recorder)world.getBlockEntity(abs);
   check(h,r.snapshot().count()>0,"vibration recorded");
   h.succeed();
  });
 }

 @GameTest public void componentsCraftAndDetector(GameTestHelper h){
  var world=h.getLevel();var pos=new BlockPos(1,2,1);var abs=h.absolutePos(pos);
  var analyzer=BuiltInRegistries.BLOCK.getValue(id("analyzer"));
  var parts=java.util.List.of("monitor","pc","keyboard","mouse").stream().map(n->new ItemStack(BuiltInRegistries.ITEM.getValue(id(n)))).toList();
  var grid=net.minecraft.world.item.crafting.CraftingInput.of(2,2,parts);
  var recipe=world.getServer().getRecipeManager().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING,grid,world).orElseThrow().value();
  check(h,recipe.assemble(grid).is(BuiltInRegistries.ITEM.getValue(id("analyzer"))),"full PC recipe");
  var full=analyzer.defaultBlockState();
  for(var property:AnalyzerBlock.COMPONENTS)full=full.setValue(property,true);
  world.setBlock(abs,full,Block.UPDATE_ALL);
  var drops=Block.getDrops(full,world,abs,null);
  check(h,parts.stream().allMatch(part->drops.stream().anyMatch(d->d.is(part.getItem()))),"four component drops");
  var player=h.makeMockPlayer(GameType.SURVIVAL);
  player.setPos(abs.getX()+.5,abs.getY(),abs.getZ()+.5);
  var scanner=new ItemStack(BuiltInRegistries.ITEM.getValue(id("field_scanner")));
  player.setItemInHand(InteractionHand.MAIN_HAND,scanner);
  scanner.getItem().use(world,player,InteractionHand.MAIN_HAND);
  check(h,FieldScanner.active(scanner),"scanner on");
  scanner.getItem().use(world,player,InteractionHand.MAIN_HAND);
  check(h,!FieldScanner.active(scanner),"scanner off");
  h.setBlock(pos.east(),Blocks.SCULK);
  check(h,FieldScanner.find(world,abs)!=null&&FieldScanner.pitch(1)>FieldScanner.pitch(9),"proximity pitch and scan");
  var book=new ItemStack(AnalyzerMod.JOURNAL);player.setItemInHand(InteractionHand.OFF_HAND,book);
  StationSession.open(world,abs,player);
  check(h,StationSession.act(player,4,-1,"",""),"station scan");
  check(h,JournalItem.pages(book).size()==1,"shared scan journal");
  h.succeed();
 }
    @GameTest(padding=16, maxTicks=100)
    public void microscopeJournal(GameTestHelper h) {
        var world=h.getLevel();
        var p=new BlockPos(2,2,2);
        var abs=h.absolutePos(p);
        h.setBlock(p,Microscope.BLOCK);
        var sample=(ContainmentChamber.Sample) world.getBlockEntity(abs);
        var user=h.makeMockPlayer(GameType.SURVIVAL);
        user.setPos(abs.getX()+.5,abs.getY(),abs.getZ()+.5);
        var book=new ItemStack(AnalyzerMod.JOURNAL);
        user.setItemInHand(InteractionHand.OFF_HAND,book);
        var menu=(ChamberHandler) sample.createMenu(1,user.getInventory(),user);
        check(h,menu.microscope && !menu.getSlot(0).mayPlace(new ItemStack(Items.STONE)),"filter");
        var types=new net.minecraft.world.item.Item[]{Items.SCULK,Items.SCULK_VEIN,Items.SCULK_SENSOR,
                Items.CALIBRATED_SCULK_SENSOR,Items.SCULK_CATALYST,Items.SCULK_SHRIEKER};
        for (int i=0;i<types.length;i++) {
            user.getInventory().setItem(9,new ItemStack(types[i],2));
            menu.quickMoveStack(user,1);
            check(h,sample.specimen().getCount()==1 && user.getInventory().getItem(9).getCount()==1,"single sample");
            check(h,JournalItem.pages(book).size()==i+1,"missing observation "+i);
            check(h,!Microscope.observe(user,sample.specimen()),"duplicate");
            check(h,JournalItem.noteText(JournalItem.pages(book).get(0))==null,"editable observation");
            check(h,sample.getUpdateTag(world.registryAccess()).contains("Sample"),"persistence");
            menu.quickMoveStack(user,0);
            check(h,sample.specimen().isEmpty(),"sample extraction");
        }
        check(h,JournalItem.note(book,"manual") && JournalItem.edit(book,0,"manual","ok"),"manual edits");
        h.succeed();
    }

    @GameTest(padding=16, maxTicks=100)
    public void dayBoundaryAndSafety(GameTestHelper h) {
        var world=h.getLevel();
        var p=new BlockPos(2,2,2);
        var abs=h.absolutePos(p);
        var target=abs.east();
        var rules=SpreadRules.DEFAULT;
        check(h,rules.rate(239999)==0 && rules.rate(240000)==.01,"day boundary");
        check(h,Math.abs(rules.rate(288000)-.011236)<1e-10,"compound growth");
        check(h,rules.rate(Long.MAX_VALUE)==.08 && new SpreadRules(false,10,.04,100,8,4).rate(240000)==0,"limits");
        h.setBlock(p,Blocks.SCULK);
        h.setBlock(p.east().below(),Blocks.DEEPSLATE);
        check(h,!SculkGrowth.grow(world,abs,target,239999),"growth on day 9");
        check(h,SculkGrowth.grow(world,abs,target,240000),"day 10");
        check(h,world.getBlockState(target).is(Blocks.SCULK_VEIN) && world.getBlockState(target.below()).is(Blocks.DEEPSLATE),"non-destructive");
        h.setBlock(p.east(),Blocks.CHEST);
        check(h,!SculkGrowth.grow(world,abs,target,240000) && world.getBlockEntity(target)!=null,"block entity");
        h.setBlock(p.east(),Blocks.AIR);
        h.setBlock(p.east().below(),Blocks.OAK_PLANKS);
        check(h,!SculkGrowth.grow(world,abs,target,240000),"player construction");
        h.setBlock(p.east().below(),Blocks.STONE);
        h.setBlock(p.south(),FieldNetwork.DAMPER);
        check(h,!SculkGrowth.grow(world,abs,target,240000),"shield");
        h.setBlock(p.south(),Blocks.AIR);
        check(h,!FieldNetwork.muted(world,abs),"stale shield");
        h.succeed();
    }

    @GameTest(padding=16, maxTicks=100)
    public void remoteAndSuppression(GameTestHelper h) {
        var world=h.getLevel();
        var p=new BlockPos(2,2,2);
        var abs=h.absolutePos(p);
        h.setBlock(p,SeismographBlock.SENSOR);
        h.setBlock(p.south(),FieldNetwork.DAMPER);
        h.setBlock(p.west(),FieldNetwork.STATION);
        var sensor=(SeismographBlock.Recorder)world.getBlockEntity(abs);
        Runnable pulse=()->world.gameEvent(GameEvent.STEP,Vec3.atCenterOf(abs.east(2)),
                GameEvent.Context.of(Blocks.STONE.defaultBlockState()));
        h.runAtTickTime(4,pulse);
        h.runAtTickTime(16,()->{
            check(h,FieldNetwork.muted(world,abs) && sensor.snapshot().count()==0,"muted vibration");
            var report=FieldNetwork.report(world,abs.west());
            check(h,report.get(0).getString().contains(abs.toShortString()),"sensor not linked");
            world.setBlock(abs.south(),FieldNetwork.DAMPER.defaultBlockState().setValue(BlockStateProperties.LIT,false),Block.UPDATE_CLIENTS);
        });
        h.runAtTickTime(22,pulse);
        h.runAtTickTime(36,()->{
            check(h,!FieldNetwork.muted(world,abs) && sensor.snapshot().count()>0,"signal after unmute");
            h.setBlock(p,Blocks.AIR);
            check(h,!FieldNetwork.report(world,abs.west()).get(0).getString().contains(abs.toShortString()),"stale link");
            h.succeed();
        });
    }

    @GameTest
    public void instrumentCrafts(GameTestHelper h) {
        var world=h.getLevel();
        var monitor=BuiltInRegistries.ITEM.getValue(id("monitor"));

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
                    case 'W' -> new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath("minecraft","white_wool")));
                    case 'M' -> new ItemStack(monitor);
                    default -> ItemStack.EMPTY;
                });
            }

            var grid=net.minecraft.world.item.crafting.CraftingInput.of(3,3,slots);
            var recipe=world.getServer().getRecipeManager().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING,grid,world).orElseThrow().value();
            check(h,recipe.assemble(grid).is(BuiltInRegistries.ITEM.getValue(id(names[i]))),names[i]);
        }
        h.succeed();
    }

    @GameTest(padding=16)
    public void actualClockAndUnloadedChunks(GameTestHelper h) {
        var world=h.getLevel();
        var p=new BlockPos(2,2,2);
        var abs=h.absolutePos(p);
        var remote=abs.east(100000);
        check(h,!world.getChunkSource().hasChunk(remote.getX()>>4,remote.getZ()>>4),"fixture already loaded");
        check(h,!FieldNetwork.loaded(world,remote) && !SculkGrowth.grow(world,remote,remote.east(),240000),"unloaded source");
        check(h,!world.getChunkSource().hasChunk(remote.getX()>>4,remote.getZ()>>4),"loaded distant chunk");
        var starts=java.util.List.of(abs.east(),abs.west(),abs.north(),abs.south());
        world.setBlock(abs.below(),Blocks.STONE.defaultBlockState(),Block.UPDATE_ALL);
        world.setBlock(abs,Blocks.SCULK_SENSOR.defaultBlockState(),Block.UPDATE_ALL);
        for (var target:starts) {
            world.setBlock(target.below(),Blocks.STONE.defaultBlockState(),Block.UPDATE_ALL);
            world.setBlock(target,Blocks.AIR.defaultBlockState(),Block.UPDATE_ALL);
        }
        var growth=new SculkGrowth();
        growth.offer(abs);
        var clock=world.registryAccess().get(net.minecraft.world.clock.WorldClocks.OVERWORLD).orElseThrow();
        long before=world.getOverworldClockTime();
        try {
            world.clockManager().setTotalTicks(clock,239999);
            for (int i=0;i<200;i++) growth.tick(world);
            check(h,starts.stream().allMatch(pos->world.getBlockState(pos).isAir()),"day nine");
            world.clockManager().setTotalTicks(clock,240000);
            for (int i=0;i<99;i++) growth.tick(world);
            check(h,starts.stream().allMatch(pos->world.getBlockState(pos).isAir()),"premature tick");
            growth.tick(world);
            check(h,starts.stream().filter(pos->world.getBlockState(pos).is(Blocks.SCULK_VEIN)).count()==1,"day ten rate");
        } finally {
            world.clockManager().setTotalTicks(clock,before);
        }
        h.succeed();
    }

    @GameTest(padding=16)
    public void configFile(GameTestHelper h) throws java.io.IOException {
        var folder=java.nio.file.Files.createTempDirectory("saa-rules-");
        var file=folder.resolve("growth.properties");
        try {
            check(h,SpreadRules.read(file).equals(SpreadRules.DEFAULT),"config creation");
            java.nio.file.Files.writeString(file,"enabled=false\n");
            check(h,SpreadRules.read(file).rate(480000)==0,"disabled config");
            java.nio.file.Files.writeString(file,"startDay=12\nintervalTicks=2\nmaxMultiplier=200\nchecksPerTick=9999\n");
            var rules=SpreadRules.read(file);
            check(h,rules.rate(240000)==0 && rules.rate(288000)==.05 && rules.rate(Long.MAX_VALUE)==1
                    && rules.checksPerTick()==16,"runtime caps");
        } finally {
            java.nio.file.Files.deleteIfExists(file);
            java.nio.file.Files.deleteIfExists(folder);
        }
        h.succeed();
    }

    @GameTest public void notebookArchive(GameTestHelper h) {
        var journal=new net.minecraft.world.item.ItemStack(AnalyzerMod.JOURNAL);
        check(h,ArchiveLore.mask(journal)==0 && ArchiveLore.pages(ArchiveLore.mask(journal)).isEmpty(),"fresh archive is empty");
        JournalItem.append(journal,net.minecraft.network.chat.Component.translatable("journal.sculk_analyzer.reading",1));
        check(h,JournalItem.discoveries(journal)==ResearchProgress.SCAN && ArchiveLore.mask(journal)==0,"legacy scan preserved, no archive unlock");
        check(h,JournalItem.discover(journal,ResearchProgress.SAMPLE),"sample milestone");
        check(h,!JournalItem.discover(journal,ResearchProgress.SAMPLE),"milestone duplicated");
        JournalItem.discover(journal,ResearchProgress.VIBRATION);
        JournalItem.discover(journal,ResearchProgress.NETWORK);
        JournalItem.discover(journal,ResearchProgress.CONTAINMENT);
        check(h,JournalItem.discoveries(journal)==ResearchProgress.ALL && ArchiveLore.mask(journal)==0,"instrument actions never unlock documents");
        check(h,JournalItem.note(journal,"original note"),"note write");
        for(int i=1;i<JournalItem.MAX_PAGES;i++){
            check(h,JournalItem.note(journal,"note "+i),"note capacity");
        }
        check(h,JournalItem.pages(journal).size()==JournalItem.MAX_PAGES,"page cap");
        check(h,!JournalItem.note(journal,"one too many")&&!JournalItem.append(journal,net.minecraft.network.chat.Component.literal("new instrument reading")),"all-handwritten notebook must not silently erase notes");
        for(int i=1;i<=35;i++){ check(h,ArchiveLore.collect(journal,i),"collect archive"); check(h,!ArchiveLore.collect(journal,i),"duplicate rejected"); }
        check(h,!ArchiveLore.collect(journal,0) && !ArchiveLore.collect(journal,36),"invalid archive range");
        var copy=journal.copy();
        check(h,ArchiveLore.mask(copy)==ArchiveLore.ALL && ArchiveLore.pages(ArchiveLore.mask(copy)).size()==35,"all 35 documents saved separately from full notes");
        check(h,JournalItem.discoveries(copy)==ResearchProgress.ALL,"instrument reports still persist");
        int last=JournalItem.MAX_PAGES-1;
        check(h,"original note".equals(JournalItem.noteText(JournalItem.pages(copy).get(last))),"original note lost");
        check(h,!JournalItem.removeNote(copy,last,"stale")&&JournalItem.removeNote(copy,last,"original note"),"delete must validate previous text");
        check(h,JournalItem.note(copy,"replacement"),"deleted slot reusable");
        var data=Wire.buffer();
        data.writeLong(42);data.writeByte(0);data.writeUtf("Ж".repeat(JournalItem.MAX_NOTE));
        var request=JournalSession.decode(data);
        check(h,request!=null&&request.value().length()==JournalItem.MAX_NOTE,"bounded unicode note packet");
        data.release();
        data=Wire.buffer();data.writeLong(42);data.writeByte(2);data.writeVarInt(JournalItem.MAX_PAGES);
        data.writeUtf("bad");
        check(h,JournalSession.decode(data)==null,"invalid journal index");
        data.release();
        h.succeed();
    }
    @GameTest public void laboratoryGeneration(GameTestHelper h) {
        var world=h.getLevel();var registry=world.registryAccess();
        var holder=registry.lookupOrThrow(net.minecraft.core.registries.Registries.STRUCTURE).getOrThrow(net.minecraft.world.level.levelgen.structure.BuiltinStructures.ANCIENT_CITY);
        var city=holder.value();var gen=world.getChunkSource().getGenerator();var noise=world.getChunkSource().randomState();
        var sampler=noise.createClimateSampler(net.minecraft.world.level.levelgen.densityfunction.SamplerContext.EMPTY_UNCACHED);
        var templates=world.getStructureTemplateManager();
        var tpl=templates.get(Identifier.fromNamespaceAndPath("sculk_analyzer","echo_laboratory")).orElseThrow();
        check(h,tpl.getSize().getX()==21 && tpl.getSize().getY()==9,"lab template dimensions");
        var settings=new net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings();
        check(h,tpl.filterBlocks(BlockPos.ZERO,settings,Blocks.CHEST).size()==3,"all three actual template chests decoded");
        check(h,tpl.filterBlocks(BlockPos.ZERO,settings,Blocks.POLISHED_DEEPSLATE).size()>100,"real template floor decoded");
        check(h,tpl.filterBlocks(BlockPos.ZERO,settings,Blocks.SCULK).size()>3,"sculk specimens decoded");

        var chunk=new net.minecraft.world.level.ChunkPos(0,0);
        int selected=0;for(long seed=0;seed<10000;seed++)if(ResearchLab.selected(seed,chunk.pack()))selected++;
        check(h,selected>3200 && selected<3800,"35 percent deterministic selection");
        boolean with=false,without=false;
        for(long seed=1;seed<20&&(!with||!without);seed++){
            boolean expected=ResearchLab.selected(seed,chunk.pack());
            if(expected&&with||!expected&&without)continue;
            var start=city.generate(holder,world.dimension(),registry,gen,gen.getBiomeSource(),sampler,noise,templates,seed,chunk,0,world,b->true);
            if(!start.isValid())continue;
            var pieces=start.getPieces();
            var labs=pieces.stream().filter(p->p instanceof net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece q && q.getElement().toString().contains("sculk_analyzer:echo_laboratory")).toList();
            check(h,labs.size()<=1,"one lab maximum");
            if(!expected){check(h,labs.isEmpty(),"unselected city unchanged");without=true;}
            else if(labs.size()==1){
                var lab=labs.get(0);
                for(var p:pieces)if(p!=lab)check(h,!p.getBoundingBox().intersects(lab.getBoundingBox()),"no ancient city overlap");
                with=true;
            }
        }
        check(h,with&&without,"native city generation with and without lab");
        var pos=h.absolutePos(new BlockPos(2,2,2));
        world.setBlock(pos,Blocks.CHEST.defaultBlockState(),Block.UPDATE_ALL);
        var chest=(net.minecraft.world.level.block.entity.ChestBlockEntity)world.getBlockEntity(pos);
        chest.setLootTable(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE,Identifier.fromNamespaceAndPath("sculk_analyzer","chests/archive")),42L);
        var ids=new java.util.HashSet<Integer>();int count=0;
        for(int i=0;i<chest.getContainerSize();i++){var stack=chest.getItem(i);if(stack.getItem() instanceof ArchivePageItem a){ids.add(a.number); count+=stack.getCount();}}
        check(h,count>=5 && count<=7 && ids.size()==count,"5-7 unique physical records in archive chest");
        h.succeed();
    }
}
