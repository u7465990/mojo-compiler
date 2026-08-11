/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.translate.exprs;

import Translate.Tree;
import static mojo.translate.Tree.CONST;

public abstract class AddressExpr extends mojo.semant.exprs.AddressExpr {
    static {
        Expr.Methods(T.class,
                     t -> Compile((T)t),
                     Expr::NotBoolean,
                     (t,buf) -> GenFPLiteral((T)t, buf));
    }

    private static Tree.Exp Compile(T p) { return CONST(p.value); }

    private static void GenFPLiteral(T p, StringBuilder buf) {
        buf.append("ADDR<");
        buf.append(p.value);
        buf.append('>');
    }
}
