/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.semant.values;

import mojo.misc.Error;
import mojo.misc.Scope;
import mojo.semant.exprs.Expr;
import mojo.semant.types.ArrayType;
import mojo.semant.types.Type;
import mojo.semant.types.TypeFP;
import mojo.semant.builtinTypes.ErrType;

public abstract class Field extends mojo.absyn.values.Field {
    static {
        Value.Methods(T.class,
                      t -> Check((T)t),
                      t -> TypeOf((T)t),
                      Value::NoExpr,
                      Value::NoType,
                      Value::Self,
                      (t,x) -> AddFPTag((T)t,x),
                      t -> Type.Strip(TypeOf((T)t)),
                      (t,ps) -> Print((T)t,ps));
    }

    public static boolean Is(Value.T v) {
        return v instanceof T;
    }

    public record Info(String name, int offset, Type.T parent, Type.T type, Expr.T dfault){}
    public static Info Split(Value.T v) {
        if (!(v instanceof T p)) return null;
        return new Info(p.name, p.offset, p.parent, p.type, null);
    }

    public static void SetOffset(Value.T v, int offset) {
        if (!(v instanceof T p)) return;
        p.offset = offset;
    }

    /**
     * If "types" is "false", only the surface syntax (name & field index) are
     * checked.  Otherwise, the field types and default values are checked too.
     */
    public static boolean IsEqual(Scope.T a, Scope.T b, Type.Assumption x, boolean types) {
        var as = a.iterator();
        var bs = b.iterator();
        while(as.hasNext() && bs.hasNext())
            if (!IsEqual((T)(as.next()), (T)(bs.next()), x, types)) return false;
        return !as.hasNext() && !bs.hasNext();
    }
    public static boolean IsEqual(T a, T b, Type.Assumption x, boolean types) {
        if (a == null || b == null || !a.name.equals(b.name)) return false;
        if (!types) return true;
        return Type.IsEqual(TypeOf(a), TypeOf(b), x);
    }

    private static Type.T TypeOf(T t) {
        if (t.type != null) return t.type;
        if (t.tipe == null) return t.type = Expr.TypeOf(t.expr);
        return t.tipe;
    }

    private static void Check(T t) {
        // TODO: Check and set type
        // errors:
        //    - "empty field" if type is empty
        //    - "fields may not be open arrays" if type is open array
        // Determine the field's type
        Type.T fieldType;
        if (t.tipe != null) {
            fieldType = Type.Check(t.tipe);
        } else {
            // Type inferred from initializer expression (should be checked earlier)
            fieldType = Expr.TypeOf(t.expr);
            if (fieldType == null) {
                Error.Msg(t.token, "cannot infer type of field");
                t.type = ErrType.T;
                return;
            }
        }

        // Error: empty field type
        if (Type.IsEmpty(fieldType)) {
            Error.Msg(t.token, "empty field");
        }

        // Error: fields may not be open arrays
        if (ArrayType.IsOpen(fieldType)) {
            Error.Msg(t.token, "fields may not be open arrays");
        }

        t.type = Type.Strip(fieldType);
    }

    private static int AddFPTag(T t, TypeFP.FPInfo x) {
        Value.FPStart(t, x, "FIELD ", false);
        return 1;
    }

    private static void Print(T t, java.io.PrintStream ps) {
        ps.print(t.name + ":");
        Type.Print(t.type, ps, true);
    }
}
