package dev.sculk.analyzer;

import com.mojang.brigadier.arguments.StringArgumentType;
import java.util.List;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.commands.Commands;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;

public final class AnalyzerMod implements ModInitializer {
    static Item.Properties itemProps(Identifier id) {return new Item.Properties().setId(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.ITEM,id));}
    static BlockBehaviour.Properties blockProps(Identifier id) {return BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).setId(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.BLOCK,id));}
    static final JournalItem JOURNAL = new JournalItem();

    @Override
    public void onInitialize() {
        Wire.registerAll(); StationSession.register(); JournalSession.register(); ArchivePageItem.register();
        Item seismograph = SeismographBlock.register();
        Item chamber = ContainmentChamber.register();
        Item scanner = FieldScanner.register();
        Item table = LaboratoryTable.register();
        Item microscope = Microscope.register();
        SculkGrowth.register();
        var network = FieldNetwork.register();
        Identifier id = Identifier.fromNamespaceAndPath("sculk_analyzer", "analyzer");
        Block analyzer = Registry.register(BuiltInRegistries.BLOCK, id,
                new AnalyzerBlock(blockProps(id).strength(3.0f).noOcclusion()
                        .lightLevel(state -> state.getValue(AnalyzerBlock.MONITOR) ? 4 : 0)));
        Registry.register(BuiltInRegistries.ITEM, id, new BlockItem(analyzer, itemProps(id).useBlockDescriptionPrefix()));
        var components = AnalyzerBlock.COMPONENTS.stream().map(component ->
                Registry.register(BuiltInRegistries.ITEM, Identifier.fromNamespaceAndPath("sculk_analyzer", component.getName()),
                        new ComponentItem(analyzer, component))).toList();
        Registry.register(BuiltInRegistries.ITEM, Identifier.fromNamespaceAndPath("sculk_analyzer", "journal"), JOURNAL);
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, Identifier.fromNamespaceAndPath("sculk_analyzer", "research"), FabricCreativeModeTab.builder()
                .title(Component.translatable("itemGroup.sculk_analyzer.research"))
                .icon(() -> new ItemStack(components.get(0))).displayItems((context, entries) -> {
                    components.forEach(entries::accept);
                    entries.accept(JOURNAL);
                    entries.accept(seismograph);
                    entries.accept(chamber);
                    entries.accept(scanner);
                    entries.accept(table);
                    entries.accept(microscope);
                    entries.accept(SeismographBlock.SENSOR_ITEM);
                    network.forEach(entries::accept);
                }).build());
        CommandRegistrationCallback.EVENT.register((dispatcher, access, environment) -> dispatcher.register(
                Commands.literal("sculk_note").then(Commands.argument("text", StringArgumentType.greedyString())
                        .executes(context -> {
                            var player = context.getSource().getPlayerOrException();
                            ItemStack journal = JournalItem.heldBy(player);
                            if (journal.isEmpty()) {
                                context.getSource().sendFailure(Component.translatable("journal.sculk_analyzer.hold"));
                                return 0;
                            }
                            if (!JournalItem.note(journal, StringArgumentType.getString(context, "text"))) {
                                context.getSource().sendFailure(Component.translatable("journal.sculk_analyzer.invalid", JournalItem.MAX_NOTE));
                                return 0;
                            }
                            player.getInventory().setChanged();
                            context.getSource().sendSuccess(() -> Component.translatable("journal.sculk_analyzer.saved"), false);
                            return 1;
                        }))));
    }
}
