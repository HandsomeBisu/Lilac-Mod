package dev.lilac.core;

import dev.lilac.ui.DetailLayout;
import dev.lilac.ui.SettingsLayout;
import java.util.HashSet;
import java.util.Set;

final class DetailLayoutRegression {
    static void run() {
        int[][] sizes = {{320,240},{480,320},{854,480},{960,540},{1920,1080}};
        for (int[] size : sizes) for (boolean tabs : new boolean[]{false,true}) for (int count : new int[]{0,1,2,3,5,19,43,100}) {
            DetailLayout grid = new DetailLayout(size[0],size[1],count,tabs);
            SettingsLayout list = new SettingsLayout(size[0],size[1]);
            check(grid.panel.x==list.x && grid.panel.y==list.y && grid.panel.width==list.width && grid.panel.bottom==list.bottom,"Same list bounds");
            check(grid.cellWidth-16>=100,"Usable slider width at maximum GUI scale");
            Set<Integer> seen=new HashSet<>();
            for (int row=0;row<=grid.maximumRow;row++) {
                check(grid.firstEntry(row)%2==0,"Scroll by complete two-column rows");
                for (int entry=grid.firstEntry(row);entry<grid.endEntry(row,count);entry++) {
                    seen.add(entry);int x=grid.cellX(entry),y=grid.cellY(entry,row);
                    check(x>=list.x+12 && x+grid.cellWidth<=list.x+list.width-20,"Cell stays inside panel and scrollbar");
                    check(y>=grid.contentTop && y+DetailLayout.TILE_HEIGHT<=grid.footerY-6,"Cell clears footer");
                    if(entry%2==0 && entry+1<grid.endEntry(row,count)) {
                        check(grid.cellY(entry+1,row)==y,"Pair shares row");
                        check(x+grid.cellWidth<grid.cellX(entry+1),"Columns do not overlap");
                    }
                }
            }
            check(seen.size()==count,"Odd final entry remains reachable");
            check(grid.clampRow(-100)==0 && grid.clampRow(10000)==grid.maximumRow,"Resize clamps scroll");
            check(grid.rowAtPointer(-1000,0)==0 && grid.rowAtPointer(100000,0)==grid.maximumRow,"Scrollbar endpoints");
            for(int row=0;row<=grid.maximumRow;row++) {
                double grab=grid.thumbHeight()/2.0;
                double y=grid.contentTop+(grid.trackHeight-grid.thumbHeight())*row/(double)Math.max(1,grid.maximumRow)+grab;
                check(grid.rowAtPointer(y,grab)==row,"Thumb dragging preserves grab offset");
            }
        }
        System.out.println("Lilac detail layout checks passed: shared bounds, two-column rows, resizing and scrollbar endpoints");
    }
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
}
