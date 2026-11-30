package dev.lilac.fabric;

import dev.lilac.core.HudModule;
import dev.lilac.core.HudSettings;
import dev.lilac.ui.HudListLayout;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

final class HudBox {
    final int x, y, width, height, baseWidth, baseHeight;
    final boolean empty;
    private final MinecraftClient client;
    private final HudSettings settings;
    private final HudContent content;
    private final HudListLayout layout;
    private final float scale;
    private final float alpha;

    HudBox(MinecraftClient client, HudModule module, HudSettings settings) {
        this(client, displaySettings(client,module,settings), displayContent(client,module,settings,HudPreviewContent.editing(client.currentScreen)));
    }
    static HudBox editor(MinecraftClient client,HudModule module,HudSettings settings){
        return new HudBox(client,displaySettings(client,module,settings),displayContent(client,module,settings,true));
    }
    private static HudContent displayContent(MinecraftClient client,HudModule module,HudSettings settings,boolean editing){
        HudContent content=!module.rendersHud()?HudContent.text(""):RichHudValues.rich(module)?RichHudValues.content(module):HudContent.text(HudValues.value(module));
        if(editing && module==HudModule.ITEM_INFO && client.player!=null)
            content=ItemInfoHud.content(client.player.getMainHandStack(),client.player.getInventory().main,settings,ItemInfoHud.alert(client.player.getMainHandStack(),settings));
        return HudPreviewContent.resolve(module,settings,content,editing);
    }
    private static HudSettings displaySettings(MinecraftClient client,HudModule module,HudSettings s){
        if(module==HudModule.PING && s.option(dev.lilac.core.HudOption.PING_DYNAMIC))return s.styled(new dev.lilac.core.HudStyle(s.style.opacity,CanonicalHudValues.pingColor(client,s),s.style.backgroundColor,s.style.padding));
        if(module==HudModule.TPS && s.option(dev.lilac.core.HudOption.TPS_DYNAMIC))return s.styled(new dev.lilac.core.HudStyle(s.style.opacity,LilacCombatFeatures.tpsColor(),s.style.backgroundColor,s.style.padding));
        return s;
    }

    HudBox(MinecraftClient client, HudSettings settings, HudContent content) {
        this.client = client;
        this.settings = settings;
        this.content = content;
        alpha=content.opacity(net.minecraft.util.Util.getMeasuringTimeMs());
        int count = content.rows.size();
        int[] widths = new int[count], heights = new int[count];
        for (int i = 0; i < count; i++) {
            HudContent.Row row = content.rows.get(i);
            int textWidth = row.formatted()!=null?LilacFonts.renderer().getWidth(row.formatted()):row.lines().stream().mapToInt(LilacFonts.renderer()::getWidth).max().orElse(0);
            widths[i] = (row.icon() ? row.iconSize() : 0) + (row.icon() && !row.lines().isEmpty() ? 5 : 0) + textWidth;
            heights[i] = Math.max(row.iconSize(), Math.max(1, row.lines().size() * (LilacFonts.renderer().fontHeight + 2) - 2));
            if(row.decoration()!=null && row.icon() && row.decoration().iconPosition()!=1 && row.decoration().iconPosition()!=2){
                int position=row.decoration().iconPosition();widths[i]=Math.max(row.iconSize(),textWidth);
                if(position!=4)heights[i]=row.iconSize()+3+Math.max(1,row.lines().size()*(LilacFonts.renderer().fontHeight+2)-2);
            }
        }
        if (!content.cells.isEmpty()) {
            widths = new int[]{content.cells.stream().mapToInt(cell -> cell.x() + cell.width()).max().orElse(1)};
            heights = new int[]{content.cells.stream().mapToInt(cell -> cell.y() + cell.height()).max().orElse(1)};
        }
        if (!content.slots.isEmpty()) {
            int[] combinedW=new int[widths.length+1],combinedH=new int[heights.length+1];
            combinedW[0]=content.gridWidth;combinedH[0]=content.gridHeight;
            System.arraycopy(widths,0,combinedW,1,widths.length);System.arraycopy(heights,0,combinedH,1,heights.length);
            widths=combinedW;heights=combinedH;
        }
        if(content.compass!=null){widths=new int[]{content.compass.width()};heights=new int[]{22};}
        layout = new HudListLayout(widths, heights, settings.style.padding, content.horizontal, content.separate);
        // Minecraft treats text alpha below 4 as opaque; stop before that final threshold.
        empty = layout.empty || alpha<4/255f;
        baseWidth = Math.max(1, layout.width);
        baseHeight = Math.max(1, layout.height);
        int screenWidth = client.getWindow().getScaledWidth(), screenHeight = client.getWindow().getScaledHeight();
        scale = Math.min(settings.placement.percent / 100f, Math.min(screenWidth / (float)baseWidth, screenHeight / (float)baseHeight));
        width = empty ? 0 : (int)Math.ceil(baseWidth * scale);
        height = empty ? 0 : (int)Math.ceil(baseHeight * scale);
        x = settings.placement.x(screenWidth, width);
        y = settings.placement.y(screenHeight, height);
    }

    HudBox placed(HudSettings next) { return new HudBox(client, next, content); }
    void draw(DrawContext draw) { drawAt(draw, x, y, scale); }

    void drawAt(DrawContext draw, float x, float y, float scale) {
        if (empty) return;
        draw.getMatrices().push();
        draw.getMatrices().translate(x, y, 0);
        draw.getMatrices().scale(scale, scale, 1);
        int pad = settings.style.padding;
        if (!content.cells.isEmpty()) {
            for (HudContent.Cell cell : content.cells) {
                if(cell.id().equals("mouse_strokes")){MouseStrokes.draw(draw,settings,pad+cell.x(),pad+cell.y(),cell.width(),cell.height());continue;}
                float active = InputModules.keyStrength(cell.id());
                int color = net.minecraft.util.math.ColorHelper.Argb.lerp(active, settings.style.backgroundArgb(), 0xCC777777);
                if (settings.background || active > 0.01) {
                    if (!settings.background) color = ((int)(active * 180) << 24) | 0x777777;
                    hudSurface(draw, pad + cell.x(), pad + cell.y(), cell.width(), cell.height(), color);
                }
                String text = LilacFonts.renderer().trimToWidth(cell.label(), cell.width() - 2);
                draw.drawText(LilacFonts.renderer(), text, pad + cell.x() + (cell.width() - LilacFonts.renderer().getWidth(text)) / 2,
                        pad + cell.y() + (cell.height() - LilacFonts.renderer().fontHeight) / 2, settings.style.textArgb(), settings.shadow);
            }
            draw.getMatrices().pop();
            return;
        }
        if (settings.background && !content.separate) panel(draw, 0, 0, baseWidth, baseHeight);
        if(content.compass!=null){drawCompass(draw,pad);draw.getMatrices().pop();return;}
        if (!content.slots.isEmpty()) {
            for (HudContent.Slot slot : content.slots) {
                var stack = slot.item();
                int sx = pad + slot.x(), sy = pad + slot.y();
                if((slot.background()>>>24)>0)draw.fill(sx-2,sy-2,sx+slot.size()+2,sy+slot.size()+2,slot.background());
                if((slot.border()>>>24)>0)draw.drawBorder(sx-2,sy-2,slot.size()+4,slot.size()+4,slot.border());
                if (stack.isEmpty()) continue;
                draw.getMatrices().push();draw.getMatrices().translate(sx,sy,0);draw.getMatrices().scale(slot.size()/16f,slot.size()/16f,1);sx=sy=0;
                draw.drawItem(stack, 0, 0);
                draw.getMatrices().push();
                draw.getMatrices().translate(0, 0, 200);
                if (slot.durability() && stack.isItemBarVisible()) {
                    draw.fill(sx + 2, sy + 14, sx + 15, sy + 16, 0xFF151515);
                    draw.fill(sx + 2, sy + 14, sx + 2 + stack.getItemBarStep(), sy + 15, 0xFF000000 | stack.getItemBarColor());
                }
                if (slot.count() && stack.getCount() > 1) {
                    String number = Integer.toString(stack.getCount());
                    draw.drawText(LilacFonts.renderer(), number, sx + 17 - LilacFonts.renderer().getWidth(number), sy + 7,
                            settings.style.textArgb(), settings.shadow);
                }
                draw.getMatrices().pop();
                draw.getMatrices().pop();
            }
        }
        for (int i = 0; i < content.rows.size(); i++) {
            HudContent.Row row = content.rows.get(i);
            int rowIndex=i+(content.slots.isEmpty()?0:1);
            int rowX = layout.x[rowIndex], rowY = layout.y[rowIndex];
            var decoration=row.decoration();
            int textWidth=row.lines().stream().mapToInt(LilacFonts.renderer()::getWidth).max().orElse(0);
            if(decoration!=null && decoration.right() && !content.horizontal)rowX+=baseWidth-settings.style.padding*2-(layout.panelWidth[rowIndex]-settings.style.padding*2);
            int rowHeight = layout.panelHeight[rowIndex] - pad * 2;
            int rowWidth=layout.panelWidth[rowIndex]-pad*2;
            int position=decoration==null?2:decoration.iconPosition();
            if (settings.background && content.separate) panel(draw, rowX - pad, rowY - pad, layout.panelWidth[rowIndex], layout.panelHeight[rowIndex]);
            if (row.icon()) {
                int iconY = rowY + (rowHeight - row.iconSize()) / 2;
                int iconX=decoration!=null && decoration.right()?rowX+textWidth+5:rowX;
                if(position==0 || position==3 || position==4){iconX=rowX+(rowWidth-row.iconSize())/2;iconY=rowY+(position==3?rowHeight-row.iconSize():position==0?0:(rowHeight-row.iconSize())/2);}
                if (!row.item().isEmpty()) {
                    draw.getMatrices().push();
                    draw.getMatrices().translate(iconX, iconY, 0);
                    float iconScale = row.iconSize() / 16f;
                    draw.getMatrices().scale(iconScale, iconScale, 1);
                    draw.drawItem(row.item(), 0, 0);
                    draw.getMatrices().pop();
                } else if (row.effect() != null) {
                    draw.drawSprite(iconX, iconY, 0, row.iconSize(), row.iconSize(),
                            client.getStatusEffectSpriteManager().getSprite(row.effect()));
                } else if (row.block() != null) {
                    draw.drawSprite(iconX, iconY, 0, row.iconSize(), row.iconSize(),
                            client.getBlockRenderManager().getModel(row.block()).getParticleSprite());
                } else if(decoration!=null && decoration.texture()!=null) {
                    draw.drawTexture(decoration.texture(),iconX,iconY,row.iconSize(),row.iconSize(),0,0,64,64,64,64);
                }
            }
            int textX = rowX + (row.icon() && (decoration==null || !decoration.right()) ? row.iconSize() + 5 : 0);
            int textHeight = row.lines().size() * (LilacFonts.renderer().fontHeight + 2) - 2;
            int textY = rowY + Math.max(0, (rowHeight - textHeight) / 2);
            if(position==0 || position==3 || position==4){textX=rowX;textY=rowY+(position==0 || position==4?rowHeight-textHeight:0);}
            for (int line = 0; line < row.lines().size(); line++) {
                int color = settings.style.textArgb();
                boolean shadow=settings.shadow;
                if(decoration!=null){if(line>0)color=0xFF000000|decoration.secondaryColor();shadow=line==0?decoration.titleShadow():decoration.secondaryShadow();}
                if (row.block() != null && line > 0) {
                    int r = (int)((color >> 16 & 255) * 0.72), g = (int)((color >> 8 & 255) * 0.72), b = (int)((color & 255) * 0.72);
                    color = 0xFF000000 | r << 16 | g << 8 | b;
                }
                String text=row.lines().get(line);
                color=faded(color);
                int drawX=textX+(decoration!=null && decoration.right()?textWidth-LilacFonts.renderer().getWidth(text):0);
                if(position==0 || position==3)drawX=rowX+(rowWidth-LilacFonts.renderer().getWidth(text))/2;
                if(position==4)drawX=rowX+rowWidth-LilacFonts.renderer().getWidth(text);
                int drawY=textY+line*(LilacFonts.renderer().fontHeight+2);
                if(decoration!=null && decoration.keyEnd()>decoration.keyStart() && line==0){
                    String before=text.substring(0,decoration.keyStart()),key=text.substring(decoration.keyStart(),decoration.keyEnd()),after=text.substring(decoration.keyEnd());
                    draw.drawText(LilacFonts.renderer(),before,drawX,drawY,color,shadow);drawX+=LilacFonts.renderer().getWidth(before);
                    draw.drawText(LilacFonts.renderer(),key,drawX,drawY,faded(0xFF000000|decoration.keyColor()),shadow);drawX+=LilacFonts.renderer().getWidth(key);
                    draw.drawText(LilacFonts.renderer(),after,drawX,drawY,color,shadow);
                }else if(row.formatted()!=null && line==0)draw.drawText(LilacFonts.renderer(),row.formatted(),drawX,drawY,color,shadow);
                else draw.drawText(LilacFonts.renderer(),text,drawX,drawY,color,shadow);
            }
        }
        draw.getMatrices().pop();
    }

    private void panel(DrawContext draw, int x, int y, int w, int h) {
        if (w < 5 || h < 5) draw.fill(x, y, x + w, y + h, faded(settings.style.backgroundArgb()));
        else hudSurface(draw, x, y, w, h, faded(settings.style.backgroundArgb()));
    }
    /** Preserve the original two-pixel HUD corners independently of menu styling. */
    private static void hudSurface(DrawContext draw,int x,int y,int w,int h,int color) {
        draw.fill(x+2,y,x+w-2,y+1,color);
        draw.fill(x+1,y+1,x+w-1,y+2,color);
        draw.fill(x,y+2,x+w,y+h-2,color);
        draw.fill(x+1,y+h-2,x+w-1,y+h-1,color);
        draw.fill(x+2,y+h-1,x+w-2,y+h,color);
    }
    private int faded(int color){return Math.round((color>>>24)*alpha)<<24 | color&0xFFFFFF;}

    private void drawCompass(DrawContext draw,int pad){
        var compass=content.compass;float yaw=client.player==null?180:client.player.getYaw(client.getTickDelta())+180;
        double center=(yaw%360+360)%360,left=center-compass.degrees()/2.0;
        String[] names={"N","NE","E","SE","S","SW","W","NW"};
        for(int angle=(int)Math.floor(left/5)*5;angle<=left+compass.degrees();angle+=5){
            int x=pad+(int)Math.round((angle-left)*compass.width()/compass.degrees());if(x<pad || x>=pad+compass.width())continue;
            if(compass.style()!=2){int h=angle%45==0?7:angle%15==0?4:2;draw.fill(x,pad+2,x+1,pad+2+h,settings.style.textArgb());}
            if(angle%45==0){String name=names[Math.floorMod(angle/45,8)];int width=LilacFonts.renderer().getWidth(name);
                if(x-width/2>=pad && x+width/2<pad+compass.width())draw.drawText(LilacFonts.renderer(),name,x-width/2,pad+(compass.style()==2?7:11),settings.style.textArgb(),settings.shadow);
            }else if(compass.style()==0 && angle%15==0){String label=Integer.toString(Math.floorMod(angle,360));int width=LilacFonts.renderer().getWidth(label);if(x-width/2>=pad && x+width/2<pad+compass.width())draw.drawText(LilacFonts.renderer(),label,x-width/2,pad+11,settings.style.textArgb(),settings.shadow);}
        }
        int x=pad+compass.width()/2;for(int i=0;i<compass.marker();i++)draw.fill(x-i,pad+i,x+i+1,pad+i+1,0xFF000000|compass.markerColor());
    }
}




