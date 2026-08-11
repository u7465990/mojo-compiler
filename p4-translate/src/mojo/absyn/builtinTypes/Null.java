/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.absyn.builtinTypes;

import mojo.absyn.Node;
import mojo.absyn.exprs.AddressExpr;
import mojo.absyn.exprs.Expr;
import mojo.absyn.types.RefType;
import mojo.misc.TInt;

public abstract class Null extends RefType {
    public static final RefType.T T = New("Null", null);
    public static final Expr.T Nil = AddressExpr.New(Node.ID("null"), TInt.Zero);
}
