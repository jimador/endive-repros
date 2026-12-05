package trapkind;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import run.endive.compiler.InterpreterFallback;
import run.endive.compiler.MachineFactoryCompiler;
import run.endive.runtime.Instance;
import run.endive.wasm.Parser;
import run.endive.wasm.WasmModule;

public final class Main {
    private static final String[] EXPORTS = {
        "unreachable",
        "i32.div_s by zero",
        "i32.load out of bounds",
        "call_indirect type mismatch",
        "unbounded recursion",
        "array.new_data out of bounds",
        "ref.as_non_null on null",
        "call_ref on null",
    };

    private static final Set<Class<?>> SEEN = new LinkedHashSet<>();

    private Main() {}

    public static void main(String[] args) {
        Path wasm = Path.of(args.length > 0 ? args[0] : "trap-kind.wasm");
        WasmModule module = Parser.parse(wasm);
        System.out.println("endive " + endiveVersion());
        System.out.println();
        System.out.println("| export | machine | exception | superclasses | cause | message |");
        System.out.println("|---|---|---|---|---|---|");
        for (String name : EXPORTS) {
            run(name, "interpreter", Instance.builder(module).build());
            run(
                    name,
                    "runtime compiler",
                    Instance.builder(module)
                            .withMachineFactory(
                                    MachineFactoryCompiler.builder(module)
                                            .withInterpreterFallback(InterpreterFallback.FAIL)
                                            .compile())
                            .build());
        }
        System.out.println();
        try {
            Parser.parse(new byte[] {0, 1, 2, 3});
            System.out.println("Parsing 4 bytes that are not Wasm: (no exception)");
        } catch (RuntimeException e) {
            System.out.println(
                    "Parsing 4 bytes that are not Wasm: "
                            + e.getClass().getName()
                            + " < "
                            + superclasses(e.getClass()));
        }
        System.out.println();
        System.out.println("Public methods each exception class declares itself:");
        for (Class<?> type : SEEN) {
            List<String> methods = new ArrayList<>();
            for (Method m : type.getDeclaredMethods()) {
                if (Modifier.isPublic(m.getModifiers())) {
                    methods.add(m.getName() + "()");
                }
            }
            System.out.println(
                    "  " + type.getName() + ": " + (methods.isEmpty() ? "(none)" : String.join(", ", methods)));
        }
    }

    private static void run(String name, String machine, Instance instance) {
        String row;
        try {
            instance.export(name).apply();
            row = "(no exception) | | |";
        } catch (Throwable t) {
            for (Class<?> c = t.getClass(); c != RuntimeException.class; c = c.getSuperclass()) {
                SEEN.add(c);
            }
            Throwable cause = t.getCause();
            row =
                    t.getClass().getName()
                            + " | "
                            + superclasses(t.getClass())
                            + " | "
                            + (cause == null ? "" : cause.getClass().getName())
                            + " | "
                            + t.getMessage();
        }
        System.out.println("| " + name + " | " + machine + " | " + row + " |");
    }

    private static String superclasses(Class<?> type) {
        List<String> names = new ArrayList<>();
        for (Class<?> c = type.getSuperclass(); c != null; c = c.getSuperclass()) {
            names.add(c.getSimpleName());
            if (c == RuntimeException.class) {
                break;
            }
        }
        return String.join(" < ", names);
    }

    private static String endiveVersion() {
        Package p = Instance.class.getPackage();
        String v = p == null ? null : p.getImplementationVersion();
        return v == null ? System.getProperty("endive.version", "unknown") : v;
    }
}
