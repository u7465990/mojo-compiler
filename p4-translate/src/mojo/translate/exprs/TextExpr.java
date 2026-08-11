/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.translate.exprs;

import Translate.Tree;
import static mojo.translate.Tree.NAME;
import mojo.translate.values.Procedure;

public abstract class TextExpr extends mojo.semant.exprs.TextExpr {
    static {
        Expr.Methods(T.class,
                     t -> Compile((T)t),
                     Expr::NotBoolean,
                     (t, buf) -> GenFPLiteral((T)t, buf));
    }

    private static Tree.Exp Compile(T p) {
        return NAME(Procedure.textLabel(p.value));
    }

    private static void GenFPLiteral(T p, StringBuilder buf) {
        buf.append("TEXT<");
        buf.append(p.value.length());
        buf.append(',');
        buf.append(p.value);
        buf.append('>');
    }
}
