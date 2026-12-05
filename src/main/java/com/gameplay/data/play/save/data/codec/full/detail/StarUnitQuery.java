package com.gameplay.data.play.save.data.codec.full.detail;

import com.gameplay.data.masterdata.template.unit.type.playable.PlayableStarPartner;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;

@FunctionalInterface
public interface StarUnitQuery {
	PlayableStarPartner find(String starUnitId);

	static StarUnitQuery of(Collection<? extends PlayableStarPartner> all) {
		Map<String, PlayableStarPartner> byId = new LinkedHashMap<>();
		for (PlayableStarPartner starPartner : all) {
			byId.put(String.valueOf(starPartner.getStarUnitId()), starPartner);
		}
		return byId::get;
	}
}
