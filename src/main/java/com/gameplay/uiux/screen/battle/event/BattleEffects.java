package com.gameplay.uiux.screen.battle.event;

import com.gameplay.battle.engine.entity.unit.BattleUnit;
import com.gameplay.uiux.screen.battle.BattleView;

import java.awt.*;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

//	Hiệu ứng nổi trên sân: số sát thương, "Trượt!" trên unit, và biểu ngữ giữa màn hình ("Phase 2!"). Thêm từ luồng nào cũng được, vẽ ở luồng giao diện
public class BattleEffects {

	/*------------------------------------------------------------------------------------------------------------------
	.	Constants																										*/

	private static final long FLOAT_MS = 1000;
	private static final long BANNER_MS = 1800;
	private static final int RISE = 50;

	/*------------------------------------------------------------------------------------------------------------------
	.	Fields																											*/

	//	unit null = biểu ngữ giữa màn hình
	private record Item(BattleUnit unit, String text, Color color, long start, long duration) {
	}

	private final List<Item> items = new CopyOnWriteArrayList<>();

	/*------------------------------------------------------------------------------------------------------------------
	.	Add																												*/

	public void add(BattleUnit unit, String text, Color color) {
		items.add(new Item(unit, text, color, System.currentTimeMillis(), FLOAT_MS));
	}

	public void addBanner(String text) {
		items.add(new Item(null, text, new Color(255, 220, 90), System.currentTimeMillis(), BANNER_MS));
	}

	public boolean isActive() {
		return !items.isEmpty();
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Rendering																										*/

	public void paint(Graphics2D g, BattleView view, int width, int height) {
		long now = System.currentTimeMillis();

		for (Item item : items) {
			float t = (now - item.start()) / (float) item.duration();
			if (t >= 1f) {
				items.remove(item);
				continue;
			}

			int alpha = Math.round(255 * (1f - t * t));								//	Giữ rõ lúc đầu, mờ nhanh ở cuối
			if (item.unit() == null) {
				drawText(g, item.text(), width / 2, height / 3, 44f, item.color(), alpha);
				continue;
			}

			Rectangle bounds = view.boundsOf(item.unit());
			if (bounds != null) {
				drawText(g, item.text(), bounds.x + bounds.width / 2, bounds.y + bounds.height / 2 - Math.round(RISE * t), 26f, item.color(), alpha);
			}
		}
	}

	//	Chữ có viền đen để đọc được trên mọi nền
	private static void drawText(Graphics2D g, String text, int centerX, int baseline, float size, Color color, int alpha) {
		g.setFont(g.getFont().deriveFont(Font.BOLD, size));
		int x = centerX - g.getFontMetrics().stringWidth(text) / 2;

		g.setColor(new Color(0, 0, 0, alpha));
		for (int dx = -2; dx <= 2; dx += 2) {
			for (int dy = -2; dy <= 2; dy += 2) {
				g.drawString(text, x + dx, baseline + dy);
			}
		}

		g.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), alpha));
		g.drawString(text, x, baseline);
	}
}