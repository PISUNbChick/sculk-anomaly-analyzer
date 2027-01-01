package dev.sculk.analyzer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.registry.Registry;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
final class ArchivePageItem extends Item {
    final int number;
    ArchivePageItem(int number){super(new Settings().maxCount(16));this.number=number;}
    static void register(){for(int i=1;i<=ArchiveLore.COUNT;i++)Registry.register(Registries.ITEM,new Identifier("sculk_analyzer",ArchiveLore.id(i)),new ArchivePageItem(i));}
    @Override public TypedActionResult<ItemStack> use(World world,PlayerEntity player,Hand hand){
        ItemStack page=player.getStackInHand(hand);
        if(player instanceof ServerPlayerEntity server && !server.isSpectator()){
            var journal=JournalItem.heldBy(server);
            if(journal.isEmpty())server.sendMessage(Text.translatable("archive.sculk_analyzer.hold"),true);
            else if(ArchiveLore.collect(journal,number)){
                if(!server.isCreative())page.decrement(1);
                server.getInventory().markDirty();
                server.sendMessage(Text.translatable("archive.sculk_analyzer.saved",number,Long.bitCount(ArchiveLore.mask(journal)),ArchiveLore.COUNT),true);
            }else server.sendMessage(Text.translatable("archive.sculk_analyzer.duplicate"),true);
        }
        return TypedActionResult.success(page,world.isClient);
    }
}
