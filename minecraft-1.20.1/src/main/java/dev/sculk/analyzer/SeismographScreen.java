package dev.sculk.analyzer;

import java.util.Locale;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;

final class SeismographScreen extends Screen {
    private SeismographBlock.Snapshot sample;
    private int x,y,w,h;
    SeismographScreen(SeismographBlock.Snapshot sample) {
        super(Text.translatable("block.sculk_analyzer.seismograph"));this.sample=sample;
    }
    BlockPos position(){return sample.pos();}
    void receive(SeismographBlock.Snapshot value){sample=value;}
    static Text label(String key,Object... values){return Text.translatable("seismograph.sculk_analyzer."+key,values);}
    @Override protected void init(){
        w=Math.min(width-12,252);h=Math.min(height-8,174);x=(width-w)/2;y=(height-h)/2;
        addDrawableChild(ButtonWidget.builder(label("refresh"),b->{
            var data=PacketByteBufs.create();data.writeBlockPos(sample.pos());
            ClientPlayNetworking.send(SeismographBlock.REFRESH,data);
        }).dimensions(x+8,y+h-26,(w-20)/2,20).build());
        addDrawableChild(ButtonWidget.builder(Text.translatable("gui.done"),b->close())
                .dimensions(x+w-8-(w-20)/2,y+h-26,(w-20)/2,20).build());
    }
    @Override public boolean shouldPause(){return false;}
    @Override public void render(DrawContext c,int mouseX,int mouseY,float delta){
        renderBackground(c);
        c.fill(x,y,x+w,y+h,0xff555555);c.fill(x+1,y+1,x+w-1,y+h-1,0xffffffff);
        c.fill(x+3,y+3,x+w-3,y+h-3,0xffc6c6c6);
        c.drawText(textRenderer,title,x+8,y+7,0x303030,false);
        var range=label("range");
        if(w>textRenderer.getWidth(title)+textRenderer.getWidth(range)+24)c.drawText(textRenderer,range,x+w-8-textRenderer.getWidth(range),y+7,0x505050,false);
        int gx=x+8,gy=y+22,gw=w-16,gh=Math.max(22,h-115);
        c.fill(gx,gy,gx+gw,gy+gh,0xff151f1a);
        for(int i=1;i<4;i++){int line=gy+i*gh/4;c.fill(gx+1,line,gx+gw-1,line+1,0xff294536);}
        for(int i=1;i<8;i++){int line=gx+i*gw/8;c.fill(line,gy+1,line+1,gy+gh-1,0xff294536);}
        int[] values=sample.history();int prevY=gy+gh-3,prevX=gx+2;
        for(int i=0;i<values.length;i++){
            int nextX=gx+2+i*(gw-5)/(values.length-1);
            int nextY=gy+gh-3-values[i]*(gh-5)/15;
            c.drawHorizontalLine(prevX,nextX,prevY,0xff449d74);
            c.drawVerticalLine(nextX,Math.min(nextY,prevY),Math.max(nextY,prevY),0xff82e4aa);
            c.fill(nextX,nextY,nextX+1,nextY+1,0xffc2ffb5);
            prevX=nextX;prevY=nextY;
        }
        int ty=gy+gh+5;
        c.drawText(textRenderer,label("history"),gx,ty,0x404040,false);ty+=12;
        c.drawText(textRenderer,label("count",sample.count()),gx,ty,0x303030,false);ty+=11;
        if(sample.count()==0)c.drawText(textRenderer,label("waiting"),gx,ty,0x303030,false);
        else {
            String id=sample.event().contains(":")?sample.event().substring(sample.event().indexOf(':')+1):sample.event();
            Text event=Text.translatableWithFallback("seismograph.sculk_analyzer.event."+id,id.replace('_',' '));
            c.drawText(textRenderer,label("last",event),gx,ty,0x303030,false);ty+=11;
            c.drawText(textRenderer,label("distance",String.format(Locale.ROOT,"%.1f",sample.distance())),gx,ty,0x303030,false);ty+=11;
            c.drawText(textRenderer,label("strength",values[values.length-1]),gx,ty,0x303030,false);
        }
        super.render(c,mouseX,mouseY,delta);
    }
}
