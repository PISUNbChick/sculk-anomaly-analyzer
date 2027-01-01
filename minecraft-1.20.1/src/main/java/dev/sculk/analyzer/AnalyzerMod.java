package dev.sculk.analyzer;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.server.command.CommandManager;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public final class AnalyzerMod implements ModInitializer {
    static final JournalItem JOURNAL = new JournalItem();

    @Override
    public void onInitialize() {
        StationSession.register(); JournalSession.register(); ArchivePageItem.register();
        Item seismograph = SeismographBlock.register();
        Item chamber = ContainmentChamber.register();
        Item scanner = FieldScanner.register();
        Item table = LaboratoryTable.register();
        Item microscope = Microscope.register();
        SculkGrowth.register();
        var network = FieldNetwork.register();
        Identifier id = new Identifier("sculk_analyzer", "analyzer");
        Block analyzer = Registry.register(Registries.BLOCK, id,
                new AnalyzerBlock(AbstractBlock.Settings.copy(Blocks.IRON_BLOCK).strength(3.0f).nonOpaque()
                        .luminance(state -> state.get(AnalyzerBlock.MONITOR) ? 4 : 0)));
        Registry.register(Registries.ITEM, id, new BlockItem(analyzer, new Item.Settings()));
        var components = AnalyzerBlock.COMPONENTS.stream().map(component ->
                Registry.register(Registries.ITEM, new Identifier("sculk_analyzer", component.getName()),
                        new ComponentItem(analyzer, component))).toList();
        Registry.register(Registries.ITEM, new Identifier("sculk_analyzer", "journal"), JOURNAL);
        Registry.register(Registries.ITEM_GROUP, new Identifier("sculk_analyzer", "research"), FabricItemGroup.builder()
                .displayName(Text.translatable("itemGroup.sculk_analyzer.research"))
                .icon(() -> new ItemStack(components.get(0))).entries((context, entries) -> {
                    components.forEach(entries::add);
                    entries.add(JOURNAL);
                    entries.add(seismograph);
                    entries.add(chamber);
                    entries.add(scanner);
                    entries.add(table);
                    entries.add(microscope);
                    entries.add(SeismographBlock.SENSOR_ITEM);
                    network.forEach(entries::add);
                }).build());
        CommandRegistrationCallback.EVENT.register((dispatcher, access, environment) -> dispatcher.register(
                CommandManager.literal("sculk_note").then(CommandManager.argument("text", StringArgumentType.greedyString())
                        .executes(context -> {
                            var player = context.getSource().getPlayerOrThrow();
                            ItemStack journal = JournalItem.heldBy(player);
                            if (journal.isEmpty()) {
                                context.getSource().sendError(Text.translatable("journal.sculk_analyzer.hold"));
                                return 0;
                            }
                            if (!JournalItem.note(journal, StringArgumentType.getString(context, "text"))) {
                                context.getSource().sendError(Text.translatable("journal.sculk_analyzer.invalid", JournalItem.MAX_NOTE));
                                return 0;
                            }
                            player.getInventory().markDirty();
                            context.getSource().sendFeedback(() -> Text.translatable("journal.sculk_analyzer.saved"), false);
                            return 1;
                        }))));
    }
}
