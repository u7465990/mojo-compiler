/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.translate.exprs;

import Translate.Temp;
import Translate.Temp.Label;
import Translate.Tree;
import mojo.misc.TInt;
import mojo.misc.Target;
import static mojo.translate.Tree.ADD;
import static mojo.translate.Tree.BGE;
import static mojo.translate.Tree.BLT;
import static mojo.translate.Tree.CONST;
import static mojo.translate.Tree.ESEQ;
import static mojo.translate.Tree.Force;
import static mojo.translate.Tree.LABEL;
import static mojo.translate.Tree.MEM;
import static mojo.translate.Tree.MOVE;
import static mojo.translate.Tree.MUL;
import static mojo.translate.Tree.SEQ;
import static mojo.translate.Tree.TEMP;
import static mojo.translate.Tree.BEQ;
import mojo.translate.types.ArrayType;
import mojo.translate.types.Type;
import mojo.translate.values.Procedure;

public abstract class SubscriptExpr extends mojo.semant.exprs.SubscriptExpr {
    static {
        Expr.Methods(T.class,
                     t -> Compile((T)t),
                     Expr::NoBranch,
                     Expr::NoFPLiteral);
    }

    private static Tree.Exp Compile(T p) {
        var ta = Type.Base(Expr.TypeOf(p.expr));
        var b = ArrayType.Split(ta);
        var elt_pack = ArrayType.EltPack(ta);
        assert b != null;
        assert elt_pack % Target.Byte == 0;

        Tree.Exp.MEM a = (Tree.Exp.MEM)Expr.Compile(p.expr);
        var depth = ArrayType.OpenDepth(ta);
        return switch (depth) {
        case 0 -> {
            assert false;       // no fixed arrays
            yield null;
        }
        case 1 -> {
            // a is a single dimension open array
            // TODO:
            //   - Make sure to include bounds check
            int eltBytes = elt_pack / Target.Byte;


            Temp desc = new Temp();
            Tree.Stm stm = MOVE(TEMP(desc), a.exp());

            Temp idx = new Temp();
            stm = SEQ(stm, MOVE(TEMP(idx), Expr.Compile(p.index)));

            Label okLow = new Label(), okHigh = new Label();
            Label badSub = Procedure.badSub();
            stm = SEQ(stm, BLT(TEMP(idx), CONST(0), badSub, okLow));
            stm = SEQ(stm, LABEL(okLow));
            stm = SEQ(stm, BGE(TEMP(idx),
                            MEM(TEMP(desc), CONST(Target.Addr.bytes()), Target.Int.bytes(), false, false),
                            badSub, okHigh));
            stm = SEQ(stm, LABEL(okHigh));

            Tree.Exp addr = ADD(MEM(TEMP(desc), CONST(0), Target.Addr.bytes(), false, false),
                        MUL(TEMP(idx), CONST(eltBytes)));

            yield MEM(ESEQ(stm, addr), CONST(0), eltBytes,
                    Type.IsSigned(b.element()), Type.IsStructured(b.element()));

        }
        default -> {
            // a is a multi dimension open array
            // TODO (extra credit)
            //   - Make sure to include bounds check
            //   - Allocate and initialize a new local variable
            //     for the array descriptor of the subarray
            Temp base = new Temp();
            Tree.Stm stm = MOVE(TEMP(base), MEM(a, CONST(0), Target.Addr.bytes(), false, true));



            Temp[] dims = new Temp[depth];
            for (int d = 0; d < depth; d++) {
                dims[d] = new Temp();
                int off = Target.Addr.bytes() + d * Target.Int.bytes();
                stm = SEQ(stm, MOVE(TEMP(dims[d]), MEM(a, CONST(off), Target.Int.bytes(), false, true)));
            }

            Temp idx = new Temp();
            stm = SEQ(stm, MOVE(TEMP(idx), Expr.Compile(p.index)));

            Label okLow = new Label(), okHigh = new Label();
            Label badSub = Procedure.badSub();
            stm = SEQ(stm, BLT(TEMP(idx), CONST(0), badSub, okLow));
            stm = SEQ(stm, LABEL(okLow));
            stm = SEQ(stm, BGE(TEMP(idx), TEMP(dims[0]), badSub, okHigh));
            stm = SEQ(stm, LABEL(okHigh));

            int eltBytes = elt_pack / Target.Byte;
            Tree.Exp sliceSize = CONST(eltBytes);
            for (int d = 1; d < depth; d++) {
                sliceSize = MUL(sliceSize, TEMP(dims[d]));
            }

            Tree.Exp newBase = ADD(TEMP(base), MUL(TEMP(idx), sliceSize));

            int newDescSize = Target.Addr.bytes() + (depth-1) * Target.Int.bytes();
            Tree.Exp.MEM newDesc = Procedure.allocTemp(newDescSize);

            Tree.Stm initStm = MOVE(MEM(newDesc, CONST(0), Target.Addr.bytes(), false, true), newBase);
            for (int d = 1; d < depth; d++) {
                int off = Target.Addr.bytes() + (d-1) * Target.Int.bytes();
                initStm = SEQ(initStm, MOVE(MEM(newDesc, CONST(off), Target.Int.bytes(), false, true), TEMP(dims[d])));
            }
            stm = SEQ(stm, initStm);

            yield ESEQ(stm, newDesc);
        }       
        };
    }
}
