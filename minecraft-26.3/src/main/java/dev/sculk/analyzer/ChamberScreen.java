package dev.sculk.analyzer;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Inventory;

final class ChamberScreen extends AbstractContainerScreen<ChamberHandler> {
    ChamberScreen(ChamberHandler handler,Inventory inventory,Component title){
        super(handler,inventory,title,232,194);inventoryLabelX=35;inventoryLabelY=101;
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
    private static void drawLens(GuiGraphicsExtractor g, int type) {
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

    private void slot(GuiGraphicsExtractor g,int px,int py){
        g.fill(leftPos+px-1,topPos+py-1,leftPos+px+17,topPos+py+17,0xff555555);
        g.fill(leftPos+px,topPos+py,leftPos+px+17,topPos+py+17,0xffffffff);
        g.fill(leftPos+px,topPos+py,leftPos+px+16,topPos+py+16,0xff8b8b8b);
    }
    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float delta){
        super.extractBackground(g,mx,my,delta);
        g.fill(leftPos,topPos,leftPos+imageWidth,topPos+imageHeight,0xff373737);
        g.fill(leftPos+1,topPos+1,leftPos+imageWidth-2,topPos+imageHeight-2,0xffffffff);
        g.fill(leftPos+3,topPos+3,leftPos+imageWidth-3,topPos+imageHeight-3,0xffc6c6c6);
        g.fill(leftPos+9,topPos+22,leftPos+imageWidth-9,topPos+96,0xff555555);
        g.fill(leftPos+10,topPos+23,leftPos+imageWidth-10,topPos+95,0xffececec);
        slot(g,22,44);
        for(int row=0;row<3;row++)for(int col=0;col<9;col++)slot(g,35+col*18,112+row*18);
        for(int col=0;col<9;col++)slot(g,35+col*18,170);
    }
    @Override protected void extractLabels(GuiGraphicsExtractor g,int mx,int my){
        super.extractLabels(g,mx,my);
        g.text(font,Component.translatable("chamber.sculk_analyzer.sample"),13,29,0xff303030,false);
        int type=ContainmentChamber.type(menu.specimen());
        if (menu.microscope && type >= 0) drawLens(g,type);
        Component name=type<0?Component.translatable("chamber.sculk_analyzer.empty"):(menu.microscope
                ? Component.translatable("microscope.sculk_analyzer.name."+type) : AnalyzerBlock.typeName(type));
        g.text(font,name,56,29,0xff303030,false);
        Component detail=menu.microscope ? Microscope.detail(type) : Component.translatable(type<0?"chamber.sculk_analyzer.help":"chamber.sculk_analyzer.type."+type);
        int row=43;
        for(var line:font.split(detail,161)){
            if(row>84)break;g.text(font,line,56,row,0xff303030,false);row+=11;
        }
    }

}
