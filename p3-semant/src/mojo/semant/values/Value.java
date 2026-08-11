/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.semant.values;

import java.util.HashMap;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.ToIntBiFunction;
import java.util.function.UnaryOperator;
import mojo.misc.Scope;
import mojo.misc.Error;
import mojo.semant.builtinTypes.ErrType;
import mojo.semant.exprs.Expr;
import mojo.semant.types.Type;
import mojo.semant.types.TypeFP;

public abstract class Value extends mojo.absyn.values.Value {
    private record
        Methods(Consumer<T> typeCheck,
                Function<T,Type.T> typeOf,
                Function<T,Expr.T> toExpr,
                Function<T,Type.Stripped.T> toType,
                Function<T,T> base,
                ToIntBiFunction<T,TypeFP.FPInfo> add_fp_tag,
                Function<T,Type.Stripped.T> fp_type,
                BiConsumer<T,java.io.PrintStream> print){}
    
    protected static void Methods(
        Class<? extends T> c,
        Consumer<T> typeCheck,
        Function<T,Type.T> typeOf,
        Function<T,Expr.T> toExpr,
        Function<T,Type.Stripped.T> toType,
        UnaryOperator<T> base,
        ToIntBiFunction<T,TypeFP.FPInfo> add_fp_tag,
        Function<T,Type.Stripped.T> fp_type,
        BiConsumer<T,java.io.PrintStream> print)
    {
        assert methods.get(c) == null;
        var m = new Methods(typeCheck, typeOf, toExpr, toType, base, add_fp_tag, fp_type, print);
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

    // default methods
    protected static Expr.T NoExpr(T t) { return null; }
    protected static Type.Stripped.T NoType(T t) { return null; }
    protected static boolean Never(T t) { return false; }
    protected static boolean Always(T t) { return true; }
    protected static Type.Stripped.T TypeVoid(T t) { return null; }
    protected static T Self(T t) { return t; }

    public static void TypeCheck(T t) {
        if (t == null) return;
        if (t.checked) return;
        if (t.checkDepth < 0) {
            // this node is not currently being checked
            t.checkDepth = Type.recursionDepth;
            methods(t).typeCheck.accept(t);
            t.checkDepth = 0;
            t.checked = true;
        } else if (t.checkDepth == Type.recursionDepth)
            IllegalRecursion(t);
    }

    public static void IllegalRecursion(T t) {
        if (t.error) return;
        Error.ID(t.token, "illegal recursive declaration");
        t.error = true;
    }

    public static Type.T TypeOf(T t) {
        if (t == null) return ErrType.T;
        if (t.inTypeOf) {
            IllegalRecursion(t);
            return ErrType.T;
        }
        try {
            t.inTypeOf = true;
            return methods(t).typeOf.apply(t);
        } finally {
            t.inTypeOf = false;
        }
    }

    public static Expr.T ToExpr(T t) {
        if (t == null) return null;
        if (t.inToExpr) {
            IllegalRecursion(t);
            return null;
        }
        try {
            t.inToExpr = true;
            return methods(t).toExpr.apply(t);
        } finally {
            t.inToExpr = false;
        }
    }

    public static Type.Stripped.T ToType(T t) {
        if (t == null) return null;
        if (t.inToType) {
            IllegalRecursion(t);
            return null;
        }
        try {
            t.inToType = true;
            return methods(t).toType.apply(t);
        } finally {
            t.inToType = false;
        }
    }

    public static T Base(T t) {
        if (t == null) return null;
        return methods(t).base.apply(t);
    }

    public static String GlobalName(T t, boolean dots, boolean withModule) {
        return Scope.NameToPrefix(t, !dots, dots, withModule);
    }

    public static int AddFPTag(T t, TypeFP.FPInfo x) {
        if (t == null) return 0;
        try {
            x.buf.append('<');
            return methods(t).add_fp_tag.applyAsInt(t, x);
        } finally {
            x.buf.append('>');
        }
    }

    protected static void FPStart(T t, TypeFP.FPInfo x, String tag, boolean global) {
        x.buf.append(tag);
        if (global)
            x.buf.append(Scope.NameToPrefix(t, true, true, true));
        else
            x.buf.append(t.name);
        if (t.external) {
            x.buf.append('$');
            x.buf.append(t.extName);
        }
    }

    public static int AddFPEdges(T t, TypeFP.FPInfo x, int n) {
        if (t == null) return n;
        var u = methods(t).base.apply(t);
        var type = methods(u).fp_type.apply(u);
        if (type != null) {
            x.nodes[n] = type;
            n += 1;
        }
        return n;
    }

    public static void Print(T t, java.io.PrintStream ps) {
        if (t == null) return;
        methods(t).print.accept(t, ps);
    }
}
