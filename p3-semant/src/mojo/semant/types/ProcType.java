/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.semant.types;


import java.util.LinkedList;
import java.util.List;
import mojo.misc.Error;
import mojo.misc.Scope;
import mojo.misc.TInt;
import mojo.misc.Target;
import mojo.semant.builtinTypes.ErrType;
import mojo.semant.values.Formal;
import mojo.semant.values.Value;

public abstract class ProcType extends mojo.absyn.types.ProcType {
    static {
        Type.Methods(T.class,
                     t -> Check((T)t),
                     (ts,x) -> EqualChk((T)ts[0],ts[1],x),
                     (a,b) -> Subtyper((T)a,b),
                     _ -> false,
                     _ -> false,
                     _ -> false,
                     _ -> false,
                     _ -> TInt.Zero,
                     _ -> TInt.MOne,
                     null,
                     (t,info) -> FPrint((T)t, info),
                     (t,ps) -> Print((T)t,ps));
    }

    public static Type.Stripped.T MethodSigAsProcSig(Type.T sig, Type.T objType) {
        var pMethod = Reduce(sig);
        if (pMethod == null) return ErrType.T;

        var formals = new LinkedList<Value.T>();
        // insert the "self" formal
        formals.add(Formal.NewBuiltin("_self_", objType));

        // copy the remaining formals
        for (var formal: pMethod.scope) {
            var f = Formal.Split(formal);
            formals.add(Formal.New(f.id(), f.mode(), f.type()));
        }
        return New(pMethod.token, formals, pMethod.result);
    }

    private static void Check(T p) {
        // TODO:
        // - if formals not null
        //   - push and set new closed scope
        //   - insert formals into scope
        //   - pop new scope
        if (p.formals != null && !p.formals.isEmpty()) {
            Scope.T paramScope = Scope.PushNewClosed();
            for (var formal : p.formals) {
                Scope.Insert(formal);
            }
            p.scope = paramScope;
        } else {
            p.scope = null;
        }
        Type.recursionDepth += 1;
        {
            p.bits = Target.Addr.size();
            p.bytes = Target.Addr.bytes();
            p.align = Target.Addr.bytes();
            p.checked = true;
            Scope.TypeCheck(p.scope, Value::TypeCheck, null);
            if (p.result != null) {
                p.result = Type.Check(p.result);
                if (ArrayType.IsOpen(p.result))
                    Error.Msg(p.token, "procedures may not return open arrays");
            }
        }
        Type.recursionDepth -= 1;
        if (p.scope != null) {
            Scope.PopNew();
        }

    }

    public static boolean IsCompatible(Type.T procSig, Type.T objectType, Type.T methodSig) {
        var p = Reduce(procSig); var q = Reduce(methodSig);
        if (p == null || q == null) return false;
        return p.formals.size() == q.formals.size() + 1
            && (p.result == null && q.result == null ||
                Type.IsEqual(p.result, q.result, null))
            && FirstArgOK(p.scope, objectType)
            && FormalsMatch(p.scope, q.scope, false, false, null);
    }

    private static boolean FirstArgOK(Scope.T s, Type.T t) {
        for (var v: s) {
            var f = Formal.Split(v);
            return f.mode() == Formal.Mode.VALUE
                && Type.IsSubtype(t, f.type());
        }
        return false;
    }

    private static boolean EqualChk(T a, Type.T tb, Type.Assumption x) {
        return tb instanceof T b
            && (a.result == null && b.result == null ||
                Type.IsEqual(a.result, b.result, x))
            && FormalsMatch(a.scope, b.scope, true, true, x);
    }

    private static boolean Subtyper(T a, Type.T t) {
        // TODO: A procedure type T is a subtype of another
        // procedure type U if they are the same except for
        // parameter names (see FormalsMatch).
        if (!(t instanceof T bProc)) return false;
        if (a.formals.size() != bProc.formals.size()) return false;
        if ((a.result == null) != (bProc.result == null)) return false;
        if (a.result != null && !Type.IsEqual(a.result, bProc.result, null)) return false;
        for (int i = 0; i < a.formals.size(); i++) {
            var fa = Formal.Split(a.formals.get(i));
            var fb = Formal.Split(bProc.formals.get(i));
            if (fa.mode() != fb.mode()) return false;
            if (!Type.IsEqual(fa.type(), fb.type(), null)) return false;
        }

        return true;
    }

    private static boolean FormalsMatch(Scope.T a, Scope.T b,
                                boolean strict, boolean useFirst, Type.Assumption x) {
        var as = a.iterator();
        var bs = b.iterator();
        if (!useFirst) {
            if (!as.hasNext()) return false;
            as.next();
        }
        while (as.hasNext() && bs.hasNext()) {
            var va = as.next();
            var vb = bs.next();
            var ia = Formal.Split(va);
            var ib = Formal.Split(vb);
            if (ia.mode() != ib.mode()) return false;
            if (!Type.IsEqual(ia.type(), ib.type(), x)) return false;
            if (strict && !ia.id().equals(ib.id())) return false;
        }
        return !as.hasNext() && !bs.hasNext();
    }

    private static T Reduce(Type.T t) {
        if (NamedType.Is(t)) t = Type.Strip(t);
        if (t instanceof T p) return p;
        return null;
    }

    public static boolean Is(Type.T t) {
        return Reduce(t) != null;
    }

    public static Type.T Result(Type.T t) {
        var p = Reduce(t);
        if (p != null) return p.result;
        return ErrType.T;
    }

    public static boolean LargeResult(Type.T t) {
        return Type.IsStructured(t);
    }

    public static int NFormals(Type.T t) {
        var p = Reduce(t);
        if (p == null) return 0;
        var n = p.formals.size();
        if (p.result != null && LargeResult(Type.Strip(p.result)))
            n += 1; // large results are passed as an extra VAR parameter
        return n;
    }

    public static List<Value.T> Formals(Type.T t) {
        var p = Reduce(t);
        if (p != null) return p.formals;
        return null;
    }

    private static void FPrint(T p, TypeFP.FPInfo x) {
        x.buf.append("PROC(");

        /* count the nodes */
        var n = 0;
        if (p.formals != null)
            for (var v: p.formals) n += Value.AddFPTag(v, x);
        x.buf.append(")");
        if (p.result != null) { x.buf.append(" => ?"); n += 1; }

        x.nodes = new Type.T[n];
        n = 0;
        if (p.formals != null)
            for (var v: p.formals) n = Value.AddFPEdges(v, x, n);
        x.buf.append(')');
        if (p.result != null) { x.nodes[n] = p.result; /* n += 1; */ }
        // ESet.AddFPEdges(p.raises, x, n);
    }

    private static void Print(T p, java.io.PrintStream ps) {
        ps.print("(");
        if (p.scope == null) ps.print("");
        else {
            boolean first = true;
            for (var v : p.scope) {
                if (first) first = false; else ps.print("; ");
                Value.Print(v, ps);
            }
        }
        ps.print(")");
        if (p.result != null) {
            ps.print(":");
            Type.Print(p.result, ps, true);
        }
    }
}
