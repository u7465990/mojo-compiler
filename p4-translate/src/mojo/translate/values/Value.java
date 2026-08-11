/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.translate.values;

import java.util.HashMap;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.ToIntBiFunction;
import java.util.function.UnaryOperator;
import mojo.misc.Scope;
import mojo.translate.Tree;
import mojo.translate.exprs.Expr;
import mojo.translate.types.Type;
import mojo.translate.types.TypeFP;

public abstract class Value extends mojo.semant.values.Value {
    private record
        Methods(BiFunction<T,Expr.T,Tree.Exp> load,
                Predicate<T> declare,
                Function<T,Tree.Stm> lang_init,
                Function<T,Tree.Stm> user_init,
                Consumer<T> emit_decl,
                Consumer<T> emit_body,
                Function<T,T> base,
                ToIntBiFunction<T,TypeFP.FPInfo> add_fp_tag,
                Function<T,Type.Stripped.T> fp_type){}
    
    protected static void Methods(
        Class<? extends T> c,
        BiFunction<T,Expr.T,Tree.Exp> load,
        Predicate<T> declare,
        Function<T,Tree.Stm> lang_init,
        Function<T,Tree.Stm> user_init,
        Consumer<T> emit_decl,
        Consumer<T> emit_body,
        UnaryOperator<T> base,
        ToIntBiFunction<T,TypeFP.FPInfo> add_fp_tag,
        Function<T,Type.Stripped.T> fp_type)
    {
        assert methods.get(c) == null;
        var m = new Methods(load, declare, lang_init, user_init, emit_decl,
                            emit_body, base, add_fp_tag, fp_type);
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

    // default methods
    protected static T Self(T t) { return t; }
    protected static Tree.Exp NoLoader(T t, Expr.T e) { assert false; return null; }
    protected static boolean Never(T t) { return false; }
    protected static Tree.Stm NoInit(T t) { return null; }

    public static Tree.Exp Load(T t, Expr.T e) {
        if (t == null) return null;
        assert t.checked;
        t.used = true;
        return methods(t).load.apply(t, e);
    }

    public static void Declare(T t) {
        if (t == null) return;
        if (t.declared) return;
        if (!t.used && t.imported) return;
        t.declared = true;
        methods(t).declare.test(t);
    }

    public static Tree.Stm LangInit(T t) {
        if (t == null) return null;
        if (t.compiled) return null;
        assert t.checked;
        t.compiled = true;
        return methods(t).lang_init.apply(t);
    }
    public static Tree.Stm UserInit(T t) {
        if (t == null) return null;
        return methods(t).user_init.apply(t);
    }

    public static void EmitDecl(T t) {
        if (t == null) return;
        methods(t).emit_decl.accept(t);
    }

    public static void EmitBody(T t) {
        if (t == null) return;
        methods(t).emit_body.accept(t);
    }

    public static T Base(T t) {
        if (t == null) return null;
        return methods(t).base.apply(t);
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

    protected static void FPStart(T t, TypeFP.FPInfo x, String tag,
                                  int offset, boolean global) {
        x.buf.append(tag);
        if (global)
            x.buf.append(Scope.NameToPrefix(t, true, true, true));
        else
            x.buf.append(t.name);
        if (offset != 0) {
            x.buf.append('@');
            x.buf.append(offset);
        }
        if (t.external) {
            x.buf.append('$');
            x.buf.append(t.extName);
        }
    }

    public static int AddFPEdges(T t, TypeFP.FPInfo x, int n) {
        if (t == null) return n;
        var u = methods(t).base.apply(t);
        var type = methods(u).fp_type.apply(u);
        if (type != null)
            x.nodes[n++] = type;
        return n;
    }
}
