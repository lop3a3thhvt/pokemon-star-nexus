package com.gameplay.uiux.screen.battle.queue;

import com.gameplay.battle.engine.entity.unit.BattleUnit;
import com.gameplay.uiux.screen.battle.unit.BattleUnitIcon;

import java.awt.*;
import java.util.ArrayList;
import java.util.List;

//	Thanh thứ tự lượt dọc ở cạnh sân: ô trên cùng là unit sắp đi, viền xanh = bên mình, đỏ = đối thủ
public class ActionQueueBar {

	/*------------------------------------------------------------------------------------------------------------------
	.	Constants																										*/

	public static final int WIDTH = 56;

	private static final int SLOT = 48;
	private static final int GAP = 6;
	private static final int MAX_ROWS = 8;
	private static final float SLIDE_SPEED = 14f;						//	Càng lớn ô càng bám nhanh vị trí mới
	private static final float FADE_SPEED = 6f;

	/*------------------------------------------------------------------------------------------------------------------
	.	Fields																											*/

	//	Một ô đang hiển thị: vị trí hiện tại trượt dần tới vị trí đích; alpha tăng dần khi mới xuất hiện
	private static final class Slot {
		private final BattleUnit unit;
		private float y;
		private int targetY;
		private float alpha;
		private boolean first;

		private Slot(BattleUnit unit, float y) {
			this.unit = unit;
			this.y = y;
		}
	}

	private final ActionQueueView view;
	private final List<Slot> slots = new ArrayList<>();					//	Chỉ dùng ở luồng vẽ
	private long lastNanos = System.nanoTime();

	private volatile BattleUnit previewActor;							//	null = hiện thứ tự hiện tại
	private volatile double previewSpeed;

	/*------------------------------------------------------------------------------------------------------------------
	.	Constructor																										*/

	public ActionQueueBar(ActionQueueView view) {
		this.view = view;
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Preview																											*/

	//	Hiện thứ tự lượt nếu actor dùng chiêu có actionSpeed này (vd. lúc đang chọn mục tiêu)
	public void showAfter(BattleUnit actor, double actionSpeed) {
		this.previewSpeed = actionSpeed;
		this.previewActor = actor;
	}

	public void clearPreview() {
		this.previewActor = null;
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Rendering																										*/

	//	(x, y) là góc trên trái; availableHeight giới hạn số ô vẽ được. Mỗi ô trượt mượt tới vị trí mới khi thứ tự đổi
	public void paint(Graphics2D g, int x, int y, int availableHeight) {
		int limit = Math.max(1, Math.min(MAX_ROWS, (availableHeight + GAP) / (SLOT + GAP)));
		BattleUnit actor = previewActor;
		List<ActionQueueView.Row> rows = (actor == null) ? view.rows(limit) : view.rowsAfter(actor, previewSpeed, limit);

		long now = System.nanoTime();
		float dt = Math.min(0.1f, (now - lastNanos) / 1_000_000_000f);
		lastNanos = now;

		sync(rows, y);
		step(dt);

		if (slots.isEmpty()) {
			return;
		}

		g.setColor(new Color(0, 0, 0, actor == null ? 110 : 160));					//	Đang xem trước thì nền đậm hơn để phân biệt
		g.fillRoundRect(x - 4, y - 4, WIDTH, rows.size() * (SLOT + GAP) + 2, 12, 12);

		Composite old = g.getComposite();
		for (Slot slot : slots) {
			g.setComposite(AlphaComposite.SrcOver.derive(Math.max(0f, Math.min(1f, slot.alpha))));
			paintSlot(g, slot.unit, x, Math.round(slot.y), slot.first);
		}
		g.setComposite(old);
	}

	//	Ghép các dòng mới với ô cũ cùng unit (ô cũ chưa ghép đầu tiên); dòng không ghép được là ô mới, ô cũ thừa thì bỏ
	private void sync(List<ActionQueueView.Row> rows, int top) {
		List<Slot> pool = new ArrayList<>(slots);
		List<Slot> next = new ArrayList<>();

		for (int i = 0; i < rows.size(); i++) {
			BattleUnit unit = rows.get(i).unit();
			Slot match = null;
			for (Slot candidate : pool) {
				if (candidate.unit == unit) {
					match = candidate;
					break;
				}
			}

			int targetY = top + i * (SLOT + GAP);
			if (match != null) {
				pool.remove(match);
			} else {
				match = new Slot(unit, targetY);									//	Ô mới: hiện tại chỗ, mờ dần vào
			}
			match.targetY = targetY;
			match.first = (i == 0);
			next.add(match);
		}

		slots.clear();
		slots.addAll(next);
	}

	private void step(float dt) {
		float slide = Math.min(1f, dt * SLIDE_SPEED);
		float fade = Math.min(1f, dt * FADE_SPEED);
		for (Slot slot : slots) {
			slot.y += (slot.targetY - slot.y) * slide;
			slot.alpha += (1f - slot.alpha) * fade;
		}
	}

	private void paintSlot(Graphics2D g, BattleUnit unit, int x, int y, boolean first) {
		BattleUnitIcon.draw(g, unit, x, y, SLOT);

		g.setStroke(new BasicStroke(first ? 3f : 2f));
		g.setColor(first ? new Color(255, 220, 90) : sideColor(unit));
		g.drawRoundRect(x, y, SLOT, SLOT, 10, 10);
		g.setStroke(new BasicStroke(1f));

		if (first) {																//	Chấm nhỏ cùng màu phe cho ô đầu, vì viền đã dành cho "đang đi"
			g.setColor(sideColor(unit));
			g.fillOval(x + SLOT - 12, y + 2, 10, 10);
		}
	}

	private static Color sideColor(BattleUnit unit) {
		return unit.isAlly() ? new Color(90, 160, 255) : new Color(235, 90, 90);
	}
}