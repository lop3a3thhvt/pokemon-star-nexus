package com.gameplay.data.masterdata.data.master.dto.stage;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.gameplay.data.masterdata.content.EnemyProfile;
import com.gameplay.data.masterdata.data.master.registry.unit.enemy.StarEnemyRegistry;
import com.gameplay.data.masterdata.template.unit.StarUnit;
import com.gameplay.data.masterdata.template.unit.type.enemy.StarEnemy;

@JsonIgnoreProperties(ignoreUnknown = true)
public record EnemyProfileDTO(
		@JsonProperty("profile")
		String profile,
		@JsonProperty("level")
		int level
) {
	public EnemyProfileDTO {}

	public EnemyProfile create(String stageId, double hpThreshold) {
		StarEnemy starEnemy = StarEnemyRegistry.getStarEnemyByCode(profile);
		EnemyProfile enemyProfile = new EnemyProfile(stageId, starEnemy, level, hpThreshold);
		return enemyProfile;
	}
}
