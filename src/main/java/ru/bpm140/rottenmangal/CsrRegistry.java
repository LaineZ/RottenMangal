package ru.bpm140.rottenmangal;

import ru.bpm140.rottenmangal.interfaces.CsrLoad;
import ru.bpm140.rottenmangal.interfaces.CsrRead;
import ru.bpm140.rottenmangal.interfaces.CsrWrite;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.OptionalInt;

public class CsrRegistry {
    private final Map<Integer, MethodHandle> reads = new LinkedHashMap<>();
    private final Map<Integer, MethodHandle> writes = new HashMap<>();
    private final Map<Integer, MethodHandle> loads = new HashMap<>();

    public void register(Object provider) {
        var type = provider.getClass();
        for (Method m : type.getDeclaredMethods()) {
            CsrRead read = m.getAnnotation(CsrRead.class);
            CsrWrite write = m.getAnnotation(CsrWrite.class);
            CsrLoad load = m.getAnnotation(CsrLoad.class);

            if (read != null && write != null) {
                throw new IllegalArgumentException(
                        type.getSimpleName() + "." + m.getName() +
                        ": a method cannot be both @CsrRead and @CsrWrite");
            }

            if (read != null) {
                putUnique(read.value(), reads, bind(type, provider, m, read.value()));
            }
            if (write != null) {
                putUnique(write.value(), writes, bind(type, provider, m, write.value()));
            }
            if (load != null) {
                putUnique(load.value(), loads, bind(type, provider, m, load.value()));
            }
        }
    }

    public void clear() {
        reads.clear();
        writes.clear();
        loads.clear();
    }

    public OptionalInt read(int addr) {
        MethodHandle h = reads.get(addr);
        if (h == null) return OptionalInt.empty();
        try {
            return OptionalInt.of((int) h.invokeExact());
        } catch (Throwable t) {
            throw new RuntimeException("CSR read failed: 0x" + Integer.toHexString(addr), t);
        }
    }

    public boolean write(int addr, int value) {
        MethodHandle h = writes.get(addr);
        if (h == null) return false;
        try {
            h.invokeExact(value);
            return true;
        } catch (Throwable t) {
            throw new RuntimeException("CSR write failed: 0x" + Integer.toHexString(addr), t);
        }
    }

    public LinkedHashMap<Integer, Integer> dump() {
        LinkedHashMap<Integer, Integer> state = new LinkedHashMap<>();
        for (Integer addr : reads.keySet()) {
            read(addr).ifPresent(v -> state.put(addr, v));
        }
        return state;
    }

    public void restore(LinkedHashMap<Integer, Integer> state) {
        for (Map.Entry<Integer, Integer> e : state.entrySet()) {
            MethodHandle h = loads.get(e.getKey());
            if (h == null) h = writes.get(e.getKey());
            if (h == null) continue;
            try {
                h.invokeExact((int) e.getValue());
            } catch (Throwable t) {
                throw new RuntimeException("CSR restore failed: 0x" + Integer.toHexString(e.getKey()), t);
            }
        }
    }

    private void putUnique(int addr, Map<Integer, MethodHandle> map, MethodHandle h) {
        MethodHandle prev = map.put(addr, h);
        if (prev != null) {
            throw new IllegalArgumentException("Duplicate CSR handler for 0x" + Integer.toHexString(addr));
        }
    }

    private MethodHandle bind(Class<?> type, Object provider, Method m, int addr) {
        try {
            return MethodHandles
                    .privateLookupIn(type, MethodHandles.lookup())
                    .unreflect(m)
                    .bindTo(provider);
        } catch (IllegalAccessException e) {
            throw new IllegalArgumentException(
                    "Cannot bind CSR handler 0x" + Integer.toHexString(addr) + " in " + m, e);
        }
    }
}