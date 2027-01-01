package dev.sculk.analyzer;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.inventory.CraftingInventory;
import net.minecraft.inventory.RecipeInputInventory;

import net.minecraft.recipe.RecipeType;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.registry.Registries;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.text.Text;
import net.minecraft.text.TranslatableTextContent;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

public final class AnalyzerGameTest implements FabricGameTest {
    @GameTest(templateName = EMPTY_STRUCTURE)
    public void scanFromPlacedItem(TestContext context) {
        BlockPos pos = new BlockPos(1, 2, 1);
        BlockPos absolute = context.getAbsolutePos(pos);
        Identifier id = new Identifier("sculk_analyzer", "analyzer");
        var analyzer = Registries.BLOCK.get(id);
        if (!AnalyzerBlock.COMPONENTS.stream().allMatch(analyzer.getDefaultState()::get)) {
            throw new AssertionError("Legacy analyzer must load complete");
        }
        ScreenHandler gridOwner = new ScreenHandler(null, 0) {
            @Override public ItemStack quickMove(PlayerEntity player, int slot) { return ItemStack.EMPTY; }
            @Override public boolean canUse(PlayerEntity player) { return true; }
        };
        RecipeInputInventory grid = new CraftingInventory(gridOwner, 3, 3);
        var parts = AnalyzerBlock.COMPONENTS;
        var items = parts.stream().map(part -> Registries.ITEM.get(new Identifier("sculk_analyzer", part.getName()))).toList();
        var ingredients = new net.minecraft.item.Item[][] {
            {Items.GLASS_PANE, Items.GLASS_PANE, Items.GLASS_PANE, Items.IRON_INGOT, Items.SCULK_SENSOR, Items.IRON_INGOT, Items.AIR, Items.IRON_INGOT, Items.AIR},
            {Items.IRON_INGOT, Items.IRON_INGOT, Items.IRON_INGOT, Items.IRON_INGOT, Items.REDSTONE, Items.IRON_INGOT, Items.IRON_INGOT, Items.COPPER_INGOT, Items.IRON_INGOT},
            {Items.STONE_BUTTON, Items.STONE_BUTTON, Items.STONE_BUTTON, Items.IRON_INGOT, Items.REDSTONE, Items.IRON_INGOT},
            {Items.STONE_BUTTON, Items.AIR, Items.AIR, Items.IRON_INGOT, Items.AIR, Items.AIR, Items.REDSTONE}
        };
        for (int i = 0; i < items.size(); i++) {
            grid.clear();
            for (int slot = 0; slot < ingredients[i].length; slot++) grid.setStack(slot, new ItemStack(ingredients[i][slot]));
            var recipe = context.getWorld().getRecipeManager().getFirstMatch(RecipeType.CRAFTING, grid, context.getWorld()).orElseThrow();
            if (!recipe.craft(grid, context.getWorld().getRegistryManager()).isOf(items.get(i))) {
                throw new AssertionError("Wrong component recipe " + parts.get(i).getName());
            }
        }
        final class Observer extends PlayerEntity {
            Text response;
            Text details;
            Observer() {
                super(context.getWorld(), absolute.west(), 0, new GameProfile(UUID.randomUUID(), "Observer"));
            }
            @Override public boolean isSpectator() { return false; }
            @Override public boolean isCreative() { return false; }
            @Override public void sendMessage(Text message, boolean overlay) { if (overlay) response = message; else details = message; }
        }
        Observer player = new Observer();
        context.setBlockState(pos.down(), Blocks.STONE);
        BlockHitResult top = new BlockHitResult(Vec3d.ofCenter(absolute).subtract(0, 0.5, 0),
                Direction.UP, absolute.down(), false);
        BlockHitResult target = new BlockHitResult(Vec3d.ofCenter(absolute), Direction.UP, absolute, false);
        for (int order = 0; order < 4; order++) {
            context.setBlockState(pos, Blocks.AIR);
            java.util.Set<net.minecraft.item.Item> installed = new java.util.HashSet<>();
            for (int step = 0; step < 4; step++) {
                int index = (order + step) % 4;
                var item = items.get(index);
                ItemStack input = new ItemStack(item, 2);
                player.setStackInHand(Hand.MAIN_HAND, input);
                input.useOnBlock(new ItemUsageContext(player, Hand.MAIN_HAND, step == 0 ? top : target));
                if (input.getCount() != 1) throw new AssertionError("Placement did not consume exactly one");
                var placed = context.getWorld().getBlockState(absolute);
                if (!placed.isOf(analyzer) || !placed.get(parts.get(index))
                        || placed.get(net.minecraft.state.property.Properties.HORIZONTAL_FACING) != player.getHorizontalFacing().getOpposite()) {
                    throw new AssertionError("Wrong placed component or orientation");
                }
                if (placed.getLuminance() != (placed.get(AnalyzerBlock.MONITOR) ? 4 : 0)) {
                    throw new AssertionError("Wrong monitor light level");
                }
                installed.add(item);
                var drops = net.minecraft.block.Block.getDroppedStacks(placed, context.getWorld(), absolute, null);
                if (drops.size() != installed.size() || drops.stream().anyMatch(drop -> drop.getCount() != 1 || !installed.contains(drop.getItem()))) {
                    throw new AssertionError("Incorrect component drops");
                }
                if (input.useOnBlock(new ItemUsageContext(player, Hand.MAIN_HAND, target)) != net.minecraft.util.ActionResult.FAIL
                        || input.getCount() != 1 || context.getWorld().getBlockState(absolute) != placed) {
                    throw new AssertionError("Duplicate placement changed state or count");
                }
                var shape = placed.getCollisionShape(context.getWorld(), absolute);
                if (shape.isEmpty() || shape.getBoundingBox().minY != 0) throw new AssertionError("Bad component shape");
                player.setStackInHand(Hand.MAIN_HAND, ItemStack.EMPTY);
                if (step < 3) {
                    player.details = null;
                    context.useBlock(pos, player);
                    if (!(player.response.getContent() instanceof TranslatableTextContent response)
                            || !response.getKey().equals("scan.sculk_analyzer.missing") || player.details != null) {
                        throw new AssertionError("Incomplete station ran a scan");
                    }
                }
            }
        }
        grid.clear();
        grid.setStack(0, new ItemStack(Items.BOOK));
        grid.setStack(1, new ItemStack(Items.INK_SAC));
        grid.setStack(2, new ItemStack(Items.ECHO_SHARD));
        var journalRecipe = context.getWorld().getRecipeManager().getFirstMatch(RecipeType.CRAFTING, grid, context.getWorld()).orElseThrow();
        ItemStack journal = journalRecipe.craft(grid, context.getWorld().getRegistryManager());
        if (!journal.isOf(AnalyzerMod.JOURNAL)) throw new AssertionError("Wrong journal crafting result");
        player.setStackInHand(Hand.OFF_HAND, journal);
        context.useBlock(pos, player);
        if (!JournalItem.pages(journal).isEmpty()) throw new AssertionError("Opening the PC triggered a scan");
        if (!StationSession.act(player,0,-1,"","")) throw new AssertionError("Scan button rejected");
        expect(AnalyzerBlock.scan(context.getWorld(), absolute, 5).summary(), "quiet", 0);
        context.setBlockState(pos.east(5), Blocks.SCULK_SHRIEKER);
        context.setBlockState(pos.east(6), Blocks.SCULK_CATALYST);
        context.useBlock(pos, player);
        if (!StationSession.act(player,0,-1,"","")) throw new AssertionError("Scan button rejected");
        expect(AnalyzerBlock.scan(context.getWorld(), absolute, 5).summary(), "weak", 8);
        context.setBlockState(pos.south(), Blocks.SCULK_SENSOR);
        context.useBlock(pos, player);
        if (!StationSession.act(player,0,-1,"","")) throw new AssertionError("Scan button rejected");
        expect(AnalyzerBlock.scan(context.getWorld(), absolute, 5).summary(), "active", 11);
        for (int i = 1; i <= 4; i++) context.setBlockState(pos.east(i), Blocks.SCULK_CATALYST);
        context.useBlock(pos, player);
        if (!StationSession.act(player,0,-1,"","")) throw new AssertionError("Scan button rejected");
        expect(AnalyzerBlock.scan(context.getWorld(), absolute, 5).summary(), "critical", 31);
        if (JournalItem.pages(journal).size() != 4 || journal.getNbt().getLong("SculkReading") != 4) {
            throw new AssertionError("Missing server-side readings");
        }
        String latest = Text.Serializer.toJson(JournalItem.pages(journal).get(0));
        if (!latest.contains("+1") || !latest.contains("1.0")
                || !latest.contains("\u00d74") || player.details != null) {
            throw new AssertionError("Missing closest distance, direction, or composition");
        }
        if (JournalItem.note(journal, "x".repeat(JournalItem.MAX_NOTE+1)) || JournalItem.note(journal, " ")) {
            throw new AssertionError("Invalid note accepted");
        }
        for (int i = 0; i < 30; i++) {
            if (!JournalItem.note(journal, "Field note " + i)) throw new AssertionError("Valid note rejected");
        }
        var pages = JournalItem.pages(journal.copy());
        if (pages.size() != 34 || !Text.Serializer.toJson(pages.get(0)).contains("Field note 29")
                || !Text.Serializer.toJson(pages.get(29)).contains("Field note 0")) {
            throw new AssertionError("Incorrect page limit or ordering");
        }
        if (Registries.ITEM_GROUP.getOrEmpty(new Identifier("sculk_analyzer", "research")).isEmpty()) {
            throw new AssertionError("No creative tab registered");
        }
        context.useBlock(pos,player);
        if (!StationSession.act(player,1,-1,"","PC note")) throw new AssertionError("PC note rejected");
        context.useBlock(pos,player);
        if (!StationSession.act(player,2,0,"PC note","Edited") || !"Edited".equals(JournalItem.noteText(JournalItem.pages(journal).get(0)))) throw new AssertionError("Shared edit failed");
        player.setStackInHand(Hand.OFF_HAND,ItemStack.EMPTY);
        context.useBlock(pos,player);
        if (StationSession.act(player,1,-1,"","No journal")) throw new AssertionError("Missing journal accepted");
        context.useBlock(pos,player);
        if (!StationSession.act(player,0,-1,"","")) throw new AssertionError("Journal required for scan");
        if (StationSession.act(player,4,-1,"","")) throw new AssertionError("Two requests in one tick");
        for (int i = 1; i <= 6; i++) context.setBlockState(pos.east(i), Blocks.AIR);
        context.setBlockState(pos.south(), Blocks.AIR);
        context.setBlockState(pos.up(), Blocks.SCULK);
        context.setBlockState(pos.east(2).down(), Blocks.STONE);
        context.setBlockState(pos.east(2), Blocks.SCULK_VEIN.getDefaultState()
                .with(net.minecraft.state.property.Properties.DOWN, true));
        context.setBlockState(pos.north(3), Blocks.SCULK_SENSOR);
        context.setBlockState(pos.down(2), Blocks.CALIBRATED_SCULK_SENSOR);
        context.setBlockState(pos.south(6), Blocks.SCULK_CATALYST);
        context.setBlockState(pos.east(10), Blocks.SCULK_SHRIEKER);
        context.setBlockState(pos.east(10).up(), Blocks.SCULK);
        context.setBlockState(pos.east(11), Blocks.SCULK);
        var small = AnalyzerBlock.scan(context.getWorld(), absolute, 5);
        var large = AnalyzerBlock.scan(context.getWorld(), absolute, 10);
        if (small.total()!=4 || small.score()!=9 || large.total()!=6 || large.score()!=22)
            throw new AssertionError("Sphere or weights incorrect: " + small.hits() + " / " + large.hits());
        for (int i=0; i<6; i++) if (large.count(i)!=1) throw new AssertionError("Missing type " + i);
        if (!new ScanResult.Hit(0,1,0,0).equals(large.nearest())
                || !large.hits().contains(new ScanResult.Hit(0,-2,0,3)))
            throw new AssertionError("Vertical hit lost");
        player.setStackInHand(Hand.OFF_HAND,journal);
        context.useBlock(pos,player);
        if (!StationSession.act(player,4,-1,"","") ||
                !Text.Serializer.toJson(JournalItem.pages(journal).get(0)).contains("R 10"))
            throw new AssertionError("Radius 10 button or journal failed");
        context.useBlock(pos,player);
        player.setPosition(absolute.getX()+9, absolute.getY(), absolute.getZ());
        if (StationSession.act(player,4,-1,"","")) throw new AssertionError("Distant user accepted");
        player.setPosition(absolute.getX()-1, absolute.getY(), absolute.getZ());
        context.setBlockState(pos,AnalyzerBlock.only(analyzer.getDefaultState(),AnalyzerBlock.PC));
        if (StationSession.act(player,4,-1,"","")) throw new AssertionError("Partially removed PC accepted");
        context.setBlockState(pos,Blocks.AIR);
        if (StationSession.act(player,0,-1,"","")) throw new AssertionError("Removed station accepted");
        context.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void radarPackets(TestContext context) {
        var buffer = net.fabricmc.fabric.api.networking.v1.PacketByteBufs.create();
        try {
            for (byte[] bytes : new byte[][]{{}, {5}, {0, 1}, {2}, {2, 24}, {1, 120}, new byte[1101]}) {
                buffer.clear();
                buffer.writeBytes(bytes);
                if (StationSession.decode(buffer) != null) throw new AssertionError("Invalid request accepted");
            }
            for (int action : new int[]{0, 4}) {
                buffer.clear();
                buffer.writeByte(action);
                if (StationSession.decode(buffer).action() != action) throw new AssertionError("Wrong button action");
            }
            for (int radius : new int[]{5,10}) {
                var sample = new ScanResult(new BlockPos(-17,68,31),radius);
                for (int x=-radius; x<=radius; x++) for (int y=-radius; y<=radius; y++)
                    for (int z=-radius; z<=radius; z++) {
                        int d=x*x+y*y+z*z;
                        if (d>0 && d<=radius*radius) sample.add(new ScanResult.Hit(x,y,z,d%6));
                    }
                buffer.clear();
                sample.write(buffer);
                if (buffer.readableBytes()>ScanResult.MAX_BYTES || sample.total()!=(radius==5 ? 514 : 4168))
                    throw new AssertionError("Bad sample size");
                var decoded=ScanResult.read(buffer);
                if (decoded==null || !decoded.station.equals(sample.station) || decoded.radius!=radius
                        || !decoded.hits().equals(sample.hits()) || decoded.score()!=sample.score())
                    throw new AssertionError("Sample did not survive the wire format");
                buffer.clear();
                sample.write(buffer);
                buffer.writeByte(0);
                if (ScanResult.read(buffer)!=null) throw new AssertionError("Trailing byte accepted");
                buffer.clear();
                sample.write(buffer);
                buffer.writerIndex(buffer.writerIndex()-1);
                if (ScanResult.read(buffer)!=null) throw new AssertionError("Truncated result accepted");
                buffer.clear();
                sample.write(buffer);
                buffer.setShort(13,buffer.getUnsignedShort(11));
                if (ScanResult.read(buffer)!=null) throw new AssertionError("Duplicate cell accepted");
                buffer.clear();
                sample.write(buffer);
                buffer.setShort(11,65535);
                if (ScanResult.read(buffer)!=null) throw new AssertionError("Invalid point accepted");
            }
        } finally { buffer.release(); }
        context.complete();
    }

    private static void expect(Text message, String level, int score) {
        if (message == null || !(message.getContent() instanceof TranslatableTextContent result)
                || !result.getKey().equals("scan.sculk_analyzer.result")
                || !Integer.valueOf(score).equals(result.getArgs()[1])
                || !(result.getArgs()[0] instanceof Text label)
                || !(label.getContent() instanceof TranslatableTextContent name)
                || !name.getKey().equals("scan.sculk_analyzer." + level)) {
            throw new AssertionError("Expected " + level + " / " + score + ", got " + message);
        }
    }
}