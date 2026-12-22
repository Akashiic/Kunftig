package com.akashic.kunftig.combat;

import java.util.ArrayDeque;
import java.util.Deque;

import net.minecraft.entity.player.EntityPlayer;

/**
 * The attack strength of 1.9+, one per player ({@code Player#attackStrengthTicker} of Minecraft 26.4.1): it counts the
 * ticks since the last attack, miss or change of item, and the weapon's attack speed says how many fill it. No
 * Minecraft state in here besides {@link #of}: the ticks, the item and the speed are handed in.
 */
public final class AttackCharge {

    /** {@code EntityPlayer} implements it (a mixin). */
    public interface Holder {

        AttackCharge kunftig$attackCharge();
    }

    /** An attack under way: its strength, and whether the item is doing the damage itself. */
    private static final class Attack {

        final float scale;
        final float health;
        boolean byItem;
        boolean itemHit;

        Attack(float scale, float health) {
            this.scale = scale;
            this.health = health;
        }
    }

    /** How long after its swing an attack may still arrive (they are sent together). */
    private static final int SWING_WINDOW = 2;
    private static final int NONE = -1;

    private final Deque<Attack> attacks = new ArrayDeque<>();
    private int ticks;
    private boolean ticked;
    private Object item;
    private int variant;
    private int beforeSwing = NONE;

    /** The player's; null when the feature is disabled. */
    public static AttackCharge of(EntityPlayer player) {
        return player instanceof Holder ? ((Holder) player).kunftig$attackCharge() : null;
    }

    /** {@code getCurrentItemAttackStrengthDelay}: ticks to a full charge. */
    public static float delay(double attackSpeed) {
        return (float) (1.0D / attackSpeed * 20.0D);
    }

    /** {@code baseDamageScaleFactor}: what an attack of this strength keeps of the weapon's damage. */
    public static float damageFactor(float scale) {
        return 0.2F + scale * scale * 0.8F;
    }

    /** From here an attack can be critical or knock back for sprinting. */
    public static boolean isFull(float scale) {
        return scale > 0.9F;
    }

    /**
     * The end of a player's tick.
     *
     * @param held    the item in hand (null: none); another one restarts the charge
     * @param variant which one of the item's subtypes (items of their own since 1.13); 0 for one that wears out
     */
    public void tick(Object held, int variant) {
        ticked = true;
        attacks.clear();
        ticks++;
        if (held != item || variant != this.variant) {
            item = held;
            this.variant = variant;
            reset();
        }
    }

    public void reset() {
        ticks = 0;
        beforeSwing = NONE;
    }

    /** {@code getAttackStrengthScale}. */
    public float scale(float partial, float delay) {
        return scale(ticks, partial, delay);
    }

    private static float scale(int ticks, float partial, float delay) {
        return Math.max(0.0F, Math.min(1.0F, (ticks + partial) / delay));
    }

    /**
     * Server: the arm swing restarts the charge, as in 1.9+. But 1.7.10's client sends it before the attack (later
     * ones, after), so the charge it had is kept for the attack that comes with it.
     */
    public void swing() {
        int before = ticks;
        reset();
        beforeSwing = before;
    }

    public void beginAttack(float delay, boolean restart) {
        beginAttack(delay, restart, 0.0F);
    }

    /** An attack begins on a target of this health; until {@link #endAttack} it has the strength of this moment. */
    public void beginAttack(float delay, boolean restart, float health) {
        float scale = 1.0F; // a machine's fake player, which never ticks, has no charge to wait for
        if (ticked) {
            int charge = beforeSwing != NONE && ticks <= SWING_WINDOW ? beforeSwing + ticks : ticks;
            scale = scale(charge, 0.5F, delay);
        }
        attacks.push(new Attack(scale, health));
        if (restart) {
            reset();
        }
    }

    public void endAttack() {
        attacks.poll();
    }

    /** The strength of the attack under way; 1 outside one. */
    public float attackScale() {
        Attack attack = attacks.peek();
        return attack == null ? 1.0F : attack.scale;
    }

    /** Around {@code Item#onLeftClickEntity}: a mod's weapon may do its own damage there. */
    public void setItemAttacking(boolean on) {
        Attack attack = attacks.peek();
        if (attack != null) {
            attack.byItem = on;
        }
    }

    /** The item's own damage reached something. */
    public void itemHit() {
        Attack attack = attacks.peek();
        if (attack != null) {
            attack.itemHit = true;
        }
    }

    public boolean hasItemHit() {
        Attack attack = attacks.peek();
        return attack != null && attack.itemHit;
    }

    /** The target's health when the attack under way began. */
    public float healthBefore() {
        Attack attack = attacks.peek();
        return attack == null ? 0.0F : attack.health;
    }

    public boolean isItemAttacking() {
        Attack attack = attacks.peek();
        return attack != null && attack.byItem;
    }
}
