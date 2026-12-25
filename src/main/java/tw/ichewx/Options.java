package tw.ichewx;

import com.google.gson.*;
import java.io.IOException;
import java.net.URI;
import java.nio.file.*;
import java.util.*;

public final class Options {
    static final Gson JSON = new GsonBuilder().setPrettyPrinting().create();
    public int version = 1;
    public boolean enabled=true, shift=true, remember=true, autoCommand=true, wide=false;
    public String mode="zhuyin";
    public boolean vertical=false, follow=true, below=false;
    public int page=3, gap=6, scale=100, opacity=90;
    public boolean animations=true, reduceMotion=false;
    public String theme="mint", color="84E6C1";
    public int settingsKey=297, decodeKey=258;
    public boolean ai=false, decisions=false, retry=true;
    public String base="http://127.0.0.1:11434/v1", model="", keyEnv="", history="off";
    public int timeout=1500, count=3, context=2048, output=64;
    public boolean memory=false, privateMode=false, chat=true, anvil=true, creative=true, names=true, signs=true;
    public boolean safe=false;
    public static final Map<String,List<String>> CHOICES = Map.of(
        "mode",List.of("zhuyin","english","system"), "theme",List.of("mint","vanilla","amethyst","redstone","ender","custom"),
        "history",List.of("off","recent","session"));
    public static final Map<String,int[]> RANGES = Map.ofEntries(
        Map.entry("page",new int[]{1,9}),Map.entry("gap",new int[]{2,12}),Map.entry("scale",new int[]{75,150}),
        Map.entry("opacity",new int[]{50,100}),Map.entry("timeout",new int[]{200,60000}),Map.entry("count",new int[]{1,9}),
        Map.entry("context",new int[]{128,32768}),Map.entry("output",new int[]{1,128}));
    public int accent() {
        return switch(theme) {
            case "vanilla" -> 0xffffffff;
            case "amethyst" -> 0xffdcbaff;
            case "redstone" -> 0xffff9285;
            case "ender" -> 0xff7edbea;
            case "custom" -> color.matches("[0-9a-fA-F]{6}") ? 0xff000000|Integer.parseInt(color,16) : 0xff84e6c1;
            default -> 0xff84e6c1;
        };
    }
    public JsonObject tree() { return JSON.toJsonTree(this).getAsJsonObject(); }
    public static Options from(JsonObject data) { return JSON.fromJson(data, Options.class); }
    public boolean local() {
        return Set.of("localhost","127.0.0.1","[::1]").contains(URI.create(base).getHost());
    }
    public String invalid() {
        JsonObject tree=tree();
        for (var key:CHOICES.keySet()) if (!tree.has(key) || !CHOICES.get(key).contains(tree.get(key).getAsString())) return key;
        for (var pair:RANGES.entrySet()) {
            int v=tree.get(pair.getKey()).getAsInt();
            if(v<pair.getValue()[0] || v>pair.getValue()[1]) return pair.getKey();
        }
        if(version!=1) return "version";
        if(color==null || !color.matches("[0-9a-fA-F]{6}")) return "color";
        if(keyEnv==null || !keyEnv.matches("(?:[a-zA-Z_][a-zA-Z_0-9]{0,63})?")) return "keyEnv";
        if(model==null || model.length()>128 || ai && model.isBlank()) return "model";
        if(settingsKey<290 || settingsKey>314) return "settingsKey";
        if(decodeKey!=0 && decodeKey!=258 && (decodeKey==settingsKey || decodeKey<290 || decodeKey>314)) return "decodeKey";
        try {
            URI u=URI.create(base);
            if (u.getHost()==null || u.getRawUserInfo()!=null || u.getRawQuery()!=null || u.getRawFragment()!=null ||
                !("https".equals(u.getScheme()) || "http".equals(u.getScheme()) && local())) return "base";
        } catch(RuntimeException ex) { return "base"; }
        return "";
    }
    public static Options load(Path file) throws IOException {
        if (!Files.exists(file)) return new Options();
        if (Files.size(file)>32768) throw new IOException("size");
        Options o=JSON.fromJson(Files.readString(file),Options.class);
        if(o==null || !o.invalid().isEmpty()) throw new IOException("config");
        return o;
    }
    public static void atomic(Path file,String content) throws IOException {
        Files.createDirectories(file.getParent());
        Path tmp=Files.createTempFile(file.getParent(),".ichewx-",".tmp");
        try {
            Files.writeString(tmp,content);
            Files.move(tmp,file,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);
        } finally { Files.deleteIfExists(tmp); }
    }
    public void save(Path file) throws IOException {
        if (!invalid().isEmpty()) throw new IOException("config");
        atomic(file,JSON.toJson(this));
    }
}
