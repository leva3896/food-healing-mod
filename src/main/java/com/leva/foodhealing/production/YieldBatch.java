package com.leva.foodhealing.production;

import java.math.BigInteger;
import java.util.*;

/** Counts remain exact even if a single batch no longer fits a long. Unrelated
 * output kinds are rotated fairly. Work is bounded by active ports, never by level. */
public final class YieldBatch<K> {
    @FunctionalInterface public interface Receiver<K> {
        BigInteger accept(K key, BigInteger available);
    }

    private final LinkedHashMap<K,BigInteger> entries = new LinkedHashMap<>();
    private boolean paying;

    public static BigInteger extra(BigInteger accepted, long level) {
        return level <= 0 || accepted.signum() <= 0 ? BigInteger.ZERO : accepted.multiply(BigInteger.valueOf(level));
    }

    public boolean isEmpty() { return entries.isEmpty(); }
    public int size() { return entries.size(); }
    public Map<K,BigInteger> entries() { return Collections.unmodifiableMap(entries); }

    public void deposit(K key, BigInteger quantity) {
        Objects.requireNonNull(key);
        if (quantity.signum() > 0) entries.merge(key, quantity, BigInteger::add);
    }

    /** A real vent extraction acknowledges a projected portion of one exact material. */
    public boolean withdraw(K key, BigInteger quantity) {
        BigInteger stock = entries.get(key);
        if (stock == null || quantity.signum() <= 0 || quantity.compareTo(stock) > 0) return false;
        if (stock.equals(quantity)) entries.remove(key);
        else entries.put(key, stock.subtract(quantity));
        return true;
    }

    public boolean pay(int routes, Receiver<K> receiver) {
        if (paying || entries.isEmpty() || routes <= 0) return false;
        boolean changed = false;
        paying = true;
        try {
            int count = Math.min(entries.size(), routes);
            while (count-- > 0) {
                var first = entries.entrySet().iterator().next();
                K key = first.getKey();
                BigInteger available = first.getValue();
                BigInteger issued = receiver.accept(key, available);
                if (issued.signum() < 0 || issued.compareTo(available) > 0)
                    throw new IllegalArgumentException("Industrial yield receiver exceeded its receipt");
                // Receivers may synchronously complete another (legitimate) operation.
                BigInteger left = entries.remove(key).subtract(issued);
                deposit(key, left);
                changed |= issued.signum() > 0;
            }
        } finally {
            paying = false;
        }
        return changed;
    }
}
