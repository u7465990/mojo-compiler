package AArch64;

import Assem.Instr;
import Translate.Temp;
import Translate.Temp.Label;
import Translate.Temp.Map;
import Translate.Tree.Exp;
import Translate.Tree.Exp.MEM;
import Translate.Tree.Exp.TEMP;
import Translate.Tree.Stm;

import java.util.Collection;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.LinkedList;

/**
 * AArch64 stack frame and calling convention (AAPCS64).
 *
 * <p>Supports targets:
 * <ul>
 *   <li>{@code arm64-osx} — macOS/Apple Silicon: {@code globalPrefix="_"},
 *       {@code isDarwin=true}; uses {@code @PAGE}/{@code @PAGEOFF} relocations
 *       for PIC symbol references
 *   <li>{@code arm64} — Linux: {@code globalPrefix=""}, {@code isDarwin=false};
 *       uses bare label / {@code :lo12:} relocations
 * </ul>
 *
 * <p>Frame layout (fp-relative):
 * <pre>
 *  fp+16+N   incoming stack args (formals beyond 8 regs), growing up
 *  fp+16     first InFrame formal (if any)
 *  fp+8      saved LR (x30)         saved/restored by stp/ldp in prologue/epilogue
 *  fp+0      saved FP (x29)
 *  fp-localSize                     top of locals/temporaries
 *  ...        callee-save spill slots (X19..X28 if used), growing down
 *  sp+maxArgStackUsed-8             outgoing stack args for calls we make
 *  sp         16-byte aligned (ABI requirement at all times)
 * </pre>
 *
 * <p>Register roles:
 * <ul>
 *   <li>Arguments:    x0–x7 (in order); remainder on stack
 *   <li>Return value: x0
 *   <li>Static chain: x10 (CHAIN; caller-save, used to pass static link to nested calls)
 *   <li>Callee-saves: x19–x28
 *   <li>Caller-saves: x8–x17
 *   <li>Reserved:     x18 (Apple platform register — must not be used in user code)
 *   <li>Frame ptr:    x29 (fp)
 *   <li>Link reg:     x30 (lr)
 * </ul>
 */
// Assuming GNU Assembler syntax
public class Frame extends Translate.Frame {
    // ADT for formals and locals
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

    // Constants
    static final int wordSize = 8;
    // zero register
    static final Temp XZR = new Temp("xzr");
    // X0-X17 volatile
    // parameter/result registers
    static final Temp X0 = new Temp("x0");
    static final Temp X1 = new Temp("x1");
    static final Temp X2 = new Temp("x2");
    static final Temp X3 = new Temp("x3");
    static final Temp X4 = new Temp("x4");
    static final Temp X5 = new Temp("x5");
    static final Temp X6 = new Temp("x6");
    static final Temp X7 = new Temp("x7");
    // indirect result location register
    static final Temp X8 = new Temp("x8");
    // temporary registers
    static final Temp X9 = new Temp("x9");
    static final Temp X10 = new Temp("x10");
    static final Temp X11 = new Temp("x11");
    static final Temp X12 = new Temp("x12");
    static final Temp X13 = new Temp("x13");
    static final Temp X14 = new Temp("x14");
    static final Temp X15 = new Temp("x15");
    // intra-procedure-call temporary registers if needed
    static final Temp X16 = new Temp("x16"); // IP0
    static final Temp X17 = new Temp("x17"); // IP1
    // platform register — RESERVED by Apple Silicon ABI, do not use in user code
    static final Temp X18 = new Temp("x18");
    // static chain register (caller-save; used to pass static link to nested calls)
    static final Temp CHAIN = X10;
    // callee-saved registers
    static final Temp X19 = new Temp("x19");
    static final Temp X20 = new Temp("x20");
    static final Temp X21 = new Temp("x21");
    static final Temp X22 = new Temp("x22");
    static final Temp X23 = new Temp("x23");
    static final Temp X24 = new Temp("x24");
    static final Temp X25 = new Temp("x25");
    static final Temp X26 = new Temp("x26");
    static final Temp X27 = new Temp("x27");
    static final Temp X28 = new Temp("x28");
    // x29 frame pointer
    static final Temp FP = new Temp("fp");
    // x30 link register
    static final Temp LR = new Temp("lr");
    // stack pointer
    // must be quad-word aligned at all times
    static final Temp SP = new Temp("sp");
    // registers
    static final Temp[]
            // registers dedicated to special purposes
            specialRegs = {XZR, X18, FP, LR, SP},
    // registers to pass outgoing arguments
    argRegs = {X0, X1, X2, X3, X4, X5, X6, X7},
    // registers that a callee must preserve for its caller
    calleeSaves = {X19, X20, X21, X22, X23, X24, X25, X26, X27, X28},
    // registers that a callee may use without preserving
    callerSaves = {X8, X9, X10, X11, X12, X13, X14, X15, X16, X17};
    private static Temp[] registers = new Temp[callerSaves.length + calleeSaves.length + argRegs.length + specialRegs.length];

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

    // registers defined by a call (arg regs, caller-saves, and LR which is clobbered by bl)
    static Temp[] callDefs = new Temp[argRegs.length + callerSaves.length + 1];

    static {
        int i = 0;
        for (Temp t : argRegs)
            callDefs[i++] = t;
        for (Temp t : callerSaves)
            callDefs[i++] = t;
        callDefs[i] = LR;
    }

    // labels
    private static final Label badPtr = Temp.getLabel("badPtr");
    private static final Label badSub = Temp.getLabel("badSub");
    // return value
    private Temp RV = null;

    private final String globalPrefix;
    private final boolean isDarwin;

    // PC-relative symbol reference operands (platform-specific relocation syntax)
    String adrpOperand(String label) {
        return isDarwin ? label + "@PAGE" : label;
    }
    String addOperand(String label) {
        return isDarwin ? label + "@PAGEOFF" : ":lo12:" + label;
    }

    // Constructors
    public Frame(String prefix) {
        super(null, wordSize, null);
        globalPrefix = prefix;
        isDarwin = !prefix.isEmpty();
    }

    private Frame(String prefix, String n, Translate.Frame parent) {
        super(Temp.getLabel(n), wordSize, parent);
        globalPrefix = prefix;
        isDarwin = !prefix.isEmpty();
    }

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

    // Methods
    private List<Access> actuals = new LinkedList<Access>();
    private int argStackUsed = 0;
    private int argRegsUsed = 0;

    @Override
    public Access allocFormal(int size) {
        Access formal;
        if (size <= wordSize && argRegsUsed < argRegs.length) {
            // passed by reg
            formal = allocLocal(size);
            actuals.add(new InReg(argRegs[argRegsUsed++]));
        } else {
            // passed on stack
            size = (size + wordSize - 1) / wordSize * wordSize;
            actuals.add(formal = new InFrame(stackArgsOffset(), size));
            argStackUsed += size;
        }
        formals.add(formal);
        return formal;
    }

    @Override
    public Access allocFormal(Temp t) {
        Access formal;
        if (argRegsUsed < argRegs.length) {
            actuals.add(new InReg(argRegs[argRegsUsed++]));
            formal = new InReg(t);
        } else {
            actuals.add(formal = new InFrame(stackArgsOffset(), wordSize));
            argStackUsed += wordSize;
        }
        formals.add(formal);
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

    @Override
    public Temp[] registers() {
        return registers;
    }

    private Access link;

    @Override
    public Access link() {
        return link;
    }

    @Override
    public Exp external(String func) {
        return new Translate.Tree.Exp.NAME(Temp.getLabel(globalPrefix + func));
    }

    @Override
    public Exp FP() {
        return new TEMP(FP);
    }

    @Override
    public Exp RV() {
        if (RV == null) {
            RV = X0;
        }
        return new TEMP(X0);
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
        return result.toString();
    }

    @Override
    public String vtable(Label lab, Collection<Label> values) {
        String result = "\t.data\n\t.balign 8\n" + lab + ":";
        for (Label l : values) {
            result += "\n\t.quad ";
            if (l == null)
                result += "0";
            else
                result += l;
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

    @Override
    public Label badPtr() {
        return badPtr;
    }

    @Override
    public Label badSub() {
        return badSub;
    }

    private void saveArgs(Iterator<Access> formals, Iterator<Access> actuals,
                          List<Stm> body) {
        if (!formals.hasNext() || !actuals.hasNext())
            return;
        Access formal = formals.next();
        Access actual = actuals.next();
        saveArgs(formals, actuals, body);
        if (formal != actual)
            body.addFirst(new Stm.MOVE(formal.exp(FP()), actual.exp(FP())));
    }

    /**
     * Prepends IR moves to shuffle incoming arguments to their formal homes.
     *
     * <p>Called after IR generation, before canonicalisation. Arguments are
     * passed in x0–x7 (in order); further arguments arrive on the stack at
     * {@code [fp+16+..]}. {@code saveArgs} emits MOVE statements (in reverse
     * order, using {@code addFirst}) so that each formal's home (InFrame local
     * or InReg temp) is initialised from its actual location (argument register
     * or stack slot).
     *
     * <p>The static link (if present) is saved first: the caller places it in
     * CHAIN (x10) before the call and we move it to {@code link}'s home here.
     */
    @Override
    public void procEntryExit1(List<Stm> body) {
        if (link != null)
            body.addFirst(new Stm.MOVE(link.exp(FP()), new TEMP(CHAIN)));
        saveArgs(formals.iterator(), actuals.iterator(), body);
    }

    // Registers live on return
    private Temp[] returnSink = specialRegs;

    @Override
    public void procEntryExit2(List<Instr> insns) {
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
    int maxArgStackUsed = 0;
    // Bytes of incoming stack-passed formals (argStackUsed > 0 means FP must
    // be established even if frameSize == 0, since formals live at [FP+16+..]).
    // (Note: field name shadows the local variable in procEntryExit1 intentionally.)

    /**
     * Wraps the instruction list with prologue and epilogue.
     *
     * <p>Leaf optimisation: a function qualifies as a leaf (no frame record) when:
     * <ul>
     *   <li>LR is never defined (no {@code bl}/{@code blr} emitted)
     *   <li>{@code frameSize == 0} — no locals, callee-save spills, or outgoing stack args
     *   <li>{@code argStackUsed == 0} — no stack-passed incoming formals requiring FP
     * </ul>
     *
     * <p>Non-leaf prologue:
     * <pre>
     *   stp  fp, lr, [sp, #-16]!   // push frame record, pre-decrement sp
     *   mov  fp, sp                 // establish frame pointer
     *   sub  sp, sp, framesize      // allocate frame (if framesize != 0)
     *   str  xN, [fp, offset]       // callee-save spills (within allocated frame)
     * </pre>
     * Non-leaf epilogue (mirror image):
     * <pre>
     *   ldr  xN, [fp, offset]       // callee-save restores
     *   mov  sp, fp                 // restore sp to frame base
     *   ldp  fp, lr, [sp], 16       // pop frame record, post-increment sp
     *   ret
     * </pre>
     */
    @Override
    public void procEntryExit3(List<Instr> insns, Map map) {
        /*
         * Leaf (no calls, frameSize == 0): just label + ret — no frame record needed.
         *
         * Prologue (non-leaf / has frame):
         *  STP FP, LR, [SP, #-16]!
         *  MOV FP, SP
         *  SUB SP, SP, <framesize>    // allocate frame
         *  STR xN, [FP, <offset>]     // callee-save spills (within allocated frame)
         *
         * Epilogue:
         *  LDR xN, [FP, <offset>]     // callee-save restores
         *  MOV SP, FP
         *  LDP FP, LR, [SP], 16
         *  RET
         */
        int frameSize = 0;
        frameSize += maxArgStackUsed;
        frameSize += localSize;

        HashSet<Temp> defs = new HashSet<>();
        for (Assem.Instr insn : insns) {
            for (Temp t : insn.def) {
                defs.add(map.get(t));
            }
        }
        for (Temp t : calleeSaves) {
            if (defs.contains(t)) {
                frameSize += wordSize;
            }
        }

        frameSize = alignSize(frameSize);

        // Leaf: LR never defined (no bl/blr), no locals/spills/outgoing stack args,
        // and no stack-passed formals (those live at [FP+16..] and require FP to be valid).
        boolean isLeaf = !defs.contains(LR) && frameSize == 0 && argStackUsed == 0;

        // Build prologue in natural order, then prepend to insns in one shot.
        LinkedList<Assem.Instr> prologue = new LinkedList<>();
        if (isGlobal) {
            prologue.add(OPER(".globl " + globalPrefix + name));
            prologue.add(OPER(".text\n" + globalPrefix + name + ":"));
        } else {
            prologue.add(OPER(".text\n" + name + ":"));
        }

        if (!isLeaf) {
            prologue.add(OPER(".set " + name + ".framesize, " + frameSize));
            prologue.add(OPER("\tstp `s0, `s1, [`s2, #-16]!", T(), T(FP, LR, SP)));
            prologue.add(OPER("\tmov `d0, `s0", T(FP), T(SP)));
            if (frameSize != 0)
                prologue.add(OPER("\tsub `d0, `s0, " + name + ".framesize", T(SP), T(SP)));
            int o = -localSize;
            for (Temp t : calleeSaves)
                if (defs.contains(t)) {
                    o -= wordSize;
                    prologue.add(OPER(String.format("\tstr `s0, [`s1, %d]", o), T(), T(t, FP)));
                }
        }
        insns.addAll(0, prologue);

        // Epilogue: append in natural order.
        if (!isLeaf) {
            int o = -localSize;
            for (Temp t : calleeSaves)
                if (defs.contains(t)) {
                    o -= wordSize;
                    insns.add(OPER(String.format("\tldr `d0, [`s0, %d]", o), T(t), T(FP)));
                }
            insns.add(OPER("\tmov `d0, `s0", T(SP), T(FP)));
            insns.add(OPER("\tldp `d0, `d1, [`s0], 16", T(FP, LR), T(SP)));
        }
        insns.add(OPER("\tret", T(), returnSink));
    }

    @Override
    public CodeGen codegen() {
        return new Codegen(this);
    }

    // Helper functions
    private static Temp[] T(Temp... a) {
        return a;
    }

    private static Assem.Instr.OPER OPER(String a, Temp[] d, Temp[] s) {
        return new Assem.Instr.OPER(a, d, s);
    }

    private static Assem.Instr.OPER OPER(String a) {
        return OPER(a, T(), T());
    }

    private int stackArgsOffset() {
        // FP+0 = saved FP, FP+8 = saved LR (stp always emitted), stack args follow
        return argStackUsed + 16;
    }

    private static int alignSize(int size) {
        if (size % 16 == 0) {
            return size;
        } else {
            // return the smallest multiple of 16 that is >= size
            return size - (size % 16) + 16;
        }
    }
}
