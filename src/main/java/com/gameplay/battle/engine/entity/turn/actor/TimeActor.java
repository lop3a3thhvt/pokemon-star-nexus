package com.gameplay.battle.engine.entity.turn.actor;

import com.gameplay.battle.engine.entity.unit.action.ActionClock;

public interface TimeActor {
	ActionClock getActionClock();

	boolean isFainted();
}
