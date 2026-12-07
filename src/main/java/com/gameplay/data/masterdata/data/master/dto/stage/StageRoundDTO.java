package com.gameplay.data.masterdata.data.master.dto.stage;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.gameplay.data.masterdata.template.stage.StageRound;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record StageRoundDTO(
		@JsonProperty("enemy")
		List<EnemyProfileDTO> enemyProfileDTOList
) {
	public StageRoundDTO {
		enemyProfileDTOList = (enemyProfileDTOList == null) ? List.of() : List.copyOf(enemyProfileDTOList);
	}

	public StageRound create(String stageId, int round, double hpThreshold) {
		StageRound.Builder builder = new StageRound.Builder(round);

		for (EnemyProfileDTO enemyProfileDTO : enemyProfileDTOList) {
			builder.addEnemy(enemyProfileDTO.create(stageId, hpThreshold));
		}

		return builder.build();
	}
}
