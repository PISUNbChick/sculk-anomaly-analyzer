package dev.sculk.analyzer;

import java.util.Locale;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;

final class SeismographScreen extends Screen {
    private SeismographBlock.Snapshot sample;
    private int x,y,w,h;
    SeismographScreen(SeismographBlock.Snapshot sample) {
        super(Component.translatable("block.sculk_analyzer.seismograph"));this.sample=sample;
    }
    BlockPos position(){return sample.pos();}
    void receive(SeismographBlock.Snapshot value){sample=value;}
    static Component label(String key,Object... values){return Component.translatable("seismograph.sculk_analyzer."+key,values);}
    @Override protected void init(){
        w=Math.min(width-12,252);h=Math.min(height-8,174);x=(width-w)/2;y=(height-h)/2;
        addRenderableWidget(Button.builder(label("refresh"),b->{
            var data=Wire.buffer();data.writeBlockPos(sample.pos());
            ClientPlayNetworking.send(Wire.pack(SeismographBlock.REFRESH,data));
        }).bounds(x+8,y+h-26,(w-20)/2,20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.done"),b->onClose())
                .bounds(x+w-8-(w-20)/2,y+h-26,(w-20)/2,20).build());
    }
    @Override public boolean isPauseScreen(){return false;}
    @Override public boolean isInGameUi(){return true;}
    @Override public void extractRenderState(GuiGraphicsExtractor c,int mouseX,int mouseY,float delta){
        c.fill(x,y,x+w,y+h,0xff555555);c.fill(x+1,y+1,x+w-1,y+h-1,0xffffffff);
        c.fill(x+3,y+3,x+w-3,y+h-3,0xffc6c6c6);
        c.text(font,title,x+8,y+7,0xff303030,false);
        var range=label("range");
        if(w>font.width(title)+font.width(range)+24)c.text(font,range,x+w-8-font.width(range),y+7,0xff505050,false);
        int gx=x+8,gy=y+22,gw=w-16,gh=Math.max(22,h-115);
        c.fill(gx,gy,gx+gw,gy+gh,0xff151f1a);
        for(int i=1;i<4;i++){int line=gy+i*gh/4;c.fill(gx+1,line,gx+gw-1,line+1,0xff294536);}
        for(int i=1;i<8;i++){int line=gx+i*gw/8;c.fill(line,gy+1,line+1,gy+gh-1,0xff294536);}
        int[] values=sample.history();int prevY=gy+gh-3,prevX=gx+2;
        for(int i=0;i<values.length;i++){
            int nextX=gx+2+i*(gw-5)/(values.length-1);
            int nextY=gy+gh-3-values[i]*(gh-5)/15;
            c.horizontalLine(prevX,nextX,prevY,0xff449d74);
            c.verticalLine(nextX,Math.min(nextY,prevY),Math.max(nextY,prevY),0xff82e4aa);
            c.fill(nextX,nextY,nextX+1,nextY+1,0xffc2ffb5);
            prevX=nextX;prevY=nextY;
        }
        int ty=gy+gh+5;
        c.text(font,label("history"),gx,ty,0xff404040,false);ty+=12;
        c.text(font,label("count",sample.count()),gx,ty,0xff303030,false);ty+=11;
        if(sample.count()==0)c.text(font,label("waiting"),gx,ty,0xff303030,false);
        else {
            String id=sample.event().contains(":")?sample.event().substring(sample.event().indexOf(':')+1):sample.event();
            Component event=Component.translatableWithFallback("seismograph.sculk_analyzer.event."+id,id.replace('_',' '));
            c.text(font,label("last",event),gx,ty,0xff303030,false);ty+=11;
            c.text(font,label("distance",String.format(Locale.ROOT,"%.1f",sample.distance())),gx,ty,0xff303030,false);ty+=11;
            c.text(font,label("strength",values[values.length-1]),gx,ty,0xff303030,false);
        }
        super.extractRenderState(c,mouseX,mouseY,delta);
    }
}
