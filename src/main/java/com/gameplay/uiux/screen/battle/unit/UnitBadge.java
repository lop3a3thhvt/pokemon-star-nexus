package com.gameplay.uiux.screen.battle.unit;

import com.gameplay.battle.engine.entity.unit.BattleUnit;
import com.gameplay.data.masterdata.content.EnemyProfile;
import com.gameplay.data.masterdata.template.unit.type.enemy.EnemyRank;

import java.awt.*;

public final class UnitBadge {

	/*------------------------------------------------------------------------------------------------------------------
	.	Constants																										*/

	//	Từ hạng này trở lên là boss (thanh HP riêng lớn, viền vàng); theo thứ tự khai báo của EnemyRank
	private static final EnemyRank BOSS_FROM = EnemyRank.MONARCH;

	private static final Color BORDER_ALLY = new Color(120, 200, 255);
	private static final Color BORDER_OPPONENT = new Color(255, 140, 120);
	private static final Color BORDER_BOSS = new Color(255, 205, 80);

	/*------------------------------------------------------------------------------------------------------------------
	.	Constructor																										*/

	private UnitBadge() {
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Rules																											*/

	//	Hạng của unit nếu là kẻ địch từ stage (EnemyProfile); bên mình hoặc profile khác thì null
	static EnemyRank rankOf(BattleUnit unit) {
		return (unit.getUnitProfile() instanceof EnemyProfile enemy) ? enemy.getStarUnit().getEnemyRank() : null;
	}

	public static boolean isBoss(BattleUnit unit) {
		EnemyRank rank = rankOf(unit);
		return rank != null && rank.compareTo(BOSS_FROM) >= 0;
	}

	//	Boss có thanh HP riêng (BossBar), panel của nó không vẽ thanh HP nữa
	public static boolean hasOwnHpBar(BattleUnit unit) {
		return isBoss(unit);
	}

	//	Thanh phase chỉ cho boss có từ 2 phase trở lên
	public static boolean showsPhaseBar(BattleUnit unit) {
		return isBoss(unit) && unit.getUnitProfile().getStarUnit().getAllPhases().size() > 1;
	}

	public static Color borderColor(BattleUnit unit) {
		if (unit.isAlly()) {
			return BORDER_ALLY;
		}
		return isBoss(unit) ? BORDER_BOSS : BORDER_OPPONENT;
	}
}