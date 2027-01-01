package dev.sculk.analyzer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.entity.player.Player;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
final class ArchivePageItem extends Item {
    final int number;
    ArchivePageItem(int number,Identifier id){super(AnalyzerMod.itemProps(id).stacksTo(16));this.number=number;}
    static void register(){for(int i=1;i<=ArchiveLore.COUNT;i++){var id=Identifier.fromNamespaceAndPath("sculk_analyzer",ArchiveLore.id(i));Registry.register(BuiltInRegistries.ITEM,id,new ArchivePageItem(i,id));}}
    @Override public InteractionResult use(Level world,Player player,InteractionHand hand){
        ItemStack page=player.getItemInHand(hand);
        if(player instanceof ServerPlayer server && !server.isSpectator()){
            var journal=JournalItem.heldBy(server);
            if(journal.isEmpty())server.sendOverlayMessage(Component.translatable("archive.sculk_analyzer.hold"));
            else if(ArchiveLore.collect(journal,number)){
                if(!server.isCreative())page.shrink(1);
                server.getInventory().setChanged();
                server.sendOverlayMessage(Component.translatable("archive.sculk_analyzer.saved",number,Long.bitCount(ArchiveLore.mask(journal)),ArchiveLore.COUNT));
            }else server.sendOverlayMessage(Component.translatable("archive.sculk_analyzer.duplicate"));
        }
        return InteractionResult.SUCCESS;
    }
}

