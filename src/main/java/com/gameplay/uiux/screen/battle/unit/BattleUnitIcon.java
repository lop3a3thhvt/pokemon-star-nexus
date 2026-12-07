package com.gameplay.uiux.screen.battle.unit;

import com.gameplay.battle.engine.entity.unit.BattleUnit;
import com.gameplay.uiux.widget.collection.unit.UnitIconCache;

import java.awt.*;

//	Icon của một unit trong trận: icon unit nếu có, không thì icon pokemon theo form HIỆN TẠI (đổi form giữa trận thì icon đổi theo)
public final class BattleUnitIcon {

	/*------------------------------------------------------------------------------------------------------------------
	.	Constructor																										*/

	private BattleUnitIcon() {
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Draw																											*/

	public static void draw(Graphics2D g, BattleUnit unit, int x, int y, int size) {
		String id = String.valueOf(unit.getUnitProfile().getStarUnit().getStarUnitId());
		UnitIconCache.draw(g, id, unit.getPartnerPokemon().getCurrentForm(), x, y, size);
	}
}