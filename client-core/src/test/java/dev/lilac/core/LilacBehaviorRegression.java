package dev.lilac.core;

import java.nio.file.*;
import java.nio.charset.StandardCharsets;

final class LilacBehaviorRegression {
    static void run()throws Exception{
        LilacCombatState combat=new LilacCombatState();combat.attack(2,2.75,true,1000);combat.hurt(2,1,1100);check(combat.combo(1100)==1 && combat.reach(1100)==2.75,"Server damage confirms a combo and reach uses hit position");
        combat.hurt(1,1,1200);check(combat.combo(1200)==0,"Player damage breaks combo");combat.attack(3,3,true,1500);combat.hurt(2,1,1600);check(combat.combo(1600)==0,"Different entity damage does not count");combat.hurt(3,1,2100);check(combat.combo(2100)==0,"Late confirmation does not count");
        combat.attack(3,2,true,2200);combat.hurt(3,1,2300);check(combat.combo(4300)==0 && combat.reach(4300)==0,"Combat readouts expire after two seconds");
        LilacTpsState tps=new LilacTpsState();tps.reset(1000);check(tps.value(2000)==20,"TPS warm-up");tps.update(2000);tps.update(4000);check(tps.value(6000)==15,"Average packet-derived TPS");tps.update(4500);check(tps.value(6000)>15 && tps.value(6000)<=20,"TPS capped at 20");tps.reset(7000);check(tps.value(12000)==0,"Connection reset clears old TPS samples");
        check(LilacWorldRules.time(100,false,0,21600,64800)==0 && LilacWorldRules.time(0,false,0,21600,64800)==21000,"Time percentage endpoints");
        check(LilacWorldRules.time(100,true,21600,21600,64800)==0 && LilacWorldRules.time(100,true,64800,21600,64800)==12000 && LilacWorldRules.time(100,true,0,21600,64800)==18000,"Local-time day cycle segments");
        check(!LilacWorldRules.flash(-32768,300,20,10,true,5,0),"Infinite item lifetime does not flash");
        check(!LilacWorldRules.flash(100,300,20,10,true,5,0),"Young dropped item does not flash");
        check(LilacWorldRules.flash(5900,300,20,10,false,5,0) && !LilacWorldRules.flash(5900,300,20,10,false,5,10),"Configured flash alternates visibility");
        check(LilacWorldRules.flash(5999,300,20,10,true,5,4) && !LilacWorldRules.flash(5999,300,20,10,true,5,5),"Dynamic flash respects minimum period");
        LilacStopwatch watch=new LilacStopwatch();watch.startEnd(1000);watch.tick(2250);check(watch.text(2250,true).equals("00 : 01 . 250"),"Stopwatch tracks milliseconds");
        watch.pause(2250);check(watch.text(9000,true).equals("00 : 01 . 250"),"Pause excludes stopped time");watch.pause(9000);watch.tick(10000);check(watch.text(10000,true).equals("00 : 02 . 250"),"Resume continues timer");
        watch.reset(11000);check(watch.text(11000,false).equals("00 : 00"),"Reset starts from zero");watch.disconnect();check(watch.text(15000,false).equals("00 : 00"),"Session transition resets stopwatch");
        ItemInfoVisibility fade=new ItemInfoVisibility();check(fade.opacity(1000,true,15,false)==0,"Uninitialized item is hidden");
        fade.changed(1000);check(fade.opacity(2499,true,15,false)==1,"Item info waits 1.5 seconds");
        check(fade.opacity(2750,true,15,false)==0.5 && fade.opacity(3000,true,15,false)==0,"500ms linear fade");
        check(fade.opacity(9000,true,15,true)==1 && fade.opacity(9000,false,15,false)==1,"Alert and disabled fade remain visible");
        fade.changed(4000);check(fade.opacity(4000,true,0,false)==1 && fade.opacity(4500,true,0,false)==0,"Zero delay still fades");
        fade.reset();check(fade.opacity(9000,false,15,true)==0,"Disconnect clears item visibility");
        ZoomSettings z=ZoomSettings.defaults(true);check(z.value(ZoomValue.START)==765 && z.startFactor()==765*15.0/950 && z.duration==250,"reference start level and transition defaults");
        check(!z.option(ZoomOption.SMOOTH_MOVEMENT) && z.option(ZoomOption.SCROLL) && z.option(ZoomOption.SMOOTH_SCROLL),"reference scroll and movement defaults");
        LilacZoomState state=new LilacZoomState();state.update(true,z,1000);
        check(state.factor(1000)==1 && near(state.factor(1250),z.startFactor()),"Zoom entry reaches original start factor");
        double first=state.factor(1125);check(first>1 && first<z.startFactor(),"Opening transition has intermediate values");
        check(state.scroll(1,z,1300),"Active wheel input is consumed");state.frame(z,1425);check(near(state.factor(1425),z.startFactor()+0.5),"Wheel adds 0.5 rather than multiplying magnification");
        check(state.scroll(-1000,z.option(ZoomOption.SMOOTH_SCROLL,false),1500) && state.factor(1500)==1,"Wheel clamps to 1x");
        state.key(1,z,1501);check(near(state.factor(1501),1.5),"Dedicated zoom key adds configured amount");
        check(!state.scroll(1,z.option(ZoomOption.SCROLL,false),1502),"Disabled wheel zoom leaves scroll to vanilla");
        state.update(false,z,1600);check(!state.active() && state.factor(1850)==1,"Release eases back to vanilla");
        check(!state.scroll(1,z,1900),"Inactive zoom does not consume wheel input");
        state.update(true,z.option(ZoomOption.SMOOTH_ZOOM,false),2000);check(near(state.factor(2000),z.startFactor()),"Disabled smooth zoom applies immediately");
        state.reset();check(state.factor(3000)==1 && !state.active(),"Focus/menu reset clears zoom");
        for(int curve=0;curve<5;curve++){
            check(LilacZoomState.ease(curve,0)==0 && LilacZoomState.ease(curve,1)==1,"All easing endpoints");
            for(int i=1;i<100;i++){double v=LilacZoomState.ease(curve,i/100.0);check(v>=0 && v<=1 && Double.isFinite(v),"Bounded finite FOV easing");}
        }
        Path dir=Files.createTempDirectory("lilac-behavior");Path file=dir.resolve("lilac.properties");
        try{
            Files.write(file,"schema=1\nzoom.enabled=true\nzoom.factor=4\nzoom.duration=150\n".getBytes(StandardCharsets.UTF_8));
            ClientConfig c=ClientConfig.load(file);check(Math.abs(c.zoom().startFactor()-4)<0.01 && c.zoom().option(ZoomOption.SMOOTH_MOVEMENT),"Old Lilac zoom keeps magnification and smooth mouse");
            ZoomSettings options=z.value(ZoomValue.START,800).value(ZoomValue.SENSITIVITY_MODE,1).value(ZoomValue.REQUIREMENT,3).value(ZoomValue.TEXTURE,2).value(ZoomValue.SCROLL_AMOUNT,75).value(ZoomValue.EASING,4).option(ZoomOption.SOUNDS,true);
            c.setZoom(options);c.setEnabled(ClientModule.ZOOM,false);c.setEnabled(ClientModule.ZOOM,true);c=ClientConfig.load(file);
            for(ZoomValue key:ZoomValue.values())check(c.zoom().value(key)==options.value(key),"Toggling and reload preserve "+key.id);
            for(ZoomOption key:ZoomOption.values())check(c.zoom().option(key)==options.option(key),"Boolean setting survives reload");
            HudSettings item=HudModule.ITEM_INFO.defaults().enabled(true).option(HudOption.ITEM_CONTAINER,false).option(HudOption.ITEM_ALERT,true).value(ModuleValue.ITEM_FADE_DELAY,33).value(ModuleValue.ITEM_COUNT_COLOR,0xABCDEF);
            c.setHud(HudModule.ITEM_INFO,item);c=ClientConfig.load(file);check(c.hud(HudModule.ITEM_INFO).value(ModuleValue.ITEM_COUNT_COLOR)==0xABCDEF && c.hud(HudModule.ITEM_INFO).value(ModuleValue.ITEM_FADE_DELAY)==33 && c.hud(HudModule.ITEM_INFO).option(HudOption.ITEM_ALERT),"New item settings survive restart");
        }finally{Files.deleteIfExists(file);Files.delete(dir);}
        System.out.println("Lilac reference behavior checks passed: metadata fade, additive zoom, easing, defaults, migration and persistence");
    }
    private static boolean near(double a,double b){return Math.abs(a-b)<0.000001;}
    private static void check(boolean value,String why){if(!value)throw new AssertionError(why);}
}
