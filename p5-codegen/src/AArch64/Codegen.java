/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */
package AArch64;

import Assem.Instr;
import Translate.Temp;
import Translate.Temp.Label;
import Translate.Tree.Exp;
import Translate.Tree.Exp.BINOP.*;
import Translate.Tree.Exp.CALL;
import Translate.Tree.Exp.CONST;
import Translate.Tree.Exp.ESEQ;
import Translate.Tree.Exp.MEM;
import Translate.Tree.Exp.NAME;
import Translate.Tree.Exp.TEMP;
import Translate.Tree.Stm;
import Translate.Tree.Stm.CJUMP.*;
import Translate.Tree.Stm.EXP;
import Translate.Tree.Stm.JUMP;
import Translate.Tree.Stm.LABEL;
import Translate.Tree.Stm.MOVE;
import Translate.Tree.Stm.SEQ;
import java.util.LinkedList;
import java.util.List;

public class Codegen implements Frame.CodeGen {
    private List<Instr> insns;
    final Frame frame;
    Codegen(Frame f) {
        frame = f;
    }

    @Override
    public List<Instr> apply(List<Stm> stms) {
        insns = new LinkedList<>();
        for (Stm stm : stms) visit(stm);
        return insns;
    }

    private void visit(Stm stm) {
        switch (stm) {
        case LABEL(Label l) -> {
            insns.add(new Instr.LABEL(l + ":", l));
        }

        // ===== JUMP =====
        case JUMP(NAME _, Label[] t) -> {
            insns.add(OPER("b `j0", T(), T(), t));
        }
        case JUMP(Exp e, Label[] t) -> {
            insns.add(OPER("br `s0", T(), T(visit(e)), t));
        }

        // ===== CJUMP =====
        // General register-register comparison.
        // Consider adding specialised cases BEFORE each of these:
        //   • When the right operand is a CONST12: cmp accepts an immediate directly —
        //     add a CJUMP(String,Exp,long,...) overload and dispatch to it, no register
        //     needed for the constant.
        //   • When the left operand is a CONST (and right is Exp): swap operands and
        //     reverse the condition (e.g. BLT(c,r) → BGT(r,c)) so the constant stays
        //     on the right where cmp can accept it.  Note: cmp xzr, #imm is invalid —
        //     when the left is zero/XZR always use the register-register form.
        case BEQ(Exp l, Exp r, Label t, Label f) -> CJUMP("beq", l, r, t, f);
        case BLT(Exp l, Exp r, Label t, Label f) -> CJUMP("blt", l, r, t, f);
        case BGT(Exp l, Exp r, Label t, Label f) -> CJUMP("bgt", l, r, t, f);
        case BNE(Exp l, Exp r, Label t, Label f) -> CJUMP("bne", l, r, t, f);
        case BLE(Exp l, Exp r, Label t, Label f) -> CJUMP("ble", l, r, t, f);
        case BGE(Exp l, Exp r, Label t, Label f) -> CJUMP("bge", l, r, t, f);

        // ===== Stores =====

        // MOVE(MEM(base, idx), src) — general store via base+index
        case MOVE(MEM(Exp l, Exp o, int size, boolean _, boolean _), Exp r) -> {
            // TODO: evaluate base, offset, and src; for size==wordSize emit str src, [base, off];
            //       for smaller sizes stage src through X9/w9 using STORE(size) mnemonic.
            //
            // Consider adding specialised cases BEFORE this one:
            //   • When the offset is a CONST: fold it into [base, #disp] — avoids
            //     materialising a register for the offset, e.g. str src, [x0, #8].
            //   • When the base is ADD(base, MUL(idx, CONST scale)) where scale is a
            //     power of 2: use the LSL shifted-register form [base, idx, LSL #k] —
            //     check the shift helper.  The case where offset is 0 is simpler; a
            //     non-zero offset requires an extra add to fold the displacement first.
        }

        // MOVE(Exp, Exp) — register-to-register
        // Consider adding MOVE(TEMP, MEM(...)) specialisations BEFORE this case to fold
        // common load shapes into a single instruction (e.g. MOVE(TEMP(t), MEM(base, CONST))
        // → a direct sized load), avoiding a separate visit of the MEM node.
        case MOVE(Exp l, Exp r) -> {
            insns.add(MOVE(visit(l), visit(r)));
        }

        // ===== EXP =====
        case EXP(Exp e) -> visit(e);

        case SEQ _ -> throw new Error("canonical trees should have no SEQ");

        }
    }

    private void CJUMP(String op, Exp l, Exp r, Label t, Label f) {
        // TODO: evaluate both operands; emit cmp s0, s1 to set flags;
        //       then emit the branch op targeting t (j0), with f as the fall-through (j1).
    }

    private Temp visit(Exp exp) {
        return switch(exp) {
        // ===== Loads =====
        // MEM(base, idx) — general register-offset load
        case MEM(Exp e, Exp o, int size, boolean signed, boolean _) -> {
            // TODO: evaluate base and offset; emit a sized load using LOAD(size,signed)
            //       as "LOAD d0, [base, off]"; for unsigned sub-word loads stage through
            //       X9/w9 (ldrb/ldrh into w9 then MOVE to the result temp); yield dest.
            //
            // Consider adding specialised cases BEFORE this one:
            //   • When the offset is a CONST: fold it into [base, #disp] — no register
            //     needed for the offset, e.g. ldr x0, [x1, #16].
            //   • When the base is ADD(base, MUL(idx, CONST scale)) where scale is a
            //     power of 2: use the LSL shifted-register form [base, idx, LSL #k].
            //     When offset is 0 this is a single instruction; a non-zero offset
            //     requires an extra add to fold the displacement.
            yield new Temp();
        }

        case TEMP(Temp t) -> t;

        // NAME — PC-relative address materialisation
        case NAME(Label l) -> {
            Temp d0 = new Temp();
            String ls = l.toString();
            insns.add(OPER("adrp `d0, " + frame.adrpOperand(ls), T(d0), T()));
            insns.add(OPER("add `d0, `d0, " + frame.addOperand(ls), T(d0), T(d0)));
            yield d0;
        }

        // General constant: decompose into 16-bit chunks via movz/movk
        // Consider adding a specialised case BEFORE this one:
        //   • CONST(0) — AArch64 provides a dedicated zero register (XZR / Frame.XZR);
        //     yield it directly with no instruction emitted at all.
        case CONST(long c) -> {
            Temp d0 = new Temp();
            loadConst(d0, c);
            yield d0;
        }

        case CALL(Exp func, Exp link, Exp[] args) -> {
            String op;
            LinkedList<Temp> uses = new LinkedList<>();
            if (func instanceof NAME(Label label)) {
                op = "bl " + label;
            } else {
                uses.add(visit(func));
                op = "blr `s0";
            }
            // Static link: caller places it in CHAIN (x10) before the call.
            if (link instanceof CONST(long value)) {
                assert value == 0;
            } else {
                insns.add(MOVE(Frame.CHAIN, visit(link)));
                uses.add(Frame.CHAIN);
            }
            // Pass arguments: first 8 in x0–x7, remainder on stack.
            int argStackUsed = 0;
            int argRegUsed = 0;
            for (Exp arg : args) {
                if (arg instanceof
                    MEM(Exp e, CONST(long offset), int size, boolean _, boolean struct)) {
                    if (size <= Frame.wordSize) {
                        if (argRegUsed < Frame.argRegs.length) {
                            Temp d0 = Frame.argRegs[argRegUsed++];
                            Temp s0 = struct
                                ? visit(new MEM(e, new CONST(offset), Frame.wordSize))
                                : visit(arg);
                            if (d0 != s0) insns.add(MOVE(d0, s0));
                            uses.add(d0);
                        } else {
                            String insn = String.format("str `s0 ,[`s1, %d]", argStackUsed);
                            insns.add(OPER(insn, T(), T(visit(arg), Frame.SP)));
                            argStackUsed += Frame.wordSize;
                        }
                    } else {
                        Temp s0 = visit(e);
                        for (int k = 0; k < size; k += Frame.wordSize) {
                            visit(new MOVE(new MEM(new TEMP(Frame.SP),
                                                   new CONST(argStackUsed),
                                                   Frame.wordSize),
                                           new MEM(new TEMP(s0),
                                                   new CONST(offset + k),
                                                   Frame.wordSize)));
                            argStackUsed += Frame.wordSize;
                        }
                    }
                } else {
                    if (argRegUsed < Frame.argRegs.length) {
                        Temp d0 = Frame.argRegs[argRegUsed];
                        insns.add(MOVE(d0, visit(arg)));
                        uses.add(d0);
                        argRegUsed++;
                    } else {
                        String insn = String.format("str `s0, [`s1, %d]", argStackUsed);
                        insns.add(OPER(insn, T(), T(visit(arg), Frame.SP)));
                        argStackUsed += Frame.wordSize;
                    }
                }
            }
            if (argStackUsed > frame.maxArgStackUsed)
                frame.maxArgStackUsed = argStackUsed;
            insns.add(OPER(op, Frame.callDefs, uses.toArray(T())));
            yield Frame.X0;
        }

        // ===== General register-register arithmetic =====
        // Consider adding specialised cases BEFORE each of these:
        //   • For ADD/SUB: when the rhs is a CONST12 immediate, use the immediate-operand
        //     form via the BINOP(String,Exp,long) overload — no register for the constant.
        //     For ADD, also handle a CONST on the left (commute it to the right).
        //   • For SLL/SRA/SRL: when the count is a CONST, use the immediate shift form
        //     (lsl/asr/lsr #k) via the BINOP(String,Exp,long) overload — avoids
        //     materialising a register for the count.
        //   • For MUL/DIV/DIVU: when the rhs is a power of 2, strength-reduce to a
        //     shift (use the shift helper); for MODU a power-of-2 divisor reduces to
        //     a bitwise AND with a mask.
        case ADD (Exp l, Exp r) -> BINOP("add",  l, r);
        case AND (Exp l, Exp r) -> BINOP("and",  l, r);
        case DIV (Exp l, Exp r) -> BINOP("sdiv", l, r);
        case DIVU(Exp l, Exp r) -> BINOP("udiv", l, r);
        case MUL (Exp l, Exp r) -> BINOP("mul",  l, r);
        case OR  (Exp l, Exp r) -> BINOP("orr",  l, r);
        case SLL (Exp l, Exp r) -> BINOP("lsl",  l, r);
        case SRA (Exp l, Exp r) -> BINOP("asr",  l, r);
        case SRL (Exp l, Exp r) -> BINOP("lsr",  l, r);
        case SUB (Exp l, Exp r) -> BINOP("sub",  l, r);
        case XOR (Exp l, Exp r) -> BINOP("eor",  l, r);

        // MOD: sdiv quotient, then msub to get remainder (dividend - quotient*divisor)
        case MOD (Exp l, Exp r) -> {
            Temp d0 = new Temp();
            Temp dividend = visit(l);
            Temp divisor = visit(r);
            insns.add(OPER("sdiv `d0, `s0, `s1", T(d0), T(dividend, divisor)));
            // operand 3 - operand 1 * operand 2
            insns.add(OPER("msub `d0, `s0, `s1, `s2", T(d0), T(d0, divisor, dividend)));
            yield d0;
        }

        // MODU: same as MOD but unsigned (udiv + msub)
        case MODU(Exp l, Exp r) -> {
            Temp d0 = new Temp();
            Temp dividend = visit(l);
            Temp divisor = visit(r);
            insns.add(OPER("udiv `d0, `s0, `s1", T(d0), T(dividend, divisor)));
            // operand 3 - operand 1 * operand 2
            insns.add(OPER("msub `d0, `s0, `s1, `s2", T(d0), T(d0, divisor, dividend)));
            yield d0;
        }

        // NOR: AArch64 has no nor; synthesize as mvn(orr(l,r))
        case NOR(Exp l, Exp r) -> {
            Temp d0 = new Temp();
            insns.add(OPER("orr `d0, `s0, `s1", T(d0), T(visit(l), visit(r))));
            insns.add(OPER("mvn `d0, `s0", T(d0), T(d0)));
            yield d0;
        }

        case ESEQ _ -> throw new Error("canonical trees should have no ESEQ");
        };
    }

    private void loadConst(Temp d, long c) {
        // Decompose into 16-bit chunks and use movz + movk sequence.
        // This works for any 64-bit value without literal pool (no text relocations).
        long[] chunk = { c & 0xFFFF, (c >>> 16) & 0xFFFF, (c >>> 32) & 0xFFFF, (c >>> 48) & 0xFFFF };
        boolean emitted = false;
        for (int i = 0; i < 4; i++) {
            if (!emitted) {
                insns.add(OPER("movz `d0, #" + chunk[i] + (i > 0 ? ", lsl #" + (i * 16) : ""), T(d), T()));
                emitted = true;
            } else if (chunk[i] != 0) {
                insns.add(OPER("movk `d0, #" + chunk[i] + ", lsl #" + (i * 16), T(d), T(d)));
            }
        }
        // c == 0 is handled by the caller (yields XZR), so emitted is always true here
    }

    private Temp BINOP(String op, Exp l, Exp r) {
        // TODO: evaluate l and r; AArch64 is 3-address, so emit op d0, s0, s1 into a fresh temp;
        //       no copy needed — just return the new destination temp.
        //
        // Also add a BINOP(String,Exp,long) overload for when the rhs is an immediate,
        // and dispatch to it from visit(Exp) for cases where the constant fits in a
        // 12-bit unsigned immediate (use CONST12).  ADD and SUB both accept this form.
        //
        // For MUL/DIV/DIVU in visit(Exp), consider strength-reducing by a power of 2:
        //   • MUL by 2^k → lsl #k   (use the shift helper)
        //   • DIV by 2^k → asr #k   (signed arithmetic shift right)
        //   • DIVU by 2^k → lsr #k  (logical shift right)
        //   • MODU by 2^k → and with mask (2^k − 1)
        return new Temp();
    }

    private static Temp[] T(Temp... a) {
        return a;
    }

    private static Instr OPER(String a, Temp[] d, Temp[] s, Label... j) {
        return new Instr.OPER("\t" + a, d, s, j);
    }

    private static Instr MOVE(Temp d, Temp s) {
        return new Instr.MOVE("\tmov `d0, `s0", d, s);
    }

    private static int shift(long i) {
        int shift = 0;
        if ((i > 1) && ((i & (i - 1)) == 0)) {
            while (i > 1) {
                shift += 1;
                i >>= 1;
            }
        }
        return shift;
    }

    // True if i fits in a 12-bit unsigned immediate (AArch64 add/sub/cmp imm12 range).
    private static boolean CONST12(long i) {
        return i >= 0 && i < 4096;
    }

    // Store mnemonic for a given size; sub-word stores need the source in a w-register (use X9/w9)
    private static String STORE(int size) {
        return switch (size) {
            case 1 -> "strb";
            case 2 -> "strh";
            case 4 -> "str";   // str w9, [...]
            case 8 -> "str";   // str x_reg, [...]
            default -> throw new Error("bad size: " + size);
        };
    }

    // Load mnemonic for a given size and sign.
    // Signed loads into x-registers (ldrsb/ldrsh/ldrsw/ldr) — use `d0` directly.
    // Unsigned sub-word loads (ldrb/ldrh) need a w-register dest — caller must stage through X9/w9.
    private static String LOAD(int size, boolean signed) {
        if (signed) {
            return switch (size) {
                case 1 -> "ldrsb";
                case 2 -> "ldrsh";
                case 4 -> "ldrsw";
                case 8 -> "ldr";
                default -> throw new Error("bad size: " + size);
            };
        } else {
            return switch (size) {
                case 1 -> "ldrb";
                case 2 -> "ldrh";
                case 4, 8 -> "ldr";
                default -> throw new Error("bad size: " + size);
            };
        }
    }
}
