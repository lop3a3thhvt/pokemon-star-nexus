package com.gameplay.battle.entity.battlefield;

import com.gameplay.battle.entity.fieldeffect.side.SideFieldEffect;
import com.gameplay.battle.entity.unit.BattleUnit;

import java.util.ArrayList;
import java.util.List;

public class BattleSide {

	/*------------------------------------------------------------------------------------------------------------------
	.	Fields																											*/

	private final BattleField battleField;
	private final boolean isAlliedSide;
	private final List<BattleUnit> units = new ArrayList<>();
	private final SideFieldEffect sideFieldEffect;

	/*------------------------------------------------------------------------------------------------------------------
	.	Constructor																										*/

	public BattleSide(BattleField battleField, boolean isAlliedSide) {
		this.battleField = battleField;
		this.isAlliedSide = isAlliedSide;
		this.sideFieldEffect = new SideFieldEffect();
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Getters																											*/

	public BattleField getBattleField() {
		return battleField;
	}

	public boolean isAlliedSide() {
		return isAlliedSide;
	}

	public SideFieldEffect getSideFieldEffect() {
		return sideFieldEffect;
	}

	public List<BattleUnit> getUnits() {
		return units;
	}

	public List<BattleUnit> getActiveUnits() {
		return units.stream().filter(u -> !u.isFainted()).toList();
	}

	public boolean onSide(BattleUnit battleUnit) {
		return units.contains(battleUnit);
	}

	public boolean isEmpty() {
		return units.isEmpty();
	}

	public boolean isDefeated() {
		return !isEmpty() && units.stream().allMatch(BattleUnit::isFainted);
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Enter and Leave Side																							*/

	public void enterBattleSide(BattleUnit battleUnit) {
		units.add(battleUnit);
	}

	public boolean leaveBattleSide(BattleUnit battleUnit) {
		boolean left = units.remove(battleUnit);

		return left;
	}
}
