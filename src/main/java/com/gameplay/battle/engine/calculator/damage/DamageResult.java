package com.gameplay.battle.engine.calculator.damage;

import com.gameplay.data.masterdata.attribute.type.TypeEffectiveness;

public record DamageResult(int damage, int power, double random, double stab, double effectiveness, TypeEffectiveness typeEffectiveness) {
	public static final DamageResult NONE =
			new DamageResult(0, 0, 1.0, 1.0, 1.0, TypeEffectiveness.NEUTRAL_EFFECTIVE);
}
