package dev.lilac.core;

import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.stream.Stream;

final class LilacVisualRegression {
    static void run()throws Exception{
        CrosshairPattern diagonal=CrosshairPattern.EMPTY.line(0,0,14,14,true);
        check(diagonal.count()==15 && diagonal.pixel(7,7) && !CrosshairPattern.EMPTY.pixel(7,7),"Immutable drag painting connects skipped cells");
        check(diagonal.line(14,14,0,0,false).count()==0,"Drag erasing covers the same line");
        check(CrosshairPattern.decode("224,0,0").encode().equals("0,224"),"Canonical original 225-pixel indices");
        for(String invalid:new String[]{"-1","225","1,","abc"}){try{CrosshairPattern.decode(invalid);throw new AssertionError("Accepted invalid pixel");}catch(IllegalArgumentException expected){}}
        check(CrosshairGeometry.rectangles(0,5,3,1,diagonal).size()==4,"Four cross arms");
        check(CrosshairGeometry.rectangles(1,5,3,1,diagonal).size()==12,"Corner-cross geometry");
        check(CrosshairGeometry.rectangles(6,5,3,1,diagonal).size()==2,"Arrow uses two rotated arms");
        check(CrosshairGeometry.rectangles(5,5,3,1,diagonal).size()==15,"Drawn pixels are displayed without a fabricated fallback");
        check(CrosshairGeometry.rectangles(5,5,3,1,CrosshairPattern.EMPTY).isEmpty(),"Empty custom design is transparent");
        check(CrosshairGeometry.ringRadius(5,3,1)==3.5,"Source ring dimensions");
        check(CrosshairGeometry.invertedBlendColor(0x00FFFFFF)==0 && CrosshairGeometry.invertedBlendColor(0x80FFFFFF)==0x80808080,"Opacity also interpolates inverted colors");
        check(!CrosshairGeometry.visible(true,true,false,true,false,false,false,false,false),"Spectator has no crosshair without a menu target");
        check(CrosshairGeometry.visible(true,true,true,true,false,false,false,false,false),"Spectator menu target remains visible");
        check(!CrosshairGeometry.visible(false,false,false,true,true,false,false,false,false),"Third-person hide option");
        check(CrosshairGeometry.visible(false,false,false,false,false,true,true,true,true),"Tool override keeps crosshair when target is absent");
        check(!CrosshairGeometry.dot(true,false,false,true,true,false,false,false,true,false),"No-target dot condition");
        check(CrosshairGeometry.dot(true,true,false,true,true,true,false,true,true,true),"Actively used item retains dot");
        check(!CrosshairGeometry.dot(true,false,false,true,false,false,false,true,false,true),"Crit-only entity dot condition");
        HudSettings fog=HudModule.CUSTOM_FOG.defaults().enabled(true).option(HudOption.FOG_WATER,false).value(ModuleValue.FOG_DISTANCE,200).option(HudOption.FOG_START_OVERRIDE,true);
        FogRules.Range range=FogRules.range(fog,80,100,100,0,false);check(range.start==128 && range.end==200,"Distance and start ratios combine in original order");
        check(FogRules.range(fog,-8,100,100,0,false).start==-16,"Negative fog start skips start multiplier");
        range=FogRules.range(fog,2,5,100,0,true);check(range.start==2 && range.end==5,"Effect fog remains when not explicitly removed");
        range=FogRules.range(fog.option(HudOption.FOG_NONE,true),2,5,100,0,false);check(range.start==-8 && range.end==1000000,"Source no-fog range");
        check(FogRules.range(fog.option(HudOption.FOG_NONE,true),2,5,100,0,true).end==5,"Blindness still wins by default");
        check(FogRules.range(fog.option(HudOption.FOG_NONE,true).option(HudOption.FOG_BLOCK_EFFECTS,true),2,5,100,0,true).end==1000000,"Explicit blindness removal");
        range=FogRules.range(fog.option(HudOption.FOG_WATER,true).value(ModuleValue.FOG_WATER_DENSITY,50),-8,64,512,1,false);check(Math.abs(range.end-245)<.0001,"Original water density conversion");
        check(FogRules.range(fog.option(HudOption.FOG_WATER,true),-8,64,100,1,false).end==200,"1.20.1 single fog range also respects view distance");
        check(FogRules.range(fog,0,5,100,2,false).end==5,"Lava override is opt-in");
        range=FogRules.range(fog.value(ModuleValue.FOG_DISTANCE,0),0,100,100,0,false);check(Float.isFinite(range.end)&&range.end>range.start,"Zero multiplier avoids shader division by zero");
        MouseStrokeState mouse=new MouseStrokeState();mouse.input(100,100,1,60,30,1000);
        check(mouse.x(1000)==0 && mouse.x(1150)==23 && mouse.y(1150)==8,"Movement is clamped to original pad bounds");
        mouse.tick(1150);check(mouse.x(1225)==11.5 && mouse.x(1300)==0,"150ms linear return");
        mouse.input(1,1,2,120,60,1400);check(mouse.x(1550)==6 && mouse.y(1550)==3.5,"Independent source X/Y sensitivity factors");
        mouse.input(Double.NaN,0,1,60,30,1550);check(Double.isFinite(mouse.x(1550)),"Nonfinite OS input is ignored");mouse.reset();check(mouse.x(2000)==0,"Disconnect clears movement");
        Path dir=Files.createTempDirectory("lilac-visual-settings"),file=dir.resolve("lilac.properties");
        try{
            ClientConfig c=ClientConfig.load(file);ModuleEdit edit=new ModuleEdit(c,HudModule.CROSSHAIR);
            HudSettings design=edit.target().pattern(false,diagonal).pattern(true,CrosshairPattern.EMPTY.line(7,0,7,14,true)).enabled(true).value(ModuleValue.CROSS_COLOR,0xABCDEF).option(HudOption.CROSS_DOT,true);
            design=design.placed(new HudPlacement(20,30,125)).background(false).shadow(true).mode(0).styled(HudStyle.DEFAULT).selectedItems(Collections.singletonList("minecraft:stone"));
            edit.change(design,1000);c.setFpsEnabled(false);
            check(ClientConfig.load(file).hud(HudModule.CROSSHAIR).pattern(false).count()==0,"Unrelated saves exclude unsaved drawing preview");
            edit.save();edit.clear();c.setEnabled(ClientModule.CROSSHAIR,false);c.setEnabled(ClientModule.CROSSHAIR,true);c=ClientConfig.load(file);
            check(c.hud(HudModule.CROSSHAIR).pattern(false).encode().equals(diagonal.encode()) && c.hud(HudModule.CROSSHAIR).pattern(true).count()==15,"Both patterns survive all immutable copies, toggles and restart");
            c.setHud(HudModule.BLOCK_OVERLAY,HudModule.BLOCK_OVERLAY.defaults().enabled(true).value(ModuleValue.BLOCK_SHAPE,1).value(ModuleValue.BLOCK_FILL_ALPHA,91).option(HudOption.BLOCK_SIDE,true));
            check(ClientConfig.load(file).hud(HudModule.BLOCK_OVERLAY).value(ModuleValue.BLOCK_FILL_ALPHA)==91,"Overlay opacity persists");
            byte[] corrupt="schema=1\ncrosshair.drawnPattern=225\n".getBytes(StandardCharsets.UTF_8);Files.write(file,corrupt);c=ClientConfig.load(file);
            check(c.hud(HudModule.CROSSHAIR).pattern(false).count()==0,"Invalid drawing recovers defaults");
            try(Stream<Path> paths=Files.list(dir)){Path backup=paths.filter(p->p.getFileName().toString().contains(".corrupt-")).findFirst().get();check(Arrays.equals(corrupt,Files.readAllBytes(backup)),"Invalid drawing file is preserved byte-for-byte");}
        }finally{try(Stream<Path> paths=Files.walk(dir)){for(Path p:(Iterable<Path>)paths.sorted(Comparator.reverseOrder())::iterator)Files.delete(p);}}
        System.out.println("Lilac visual behavior checks passed: crosshair painting, visibility, fog, mouse motion and persistence");
    }
    private static void check(boolean condition,String text){if(!condition)throw new AssertionError(text);}
}
