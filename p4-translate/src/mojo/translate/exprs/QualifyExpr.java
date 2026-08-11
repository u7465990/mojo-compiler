/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.translate.exprs;

import Translate.Temp;
import Translate.Temp.Label;
import Translate.Tree;
import java.util.HashMap;
import mojo.misc.Target;
import static mojo.translate.Tree.ADD;
import static mojo.translate.Tree.BEQ;
import static mojo.translate.Tree.CONST;
import static mojo.translate.Tree.ESEQ;
import static mojo.translate.Tree.LABEL;
import static mojo.translate.Tree.MEM;
import static mojo.translate.Tree.MOVE;
import static mojo.translate.Tree.NAME;
import static mojo.translate.Tree.SEQ;
import static mojo.translate.Tree.TEMP;
import mojo.translate.types.ObjectType;
import mojo.translate.types.Type;
import mojo.translate.values.Field;
import mojo.translate.values.Method;
import mojo.translate.values.Procedure;
import mojo.translate.values.Value;

public abstract class QualifyExpr extends mojo.semant.exprs.QualifyExpr {
    static {
        Expr.Methods(T.class,
                     t -> Compile((T)t),
                     Expr::NoBranch,
                     Expr::NoFPLiteral);
    }

    private static final HashMap<T,Temp> passObject = new HashMap<>();

    private static Tree.Exp Compile(T p) {
        assert p.expr.checked;
        assert p.value != null;
        var v = p.value;
        assert v != null;
        if (p.objType != null) {
            // lookup method of object type: T.m
            Type.Compile(p.objType);
            var m = Method.Split(v);
            assert !m.override();
            long x = ObjectType.MethodOffset(m.parent());
            return MEM(NAME(Temp.getLabel(Type.Name(p.objType))),
                       CONST(x + m.offset()));
        }
        var m = Method.Split(v);
        if (m != null) {
            // lookup method of object: o.m
            assert !m.override();
            // compile the target object reference
            var e = Expr.Compile(p.expr);
            // capture the target object reference in a temp
            Temp temp;
            Tree.Stm prep;
            if (e instanceof Tree.Exp.TEMP(var t)) {
                temp = t;
                prep = null;
            } else {
                temp = new Temp();
                prep = MOVE(TEMP(temp), e);
            }
            // note the target object reference for a subsequent call
            passObject.put(p, temp);
            // TODO: make sure to include prep!
            long mOffset = ObjectType.MethodOffset(m.parent()) + m.offset();
            Tree.Exp methodPtr = MEM(
                MEM(TEMP(temp),
                    CONST(-Target.Addr.bytes()),
                    Target.Addr.bytes(), false, false),
                CONST(mOffset),
                Target.Addr.bytes(), false, false
            );

            if (prep != null)
                return ESEQ(prep, methodPtr);
            else
                return methodPtr;
        }
        var f = Field.Split(v);
        if (f != null) {
            // lookup field of object: o.f
            var e = Expr.Compile(p.expr);
            if (ObjectType.Is(f.parent())) {
                // check for null
                Label badPtr = Procedure.badPtr();
                if (badPtr != null) {
                    Temp t = new Temp();
                    Label okPtr = new Label();
                    e = ESEQ(SEQ(MOVE(TEMP(t), e),
                                 BEQ(TEMP(t), CONST(0), badPtr, okPtr),
                                 LABEL(okPtr)),
                             TEMP(t));
                }
                // TODO
                long fieldOff = ObjectType.FieldOffset(f.parent()) + f.offset();
                Type.T fieldType = f.type();
                int size = fieldType.bytes;
                return MEM(e, CONST(fieldOff), size,
                        Type.IsSigned(fieldType),
                        Type.IsStructured(fieldType));

            }
        }
        return Value.Load(v, p);
    }

    public static Tree.Exp PassObject(Expr.T e) {
        if (e instanceof T p && passObject.get(p) instanceof Temp t)
            return TEMP(t);
        return null;
    }
}
