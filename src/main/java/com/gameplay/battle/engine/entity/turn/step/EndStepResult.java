package com.gameplay.battle.engine.entity.turn.step;

import com.gameplay.data.masterdata.attribute.battle.StatusCondition;

import java.util.List;

public class EndStepResult {

	/*------------------------------------------------------------------------------------------------------------------
	.	Fields																											*/

	private int damage;
	private int healed;
	private boolean isFainted;

	/*------------------------------------------------------------------------------------------------------------------
	.	Faint																											*/

	public boolean isFainted() {
		return isFainted;
	}

	public void setFainted(boolean isFainted) {
		this.isFainted = isFainted;
	}
}
