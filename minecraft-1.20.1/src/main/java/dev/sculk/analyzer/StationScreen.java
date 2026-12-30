package dev.sculk.analyzer;

import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;

final class StationScreen extends Screen {
    private static final int[] COLORS = {
            0xff115569, 0xff1aada0, 0xffd48e15, 0xff8a4cbb, 0xff508b26, 0xffc93c39
    };
    private static final int INK = 0x303030;
    private final ButtonWidget[] tabs = new ButtonWidget[3];
    private ScanResult result;
    private int tab, radius = 5, layer;
    private ButtonWidget scan, range, lower, upper, center;

    void receive(ScanResult sample) {
        if (sample.radius != radius) return;
        result = sample;
        layer = 0;
        scroll = 0;
        refresh();
    }

    private void tab(int value) {
        tab = value;
        scroll = 0;
        setFocused(null);
        refresh();
    }

    private void moveLayer(int value) {
        layer = Math.max(-radius, Math.min(radius, value));
        refresh();
    }

    private int scroll;
    private int x, y, w, h, page;
    private TextFieldWidget input;
    private ButtonWidget add, edit, prev, next;
    private List<Text> pages = List.of();
    private String editing;
    private ItemStack last = ItemStack.EMPTY;
    private boolean hasJournal;
    StationScreen() { super(label("title")); }
    static Text label(String key) { return Text.translatable("pc.sculk_analyzer." + key); }

    @Override protected void init() {
        w = Math.min(width - 12, 306); h = Math.min(height - 8, 230);
        x = (width-w)/2; y = (height-h)/2;
        int half = (w-20)/2;
        int third=(w-16)/3;
        tabs[0] = button(label("analysis"),x+8,y+20,third,()->tab(0));
        tabs[1] = button(label("radar"),x+8+third,y+20,third,()->tab(1));
        tabs[2] = button(label("journal"),x+8+2*third,y+20,w-16-2*third,()->tab(2));
        scan=button(label("scan"),x+8,y+h-28,half,()->send(radius==5?0:4));
        range = button(Text.empty(), x+w-8-half, y+h-28, half, () -> {
            radius = radius == 5 ? 10 : 5;
            result = null;
            moveLayer(0);
        });
        lower = button(Text.literal("-"), x+8, y+h-52, 28, () -> moveLayer(layer-1));
        upper = button(Text.literal("+"), x+w-36, y+h-52, 28, () -> moveLayer(layer+1));
        center = button(Text.empty(), x+39, y+h-52, w-78, () -> moveLayer(0));
        prev = button(Text.literal("<"), x+8, y+h-84, 30, () -> turn(-1));
        next = button(Text.literal(">"), x+w-38, y+h-84, 30, () -> turn(1));
        String draft = input == null ? "" : input.getText();
        input = addDrawableChild(new TextFieldWidget(textRenderer,x+9,y+h-60,w-18,17,label("note")));
        input.setMaxLength(JournalItem.MAX_NOTE);
        input.setText(draft);
        input.setPlaceholder(label("note"));
        add = button(label("add"),x+8,y+h-35,half,() -> send(1));
        edit = button(label("edit"),x+w-8-half,y+h-35,half,() -> {
            if (editing != null) send(2);
            else { editing = JournalItem.noteText(pages.get(page)); input.setText(editing); setFocused(input); }
        });
        refresh();
    }

    private ButtonWidget button(Text label,int x,int y,int width,Runnable action) {
        return addDrawableChild(ButtonWidget.builder(label,b -> action.run()).dimensions(x,y,width,20).build());
    }
    private void turn(int delta) { page += delta; scroll=0; editing=null; input.setText(""); refresh(); }
    private void refresh() {
        ItemStack held = client.player.getOffHandStack();
        hasJournal = held.isOf(AnalyzerMod.JOURNAL);
        if (!ItemStack.areEqual(held,last)) {
            pages = hasJournal ? JournalItem.pages(held) : List.of();
            last = held.copy();
            editing=null;
        }
        page=Math.max(0,Math.min(page,pages.size()-1));
        boolean journal=tab==2;
        prev.visible=next.visible=input.visible=add.visible=edit.visible=journal;
        scan.visible=range.visible=!journal;
        for (int i = 0; i < tabs.length; i++) tabs[i].active = i != tab;
        center.visible = lower.visible = upper.visible = tab == 1;
        lower.active = result != null && layer > -radius;
        upper.active = result != null && layer < radius;
        center.active = result != null && layer != 0;
        center.setMessage(result == null ? label("layer_empty") :
                Text.translatable("pc.sculk_analyzer.layer", ScanResult.signed(layer), result.station.getY()+layer));
        if (!journal) input.setFocused(false);
        range.setMessage(Text.translatable("pc.sculk_analyzer.radius",radius));
        prev.active=page>0; next.active=page+1<pages.size();
        input.setEditable(hasJournal);
        add.active=hasJournal && editing==null && !input.getText().isBlank();
        edit.active=hasJournal && page<pages.size() && JournalItem.noteText(pages.get(page))!=null
                && (editing==null || !input.getText().isBlank());
        edit.setMessage(label(editing==null?"edit":"save"));
    }
    private void send(int action) {
        var buffer=PacketByteBufs.create();
        buffer.writeByte(action);
        if(action==2){buffer.writeVarInt(page);buffer.writeString(editing);}
        if(action==1 || action==2) buffer.writeString(input.getText());
        ClientPlayNetworking.send(StationSession.ACTION,buffer);
        if(action==1 || action==2){editing=null;input.setText("");page=0;}
    }
    @Override public void removed() { if(client.getNetworkHandler()!=null) send(3); }
    @Override public boolean shouldPause(){return false;}
    @Override public void tick(){input.tick();refresh();}
    @Override public boolean mouseScrolled(double mx, double my, double amount) {
        if (mx >= x+8 && mx < x+w-8 && my >= y+44 && my < y+h-(tab == 2 ? 88 : 32)) {
            if (tab == 1 && result != null) moveLayer(layer + (int)Math.signum(amount));
            else scroll = Math.max(0, scroll - (int)Math.signum(amount));
            return true;
        }
        return super.mouseScrolled(mx, my, amount);
    }

    private void line(DrawContext g, Text text, int left, int top) {
        g.drawText(textRenderer, text, left, top, INK, false);
    }

    private void analysis(DrawContext g, int top, int bottom) {
        int left = x + 15;
        line(g, result.summary(), left, top+6);
        line(g, Text.translatable("pc.sculk_analyzer.total", result.total(), radius), left, top+18);
        g.fill(left, top+30, x+w-15, top+31, 0xffa0a0a0);
        for (int i = 0; i < ScanResult.TYPES; i++) {
            int row = top+35+i*12;
            g.fill(left, row, left+8, row+8, COLORS[i]);
            line(g, AnalyzerBlock.typeName(i), left+13, row);
            Text count = Text.literal("× " + result.count(i));
            line(g, count, x+w-16-textRenderer.getWidth(count), row);
        }
        g.fill(left, top+107, x+w-15, top+108, 0xffa0a0a0);
        line(g, result.distance(), left, top+112);
        var hit = result.nearest();
        if (hit != null) {
            var direction = Text.empty();
            if (hit.dz() != 0) direction.append(label(hit.dz() < 0 ? "north" : "south"));
            if (hit.dz() != 0 && hit.dx() != 0) direction.append("-");
            if (hit.dx() != 0) direction.append(label(hit.dx() < 0 ? "west" : "east"));
            if ((hit.dx() != 0 || hit.dz() != 0) && hit.dy() != 0) direction.append(", ");
            if (hit.dy() != 0) direction.append(label(hit.dy() < 0 ? "down" : "up"));
            Text target = Text.empty().append(AnalyzerBlock.typeName(hit.type())).append(" · ").append(direction);
            if (textRenderer.getWidth(target) > w-30)
                target = Text.empty().append(label("type."+hit.type())).append(" · ").append(direction);
            line(g, target, left, top+124);
        }
        var location = result.station.toShortString() + " | " + client.player.getWorld().getRegistryKey().getValue();
        line(g, Text.literal(textRenderer.trimToWidth(location, w-30)), left, bottom-13);
    }

    private Text radar(DrawContext g, int top, int bottom, int mx, int my) {
        int span = 2*radius+1;
        int cell = Math.max(2, Math.min((bottom-top-6)/span, (w-172)/span));
        int size = cell*span;
        int gx = x+12+(124-size)/2, gy = top+(bottom-top-size)/2;
        int slice = 0;
        Text tooltip = null;
        g.fill(gx-1, gy-1, gx+size, gy+size, 0xff686868);
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                int px = gx+(dx+radius)*cell, py = gy+(dz+radius)*cell;
                boolean inside = dx*dx + dz*dz + layer*layer <= radius*radius;
                int color = !inside ? 0xff898989 : dx == 0 || dz == 0 ? 0xffd5d5d5 : 0xffb7b7b7;
                g.fill(px, py, px+cell-1, py+cell-1, color);
            }
        }
        // Paint the station only on its own level. Hits directly above and below stay visible.
        int cx = gx+radius*cell, cy = gy+radius*cell;
        if (layer == 0) g.fill(cx, cy, cx+cell-1, cy+cell-1, 0xffffffff);
        for (var hit : result.hits()) {
            if (hit.dy() != layer) continue;
            slice++;
            int px = gx+(hit.dx()+radius)*cell, py = gy+(hit.dz()+radius)*cell;
            g.fill(px, py, px+cell-1, py+cell-1, COLORS[hit.type()]);
            if (mx >= px && mx < px+cell && my >= py && my < py+cell) {
                tooltip = Text.empty().append(AnalyzerBlock.typeName(hit.type())).append("  ")
                        .append(result.station.add(hit.dx(), layer, hit.dz()).toShortString());
            }
        }
        int lx = x+144;
        line(g, label("orientation"), lx, top+6);
        for (int i = 0; i < ScanResult.TYPES; i++) {
            int ly = top+22+i*13;
            g.fill(lx, ly, lx+8, ly+8, COLORS[i]);
            line(g, label("type."+i), lx+12, ly);
            if (mx >= lx && mx < x+w-10 && my >= ly && my < ly+11) tooltip = AnalyzerBlock.typeName(i);
        }
        g.fill(lx-1, top+100, lx+9, top+110, 0xff686868);
        g.fill(lx, top+101, lx+8, top+109, 0xffffffff);
        line(g, label("station"), lx+12, top+101);
        line(g, Text.translatable("pc.sculk_analyzer.slice", slice, result.total()), lx, top+115);
        return tooltip;
    }

    @Override public void render(DrawContext g, int mx, int my, float dt) {
        renderBackground(g);
        g.fill(x, y, x+w, y+h, 0xff373737);
        g.fill(x+1, y+1, x+w-2, y+h-2, 0xffffffff);
        g.fill(x+3, y+3, x+w-3, y+h-3, 0xffc6c6c6);
        line(g, title, x+(w-textRenderer.getWidth(title))/2, y+7);
        int top = y+44, bottom = y+h-(tab == 2 ? 88 : tab == 1 ? 56 : 32);
        g.fill(x+8, top, x+w-8, bottom, 0xffffffff);
        g.fill(x+8, top, x+w-9, bottom-1, 0xff555555);
        g.fill(x+9, top+1, x+w-9, bottom-1, 0xffececec);
        Text tooltip = null;
        if (tab != 2 && result == null) {
            line(g, label("waiting"), x+15, top+8);
        } else if (tab == 0) {
            analysis(g, top, bottom);
        } else if (tab == 1) {
            tooltip = radar(g, top, bottom, mx, my);
        } else {
            Text content = !hasJournal ? label("hold") : pages.isEmpty() ? label("empty") : pages.get(page);
            int row = top+5;
            var lines = textRenderer.wrapLines(content, w-28);
            scroll = Math.min(scroll, Math.max(0, lines.size()-Math.max(1, (bottom-row)/10)));
            for (var line : lines.subList(scroll, lines.size())) {
                if (row+9 > bottom) break;
                g.drawText(textRenderer, line, x+14, row, INK, false);
                row += 10;
            }
            g.drawCenteredTextWithShadow(textRenderer, Text.literal((pages.isEmpty()?0:page+1)+" / "+pages.size()),
                    width/2, y+h-78, 0xffffff);
        }
        super.render(g, mx, my, dt);
        if (tooltip != null) g.drawTooltip(textRenderer, tooltip, mx, my);
    }
}
