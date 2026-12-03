package com.gameplay.uiux.widget;

import java.awt.*;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

public class MeteorShower {

	/*------------------------------------------------------------------------------------------------------------------
	.	Constants																										*/

	private static final double EVERY_MS = 2500;				//	Trung bình bao lâu một sao băng
	private static final int MAX_AT_ONCE = 3;
	private static final double LIFE_MS = 900;
	private static final double SPEED = 0.9;					//	Bề ngang vùng vẽ mỗi giây
	private static final double TAIL = 0.16;					//	Độ dài đuôi (tỉ lệ bề ngang)

	/*------------------------------------------------------------------------------------------------------------------
	.	Meteor																											*/

	//	Đầu ở (x, y) 0..1, hướng bay (dx, dy) đã chuẩn hoá, tuổi ms
	private static final class Meteor {
		double x;
		double y;
		final double dx;
		final double dy;
		double age;

		Meteor(double x, double y, double dx, double dy) {
			this.x = x;
			this.y = y;
			this.dx = dx;
			this.dy = dy;
		}
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Fields																											*/

	private final List<Meteor> meteors = new ArrayList<>();
	private final Random random = new Random();
	private long lastMs = -1;

	/*------------------------------------------------------------------------------------------------------------------
	.	Rendering																										*/

	public void paint(Graphics2D g, int width, int height) {
		update(System.currentTimeMillis());

		Graphics2D g2 = (Graphics2D) g.create();
		try {
			g2.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
			for (Meteor meteor : meteors) {
				paintMeteor(g2, meteor, width, height);
			}
		} finally {
			g2.dispose();
		}
	}

	private static void paintMeteor(Graphics2D g, Meteor meteor, int width, int height) {
		//	Hiện nhanh lúc đầu, mờ dần về cuối
		double life = meteor.age / LIFE_MS;
		double fade = (life < 0.15) ? life / 0.15 : 1 - (life - 0.15) / 0.85;
		int alpha = (int) Math.round(255 * Math.max(0, Math.min(1, fade)));
		if (alpha <= 0) {
			return;
		}

		double hx = meteor.x * width, hy = meteor.y * height;
		double tail = TAIL * width;
		double tx = hx - meteor.dx * tail, ty = hy - meteor.dy * tail;

		g.setPaint(new GradientPaint((float) hx, (float) hy, new Color(255, 255, 255, alpha),
				(float) tx, (float) ty, new Color(170, 190, 255, 0)));
		g.draw(new Line2D.Double(hx, hy, tx, ty));

		g.setColor(new Color(255, 255, 255, alpha));
		g.fill(new Ellipse2D.Double(hx - 2, hy - 2, 4, 4));
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Simulation																										*/

	private void update(long now) {
		double dt = (lastMs < 0) ? 0 : Math.min(100, now - lastMs);	//	Chặn bước nhảy lớn khi vừa quay lại màn
		lastMs = now;

		Iterator<Meteor> it = meteors.iterator();
		while (it.hasNext()) {
			Meteor meteor = it.next();
			meteor.age += dt;
			meteor.x += meteor.dx * SPEED * dt / 1000;
			meteor.y += meteor.dy * SPEED * dt / 1000;
			if (meteor.age >= LIFE_MS) {
				it.remove();
			}
		}

		if (meteors.size() < MAX_AT_ONCE && random.nextDouble() < dt / EVERY_MS) {
			spawn();
		}
	}

	private void spawn() {
		boolean toLeft = random.nextBoolean();
		double angle = Math.toRadians(20 + random.nextDouble() * 20);	//	Chếch xuống 20-40 độ
		double dx = Math.cos(angle) * (toLeft ? -1 : 1);
		double dy = Math.sin(angle);
		double x = toLeft ? 0.45 + random.nextDouble() * 0.55 : random.nextDouble() * 0.55;
		double y = random.nextDouble() * 0.4;								//	Xuất hiện ở nửa trên
		meteors.add(new Meteor(x, y, dx, dy));
	}

}
