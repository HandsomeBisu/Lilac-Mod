package dev.lilac.core;

public enum ZoomOption {
    SCROLL("scrollZoom",true),SMOOTH_SCROLL("smoothScrollOut",true),
    SMOOTH_ZOOM("smoothZoom",true),SMOOTH_MOVEMENT("smoothMovement",false),
    SOUNDS("spyglassSounds",false);
    public final String id;
    public final boolean initial;
    ZoomOption(String id,boolean initial){this.id=id;this.initial=initial;}
    public String key(){return "lilac.zoom.option."+id;}
}
