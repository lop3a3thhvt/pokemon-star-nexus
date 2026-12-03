package com.gameplay.uiux.widget;

import java.awt.*;
import java.awt.geom.AffineTransform;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;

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
					new Color(0xF3E0D2), size / 8f,
					new Color(0, 0, 0, 120), Math.max(2, size / 14));
		}

		public static Style prompt(int size) {
			return new Style(new Font("Intel One Mono", Font.BOLD, size),
					new Color(0x8EADDB), new Color(0x5B7FC0),
					new Color(0xEFEBEB), size / 5f,
					new Color(255, 255, 255, 70), 0);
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
		float a = Math.max(0f, Math.min(1f, alpha));
		if (a <= 0f) {
			return;
		}

		Shape glyphs = style.font().createGlyphVector(g.getFontRenderContext(), text).getOutline();
		Rectangle2D bounds = glyphs.getBounds2D();
		Shape placed = AffineTransform.getTranslateInstance(centerX - bounds.getCenterX(), baselineY).createTransformedShape(glyphs);

		if (a >= 1f) {
			paintLayers(g, placed, style);								//	Không mờ: vẽ thẳng
			return;
		}

		//	Vùng ảnh tạm đủ chứa chữ + viền + bóng
		int pad = (int) Math.ceil(style.outlineWidth()) + Math.abs(style.shadowOffset()) + 2;
		Rectangle2D box = placed.getBounds2D();
		int x = (int) Math.floor(box.getMinX()) - pad;
		int y = (int) Math.floor(box.getMinY()) - pad;
		int w = (int) Math.ceil(box.getWidth()) + pad * 2;
		int h = (int) Math.ceil(box.getHeight()) + pad * 2;

		BufferedImage layer = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
		Graphics2D lg = layer.createGraphics();
		try {
			lg.setRenderingHints(g.getRenderingHints());				//	Giữ khử răng cưa như màn hình
			lg.translate(-x, -y);
			paintLayers(lg, placed, style);							//	Vẽ đậm 100%
		} finally {
			lg.dispose();
		}

		Graphics2D g2 = (Graphics2D) g.create();
		try {
			g2.setComposite(AlphaComposite.SrcOver.derive(a));
			g2.drawImage(layer, x, y, null);							//	Dán cả khối với độ mờ
		} finally {
			g2.dispose();
		}
	}

	//	Bóng → viền → ruột chuyển màu, đậm 100%
	private static void paintLayers(Graphics2D g, Shape placed, Style style) {
		Rectangle2D box = placed.getBounds2D();
		Graphics2D g2 = (Graphics2D) g.create();
		try {
			BasicStroke stroke = new BasicStroke(style.outlineWidth(), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
			g2.setStroke(stroke);

			Shape shadow = AffineTransform.getTranslateInstance(0, style.shadowOffset()).createTransformedShape(placed);
			g2.setColor(style.shadow());
			g2.draw(shadow);
			g2.fill(shadow);

			g2.setColor(style.outline());
			g2.draw(placed);

			g2.setPaint(new GradientPaint(0, (float) box.getMinY(), style.top(), 0, (float) box.getMaxY(), style.bottom()));
			g2.fill(placed);
		} finally {
			g2.dispose();
		}
	}

	public static void drawPulsing(Graphics2D g, String text, Style style, int centerX, int baselineY, float alpha, float pulse) {
		Shape glyphs = style.font().createGlyphVector(g.getFontRenderContext(), text).getOutline();
		Rectangle2D bounds = glyphs.getBounds2D();
		Shape placed = AffineTransform.getTranslateInstance(centerX - bounds.getCenterX(), baselineY).createTransformedShape(glyphs);
		Rectangle2D box = placed.getBounds2D();
		BasicStroke stroke = new BasicStroke(style.outlineWidth(), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
		float shown = Math.max(0f, Math.min(1f, alpha));

		Graphics2D g2 = (Graphics2D) g.create();
		try {
			g2.setStroke(stroke);

			//	Quầng / bóng: mờ theo pulse
			g2.setComposite(AlphaComposite.SrcOver.derive(shown * pulse));
			Shape shadow = AffineTransform.getTranslateInstance(0, style.shadowOffset()).createTransformedShape(placed);
			g2.setColor(style.shadow());
			g2.draw(shadow);
			g2.fill(shadow);

			//	Viền: luôn rõ (chỉ theo alpha lúc xuất hiện)
			g2.setComposite(AlphaComposite.SrcOver.derive(shown));
			g2.setColor(style.outline());
			g2.draw(placed);

			//	Ruột: mờ theo pulse, lộ màu viền phía sau khi mờ nên chữ sáng lên rồi dịu xuống
			g2.setComposite(AlphaComposite.SrcOver.derive(shown * pulse));
			g2.setPaint(new GradientPaint(0, (float) box.getMinY(), style.top(), 0, (float) box.getMaxY(), style.bottom()));
			g2.fill(placed);
		} finally {
			g2.dispose();
		}
	}
}
