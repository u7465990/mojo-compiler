/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.translate.exprs;

import Translate.Temp;
import Translate.Temp.Label;
import Translate.Tree;
import mojo.misc.Error;
import mojo.misc.TInt;
import static mojo.translate.Tree.BGT;
import static mojo.translate.Tree.BLT;
import static mojo.translate.Tree.CONST;
import static mojo.translate.Tree.ESEQ;
import static mojo.translate.Tree.LABEL;
import static mojo.translate.Tree.MOVE;
import static mojo.translate.Tree.SEQ;
import static mojo.translate.Tree.TEMP;
import mojo.translate.values.Procedure;

public abstract class CheckExpr extends mojo.semant.exprs.CheckExpr {
    static {
        Expr.Methods(T.class,
                     t -> Compile((T)t),                     
                     Expr::NoBranch,
                     Expr::NoFPLiteral);
    }

    private static Tree.Exp Compile(T p) {
        Tree.Exp exp = Expr.Compile(p.expr);
        Label badSub = Procedure.badSub();
        if (badSub == null) return exp;
        if (p.min != null && p.max != null) {
            Temp t = new Temp();
            Label l1 = new Label();
            Label l2 = new Label();
            return
                ESEQ(SEQ(MOVE(TEMP(t), exp),
                         BLT(TEMP(t), CONST(p.min), badSub, l1),
                         LABEL(l1),
                         BGT(TEMP(t), CONST(p.max), badSub, l2),
                         LABEL(l2)),
                     TEMP(t));
        } else if (p.min != null) {
            Temp t = new Temp();
            Label l = new Label();
            return
                ESEQ(SEQ(MOVE(TEMP(t), exp),
                         BLT(TEMP(t), CONST(p.min), badSub, l),
                         LABEL(l)),
                     TEMP(t));
        } else if (p.max != null) {
            Temp t = new Temp();
            Label l = new Label();
            return
                ESEQ(SEQ(MOVE(TEMP(t), exp),
                         BGT(TEMP(t), CONST(p.max), badSub, l),
                         LABEL(l)),
                     TEMP(t));
        } else {
            return exp;
        }
    }

    // compiles 'e' and ensures that it's contained in [min..max]
    public static Tree.Exp EmitChecks(Expr.T e, TInt.T min, TInt.T max) {
        var x = Expr.ConstValue(e);
        if (x != null) e = x;
        return EmitChecks(e, Expr.Compile(e), min, max);
    }

    public static Tree.Exp EmitChecks(Expr.T e, Tree.Exp exp, TInt.T min, TInt.T max) {
        var minE = Expr.Min(e);
        var maxE = Expr.Max(e);
        Label err = Procedure.badSub();
        if (err == null) return exp;
        if (TInt.LT(minE, min) && TInt.LT(max, maxE)) {
            Temp t = new Temp();
            Label l1 = new Label();
            Label l2 = new Label();
            return ESEQ(SEQ(
                    MOVE(TEMP(t), exp),
                    BLT(TEMP(t), CONST(min), err, l1),
                    LABEL(l1),
                    BGT(TEMP(t), CONST(max), err, l2),
                    LABEL(l2)),
                    TEMP(t));
        } else if (TInt.LT(minE, min)) {
            if (TInt.LT(maxE, min))
                Error.Warn(e.token, "value out of range");
            Temp t = new Temp();
            Label l = new Label();
            return ESEQ(SEQ(
                    MOVE(TEMP(t), exp),
                    BLT(TEMP(t), CONST(min), err, l),
                    LABEL(l)),
                    TEMP(t));
        } else if (TInt.LT(max, maxE)) {
            if (TInt.LT(max, minE))
                Error.Warn(e.token, "value out of range");
            Temp t = new Temp();
            Label l = new Label();
            return ESEQ(SEQ(
                    MOVE(TEMP(t), exp),
                    BGT(TEMP(t), CONST(max), err, l),
                    LABEL(l)),
                    TEMP(t));
        } else {
            return exp;
        }
    }
}
