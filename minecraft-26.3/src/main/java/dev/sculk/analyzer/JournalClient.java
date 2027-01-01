package dev.sculk.analyzer;

import dev.sculk.analyzer.SeismographBlock.Snapshot;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.inventory.BookViewScreen;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;

public final class JournalClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        net.minecraft.client.gui.screens.MenuScreens.register(ContainmentChamber.SCREEN,ChamberScreen::new);
        net.minecraft.client.gui.screens.MenuScreens.register(Microscope.SCREEN,ChamberScreen::new);
        net.minecraft.client.renderer.blockentity.BlockEntityRenderers.register(ContainmentChamber.TYPE,ChamberRenderer::new);
        net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback.EVENT.register((stack,context,flag,lines)->{
            if(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace().equals("sculk_analyzer")){
                lines.add(Component.translatable(stack.getItem().getDescriptionId()+".desc").withStyle(net.minecraft.ChatFormatting.GRAY));
                if(stack.getItem() instanceof FieldScanner)lines.add(Component.translatable(FieldScanner.active(stack)?"scanner.sculk_analyzer.on":"scanner.sculk_analyzer.off").withStyle(net.minecraft.ChatFormatting.DARK_AQUA));
            }
        });
        ClientPlayNetworking.registerGlobalReceiver(Wire.type(SeismographBlock.READING), (payload,context) -> {
            var client=context.client();var sample=Wire.read(payload,SeismographBlock.Snapshot::read);
            if(sample!=null)client.execute(()->{
                if(client.gui.screen() instanceof SeismographScreen screen && screen.position().equals(sample.pos()))screen.receive(sample);
                else client.gui.setScreen(new SeismographScreen(sample));
            });
        });
        ClientPlayNetworking.registerGlobalReceiver(Wire.type(StationSession.OPEN), (payload,context) -> {
            var client=context.client();if (payload.data().length==0) client.execute(() -> client.gui.setScreen(new StationScreen()));
        });
        ClientPlayNetworking.registerGlobalReceiver(Wire.type(StationSession.RESULT), (payload,context) -> {
            var client=context.client();ScanResult result = Wire.read(payload,ScanResult::read);
            if (result != null) client.execute(() -> {
                if (client.gui.screen() instanceof StationScreen screen) screen.receive(result);
            });
        });
        ClientPlayNetworking.registerGlobalReceiver(Wire.type(JournalItem.OPEN),(payload,context)->{
            List<Component> pages=Wire.read(payload,buffer->{
                List<Component> decoded=new ArrayList<>();
                try{
                    int count=buffer.readVarInt();
                    if(count<1||count>JournalItem.MAX_PAGES+1)return null;
                    for(int i=0;i<count;i++)decoded.add(net.minecraft.network.chat.ComponentSerialization.TRUSTED_CONTEXT_FREE_STREAM_CODEC.decode(buffer));
                    return buffer.isReadable()?null:decoded;
                }catch(RuntimeException malformed){return null;}
            });
            if(pages!=null)context.client().execute(()->context.client().gui.setScreen(new ResearchScreen(pages)));
        });
        ClientPlayNetworking.registerGlobalReceiver(Wire.type(JournalSession.OPEN),(payload,context)->{
            var view=Wire.read(payload,JournalSession::read);
            if(view!=null)context.client().execute(()->{
                var client=context.client();
                if(client.gui.screen() instanceof ResearchScreen screen && screen.matches(view.nonce()))screen.receive(view);
                else if(view.status()==0)client.gui.setScreen(new ResearchScreen(view));
            });
        });
    }
}
