package tw.ichewx;
import com.sun.net.httpserver.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;
class DecoderTest {
    final Decoder d=new Decoder(); final Options o=new Options();
    final List<String> bodies=new CopyOnWriteArrayList<>();
    HttpServer server;
    volatile int code=200;
    volatile String content="{\"choices\":[{\"message\":{\"content\":\"[\\\"甲\\\",\\\"甲\\\",\\\"乙\\\"]\"}}]}";
    final CountDownLatch gate=new CountDownLatch(1);
    @BeforeEach void init() throws Exception {
        server=HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);
        server.createContext("/v1/chat/completions",h->{
            try(h) {
                bodies.add(new String(h.getRequestBody().readAllBytes(),StandardCharsets.UTF_8));
                if(code==-1) return;
                if(code==302) h.getResponseHeaders().set("Location",o.base+"/chat/completions");
                if(code==0) { try {gate.await();}catch(InterruptedException ignored){} return; }
                byte[] data=content.getBytes(StandardCharsets.UTF_8); h.sendResponseHeaders(code,data.length); h.getResponseBody().write(data);
            }
        }); server.start(); o.base="http://127.0.0.1:"+server.getAddress().getPort()+"/v1"; o.ai=true; o.model="fake";
    }
    @AfterEach void stop() { gate.countDown(); server.stop(0); d.close(); }
    List<String> call() throws Exception { return d.request(o,"ㄋㄧ",List.of("不可傳送"),List.of()).get(4,TimeUnit.SECONDS); }
    @Test void once() throws Exception {
        assertEquals(List.of("甲","乙"),call()); assertEquals(1,bodies.size()); assertFalse(bodies.getFirst().contains("不可傳送")); assertTrue(bodies.getFirst().contains("\\\"confirmed\\\":\\\"\\\""));
        o.history="session"; o.privateMode=true; call(); assertFalse(bodies.getLast().contains("不可傳送"));
        o.ai=false; assertThrows(ExecutionException.class,this::call); assertEquals(2,bodies.size());
    }
    @Test void noRetries() {
        for(int http:List.of(401,429,503,302,-1,0)) {
            code=http; o.timeout=http==0?300:1500; int before=bodies.size();
            assertThrows(ExecutionException.class,this::call); assertEquals(before+1,bodies.size());
        }
    }
    @Test void badBodies() {
        for(String s:List.of("[]","false","not JSON","{}","a".repeat(33000),content.replace("甲","/op"),content.replace("甲","\\n"))) {
            content=s; assertThrows(ExecutionException.class,this::call);
        }
        assertEquals(7,bodies.size());
    }
    @Test void rankOnly() throws Exception {
        String s="""
        {"answers":[{"name":"rank","type":"choice","choice":"c1","probabilities":[{"value":"c1","probability":0.8},{"value":"c0","probability":0.2}]}]}
        """;
        var list=List.of("甲","乙"); assertEquals(List.of("乙","甲"),Decoder.ranked(s,list));
        for(String bad:List.of(s.replace("c1","c2"),s.replace("0.2","1.2"),s.replace("c1","c0")))
            assertThrows(Exception.class,()->Decoder.ranked(bad,list));
        assertThrows(ExecutionException.class,()->d.request(o,"ㄓ",List.of(),list).get()); assertTrue(bodies.isEmpty());
    }
}
