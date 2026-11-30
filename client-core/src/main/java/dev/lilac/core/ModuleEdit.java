package dev.lilac.core;

import java.io.IOException;

/** Transient live module settings; intermediate values never reach disk. */
public final class ModuleEdit {
    private final ClientConfig config;
    private final HudModule module;
    private HudSettings target;
    private boolean dirty;
    private long changed;
    public ModuleEdit(ClientConfig config,HudModule module) {this.config=config;this.module=module;target=config.hud(module);}
    public HudSettings target(){return target;}
    public void change(HudSettings next,long now){if(next==target)return;target=next;dirty=true;changed=now;preview();}
    public void preview(){config.previewModule(module,target);}
    public void clear(){config.clearModulePreview(module);}
    public boolean ready(long now){return dirty && now-changed>=250;}
    public void save()throws IOException{if(dirty){config.setHud(module,target);dirty=false;}}
}
