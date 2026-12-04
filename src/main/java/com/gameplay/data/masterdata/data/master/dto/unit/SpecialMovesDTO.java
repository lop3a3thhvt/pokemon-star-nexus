package com.gameplay.data.masterdata.data.master.dto.unit;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.gameplay.data.masterdata.data.master.dto.move.combat.ResonanceMoveDTO;
import com.gameplay.data.masterdata.data.master.dto.move.starnexus.StarNexusMoveDTO;
import com.gameplay.data.masterdata.data.master.registry.move.combat.ResonanceMoveRegistry;
import com.gameplay.data.masterdata.data.master.registry.move.starnexus.StarNexusMoveRegistry;
import com.gameplay.data.masterdata.template.move.combat.resonance.ResonanceMove;
import com.gameplay.data.masterdata.template.move.starnexus.StarNexusMove;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record SpecialMovesDTO(
		@JsonProperty("resonance_moves")
		List<ResonanceMoveDTO> resonanceMoveDTOList,
		@JsonProperty("star_nexus_moves")
		List<StarNexusMoveDTO> starNexusMoveDTOList
) {
	public SpecialMovesDTO {
		resonanceMoveDTOList = (resonanceMoveDTOList != null) ? List.copyOf(resonanceMoveDTOList) : List.of();
		starNexusMoveDTOList = (starNexusMoveDTOList != null) ? List.copyOf(starNexusMoveDTOList) : List.of();
	}

	public void parse(String starUnitId) {
		for (ResonanceMoveDTO resonanceMoveDTO : resonanceMoveDTOList) {
			ResonanceMove resonanceMove = resonanceMoveDTO.create(starUnitId);
			ResonanceMoveRegistry.register(resonanceMove);
		}

		for (StarNexusMoveDTO starNexusMoveDTO : starNexusMoveDTOList) {
			StarNexusMove starNexusMove = starNexusMoveDTO.create(starUnitId);
			StarNexusMoveRegistry.register(starNexusMove);
		}
	}
}
