package dev.sculk.analyzer;

import java.util.ArrayList;
import java.util.List;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

final class JournalItem extends Item {
    static final Identifier OPEN = Identifier.fromNamespaceAndPath("sculk_analyzer", "open_journal");
    static final int MAX_PAGES = 64;
    static final int MAX_NOTE = 240;
    private static final int MAX_PAGE_JSON = 4096;
    static final int MAX_BOOK_BYTES = 320 * 1024;
    private static final String PAGES = "SculkPages";

    JournalItem() {
        super(AnalyzerMod.itemProps(Identifier.fromNamespaceAndPath("sculk_analyzer","journal")).stacksTo(1));
    }

    static ItemStack heldBy(Player player) {
        if (player.getMainHandItem().is(AnalyzerMod.JOURNAL)) return player.getMainHandItem();
        if (player.getOffhandItem().is(AnalyzerMod.JOURNAL)) return player.getOffhandItem();
        return ItemStack.EMPTY;
    }

    static long nextReading(ItemStack stack) {
        long previous = ItemData.get(stack).getLongOr("SculkReading",0);
        long next = previous <= 0 || previous == Long.MAX_VALUE ? 1 : previous + 1;
        ItemData.update(stack,t->t.putLong("SculkReading",next));
        return next;
    }

    static boolean append(ItemStack stack, Component page) {
        int findings=discoveries(stack)|ResearchProgress.legacy(pageKey(page));
        ItemData.update(stack,t->t.putInt("SculkFindings",findings));
        var previous = pages(stack);
        if (previous.size() >= MAX_PAGES) {
            int remove = -1;
            for (int i=previous.size()-1;i>=0;i--) if(noteText(previous.get(i))==null) {remove=i;break;}
            if(remove<0) return false;
            previous.remove(remove);
        }
        previous.add(0,page);
        savePages(stack,previous);
        return true;
    }

    private static void savePages(ItemStack stack,List<Component> entries) {
        var stored=new ListTag();
        for(Component entry:entries) stored.add(StringTag.valueOf(json(entry)));
        ItemData.update(stack,t->t.put(PAGES,stored));
    }

    static String pageKey(Component page) {
        return page.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents t ? t.getKey() : "";
    }

    static int discoveries(ItemStack stack) {
        int flags=ItemData.get(stack).getIntOr("SculkFindings",0);
        for(var page:pages(stack)) flags |= ResearchProgress.legacy(pageKey(page));
        return flags & ResearchProgress.ALL;
    }

    static boolean discover(ItemStack stack,int flag) {
        int value=discoveries(stack)|flag;
        if(value==discoveries(stack)) return false;
        ItemData.update(stack,t->t.putInt("SculkFindings",value));
        return true;
    }
    static boolean record(Player player,int flag,Component report) {
        ItemStack stack=heldBy(player);
        if(stack.isEmpty() || !discover(stack,flag)) return false;
        append(stack,report);
        player.getInventory().setChanged();
        return true;
    }
    static boolean removeNote(ItemStack stack,int index,String previous) {
        var entries=pages(stack);
        if(index<0||index>=entries.size()||!previous.equals(noteText(entries.get(index))))return false;
        entries.remove(index);
        savePages(stack,entries);
        return true;
    }
    
    static List<Component> pages(ItemStack stack) {
        List<Component> pages = new ArrayList<>();
        ListTag stored = ItemData.get(stack).getListOrEmpty(PAGES);
        for (int i = 0; i < Math.min(stored.size(), MAX_PAGES); i++) {
            String json = stored.getStringOr(i,"");
            if (json.length() > MAX_PAGE_JSON) continue;
            try {
                Component page = net.minecraft.network.chat.ComponentSerialization.CODEC.parse(com.mojang.serialization.JsonOps.INSTANCE,com.google.gson.JsonParser.parseString(json)).result().orElse(null);
                if (page != null) pages.add(page);
            } catch (com.google.gson.JsonParseException ignored) {
                // Older or malformed pages can be skipped independently.
            }
        }
        return pages;
    }

    static String json(Component c){return net.minecraft.network.chat.ComponentSerialization.CODEC.encodeStart(com.mojang.serialization.JsonOps.INSTANCE,c).getOrThrow().toString();}
    static boolean note(ItemStack stack, String input) {
        String note = input.strip();
        if (note.isEmpty() || note.length() > MAX_NOTE || note.chars().anyMatch(Character::isISOControl)) return false;
        return append(stack, Component.translatable("journal.sculk_analyzer.note", Component.literal(note)));
    }

    static String noteText(Component page) {
        if (page.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents t
                && t.getKey().equals("journal.sculk_analyzer.note") && t.getArgs().length == 1) {
            Object arg=t.getArgs()[0];
            return arg instanceof Component text ? text.getString() : String.valueOf(arg);
        }
        return null;
    }

    static boolean edit(ItemStack stack,int index,String previous,String value) {
        value=value.strip();
        if(value.isEmpty() || value.length()>MAX_NOTE || value.chars().anyMatch(Character::isISOControl)) return false;
        var entries=pages(stack);
        if(index<0 || index>=entries.size() || !previous.equals(noteText(entries.get(index)))) return false;
        entries.set(index,Component.translatable("journal.sculk_analyzer.note",Component.literal(value)));
        var list=new ListTag();
        for(Component entry:entries) list.add(StringTag.valueOf(json(entry)));
        ItemData.update(stack,t->t.put(PAGES,list));
        return true;
    }

    @Override public InteractionResult useOn(net.minecraft.world.item.context.UseOnContext context){
        if(context.getPlayer()==null)return InteractionResult.PASS;
        return use(context.getLevel(),context.getPlayer(),context.getHand());
    }

    @Override
    public InteractionResult use(Level world, Player player, InteractionHand hand) {
        ItemStack journal = player.getItemInHand(hand);
        if (player instanceof ServerPlayer server && !server.isSpectator()) JournalSession.open(server,hand);
        return InteractionResult.SUCCESS;
    }
}
