package com.akashic.kunftig.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.item.Item.ToolMaterial;

import org.junit.jupiter.api.Test;

/** The numbers are what Minecraft 26.4.1's {@code Player} gives for the same ticks and attack speeds. */
class AttackChargeTest {

    private static final Object SWORD = new Object();
    private static final Object AXE = new Object();
    private static final float SWORD_DELAY = AttackCharge.delay(4.0D + -2.4F);

    private static AttackCharge holding(Object item, int ticks) {
        AttackCharge charge = new AttackCharge();
        charge.tick(item, 0);
        for (int i = 0; i < ticks; i++) {
            charge.tick(item, 0);
        }
        return charge;
    }

    private static float attack(AttackCharge charge, float delay) {
        charge.beginAttack(delay, true);
        float scale = charge.attackScale();
        charge.endAttack();
        return scale;
    }

    @Test
    void theDelayComesFromTheAttackSpeed() {
        assertEquals(12.5F, SWORD_DELAY, 1e-4F);
        assertEquals(5.0F, AttackCharge.delay(4.0D), 0.0F, "mão vazia");
        assertEquals(25.0F, AttackCharge.delay(4.0D + AttackSpeeds.axe(ToolMaterial.STONE)), 1e-4F);
        assertEquals(22.2222F, AttackCharge.delay(4.0D + AttackSpeeds.axe(ToolMaterial.IRON)), 1e-3F);
        assertEquals(20.0F, AttackCharge.delay(4.0D + AttackSpeeds.axe(ToolMaterial.EMERALD)), 0.0F);
        assertEquals(20.0F, AttackCharge.delay(4.0D + AttackSpeeds.hoe("GOLD")), 0.0F);
        assertEquals(5.0F, AttackCharge.delay(4.0D + AttackSpeeds.hoe("EMERALD")), 0.0F);
    }

    @Test
    void theBarFillsAndStaysFull() {
        assertEquals(0.0F, holding(SWORD, 0).scale(0.0F, SWORD_DELAY));
        assertEquals(6 / 12.5F, holding(SWORD, 6).scale(0.0F, SWORD_DELAY), 1e-5F);
        assertTrue(holding(SWORD, 12).scale(0.0F, SWORD_DELAY) < 1.0F);
        assertEquals(1.0F, holding(SWORD, 13).scale(0.0F, SWORD_DELAY));
        assertEquals(1.0F, holding(SWORD, 500).scale(0.0F, SWORD_DELAY));
    }

    @Test
    void theDamageFollowsTheSquare() {
        assertEquals(0.2F, AttackCharge.damageFactor(0.0F));
        assertEquals(0.4F, AttackCharge.damageFactor(0.5F), 1e-6F);
        assertEquals(1.0F, AttackCharge.damageFactor(1.0F), 1e-6F);
        assertFalse(AttackCharge.isFull(0.9F));
        assertTrue(AttackCharge.isFull(0.91F));
    }

    @Test
    void anotherItemRestartsTheCharge() {
        AttackCharge charge = holding(SWORD, 20);
        charge.tick(AXE, 0);
        assertEquals(0.0F, charge.scale(0.0F, 20.0F));
        charge.tick(AXE, 0);
        charge.tick(AXE, 1);
        assertEquals(0.0F, charge.scale(0.0F, 20.0F), "outro subtipo é outro item");
    }

    @Test
    void theSwingSentBeforeItsAttackDoesNotEmptyIt() {
        AttackCharge charge = holding(SWORD, 20);
        charge.swing();
        assertEquals(1.0F, attack(charge, SWORD_DELAY));
        charge.swing();
        assertEquals(0.5F / 12.5F, attack(charge, SWORD_DELAY), 1e-5F, "clicar de novo na hora");
    }

    @Test
    void theAttackMayComeOneTickAfterItsSwing() {
        AttackCharge charge = holding(SWORD, 20);
        charge.swing();
        charge.tick(SWORD, 0);
        assertEquals(1.0F, attack(charge, SWORD_DELAY));
    }

    @Test
    void aMissedSwingCostsTheCharge() {
        AttackCharge charge = holding(SWORD, 20);
        charge.swing();
        for (int i = 0; i < 4; i++) {
            charge.tick(SWORD, 0);
        }
        charge.swing();
        assertEquals(4.5F / 12.5F, attack(charge, SWORD_DELAY), 1e-5F);
    }

    @Test
    void anAttackSentBeforeItsSwingWorksToo() {
        AttackCharge charge = holding(SWORD, 20);
        assertEquals(1.0F, attack(charge, SWORD_DELAY));
        charge.swing();
        for (int i = 0; i < 6; i++) {
            charge.tick(SWORD, 0);
        }
        assertEquals(6.5F / 12.5F, attack(charge, SWORD_DELAY), 1e-5F);
    }

    @Test
    void anAttackInsideAnotherKeepsTheOutersStrength() {
        AttackCharge charge = holding(SWORD, 20);
        charge.beginAttack(SWORD_DELAY, true);
        charge.setItemAttacking(true);
        assertEquals(0.5F / 12.5F, attack(charge, SWORD_DELAY), 1e-5F);
        assertEquals(1.0F, charge.attackScale());
        assertTrue(charge.isItemAttacking());
        charge.endAttack();
        assertFalse(charge.isItemAttacking());
    }

    @Test
    void aMachineThatNeverTicksHitsWithFullStrength() {
        AttackCharge charge = new AttackCharge();
        assertEquals(1.0F, attack(charge, 20.0F));
        assertEquals(1.0F, attack(charge, 20.0F));
    }
}
