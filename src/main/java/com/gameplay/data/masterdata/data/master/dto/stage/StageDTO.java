package com.gameplay.data.masterdata.data.master.dto.stage;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.gameplay.data.masterdata.template.stage.Stage;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record StageDTO(
		@JsonProperty("id")
		String id,
		@JsonProperty("hp_threshold")
		double hpThreshold,
		@JsonProperty("battle_theme")
		String battleTheme,
		@JsonProperty("round")
		List<StageRoundDTO> stageRoundDTOList
) {
	public StageDTO {
		stageRoundDTOList = (stageRoundDTOList == null) ? List.of() : List.copyOf(stageRoundDTOList);
	}

	public Stage create() {
		Stage.Builder builder = new Stage.Builder(id, battleTheme)
				.setHPThreshold(hpThreshold);

		int round = 1;
		for (StageRoundDTO stageRoundDTO : stageRoundDTOList) {
			builder.addRound(stageRoundDTO.create(id, round++, hpThreshold));
		}

		return builder.build();
	}
}
