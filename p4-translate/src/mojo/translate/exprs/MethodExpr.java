/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.translate.exprs;

import Translate.Temp;
import Translate.Tree;
import static mojo.translate.Tree.CONST;
import static mojo.translate.Tree.MEM;
import static mojo.translate.Tree.NAME;
import mojo.translate.types.ObjectType;
import mojo.translate.types.Type;
import mojo.translate.values.Method;

public abstract class MethodExpr extends mojo.semant.exprs.MethodExpr {
    static {
        Expr.Methods(T.class,
                     t -> Compile((T)t),
                     Expr::NotBoolean,
                     (t, buf) -> GenFPLiteral((T)t, buf));
    }

    private static Tree.Exp Compile(T p) {
        Type.Compile(p.object);
        var m = Method.Split(p.method);
        var x = ObjectType.MethodOffset(m.parent());
        return MEM(NAME(Temp.getLabel(Type.Name(m.parent()))),
                   CONST((long)x + m.offset()));
    }

    private static void GenFPLiteral(T p, StringBuilder buf) {
        buf.append("METHOD<");
        buf.append(p.name);
        buf.append('>');
    }
}
