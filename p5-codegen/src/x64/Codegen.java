/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */
package x64;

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
import java.math.BigInteger;
import java.util.*;

public final class Codegen implements Frame.CodeGen {
    final Frame frame;
    Codegen(Frame f) {
        frame = f;
    }

    private List<Instr> insns;
    @Override
    public List<Instr> apply(List<Stm> stms) {
        insns = new LinkedList<>();
        for (Stm stm : stms) visit(stm);
        return insns;
    }

    static Instr MOVE(Temp d, Temp s) {
        return new Instr.MOVE("\tmovq `s0,`d0", d, s);
    }

    private static Temp[] T(Temp... a) {
        return a;
    }

    static Instr OPER(String a, Temp[] d, Temp[] s, Label... j) {
        return new Instr.OPER("\t" + a, d, s, j);
    }

    private void visit(Stm stm) {
        switch (stm) {

        // ===== Stores =====

        // MOVE(MEM(Exp, Exp), Exp) — general store via base+index
        case MOVE(MEM(Exp l, Exp o, int size, boolean _, boolean _), Exp r) -> {
            // TODO: evaluate base, offset, and src; for size==8 emit movq src,(base,off);
            //       for smaller sizes stage src through %rax (use SUBRAX/STORE helpers).
            //
            // Consider adding specialised cases BEFORE this one to exploit richer
            // x86-64 addressing modes and generate fewer/shorter instructions:
            //   • When the offset is a CONST32: fold it directly into disp(base,idx)
            //     without materialising a register, e.g. movq src, 8(%rax,%rcx)
            //   • When the base is ADD(base, MUL(idx, CONST scale)) with a valid SIB
            //     scale (1/2/4/8): use the full SIB form disp(base,idx,scale) — check
            //     the SCALE helper.  Handle both ADD orderings (MUL on left or right).
            //   • When the base is NAME(label): the address is RIP-relative; no base
            //     register is needed — emit label+disp(%rip) directly.
            //   • When the src is a CONST32: you can avoid loading it into a temp and
            //     emit an immediate-to-memory form, e.g. movq $42, disp(%rax).
            
            
            if (o instanceof CONST(long c) && CONST32(c)) {
                // ---------- offset is 32-bit ----------
                if (l instanceof NAME(Label lab)) {
                    // RIP-relative store: label+disp(%rip)
                    if (size == 8 && r instanceof CONST(long val) && CONST32(val)) {
                        insns.add(OPER("movq $" + val + "," + lab + "+" + c + "(%rip)", T(), T()));
                    } else {
                        Temp src = visit(r);
                        if (size == 8) {
                            insns.add(OPER("movq `s0," + lab + "+" + c + "(%rip)", T(), T(src)));
                        } else {
                            insns.add(MOVE(Frame.RAX, src));
                            insns.add(OPER(STORE(size) + " " + SUBRAX(size) + "," + lab + "+" + c + "(%rip)",
                                        T(), T(Frame.RAX)));
                        }
                    }
                    return;  // done with this case
                }

                // detect if the base is an ADD that can be encoded in a scaled index addressing mode, e.g.
                //   base + idx*scale + offset
                if (l instanceof ADD add) {
                    Exp left = add.left();
                    Exp right = add.right();
                    long scale = 1;
                    // Check for a scaled index on either side of the ADD: a MUL with a CONST scale that is valid for SIB encoding.
                    Exp base = null, index = null;
                    if (left instanceof MUL mul && mul.right() instanceof CONST(long sc) && SCALE(sc)) {
                        index = mul.left();
                        scale = sc;
                        base = right;
                    } else if (right instanceof MUL mul && mul.right() instanceof CONST(long sc) && SCALE(sc)) {
                        index = mul.left();
                        scale = sc;
                        base = left;
                    } else {
                        // No scaled index pattern; treat the whole left side as the base and right as the index (with scale 1).
                        base = left;
                        index = right;
                    }

                    Temp baseTemp = visit(base);
                    Temp idxTemp = visit(index);
                    if (size == 8 && r instanceof CONST(long val) && CONST32(val)) {
                        insns.add(OPER("movq $" + val + "," + c + "(`s0,`s1," + scale + ")",
                                    T(), T(baseTemp, idxTemp)));
                    } else {
                        Temp src = visit(r);
                        if (size == 8) {
                            insns.add(OPER("movq `s0," + c + "(`s1,`s2," + scale + ")",
                                        T(), T(src, baseTemp, idxTemp)));
                        } else {
                            insns.add(MOVE(Frame.RAX, src));
                            insns.add(OPER(STORE(size) + " " + SUBRAX(size) + "," + c + "(`s0,`s1," + scale + ")",
                                        T(), T(baseTemp, idxTemp, Frame.RAX)));
                        }
                    }
                    return;
                }

                // base + const offset
                Temp baseTemp = visit(l);
                if (size == 8 && r instanceof CONST(long val) && CONST32(val)) {
                    insns.add(OPER("movq $" + val + "," + c + "(`s0)", T(), T(baseTemp)));
                } else {
                    Temp src = visit(r);
                    if (size == 8) {
                        insns.add(OPER("movq `s0," + c + "(`s1)", T(), T(src, baseTemp)));
                    } else {
                        insns.add(MOVE(Frame.RAX, src));
                        insns.add(OPER(STORE(size) + " " + SUBRAX(size) + "," + c + "(`s0)",
                                    T(), T(baseTemp, Frame.RAX)));
                    }
                }
                return;
            }

            // ---------- regular case ----------
            Temp base = visit(l);
            Temp off = visit(o);
            Temp src = visit(r);

            if (size == 8) {
                insns.add(OPER("movq `s0,(`s1,`s2)", T(), T(src, base, off)));
            } else {
                insns.add(MOVE(Frame.RAX, src));
                String storeOp = STORE(size);
                String subReg = SUBRAX(size);
                insns.add(OPER(storeOp + " " + subReg + ",(`s0,`s1)", T(), T(base, off, Frame.RAX)));
            }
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

        // ===== JUMP =====
        case JUMP(NAME(Label l), Label[] targets) -> {
            insns.add(OPER("jmp " + l, T(), T(), targets));
        }
        case JUMP(Exp e, Label[] targets) -> {
            insns.add(OPER("jmp *`s0", T(), T(visit(e)), targets));
        }

        // ===== CJUMP — Exp vs Exp =====
        // General register-register comparison.
        // Consider adding specialised cases BEFORE each of these:
        //   • When the right operand is a CONST32: cmpq can take an immediate directly,
        //     so add a CJUMP(String,Exp,long,...) overload and dispatch to it — no need
        //     to materialise a register for the constant.
        //   • When the left operand is a CONST (and right is Exp): cmpq cannot take an
        //     immediate on the left, but you can swap operands if you reverse the
        //     comparison direction (e.g. BLT(c,r) → BGT(r,c)).
        case BEQ(Exp l, Exp r, Label t, Label f) -> CJUMP("je",  l, r, t, f);
        case BNE(Exp l, Exp r, Label t, Label f) -> CJUMP("jne", l, r, t, f);
        case BLT(Exp l, Exp r, Label t, Label f) -> CJUMP("jl",  l, r, t, f);
        case BGT(Exp l, Exp r, Label t, Label f) -> CJUMP("jg",  l, r, t, f);
        case BLE(Exp l, Exp r, Label t, Label f) -> CJUMP("jle", l, r, t, f);
        case BGE(Exp l, Exp r, Label t, Label f) -> CJUMP("jge", l, r, t, f);

        // ===== LABEL =====
        case LABEL(Label l) -> {
            insns.add(new Instr.LABEL(l + ":", l));
        }

        case SEQ _ -> throw new Error("canonical trees should have no SEQ");
        }
    }

    // Compare-and-branch: cmpq sets flags as (left - right); jcc tests them.
    private void CJUMP(String op, Exp l, Exp r, Label t, Label f) {
        // TODO: evaluate both operands; emit cmpq to set flags (note AT&T operand order:
        //       cmpq src,dst computes dst−src); then emit the conditional jump op
        //       targeting t (j0), with f as the fall-through (j1).

        // Optimisation opportunities:
        //   • Right operand is a CONST32 → use cmpq with an immediate, no register needed.
        if (r instanceof CONST(long c) && CONST32(c)) {
            Temp left = visit(l);
            insns.add(OPER("cmpq $" + c + ",`s0", T(), T(left)));
            insns.add(OPER(op + " " + t, T(), T(), t, f));
            return;
        }
        // Optimisation opportunities:
        //   • Left operand is a CONST32 and right is not → swap and reverse condition
        if (l instanceof CONST(long c) && CONST32(c) && !(r instanceof CONST)) {
            String revOp = switch (op) {
                case "je"  -> "je";
                case "jne" -> "jne";
                case "jl"  -> "jg";
                case "jg"  -> "jl";
                case "jle" -> "jge";
                case "jge" -> "jle";
                default -> throw new Error("unknown condition: " + op);
            };
            Temp right = visit(r);
            insns.add(OPER("cmpq $" + c + ",`s0", T(), T(right)));
            insns.add(OPER(revOp + " " + t, T(), T(), t, f));
            return;
        }
        // General case: compare two registers.
        Temp left = visit(l), right = visit(r);
        insns.add(OPER("cmpq `s1,`s0", T(), T(left, right)));
        insns.add(OPER(op + " " + t, T(), T(), t, f));
    
    }

    public Temp visit(Exp exp) {
        return switch (exp) {

        case CONST(long c) -> {
            // Consider specialising BEFORE this case:
            //   • CONST(0) → xorq `d0,`d0 clears the register without encoding a
            //     constant in the instruction stream (smaller encoding, no immediate).
            //   • When c fits in 32 bits (CONST32): movq $c,`d0 suffices — movabsq
            //     is only needed for full 64-bit values that don't fit sign-extended.
            Temp d = new Temp();
            insns.add(OPER("movabsq $" + c + ",`d0", T(d), T()));
            yield d;
        }

        case NAME(Label l) -> {
            Temp d = new Temp();
            insns.add(OPER("leaq " + l + "(%rip),`d0", T(d), T()));
            yield d;
        }

        case TEMP(Temp t) -> t;

        // BINOP(Exp, Exp)
        // Consider adding specialised cases BEFORE each of these:
        //   • When the rhs (or lhs for commutative ops) is a CONST32: use the immediate
        //     form via a BINOP(String,Exp,long) overload — no register for the constant.
        //   • For ADD specifically: leaq can compute base+const or base+idx*scale in
        //     one instruction without touching flags — see the BINOP TODO for details.
        //   • For SLL/SRA/SRL: when the count is a CONST8, use a SHIFTI immediate form
        //     instead of loading the count into %cl (see the SHIFT helper).
        //   • For MUL/DIV/DIVU: when the rhs is a power of 2, strength-reduce to a
        //     shift (use the shift helper to get the log2 count).
        case ADD (Exp l, Exp r) -> BINOP("addq",  l, r);
        case SUB (Exp l, Exp r) -> BINOP("subq",  l, r);
        case AND (Exp l, Exp r) -> BINOP("andq",  l, r);
        case OR  (Exp l, Exp r) -> BINOP("orq",   l, r);
        case XOR (Exp l, Exp r) -> BINOP("xorq",  l, r);
        case MUL (Exp l, Exp r) -> BINOP("imulq", l, r);

        // Variable shifts — count must be in %cl
        case SLL (Exp l, Exp r) -> SHIFT("salq", l, r);
        case SRA (Exp l, Exp r) -> SHIFT("sarq", l, r);
        case SRL (Exp l, Exp r) -> SHIFT("shrq", l, r);

        // Division/modulo via idivq/divq — uses %rdx:%rax
        case DIV (Exp l, Exp r) -> DIV("idivq", l, r, true,  true);
        case MOD (Exp l, Exp r) -> DIV("idivq", l, r, true,  false);
        case DIVU(Exp l, Exp r) -> DIV("divq",  l, r, false, true);
        case MODU(Exp l, Exp r) -> DIV("divq",  l, r, false, false);

        // NOR — synthesize as NOT(OR)
        case NOR (Exp l, Exp r) -> {
            Temp d = BINOP("orq", l, r);
            insns.add(OPER("notq `d0", T(d), T(d)));
            yield d;
        }

        // ===== Loads =====
        // MEM(base, idx) — general register-offset load
        case MEM(Exp e, Exp o, int size, boolean signed, boolean _) -> {
            // TODO: evaluate base and offset; emit a sized load using LOAD(size,signed)
            //       with addressing mode (base,off); yield the destination temp.
            //
            // Consider adding specialised cases BEFORE this one:
            //   • When the offset is a CONST32: fold it into disp(base) — one operand
            //     fewer and a shorter encoding, e.g. movq 8(%rax),`d0.
            //   • When the base is ADD(base, MUL(idx, CONST scale)) with a valid SIB
            //     scale: use disp(base,idx,scale) — check the SCALE helper.
            //     Handle both ADD orderings (MUL on left or right).
            //   • When the base is ADD(base, idx) and offset is CONST32: use the
            //     two-register form disp(base,idx) (implicit scale 1).
            //   • When the base is NAME(label): RIP-relative load with no base register,
            //     e.g. movq label+offset(%rip),`d0.

            // Offset is a 32-bit constant — try to fold into addressing mode.
            if (o instanceof CONST(long c) && CONST32(c)) {
                // 1. RIP-relative load: base is NAME(label) with no index, 
                // e.g. movq label+offset(%rip),`d0
                if (e instanceof NAME(Label lab)) {
                    Temp dst = new Temp();
                    insns.add(OPER(LOAD(size, signed) + " " + lab + "+" + c + "(%rip),`d0",
                                T(dst), T()));
                    yield dst;
                }

                // 2. Scaled index: base is an ADD with a MUL of index and CONST scale on either side, e.g.
                //    base + idx*scale + offset
                if (e instanceof ADD add) {
                    Exp left = add.left(), right = add.right();
                    long scale = 1;
                    Exp base = null, index = null;
                    if (left instanceof MUL mul && mul.right() instanceof CONST(long sc) && SCALE(sc)) {
                        index = mul.left();
                        scale = sc;
                        base = right;
                    } else if (right instanceof MUL mul && mul.right() instanceof CONST(long sc) && SCALE(sc)) {
                        index = mul.left();
                        scale = sc;
                        base = left;
                    } else {
                        base = left;
                        index = right;            
                    }

                    Temp baseTemp = visit(base);
                    Temp idxTemp = visit(index);
                    Temp dst = new Temp();
                    insns.add(OPER(LOAD(size, signed) + " " + c + "(`s0,`s1," + scale + "),`d0",
                                T(dst), T(baseTemp, idxTemp)));
                    yield dst;
                }

                // 3. Normal base + constant offset
                Temp baseTemp = visit(e);
                Temp dst = new Temp();
                insns.add(OPER(LOAD(size, signed) + " " + c + "(`s0),`d0",
                            T(dst), T(baseTemp)));
                yield dst;
            }

            // General path: offset is not a constant, or cannot be folded
            Temp base = visit(e);
            Temp off = visit(o);    
            Temp dst = new Temp();
            insns.add(OPER(LOAD(size, signed) + " (`s0,`s1),`d0", T(dst), T(base, off)));
            yield dst;
        }

        case CALL(Exp func, Exp link, Exp[] args) -> {
            String op;
            LinkedList<Temp> uses = new LinkedList<>();
            if (func instanceof NAME(Label label)) {
                // CALL(NAME, ...)
                op = "call " + label;
            } else {
                // CALL(Exp, ...)
                uses.add(visit(func));
                op = "call *`s0";
            }
            if (link instanceof CONST(long c)) {
                assert c == 0;
            } else {
                insns.add(MOVE(Frame.R10, visit(link)));
                uses.add(Frame.R10);
            }
            int argStackUsed = 0;
            int argRegUsed = 0;
            for (Exp arg: args) {
                if (arg instanceof MEM(Exp e, CONST(long offset),
                                       int size, boolean _, boolean struct)
                    && struct) {
                    Temp s0 = visit(e);
                    for (int k = 0; k < size; k += frame.wordSize) {
                        if (argRegUsed < Frame.argRegs.length) {
                            Temp argReg = Frame.argRegs[argRegUsed++];
                            visit(new MOVE(new TEMP(argReg),
                                           new MEM(new TEMP(s0),
                                                   new CONST(offset + k),
                                                   frame.wordSize)));
                            uses.add(argReg);
                        } else {
                            visit(new MOVE(new MEM(new TEMP(Frame.RSP),
                                                   new CONST(argStackUsed),
                                                   frame.wordSize),
                                           new MEM(new TEMP(s0),
                                                   new CONST(offset + k),
                                                   frame.wordSize)));
                        }
                        argStackUsed += frame.wordSize;
                    }
                } else {
                    if (argRegUsed < Frame.argRegs.length) {
                        Temp argReg = Frame.argRegs[argRegUsed++];
                        visit(new MOVE(new TEMP(argReg), arg));
                        uses.add(argReg);
                    } else {
                        visit(new MOVE(new MEM(new TEMP(Frame.RSP),
                                               new CONST(argStackUsed),
                                               frame.wordSize),
                                       arg));
                    }
                    argStackUsed += frame.wordSize;
                }
            }
            if (argStackUsed > frame.maxArgStackUsed)
                frame.maxArgStackUsed = argStackUsed;
            frame.hasCall = true;
            insns.add(OPER(op, Frame.callDefs, uses.toArray(T())));
            yield Frame.RAX;
        }
        case ESEQ _ -> throw new Error("canonical trees should have no ESEQ");
        };
    }

    // BINOP with register rhs:   movq l,d ; op r,d
    private Temp BINOP(String op, Exp l, Exp r) {
        // TODO: evaluate l and r; copy l into a fresh dst temp (x86-64 is 2-address);
        //       emit op with r as source and dst as both src and dest; return dst.
        //
        // Also consider adding a BINOP(String,Exp,long) overload for immediate operands,
        // and dispatching to it from visit(Exp) when the rhs (or, for commutative ops,
        // lhs) is a CONST32.  This avoids materialising a register for the constant.
        //
        // For ADD in visit(Exp) specifically, consider whether leaq can be used instead
        // of addq: it computes the same address arithmetic but does not modify flags,
        // and can fold a constant offset or a scaled index (base+idx*scale) in one
        // instruction — look at the LEA instruction and the SCALE helper.

        // ---------- optimization for ADD ----------
        if (op.equals("addq")) {
            // 1. Scaled index: one operand is an ADD of base and a scaled index, e.g. base + idx*scale
            if (l instanceof MUL mul && mul.right() instanceof CONST(long sc) && SCALE(sc)) {
                Temp idx  = visit(mul.left());
                Temp base = visit(r);
                Temp dst  = new Temp();
                insns.add(OPER("leaq (`s0,`s1," + sc + "),`d0", T(dst), T(base, idx)));
                return dst;
            }
            if (r instanceof MUL mul && mul.right() instanceof CONST(long sc) && SCALE(sc)) {
                Temp base = visit(l);
                Temp idx  = visit(mul.left());
                Temp dst  = new Temp();
                insns.add(OPER("leaq (`s0,`s1," + sc + "),`d0", T(dst), T(base, idx)));
                return dst;
            }

            // 2. Immediate offset: one operand is a constant, e.g. base + offset
            if (r instanceof CONST(long c) && CONST32(c)) {
                Temp base = visit(l);
                Temp dst  = new Temp();
                insns.add(OPER("leaq " + c + "(`s0),`d0", T(dst), T(base)));
                return dst;
            }
            // Left constant (ADD is commutative)
            if (l instanceof CONST(long c) && CONST32(c)) {
                Temp base = visit(r);
                Temp dst  = new Temp();
                insns.add(OPER("leaq " + c + "(`s0),`d0", T(dst), T(base)));
                return dst;
            }
        }

        // ---------- if right operand is a 32-bit immediate ----------
        if (r instanceof CONST(long c) && CONST32(c)) {
            Temp left = visit(l);
            Temp dst  = new Temp();
            insns.add(MOVE(dst, left));
            insns.add(OPER(op + " $" + c + ",`d0", T(dst), T(dst)));
            return dst;
        }

        // ---------- if left operand is a 32-bit immediate and operation is commutative ----------
        if ((op.equals("addq") || op.equals("andq") || op.equals("orq") ||
            op.equals("xorq") || op.equals("imulq")) &&
            l instanceof CONST(long c) && CONST32(c)) {
            Temp right = visit(r);
            Temp dst   = new Temp();
            insns.add(MOVE(dst, right));              // 注意：2-address，dst 初始化为右值
            insns.add(OPER(op + " $" + c + ",`d0", T(dst), T(dst)));
            return dst;
        }

        // ---------- general register path ----------
        Temp left = visit(l);
        Temp right = visit(r);
        Temp dst = new Temp();
        insns.add(MOVE(dst, left));
        insns.add(OPER(op + " `s0,`d0", T(dst), T(right, dst)));
        return dst;
    }        

    // Variable shift — x86-64 requires the count in %cl
    private Temp SHIFT(String op, Exp l, Exp r) {
        Temp left = visit(l), count = visit(r), dst = new Temp();
        insns.add(MOVE(dst, left));
        insns.add(MOVE(Frame.RCX, count));
        insns.add(OPER(op + " %cl,`d0", T(dst), T(dst, Frame.RCX)));
        return dst;
    }

    // Division/modulo:
    //   movq  l,%rax
    //   cqto  (signed)        | xorq %rdx,%rdx (unsigned)
    //   idivq r               | divq r
    //   movq  %rax,d   (DIV)  | movq %rdx,d  (MOD)
    private Temp DIV(String op, Exp l, Exp r, boolean signed, boolean quotient) {
        Temp left = visit(l), right = visit(r);
        insns.add(MOVE(Frame.RAX, left));
        if (signed) {
            insns.add(OPER("cqto", T(Frame.RDX), T(Frame.RAX)));
        } else {
            insns.add(OPER("xorq `d0,`d0", T(Frame.RDX), T()));
        }
        insns.add(OPER(op + " `s0",
                       T(Frame.RAX, Frame.RDX),
                       T(right, Frame.RAX, Frame.RDX)));
        Temp dst = new Temp();
        insns.add(MOVE(dst, quotient ? Frame.RAX : Frame.RDX));
        return dst;
    }

    static int shift(long i) {
        int shift = 0;
        if ((i > 1) && ((i & (i - 1)) == 0)) {
            while (i > 1) {
                shift += 1;
                i >>= 1;
            }
        }
        return shift;
    }

    static boolean CONST32(long i) {
        return BigInteger.valueOf(i).bitLength() < 32;
    }
    static boolean CONST8(long i) {
        return BigInteger.valueOf(i).bitLength() < 8;
    }

    // Valid SIB scale factors for x86-64 disp(base, index, scale) addressing.
    static boolean SCALE(long s) {
        return s == 1 || s == 2 || s == 4 || s == 8;
    }

    // Mnemonic for a sized store.
    static String STORE(int size) {
        switch (size) {
        case 1: return "movb";
        case 2: return "movw";
        case 4: return "movl";
        case 8: return "movq";
        }
        throw new Error("bad size: " + size);
    }

    // Sub-register name of %rax for a given size — used as a literal operand
    // in sized stores after staging the source value through %rax.
    static String SUBRAX(int size) {
        switch (size) {
        case 1: return "%al";
        case 2: return "%ax";
        case 4: return "%eax";
        case 8: return "%rax";
        }
        throw new Error("bad size: " + size);
    }

    // Sign- or zero-extending load into a 64-bit destination register.
    static String LOAD(int size, boolean signed) {
        if (signed) {
            switch (size) {
            case 1: return "movsbq";
            case 2: return "movswq";
            case 4: return "movslq";
            case 8: return "movq";
            }
        } else {
            switch (size) {
            case 1: return "movzbq";
            case 2: return "movzwq";
            case 4: return "movslq";  // sign-extends; unsigned 4-byte would need %eXX
            case 8: return "movq";
            }
        }
        throw new Error("bad size: " + size);
    }
}
