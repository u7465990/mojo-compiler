/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.translate.values;

import mojo.translate.Tree;
import mojo.translate.exprs.Expr;
import mojo.translate.types.Type;
import mojo.translate.types.TypeFP;

public abstract class Method extends mojo.semant.values.Method {
    static {
        Value.Methods(T.class,
                      (t,e) -> Value.NoLoader((T)t,e),
                      (t) -> Value.Never((T)t),
                      (t) -> Compile((T)t),
                      (t) -> Value.NoInit((T)t),
                      null,
                      null,
                      Value::Self,
                      (t,x) -> AddFPTag((T)t,x),
                      t -> FPType((T)t));
    }

    private static Tree.Stm Compile(T t) {
        Type.Compile(t.sig);
        return null;
    }

    private static int AddFPTag(T t, TypeFP.FPInfo x) {
        var tag = t.override ? "OVERRIDE " : "METHOD ";
        Value.FPStart(t, x, tag, 0, false);
        if (t.value != null) {
            x.buf.append(" := ");
            Expr.GenFPLiteral(t.expr, x.buf);
        }
        return t.override ? 0 : 1;
    }

    private static Type.Stripped.T FPType(T t) {
        return t.override ? null : Type.Strip(t.sig);
    }
}
