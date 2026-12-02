package com.gameplay.battle.engine.calculator.damage;

import com.gameplay.battle.engine.calculator.damage.modifier.DamageContext;
import com.gameplay.battle.engine.calculator.damage.modifier.DamageModifier;
import com.gameplay.battle.engine.calculator.damage.type.AttackTypeSelector;
import com.gameplay.battle.engine.calculator.damage.type.DamageType;
import com.gameplay.battle.engine.calculator.damage.type.DamageTypeSelector;
import com.gameplay.battle.engine.calculator.damage.typechart.StandardTypeChart;
import com.gameplay.battle.engine.calculator.damage.typechart.TypeChart;
import com.gameplay.battle.engine.entity.unit.BattlePokemon;
import com.gameplay.battle.engine.entity.unit.BattleUnit;
import com.gameplay.data.masterdata.attribute.move.MoveCategory;
import com.gameplay.data.masterdata.attribute.stat.StatType;
import com.gameplay.data.masterdata.attribute.type.PokemonType;
import com.gameplay.data.masterdata.attribute.type.TypeEffectiveness;
import com.gameplay.data.masterdata.template.move.combat.CombatMove;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class BattleDamageCalculator {

	/*------------------------------------------------------------------------------------------------------------------
	.	Fields																											*/

	private final TypeChart typeChart;
	private final Random random;
	private final List<DamageModifier> damageModifiers = new ArrayList<>();
	private DamageTypeSelector damageTypeSelector = new DamageTypeSelector();
	private AttackTypeSelector attackTypeSelector = new AttackTypeSelector();

	/*------------------------------------------------------------------------------------------------------------------
	.	Constructor																										*/

	public BattleDamageCalculator(TypeChart typeChart, Random random) {
		this.typeChart = (typeChart == null) ? StandardTypeChart.INSTANCE : typeChart;
		this.random = random;
	}

	public BattleDamageCalculator(TypeChart typeChart) {
		this(typeChart, new Random());
	}

	public BattleDamageCalculator() {
		this(StandardTypeChart.INSTANCE);
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Calculator																										*/

	public DamageResult calculate(BattleUnit attacker, BattleUnit defender, CombatMove combatMove, int rank) {
		return calculate(new DamageContext(attacker, defender, combatMove, rank));
	}

	public DamageResult calculate(DamageContext context) {
		if (context == null || context.attacker() == null || context.target() == null || context.move() == null ||
				context.move().getMoveCategory() == MoveCategory.STATUS) {
			return DamageResult.NONE;
		}

		BattleUnit attacker = context.attacker();
		BattleUnit defender = context.target();
		CombatMove combatMove = context.move();

		int power = modifiedPower(context, combatMove.getBasePower(context.masteryRank()));
		if (power <= 0) {
			return DamageResult.NONE;
		}

		BattlePokemon attackerPokemon = attacker.getPartnerPokemon();
		BattlePokemon defenderPokemon = defender.getPartnerPokemon();

		PokemonType moveType = combatMove.getMoveType();

		double randomFactor = (random == null) ? 1.0 : DamageCalculator.getRandomFactor(random);
		List<PokemonType> attackTypes = attackTypeSelector.select(context);
		double effectiveness = typeChart.getMultiplier(attackTypes, defenderPokemon.getPokemonTypeList());
		TypeEffectiveness typeEffectiveness = typeChart.getTotalTypeEffectiveness(attackTypes, defenderPokemon.getPokemonTypeList());
		double stab = DamageCalculator.stab(moveType, attackerPokemon.getPokemonTypeList());
		double spread = spreadFactor(context.targetCount());

		double[] multipliers = new double[4 + damageModifiers.size()];
		multipliers[0] = stab;
		multipliers[1] = randomFactor;
		multipliers[2] = effectiveness;
		multipliers[3] = spread;

		for (int multiplier = 0; multiplier < damageModifiers.size(); ++multiplier) {
			multipliers[multiplier + 4] = damageModifiers.get(multiplier).damageMultiplier(context);
		}

		DamageType damageType = damageTypeSelector.select(context);
		BattleUnit attackStatOwner = damageType.useOwnStat() ? attacker : defender;
		BattleUnit defenseStatOwner = damageType.useTargetDefensive() ? defender : attacker;
		int damage = DamageCalculator.calculate(level(attacker), power,
				stat(attackStatOwner, damageType.attackStat()),
				stat(defenseStatOwner, damageType.defenseStat()),
				multipliers
		);

		return new DamageResult(damage, power, randomFactor, stab, effectiveness, typeEffectiveness);
	}

	public TypeChart getTypeChart() {
		return typeChart;
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Damage Type	Selection																							*/

	public DamageTypeSelector getDamageTypeSelector() {
		return damageTypeSelector;
	}

	public void setDamageTypeSelector(DamageTypeSelector damageTypeSelector) {
		if (damageTypeSelector != null) {
			this.damageTypeSelector = damageTypeSelector;
		}
	}

	public AttackTypeSelector getAttackTypeSelector() {
		return attackTypeSelector;
	}

	public void setAttackTypeSelector(AttackTypeSelector attackTypeSelector) {
		if (attackTypeSelector != null) {
			this.attackTypeSelector = attackTypeSelector;
		}
	}

	private static double spreadFactor(int targetCount) {
		return (targetCount <= 1) ? 1.0 : 1.0 / targetCount;
	}

	private static int stat(BattleUnit owner, StatType statType) {
		return owner.getPartnerPokemon().getStatTracker().getStat(statType);
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Modifiers																										*/

	public void addModifier(DamageModifier modifier) {
		if (modifier != null) {
			damageModifiers.add(modifier);
		}
	}

	public boolean removeModifier(DamageModifier modifier) {
		return damageModifiers.remove(modifier);
	}

	private int modifiedPower(DamageContext context, int basePower) {
		int power = basePower;
		for (DamageModifier modifier : damageModifiers) {
			power = modifier.modifyPower(context, power);
		}
		return Math.max(0, power);
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Data Access																										*/

	private static int level(BattleUnit unit) {
		return unit.getUnitProfile().getLevel();
	}
}
