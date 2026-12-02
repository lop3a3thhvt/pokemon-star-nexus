package com.gameplay.battle.engine.entity.event.effect.fieldeffect;

import com.gameplay.battle.engine.entity.battlefield.BattleSide;
import com.gameplay.battle.engine.entity.event.effect.EffectDuration;
import com.gameplay.battle.engine.entity.turn.actor.TimeActor;

public abstract class FieldEffect implements TimeActor, FieldCondition {

	private BattleSide side;
	private EffectDuration duration = EffectDuration.forever();
	private boolean attached;
	private boolean removed;
	private int stacks = 1;		//	Số lớp
}
