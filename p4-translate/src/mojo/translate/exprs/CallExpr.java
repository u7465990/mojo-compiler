/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.translate.exprs;

import Translate.Temp.Label;
import Translate.Tree;
import java.util.HashMap;
import java.util.function.BiFunction;
import java.util.function.Function;
import static mojo.translate.Tree.BEQ;
import static mojo.translate.Tree.CONST;
import mojo.translate.types.Type;
import mojo.translate.types.UserProc;

public abstract class CallExpr extends mojo.semant.exprs.CallExpr {
    static {
        Expr.Methods(T.class,
                     t -> Compile((T)t),
                     (t,p) -> CompileBranch((T)t,p.tt(),p.ff()),
                     Expr::NoFPLiteral);
    }

    public static record Pair(Label tt, Label ff){}
    public static record Methods(Function<T,Tree.Exp> compiler,
                                 BiFunction<T,Pair,Tree.Stm> compileBranch){}

    public static void Methods(
        Type.T t,
        Function<T,Tree.Exp> compiler,
        BiFunction<T,Pair,Tree.Stm> compileBranch)
    {
        assert methods.get(t) == null;
        var m = new Methods(compiler, compileBranch);
        methods.put(t, m);
    }

    private static final HashMap<Type.T,Methods> methods = new HashMap<>();
    private static Methods methods(T p) {
        var m = methods.get(p.procType);
        if (m != null) return m;
        return UserProc.Translate;
    }

    // default methods
    public static Tree.Stm NotBoolean(T t, Pair p) {
        assert false; return null;
    }
    public static Tree.Stm NoBranch(T t, Pair p) {
        return BEQ(Compile(t), CONST(0), p.ff, p.tt);
    }

    private static Tree.Exp Compile(T p) {
        return methods(p).compiler.apply(p);
    }

    private static Tree.Stm CompileBranch(T p, Label tt, Label ff) {
        return methods(p).compileBranch.apply(p, new Pair(tt,ff));
    }
}
