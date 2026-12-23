package com.leva.foodhealing;

/** Full-auto attack clock, independent of vanilla reload. 500 RPM per tier, 600 while empowered. */
public final class CrossbowShotClock {
    private long credit;
    public static boolean supportedLevel(long level) { return level >= 0 && level <= 5; }
    public int tick(int level) { return tick(level,false); }
    public int tick(int level, boolean empowered) {
        if (!supportedLevel(level)) { reset(); return 0; }
        credit += (empowered ? SkillTuning.ATTACK_FAST : SkillTuning.ATTACK_NORMAL) * (level + 1L);
        int due = (int)(credit / 12L);
        credit %= 12L;
        return due;
    }
    /** QC0 compatibility for the original scheduler regression suite. */
    public boolean tick() { return tick(0) != 0; }
    public void reset() { credit = 0; }
    public int credit() { return (int)credit; }
}
