/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.semant.types;

import mojo.semant.builtinTypes.ErrType;
import mojo.semant.exprs.CallExpr;
import mojo.semant.exprs.Expr;
import mojo.semant.exprs.NamedExpr;
import mojo.semant.exprs.ProcExpr;
import mojo.semant.exprs.QualifyExpr;
import mojo.semant.values.Formal;
import mojo.semant.values.Procedure;
import mojo.semant.values.Value;
import mojo.semant.values.Variable;

public abstract class UserProc {
    private static Type.Stripped.T TypeOf(CallExpr.T ce) {
        var t = Expr.TypeOf(ce.proc);
        if (t == null) t = Type.Base(QualifyExpr.MethodType(ce.proc));
        else t = Type.Base(t);
        return Type.Strip(ProcType.Result(t));
    }

    private static void NeedsAddress(CallExpr.T ce) {
        assert ce != null;
        // ya, my result is a structure that needs an address...
    }            

    private static Type.Stripped.T Check(CallExpr.T ce) {
        // TODO:
        // - check that arguments and formals match
        // - check, set, and return result type
        // 1. Get the type of the procedure expression
        Type.T procType = Expr.TypeOf(ce.proc);
        if (procType == null) {
            procType = Type.Base(QualifyExpr.MethodType(ce.proc));
        }
        procType = Type.Base(procType);

        // 2. Ensure it is a procedure type
        if (!ProcType.Is(procType)) {
            return ce.type = ErrType.T;
        }

        // 3. Obtain the list of formal parameters and actual arguments
        java.util.List<Value.T> formals = ProcType.Formals(procType);
        int actualCount = (ce.args == null) ? 0 : ce.args.length;
        if (formals == null || formals.size() != actualCount) {
            return ce.type = ErrType.T;
        }

        // 4. Check each argument against its corresponding formal parameter
        for (int i = 0; i < formals.size(); i++) {
            Value.T formalVal = formals.get(i);
            Expr.T actual = ce.args[i];
            Formal.Info formal = Formal.Split(formalVal);
            if (formal == null) {
                return ce.type = ErrType.T;
            }

            Type.T formalType = formal.type();
            Type.T actualType = Expr.TypeOf(actual);
            if (actualType == null) {
                actualType = ErrType.T;
            }

            switch (formal.mode()) {
                case VALUE:
                    if (!Type.IsAssignable(actualType, formalType)) {
                        return ce.type = ErrType.T;
                    }
                    break;

                case VAR:
                    if (!Expr.IsDesignator(actual) || !Expr.IsWritable(actual) ||
                        !Type.IsAssignable(actualType, formalType)) {
                        return ce.type = ErrType.T;
                    }
                    break;

                case READONLY:
                    // If the actual is a designator and type compatible, treat as var (read-only binding)
                    if (Expr.IsDesignator(actual) && Type.IsAssignable(actualType, formalType)) {
                        // No further checks required, designator satisfies the requirement
                    } else {
                        // Otherwise treat as val
                        if (!Type.IsAssignable(actualType, formalType)) {
                            return ce.type = ErrType.T;
                        }
                    }
                    break;
            }
        }

        // 5. Obtain the result type
        Type.T resultType = ProcType.Result(procType);
        if (resultType == null) {
            // Procedure does not return a value, cannot be used as an expression
            return ce.type = ErrType.T;
        }

        // 6. Set and return the type of the call expression
        ce.type = Type.Strip(resultType);
        return ce.type;

    }    

    protected static boolean CouldBeClosure(Expr.T proc) {
        return Variable.HasClosure(NamedExpr.Split(proc));
    }

    public static Procedure.T IsProcedureLiteral(Expr.T e) {
        e = Expr.ConstValue(e);
        if (e == null) return null;
        Value.T v;
        if (!((v = NamedExpr.Split(e)) != null ||
              (v = QualifyExpr.Split(e)) != null ||
              (v = ProcExpr.Split(e)) != null))
            return null;
        if (v instanceof Procedure.T p) return p;
        return null;
    }

    public static final CallExpr.Methods Methods =
        new CallExpr.Methods(0, Integer.MAX_VALUE,
                             UserProc::TypeOf,
                             UserProc::NeedsAddress,
                             UserProc::Check,
                             CallExpr::NoValue,
                             CallExpr::NoMin,
                             CallExpr::NoMax,
                             CallExpr::IsNever,
                             CallExpr::IsNever);
}
