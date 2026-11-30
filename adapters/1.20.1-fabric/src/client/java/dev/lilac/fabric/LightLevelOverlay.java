package dev.lilac.fabric;

import dev.lilac.core.*;
import java.util.*;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.block.Block;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.PickaxeItem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.util.math.*;
import net.minecraft.world.LightType;
import net.minecraft.world.chunk.ChunkStatus;
import org.joml.Quaternionf;
import org.lwjgl.glfw.GLFW;

/** Loaded-section cache for the floor overlay. All world reads stay on the client thread. */
final class LightLevelOverlay {
    private record Section(int x,int y,int z){}
    private record Mark(int x,double y,int z,int block,int sky){}
    private record Cached(long tick,List<Mark> marks){}
    private static final Map<Section,Cached> CACHE=new HashMap<>();
    private static List<Section> sections=List.of();
    private static ClientConfig config;
    private static Object world;
    private static int chunkX=Integer.MIN_VALUE,chunkZ,distance,cursor,poll;
    private static boolean toggled=true,previous,previousSelection;
    private static int bound=-2;

    static void register(ClientConfig settings){config=settings;WorldRenderEvents.AFTER_ENTITIES.register(context->{
        var client=MinecraftClient.getInstance();
        if(!active(client) || context.matrixStack()==null)return;
        var matrices=context.matrixStack();var camera=context.camera().getPos();
        var consumers=client.getBufferBuilders().getEntityVertexConsumers();
        int count=0;HudSettings s=config.hud(HudModule.LIGHT_LEVEL);int darken=client.world.getAmbientDarkness();
        matrices.push();matrices.translate(-camera.x,-camera.y,-camera.z);
        for(Section section:sections){
            Cached cached=CACHE.get(section);if(cached==null)continue;
            if(context.frustum()!=null && !context.frustum().isVisible(new Box(section.x*16,section.y*16,section.z*16,section.x*16+16,section.y*16+18,section.z*16+16)))continue;
            for(Mark mark:cached.marks){
                if(++count>12288)break;
                int level=LightOverlayRules.level(s,mark.block,mark.sky,darken),rgb=LightOverlayRules.color(s,level,mark.block);
                String label=s.mode==0?Integer.toString(level):s.mode==1?"×":"█";
                float size=s.mode==0?0.045f:0.105f;
                matrices.push();matrices.translate(mark.x+0.5,mark.y,mark.z+0.5);matrices.multiply(new Quaternionf().rotateX((float)-Math.PI/2));matrices.scale(size,-size,size);
                LilacFonts.renderer().draw(label,-LilacFonts.renderer().getWidth(label)/2f,-4, (s.mode==2?0x88000000:0xFF000000)|rgb,false,matrices.peek().getPositionMatrix(),consumers,TextRenderer.TextLayerType.NORMAL,0,0xF000F0);
                matrices.pop();
            }
            if(count>12288)break;
        }
        consumers.draw();matrices.pop();
    });}
    private static boolean down(MinecraftClient client,int key){return key>=0 && client.isWindowFocused() && GLFW.glfwGetKey(client.getWindow().getHandle(),key)==GLFW.GLFW_PRESS;}
    private static boolean luminous(ItemStack stack){return stack.getItem() instanceof BlockItem item && item.getBlock().getDefaultState().getLuminance()>0;}
    private static boolean active(MinecraftClient client){
        if(config==null || client.player==null || client.world==null || client.options.hudHidden)return false;
        HudSettings s=config.hud(HudModule.LIGHT_LEVEL);if(!s.enabled)return false;
        if(toggled)return true;
        for(String item:s.selectedItems())if(ItemSelectScreen.matches(client.player.getMainHandStack(),item))return true;
        if(s.option(HudOption.LIGHT_HOLD_PICKAXE) && client.player.getMainHandStack().getItem() instanceof PickaxeItem)return true;
        return s.option(HudOption.LIGHT_HOLD_SOURCE) && (luminous(client.player.getOffHandStack()) || !s.option(HudOption.LIGHT_OFFHAND_SOURCE) && luminous(client.player.getMainHandStack()));
    }
    static void tick(MinecraftClient client){
        if(config==null)return;
        HudSettings s=config.hud(HudModule.LIGHT_LEVEL);boolean pressed=down(client,s.value(ModuleValue.LIGHT_TOGGLE_KEY));
        if(bound!=s.value(ModuleValue.LIGHT_TOGGLE_KEY)){bound=s.value(ModuleValue.LIGHT_TOGGLE_KEY);toggled=bound<0;}
        if(s.enabled && client.currentScreen==null && pressed && !previous)toggled=!toggled;
        previous=pressed;
        boolean selecting=down(client,s.value(ModuleValue.LIGHT_ITEMS_KEY));
        if(s.enabled && client.player!=null && client.world!=null && client.currentScreen==null && selecting && !previousSelection)client.setScreen(new ItemSelectScreen(null,HudModule.LIGHT_LEVEL,new ModuleEdit(config,HudModule.LIGHT_LEVEL)));
        previousSelection=selecting;
        if(world!=client.world){world=client.world;CACHE.clear();sections=List.of();chunkX=Integer.MIN_VALUE;cursor=0;}
        if(!active(client)){if(!s.enabled){CACHE.clear();sections=List.of();chunkX=Integer.MIN_VALUE;}return;}
        int radius=Math.min(s.value(ModuleValue.LIGHT_DISTANCE),client.options.getViewDistance().getValue());
        int px=client.player.getChunkPos().x,pz=client.player.getChunkPos().z;
        if(px!=chunkX || pz!=chunkZ || radius!=distance){
            chunkX=px;chunkZ=pz;distance=radius;List<Section> next=new ArrayList<>();
            for(int x=px-radius+1;x<px+radius;x++)for(int z=pz-radius+1;z<pz+radius;z++){
                var chunk=client.world.getChunkManager().getChunk(x,z,ChunkStatus.FULL,false);if(chunk==null)continue;
                var all=chunk.getSectionArray();
                for(int i=0;i<all.length;i++)if(!all[i].isEmpty())next.add(new Section(x,client.world.sectionIndexToCoord(i),z));
            }
            int py=client.player.getBlockY()>>4;
            next.sort(Comparator.comparingInt(a->Math.abs(a.x-px)+Math.abs(a.z-pz)+Math.abs(a.y-py)));
            sections=List.copyOf(next);CACHE.keySet().retainAll(new HashSet<>(sections));cursor=0;
        }
        if(++poll<s.value(ModuleValue.LIGHT_POLL))return;poll=0;
        // Periodically discover newly loaded chunks/sections without forcing chunk loads.
        if(client.world.getTime()%40==0)chunkX=Integer.MIN_VALUE;
        int checked=0,scanned=0;long now=client.world.getTime();
        while(!sections.isEmpty() && checked++<sections.size() && scanned<4){
            Section section=sections.get(cursor++%sections.size());Cached old=CACHE.get(section);
            if(old!=null && now-old.tick<40)continue;
            scanned++;CACHE.put(section,new Cached(now,scan(client,section)));
        }
    }
    private static List<Mark> scan(MinecraftClient client,Section section){
        List<Mark> marks=new ArrayList<>();
        if(client.world.getChunkManager().getChunk(section.x,section.z,ChunkStatus.FULL,false)==null)return marks;
        BlockPos.Mutable pos=new BlockPos.Mutable(),above=new BlockPos.Mutable();
        for(int x=0;x<16;x++)for(int z=0;z<16;z++)for(int y=0;y<16;y++){
            pos.set(section.x*16+x,section.y*16+y,section.z*16+z);var state=client.world.getBlockState(pos);
            if(state.isAir() || !Block.isShapeFullCube(state.getCollisionShape(client.world,pos)))continue;
            above.set(pos.getX(),pos.getY()+1,pos.getZ());var top=client.world.getBlockState(above);
            if(Block.isShapeFullCube(top.getCollisionShape(client.world,above)))continue;
            double offset=0;var shape=top.getCullingShape(client.world,above);
            if(!shape.isEmpty()){var box=shape.getBoundingBox();if(box.maxX-box.minX==1 && box.maxZ-box.minZ==1)offset=box.maxY-box.minY;}
            marks.add(new Mark(pos.getX(),above.getY()+offset+0.003,pos.getZ(),client.world.getLightLevel(LightType.BLOCK,above),client.world.getLightLevel(LightType.SKY,above)));
        }
        return marks;
    }
}
