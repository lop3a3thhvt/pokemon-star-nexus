package com.gameplay.uiux.screen.battle.log;

import java.awt.*;
import java.util.List;

//	Vẽ vài dòng gần nhất của BattleLog trong khung mờ; dòng mới nhất sáng nhất. Chỉ đọc dữ liệu
public class LogPanel {

	/*------------------------------------------------------------------------------------------------------------------
	.	Constants																										*/

	public static final int WIDTH = 280;

	private static final int VISIBLE_LINES = 6;
	private static final int LINE_HEIGHT = 18;
	private static final int PADDING = 8;

	/*------------------------------------------------------------------------------------------------------------------
	.	Fields																											*/

	private final BattleLog log;

	/*------------------------------------------------------------------------------------------------------------------
	.	Constructor																										*/

	public LogPanel(BattleLog log) {
		this.log = log;
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Rendering																										*/

	//	(x, y) là góc trên trái của khung
	public void paint(Graphics2D g, int x, int y) {
		List<String> lines = log.recent(VISIBLE_LINES);
		if (lines.isEmpty()) {
			return;
		}

		int height = PADDING * 2 + VISIBLE_LINES * LINE_HEIGHT;
		g.setColor(new Color(0, 0, 0, 120));
		g.fillRoundRect(x, y, WIDTH, height, 10, 10);

		Shape oldClip = g.getClip();
		g.clipRect(x, y, WIDTH, height);
		g.setFont(g.getFont().deriveFont(Font.PLAIN, 13f));

		int baseline = y + PADDING + LINE_HEIGHT - 4 + (VISIBLE_LINES - lines.size()) * LINE_HEIGHT;	//	Dồn xuống đáy khung
		for (int i = 0; i < lines.size(); i++) {
			int age = lines.size() - 1 - i;
			g.setColor(new Color(255, 255, 255, Math.max(90, 235 - age * 35)));
			g.drawString(lines.get(i), x + PADDING, baseline + i * LINE_HEIGHT);
		}
		g.setClip(oldClip);
	}
}