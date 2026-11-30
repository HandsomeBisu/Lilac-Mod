package dev.lilac.fabric;
import dev.lilac.core.*;
import java.util.*;
import java.nio.file.Path;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;
import net.fabricmc.loader.api.FabricLoader;
final class PresetScreen extends DetailScreen {
 private final Screen parent;private final ClientConfig config;private final HudPresets presets=new HudPresets(FabricLoader.getInstance().getConfigDir().resolve("lilac-presets"));
 private List<Map.Entry<String,String>> items=List.of();private String selected,name="";private TextFieldWidget field;private String error="";
 PresetScreen(Screen parent,ClientConfig config){super(Text.literal("HUD 프리셋"));this.parent=parent;this.config=config;}
 private void action(int i){try{String n=field.getText();switch(i){case 0:selected=presets.save(n,config);break;case 1:if(selected!=null)presets.apply(selected,config);break;case 2:if(selected!=null)presets.rename(selected,n);break;case 3:if(selected!=null)selected=presets.copy(selected,n);break;case 4:if(selected!=null){presets.delete(selected);selected=null;}break;}error="";}catch(Exception e){error="프리셋 작업 실패: 이름과 파일 상태를 확인하세요.";LilacClient.LOG.error("Preset operation failed",e);}name=field.getText();clearAndInit();}
 protected void init(){try{items=new ArrayList<>(presets.list().entrySet());}catch(Exception e){error="프리셋 목록을 읽을 수 없습니다.";}initDetails(5+items.size(),true);backButton();field=new TextFieldWidget(textRenderer,detail.panel.x+12,detail.panel.y+36,detail.panel.width-24,20,Text.literal("프리셋 이름"));field.setDrawsBackground(false);field.setMaxLength(64);field.setPlaceholder(Text.literal("프리셋 이름 입력"));field.setText(name);field.setChangedListener(s->name=s);addDrawableChild(field);
 for(int i=firstEntry();i<endEntry();i++){final int index=i;if(i<5){var b=button(controlX(i),controlY(i),controlWidth(),entryLabel(i),()->action(index));b.active=i==0||selected!=null;}else{var item=items.get(i-5);button(controlX(i),controlY(i),controlWidth(),Text.literal(item.getValue()),item.getKey().equals(selected),()->{selected=item.getKey();name=item.getValue();clearAndInit();});}}}
 protected Text entryLabel(int i){return Text.literal(i<5?new String[]{"현재 HUD 저장","선택 프리셋 불러오기","이름 변경","복사","삭제"}[i]:"저장된 프리셋");}
 protected void renderFooter(DrawContext d){if(!error.isEmpty())footerError(d,Text.literal(error));}
 public void close(){client.setScreen(parent);}
}
