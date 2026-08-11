/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.translate.values;

import Translate.Tree;
import mojo.translate.exprs.Expr;
import mojo.translate.types.Type;
import mojo.translate.types.TypeFP;

public abstract class Const extends mojo.semant.values.Const {
    static {
        Value.Methods(T.class,
                      (t,e) -> Load((T)t,e),
                      (t) -> Declarer((T)t),
                      (t) -> Value.NoInit((T)t),
                      (t) -> Value.NoInit((T)t),
                      null,
                      null,
                      Value::Self,
                      (t,x) -> AddFPTag((T)t,x),
                      t -> Type.Strip(TypeOf((T)t)));
    }

    private static Tree.Exp Load(T t, Expr.T e) {
        assert e != null;
        return Expr.Compile(t.value);
    }

    private static boolean Declarer(T t) {
        if (t.exported) Type.Compile(Value.TypeOf(t));
        return true;
    }

    private static int AddFPTag(T t, TypeFP.FPInfo x) {
        Value.FPStart(t, x, "CONST ", 0, true);
        x.buf.append(" = ");
        Expr.GenFPLiteral(t.value, x.buf);
        return 1;
    }
}
