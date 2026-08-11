/* Copyright (C) 1997-2025, Antony L Hosking.
 * All rights reserved.  */
package x64;

import java.util.*;

import Translate.Temp;
import Translate.Temp.Label;
import Translate.Tree.Exp;
import Translate.Tree.Exp.CONST;
import Translate.Tree.Exp.MEM;
import Translate.Tree.Exp.TEMP;
import Translate.Tree.Stm;
import Translate.Tree.Stm.MOVE;

/**
 * x86-64 stack frame and calling convention (System V AMD64 ABI).
 *
 * <p>Supports targets:
 * <ul>
 *   <li>{@code x64-osx} — macOS: {@code globalPrefix="_"}, gcc cross-compiled
 *       with {@code --target=x86_64-apple-macos}
 *   <li>{@code x64} — Linux: {@code globalPrefix=""}, native gcc
 * </ul>
 *
 * <p>Frame layout (rbp-relative):
 * <pre>
 *  rbp+16+N  incoming stack args (formals beyond 6 regs), growing up
 *  rbp+16    first InFrame formal (if any)
 *  rbp+8     return address          pushed by call / popped by ret
 *  rbp+0     saved rbp               pushed/popped by prologue/epilogue
 *  rbp-localSize                     top of locals/temporaries
 *  ...        callee-save spill slots (RBX, R12..R15 if used), growing down
 *  rsp+maxArgStackUsed-8             outgoing stack args for calls we make
 *  rsp        16-byte aligned (ABI requirement at every call site)
 * </pre>
 *
 * <p>Register roles:
 * <ul>
 *   <li>Arguments:    rdi, rsi, rdx, rcx, r8, r9 (in order); remainder on stack
 *   <li>Return value: rax
 *   <li>Static chain: r10 (caller loads before call; not preserved across calls)
 *   <li>Callee-saves: rbx, r12–r15
 *   <li>Caller-saves: rax, r10, r11
 * </ul>
 */
public class Frame extends Translate.Frame {
    @Override
    public Translate.Frame newFrame(String name, boolean hasParent, boolean hasChildren) {
        Frame f = new Frame(globalPrefix, name, hasParent ? this : null);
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

    static final int WORD_SIZE = 8;
    private final String globalPrefix;

    Access link;
    @Override
    public Access link() { return link; }

    public Frame(String prefix) {
        super(null, WORD_SIZE, null);
        globalPrefix = prefix;
    }

    private Frame(String prefix, String n, Translate.Frame parent) {
        super(Temp.getLabel(n), WORD_SIZE, parent);
        globalPrefix = prefix;
    }

    public class InFrame extends Access {
        public final int offset;
        public final int size;
        protected InFrame(int o, int s) {
            offset = o;
            size = s;
        }
        @Override
        public Exp exp(Exp fp) {
            return new MEM(fp, new Exp.CONST(offset), size);
        }
        @Override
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
        @Override
        public Exp exp(Exp fp) {
            return new TEMP(temp);
        }
        @Override
        public String toString() {
            return temp.toString();
        }
        @Override
        public Frame frame() { return Frame.this; }
    }

    // formalSize tracks the next available InFrame formal offset.
    // Starts at 16: rbp+0 is saved rbp, rbp+8 is return address, so
    // the first above-frame formal lives at rbp+16.
    private int formalSize = 16;

    // True if any formal was allocated InFrame (rbp-relative access).
    // Used by the leaf optimisation: if false, rbp need not be established.
    private boolean hasInFrameFormal = false;

    @Override
    public Access allocFormal(int size) {
        size = (size + wordSize - 1) / wordSize * wordSize;
        Access formal = new InFrame(formalSize, size);
        formals.add(formal);
        formalSize += size;
        hasInFrameFormal = true;
        return formal;
    }

    @Override
    public Access allocFormal(Temp t) {
        Access formal = new InReg(t);
        formals.add(formal);
        formalSize += wordSize;
        return formal;
    }

    private int localSize = 0;
    @Override
    public Access allocLocal(int size) {
        size = (size + wordSize - 1) / wordSize * wordSize;
        localSize += size;
        return new InFrame(-localSize, size);
    }

    @Override
    public Access allocLocal(Temp t) {
        return new InReg(t);
    }

    static final Temp RAX = new Temp("%rax"); // return1
    static final Temp RBX = new Temp("%rbx"); // callee-saved
    static final Temp RCX = new Temp("%rcx"); // argument4
    static final Temp RDX = new Temp("%rdx"); // argument3/return2
    static final Temp RSP = new Temp("%rsp"); // stack pointer
    static final Temp RBP = new Temp("%rbp"); // callee-save (frame pointer)
    static final Temp RSI = new Temp("%rsi"); // argument2
    static final Temp RDI = new Temp("%rdi"); // argument1
    static final Temp R8 = new Temp("%r8"); // argument5
    static final Temp R9 = new Temp("%r9"); // argument6
    static final Temp R10 = new Temp("%r10"); // caller-saved (static chain)
    static final Temp R11 = new Temp("%r11"); // caller-saved
    static final Temp R12 = new Temp("%r12"); // callee-saved
    static final Temp R13 = new Temp("%r13");
    static final Temp R14 = new Temp("%r14");
    static final Temp R15 = new Temp("%r15");

    // Register lists: must not overlap and must include every register that
    // might show up in code
    static final Temp[]
            // registers dedicated to special purposes
            specialRegs = { RSP, RBP },
            // registers to pass outgoing arguments
            argRegs = { RDI, RSI, RDX, RCX, R8, R9 },
            // registers that a callee must preserve for its caller
            calleeSaves = { RBX, R12, R13, R14, R15 },
            // registers that a callee may use without preserving
            callerSaves = { RAX, R10, R11 };

    private static Temp[] registers = {
        RAX, RBX, RCX, RDX, RSP, RBP, RSI, RDI,
         R8, R9,  R10, R11, R12, R13, R14, R15,
    };

    @Override
    public Temp[] registers() {
        return registers;
    }

    @Override
    public Exp FP() {
        return new TEMP(RBP);
    }

    private Temp RV = null;
    @Override
    public Exp RV() {
        if (RV == null)
            RV = RAX;
        return new TEMP(RAX);
    }

    @Override
    public Translate.Tree.Exp external(String s) {
        return new Translate.Tree.Exp.NAME(Temp.getLabel(globalPrefix + s));
    }

    @Override
    public String string(Label lab, String s) {
        String result = "\t.data\n\t.balign 8\n" + lab + ":";
        for (byte b : s.getBytes()) result += "\n\t.byte " + b;
        result += "\n\t.byte 0";
        return result;
    }

    @Override
    public String record(Label lab, int size) {
        return "\t.data\n\t.balign 8\n" + lab + ":\n\t.zero " + size;
    }

    @Override
    public String dope(Label lab, Label payload, int... dims) {
        String result = "\t.data\n\t.balign 8\n" + lab + ":";
        result += "\n\t.quad " + payload;
        for (int d : dims) result += "\n\t.quad " + d;
        return result;
    }

    @Override
    public String vtable(Label lab, Collection<Label> values) {
        String result = "\t.data\n\t.balign 8\n" + lab + ":";
        for (Label l : values) {
            result += "\n\t.quad ";
            result += (l == null) ? "0" : l;
        }
        return result;
    }

    @Override
    public String switchtable(Label lab,
                              int[] values,
                              Label[] labels) {
        String result = "\t.data\n\t.balign 8\n" + lab + ":";
        for (int i = 0; i < values.length; i++) {
            result += "\n\t.quad " + values[i];
            result += "\n\t.quad " + labels[i];
        }
        return result;
    }

    private Label badPtr;
    @Override
    public Label badPtr() {
        if (badPtr == null) badPtr = Temp.getLabel(name + ".badPtr");
        return badPtr;
    }

    private Label badSub;
    @Override
    public Label badSub() {
        if (badSub == null) badSub = Temp.getLabel(name + ".badSub");
        return badSub;
    }

    // Registers defined by a call
    static Temp[] callDefs = new Temp[argRegs.length + callerSaves.length];
    static {
        int i = 0;
        for (Temp t : argRegs)
            callDefs[i++] = t;
        for (Temp t : callerSaves)
            callDefs[i++] = t;
    }

    /**
     * Prepends IR moves to shuffle incoming arguments to their formal homes.
     *
     * <p>Called after IR generation, before canonicalisation. For each formal:
     * <ul>
     *   <li>InFrame formals: if the argument arrived in a register, move it to
     *       the InFrame slot at {@code [rbp+offset]} (the slot may also be the
     *       source for a struct copy passed word-by-word).
     *   <li>InReg formals: move the argument register (or stack slot) to the
     *       dedicated temp.
     * </ul>
     * The static link (if present) is saved first: the caller places it in r10
     * before the call and we move it to {@code link}'s home here.
     */
    @Override
    public void procEntryExit1(List<Stm> body) {
        LinkedList<Stm> prologue = new LinkedList<>();
        int argStackUsed = 16;
        int argRegUsed = 0;
        for (Access a : formals) {
            switch (a) {
            case InFrame af -> {
                assert argStackUsed == af.offset;
                for (int k = 0; k < af.size; k += wordSize) {
                    if (argRegUsed < argRegs.length) {
                        Temp argReg = argRegs[argRegUsed++];
                        prologue.add(new MOVE(new MEM(new TEMP(RBP),
                                                      new CONST(argStackUsed),
                                                      wordSize),
                                              new TEMP(argReg)));
                    }
                    argStackUsed += wordSize;
                }
            }
            case InReg ar -> {
                if (argRegUsed < Frame.argRegs.length) {
                    Temp argReg = argRegs[argRegUsed++];
                    prologue.add(new MOVE(new TEMP(ar.temp),
                                         new TEMP(argReg)));
                } else {
                    prologue.add(new MOVE(new TEMP(ar.temp),
                                         new MEM(new TEMP(RBP),
                                                 new CONST(argStackUsed),
                                                 wordSize)));
                }
                argStackUsed += wordSize;
            }
            default -> { assert false; }
            }
        }
        if (link != null)
            prologue.addFirst(new MOVE(link.exp(FP()), new TEMP(R10)));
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

    @Override
    public Codegen codegen() {
        return new Codegen(this);
    }

    // Registers live on return
    private Temp[] returnSink = specialRegs;
    @Override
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
    // Included in framesize so the space is pre-allocated before any call.
    public int maxArgStackUsed = 0;

    // Set by Codegen whenever a CALL expression is tiled.
    // Used by the leaf optimisation to avoid establishing a frame record.
    public boolean hasCall = false;

    /**
     * Wraps the instruction list with prologue and epilogue.
     *
     * <p>Leaf optimisation: a function with no calls, no locals/spills/outgoing
     * stack args, and no InFrame formals needs no frame record at all — the
     * prologue reduces to just a label and the epilogue to a single {@code ret}.
     *
     * <p>Non-leaf prologue:
     * <pre>
     *   pushq %rbp
     *   movq  %rsp, %rbp
     *   subq  $framesize, %rsp        // if framesize != 0
     *   movq  %rN, offset(%rbp)       // callee-save spills
     * </pre>
     * Non-leaf epilogue (mirror image):
     * <pre>
     *   movq  offset(%rbp), %rN       // callee-save restores
     *   addq  $framesize, %rsp        // if framesize != 0
     *   popq  %rbp
     *   ret
     * </pre>
     */
    @Override
    public void procEntryExit3(List<Assem.Instr> insns, Temp.Map map) {
        // Pre-compute callee-save spill count so we can decide leaf early.
        HashSet<Temp> defs = new HashSet<>();
        for (Assem.Instr insn : insns)
            for (Temp t : insn.def)
                defs.add(map.get(t));

        int calleeSaveCount = 0;
        for (Temp t : calleeSaves)
            if (defs.contains(t)) calleeSaveCount++;

        int framesize = maxArgStackUsed + localSize + calleeSaveCount * wordSize;
        if (framesize % 16 != 0)
            framesize += 16 - (framesize % 16);

        // Leaf optimisation: skip frame record entirely when:
        //   !hasCall          — no call instruction, so return address is safe in memory
        //   framesize == 0    — no locals, no callee-save spills, no outgoing stack args
        //   !hasInFrameFormal — no formals at [rbp+offset], so rbp need not be established
        boolean isLeaf = !hasCall && framesize == 0 && !hasInFrameFormal;

        // Build prologue in natural order, then prepend to insns in one shot.
        LinkedList<Assem.Instr> prologue = new LinkedList<>();
        if (isGlobal) {
            prologue.add(OPER("\t.globl " + globalPrefix + name));
            prologue.add(OPER("\t.text\n" + globalPrefix + name + ":"));
        } else {
            prologue.add(OPER("\t.text\n" + name + ":"));
        }

        if (!isLeaf) {
            prologue.add(OPER("\tpushq %rbp", T(RSP), T(RBP,RSP)));
            prologue.add(OPER("\tmovq %rsp,%rbp", T(RBP), T(RSP)));
            if (framesize != 0)
                prologue.add(OPER("\tsubq $" + framesize + ",%rsp", T(RSP), T(RSP)));
            int o = -localSize;
            for (Temp t : calleeSaves)
                if (defs.contains(t)) {
                    o -= wordSize;
                    prologue.add(OPER("\tmovq `s0, " + o + "(%rbp)", T(), T(t, RBP)));
                }
        }
        insns.addAll(0, prologue);

        // Epilogue: append in natural order.
        if (!isLeaf) {
            int o = -localSize;
            for (Temp t : calleeSaves)
                if (defs.contains(t)) {
                    o -= wordSize;
                    insns.add(OPER("\tmovq " + o + "(%rbp),`d0", T(t), T(RBP)));
                }
            if (framesize != 0)
                insns.add(OPER("\taddq $" + framesize + ",%rsp", T(RSP), T(RSP)));
            insns.add(OPER("\tpopq %rbp", T(RSP,RBP), T(RSP)));
        }
        insns.add(OPER("\tret", T(), returnSink));
        if (badPtr != null)
            insns.add(OPER(badPtr + ":\n\tcall badPtr"));
        if (badSub != null)
            insns.add(OPER(badSub + ":\n\tcall badSub"));
    }
}
