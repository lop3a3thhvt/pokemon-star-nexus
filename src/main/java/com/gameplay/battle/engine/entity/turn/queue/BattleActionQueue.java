package com.gameplay.battle.engine.entity.turn.queue;

import com.gameplay.battle.engine.entity.turn.BattleTurn;
import com.gameplay.battle.engine.entity.turn.actor.TimeActor;
import com.gameplay.battle.engine.entity.unit.BattleUnit;
import com.gameplay.battle.engine.entity.unit.action.ActionChange;
import com.gameplay.battle.engine.entity.unit.action.ActionClock;

import java.util.*;

public class BattleActionQueue {

	/*------------------------------------------------------------------------------------------------------------------
	.	Constants																										*/

	public static final int MAX_ACTION_PREVIEW = 20;

	/*------------------------------------------------------------------------------------------------------------------
	.	Action Bar Slot																									*/

	public record Slot(TimeActor timeActor, double actionClock, boolean expiry) {
		public Slot(TimeActor timeActor, double actionClock) {
			this(timeActor, actionClock, false);
		}

		public BattleUnit unit() {
			return (timeActor instanceof BattleUnit unit) ? unit : null;
		}

		public boolean isExpiry() {
			return expiry;
		}
	}

	private static final Comparator<Entry> ORDER =
			Comparator.<Entry>comparingDouble(e -> currentActionClock(e.timeActor)).thenComparingInt(e -> e.order);

	//	Giữ thứ tự để sử dụng khi hòa Action Clock
	private static final class Entry {
		private final TimeActor timeActor;
		private int order;

		private Entry(TimeActor timeActor, int order) {
			this.timeActor = timeActor;
			this.order = order;
		}
	}

		/*--------------------------------------------------------------------------------------------------------------
		.	Simulation Action Bar for UI/UX																				*/

	private static final class SimEntry {
		private final TimeActor timeActor;
		private double actionClock;
		private int order;

		private SimEntry(TimeActor timeActor, double actionClock, int order) {
			this.timeActor = timeActor;
			this.actionClock = actionClock;
			this.order = order;
		}
	}

	private static final Comparator<SimEntry> SIM_ORDER =
			Comparator.<SimEntry>comparingDouble(s -> s.actionClock).thenComparingInt(s -> s.order);

	/*------------------------------------------------------------------------------------------------------------------
	.	Fields																											*/

	private final List<Entry> entries = new ArrayList<>();
	private double elapsed;
	private int orderCounter;	//	Cộng sau khi gán để ô đầu của unit tiếp là 0 thì order của unit vừa xong sẽ gán sau cùng mà các phần trước trừ bớt 1
	private int priorityOrderCounter;	//	Trừ sau để né đầu 0 để unit được kéo sau thì lên trước
	//	Unit đang đến lượt
	private BattleUnit turnUnit;
	private int actionPreviewSize = MAX_ACTION_PREVIEW;

	/*------------------------------------------------------------------------------------------------------------------
	.	Actors																											*/

	public void add(TimeActor timeActor) {
		if (timeActor == null || find(timeActor) != null) {
			return;
		}

		timeActor.getActionClock().reset();
		entries.add(new Entry(timeActor, orderCounter++));
	}

	public boolean remove(TimeActor timeActor) {
		return entries.removeIf(e -> e.timeActor == timeActor);
	}

	public boolean isEmpty() {
		removeInactiveActor();
		return entries.isEmpty();
	}

	public boolean hasUnit() {
		removeInactiveActor();
		return entries.stream().anyMatch(e -> e.timeActor instanceof BattleUnit);
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Turn Flow																										*/

	//	Actor đang đến lượt
	public TimeActor peekNextActor() {
		Entry next = findNext();
		return next == null ? null : next.timeActor;
	}

	//	Unit đang tới lượt, null nếu trống / là hiệu ứng
	public BattleUnit peekNextUnit() {
		return (peekNextActor() instanceof BattleUnit unit) ? unit : null;
	}

	//	Trôi đến lượt tiếp theo và trả về nó. Dùng cho các hiệu ứng hết hạn vì không bắt đầu lượt
	public TimeActor elapseToNext() {
		Entry next = findNext();
		if (next == null) {
			return null;
		}

		elapse(currentActionClock(next.timeActor));

		return next.timeActor;
	}

	//	Đến lượt unit tiếp theo
	public BattleTurn beginTurn() {
		Entry next = findNext();
		if (next == null || !(next.timeActor instanceof BattleUnit unit)) {
			return null;
		}

		elapse(currentActionClock(unit));
		turnUnit = unit;

		return new BattleTurn(unit, this);
	}

	//	Kết thúc lượt
	public void finishTurn(double actionSpeed) {
		if (turnUnit != null) {
			finishTurn(turnUnit, actionSpeed);
		}
	}

	//	Kết thúc lượt của unit cụ thể, nếu chịu sát thương cuối lượt mà faint thì loại bỏ khỏi Queue
	public boolean finishTurn(BattleUnit unit, double actionSpeed) {
		removeInactiveActor(unit);

		//	Tránh unit gục giữa chừng
		boolean openedByBeginTurn = unit == turnUnit;

		if (unit == turnUnit) {
			turnUnit = null;
		}

		Entry entry = find(unit);
		if (entry == null) {
			return false;
		}

		// Đảm bảo thời gian đã trôi tới lượt này, nhưng chỉ khi lượt của unit này chưa được mở bằng beginTurn
		// (Nếu đã mở thì unit có thể đang bị chỉnh AV ngay trong lượt, không được để thời gian trôi nhầm)
		if (!openedByBeginTurn) {
			double min = minCurrentActionClock();
			if (min > 0) {
				elapse(min);
			}
		}

		if (unit.isFainted()) {
			entries.remove(entry);
			return true;
		}

		unit.getActionClock().resetAfterAction(actionSpeed);
		entry.order = orderCounter++;
		return true;
	}

	public boolean finishActor(TimeActor actor) {
		Entry entry = find(actor);
		if (entry == null) {
			return false;
		}

		actor.getActionClock().resetAfterAction(0);
		entry.order = orderCounter++;
		return true;
	}

	public boolean grantImmediateTurn(BattleUnit unit) {
		Entry entry = find(unit);
		if (entry == null || unit.isFainted()) {
			return false;
		}

		unit.getActionClock().sprintToReadyForAction();
		entry.order = --priorityOrderCounter;
		return true;
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Action Clock																									*/

	public double getActionClock(TimeActor actor) {
		return (find(actor) == null) ? -1 : currentActionClock(actor);
	}

	public double getElapsedClock() {
		return elapsed;
	}

	private boolean actionModify(TimeActor actor, double tempo, double shift) {
		Entry entry = find(actor);
		if (entry == null) {
			return false;
		}

		ActionClock clock = actor.getActionClock();

		if (tempo < 0) {
			clock.accel(-tempo);
		} else if (tempo > 0) {
			clock.decel(tempo);
		}

		if (shift < 0) {
			clock.sprint(-shift);
		} else if (shift > 0) {
			clock.delay(shift);
		}

		double change = clock.getBaseActionClock() * tempo + shift;

		if (change < 0) {
			//	Kéo lên thì đẩy trước unit đã kéo trước (So sánh nếu cùng clock)
			entry.order = --priorityOrderCounter;
		} else if (change > 0) {
			//	Đẩy xuống thì xuống dưới unit đã ở dưới (So sánh nếu cùng clock)
			entry.order = orderCounter++;
		}

		return true;
	}

	public boolean changeTempo(TimeActor actor, double tempoChange) {
		return actionModify(actor, tempoChange, 0);
	}

	public boolean accel(TimeActor actor, double accel) {
		if (accel <= 0) {
			return false;
		}
		return changeTempo(actor, -accel);
	}

	public boolean decel(TimeActor actor, double decel) {
		if (decel <= 0) {
			return false;
		}
		return changeTempo(actor, decel);
	}

	public boolean changeShift(TimeActor actor, double shiftChange) {
		return actionModify(actor, 0, shiftChange);
	}

	public boolean sprint(TimeActor actor, double sprint) {
		if (sprint <= 0) {
			return false;
		}
		return changeShift(actor, -sprint);
	}

	public boolean delay(TimeActor actor, double delay) {
		if (delay <= 0) {
			return false;
		}
		return changeShift(actor, delay);
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Upcoming Queue for UI/UX																						*/

	public int getActionPreviewSize() {
		return actionPreviewSize;
	}

	public void setActionPreviewSize(int previewSize) {
		this.actionPreviewSize = Math.max(1, previewSize);
	}

	public List<Slot> preview(int actionPreviewSize, BattleUnit chosenUnit, double chosenActionSpeed, List<ActionChange> changes) {
		removeInactiveActor();

		List<SimEntry> simulated = new ArrayList<>();
		for (Entry entry : entries) {
			simulated.add(new SimEntry(entry.timeActor, currentActionClock(entry.timeActor), entry.order));
		}

		List<Slot> result = new ArrayList<>();
		double time = 0;
		int simulatedOrder = orderCounter;
		int simulatedPriority = priorityOrderCounter;
		boolean chosenUnitDone = false;	//	Áp thay đổi của action speed đúng 1 lần

		//	Thay đổi khi áp dụng kỹ năng / hiệu ứng
		Map<TimeActor, double[]> merged = new LinkedHashMap<>();
		for (ActionChange actionChange : changes) {
			if (actionChange.actor() != chosenUnit) {
				double[] sum = merged.computeIfAbsent(actionChange.actor(), k -> new double[2]);
				sum[0] += actionChange.tempo();
				sum[1] += actionChange.shift();
			}
		}

		for (SimEntry simEntry : simulated) {
			double[] sum = merged.get(simEntry.timeActor);
			if (sum != null) {
				ActionClock clock = simEntry.timeActor.getActionClock();
				simEntry.actionClock = clock.previewActionClock(sum[0], sum[1]);

				double netChange = sum[0] * clock.getBaseActionClock() + sum[1];
				if (netChange < 0) {
					simEntry.order = --simulatedPriority;
				} else if (netChange > 0) {
					simEntry.order = simulatedOrder++;
				}
			}
		}

		while (result.size() < actionPreviewSize && !simulated.isEmpty()) {
			SimEntry next = simulated.stream().min(SIM_ORDER).orElseThrow();	//	Ai đến lượt tiếp

			double delta = next.actionClock;	//	Còn bao lâu đến lượt tính từ lần mô phỏng này
			time += delta;		//	Còn bao lâu đến lượt tính từ đầu lượt này

			for (SimEntry sim : simulated) {
				sim.actionClock = Math.max(0, sim.actionClock - delta);
			}

			result.add(new Slot(next.timeActor, time));

			double base = next.timeActor.getActionClock().getBaseActionClock();
			if (next.timeActor == chosenUnit && !chosenUnitDone) {
				next.actionClock = Math.max(0, base - chosenActionSpeed);
				chosenUnitDone = true;
			} else {
				next.actionClock = base;
			}
			next.order = simulatedOrder++;
		}

		return result;
	}

	//	Thứ tự lượt sắp tới như hiện tại
	public List<Slot> getUpcoming() {
		return preview(actionPreviewSize, null, 0, List.of());
	}

	//	Thứ tự lượt nếu unit dùng chiêu có actionSpeed ở lượt này (xem trước khi chọn chiêu)
	public List<Slot> getUpcomingAfter(BattleUnit unit, double actionSpeed) {
		return preview(actionPreviewSize, unit, actionSpeed, List.of());
	}

	//	Như trên, kèm thay đổi AV của actor khác do chiêu gây ra (kéo sớm / đẩy lùi mục tiêu).
	//	Thay đổi nhắm vào chính unit dùng chiêu bị bỏ qua: phần đó đã nằm trong actionSpeed
	public List<Slot> getUpcomingAfter(BattleUnit unit, double actionSpeed, List<ActionChange> changes) {
		return preview(actionPreviewSize, unit, actionSpeed, changes);
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Internals																										*/

	private static double currentActionClock(TimeActor timeActor) {
		return timeActor.getActionClock().getCurrentActionClock();
	}

	private void elapse(double elapsedClock) {
		if (elapsedClock <= 0) {
			return;
		}

		for (Entry entry : entries) {
			entry.timeActor.getActionClock().elapse(elapsedClock);
		}

		this.elapsed += elapsedClock;
	}

	private double minCurrentActionClock() {
		return entries.stream().mapToDouble(e -> currentActionClock(e.timeActor)).min().orElse(0);
	}

	private Entry find(TimeActor actor) {
		for (Entry entry : entries) {
			if (entry.timeActor == actor) {
				return entry;
			}
		}
		return null;
	}

	private Entry findNext() {
		removeInactiveActor();
		return entries.stream().min(ORDER).orElse(null);
	}

	private void removeInactiveActor() {
		entries.removeIf(e -> e.timeActor.isFainted());
	}

	//	Chừa lại unit đang faint để xử lý
	private void removeInactiveActor(BattleUnit except) {
		entries.removeIf(e -> e.timeActor != except && e.timeActor.isFainted());
	}
}
