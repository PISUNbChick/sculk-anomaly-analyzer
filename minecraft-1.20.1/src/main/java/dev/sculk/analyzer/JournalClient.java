package dev.sculk.analyzer;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.gui.screen.ingame.BookScreen;
import net.minecraft.text.ClickEvent;
import net.minecraft.text.Style;
import net.minecraft.text.Text;

public final class JournalClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        net.minecraft.client.gui.screen.ingame.HandledScreens.register(ContainmentChamber.SCREEN,ChamberScreen::new);
        net.minecraft.client.gui.screen.ingame.HandledScreens.register(Microscope.SCREEN,ChamberScreen::new);
        net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry.register(ContainmentChamber.TYPE,ChamberRenderer::new);
        net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap.INSTANCE.putBlock(ContainmentChamber.BLOCK,net.minecraft.client.render.RenderLayer.getCutout());
        net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap.INSTANCE.putBlock(ContainmentChamber.TOP,net.minecraft.client.render.RenderLayer.getCutout());
        net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback.EVENT.register((stack,context,lines)->{
            if(net.minecraft.registry.Registries.ITEM.getId(stack.getItem()).getNamespace().equals("sculk_analyzer")){
                lines.add(Text.translatable(stack.getTranslationKey()+".desc").formatted(net.minecraft.util.Formatting.GRAY));
                if(stack.getItem() instanceof FieldScanner)lines.add(Text.translatable(FieldScanner.active(stack)?"scanner.sculk_analyzer.on":"scanner.sculk_analyzer.off").formatted(net.minecraft.util.Formatting.DARK_AQUA));
            }
        });
        ClientPlayNetworking.registerGlobalReceiver(SeismographBlock.READING, (client, handler, buffer, sender) -> {
            var sample=SeismographBlock.Snapshot.read(buffer);
            if(sample!=null)client.execute(()->{
                if(client.currentScreen instanceof SeismographScreen screen && screen.position().equals(sample.pos()))screen.receive(sample);
                else client.setScreen(new SeismographScreen(sample));
            });
        });
        ClientPlayNetworking.registerGlobalReceiver(StationSession.OPEN, (client, handler, buffer, sender) -> {
            if (!buffer.isReadable()) client.execute(() -> client.setScreen(new StationScreen()));
        });
        ClientPlayNetworking.registerGlobalReceiver(StationSession.RESULT, (client, handler, buffer, sender) -> {
            ScanResult result = ScanResult.read(buffer);
            if (result != null) client.execute(() -> {
                if (client.currentScreen instanceof StationScreen screen) screen.receive(result);
            });
        });
        ClientPlayNetworking.registerGlobalReceiver(JournalItem.OPEN, (client, handler, buffer, sender) -> {
            if (buffer.readableBytes() < 1 || buffer.readableBytes() > JournalItem.MAX_BOOK_BYTES) return;
            List<Text> pages = new ArrayList<>();
            try {
                int count = buffer.readVarInt();
                if (count < 1 || count > JournalItem.MAX_PAGES + 1) return;
                for (int i = 0; i < count; i++) pages.add(buffer.readText());
                if (buffer.isReadable()) return;
            } catch (RuntimeException malformed) {
                return;
            }
            client.execute(() -> client.setScreen(new ResearchScreen(pages)));
        });
        ClientPlayNetworking.registerGlobalReceiver(JournalSession.OPEN,(client,handler,buffer,sender)->{
            var view=JournalSession.read(buffer);
            if(view!=null)client.execute(()->{
                if(client.currentScreen instanceof ResearchScreen screen && screen.matches(view.nonce()))screen.receive(view);
                else if(view.status()==0)client.setScreen(new ResearchScreen(view));
            });
        });
    }
}
