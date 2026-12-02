package com.gameplay.battle.engine.entity.unit.profile;

import com.gameplay.data.masterdata.template.unit.StarUnit;

public interface UnitProfile {
	StarUnit<?, ?> getStarUnit();
	String getProfileId();
	int getLevel();
}
