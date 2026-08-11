/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */

package mojo.translate;

import java.util.Collection;

import Translate.Temp;
import Translate.Temp.Label;
import mojo.misc.TInt;
import mojo.misc.Target;
import mojo.translate.types.Type;

public interface Tree extends Translate.Tree {
    /* Tree-building helper methods */
    public static Tree.Exp.MEM MEM(Tree.Exp exp, Tree.Exp.CONST offset, Type.T type) {
        return new Tree.Exp.MEM(exp, offset, type.bytes, Type.IsSigned(type), Type.IsStructured(type));
    }
    public static Tree.Exp.MEM MEM(Tree.Exp exp, Tree.Exp.CONST offset, int bytes, boolean signed, boolean struct) {
        return new Tree.Exp.MEM(exp, offset, bytes, signed, struct);
    }
    public static Tree.Exp.MEM MEM(Tree.Exp exp, Tree.Exp.CONST offset, int bytes) {
        return new Tree.Exp.MEM(exp, offset, bytes, false, true);
    }
    public static Tree.Exp.MEM MEM(Tree.Exp exp, Tree.Exp.CONST offset) {
        return new Tree.Exp.MEM(exp, offset, Target.Word.bytes(), false, false);
    }
    public static Tree.Exp.MEM MEM(Tree.Exp exp) {
        return MEM(exp, CONST(0));
    }
    public static Tree.Exp TEMP(Temp temp) {
        return new Tree.Exp.TEMP(temp);
    }
    public static Tree.Exp ESEQ(Tree.Stm stm, Tree.Exp exp) {
        return (stm == null) ? exp : new Tree.Exp.ESEQ(stm, exp);
    }
    public static Tree.Exp NAME(Label label) {
        return new Tree.Exp.NAME(label);
    }
    public static Tree.Exp.CONST CONST(long value) {
        return new Tree.Exp.CONST(value);
    }
    public static Tree.Exp.CONST CONST(TInt.T value) {
        assert TInt.BitLength(value) < Target.Int.size();
        return CONST(TInt.ToLong(value));
    }
    public static Tree.Exp CALL(Tree.Exp f, Tree.Exp l, Collection<Tree.Exp> args) {
        assert f != null;
        return new Tree.Exp.CALL(f, l, args.toArray(Tree.Exp[]::new));
    }
    public static Tree.Exp CALL(Tree.Exp f, Tree.Exp...a) {
        assert f != null;
        return new Tree.Exp.CALL(f, CONST(0), a);
    }

    public static Tree.Exp.CONST ADD(Tree.Exp.CONST l, Tree.Exp.CONST r) {
        return CONST(l.value() + r.value());
    }
    public static Tree.Exp ADD(Tree.Exp l, Tree.Exp r) {
        if (l instanceof Tree.Exp.CONST(long c) && c == 0) return r;
        if (r instanceof Tree.Exp.CONST(long c) && c == 0) return l;
        return new Tree.Exp.BINOP.ADD(l, r);
    }

    public static Tree.Exp AND(Tree.Exp l, Tree.Exp r) {
        return new Tree.Exp.BINOP.AND(l, r);
    }

    public static Tree.Exp DIV(Tree.Exp l, Tree.Exp r) {
        return new Tree.Exp.BINOP.DIV(l, r);
    }

    public static Tree.Exp MOD(Tree.Exp l, Tree.Exp r) {
        return new Tree.Exp.BINOP.MOD(l, r);
    }

    public static Tree.Exp.CONST MUL(Tree.Exp.CONST l, Tree.Exp.CONST r) {
        return CONST(l.value() * r.value());
    }
    public static Tree.Exp MUL(Tree.Exp l, Tree.Exp r) {
        if (l instanceof Tree.Exp.CONST(long c) && c == 1) return r;
        if (r instanceof Tree.Exp.CONST(long c) && c == 1) return l;
        return new Tree.Exp.BINOP.MUL(l, r);
    }

    public static Tree.Exp OR(Tree.Exp l, Tree.Exp r) {
        return new Tree.Exp.BINOP.OR(l, r);
    }

    public static Tree.Exp SLL(Tree.Exp l, Tree.Exp r) {
        return new Tree.Exp.BINOP.SLL(l, r);
    }

    public static Tree.Exp SRA(Tree.Exp l, Tree.Exp r) {
        return new Tree.Exp.BINOP.SRA(l, r);
    }

    public static Tree.Exp SRL(Tree.Exp l, Tree.Exp r) {
        return new Tree.Exp.BINOP.SRL(l, r);
    }

    public static Tree.Exp SUB(Tree.Exp l, Tree.Exp r) {
        return new Tree.Exp.BINOP.SUB(l, r);
    }

    public static Tree.Exp XOR(Tree.Exp l, Tree.Exp r) {
        return new Tree.Exp.BINOP.XOR(l, r);
    }

    public static Tree.Exp NOR(Tree.Exp l, Tree.Exp r) {
        return new Tree.Exp.BINOP.NOR(l, r);
    }

    public static Tree.Stm SEQ(Tree.Stm l, Tree.Stm r) {
        if (l == null) return r;
        if (r == null) return l;
        return new Tree.Stm.SEQ(l, r);
    }

    public static Tree.Stm SEQ(Tree.Stm... a) {
        Tree.Stm stm = null;
        for (var s : a)
            stm = SEQ(stm, s);
        return stm;
    }

    public static Tree.Stm LABEL(Label label) {
        if (label == null) return null;
        return new Tree.Stm.LABEL(label);
    }

    public static Tree.Stm JUMP(Label target) {
        return target == null ? null : new Tree.Stm.JUMP(target);
    }

    public static Tree.Stm JUMP(Tree.Exp exp, Label[] targets) {
        return new Tree.Stm.JUMP(exp, targets);
    }

    public static Tree.Stm MOVE(Tree.Exp d, Tree.Exp s) {
        return new Tree.Stm.MOVE(d, s);
    }

    public static Tree.Stm EXP(Tree.Exp exp) {
        return new Tree.Stm.EXP(exp);
    }

    public static Tree.Stm BEQ(Tree.Exp l, Tree.Exp r, Label t, Label f) {
        return new Tree.Stm.CJUMP.BEQ(l, r, t, f);
    }

    public static Tree.Stm BGE(Tree.Exp l, Tree.Exp r, Label t, Label f) {
        return new Tree.Stm.CJUMP.BGE(l, r, t, f);
    }

    public static Tree.Stm BGT(Tree.Exp l, Tree.Exp r, Label t, Label f) {
        return new Tree.Stm.CJUMP.BGT(l, r, t, f);
    }

    public static Tree.Stm BLE(Tree.Exp l, Tree.Exp r, Label t, Label f) {
        return new Tree.Stm.CJUMP.BLE(l, r, t, f);
    }

    public static Tree.Stm BLT(Tree.Exp l, Tree.Exp r, Label t, Label f) {
        return new Tree.Stm.CJUMP.BLT(l, r, t, f);
    }

    public static Tree.Stm BNE(Tree.Exp l, Tree.Exp r, Label t, Label f) {
        return new Tree.Stm.CJUMP.BNE(l, r, t, f);
    }

    public static record Forced(Tree.Stm stm, Tree.Exp.MEM exp){}
    public static Forced Force(Tree.Exp.MEM a) {
        if (a.exp() instanceof Tree.Exp.TEMP) return new Forced(null, a);
        Temp t = new Temp();
        return new Forced(MOVE(TEMP(t), a.exp()), a.build(new Tree.Exp[]{TEMP(t)}));
    }
}
