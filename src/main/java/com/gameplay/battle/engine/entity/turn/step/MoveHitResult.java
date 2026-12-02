package com.gameplay.battle.engine.entity.turn.step;

import com.gameplay.battle.engine.calculator.damage.DamageResult;
import com.gameplay.battle.engine.entity.unit.BattleUnit;

public record MoveHitResult(BattleUnit target, boolean hit, DamageResult damageResult) {

	public MoveHitResult {
		damageResult = (damageResult == null) ? DamageResult.NONE : damageResult;
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Factory Methods																									*/

	public static MoveHitResult hit(BattleUnit target, DamageResult damageResult) {
		return new MoveHitResult(target, true, damageResult);
	}

	public static MoveHitResult miss(BattleUnit target) {
		return new MoveHitResult(target, false, DamageResult.NONE);
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Getters																										*/

	public boolean isMiss() {
		return !hit;
	}

	public int damage() {
		return damageResult.damage();
	}
}
