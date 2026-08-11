/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.translate.exprs;

import Translate.Temp.Label;
import Translate.Tree;
import java.util.HashMap;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Function;
import static mojo.translate.Tree.ADD;
import static mojo.translate.Tree.BEQ;
import static mojo.translate.Tree.BNE;
import static mojo.translate.Tree.CONST;

public abstract class Expr extends mojo.semant.exprs.Expr {
    public record Pair(Label tt, Label ff){}
    private record
        Methods(Function<T,Tree.Exp> compiler,
                BiFunction<T,Pair,Tree.Stm> compileBR,
                BiConsumer<T,StringBuilder> genFPLiteral){}

    protected static void Methods(
        Class<? extends T> c,
        Function<T,Tree.Exp> compile,
        BiFunction<T,Pair,Tree.Stm> compilerBranch,
        BiConsumer<T,StringBuilder> genFPLiteral)
    {
        assert methods.get(c) == null;
        var m = new Methods(compile, compilerBranch, genFPLiteral);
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
    protected static Tree.Stm NotBoolean(T t, Pair p) {
        assert false; return null;
    }
    protected static void NoFPLiteral(T t, StringBuilder buf) {
        assert t != null && buf != null; assert false;
    }
    protected static Tree.Stm NoBranch(T t, Pair p) {
        return BNE(Compile(t), CONST(0), p.tt, p.ff);
    }

    public static Tree.Exp Compile(T t) {
        if (t == null) return null;
        assert t.checked;
        return methods(t).compiler.apply(t);
    }

    public static Tree.Exp CompileAddress(T p) {
        Tree.Exp.MEM mem = (Tree.Exp.MEM)Compile(p);
        assert mem != null;
        return ADD(mem.exp(), mem.offset());
    }

    public static Tree.Stm CompileBranch(T t, Label tt, Label ff) {
        if (t == null) return null;
        assert t.checked;
        return methods(t).compileBR.apply(t, new Pair(tt, ff));
    }

    /**
     * Add the string denoting the literal value of 't' to 'buf'.
     */
    public static void GenFPLiteral(T t, StringBuilder buf) {
        var u = ConstValue(t);
        assert u != null;
        assert u.checked;
        methods(u).genFPLiteral.accept(u, buf);
    }
}
