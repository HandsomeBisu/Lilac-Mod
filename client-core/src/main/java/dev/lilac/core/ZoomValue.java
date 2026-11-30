package dev.lilac.core;

public enum ZoomValue {
    START("startZoomLevel",200,950,765,5,10,"%"),
    SENSITIVITY_MODE("sensitivityMode",0,"dynamic","static"),
    SENSITIVITY("staticMovementSensitivity",0,100,100,1,1,"%"),
    SCROLL_AMOUNT("scrollSensitivity",10,100,50,5,100,""),
    KEY_AMOUNT("keyZoomAmount",10,100,50,5,100,""),
    DURATION("duration",0,300,250,10,1,"ms"),
    EASING("smoothZoomEasing",0,"outQuint","outExpo","inOutQuad","inOutCirc","outElastic"),
    REQUIREMENT("spyglassRequirement",0,"none","inventory","hotbar","hand"),
    TEXTURE("spyglassTexture",0,"no_change","none","spyglass"),
    VOLUME("spyglassSoundVolume",1,100,80,1,1,"%");
    public final String id,unit;
    public final int min,max,initial,step,divisor;
    public final String[] choices;
    ZoomValue(String id,int min,int max,int initial,int step,int divisor,String unit){this.id=id;this.min=min;this.max=max;this.initial=initial;this.step=step;this.divisor=divisor;this.unit=unit;choices=new String[0];}
    ZoomValue(String id,int initial,String... choices){this.id=id;this.min=0;this.max=choices.length-1;this.initial=initial;step=divisor=1;unit="";this.choices=choices;}
    public String key(){return "lilac.zoom.value."+id;}
    public String format(int value){return (divisor==1?Integer.toString(value):new java.math.BigDecimal(value).divide(new java.math.BigDecimal(divisor)).stripTrailingZeros().toPlainString())+unit;}
}
