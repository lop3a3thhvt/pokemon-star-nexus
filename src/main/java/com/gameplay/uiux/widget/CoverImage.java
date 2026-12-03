package com.gameplay.uiux.widget;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.Optional;

public final class CoverImage {

	/*------------------------------------------------------------------------------------------------------------------
	.	Fields																											*/

	private final Optional<BufferedImage> image;
	private final Color fallbackTop;
	private final Color fallbackBottom;

	/*------------------------------------------------------------------------------------------------------------------
	.	Constructor																										*/

	//	path trong assets (vd. "ui/title_bg.png"); fallback: dải màu khi thiếu ảnh
	public CoverImage(String path, Color fallbackTop, Color fallbackBottom) {
		this.image = ImageAssets.load(path);
		this.fallbackTop = fallbackTop;
		this.fallbackBottom = fallbackBottom;
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Rendering																										*/

	public void paint(Graphics2D g, int width, int height) {
		if (image.isEmpty()) {
			g.setPaint(new GradientPaint(0, 0, fallbackTop, 0, height, fallbackBottom));
			g.fillRect(0, 0, width, height);
			return;
		}

		BufferedImage img = image.get();
		double scale = Math.max((double) width / img.getWidth(), (double) height / img.getHeight());
		int w = (int) Math.ceil(img.getWidth() * scale);
		int h = (int) Math.ceil(img.getHeight() * scale);

		Graphics2D g2 = (Graphics2D) g.create();
		try {
			g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
			g2.drawImage(img, (width - w) / 2, (height - h) / 2, w, h, null);
		} finally {
			g2.dispose();
		}
	}
}
