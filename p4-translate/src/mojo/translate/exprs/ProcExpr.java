/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.translate.exprs;

import mojo.misc.Scope;
import Translate.Tree;
import mojo.translate.values.Value;

public abstract class ProcExpr extends mojo.semant.exprs.ProcExpr {
    static {
        Expr.Methods(T.class,
                     t -> Compile((T)t),
                     Expr::NotBoolean,
                     (t, buf) -> GenFPLiteral((T)t, buf));
    }

    private static Tree.Exp Compile(T p) {
        return Value.Load(p.proc, p);
    }

    private static void GenFPLiteral(T p, StringBuilder buf) {
        buf.append(Scope.NameToPrefix(p.proc, true, true, true));
    }
}
