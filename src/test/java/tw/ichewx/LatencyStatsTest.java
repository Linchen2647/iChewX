package tw.ichewx;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class LatencyStatsTest {
    @Test void percentilesAndBoundedWindow() {
        var stats=new LatencyStats(5);
        for(int i=1;i<=10;i++)stats.add(i);
        assertEquals(new LatencyStats.Summary(8,10,10,10,5),stats.summary());
    }
    @Test void emptyAndNegativeSamples() {
        var stats=new LatencyStats(2);
        assertEquals(0,stats.summary().count());
        stats.add(-1);stats.add(7);
        assertEquals(new LatencyStats.Summary(0,7,7,7,2),stats.summary());
        assertThrows(IllegalArgumentException.class,()->new LatencyStats(0));
    }
}
