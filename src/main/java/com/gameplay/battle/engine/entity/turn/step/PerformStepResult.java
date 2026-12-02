package com.gameplay.battle.engine.entity.turn.step;

import com.gameplay.battle.engine.entity.unit.BattleUnit;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class PerformStepResult {

	/*------------------------------------------------------------------------------------------------------------------
	.	Fields																											*/

	private final List<MoveHitResult> hitResults = new ArrayList<>();

	/*------------------------------------------------------------------------------------------------------------------
	.	Mutators																										*/

	public void addHitResult(MoveHitResult hitResult) {
		if (hitResult != null) {
			hitResults.add(hitResult);
		}
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Getters																											*/

	public List<MoveHitResult> getHitResults() {
		return Collections.unmodifiableList(hitResults);
	}

	public MoveHitResult getHitResult(BattleUnit target) {
		for (MoveHitResult hitResult : hitResults) {
			if (hitResult.target() == target) {
				return hitResult;
			}
		}
		return null;
	}

	public boolean isMissed(BattleUnit target) {
		MoveHitResult hitResult = getHitResult(target);
		return hitResult != null && hitResult.isMiss();
	}

	public boolean isAllMissed() {
		return !hitResults.isEmpty() && hitResults.stream().allMatch(MoveHitResult::isMiss);
	}

	public int getTotalDamage() {
		return hitResults.stream().mapToInt(MoveHitResult::damage).sum();
	}
}
