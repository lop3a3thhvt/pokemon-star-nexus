package com.gameplay.battle.runner;

import com.gameplay.battle.engine.entity.battlefield.BattleField;
import com.gameplay.battle.engine.entity.battlefield.BattleSide;
import com.gameplay.battle.engine.entity.turn.BattleTurn;
import com.gameplay.battle.engine.entity.turn.step.TurnStep;
import com.gameplay.battle.engine.entity.unit.BattleUnit;
import com.gameplay.data.masterdata.template.move.Move;
import com.gameplay.data.masterdata.template.move.combat.CombatMove;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

public class BattleRunner {

	/*------------------------------------------------------------------------------------------------------------------
	.	Constants																										*/

	public static final int MAX_ALLIED_TEAM_SIZE = BattleSide.MAX_ALLIED_UNITS;
	public static final int MAX_OPPOSING_TEAM_SIZE = BattleSide.MAX_OPPOSING_UNITS;
	private static final int MAX_DECISIONS_PER_TURN = 20;

	/*------------------------------------------------------------------------------------------------------------------
	.	Fields																											*/

	private final BattleField battleField;
	private final BattleController userChoose;
	private final BattleController enemyController;
	private TurnStepListener turnStepListener = turn -> {};

	/*------------------------------------------------------------------------------------------------------------------
	.	Constructor																										*/

	public BattleRunner(BattleField battleField, BattleController userChoose, BattleController enemyController) {
		this.battleField = battleField;
		this.userChoose = userChoose;
		this.enemyController = enemyController;
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Listener																										*/

	@FunctionalInterface
	public interface TurnStepListener {
		void onStepChanged(BattleTurn turn);

		default void onMovePerformed(BattleTurn turn) {}
	}

	public void setTurnStepListener(TurnStepListener listener) {
		this.turnStepListener = (listener == null) ? turn -> {} : listener;
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Start																											*/

	public BattleField.BattleResult start(List<BattleUnit> alliedUnits, List<BattleUnit> opposingUnits) {
		enterTeams(alliedUnits, opposingUnits);
		return runToEnd();
	}

	public void enterTeams(List<BattleUnit> alliedUnits, List<BattleUnit> opposingUnits) {
		checkTeam(alliedUnits, true, MAX_ALLIED_TEAM_SIZE);
		checkTeam(opposingUnits, false, MAX_OPPOSING_TEAM_SIZE);

		alliedUnits.forEach(battleField::enterBattleField);
		opposingUnits.forEach(battleField::enterBattleField);
	}

	private static void checkTeam(List<BattleUnit> units, boolean isAllied, int maxSize) {
		if (units == null || units.isEmpty() || units.size() > maxSize) {
			return;
		}

		Set<BattleUnit> seen = Collections.newSetFromMap(new IdentityHashMap<>());
		for (BattleUnit battleUnit : units) {
			if (battleUnit == null || battleUnit.isAlly() != isAllied) {
				throw new IllegalArgumentException("Wrong Side Unit : " + battleUnit);
			}

			if (!seen.add(battleUnit)) {
				throw new IllegalArgumentException("Duplicated Unit : " + battleUnit);
			}
		}
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Run																												*/

	public BattleField.BattleResult runToEnd() {
		while (runTurn()) {
			//	Run
		}

		return battleField.getResult();
	}

	public boolean runTurn() {
		BattleTurn battleTurn = battleField.beginNextTurn();
		if (battleTurn == null) {
			return false;
		}

		turnStepListener.onStepChanged(battleTurn); //	Start Step
		TurnStep shown = TurnStep.START;

		battleTurn.startStep();
		shown = reportStep(battleTurn, shown);	//	Standby

		chooseAction(battleTurn);
		shown = reportStep(battleTurn, shown);	//	Perform

		//	PERFORM (thực hiện chiêu) -> END -> xong (bỏng / độc, về hàng chờ)
		while (true) {
			boolean hasPerformed = battleTurn.hasPerformed();
			if (!battleTurn.nextStep()) {
				break;
			}

			if (!hasPerformed && battleTurn.hasPerformed()) {
				turnStepListener.onMovePerformed(battleTurn);
			}

			shown = reportStep(battleTurn, shown);
		}

		return true;
	}

	private void chooseAction(BattleTurn turn) {
		BattleController controller = turn.getBattleUnit().isAlly() ? userChoose : enemyController;

		for (int decisions = 0; turn.getTurnStep() == TurnStep.STANDBY; ++decisions) {
			Move move = (decisions < MAX_DECISIONS_PER_TURN) ? controller.chooseMove(turn) : null;

			if (move == null) {
				turn.endStep();
				return;
			}

			if (!turn.canUse(move)) {
				continue;
			}

			if (move instanceof CombatMove combatMove) {
				increaseMasteryRankTo(turn, combatMove, controller.chooseMasteryRank(turn, combatMove));
			}

			turn.useMove(move, controller.chooseTarget(turn, move));
		}
	}

	private static void increaseMasteryRankTo(BattleTurn turn, CombatMove combatMove, int rank) {
		while (turn.getMasteryRank(combatMove) < rank && turn.increaseMasteryRank(combatMove)) {
			//	Auto Increase
		}
	}

	//	Báo step đã thay đổi
	private TurnStep reportStep(BattleTurn turn, TurnStep shown) {
		if (turn.isFinished() || turn.getTurnStep() != shown) {
			turnStepListener.onStepChanged(turn);
		}

		return turn.getTurnStep();
	}
}
