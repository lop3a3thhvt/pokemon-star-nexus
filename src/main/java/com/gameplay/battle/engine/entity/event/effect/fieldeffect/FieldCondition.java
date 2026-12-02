package com.gameplay.battle.engine.entity.event.effect.fieldeffect;

import com.gameplay.battle.engine.entity.battlefield.BattleField;
import com.gameplay.battle.engine.entity.battlefield.BattleSide;
import com.gameplay.battle.engine.entity.turn.step.EndStepResult;
import com.gameplay.battle.engine.entity.unit.BattleUnit;
import com.gameplay.data.masterdata.attribute.type.PokemonType;

public interface FieldCondition {

	//	side = null nếu áp cho cả sân
	default void onApply(BattleField field, BattleSide side) {}

	default void onRemove(BattleField field, BattleSide side) {}

	//	Hết lượt mà không bị ghi đè / xóa (Hết lượt tự nhiên)
	default void onExpire(BattleField field, BattleSide side) {}

	default void onTick(BattleField field, BattleSide side) {}

	default void onEntry(BattleUnit unit) {}

	default void onTurnStart(BattleUnit unit) {}

	default void onTurnEnd(BattleUnit unit, EndStepResult result) {}

	default double damageMultiplier(BattleUnit attacker, BattleUnit target, PokemonType moveType) {
		return 1.0;
	}
}
