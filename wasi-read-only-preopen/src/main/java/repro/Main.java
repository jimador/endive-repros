package repro;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import run.endive.runtime.Store;
import run.endive.wasi.WasiOptions;
import run.endive.wasi.WasiPreview1;
import run.endive.wasm.Parser;

/**
 * Preopens a fresh temp directory as /data, runs guest.wasm on the interpreter, and shows which
 * changes the guest made to the host directory.
 */
public final class Main {
    public static void main(String[] args) throws IOException {
        Path dir = Files.createTempDirectory("wasi-read-only-preopen");
        Files.write(dir.resolve("existing.txt"), "seeded by the host\n".getBytes(StandardCharsets.UTF_8));
        Files.write(dir.resolve("delete-me.txt"), "seeded by the host\n".getBytes(StandardCharsets.UTF_8));
        Files.createDirectory(dir.resolve("empty-dir"));

        System.out.println("endive " + System.getProperty("endive.version") + ", interpreter");
        System.out.println(
                "JDK " + System.getProperty("java.vendor") + " " + System.getProperty("java.version")
                        + ", " + System.getProperty("os.name") + " " + System.getProperty("os.arch"));
        System.out.println();
        System.out.println("Host directory before:");
        list(dir);

        var stdout = new ByteArrayOutputStream();
        var options = WasiOptions.builder().withStdout(stdout).withDirectory("/data", dir).build();
        try (var wasi = WasiPreview1.builder().withOptions(options).build()) {
            var store = new Store().addFunction(wasi.toHostFunctions());
            store.instantiate("guest", Parser.parse(Path.of("guest.wasm")));
        }
        String guest = stdout.toString(StandardCharsets.UTF_8);

        System.out.println();
        System.out.println("Guest output (errno 0 is success, 76 is ENOTCAPABLE):");
        System.out.print(guest);
        System.out.println();
        System.out.println("Host directory after:");
        list(dir);

        long calls = guest.lines().filter(l -> !l.startsWith("fd_fdstat_get")).count();
        long refused =
                guest.lines()
                        .filter(l -> !l.startsWith("fd_fdstat_get"))
                        .filter(l -> !l.endsWith(" errno=0"))
                        .count();
        System.out.println();
        if (refused == 0) {
            System.out.println(
                    "RESULT: every mutating call succeeded (" + calls + " of " + calls
                            + "). WasiOptions has no read-only preopen.");
        } else {
            System.out.println("RESULT: " + refused + " of " + calls + " mutating calls were refused.");
        }
    }

    private static void list(Path dir) throws IOException {
        try (Stream<Path> paths = Files.walk(dir)) {
            for (Path p : paths.filter(p -> !p.equals(dir)).sorted().collect(Collectors.toList())) {
                String name = dir.relativize(p).toString().replace('\\', '/');
                if (Files.isDirectory(p)) {
                    System.out.println("  " + name + "/");
                } else {
                    System.out.println("  " + name + " (" + Files.size(p) + " bytes)");
                }
            }
        }
    }
}
