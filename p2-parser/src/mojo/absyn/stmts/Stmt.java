/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.absyn.stmts;

import java.util.HashMap;
import mojo.absyn.Node;
import org.antlr.v4.runtime.Token;

public abstract class Stmt {
    public abstract static sealed class T
        extends Node.T permits AssignStmt.T, CallStmt.T, BreakStmt.T,
                ForStmt.T, IfStmt.T, LoopStmt.T, ReturnStmt.T, BlockStmt.T {
        protected T(Token t) {
            super(t);
        }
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

    public static void Print(T t, int i, java.io.PrintStream ps) {
        methods(t).print.accept(t, i, ps);
    }
}
