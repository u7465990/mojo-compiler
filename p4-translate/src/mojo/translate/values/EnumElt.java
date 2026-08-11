/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.translate.values;

import mojo.translate.Tree;
import static mojo.translate.Tree.CONST;
import mojo.translate.exprs.Expr;
import mojo.translate.types.Type;
import mojo.translate.types.TypeFP;

public abstract class EnumElt extends mojo.semant.values.EnumElt {
    static {
        Value.Methods(T.class,
                      (t,e) -> Load((T)t,e),
                      (t) -> Value.Never((T)t),
                      (t) -> Value.NoInit((T)t),
                      (t) -> Value.NoInit((T)t),
                      null,
                      null,
                      Value::Self,
                      (t,x) -> AddFPTag((T)t,x),
                      t -> FPType((T)t));
    }

    private static Tree.Exp Load(T t, Expr.T e) {
        assert e != null;
        return CONST(t.value);
    }

    private static int AddFPTag(T t, TypeFP.FPInfo x) {
        Value.FPStart(t, x, "ENUM-ELT ", 0, false);
        return 0;
    }

    private static Type.Stripped.T FPType(T t) {
        assert t != null;
        return null;
    }
}
