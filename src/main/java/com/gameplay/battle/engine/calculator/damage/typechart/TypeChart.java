package com.gameplay.battle.engine.calculator.damage.typechart;

import com.gameplay.data.masterdata.attribute.type.PokemonType;
import com.gameplay.data.masterdata.attribute.type.TypeEffectiveness;

import java.util.List;

@FunctionalInterface
public interface TypeChart {

	/*------------------------------------------------------------------------------------------------------------------
	.																													*/

	TypeChart NEUTRAL = (attackType, defendType) -> TypeEffectiveness.NEUTRAL_EFFECTIVE;

	/*------------------------------------------------------------------------------------------------------------------
	.																													*/

	TypeEffectiveness getTypeEffectiveness(PokemonType attackType, PokemonType defendType);

	/*------------------------------------------------------------------------------------------------------------------
	.																													*/

	default TypeEffectiveness[] getTypeEffectivenesses(PokemonType attackType, List<PokemonType> defendTypes) {
		TypeEffectiveness[] typeEffectivenesses = new TypeEffectiveness[defendTypes.size()];
		for (int i = 0; i < typeEffectivenesses.length; ++i) {
			typeEffectivenesses[i] = getTypeEffectiveness(attackType, defendTypes.get(i));
		}
		return typeEffectivenesses;
	}

	default TypeEffectiveness[][] getTypeEffectivenesses(List<PokemonType> attackTypes, List<PokemonType> defendTypes) {
		TypeEffectiveness[][] matchups = new TypeEffectiveness[attackTypes.size()][];
		for (int i = 0; i < matchups.length; i++) {
			matchups[i] = getTypeEffectivenesses(attackTypes.get(i), defendTypes);
		}
		return matchups;
	}

	/*------------------------------------------------------------------------------------------------------------------
	.																													*/

	default double getMultiplier(PokemonType attackType, List<PokemonType> defendTypes) {
		return TypeEffectiveness.getMultiplier(new TypeEffectiveness[][]{getTypeEffectivenesses(attackType, defendTypes)});
	}

	default double getMultiplier(List<PokemonType> attackTypes, List<PokemonType> defendTypes) {
		return TypeEffectiveness.getMultiplier(getTypeEffectivenesses(attackTypes, defendTypes));
	}

	/*------------------------------------------------------------------------------------------------------------------
	.																													*/

	default TypeEffectiveness getTotalTypeEffectiveness(PokemonType attackType, List<PokemonType> defendTypes) {
		return TypeEffectiveness.fromId(TypeEffectiveness.getEffectivenessId(
				new TypeEffectiveness[][]{getTypeEffectivenesses(attackType, defendTypes)}));
	}

	default TypeEffectiveness getTotalTypeEffectiveness(List<PokemonType> attackTypes, List<PokemonType> defendTypes) {
		return TypeEffectiveness.fromId(TypeEffectiveness.getEffectivenessId(getTypeEffectivenesses(attackTypes, defendTypes)));
	}
}
