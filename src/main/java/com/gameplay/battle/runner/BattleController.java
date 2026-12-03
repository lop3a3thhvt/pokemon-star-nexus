package com.gameplay.battle.runner;

import com.gameplay.battle.engine.entity.turn.BattleTurn;
import com.gameplay.battle.engine.entity.turn.action.MoveMasteryRankSelection;
import com.gameplay.battle.engine.entity.unit.BattleUnit;
import com.gameplay.data.masterdata.template.move.Move;
import com.gameplay.data.masterdata.template.move.combat.CombatMove;

import java.util.List;

public interface BattleController {
	Move chooseMove(BattleTurn turn);

	List<BattleUnit> chooseTarget(BattleTurn turn, Move move);

	default int chooseMasteryRank(BattleTurn turn, CombatMove move) {
		return MoveMasteryRankSelection.MIN_MASTERY_RANK;
	}
}
