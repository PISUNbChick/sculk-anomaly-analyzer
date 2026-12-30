package dev.sculk.analyzer;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.text.Text;

final class ChamberScreen extends HandledScreen<ChamberHandler> {
    ChamberScreen(ChamberHandler handler,PlayerInventory inventory,Text title){
        super(handler,inventory,title);
        backgroundWidth=232;backgroundHeight=194;playerInventoryTitleX=35;playerInventoryTitleY=101;
    }
    // Each diagram is an 11 x 11 field within the eyepiece. Keep the 1-slot layout unchanged.
    private static final String[][] SLIDES = {
        { "...........", "...oo...o..", "..o*o..oo..", "...o...*o..", ".o...o.....",
          ".oo..oo..o.", "....o*o.oo.", "..o..o...*.", "..*o...o...", "...o..oo...", "..........." },
        { "....o......", "..o.o...o..", "...oo..o...", "....*oo..o.", ".....o..o..",
          ".oo..*oo...", "...oo*.....", "..o.o.oo...", ".o..o..*o..", "....o....o.", "...o......." },
        { "...........", "..*.....*..", ".o.......o.", ".o.......o.", "..ooo.ooo..",
          "....o*o....", "..ooo.ooo..", ".o.......o.", ".o.......o.", "..*.....*..", "..........." },
        { "....ppp....", "..pp...pp..", ".p..o.o..p.", ".p.o...o.p.", "p...ooo...p",
          "p....*....p", "p...ooo...p", ".p.o...o.p.", ".p..o.o..p.", "..pp...pp..", "....ppp...." },
        { "....***....", "..**.o.**..", ".*o..o..o*.", ".*.o.o.o.*.", "*...ooo...*",
          "*oooo*oooo*", "*...ooo...*", ".*.o.o.o.*.", ".*o..o..o*.", "..**.o.**..", "....***...." },
        { "...........", "..***.***..", ".*o.....o*.", ".*.......*.", ".*...o...*.",
          "....o*o....", ".*...o...*.", ".*.......*.", ".*o.....o*.", "..***.***..", "..........." }
    };
    private static void drawLens(DrawContext g, int type) {
        for (int dy=-6;dy<=6;dy++) for (int dx=-6;dx<=6;dx++) {
            int radius=dx*dx+dy*dy;
            if (radius>40) continue;
            int color=radius>30 ? (dy<0 ? 0xff555555 : 0xffffffff) : switch(SLIDES[type][dy+5].charAt(dx+5)) {
                case 'o' -> 0xff319e99;
                case '*' -> 0xffcef7d0;
                case 'p' -> 0xffba98ed;
                default -> 0xff0a2432;
            };
            int left=29+2*dx, top=76+2*dy;
            g.fill(left,top,left+2,top+2,color);
        }
    }

    private void slot(DrawContext g,int px,int py){
        g.fill(x+px-1,y+py-1,x+px+17,y+py+17,0xff555555);
        g.fill(x+px,y+py,x+px+17,y+py+17,0xffffffff);
        g.fill(x+px,y+py,x+px+16,y+py+16,0xff8b8b8b);
    }
    @Override protected void drawBackground(DrawContext g,float delta,int mx,int my){
        g.fill(x,y,x+backgroundWidth,y+backgroundHeight,0xff373737);
        g.fill(x+1,y+1,x+backgroundWidth-2,y+backgroundHeight-2,0xffffffff);
        g.fill(x+3,y+3,x+backgroundWidth-3,y+backgroundHeight-3,0xffc6c6c6);
        g.fill(x+9,y+22,x+backgroundWidth-9,y+96,0xff555555);
        g.fill(x+10,y+23,x+backgroundWidth-10,y+95,0xffececec);
        slot(g,22,44);
        for(int row=0;row<3;row++)for(int col=0;col<9;col++)slot(g,35+col*18,112+row*18);
        for(int col=0;col<9;col++)slot(g,35+col*18,170);
    }
    @Override protected void drawForeground(DrawContext g,int mx,int my){
        super.drawForeground(g,mx,my);
        g.drawText(textRenderer,Text.translatable("chamber.sculk_analyzer.sample"),13,29,0x303030,false);
        int type=ContainmentChamber.type(handler.specimen());
        if (handler.microscope && type >= 0) drawLens(g,type);
        Text name=type<0?Text.translatable("chamber.sculk_analyzer.empty"):(handler.microscope
                ? Text.translatable("microscope.sculk_analyzer.name."+type) : AnalyzerBlock.typeName(type));
        g.drawText(textRenderer,name,56,29,0x303030,false);
        Text detail=handler.microscope ? Microscope.detail(type) : Text.translatable(type<0?"chamber.sculk_analyzer.help":"chamber.sculk_analyzer.type."+type);
        int row=43;
        for(var line:textRenderer.wrapLines(detail,161)){
            if(row>84)break;g.drawText(textRenderer,line,56,row,0x303030,false);row+=11;
        }
    }
    @Override public void render(DrawContext g,int mx,int my,float delta){
        renderBackground(g);super.render(g,mx,my,delta);drawMouseoverTooltip(g,mx,my);
    }
}
