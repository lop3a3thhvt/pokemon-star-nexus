package com.gameplay.battle.entity.turn.actor;

import com.gameplay.battle.entity.unit.action.ActionClock;

public interface TimeActor {
	ActionClock getActionClock();

	boolean isFainted();
}
