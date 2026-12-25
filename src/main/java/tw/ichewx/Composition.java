package tw.ichewx;

import java.util.*;
import java.util.function.*;

/** All transitions run on the client thread. Tickets contain values, never GUI references. */
public final class Composition {
    public record Target(long session,long screen,long field,long version,int cursor,int end,int remaining) {}
    public record Ticket(long id,long revision,Target target) {}
    private final Function<String,List<String>> engine;
    private String raw="";
    private int cursor,index;
    private boolean selecting,enterHeld,reserved;
    private List<String> rows=List.of(),local=List.of();
    private long revision,sequence;
    private Ticket pending;
    private String status="local";
    public Composition(Function<String,List<String>> engine) { this.engine=engine; }
    public String raw() { return raw; }
    public int cursor() { return cursor; }
    public int index() { return index; }
    public List<String> rows() { return rows; }
    public boolean active() { return !raw.isEmpty(); }
    public boolean selecting() { return selecting; }
    public long revision() { return revision; }
    public String status() { return status; }
    public void status(String key) { if(pending==null) status=key; }
    public boolean waiting() { return pending!=null; }
    public Ticket begin(Target target,boolean retry) {
        if(!active() || selecting || waiting() && !retry) return null;
        cancel();
        status="waiting";
        return pending=new Ticket(++sequence,revision,target);
    }
    public void cancel() {
        pending=null;
        reserved=false;
        status="local";
        rows=local;
        index=0;
    }
    public void invalidate(Target current) {
        if(waiting() && !pending.target.equals(current)) cancel();
    }
    public void finish(Ticket ticket,Target current,List<String> values,String failure,Predicate<String> write) {
        if(ticket==null || !ticket.equals(pending)) return;
        boolean fill=reserved;
        cancel();
        if(ticket.revision!=revision || !ticket.target.equals(current)) return;
        if(values==null || values.isEmpty() || values.stream().anyMatch(v->!valid(v,current.remaining))) {
            status=failure; return;
        }
        Set<String> merged=new LinkedHashSet<>(values);
        merged.addAll(local);
        rows=List.copyOf(merged);
        status="ai";
        revision++;
        if(fill) choose(0,write);
    }
    public static boolean valid(String s,int max) {
        return s!=null && !s.isBlank() && s.length()<=max && s.equals(s.strip()) && !s.startsWith("/") &&
            s.codePoints().noneMatch(c->Character.isISOControl(c) || c==0xfffd || c==0xa7 || c==0x2028 || c==0x2029 ||
                Character.getType(c)==Character.SURROGATE || Character.getType(c)==Character.FORMAT);
    }
    private void edit(String value,int pos) {
        cancel();
        if(value.length()>96) { status="limit"; return; }
        raw=value;
        cursor=pos;
        revision++;
        selecting=false;
        rows=local=active()?List.copyOf(engine.apply(raw)):List.of();
    }
    public void clear() { edit("",0); }
    public void insert(String keys) { edit(raw.substring(0,cursor)+keys+raw.substring(cursor),cursor+keys.length()); }
    public void move(int amount) {
        int step=Integer.signum(amount), dest=cursor;
        for(int i=0;i<Math.abs(amount) && (step<0?dest>0:dest<raw.length());i++) dest=raw.offsetByCodePoints(dest,step);
        edit(raw,dest);
    }
    public void erase(boolean back) {
        if(back && cursor>0) {
            int start=raw.offsetByCodePoints(cursor,-1);
            edit(raw.substring(0,start)+raw.substring(cursor),start);
        } else if(!back && cursor<raw.length()) edit(raw.substring(0,cursor)+raw.substring(raw.offsetByCodePoints(cursor,1)),cursor);
        else cancel();
    }
    public void select(int delta) {
        if(waiting()) cancel();
        if(rows.isEmpty()) return;
        index=selecting?Math.floorMod(index+delta,rows.size()):0;
        selecting=true;
        status="choose";
    }
    public void escape() {
        if(waiting()) cancel(); else if(selecting) edit(raw,cursor); else clear();
    }
    public void releaseEnter() { enterHeld=false; }
    public boolean enter(boolean repeat,Predicate<String> write) {
        if(enterHeld) return true;
        if(!active()) return false;
        if(!repeat) {
            enterHeld=true;
            if(waiting()) { reserved=true; status="reserved"; }
            else choose(index,write);
        }
        return true;
    }
    public void choose(int which,Predicate<String> write) {
        if(waiting()) cancel();
        if(which<0 || which>=rows.size()) { status="incomplete"; return; }
        if(write.test(rows.get(which))) clear(); else status="limit";
    }
}
