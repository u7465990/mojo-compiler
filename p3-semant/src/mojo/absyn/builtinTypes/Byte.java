/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.absyn.builtinTypes;

import mojo.absyn.Node;
import mojo.absyn.exprs.IntExpr;
import mojo.absyn.types.SubrangeType;
import mojo.misc.TInt;

public abstract class Byte extends SubrangeType {
    public static final SubrangeType.T T
        = SubrangeType.New(Node.ID(".."),
                           IntExpr.New(Node.ID("min"), TInt.Min8),
                           IntExpr.New(Node.ID("max"), TInt.Max8));
}
