/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.translate.values;

import Translate.Frag;
import Translate.Frame;
import Translate.Temp;
import Translate.Temp.Label;
import java.util.HashMap;
import java.util.Map;
import mojo.misc.Error;
import mojo.misc.Target;
import mojo.translate.Tree;
import static mojo.translate.Tree.CONST;
import static mojo.translate.Tree.MEM;
import static mojo.translate.Tree.MOVE;
import static mojo.translate.Tree.NAME;
import mojo.translate.exprs.Expr;
import mojo.translate.stmts.AssignStmt;
import mojo.translate.types.ArrayType;
import mojo.translate.types.Type;
import mojo.translate.types.TypeFP;

public abstract class Variable extends mojo.semant.values.Variable {
    static {
        Value.Methods(T.class,
                      (t,e) -> Load((T)t,e),
                      (t) -> Declare((T)t),
                      (t) -> LangInit((T)t),
                      (t) -> UserInit((T)t),
                      null,
                      null,
                      Value::Self,
                      (t,x) -> AddFPTag((T)t,x),
                      t -> Type.Strip(TypeOf((T)t)));
    }

    private static Tree.Exp Load(T t, Expr.T e) {
        assert e != null;
        return LoadLValue(t);
    }

    private static boolean Declare(T t) {
        int size = t.type.bytes;
        Type.Compile(t.type);
        if (t.indirect) size = Target.Addr.bytes();
        // declare the actual variable
        if (t.external) {
            // external
        } else if (t.imported) {
            // imported
        } else if (t.global) {
            // global
            Label l = Temp.getLabel(Value.GlobalName(t, true, true));
            Module.frags.add(new Frag.Data(Procedure.record(l, size)));
            if (t.initZero) t.initDone = true;
        } else if (t.formal == null) {
            // simple local variable
            var d = ArrayType.OpenDepth(t.type);
            if (d > 0)
                // it's an open array local introduced by a with statement
                size = (d + 1) * Target.Word.bytes();
            DeclareLocal(t, size);
        } else if (t.indirect) {
            // formal passed by reference => param is an address
            DeclareFormal(t, Target.Addr.bytes());
        } else {
            // simple parameter
            DeclareFormal(t, size);
        }
        return true;
    }

    private static final Map<T,Frame.Access> accesses = new HashMap<>();

    private static void DeclareLocal(T v, int size) {
        if (v.up_level || v.needsAddress)
            accesses.put(v, Procedure.allocLocal(size));
        else
            accesses.put(v, Procedure.allocLocal(new Temp(Value.GlobalName(v, true, true))));
    }

    private static void DeclareFormal(T v, int size) {
        if (v.up_level || v.needsAddress)
            accesses.put(v, Procedure.allocFormal(size));
        else
            accesses.put(v, Procedure.allocFormal(new Temp(Value.GlobalName(v, true, true))));
    }

    private static Tree.Stm LangInit(T t) {
        if (t.imported || t.external) {
            t.initDone = true;
            return null;
        } else if (t.formal != null) {
            var ref = Formal.RefOpenArray(t.formal);
            if (t.indirect && ref != null) {
                // a by-value open array
                t.initDone = true;
                return CopyOpenArray(t, ref);
            }
            // formal parameters don't need any further initialization
            t.initDone = true;
            return null;
        } else if (t.indirect && !t.global) {
            // WITH variable bound to a designator
            t.initDone = true;
            return null;
        }

        if (t.initDone) return null;

        // initialize the value
        if (t.init != null && !t.up_level && !t.imported) {
            // variable has a user specified init value and
            // isn't referenced by any nested procedures =>
            // try to avoid the language defined init and wait
            // until we get to the user defined
            // initialization.
            t.initPending = true;
            return null;
        } else
            return Type.InitValue(t.type, LoadLValue(t), false);
    }

    private static Tree.Stm CopyOpenArray(T t, Type.T ref) {
        if (ref == null) return null;
        Error.ID(t.token, "open array passed by value unimplemented");
        return null;
    }

    private static Tree.Stm UserInit(T t) {
        Tree.Stm stm = null;
        if (t.init != null && !t.initDone && !t.imported) {
            t.initPending = false;
            stm = AssignStmt.DoEmit(LoadLValue(t), t.type, t.init);
        }
        t.initDone = true;
        return stm;
    }

    public static Tree.Exp LoadLValue(T t) {
        t.used = true;
        Value.Declare(t);
        if (t.initPending) ForceInit(t);
        var a = accesses.get(t);
        if (a == null) {
            assert t.global;
            var addr = t.external
                ? Procedure.external(t.extName)
                : NAME(Temp.getLabel(Value.GlobalName(t, true, true)));
            return MEM(t.indirect ? MEM(addr) : addr, CONST(0), t.type);
        }
        var raw = Procedure.exp(a);
        if (t.indirect)
            return MEM(raw, CONST(0), t.type);
        if (raw instanceof Tree.Exp.MEM m)
            return MEM(m.exp(), m.offset(), t.type);
        return raw;
    }

    private static Tree.Stm ForceInit(T t) {
        t.initPending = false;
        return Type.InitValue(t.type, LoadLValue(t), false);
    }

    public static Tree.Stm SetLValue(T t, Tree.Exp e) {
        t.used = true;
        Value.Declare(t);
        if (t.initPending) t.initPending = false;
        Frame.Access a = accesses.get(t);
        Tree.Exp exp;
        if (a == null) {
            assert t.global;
            if (t.external)
                exp = Procedure.external(t.extName);
            else
                exp = NAME(Temp.getLabel(Value.GlobalName(t, true, true)));
        } else
            exp = Procedure.exp(a);
        assert t.indirect;
        return MOVE(MEM(exp, CONST(0), t.type), e);
    }

    private static int AddFPTag(T t, TypeFP.FPInfo x) {
        Value.FPStart(t, x, "VAR ", 0, true);
        return 1;
    }
}
