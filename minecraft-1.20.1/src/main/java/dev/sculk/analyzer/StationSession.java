package dev.sculk.analyzer;

import java.util.WeakHashMap;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.chunk.ChunkStatus;

final class StationSession {
    static final Identifier RESULT = new Identifier("sculk_analyzer","terminal_scan_v2");
    static final Identifier OPEN = new Identifier("sculk_analyzer", "terminal");
    static final Identifier ACTION = new Identifier("sculk_analyzer", "terminal_action");
    private record Session(ServerWorld world, BlockPos pos, long lastAction) {}
    private static final WeakHashMap<PlayerEntity, Session> sessions = new WeakHashMap<>();

    static void open(ServerWorld world, BlockPos pos, PlayerEntity player) {
        sessions.put(player, new Session(world, pos.toImmutable(), -1));
        if (player instanceof ServerPlayerEntity serverPlayer) {
            ServerPlayNetworking.send(serverPlayer, OPEN, PacketByteBufs.create());
        }
    }

    record Request(int action, int index, String previous, String value) {}

    static Request decode(net.minecraft.network.PacketByteBuf buffer) {
        if (buffer.readableBytes() < 1 || buffer.readableBytes() > 1100) return null;
        int action = buffer.readUnsignedByte();
        if (action > 4) return null;
        try {
            int index = action == 2 ? buffer.readVarInt() : -1;
            if (action == 2 && (index < 0 || index >= JournalItem.MAX_PAGES)) return null;
            String previous = action == 2 ? buffer.readString(JournalItem.MAX_NOTE) : "";
            String value = action == 1 || action == 2 ? buffer.readString(JournalItem.MAX_NOTE) : "";
            return buffer.isReadable() ? null : new Request(action, index, previous, value);
        } catch (RuntimeException malformed) {
            // Truncated VarInts, invalid strings and buffer underflow.
            return null;
        }
    }

    static void register() {
        ServerPlayNetworking.registerGlobalReceiver(ACTION, (server, player, handler, buffer, sender) -> {
            Request request = decode(buffer);
            if (request != null) server.execute(() ->
                    act(player, request.action(), request.index(), request.previous(), request.value()));
        });
    }

    static boolean act(PlayerEntity player, int action, int index, String previous, String value) {
        if (action < 0 || action > 4) return false;
        Session session = sessions.get(player);
        if (session == null) return false;
        if (action == 3) { sessions.remove(player); return true; }
        ServerWorld world = session.world();
        BlockPos pos=session.pos();
        if(player.getWorld()!=world || !player.isAlive() || player.isSpectator()
                || player.squaredDistanceTo(pos.getX()+.5,pos.getY()+.5,pos.getZ()+.5)>36)return false;
        var chunk=world.getChunkManager().getChunk(pos.getX()>>4,pos.getZ()>>4,ChunkStatus.FULL,false);
        if(chunk==null)return false;
        var state=chunk.getBlockState(pos);
        if(!(state.getBlock() instanceof AnalyzerBlock)||!AnalyzerBlock.COMPONENTS.stream().allMatch(state::get))return false;
        if(session.lastAction()==world.getTime())return false;
        sessions.put(player,new Session(world,pos,world.getTime()));
        if (action == 0 || action == 4) {
            int radius = action == 4 ? 10 : 5;
            var result = AnalyzerBlock.measure(world, pos, player, radius);
            if (player instanceof ServerPlayerEntity serverPlayer) {
                var data = PacketByteBufs.create();
                result.write(data);
                ServerPlayNetworking.send(serverPlayer, RESULT, data);
            }
            return true;
        }
        ItemStack journal = player.getOffHandStack();
        if (!journal.isOf(AnalyzerMod.JOURNAL)) return false;
        boolean saved = action == 1 ? JournalItem.note(journal, value)
                : action == 2 && JournalItem.edit(journal, index, previous, value);
        if (saved) player.getInventory().markDirty();
        player.sendMessage(Text.translatable(saved ? "journal.sculk_analyzer.saved" : "pc.sculk_analyzer.changed"), true);
        return saved;
    }
}
