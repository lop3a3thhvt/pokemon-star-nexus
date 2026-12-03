package com.gameplay.battle.engine.entity.turn.step;

import com.gameplay.battle.engine.entity.unit.BattleUnit;

import java.util.List;

@FunctionalInterface
public interface PerformStepResult {
	List<MoveHitResult> getHitResults();

	default MoveHitResult getHitResult(BattleUnit target) {
		for (MoveHitResult hitResult : getHitResults()) {
			if (hitResult.target() == target) {
				return hitResult;
			}
		}
		return null;
	}

	default boolean isMissed(BattleUnit target) {
		MoveHitResult hitResult = getHitResult(target);
		return hitResult != null && hitResult.isMiss();
	}

	default boolean isAllMissed() {
		List<MoveHitResult> hitResults = getHitResults();
		return !hitResults.isEmpty() && hitResults.stream().allMatch(MoveHitResult::isMiss);
	}

	default int getTotalDamage() {
		return getHitResults().stream().mapToInt(MoveHitResult::damage).sum();
	}
}
