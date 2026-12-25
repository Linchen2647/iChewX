package tw.ichewx;

import java.io.*;
import java.nio.file.*;
import java.security.*;
import java.util.HexFormat;

final class NativeFiles {
    static Path prepare(Path cache) throws Exception {
        if (!System.getProperty("os.name").equals("Linux") || !System.getProperty("os.arch").matches("amd64|x86_64"))
            throw new IOException("platform");
        String external = System.getProperty("ichewx.native");
        Path root = external == null ? cache.resolve("linux-x86_64/0.13.1/ff44b8c43d7594b3") : Path.of(external).toAbsolutePath();
        try (var lines = new BufferedReader(new InputStreamReader(NativeFiles.class.getResourceAsStream("/chewing.sha256")))) {
            for (String line : lines.lines().toList()) {
                String[] pair = line.split("  ");
                Path target = root.resolve(pair[1]);
                if (verified(target, pair[0])) continue;
                if (external != null) throw new IOException("checksum");
                Files.createDirectories(target.getParent());
                try (var in = NativeFiles.class.getResourceAsStream("/native/linux-x86_64/" + pair[1])) {
                    if (in == null) throw new IOException("missing");
                    Path temp = Files.createTempFile(target.getParent(), "chew", ".tmp");
                    try {
                        Files.copy(in, temp, StandardCopyOption.REPLACE_EXISTING);
                        if (!verified(temp, pair[0])) throw new IOException("checksum");
                        try { Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE); }
                        catch (FileAlreadyExistsException race) {
                            if (!verified(target, pair[0])) throw race;
                        }
                    } finally { Files.deleteIfExists(temp); }
                }
            }
        }
        return root;
    }
    private static boolean verified(Path path, String hash) throws Exception {
        return Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS) && Files.size(path) < 6_000_000 &&
            HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(path))).equals(hash);
    }
}
