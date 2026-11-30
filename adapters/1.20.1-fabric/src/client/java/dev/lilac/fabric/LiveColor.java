package dev.lilac.fabric;

import dev.lilac.core.*;
import java.io.IOException;

interface LiveColor {
    int color();
    void change(int rgb,long now);
    void save() throws IOException;
    boolean ready(long now);
    void preview(long now);
    void clear();
    default boolean transparentBackground(){return false;}

    static LiveColor style(HudStyleEdit edit,boolean text) {
        return new LiveColor(){
            public int color(){return text?edit.target().textColor:edit.target().backgroundColor;}
            public void change(int rgb,long now){HudStyle s=edit.target();edit.change(new HudStyle(s.opacity,text?rgb:s.textColor,text?s.backgroundColor:rgb,s.padding),now);}
            public void save()throws IOException{edit.save();}
            public boolean ready(long now){return edit.readyToSave(now);}
            public void preview(long now){edit.preview(now);}
            public void clear(){edit.clearPreview();}
            public boolean transparentBackground(){return !text && edit.target().opacity==0;}
        };
    }
    static LiveColor value(ModuleEdit edit,ModuleValue key) {
        return new LiveColor(){
            public int color(){return edit.target().value(key);}
            public void change(int rgb,long now){edit.change(edit.target().value(key,rgb),now);}
            public void save()throws IOException{edit.save();}
            public boolean ready(long now){return edit.ready(now);}
            public void preview(long now){edit.preview();}
            public void clear(){edit.clear();}
        };
    }
}
