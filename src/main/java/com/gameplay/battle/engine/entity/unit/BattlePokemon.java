package com.gameplay.battle.engine.entity.unit;

import com.gameplay.battle.engine.entity.turn.step.EndStepResult;
import com.gameplay.battle.engine.entity.turn.step.StartStepResult;
import com.gameplay.battle.engine.entity.unit.stat.StatTracker;
import com.gameplay.data.masterdata.attribute.battle.StatusCondition;
import com.gameplay.data.masterdata.attribute.stat.StatType;
import com.gameplay.data.masterdata.attribute.type.PokemonType;
import com.gameplay.data.masterdata.template.pokemon.form.PokemonForm;
import com.gameplay.data.masterdata.template.unit.PartnerPokemon;
import com.gameplay.data.masterdata.template.unit.phase.StarBattleMode;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public class BattlePokemon {

	/*------------------------------------------------------------------------------------------------------------------
	.	Constants																										*/

	private static final int MAX_FROZEN_TURN = 4;
	private static final double FREEZE_THAW_CHANCE = 0.2;
	private static final double FULLY_PARALYZED_CHANCE = 0.25;

	/*------------------------------------------------------------------------------------------------------------------
	.	Fields																											*/

	private final BattleUnit battleUnit;
	private final PartnerPokemon partnerPokemon;
	private PokemonForm currentForm;
	private List<PokemonType> pokemonTypeList;

	private final StatTracker statTracker;

	private int damageTaken;
	private boolean fainted;									//	Cờ gục riêng: HP không tự suy ra gục (tránh isFainted <-> getCurrentHP gọi vòng nhau)

	private StatusCondition statusCondition;
	private int sleepRemainingTurn;
	private int freezeRemainingTurn;
	private int badlyPoisonTurn;

	private boolean enduringEffect;

	/*------------------------------------------------------------------------------------------------------------------
	.	Constructor																										*/

	protected BattlePokemon(BattleUnit battleUnit, PartnerPokemon partnerPokemon, StarBattleMode currentMode) {
		this.battleUnit = battleUnit;
		this.partnerPokemon = partnerPokemon;
		this.currentForm = currentMode.getPokemonForm();
		this.pokemonTypeList = new ArrayList<>(this.currentForm.getTypeList());

		this.statTracker = new StatTracker(battleUnit.getUnitProfile(), this.battleUnit.getCurrentBattleMode().getUnitBaseStat());

		this.damageTaken = 0;
		this.fainted = false;

		this.statusCondition = StatusCondition.NONE;
		this.sleepRemainingTurn = 0;
		this.freezeRemainingTurn = 0;
		this.badlyPoisonTurn = 0;

		this.enduringEffect = false;
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Getters																											*/

	public BattleUnit getBattleUnit() {
		return battleUnit;
	}

	public PartnerPokemon getPartnerPokemon() {
		return partnerPokemon;
	}

	//	Gục khi đã bị hạ hết máu (ở phase cuối); máu tối đa <= 0 (dữ liệu hỏng) cũng coi là gục để trận không treo
	public boolean isFainted() {
		return fainted || getMaxHP() <= 0;
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	HP Controller																									*/

	//	Còn sống thì tối thiểu 1 HP (máu về 0 đã được xử lý ở takeDamage: sang phase sau hoặc gục)
	public int getCurrentHP() {
		int maxHP = getMaxHP();
		if (fainted || maxHP <= 0) {
			return 0;
		}

		return Math.clamp(maxHP - damageTaken, 1, maxHP);
	}

	public int getMaxHP() {
		return statTracker.getStat(StatType.HP);
	}

	public int getDamageTaken() {
		return fainted ? getMaxHP() : damageTaken;
	}

	public double getHPPercentage() {
		return getMaxHP () <= 0 ? 0 : (double) getCurrentHP() / getMaxHP();
	}

	public int takeDamage(int damage) {
		return applyDamage(damage);
	}

	private int applyDamage(int damage) {
		if (damage <= 0 || fainted) {
			return 0;
		}

		int currentHP = getCurrentHP();
		int damageDealt = Math.min(currentHP, damage);

		if (damageDealt >= currentHP && battleUnit.advancePhaseOnDepleted()) {
			return damageDealt;
		}

		if (damageDealt >= currentHP) {
			this.fainted = true;
			this.damageTaken = getMaxHP();
			removeStatusCondition();
		} else {
			this.damageTaken = getMaxHP() - (currentHP - damageDealt);
		}

		return damageDealt;
	}

	void restoreForNewPhase() {
		this.damageTaken = 0;
		removeStatusCondition();
	}

	public int restoreHP(int healAmount) {
		if (healAmount <= 0 || fainted || getCurrentHP() == getMaxHP()) {
			return 0;
		}

		int healed = Math.min(getMaxHP() - getCurrentHP(), healAmount);
		this.damageTaken = getMaxHP() - (getCurrentHP() + healed);

		return healed;
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Form Controller																									*/

	public PokemonForm getCurrentForm() {
		return currentForm;
	}

	public int changeForm(PokemonForm pokemonForm) {
		if (this.currentForm == pokemonForm) {
			return 0;
		}

		this.currentForm = pokemonForm;
		this.pokemonTypeList = List.copyOf(this.currentForm.getTypeList());

		return 1;
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Type Controller																									*/

	public List<PokemonType> getPokemonTypeList() {
		return Collections.unmodifiableList(pokemonTypeList);
	}

	public boolean hasType(PokemonType pokemonType) {
		return pokemonTypeList.contains(pokemonType);
	}

	public boolean addType(PokemonType pokemonType) {
		if (pokemonType == null || pokemonTypeList.contains(pokemonType)) {
			return false;
		}

		this.pokemonTypeList.add(pokemonType);

		return true;
	}

	public boolean removeType(PokemonType pokemonType) {
		if (pokemonType == null || !pokemonTypeList.contains(pokemonType)) {
			return false;
		}

		this.pokemonTypeList.remove(pokemonType);
		if (pokemonTypeList.isEmpty()) {
			pokemonTypeList.add(PokemonType.TYPELESS);
		}

		return true;
	}

	public boolean overrideType(PokemonType pokemonType) {
		if (pokemonType == null || (pokemonTypeList.size() == 1 && pokemonTypeList.contains(pokemonType))) {
			return false;
		}

		this.pokemonTypeList.clear();
		this.pokemonTypeList.add(pokemonType);

		return true;
	}

	public void resetTypes() {
		pokemonTypeList.clear();
		pokemonTypeList.addAll(this.currentForm.getTypeList());
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Stat Tracker																									*/

	public StatTracker getStatTracker() {
		return statTracker;
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	State Controller																								*/

	public void resetState() {
		this.pokemonTypeList = List.copyOf(this.currentForm.getTypeList());
		resetTypes();
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Status Condition Controller																						*/

	public StatusCondition getStatusCondition() {
		return statusCondition;
	}

	public boolean affectedByStatusCondition() {
		return statusCondition != StatusCondition.NONE;
	}

	public int getAsleepTurn() {
		if (statusCondition == StatusCondition.SLEEP) {
			return sleepRemainingTurn;
		}
		return 0;
	}

	public boolean applyStatusCondition(StatusCondition statusCondition) {
		if (statusCondition == null || statusCondition == StatusCondition.NONE || this.statusCondition != StatusCondition.NONE) {
			return false;
		}

		this.statusCondition = statusCondition;
		if (this.statusCondition == StatusCondition.SLEEP) {
			this.sleepRemainingTurn = ThreadLocalRandom.current().nextInt(1, 4);
		} else if (this.statusCondition == StatusCondition.FREEZE) {
			this.freezeRemainingTurn = MAX_FROZEN_TURN;
		}

		return true;
	}

	public boolean removeStatusCondition() {
		if (this.statusCondition == StatusCondition.NONE) {
			return false;
		}

		this.statusCondition = StatusCondition.NONE;
		this.sleepRemainingTurn = 0;
		this.freezeRemainingTurn = 0;

		return true;
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Effect																											*/

	public void applyEnduringEffect() {
		this.enduringEffect = true;
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Turn Flow																										*/

	public void startStep(StartStepResult result) {
		result.setStartStepResult(startStepResult());
	}

	public StartStepResult.Result startStepResult() {
		if (isFainted()) {
			return StartStepResult.Result.FAINTED;
		}

		ThreadLocalRandom random = ThreadLocalRandom.current();

		if (statusCondition == StatusCondition.SLEEP) {
			if (sleepRemainingTurn > 0) {
				sleepRemainingTurn--;
				return StartStepResult.Result.ASLEEP;
			}

			removeStatusCondition();
			return StartStepResult.Result.WOKE_UP;
		}

		if (statusCondition == StatusCondition.FREEZE) {
			if (random.nextDouble() < FREEZE_THAW_CHANCE) {
				removeStatusCondition();
				return StartStepResult.Result.THAWED;
			}

			if (freezeRemainingTurn > 0) {
				freezeRemainingTurn--;
				return StartStepResult.Result.FROZEN;
			}

			removeStatusCondition();
			return StartStepResult.Result.THAWED;
		}

		return StartStepResult.Result.ACT;
	}

	public boolean canActNow() {
		return !isFainted() && statusCondition != StatusCondition.FREEZE &&statusCondition != StatusCondition.SLEEP;
	}

	public boolean isFullyParalyzed() {
		return statusCondition == StatusCondition.PARALYSIS && ThreadLocalRandom.current().nextDouble() < FULLY_PARALYZED_CHANCE;
	}

	public void endStep(EndStepResult result) {}
}