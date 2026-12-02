package com.gameplay.battle.engine.entity.unit.action;

import com.gameplay.battle.engine.entity.turn.actor.TimeActor;

public record ActionChange(TimeActor actor, double tempo, double shift) {
}
