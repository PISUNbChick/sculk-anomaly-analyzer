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
    static final int MAX_PAGES = 24;
    static final int MAX_NOTE = 120;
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

    static void append(ItemStack stack, Text page) {
        NbtList pages = new NbtList();
        List<Text> previous = pages(stack);
        for (int i = 0; i < Math.min(previous.size(), MAX_PAGES - 1); i++) {
            pages.add(NbtString.of(Text.Serializer.toJson(previous.get(i))));
        }
        pages.add(0, NbtString.of(Text.Serializer.toJson(page)));
        stack.getOrCreateNbt().put(PAGES, pages);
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
        append(stack, Text.translatable("journal.sculk_analyzer.note", Text.literal(note)));
        return true;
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

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity player, Hand hand) {
        ItemStack journal = player.getStackInHand(hand);
        if (player instanceof ServerPlayerEntity server && ServerPlayNetworking.canSend(server, OPEN)) {
            var buffer = PacketByteBufs.create();
            List<Text> pages = pages(journal);
            buffer.writeVarInt(pages.size() + 1);
            buffer.writeText(Text.translatable("journal.sculk_analyzer.cover").append("\n\n")
                    .append(Text.translatable("journal.sculk_analyzer.add")
                            .styled(style -> style.withUnderline(true).withClickEvent(
                                    new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, "/sculk_note ")))));
            for (Text page : pages) buffer.writeText(page);
            if (buffer.readableBytes() <= MAX_BOOK_BYTES) ServerPlayNetworking.send(server, OPEN, buffer);
            else buffer.release();
        }
        return TypedActionResult.success(journal, world.isClient);
    }
}
