package dev.lilac.core;

import dev.lilac.ui.LilacInventoryLayout;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.stream.Stream;

final class ModuleParityRegression {
    static void run()throws Exception{
        check(ClientModule.SHIELD_STATUS.available() && !ClientModule.SHIELD_STATUS.isHud(),"User-requested shield height is a first-person ViewModel effect");
        check(!ClientModule.LIGHT_LEVEL.isHud() && !ClientModule.DEATH_INFO.isHud(),"World and death effects are not draggable HUDs");
        check(!ClientModule.SNAPLOOK.isHud() && !ClientModule.AUTO_PERSPECTIVE.isHud(),"Camera controls do not create draggable HUD placeholders");
        HudSettings shield=HudModule.SHIELD_STATUS.defaults().enabled(true).value(ModuleValue.SHIELD_HELD_HEIGHT,-60).value(ModuleValue.SHIELD_USING_HEIGHT,20);
        check(ShieldHeight.offset(shield,false)==-0.3 && ShieldHeight.offset(shield,true)==0.1,"Separate held and active shield translations");
        check(ShieldHeight.offset(shield.enabled(false),true)==0,"Disabled shield uses vanilla height");
        for(boolean vertical:new boolean[]{false,true}){
            LilacInventoryLayout grid=new LilacInventoryLayout(vertical);Set<Integer> seen=new HashSet<>();
            for(int i=0;i<27;i++){check(seen.add(grid.slot(i)) && grid.slot(i)==i+9,"27 main inventory slots");check(grid.x(i)>=0 && grid.y(i)>=0 && grid.x(i)+8<=grid.width && grid.y(i)+8<=grid.height,"Icon fits the reference holder grid");}
            check(vertical?grid.width==36 && grid.height==108:grid.width==108 && grid.height==36,"Reference orientation bounds");
        }
        HudSettings light=HudModule.LIGHT_LEVEL.defaults();
        check(LightOverlayRules.level(light,3,15,11)==4,"Daylight darkening");
        check(LightOverlayRules.level(light.value(ModuleValue.LIGHT_TYPE,0),3,15,11)==3,"Block-only light");
        check(LightOverlayRules.color(light,7,7)==0xFF0000 && LightOverlayRules.color(light,15,15)==0x00FF00,"Gradient endpoints");
        HudSettings categorical=light.value(ModuleValue.LIGHT_COLOR_TYPE,1);
        check(LightOverlayRules.color(categorical,8,0)==0xFF7D00,"Night-only danger");
        check(LightOverlayRules.color(categorical,10,10)==0x3700FF,"Spawner category");
        check(LightOverlayRules.color(categorical,15,15)==0x00FF00,"Safe category");
        RollingSample sample=new RollingSample(3);
        check(Double.isNaN(sample.add(Double.NaN)),"Unavailable stats stay unavailable");
        check(sample.add(0)==0 && sample.add(1)==0.5 && sample.add(2)==1 && sample.add(3)==2,"Rolling window replacement");
        check(new BrightnessSettings(true,50,2,-1).gamma(0.3)==7.5,"Custom gamma range");
        check(new BrightnessSettings(true,50,0,-1).gamma(0.3)==0.3,"Normal mode restores vanilla gamma");
        check(new BrightnessSettings(false,50,2,-1).gamma(0.3)==0.3,"Disabled brightness restores vanilla gamma");
        HudSettings options=HudModule.LIGHT_LEVEL.defaults().value(ModuleValue.LIGHT_DISTANCE,4).value(ModuleValue.LIGHT_DANGER_COLOR,0x123456)
            .selectedItems(Arrays.asList("minecraft:torch","minecraft:torch","minecraft:potion$minecraft:healing"));
        options=options.enabled(true).placed(new HudPlacement(23,42,137)).background(false).shadow(true).styled(HudStyle.DEFAULT).mode(2).option(HudOption.LIGHT_SKY_DARKEN,false);
        check(options.value(ModuleValue.LIGHT_DISTANCE)==4 && options.value(ModuleValue.LIGHT_DANGER_COLOR)==0x123456 && options.selectedItems().size()==2,"Immutable copies preserve typed values and selections");
        Path dir=Files.createTempDirectory("lilac-module-parity");
        try{
            Path file=dir.resolve("lilac.properties");
            byte[] original=("schema=1\ninventory.enabled=true\ninventory.mode=1\ninventory.skipEmptySlots=false\nshield_status.enabled=true\nshield_status.showCooldown=true\ncoordinates.mode=1\ntime.mode=2\nsystem_resources.showHeap=false\nsystem_resources.heapPercent=true\nitem_counter.goldenApple=true\n").getBytes(StandardCharsets.UTF_8);
            Files.write(file,original);ClientConfig config=ClientConfig.load(file);
            check(config.hud(HudModule.INVENTORY).option(HudOption.INVENTORY_HUD) && config.hud(HudModule.INVENTORY).mode==0,"Migrate old inventory HUD without retaining invented six-column mode");
            check(config.isEnabled(ClientModule.SHIELD_STATUS) && !ClientModule.SHIELD_STATUS.isHud(),"Retain shield enable state without the unrelated legacy HUD");
            check(config.hud(HudModule.COORDINATES).option(HudOption.COORD_SHOW_DECIMALS),"Retain coordinate decimals");
            check(!config.hud(HudModule.TIME).option(HudOption.TIME_SYSTEM) && config.hud(HudModule.TIME).option(HudOption.TIME_WORLD),"Retain world-only clock choice");
            check(!config.hud(HudModule.SYSTEM_RESOURCES).option(HudOption.SYSTEM_HEAP) && config.hud(HudModule.SYSTEM_RESOURCES).option(HudOption.SYSTEM_PERCENT),"Migrate resource field names");
            Path backup;try(Stream<Path> files=Files.list(dir)){backup=files.filter(p->p.getFileName().toString().contains(".pre-migration-")).findFirst().get();}
            check(Arrays.equals(original,Files.readAllBytes(backup)),"Exact pre-migration backup");
            ClientConfig.load(file);try(Stream<Path> files=Files.list(dir)){check(files.filter(p->p.getFileName().toString().contains(".pre-migration-")).count()==1,"Migration runs once");}
            ModuleEdit edit=new ModuleEdit(config,HudModule.LIGHT_LEVEL);edit.change(options,1000);
            check(config.hud(HudModule.LIGHT_LEVEL).value(ModuleValue.LIGHT_DISTANCE)==4,"Live typed option preview");
            config.setPalette(config.palette().favorite(0x112233));
            check(ClientConfig.load(file).hud(HudModule.LIGHT_LEVEL).value(ModuleValue.LIGHT_DISTANCE)==2,"Other saves exclude transient module options");
            edit.save();edit.clear();config=ClientConfig.load(file);
            check(config.hud(HudModule.LIGHT_LEVEL).selectedItems().equals(options.selectedItems()) && config.hud(HudModule.LIGHT_LEVEL).value(ModuleValue.LIGHT_DANGER_COLOR)==0x123456,"Typed colors and item selection survive restart");
            config.setHud(HudModule.SHIELD_STATUS,shield);
            HudSettings restoredShield=ClientConfig.load(file).hud(HudModule.SHIELD_STATUS);
            check(restoredShield.enabled && ShieldHeight.offset(restoredShield,false)==-0.3 && ShieldHeight.offset(restoredShield,true)==0.1,"Both shield heights survive restart");
            Path marked=dir.resolve("previous.properties");
            byte[] previous=("schema=1\nreferenceRevision=previous-release\ninventory.skipEmptySlots=false\ninventory.mode=1\ncoordinates.mode=1\n").getBytes(StandardCharsets.UTF_8);
            Files.write(marked,previous);ClientConfig previousConfig=ClientConfig.load(marked);
            check(previousConfig.hud(HudModule.INVENTORY).mode==1 && previousConfig.hud(HudModule.COORDINATES).mode==1,"Previously migrated profiles are not migrated again after renaming");
            check(Arrays.equals(previous,Files.readAllBytes(marked)),"Loading a previous revision leaves exact file bytes intact");
            previousConfig.setFpsEnabled(false);
            Properties normalized=new Properties();try(java.io.Reader reader=Files.newBufferedReader(marked,StandardCharsets.UTF_8)){normalized.load(reader);}
            check(ConfigMigration.REVISION.equals(normalized.getProperty("referenceRevision")),"Next ordinary save uses the current Lilac revision");
            check(ClientConfig.load(marked).hud(HudModule.INVENTORY).mode==1,"Normal save and restart preserve previous profile choices");
            try(Stream<Path> files=Files.list(dir)){check(files.noneMatch(p->p.getFileName().toString().startsWith("previous.properties.pre-migration-")),"No duplicate migration backup for previously migrated profiles");}
        }finally{try(Stream<Path> files=Files.walk(dir)){for(Path p:(Iterable<Path>)files.sorted(Comparator.reverseOrder())::iterator)Files.delete(p);}}
        System.out.println("Lilac module checks passed: availability, world-light rules, canonical grid, typed options, selections and migration compatibility");
    }
    private static void check(boolean condition,String message){if(!condition)throw new AssertionError(message);}
}
