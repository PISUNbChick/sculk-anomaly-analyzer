package dev.sculk.analyzer;

import java.util.WeakHashMap;
import java.util.Locale;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.registry.*;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.sound.SoundCategory;
import net.minecraft.text.Text;
import net.minecraft.util.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

final class FieldScanner extends Item {
    static final Identifier ID=new Identifier("sculk_analyzer","field_scanner");
    static final int RANGE=10;
    private static final String ACTIVE="DetectorActive";
    private record Timing(ServerWorld world,ItemStack stack,long nextTick){}
    private static final WeakHashMap<PlayerEntity,Timing> timers=new WeakHashMap<>();
    private FieldScanner(){super(new Settings().maxCount(1));}
    static Item register(){return Registry.register(Registries.ITEM,ID,new FieldScanner());}
    static boolean active(ItemStack stack){return stack.hasNbt()&&stack.getNbt().getBoolean(ACTIVE);}
    @Override public TypedActionResult<ItemStack> use(World world,PlayerEntity player,Hand hand){
        ItemStack held=player.getStackInHand(hand);
        if(hand!=Hand.MAIN_HAND)return TypedActionResult.pass(held);
        if(!world.isClient){
            boolean on=!active(held);held.getOrCreateNbt().putBoolean(ACTIVE,on);
            timers.remove(player);player.getInventory().markDirty();
            player.sendMessage(Text.translatable(on?"scanner.sculk_analyzer.on":"scanner.sculk_analyzer.off"),true);
        }
        return TypedActionResult.success(held,world.isClient);
    }
    static ScanResult.Hit find(ServerWorld world,BlockPos pos){
        int center=AnalyzerBlock.typeIndex(world.getBlockState(pos).getBlock());
        return center>=0?new ScanResult.Hit(0,0,0,center):AnalyzerBlock.scan(world,pos,RANGE).nearest();
    }
    static int note(double distance){return Math.max(0,Math.min(24,(int)Math.round(24*(1-distance/RANGE))));}
    static float pitch(double distance){return (float)Math.pow(2,(note(distance)-12)/12.0);}
    static int interval(double distance){return Math.max(4,Math.min(20,4+(int)Math.round(16*distance/RANGE)));}
    @Override public void inventoryTick(ItemStack stack,World world,Entity entity,int slot,boolean selected){
        if(!(world instanceof ServerWorld server)||!(entity instanceof ServerPlayerEntity player))return;
        if(!selected||player.getMainHandStack()!=stack||!active(stack)||!player.isAlive()||player.isSpectator()){
            Timing last=timers.get(player);if(last!=null&&last.stack()==stack)timers.remove(player);
            return;
        }
        long tick=server.getTime();Timing last=timers.get(player);
        if(last!=null&&last.world()==server&&last.stack()==stack&&last.nextTick()>tick)return;
        var hit=find(server,player.getBlockPos());
        if(hit==null){
            timers.put(player,new Timing(server,stack,tick+20));
            player.sendMessage(Text.translatable("scanner.sculk_analyzer.no_signal",RANGE),true);
            return;
        }
        double distance=Math.sqrt(hit.squared());
        timers.put(player,new Timing(server,stack,tick+interval(distance)));
        player.playSound(SoundEvents.BLOCK_NOTE_BLOCK_HARP.value(),SoundCategory.PLAYERS,.55f,pitch(distance));
        player.sendMessage(Text.translatable("scanner.sculk_analyzer.signal",AnalyzerBlock.typeName(hit.type()),String.format(Locale.ROOT,"%.1f",distance)),true);
    }
}
