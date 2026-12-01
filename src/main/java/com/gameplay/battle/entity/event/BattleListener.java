package com.gameplay.battle.entity.event;

import com.gameplay.battle.entity.battlefield.BattleField;
import com.gameplay.battle.entity.battlefield.BattleSide;
import com.gameplay.battle.entity.turn.BattleTurn;
import com.gameplay.battle.entity.turn.queue.BattleActionQueue;
import com.gameplay.battle.entity.turn.step.EndStepResult;
import com.gameplay.battle.entity.turn.step.StartStepResult;
import com.gameplay.battle.entity.unit.BattleUnit;
import com.gameplay.data.masterdata.template.move.tactic.TacticMove;

import java.util.List;

public interface BattleListener {

	default void onTurnBegin(BattleTurn turn) {}

	default void onActionClockModified(BattleUnit unit, double before, double after) {}

	default void onDelayedActionFromPreviousTurn(BattleTurn turn) {}

	default void onStartStep(BattleTurn turn, StartStepResult startStepResult) {}

	default void onTacticMoveUsed(BattleTurn turn, TacticMove tacticMove) {}

	default void onPerformStep(BattleTurn turn, double actionSpeed) {}

	default void onMoveFailed(BattleTurn turn) {}

	default void onTurnEnd(BattleTurn turn, EndStepResult endStepResult) {}

	default void onUnitFainted(BattleUnit unit) {}

	default void onHit(BattleUnit target) {}

	default void onBattleFieldEntry(BattleUnit unit) {}

	//	Nếu side = null => Áp cả Field
	default void onFieldEffectApplied(BattleSide side) {}

	default void onFieldEffectRemoved(BattleSide side) {}

	//	Khi lượt hết hạn của Field Effect đến dùng cho UI/UX
	default void onFieldEffectTick(BattleSide side) {}

	default void onActionQueueChange(List<BattleActionQueue.Slot> upcoming) {}

	default void onBattleEnd(BattleField.BattleResult result) {}
}
