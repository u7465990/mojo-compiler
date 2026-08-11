/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.absyn.exprs;

import java.util.Arrays;
import java.util.HashMap;
import mojo.absyn.Node;
import mojo.absyn.types.Type;
import mojo.misc.TInt;
import org.antlr.v4.runtime.Token;

public abstract class Expr extends Node {
    public abstract static class T extends Node.T {
        public final int precedence;
        public boolean checked;
        protected T(Token t, int precedence) {
            super(t);
            this.precedence = precedence;
        }
        public Type.Stripped.T type;
    }

    // see https://en.cppreference.com/w/c/language/operator_precedence
    public enum Op {
        PAREN(1, "()"),
        BRACK(1, "[]"),
        DOT(1, "."),
        DEREF(1, "^"),

        POS(2, "+"),
        NEG(2, "-"),
        NOT(2, "!"),
        BITNOT(2, "~"),
        ADDRESS(2, "&"),

        MUL(3, "*"),
        DIV(3, "/"),
        MOD(3, "%"),

        ADD(4, "+"),
        SUB(4, "-"),

        SLL(5, "<<"),
        SRA(5, ">>"),
        SRL(5, ">>>"),

        LT(6, "<"),
        GT(6, ">"),
        LE(6, "<="),
        GE(6, ">="),

        EQ(7, "=="),
        NE(7, "!="),
        IN(7, "in"),

        BITAND(8, "&"),

        BITXOR(9, "xor"),

        BITOR(10, "|"),

        AND(11, "&&"),

        OR(12, "||"),

        COND(13, "?:"),

        ASSIGN(14, "="),

        COMMA(15, ",");

        public final int precedence;
        public final String operator;
        private Op(int precedence, String op) {
            this.precedence = precedence;
            this.operator = op;
        }

        public boolean in (Op ... ops) {
            return Arrays.asList(ops).contains(this);
        }

        public int signA() {
            return switch(this) {
            case GT, GE, NE -> 1;
            case LT, LE -> -1;
            case EQ -> 0;
            default -> { assert false; yield 0; }
            };
        }
        public int signB() {
            return switch(this) {
            case EQ, GE, LE -> 0;
            case GT -> 1;
            case NE, LT -> -1;
            default -> { assert false; yield 0; }
            };
        }
    }

    public record Bounds(TInt.T min, TInt.T max){
        public Bounds(int min, int max) { this(TInt.FromInt(min), TInt.FromInt(max)); }
        public Bounds(int min, TInt.T max) { this(TInt.FromInt(min), max); }
        public static Bounds EMPTY = new Bounds(TInt.Zero, TInt.MOne);
    }

    @FunctionalInterface
    public interface Print { void accept(T t, int i, java.io.PrintStream ps); }

    private static record Methods(Print print){}
    protected static void Methods(Class<? extends T> c, Print print) {
        assert methods.get(c) == null;
        var m = new Methods(print);
        methods.put(c, m);
    }

    private static final HashMap<Class<? extends T>, Methods> methods = new HashMap<>();
    private static Methods methods(T t) {
        var c = t.getClass();
        var m = methods.get(c);
        if (m == null) {
            String prefix = "mojo.absyn";
            String className = c.getDeclaringClass().getCanonicalName();
            assert className.startsWith(prefix);
            className = "mojo.absyn" + className.substring(prefix.length());
            try {
                Class.forName(className);
            } catch (ClassNotFoundException e) {
                assert false : e.getMessage();
            }
            m = methods.get(c);
            assert m != null : className;
        }
        return m;
    }   

    protected static void NotPrintable(T t, int i, java.io.PrintStream ps) {
        assert t != null && i >= 0 && ps != null;
        assert false;
    }

    public static void Print(T t, int i, java.io.PrintStream ps) {
        methods(t).print.accept(t, i, ps);
    }
}
