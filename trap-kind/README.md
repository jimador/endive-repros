# trap-kind

endive reports Wasm traps as three unrelated exception classes, and none of them carries a machine-readable kind. A host that wants to tell `unreachable` from integer divide by zero or an out-of-bounds access has to match on the message text.

`trap-kind.wat` exports one function per trap. `Main` runs each export on the interpreter and on the runtime compiler, catches what it throws, and prints the class, its superclasses up to `RuntimeException`, the cause, and the message. The runtime compiler is built with `InterpreterFallback.FAIL`, so every export runs compiled. `Main` then parses four bytes that are not Wasm and lists the public methods each exception class declares itself.

## Run

Needs JDK 11 or later and Maven.

```bash
mvn -q compile exec:java
```

That uses endive 1.3.0 from Maven Central. To run against `main`, install it with `./mvnw -Dquickly` in an endive checkout, then:

```bash
mvn -q -Dendive.version=999-SNAPSHOT clean compile exec:java
```

`trap-kind.wasm` is built from `trap-kind.wat` with wasm-tools 1.264.0:

```bash
wasm-tools parse trap-kind.wat -o trap-kind.wasm
```

## What it shows

- Spec traps come out as `TrapException`, `WasmRuntimeException`, or a plain `WasmEngineException`.
- "out of bounds memory access" is a `WasmRuntimeException` for `i32.load` and a `TrapException` for `array.new_data`.
- A parse failure is also a `WasmEngineException` (`MalformedException`), so catching the base class does not separate traps from engine errors.
- None of the three classes declares a method of its own, so there is no kind to read.
- Stack exhaustion is the one trap with a typed signal: its cause is `StackOverflowError`.
- The two machines give the same message for every trap except the null references: "Trapped on ref_as_non_null on null reference" against "null reference", and "Trapped on call_ref on null function reference" against "null function reference".

## Output on 1.3.0

```
endive 1.3.0

| export | machine | exception | superclasses | cause | message |
|---|---|---|---|---|---|
| unreachable | interpreter | run.endive.runtime.TrapException | WasmEngineException < RuntimeException |  | Trapped on unreachable instruction |
| unreachable | runtime compiler | run.endive.runtime.TrapException | WasmEngineException < RuntimeException |  | Trapped on unreachable instruction |
| i32.div_s by zero | interpreter | run.endive.runtime.WasmRuntimeException | WasmEngineException < RuntimeException |  | integer divide by zero |
| i32.div_s by zero | runtime compiler | run.endive.runtime.WasmRuntimeException | WasmEngineException < RuntimeException |  | integer divide by zero |
| i32.load out of bounds | interpreter | run.endive.runtime.WasmRuntimeException | WasmEngineException < RuntimeException |  | out of bounds memory access: attempted to access address: 65536 but limit is: 65536 and size: 4 |
| i32.load out of bounds | runtime compiler | run.endive.runtime.WasmRuntimeException | WasmEngineException < RuntimeException |  | out of bounds memory access: attempted to access address: 65536 but limit is: 65536 and size: 4 |
| call_indirect type mismatch | interpreter | run.endive.wasm.WasmEngineException | RuntimeException |  | indirect call type mismatch |
| call_indirect type mismatch | runtime compiler | run.endive.wasm.WasmEngineException | RuntimeException |  | indirect call type mismatch |
| unbounded recursion | interpreter | run.endive.wasm.WasmEngineException | RuntimeException | java.lang.StackOverflowError | call stack exhausted |
| unbounded recursion | runtime compiler | run.endive.wasm.WasmEngineException | RuntimeException | java.lang.StackOverflowError | call stack exhausted |
| array.new_data out of bounds | interpreter | run.endive.runtime.TrapException | WasmEngineException < RuntimeException |  | out of bounds memory access |
| array.new_data out of bounds | runtime compiler | run.endive.runtime.TrapException | WasmEngineException < RuntimeException |  | out of bounds memory access |
| ref.as_non_null on null | interpreter | run.endive.runtime.TrapException | WasmEngineException < RuntimeException |  | Trapped on ref_as_non_null on null reference |
| ref.as_non_null on null | runtime compiler | run.endive.runtime.TrapException | WasmEngineException < RuntimeException |  | null reference |
| call_ref on null | interpreter | run.endive.runtime.TrapException | WasmEngineException < RuntimeException |  | Trapped on call_ref on null function reference |
| call_ref on null | runtime compiler | run.endive.runtime.TrapException | WasmEngineException < RuntimeException |  | null function reference |

Parsing 4 bytes that are not Wasm: run.endive.wasm.MalformedException < WasmEngineException < RuntimeException

Public methods each exception class declares itself:
  run.endive.runtime.TrapException: (none)
  run.endive.wasm.WasmEngineException: (none)
  run.endive.runtime.WasmRuntimeException: (none)
```

## Output on main

endive `main` at `b63e5d4b70ed5216aad28249cb760017fed5bc6f`, installed as `999-SNAPSHOT`:

```
endive 999-SNAPSHOT

| export | machine | exception | superclasses | cause | message |
|---|---|---|---|---|---|
| unreachable | interpreter | run.endive.runtime.TrapException | WasmEngineException < RuntimeException |  | Trapped on unreachable instruction |
| unreachable | runtime compiler | run.endive.runtime.TrapException | WasmEngineException < RuntimeException |  | Trapped on unreachable instruction |
| i32.div_s by zero | interpreter | run.endive.runtime.WasmRuntimeException | WasmEngineException < RuntimeException |  | integer divide by zero |
| i32.div_s by zero | runtime compiler | run.endive.runtime.WasmRuntimeException | WasmEngineException < RuntimeException |  | integer divide by zero |
| i32.load out of bounds | interpreter | run.endive.runtime.WasmRuntimeException | WasmEngineException < RuntimeException |  | out of bounds memory access: attempted to access address: 65536 but limit is: 65536 and size: 4 |
| i32.load out of bounds | runtime compiler | run.endive.runtime.WasmRuntimeException | WasmEngineException < RuntimeException |  | out of bounds memory access: attempted to access address: 65536 but limit is: 65536 and size: 4 |
| call_indirect type mismatch | interpreter | run.endive.wasm.WasmEngineException | RuntimeException |  | indirect call type mismatch |
| call_indirect type mismatch | runtime compiler | run.endive.wasm.WasmEngineException | RuntimeException |  | indirect call type mismatch |
| unbounded recursion | interpreter | run.endive.wasm.WasmEngineException | RuntimeException | java.lang.StackOverflowError | call stack exhausted |
| unbounded recursion | runtime compiler | run.endive.wasm.WasmEngineException | RuntimeException | java.lang.StackOverflowError | call stack exhausted |
| array.new_data out of bounds | interpreter | run.endive.runtime.TrapException | WasmEngineException < RuntimeException |  | out of bounds memory access |
| array.new_data out of bounds | runtime compiler | run.endive.runtime.TrapException | WasmEngineException < RuntimeException |  | out of bounds memory access |
| ref.as_non_null on null | interpreter | run.endive.runtime.TrapException | WasmEngineException < RuntimeException |  | Trapped on ref_as_non_null on null reference |
| ref.as_non_null on null | runtime compiler | run.endive.runtime.TrapException | WasmEngineException < RuntimeException |  | null reference |
| call_ref on null | interpreter | run.endive.runtime.TrapException | WasmEngineException < RuntimeException |  | Trapped on call_ref on null function reference |
| call_ref on null | runtime compiler | run.endive.runtime.TrapException | WasmEngineException < RuntimeException |  | null function reference |

Parsing 4 bytes that are not Wasm: run.endive.wasm.MalformedException < WasmEngineException < RuntimeException

Public methods each exception class declares itself:
  run.endive.runtime.TrapException: (none)
  run.endive.wasm.WasmEngineException: (none)
  run.endive.runtime.WasmRuntimeException: (none)
```

## Versions

```
endive: 1.3.0 (Maven Central), main b63e5d4b70ed5216aad28249cb760017fed5bc6f (999-SNAPSHOT)
JDK: OpenJDK Runtime Environment Temurin-25.0.5.1+2 (build 25.0.5.1+2-LTS)
OS: macOS 27.2.1
Arch: arm64
wasm-tools: 1.264.0
```
