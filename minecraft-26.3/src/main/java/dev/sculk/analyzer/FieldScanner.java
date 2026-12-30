package dev.sculk.analyzer;

import java.util.WeakHashMap;
import dev.sculk.analyzer.ScanResult.Hit;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

final class FieldScanner extends Item {
    static final Identifier ID=Identifier.fromNamespaceAndPath("sculk_analyzer","field_scanner");
    static final int RANGE=10;
    private static final String ACTIVE="DetectorActive";
    private record Timing(ServerLevel world,ItemStack stack,long nextTick){}
    private static final WeakHashMap<Player,Timing> timers=new WeakHashMap<>();
    private FieldScanner(){super(AnalyzerMod.itemProps(ID).stacksTo(1));}
    static Item register(){return Registry.register(BuiltInRegistries.ITEM,ID,new FieldScanner());}
    static boolean active(ItemStack stack){return ItemData.get(stack).getBooleanOr(ACTIVE,false);}
    @Override public InteractionResult use(Level world,Player player,InteractionHand hand){
        ItemStack held=player.getItemInHand(hand);
        if(hand!=InteractionHand.MAIN_HAND)return InteractionResult.PASS;
        if(!world.isClientSide()){
            boolean on=!active(held);ItemData.update(held,t->t.putBoolean(ACTIVE,on));
            timers.remove(player);player.getInventory().setChanged();
            player.sendOverlayMessage(Component.translatable(on?"scanner.sculk_analyzer.on":"scanner.sculk_analyzer.off"));
        }
        return InteractionResult.SUCCESS;
    }
    static ScanResult.Hit find(ServerLevel world,BlockPos pos){
        int center=AnalyzerBlock.typeIndex(world.getBlockState(pos).getBlock());
        return center>=0?new ScanResult.Hit(0,0,0,center):AnalyzerBlock.scan(world,pos,RANGE).nearest();
    }
    static int note(double distance){return Math.max(0,Math.min(24,(int)Math.round(24*(1-distance/RANGE))));}
    static float pitch(double distance){return (float)Math.pow(2,(note(distance)-12)/12.0);}
    static int interval(double distance){return Math.max(4,Math.min(20,4+(int)Math.round(16*distance/RANGE)));}
    @Override public void inventoryTick(ItemStack stack,ServerLevel server,Entity entity,net.minecraft.world.entity.EquipmentSlot slot){
        if(!(entity instanceof ServerPlayer player))return;
        if(slot!=net.minecraft.world.entity.EquipmentSlot.MAINHAND||player.getMainHandItem()!=stack||!active(stack)||!player.isAlive()||player.isSpectator()){
            Timing last=timers.get(player);if(last!=null&&last.stack()==stack)timers.remove(player);
            return;
        }
        long tick=server.getGameTime();Timing last=timers.get(player);
        if(last!=null&&last.world()==server&&last.stack()==stack&&last.nextTick()>tick)return;
        var hit=find(server,player.blockPosition());
        if(hit==null){
            timers.put(player,new Timing(server,stack,tick+20));
            player.sendOverlayMessage(Component.translatable("scanner.sculk_analyzer.no_signal",RANGE));
            return;
        }
        double distance=Math.sqrt(hit.squared());
        timers.put(player,new Timing(server,stack,tick+interval(distance)));
        player.connection.send(new net.minecraft.network.protocol.game.ClientboundSoundPacket(SoundEvents.NOTE_BLOCK_HARP,SoundSource.PLAYERS,player.getX(),player.getY(),player.getZ(),.55f,pitch(distance),server.getRandom().nextLong()));
        player.sendOverlayMessage(Component.translatable("scanner.sculk_analyzer.signal",AnalyzerBlock.typeName(hit.type()),String.format(Locale.ROOT,"%.1f",distance)));
    }
}
