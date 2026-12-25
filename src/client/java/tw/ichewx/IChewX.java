package tw.ichewx;

import com.mojang.brigadier.tree.ArgumentCommandNode;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.*;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.*;
import net.minecraft.client.input.*;
import net.minecraft.command.argument.MessageArgumentType;
import net.minecraft.network.message.MessageType;
import net.minecraft.resource.*;
import net.minecraft.util.Identifier;
import net.minecraft.text.Text;
import tw.ichewx.api.TextInputAdapter;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.*;
import static org.lwjgl.glfw.GLFW.*;

public final class IChewX implements ClientModInitializer {
    public static IChewX INSTANCE;
    private static final boolean TRACE=Boolean.getBoolean("ichewx.trace");
    private MinecraftClient mc;
    private Chewing engine;
    private Composition ime;
    private TextInputAdapter field;
    private Screen screen;
    private Object world;
    private final Overlay overlay=new Overlay();
    private final Map<Class<?>,Boolean> modes=new HashMap<>();
    private final ExecutorService configIO=Executors.newSingleThreadExecutor(Thread.ofPlatform().daemon().factory());
    final Decoder decoder=new Decoder();
    final History history=new History();
    final Path config=FabricLoader.getInstance().getConfigDir().resolve("ichewx.json");
    final Path dir=FabricLoader.getInstance().getGameDir().resolve("ichewx");
    final Lexicon lexicon=new Lexicon(dir.resolve("words.sqlite"));
    Options options=new Options();
    String backend="",problem="";
    long lastApiMs, lastKeyUs, firstFrameUs;
    private int shift,oldCursor,oldEnd;
    private boolean chinese,manual;
    private long session,screenId,fieldId,version,drawn=-1,keyTime;
    private String previous="";

    public void onInitializeClient() {
        INSTANCE=this;
        ResourceLoader.get(ResourceType.CLIENT_RESOURCES).registerReloader(Identifier.of("ichewx","font_metrics"),
            (SynchronousResourceReloader)manager->overlay.invalidate());
        ClientLifecycleEvents.CLIENT_STARTED.register(client->{
            mc=client;
            backend=switch(glfwGetPlatform()) {
                case GLFW_PLATFORM_WAYLAND -> "Wayland";
                case GLFW_PLATFORM_X11 -> "X11";
                default -> "GLFW";
            };
            try { apply(Options.load(config)); } catch(Exception e) { problem="badConfig"; }
            try {
                engine=new Chewing(dir);
                ime=new Composition(this::local);
                backend+=" · libchewing 0.13.1";
            } catch(Exception | LinkageError e) {
                backend+=" · "+Text.translatable("ichewx.unavailable").getString()+" ("+e.getClass().getSimpleName()+")";
                problem="native";
            }
            System.out.println("iChewX: "+backend);
        });
        ClientReceiveMessageEvents.CHAT.register((message,signed,sender,params,time)->{
            syncWorld();
            if(collect() && params.type().matchesKey(MessageType.CHAT) && params.targetName().isEmpty() && signed!=null && sender!=null &&
                signed.filterMask().isPassThrough() && signed.unsignedContent()==null && sender.id().equals(signed.getSender()) &&
                message.getString().contains(signed.getSignedContent())) history.add(sender.id(),signed.getSignedContent());
        });
        ClientTickEvents.END_CLIENT_TICK.register(c->{ if(mc!=null) { syncWorld(); if(field!=null) focus(); } });
        ClientLifecycleEvents.CLIENT_STOPPING.register(c->{
            detach(); decoder.close(); configIO.shutdown(); lexicon.close(); if(engine!=null) engine.close();
        });
    }
    void apply(Options value) {
        detach(); modes.clear(); history.clear(); options=value;
        if(options.memory && !options.privateMode && !options.safe) lexicon.load();
    }
    CompletableFuture<Void> save(Options value) {
        return CompletableFuture.runAsync(()->{try { value.save(config); } catch(Exception e){throw new CompletionException(e);}},configIO);
    }
    CompletableFuture<Options> reload() {
        return CompletableFuture.supplyAsync(()->{try { return Options.load(config); } catch(Exception e){throw new CompletionException(e);}},configIO);
    }
    private boolean collect() {
        return options.enabled && options.ai && !options.safe && !options.privateMode && !options.history.equals("off") && !history.paused;
    }
    private void syncWorld() {
        if(mc!=null && world!=mc.world) { detach(); world=mc.world; session++; history.clear(); history.paused=false; }
    }
    public void detach() {
        if(ime!=null) { if(ime.waiting()) decoder.cancel(); ime.clear(); ime.releaseEnter(); }
        field=null; screen=null; shift=0; previous=""; drawn=-1; manual=false;
    }
    private boolean focus() {
        if(ime==null) return false;
        syncWorld();
        Screen now=mc.currentScreen;
        TextInputAdapter next=mc.isWindowFocused() && mc.getOverlay()==null?Editors.find(now,options):null;
        if(next==null) { if(field!=null) detach(); return false; }
        if(screen!=now || field==null || next.identity()!=field.identity()) {
            detach(); field=next; screen=now; screenId++; fieldId++;
            chinese=modes.getOrDefault(now.getClass(),options.mode.equals("zhuyin"));
        }
        if(!previous.equals(field.text()) || field.cursor()!=oldCursor || field.end()!=oldEnd) {
            previous=field.text(); oldCursor=field.cursor(); oldEnd=field.end(); version++;
            if(ime.waiting()) { decoder.cancel(); ime.invalidate(target()); }
        }
        return true;
    }
    private Composition.Target target() {
        int remaining=field.limit()-field.text().length()+Math.abs(field.cursor()-field.end());
        return new Composition.Target(session,screenId,fieldId,version,field.cursor(),field.end(),remaining);
    }
    private boolean command() { return screen instanceof ChatScreen && field.text().stripLeading().startsWith("/"); }
    private boolean publicChat() {
        return screen!=null && screen.getClass()==ChatScreen.class && !command() && (field.text().isBlank() || History.safe(field.text()));
    }
    private boolean useChinese() {
        if(!command() || manual || !options.autoCommand) return chinese;
        var net=mc.getNetworkHandler();
        if(net==null || field.cursor()<2) return false;
        String prefix=field.text().substring(1,field.cursor());
        if(!prefix.matches("(?:msg|tell|w|say) .+")) return false;
        var parsed=net.getCommandDispatcher().parse(prefix+"字",net.getCommandSource());
        var nodes=parsed.getContext().getNodes();
        return chinese && !nodes.isEmpty() && nodes.getLast().getNode() instanceof ArgumentCommandNode<?,?> arg && arg.getType() instanceof MessageArgumentType;
    }
    private String prefix() {
        String s=field.text().substring(0,Math.min(field.cursor(),field.end())).strip();
        return s.substring(s.offsetByCodePoints(s.length(),-Math.min(4,s.codePointCount(0,s.length()))));
    }
    private boolean learn() { return options.memory && !options.privateMode && publicChat(); }
    private List<String> local(String raw) {
        var rows=new LinkedHashSet<String>();
        if(learn()) rows.addAll(lexicon.find(Chewing.display(raw),prefix()));
        rows.addAll(engine.lookup(raw));
        return List.copyOf(rows);
    }
    private boolean write(String value) {
        if(field==null || !Composition.valid(value,target().remaining())) return false;
        String prior=prefix(); boolean store=learn(); String raw=Chewing.display(ime.raw());
        if(!field.replace(value)) return false;
        if(store) lexicon.learn(raw,value,prior);
        return true;
    }
    private void request(boolean retry,boolean rank) {
        if(!options.ai || !publicChat() || !History.safe(Chewing.display(ime.raw()))) { ime.status("offline"); return; }
        if(retry && !options.retry || ime.selecting()) return;
        if(rank && (!options.decisions || ime.rows().size()<2 || !options.base.equals("https://api.openai.com/v1"))) { ime.status("unsupported"); return; }
        var ticket=ime.begin(target(),retry);
        if(ticket==null) return;
        var ids=rank?List.copyOf(ime.rows().subList(0,Math.min(9,ime.rows().size()))):List.<String>of();
        long start=System.nanoTime();
        decoder.request(options,Chewing.display(ime.raw()),field.text().substring(0,Math.min(field.cursor(),field.end())),history.snapshot(options),ids).whenComplete((rows,error)->
            mc.execute(()->{
                if(!focus()) return;
                lastApiMs=(System.nanoTime()-start)/1_000_000;
                ime.finish(ticket,target(),rows,lastApiMs>=options.timeout?"timeoutError":"error",this::write);
            }));
    }
    public boolean key(long window,int action,KeyInput input) {
        if(mc==null || window!=mc.getWindow().getHandle()) return false;
        int k=input.key();
        if(action==GLFW_PRESS && k==options.settingsKey && !(mc.currentScreen instanceof Settings) && mc.getOverlay()==null) {
            mc.setScreen(new Settings(mc.currentScreen)); return true;
        }
        if(!focus()) return false;
        if(TRACE) System.out.println("iChewX "+(input.isEnter()?"enter":"key")+" "+action+" active="+ime.active());
        if(action==GLFW_RELEASE) {
            if(input.isEnter()) ime.releaseEnter();
            if(k==shift && !ime.active() && options.shift) {
                chinese=!useChinese(); manual=true;
                if(options.remember && !command()) modes.put(screen.getClass(),chinese);
                if(mc.player!=null) mc.player.sendMessage(Text.translatable(chinese?"ichewx.local":"ichewx.english"),true);
            }
            shift=0;
            return false;
        }
        if(action==GLFW_PRESS) shift=(k==GLFW_KEY_LEFT_SHIFT || k==GLFW_KEY_RIGHT_SHIFT) && (input.modifiers()&6)==0 && shift==0?k:0;
        if(input.isEnter()) return ime.enter(action==GLFW_REPEAT,this::write);
        if(!ime.active()) return false;
        if(options.decodeKey!=0 && k==options.decodeKey && !command()) {
            if(action==GLFW_PRESS) request((input.modifiers()&1)!=0,(input.modifiers()&2)!=0);
            return true;
        }
        if(k==GLFW_KEY_TAB) { if(ime.waiting()) decoder.cancel(); ime.cancel(); return false; }
        if((input.modifiers()&GLFW_MOD_CONTROL)!=0 && (k==GLFW_KEY_V || k==GLFW_KEY_X || k==GLFW_KEY_A)) {
            if(ime.waiting()) { decoder.cancel(); ime.cancel(); }
            if(ime.rows().isEmpty()) { ime.status("incomplete"); return true; }
            ime.choose(ime.index(),this::write); return ime.active();
        }
        if(ime.waiting() && k>=GLFW_KEY_ESCAPE && k<=GLFW_KEY_END) decoder.cancel();
        switch(k) {
            case GLFW_KEY_ESCAPE -> ime.escape();
            case GLFW_KEY_BACKSPACE -> ime.erase(true);
            case GLFW_KEY_DELETE -> ime.erase(false);
            case GLFW_KEY_HOME -> ime.move(-96);
            case GLFW_KEY_END -> ime.move(96);
            case GLFW_KEY_LEFT,GLFW_KEY_RIGHT -> {
                int d=k==GLFW_KEY_LEFT?-1:1;
                if(ime.selecting()) ime.select(d); else ime.move(d);
            }
            case GLFW_KEY_DOWN -> ime.select(1);
            case GLFW_KEY_UP -> ime.select(-1);
            case GLFW_KEY_PAGE_DOWN -> ime.select(overlay.pageSize);
            case GLFW_KEY_PAGE_UP -> ime.select(-overlay.pageSize);
            default -> { return false; }
        }
        return true;
    }
    public boolean character(CharInput input) {
        if(!focus() || (input.modifiers()&6)!=0 || !useChinese() && !ime.active()) return false;
        if(TRACE) System.out.println("iChewX char");
        int c=input.codepoint();
        if(ime.selecting() && c>='1' && c<='9') {
            if(c-'0'<=overlay.pageSize) ime.choose(ime.index()/overlay.pageSize*overlay.pageSize+c-'1',this::write);
            return true;
        }
        if(!ime.active() && (c==' ' || c=='/' && field.text().isEmpty())) return false;
        if(ime.waiting()) { decoder.cancel(); ime.cancel(); }
        if(Chewing.KEYS.indexOf(c)<0 || (input.modifiers()&1)!=0) {
            if(ime.active()) {
                if(ime.rows().isEmpty()) { if(input.isValidChar()) ime.insert(input.asString()); return true; }
                ime.choose(ime.index(),this::write); if(ime.active()) return true;
            }
            String marks="!?:<>\"()";
            if(options.wide && marks.indexOf(c)>=0 && !command()) return field.replace(String.valueOf("！？：，。＂（）".charAt(marks.indexOf(c))));
            return false;
        }
        keyTime=System.nanoTime(); ime.insert(input.asString()); lastKeyUs=(System.nanoTime()-keyTime)/1000;
        return true;
    }
    public void draw(DrawContext g,Screen current) {
        if(ime==null || !ime.active() || current!=screen || !focus()) return;
        int anchorX=options.follow?field.x():6;
        int anchorY=field.y();
        int targetWidth=Math.max(12,mc.textRenderer.getWidth(field.text()));
        var target=new OverlayGeometry.Rect(Math.max(0,anchorX-targetWidth),anchorY,targetWidth,mc.textRenderer.fontHeight+4);
        overlay.draw(g,mc.textRenderer,current.width,current.height,anchorX,anchorY,target,
            (int)mc.mouse.getScaledX(mc.getWindow()),(int)mc.mouse.getScaledY(mc.getWindow()),
            Chewing.display(ime.raw()),ime.cursor(),ime.status(),ime.rows(),ime.index(),ime.selecting(),options,System.nanoTime());
        drawn=ime.revision();
        if(keyTime!=0) {firstFrameUs=(System.nanoTime()-keyTime)/1000; keyTime=0;}
    }
    public boolean click(long window) {
        if(mc==null || window!=mc.getWindow().getHandle() || !focus() || !ime.active() || drawn!=ime.revision()) return false;
        int i=overlay.hit(mc.mouse.getScaledX(mc.getWindow()),mc.mouse.getScaledY(mc.getWindow()));
        if(ime.waiting()) { decoder.cancel(); ime.cancel(); }
        if(i<0) return false;
        overlay.press(i,System.nanoTime());
        ime.choose(i,this::write); return true;
    }
}
