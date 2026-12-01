package com.servercandy.stamina.data;

public interface PlayerStaminaAccess {
    float candyStamina$getStamina();
    void candyStamina$setStamina(float stamina);
    boolean candyStamina$consumeStamina(float amount);
    boolean candyStamina$isExhausted();
    void candyStamina$setExhausted(boolean exhausted);
    int candyStamina$getRegenDelay();
    void candyStamina$setRegenDelay(int delay);
    boolean candyStamina$canJump();
    boolean candyStamina$canSprint();
    boolean candyStamina$canPunch();
}
