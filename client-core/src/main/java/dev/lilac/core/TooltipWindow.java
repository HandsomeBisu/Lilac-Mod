package dev.lilac.core;
/** Scroll bounds for oversized tooltips; rendering and input remain in the adapter. */
public final class TooltipWindow {
 private String identity;private int offset,total,limit=1;
 public void update(String key,int total,int limit){if(!java.util.Objects.equals(identity,key)){offset=0;identity=key;}this.total=Math.max(0,total);this.limit=Math.max(1,limit);offset=Math.min(offset,Math.max(0,this.total-this.limit));}
 public void scroll(double delta){offset=Math.max(0,Math.min(Math.max(0,total-limit),offset+(delta>0?-1:delta<0?1:0)));}
 public int first(){return offset;}public int end(){return Math.min(total,offset+limit);}
}
