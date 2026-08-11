/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */
package Mips;

import java.util.*;

import Translate.Temp;
import Translate.Temp.*;
import Translate.Tree.*;
import Translate.Tree.Exp.*;
import Translate.Tree.Stm.*;

/**
 * MIPS o32 stack frame and calling convention.
 *
 * <p>Supports target {@code mips} (Linux/SPIM). All symbols have no prefix.
 *
 * <p>Frame layout ($sp-relative; $fp/$s8 serves as frame pointer):
 * <pre>
 *  old $sp+N  incoming stack args (formals beyond 4 regs), growing up
 *  old $sp+0  first InFrame formal (if any)
 *  old $sp-4  saved $ra            high slot (closest to old $sp)
 *  old $sp-8  saved $fp
 *  old $sp-12 saved $s7
 *  ...         callee-save spill slots ($s6..$s0), growing down
 *  old $sp - framesize             new $sp (16-byte aligned)
 *  $sp+0..    outgoing arg area (at least 4 words, even if unused)
 * </pre>
 *
 * <p>Register roles:
 * <ul>
 *   <li>Arguments:    $a0–$a3 (in order); remainder on stack
 *   <li>Return value: $v0
 *   <li>Static chain: $v0 (reused before a nested call; caller loads before jal)
 *   <li>Return addr:  $ra (written by jal; callee-save)
 *   <li>Frame ptr:    $fp/$s8 (callee-save)
 *   <li>Callee-saves: $s0–$s7, $fp, $ra
 *   <li>Caller-saves: $t0–$t9, $v0, $v1
 * </ul>
 */
public class Frame extends Translate.Frame {
    public Translate.Frame newFrame(String name, boolean hasParent, boolean hasChildren) {
        Frame f = new Frame(name, hasParent ? this : null);
        if (hasParent) {
            if (hasChildren)
                // inner frames must access my link in memory
                f.link = f.allocLocal(wordSize);
            else
                // no inner frames so my link can be in a register
                f.link = f.allocLocal(new Temp("_link"));
        } else
            f.link = null;
        return f;
    }

    Access link;
    public Access link() { return link; }

    static final int wordSize = 4;

    public Frame() {
        super(null, wordSize, null);
    }

    private Frame(String n, Translate.Frame parent) {
        super(Temp.getLabel(n), wordSize, parent);
    }

    public class InFrame extends Access {
        public final int offset;
        public final int size;
        protected InFrame(int o, int s) {
            offset = o;
            size = s;
        }
        public Exp exp(Exp fp) {
            return new MEM(fp, new Exp.CONST(offset), size);
        }
        public String toString() {
            return "FP+" + offset;
        }
        @Override
        public Frame frame() { return Frame.this; }
    }
    public class InReg extends Access {
        public final Temp temp;
        protected InReg(Temp t) {
            temp = t;
        }
        public Exp exp(Exp fp) {
            return new TEMP(temp);
        }
        public String toString() {
            return temp.toString();
        }
        @Override
        public Frame frame() { return Frame.this; }
    }

    private int formalSize = 0;
    public Access allocFormal(int size) {
        size = (size + wordSize - 1) / wordSize * wordSize;
        Access formal = new InFrame(formalSize, size);
        formals.add(formal);
        formalSize += size;
        return formal;
    }
    public Access allocFormal(Temp t) {
        Access formal = new InReg(t);
        formals.add(formal);
        formalSize += wordSize;
        return formal;
    }

    private int localSize = 0;
    public Access allocLocal(int size) {
        size = (size + wordSize - 1) / wordSize * wordSize;
        localSize += size;
        return new InFrame(-localSize, size);
    }
    public Access allocLocal(Temp t) {
        return new InReg(t);
    }

    static final Temp ZERO = new Temp("$0"); // zero reg
    static final Temp AT = new Temp("$at"); // reserved for assembler
    static final Temp V0 = new Temp("$v0"); // function result
    static final Temp V1 = new Temp("$v1"); // second function result
    static final Temp A0 = new Temp("$a0"); // argument1
    static final Temp A1 = new Temp("$a1"); // argument2
    static final Temp A2 = new Temp("$a2"); // argument3
    static final Temp A3 = new Temp("$a3"); // argument4
    static final Temp T0 = new Temp("$t0"); // caller-saved
    static final Temp T1 = new Temp("$t1");
    static final Temp T2 = new Temp("$t2");
    static final Temp T3 = new Temp("$t3");
    static final Temp T4 = new Temp("$t4");
    static final Temp T5 = new Temp("$t5");
    static final Temp T6 = new Temp("$t6");
    static final Temp T7 = new Temp("$t7");
    static final Temp S0 = new Temp("$s0"); // callee-saved
    static final Temp S1 = new Temp("$s1");
    static final Temp S2 = new Temp("$s2");
    static final Temp S3 = new Temp("$s3");
    static final Temp S4 = new Temp("$s4");
    static final Temp S5 = new Temp("$s5");
    static final Temp S6 = new Temp("$s6");
    static final Temp S7 = new Temp("$s7");
    static final Temp T8 = new Temp("$t8"); // caller-saved
    static final Temp T9 = new Temp("$t9");
    static final Temp K0 = new Temp("$k0"); // reserved for OS kernel
    static final Temp K1 = new Temp("$k1"); // reserved for OS kernel
    static final Temp GP = new Temp("$gp"); // pointer to global area
    static final Temp SP = new Temp("$sp"); // stack pointer
    static final Temp FP = new Temp("$fp"); // callee-save (frame pointer)
    static final Temp RA = new Temp("$ra"); // return address

    // Register lists: must not overlap and must include every register that
    // might show up in code
    static final Temp[]
    // registers dedicated to special purposes
            specialRegs = { ZERO, AT, K0, K1, GP, SP },
            // registers to pass outgoing arguments
            argRegs = { A0, A1, A2, A3 },
            // registers that a callee must preserve for its caller
            calleeSaves = { S0, S1, S2, S3, S4, S5, S6, S7, FP, RA },
            // registers that a callee may use without preserving
            callerSaves = { T0, T1, T2, T3, T4, T5, T6, T7, T8, T9, V0, V1 };

    private static Temp[] registers =
        new Temp[callerSaves.length + calleeSaves.length + argRegs.length
            + specialRegs.length];
    static {
        int i = 0;
        for (Temp t : callerSaves)
            registers[i++] = t;
        for (Temp t : calleeSaves)
            registers[i++] = t;
        for (Temp t : argRegs)
            registers[i++] = t;
        for (Temp t : specialRegs)
            registers[i++] = t;
    }

    public Temp[] registers() {
        return registers;
    }

    @Override
    public Exp FP() {
        return new TEMP(FP);
    }

    private Temp RV = null;
    public Exp RV() {
        if (RV == null)
            RV = V0;
        return new TEMP(RV);
    }

    public Translate.Tree.Exp external(String s) {
        return new Translate.Tree.Exp.NAME(Temp.getLabel("_" + s));
    }

    public String string(Label lab, String s) {
        String result = "\t.data\n\t.align 2\n" + lab + ":";
        for (byte b : s.getBytes()) result += "\n\t.byte " + b;
        result += "\n\t.byte 0";
        return result;
    }

    public String record(Label lab, int size) {
        String result = "\t.data\n\t.align 2\n" + lab + ":";
        while (--size >= 0) result += "\n\t.byte 0";
        return result;
    }

    public String dope(Label lab, Label payload, int... dims) {
        String result = "\t.data\n\t.align 2\n" + lab + ":";
        result += "\n\t.word " + payload;
        for (int d : dims) result += "\n\t.word " + d;
        return result;
    }

    public String vtable(Label lab, Collection<Label> values) {
        String result = "\t.data\n\t.align 2\n" + lab + ":";
        for (Label l : values) {
            result += "\n\t.word ";
            result += (l == null) ? "0" : l;
        }
        return result;
    }

    public String switchtable(Label lab,
                              int[] values,
                              Label[] labels) {
        String result = "\t.data\n\t.align 2\n" + lab + ":";
        for (int i = 0; i < values.length; i++) {
            result += "\n\t.word " + values[i];
            result += "\n\t.word " + labels[i];
        }
        return result.toString();
    }

    private static final Label badPtr = new Label();
    public Label badPtr() { return badPtr; }

    private static final Label badSub = new Label();
    public Label badSub() { return badSub; }

    // Registers defined by a call
    static Temp[] callDefs = new Temp[1 + argRegs.length + callerSaves.length];
    static {
        int i = 0;
        callDefs[i++] = RA;
        for (Temp t : argRegs)
            callDefs[i++] = t;
        for (Temp t : callerSaves)
            callDefs[i++] = t;
    }

    /**
     * Prepends IR moves to shuffle incoming arguments to their formal homes.
     *
     * <p>Called after IR generation, before canonicalisation. Arguments are
     * passed in $a0–$a3 (in order); further arguments arrive on the stack at
     * {@code [fp+offset]}. For each formal, a MOVE is emitted from the actual
     * (argument register or stack slot) to the formal's home (InFrame or InReg).
     *
     * <p>The static link (if present) is saved first: the caller places it in
     * $v0 before the call and we move it to {@code link}'s home here.
     */
    public void procEntryExit1(List<Stm> body) {
        LinkedList<Stm> prologue = new LinkedList<>();
        int argStackUsed = 0;
        int argRegUsed = 0;
        for (Access a : formals) {
            if (a instanceof InFrame af) {
                assert argStackUsed == af.offset;
                for (int k = 0; k < af.size; k += wordSize) {
                    if (argRegUsed < argRegs.length) {
                        Temp argReg = argRegs[argRegUsed++];
                        prologue.add(new MOVE(new MEM(new TEMP(FP),
                                                      new CONST(argStackUsed),
                                                      wordSize),
                                              new TEMP(argReg)));
                    }
                    argStackUsed += wordSize;
                }
            } else if (a instanceof InReg ar) {
                if (argRegUsed < Frame.argRegs.length) {
                    Temp argReg = argRegs[argRegUsed++];
                    prologue.add(new MOVE(new TEMP(ar.temp),
                                         new TEMP(argReg)));
                } else {
                    prologue.add(new MOVE(new TEMP(ar.temp),
                                         new MEM(new TEMP(FP),
                                                 new CONST(argStackUsed),
                                                 wordSize)));
                }
                argStackUsed += wordSize;
            } else assert false;
        }
        if (link != null)
            prologue.addFirst(new MOVE(link.exp(FP()), new TEMP(V0)));
        body.addAll(0, prologue);
    }

    private static Temp[] T(Temp... a) {
        return a;
    }

    private static Assem.Instr.OPER OPER(String a, Temp[] d, Temp[] s) {
        return new Assem.Instr.OPER(a, d, s);
    }

    private static Assem.Instr.OPER OPER(String a) {
        return OPER(a, T(), T());
    }

    public Codegen codegen() {
        return new Codegen(this);
    }

    // Registers live on return
    private Temp[] returnSink = specialRegs;
    public void procEntryExit2(List<Assem.Instr> insns) {
        if (RV != null) {
            returnSink = new Temp[specialRegs.length + 1];
            int i = 0;
            for (Temp t : specialRegs)
                returnSink[i++] = t;
            returnSink[i] = RV;
        }
        insns.add(OPER("#\treturnSink", T(), returnSink));
    }

    // High-water mark of outgoing stack-argument bytes across all call sites.
    public int maxArgStackUsed = 0;

    /**
     * Wraps the instruction list with prologue and epilogue.
     *
     * <p>Callee-save registers are spilled into the frame at conventional
     * offsets just below the old $sp: $ra at the highest slot, then $fp,
     * then $s7..$s0 at successively lower addresses.
     *
     * <p>Prologue:
     * <pre>
     *   .text; name: name.framesize=N
     *   subu  $sp, name.framesize     // allocate frame (if framesize != 0)
     *   sw    $ra, (framesize-4)($sp) // callee-save spills, high-to-low
     *   sw    $fp, (framesize-8)($sp)
     *   sw    $sN, ...($sp)
     * </pre>
     * Epilogue (mirror image):
     * <pre>
     *   lw    $s0, ...($sp)           // callee-save restores, low-to-high
     *   ...
     *   lw    $ra, (framesize-4)($sp)
     *   addu  $sp, name.framesize     // deallocate frame (if framesize != 0)
     *   jr    $ra
     * </pre>
     */
    public void procEntryExit3(List<Assem.Instr> insns, Temp.Map map) {
        int framesize = 0;
        framesize += maxArgStackUsed;
        framesize += localSize;

        HashSet<Temp> defs = new HashSet<Temp>();
        for (Assem.Instr insn : insns) {
            for (Temp t : insn.def)
                defs.add(map.get(t));
        }
        for (Temp t : calleeSaves)
            if (defs.contains(t))
                framesize += wordSize;

        // Build prologue in natural order, then prepend to insns in one shot.
        // Pre-compute per-register offsets (RA→S0, conventional high-to-low).
        LinkedHashMap<Temp, Integer> saveSlots = new LinkedHashMap<>();
        int o = -localSize;
        for (int i = calleeSaves.length - 1; i >= 0; i--) {
            Temp t = calleeSaves[i];
            if (defs.contains(t)) {
                o -= wordSize;
                saveSlots.put(t, o);
            }
        }

        LinkedList<Assem.Instr> prologue = new LinkedList<>();
        if (isGlobal)
            prologue.add(OPER("\t.globl " + name));
        prologue.add(OPER("\t.text\n" + name + ":\n" + name + ".framesize=" + framesize));
        if (framesize != 0)
            prologue.add(OPER("\tsubu $sp " + name + ".framesize", T(SP), T(SP)));
        // Emit saves in conventional order: RA first (highest slot), S0 last.
        for (int i = calleeSaves.length - 1; i >= 0; i--) {
            Temp t = calleeSaves[i];
            if (defs.contains(t))
                prologue.add(OPER("\tsw `s0 " + saveSlots.get(t) + "+" + name + ".framesize($sp)", T(), T(t, SP)));
        }
        insns.addAll(0, prologue);

        // Epilogue: restore in forward order (S0 first, RA last).
        for (Temp t : calleeSaves)
            if (defs.contains(t))
                insns.add(OPER("\tlw `d0 " + saveSlots.get(t) + "+" + name + ".framesize($sp)", T(t), T(SP)));
        if (framesize != 0)
            insns.add(OPER("\taddu $sp " + name + ".framesize", T(SP), T(SP)));
        insns.add(OPER("\tjr $ra", T(), returnSink));
    }
}
