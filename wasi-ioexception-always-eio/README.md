# wasi-ioexception-always-eio

endive's WASI answers `EIO` (29) when a guest's `fd_write` hits a full disk. The guest
expects `ENOSPC` (51). `WasiPreview1.fdWrite` catches the `IOException` and returns
`WasiErrno.EIO` for every cause, so a guest cannot tell a full disk from a device fault.

## The module

[`full-disk.wat`](full-disk.wat) opens `out.bin` in the first preopen with `O_CREAT|O_TRUNC`
and writes 64 KiB to it up to 64 times. It exits with the first nonzero `fd_write` errno, 0 if
every write succeeds, or 100 plus the errno if `path_open` fails.

`full-disk.wasm` is built with wasm-tools 1.264.0:

```bash
wasm-tools parse full-disk.wat -o full-disk.wasm
```

sha256 `eb5a705a5e62c815e54dcf9f48bb4ba3bbcf228cdf0f8e9ae73ade42c4b168b7`.

## Run it

[`FullDisk.java`](src/main/java/repro/FullDisk.java) runs the module on the interpreter and
prints the errno.

With no arguments, the preopen is a Jimfs 1.3.0 file system capped at 64 KiB
(`Configuration.unix().toBuilder().setMaxSize(64 * 1024)`):

```bash
mvn -q compile exec:java
```

With `--dir`, the preopen is a real directory on the default file system. The app then also
fills that volume from plain Java and prints what the JDK throws. A 1 MiB volume on macOS:

```bash
hdiutil create -size 1m -fs HFS+ -volname endive-full endive-full.dmg
hdiutil attach endive-full.dmg
mvn -q compile exec:java -Dexec.args="--dir /Volumes/endive-full"
hdiutil detach /Volumes/endive-full
```

On Linux, `mount -t tmpfs -o size=1m tmpfs <dir>` gives the same full volume.

Add `-Dendive.version=999-SNAPSHOT` to run against a local `./mvnw -Dquickly` build of
endive `main`.

## Output

endive 1.3.0:

```
endive 1.3.0, interpreter, Jimfs 64 KiB: fd_write errno 29 (EIO), expected 51 (ENOSPC)
endive 1.3.0, interpreter, default file system /Volumes/endive-full: fd_write errno 29 (EIO), expected 51 (ENOSPC)
FileChannel.write: java.io.IOException: No space left on device
Files.createDirectory: succeeded
```

endive `main` at `b63e5d4b70ed5216aad28249cb760017fed5bc6f`:

```
endive 999-SNAPSHOT, interpreter, Jimfs 64 KiB: fd_write errno 29 (EIO), expected 51 (ENOSPC)
endive 999-SNAPSHOT, interpreter, default file system /Volumes/endive-full: fd_write errno 29 (EIO), expected 51 (ENOSPC)
FileChannel.write: java.io.IOException: No space left on device
Files.createDirectory: succeeded
```

On a full volume the JDK throws a plain `java.io.IOException` with the OS text
"No space left on device". `Files.createDirectory` still succeeds on the full HFS+ volume.

wasmtime 51.0.0 on the same full volume answers `ENOSPC`:

```bash
$ wasmtime run --dir /Volumes/endive-full::/ full-disk.wasm; echo $?
51
```

## Versions

| | |
|---|---|
| endive | 1.3.0, and `main` at `b63e5d4b` |
| JDK | Temurin 25.0.5.1+2 |
| OS | macOS 27.2.1, arm64 |
| Jimfs | 1.3.0 |
