/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.translate.exprs;

import Translate.Tree;
import mojo.misc.Error;
import mojo.misc.Target;
import static mojo.translate.Tree.ADD;
import static mojo.translate.Tree.CONST;
import static mojo.translate.Tree.ESEQ;
import static mojo.translate.Tree.Force;
import static mojo.translate.Tree.MEM;
import static mojo.translate.Tree.MOVE;
import static mojo.translate.Tree.SEQ;
import mojo.translate.types.ArrayType;
import mojo.translate.types.Type;
import mojo.translate.values.Formal;

public abstract class CastExpr extends mojo.semant.exprs.CastExpr {
    static {
        Expr.Methods(T.class,
                     t -> Compile((T)t),
                     Expr::NoBranch,
                     (t, buf) -> GenFPLiteral((T)t, buf));
    }

    private static Tree.Exp Compile(T p) {
        var e = p.expr;
        var u = Type.Check(Expr.TypeOf(e));
        var t = Type.Check(p.tipe);
        Type.Compile(u);
        Type.Compile(t);
        return switch (p.kind) {
        case NOP -> Expr.Compile(e);
        case DA -> BuildArray(p, t, Expr.CompileAddress(e), u.bytes);
        case SA -> BuildArray(p, t, Expr.CompileAddress(e), u.bytes);
        case VA -> BuildArray(p, t, Formal.GenCopy(u, Expr.Compile(e)), u.bytes);
        case VS -> Formal.GenCopy(u, Expr.Compile(e));
        case DS, SS, DV, SV, VV -> Expr.Compile(e);
        };
    }

    private static Tree.Exp BuildArray(T p, Type.T t, Tree.Exp payload, int size) {
        var te = ArrayType.OpenType(t);
        int d  = ArrayType.OpenDepth(t);
        if (d != 1)
            Error.Msg(p.token, "Loophole: multidimensional open arrays not supported");

        // Allocate a dope vector and force its base into a temp.
        var forced = Force(ArrayType.DeclareTemp(t));
        var stm    = forced.stm();
        var base   = forced.exp();

        stm = SEQ(stm,
                  MOVE(MEM(base.exp(), base.offset()), payload),
                  MOVE(MEM(base.exp(), ADD(base.offset(), CONST(Target.Word.bytes()))), CONST(size / te.bytes)));
        return MEM(ESEQ(stm, base.exp()), base.offset(), (d + 1) * Target.Word.bytes());
    }

    private static void GenFPLiteral(T p, StringBuilder buf) {
        Expr.GenFPLiteral(p.expr, buf);
    }
}
