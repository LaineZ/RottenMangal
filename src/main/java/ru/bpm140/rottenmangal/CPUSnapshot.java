package ru.bpm140.rottenmangal;

import java.util.LinkedHashMap;

public class CPUSnapshot {
    // CPU
    public CPUStatus.CPUState state;
    public CPUStatus.ExceptionCause exceptionCause;
    public int[] registers;
    public int pc;
    public int entry;
    public int cycle;
    public LinkedHashMap<Integer, Integer> csrState;

    public CPUSnapshot() {}

    CPUSnapshot(CPU cpu) {
        state = cpu.getState();
        exceptionCause = cpu.getExceptionCause();
        pc = cpu.pc;
        entry = cpu.entry;
        cycle = cpu.cycle;
        registers = cpu.registers.clone();
        csrState = cpu.csrState();
    }
}