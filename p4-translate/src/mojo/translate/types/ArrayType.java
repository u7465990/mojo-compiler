/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.translate.types;

import Translate.Temp;
import Translate.Temp.Label;
import mojo.misc.Target;
import mojo.misc.TInt;
import mojo.translate.Tree;
import static mojo.translate.Tree.ADD;
import static mojo.translate.Tree.BGE;
import static mojo.translate.Tree.BLT;
import static mojo.translate.Tree.CONST;
import static mojo.translate.Tree.Force;
import static mojo.translate.Tree.LABEL;
import static mojo.translate.Tree.MEM;
import static mojo.translate.Tree.MOVE;
import static mojo.translate.Tree.MUL;
import static mojo.translate.Tree.SEQ;
import static mojo.translate.Tree.TEMP;
import static mojo.translate.Tree.JUMP;
import mojo.translate.values.Procedure;

public abstract class ArrayType extends mojo.semant.types.ArrayType {
    private static void Compile(T p) {
        Type.Compile(p.index);
        Type.Compile(p.element);
    }

    private static Tree.Stm GenInit(T p, Tree.Exp lvalue, boolean zeroed) {
        assert p.index == null;
        return InitOpen(p, lvalue, zeroed);
    }

    private static Tree.Stm InitOpen(T t, Tree.Exp lvalue, boolean zeroed) {
        // TODO: generate code to initialize each element of
        // the open array having the given lvalue and type, using InitValue
        // for each element.

        var p = Reduce(t);
        int depth = OpenDepth(p);
        int eltBytes = EltPack(p) / Target.Byte;
        new Temp(); new Temp();
        if (zeroed) {
            Tree.Stm testInit = Type.InitValue(p.element,
                MEM(CONST(0), CONST(0), eltBytes, Type.IsSigned(p.element), Type.IsStructured(p.element)),
                false);   
            if (testInit == null) {
                return null;   
            }
            
        }


        Tree.Exp base;
        if (lvalue instanceof Tree.Exp.MEM mem) {
            base = mem.exp();
        } else {
            base = lvalue;
        }

        Temp dataPtr = new Temp();
        Temp total = new Temp();
        Temp i = new Temp();

        Label test = new Temp.Label();
        Label body = new Temp.Label();
        Label done = new Temp.Label();

        Tree.Stm stm = MOVE(TEMP(dataPtr),
                                MEM(base, CONST(0), Target.Addr.bytes(), false, true));


        
        stm = SEQ(stm, MOVE(TEMP(total), CONST(1)));
        for (int d = 0; d < depth; d++) {
            int off = Target.Addr.bytes() + d * Target.Int.bytes();
            stm = SEQ(stm, MOVE(TEMP(total),
                                MUL(TEMP(total),
                                    MEM(base, CONST(off), Target.Int.bytes(), false, true))));
        }

        stm = SEQ(stm, MOVE(TEMP(i), CONST(0)));

        Tree.Stm initElem = Type.InitValue(p.element,
                MEM(ADD(TEMP(dataPtr), MUL(TEMP(i), CONST(eltBytes))),
                    CONST(0), eltBytes,
                    Type.IsSigned(p.element), Type.IsStructured(p.element)),
                false);

        Tree.Stm loopBody = SEQ(initElem,
                                MOVE(TEMP(i), ADD(TEMP(i), CONST(1))),
                                JUMP(test));

        Tree.Stm loop = SEQ(LABEL(test),
                            BGE(TEMP(i), TEMP(total), done, body),
                            LABEL(body),
                            loopBody,
                            LABEL(done));

        return SEQ(stm, loop);
    }

    /*
     * Given "&a" and "x",
     * generate code to compute "&a[x]".
     */
    public static Tree.Exp GenIndex(Type.T t, Tree.Exp.MEM a, Tree.Exp x) {
        var p = Reduce(t);
        if (p == null) return null;
        int sz = EltPack(p) / Target.Byte;
        Type.T te = p.element;
        return MEM(ADD(a.exp(), MUL(x, CONST(sz))),
                   a.offset(), sz, Type.IsSigned(te), Type.IsStructured(te));
    }

    /*
     * If 't' is an open array, declare and return a temporary to hold its
     * dope vector, otherwise abort.
     */
    public static Tree.Exp.MEM DeclareTemp(Type.T t) {
        var p = Reduce(t);
        assert p != null && p.index == null;
        return Procedure.allocTemp(Target.Addr.bytes() + OpenDepth(p) * Target.Int.bytes());
    }

    private static int hash(T p) {
        if (p.index == null)
            return 23 * OpenDepth(p) + 37 * EltPack(p);
        return 23 * TInt.ToInt(Type.Number(p.index)) + 29 * EltPack(p);
    }

    private static void FPrint(T p, TypeFP.FPInfo x) {
        if (p.index != null) {
            x.tag = "ARRAY";
            x.nodes = new Type.T[]{p.index, p.element};
        } else {
            x.tag = "OPENARRAY";
            x.nodes = new Type.T[]{p.element};
        }
    }

    static {
        Type.Methods(T.class,
                     t -> Compile((T)t),
                     (t,e,z) -> GenInit((T)t,e,z),
                     t -> hash((T)t),
                     (t,info) -> FPrint((T)t, info));
    }
}
