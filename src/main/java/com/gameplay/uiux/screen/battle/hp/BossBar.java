package com.gameplay.uiux.screen.battle.hp;

import com.gameplay.battle.engine.entity.unit.BattleUnit;
import com.gameplay.uiux.screen.battle.unit.UnitBadge;

import java.awt.*;
import java.util.function.Function;

//	Thanh HP riêng, lớn, cho kẻ địch từ MONARCH trở lên: tên, cấp, HP, kèm thanh chia đoạn theo phase nếu có từ 2 phase
public class BossBar {

	/*------------------------------------------------------------------------------------------------------------------
	.	Constants																										*/

	public static final int HEIGHT = 54;

	private static final int BAR_HEIGHT = 16;

	/*------------------------------------------------------------------------------------------------------------------
	.	Fields																											*/

	private final Function<BattleUnit, String> nameOf;
	private final HpDisplay hpDisplay;

	/*------------------------------------------------------------------------------------------------------------------
	.	Constructor																										*/

	public BossBar(Function<BattleUnit, String> nameOf, HpDisplay hpDisplay) {
		this.nameOf = nameOf;
		this.hpDisplay = hpDisplay;
	}

	//	Bản cũ: thanh HP không chạy dần
	public BossBar(Function<BattleUnit, String> nameOf) {
		this(nameOf, HpDisplay.instant());
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Rendering																										*/

	public void paint(Graphics2D g, BattleUnit unit, int x, int y, int w) {
		int current = unit.getPartnerPokemon().getCurrentHP();
		int max = unit.getPartnerPokemon().getMaxHP();

		g.setFont(g.getFont().deriveFont(Font.BOLD, 17f));
		g.setColor(Color.WHITE);
		String title = nameOf.apply(unit) + "   Lv." + unit.getUnitProfile().getLevel();
		g.drawString(title, x, y + 16);

		String hp = current + " / " + max;
		g.setFont(g.getFont().deriveFont(Font.PLAIN, 14f));
		g.drawString(hp, x + w - g.getFontMetrics().stringWidth(hp), y + 16);

		HpBar.paint(g, x, y + 24, w, BAR_HEIGHT, hpDisplay.ratioOf(unit));

		if (UnitBadge.showsPhaseBar(unit)) {
			paintPhases(g, unit, x, y + 24 + BAR_HEIGHT + 5, w);
		}
	}

	//	Mỗi phase một đoạn: phase đã qua tối đi, phase hiện tại sáng hẳn, phase sau sáng mờ
	private static void paintPhases(Graphics2D g, BattleUnit unit, int x, int y, int w) {
		int total = unit.getUnitProfile().getStarUnit().getAllPhases().size();
		int current = unit.getCurrentBattlePhase().getPhaseOrdinal();
		int gap = 4;
		int segment = (w - gap * (total - 1)) / total;

		for (int i = 1; i <= total; i++) {
			g.setColor(i < current ? new Color(255, 255, 255, 35) : i == current ? new Color(255, 190, 70) : new Color(255, 190, 70, 110));
			g.fillRoundRect(x + (i - 1) * (segment + gap), y, segment, 6, 4, 4);
		}
	}
}