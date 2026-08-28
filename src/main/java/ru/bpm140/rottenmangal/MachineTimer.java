package ru.bpm140.rottenmangal;

import ru.bpm140.rottenmangal.interfaces.CsrRead;
import ru.bpm140.rottenmangal.interfaces.CsrWrite;

/**
 * Machine timer. 64-bit mtime/mtimecmp exposed as RV32 CSR pairs:
 *   mtime   low  @ 0x701, high @ 0x781
 *   mtimecmp low @ 0x741, high @ 0x7C1
 * plus the read-only time/timeh mirrors (0xC01/0xC81) for rdtime.
 */
public class MachineTimer {
    public long mtime = 0;
    public long mtimecmp = 0;

    public void tick() {
        mtime++;
    }

    public boolean timerPending() {
        return Long.compareUnsigned(mtime, mtimecmp) >= 0;
    }

    @CsrRead(0x701)
    int readMtime() {
        return (int) mtime;
    }

    @CsrWrite(0x701)
    void writeMtime(int val) {
        mtime = (mtime & 0xFFFFFFFF00000000L) | Integer.toUnsignedLong(val);
    }

    @CsrRead(0x781)
    int readMtimeh() {
        return (int) (mtime >>> 32);
    }

    @CsrWrite(0x781)
    void writeMtimeh(int val) {
        mtime = (mtime & 0x00000000FFFFFFFFL) | (Integer.toUnsignedLong(val) << 32);
    }

    @CsrRead(0x741)
    int readMtimecmp() {
        return (int) mtimecmp;
    }

    @CsrWrite(0x741)
    void writeMtimecmp(int val) {
        mtimecmp = (mtimecmp & 0xFFFFFFFF00000000L) | Integer.toUnsignedLong(val);
    }

    @CsrRead(0x7C1)
    int readMtimecmph() {
        return (int) (mtimecmp >>> 32);
    }

    @CsrWrite(0x7C1)
    void writeMtimecmph(int val) {
        mtimecmp = (mtimecmp & 0x00000000FFFFFFFFL) | (Integer.toUnsignedLong(val) << 32);
    }

    @CsrRead(0xC01)
    int readTime() {
        return (int) mtime;
    }

    @CsrRead(0xC81)
    int readTimeh() {
        return (int) (mtime >>> 32);
    }
}