package dev.createlitho.computer.vm;

import dev.createlitho.computer.hardware.Language;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Compiles a small, safe imperative language into VM bytecode. This is the backend for the
 * <b>restricted Rust and Lua subsets</b>; it is deliberately tiny and has no access to the host.
 *
 * <p>Supported constructs (the same subset for both languages, with syntax normalised):
 * <ul>
 *   <li>variables: {@code local x = 1} / {@code let x = 1}; assignment {@code x = 2}</li>
 *   <li>arithmetic: {@code + - * / %}, comparisons {@code == != < > <= >=} (yield 0/1)</li>
 *   <li>{@code while cond do ... end} / {@code while cond { ... }}</li>
 *   <li>{@code if cond then ... else ... end} / {@code if cond { ... } else { ... }}</li>
 *   <li>{@code print(expr)} / {@code println!(expr)} — numbers via the runtime, strings as characters</li>
 * </ul>
 *
 * <p><b>Status:</b> this is a restricted subset, not a full Rust or Lua implementation. Assembly
 * ({@link Assembler}) is the fully-featured, supported baseline. The subset is real (it produces working
 * bytecode) but intentionally limited; full language conformance is <b>not</b> claimed.
 */
public final class SourceCompiler {
    private static final int VAR_BASE = 0x0200;       // user variables start after the runtime region
    private static final int VAR_SIZE = 4;
    private static final int R_RES = 0;              // expression result
    private static final int R_TEMP = 1;             // second operand / zero

    private SourceCompiler() {
    }

    public static Program compile(String name, Language language, String source) {
        if (language != Language.LUA && language != Language.RUST)
            throw new VmFault("SourceCompiler only handles LUA/RUST, got " + language);
        List<Token> tokens = lex(source);
        Parser p = new Parser(tokens);
        CodeBuilder cb = new CodeBuilder();
        Map<String, Integer> vars = new HashMap<>();
        p.program(cb, vars);
        int runtimeStart = cb.size();
        cb.appendRebased(Runtime.printInt(), runtimeStart);
        cb.resolveCalls(runtimeStart);
        return new Program(name, language, 16, 0, cb.code());
    }

    // ================================================================== lexer
    private enum T {
        NUM, IDENT, STR, LPAREN, RPAREN, LBRACE, RBRACE, SEMI,
        EQ, NE, LT, GT, LE, GE, PLUS, MINUS, STAR, SLASH, PERCENT, ASSIGN,
        LET, WHILE, IF, THEN, ELSE, END, DO, PRINT, EOF
    }

    private record Token(T type, String text, int num) {
    }

    private static List<Token> lex(String src) {
        List<Token> out = new ArrayList<>();
        int i = 0, n = src.length();
        while (i < n) {
            char c = src.charAt(i);
            if (Character.isWhitespace(c)) {
                i++;
                continue;
            }
            if (c == '/' && i + 1 < n && src.charAt(i + 1) == '/') {
                while (i < n && src.charAt(i) != '\n')
                    i++;
                continue;
            }
            if (c == '#') {
                while (i < n && src.charAt(i) != '\n')
                    i++;
                continue;
            }
            if (Character.isDigit(c)) {
                int start = i;
                while (i < n && (Character.isDigit(src.charAt(i)) || src.charAt(i) == '.'))
                    i++;
                out.add(new Token(T.NUM, src.substring(start, i), (int) Double.parseDouble(src.substring(start, i))));
                continue;
            }
            if (c == '"' || c == '\'') {
                char q = c;
                i++;
                StringBuilder sb = new StringBuilder();
                while (i < n && src.charAt(i) != q) {
                    if (src.charAt(i) == '\\' && i + 1 < n)
                        i++;
                    sb.append(src.charAt(i));
                    i++;
                }
                i++;
                out.add(new Token(T.STR, sb.toString(), 0));
                continue;
            }
            if (Character.isLetter(c) || c == '_') {
                int start = i;
                while (i < n && (Character.isLetterOrDigit(src.charAt(i)) || src.charAt(i) == '_' || src.charAt(i) == '!'))
                    i++;
                String word = src.substring(start, i);
                if (word.endsWith("!"))
                    word = word.substring(0, word.length() - 1);
                switch (word) {
                    case "local", "let" -> out.add(new Token(T.LET, word, 0));
                    case "while" -> out.add(new Token(T.WHILE, word, 0));
                    case "if" -> out.add(new Token(T.IF, word, 0));
                    case "then" -> out.add(new Token(T.THEN, word, 0));
                    case "else" -> out.add(new Token(T.ELSE, word, 0));
                    case "end" -> out.add(new Token(T.END, word, 0));
                    case "do" -> out.add(new Token(T.DO, word, 0));
                    case "print", "println" -> out.add(new Token(T.PRINT, word, 0));
                    default -> out.add(new Token(T.IDENT, word, 0));
                }
                continue;
            }
            switch (c) {
                case '(' -> { out.add(new Token(T.LPAREN, "(", 0)); i++; }
                case ')' -> { out.add(new Token(T.RPAREN, ")", 0)); i++; }
                case '{' -> { out.add(new Token(T.LBRACE, "{", 0)); i++; }
                case '}' -> { out.add(new Token(T.RBRACE, "}", 0)); i++; }
                case ';' -> { out.add(new Token(T.SEMI, ";", 0)); i++; }
                case '+' -> { out.add(new Token(T.PLUS, "+", 0)); i++; }
                case '-' -> { out.add(new Token(T.MINUS, "-", 0)); i++; }
                case '*' -> { out.add(new Token(T.STAR, "*", 0)); i++; }
                case '/' -> { out.add(new Token(T.SLASH, "/", 0)); i++; }
                case '%' -> { out.add(new Token(T.PERCENT, "%", 0)); i++; }
                case '=' -> {
                    if (i + 1 < n && src.charAt(i + 1) == '=') { out.add(new Token(T.EQ, "==", 0)); i += 2; }
                    else { out.add(new Token(T.ASSIGN, "=", 0)); i++; }
                }
                case '!' -> {
                    if (i + 1 < n && src.charAt(i + 1) == '=') { out.add(new Token(T.NE, "!=", 0)); i += 2; }
                    else { i++; }
                }
                case '<' -> {
                    if (i + 1 < n && src.charAt(i + 1) == '=') { out.add(new Token(T.LE, "<=", 0)); i += 2; }
                    else { out.add(new Token(T.LT, "<", 0)); i++; }
                }
                case '>' -> {
                    if (i + 1 < n && src.charAt(i + 1) == '=') { out.add(new Token(T.GE, ">=", 0)); i += 2; }
                    else { out.add(new Token(T.GT, ">", 0)); i++; }
                }
                default -> throw new VmFault("unexpected character: " + c);
            }
        }
        out.add(new Token(T.EOF, "", 0));
        return out;
    }

    // ================================================================== code builder
    private static final class CodeBuilder {
        final List<Instruction> code = new ArrayList<>();
        final List<Integer> callPatches = new ArrayList<>();

        int size() {
            return code.size();
        }

        void append(Instruction in) {
            code.add(in);
        }

        void append(List<Instruction> more) {
            code.addAll(more);
        }

        /** Appends a sub-routine whose jump targets are absolute within itself, re-basing them to the new offset. */
        void appendRebased(List<Instruction> more, int offset) {
            for (Instruction in : more) {
                Opcode op = in.op();
                if (op == Opcode.JMP || op == Opcode.JEQ || op == Opcode.JNE || op == Opcode.JLT
                        || op == Opcode.JGT || op == Opcode.JLE || op == Opcode.JGE || op == Opcode.CALL)
                    code.add(new Instruction(op, in.a() + offset, in.b(), in.c()));
                else
                    code.add(in);
            }
        }

        int emitJump(Opcode op) {
            code.add(Instruction.of(op, 0));
            return code.size() - 1;
        }

        int emitCall() {
            code.add(Instruction.of(Opcode.CALL, 0));
            callPatches.add(code.size() - 1);
            return code.size() - 1;
        }

        void setA(int idx, int a) {
            Instruction old = code.get(idx);
            code.set(idx, new Instruction(old.op(), a, old.b(), old.c()));
        }

        void resolveCalls(int target) {
            for (int idx : callPatches)
                setA(idx, target);
        }
    }

    // ================================================================== parser / compiler
    private static final class Parser {
        private final List<Token> toks;
        private int pos;

        Parser(List<Token> toks) {
            this.toks = toks;
        }

        private Token peek() {
            return toks.get(pos);
        }

        private Token next() {
            return toks.get(pos++);
        }

        private boolean is(T t) {
            return peek().type() == t;
        }

        private void expect(T t) {
            if (!is(t))
                throw new VmFault("expected " + t + " but got " + peek().type() + " (" + peek().text() + ")");
            next();
        }

        private void skipSemi() {
            if (is(T.SEMI))
                next();
        }

        void program(CodeBuilder cb, Map<String, Integer> vars) {
            while (!is(T.EOF)) {
                stmt(cb, vars);
                skipSemi();
            }
            cb.append(Instruction.of(Opcode.HALT));
        }

        private void stmt(CodeBuilder cb, Map<String, Integer> vars) {
            Token t = peek();
            if (t.type() == T.LET) {
                next();
                String name = expectIdent();
                expect(T.ASSIGN);
                expr(cb, vars, R_RES);
                int addr = allocate(vars, name);
                cb.append(Instruction.of(Opcode.STOREM, addr, R_RES));
            } else if (t.type() == T.WHILE) {
                next();
                comparison(cb, vars);
                cb.append(Instruction.of(Opcode.LOADI, R_TEMP, 0));
                cb.append(Instruction.of(Opcode.CMP, R_RES, R_TEMP));
                int exit = cb.emitJump(Opcode.JEQ);
                expectBlockStart();
                int start = cb.size();
                body(cb, vars);
                expectBlockEnd();
                cb.setA(exit, cb.size());
                cb.append(Instruction.of(Opcode.JMP, start));
            } else if (t.type() == T.IF) {
                next();
                comparison(cb, vars);
                cb.append(Instruction.of(Opcode.LOADI, R_TEMP, 0));
                cb.append(Instruction.of(Opcode.CMP, R_RES, R_TEMP));
                int exit = cb.emitJump(Opcode.JEQ);
                expectBlockStart();
                body(cb, vars);
                int jmp = cb.emitJump(Opcode.JMP);
                expectBlockEnd();
                int elseStart = cb.size();
                boolean hasElse = is(T.ELSE);
                if (hasElse) {
                    next();
                    expectBlockStart();
                    body(cb, vars);
                    expectBlockEnd();
                }
                cb.setA(exit, hasElse ? elseStart : cb.size());
                cb.setA(jmp, cb.size());
            } else if (t.type() == T.PRINT) {
                next();
                expect(T.LPAREN);
                Token inner = peek();
                if (inner.type() == T.STR) {
                    next();
                    for (char ch : inner.text().toCharArray())
                        cb.append(Instruction.of(Opcode.OUT, 2, ch & 0xFF));
                } else {
                    expr(cb, vars, R_RES);
                    cb.emitCall();
                }
                expect(T.RPAREN);
            } else if (t.type() == T.IDENT) {
                String name = next().text();
                expect(T.ASSIGN);
                expr(cb, vars, R_RES);
                Integer addr = vars.get(name);
                if (addr == null)
                    throw new VmFault("undefined variable: " + name);
                cb.append(Instruction.of(Opcode.STOREM, addr, R_RES));
            } else {
                throw new VmFault("unexpected token: " + t.text());
            }
        }

        private void body(CodeBuilder cb, Map<String, Integer> vars) {
            while (!is(T.END) && !is(T.RBRACE) && !is(T.EOF)) {
                stmt(cb, vars);
                skipSemi();
            }
        }

        private void expectBlockStart() {
            if (is(T.DO) || is(T.LBRACE))
                next();
            else
                throw new VmFault("expected 'do' or '{'");
        }

        private void expectBlockEnd() {
            if (is(T.END) || is(T.RBRACE))
                next();
            else
                throw new VmFault("expected 'end' or '}'");
        }

        private String expectIdent() {
            if (!is(T.IDENT))
                throw new VmFault("expected identifier");
            return next().text();
        }

        private int allocate(Map<String, Integer> vars, String name) {
            if (vars.containsKey(name))
                throw new VmFault("variable already declared: " + name);
            int addr = VAR_BASE + vars.size() * VAR_SIZE;
            vars.put(name, addr);
            return addr;
        }

        private void expr(CodeBuilder cb, Map<String, Integer> vars, int rd) {
            additive(cb, vars, rd, 0);
        }

        private void additive(CodeBuilder cb, Map<String, Integer> vars, int rd, int level) {
            if (level >= 2) {
                unary(cb, vars, rd);
                return;
            }
            additive(cb, vars, rd, level + 1);
            while (true) {
                Token t = peek();
                T type = t.type();
                boolean match = level == 0 && (type == T.PLUS || type == T.MINUS)
                        || level == 1 && (type == T.STAR || type == T.SLASH || type == T.PERCENT);
                if (!match)
                    break;
                next();
                int rt = other(rd);
                additive(cb, vars, rt, level + 1);
                Opcode op = switch (type) {
                    case PLUS -> Opcode.ADD;
                    case MINUS -> Opcode.SUB;
                    case STAR -> Opcode.MUL;
                    case SLASH -> Opcode.DIV;
                    case PERCENT -> Opcode.MOD;
                    default -> throw new VmFault("bad op");
                };
                cb.append(Instruction.of(op, rd, rd, rt));
            }
        }

        private void unary(CodeBuilder cb, Map<String, Integer> vars, int rd) {
            if (is(T.MINUS)) {
                next();
                int rt = other(rd);
                unary(cb, vars, rt);
                cb.append(Instruction.of(Opcode.NEG, rd, rt));
                return;
            }
            primary(cb, vars, rd);
        }

        /** The single other evaluation register (R0<->R1). Keeps expression code within two registers. */
        private static int other(int r) {
            return r == 0 ? 1 : 0;
        }

        private void primary(CodeBuilder cb, Map<String, Integer> vars, int rd) {
            Token t = next();
            switch (t.type()) {
                case NUM -> cb.append(Instruction.of(Opcode.LOADI, rd, t.num()));
                case IDENT -> {
                    Integer addr = vars.get(t.text());
                    if (addr == null)
                        throw new VmFault("undefined variable: " + t.text());
                    cb.append(Instruction.of(Opcode.LOADM, rd, addr));
                }
                case LPAREN -> {
                    expr(cb, vars, rd);
                    expect(T.RPAREN);
                }
                default -> throw new VmFault("expected expression, got " + t.text());
            }
        }

        // comparison -> R0 = 0/1
        private void comparison(CodeBuilder cb, Map<String, Integer> vars) {
            additive(cb, vars, R_RES, 0);
            Token t = peek();
            Opcode skip;
            switch (t.type()) {
                case EQ -> skip = Opcode.JNE;
                case NE -> skip = Opcode.JEQ;
                case LT -> skip = Opcode.JGE;
                case GT -> skip = Opcode.JLE;
                case LE -> skip = Opcode.JGT;
                case GE -> skip = Opcode.JLT;
                default -> throw new VmFault("expected comparison, got " + t.text());
            }
            next();
            int rt = other(R_RES);
            additive(cb, vars, rt, 0);
            cb.append(Instruction.of(Opcode.CMP, R_RES, rt));
            cb.append(Instruction.of(Opcode.LOADI, R_RES, 0));
            int skipIdx = cb.emitJump(skip);
            cb.append(Instruction.of(Opcode.LOADI, R_RES, 1));
            cb.setA(skipIdx, cb.size());
        }
    }
}
