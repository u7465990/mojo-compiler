/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.translate.builtinOps;

import mojo.translate.Tree;
import mojo.translate.exprs.CallExpr;

public abstract class ByteSize extends mojo.semant.builtinOps.ByteSize {
    private static Tree.Exp Compile(CallExpr.T ce) {
        return BitSize.DoCompile(ce, 8);
    }

    static {
        CallExpr.Methods(T, ByteSize::Compile, CallExpr::NotBoolean);
    }
}
