/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.translate.exprs;

import Translate.Temp;
import Translate.Temp.Label;
import Translate.Tree;
import mojo.misc.TInt;
import mojo.misc.Target;
import static mojo.translate.Tree.ADD;
import static mojo.translate.Tree.BEQ;
import static mojo.translate.Tree.BGE;
import static mojo.translate.Tree.BNE;
import static mojo.translate.Tree.CALL;
import static mojo.translate.Tree.CONST;
import static mojo.translate.Tree.ESEQ;
import static mojo.translate.Tree.Force;
import static mojo.translate.Tree.JUMP;
import static mojo.translate.Tree.LABEL;
import static mojo.translate.Tree.MEM;
import static mojo.translate.Tree.MOVE;
import static mojo.translate.Tree.MUL;
import static mojo.translate.Tree.SEQ;
import static mojo.translate.Tree.SUB;
import static mojo.translate.Tree.TEMP;
import mojo.translate.types.ArrayType;
import mojo.translate.types.ProcType;
import mojo.translate.types.Type;
import mojo.translate.types.UserProc;
import mojo.translate.values.Field;
import mojo.translate.values.Procedure;
import mojo.translate.values.Variable;

public abstract class EqualExpr extends mojo.semant.exprs.EqualExpr {
    static {
        Expr.Methods(T.class,
                     t -> Compile((T)t),
                     (t,p) -> CompileBranch((T)t,p.tt(),p.ff()),
                     Expr::NoFPLiteral);
    }

    private static Tree.Exp Compile(T p) {
        // use the branching code to compute a value
        Label tt = new Label();
        Label ff = new Label();
        Temp temp = new Temp();
        return ESEQ(SEQ(MOVE(TEMP(temp), CONST(0)),
                        CompileBranch(p, tt, ff),
                        LABEL(tt), MOVE(TEMP(temp), CONST(1)),
                        LABEL(ff)),
                    TEMP(temp));
    }

    private static Tree.Stm CompileBranch(T e, Label tt, Label ff) {
        var ta = Type.Base(Expr.TypeOf(e.lhs));
        var tb = Type.Base(Expr.TypeOf(e.rhs));
        if (SimpleScalar(ta)) {
            var lhs = Expr.Compile(e.lhs);
            var rhs = Expr.Compile(e.rhs);
            return e.op == Expr.Op.EQ ? BEQ(lhs, rhs, tt, ff) : BNE(lhs, rhs, tt, ff);
        }
        if (ProcType.Is(ta) || ProcType.Is(tb))
            return e.op == Expr.Op.EQ ? CompileProcs(e, tt, ff) : CompileProcs(e, ff, tt);
        if (ArrayType.Is(ta)) {
            var xa = (Tree.Exp.MEM)Expr.Compile(e.lhs);
            var xb = (Tree.Exp.MEM)Expr.Compile(e.rhs);
            if (e.op == Expr.Op.NE) {
                // swap true and false labels
                var tmp = tt; tt = ff; ff = tmp;
            }
            return SEQ(CompileTest(xa, xb, ta, tb, ff), JUMP(tt));
        }
        // typechecking removed the other cases
        Expr.BadOperands(e, ta, tb);
        return null;
    }

    private static Tree.Stm CompileSolid(Tree.Exp.MEM p1, Tree.Exp.MEM p2,
                                         Type.T t1, Type.T t2,
                                         Label f) {
        if (!Type.Check(t1).isSolid || !Type.Check(t2).isSolid) return null;
        if (t1.bytes < 0 || t1.bytes != t2.bytes) return null;
        Label next;
        return SEQ(BEQ(CALL(Procedure.external("memcmp"),
                            ADD(p1.exp(), p1.offset()),
                            ADD(p2.exp(), p2.offset()),
                            CONST(t1.bytes)),
                       CONST(0), next = new Label(), f),
                   LABEL(next));
    }

    private static Tree.Stm CompileProcs(T e, Label t, Label f) {
        // first we classify the two arguments:
        //   class 0: null, global proc, or non-formal variable => no frame pointer
        //   class 1: nested proc => fixed frame pointer
        //   class 2: formal variable => may be closure => may have frame
        //
        // Note: procedure pointers are always aligned!
        var classA = 0;
        var procA = UserProc.IsProcedureLiteral(e.lhs);
        if (Procedure.IsNested(procA)) classA = 1;
        else if (CanHaveFrame(e.lhs)) classA = 2;
        var classB = 0;
        var procB = UserProc.IsProcedureLiteral(e.rhs);
        if (Procedure.IsNested(procB)) classB = 1;
        else if (CanHaveFrame(e.rhs)) classB = 2;

        Temp a = new Temp();
        Temp b = new Temp();
        Tree.Stm stm = SEQ(MOVE(TEMP(a), Expr.Compile(e.lhs)),
                           MOVE(TEMP(b), Expr.Compile(e.rhs)));
            
        // normalize the pair so that classA <= classB
        if (classB < classA) {
            procA = procB;
            { int tmp = classA; classA = classB; classB = tmp; }
            { Temp tmp = a; a = b; b = tmp; }
        }

        // finally we generate the tests, based on the classes
        Label next;
        return switch (classA * 3 + classB) {
        case  0  // 0, 0
            , 4  // 1, 1
            -> SEQ(stm, BEQ(TEMP(a), TEMP(b), t, f));
        case  1  // 0, 1 => never equal
            -> SEQ(stm, JUMP(f)); // constant false
        case  2  // 0, 2
            -> {
            stm = SEQ(stm,
                      BNE(MEM(TEMP(b), CONST(Procedure.MARKER_OFFSET)), CONST(-1), next = new Label(), f),
                      LABEL(next),
                      BEQ(TEMP(a), TEMP(b), t, f));
            yield stm;
        }
        case  5  // 1, 2
            -> {
            stm = SEQ(stm,
                      BEQ(MEM(TEMP(b), CONST(Procedure.MARKER_OFFSET)), CONST(-1), next = new Label(), f),
                      LABEL(next));
            stm = SEQ(stm,
                      BEQ(TEMP(a), MEM(TEMP(b), CONST(Procedure.PROC_OFFSET)), next = new Label(), f),
                      LABEL(next));
            stm = SEQ(stm,
                      BEQ(Procedure.LoadStaticLink(procA, e),
                          MEM(TEMP(b), CONST(Procedure.LINK_OFFSET)),
                          t, f));
            yield stm;
        }
        case 8  // 2, 2
            -> {
            Label na = new Label(); // A is not a closure
            Label nb = new Label(); // B is not a closure
            Label nab = new Label(); // neither A nor B is a closure
            stm = SEQ(stm,
                      BEQ(MEM(TEMP(a), CONST(Procedure.MARKER_OFFSET)), CONST(-1), next = new Label(), na),
                      LABEL(next)); // A is a closure
            stm = SEQ(stm,
                      BEQ(MEM(TEMP(b), CONST(Procedure.MARKER_OFFSET)), CONST(-1), next = new Label(), nb),
                      LABEL(next)); // B is a closure

            // both A and B are closures
            stm = SEQ(stm,
                      BEQ(MEM(TEMP(a), CONST(Procedure.PROC_OFFSET)),
                          MEM(TEMP(b), CONST(Procedure.PROC_OFFSET)), next = new Label(), f),
                      LABEL(next));
            stm = SEQ(stm,
                      BEQ(MEM(TEMP(a), CONST(Procedure.LINK_OFFSET)), MEM(TEMP(b), CONST(Procedure.LINK_OFFSET)), t, f));

            // A is not a closure
            stm = SEQ(stm,
                      LABEL(na),
                      BNE(MEM(TEMP(b), CONST(Procedure.MARKER_OFFSET)), CONST(-1), nab, f));

            // B is not a closure
            stm = SEQ(stm,
                      LABEL(nb),
                      BNE(MEM(TEMP(a), CONST(Procedure.MARKER_OFFSET)), CONST(-1), nab, f));

                
            // neither A nor B is a closure
            stm = SEQ(stm,
                      LABEL(nab),
                      BEQ(TEMP(a), TEMP(b), t, f));

            yield stm;
        }
        default -> { assert false; yield null; }
        };
    }

    private static boolean CanHaveFrame(Expr.T proc) {
        return Variable.HasClosure(NamedExpr.Split(proc))
            || Variable.HasClosure(QualifyExpr.Split(proc));
    }

    private static Tree.Stm CompileTest(Tree.Exp.MEM x1, Tree.Exp.MEM x2,
                                        Type.T t1, Type.T t2, Label f) {
        Label next;
        var u1 = Type.Base(t1);
        var u2 = Type.Base(t2);
        if (ArrayType.Is(u1))
            return CompileArray(x1, x2, u1, u2, f);
        else if (Type.IsStructured(u1))
            return CompileSolid(x1, x2, t1, t2, f);
        else {
            // simple scalars
            return SEQ(BEQ(x1, x2, next = new Label(), f), LABEL(next));
        }
    }

    private static Tree.Stm CompileArray(Tree.Exp.MEM p1, Tree.Exp.MEM p2,
                                         Type.T t1, Type.T t2,
                                         Label f) {
        var solid = CompileSolid(p1, p2, t1, t2, f);
        if (solid != null) return solid;

        var a1 = ArrayType.Split(t1); var a2 = ArrayType.Split(t2);
        assert a1 != null && a2 != null;
        var i1 = a1.index(); var e1 = a1.element();
        var i2 = a2.index(); var e2 = a2.element();

        var f1 = Force(p1); p1 = f1.exp();
        var f2 = Force(p2); p2 = f2.exp();
        var stm = SEQ(f1.stm(), f2.stm());

        stm = SEQ(stm, GenShapeCheck(p1, p2, i1, e1, i2, e2, f));
        stm = SEQ(stm, GenValueCheck(t1, i1, e1, p1, t2, i2, e2, p2, f));
        return stm;
    }

    private static Tree.Stm GenShapeCheck(Tree.Exp.MEM p1, Tree.Exp.MEM p2,
                                          Type.T i1, Type.T e1,
                                          Type.T i2, Type.T e2,
                                          Label f) {
        Tree.Stm stm = null;
        for (var n = 0; i1 == null || i2 == null; n++) {
            Tree.Exp s1 = i1 == null
                ? MEM(p1.exp(), ADD(p1.offset(), CONST((long)(n+1) * Target.Word.bytes())))
                : CONST(Type.Number(i1));
            Tree.Exp s2 = i2 == null
                ? MEM(p2.exp(), ADD(p2.offset(), CONST((long)(n+1) * Target.Word.bytes())))
                : CONST(Type.Number(i2));
            Label next;
            stm = SEQ(stm, BNE(s1, s2, next = new Label(), f));
            stm = SEQ(stm, LABEL(next));
            var a1 = ArrayType.Split(e1); var a2 = ArrayType.Split(e2);
            assert a1 != null && a2 != null;
            i1 = a1.index(); e1 = a1.element();
            i2 = a2.index(); e2 = a2.element();
        }
        return stm;
    }

    private static Tree.Stm GenValueCheck(Type.T t1, Type.T i1, Type.T e1, Tree.Exp.MEM p1,
                                          Type.T t2, Type.T i2, Type.T e2, Tree.Exp.MEM p2,
                                          Label f) {
        var d1 = ArrayType.OpenDepth(t1);
        var d2 = ArrayType.OpenDepth(t2);
        if (d1 > 0 && d2 > 0)
            return d1 <= d2
                ? GenOpenValueCheck(t1, p1, p2, f)
                : GenOpenValueCheck(t2, p1, p2, f);
        if (d1 > 0) {
            var x = MEM(p1.exp(), p1.offset());
            return GenFixedValueCheck(i2, e2, x, p2, f);
        }
        if (d2 > 0) {
            var x = MEM(p2.exp(), p2.offset());
            return GenFixedValueCheck(i1, e1, p1, x, f);
        }            
        // d1 == 0 && d2 == 0
        return GenFixedValueCheck(i1, e1, p1, p2, f);
    }

    private static Tree.Stm GenOpenValueCheck(Type.T t1, Tree.Exp.MEM p1, Tree.Exp.MEM p2,
                                              Label f) {
        Tree.Stm stm = null;
        var d1 = ArrayType.OpenDepth(t1);
        var elt = ArrayType.OpenType(t1);

        // compute the total number of elements that need to be compared
        Temp cnt = new Temp();
        for (var i = 0; i < d1; i++) {
            Tree.Exp exp = MEM(p1.exp(), ADD(p1.offset(), CONST((long)(i+1) * Target.Word.bytes())));
            if (i != 0) exp = MUL(TEMP(cnt), exp);
            stm = SEQ(stm, MOVE(TEMP(cnt), exp));
        }
        stm = SEQ(stm, MOVE(TEMP(cnt), SUB(TEMP(cnt), CONST(1))));

        Label next, top = new Label(), bottom = new Label();
        stm = SEQ(stm, JUMP(bottom)); // test for empty arrays
        stm = SEQ(stm, LABEL(top));

        // compute the address of the elements
        var o1 = MEM(ADD(MEM(p1.exp(), p1.offset()),
                         MUL(TEMP(cnt), CONST(elt.bytes))),
                     CONST(0), elt);
        var o2 = MEM(ADD(MEM(p2.exp(), p2.offset()),
                         MUL(TEMP(cnt), CONST(elt.bytes))),
                     CONST(0), elt);

        stm = SEQ(stm, CompileTest(o1, o2, elt, elt, f));

        // decrement the count
        stm = SEQ(stm, MOVE(TEMP(cnt), SUB(TEMP(cnt), CONST(1))));

        // test for completion
        stm = SEQ(stm, LABEL(bottom));
        stm = SEQ(stm, BGE(TEMP(cnt), CONST(0), top, next = new Label()));
        stm = SEQ(stm, LABEL(next));
        return stm;        
    }

    private static Tree.Stm GenFixedValueCheck(Type.T i1, Type.T e1,
                                               Tree.Exp.MEM p1, Tree.Exp.MEM p2,
                                               Label ff) {
        // compute the total number of elements that need to be compared
        var n_elts = Type.Number(i1);
        if (TInt.LE(n_elts, TInt.Zero)) return null;
        Tree.Stm stm = null;
        var cnt = new Temp();
        stm = SEQ(stm, MOVE(TEMP(cnt), CONST(TInt.Subtract(n_elts, TInt.One))));

        Label next, top = new Label();
        stm = SEQ(stm, LABEL(top));

        // compute the address of the elements
        var o1 = MEM(ADD(p1.exp(), MUL(TEMP(cnt), CONST(e1.bytes))),
                     p1.offset(), e1);
        var o2 = MEM(ADD(p2.exp(), MUL(TEMP(cnt), CONST(e1.bytes))),
                     p2.offset(), e1);

        stm = SEQ(stm, CompileTest(o1, o2, e1, e1, ff));

        // decrement the count
        stm = SEQ(stm, MOVE(TEMP(cnt), SUB(TEMP(cnt), CONST(1))));

        // test for completion
        stm = SEQ(stm, BGE(TEMP(cnt), CONST(0), top, next = new Label()));
        stm = SEQ(stm, LABEL(next));
        return stm;
    }

    private static boolean SimpleScalar(Type.T t) {
        return !Type.IsStructured(t);
    }
}
