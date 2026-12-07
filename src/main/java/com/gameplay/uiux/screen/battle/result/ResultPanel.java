package com.gameplay.uiux.screen.battle.result;

import com.gameplay.battle.engine.entity.battlefield.BattleField;
import com.gameplay.battle.engine.entity.battlefield.BattleField.BattleResult;

import java.awt.*;

public class ResultPanel {

	/*------------------------------------------------------------------------------------------------------------------
	.	Rendering																										*/

	public void paint(Graphics2D g, BattleField field, int width, int height) {
		BattleResult result = field.getResult();

		g.setColor(new Color(0, 0, 0, 170));
		g.fillRect(0, 0, width, height);

		g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
		center(g, titleOf(result), width / 2, height / 2 - 40, 64f, colorOf(result));

		String detail = "Số lượt: " + field.getTurnCount();
		if (field.getTotalRounds() > 1) {
			detail += "   |   Vòng: " + field.getRound() + " / " + field.getTotalRounds();
		}
		center(g, detail, width / 2, height / 2 + 10, 22f, Color.WHITE);
		center(g, "Bấm để tiếp tục", width / 2, height / 2 + 70, 18f, new Color(255, 255, 255, 170));
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Text																											*/

	private static String titleOf(BattleResult result) {
		return switch (result) {
			case WIN -> "CHIẾN THẮNG";
			case LOSE -> "THẤT BẠI";
			case DRAW -> "HOÀ";
			case ESCAPED -> "ĐÃ BỎ CHẠY";
			default -> "";
		};
	}

	private static Color colorOf(BattleResult result) {
		return switch (result) {
			case WIN -> new Color(255, 220, 90);
			case LOSE -> new Color(235, 90, 90);
			default -> new Color(220, 220, 230);
		};
	}

	private static void center(Graphics2D g, String text, int centerX, int baseline, float size, Color color) {
		g.setFont(g.getFont().deriveFont(Font.BOLD, size));
		g.setColor(color);
		g.drawString(text, centerX - g.getFontMetrics().stringWidth(text) / 2, baseline);
	}
}