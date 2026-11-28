package com.gameplay.battle.entity.turn;

import com.gameplay.battle.entity.turn.actor.TimeActor;

public class BattleActionQueue {

	/*------------------------------------------------------------------------------------------------------------------
	.	Constants																										*/

	public static final int MAX_ACTION_PREVIEW = 15;

	/*------------------------------------------------------------------------------------------------------------------
	.	Action Bar Slot																									*/

	public record Slot(TimeActor timeActor, double actionClock, boolean expery) {
		public Slot(TimeActor timeActor, double actionClock) {
			this(timeActor, actionClock, false);
		}
	}

	private static final class Entry {
		private final TimeActor timeActor;
		private int order;

		private Entry(TimeActor timeActor, int order) {
			this.timeActor = timeActor;
			this.order = order;
		}
	}
}
