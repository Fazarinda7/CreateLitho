package dev.createlitho.content.computer.core;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Recursive-descent parser for the Lua subset understood by {@link Lua}. Produces {@link Lua.Stmt} trees. */
final class LuaParser {

    enum TT { NUM, STR, ID, KW, OP, EOF }
    static final class Token { TT type; String text; Token(TT t, String s){type=t;text=s;} }

    static List<Lua.Stmt> parse(String src) {
        return new Parser(new Lexer(src).tokenize()).parseChunk();
    }

    static final class Lexer {
        final String s;
        Lexer(String s) { this.s = s; }
        List<Token> tokenize() {
            List<Token> out = new ArrayList<>();
            int i = 0;
            while (i < s.length()) {
                char c = s.charAt(i);
                if (Character.isWhitespace(c)) { i++; continue; }
                if (c == '-' && i + 1 < s.length() && s.charAt(i + 1) == '-') {
                    while (i < s.length() && s.charAt(i) != '\n') i++; continue;
                }
                if (c == '"' || c == '\'') {
                    StringBuilder b = new StringBuilder();
                    i++;
                    while (i < s.length() && s.charAt(i) != c) {
                        if (s.charAt(i) == '\\' && i + 1 < s.length()) {
                            char n = s.charAt(++i);
                            b.append(n == 'n' ? '\n' : n);
                        } else b.append(s.charAt(i));
                        i++;
                    }
                    i++; out.add(new Token(TT.STR, b.toString())); continue;
                }
                if (Character.isDigit(c)) {
                    int start = i;
                    while (i < s.length() && (Character.isDigit(s.charAt(i)) || s.charAt(i) == '.')) i++;
                    out.add(new Token(TT.NUM, s.substring(start, i))); continue;
                }
                if (Character.isLetter(c) || c == '_') {
                    int start = i;
                    while (i < s.length() && (Character.isLetterOrDigit(s.charAt(i)) || s.charAt(i) == '_')) i++;
                    String w = s.substring(start, i);
                    if (Arrays.asList("local","if","then","else","elseif","end","while","do","for","return",
                            "break","function","true","false","nil","not","and","or").contains(w))
                        out.add(new Token(TT.KW, w));
                    else out.add(new Token(TT.ID, w));
                    continue;
                }
                String two = i + 1 < s.length() ? s.substring(i, i + 2) : "";
                if (two.equals("==")||two.equals("~=")||two.equals("<=")||two.equals(">=")||two.equals("..")) {
                    out.add(new Token(TT.OP, two)); i += 2; continue;
                }
                if ("+-*/%^<>=#".indexOf(c) >= 0 || c == '(' || c == ')' || c == '{' || c == '}' || c == ',' || c == ';' || c == '.') {
                    out.add(new Token(TT.OP, String.valueOf(c))); i++; continue;
                }
                i++;
            }
            out.add(new Token(TT.EOF, ""));
            return out;
        }
    }

    static final class Parser {
        final List<Token> t; int p;
        Parser(List<Token> t) { this.t = t; }
        Token peek() { return t.get(p); }
        Token next() { return t.get(p++); }
        boolean eatKW(String k) { if (peek().type==TT.KW && peek().text.equals(k)) { p++; return true; } return false; }
        boolean eatOP(String o) { if (peek().type==TT.OP && peek().text.equals(o)) { p++; return true; } return false; }
        String expectID() { if (peek().type==TT.ID) return next().text; throw new Lua.LuaError("expected identifier, got '"+peek().text+"'"); }
        void expectKW(String k) { if (!eatKW(k)) throw new Lua.LuaError("expected '"+k+"', got '"+peek().text+"'"); }
        void expectOP(String o) { if (!eatOP(o)) throw new Lua.LuaError("expected '"+o+"', got '"+peek().text+"'"); }

        List<Lua.Stmt> parseChunk() {
            List<Lua.Stmt> out = new ArrayList<>();
            while (peek().type != TT.EOF) { out.add(parseStmt()); eatOP(";"); }
            return out;
        }

        /** Statements until one of the block terminators (not consumed). */
        List<Lua.Stmt> blockUntil(String... kws) {
            List<Lua.Stmt> out = new ArrayList<>();
            while (peek().type != TT.EOF && !(peek().type == TT.KW && Arrays.asList(kws).contains(peek().text)))
                out.add(parseStmt());
            return out;
        }

        Lua.Stmt parseStmt() {
            Token tk = peek();
            if (tk.type == TT.KW && tk.text.equals("local")) {
                p++;
                if (eatKW("function")) return parseFuncRest(true);
                List<String> names = new ArrayList<>(); List<Lua.Expr> vals = new ArrayList<>();
                names.add(expectID());
                while (eatOP(",")) names.add(expectID());
                if (eatOP("=")) { vals.add(parseExpr()); while (eatOP(",")) vals.add(parseExpr()); }
                return new Lua.Stmt.Local(names, vals);
            }
            if (tk.type == TT.KW && tk.text.equals("function")) { p++; return parseFuncRest(false); }
            if (tk.type == TT.KW && tk.text.equals("if")) {
                p++;
                Lua.Expr cond = parseExpr(); expectKW("then");
                List<Lua.Stmt> thenB = blockUntil("end", "else", "elseif");
                if (eatKW("elseif")) {
                    List<Lua.Stmt> elseB = new ArrayList<>();
                    elseB.add(parseIfTail());
                    return new Lua.Stmt.If(cond, thenB, elseB);
                }
                List<Lua.Stmt> elseB = null;
                if (eatKW("else")) elseB = blockUntil("end");
                expectKW("end");
                return new Lua.Stmt.If(cond, thenB, elseB);
            }
            if (tk.type == TT.KW && tk.text.equals("while")) {
                p++; Lua.Expr cond = parseExpr(); expectKW("do");
                List<Lua.Stmt> body = blockUntil("end");
                expectKW("end");
                return new Lua.Stmt.While(cond, body);
            }
            if (tk.type == TT.KW && tk.text.equals("for")) {
                p++; String var = expectID(); expectOP("=");
                Lua.Expr from = parseExpr(); expectOP(","); Lua.Expr to = parseExpr(); Lua.Expr step = null;
                if (eatOP(",")) step = parseExpr();
                expectKW("do");
                List<Lua.Stmt> body = blockUntil("end");
                expectKW("end");
                return new Lua.Stmt.For(var, from, to, step, body);
            }
            if (tk.type == TT.KW && tk.text.equals("return")) {
                p++;
                Lua.Expr v = null;
                if (peek().type != TT.EOF && !(peek().type == TT.KW && Arrays.asList("end","else","elseif").contains(peek().text)))
                    v = parseExpr();
                return new Lua.Stmt.Return(v);
            }
            if (tk.type == TT.KW && tk.text.equals("break")) { p++; return new Lua.Stmt.Break(); }
            Lua.Expr e = parseExpr();
            if (e instanceof Lua.Expr.Var && eatOP("=")) return new Lua.Stmt.Assign(((Lua.Expr.Var) e).name, parseExpr());
            if (e instanceof Lua.Expr.Call) return new Lua.Stmt.Call(e);
            throw new Lua.LuaError("unexpected statement near '"+peek().text+"'");
        }

        /** Parses {@code name(params) body end} after the 'function' keyword. */
        Lua.Stmt parseFuncRest(boolean local) {
            String name = expectID();
            expectOP("(");
            List<String> params = new ArrayList<>();
            if (!(peek().type==TT.OP && peek().text.equals(")"))) {
                params.add(expectID());
                while (eatOP(",")) params.add(expectID());
            }
            expectOP(")");
            List<Lua.Stmt> body = blockUntil("end");
            expectKW("end");
            // In this subset 'function' and 'local function' both bind a name in the current scope,
            // so recursion works either way.
            return new Lua.Stmt.Func(name, params, body);
        }

        /** Parses an {@code elseif} continuation: cond then block [elseif...|else...|end]. */
        Lua.Stmt parseIfTail() {
            Lua.Expr cond = parseExpr(); expectKW("then");
            List<Lua.Stmt> thenB = blockUntil("end", "else", "elseif");
            if (eatKW("elseif")) {
                List<Lua.Stmt> elseB = new ArrayList<>();
                elseB.add(parseIfTail());
                return new Lua.Stmt.If(cond, thenB, elseB);
            }
            List<Lua.Stmt> elseB = null;
            if (eatKW("else")) elseB = blockUntil("end");
            expectKW("end");
            return new Lua.Stmt.If(cond, thenB, elseB);
        }

        Lua.Expr parseExpr() { return parseOr(); }
        Lua.Expr parseOr() { Lua.Expr l = parseAnd(); while (peek().type==TT.OP && peek().text.equals("or")) { next(); l = new Lua.Expr.Binary("or", l, parseAnd()); } return l; }
        Lua.Expr parseAnd() { Lua.Expr l = parseCmp(); while (peek().type==TT.OP && peek().text.equals("and")) { next(); l = new Lua.Expr.Binary("and", l, parseCmp()); } return l; }
        Lua.Expr parseCmp() {
            Lua.Expr l = parseCat();
            while (peek().type==TT.OP && Arrays.asList("==","~=","<",">","<=",">=").contains(peek().text)) {
                String op = next().text; l = new Lua.Expr.Binary(op, l, parseCat());
            }
            return l;
        }
        Lua.Expr parseCat() { Lua.Expr l = parseAdd(); while (peek().type==TT.OP && peek().text.equals("..")) { next(); l = new Lua.Expr.Binary("..", l, parseAdd()); } return l; }
        Lua.Expr parseAdd() {
            Lua.Expr l = parseMul();
            while (peek().type==TT.OP && (peek().text.equals("+")||peek().text.equals("-"))) { String op=next().text; l=new Lua.Expr.Binary(op,l,parseMul()); }
            return l;
        }
        Lua.Expr parseMul() {
            Lua.Expr l = parseUnary();
            while (peek().type==TT.OP && Arrays.asList("*","/","%","^").contains(peek().text)) { String op=next().text; l=new Lua.Expr.Binary(op,l,parseUnary()); }
            return l;
        }
        Lua.Expr parseUnary() {
            if (peek().type==TT.OP && (peek().text.equals("-")||peek().text.equals("#"))) { String op=next().text; return new Lua.Expr.Unary(op, parseUnary()); }
            if (peek().type==TT.KW && peek().text.equals("not")) { next(); return new Lua.Expr.Unary("not", parseUnary()); }
            return parsePrimary();
        }
        Lua.Expr parsePrimary() {
            Token tk = peek();
            if (tk.type==TT.NUM) { next(); try { return new Lua.Expr.Num(Long.parseLong(tk.text)); } catch (Exception ex) { return new Lua.Expr.Num((long) Double.parseDouble(tk.text)); } }
            if (tk.type==TT.STR) { next(); return new Lua.Expr.Str(tk.text); }
            if (tk.type==TT.KW && tk.text.equals("true")) { next(); return new Lua.Expr.Bool(true); }
            if (tk.type==TT.KW && tk.text.equals("false")) { next(); return new Lua.Expr.Bool(false); }
            if (tk.type==TT.KW && tk.text.equals("nil")) { next(); return new Lua.Expr.Nil(); }
            if (tk.type==TT.OP && tk.text.equals("(")) {
                next(); Lua.Expr e = parseExpr(); expectOP(")");
                return e;
            }
            if (tk.type==TT.ID) {
                next();
                StringBuilder name = new StringBuilder(tk.text);
                while (peek().type==TT.OP && peek().text.equals(".") && p+1 < t.size() && t.get(p+1).type==TT.ID) {
                    next(); name.append('.').append(next().text);
                }
                Lua.Expr e = new Lua.Expr.Var(name.toString());
                if (peek().type==TT.OP && peek().text.equals("(")) {
                    next();
                    List<Lua.Expr> args = new ArrayList<>();
                    if (!(peek().type==TT.OP && peek().text.equals(")"))) { args.add(parseExpr()); while (eatOP(",")) args.add(parseExpr()); }
                    expectOP(")");
                    return new Lua.Expr.Call(e, args);
                }
                return e;
            }
            throw new Lua.LuaError("unexpected token '"+tk.text+"'");
        }
    }
}
