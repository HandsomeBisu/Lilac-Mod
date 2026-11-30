package dev.lilac.fabric;

import java.util.*;
import net.minecraft.client.render.*;

/** Own layers keep line-width and depth state scoped; no depth-buffer writes. */
final class OverlayLayers extends RenderLayer {
    private OverlayLayers(){super("lilac_unused",VertexFormats.POSITION_COLOR,VertexFormat.DrawMode.QUADS,256,false,false,()->{},()->{});}
    private static final Map<Integer,RenderLayer> LINES=new HashMap<>();
    private static final RenderLayer FILL=fill(false),THROUGH_FILL=fill(true);
    private static RenderLayer fill(boolean through){return RenderLayer.of("lilac_overlay_fill_"+through,VertexFormats.POSITION_COLOR,VertexFormat.DrawMode.QUADS,2048,false,true,
        RenderLayer.MultiPhaseParameters.builder().program(RenderPhase.COLOR_PROGRAM).transparency(RenderPhase.TRANSLUCENT_TRANSPARENCY).depthTest(through?RenderPhase.ALWAYS_DEPTH_TEST:RenderPhase.LEQUAL_DEPTH_TEST).cull(RenderPhase.DISABLE_CULLING).writeMaskState(RenderPhase.COLOR_MASK).layering(RenderPhase.VIEW_OFFSET_Z_LAYERING).build(false));}
    static RenderLayer fillLayer(boolean through){return through?THROUGH_FILL:FILL;}
    static RenderLayer lines(int widthTenths,boolean through,boolean strip){int key=widthTenths*4+(through?2:0)+(strip?1:0);return LINES.computeIfAbsent(key,k->RenderLayer.of("lilac_overlay_line_"+k,VertexFormats.LINES,strip?VertexFormat.DrawMode.LINE_STRIP:VertexFormat.DrawMode.LINES,2048,false,true,
        RenderLayer.MultiPhaseParameters.builder().program(RenderPhase.LINES_PROGRAM).lineWidth(new LineWidth(OptionalDouble.of(widthTenths/10.0))).transparency(RenderPhase.TRANSLUCENT_TRANSPARENCY).depthTest(through?RenderPhase.ALWAYS_DEPTH_TEST:RenderPhase.LEQUAL_DEPTH_TEST).cull(RenderPhase.DISABLE_CULLING).writeMaskState(RenderPhase.COLOR_MASK).layering(RenderPhase.VIEW_OFFSET_Z_LAYERING).build(false)));}
    private static final Transparency INVERSE=new Transparency("lilac_inverse",()->{
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        com.mojang.blaze3d.systems.RenderSystem.blendFuncSeparate(com.mojang.blaze3d.platform.GlStateManager.SrcFactor.ONE_MINUS_DST_COLOR,com.mojang.blaze3d.platform.GlStateManager.DstFactor.ONE_MINUS_SRC_COLOR,com.mojang.blaze3d.platform.GlStateManager.SrcFactor.ONE,com.mojang.blaze3d.platform.GlStateManager.DstFactor.ZERO);
    },()->{com.mojang.blaze3d.systems.RenderSystem.disableBlend();com.mojang.blaze3d.systems.RenderSystem.defaultBlendFunc();});
    private static final RenderLayer GUI=gui(false,false),GUI_INVERSE=gui(true,false),TEXTURE=gui(false,true),TEXTURE_INVERSE=gui(true,true);
    private static RenderLayer gui(boolean inverse,boolean texture){
        var builder=MultiPhaseParameters.builder().program(texture?POSITION_COLOR_TEXTURE_PROGRAM:COLOR_PROGRAM).transparency(inverse?INVERSE:TRANSLUCENT_TRANSPARENCY).depthTest(LEQUAL_DEPTH_TEST).cull(DISABLE_CULLING).writeMaskState(COLOR_MASK);
        if(texture)builder.texture(new Texture(new net.minecraft.util.Identifier("minecraft","textures/gui/icons.png"),false,false));
        return of("lilac_crosshair_"+inverse+"_"+texture,texture?VertexFormats.POSITION_COLOR_TEXTURE:VertexFormats.POSITION_COLOR,VertexFormat.DrawMode.QUADS,2048,false,true,builder.build(false));
    }
    static RenderLayer guiLayer(boolean inverse,boolean texture){return texture?inverse?TEXTURE_INVERSE:TEXTURE:inverse?GUI_INVERSE:GUI;}
}
