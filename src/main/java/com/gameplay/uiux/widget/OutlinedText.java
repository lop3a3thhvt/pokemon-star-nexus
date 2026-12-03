package com.gameplay.uiux.widget;

import java.awt.*;
import java.awt.geom.AffineTransform;
import java.awt.geom.Rectangle2D;

public final class OutlinedText {

	/*------------------------------------------------------------------------------------------------------------------
	.	Style																											*/

	//	Màu và độ dày; dùng chung nhiều chỗ (tiêu đề, tên màn hình...)
	public record Style(Font font, Color top, Color bottom, Color outline, float outlineWidth,
						Color shadow, int shadowOffset) {

		//	Kiểu tiêu đề game: vàng → cam, viền nâu đậm, bóng đen mờ
		public static Style title(int size) {
			return new Style(new Font("SansSerif", Font.BOLD, size),
					new Color(0xfff3a3), new Color(0xf5a623),
					new Color(0x3b1f0a), size / 8f,
					new Color(0, 0, 0, 120), Math.max(2, size / 14));
		}

		public static Style prompt(int size) {
			return new Style(new Font("SansSerif", Font.BOLD, size),
					Color.WHITE, new Color(0xdbe4ff),
					new Color(0x141a3a), size / 5f,
					new Color(0, 0, 0, 100), Math.max(1, size / 12));
		}
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Constructor																										*/

	private OutlinedText() {
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Drawing																											*/

	public static void drawCentered(Graphics2D g, String text, Style style, int centerX, int baselineY) {
		drawCentered(g, text, style, centerX, baselineY, 1f);
	}

	//	Vẽ chữ căn giữa theo chiều ngang quanh centerX, chân chữ ở baselineY
	public static void drawCentered(Graphics2D g, String text, Style style, int centerX, int baselineY, float alpha) {
		Shape glyphs = style.font().createGlyphVector(g.getFontRenderContext(), text).getOutline();
		Rectangle2D bounds = glyphs.getBounds2D();
		Shape placed = AffineTransform.getTranslateInstance(centerX - bounds.getCenterX(), baselineY).createTransformedShape(glyphs);
		Rectangle2D box = placed.getBounds2D();

		Graphics2D g2 = (Graphics2D) g.create();
		try {
			g2.setComposite(AlphaComposite.SrcOver.derive(Math.max(0f, Math.min(1f, alpha))));
			BasicStroke stroke = new BasicStroke(style.outlineWidth(), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);

			//	1. Bóng đổ
			Shape shadow = AffineTransform.getTranslateInstance(0, style.shadowOffset()).createTransformedShape(placed);
			g2.setColor(style.shadow());
			g2.setStroke(stroke);
			g2.draw(shadow);
			g2.fill(shadow);

			//	2. Viền
			g2.setColor(style.outline());
			g2.draw(placed);

			//	3. Ruột chuyển màu
			g2.setPaint(new GradientPaint(0, (float) box.getMinY(), style.top(), 0, (float) box.getMaxY(), style.bottom()));
			g2.fill(placed);
		} finally {
			g2.dispose();
		}
	}
}
