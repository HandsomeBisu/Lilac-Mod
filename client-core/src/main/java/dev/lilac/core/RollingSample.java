package dev.lilac.core;

public final class RollingSample {
    private final double[] values;
    private int next,count;
    private double sum;
    public RollingSample(int window){if(window<1 || window>100)throw new IllegalArgumentException();values=new double[window];}
    public double add(double value){
        if(!Double.isFinite(value) || value<0)return count==0?Double.NaN:sum/count;
        if(count==values.length)sum-=values[next];else count++;
        values[next]=value;sum+=value;next=(next+1)%values.length;return sum/count;
    }
}
