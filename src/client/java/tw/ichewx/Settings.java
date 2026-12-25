package tw.ichewx;

import com.google.gson.*;
import java.util.*;
import java.util.concurrent.*;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.client.gui.widget.*;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import static org.lwjgl.glfw.GLFW.*;

/** Vanilla controls. All option changes are isolated until the atomic save succeeds. */
final class Settings extends Screen {
    private static final String[] TABS={"general","candidates","appearance","keys","decode","words","compat","advanced"};
    private static final String[][] KEYS={
        {"enabled","mode","shift","remember","autoCommand","wide"},
        {"vertical","page","follow","below","scale","gap"},
        {"theme","color","opacity","animations","reduceMotion"},
        {"settingsKey","decodeKey","retry"},
        {"ai","base","model","keyEnv","timeout","count","context","output","history","decisions","test","pause","clearHistory","view"},
        {"memory","privateMode","export","import","clearWords","browse"},
        {"chat","anvil","creative","names","signs","detected"},
        {"safe","reload","latency","diagnosis"}
    };
    private static final String[] STATES={"local","waiting","reserved","ai","timeoutError"};
    private static final List<String> SAMPLE=List.of("我要去挖礦","我也去挖礦","我要去挖坑");
    private static final JsonObject DEFAULTS=new Options().tree();
    private final Screen parent;
    private final IChewX app=IChewX.INSTANCE;
    private final Overlay overlay=new Overlay();
    private JsonObject draft=app.options.tree();
    private int tab,first,scroll,visible,preview,left,right,top;
    private boolean saving,confirm,browse,historyView,discardConfirm;
    private String query="",recording="",message="";
    private JsonObject applied=app.options.tree();
    private TextFieldWidget search;
    private List<String> filtered=List.of();
    private final List<Runnable> labels=new ArrayList<>();
    private DrawContext draw;
    Settings(Screen parent) { super(Text.literal("iChewX")); this.parent=parent; }
    private static Text tr(String key) { return Text.translatable("ichewx."+key); }
    private static String t(String key) { return tr(key).getString(); }
    private Options options() { return Options.from(draft); }
    private boolean dirty(){return !draft.equals(applied);}
    private ButtonWidget button(int x,int y,int w,Text text,Runnable action) {
        return addDrawableChild(ButtonWidget.builder(text,b->{if(!saving) action.run();}).dimensions(x,y,w,18).build());
    }
    private void refresh() { clearAndInit(); }
    private void chooseTab(int i) {
        tab=i; scroll=0; query=""; recording=""; message=""; confirm=browse=historyView=false; refresh();
    }
    @Override protected void init() {
        labels.clear();
        left=Math.max(8,(width-520)/2); right=width-left;
        int space=right-left;
        int tabs=Math.clamp((space-40)/60,3,TABS.length);
        first=Math.clamp(first,0,TABS.length-tabs);
        int tw=(space-40)/tabs;
        button(left,24,18,Text.literal("‹"),()->{first--;refresh();}).active=first>0;
        for(int i=first;i<first+tabs;i++) {
            int id=i;
            var label=tr(TABS[i]).copy(); if(i==tab) label.withColor(0x84e6c1);
            button(left+20+(i-first)*tw,24,tw-1,label,()->chooseTab(id));
        }
        button(right-18,24,18,Text.literal("›"),()->{first++;refresh();}).active=first+tabs<TABS.length;
        search=new TextFieldWidget(textRenderer,left+1,47,space-112,16,tr("search"));
        search.setMaxLength(64); search.setPlaceholder(tr(browse?"searchWords":"search")); search.setText(query);
        search.setChangedListener(s->{
            if(query.equals(s)) return;
            query=s; scroll=0; refresh(); setInitialFocus(search);
        });
        addDrawableChild(search);
        button(right-108,46,22,Text.literal("×"),()->{query="";scroll=0;refresh();}).setTooltip(Tooltip.of(tr("clear")));
        if(browse || historyView) button(right-84,46,84,tr("back"),()->chooseTab(tab));
        else button(right-84,46,84,tr("resetSearch"),()->{query="";scroll=0;refresh();});
        top=69;
        int reserve=(tab==1 || tab==2)?Math.min(96,Math.max(58,height-172)):0;
        visible=Math.max(1,(height-top-reserve-48)/21);
        int total;
        if(browse) {
            var words=app.lexicon.search(query); total=words.size(); clamp(total);
            for(int i=scroll;i<Math.min(total,scroll+visible);i++) {
                var row=words.get(i); int y=top+(i-scroll)*21;
                label(y,row.raw()+"  →  "+row.value()+"  ×"+row.uses(),right-124);
                button(right-118,y,57,tr(row.pinned()?"unpin":"pin"),()->operation(app.lexicon.update(row,false)));
                button(right-59,y,59,tr("delete"),()->operation(app.lexicon.update(row,true)));
            }
        } else if(historyView) {
            var chat=app.history.snapshot(app.options); total=chat.size(); clamp(total);
            for(int i=scroll;i<Math.min(total,scroll+visible);i++) label(top+(i-scroll)*21,chat.get(i),right-6);
        } else {
            filtered=Arrays.stream(KEYS[tab]).filter(k->(t(k)+" "+k).toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT))).toList();
            total=filtered.size(); clamp(total);
            for(int i=scroll;i<Math.min(total,scroll+visible);i++) row(filtered.get(i),top+(i-scroll)*21);
        }
        int by=height-45;
        button(right-42,by,20,Text.literal("▲"),()->{scroll--;refresh();}).active=scroll>0;
        button(right-20,by,20,Text.literal("▼"),()->{scroll++;refresh();}).active=scroll+visible<total;
        int n=space/4;
        if(discardConfirm) {
            button(left,height-22,space/2-2,tr("keepEditing"),()->{discardConfirm=false;message="";refresh();});
            button(left+space/2,height-22,space/2,tr("discard"),()->client.setScreen(parent));
        } else {
            button(left,height-22,n-2,tr("defaults"),()->{draft=new Options().tree();message=t("unsaved");refresh();});
            button(left+n,height-22,n-2,Text.translatable("gui.cancel"),this::close);
            button(left+n*2,height-22,n-2,tr("apply"),()->save(false));
            button(left+n*3,height-22,n,Text.translatable("gui.done"),()->save(true));
        }
        if((tab==1 || tab==2) && !discardConfirm) {
            int y0=top+21*visible;
            button(right-112,y0+2,107,Text.literal(t("previewState")+": "+t(STATES[preview])),()->{preview=(preview+1)%STATES.length;refresh();});
        }
    }
    private void clamp(int total) { scroll=Math.clamp(scroll,0,Math.max(0,total-visible)); }
    private void label(int y,String name,int until) {
        labels.add(()->draw.drawText(textRenderer,textRenderer.trimToWidth(name,until-left-6),left+5,y+5,0xffe6e9ec,false));
    }
    private void row(String key,int y) {
        int w=Math.min(218,(right-left)/2), x=right-w-23;
        if(!draft.has(key)) {
            String info=switch(key) {
                case "latency" -> app.lastKeyUs+" μs / "+app.firstFrameUs+" μs / "+app.lastApiMs+" ms";
                case "diagnosis" -> app.backend;
                case "detected" -> String.join(", ",List.of("modmenu","sodium","iris","voxy","imblocker","inlineime","malilib").stream().filter(FabricLoader.getInstance()::isModLoaded).toList());
                default -> null;
            };
            if(info!=null) {label(y,t(key)+"  ·  "+(info.isEmpty()?"—":info),right);return;}
            boolean danger=key.equals("clearWords") || key.equals("import") || key.equals("export");
            button(left,y,right-left,tr(danger && confirm && message.equals(t(key))?"confirm":key.equals("pause") && app.history.paused?"resume":key),()->{
                if(danger && !(confirm && message.equals(t(key)))) { confirm=true; message=t(key);refresh();return; }
                confirm=false; action(key);
            });
            return;
        }
        label(y,t(key),x-3);
        var v=draft.getAsJsonPrimitive(key);
        ClickableWidget widget;
        if(key.equals("page")) {
            int value=v.getAsInt(),unit=Math.max(28,w-48);
            var minus=button(x,y,23,Text.literal("−"),()->{draft.addProperty(key,Math.max(1,value-1));refresh();});
            minus.active=value>1;minus.setTooltip(Tooltip.of(tr("decrease")));
            var edit=new TextFieldWidget(textRenderer,x+25,y+1,unit-4,16,tr(key));edit.setText(Integer.toString(value));edit.setTextPredicate(q->q.matches("[1-9]?"));
            edit.setChangedListener(q->{if(!q.isEmpty())draft.addProperty(key,Math.clamp(Integer.parseInt(q),1,9));});addDrawableChild(edit);
            var plus=button(x+unit+23,y,23,Text.literal("+"),()->{draft.addProperty(key,Math.min(9,value+1));refresh();});
            plus.active=value<9;plus.setTooltip(Tooltip.of(tr("increase")));widget=edit;
        } else if(v.isBoolean()) {
            var label=tr(v.getAsBoolean()?"on":"off").copy(); if(v.getAsBoolean()) label.withColor(0x84e6c1);
            widget=button(x,y,w,label,()->{draft.addProperty(key,!v.getAsBoolean());refresh();});
        } else if(Options.CHOICES.containsKey(key)) {
            var choices=Options.CHOICES.get(key);
            widget=button(x,y,w,tr(v.getAsString()),()->{
                String next=choices.get((choices.indexOf(v.getAsString())+1)%choices.size());
                draft.addProperty(key,next); if(key.equals("history")) message=t("disclosure"); refresh();
            });
        } else if(key.endsWith("Key")) {
            int code=v.getAsInt();
            String name=code==0?t("off"):code==GLFW_KEY_TAB?"Tab":"F"+(code-GLFW_KEY_F1+1);
            widget=button(x,y,w,Text.literal(recording.equals(key)?t("press"):name),()->{recording=key;refresh();});
        } else {
            var edit=new TextFieldWidget(textRenderer,x+1,y+1,w-2,16,tr(key));
            edit.setMaxLength(key.equals("base")?384:128); edit.setText(v.getAsString());
            if(v.isNumber()) edit.setTextPredicate(s->s.matches("[0-9]{0,6}"));
            edit.setChangedListener(s->{if(v.isNumber()) draft.addProperty(key,s.isEmpty()?0:Integer.parseInt(s)); else draft.addProperty(key,s);});
            widget=addDrawableChild(edit);
        }
        String help="ichewx.hint."+key;
        var range=Options.RANGES.get(key);
        widget.setTooltip(Tooltip.of(Text.translatableWithFallback(help,t(key)+(range==null?"":" · "+range[0]+"–"+range[1]))));
        button(right-20,y,20,Text.literal("↺"),()->{draft.add(key,DEFAULTS.get(key));recording="";refresh();}).setTooltip(Tooltip.of(tr("reset")));
    }
    private void action(String key) {
        switch(key) {
            case "test" -> {
                Options o=options(); if(!o.invalid().isEmpty() || !o.ai) { message=t("check");return; }
                long start=System.nanoTime(); saving=true;message=t("waiting");
                app.decoder.request(o,"ㄅㄚ",List.of(),List.of()).whenCompleteAsync((r,e)->{
                    saving=false; message=t(e==null?"success":"error")+" · "+(System.nanoTime()-start)/1_000_000+" ms";
                },client);
            }
            case "pause" -> {app.history.paused=!app.history.paused; refresh();}
            case "clearHistory" -> {app.history.clear();message=t("success");}
            case "view" -> {historyView=true;query="";scroll=0;message=app.history.trimmed?t("trimmed"):"";refresh();}
            case "browse" -> {browse=true;query="";scroll=0;operation(app.lexicon.load());}
            case "export" -> operation(app.lexicon.exportFile(app.dir.resolve("backup.json")));
            case "import" -> operation(app.lexicon.importFile(app.dir.resolve("backup.json")));
            case "clearWords" -> operation(app.lexicon.clear());
            case "reload" -> { saving=true;app.reload().whenCompleteAsync((o,e)->{
                saving=false;if(e==null)draft=o.tree();message=t(e==null?"success":"badConfig");refresh();
            },client); }
        }
    }
    private void operation(CompletableFuture<Void> f) {
        saving=true; f.whenCompleteAsync((r,e)->{saving=false;message=t(e==null?"success":"database");refresh();},client);
    }
    private void save(boolean done) {
        var value=options(); String key=value.invalid();
        if(!key.isEmpty()) {
            for(int i=0;i<KEYS.length;i++) if(Arrays.asList(KEYS[i]).contains(key)) { chooseTab(i); scroll=Arrays.asList(KEYS[i]).indexOf(key);break; }
            message=t("invalid")+t(key); refresh();return;
        }
        saving=true;
        app.save(value).whenCompleteAsync((r,e)->{
            saving=false;
            if(e!=null) {message=t("badConfig");return;}
            app.apply(value); applied=value.tree(); message=t("success");
            if(done && client.currentScreen==this) close();
        },client);
    }
    @Override public boolean keyPressed(KeyInput key) {
        if(!recording.isEmpty()) {
            int k=key.key();
            if(k==GLFW_KEY_ESCAPE) recording="";
            else if(k>=GLFW_KEY_F1 && k<=GLFW_KEY_F25 || recording.equals("decodeKey") && (k==GLFW_KEY_TAB || k==GLFW_KEY_DELETE)) {
                draft.addProperty(recording,k==GLFW_KEY_DELETE?0:k); recording="";
            }
            refresh();return true;
        }
        if(key.key()==GLFW_KEY_PAGE_UP || key.key()==GLFW_KEY_PAGE_DOWN) {scroll+=key.key()==GLFW_KEY_PAGE_UP?-visible:visible;refresh();return true;}
        return super.keyPressed(key);
    }
    @Override public boolean mouseScrolled(double x,double y,double horizontal,double vertical) {
        if(y<44) first-=Math.signum(vertical); else scroll-=Math.signum(vertical);
        refresh(); return true;
    }
    @Override public void render(DrawContext g,int x,int y,float delta) {
        draw=g;
        g.fill(left-4,3,right+4,height,0xef171a1f);
        g.fill(left-4,3,right+4,4,0xff84e6c1);
        g.drawText(textRenderer,title,left,10,0xff84e6c1,false);
        g.drawText(textRenderer,tr(TABS[tab]),left+50,10,0xffffffff,false);
        if(dirty())g.drawText(textRenderer,Text.literal("● ").append(tr("unsaved")),left+Math.min(140,(right-left)/3),10,0xffffd670,false);
        int infoLimit=Math.max(48,(right-left)/2-10);
        String info=textRenderer.trimToWidth(app.backend,infoLimit,true);
        int infoX=right-textRenderer.getWidth(info);
        g.drawText(textRenderer,info,infoX,10,0xffabb6bc,false);
        boolean backendTooltip=!info.equals(app.backend) && x>=infoX && x<=right && y>=6 && y<=22;
        int tabCount=Math.clamp((right-left-40)/60,3,TABS.length);int tabWidth=(right-left-40)/tabCount;
        int activeX=left+20+(tab-first)*tabWidth;
        if(tab>=first&&tab<first+tabCount)g.fill(activeX,42,activeX+tabWidth-1,44,options().accent());
        for(int i=0;i<visible;i++) g.fill(left,top+i*21,right,top+i*21+18,i%2==0?0xff252931:0xff20242b);
        for(Runnable label:labels) label.run();
        String note=message;
        if(note.isEmpty()) note=app.lexicon.failed?t("database"):!app.problem.isEmpty()?t(app.problem):t("help."+TABS[tab]);
        g.drawText(textRenderer,textRenderer.trimToWidth(note,right-left-46),left,height-39,0xffced9df,false);
        super.render(g,x,y,delta);
        if(tab==1 || tab==2) {
            Options o=options();
            if(o.invalid().isEmpty()) {
                int y0=top+21*visible,h=height-46-y0;
                g.fill(left,y0,right,height-46,0xff111419);g.fill(left,y0,right,y0+1,0xff454b54);
                g.drawText(textRenderer,tr("previewTitle"),left+5,y0+4,o.accent(),false);
                String state=t(STATES[preview]);
                g.enableScissor(left,y0+18,right,height-46);g.getMatrices().pushMatrix();g.getMatrices().translate(left,y0+18);
                float fit=Math.max(.25f,Math.min(1f,(h-21f)/(o.vertical?64:40)*100/o.scale));g.getMatrices().scale(fit,fit);
                int ph=Math.max(70,(int)((h-18)/fit));
                overlay.draw(g,textRenderer,(int)((right-left)/fit),ph,10,ph-3,null,-1,-1,"ㄨㄧㄑㄨㄎ",5,STATES[preview],SAMPLE,0,false,o,System.nanoTime());
                g.getMatrices().popMatrix();g.disableScissor();
            }
        }
        if(backendTooltip)g.drawTooltip(textRenderer,Text.literal(app.backend),x,y);
        draw=null;
    }
    @Override public void close() {
        if(saving)return;
        if(dirty()&&!discardConfirm){discardConfirm=true;message=t("unsaved")+" · "+t("discard");refresh();return;}
        client.setScreen(parent);
    }
}
