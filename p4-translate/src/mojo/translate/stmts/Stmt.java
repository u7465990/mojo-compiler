/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.translate.stmts;

import Translate.Temp.Label;
import Translate.Tree;
import java.util.HashMap;
import java.util.function.BiFunction;
import mojo.translate.values.Procedure;

public abstract class Stmt extends mojo.semant.stmts.Stmt {
    @FunctionalInterface
    protected interface Compile { Tree.Stm apply(T t, CompileContext c); }

    private record Methods(Compile compile){}

    protected static void Methods(
        Class<? extends T> c,
        Compile compile)
    {
        assert methods.get(c) == null;
        var m = new Methods(compile);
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
            className = "mojo.translate" + className.substring(prefix.length());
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

    public record CompileContext(Procedure.T proc, Label loopExit, Label returnLabel){
        public CompileContext() { this(null, null, null); }
        public CompileContext withProc(Procedure.T proc) {
            return new CompileContext(proc, loopExit, returnLabel);
        }
        public CompileContext withExit(Label loopExit) {
            return new CompileContext(proc, loopExit, returnLabel);
        }
        public CompileContext withReturn(Label returnLabel) {
            return new CompileContext(proc, loopExit, returnLabel);
        }
    }

    public static Tree.Stm Compile(T t, CompileContext c) {
        if (t == null) return null;
        return methods(t).compile.apply(t, c);
    }
}
