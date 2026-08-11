/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.translate.builtinOps;

import Translate.Temp;
import Translate.Temp.Label;
import mojo.misc.Error;
import mojo.misc.Target;
import mojo.translate.Tree;
import static mojo.translate.Tree.ADD;
import static mojo.translate.Tree.BLT;
import static mojo.translate.Tree.CALL;
import static mojo.translate.Tree.CONST;
import static mojo.translate.Tree.ESEQ;
import static mojo.translate.Tree.LABEL;
import static mojo.translate.Tree.MEM;
import static mojo.translate.Tree.MOVE;
import static mojo.translate.Tree.MUL;
import static mojo.translate.Tree.NAME;
import static mojo.translate.Tree.SEQ;
import static mojo.translate.Tree.TEMP;
import mojo.translate.exprs.CallExpr;
import mojo.translate.exprs.Expr;
import mojo.translate.exprs.TypeExpr;
import mojo.translate.types.ArrayType;
import mojo.translate.types.ObjectType;
import mojo.translate.types.RefType;
import mojo.translate.types.Type;
import mojo.translate.values.Procedure;

public abstract class New extends mojo.semant.builtinOps.New {
    private static Tree.Exp Compile(CallExpr.T ce) {
        var e = ce.args[0];
        var t = TypeExpr.Split(e);
        assert t != null;
        Type.Compile(t);
        if (RefType.Is(t)) return GenRef(t, RefType.Target(t), ce);
        if (ObjectType.Is(t)) return GenObject(t);
        Error.Msg(ce.token, "New must be applied to a variable of a reference type");
        return null;
    }

    private static final String CALLOC = "calloc";

    private static Tree.Exp GenRef(Type.T t, Type.T r, CallExpr.T ce) {
        var base = Type.Base(r);
        if (ArrayType.IsOpen(r)) return GenOpenArray(t, r, ce);
        Temp temp = new Temp();
        return
            ESEQ(SEQ(MOVE(TEMP(temp),
                          CALL(Procedure.external(CALLOC), CONST(1),
                               CONST(r.bytes))),
                     Type.InitValue(r, MEM(TEMP(temp)), true)),
                 TEMP(temp));
    }

    private static Tree.Exp GenOpenArray(Type.T t, Type.T r, CallExpr.T ce) {
        assert t != null;
        Tree.Stm stm = null;
        int n = ArrayType.OpenDepth(r);
        // compute the sizes
        Tree.Exp number = CONST(1);
        Temp[] sizes = new Temp[n];
        Label badSub = Procedure.badSub();
        for (int i = 0; i < n; i++) {
            Label l = new Label();
            Temp size = sizes[i] = new Temp();
            Temp temp = new Temp();
            stm = SEQ(stm,
                      MOVE(TEMP(size), Expr.Compile(ce.args[i+1])),
                      badSub == null ? null : BLT(TEMP(size), CONST(0), badSub, l),
                      LABEL(l),
                      MOVE(TEMP(temp), MUL(TEMP(size), number)));
            number = TEMP(temp);
        }
        Temp size = new Temp();
        Temp result = new Temp();
        stm = SEQ(stm,
                  MOVE(TEMP(size), CONST((long)(n+1) * Target.Word.bytes())),
                  MOVE(TEMP(size), ADD(TEMP(size), MUL(number, CONST(ArrayType.OpenType(r).bytes)))),
                  MOVE(TEMP(result), CALL(Procedure.external(CALLOC), CONST(1), TEMP(size))),
                  MOVE(MEM(TEMP(result)), ADD(TEMP(result), CONST((long)(n+1) * Target.Word.bytes()))));
        for (int i = 0; i < n; i++)
            stm = SEQ(stm,
                      MOVE(MEM(TEMP(result),
                               CONST((long)(i+1) * Target.Word.bytes())),
                           TEMP(sizes[i])));
        stm = SEQ(stm,
                  Type.InitValue(r,
                                 MEM(TEMP(result),
                                     CONST(0),
                                     (n+1) * Target.Word.bytes()),
                                 true));
        return ESEQ(stm, TEMP(result));
    }

    private static Tree.Exp GenObject(Type.T r) {
        Temp result = new Temp();
        Tree.Stm stm
            = SEQ(MOVE(TEMP(result),
                       CALL(Procedure.external(CALLOC), CONST(1),
                            CONST((long)Target.Addr.bytes() + ObjectType.FieldOffset(r) + ObjectType.FieldSize(r)))),
                  MOVE(TEMP(result),
                       ADD(TEMP(result),
                           CONST(Target.Addr.bytes()))),
                  MOVE(MEM(TEMP(result), CONST(-Target.Addr.bytes())),
                       NAME(Temp.getLabel(Type.Name(r)))));
        stm = SEQ(stm, ObjectType.GenInitProc(r, result));
        return ESEQ(stm, TEMP(result));
    }

    static {
        CallExpr.Methods(T, New::Compile, CallExpr::NotBoolean);
    }
}
