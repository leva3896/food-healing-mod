package com.leva.foodhealing.capability;

import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.common.util.INBTSerializable;

public interface IShokugiData extends INBTSerializable<CompoundTag> {
    long getLevel();
    void setLevel(long level);
    void addLevel(long amount);

    int hungerTenths();
    int experienceTenths();
    int supremacyTicks();
    void setHungerTenths(int value);
    void setExperienceTenths(int value);
    void setSupremacyTicks(int value);

    long getEatCount();
    void setEatCount(long count);
    void addEatCount(long amount);
    boolean addNutritionUnits(long units, long threshold);

    long getUnspentSkillPoints();
    void setUnspentSkillPoints(long points);
    void addUnspentSkillPoints(long points);

    long getSpentSkillPoints();
    void setSpentSkillPoints(long points);
    boolean trySpendSkillPoints(long points);

    int getSkillLevel(String skillId);
    void setSkillLevel(String skillId, int level);
    java.util.Map<String, Integer> getAcquiredSkills();
    boolean isFlightAcquisitionValid();
    boolean isAmmoAcquisitionValid();

    long getBaseStatPoints(String statId);
    void setBaseStatPoints(String statId, long points);
    java.util.Map<String, Long> getBaseStats();

    default boolean advancedMigrationReady() { return true; }
    boolean isLegacyMigrationPending();
    long getLegacyShokugiLevel();
    long getLegacyEatCount();

    long guardUntil();
    void setGuardUntil(long tick);
    int rushCount();
    void setRushCount(int count);
    int guardCount();
    void setGuardCount(int count);

    int getRootAccumulatedNutrition();
    void setRootAccumulatedNutrition(int nutrition);
    long getRootAccumulationDeadline();
    void setRootAccumulationDeadline(long gameTime);
    long getRootActiveUntil();
    void setRootActiveUntil(long gameTime);
    long getRootCooldownUntil();
    void setRootCooldownUntil(long gameTime);
    int getRootReservedNutrition();
    void setRootReservedNutrition(int nutrition);

    java.util.Set<String> getDisabledSkills();
    void setDisabledSkills(java.util.Set<String> skills);
    boolean isSkillDisabled(String skillId);
    void setSkillDisabled(String skillId, boolean disabled);
    void toggleSkill(String skillId);

    boolean isDodgeEnabled();
    void setDodgeEnabled(boolean enabled);

    boolean getCrossbowPreference(com.leva.foodhealing.CrossbowSetting setting);
    void setCrossbowPreference(com.leva.foodhealing.CrossbowSetting setting, boolean enabled);
    boolean isCrossbowDataValid();

    void copyFrom(IShokugiData source);
}
