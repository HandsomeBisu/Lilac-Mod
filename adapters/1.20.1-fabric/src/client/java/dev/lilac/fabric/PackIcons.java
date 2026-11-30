package dev.lilac.fabric;

import java.util.*;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.resource.*;
import net.minecraft.util.Identifier;

final class PackIcons {
    private static final Map<String,Identifier> ICONS=new HashMap<>();
    private static final Identifier UNKNOWN=new Identifier("minecraft","textures/misc/unknown_pack.png");
    static int generation;
    static void register(){ResourceManagerHelper.get(ResourceType.CLIENT_RESOURCES).registerReloadListener(new SimpleSynchronousResourceReloadListener(){
        public Identifier getFabricId(){return new Identifier("lilac","pack_icons");}
        public void reload(ResourceManager manager){clear();}
    });net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.CLIENT_STOPPING.register(client->clear());}
    private static void clear(){var manager=MinecraftClient.getInstance().getTextureManager();for(Identifier id:ICONS.values())if(!id.equals(UNKNOWN))manager.destroyTexture(id);ICONS.clear();generation++;}
    static Identifier icon(ResourcePackProfile profile){
        Identifier found=ICONS.get(profile.getName());if(found!=null)return found;
        Identifier result=UNKNOWN;
        try(ResourcePack pack=profile.createResourcePack()){
            var supplier=pack.openRoot("pack.png");
            if(supplier!=null)try(var stream=supplier.get();NativeImage image=NativeImage.read(stream)){
                if(image.getWidth()<=4096 && image.getHeight()<=4096){
                    NativeImage small=new NativeImage(64,64,false);
                    image.resizeSubRectTo(0,0,image.getWidth(),image.getHeight(),small);
                    result=new Identifier("lilac","pack_icon_"+ICONS.size());
                    MinecraftClient.getInstance().getTextureManager().registerTexture(result,new NativeImageBackedTexture(small));
                }
            }
        }catch(Exception failure){LilacClient.LOG.debug("Could not load pack icon for {}",profile.getName(),failure);}
        ICONS.put(profile.getName(),result);return result;
    }
}
