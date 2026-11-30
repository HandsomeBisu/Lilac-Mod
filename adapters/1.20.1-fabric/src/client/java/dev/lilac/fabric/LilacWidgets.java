package dev.lilac.fabric;

import dev.lilac.ui.SettingsLayout;
import java.util.function.IntConsumer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.text.Text;
import net.minecraft.util.Util;
import net.minecraft.util.math.ColorHelper;

/** Controls shared by Lilac module detail screens. */
final class LilacWidgets {
    private LilacWidgets() {}

    static void surface(DrawContext draw, int x, int y, int width, int height, int color) {
        RoundedSurface.fill(draw,x,y,width,height,Math.min(10,Math.min(width,height)/2f),color);
    }

    static class Button extends ButtonWidget {
        private boolean selected;
        private long frame = Util.getMeasuringTimeMs();
        private float hover;

        Button(int x, int y, int width, int height, Text text, boolean selected, PressAction action) {
            super(x, y, width, height, text, action, message -> message.get());
            this.selected = selected;
        }

        @Override
        public void renderButton(DrawContext draw, int mx, int my, float delta) {
            long now = Util.getMeasuringTimeMs();
            float step = Math.min(1f, (now - frame) / 110f);
            frame = now;
            hover += Math.max(-step, Math.min(step, (isSelected() ? 1f : 0f) - hover));
            int background = selected ? SettingsLayout.MENU_ACCENT : 0xFF28242F;
            int color = ColorHelper.Argb.lerp(hover * 0.22f, background, SettingsLayout.ACCENT);
            surface(draw, getX(), getY(), getWidth(), getHeight(), color);

            var font = LilacFonts.renderer();
            String caption = font.trimToWidth(getMessage().getString(), Math.max(0, getWidth() - 8));
            draw.drawText(font, caption, getX() + (getWidth() - font.getWidth(caption)) / 2,
                    getY() + (getHeight() - font.fontHeight) / 2, SettingsLayout.TEXT, false);
        }
    }

    static final class Toggle extends Button {
        private final java.util.function.BooleanSupplier state;
        private float displayed;
        private long tick=Util.getMeasuringTimeMs();
        Toggle(int x,int y,Text label,java.util.function.BooleanSupplier state,Runnable action){
            super(x,y,36,20,label,false,b->action.run());this.state=state;displayed=state.getAsBoolean()?1:0;
        }
        @Override public void renderButton(DrawContext draw,int mx,int my,float delta){
            long now=Util.getMeasuringTimeMs();displayed+=((state.getAsBoolean()?1:0)-displayed)*(1-(float)Math.exp(-Math.max(0,now-tick)/55.0));tick=now;
            int x=getX(),y=getY()+2;surface(draw,x,y,36,16,ColorHelper.Argb.lerp(displayed,0xFF48414F,SettingsLayout.MENU_ACCENT));
            surface(draw,x+2+Math.round(20*displayed),y+2,12,12,0xFFF0EAF5);
            setMessage(Text.translatable(state.getAsBoolean()?"options.on":"options.off"));
        }
    }

    static class Slider extends SliderWidget {
        private final int minimum, maximum, step;
        private final String unit;
        private final Text label;
        private final IntConsumer commit;
        private final IntConsumer preview;
        private int saved;
        private boolean dragging;
        private double displayed;
        private long frame = Util.getMeasuringTimeMs();

        Slider(int x, int y, int width, Text label, int minimum, int maximum, int step,
               int initial, String unit, IntConsumer commit) {
            this(x, y, width, label, minimum, maximum, step, initial, unit, value -> {}, commit);
        }

        Slider(int x, int y, int width, Text label, int minimum, int maximum, int step,
               int initial, String unit, IntConsumer preview, IntConsumer commit) {
            super(x, y, width, 22, Text.empty(), (initial - minimum) / (double)(maximum - minimum));
            this.minimum = minimum;
            this.maximum = maximum;
            this.step = step;
            this.label = label;
            this.unit = unit;
            this.commit = commit;
            this.preview = preview;
            saved = initial;
            displayed = value;
            updateMessage();
        }

        int current() {
            return Math.min(maximum, minimum + (int)Math.round(value * (maximum - minimum) / step) * step);
        }

        protected String formattedValue(){return current()+unit;}

        @Override protected void updateMessage() {
            if (label != null) setMessage(label.copy().append(" " + current() + unit));
        }

        @Override protected void applyValue() { updateMessage(); if (preview != null) preview.accept(current()); }

        private void save() {
            int next = current();
            if (next != saved) {
                saved = next;
                commit.accept(next);
            }
        }

        @Override
        public void onRelease(double mx, double my) {
            super.onRelease(mx, my);
            dragging = false;
            save();
        }

        @Override
        public boolean keyPressed(int key, int scan, int modifiers) {
            if (key == org.lwjgl.glfw.GLFW.GLFW_KEY_LEFT || key == org.lwjgl.glfw.GLFW.GLFW_KEY_RIGHT) {
                int next = Math.max(minimum, Math.min(maximum,
                        current() + (key == org.lwjgl.glfw.GLFW.GLFW_KEY_LEFT ? -step : step)));
                value = (next - minimum) / (double)(maximum - minimum);
                updateMessage();
                preview.accept(current());
                save();
                return true;
            }
            boolean handled = super.keyPressed(key, scan, modifiers);
            if (handled) save();
            return handled;
        }

        @Override
        public void renderButton(DrawContext draw, int mx, int my, float delta) {
            int x = getX(), y = getY(), end = x + getWidth();
            var font = LilacFonts.renderer();
            surface(draw, x, y + 3, 43, 16, 0xFF302B38);
            String number = formattedValue();
            draw.drawText(font, number, x + (43 - font.getWidth(number)) / 2, y + 7, SettingsLayout.TEXT, false);
            int start = x + 52;
            long now = Util.getMeasuringTimeMs();
            double target = dragging ? value : (current() - minimum) / (double)(maximum - minimum);
            double blend = 1 - Math.exp(-(now - frame) / 65.0);
            frame = now;
            displayed = dragging ? target : displayed + (target - displayed) * blend;
            int knob = start + (int)Math.round((end - start - 6) * displayed);
            surface(draw, start, y + 10, end - 3 - start, 2, 0xFF48404F);
            surface(draw, start, y + 10, knob + 3 - start, 2, SettingsLayout.MENU_ACCENT);
            surface(draw, knob - 1, y + 6, 10, 10,
                    isSelected() ? 0xFFE5D4FB : SettingsLayout.ACCENT);

        }

        // SliderWidget's pointer mapping covers the whole control. Reserve the value box.
        @Override
        public void onClick(double mx, double my) {
            dragging = true;
            setFromMouse(mx);
        }

        @Override
        protected void onDrag(double mx, double my, double dx, double dy) {
            setFromMouse(mx);
        }

        private void setFromMouse(double mx) {
            int start = getX() + 52;
            value = Math.max(0, Math.min(1, (mx - start - 3) / Math.max(1, getWidth() - 58)));
            updateMessage();
            preview.accept(current());
        }

        void setCurrent(int next) {
            value = (next - minimum) / (double)(maximum - minimum);
            saved = next;
            updateMessage();
        }

        void flush() { save(); }
    }
}






