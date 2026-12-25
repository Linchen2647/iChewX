package tw.ichewx;
import java.nio.file.Path;
/** Deliberately a separate JVM: a bad ABI must not take down the JUnit process. */
public final class NativeProbe {
    public static void main(String[] args) throws Exception {
        try(var engine=new Chewing(Path.of(args[0]))) {
            if(!engine.lookup("su3cl3").contains("你好")) throw new IllegalStateException("candidate");
            if(!engine.commitProbe("5j/ ").equals("中")) throw new IllegalStateException("commit");
        }
    }
}
