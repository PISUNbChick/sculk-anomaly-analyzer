package dev.sculk.analyzer;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.ClickEvent;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

final class JournalItem extends Item {
    static final Identifier OPEN = new Identifier("sculk_analyzer", "open_journal");
    static final int MAX_PAGES = 64;
    static final int MAX_NOTE = 240;
    private static final int MAX_PAGE_JSON = 4096;
    static final int MAX_BOOK_BYTES = 320 * 1024;
    private static final String PAGES = "SculkPages";

    JournalItem() {
        super(new Settings().maxCount(1));
    }

    static ItemStack heldBy(PlayerEntity player) {
        if (player.getMainHandStack().isOf(AnalyzerMod.JOURNAL)) return player.getMainHandStack();
        if (player.getOffHandStack().isOf(AnalyzerMod.JOURNAL)) return player.getOffHandStack();
        return ItemStack.EMPTY;
    }

    static long nextReading(ItemStack stack) {
        long previous = stack.getOrCreateNbt().getLong("SculkReading");
        long next = previous <= 0 || previous == Long.MAX_VALUE ? 1 : previous + 1;
        stack.getOrCreateNbt().putLong("SculkReading", next);
        return next;
    }

    static boolean append(ItemStack stack, Text page) {
        int findings=discoveries(stack)|ResearchProgress.legacy(pageKey(page));
        stack.getOrCreateNbt().putInt("SculkFindings",findings);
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

    private static void savePages(ItemStack stack,List<Text> entries) {
        var stored=new NbtList();
        for(Text entry:entries) stored.add(NbtString.of(Text.Serializer.toJson(entry)));
        stack.getOrCreateNbt().put(PAGES,stored);
    }

    static String pageKey(Text page) {
        return page.getContent() instanceof net.minecraft.text.TranslatableTextContent t ? t.getKey() : "";
    }

    static int discoveries(ItemStack stack) {
        int flags=(stack.hasNbt()?stack.getNbt().getInt("SculkFindings"):0);
        for(var page:pages(stack)) flags |= ResearchProgress.legacy(pageKey(page));
        return flags & ResearchProgress.ALL;
    }

    static boolean discover(ItemStack stack,int flag) {
        int value=discoveries(stack)|flag;
        if(value==discoveries(stack)) return false;
        stack.getOrCreateNbt().putInt("SculkFindings",value);
        return true;
    }
    static boolean record(PlayerEntity player,int flag,Text report) {
        ItemStack stack=heldBy(player);
        if(stack.isEmpty() || !discover(stack,flag)) return false;
        append(stack,report);
        player.getInventory().markDirty();
        return true;
    }
    static boolean removeNote(ItemStack stack,int index,String previous) {
        var entries=pages(stack);
        if(index<0||index>=entries.size()||!previous.equals(noteText(entries.get(index))))return false;
        entries.remove(index);
        savePages(stack,entries);
        return true;
    }
    
    static List<Text> pages(ItemStack stack) {
        List<Text> pages = new ArrayList<>();
        if (!stack.hasNbt()) return pages;
        NbtList stored = stack.getNbt().getList(PAGES, NbtElement.STRING_TYPE);
        for (int i = 0; i < Math.min(stored.size(), MAX_PAGES); i++) {
            String json = stored.getString(i);
            if (json.length() > MAX_PAGE_JSON) continue;
            try {
                Text page = Text.Serializer.fromJson(json);
                if (page != null) pages.add(page);
            } catch (com.google.gson.JsonParseException ignored) {
                // Older or malformed pages can be skipped independently.
            }
        }
        return pages;
    }

    static boolean note(ItemStack stack, String input) {
        String note = input.strip();
        if (note.isEmpty() || note.length() > MAX_NOTE || note.chars().anyMatch(Character::isISOControl)) return false;
        return append(stack, Text.translatable("journal.sculk_analyzer.note", Text.literal(note)));
    }

    static String noteText(Text page) {
        if (page.getContent() instanceof net.minecraft.text.TranslatableTextContent t
                && t.getKey().equals("journal.sculk_analyzer.note") && t.getArgs().length == 1) {
            Object arg=t.getArgs()[0];
            return arg instanceof Text text ? text.getString() : String.valueOf(arg);
        }
        return null;
    }

    static boolean edit(ItemStack stack,int index,String previous,String value) {
        value=value.strip();
        if(value.isEmpty() || value.length()>MAX_NOTE || value.chars().anyMatch(Character::isISOControl)) return false;
        var entries=pages(stack);
        if(index<0 || index>=entries.size() || !previous.equals(noteText(entries.get(index)))) return false;
        entries.set(index,Text.translatable("journal.sculk_analyzer.note",Text.literal(value)));
        var list=new NbtList();
        for(Text entry:entries) list.add(NbtString.of(Text.Serializer.toJson(entry)));
        stack.getOrCreateNbt().put(PAGES,list);
        return true;
    }

    @Override public net.minecraft.util.ActionResult useOnBlock(net.minecraft.item.ItemUsageContext context){
        if(context.getPlayer()==null)return net.minecraft.util.ActionResult.PASS;
        return use(context.getWorld(),context.getPlayer(),context.getHand()).getResult();
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity player, Hand hand) {
        ItemStack journal = player.getStackInHand(hand);
        if (player instanceof ServerPlayerEntity server && !server.isSpectator()) JournalSession.open(server,hand);
        return TypedActionResult.success(journal, world.isClient);
    }
}
