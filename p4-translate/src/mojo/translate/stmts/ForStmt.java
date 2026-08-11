/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.translate.stmts;

import Translate.Temp;
import Translate.Temp.Label;
import Translate.Tree;
import mojo.misc.Scope;
import mojo.misc.TInt;
import static mojo.translate.Tree.ADD;
import static mojo.translate.Tree.BGE;
import static mojo.translate.Tree.BLE;
import static mojo.translate.Tree.BLT;
import static mojo.translate.Tree.CONST;
import static mojo.translate.Tree.JUMP;
import static mojo.translate.Tree.LABEL;
import static mojo.translate.Tree.MOVE;
import static mojo.translate.Tree.SEQ;
import static mojo.translate.Tree.TEMP;
import mojo.translate.exprs.EnumExpr;
import mojo.translate.exprs.Expr;
import mojo.translate.exprs.IntExpr;
import mojo.translate.values.Value;
import mojo.translate.values.Variable;

public abstract class ForStmt extends mojo.semant.stmts.ForStmt {
    static {
        Stmt.Methods(T.class, (t,c) -> Compile((T)t, c));
    }

    private static Tree.Stm Compile(T p, Stmt.CompileContext c) {
        Tree.Stm stm = null;
        TInt.T step_val = TInt.Zero;
        TInt.T limit_val = TInt.Zero;
        TInt.T from_val = TInt.Zero;

        var t_index = new Temp();
        var from = Expr.ConstValue(p.from);
        if (from == null) {
            stm = SEQ(stm, MOVE(TEMP(t_index), Expr.Compile(p.from)));
        } else {
            // lower bound is a constant
            if ((from_val = IntExpr.Split(from)) == null &&
                (from_val = EnumExpr.Split(from)) == null)
                from_val = TInt.Zero;
            stm = SEQ(stm, MOVE(TEMP(t_index), CONST(from_val)));
        }

        var t_to = new Temp();
        var limit = Expr.ConstValue(p.to);
        if (limit == null) {
            stm = SEQ(stm, MOVE(TEMP(t_to), Expr.Compile(p.to)));
        } else {
            // upper bound is a constant
            if ((limit_val = IntExpr.Split(limit)) == null &&
                (limit_val = EnumExpr.Split(limit)) == null)
                limit_val = TInt.Zero;
            stm = SEQ(stm, MOVE(TEMP(t_to), CONST(limit_val)));
        }

        var t_by = new Temp();
        var step = Expr.ConstValue(p.by);
        if (step == null) {
            // non-constant step value
            stm = SEQ(stm, MOVE(TEMP(t_by), Expr.Compile(p.by)));
        } else {
            // step is a constant
            if ((step_val = IntExpr.Split(step)) == null &&
                (step_val = EnumExpr.Split(step)) == null)
                step_val = TInt.Zero;
            stm = SEQ(stm, MOVE(TEMP(t_by), CONST(step_val)));
        }
        Label l_top = new Label();
        Label l_test = new Label();
        Label l_exit = new Label();

        Scope.T zz = Scope.Push(p.scope);
        Scope.Enter(p.scope, (Value.T v) -> Value.Declare(v));
        for (var v: p.scope) stm = SEQ(stm, Value.LangInit(v));
        for (var v: p.scope) stm = SEQ(stm, Value.UserInit(v));

        if (from == null || limit == null || step == null) {
            // we don't know all three values
            stm = SEQ(stm, JUMP(l_test));
        } else if (TInt.LE(TInt.Zero, step_val) &&
                   TInt.LE(from_val, limit_val)) {
            // we know we'll execute the loop at least once
        } else if (TInt.LE(step_val, TInt.Zero) && TInt.LE(limit_val, from_val)) {
            // we know we'll execute the loop at least once
        } else {
            // we won't execute the loop
            stm = SEQ(stm, JUMP(l_test));
        }
        stm = SEQ(stm, LABEL(l_top));

        // make the user's variable equal to the counter
        stm = SEQ(stm, MOVE(Variable.LoadLValue(p.variable), TEMP(t_index)));

        stm = SEQ(stm, Stmt.Compile(p.stmt, c.withExit(l_exit)));

        // increment the counter
        stm = SEQ(stm, MOVE(TEMP(t_index), ADD(TEMP(t_index), TEMP(t_by))));

        // generate the loop test
        stm = SEQ(stm, LABEL(l_test));
        if (step != null) {
            // constant step value
            if (TInt.LE(TInt.Zero, step_val))
                stm = SEQ(stm, BLE(TEMP(t_index), TEMP(t_to), l_top, l_exit));
            else
                stm = SEQ(stm, BGE(TEMP(t_index), TEMP(t_to), l_top, l_exit));
        } else {
            // variable step value
            Label l_up = new Label();
            Label l_down = new Label();

            stm = SEQ(stm, BLT(TEMP(t_by), CONST(0), l_down, l_up));
            stm = SEQ(stm, LABEL(l_up));
            stm = SEQ(stm, BLE(TEMP(t_index), TEMP(t_to), l_top, l_exit));
            stm = SEQ(stm, LABEL(l_down));
            stm = SEQ(stm, BGE(TEMP(t_index), TEMP(t_to), l_top, l_exit));
        }
        Scope.Exit(p.scope);
        Scope.Pop(zz);
        return SEQ(stm, LABEL(l_exit));
    }
        
}
