package com.gameplay.battle.entity.battlefield;

import com.gameplay.battle.entity.fieldeffect.entire.EntireFieldEffect;
import com.gameplay.battle.entity.turn.queue.BattleActionQueue;
import com.gameplay.battle.entity.turn.BattleTurn;
import com.gameplay.battle.entity.unit.BattleUnit;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class BattleField {

	/*------------------------------------------------------------------------------------------------------------------
	.	Battle Result																									*/

	public enum BattleResult {
		ONGOING,
		WIN,
		LOSE,
		DRAW;
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Fields																											*/

	private final BattleSide alliedBattleSide = new BattleSide(this, true);
	private final BattleSide opposingBattleSide = new BattleSide(this, false);
	private final EntireFieldEffect entireFieldEffect = new EntireFieldEffect();
	private final BattleActionQueue battleActionQueue = new BattleActionQueue();

	private BattleTurn currentTurn;

	private int turnCount = 0;

	/*------------------------------------------------------------------------------------------------------------------
	.	Battle Side																										*/

	public BattleSide getAlliedBattleSide() {
		return alliedBattleSide;
	}

	public BattleSide getOpposingBattleSide() {
		return opposingBattleSide;
	}

	public BattleSide getSide(BattleUnit battleUnit) {
		return alliedBattleSide.onSide(battleUnit) ? alliedBattleSide : opposingBattleSide;
	}

	public BattleSide getOpposingSide(BattleUnit battleUnit) {
		return alliedBattleSide.onSide(battleUnit) ? opposingBattleSide : alliedBattleSide;
	}

	public List<BattleUnit> getAllies() {
		return alliedBattleSide.getUnits();
	}

	public List<BattleUnit> getActiveAllies() {
		return alliedBattleSide.getActiveUnits();
	}

	//	Tìm đồng minh của battleUnit
	public List<BattleUnit> getTeammates(BattleUnit battleUnit) {
		return getSide(battleUnit).getActiveUnits();
	}

	public List<BattleUnit> getOpponents() {
		return opposingBattleSide.getUnits();
	}

	public List<BattleUnit> getActiveOpponents() {
		return opposingBattleSide.getActiveUnits();
	}

	//	Tìm kẻ địch của battleUnit
	public List<BattleUnit> getEnemies(BattleUnit battleUnit) {
		return getOpposingSide(battleUnit).getActiveUnits();
	}

	public List<BattleUnit> getUnits() {
		List<BattleUnit> units = new ArrayList<>(getAllies());
		units.addAll(getOpponents());
		return Collections.unmodifiableList(units);
	}

	public List<BattleUnit> getActiveUnits() {
		List<BattleUnit> units = new ArrayList<>(getActiveAllies());
		units.addAll(getActiveOpponents());
		return Collections.unmodifiableList(units);
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Unit Entrance																									*/

	public boolean enterBattleField(BattleUnit battleUnit) {
		if (battleUnit == null || alliedBattleSide.onSide(battleUnit) || opposingBattleSide.onSide(battleUnit)) {
			return false;
		}

		BattleSide side = getSide(battleUnit);

		battleUnit.enterBattleField(this);
		side.enterBattleSide(battleUnit);

		battleActionQueue.add(battleUnit);

		return true;
	}

	public boolean leaveBattleField(BattleUnit battleUnit) {
		boolean left = alliedBattleSide.leaveBattleSide(battleUnit) || opposingBattleSide.leaveBattleSide(battleUnit);

		if (left) {
			battleUnit.enterBattleField(null);
			battleActionQueue.remove(battleUnit);
		}

		return left;
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Turn Flow																										*/

	public BattleActionQueue getBattleActionQueue() {
		return battleActionQueue;
	}
}
