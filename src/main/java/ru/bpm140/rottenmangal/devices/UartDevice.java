package ru.bpm140.rottenmangal.devices;
import ru.bpm140.rottenmangal.interfaces.UartListener;

import java.util.ArrayList;
import java.util.List;

public class UartDevice {
    public static final int BASE = 0x10001000;
    public static final int SIZE = 0x10;

    private static final int REG_TX_DATA = 0x00;
    private static final int REG_STATUS = 0x04;
    private static final int STATUS_TX_READY = 1;

    private final List<UartListener> listeners = new ArrayList<>();

    public void addListener(UartListener listener) {
        if (!listeners.contains(listener)) {
            listeners.add(listener);
        }
    }

    public void removeListener(UartListener listener) {
        listeners.remove(listener);
    }

    public void notify(char c) {
        for (UartListener listener : listeners) {
            listener.onUartData(c);
        }
    }

    public int readRegister(int offset) {
        return switch (offset) {
            case REG_STATUS -> STATUS_TX_READY;
            default -> 0;
        };
    }

    public void writeRegister(int offset, int value) {
        if (offset == REG_TX_DATA) {
            char c = (char) (value & 0xFF);
            for (UartListener listener : listeners) {
                listener.onUartData(c);
            }
        }
    }

    public static boolean contains(int addr) {
        return addr >= BASE && addr < BASE + SIZE;
    }
}
