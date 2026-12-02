package com.gameplay.battle.engine.entity.event.effect;

import com.gameplay.battle.engine.entity.unit.BattleUnit;

public final class EffectDuration {

	/*------------------------------------------------------------------------------------------------------------------
	.	Turn Flow Rule																									*/

	public enum TurnFlowRule {
		NONE,
		FIELD,		//	Theo lượt của unit toàn sân
		SIDE,		//	Theo lượt của unit 1 side
		OWNER		//	Theo lượt của unit đã cast
	}

	private static final EffectDuration FOREVER = new EffectDuration(TurnFlowRule.NONE, 0, null, 0, 0, 0, 0);

	/*------------------------------------------------------------------------------------------------------------------
	.	Fields																											*/

	private final TurnFlowRule turnFlowRule;
	private final int turns;
	private final BattleUnit owner;
	private final double actionClock;
	private final int speed;
	private final double period;
	private final int ticks;

	/*------------------------------------------------------------------------------------------------------------------
	.	Constructor																										*/

	private EffectDuration(TurnFlowRule turnFlowRule, int turns, BattleUnit owner, double actionClock, int speed, double period, int ticks) {
		this.turnFlowRule = turnFlowRule;
		this.turns = turns;
		this.owner = owner;
		this.actionClock = actionClock;
		this.speed = speed;
		this.period = period;
		this.ticks = (speed > 0 || period > 0) ? ticks : 0;
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Factory Methods																									*/

	//	Thời hiệu vô hạn
	public static EffectDuration forever() {
		return FOREVER;
	}

	//	Thời hiệu theo Action Clock
	public static EffectDuration expireAfterActionClock(double actionClock) {
		return FOREVER.withActionClock(actionClock);
	}

	//	Thời hiệu theo unit toàn sân
	public static EffectDuration fieldTurns(int turns) {
		return FOREVER.withFieldTurns(turns);
	}

	//	Thời hiệu theo side
	public static EffectDuration sideTurns(int turns) {
		return FOREVER.withSideTurns(turns);
	}

	//	Thời hiệu theo unit đã cast
	public static EffectDuration ownerTurns(BattleUnit owner, int turns) {
		return FOREVER.withOwnerTurns(owner, turns);
	}

	//	Thời hiệu theo tốc độ riêng
	public static EffectDuration tickBySpeed(int speed) {
		return tickBySpeed(speed, 1);
	}

	//	Nhiều chu kỳ, ticks <= 0 thì là vô hạn thời kì nhưng đến lượt theo ấy
	public static EffectDuration tickBySpeed(int speed, int ticks) {
		return FOREVER.withOwnSpeed(speed, ticks);
	}

	//	Truyền baseAC nhưng là kiểu hiệu ứng có sự kiện khi đếm ngược xong
	public static EffectDuration tickEveryActionClock(double actionClock) {
		return tickEveryActionClock(actionClock, 1);
	}

	//	Là loại trên nhưng có chu kỳ thay vì 1 lần là hết
	public static EffectDuration tickEveryActionClock(double period, int ticks) {
		return FOREVER.withOwnActionClock(period, ticks);
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Modify																											*/

	public EffectDuration withFieldTurns(int turns) {
		return (turns <= 0) ? this : new EffectDuration(TurnFlowRule.FIELD, turns, null, actionClock, speed, period, ticks);
	}

	public EffectDuration withSideTurns(int turns) {
		return (turns <= 0) ? this : new EffectDuration(TurnFlowRule.SIDE, turns, null, actionClock, speed, period, ticks);
	}

	public EffectDuration withOwnerTurns(BattleUnit owner, int turns) {
		return (owner == null || turns <= 0) ? this : new EffectDuration(TurnFlowRule.OWNER, turns, owner, actionClock, speed, period, ticks);
	}

	public EffectDuration withActionClock(double actionClock) {
		return (actionClock <= 0) ? this : new EffectDuration(turnFlowRule, turns, owner, actionClock, speed, period, ticks);
	}

	//	Thêm đếm ngược với tốc độ
	public EffectDuration withOwnSpeed(int speed) {
		return withOwnSpeed(speed, 1);
	}

	public EffectDuration withOwnSpeed(int speed, int ticks) {
		return new EffectDuration(turnFlowRule, turns, owner, actionClock, Math.max(1, speed), 0, Math.max(0, ticks));
	}

	//	Thêm đếm ngược theo AC
	public EffectDuration withOwnActionClock(double actionClock) {
		return withOwnActionClock(actionClock, 1);
	}

	public EffectDuration withOwnActionClock(double period, int ticks) {
		return new EffectDuration(turnFlowRule, turns, owner, actionClock, 0,
				Math.max(1, period), Math.max(0, ticks));
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Getters																											*/

	public TurnFlowRule getTurnFlowRule() {
		return turnFlowRule;
	}

	//	Thời hiệu nếu theo turn
	public int getTurns() {
		return (turnFlowRule == TurnFlowRule.NONE) ? 0 : turns;
	}

	public BattleUnit getOwner() {
		return owner;
	}

	//	Thời hiệu theo ActionClock
	public double getActionClock() {
		return actionClock;
	}

	//	Tốc của đếm ngược theo tốc
	public int getSpeed() {
		return speed;
	}

	//	Chu kỳ 1 Tick
	public double getPeriod() {
		return period;
	}

	//	Số chu kỳ
	public int getTicks() {
		return ticks;
	}

	//	Trên Action Queue
	public boolean hasClock() {
		return speed > 0 || period > 0;
	}

	public boolean isTurnLimited() {
		return turnFlowRule != TurnFlowRule.NONE && turns > 0;
	}

	public boolean isTickLimited() {
		return hasClock() && ticks > 0;
	}

	public boolean isActionClockLimited() {
		return actionClock > 0;
	}

	//	Không giới hạn (Không có đếm ngược)
	public boolean isForever() {
		return !isTurnLimited() && !isActionClockLimited() && !hasClock();
	}
}
