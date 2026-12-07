package com.gameplay.uiux.screen.battle.sprite;

import com.gameplay.data.masterdata.template.move.Move;

import java.util.List;
import java.util.Map;

//	Mặc định: mọi chiêu chạy Attack. overrides cho phép khai riêng từng chiêu (theo id) mà không đụng dữ liệu chiêu, vd. Map.of("ember", List.of("Shoot"))
public class DefaultMoveAnimationResolver implements MoveAnimationResolver {

	private static final List<String> DEFAULT = List.of(UnitSprite.ATTACK);

	private final Map<String, List<String>> overrides;

	public DefaultMoveAnimationResolver(Map<String, List<String>> overrides) {
		this.overrides = Map.copyOf(overrides);
	}

	public DefaultMoveAnimationResolver() {
		this(Map.of());
	}

	@Override
	public List<String> animsOf(Move move) {
		return (move == null) ? List.of() : overrides.getOrDefault(String.valueOf(move.getMoveId()), DEFAULT);
	}
}
