package com.gameplay.battle.engine.calculator.accuracy;

import com.gameplay.battle.engine.calculator.damage.modifier.DamageContext;
import com.gameplay.battle.engine.entity.unit.BattleUnit;
import com.gameplay.data.masterdata.attribute.stat.StatType;

import java.util.Random;

public class BattleAccuracyCalculator {

	/*------------------------------------------------------------------------------------------------------------------
		.																												*/

	public static final double SURE_HIT_ACCURACY = 100.0;
	public static final double NO_ACCURACY_CHECK = -1.0;

	/*------------------------------------------------------------------------------------------------------------------
		.																												*/

	private final Random random;

	/*------------------------------------------------------------------------------------------------------------------
		.																												*/

	public BattleAccuracyCalculator(Random random) {
		this.random = random;
	}

	public BattleAccuracyCalculator() {
		this(new Random());
	}

	/*------------------------------------------------------------------------------------------------------------------
		.																												*/

	public boolean rollHit(DamageContext context) {
		if (skipsAccuracyCheck(context)) {
			return true;
		}

		double chance = hitChance(context);

		if (chance >= 1.0 || random == null) {
			return true;
		}
		if (chance <= 0.0) {
			return false;
		}

		return random.nextDouble() < chance;
	}

	public boolean skipsAccuracyCheck(DamageContext context) {
		return accuracy(context) == NO_ACCURACY_CHECK;
	}

	public double hitChance(DamageContext context) {
		if (skipsAccuracyCheck(context)) {
			return 1.0;
		}

		return accuracy(context) / SURE_HIT_ACCURACY * accuracyRatio(context);
	}

	public double accuracyRatio(DamageContext context) {
		double evasion = evasivenessStat(context.target());
		if (evasion <= 0) {
			return Double.POSITIVE_INFINITY;
		}

		return accuracyStat(context.attacker()) / evasion;
	}

	/*------------------------------------------------------------------------------------------------------------------
		.																												*/

	protected double accuracy(DamageContext context) {
		return context.move().getMoveMasteryRank(context.masteryRank()).getAccuracy();
	}

	protected double accuracyStat(BattleUnit unit) {
		return unit.getPartnerPokemon().getStatTracker().getAccuracyStat(StatType.ACCURACY);
	}

	protected double evasivenessStat(BattleUnit unit) {
		return unit.getPartnerPokemon().getStatTracker().getAccuracyStat(StatType.EVASIVENESS);
	}
}
