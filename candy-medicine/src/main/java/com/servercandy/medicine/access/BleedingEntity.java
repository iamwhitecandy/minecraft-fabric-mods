package com.servercandy.medicine.access;

public interface BleedingEntity {
    void candyMedicine$addBleedingWound(int duration);
    boolean candyMedicine$removeBleedingWound();
    int candyMedicine$getBleedingWoundCount();
    void candyMedicine$clearBleedingWounds();
}
