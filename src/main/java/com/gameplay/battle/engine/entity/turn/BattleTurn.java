package com.gameplay.battle.engine.entity.turn;

import com.gameplay.battle.engine.entity.battlefield.BattleField;
import com.gameplay.battle.engine.entity.turn.action.MoveMasteryRankSelection;
import com.gameplay.battle.engine.entity.turn.queue.BattleActionQueue;
import com.gameplay.battle.engine.entity.turn.step.*;
import com.gameplay.battle.engine.entity.unit.BattleTrainer;
import com.gameplay.battle.engine.entity.unit.BattleUnit;
import com.gameplay.data.masterdata.attribute.move.MoveTarget;
import com.gameplay.data.masterdata.template.move.Move;
import com.gameplay.data.masterdata.template.move.combat.CombatMove;
import com.gameplay.data.masterdata.template.move.tactic.TacticMove;

import java.util.*;

public class BattleTurn {

	/*------------------------------------------------------------------------------------------------------------------
	.	Fields																											*/

	private final BattleUnit battleUnit;
	private final BattleActionQueue battleActionQueue;

	private TurnStep turnStep;

	private boolean started;	//	Đã qua START Step chưa
	private boolean finished;	//	Lượt đã kết thúc chưa

	private boolean performed;	//	Đã thi triển Move chưa (PERFORM Step)
	private boolean moveFailed;		//	Perform thất bại do PARALYSIS/PROTECT

	private double actionSpeed;
	private int turnSyncEtherRestore;
	private int syncEtherSpent;

	private final MoveMasteryRankSelection moveMasteryRankSelection = new MoveMasteryRankSelection();

	private CombatMove selectedCombatCommand;
	private List<BattleUnit> selectedTargets = List.of();
	private int selectedMoveMasteryRank;

	private final StartStepResult startStepResult = new StartStepResult();
	private final List<MoveHitResult> hitResults = new ArrayList<>();
	private final PerformStepResult performStepResult = () -> Collections.unmodifiableList(hitResults);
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

	public boolean hasPerformed() {
		return performed;
	}

	public boolean isMoveFailed() {
		return moveFailed;
	}

	public double getActionSpeed() {
		return actionSpeed;
	}

	public int getMasteryRank(CombatMove combatMove) {
		return moveMasteryRankSelection.get(combatMove);
	}

	public MoveTarget getMoveTarget(Move move) {
		return switch (move) {
			case CombatMove combatMove -> moveMasteryRankSelection.targetOf(combatMove);
			case TacticMove tacticMove -> tacticMove.getMoveTarget();
			default -> null;
		};
	}

	public CombatMove getSelectedCombatCommand() {
		return selectedCombatCommand;
	}

	public List<BattleUnit> getSelectedTargets() {
		return selectedTargets;
	}

	public int getSelectedMoveMasteryRank() {
		return selectedMoveMasteryRank;
	}

	public StartStepResult getStartStepResult() {
		return startStepResult;
	}

	public int getTurnSyncEtherRestore() {
		return turnSyncEtherRestore;
	}

	public int getSyncEtherSpent() {
		return syncEtherSpent;
	}

	public PerformStepResult getPerformStepResult() {
		return performStepResult;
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
		moveMasteryRankSelection.clear();

		BattleField battleField = battleUnit.getBattleField();
		if (battleField != null) {
			turnSyncEtherRestore = battleField.getSyncEtherRestore().applyTurnStart(battleUnit);
		}

		if (battleUnit.getPartnerTrainer() != null) {
			battleUnit.getPartnerTrainer().startStep();
		}

		boolean performSkip = battleUnit.isTurnPerformStepSkip();

		if (battleUnit.runTurnStartStepAction()) {
			startStepResult.setDelayedActionFromPreviousTurn(true);
			checkBattleResult();
		}

		battleUnit.getPartnerPokemon().startStep(startStepResult);

		if (performSkip) {
			startStepResult.setPerformSkip(true);
			performed = true;
			turnStep = TurnStep.PERFORM;

			return false;
		}

		turnStep = TurnStep.STANDBY;

		return canPerform();
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Standby Step																									*/

	public boolean canPerform() {
		return isChoosing() && battleUnit.getPartnerPokemon().canActNow();
	}

	public boolean canUse(Move move) {
		return switch (move) {
			case CombatMove combatMove -> canPerform() && canCost(combatMove.getSyncEtherCost(moveMasteryRankSelection.get(combatMove)));
			case TacticMove tacticMove -> {
				BattleTrainer partnerTrainer = battleUnit.getPartnerTrainer();
				yield isChoosing() && partnerTrainer != null && partnerTrainer.canPerform(tacticMove) && canCost(tacticMove.getSyncEtherCost());
			}
			case null, default -> false;
		};
	}

	public boolean useMove(Move move, List<BattleUnit> targets) {
		if (!canUse(move)) {
			return false;
		}

		Optional<List<BattleUnit>> resolved = resolveTargets(move, targets);

		if (resolved.isEmpty()) {
			return false;
		}

		List<BattleUnit> resolvedTargets = resolved.get();

		return switch (move) {
			case CombatMove combatMove -> selectCombatMove(combatMove, resolvedTargets);
			case TacticMove tacticMove -> useTacticMove(tacticMove, resolvedTargets);
			default -> false;
		};
	}

	private boolean selectCombatMove(CombatMove combatMove, List<BattleUnit> resolvedTargets) {
		int rank = getMasteryRank(combatMove);
		battleUnit.consumeSyncEther(combatMove.getSyncEtherCost(rank));

		this.selectedCombatCommand = combatMove;
		this.selectedTargets = resolvedTargets;
		this.selectedMoveMasteryRank = rank;
		this.actionSpeed = combatMove.getActionSpeed(rank);
		this.turnStep = TurnStep.PERFORM;
		return true;
	}

	private boolean useTacticMove(TacticMove tacticMove, List<BattleUnit> resolvedTargets) {
		if (!battleUnit.getPartnerTrainer().performMove(tacticMove)) {
			return false;
		}

		battleUnit.consumeSyncEther(tacticMove.getSyncEtherCost());

		execute(tacticMove, resolvedTargets);
		checkBattleResult();
		return true;
	}

	public boolean useMove(Move move) {
		return useMove(move, List.of());
	}

	public boolean canIncreaseMasteryRank(CombatMove combatMove) {
		return canPerform() && moveMasteryRankSelection.canIncrease(combatMove)
				&& canCost(combatMove.getSyncEtherCost(getMasteryRank(combatMove) + 1));
	}

	public boolean canDecreaseMasteryRank(CombatMove combatMove) {
		return canPerform() && moveMasteryRankSelection.canDecrease(combatMove);
	}

	public boolean increaseMasteryRank(CombatMove combatMove) {
		return canIncreaseMasteryRank(combatMove) && moveMasteryRankSelection.increase(combatMove);
	}

	public boolean decreaseMasteryRank(CombatMove combatMove) {
		return canDecreaseMasteryRank(combatMove) && moveMasteryRankSelection.decrease(combatMove);
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Perform Step																									*/

	public boolean canPerformStep() {
		return started && !finished && turnStep == TurnStep.PERFORM && !performed;
	}

	public boolean performStep() {
		if (!canPerformStep()) {
			return false;
		}

		if (battleUnit.getPartnerPokemon().isFullyParalyzed()) {
			this.moveFailed = true;
		} else if (selectedCombatCommand != null) {
			this.syncEtherSpent = battleUnit.consumeSyncEther(selectedCombatCommand.getSyncEtherCost(selectedMoveMasteryRank));
			execute(selectedCombatCommand, selectedTargets);
		}

		this.performed = true;
		checkBattleResult();
		return true;
	}

	public void failMove() {
		if (turnStep == TurnStep.PERFORM && !performed) {
			this.moveFailed = true;
		}
	}

	public boolean recordHitResult(MoveHitResult hitResult) {
		if (hitResult == null || turnStep != TurnStep.PERFORM || performed) {
			return false;
		}

		hitResults.add(hitResult);
		return true;
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	End Step																										*/

	public boolean canEnd() {
		return started && !finished && (turnStep == TurnStep.STANDBY || (turnStep == TurnStep.PERFORM && performed));
	}

	public boolean endStep() {
		if (!canEnd()) {
			return false;
		}

		this.turnStep = TurnStep.END;
		battleUnit.endStep(endStepResult);
		checkBattleResult();

		return true;
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Finish Turn																										*/

	public boolean canFinishTurn() {
		return started && !finished && turnStep == TurnStep.END;
	}

	private boolean finishTurn() {
		if (!canFinishTurn()) {
			return false;
		}

		battleActionQueue.finishTurn(battleUnit, performed ? actionSpeed : 0);
		this.finished = true;
		return true;
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Next Step																										*/

	public boolean nextStep() {
		if (finished) {
			return false;
		}

		return switch (turnStep) {
			case START -> {
				startStep();
				yield true;
			}
			case STANDBY -> false;
			case PERFORM -> performed ? endStep() : performStep();
			case END -> finishTurn();
		};
	}

	public void runRemainingSteps() {
		while (nextStep()) {
			//	đi tiếp
		}
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Helpers																											*/

	private boolean isChoosing() {
		return started && !finished && turnStep == TurnStep.STANDBY && !isBattleOver();
	}

	private boolean isBattleOver() {
		BattleField battleField = battleUnit.getBattleField();
		return battleField != null && battleField.isOver();
	}

	private Optional<List<BattleUnit>> resolveTargets(Move move, List<BattleUnit> targets) {
		List<BattleUnit> chosen = (targets == null)
				? List.of()
				: targets.stream().filter(Objects::nonNull).distinct().toList();

		BattleField battleField = battleUnit.getBattleField();
		return (battleField == null)
				? Optional.of(chosen)
				: battleField.getTargetResolver().resolve(battleUnit, getMoveTarget(move), chosen);
	}

	private boolean canCost(int syncEtherCost) {
		return battleUnit.getSyncEther() >= syncEtherCost;
	}

	private void execute(Move move, List<BattleUnit> targets) {
		BattleField battleField = battleUnit.getBattleField();
		if (battleField != null) {
			battleField.getMoveExecutor().execute(this, move, targets);
		}
	}

	private void checkBattleResult() {
		BattleField battleField = battleUnit.getBattleField();
		if (battleField != null) {
			battleField.checkBattleResult();
		}
	}
}
