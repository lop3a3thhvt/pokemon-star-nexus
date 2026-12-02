package com.gameplay.battle.runner;

import com.gameplay.battle.engine.entity.battlefield.BattleField;
import com.gameplay.battle.engine.entity.turn.BattleTurn;
import com.gameplay.battle.engine.entity.turn.step.TurnStep;
import com.gameplay.battle.engine.entity.unit.BattleUnit;
import com.gameplay.data.masterdata.template.move.Move;
import com.gameplay.data.masterdata.template.move.combat.CombatMove;

import java.util.List;

public class BattleRunner {

	/*------------------------------------------------------------------------------------------------------------------
	.	Constants																										*/

	public static final int MAX_ALLIED_TEAM_SIZE = 3;
	public static final int MAX_OPPOSING_TEAM_SIZE = 5;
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

		for (BattleUnit battleUnit : units) {
			if (battleUnit == null || battleUnit.isAlly() != isAllied) {
				throw new IllegalArgumentException("Wrong Side Unit : " + battleUnit);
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
		while (battleTurn.nextStep()) {
			shown = reportStep(battleTurn, shown);
		}

		return true;
	}

	private void chooseAction(BattleTurn turn) {
		BattleController controller = turn.getBattleUnit().isAlly() ? userChoose : enemyController;

		for (int decisions = 0; turn.getTurnStep() == TurnStep.STANDBY; ++decisions) {
			Move move = (decisions < MAX_DECISIONS_PER_TURN) ? controller.chooseMove(turn) : null;

			if (move == null || !turn.canUse(move)) {
				turn.endStep();
				return;
			}

			if (move instanceof CombatMove combatMove) {
				increaseMasteryRankTo(turn, combatMove, controller.chooseMasteryRank(turn, move));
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
