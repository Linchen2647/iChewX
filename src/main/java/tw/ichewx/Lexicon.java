package tw.ichewx;

import java.nio.file.*;
import java.sql.*;
import java.util.*;
import java.util.concurrent.*;

/** A single SQLite owner publishes bounded immutable snapshots to the client. */
public final class Lexicon implements AutoCloseable {
    public record Entry(String raw,String value,String previous,int uses,long last,boolean pinned) {
        double score(String prefix,long now) {
            double age=Math.max(0,now-last)/86400000.0;
            return (pinned?1e6:0)+(previous.equals(prefix)?1:0)+Math.log1p(uses)*Math.pow(0.5,age/30);
        }
        boolean valid() {
            return History.safe(raw) && raw.length()<=96 && History.safe(value) && Composition.valid(value,128) &&
                previous!=null && previous.length()<=16 && (previous.isEmpty() || History.safe(previous)) && uses>0 && last>=0;
        }
    }
    private final ExecutorService io=Executors.newSingleThreadExecutor(Thread.ofPlatform().daemon().name("ichewx-sql").factory());
    private Connection db;
    private final Path file;
    private volatile Map<String,List<Entry>> snapshot=Map.of();
    public volatile boolean failed;
    public Lexicon(Path file) { this.file=file; }
    private void connect() throws Exception {
        Files.createDirectories(file.getParent());
        Class.forName("org.sqlite.JDBC");
        db=DriverManager.getConnection("jdbc:sqlite:"+file.toAbsolutePath());
        try(Statement s=db.createStatement()) {
            s.execute("PRAGMA busy_timeout=250");
            try(var r=s.executeQuery("PRAGMA user_version")) { if(r.next() && r.getInt(1)>1) throw new SQLException(); }
            s.execute("PRAGMA journal_mode=WAL");
            db.setAutoCommit(false);
            s.execute("CREATE TABLE IF NOT EXISTS words(raw TEXT, value TEXT, previous TEXT, uses INTEGER, last INTEGER, pinned INTEGER, PRIMARY KEY(raw,value,previous))");
            s.execute("PRAGMA user_version=1");
            db.commit();
        }
    }
    private interface Work { void run() throws Exception; }
    private CompletableFuture<Void> submit(Work work) {
        return CompletableFuture.runAsync(()->{
            try {
                if(db==null) connect();
                work.run();
                var fresh=new HashMap<String,List<Entry>>();
                try(Statement s=db.createStatement();var r=s.executeQuery("SELECT raw,value,previous,uses,last,pinned FROM words ORDER BY pinned DESC,last DESC LIMIT 5000")) {
                    while(r.next()) {
                        Entry e=new Entry(r.getString(1),r.getString(2),r.getString(3),r.getInt(4),r.getLong(5),r.getBoolean(6));
                        if(e.valid()) fresh.computeIfAbsent(e.raw,k->new ArrayList<>()).add(e);
                    }
                }
                db.commit(); snapshot=Map.copyOf(fresh); failed=false;
            } catch(Exception | LinkageError e) {
                failed=true; snapshot=Map.of(); disconnect(); throw new CompletionException(e);
            }
        },io);
    }
    private void disconnect() {
        if(db!=null) {
            try { if(!db.getAutoCommit()) db.rollback(); } catch(SQLException ignored) {}
            try { db.close(); } catch(SQLException ignored) {}
            db=null;
        }
    }
    public CompletableFuture<Void> load() { return submit(()->{}); }
    private void store(Entry e,boolean learn) throws SQLException {
        String conflict=learn?"uses=uses+1,last=excluded.last":"uses=excluded.uses,last=excluded.last,pinned=excluded.pinned";
        try(var p=db.prepareStatement("INSERT INTO words VALUES(?,?,?,?,?,?) ON CONFLICT(raw,value,previous) DO UPDATE SET "+conflict)) {
            p.setString(1,e.raw); p.setString(2,e.value); p.setString(3,e.previous); p.setInt(4,e.uses);
            p.setLong(5,e.last); p.setBoolean(6,e.pinned); p.executeUpdate();
        }
    }
    public CompletableFuture<Void> learn(String raw,String value,String prefix) {
        Entry e=new Entry(raw,value,prefix,1,System.currentTimeMillis(),false);
        return e.valid()?submit(()->store(e,true)):CompletableFuture.completedFuture(null);
    }
    public List<String> find(String raw,String prefix) {
        long now=System.currentTimeMillis();
        return snapshot.getOrDefault(raw,List.of()).stream().sorted(Comparator.comparingDouble(e->-e.score(prefix,now)))
            .map(Entry::value).distinct().limit(9).toList();
    }
    public List<Entry> search(String query) {
        return snapshot.values().stream().flatMap(List::stream).filter(e->e.raw.contains(query)||e.value.contains(query))
            .sorted(Comparator.comparing(Entry::pinned).thenComparing(Entry::last).reversed()).toList();
    }
    public CompletableFuture<Void> update(Entry e,boolean delete) {
        return submit(()->{
            String op=delete?"DELETE FROM words":"UPDATE words SET pinned=1-pinned";
            try(var p=db.prepareStatement(op+" WHERE raw=? AND value=? AND previous=?")) {
                p.setString(1,e.raw); p.setString(2,e.value); p.setString(3,e.previous); p.executeUpdate();
            }
        });
    }
    public CompletableFuture<Void> clear() { return submit(()->{try(var s=db.createStatement()){ s.executeUpdate("DELETE FROM words"); }}); }
    public CompletableFuture<Void> exportFile(Path path) { return submit(()->Options.atomic(path,Options.JSON.toJson(search("")))); }
    public CompletableFuture<Void> importFile(Path path) {
        return submit(()->{
            if(Files.size(path)>8000000) throw new IllegalArgumentException();
            var rows=Options.JSON.fromJson(Files.readString(path),Entry[].class);
            if(rows.length>5000) throw new IllegalArgumentException();
            for(Entry e:rows) { if(!e.valid()) throw new IllegalArgumentException(); store(e,false); }
        });
    }
    @Override public void close() {
        io.execute(this::disconnect); io.shutdown();
        try { if(!io.awaitTermination(750,TimeUnit.MILLISECONDS)) io.shutdownNow(); }
        catch(InterruptedException e) { Thread.currentThread().interrupt(); }
    }
}
