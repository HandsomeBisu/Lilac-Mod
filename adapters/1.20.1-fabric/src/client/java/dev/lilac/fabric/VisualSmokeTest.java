package dev.lilac.fabric;

import dev.lilac.core.*;
import java.nio.file.*;
import java.util.*;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.systems.VertexSorter;
import net.minecraft.block.*;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.SimpleFramebuffer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.*;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.entity.*;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.entity.passive.CowEntity;
import net.minecraft.entity.projectile.thrown.SnowballEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.fluid.FluidState;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.*;
import net.minecraft.util.shape.*;
import net.minecraft.world.BlockView;
import org.joml.Matrix4f;

/** Offscreen GPU readback and voxel fixtures. No game input, entities or current screen are changed. */
final class VisualSmokeTest {
    static void run(MinecraftClient client)throws Exception{
        shapes();
        HudSettings h=HudModule.HITBOX.defaults();
        require(LilacOverlays.classColor(ZombieEntity.class,h.option(HudOption.HITBOX_MONSTERS,false)).isEmpty(),"Monster filter");
        require(LilacOverlays.classColor(CowEntity.class,h.option(HudOption.HITBOX_ANIMALS,false)).isEmpty(),"Animal filter before mob classification");
        require(LilacOverlays.classColor(SnowballEntity.class,h.option(HudOption.HITBOX_PROJECTILES,false)).isEmpty(),"Projectile filter");
        require(LilacOverlays.classColor(ItemEntity.class,h.option(HudOption.HITBOX_ITEMS,false)).isEmpty(),"Dropped item filter");
        require(LilacOverlays.classColor(MarkerEntity.class,h).isEmpty(),"Invisible marker excluded");
        require(LilacOverlays.classColor(ZombieEntity.class,h.value(ModuleValue.HITBOX_MONSTER_COLOR,0x123456).value(ModuleValue.HITBOX_MONSTER_ALPHA,128)).getAsInt()==0x80123456,"Per-category RGBA");
        var output=new SimpleFramebuffer(280,150,true,MinecraftClient.IS_SYSTEM_MAC);
        var consumers=VertexConsumerProvider.immediate(new BufferBuilder(4096));var draw=new DrawContext(client,consumers);
        float[] shaderColor=RenderSystem.getShaderColor().clone();RenderSystem.backupProjectionMatrix();RenderSystem.getModelViewStack().push();RenderSystem.getModelViewStack().loadIdentity();RenderSystem.applyModelViewMatrix();
        try{
            output.setClearColor(16/255f,16/255f,16/255f,1);output.clear(MinecraftClient.IS_SYSTEM_MAC);output.beginWrite(true);
            RenderSystem.setProjectionMatrix(new Matrix4f().setOrtho(0,280,150,0,-1000,1000),VertexSorter.BY_Z);RenderSystem.setShaderColor(1,1,1,1);
            CrosshairPattern filled=CrosshairPattern.EMPTY;for(int y=0;y<15;y++)filled=filled.line(0,y,14,y,true);
            HudSettings c=HudModule.CROSSHAIR.defaults().option(HudOption.CROSS_INVERT,false).option(HudOption.CROSS_TARGET_SHAPE,false).pattern(false,filled).value(ModuleValue.CROSS_COLOR,0x4A83C1);
            for(int type=0;type<7;type++)LilacCrosshair.preview(draw,c.value(ModuleValue.CROSS_TYPE,type),20+type*40,25,1,false);
            for(int type=0;type<7;type++)LilacCrosshair.preview(draw,c.value(ModuleValue.CROSS_TYPE,type).option(HudOption.CROSS_INVERT,true),20+type*40,65,1,false);
            // Fully transparent inversion must leave the background unchanged.
            LilacCrosshair.preview(draw,c.value(ModuleValue.CROSS_TYPE,5).value(ModuleValue.CROSS_ALPHA,0).option(HudOption.CROSS_INVERT,true),240,120,1,false);
            new HudBox(client,HudModule.MOUSE_STROKES.defaults(),MouseStrokes.content(HudModule.MOUSE_STROKES.defaults())).drawAt(draw,10,100,1);
            LilacWidgets.surface(draw,110,100,70,40,0xFF8C6DB7);
            LilacWidgets.surface(draw,190,95,18,18,0xFF8C6DB7);
            LilacWidgets.surface(draw,190,120,18,18,0x008C6DB7);
            HudSettings hudShape=HudModule.FPS.defaults().styled(new HudStyle(100,0xFFFFFF,0x6A5B4C,0));
            new HudBox(client,hudShape,HudContent.keys(List.of(new HudContent.Cell("preview","",0,0,36,20)))).drawAt(draw,230,95,1);
            new HudBox(client,hudShape,new HudContent(List.of(new HudContent.Row(ItemStack.EMPTY,null,null,List.of(),16)),false,false)).drawAt(draw,230,40,1);
            draw.draw();
            // Also exercise both depth modes and both line topologies without drawing into the artifact.
            var m=draw.getMatrices();m.push();m.translate(-10000,-10000,0);
            for(boolean through:new boolean[]{false,true})for(boolean strip:new boolean[]{false,true})WorldRenderer.drawBox(m,consumers.getBuffer(OverlayLayers.lines(25,through,strip)),new Box(0,0,0,1,1,1),1,1,1,.5f);
            consumers.draw();m.pop();
            try(NativeImage pixels=new NativeImage(280,150,false)){
                RenderSystem.bindTexture(output.getColorAttachment());pixels.loadFromTextureImage(0,false);
                require(hasColor(pixels,180,25,0x4A83C1),"Vanilla preset texture and color vertex layout");
                require(hasColor(pixels,220,25,0x4A83C1),"Drawn preset GPU pixels");
                require(isBackground(pixels,240,120),"Zero-opacity inverse pixels");
                require(isBackground(pixels,110,100) && isBackground(pixels,190,95),"Rounded rectangle and circle corners remain transparent");
                require(exactColor(pixels,145,120,0x8C6DB7) && exactColor(pixels,199,104,0x8C6DB7),"Rounded surfaces keep opaque centers and correct GUI vertex layout");
                require(isBackground(pixels,199,129),"Zero-opacity rounded surfaces leave background intact");
                boolean blended=false;
                for(int py=100;py<110;py++)for(int px=110;px<120;px++){
                    int rgb=pixels.getColor(px,pixels.getHeight()-1-py),r=rgb&255;
                    if(r>18 && r<138)blended=true;
                }
                require(blended,"Rounded curve has partially covered antialiased edge pixels");
                require(isBackground(pixels,230,95) && exactColor(pixels,232,95,0x6A5B4C) && exactColor(pixels,230,97,0x6A5B4C),"Key HUD retains original two-pixel corners independently of rounded menus");
                require(isBackground(pixels,230,40) && exactColor(pixels,232,40,0x6A5B4C) && exactColor(pixels,230,42,0x6A5B4C),"Standard HUD background retains original two-pixel corners");
                Path report=Path.of("..","build","reports","lilac-visual-smoke.png").toAbsolutePath().normalize();Files.createDirectories(report.getParent());pixels.mirrorVertically();pixels.writeTo(report);
                LilacClient.LOG.info("Lilac visual GPU checks passed: seven crosshair styles, inverted/transparent pixels, mouse HUD, line/depth layers, rounded menus and original standard/key HUD corners; artifact={}",report);
            }
        }finally{
            output.endWrite();output.delete();RenderSystem.getModelViewStack().pop();RenderSystem.applyModelViewMatrix();RenderSystem.restoreProjectionMatrix();RenderSystem.setShaderColor(shaderColor[0],shaderColor[1],shaderColor[2],shaderColor[3]);client.getFramebuffer().beginWrite(true);
        }
    }
    private static boolean hasColor(NativeImage image,int x,int topY,int rgb){for(int y=topY-7;y<=topY+7;y++)for(int px=x-7;px<=x+7;px++){int abgr=image.getColor(px,image.getHeight()-1-y);int r=abgr&255,g=abgr>>8&255,b=abgr>>16&255;if(Math.abs(r-(rgb>>16&255))<=2&&Math.abs(g-(rgb>>8&255))<=2&&Math.abs(b-(rgb&255))<=2)return true;}return false;}
    private static boolean isBackground(NativeImage image,int x,int topY){int value=image.getColor(x,image.getHeight()-1-topY);return Math.abs((value&255)-16)<=1&&Math.abs((value>>8&255)-16)<=1&&Math.abs((value>>16&255)-16)<=1;}
    private static boolean exactColor(NativeImage image,int x,int topY,int rgb){int value=image.getColor(x,image.getHeight()-1-topY);return Math.abs((value&255)-(rgb>>16&255))<=2 && Math.abs((value>>8&255)-(rgb>>8&255))<=2 && Math.abs((value>>16&255)-(rgb&255))<=2;}
    private static void shapes(){
        BlockPos pos=BlockPos.ORIGIN;Map<BlockPos,BlockState> states=new HashMap<>();
        BlockView view=new BlockView(){public BlockEntity getBlockEntity(BlockPos p){return null;}public BlockState getBlockState(BlockPos p){return states.getOrDefault(p,Blocks.AIR.getDefaultState());}public FluidState getFluidState(BlockPos p){return getBlockState(p).getFluidState();}public int getHeight(){return 256;}public int getBottomY(){return 0;}};
        BlockState lower=Blocks.OAK_DOOR.getDefaultState().with(Properties.DOUBLE_BLOCK_HALF,DoubleBlockHalf.LOWER),upper=lower.with(Properties.DOUBLE_BLOCK_HALF,DoubleBlockHalf.UPPER);states.put(pos,lower);states.put(pos.up(),upper);
        require(LilacOverlays.shape(lower,view,pos,ShapeContext.absent(),0).getBoundingBox().maxY==1,"Bounds stays on current door half");
        require(LilacOverlays.shape(lower,view,pos,ShapeContext.absent(),1).getBoundingBox().maxY==2,"Expand joins door halves");
        require(LilacOverlays.shape(lower,view,pos,ShapeContext.absent(),2).getBoundingBox().maxY==2,"Dynamic joins actual upper door shape");
        BlockState stairs=Blocks.OAK_STAIRS.getDefaultState();states.clear();states.put(pos,stairs);
        VoxelShape exact=LilacOverlays.shape(stairs,view,pos,ShapeContext.absent(),2);require(exact.getBoundingBoxes().size()>1,"Dynamic stairs retain real cuboids");
        require(LilacOverlays.shape(stairs,view,pos,ShapeContext.absent(),0).getBoundingBoxes().size()==1,"Bounds simplifies stair shape");
    }
    private static void require(boolean value,String text){if(!value)throw new IllegalStateException(text);}
}
