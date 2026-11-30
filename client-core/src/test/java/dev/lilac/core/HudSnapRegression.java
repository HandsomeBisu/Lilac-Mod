package dev.lilac.core;

import dev.lilac.ui.HudSnapLayout;
import dev.lilac.ui.HudSnapLayout.Rect;
import java.util.*;

final class HudSnapRegression {
    static void run() {
        List<Rect> others=Arrays.asList(new Rect(80,60,40,30));
        position(HudSnapLayout.move(49,62,30,20,240,160,others),46,60,"Snap to left and top alignment");
        position(HudSnapLayout.move(121,62,30,20,240,160,others),124,60,"Snap to right");
        position(HudSnapLayout.move(82,39,30,20,240,160,others),80,36,"Snap above");
        position(HudSnapLayout.move(82,91,30,20,240,160,others),80,94,"Snap below");
        position(HudSnapLayout.move(36,62,30,20,240,160,others),36,62,"Pull beyond magnet threshold detaches");
        position(HudSnapLayout.move(-20,400,30,20,240,160,Collections.<Rect>emptyList()),0,140,"Screen bounds");
        HudSnapLayout.Result overlap=HudSnapLayout.move(90,65,30,20,240,160,others);
        check(overlap.valid && HudSnapLayout.clear(overlap.bounds,240,160,others),"Deep overlap resolved without moving neighbors");
        HudSnapLayout.Result crowded=HudSnapLayout.move(112,64,30,20,240,160,Arrays.asList(others.get(0),new Rect(128,60,40,30)));
        check(crowded.valid && HudSnapLayout.clear(crowded.bounds,240,160,Arrays.asList(others.get(0),new Rect(128,60,40,30))),"Multiple simultaneous collisions");
        check(!HudSnapLayout.move(0,0,20,20,30,30,Arrays.asList(new Rect(0,0,30,30))).valid,"No space reported explicitly");
        check(!HudSnapLayout.move(0,0,31,20,30,30,Collections.<Rect>emptyList()).valid,"Oversize does not create invalid placement");
        check(HudSnapLayout.move(0,0,20,20,30,30,Arrays.asList(new Rect(0,0,0,30))).valid,"Empty obstacles ignored");
        List<Rect> resizeOthers=Arrays.asList(new Rect(90,10,20,60));
        HudSnapLayout.Result resized=HudSnapLayout.resize(new Rect(20,20,40,20),40,20,200,false,false,200,120,resizeOthers);
        check(resized.valid && resized.percent==165 && resized.bounds.x==20 && resized.bounds.y==20 && resized.bounds.right()==86,"Growth stops at neighboring HUD and preserves opposite corner");
        HudSnapLayout.Result northwest=HudSnapLayout.resize(new Rect(60,60,40,20),40,20,200,true,true,200,120,Arrays.asList(new Rect(0,0,40,40)));
        check(northwest.valid && northwest.bounds.right()==100 && northwest.bounds.bottom()==80 && northwest.percent<200,"Northwest resize retains pivot");
        HudSnapLayout.Result shrunk=HudSnapLayout.resize(new Rect(20,20,40,20),40,20,50,false,false,200,120,Collections.<Rect>emptyList());
        check(shrunk.valid && shrunk.percent==50 && shrunk.bounds.width==20,"Minimum scale can shrink normally");
        Random random=new Random(20261115);
        for(int run=0;run<350;run++) {
            int sw=30,sh=24,w=2+random.nextInt(7),h=2+random.nextInt(7);List<Rect> blocks=new ArrayList<Rect>();
            for(int i=0;i<4;i++){int bw=2+random.nextInt(11),bh=2+random.nextInt(10);blocks.add(new Rect(random.nextInt(sw-bw+1),random.nextInt(sh-bh+1),bw,bh));}
            int x=random.nextInt(sw+12)-6,y=random.nextInt(sh+12)-6;
            HudSnapLayout.Result result=HudSnapLayout.move(x,y,w,h,sw,sh,blocks);
            boolean exists=false;
            for(int px=0;px<=sw-w;px++)for(int py=0;py<=sh-h;py++)if(HudSnapLayout.clear(new Rect(px,py,w,h),sw,sh,blocks))exists=true;
            check(result.valid==exists,"Candidate search agrees with exhaustive free-space search");
            if(result.valid){check(HudSnapLayout.clear(result.bounds,sw,sh,blocks),"Random collision/bounds invariant");HudSnapLayout.Result again=HudSnapLayout.move(x,y,w,h,sw,sh,blocks);check(again.bounds.x==result.bounds.x && again.bounds.y==result.bounds.y,"Stable deterministic placement");}
        }
        System.out.println("Lilac HUD snapping checks passed: four sides, alignment, detaching, multiple collisions, resize pivots, bounds and exhaustive randomized free-space search");
    }
    private static void position(HudSnapLayout.Result result,int x,int y,String message){check(result.valid && result.bounds.x==x && result.bounds.y==y,message);}
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
}
