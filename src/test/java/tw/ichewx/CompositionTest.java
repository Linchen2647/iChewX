package tw.ichewx;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
class CompositionTest {
    private final Composition ime=new Composition(k->k.equals("su3")?List.of("你","妳"):List.of());
    private final List<String> writes=new ArrayList<>();
    @Test void replayX11() {
        for(char c:"su3".toCharArray()) ime.insert(String.valueOf(c));
        assertFalse(ime.selecting());
        assertTrue(ime.enter(false,writes::add));
        for(int i=0;i<291;i++) assertTrue(ime.enter(true,writes::add));
        ime.releaseEnter();
        assertFalse(ime.enter(false,writes::add));
        assertEquals(List.of("你"),writes);
    }
    @Test void editAndChoose() {
        ime.insert("s🙂u3"); ime.move(-2); ime.erase(true);
        assertEquals("su3",ime.raw());
        ime.select(1); ime.select(1);
        ime.enter(false,writes::add);
        assertEquals(List.of("妳"),writes);
    }
    @Test void rejected() {
        ime.insert("s"); assertTrue(ime.enter(false,writes::add)); ime.releaseEnter();
        ime.insert("u3"); assertTrue(ime.enter(false,v->false));
        assertEquals("su3",ime.raw()); assertTrue(writes.isEmpty());
    }
    @Test void configuration(@TempDir Path tmp) throws Exception {
        var o=new Options(); var p=tmp.resolve("options.json");
        o.page=7; o.save(p); assertEquals(7,Options.load(p).page);
        o.base="http://remote.test/v1"; assertEquals("base",o.invalid());
        assertThrows(Exception.class,()->o.save(p)); assertEquals(7,Options.load(p).page);
        Files.writeString(p,"{"); assertThrows(Exception.class,()->Options.load(p));
        var animated=new Options(); animated.animations=false; animated.reduceMotion=true; animated.save(p);
        var loaded=Options.load(p); assertFalse(loaded.animations); assertTrue(loaded.reduceMotion);
    }
    @Test void history() {
        var h=new History(); var o=new Options(); UUID u=UUID.randomUUID();
        for(String line:List.of("/msg test hello","password=abc","1.2.3.4","token:secret",u.toString(),"缺鐵")) h.add(u,line);
        assertTrue(h.snapshot(o).isEmpty()); o.ai=true; o.history="session";
        assertEquals(List.of("P1: 缺鐵"),h.snapshot(o)); o.privateMode=true; assertTrue(h.snapshot(o).isEmpty());
        h.clear(); o.privateMode=false; assertTrue(h.snapshot(o).isEmpty());
    }
}
