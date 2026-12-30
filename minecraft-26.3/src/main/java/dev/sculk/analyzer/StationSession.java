package dev.sculk.analyzer;

import java.util.WeakHashMap;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;

final class StationSession {
    static final Identifier RESULT = Identifier.fromNamespaceAndPath("sculk_analyzer","terminal_scan_v2");
    static final Identifier OPEN = Identifier.fromNamespaceAndPath("sculk_analyzer", "terminal");
    static final Identifier ACTION = Identifier.fromNamespaceAndPath("sculk_analyzer", "terminal_action");
    private record Session(ServerLevel world, BlockPos pos, long lastAction) {}
    private static final WeakHashMap<Player, Session> sessions = new WeakHashMap<>();

    static void open(ServerLevel world, BlockPos pos, Player player) {
        sessions.put(player, new Session(world, pos.immutable(), -1));
        if (player instanceof ServerPlayer serverPlayer) {
            ServerPlayNetworking.send(serverPlayer,Wire.pack(OPEN,Wire.buffer()));
        }
    }

    record Request(int action, int index, String previous, String value) {}

    static Request decode(net.minecraft.network.FriendlyByteBuf buffer) {
        if (buffer.readableBytes() < 1 || buffer.readableBytes() > 1100) return null;
        int action = buffer.readUnsignedByte();
        if (action > 4) return null;
        try {
            int index = action == 2 ? buffer.readVarInt() : -1;
            if (action == 2 && (index < 0 || index >= JournalItem.MAX_PAGES)) return null;
            String previous = action == 2 ? buffer.readUtf(JournalItem.MAX_NOTE) : "";
            String value = action == 1 || action == 2 ? buffer.readUtf(JournalItem.MAX_NOTE) : "";
            return buffer.isReadable() ? null : new Request(action, index, previous, value);
        } catch (RuntimeException malformed) {
            // Truncated VarInts, invalid strings and buffer underflow.
            return null;
        }
    }

    static void register() {
        ServerPlayNetworking.registerGlobalReceiver(Wire.type(ACTION), (payload, context) -> {
            Request request = Wire.read(payload,StationSession::decode);
            if (request != null) context.server().execute(() ->
                    act(context.player(), request.action(), request.index(), request.previous(), request.value()));
        });
    }

    static boolean act(Player player, int action, int index, String previous, String value) {
        if (action < 0 || action > 4) return false;
        Session session = sessions.get(player);
        if (session == null) return false;
        if (action == 3) { sessions.remove(player); return true; }
        ServerLevel world = session.world();
        BlockPos pos=session.pos();
        if(player.level()!=world || !player.isAlive() || player.isSpectator()
                || player.distanceToSqr(pos.getX()+.5,pos.getY()+.5,pos.getZ()+.5)>36)return false;
        var chunk=world.getChunkSource().getChunk(pos.getX()>>4,pos.getZ()>>4,ChunkStatus.FULL,false);
        if(chunk==null)return false;
        var state=chunk.getBlockState(pos);
        if(!(state.getBlock() instanceof AnalyzerBlock)||!AnalyzerBlock.COMPONENTS.stream().allMatch(state::getValue))return false;
        if(session.lastAction()==world.getGameTime())return false;
        sessions.put(player,new Session(world,pos,world.getGameTime()));
        if (action == 0 || action == 4) {
            int radius = action == 4 ? 10 : 5;
            var result = AnalyzerBlock.measure(world, pos, player, radius);
            if (player instanceof ServerPlayer serverPlayer) {
                var data = Wire.buffer();
                result.write(data);
                ServerPlayNetworking.send(serverPlayer,Wire.pack(RESULT,data));
            }
            return true;
        }
        ItemStack journal = player.getOffhandItem();
        if (!journal.is(AnalyzerMod.JOURNAL)) return false;
        boolean saved = action == 1 ? JournalItem.note(journal, value)
                : action == 2 && JournalItem.edit(journal, index, previous, value);
        if (saved) player.getInventory().setChanged();
        player.sendOverlayMessage(Component.translatable(saved ? "journal.sculk_analyzer.saved" : "pc.sculk_analyzer.changed"));
        return saved;
    }
}
