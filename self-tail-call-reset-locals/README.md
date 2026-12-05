# self-tail-call-reset-locals

The endive interpreter throws `ArrayIndexOutOfBoundsException` when a function that declares
locals tail-calls itself with `return_call`. The runtime compiler returns the right value.

`InterpreterMachine.RETURN_CALL` reuses the current frame for a self tail call and calls
`StackFrame.reset(long[], Object[])`. `reset` copies `args` into every slot of `locals`, but
`args` holds only the params, so the loop reads past the end of `args` at `StackFrame.java:115`.

## The module

[`self_tail_call_locals.wat`](self_tail_call_locals.wat), compiled to
`self_tail_call_locals.wasm` with `wasm-tools parse` (wasm-tools 1.264.0):

```wat
(module
  (func $down (export "down") (param $n i32) (result i32)
    (local $seen i32)
    (if (local.get $seen) (then (return (i32.const -1))))
    (local.set $seen (i32.const 1))
    (if (i32.eqz (local.get $n)) (then (return (i32.const 0))))
    (return_call $down (i32.sub (local.get $n) (i32.const 1)))))
```

| Result of `down(3)` | Meaning |
|---|---|
| `0` | correct |
| `ArrayIndexOutOfBoundsException` | `reset` reads past the end of `args` |
| `-1` | the params were reloaded but `$seen` kept the value from the previous call |

## Run it

JDK 11 or later and Maven.

```bash
./run.sh                                  # endive 1.3.0 from Maven Central
./run.sh -Dendive.version=999-SNAPSHOT    # endive main, after ./mvnw -Dquickly in an endive checkout
```

`run.sh` runs `mvn -q compile exec:java`. The app calls `down(0)` and `down(3)` on the
interpreter and on the runtime compiler (`MachineFactoryCompiler::compile`), prints `PASS` or
`FAIL`, and exits 1 on `FAIL`.

## Output on 1.3.0

```
endive: 1.3.0
java: Eclipse Adoptium 25.0.5.1
os: Mac OS X 27.2.1 aarch64
interpreter down(0) = 0
interpreter down(3) threw java.lang.ArrayIndexOutOfBoundsException: Index 1 out of bounds for length 1
    at run.endive.runtime.StackFrame.reset(StackFrame.java:115)
    at run.endive.runtime.InterpreterMachine.RETURN_CALL(InterpreterMachine.java:2849)
    at run.endive.runtime.InterpreterMachine.eval(InterpreterMachine.java:325)
    at run.endive.runtime.InterpreterMachine.call(InterpreterMachine.java:116)
    at run.endive.runtime.InterpreterMachine.call(InterpreterMachine.java:55)
    at run.endive.runtime.Instance$Exports$1.apply(Instance.java:301)
runtime compiler down(0) = 0
runtime compiler down(3) = 0
FAIL
```

## Output on main (`b63e5d4b70ed5216aad28249cb760017fed5bc6f`)

```
endive: 999-SNAPSHOT
java: Eclipse Adoptium 25.0.5.1
os: Mac OS X 27.2.1 aarch64
interpreter down(0) = 0
interpreter down(3) threw java.lang.ArrayIndexOutOfBoundsException: Index 1 out of bounds for length 1
    at run.endive.runtime.StackFrame.reset(StackFrame.java:115)
    at run.endive.runtime.InterpreterMachine.RETURN_CALL(InterpreterMachine.java:2849)
    at run.endive.runtime.InterpreterMachine.eval(InterpreterMachine.java:325)
    at run.endive.runtime.InterpreterMachine.call(InterpreterMachine.java:116)
    at run.endive.runtime.InterpreterMachine.call(InterpreterMachine.java:55)
    at run.endive.runtime.Instance$Exports$1.apply(Instance.java:301)
runtime compiler down(0) = 0
runtime compiler down(3) = 0
FAIL
```

## Version

- endive 1.3.0 (`runtime-1.3.0.jar` sha1 `f863b504a7b85e53b87d1c77ed52e7082fcf075e`)
- endive main `b63e5d4b70ed5216aad28249cb760017fed5bc6f`, installed as `999-SNAPSHOT` with `./mvnw -B -Dquickly`
- OpenJDK Runtime Environment Temurin-25.0.5.1+2 (build 25.0.5.1+2-LTS)
- macOS 27.2.1, aarch64
- `self_tail_call_locals.wasm` sha1 `ae2f81dc0a1ecd338fd0fdff44c0557591de7170`
