package com.gameplay.battle.engine.entity.unit.action;

import com.gameplay.data.masterdata.template.move.combat.CombatMove;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.function.IntSupplier;

public class ActionClock {

	/*------------------------------------------------------------------------------------------------------------------
	.	Fields																											*/

	private final IntSupplier speedSource;
	//	Truyền cho effect
	private final double fixedBase;
	private double actionTempo;
	private double actionShift;

	/*------------------------------------------------------------------------------------------------------------------
	.	Constructor																										*/

	public ActionClock(IntSupplier speedSource, double fixedBase) {
		this.speedSource = speedSource;
		this.fixedBase = fixedBase;
		reset();
	}

	public ActionClock(IntSupplier speedSource) {
		this(speedSource, 0);
		reset();
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Getters																											*/

	public IntSupplier getSpeedSource() {
		return speedSource;
	}

	public static double getActionClock(int speed) {
		double scaledSpeed = 100 * Math.pow((double) speed / 100, 0.3);
		double actionClock = 10000 / scaledSpeed;
		return BigDecimal.valueOf(actionClock).setScale(2, RoundingMode.HALF_UP).doubleValue();
	}

	public double getBaseActionClock() {
		return fixedBase > 0 ? fixedBase : getActionClock(speedSource.getAsInt());
	}

	public double getCurrentActionClock() {
		return Math.max(0, getActionClock(speedSource.getAsInt()) * (1 - actionTempo) - actionShift);
	}

	public boolean isReadyForAction() {
		return getCurrentActionClock() <= 0;
	}

	//	Dùng cho việc xem sự thay đổi trên thanh hành động khi xem các lựa chọn
	public double previewActionClock(double tempo, double shift) {
		double newTempo = actionTempo - tempo;
		if (tempo < 0) {
			newTempo = Math.min(newTempo, 1.0);
		}

		return Math.max(0, getBaseActionClock() * (1 - newTempo) - (actionShift - shift));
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

	public void elapse(double actionElapsed) {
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
