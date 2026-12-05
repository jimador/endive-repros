# wasi-read-only-preopen

A WASI guest can create, write, truncate, rename and delete files under any directory the host
preopens with `WasiOptions.Builder.withDirectory(String, Path)`. The builder has no read-only
option, and `fd_fdstat_get` reports the full directory rights on every preopen.

`guest.wat` is a WASI command module. It makes seven changes under preopen fd 3 and prints the
errno each call returns. `src/main/java/repro/Main.java` seeds a temp directory, preopens it as
`/data`, runs the guest on the interpreter, and lists the host directory before and after.

Host file modes do not make a preopen read-only for every host: a process running as root on
Linux holds `CAP_DAC_OVERRIDE` and writes into a `0555` directory anyway.

## Run

```bash
./run.sh        # endive 1.3.0 from Maven Central
./run.sh main   # endive 999-SNAPSHOT, after ./mvnw -Dquickly in an endive checkout
```

It needs JDK 11 or later and Maven. `guest.wasm` is built from `guest.wat` with
`wasm-tools parse guest.wat -o guest.wasm` (wasm-tools 1.264.0, sha256
`403009be97284250bfc8ac8d6510a0d5f881e7616b0ab9eb8a70256d2fb94302`).

## Output

endive 1.3.0, JDK 25 Temurin, macOS 27.2.1 arm64:

```text
endive 1.3.0, interpreter
JDK Eclipse Adoptium 25.0.5.1, Mac OS X aarch64

Host directory before:
  delete-me.txt (19 bytes)
  empty-dir/
  existing.txt (19 bytes)

Guest output (errno 0 is success, 76 is ENOTCAPABLE):
fd_fdstat_get(3) errno=0 rights_base=0x0000000007b7fe19 rights_inheriting=0x000000000ff7ffff
path_open(new.txt, O_CREAT, FD_WRITE) errno=0
fd_write(new.txt, 6 bytes) errno=0
path_open(existing.txt, O_TRUNC, FD_WRITE) errno=0
path_create_directory(newdir) errno=0
path_rename(new.txt, newdir/renamed.txt) errno=0
path_unlink_file(delete-me.txt) errno=0
path_remove_directory(empty-dir) errno=0

Host directory after:
  existing.txt (0 bytes)
  newdir/
  newdir/renamed.txt (6 bytes)

RESULT: every mutating call succeeded (7 of 7). WasiOptions has no read-only preopen.
```

endive `main` at `b63e5d4b`, built with `./mvnw -Dquickly`, same JDK and machine:

```text
endive 999-SNAPSHOT, interpreter
JDK Eclipse Adoptium 25.0.5.1, Mac OS X aarch64

Host directory before:
  delete-me.txt (19 bytes)
  empty-dir/
  existing.txt (19 bytes)

Guest output (errno 0 is success, 76 is ENOTCAPABLE):
fd_fdstat_get(3) errno=0 rights_base=0x0000000007b7fe19 rights_inheriting=0x000000000ff7ffff
path_open(new.txt, O_CREAT, FD_WRITE) errno=0
fd_write(new.txt, 6 bytes) errno=0
path_open(existing.txt, O_TRUNC, FD_WRITE) errno=0
path_create_directory(newdir) errno=0
path_rename(new.txt, newdir/renamed.txt) errno=0
path_unlink_file(delete-me.txt) errno=0
path_remove_directory(empty-dir) errno=0

Host directory after:
  existing.txt (0 bytes)
  newdir/
  newdir/renamed.txt (6 bytes)

RESULT: every mutating call succeeded (7 of 7). WasiOptions has no read-only preopen.
```

`rights_base` `0x7b7fe19` is `DIRECTORY_RIGHTS_BASE` in `WasiRights.java`. It includes
`PATH_CREATE_FILE`, `PATH_CREATE_DIRECTORY`, `PATH_RENAME_SOURCE`, `PATH_RENAME_TARGET`,
`PATH_UNLINK_FILE` and `PATH_REMOVE_DIRECTORY`. `rights_inheriting` adds the file rights,
including `FD_WRITE`, `FD_ALLOCATE` and `FD_FILESTAT_SET_SIZE`, for files opened under it.

wazero is not installed on this machine, so there is no reference run.
