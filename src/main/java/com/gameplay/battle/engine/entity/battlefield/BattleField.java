package com.gameplay.battle.engine.entity.battlefield;

import com.gameplay.battle.engine.calculator.accuracy.BattleAccuracyCalculator;
import com.gameplay.battle.engine.calculator.damage.BattleDamageCalculator;
import com.gameplay.battle.engine.entity.turn.action.BasicMoveExecutor;
import com.gameplay.battle.engine.entity.turn.action.MoveExecutor;
import com.gameplay.battle.engine.entity.turn.action.TargetResolver;
import com.gameplay.battle.engine.entity.turn.queue.BattleActionQueue;
import com.gameplay.battle.engine.entity.turn.BattleTurn;
import com.gameplay.battle.engine.entity.unit.BattleUnit;
import com.gameplay.battle.engine.rule.SyncEtherRestore;

import java.util.*;

public class BattleField {

	/*------------------------------------------------------------------------------------------------------------------
	.	Battle Result																									*/

	public enum BattleResult {
		ONGOING,
		WIN,
		LOSE,
		DRAW,
		ESCAPED;
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Round Listener																									*/

	// Giao diện nghe khi một vòng mới (round) vào sân, vd. hiện "Round 2/3"
	@FunctionalInterface
	public interface RoundListener {
		void onRoundStarted(int round, int totalRounds);
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Fields																											*/

	private final BattleSide alliedBattleSide = new BattleSide(this, true);
	private final BattleSide opposingBattleSide = new BattleSide(this, false);
	private final BattleActionQueue battleActionQueue = new BattleActionQueue();

	private BattleDamageCalculator damageCalculator = new BattleDamageCalculator();
	private BattleAccuracyCalculator accuracyCalculator = new BattleAccuracyCalculator();
	private SyncEtherRestore syncEtherRestore = new SyncEtherRestore();
	private MoveExecutor moveExecutor = new BasicMoveExecutor();
	private TargetResolver targetResolver = new TargetResolver();

	private BattleTurn currentTurn;

	private int turnCount = 0;

	private final Deque<List<BattleUnit>> pendingRounds = new ArrayDeque<>();
	private int round = 1;
	private boolean roundCleared = false;
	private RoundListener roundListener;

	private BattleResult battleResult = BattleResult.ONGOING;

	/*------------------------------------------------------------------------------------------------------------------
	.	Battle Side																										*/

	public BattleSide getAlliedBattleSide() {
		return alliedBattleSide;
	}

	public BattleSide getOpposingBattleSide() {
		return opposingBattleSide;
	}

	public BattleSide getSide(BattleUnit battleUnit) {
		return alliedBattleSide.onSide(battleUnit) ? alliedBattleSide : opposingBattleSide;
	}

	public BattleSide getOpposingSide(BattleUnit battleUnit) {
		return alliedBattleSide.onSide(battleUnit) ? opposingBattleSide : alliedBattleSide;
	}

	public List<BattleUnit> getAllies() {
		return alliedBattleSide.getUnits();
	}

	public List<BattleUnit> getActiveAllies() {
		return alliedBattleSide.getActiveUnits();
	}

	//	Tìm đồng minh của battleUnit
	public List<BattleUnit> getTeammates(BattleUnit battleUnit) {
		return getSide(battleUnit).getActiveUnits();
	}

	public List<BattleUnit> getOpponents() {
		return opposingBattleSide.getUnits();
	}

	public List<BattleUnit> getActiveOpponents() {
		return opposingBattleSide.getActiveUnits();
	}

	//	Tìm kẻ địch của battleUnit
	public List<BattleUnit> getEnemies(BattleUnit battleUnit) {
		return getOpposingSide(battleUnit).getActiveUnits();
	}

	public List<BattleUnit> getUnits() {
		List<BattleUnit> units = new ArrayList<>(getAllies());
		units.addAll(getOpponents());
		return Collections.unmodifiableList(units);
	}

	public List<BattleUnit> getActiveUnits() {
		List<BattleUnit> units = new ArrayList<>(getActiveAllies());
		units.addAll(getActiveOpponents());
		return Collections.unmodifiableList(units);
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Unit Entrance																									*/

	public boolean enterBattleField(BattleUnit battleUnit) {
		if (battleUnit == null || alliedBattleSide.onSide(battleUnit) || opposingBattleSide.onSide(battleUnit)) {
			return false;
		}

		BattleSide side = battleUnit.isAlly() ? alliedBattleSide : opposingBattleSide;
		if (!side.canEnter(battleUnit)) {
			return false;
		}

		battleUnit.enterBattleField(this);
		side.enterBattleSide(battleUnit);

		battleActionQueue.add(battleUnit);

		return true;
	}

	public boolean leaveBattleField(BattleUnit battleUnit) {
		boolean left = alliedBattleSide.leaveBattleSide(battleUnit) || opposingBattleSide.leaveBattleSide(battleUnit);

		if (left) {
			battleUnit.enterBattleField(null);
			battleActionQueue.remove(battleUnit);
		}

		return left;
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Battle Rule																										*/

	public TargetResolver getTargetResolver() {
		return targetResolver;
	}

	public void setTargetResolver(TargetResolver targetResolver) {
		if (targetResolver != null) {
			this.targetResolver = targetResolver;
		}
	}

	public MoveExecutor getMoveExecutor() {
		return moveExecutor;
	}

	// Đổi cách thực hiện move (vd. bản có hiệu ứng); mặc định BasicMoveExecutor
	public void setMoveExecutor(MoveExecutor moveExecutor) {
		if (moveExecutor != null) {
			this.moveExecutor = moveExecutor;
		}
	}

	public BattleDamageCalculator getDamageCalculator() {
		return damageCalculator;
	}

	public void setDamageCalculator(BattleDamageCalculator damageCalculator) {
		if (damageCalculator != null) {
			this.damageCalculator = damageCalculator;
		}
	}

	public BattleAccuracyCalculator getAccuracyCalculator() {
		return accuracyCalculator;
	}

	public void setAccuracyCalculator(BattleAccuracyCalculator accuracyCalculator) {
		if (accuracyCalculator != null) {
			this.accuracyCalculator = accuracyCalculator;
		}
	}

	public SyncEtherRestore getSyncEtherRestore() {
		return syncEtherRestore;
	}

	public void setSyncEtherRestore(SyncEtherRestore syncEtherRestore) {
		this.syncEtherRestore = syncEtherRestore;
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Round																											*/

	public boolean queueRound(List<BattleUnit> units) {
		if (isOver() || units == null || units.isEmpty() || units.size() > BattleSide.MAX_OPPOSING_UNITS) {
			return false;
		}

		for (BattleUnit unit : units) {
			if (unit == null || unit.isAlly() || getSide(unit) != null) {
				return false;
			}
		}

		pendingRounds.add(List.copyOf(units));
		return true;
	}

	public int getRound() {
		return round;
	}

	public int getTotalRounds() {
		return round + pendingRounds.size();
	}

	public boolean hasNextRound() {
		return !pendingRounds.isEmpty();
	}

	public void setRoundListener(RoundListener roundListener) {
		this.roundListener = roundListener;
	}

	private void startNextRound() {
		roundCleared = false;

		List<BattleUnit> next = pendingRounds.poll();
		if (next == null) {
			return;
		}

		for (BattleUnit old : new ArrayList<>(opposingBattleSide.getUnits())) {
			leaveBattleField(old);
		}

		round++;
		for (BattleUnit unit : next) {
			enterBattleField(unit);
		}

		if (roundListener != null) {
			roundListener.onRoundStarted(round, getTotalRounds());
		}
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Turn Flow																										*/

	public BattleActionQueue getBattleActionQueue() {
		return battleActionQueue;
	}

	public BattleTurn getCurrentTurn() {
		return currentTurn;
	}

	public int getTurnCount() {
		return turnCount;
	}

	public BattleTurn beginNextTurn() {
		if (isOver()) {
			return null;
		}

		if (currentTurn != null && !currentTurn.isFinished()) {
			return currentTurn;
		}

		if (roundCleared) {
			startNextRound();
		}

		currentTurn = battleActionQueue.beginTurn();

		if (currentTurn != null) {
			turnCount++;
		}

		return currentTurn;
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Result																											*/

	public BattleResult getResult() {
		return battleResult;
	}

	public boolean isOver() {
    	return battleResult != BattleResult.ONGOING;
	}

	public boolean escape() {
		if (battleResult != BattleResult.ONGOING) {
			return false;
		}

		battleResult = BattleResult.ESCAPED;
		return true;
	}

	public BattleResult checkBattleResult() {
		if (battleResult != BattleResult.ONGOING) {
			return battleResult;
		}

		boolean alliedDefeated = alliedBattleSide.isDefeated();
		boolean opposingDefeated = opposingBattleSide.isDefeated();

		if (alliedDefeated && opposingDefeated) {
			// Còn vòng chờ thì bên mình chưa hạ hết đối thủ nên không thể hòa: thua
			battleResult = pendingRounds.isEmpty() ? BattleResult.DRAW : BattleResult.LOSE;
		} else if (opposingDefeated) {
			if (pendingRounds.isEmpty()) {
				battleResult = BattleResult.WIN;
			} else {
				roundCleared = true;	// Chưa thắng: hết vòng này, vòng sau vào ở đầu lượt kế tiếp
			}
		} else if (alliedDefeated) {
			battleResult = BattleResult.LOSE;
		}

		return battleResult;
	}
}
