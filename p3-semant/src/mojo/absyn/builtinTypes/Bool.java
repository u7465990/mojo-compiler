/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.absyn.builtinTypes;

import java.util.LinkedList;

import mojo.absyn.Node;
import mojo.absyn.exprs.EnumExpr;
import mojo.absyn.exprs.Expr;
import mojo.absyn.types.EnumType;
import mojo.absyn.values.EnumElt;
import mojo.absyn.values.Value;
import mojo.misc.TInt;

public abstract class Bool extends EnumType {
    private static LinkedList<Value.T> elts = new LinkedList<>();
    public static final EnumType.T T = EnumType.New(Node.ID("bool"), 2, elts);
    public static final Value.T FALSE = EnumElt.New(Node.ID("false"), 0, T);
    public static final Value.T TRUE  = EnumElt.New(Node.ID("true"),  1,  T);
    public static final Expr.T False = EnumExpr.New(null, T, TInt.Zero);
    public static final Expr.T True  = EnumExpr.New(null, T, TInt.One);
    { elts.add(FALSE); elts.add(TRUE); }
}
