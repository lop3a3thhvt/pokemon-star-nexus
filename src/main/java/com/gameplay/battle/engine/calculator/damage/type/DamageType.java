package com.gameplay.battle.engine.calculator.damage.type;

import com.gameplay.data.masterdata.attribute.stat.StatType;

public record DamageType(boolean useOwnStat, StatType attackStat, boolean useTargetDefensive, StatType defenseStat) {
	public static final DamageType PHYSICAL = new DamageType(true, StatType.ATTACK, true, StatType.DEFENSE);

	public static final DamageType SPECIAL = new DamageType(true, StatType.SPECIAL_ATTACK, true, StatType.SPECIAL_DEFENSE);

	public static final DamageType DEFENSE_PRESS = new DamageType(true, StatType.DEFENSE, true, StatType.DEFENSE);

	public static final DamageType SPECIAL_ON_PHYSICAL = new DamageType(true, StatType.SPECIAL_ATTACK, true, StatType.DEFENSE);

	public static final DamageType PHYSICAL_ON_SPECIAL = new DamageType(true, StatType.ATTACK, true, StatType.SPECIAL_DEFENSE);

	public static final DamageType PHYSICAL_TRICK = new DamageType(false, StatType.ATTACK, true, StatType.DEFENSE);
}
