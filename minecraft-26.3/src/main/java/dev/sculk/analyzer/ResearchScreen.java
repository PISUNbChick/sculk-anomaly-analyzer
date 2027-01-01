package dev.sculk.analyzer;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Native Minecraft widgets, a compact paper journal and a read-only network report. */
final class ResearchScreen extends Screen {
    private final long nonce;
    private List<Component> pages;
    private int flags,status,tab,page,scroll,pending;
    private int x,y,w,h,top,bottom;
    private final Button[] tabs=new Button[4];
    private Button prev,next,save,edit,delete;
    private EditBox input;
    private String previous;
    private int editing=-1,confirmDelete=-1;
    private List<Integer> indexes=List.of();
    ResearchScreen(JournalSession.View view) {
        super(label("title"));nonce=view.nonce();pages=view.pages();flags=view.flags();status=view.status();
    }
    ResearchScreen(List<Component> reports) {super(label("monitor"));nonce=0;pages=List.copyOf(reports);tab=2;}
    static Component label(String key,Object... args){return Component.translatable("research.sculk_analyzer."+key,args);}
    boolean matches(long value){return nonce!=0&&value==nonce;}
    void receive(JournalSession.View view){
        pages=view.pages();flags=view.flags();status=view.status();pending=0;
        if(status==1){editing=-1;previous=null;confirmDelete=-1;input.setValue("");page=0;scroll=0;}
        refresh();
    }
    private Button button(Component name,int xx,int yy,int ww,Runnable onClick){
        return addRenderableWidget(Button.builder(name,b->onClick.run()).bounds(xx,yy,ww,20).build());
    }
    @Override protected void init(){
        w=Math.min(width-12,340);h=Math.min(height-8,238);x=(width-w)/2;y=(height-h)/2;
        top=y+(nonce==0?32:48);bottom=y+h-(nonce!=0&&tab==0?88:52);
        if(nonce!=0){
            int n=(w-16)/4;
            for(int i=0;i<4;i++){
                final int id=i;
                tabs[i]=button(label("tab."+i),x+8+n*i,y+23,i==3?w-16-n*3:n,()->select(id));
            }
        }
        prev=button(Component.literal("<"),x+8,y+h-49,32,()->turn(-1));
        next=button(Component.literal(">"),x+w-40,y+h-49,32,()->turn(1));
        String draft=input==null?"":input.getValue();
        input=addRenderableWidget(new EditBox(font,x+9,y+h-74,w-18,18,label("draft")));
        input.setMaxLength(JournalItem.MAX_NOTE);input.setHint(label("draft"));input.setValue(draft);
        int n=(w-16)/3;
        save=button(label("add"),x+8,y+h-25,n,()->submit());
        edit=button(label("edit"),x+8+n,y+h-25,n,()->beginEdit());
        delete=button(label("delete"),x+8+2*n,y+h-25,w-16-n*2,()->remove());
        refresh();
    }
    private void select(int id){if(pending>0||editing>=0)return;tab=id;page=0;scroll=0;confirmDelete=-1;setFocused(null);refresh();}
    private void turn(int by){if(pending>0||editing>=0)return;page+=by;scroll=0;confirmDelete=-1;refresh();}
    private int selected(){return indexes.isEmpty()?-1:indexes.get(page);}
    private void refresh(){
        var filtered=new ArrayList<Integer>();
        for(int i=0;i<pages.size();i++)if(nonce==0||ResearchProgress.category(JournalItem.pageKey(pages.get(i)))==tab)filtered.add(i);
        indexes=filtered;
        int count=tab==3?ResearchProgress.REQUIREMENTS.length:indexes.size();
        page=Math.max(0,Math.min(page,count-1));
        boolean notes=nonce!=0&&tab==0;
        bottom=y+h-(notes?88:52);
        // Keep navigation and input in separate rows when the notebook is open.
        prev.setY(notes?y+h-98:y+h-49);next.setY(notes?y+h-98:y+h-49);
        if(notes)bottom=y+h-102;
        prev.active=pending==0&&editing<0&&page>0;
        next.active=pending==0&&editing<0&&page+1<count;
        for(int i=0;i<4;i++)if(tabs[i]!=null)tabs[i].active=i!=tab&&pending==0&&editing<0;
        input.visible=save.visible=edit.visible=delete.visible=notes;
        input.setEditable(notes&&pending==0);
        save.active=notes&&pending==0&&!input.getValue().isBlank();
        save.setMessage(label(editing<0?"add":"save"));
        edit.active=notes&&pending==0&&(editing>=0||selected()>=0);
        edit.setMessage(label(editing<0?"edit":"cancel"));
        delete.active=notes&&pending==0&&editing<0&&selected()>=0;
        delete.setMessage(label(confirmDelete==selected()&&selected()>=0?"confirm_delete":"delete"));
    }
    private void beginEdit(){
        confirmDelete=-1;
        if(editing>=0){editing=-1;previous=null;input.setValue("");refresh();return;}
        int i=selected();if(i<0)return;
        String old=JournalItem.noteText(pages.get(i));if(old==null)return;
        editing=i;previous=old;input.setValue(old);setFocused(input);refresh();
    }
    private void submit(){if(pending>0)return;send(editing<0?0:1,editing,previous,input.getValue());}
    private void remove(){
        int i=selected();if(i<0)return;
        if(confirmDelete!=i){confirmDelete=i;refresh();return;}
        send(2,i,JournalItem.noteText(pages.get(i)),"");
    }
    private void send(int action,int index,String old,String value){
        if(nonce==0||!(minecraft.getConnection()!=null))return;
        var out=Wire.buffer();out.writeLong(nonce);out.writeByte(action);
        if(action==1||action==2){out.writeVarInt(index);out.writeUtf(old);}
        if(action==0||action==1)out.writeUtf(value);
        ClientPlayNetworking.send(Wire.pack(JournalSession.ACTION,out));
        if(action!=3){pending=100;status=0;refresh();}
    }
    @Override public void removed(){if(nonce!=0)send(3,-1,null,"");}
    @Override public boolean isPauseScreen(){return false;}
    @Override public boolean isInGameUi(){return true;}
    @Override public void tick(){if(pending>0&&--pending==0)status=2;refresh();}
    @Override public boolean mouseScrolled(double mx,double my,double horizontal,double amount){
        if(mx>=x+8&&mx<x+w-8&&my>=top&&my<bottom){scroll=Math.max(0,scroll-(int)Math.signum(amount));return true;}
        return super.mouseScrolled(mx,my,horizontal,amount);
    }
    private void text(GuiGraphicsExtractor g,Component content,int x,int y,int color){g.text(font,content,x,y,color,false);}
    private void centered(GuiGraphicsExtractor g,Component content,int yy,int color){text(g,content,x+(w-font.width(content))/2,yy,color);}
    private Component content(){
        if(tab==3){
            if(!ResearchProgress.unlocked(flags,page))return label("locked."+page);
            return label("chapter."+page);
        }
        int selected=selected();
        return selected<0?label("empty."+tab):pages.get(selected);
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float dt){
        g.fill(x,y,x+w,y+h,0xff42342a);
        g.fill(x+1,y+1,x+w-1,y+h-1,0xffeee0c2);
        g.fill(x+3,y+3,x+w-3,y+h-3,0xffc6c6c6);
        centered(g,title,y+8,0xff303030);
        if(nonce==0)centered(g,label("report_hint"),y+20,0xff505050);
        g.fill(x+8,top,x+w-8,bottom,0xff785c41);
        g.fill(x+10,top+2,x+w-10,bottom-2,0xffebdcb6);
        int yy=top+6;
        var lines=font.split(content(),Math.max(20,w-32));
        int visible=Math.max(1,(bottom-yy)/10);
        scroll=Math.min(scroll,Math.max(0,lines.size()-visible));
        for(var row:lines.subList(scroll,lines.size())){if(yy+9>bottom)break;g.text(font,row,x+16,yy,0xff3d3026,false);yy+=10;}
        if(lines.size()>visible)g.fill(x+w-13,top+3+(bottom-top-10)*scroll/Math.max(1,lines.size()-visible),x+w-11,top+9+(bottom-top-10)*scroll/Math.max(1,lines.size()-visible),0xff8c704e);
        int count=tab==3?ResearchProgress.REQUIREMENTS.length:indexes.size();
        centered(g,Component.literal((count==0?0:page+1)+" / "+count),prev.getY()+6,0xff303030);
        if(nonce!=0&&tab==3)centered(g,label("progress",Integer.bitCount(flags),5),y+h-22,0xff405d56);
        else if(nonce!=0&&tab==0){
            Component info=pending>0?label("saving"):status==1?label("saved"):status==2?label("changed"):label("chars",input.getValue().length(),JournalItem.MAX_NOTE);
            centered(g,info,y+h-53,0xff303030);
        }
        else if(nonce!=0)centered(g,label(tab==1?"sample_hint":"observation_hint"),y+h-22,0xff505050);
        super.extractRenderState(g,mx,my,dt);
    }
}
