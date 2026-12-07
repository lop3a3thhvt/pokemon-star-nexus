package com.gameplay.uiux.screen.battle.hp;

import java.awt.*;

public final class HpBar {

	private HpBar() {}

	public static void paint(Graphics2D g, int x, int y, int w, int h, float ratio) {
		g.setColor(new Color(255, 255, 255, 40));
		g.fillRoundRect(x, y, w, h, h, h);
		g.setColor(ratio > 0.5f ? new Color(90, 210, 120) : ratio > 0.2f ? new Color(240, 200, 70) : new Color(230, 80, 70));
		g.fillRoundRect(x, y, Math.round(w * ratio), h, h, h);
	}
}