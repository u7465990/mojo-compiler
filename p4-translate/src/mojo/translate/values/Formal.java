/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.translate.values;

import Translate.Temp.Label;
import mojo.misc.Error;
import mojo.misc.Target;
import mojo.translate.Tree;
import static mojo.translate.Tree.ADD;
import static mojo.translate.Tree.BNE;
import static mojo.translate.Tree.CALL;
import static mojo.translate.Tree.CONST;
import static mojo.translate.Tree.ESEQ;
import static mojo.translate.Tree.EXP;
import static mojo.translate.Tree.Force;
import static mojo.translate.Tree.LABEL;
import static mojo.translate.Tree.MEM;
import static mojo.translate.Tree.MOVE;
import static mojo.translate.Tree.SEQ;
import mojo.translate.exprs.CheckExpr;
import mojo.translate.exprs.Expr;
import mojo.translate.types.ArrayType;
import mojo.translate.types.ObjectType;
import mojo.translate.types.ProcType;
import mojo.translate.types.RefType;
import mojo.translate.types.Type;
import mojo.translate.types.TypeFP;
import mojo.translate.types.UserProc;

public abstract class Formal extends mojo.semant.values.Formal {
    static {
        Value.Methods(T.class,
                      (t,_) -> Load((T)t),
                      (t) -> Value.Never((T)t),
                      (t) -> Compile((T)t),
                      (t) -> Value.NoInit((T)t),
                      null,
                      null,
                      Value::Self,
                      (t,x) -> AddFPTag((T)t,x),
                      t -> Type.Strip(TypeOf((T)t)));
    }

    private static Tree.Exp Load(T t) {
        Error.ID(t.token, "formal has no default value");
        return null;
    }

    private static Tree.Stm Compile(T t) {
        Type.Compile(t.tipe);
        Type.Compile(t.refType);
        return null;
    }

    public static void EmitDeclaration(Value.T formal, boolean types_only, boolean param) {
        var t = (T)formal;
        if (types_only) {
            var type = TypeOf(t);
            Type.Compile(type);
            Type.Compile(t.refType);
        }
    }

    public static Tree.Exp EmitArg(Value.T v, Expr.T actual, Expr.T proc) {
        var t = (T)v;
        if (Type.IsOrdinal(t.type)) return GenOrdinal(t, actual);
        if (ObjectType.Is(t.type) || RefType.Is(t.type)) return GenReference(t, actual);
        if (ProcType.Is(t.type)) return GenProcedure(t, actual, proc);
        if (ArrayType.Is(t.type)) return GenArray(t, actual);
        assert false;
        return null;
    }
    static Tree.Exp GenOrdinal(T t, Expr.T actual) {
        return switch (t.mode) {
        case VALUE -> CheckExpr.EmitChecks(actual, Type.Min(t.type), Type.Max(t.type));
        case VAR -> Expr.CompileAddress(actual);
        case READONLY -> {
            if (!Type.IsEqual(t.type, Expr.TypeOf(actual), null)) {
                yield GenCopy(t.type, CheckExpr.EmitChecks(actual, Type.Min(t.type), Type.Max(t.type)));
            } else if (Expr.IsDesignator(actual)) {
                yield Expr.CompileAddress(actual);
            } else // non-designator, same type
                yield GenCopy(t.type, Expr.Compile(actual));
        }};
    }
    static Tree.Exp GenReference(T t, Expr.T actual) {
        return switch(t.mode) {
        case VALUE -> Expr.Compile(actual);
        case VAR -> Expr.CompileAddress(actual);
        case READONLY -> {
            if (!Type.IsEqual(t.type, Expr.TypeOf(actual), null)) {
                yield GenCopy(t.type, Expr.Compile(actual));
            } else if (Expr.IsDesignator(actual)) {
                yield Expr.CompileAddress(actual);
            } else // non-designator, same type
                yield GenCopy(t.type, Expr.Compile(actual));
        }};
    }
    static Tree.Exp GenProcedure(T t, Expr.T actual, Expr.T proc) {
        return switch(t.mode) {
        case VALUE -> GenClosure(actual, proc);
        case VAR -> Expr.CompileAddress(actual);
        case READONLY ->
            Expr.IsDesignator(actual)
            ? Expr.CompileAddress(actual)
            : GenCopy(t.type, GenClosure(actual, proc));
        };
    }
    static Tree.Exp GenRecord(T t, Expr.T actual) {
        return switch(t.mode) {
        case VALUE -> Expr.Compile(actual);
        case VAR -> Expr.CompileAddress(actual);
        case READONLY -> {
            if (Expr.IsDesignator(actual) && Type.IsEqual(t.type, Expr.TypeOf(actual), null))
                yield Expr.CompileAddress(actual);
            yield GenCopy(t.type, Expr.Compile(actual));
        }
        };
    }
    static Tree.Exp GenSet(T t, Expr.T actual) {
        return switch (t.mode) {
        case VALUE -> Expr.Compile(actual);
        case VAR -> Expr.CompileAddress(actual);
        case READONLY -> {
            if (Expr.IsDesignator(actual) && Type.IsEqual(t.type, Expr.TypeOf(actual), null))
                yield Expr.CompileAddress(actual);
            yield GenCopy(t.type, Expr.Compile(actual));
        }
        };
    }
    static Tree.Exp GenArray(T t, Expr.T actual) {
        var t_actual = Expr.TypeOf(actual);
        return switch(t.mode) {
        case VALUE -> {
            var mem = ReshapeArray(t.type, t_actual, Expr.Compile(actual));
            if (ArrayType.OpenDepth(t.type) > 0)
                yield ADD(mem.exp(), mem.offset());
            yield mem;
        }
        case VAR -> {
            var mem = ReshapeArray(t.type, t_actual, Expr.Compile(actual));
            yield ADD(mem.exp(), mem.offset());
        }
        case READONLY -> {
            // This is tricky.  We never copy an array here, even if
            // it is a nondesignator.  The only possible nondesignator
            // arrays that can be passed READONLY are constants and
            // function results.  Neither can be aliased or changed,
            // so they behave as already copied.
            if (!Type.IsEqual(t.type, t_actual, null)) {
                var mem = ReshapeArray(t.type, t_actual, Expr.Compile(actual));
                yield ADD(mem.exp(), mem.offset());
            } else if (Expr.IsDesignator(actual)) {
                yield Expr.CompileAddress(actual);
            } else {
                yield Expr.Compile(actual);
            }
        }
        };
    }
    static Tree.Exp.MEM ReshapeArray(Type.T tlhs, Type.T trhs, Tree.Exp actual) {
        if (Type.IsEqual(tlhs, trhs, null))
            return (Tree.Exp.MEM) actual;
        int d_lhs = ArrayType.OpenDepth(tlhs);
        int d_rhs = ArrayType.OpenDepth(trhs);
        if (d_lhs == d_rhs)
            return (Tree.Exp.MEM) actual;

        // capture the actual
        var fa = Force((Tree.Exp.MEM) actual);
        var stm = fa.stm();
        var rhs = fa.exp();

        if (d_lhs > d_rhs) {
            // build a bigger dope vector
            var fv = Force(ArrayType.DeclareTemp(tlhs));
            stm = SEQ(stm, fv.stm());
            var lhs = fv.exp();
            // copy the data pointer
            stm = SEQ(stm, MOVE(MEM(lhs.exp(), lhs.offset()),
                                d_rhs > 0 ? rhs : ADD(rhs.exp(), rhs.offset())));
            // fill in the sizes
            for (int i = 0; i < d_lhs; i++) {
                int o = (i+1) * Target.Word.bytes();
                var b = ArrayType.Split(trhs);
                if (b.index() == null) {
                    stm = SEQ(stm,
                              MOVE(MEM(lhs.exp(), ADD(lhs.offset(), CONST(o))),
                                   MEM(rhs.exp(), ADD(rhs.offset(), CONST(o)))));
                } else {
                    stm = SEQ(stm,
                              MOVE(MEM(lhs.exp(), ADD(lhs.offset(), CONST(o))),
                                   CONST(Type.Number(b.index()))));
                }
                trhs = b.element();
            }
            // leave the result
            return MEM(ESEQ(stm, lhs.exp()), lhs.offset(), lhs.size());
        } else {
            assert d_lhs < d_rhs;
            // check some array bounds
            // don't build a smaller dope vector just reuse the existing one
            var t = ArrayType.OpenType(tlhs);
            Label badSub = Procedure.badSub();
            if (badSub != null)
                for (int i = d_lhs; i < d_rhs; i++) {
                    int o = (i+1) * Target.Word.bytes();
                    var b = ArrayType.Split(t);
                    Label ok = new Label();
                    stm = SEQ(stm,
                              BNE(MEM(rhs.exp(), ADD(rhs.offset(), CONST(o))),
                                  CONST(Type.Number(b.index())), badSub, ok),
                              LABEL(ok));
                    t = b.element();
                }
            // leave the old dope vector as the result
            if (d_lhs <= 0)
                return MEM(ESEQ(stm, MEM(rhs.exp(), rhs.offset())),
                           CONST(0), tlhs.bytes);
            return MEM(ESEQ(stm, rhs.exp()), rhs.offset(),
                       (d_lhs + 1) * Target.Word.bytes());
        }
    }
    public static Tree.Exp GenCopy(Type.T t, Tree.Exp actual) {
        var fv = Force(Procedure.allocTemp(t.bytes));
        var stm = fv.stm();
        var lhs = fv.exp();
        if (Type.IsStructured(t)) {
            var rhs = (Tree.Exp.MEM) actual;
            return ESEQ(SEQ(stm,
                            EXP(CALL(Procedure.external("memcpy"),
                                     ADD(lhs.exp(), lhs.offset()),
                                     ADD(rhs.exp(), rhs.offset()),
                                     CONST(t.bytes)))),
                        ADD(lhs.exp(), lhs.offset()));
        } else {
            return ESEQ(SEQ(stm, MOVE(lhs, actual)),
                        ADD(lhs.exp(), lhs.offset()));
        }
    }
    static Tree.Exp GenClosure(Expr.T actual, Expr.T proc) {
        var v = RequiresClosure(actual);
        if (v == null) return Expr.Compile(actual);
        // actual is a nested procedure literal passed by value
        if (IsExternalProcedure(proc)) {
            Error.Warn(actual.token, "passing nested procedure to external procedure");
        }
        // allocate space for the closure
        var fv = Force(Procedure.allocTemp(Procedure.CLOSURE_SIZE));
        var stm = fv.stm();
        var rhs = fv.exp();
        // and fill it in
        return ESEQ(SEQ(stm,
                        MOVE(MEM(rhs.exp(),
                                 ADD(rhs.offset(),
                                     CONST(Procedure.MARKER_OFFSET))),
                             CONST(-1)),
                        MOVE(MEM(rhs.exp(),
                                 ADD(rhs.offset(),
                                     CONST(Procedure.PROC_OFFSET))),
                             Expr.Compile(actual)),
                        MOVE(MEM(rhs.exp(),
                                 ADD(rhs.offset(),
                                     CONST(Procedure.LINK_OFFSET))),
                             Procedure.LoadStaticLink(v, proc))),
                    ADD(rhs.exp(), rhs.offset()));
    }

    static Procedure.T RequiresClosure(Expr.T e) {
        Procedure.T proc = UserProc.IsProcedureLiteral(e);
        if (Procedure.IsNested(proc)) return proc;
        return null;
    }

    static boolean IsExternalProcedure(Expr.T e) {
        Procedure.T proc = UserProc.IsProcedureLiteral(e);
        if (proc != null) return IsExternal(proc);
        return false;
    }

    private static int AddFPTag(T t, TypeFP.FPInfo x) {
        var tag = switch (t.mode) {
        case VALUE -> "VALUE ";
        case VAR -> "VAR ";
        case READONLY -> "READONLY ";
        };
        Value.FPStart(t, x, tag, 0, false);
        return 1;
    }
}
