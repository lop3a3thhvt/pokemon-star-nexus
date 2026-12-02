package com.gameplay.battle.engine.entity.turn.action;

import com.gameplay.battle.engine.calculator.accuracy.BattleAccuracyCalculator;
import com.gameplay.battle.engine.calculator.damage.BattleDamageCalculator;
import com.gameplay.battle.engine.calculator.damage.DamageResult;
import com.gameplay.battle.engine.calculator.damage.modifier.DamageContext;
import com.gameplay.battle.engine.entity.battlefield.BattleField;
import com.gameplay.battle.engine.entity.turn.BattleTurn;
import com.gameplay.battle.engine.entity.turn.step.MoveHitResult;
import com.gameplay.battle.engine.entity.turn.step.PerformStepResult;
import com.gameplay.battle.engine.entity.unit.BattleUnit;
import com.gameplay.data.masterdata.attribute.move.MoveCategory;
import com.gameplay.data.masterdata.template.move.Move;
import com.gameplay.data.masterdata.template.move.combat.CombatMove;
import com.gameplay.data.masterdata.template.move.tactic.TacticMove;

import java.util.List;

public class BasicMoveExecutor implements MoveExecutor {

	/*------------------------------------------------------------------------------------------------------------------
	.	Execute																											*/

	@Override
	public void execute(BattleTurn turn, Move move, List<BattleUnit> targets) {
		switch (move) {
			case CombatMove combatMove -> executeCombatMove(turn, combatMove, targets);
			case TacticMove tacticMove -> executeTacticMove(turn, tacticMove, targets);
			case null, default -> {
				//	Others
			}
		}
	}

	private void executeCombatMove(BattleTurn turn, CombatMove move, List<BattleUnit> targets) {
		List<BattleUnit> activeTargets = targets.stream().filter(target -> !target.isFainted()).toList();
		if (activeTargets.isEmpty()) {
			turn.failMove();
			return;
		}

		BattleUnit user = turn.getBattleUnit();
		BattleField battleField = user.getBattleField();
		BattleDamageCalculator calculator = battleField.getDamageCalculator();
		BattleAccuracyCalculator accuracyCalculator = battleField.getAccuracyCalculator();
		int rank = turn.getSelectedMoveMasteryRank();
		PerformStepResult performStepResult = turn.getPerformStepResult();

		for (BattleUnit target : activeTargets) {
			DamageContext damageContext = new DamageContext(user, target, move, rank, activeTargets.size());

			if (!accuracyCalculator.rollHit(damageContext)) {
				performStepResult.addHitResult(MoveHitResult.miss(target));
				continue;
			}

			if (move.getMoveCategory() == MoveCategory.STATUS) {
				performStepResult.addHitResult(MoveHitResult.hit(target, DamageResult.NONE));
				continue;
			}

			DamageResult result = calculator.calculate(damageContext);
			target.getPartnerPokemon().takeDamage(result.damage());
			performStepResult.addHitResult(MoveHitResult.hit(target, result));
		}
	}

	private void executeTacticMove(BattleTurn turn, TacticMove move, List<BattleUnit> targets) {
		//	Effect
	}
}
