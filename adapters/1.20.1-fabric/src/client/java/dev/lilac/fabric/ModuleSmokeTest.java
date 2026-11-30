package dev.lilac.fabric;

import dev.lilac.core.*;
import dev.lilac.ui.LilacInventoryLayout;
import java.util.*;
import java.nio.file.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.resource.language.I18n;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

/** Opt-in API/render checks; never sends input or changes the user's inventory or current screen. */
final class ModuleSmokeTest {
    static void run(MinecraftClient client){try{check(client);}catch(Exception e){throw new IllegalStateException("Module smoke test failed",e);}}
    private static void check(MinecraftClient client)throws Exception{
        Class.forName(net.minecraft.client.gui.screen.ingame.HandledScreen.class.getName());
        Class.forName(net.minecraft.client.gui.screen.ingame.AbstractInventoryScreen.class.getName());
        Class.forName(net.minecraft.client.network.ClientPlayNetworkHandler.class.getName());
        Class.forName(net.minecraft.client.network.ClientPlayerInteractionManager.class.getName());
        Class.forName(net.minecraft.client.render.LightmapTextureManager.class.getName());
        Class.forName(net.minecraft.client.render.item.HeldItemRenderer.class.getName());
        Class.forName(net.minecraft.client.Mouse.class.getName());
        Class.forName(net.minecraft.client.network.AbstractClientPlayerEntity.class.getName());
        Class.forName(net.minecraft.client.render.Camera.class.getName());
        Class.forName(net.minecraft.client.render.WorldRenderer.class.getName());
        Class.forName(net.minecraft.client.render.entity.ItemEntityRenderer.class.getName());
        Class.forName(net.minecraft.world.World.class.getName());
        Class.forName(net.minecraft.client.render.BackgroundRenderer.class.getName());
        Class.forName(net.minecraft.client.render.entity.EntityRenderDispatcher.class.getName());
        for(ZoomOption option:ZoomOption.values())require(I18n.hasTranslation(option.key()),"Missing zoom option: "+option.key());
        for(ZoomValue value:ZoomValue.values()){
            require(I18n.hasTranslation(value.key()),"Missing zoom value: "+value.key());
            for(String choice:value.choices)require(I18n.hasTranslation(value.key()+"."+choice),"Missing zoom choice: "+choice);
        }
        for(ClientModule module:ClientModule.values()){
            if(!module.available())continue;
            require(I18n.hasTranslation(module.nameKey()) && I18n.hasTranslation(module.descriptionKey()),"Missing module metadata: "+module.id);
            if(!module.hasModuleSettings())continue;
            if(module.hud().modes>1 && module!=ClientModule.SHIELD_STATUS && module!=ClientModule.PING && module!=ClientModule.SPEED && module!=ClientModule.ITEM_INFO)
                for(int mode=0;mode<module.hud().modes;mode++)require(I18n.hasTranslation("lilac."+module.id+".mode"+mode),"Missing mode: "+module.id+" "+mode);
            for(HudOption option:HudOption.values())if(option.module==module.hud() && option.visible())require(I18n.hasTranslation(option.key()),"Missing option: "+option.key());
            for(ModuleValue value:ModuleValue.values())if(value.module==module.hud()){
                require(I18n.hasTranslation(value.key()),"Missing value: "+value.key());
                for(String choice:value.choices)require(I18n.hasTranslation(value.key()+"."+choice),"Missing value choice: "+value.key()+"."+choice);
            }
        }
        DrawContext draw=new DrawContext(client,client.getBufferBuilders().getEntityVertexConsumers());
        itemInfo(client,draw);
        HudSettings settings=HudModule.INVENTORY.defaults();ItemStack diamonds=new ItemStack(Items.DIAMOND,64);
        for(boolean vertical:new boolean[]{false,true}){
            LilacInventoryLayout grid=new LilacInventoryLayout(vertical);List<HudContent.Slot> slots=new ArrayList<>();int count=diamonds.getCount();
            for(int i=0;i<27;i++)slots.add(new HudContent.Slot(i==0?diamonds:i==2?new ItemStack(Items.GOLDEN_APPLE,16):ItemStack.EMPTY,grid.x(i),grid.y(i),true,true,8,0x99070707,0xFF555555));
            HudContent snapshot=HudContent.inventory(slots,grid.width,grid.height);diamonds.setCount(count==64?1:64);
            require(snapshot.slots.get(0).item().getCount()==count,"Immutable item snapshot");
            HudBox box=new HudBox(client,settings,snapshot);require(box.baseWidth==grid.width+settings.style.padding*2,"Reference grid bounds");box.drawAt(draw,-10000,-10000,1);box.drawAt(draw,-10000,-10000,1.37f);
        }
        HudContent packs=ExtendedHudValues.packContent(client,HudModule.PACK_DISPLAY.defaults());require(!packs.rows.isEmpty(),"Active pack metadata");
        new HudBox(client,HudModule.PACK_DISPLAY.defaults(),packs).drawAt(draw,-10000,-10000,1);
        for(int style=0;style<3;style++)new HudBox(client,HudModule.DIRECTION.defaults(),HudContent.compass(new HudContent.Compass(200,200,style,3,0xFFFFFF))).drawAt(draw,-10000,-10000,1);
        for(int position=0;position<5;position++){
            var row=new HudContent.Row(new ItemStack(Items.GOLDEN_APPLE),null,null,List.of("128"),16,new HudContent.Decoration(null,position==1,0xFFFFFF,true,true,0,0,0,position));
            new HudBox(client,HudModule.ITEM_COUNTER.defaults(),new HudContent(List.of(row),false,false)).drawAt(draw,-10000,-10000,1);
        }
        draw.draw();
        Path temporary=Files.createTempDirectory("lilac-screen-check");
        try{
            ClientConfig isolated=ClientConfig.load(temporary.resolve("lilac.properties"));
            draw.getMatrices().push();draw.getMatrices().translate(-10000,-10000,0);
            BatchFeaturesSmoke.run(client,draw,isolated);
            HudPreviewSmokeTest.run(client,isolated,temporary.resolve("lilac.properties"),draw);
            HudSnapSmokeTest.run(client,isolated,temporary.resolve("lilac.properties"),draw);
            DetailScreenSmokeTest.run(client,isolated,draw);
            ItemSelectScreen picker=new ItemSelectScreen(null,HudModule.ITEM_COUNTER,new ModuleEdit(isolated,HudModule.ITEM_COUNTER));picker.init(client,480,320);picker.render(draw,-10000,-10000,0);picker.removed();
            CrosshairEditorScreen editor=new CrosshairEditorScreen(null,new ModuleEdit(isolated,HudModule.CROSSHAIR),false);editor.init(client,480,320);editor.render(draw,-10000,-10000,0);editor.removed();
            draw.getMatrices().pop();draw.draw();
        }finally{Files.deleteIfExists(temporary.resolve("lilac.properties"));Files.delete(temporary);}
        VisualSmokeTest.run(client);
        LilacClient.LOG.info("Lilac module smoke test passed: {} modules, all visual/camera/world/input mixins, voxel/category/GPU fixtures and offscreen settings pages",ClientModule.values().length);
    }
    private static void itemInfo(MinecraftClient client,DrawContext draw){
        HudSettings s=HudModule.ITEM_INFO.defaults();ItemStack held=new ItemStack(Items.DIAMOND,1),named=new ItemStack(Items.DIAMOND,10);named.setCustomName(net.minecraft.text.Text.literal("different"));
        require(ItemInfoHud.count(List.of(held,new ItemStack(Items.DIAMOND,32),named),held)==33,"Count identical items across inventory, exclude different components");
        require(ItemInfoHud.count(List.of(new ItemStack(Items.ARROW,8),new ItemStack(Items.TIPPED_ARROW,3),new ItemStack(Items.SPECTRAL_ARROW,5)),new ItemStack(Items.BOW))==11,"reference bow arrow categories");
        require(ItemInfoHud.content(held,List.of(held),s,false).rows.isEmpty(),"Single ordinary item has no metadata HUD");
        var count=ItemInfoHud.content(held,List.of(held,new ItemStack(Items.DIAMOND,32)),s,false);require(count.text().contains("33") && count.rows.stream().noneMatch(HudContent.Row::icon),"reference text metadata without invented item header");
        ItemStack sword=new ItemStack(Items.DIAMOND_SWORD);sword.addEnchantment(net.minecraft.enchantment.Enchantments.SMITE,2);sword.setDamage(sword.getMaxDamage()-10);
        require(ItemInfoHud.enchants(sword).equals("SM 2"),"Original enchant abbreviation");
        HudSettings alerts=s.option(HudOption.ITEM_DURABILITY,true).option(HudOption.ITEM_ALERT,true);
        require(ItemInfoHud.alert(sword,alerts),"Low durability alert threshold");
        ItemStack chest=new ItemStack(Items.CHEST);var block=new net.minecraft.nbt.NbtCompound();var items=new net.minecraft.nbt.NbtList();
        for(int i=0;i<5;i++){var tag=new ItemStack(i%2==0?Items.DIRT:Items.COBBLESTONE,2).writeNbt(new net.minecraft.nbt.NbtCompound());tag.putByte("Slot",(byte)i);items.add(tag);}block.put("Items",items);chest.setSubNbt("BlockEntityTag",block);
        require(ItemInfoHud.container(chest).contains("x2") && ItemInfoHud.container(chest).endsWith(" . . ."),"Container four-item summary and overflow");
        block.putString("LootTable","minecraft:chests/simple_dungeon");require(ItemInfoHud.container(chest).equals("???"),"Unresolved loot table remains unknown");
        ItemStack book=new ItemStack(Items.WRITTEN_BOOK);book.getOrCreateNbt().putString("title","A very long title for text");book.getOrCreateNbt().putString("author","Tester");require(ItemInfoHud.detailText(book).length()==20,"Book text source length limit");
        ItemStack lore=new ItemStack(Items.PAPER);var lines=new net.minecraft.nbt.NbtList();lines.add(net.minecraft.nbt.NbtString.of("bad json"));lore.getOrCreateSubNbt("display").put("Lore",lines);require(ItemInfoHud.detailText(lore).isEmpty(),"Malformed lore does not crash rendering");
        long now=net.minecraft.util.Util.getMeasuringTimeMs();HudContent fading=count.fading(now-1750,15,true);require(Math.abs(fading.opacity(now)-.5)<.00001,"Render-time fade snapshot");
        new HudBox(client,s,count).drawAt(draw,-10000,-10000,1);new HudBox(client,s,fading).drawAt(draw,-10000,-10000,1);
        new HudBox(client,alerts,ItemInfoHud.content(sword,List.of(sword),alerts,true)).drawAt(draw,-10000,-10000,1);
        require(new HudBox(client,s,count.fading(now-2500,15,true)).empty,"Fully faded content has no invisible editor target");
    }
    private static void require(boolean condition,String message){if(!condition)throw new IllegalStateException(message);}
}


