package com.gameplay.battle.runner;

import com.gameplay.battle.engine.entity.battlefield.BattleField;
import com.gameplay.battle.engine.entity.turn.BattleTurn;
import com.gameplay.battle.engine.entity.turn.action.MoveMasteryRankSelection;
import com.gameplay.battle.engine.entity.unit.BattleUnit;
import com.gameplay.data.masterdata.template.move.Move;
import com.gameplay.data.masterdata.template.move.combat.CombatMove;

import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.function.Consumer;

public class PlayerController implements BattleController {

	/*------------------------------------------------------------------------------------------------------------------
	.	Decision																										*/

	public record Decision(Move move, List<BattleUnit> targets, int masteryRank) {

		public static final Decision END_TURN = new Decision(null, List.of(), MoveMasteryRankSelection.MIN_MASTERY_RANK);

		public static final Decision ESCAPE = new Decision(null, List.of(), MoveMasteryRankSelection.MIN_MASTERY_RANK);

		public Decision {
			targets = (targets == null) ? List.of() : List.copyOf(targets);
		}
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Fields																											*/

	private final BlockingQueue<Decision> decisions = new LinkedBlockingQueue<>();
	private volatile boolean waiting;
	private Decision current = Decision.END_TURN;
	private volatile Consumer<BattleTurn> decisionRequestListener = turn -> {};

	/*------------------------------------------------------------------------------------------------------------------
	.	Listener																										*/

	public void setDecisionRequestListener(Consumer<BattleTurn> listener) {
		this.decisionRequestListener = (listener == null) ? turn -> {} : listener;
	}

	public boolean isWaiting() {
		return waiting;
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Submit 																											*/

	//	Dùng move lên targets ở rank. false nếu runner không chờ
	public boolean submit(Move move, List<BattleUnit> targets, int masteryRank) {
		if (move == null) {
			return endTurn();
		}
		return offer(new Decision(move, targets, masteryRank));
	}

	//	Dùng move ở rank thấp nhất
	public boolean submit(Move move, List<BattleUnit> targets) {
		return submit(move, targets, MoveMasteryRankSelection.MIN_MASTERY_RANK);
	}

	public boolean endTurn() {
		return offer(Decision.END_TURN);
	}

	public boolean escape() {
		return offer(Decision.ESCAPE);
	}

	private boolean offer(Decision decision) {
		if (!waiting) {
			return false;
		}
		waiting = false;	//	Chỉ nhận một lựa chọn mỗi lần hỏi
		return decisions.offer(decision);
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Battle Controller																								*/

	@Override
	public Move chooseMove(BattleTurn turn) {
		decisions.clear();
		waiting = true;
		decisionRequestListener.accept(turn);

		try {
			current = decisions.take();
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();		//	Luồng runner bị dừng: coi như kết thúc lượt
			waiting = false;
			current = Decision.END_TURN;
		}

		if (current == Decision.ESCAPE) {
			BattleField battleField = turn.getBattleUnit().getBattleField();
			if (battleField != null) {
				battleField.escape();
			}
		}

		return current.move();
	}

	@Override
	public List<BattleUnit> chooseTarget(BattleTurn turn, Move move) {
		return (move == current.move()) ? current.targets() : List.of();
	}

	@Override
	public int chooseMasteryRank(BattleTurn turn, CombatMove move) {
		return (move == current.move()) ? current.masteryRank() : MoveMasteryRankSelection.MIN_MASTERY_RANK;
	}
}
