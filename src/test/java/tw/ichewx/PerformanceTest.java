package tw.ichewx;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

/** Repeatable CPU microbenchmarks; output is consumed by docs/PERFORMANCE.md. */
class PerformanceTest {
    private static void report(String name,long[] values) {
        Arrays.sort(values);
        System.out.printf(Locale.ROOT,"BENCH %-18s n=%d p50=%.3fms p95=%.3fms p99=%.3fms max=%.3fms%n",
            name,values.length,values[(int)Math.ceil(values.length*.50)-1]/1e6,
            values[(int)Math.ceil(values.length*.95)-1]/1e6,values[(int)Math.ceil(values.length*.99)-1]/1e6,
            values[values.length-1]/1e6);
    }
    @Test void steadyStateCpu(@TempDir Path tmp) throws Exception {
        var composition=new Composition(raw->List.of("你好","妳好","你郝"));
        var widths=List.of(26,31,40,54,63,72,81,97,118);
        var options=new Options();options.ai=true;options.model="test";
        for(int i=0;i<1000;i++) {
            composition.insert("s");composition.clear();
            OverlayGeometry.layout(854,480,12,440,new OverlayGeometry.Rect(3,430,848,14),9,6,false,false,14,96,widths,i%9);
            Decoder.body(options,"ㄋㄧˇㄏㄠˇ","前文",List.of("P1: 合成公開訊息"),List.of());
        }
        int n=20_000;long[] edits=new long[n],layouts=new long[n],payloads=new long[n];
        for(int i=0;i<n;i++) {
            long t=System.nanoTime();composition.insert("s");composition.clear();edits[i]=System.nanoTime()-t;
            t=System.nanoTime();OverlayGeometry.layout(854,480,12,440,new OverlayGeometry.Rect(3,430,848,14),9,6,false,false,14,96,widths,i%9);layouts[i]=System.nanoTime()-t;
            t=System.nanoTime();Decoder.body(options,"ㄋㄧˇㄏㄠˇ","前文",List.of("P1: 合成公開訊息"),List.of());payloads[i]=System.nanoTime()-t;
        }
        report("composition",edits);report("geometry",layouts);report("ai-payload",payloads);
        assertTrue(edits[(int)Math.ceil(n*.99)-1]<8_000_000);
        assertTrue(layouts[(int)Math.ceil(n*.99)-1]<8_000_000);
        try(var lexicon=new Lexicon(tmp.resolve("words.sqlite"))) {
            lexicon.load().get();
            for(int i=0;i<100;i++)lexicon.learn("ㄋㄧˇㄏㄠˇ","你好","前").get();
            long[] lookup=new long[n];
            for(int i=0;i<n;i++){long t=System.nanoTime();lexicon.find("ㄋㄧˇㄏㄠˇ","前");lookup[i]=System.nanoTime()-t;}
            report("sqlite-snapshot",lookup);
        }
    }
    @Test void nativeLookup(@TempDir Path tmp) throws Exception {
        String nativeRoot=System.getProperty("ichewx.native");
        Assumptions.assumeTrue(nativeRoot!=null && Files.exists(Path.of(nativeRoot)));
        try(var chewing=new Chewing(tmp)) {
            for(int i=0;i<100;i++)chewing.lookup("su3cl3");
            int n=2_000;long[] lookup=new long[n];
            for(int i=0;i<n;i++){long t=System.nanoTime();chewing.lookup("su3cl3");lookup[i]=System.nanoTime()-t;}
            report("libchewing",lookup);
            Arrays.sort(lookup);assertTrue(lookup[(int)Math.ceil(n*.99)-1]<8_000_000);
        }
    }
}
