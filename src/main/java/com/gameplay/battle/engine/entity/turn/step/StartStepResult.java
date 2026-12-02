package com.gameplay.battle.engine.entity.turn.step;

public class StartStepResult {

	/*------------------------------------------------------------------------------------------------------------------
	.	Result																											*/

	public enum Result {
		ACT,
		WOKE_UP,
		THAWED,
		ASLEEP,
		FROZEN,
		FAINTED;

		public boolean canAct() {
			return switch (this) {
				case ACT, WOKE_UP, THAWED -> true;
				default -> false;
			};
		}
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Fields																											*/

	private Result startStepResult;

	private boolean delayedActionFromPreviousTurn;	//	Hành động xong từ đợt trước
	private boolean performSkip;					//	Bỏ qua Perform Step

	/*------------------------------------------------------------------------------------------------------------------
	.	Getters																											*/

	public Result getStartStepResult() {
		return startStepResult;
	}

	public boolean isDelayedActionFromPreviousTurn() {
		return delayedActionFromPreviousTurn;
	}

	public boolean isPerformSkip() {
		return performSkip;
	}

	public boolean canAct() {
		return !performSkip && startStepResult != null && startStepResult.canAct();
	}

	public boolean isEmptyChange() {
		return !delayedActionFromPreviousTurn && !performSkip;
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Setters																											*/

	public void setStartStepResult(Result result) {
		this.startStepResult = result;
	}

	public void setDelayedActionFromPreviousTurn(boolean delayedActionFromPreviousTurn) {
		this.delayedActionFromPreviousTurn = delayedActionFromPreviousTurn;
	}

	public void setPerformSkip(boolean performSkip) {
		this.performSkip = performSkip;
	}
}
