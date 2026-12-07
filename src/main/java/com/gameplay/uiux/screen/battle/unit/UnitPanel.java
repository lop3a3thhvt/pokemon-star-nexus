package com.gameplay.uiux.screen.battle.unit;

import com.gameplay.battle.engine.entity.unit.BattleUnit;
import com.gameplay.uiux.screen.battle.hp.HpBar;
import com.gameplay.uiux.screen.battle.hp.HpDisplay;
import com.gameplay.uiux.screen.battle.unit.UnitBadge;
import com.gameplay.uiux.widget.collection.unit.UnitIconCache;

import java.awt.*;
import java.util.function.Function;

//	Vẽ một unit trên sân: icon, tên, cấp, thanh HP. Chỉ đọc dữ liệu, không giữ trạng thái trận
public class UnitPanel {

	/*------------------------------------------------------------------------------------------------------------------
	.	Constants																										*/

	public static final int WIDTH = 210;
	public static final int HEIGHT = 84;

	private static final int ICON = 64;

	/*------------------------------------------------------------------------------------------------------------------
	.	Fields																											*/

	private final Function<BattleUnit, String> nameOf;			//	Tên hiển thị (dịch ngôn ngữ ở ngoài, panel không biết)
	private final HpDisplay hpDisplay;

	/*------------------------------------------------------------------------------------------------------------------
	.	Constructor																										*/

	public UnitPanel(Function<BattleUnit, String> nameOf, HpDisplay hpDisplay) {
		this.nameOf = nameOf;
		this.hpDisplay = hpDisplay;
	}

	//	Bản cũ: thanh HP không chạy dần
	public UnitPanel(Function<BattleUnit, String> nameOf) {
		this(nameOf, HpDisplay.instant());
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Rendering																										*/

	public void paint(Graphics2D g, BattleUnit unit, int x, int y) {
		boolean fainted = unit.isFainted();

		g.setColor(new Color(12, 16, 40, fainted ? 120 : 200));
		g.fillRoundRect(x, y, WIDTH, HEIGHT, 16, 16);
		g.setColor(UnitBadge.borderColor(unit));
		g.drawRoundRect(x, y, WIDTH, HEIGHT, 16, 16);

		String id = String.valueOf(unit.getUnitProfile().getStarUnit().getStarUnitId());
		UnitIconCache.draw(g, id, x + 10, y + 10, ICON);

		int textX = x + ICON + 20;
		g.setColor(fainted ? Color.GRAY : Color.WHITE);
		drawFitted(g, nameOf.apply(unit), textX, y + 28, WIDTH - ICON - 32, 15f);

		g.setFont(g.getFont().deriveFont(Font.PLAIN, 13f));
		g.setColor(new Color(255, 255, 255, 190));
		g.drawString("Lv." + unit.getUnitProfile().getLevel(), textX, y + 46);

		if (!UnitBadge.hasOwnHpBar(unit)) {									//	Boss: HP nằm ở BossBar phía trên sân
			int current = unit.getPartnerPokemon().getCurrentHP();
			int max = unit.getPartnerPokemon().getMaxHP();
			HpBar.paint(g, textX, y + 56, WIDTH - ICON - 32, 10, hpDisplay.ratioOf(unit));
			g.drawString(current + " / " + max, textX, y + 78);
		}
	}

	//	Tên dài thì thu nhỏ chữ cho vừa chiều rộng (tối thiểu 10pt), vẫn dài hơn thì cắt bớt và thêm "..."
	private static void drawFitted(Graphics2D g, String text, int x, int baseline, int maxWidth, float size) {
		g.setFont(g.getFont().deriveFont(Font.BOLD, size));
		FontMetrics fm = g.getFontMetrics();
		while (fm.stringWidth(text) > maxWidth && size > 10f) {
			size -= 1f;
			g.setFont(g.getFont().deriveFont(Font.BOLD, size));
			fm = g.getFontMetrics();
		}
		while (fm.stringWidth(text) > maxWidth && text.length() > 1) {
			text = text.substring(0, text.length() - 2) + "…";
			if (fm.stringWidth(text) <= maxWidth) {
				break;
			}
			text = text.substring(0, text.length() - 1);
		}
		g.drawString(text, x, baseline);
	}
}