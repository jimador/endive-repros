package repro;

import com.google.common.jimfs.Configuration;
import com.google.common.jimfs.Jimfs;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.FileSystem;
import java.nio.file.FileSystemException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.Map;
import run.endive.runtime.Store;
import run.endive.wasi.WasiExitException;
import run.endive.wasi.WasiOptions;
import run.endive.wasi.WasiPreview1;
import run.endive.wasm.Parser;

/**
 * Runs full-disk.wasm on the interpreter against a volume that fills up and
 * prints the errno the guest gets from fd_write.
 *
 * <p>With no arguments the volume is a Jimfs file system capped at 64 KiB.
 * With {@code --dir <path>} it is a real directory on the default file system,
 * and the app also prints what the JDK throws when it fills that volume itself.
 */
public final class FullDisk {

    private static final String VERSION = System.getProperty("endive.version", "unknown");

    // WASI preview1 errno values this repro can print.
    private static final Map<Integer, String> ERRNO =
            Map.of(8, "EBADF", 19, "EDQUOT", 29, "EIO", 44, "ENOENT", 51, "ENOSPC", 63, "EPERM", 76, "ENOTCAPABLE");

    public static void main(String[] args) throws Exception {
        if (args.length == 2 && args[0].equals("--dir")) {
            Path dir = Paths.get(args[1]);
            report("default file system " + dir, runGuest(dir));
            Files.deleteIfExists(dir.resolve("out.bin"));
            probeJdk(dir);
        } else if (args.length == 0) {
            Configuration config = Configuration.unix().toBuilder().setMaxSize(64 * 1024).build();
            try (FileSystem fs = Jimfs.newFileSystem(config)) {
                Path dir = fs.getPath("/data");
                Files.createDirectory(dir);
                report("Jimfs 64 KiB", runGuest(dir));
            }
        } else {
            System.err.println("usage: FullDisk [--dir <host path>]");
            System.exit(2);
        }
    }

    private static int runGuest(Path dir) throws IOException {
        WasiOptions options = WasiOptions.builder().withDirectory("/", dir).build();
        try (WasiPreview1 wasi = WasiPreview1.builder().withOptions(options).build()) {
            Store store = new Store().addFunction(wasi.toHostFunctions());
            store.instantiate("full-disk", Parser.parse(Paths.get("full-disk.wasm")));
        } catch (WasiExitException e) {
            return e.exitCode();
        }
        throw new IllegalStateException("guest returned without calling proc_exit");
    }

    private static void report(String volume, int exitCode) {
        String what;
        if (exitCode == 0) {
            what = "every fd_write succeeded";
        } else if (exitCode > 100) {
            what = "path_open errno " + name(exitCode - 100);
        } else {
            what = "fd_write errno " + name(exitCode);
        }
        System.out.printf(
                "endive %s, interpreter, %s: %s, expected %s%n",
                VERSION, volume, what, name(51));
    }

    private static String name(int errno) {
        String name = ERRNO.get(errno);
        return name == null ? String.valueOf(errno) : errno + " (" + name + ")";
    }

    // Fills the volume from plain Java and prints the exceptions the JDK throws.
    private static void probeJdk(Path dir) throws IOException {
        Path file = dir.resolve("jdk-probe.bin");
        ByteBuffer chunk = ByteBuffer.allocate(64 * 1024);
        try (FileChannel channel =
                FileChannel.open(
                        file,
                        StandardOpenOption.CREATE,
                        StandardOpenOption.TRUNCATE_EXISTING,
                        StandardOpenOption.WRITE)) {
            for (int i = 0; i < 1024; i++) {
                chunk.clear();
                channel.write(chunk);
            }
            System.out.println("FileChannel.write: wrote 64 MiB without an exception");
        } catch (IOException e) {
            System.out.println("FileChannel.write: " + describe(e));
        }
        try {
            Files.createDirectory(dir.resolve("jdk-probe-dir"));
            System.out.println("Files.createDirectory: succeeded");
        } catch (IOException e) {
            System.out.println("Files.createDirectory: " + describe(e));
        } finally {
            Files.deleteIfExists(dir.resolve("jdk-probe-dir"));
            Files.deleteIfExists(file);
        }
    }

    private static String describe(IOException e) {
        String text = e.getClass().getName() + ": " + e.getMessage();
        if (e instanceof FileSystemException) {
            text += " (getReason: " + ((FileSystemException) e).getReason() + ")";
        }
        return text;
    }
}
