/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.semant.stmts;

import java.util.HashMap;
import java.util.function.BiFunction;
import mojo.semant.types.Type;

public abstract class Stmt extends mojo.absyn.stmts.Stmt {
    private record Methods(BiFunction<T,CheckContext,Type.T> check){}

    protected static void Methods(
        Class<? extends T> c,
        BiFunction<T,CheckContext,Type.T> check)
    {
        assert methods.get(c) == null;
        var m = new Methods(check);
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
            className = "mojo.semant" + className.substring(prefix.length());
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

    public static record CheckContext(boolean returnOK, Type.T returnType, T loop){}
    public static Type.T TypeCheck(T t, CheckContext c) {
        if (t == null) return null;
        return methods(t).check.apply(t, c);
    }
}
