package com.gameplay.battle.engine.rule;

import com.gameplay.battle.engine.entity.unit.BattleUnit;

public class SyncEtherRestore {

	/*------------------------------------------------------------------------------------------------------------------
	.	Constants																										*/

	public static final int DEFAULT_TURN_GAIN = 10;
	public static final int DEFAULT_HIT_GAIN = 5;
	public static final int DEFAULT_DODGE_GAIN = 10;

	/*------------------------------------------------------------------------------------------------------------------
	.	Fields																											*/

	private final int turnGain;
	private final int hitGain;
	private final int dodgeGain;

	/*------------------------------------------------------------------------------------------------------------------
	.	Constructor																										*/

	public SyncEtherRestore(int turnGain, int hitGain, int dodgeGain) {
		this.turnGain = Math.max(0, turnGain);
		this.hitGain = Math.max(0, hitGain);
		this.dodgeGain = Math.max(0, dodgeGain);
	}

	public SyncEtherRestore() {
		this(DEFAULT_TURN_GAIN, DEFAULT_HIT_GAIN, DEFAULT_DODGE_GAIN);
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Getters																											*/

	public int getTurnGain() {
		return turnGain;
	}

	public int getHitGain() {
		return hitGain;
	}

	public int getDodgeGain() {
		return dodgeGain;
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Apply																											*/

	public int applyTurnStart(BattleUnit unit) {
		return restore(unit, turnGain(unit));
	}

	public int applyTargeted(BattleUnit attacker, BattleUnit target, boolean hit) {
		return restore(target, targetedGain(attacker, target, hit));
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Gain Rules																										*/

	protected int turnGain(BattleUnit unit) {
		return turnGain;
	}

	protected int targetedGain(BattleUnit attacker, BattleUnit target, boolean hit) {
		if (attacker == null || target == null || attacker.isAlly() == target.isAlly()) {
			return 0;
		}
		return hit ? hitGain : dodgeGain;
	}

	private static int restore(BattleUnit unit, int amount) {
		return (unit == null || amount <= 0) ? 0 : unit.restoreSyncEther(amount);
	}
}
