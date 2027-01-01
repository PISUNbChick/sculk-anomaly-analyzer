package dev.sculk.analyzer;
import java.util.ArrayList;
import java.util.List;
import java.util.WeakHashMap;
import java.util.concurrent.ThreadLocalRandom;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;

/** A server-owned notebook session. The exact held stack is checked for every mutation. */
final class JournalSession {
    static final Identifier OPEN=new Identifier("sculk_analyzer","journal_v2");
    static final Identifier ACTION=new Identifier("sculk_analyzer","journal_action");
    private record Held(Hand hand,ItemStack stack,long nonce,long last,long expires) {}
    private static final WeakHashMap<ServerPlayerEntity,Held> SESSIONS=new WeakHashMap<>();
    record Request(long nonce,int action,int index,String previous,String value) {}
    record View(long nonce,int flags,int status,List<Text> pages) {}
    static void register() {
        ServerPlayNetworking.registerGlobalReceiver(ACTION,(server,player,handler,in,sender)->{
            Request request=decode(in);
            if(request!=null)server.execute(()->act(player,request));
        });
    }
    static void open(ServerPlayerEntity player,Hand hand) {
        if(!player.isAlive()||player.isSpectator()||!ServerPlayNetworking.canSend(player,OPEN))return;
        var stack=player.getStackInHand(hand);
        if(!stack.isOf(AnalyzerMod.JOURNAL))return;
        long tick=player.getWorld().getTime();
        long nonce=ThreadLocalRandom.current().nextLong(1,Long.MAX_VALUE);
        var held=new Held(hand,stack,nonce,-1,tick+12000);
        SESSIONS.put(player,held);
        send(player,held,0);
    }
    static Request decode(PacketByteBuf in) {
        if(in.readableBytes()<9||in.readableBytes()>2200)return null;
        try {
            long nonce=in.readLong(); int action=in.readUnsignedByte();
            if(nonce<=0||action>3)return null;
            int index=action==1||action==2?in.readVarInt():-1;
            if((action==1||action==2)&&(index<0||index>=JournalItem.MAX_PAGES))return null;
            String previous=action==1||action==2?in.readString(JournalItem.MAX_NOTE):"";
            String value=action==0||action==1?in.readString(JournalItem.MAX_NOTE):"";
            return in.isReadable()?null:new Request(nonce,action,index,previous,value);
        }catch(RuntimeException malformed){return null;}
    }
    static void act(ServerPlayerEntity player,Request r) {
        Held held=SESSIONS.get(player);
        if(held==null||held.nonce()!=r.nonce())return;
        if(r.action()==3){SESSIONS.remove(player);return;}
        long tick=player.getWorld().getTime();
        if(!player.isAlive()||player.isSpectator()||tick>held.expires()||player.getStackInHand(held.hand())!=held.stack()
                ||!held.stack().isOf(AnalyzerMod.JOURNAL)){SESSIONS.remove(player);return;}
        if(held.last()==tick)return;
        held=new Held(held.hand(),held.stack(),held.nonce(),tick,tick+12000);
        SESSIONS.put(player,held);
        boolean saved=switch(r.action()){
            case 0 -> JournalItem.note(held.stack(),r.value());
            case 1 -> JournalItem.edit(held.stack(),r.index(),r.previous(),r.value());
            case 2 -> JournalItem.removeNote(held.stack(),r.index(),r.previous());
            default -> false;
        };
        if(saved)player.getInventory().markDirty();
        send(player,held,saved?1:2);
    }
    private static void send(ServerPlayerEntity player,Held held,int status) {
        var out=PacketByteBufs.create();
        out.writeLong(held.nonce());out.writeByte(JournalItem.discoveries(held.stack()));out.writeByte(status);
        List<Text> pages=new ArrayList<>(JournalItem.pages(held.stack()));
        pages.addAll(ArchiveLore.pages(ArchiveLore.mask(held.stack())));
        out.writeVarInt(pages.size());
        for(var page:pages) out.writeText(page);
        if(out.readableBytes()<=JournalItem.MAX_BOOK_BYTES){ServerPlayNetworking.send(player,OPEN,out);}else out.release();
    }
    static View read(PacketByteBuf in) {
        if(in.readableBytes()<11||in.readableBytes()>JournalItem.MAX_BOOK_BYTES)return null;
        try{
            long nonce=in.readLong();int flags=in.readUnsignedByte(),status=in.readUnsignedByte(),count=in.readVarInt();
            if(nonce<=0||flags>ResearchProgress.ALL||status>2||count<0||count>JournalItem.MAX_PAGES+ArchiveLore.COUNT)return null;
            var pages=new ArrayList<Text>();
            for(int i=0;i<count;i++)pages.add(in.readText());
            return in.isReadable()?null:new View(nonce,flags,status,List.copyOf(pages));
        }catch(RuntimeException malformed){return null;}
    }
}
