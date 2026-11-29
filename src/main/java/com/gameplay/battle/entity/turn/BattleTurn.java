package com.gameplay.battle.entity.turn;

import com.gameplay.battle.entity.unit.BattleUnit;

public class BattleTurn {

	/*------------------------------------------------------------------------------------------------------------------
	.	Fields																											*/

	private final BattleUnit battleUnit;
	private final BattleActionQueue battleActionQueue;

	private TurnStep turnStep;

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
}
