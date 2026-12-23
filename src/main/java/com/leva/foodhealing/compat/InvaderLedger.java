package com.leva.foodhealing.compat;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import java.util.UUID;

/** Immutable validated entity snapshot. Remaining - compensation is the compensated balance. */
public record InvaderLedger(UUID entity, int base, String l2, double scale, double capacity,
                            double remaining, double compensation, State state, long generation,
                            boolean attempted, boolean accepted, UUID finisher) {
    public static final String KEY = "foodhealing:invader_break_realm";
    public static final int VERSION = 1;
    private static final UUID NONE = new UUID(0, 0);
    public enum State { ACTIVE, RESERVED, ACCEPTED, VETOED }

    public static InvaderLedger create(UUID entity, int base, String identity, double scale) {
        double capacity = base * scale;
        InvaderLedger value = new InvaderLedger(entity, base, identity, scale, capacity, capacity, 0, State.ACTIVE, 0, false, false, NONE);
        return value.valid() ? value : null;
    }
    public boolean valid() {
        if (entity == null || finisher == null || state == null || base < 1 || base > 1_000_000_000
                || !("absent".equals(l2) || "unsupported".equals(l2) || InvaderArtifactGate.L2_EXACT.equals(l2))
                || !Double.isFinite(scale) || scale <= 0 || !Double.isFinite(capacity) || capacity <= 0
                || Double.compare(capacity, base * scale) != 0 || !Double.isFinite(remaining)
                || remaining < 0 || remaining > capacity || !Double.isFinite(compensation)
                || Math.abs(compensation) > Math.ulp(remaining) || (remaining == capacity && compensation < 0)) return false;
        if (!InvaderArtifactGate.L2_EXACT.equals(l2) && scale != 1) return false;
        return switch (state) {
            case ACTIVE -> remaining > 0 && generation == 0 && !attempted && !accepted && finisher.equals(NONE);
            case RESERVED -> remaining == 0 && compensation == 0 && generation == 1 && !accepted && !finisher.equals(NONE);
            case ACCEPTED -> remaining == 0 && compensation == 0 && generation == 1 && attempted && accepted && !finisher.equals(NONE);
            case VETOED -> remaining == 0 && compensation == 0 && generation == 1 && attempted && !accepted && !finisher.equals(NONE);
        };
    }
    public static InvaderLedger read(CompoundTag n, UUID entity) {
        if (!n.contains("version", Tag.TAG_INT) || n.getInt("version") != VERSION || !n.hasUUID("entityUUID")
                || !n.getUUID("entityUUID").equals(entity) || !n.hasUUID("finisher")
                || !n.contains("base", Tag.TAG_INT) || !n.contains("l2", Tag.TAG_STRING) || !n.contains("state", Tag.TAG_STRING)
                || !n.contains("generation", Tag.TAG_LONG)) return null;
        for (String key : new String[]{"scale", "capacity", "remaining", "compensation"}) if (!n.contains(key, Tag.TAG_DOUBLE)) return null;
        for (String key : new String[]{"deathAttempted", "deathAccepted"})
            if (!n.contains(key, Tag.TAG_BYTE) || n.getByte(key) < 0 || n.getByte(key) > 1) return null;
        try {
            var value = new InvaderLedger(entity, n.getInt("base"), n.getString("l2"), n.getDouble("scale"),
                    n.getDouble("capacity"), n.getDouble("remaining"), n.getDouble("compensation"), State.valueOf(n.getString("state")),
                    n.getLong("generation"), n.getBoolean("deathAttempted"), n.getBoolean("deathAccepted"), n.getUUID("finisher"));
            return value.valid() ? value : null;
        } catch (IllegalArgumentException malformed) { return null; }
    }
    public CompoundTag save() {
        CompoundTag n = new CompoundTag();
        n.putInt("version", VERSION); n.putUUID("entityUUID", entity); n.putInt("base", base); n.putString("l2", l2);
        n.putDouble("scale", scale); n.putDouble("capacity", capacity); n.putDouble("remaining", remaining);
        n.putDouble("compensation", compensation); n.putString("state", state.name()); n.putLong("generation", generation);
        n.putBoolean("deathAttempted", attempted); n.putBoolean("deathAccepted", accepted); n.putUUID("finisher", finisher);
        return n;
    }
    public InvaderLedger debit(float amount, UUID player) {
        if (state != State.ACTIVE || !Float.isFinite(amount) || amount <= 0 || amount == Float.MAX_VALUE) return this;
        // Error-free TwoDiff followed by TwoSum retains small native floats at large capacities.
        double difference = remaining - (double) amount;
        double virtual = remaining - difference;
        double error = (remaining - (difference + virtual)) + (virtual - amount);
        double low = error - compensation;
        double next = difference + low;
        double lowVirtual = next - difference;
        double residual = (difference - (next - lowVirtual)) + (low - lowVirtual);
        if (next < 0 || (next == 0 && residual <= 0))
            return new InvaderLedger(entity, base, l2, scale, capacity, 0, 0, State.RESERVED, 1, false, false, player);
        if (next == 0) { next = residual; residual = 0; }
        var value = new InvaderLedger(entity, base, l2, scale, capacity, next, -residual, State.ACTIVE, 0, false, false, NONE);
        return value.valid() ? value : null;
    }
    public InvaderLedger attempt() {
        return new InvaderLedger(entity, base, l2, scale, capacity, remaining, compensation, state, generation, true, false, finisher);
    }
    public InvaderLedger deathResult(boolean canceled) {
        return new InvaderLedger(entity, base, l2, scale, capacity, 0, 0, canceled ? State.VETOED : State.ACCEPTED, generation, true, !canceled, finisher);
    }
}
