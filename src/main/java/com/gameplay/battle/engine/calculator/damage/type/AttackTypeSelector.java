package com.gameplay.battle.engine.calculator.damage.type;

import com.gameplay.battle.engine.calculator.damage.modifier.DamageContext;
import com.gameplay.battle.engine.calculator.damage.modifier.DamageModifier;
import com.gameplay.data.masterdata.attribute.move.MoveTag;
import com.gameplay.data.masterdata.attribute.type.PokemonType;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

public class AttackTypeSelector {

	private record Rule(Predicate<DamageContext> condition, List<PokemonType> extraTypes) {}

	private final List<Rule> rules = new ArrayList<>();

	public AttackTypeSelector whenTag(MoveTag tag, PokemonType... extraTypes) {
		return when(context -> context.move().hasTag(context.masteryRank(), tag), extraTypes);
	}

	public AttackTypeSelector when(Predicate<DamageContext> condition, PokemonType... extraTypes) {
		if (condition != null && extraTypes != null && extraTypes.length > 0) {
			rules.add(new Rule(condition, List.of(extraTypes)));
		}
		return this;
	}

	public List<PokemonType> select(DamageContext context) {
		List<PokemonType> types = new ArrayList<>();
		types.add(context.move().getMoveType());

		for (Rule rule : rules) {
			if (rule.condition().test(context)) {
				for (PokemonType type : rule.extraTypes()) {
					if (!types.contains(type)) {
						types.add(type);
					}
				}
			}
		}

		return List.copyOf(types);
	}
}
