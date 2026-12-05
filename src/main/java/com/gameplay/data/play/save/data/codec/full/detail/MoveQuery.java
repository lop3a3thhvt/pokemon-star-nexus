package com.gameplay.data.play.save.data.codec.full.detail;

import com.gameplay.data.masterdata.template.move.Move;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;

public interface MoveQuery {
	String idOf(Move move);

	Move find(String moveId);

	static MoveQuery of(Collection<? extends Move> all, Function<Move, String> idFunction) {
		Map<String, Move> byId = new LinkedHashMap<>();
		for (Move move : all) {
			byId.put(idFunction.apply(move), move);
		}

		return new MoveQuery() {
			@Override
			public String idOf(Move move) {
				String id = idFunction.apply(move);
				return byId.containsKey(id) ? id : null;
			}

			@Override
			public Move find(String moveId) {
				return byId.get(moveId);
			}
		};
	}
}
