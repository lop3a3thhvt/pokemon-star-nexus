package com.gameplay.battle.engine.entity.turn.action;

import com.gameplay.battle.engine.entity.battlefield.BattleField;
import com.gameplay.battle.engine.entity.battlefield.BattleSide;
import com.gameplay.battle.engine.entity.unit.BattleUnit;
import com.gameplay.data.masterdata.attribute.move.MoveTarget;
import com.gameplay.data.masterdata.template.move.Move;
import com.gameplay.data.masterdata.template.move.combat.CombatMove;
import com.gameplay.data.masterdata.template.move.tactic.TacticMove;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class TargetResolver {

	/*------------------------------------------------------------------------------------------------------------------
	.	Query																											*/

	//	Các "ứng cử viên" để chọn mục tiêu
	public List<BattleUnit> candidates(BattleUnit user, MoveTarget target) {
		BattleField battleField = user.getBattleField();
		if (target == null || battleField == null) {
			return List.of();
		}

		List<BattleUnit> result = new ArrayList<>();
		for (BattleUnit teammate : battleField.getTeammates(user)) {
			boolean self = (teammate == user);
			if (self ? target.canTargetSelf() : (target.canTargetAlly() && isInRange(user, teammate, target))) {
				result.add(teammate);
			}
		}

		if (target.canTargetEnemy()) {
			for (BattleUnit opponent : battleField.getEnemies(user)) {
				if (isInRange(user, opponent, target)) {
					result.add(opponent);
				}
			}
		}

		return List.copyOf(result);
	}

	public boolean requireSelection(MoveTarget moveTarget) {
		return moveTarget != null && moveTarget.canAimTarget() && !hitsAllCandidates(moveTarget);
	}

	public boolean hitsAllCandidates(MoveTarget moveTarget) {
		return moveTarget.targetAllEligible() || (moveTarget.isAreaOfEffect() && moveTarget.isLongRange());
	}

	public boolean isInRange(BattleUnit user, BattleUnit target, MoveTarget moveTarget) {
		if (user == target || moveTarget.isLongRange()) {
			return true;
		}

		Integer from = column(user), to = column(target);

		return from != null && to != null && Math.abs(from - to) <= 2;
	}

	protected Integer column(BattleUnit unit) {
		BattleField battleField = unit.getBattleField();
		if (battleField == null) {
			return null;
		}

		BattleSide side = battleField.getSide(unit);
		if (side == null) {
			return null;
		}

		List<BattleUnit> line = side.getActiveUnits();
		int index = line.indexOf(unit);

		return index < 0 ? null : index * 2 - (line.size() - 1);
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Resolve																											*/

	public Optional<List<BattleUnit>> resolve(BattleUnit user, MoveTarget target, List<BattleUnit> chosen) {
		if (target == null) {
			return Optional.of(List.of());
		}

		List<BattleUnit> candidates = candidates(user, target);

		if (hitsAllCandidates(target)) {
			return Optional.of(candidates);
		}

		if (target.canAimTarget()) {
			BattleUnit main = firstEligible(chosen, candidates);
			if (main == null) {
				return Optional.empty();
			}

			return Optional.of(target.isAreaOfEffect() ? withAdjactives(user, candidates) : List.of(main));
		}

		return Optional.of(target.canTargetSelf() ? List.of(user) : List.of());
	}

	public List<BattleUnit> adjactives(BattleUnit unit) {
		BattleField field = unit.getBattleField();
		if (field == null) {
			return List.of();
		}

		BattleSide side = field.getSide(unit);
		if (side == null) {
			return List.of();
		}

		List<BattleUnit> line = side.getActiveUnits();
		int index = line.indexOf(unit);
		if (index < 0) {
			return List.of();
		}

		List<BattleUnit> result = new ArrayList<>(2);

		if (index > 0) {
			result.add(line.get(index - 1));
		}
		if (index < line.size() - 1) {
			result.add(line.get(index + 1));
		}

		return List.copyOf(result);
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Helpers																											*/

	private static BattleUnit firstEligible(List<BattleUnit> chosen, List<BattleUnit> candidates) {
		if (chosen != null) {
			for (BattleUnit unit : chosen) {
				if (candidates.contains(unit)) {
					return unit;
				}
			}
		}

		return null;
	}

	private List<BattleUnit> withAdjactives(BattleUnit main, List<BattleUnit> candidates) {
		List<BattleUnit> result = new ArrayList<>(3);
		result.add(main);
		for (BattleUnit adjactive : adjactives(main)) {
			if (candidates.contains(adjactive)) {
				result.add(adjactive);
			}
		}

		return List.copyOf(result);
	}
}
