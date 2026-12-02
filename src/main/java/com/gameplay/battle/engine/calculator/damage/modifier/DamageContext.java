package com.gameplay.battle.engine.calculator.damage.modifier;

import com.gameplay.battle.engine.entity.unit.BattleUnit;
import com.gameplay.data.masterdata.template.move.combat.CombatMove;

public record DamageContext(BattleUnit attacker, BattleUnit target, CombatMove move, int masteryRank, int targetCount) {
	public DamageContext {
		targetCount = Math.max(1, targetCount);
	}

	public DamageContext(BattleUnit attacker, BattleUnit target, CombatMove move, int masteryRank) {
		this(attacker, target, move, masteryRank, 1);
	}

	public boolean isMultiTarget() {
		return targetCount > 1;
	}
}
