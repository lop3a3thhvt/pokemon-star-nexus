package com.gameplay.battle.engine.entity.turn.action;

import com.gameplay.battle.engine.entity.turn.BattleTurn;
import com.gameplay.battle.engine.entity.unit.BattleUnit;
import com.gameplay.data.masterdata.template.move.Move;

import java.util.List;

@FunctionalInterface
public interface MoveExecutor {
	void execute(BattleTurn turn, Move move, List<BattleUnit> targets);
}
