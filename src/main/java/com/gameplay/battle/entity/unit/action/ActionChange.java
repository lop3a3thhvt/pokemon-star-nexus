package com.gameplay.battle.entity.unit.action;

import com.gameplay.battle.entity.turn.actor.TimeActor;

public record ActionChange(TimeActor actor, double tempo, double shift) {
}
