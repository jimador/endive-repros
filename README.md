# endive-repros

Small standalone apps, one folder per issue, each showing one behaviour of
[endive](https://github.com/bytecodealliance/endive), the pure-JVM WebAssembly runtime.
Each app runs against the latest endive release from Maven Central and against a local
build of `main`. Its README gives the one command and the output on both.

| Folder | What it shows |
|---|---|
| [self-tail-call-reset-locals](self-tail-call-reset-locals/) | The interpreter throws `ArrayIndexOutOfBoundsException` on a self `return_call` from a function with declared locals |
| [wasi-ioexception-always-eio](wasi-ioexception-always-eio/) | WASI answers EIO when a guest writes to a full disk |
| [enforce-function-size-limits](enforce-function-size-limits/) | The parser accepts function types and locals past its own limits |
| [trap-kind](trap-kind/) | Traps have no machine-readable kind and arrive as three exception classes |
| [wasi-read-only-preopen](wasi-read-only-preopen/) | A WASI preopen always lets the guest create, write, rename and delete files |

Each app needs JDK 11 or later and Maven. Run `mvn -Dendive.version=999-SNAPSHOT ...`
after `./mvnw -Dquickly` in an endive checkout to try `main`.

Licensed under the Apache License 2.0.
