package com.gameplay.battle.engine.entity.turn.action;

import com.gameplay.data.masterdata.attribute.move.MoveTarget;
import com.gameplay.data.masterdata.template.move.combat.CombatMove;
import com.gameplay.data.masterdata.template.move.combat.MoveMasteryRank;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

public class MoveMasteryRankSelection {

	/*------------------------------------------------------------------------------------------------------------------
	.	Constants																										*/

	public static final int MIN_MASTERY_RANK = 1;

	/*------------------------------------------------------------------------------------------------------------------
	.	Fields																											*/

	private final Map<CombatMove, Integer> masteryRanks = new IdentityHashMap<>();

	/*------------------------------------------------------------------------------------------------------------------
	.	Getters																											*/

	public int get(CombatMove move) {
		return (move == null) ? MIN_MASTERY_RANK : masteryRanks.getOrDefault(move, MIN_MASTERY_RANK);
	}

	public boolean canIncrease(CombatMove move) {
		return move != null && get(move) < move.getMoveMasteryRankList().size();
	}

	public boolean canDecrease(CombatMove move) {
		return move != null && get(move) > MIN_MASTERY_RANK;
	}

	public MoveTarget targetOf(CombatMove move) {
		return (move == null) ? null : move.getMoveTarget(get(move));
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Modify																											*/

	public boolean increase(CombatMove move) {
		if (!canIncrease(move)) {
			return false;
		}

		masteryRanks.put(move, get(move) + 1);
		return true;
	}

	public boolean decrease(CombatMove move) {
		if (!canDecrease(move)) {
			return false;
		}

		masteryRanks.put(move, get(move) - 1);
		return true;
	}

	public void clear() {
		masteryRanks.clear();
	}
}
