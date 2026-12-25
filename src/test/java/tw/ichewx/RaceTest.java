package tw.ichewx;
import org.junit.jupiter.api.*;
import java.util.*;
import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;
class RaceTest {
    final Composition ime=new Composition(k->List.of("本地"));
    final Composition.Target target=new Composition.Target(1,2,3,4,1,1,16);
    final List<String> writes=new ArrayList<>();
    int requests,sends,ms;
    CompletableFuture<List<String>> tab(boolean retry) {
        var ticket=ime.begin(target,retry);
        if(ticket==null) return null;
        requests++;
        var reply=new CompletableFuture<List<String>>();
        reply.whenComplete((v,e)->ime.finish(ticket,target,v,"error",writes::add));
        return reply;
    }
    void enter(boolean repeat) { if(!ime.enter(repeat,writes::add)) sends++; }
    @BeforeEach void type() { ime.insert("jufjd"); }
    @Test void neverPredict() {
        for(int i=0;i<100;i++) { ime.insert("j"); ime.move(-1); ime.clear(); }
        assertEquals(0,requests); assertNull(tab(false));
    }
    @Test void delayed() {
        var f=tab(false); assertNull(tab(false)); ms=1; enter(false); enter(true);
        assertEquals("reserved",ime.status()); ms=500; f.complete(List.of("挖礦"));
        for(int i=0;i<100;i++) enter(true);
        assertEquals(1,requests); assertEquals(List.of("挖礦"),writes); assertEquals(0,sends);
        ime.releaseEnter(); enter(false); assertEquals(1,sends);
    }
    @Test void sameTickBothOrders() {
        for(boolean first:List.of(true,false)) {
            ime.clear(); type(); var f=tab(false);
            if(first) enter(false);
            f.complete(List.of("甲")); if(!first) enter(false);
            enter(true); ime.releaseEnter();
        }
        assertEquals(List.of("甲","甲"),writes); assertEquals(0,sends);
    }
    @Test void stale() {
        for(Runnable change:List.<Runnable>of(ime::escape,ime::clear,()->ime.erase(true),()->ime.move(-1),()->ime.insert("j"),()->ime.select(1))) {
            ime.clear(); type(); var f=tab(false); enter(false); ime.releaseEnter(); change.run(); f.complete(List.of("失效"));
        }
        assertTrue(writes.isEmpty()); assertEquals(0,sends);
    }
    @Test void reverse() {
        var a=tab(false); enter(false); ime.releaseEnter(); var b=tab(true);
        b.complete(List.of("乙")); a.complete(List.of("甲"));
        assertEquals("ai",ime.status()); assertTrue(writes.isEmpty()); enter(false); assertEquals(List.of("乙"),writes);
    }
    @Test void differentField() {
        var id=ime.begin(target,false); enter(false);
        ime.finish(id,new Composition.Target(2,2,3,4,1,1,16),List.of("錯"),"error",writes::add);
        assertTrue(writes.isEmpty()); assertFalse(ime.waiting());
    }
    @Test void invalid() {
        for(String text:List.of("","a\n","\u0001","/kill"," /op","\ufffd","\udc00","12345678901234567")) {
            var f=tab(false); enter(false); ime.releaseEnter(); f.complete(List.of(text));
            assertEquals("error",ime.status()); assertEquals(List.of("本地"),ime.rows()); assertEquals("jufjd",ime.raw());
        }
        var f=tab(false); enter(false); f.completeExceptionally(new TimeoutException());
        assertTrue(writes.isEmpty()); assertFalse(ime.waiting()); assertEquals(0,sends);
    }
}
