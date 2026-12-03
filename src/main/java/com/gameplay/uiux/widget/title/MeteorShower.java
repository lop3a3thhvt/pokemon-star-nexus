package com.gameplay.uiux.widget.title;

import java.awt.*;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

public class MeteorShower {

	/*------------------------------------------------------------------------------------------------------------------
	.	Constants																										*/

	private static final double EVERY_MS = 2500;				//	Trung bình bao lâu một sao băng
	private static final int MAX_AT_ONCE = 3;
	private static final double LIFE_MS = 1100;
	private static final double SPEED = 0.8;					//	Bề ngang vùng vẽ mỗi giây
	private static final double TAIL = 0.20;					//	Độ dài vệt (tỉ lệ bề ngang)

	//	Kích thước (px)
	private static final double CORE_RADIUS = 5;				//	Lõi màu ở đầu
	private static final double GLOW_RADIUS = 22;				//	Quầng sáng quanh đầu
	private static final double TAIL_WIDTH = 7;				//	Bề ngang vệt ngay sau đầu (thon về 0 ở cuối)

	//	Hướng bay cố định: từ trái xuống phải, chếch xuống ANGLE_DEG độ so với phương ngang
	private static final double ANGLE_DEG = 30;
	private static final double DIR_X = Math.cos(Math.toRadians(ANGLE_DEG));
	private static final double DIR_Y = Math.sin(Math.toRadians(ANGLE_DEG));

	//	7 màu cầu vồng: đỏ, cam, vàng, lục, lam, chàm, tím (để tươi cho sáng trên nền tối)
	private static final Color[] RAINBOW = {
			new Color(0xff5a5a), new Color(0xffa63d), new Color(0xffec5c), new Color(0x5dff7a),
			new Color(0x4fd2ff), new Color(0x6f7dff), new Color(0xc77dff)
	};

	/*------------------------------------------------------------------------------------------------------------------
	.	Meteor																											*/

	//	Đầu ở (x, y) 0..1, màu riêng, tuổi ms; hướng bay dùng chung DIR_X / DIR_Y
	private static final class Meteor {
		double x;
		double y;
		final Color color;
		double age;

		Meteor(double x, double y, Color color) {
			this.x = x;
			this.y = y;
			this.color = color;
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
			g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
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
		double fade = (life < 0.12) ? life / 0.12 : 1 - (life - 0.12) / 0.88;
		float strength = (float) Math.max(0, Math.min(1, fade));
		if (strength <= 0) {
			return;
		}

		double hx = meteor.x * width, hy = meteor.y * height;
		double tail = TAIL * width;
		double tx = hx - DIR_X * tail, ty = hy - DIR_Y * tail;
		Color c = meteor.color;

		//	1. Vệt trắng thon dần: hình tam giác dài, rộng TAIL_WIDTH ở đầu, nhọn ở cuối
		double nx = -DIR_Y * TAIL_WIDTH / 2, ny = DIR_X * TAIL_WIDTH / 2;		//	Pháp tuyến (vuông góc hướng bay)
		Path2D trail = new Path2D.Double();
		trail.moveTo(hx + nx, hy + ny);
		trail.lineTo(hx - nx, hy - ny);
		trail.lineTo(tx, ty);
		trail.closePath();
		g.setPaint(new GradientPaint((float) hx, (float) hy, withAlpha(Color.WHITE, 0.9f * strength),
				(float) tx, (float) ty, withAlpha(Color.WHITE, 0f)));
		g.fill(trail);

		//	2. Quầng sáng màu quanh đầu: đậm ở giữa, tan ra ngoài
		g.setPaint(new RadialGradientPaint((float) hx, (float) hy, (float) GLOW_RADIUS,
				new float[]{0f, 0.35f, 1f},
				new Color[]{withAlpha(c, 0.85f * strength), withAlpha(c, 0.35f * strength), withAlpha(c, 0f)}));
		g.fill(new Ellipse2D.Double(hx - GLOW_RADIUS, hy - GLOW_RADIUS, GLOW_RADIUS * 2, GLOW_RADIUS * 2));

		//	3. Lõi màu sáng ở đầu
		g.setColor(withAlpha(brighter(c), strength));
		g.fill(new Ellipse2D.Double(hx - CORE_RADIUS, hy - CORE_RADIUS, CORE_RADIUS * 2, CORE_RADIUS * 2));
	}

	private static Color withAlpha(Color color, float alpha) {
		int a = Math.round(255 * Math.max(0f, Math.min(1f, alpha)));
		return new Color(color.getRed(), color.getGreen(), color.getBlue(), a);
	}

	//	Màu sáng hơn một chút (pha trắng 35%) cho lõi nổi bật trên quầng
	private static Color brighter(Color color) {
		return new Color(
				color.getRed() + (255 - color.getRed()) * 35 / 100,
				color.getGreen() + (255 - color.getGreen()) * 35 / 100,
				color.getBlue() + (255 - color.getBlue()) * 35 / 100);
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
			meteor.x += DIR_X * SPEED * dt / 1000;
			meteor.y += DIR_Y * SPEED * dt / 1000;
			if (meteor.age >= LIFE_MS) {
				it.remove();
			}
		}

		if (meteors.size() < MAX_AT_ONCE && random.nextDouble() < dt / EVERY_MS) {
			spawn();
		}
	}

	//	Xuất hiện ở phía trên bên trái (còn chỗ bay xuống phải), màu ngẫu nhiên trong 7 màu cầu vồng
	private void spawn() {
		double x = random.nextDouble() * 0.6;
		double y = random.nextDouble() * 0.35;
		Color color = RAINBOW[random.nextInt(RAINBOW.length)];
		meteors.add(new Meteor(x, y, color));
	}
}
