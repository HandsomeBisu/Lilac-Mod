package dev.lilac.core;

import java.util.BitSet;

/** reference custom crosshair bitmap is exactly 15 by 15 pixels. */
public final class CrosshairPattern {
    public static final int SIZE=15;
    public static final CrosshairPattern EMPTY=new CrosshairPattern(new BitSet());
    private final BitSet pixels;
    private CrosshairPattern(BitSet data){pixels=(BitSet)data.clone();}
    public boolean pixel(int x,int y){return x>=0&&x<SIZE&&y>=0&&y<SIZE&&pixels.get(y*SIZE+x);}
    public int count(){return pixels.cardinality();}
    public CrosshairPattern line(int x0,int y0,int x1,int y1,boolean value){
        if(x0<0||x0>=SIZE||y0<0||y0>=SIZE||x1<0||x1>=SIZE||y1<0||y1>=SIZE)throw new IllegalArgumentException("Pixel outside pattern");
        BitSet next=(BitSet)pixels.clone();int dx=Math.abs(x1-x0),dy=-Math.abs(y1-y0),sx=x0<x1?1:-1,sy=y0<y1?1:-1,err=dx+dy;
        while(true){next.set(y0*SIZE+x0,value);if(x0==x1&&y0==y1)break;int e=2*err;if(e>=dy){err+=dy;x0+=sx;}if(e<=dx){err+=dx;y0+=sy;}}
        return new CrosshairPattern(next);
    }
    public String encode(){StringBuilder out=new StringBuilder();for(int i=pixels.nextSetBit(0);i>=0;i=pixels.nextSetBit(i+1)){if(out.length()>0)out.append(',');out.append(i);}return out.toString();}
    public static CrosshairPattern decode(String text){BitSet pixels=new BitSet();if(!text.isEmpty())for(String token:text.split(",",-1)){int index=Integer.parseInt(token);if(index<0||index>=SIZE*SIZE)throw new IllegalArgumentException("Invalid crosshair pixel");pixels.set(index);}return new CrosshairPattern(pixels);}
}
