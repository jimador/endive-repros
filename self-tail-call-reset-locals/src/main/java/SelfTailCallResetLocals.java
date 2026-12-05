import java.io.File;
import java.util.function.Function;

import run.endive.compiler.MachineFactoryCompiler;
import run.endive.runtime.Instance;
import run.endive.runtime.Machine;
import run.endive.wasm.Parser;
import run.endive.wasm.WasmModule;

/** Calls a self tail-calling wasm function on the interpreter and the runtime compiler. */
public class SelfTailCallResetLocals {

    public static void main(String[] args) {
        System.out.println("endive: " + endiveVersion());
        System.out.println("java: " + System.getProperty("java.vendor") + " " + System.getProperty("java.version"));
        System.out.println("os: " + System.getProperty("os.name") + " " + System.getProperty("os.version")
                + " " + System.getProperty("os.arch"));

        WasmModule module = Parser.parse(new File("self_tail_call_locals.wasm"));

        boolean ok = true;
        ok &= run("interpreter", Instance.builder(module).build());
        ok &= run("runtime compiler",
                Instance.builder(module).withMachineFactory(MachineFactoryCompiler::compile).build());

        if (ok) {
            System.out.println("PASS");
        } else {
            System.out.println("FAIL");
            System.exit(1);
        }
    }

    private static boolean run(String label, Instance instance) {
        boolean ok = true;
        for (long n : new long[] {0, 3}) {
            try {
                long[] result = instance.export("down").apply(n);
                long value = result[0];
                System.out.println(label + " down(" + n + ") = " + value);
                ok &= value == 0;
            } catch (Throwable t) {
                ok = false;
                System.out.println(label + " down(" + n + ") threw " + t.getClass().getName() + ": " + t.getMessage());
                StackTraceElement[] frames = t.getStackTrace();
                for (int i = 0; i < Math.min(6, frames.length); i++) {
                    System.out.println("    at " + frames[i]);
                }
            }
        }
        return ok;
    }

    private static String endiveVersion() {
        String v = System.getProperty("endive.version");
        if (v != null && !v.isEmpty()) {
            return v;
        }
        String impl = Instance.class.getPackage().getImplementationVersion();
        return impl != null ? impl : "unknown";
    }
}
