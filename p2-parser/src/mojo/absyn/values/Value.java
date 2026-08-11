/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.absyn.values;

import java.util.HashMap;
import mojo.absyn.Node;
import mojo.misc.Error;
import mojo.misc.Scope;
import org.antlr.v4.runtime.Token;

public abstract class Value extends Node {
    public static abstract sealed class T
        extends Node.T permits Const.T, EnumElt.T, Field.T, Formal.T, Method.T, Procedure.T,
                Tipe.T, Module.T, Variable.T {
        public final String name;
        protected T(Token t, String name) {
            super(t);
            this.name = name;
        }
        public String extName;
        public Scope.T scope;
        public int checkDepth = -1;
        public boolean
            checked = false,
            readonly = false,
            external = false,
            up_level = false,
            error = false,
            used = false,
            declared = false,
            inited = false,
            compiled = false,
            imported = false,
            exported = false,
            exportable = false,
            inTypeOf = false,
            inToExpr = false,
            inToType = false;
    }
    public static boolean IsExternal(T t) { return t.external; }
    public static boolean IsImported(T t) { return t.imported; }
    public static boolean IsWritable(T t) { return !t.readonly; }
    public static boolean IsExported(T t) { return t.exported; }

    public static T Base(T t) {
        return t;               // t instanceof External.T v -> v.obj
    }

    public static void IllegalRecursion(T t) {
        if (t.error) return;
        Error.ID(t.token, "illegal recursive declaration");
        t.error = true;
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
