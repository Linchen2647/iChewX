package tw.ichewx;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import static org.junit.jupiter.api.Assertions.*;
class NativeTest {
    @Test void abi(@TempDir Path user) throws Exception {
        Assumptions.assumeTrue(Files.exists(Path.of(System.getProperty("ichewx.native"))));
        try (var ime = new Chewing(user)) {
            assertEquals("你好", ime.commitProbe("su3cl3"));
            assertTrue(ime.lookup("su3cl3").contains("妳好"));
            assertEquals("中", ime.lookup("5j/ ").getFirst());
            assertTrue(ime.lookup("jufjd").isEmpty());
            assertEquals("你", ime.lookup("su3").getFirst());
            assertTrue(Files.exists(user.resolve("chewing.dat")));
        }
    }
    @Test void subprocess(@TempDir Path user) throws Exception {
        String nativeRoot=System.getProperty("ichewx.native");
        Assumptions.assumeTrue(Files.exists(Path.of(nativeRoot)));
        var process=new ProcessBuilder(Path.of(System.getProperty("java.home"),"bin","java").toString(),
            "-Dichewx.native="+nativeRoot,"-cp",System.getProperty("java.class.path"),"tw.ichewx.NativeProbe",user.toString())
            .redirectErrorStream(true).start();
        assertTrue(process.waitFor(10,java.util.concurrent.TimeUnit.SECONDS));
        assertEquals(0,process.exitValue(),new String(process.getInputStream().readAllBytes()));
    }
    @Test void raw() {
        assertEquals("ㄨㄧㄑㄨㄎ",Chewing.display("jufjd"));
        assertEquals("ㄋㄧˇㄏㄠˇ",Chewing.display("su3cl3"));
        assertEquals(" ˊˇˋ˙",Chewing.display(" 6347"));
    }
}
