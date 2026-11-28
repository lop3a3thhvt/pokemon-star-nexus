package com.gameplay.battle.entity.unit.action;

import com.gameplay.data.masterdata.template.move.combat.CombatMove;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.function.IntSupplier;

public class ActionClock {

	/*------------------------------------------------------------------------------------------------------------------
	.	Fields																											*/

	private final IntSupplier speedSource;
	private double actionTempo;
	private double actionShift;

	/*------------------------------------------------------------------------------------------------------------------
	.	Constructor																										*/

	public ActionClock(IntSupplier speedSource) {
		this.speedSource = speedSource;
		reset();
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Getters																											*/

	public IntSupplier getSpeedSource() {
		return speedSource;
	}

	private double getActionClock(int speed) {
		double scaledSpeed = 100 * Math.pow((double) speed / 100, 0.3);
		double actionClock = 10000 / scaledSpeed;
		return BigDecimal.valueOf(actionClock).setScale(2, RoundingMode.HALF_UP).doubleValue();
	}

	public double getCurrentActionClock() {
		return Math.max(0, getActionClock(speedSource.getAsInt()) * (1 - actionTempo) - actionShift);
	}

	public boolean isReadyForAction() {
		return getCurrentActionClock() <= 0;
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Mutation																										*/

	public void reset() {
		this.actionTempo = 0;
		this.actionShift = 0;
	}

	public void resetAfterAction(double actionSpeed) {
		reset();

		if (actionSpeed > 0) {
			sprint(actionSpeed);
		} else if (actionSpeed < 0) {
			delay(-actionSpeed);
		}
	}

	public void elapse(int actionElapsed) {
		this.actionShift += actionElapsed;
	}

	public void accel(double accel) {
		if (accel <= 0) {
			return;
		}
		this.actionTempo = Math.min(this.actionTempo + accel, 1.0);
	}

	public void decel(double decel) {
		if (decel <= 0) {
			return;
		}
		this.actionTempo = this.actionTempo - decel;
	}

	public void sprint(double sprint) {
		if (sprint <= 0) {
			return;
		}
		this.actionShift += sprint;
	}

	public void delay(double delay) {
		if (delay <= 0) {
			return;
		}
		this.actionShift -= delay;
	}

	public void sprintToReadyForAction() {
		this.actionShift += getCurrentActionClock();
	}
}
