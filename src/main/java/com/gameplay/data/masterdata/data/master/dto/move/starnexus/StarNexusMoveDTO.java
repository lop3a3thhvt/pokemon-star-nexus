package com.gameplay.data.masterdata.data.master.dto.move.starnexus;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.gameplay.data.masterdata.data.master.registry.move.combat.PokemonMoveRegistry;
import com.gameplay.data.masterdata.template.move.combat.pokemon.PokemonMove;
import com.gameplay.data.masterdata.template.move.starnexus.StarNexusMove;
import com.utils.StringUtils;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record StarNexusMoveDTO(
		@JsonProperty("id")
		int id,
		@JsonProperty("code")
		String code,
		@JsonProperty("prototype")
		String prototype,
		@JsonProperty("base_power")
		int basePower,
		@JsonProperty("target")
		String target,
		@JsonProperty("tags")
		List<String> tags
) {
	public StarNexusMoveDTO {
		code = StringUtils.requireUpperSnakeCase(code, "Resonance Move Code");

		prototype = StringUtils.requireUpperSnakeCase(prototype, "Resonance Move Prototype");

		tags = (tags == null) ? List.of() : List.copyOf(tags);
	}

	public StarNexusMove create(String starPartnerId) {
		PokemonMove movePrototype = PokemonMoveRegistry.getByCode(prototype);
		StarNexusMove.Builder builder = new StarNexusMove.Builder(starPartnerId, id, code, movePrototype)
				.setBasePower(basePower)
				.setTarget(target)
				.setTags(tags);

		return builder.build();
	}
}
