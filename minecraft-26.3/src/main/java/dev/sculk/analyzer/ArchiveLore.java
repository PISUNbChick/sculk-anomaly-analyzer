package dev.sculk.analyzer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
final class ArchiveLore {
    static final int COUNT=35;
    static final long ALL=(1L<<COUNT)-1;
    static String id(int number){return "archive_"+String.format(java.util.Locale.ROOT,"%02d",number);}
    static String key(int number){return "archive.sculk_analyzer.record."+number;}
    static long mask(ItemStack stack){return (ItemData.get(stack).getLongOr("SculkArchive",0L)) & ALL;}
    static boolean collect(ItemStack stack,int number){
        if(number<1||number>COUNT||!stack.is(AnalyzerMod.JOURNAL))return false;
        long before=mask(stack),after=before | (1L<<(number-1));
        if(before==after)return false;
        ItemData.update(stack,t->t.putLong("SculkArchive",after));
        return true;
    }
    static List<Component> pages(long flags){
        var out=new ArrayList<Component>();
        for(int i=1;i<=COUNT;i++)if((flags&(1L<<(i-1)))!=0)out.add(Component.translatable(key(i)));
        return List.copyOf(out);
    }
}
