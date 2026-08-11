/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.translate.stmts;

import Translate.Temp;
import Translate.Temp.Label;
import Translate.Tree;
import mojo.misc.Target;
import static mojo.translate.Tree.ADD;
import static mojo.translate.Tree.BEQ;
import static mojo.translate.Tree.BNE;
import static mojo.translate.Tree.CALL;
import static mojo.translate.Tree.CONST;
import static mojo.translate.Tree.ESEQ;
import static mojo.translate.Tree.EXP;
import static mojo.translate.Tree.Force;
import static mojo.translate.Tree.LABEL;
import static mojo.translate.Tree.MEM;
import static mojo.translate.Tree.MOVE;
import static mojo.translate.Tree.MUL;
import static mojo.translate.Tree.SEQ;
import static mojo.translate.Tree.TEMP;
import mojo.translate.exprs.CheckExpr;
import mojo.translate.exprs.Expr;
import mojo.translate.types.ArrayType;
import mojo.translate.types.ObjectType;
import mojo.translate.types.ProcType;
import mojo.translate.types.RefType;
import mojo.translate.types.Type;
import mojo.translate.values.Procedure;

public abstract class AssignStmt extends mojo.semant.stmts.AssignStmt {
    static {
        Stmt.Methods(T.class, (t,_) -> Compile((T)t));
    }

    private static Tree.Stm Compile(T p) {
        var tlhs = Expr.TypeOf(p.lhs);
        var lhs = Expr.Compile(p.lhs);
        return DoEmit(lhs, tlhs, p.rhs);
    }

    // emit code to assign lhs := rhs.
    // Note that Emit assumes that TypeOf(rhs) is assignable to tlhs.
    public static Tree.Stm DoEmit(Tree.Exp lhs, Type.T tlhs, Expr.T rhs) {
        var t = Type.Base(tlhs); // strip renaming, packing, and subranges
        if (Type.IsOrdinal(t)) return AssignOrdinal(lhs, tlhs, rhs);
        else if (ObjectType.Is(t)) return AssignReference(lhs, tlhs, rhs);
        else if (ArrayType.Is(t)) return AssignArray((Tree.Exp.MEM)lhs, tlhs, rhs);
        else if (ProcType.Is(t)) return AssignProcedure(lhs, tlhs, rhs);
        else if (RefType.Is(t)) return AssignReference(lhs, tlhs, rhs);
        else return null;
    }

    private static Tree.Stm AssignOrdinal(Tree.Exp lhs, Type.T tlhs, Expr.T rhs) {
        var min = Type.Min(tlhs);
        var max = Type.Max(tlhs);
        Tree.Exp exp = CheckExpr.EmitChecks(rhs, min, max);
        return MOVE(lhs, exp);
    }

    private static Tree.Stm AssignReference(Tree.Exp lhs, Type.T tlhs, Expr.T rhs) {
        assert tlhs != null;
        Tree.Exp exp = Expr.Compile(rhs);
        return MOVE(lhs, exp);
    }

    private static Tree.Stm AssignProcedure(Tree.Exp lhs, Type.T tlhs, Expr.T rhs) {
        assert tlhs != null;
        Tree.Exp exp = Expr.Compile(rhs);
        if (AssignStmt.NeedsClosureCheck(rhs.token, rhs, false)) {
            Label okPtr = new Label();
            Label badPtr = Procedure.badPtr();
            if (badPtr != null) {
                Temp t = new Temp();
                exp = ESEQ(SEQ(MOVE(TEMP(t), exp),
                               BEQ(MEM(TEMP(t), CONST(Procedure.MARKER_OFFSET)), CONST(-1), badPtr, okPtr),
                               LABEL(okPtr)),
                           TEMP(t));
            }
        }
        return MOVE(lhs, exp);
    }

    private static final String MEMMOVE = "memmove";

    private static Tree.Stm AssignRecord(Tree.Exp.MEM lhs, Type.T tlhs, Expr.T rhs) {
        var size = AssertSameSize(tlhs, Expr.TypeOf(rhs));
        Tree.Exp.MEM a = (Tree.Exp.MEM)Expr.Compile(rhs);
        return EXP(CALL(Procedure.external(MEMMOVE),
                        ADD(lhs.exp(), lhs.offset()),
                        ADD(a.exp(), a.offset()),
                        CONST(size)));
    }

    private static Tree.Stm AssignSet(Tree.Exp lhs, Type.T tlhs, Expr.T rhsExpr) {
        var size = AssertSameSize(tlhs, Expr.TypeOf(rhsExpr));
        var rhs  = Expr.Compile(rhsExpr);
        if (lhs instanceof Tree.Exp.MEM a && rhs instanceof Tree.Exp.MEM b) {
            var fa = Force(a); a = fa.exp();
            var fb = Force(b); b = fb.exp();
            var stm = SEQ(fa.stm(), fb.stm());
            return SEQ(stm,
                       EXP(CALL(Procedure.external(MEMMOVE),
                                ADD(a.exp(), a.offset()),
                                ADD(b.exp(), b.offset()),
                                CONST(size))));
        }
        return MOVE(lhs, rhs);
    }

    private static int AssertSameSize(Type.T a, Type.T b) {
        a = Type.Check(a);
        b = Type.Check(b);
        assert a.bytes == b.bytes;
        return a.bytes;
    }

    private static Tree.Stm AssignArray(Tree.Exp.MEM lhs, Type.T tlhs, Expr.T rhsExpr) {
        var trhs = Expr.TypeOf(rhsExpr);
        var openRHS = ArrayType.IsOpen(trhs);
        var openLHS = ArrayType.IsOpen(tlhs);
        var rhs = (Tree.Exp.MEM) Expr.Compile(rhsExpr);

        // capture the lhs and rhs pointers
        Tree.Stm stm;
        if (openRHS || openLHS) {
            var flhs = Force(lhs); lhs = flhs.exp();
            var frhs = Force(rhs); rhs = frhs.exp();
            stm = SEQ(flhs.stm(), frhs.stm());
        } else stm = null;
        if (openRHS && openLHS) {
            stm = SEQ(stm, GenOpenArraySizeChecks(lhs, rhs, tlhs, trhs));
            stm = SEQ(stm, GenOpenArrayCopy(lhs, rhs, tlhs, trhs));
        } else if (openRHS) {
            stm = SEQ(stm, GenOpenArraySizeChecks(lhs, rhs, tlhs, trhs));
            stm = SEQ(stm, EXP(CALL(Procedure.external(MEMMOVE),
                                    ADD(lhs.exp(), lhs.offset()),
                                    rhs,
                                    CONST(tlhs.bytes))));
        } else if (openLHS) {
            stm = SEQ(stm, GenOpenArraySizeChecks(lhs, rhs, tlhs, trhs));
            stm = SEQ(stm, EXP(CALL(Procedure.external(MEMMOVE),
                                    lhs,
                                    ADD(rhs, rhs.offset()),
                                    CONST(trhs.bytes))));
        } else {
            stm = SEQ(stm, EXP(CALL(Procedure.external(MEMMOVE),
                                    ADD(lhs.exp(), lhs.offset()),
                                    ADD(rhs.exp(), rhs.offset()),
                                    CONST(trhs.bytes))));
        }
        return stm;
    }

    private static Tree.Stm GenOpenArraySizeChecks(Tree.Exp.MEM lhs, Tree.Exp.MEM rhs,
                                                   Type.T tlhs, Type.T trhs) {
        Tree.Stm stm = null;
        int n = 0;
        Label badSub = Procedure.badSub();
        if (badSub == null) return null;
        for (;;) {
            var alhs = ArrayType.Split(tlhs);
            var arhs = ArrayType.Split(trhs);
            var ilhs = alhs.index();
            var irhs = arhs.index();
            if (ilhs != null && irhs != null) break;
            var elhs = alhs.element();
            var erhs = arhs.element();
            assert ilhs == null || irhs == null;
            Label l = new Label();
            if (ilhs != null) {
                stm = SEQ(stm, BNE(
                                   CONST(Type.Number(ilhs)),
                                   MEM(rhs.exp(), ADD(rhs.offset(), CONST(((long)n+1)*Target.Word.bytes()))),
                                   badSub, l), LABEL(l));
            } else if (irhs != null) {
                stm = SEQ(stm, BNE(
                                   MEM(lhs.exp(), ADD(lhs.offset(), CONST(((long)n+1)*Target.Word.bytes()))),
                                   CONST(Type.Number(irhs)),
                                   badSub, l), LABEL(l));
            } else {
                // both arrays are open
                stm = SEQ(stm, BNE(
                                   MEM(lhs.exp(), ADD(lhs.offset(), CONST(((long)n+1)*Target.Word.bytes()))),
                                   MEM(rhs.exp(), ADD(rhs.offset(), CONST(((long)n+1)*Target.Word.bytes()))),
                                   badSub, l), LABEL(l));
            }
            ++n;
            tlhs = elhs;
            trhs = erhs;
        }
        return stm;
    }

    private static Tree.Stm GenOpenArrayCopy(Tree.Exp.MEM lhs, Tree.Exp.MEM rhs,
                                             Type.T tlhs, Type.T trhs) {
        assert rhs.exp() instanceof Tree.Exp.TEMP;
        assert lhs.exp() instanceof Tree.Exp.TEMP;
        Tree.Stm stm = null;
        int lhsDepth = ArrayType.OpenDepth(tlhs);
        int rhsDepth = ArrayType.OpenDepth(trhs);
        assert lhsDepth > 0 && rhsDepth > 0;

        Temp max = new Temp();
        stm = SEQ(stm, MOVE(TEMP(max),
                            MEM(rhs.exp(), ADD(rhs.offset(), CONST(Target.Word.bytes())))));
        for (var i = 1; i < Math.min(lhsDepth, rhsDepth); i++) {
            stm = SEQ(stm, MOVE(TEMP(max),
                                MUL(TEMP(max),
                                    MEM(rhs.exp(),
                                        ADD(rhs.offset(),
                                            CONST(((long)i+1)*Target.Word.bytes()))))));
        }

        var te = ArrayType.OpenType((lhsDepth < rhsDepth) ? tlhs : trhs);        
        return SEQ(stm,
                   EXP(CALL(Procedure.external(MEMMOVE), lhs, rhs,
                            MUL(TEMP(max),
                                CONST(ArrayType.EltPack(te) / Target.Byte)))));
    }
}
