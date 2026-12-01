package com.gameplay.battle.calculator;

import com.gameplay.data.masterdata.attribute.type.PokemonType;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public final class DamageCalculator {

	public static final double STAB = 1.5;
	public static final int RANDOM_FACTOR = 85;

	private DamageCalculator() {}

	public static double baseDamage(int level, int basePower, int attack, int defense) {
		if (basePower <= 0) {
			return 0;
		}

		double levelFactor = 2.0 * Math.max(1, level) / 5.0 + 2.0;
		double ratio = (double) Math.max(1, attack) / Math.max(1, defense);

		return (levelFactor * basePower * ratio) / 5 + 2;
	}

	public static double stab(PokemonType moveType, List<PokemonType> attackerTypes) {
		return (moveType != null && moveType != PokemonType.TYPELESS && attackerTypes.contains(moveType)) ? 1.0 : 1.5;
	}

	public static double getRandomFactor() {
		return (double) ThreadLocalRandom.current().nextInt(RANDOM_FACTOR, 100) / 100;
	}
}
