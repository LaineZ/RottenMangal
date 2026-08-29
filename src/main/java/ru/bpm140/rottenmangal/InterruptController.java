package ru.bpm140.rottenmangal;

import ru.bpm140.rottenmangal.interfaces.CsrLoad;
import ru.bpm140.rottenmangal.interfaces.CsrRead;
import ru.bpm140.rottenmangal.interfaces.CsrWrite;

public class InterruptController {
    public static final int TIMER_IRQ = 7;
    int mip = 0;   // pending interrupts
    int mie = 0;   // enabled interrupts
    int mtvec = 0x0;
    int mepc;
    int mcause;
    int mtval;
    int mstatus;

    private static final int MIE  = 1 << 3;   // global interrupt enable
    private static final int MPIE = 1 << 7;   // previous interrupt enable
    static final int MPP  = 3 << 11;

    public void raise(int irq) {
        mip |= (1 << irq);
    }
    public void clear(int irq) {
        mip &= ~(1 << irq);
    }

    public boolean hasInterrupt() {
        boolean globalMie = (mstatus & MIE) != 0;
        return globalMie && ((mip & mie) != 0);
    }

    public int takeInterrupt() {
        int pending = mip & mie;
        if (pending == 0) return -1;

        int irq = Integer.numberOfTrailingZeros(pending);
        mip &= ~(1 << irq);
        return irq;
    }

    public int trap(int pc, int cause, int tval) {
        // save context
        mepc = pc;
        mcause = cause;
        mtval = tval;

        // save/disable interrupts (RISC-V behavior)
        boolean mie = (mstatus & MIE) != 0;

        if (mie) {
            mstatus |= MPIE;
        }
        else {
            mstatus &= ~MPIE;
        }

        mstatus &= ~MIE;
        mstatus = (mstatus & ~MPP) | (3 << 11);

        // compute vector
        return dispatchVector(cause);
    }

    private int dispatchVector(int cause) {
        int base = getVectorBase();

        boolean isInterrupt = (cause & 0x80000000) != 0;

        // vectored mode only applies to interrupts
        if (isInterrupt && (mtvec & 0x3) == 1) {
            int irq = cause & 0x7fffffff;
            return base + irq * 4;
        }

        return base;
    }

    private int getVectorBase() {
        return mtvec & ~0x3;
    }

    public int mretPC() {
        // restore MIE from MPIE
        if ((mstatus & MPIE) != 0) {
            mstatus |= MIE;
        } else {
            mstatus &= ~MIE;
        }

        mstatus |= MPIE;
        mstatus &= ~(3 << 11);

        return mepc;
    }

    @CsrRead(0x300)
    int readMstatus() {
        return mstatus;
    }

    @CsrWrite(0x300)
    void writeMstatus(int val) {
        mstatus = val;
    }

    @CsrRead(0x304)
    int readMie() {
        return mie;
    }

    @CsrWrite(0x304)
    void writeMie(int val) {
        mie = val;
    }

    @CsrRead(0x305)
    int readMtvec() {
        return mtvec;
    }

    @CsrWrite(0x305)
    void writeMtvec(int val) {
        mtvec = val & ~0x3;
    }

    @CsrRead(0x341)
    int readMepc() {
        return mepc;
    }

    @CsrWrite(0x341)
    void writeMepc(int val) {
        mepc = val;
    }

    @CsrRead(0x342)
    int readMcause() {
        return mcause;
    }

    @CsrWrite(0x342)
    void writeMcause(int val) {
        mcause = val;
    }

    @CsrRead(0x343)
    int readMtval() {
        return mtval;
    }

    @CsrWrite(0x343)
    void writeMtval(int val) {
        mtval = val;
    }

    @CsrRead(0x344)
    int readMip() {
        return mip;
    }

    @CsrWrite(0x344)
    void writeMip(int val) {
        mip &= ~val; // write-1-to-clear
    }

    @CsrLoad(0x344)
    void loadMip(int val) {
        mip = val; // exact restore
    }
}