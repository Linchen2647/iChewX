package tw.ichewx;

import java.util.*;

/** Bounded latency samples in nanoseconds with deterministic percentile reporting. */
public final class LatencyStats {
    public record Summary(long p50,long p95,long p99,long max,int count) {}
    private final long[] values;
    private int next,count;
    public LatencyStats(int capacity) {
        if(capacity<1) throw new IllegalArgumentException("capacity");
        values=new long[capacity];
    }
    public synchronized void add(long nanos) {
        values[next]=Math.max(0,nanos); next=(next+1)%values.length; count=Math.min(count+1,values.length);
    }
    public synchronized Summary summary() {
        if(count==0)return new Summary(0,0,0,0,0);
        long[] copy=new long[count];
        int start=count==values.length?next:0;
        for(int i=0;i<count;i++)copy[i]=values[(start+i)%values.length];
        Arrays.sort(copy);
        return new Summary(at(copy,.50),at(copy,.95),at(copy,.99),copy[copy.length-1],copy.length);
    }
    private static long at(long[] values,double percentile) {
        return values[Math.min(values.length-1,Math.max(0,(int)Math.ceil(percentile*values.length)-1))];
    }
}
