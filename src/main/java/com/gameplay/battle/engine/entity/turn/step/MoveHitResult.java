package com.gameplay.battle.engine.entity.turn.step;

import com.gameplay.battle.engine.calculator.damage.DamageResult;
import com.gameplay.battle.engine.entity.unit.BattleUnit;

public record MoveHitResult(BattleUnit target, boolean hit, DamageResult damageResult, int syncEtherRestore) {

	public MoveHitResult {
		damageResult = (damageResult == null) ? DamageResult.NONE : damageResult;
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Factory Methods																									*/

	public static MoveHitResult hit(BattleUnit target, DamageResult damageResult, int syncEtherRestore) {
		return new MoveHitResult(target, true, damageResult, syncEtherRestore);
	}

	public static MoveHitResult miss(BattleUnit target, int syncEtherRestore) {
		return new MoveHitResult(target, false, DamageResult.NONE, syncEtherRestore);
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
