package dev.sculk.analyzer;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
final class Wire {
 record Payload(CustomPacketPayload.Type<Payload> type,byte[] data) implements CustomPacketPayload {}
 private static final Map<Identifier,CustomPacketPayload.Type<Payload>> TYPES=new HashMap<>();
 static CustomPacketPayload.Type<Payload> type(Identifier id){return TYPES.computeIfAbsent(id,CustomPacketPayload.Type::new);}
 static void registerAll(){
  register(StationSession.ACTION,2100,true);register(SeismographBlock.REFRESH,8,true);
  register(StationSession.OPEN,1,false);register(StationSession.RESULT,16384,false);
  register(SeismographBlock.READING,150,false);register(JournalItem.OPEN,JournalItem.MAX_BOOK_BYTES,false);
  register(JournalSession.OPEN,JournalItem.MAX_BOOK_BYTES,false);register(JournalSession.ACTION,2200,true);
 }
 private static void register(Identifier id,int max,boolean serverbound){
  var type=type(id);
  StreamCodec<RegistryFriendlyByteBuf,Payload> codec=new StreamCodec<>(){
   public void encode(RegistryFriendlyByteBuf buf,Payload p){if(p.data.length>max)throw new IllegalArgumentException("Packet too large");buf.writeByteArray(p.data);}
   public Payload decode(RegistryFriendlyByteBuf buf){return new Payload(type,buf.readByteArray(max));}
  };
  if(serverbound)PayloadTypeRegistry.serverboundPlay().register(type,codec);
  else PayloadTypeRegistry.clientboundPlay().register(type,codec);
 }
 static FriendlyByteBuf buffer(){return new FriendlyByteBuf(Unpooled.buffer());}
 static Payload pack(Identifier id,FriendlyByteBuf buf){
  try{byte[] bytes=new byte[buf.readableBytes()];buf.readBytes(bytes);return new Payload(type(id),bytes);}finally{buf.release();}
 }
 static <T> T read(Payload p,Function<FriendlyByteBuf,T> read){
  var buf=new FriendlyByteBuf(Unpooled.wrappedBuffer(p.data));try{return read.apply(buf);}finally{buf.release();}
 }
}
