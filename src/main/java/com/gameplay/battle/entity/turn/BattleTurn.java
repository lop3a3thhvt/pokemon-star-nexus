package com.gameplay.battle.entity.turn;

import com.gameplay.battle.entity.turn.queue.BattleActionQueue;
import com.gameplay.battle.entity.turn.step.EndStepResult;
import com.gameplay.battle.entity.turn.step.StartStepResult;
import com.gameplay.battle.entity.turn.step.TurnStep;
import com.gameplay.battle.entity.unit.BattlePokemon;
import com.gameplay.battle.entity.unit.BattleUnit;

public class BattleTurn {

	/*------------------------------------------------------------------------------------------------------------------
	.	Fields																											*/

	private final BattleUnit battleUnit;
	private final BattleActionQueue battleActionQueue;

	private TurnStep turnStep;

	private boolean started;	//	Đã qua START Step chưa
	private boolean finished;	//	Lượt đã kết thúc chưa

	private final StartStepResult startStepResult = new StartStepResult();

	private boolean performed;	//	Đã thi triển Move chưa (PERFORM Step)
	private boolean moveFailed;		//	Perform thất bại do PARALYSIS/PROTECT

	private double actionSpeed;

	private final EndStepResult endStepResult = new EndStepResult();

	/*------------------------------------------------------------------------------------------------------------------
	.	Constructor																										*/

	public BattleTurn(BattleUnit battleUnit, BattleActionQueue battleActionQueue) {
		this.battleUnit = battleUnit;
		this.battleActionQueue = battleActionQueue;

		this.turnStep = TurnStep.START;
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Getters																											*/

	public BattleUnit getBattleUnit() {
		return battleUnit;
	}

	public TurnStep getTurnStep() {
		return turnStep;
	}

	public boolean isFinished() {
		return finished;
	}

	public boolean canPerform() {
		return started && battleUnit.getPartnerPokemon().canActNow();
	}

	public boolean hasPerformed() {
		return performed;
	}

	public boolean isMoveFailed() {
		return moveFailed;
	}

	public double getActionSpeed() {
		return actionSpeed;
	}

	public StartStepResult getStartStepResult() {
		return startStepResult;
	}

	public EndStepResult getEndStepResult() {
		return endStepResult;
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Start Step																										*/

	public boolean startStep() {
		if (finished || started) {
			return canPerform();
		}

		started = true;

		if (battleUnit.getPartnerTrainer() != null) {
			battleUnit.getPartnerTrainer().startStep();
		}

		boolean performSkip = battleUnit.isTurnPerformStepSkip();

		if (battleUnit.runTurnStartStepAction()) {
			startStepResult.setDelayedActionFromPreviousTurn(true);
		}

		battleUnit.getPartnerPokemon().startStep(startStepResult);

		if (performSkip) {
			startStepResult.setPerformSkip(true);
			turnStep = TurnStep.PERFORM;
			performed = true;

			finishTurn();

			return false;
		}

		turnStep = TurnStep.STANDBY;

		return canPerform();
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Perform Step																									*/

	public boolean performStep(double actionSpeed, Runnable action) {
		if (!canPerform() || action == null) {
			return false;
		}

		this.turnStep = TurnStep.PERFORM;
		this.actionSpeed = actionSpeed;

		if (battleUnit.getPartnerPokemon().isFullyParalyzed()) {
			this.moveFailed = true;
		} else {
			action.run();
		}

		finishTurn();

		return true;
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	End Step and Finish Turn																						*/

	public boolean canEnd() {
		return started && !finished && turnStep == TurnStep.STANDBY;
	}

	public boolean endStep() {
		if (!canEnd()) {
			return false;
		}

		finishTurn();

		return true;
	}

	private void finishTurn() {
		this.turnStep = TurnStep.END;
		battleUnit.endStep(endStepResult);

		battleActionQueue.finishTurn(battleUnit, performed ? actionSpeed : 0);
		this.finished = true;
	}
}
