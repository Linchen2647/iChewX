package tw.ichewx;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;
class LexiconTest {
    @TempDir Path dir;
    @Test void persist() {
        Path db=dir.resolve("words.sqlite"), backup=dir.resolve("backup.json");
        try(var lex=new Lexicon(db)) {
            lex.learn("ㄋㄧ","你","").join(); lex.learn("ㄋㄧ","妳","").join(); lex.learn("ㄋㄧ","你","").join();
            assertEquals(List.of("你","妳"),lex.find("ㄋㄧ",""));
            lex.update(lex.search("妳").getFirst(),false).join(); assertEquals("妳",lex.find("ㄋㄧ","").getFirst());
            lex.exportFile(backup).join(); lex.clear().join(); assertTrue(lex.search("").isEmpty()); lex.importFile(backup).join();
        }
        try(var lex=new Lexicon(db)) {
            lex.load().join(); assertEquals(2,lex.search("你").getFirst().uses());
            lex.update(lex.search("妳").getFirst(),true).join(); assertEquals(List.of("你"),lex.find("ㄋㄧ",""));
        }
    }
    @Test void neverStoreCommands() {
        Path db=dir.resolve("s.sqlite");
        try(var lex=new Lexicon(db)) { lex.learn("/login foo","密碼","").join(); assertFalse(Files.exists(db)); }
    }
    @Test void corrupt() throws Exception {
        Path db=dir.resolve("bad.sqlite"); Files.writeString(db,"corrupted data");
        try(var lex=new Lexicon(db)) {
            assertThrows(CompletionException.class,()->lex.load().join()); assertTrue(lex.failed);
            assertTrue(lex.find("ㄋㄧ","").isEmpty()); assertEquals("corrupted data",Files.readString(db));
        }
    }
}
