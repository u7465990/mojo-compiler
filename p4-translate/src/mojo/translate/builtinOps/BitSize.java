/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.translate.builtinOps;

import Translate.Temp;
import mojo.misc.Target;
import mojo.translate.Tree;
import static mojo.translate.Tree.ADD;
import static mojo.translate.Tree.CONST;
import static mojo.translate.Tree.DIV;
import static mojo.translate.Tree.ESEQ;
import static mojo.translate.Tree.Force;
import static mojo.translate.Tree.MEM;
import static mojo.translate.Tree.MOVE;
import static mojo.translate.Tree.MUL;
import static mojo.translate.Tree.SEQ;
import static mojo.translate.Tree.TEMP;
import mojo.translate.exprs.CallExpr;
import mojo.translate.exprs.Expr;
import mojo.translate.exprs.TypeExpr;
import mojo.translate.types.ArrayType;
import mojo.translate.types.Type;

public abstract class BitSize extends mojo.semant.builtinOps.BitSize {
    private static Tree.Exp Compile(CallExpr.T ce) {
        return DoCompile(ce, 1);
    }

    protected static Tree.Exp DoCompile(CallExpr.T ce, int unit) {
        var e = ce.args[0];

        // Type expression argument: result is a compile-time constant.
        var t = TypeExpr.Split(e);
        if (t != null) {
            Type.Compile(t);
            assert t.bytes > 0 && t.bits > 0;
            return CONST((t.bits + unit - 1) / unit);
        }

        t = Type.Check(Expr.TypeOf(e));
        assert t != null;

        // Fixed-size type: result is a compile-time constant.
        if (ArrayType.OpenDepth(t) == 0)
            return CONST((t.bits + unit - 1) / unit);

        // Open array: multiply all dimension lengths from the dope vector,
        // then scale by the element size in the requested unit.
        var forced = Force((Tree.Exp.MEM) Expr.Compile(e));
        var stm    = forced.stm();
        var base   = forced.exp();

        var acc = new Temp();
        var depth = ArrayType.OpenDepth(t);
        for (int i = 0; i < depth; i++) {
            var dim = MEM(base.exp(), ADD(base.offset(), CONST((long)(i + 1) * Target.Word.bytes())));
            var next = (i == 0) ? dim : MUL(TEMP(acc), dim);
            stm = SEQ(stm, MOVE(TEMP(acc), next));
        }

        var sz = ArrayType.EltPack(t);
        var scaled = (sz % unit == 0)
            ? MUL(TEMP(acc), CONST(sz / unit))
            : DIV(ADD(MUL(TEMP(acc), CONST(sz)), CONST((long) unit - 1)), CONST(unit));
        stm = SEQ(stm, MOVE(TEMP(acc), scaled));

        return ESEQ(stm, TEMP(acc));
    }

    static {
        CallExpr.Methods(T, BitSize::Compile, CallExpr::NotBoolean);
    }
}
