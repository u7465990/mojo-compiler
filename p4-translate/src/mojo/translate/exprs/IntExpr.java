/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.translate.exprs;

import Translate.Tree;
import mojo.misc.Error;
import mojo.misc.TInt;
import mojo.misc.Target;
import static mojo.translate.Tree.CONST;

public abstract class IntExpr extends mojo.semant.exprs.IntExpr {
    static {
        Expr.Methods(T.class,
                     t -> Compile((T)t),
                     Expr::NotBoolean,
                     (t, buf) -> GenFPLiteral((T)t, buf));
    }

    private static Tree.Exp Compile(T p) {
        if (TInt.BitLength(p.value) >= Target.Int.size()) {
            Error.Msg(p.token, "value is not a constant");
            return CONST(0);
        }
        return CONST(p.value);
    }

    private static void GenFPLiteral(T p, StringBuilder buf) {
        buf.append("INT<");
        buf.append(p.value);
        buf.append('>');
    }
}
