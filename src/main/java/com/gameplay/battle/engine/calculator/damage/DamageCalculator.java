package com.gameplay.battle.engine.calculator.damage;

import com.gameplay.battle.engine.calculator.damage.typechart.TypeChart;
import com.gameplay.data.masterdata.attribute.type.PokemonType;

import java.util.List;
import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;

public final class DamageCalculator {

	/*------------------------------------------------------------------------------------------------------------------
	.	Constants																										*/

	public static final double STAB = 1.5;
	public static final int RANDOM_FACTOR = 85;

	/*------------------------------------------------------------------------------------------------------------------
	.	Constructor																										*/

	private DamageCalculator() {}

	/*------------------------------------------------------------------------------------------------------------------
	.	Calculator																										*/

	public static double baseDamage(int level, int basePower, int attack, int defense) {
		if (basePower <= 0) {
			return 0;
		}

		double levelFactor = 2.0 * Math.max(1, level) / 5.0 + 2.0;
		double ratio = (double) Math.max(1, attack) / Math.max(1, defense);

		return (levelFactor * basePower * ratio) / 5 + 2;
	}

	public static int calculate(int level, int power, int attack, int defense, double... multipliers) {
		int damage = (int) Math.round(baseDamage(level, power, attack, defense));

		for (double multiplier : multipliers) {
			if (multiplier <= 0) {
				return 0;
			}

			damage = (int) Math.round(damage * multiplier);
		}

		return Math.max(0, damage);
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Check Multiplier																								*/

	public static double stab(PokemonType moveType, List<PokemonType> attackerTypes) {
		return (moveType != null && moveType != PokemonType.TYPELESS && attackerTypes.contains(moveType)) ? STAB : 1.0;
	}

	public static double getRandomFactor(Random random) {
		return (RANDOM_FACTOR + random.nextInt(100 - RANDOM_FACTOR + 1)) / 100.0;
	}

	public static double getTypeEffectiveness(TypeChart typeChart, PokemonType pokemonType, List<PokemonType> defensiveTypes) {
		return pokemonType == null ? 1.0 : typeChart.getMultiplier(pokemonType, defensiveTypes);
	}
}
