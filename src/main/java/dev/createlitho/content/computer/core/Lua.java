package dev.createlitho.content.computer.core;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * A small, sandboxed Lua <i>subset</i> interpreter for the virtual computer. It is intentionally
 * minimal (no metatables, no coroutines, no file/OS access, single-level tables) so a program can
 * never touch the host, the real filesystem or the network outside the computer's own
 * {@link VirtualMachine.NetworkLink}.
 *
 * <p>Execution is bounded by an operation budget supplied each tick. When the budget is exhausted
 * the program pauses ({@code suspended}) and the whole chunk is re-run on the next tick — globals
 * survive because the {@link Session} keeps its {@link Env}. Programs should therefore be written
 * as polling event loops (draw / read input each tick) rather than one-shot scripts that assume
 * mid-statement continuation. This is a documented limitation of the toy runtime, not a security
 * hole.</p>
 *
 * <p>Lua runs on <b>any</b> installed CPU. Rust (bytecode) is additionally gated to generation-1
 * hardware, per the project constraint that medium and new CPUs do not support Rust.</p>
 */
public final class Lua {

    public static VirtualMachine.State run(VirtualMachine vm, byte[] source, int budget) {
        try {
            String src = new String(source, java.nio.charset.StandardCharsets.UTF_8);
            Session s = (Session) vm.luaSession;
            if (s == null) {
                s = new Session(LuaParser.parse(src));
                vm.luaSession = s;
            }
            s.run(vm, budget);
            if (s.done) { vm.luaSession = null; return VirtualMachine.State.HALTED; }
            return VirtualMachine.State.RUNNING;
        } catch (LuaError | ReturnSignal e) {
            vm.luaSession = null; vm.state = VirtualMachine.State.ERROR; vm.error = VirtualMachine.VmError.BAD_PROGRAM;
            return VirtualMachine.State.ERROR;
        } catch (RuntimeException e) {
            vm.luaSession = null; vm.state = VirtualMachine.State.ERROR; vm.error = VirtualMachine.VmError.BAD_PROGRAM;
            return VirtualMachine.State.ERROR;
        }
    }

    static final class Session {
        final List<Stmt> stmts;
        final Env globals = new Env(null);
        boolean done;
        Session(List<Stmt> stmts) { this.stmts = stmts; LuaBuiltins.install(globals); }
        void run(VirtualMachine vm, int budget) {
            Evaluator ev = new Evaluator(vm, budget);
            try {
                ev.execBlock(stmts, globals);
            } catch (Suspend sus) {
                // out of budget for this tick; resume (re-run) next tick
            } catch (ReturnSignal | BreakSignal rs) {
                // top-level return/break terminates the program
            }
            done = !ev.suspended;
        }
    }

    /** Environment: a chained scope. Doubles as the "table" type for member access ({@code comp.pixel}). */
    static final class Env {
        final Env parent;
        final Map<String, Object> vars = new HashMap<>();
        Env(Env parent) { this.parent = parent; }
        Object get(String n) {
            Env e = this;
            while (e != null) { if (e.vars.containsKey(n)) return e.vars.get(n); e = e.parent; }
            return null;
        }
        void set(String n, Object v) {
            Env e = this;
            while (e != null) { if (e.vars.containsKey(n)) { e.vars.put(n, v); return; } e = e.parent; }
            Env root = this;
            while (root.parent != null) root = root.parent;
            root.vars.put(n, v); // undeclared assignment creates a GLOBAL (Lua semantics)
        }
        void declare(String n, Object v) { vars.put(n, v); }
    }

    /** Built-in function implemented in Java (print, comp.*). */
    interface LuaFunc { Object call(Evaluator ev, List<Object> args); }

    /** User-defined function from {@code function f(a,b) ... end}. */
    static final class LuaClosure {
        final List<String> params;
        final List<Stmt> body;
        final Env defEnv;
        LuaClosure(List<String> params, List<Stmt> body, Env defEnv) { this.params = params; this.body = body; this.defEnv = defEnv; }
    }

    /** Unwinds a closure (or the top-level chunk) on {@code return [expr]}. */
    static final class ReturnSignal extends RuntimeException {
        final Object value;
        ReturnSignal(Object v) { super(null, null, false, false); value = v; }
    }

    /** Unwinds the innermost loop on {@code break}. */
    static final class BreakSignal extends RuntimeException { BreakSignal() { super(null, null, false, false); } }

    static final class LuaError extends RuntimeException { LuaError(String m) { super(m); } }
    static final class Suspend extends RuntimeException {}

    static final class Evaluator {
        final VirtualMachine vm;
        int ops; final int limit; boolean suspended;
        Evaluator(VirtualMachine vm, int limit) { this.vm = vm; this.limit = Math.max(1, limit); }
        void tick() { if (++ops > limit) { suspended = true; throw new Suspend(); } }

        void execBlock(List<Stmt> stmts, Env env) {
            for (Stmt s : stmts) { exec(s, env); if (suspended) return; }
        }

        void exec(Stmt s, Env env) {
            tick();
            if (s instanceof Stmt.Local) {
                Stmt.Local l = (Stmt.Local) s;
                for (int i = 0; i < l.names.size(); i++)
                    env.declare(l.names.get(i), i < l.values.size() ? eval(l.values.get(i), env) : null);
            } else if (s instanceof Stmt.Func) {
                Stmt.Func f = (Stmt.Func) s;
                env.declare(f.name, new LuaClosure(f.params, f.body, env));
            } else if (s instanceof Stmt.Assign) {
                Stmt.Assign a = (Stmt.Assign) s; env.set(a.name, eval(a.value, env));
            } else if (s instanceof Stmt.Call) {
                eval(((Stmt.Call) s).expr, env);
            } else if (s instanceof Stmt.Return) {
                Stmt.Return r = (Stmt.Return) s;
                throw new ReturnSignal(r.value != null ? eval(r.value, env) : null);
            } else if (s instanceof Stmt.Break) {
                throw new BreakSignal();
            } else if (s instanceof Stmt.If) {
                Stmt.If iff = (Stmt.If) s;
                if (truthy(eval(iff.cond, env))) execBlock(iff.thenB, env);
                else if (iff.elseB != null) execBlock(iff.elseB, env);
            } else if (s instanceof Stmt.While) {
                Stmt.While w = (Stmt.While) s;
                while (truthy(eval(w.cond, env))) {
                    tick();
                    try { execBlock(w.body, new Env(env)); } catch (BreakSignal bs) { break; }
                    if (suspended) return;
                }
            } else if (s instanceof Stmt.For) {
                Stmt.For f = (Stmt.For) s;
                long start = toLong(eval(f.from, env)), stop = toLong(eval(f.to, env));
                long step = f.step != null ? toLong(eval(f.step, env)) : 1;
                if (step == 0) step = 1;
                Env loop = new Env(env);
                outer:
                for (long i = start; (step > 0 ? i <= stop : i >= stop); i += step) {
                    loop.vars.put(f.var, i); tick();
                    try { execBlock(f.body, loop); } catch (BreakSignal bs) { break outer; }
                    if (suspended) return;
                }
            }
        }

        Object eval(Expr e, Env env) {
            tick();
            if (e instanceof Expr.Num) return ((Expr.Num) e).v;
            if (e instanceof Expr.Str) return ((Expr.Str) e).v;
            if (e instanceof Expr.Bool) return ((Expr.Bool) e).v;
            if (e instanceof Expr.Nil) return null;
            if (e instanceof Expr.Var) {
                String name = ((Expr.Var) e).name;
                int dot = name.indexOf('.');
                if (dot < 0) return env.get(name);
                // member access (one level: comp.pixel) — root must be a table (Env)
                Object root = env.get(name.substring(0, dot));
                if (root instanceof Env) return ((Env) root).get(name.substring(dot + 1));
                return null;
            }
            if (e instanceof Expr.Unary) {
                Expr.Unary u = (Expr.Unary) e;
                if (u.op.equals("-")) return -toLong(eval(u.e, env));
                if (u.op.equals("not")) return !truthy(eval(u.e, env));
                if (u.op.equals("#")) {
                    Object v = eval(u.e, env);
                    return v instanceof String ? (long) ((String) v).length() : 0L;
                }
            }
            if (e instanceof Expr.Binary) {
                Expr.Binary b = (Expr.Binary) e;
                if (b.op.equals("and")) return truthy(eval(b.l, env)) ? eval(b.r, env) : eval(b.l, env);
                if (b.op.equals("or")) return truthy(eval(b.l, env)) ? eval(b.l, env) : eval(b.r, env);
                Object lv = eval(b.l, env), rv = eval(b.r, env);
                if (b.op.equals("..")) return str(lv) + str(rv);
                if (b.op.equals("==")) return Objects_eq(lv, rv);
                if (b.op.equals("~=")) return !Objects_eq(lv, rv);
                if (b.op.equals("<") || b.op.equals(">") || b.op.equals("<=") || b.op.equals(">=")) {
                    if (lv instanceof String && rv instanceof String) {
                        int c = ((String) lv).compareTo((String) rv);
                        switch (b.op) { case "<": return c < 0; case ">": return c > 0; case "<=": return c <= 0; default: return c >= 0; }
                    }
                    long l = toLong(lv), r = toLong(rv);
                    switch (b.op) { case "<": return l < r; case ">": return l > r; case "<=": return l <= r; default: return l >= r; }
                }
                long l = toLong(lv), r = toLong(rv);
                switch (b.op) {
                    case "+": return l + r;
                    case "-": return l - r;
                    case "*": return l * r;
                    case "/": return r == 0 ? 0L : l / r;
                    case "%": return r == 0 ? 0L : l % r;
                    case "^": return (long) Math.pow(l, r);
                    default: throw new LuaError("bad op " + b.op);
                }
            }
            if (e instanceof Expr.Call) {
                Expr.Call c = (Expr.Call) e;
                Object fn = eval(c.func, env);
                List<Object> args = new ArrayList<>();
                for (Expr a : c.args) args.add(eval(a, env));
                if (fn instanceof LuaFunc) return ((LuaFunc) fn).call(this, args);
                if (fn instanceof LuaClosure) return invoke((LuaClosure) fn, args);
                throw new LuaError("not a function");
            }
            throw new LuaError("bad expression");
        }

        Object invoke(LuaClosure cl, List<Object> args) {
            Env fenv = new Env(cl.defEnv);
            for (int i = 0; i < cl.params.size(); i++)
                fenv.vars.put(cl.params.get(i), i < args.size() ? args.get(i) : null);
            try {
                execBlock(cl.body, fenv);
            } catch (ReturnSignal rs) {
                return rs.value;
            }
            return null;
        }

        static boolean Objects_eq(Object a, Object b) {
            if (a instanceof Long && b instanceof Long) return a.equals(b);
            if (a instanceof Double && b instanceof Double) return a.equals(b);
            return java.util.Objects.equals(a, b) || (toLong(a) == toLong(b) && !(a instanceof String) && !(b instanceof String));
        }
    }

    static boolean truthy(Object o) { return o != null && !(o instanceof Boolean && !((Boolean) o)); }
    static long toLong(Object o) {
        if (o instanceof Long) return (Long) o;
        if (o instanceof Boolean) return ((Boolean) o) ? 1 : 0;
        if (o instanceof Double) return (long) (double) (Double) o;
        return 0;
    }
    static int toInt(List<Object> a, int i) { return (int) toLong(a.size() > i ? a.get(i) : 0L); }
    static String str(Object o) {
        if (o == null) return "nil";
        if (o instanceof Boolean) return (Boolean) o ? "true" : "false";
        if (o instanceof Long) return String.valueOf(o);
        if (o instanceof Double) { double d = (Double) o; return d == Math.rint(d) && Math.abs(d) < 1e15 ? String.valueOf((long) d) : String.valueOf(d); }
        return String.valueOf(o);
    }
    static long bytesToLong(byte[] d) { long v = 0; if (d != null) for (byte b : d) v = (v << 8) | (b & 0xFF); return v; }
    static byte[] longToBytes(long v) { return new byte[] { (byte)(v>>>24),(byte)(v>>>16),(byte)(v>>>8),(byte)v }; }

    // ----------------------------------------------------------- AST (nested so evaluator refs resolve)
    interface Stmt {
        class Local implements Stmt { final List<String> names; final List<Expr> values; Local(List<String> n, List<Expr> v){names=n;values=v;} }
        class Func implements Stmt { final String name; final List<String> params; final List<Stmt> body; Func(String n, List<String> p, List<Stmt> b){name=n;params=p;body=b;} }
        class Assign implements Stmt { final String name; final Expr value; Assign(String n, Expr v){name=n;value=v;} }
        class Call implements Stmt { final Expr expr; Call(Expr e){expr=e;} }
        class Return implements Stmt { final Expr value; Return(Expr v){value=v;} }
        class If implements Stmt { final Expr cond; final List<Stmt> thenB; final List<Stmt> elseB; If(Expr c, List<Stmt> t, List<Stmt> e){cond=c;thenB=t;elseB=e;} }
        class Break implements Stmt {}
        class While implements Stmt { final Expr cond; final List<Stmt> body; While(Expr c, List<Stmt> b){cond=c;body=b;} }
        class For implements Stmt { final String var; final Expr from, to, step; final List<Stmt> body; For(String v, Expr f, Expr t, Expr s, List<Stmt> b){var=v;from=f;to=t;step=s;body=b;} }
    }

    interface Expr {
        class Num implements Expr { final long v; Num(long v){this.v=v;} }
        class Str implements Expr { final String v; Str(String v){this.v=v;} }
        class Bool implements Expr { final boolean v; Bool(boolean v){this.v=v;} }
        class Nil implements Expr {}
        class Var implements Expr { final String name; Var(String n){name=n;} }
        class Unary implements Expr { final String op; final Expr e; Unary(String o, Expr e){this.op=o;this.e=e;} }
        class Binary implements Expr { final String op; final Expr l, r; Binary(String o, Expr l, Expr r){this.op=o;this.l=l;this.r=r;} }
        class Call implements Expr { final Expr func; final List<Expr> args; Call(Expr f, List<Expr> a){func=f;args=a;} }
    }
}
