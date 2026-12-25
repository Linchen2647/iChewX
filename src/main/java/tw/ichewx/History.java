package tw.ichewx;
import java.util.*;
import java.util.regex.Pattern;

/** Public player messages only. Aliases, not player names, cross the network. */
public final class History {
    private static final Pattern SENSITIVE=Pattern.compile("(?i)https?://|www\\.|/|@|login|register|password|passwd|token|secret|api.?key|密碼|驗證碼|私訊|悄悄話|[0-9a-z_-]{20,}|(?:\\d+\\.){3}\\d+|[a-f0-9]*:[a-f0-9]*:|[a-f0-9]{8}-[a-f0-9]{4}-");
    private final Deque<String> lines=new ArrayDeque<>();
    private final Map<UUID,Integer> aliases=new HashMap<>();
    private int size;
    public boolean paused, trimmed;
    public static boolean safe(String s) {
        return s!=null && !s.isBlank() && !SENSITIVE.matcher(s).find() && s.codePoints().noneMatch(Character::isISOControl);
    }
    public void clear() { lines.clear(); aliases.clear(); size=0; trimmed=false; }
    public void add(UUID speaker, String text) {
        if(paused || !safe(text) || text.length()>512 || speaker==null) return;
        if(aliases.size()>2048) clear();
        String line="P"+aliases.computeIfAbsent(speaker,id->aliases.size()+1)+": "+text;
        lines.addLast(line); size+=line.length();
        while(size>65536 || lines.size()>2048) { size-=lines.removeFirst().length(); trimmed=true; }
    }
    public List<String> snapshot(Options o) {
        if(paused || !o.ai || o.privateMode || o.history.equals("off")) return List.of();
        int budget=o.context;
        var keep=new ArrayDeque<String>();
        for(var it=lines.descendingIterator();it.hasNext();) {
            String s=it.next();
            if((budget-=s.length()+1)<0 || o.history.equals("recent") && keep.size()==12) { trimmed=true; break; }
            keep.addFirst(s);
        }
        return List.copyOf(keep);
    }
}
