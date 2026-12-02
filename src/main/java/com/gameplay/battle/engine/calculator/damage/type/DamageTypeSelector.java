package com.gameplay.battle.engine.calculator.damage.type;

import com.gameplay.battle.engine.calculator.damage.modifier.DamageContext;
import com.gameplay.battle.engine.calculator.damage.modifier.DamageModifier;
import com.gameplay.data.masterdata.attribute.move.MoveCategory;
import com.gameplay.data.masterdata.attribute.move.MoveTag;
import com.gameplay.data.masterdata.template.move.combat.CombatMove;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

public class DamageTypeSelector {

	private record Rule(Predicate<DamageContext> condition, DamageType damageType) {}

	private final List<Rule> rules = new ArrayList<>();

	public DamageTypeSelector whenTag(MoveTag tag, DamageType damageType) {
		return when(context -> context.move().hasTag(context.masteryRank(), tag), damageType);
	}

	public DamageTypeSelector when(Predicate<DamageContext> condition, DamageType damageType) {
		if (condition != null && damageType != null) {
			rules.add(new Rule(condition, damageType));
		}
		return this;
	}

	public DamageType select(DamageContext context) {
		for (Rule rule : rules) {
			if (rule.condition().test(context)) {
				return rule.damageType();
			}
		}

		return byCategory(context.move());
	}

	protected DamageType byCategory(CombatMove move) {
		return (move.getMoveCategory() == MoveCategory.SPECIAL) ? DamageType.SPECIAL : DamageType.PHYSICAL;
	}
}
