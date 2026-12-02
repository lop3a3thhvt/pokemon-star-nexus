package com.gameplay.battle.engine.calculator.damage.modifier;

import com.gameplay.battle.engine.entity.unit.BattleUnit;
import com.gameplay.data.masterdata.template.move.combat.CombatMove;

public interface DamageModifier {

	default int modifyPower(DamageContext context, int power) {
		return power;
	}

	default double damageMultiplier(DamageContext context) {
		return 1.0;
	}
}
