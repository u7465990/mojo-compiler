/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.semant.values;

import mojo.misc.Error;
import mojo.misc.Scope;
import mojo.semant.builtinTypes.Null;
import mojo.semant.exprs.Expr;
import mojo.semant.types.ProcType;
import mojo.semant.types.Type;
import mojo.semant.types.TypeFP;
import mojo.semant.types.UserProc;
import mojo.semant.types.ObjectType;
import mojo.semant.values.Procedure;

public abstract class Method extends mojo.absyn.values.Method {
    static {
        Value.Methods(T.class,
                         t -> Check((T)t),
                         t -> TypeOf((T)t),
                         Value::NoExpr,
                         Value::NoType,
                         Value::Self,
                         (t,x) -> AddFPTag((T)t,x),
                         t -> FPType((T)t),
                         (t,ps) -> Print((T)t,ps));
    }

    public static boolean Is(Value.T v) {
        return v instanceof T;
    }

    public record Info(String name, int offset, Type.T parent, Type.T signature, Expr.T dfaultE,
                       Value.T dfault, boolean override){}
    public static Info Split(Value.T t) {
        if (!(t instanceof T p)) return null;
        return new Info(p.name, p.offset, p.parent, p.sig, p.expr, p.value, p.override);
    }

    public static void SetOffset(Value.T v, int offset) {
        if (!(v instanceof T p)) return;
        p.offset = offset;
    }

    public static void NoteOverride(Value.T newV, Value.T oldV) {
        T newM = (T)newV, oldM = (T)oldV;
        assert newM.override;
        assert oldM.sig != null;
        newM.sig    = oldM.sig;
        newM.offset = oldM.offset;
    }

    private static void ResolveDefault(T t) {
        if (t.value != null) return;
        if (t.expr == null) return;
        if ((t.value = UserProc.IsProcedureLiteral(t.expr)) != null) return;
        var type = Expr.TypeOf(t.expr);
        if (Type.IsEqual(type, Null.T, null)) return;
        if (!ProcType.Is(type))
            Error.ID(t.token, "default is not a procedure");
        else
            Error.ID(t.token, "default is not a procedure constant");
    }

    /**
     * If "types" is "false", only the surface syntax (name & method index) are
     * checked.  Otherwise, the method types and default values are checked too.
     */
    public static boolean IsEqual(Scope.T a, Scope.T b, Type.Assumption x, boolean types) {
        var as = a.iterator();
        var bs = b.iterator();
        while(as.hasNext() && bs.hasNext())
            if (!IsEqual((T)(as.next()), (T)(bs.next()), x, types)) return false;
        return !as.hasNext() && !bs.hasNext();
    }
    public static boolean IsEqual(T a, T b, Type.Assumption x, boolean types) {
        if (a == null || b == null) return false;
        if (!a.name.equals(b.name)) return false;
        if (a.override != b.override) return false;
        if (!types) return true;
        // now we'll do the harder type-based checks
        ResolveDefault(a);
        ResolveDefault(b);
        return Type.IsEqual(a.sig, b.sig, x) && a.value == b.value;
    }

    private static void Check(T t) {
        // TODO:
        // - Check and set sig if non-null
        // - Typecheck expr and resolve default if non-null
        // - Typecheck value if non-null
        //   - if value type is Null set value to null
        //   - else if value type is not a ProcType
        //     error "default is not a procedure"
        //   - else if value is a nested procedure
        //     error "default is a nested procedure"
        //   - else if value type is not compatible with sig
        //     error "default is incompatible with method type
        // For non‑override methods, the signature must be present and valid
        if (!t.override) {
            if (t.sig == null) {
                Error.Msg(t.token, "method signature missing");
                return;
            }
            t.sig = Type.Check(t.sig);
            if (!ProcType.Is(t.sig)) {
                Error.Msg(t.token, "method signature must be a procedure type");
            }
        } else {
            // Override methods should not have an explicit signature
            if (t.sig != null) {
                Error.Msg(t.token, "override method should not have a signature");
            }
        }

        // Process the default expression (if any)
        if (t.expr != null) {
            Expr.TypeCheck(t.expr);
            Type.T exprType = Expr.TypeOf(t.expr);

            // Default can be null
            if (Type.IsEqual(exprType, Null.T, null)) {
                t.value = null;
                return;
            }

            // Default must be a top‑level procedure constant
            Procedure.T proc = UserProc.IsProcedureLiteral(t.expr);
            if (proc == null) {
                Error.Msg(t.expr.token, "default must be a procedure constant or null");
                return;
            }

            // Nested procedures are not allowed as defaults
            if (Procedure.IsNested(proc)) {
                Error.Msg(t.expr.token, "default cannot be a nested procedure");
                return;
            }

            // Compatibility check with the method signature
            if (!t.override) {
                // Non‑override: use the explicit signature
                if (!ProcType.IsCompatible(t.sig, t.parent, proc.sig)) {
                    Error.Msg(t.expr.token, "default is incompatible with method type");
                }
            } else {
                // Override: retrieve the parent method's signature
                Value.T parentMethodVal = ObjectType.LookUp(t.parent, t.name);
                if (parentMethodVal instanceof Method.T parentMethod) {
                    Type.T parentSig = parentMethod.sig;
                    if (!ProcType.IsCompatible(parentSig, t.parent, proc.sig)) {
                        Error.Msg(t.expr.token, "override method default is incompatible with parent method type");
                    }
                } else {
                    // Should have been caught in ObjectType.Check
                    Error.Msg(t.token, "no method to override");
                }

            }

            t.value = proc;
        } else {
            // No default expression → method is null by default
            t.value = null;
        }
    }

    private static Type.T TypeOf(T t) {
        return t.sig;
    }

    private static int AddFPTag(T t, TypeFP.FPInfo x) {
        var tag = t.override ? "OVERRIDE " : "METHOD ";
        Value.FPStart(t, x, tag, false);
        if (t.value != null) {
            x.buf.append(" := ");
            Expr.GenFPLiteral(t.expr, x.buf);
        }
        return t.override ? 0 : 1;
    }

    private static Type.Stripped.T FPType(T t) {
        return t.override ? null : Type.Strip(t.sig);
    }

    private static void Print(T t, java.io.PrintStream ps) {
        ps.print(t.name + ":");
        Type.Print(t.sig, ps, true);
        ps.print("=");
        if (t.value == null) ps.print("null");
        else Value.Print(t.value, ps);
    }
}
