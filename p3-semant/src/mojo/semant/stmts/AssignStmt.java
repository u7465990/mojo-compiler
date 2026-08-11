/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.semant.stmts;

import mojo.misc.Error;
import mojo.misc.TInt;
import org.antlr.v4.runtime.Token;
import mojo.semant.builtinTypes.ErrType;
import mojo.semant.exprs.Expr;
import mojo.semant.exprs.NamedExpr;
import mojo.semant.exprs.ProcExpr;
import mojo.semant.exprs.QualifyExpr;
import mojo.semant.types.ObjectType;
import mojo.semant.types.ProcType;
import mojo.semant.types.RefType;
import mojo.semant.types.Type;
import mojo.semant.values.Procedure;
import mojo.semant.values.Value;
import mojo.semant.values.Variable;

public abstract class AssignStmt extends mojo.absyn.stmts.AssignStmt {
    static {
        Stmt.Methods(T.class, (t,c) -> CheckMethod((T)t, c));
    }

    private static Type.T CheckMethod(T p, Stmt.CheckContext c) {
        // TODO:
        // - check lhs and rhs
        // - if lhs not a designator
        //   error: "left-hand side is not a designator"
        // - else if lhs is not writable
        //   error "left-hand side is read-only"
        // - check that rhs is assignable to lhs's type (see Check below)
        // Ensure both left-hand and right-hand expressions are type-checked
        Expr.TypeCheck(p.lhs);
        Expr.TypeCheck(p.rhs);
        
        // Check that lhs is a designator (writable variable)
        if (!Expr.IsDesignator(p.lhs)) {
            Error.Msg(p.token, "left-hand side is not a designator");
            return null;
        }
        
        // Check that lhs is writable (not read-only)
        if (!Expr.IsWritable(p.lhs)) {
            Error.Msg(p.token, "left-hand side is read-only");
            return null;
        }
        
        // Check that rhs is assignable to lhs's type
        Type.T tlhs = Expr.TypeOf(p.lhs);
        Check(p.token, tlhs, p.rhs);
        return null; // Statement has no type
    }

    // check that rhs is assignable to a variable of type tlhs
    public static void Check(Token token, Type.T tlhs, Expr.T rhs) {
        var t = Type.Base(tlhs);
        var trhs = Expr.TypeOf(rhs);
        tlhs = Type.Check(tlhs);
        Type.Check(t);
        Expr.TypeCheck(rhs);
        if (!Type.IsAssignable(tlhs, trhs)) {
            if (tlhs != ErrType.T && trhs != ErrType.T)
                Error.Msg(token, "types are not assignable");
        } else if (Type.IsOrdinal(t)) {
            CheckOrdinal(token, tlhs, rhs);
        } else if (RefType.Is(t) || ObjectType.Is(t)) {
            // ok
        } else if (ProcType.Is(tlhs)) {
            CheckProcedure(token, rhs);
        } else {
            // ok
        }
    }

    private static void CheckOrdinal(Token token, Type.T tlhs, Expr.T rhs) {
        // ok, but must generate a check
        var constant = Expr.ConstValue(rhs);
        if (constant != null) rhs = constant;
        var rmin = Expr.Min(rhs);  var rmax = Expr.Max(rhs);
        var lmin = Type.Min(tlhs); var lmax = Type.Max(tlhs);

        if (TInt.LE(lmin, lmax) && TInt.LE(rmin, rmax) &&
            (TInt.LT(lmax, rmin) || TInt.LT(rmax, lmin)))
            // non-overlapping, non-empty ranges
            Error.Warn(token, "value not assignable (range fault)");
    }

    private static void CheckProcedure(Token token, Expr.T rhs) {
        if (NeedsClosureCheck(token, rhs, true)) {
            // may generate a more detailed message
        }
    }

    public static boolean NeedsClosureCheck(Token token, Expr.T proc, boolean errors) {
        Value.T v;
        if (!((v = NamedExpr.Split(proc)) != null ||
              (v = QualifyExpr.Split(proc)) != null ||
              (v = ProcExpr.Split(proc)) != null))
            // non-constant, non-variable => ok
            return false;
        if (Procedure.IsNested(v)) {
            if (errors) Error.Msg(token, "cannot assign nested procedures");
            return false;
        }
        return Variable.HasClosure(v);
    }
    
}
