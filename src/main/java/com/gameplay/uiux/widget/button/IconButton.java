package com.gameplay.uiux.widget.button;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

public class IconButton {

	/*------------------------------------------------------------------------------------------------------------------
	.	Fields																											*/

	private final Runnable action;
	private final BufferedImage icon;							//	null nếu không thấy file: nút vẫn bấm được, chỉ không có hình
	private final Rectangle bounds = new Rectangle();

	/*------------------------------------------------------------------------------------------------------------------
	.	Constructor																										*/

	//	assetPath tính từ thư mục assets (vd. "ui/delete.png")
	public IconButton(String assetPath, Runnable action) {
		this.action = action;
		this.icon = tintWhite(load(assetPath));
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Layout and input																								*/

	public IconButton setBounds(int x, int y, int width, int height) {
		bounds.setBounds(x, y, width, height);
		return this;
	}

	public boolean click(int x, int y) {
		if (!bounds.contains(x, y)) {
			return false;
		}
		action.run();
		return true;
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Paint																											*/

	public void paint(Graphics2D g) {
		Graphics2D g2 = (Graphics2D) g.create();
		g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

		Shape shape = new RoundRectangle2D.Float(bounds.x, bounds.y, bounds.width, bounds.height, 18, 18);
		g2.setColor(new Color(90, 30, 40, 170));
		g2.fill(shape);
		g2.setColor(new Color(255, 255, 255, 160));
		g2.setStroke(new BasicStroke(2f));
		g2.draw(shape);

		if (icon != null) {
			int size = Math.min(bounds.width, bounds.height) * 5 / 11;		//	Icon chiếm khoảng 45% nút
			int w = Math.round(size * (icon.getWidth() / (float) icon.getHeight()));
			g2.drawImage(icon, bounds.x + (bounds.width - w) / 2, bounds.y + (bounds.height - size) / 2, w, size, null);
		}
		g2.dispose();
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Image loading																									*/

	private static BufferedImage load(String assetPath) {
		try (InputStream in = IconButton.class.getResourceAsStream("/assets/" + assetPath)) {
			if (in != null) {
				return ImageIO.read(in);
			}
			Path file = Path.of("resources", "assets", assetPath);
			return Files.exists(file) ? ImageIO.read(file.toFile()) : null;
		} catch (IOException e) {
			return null;
		}
	}

	//	Giữ độ trong suốt của ảnh gốc, đổi mọi điểm có hình sang màu trắng
	private static BufferedImage tintWhite(BufferedImage source) {
		if (source == null) {
			return null;
		}
		BufferedImage out = new BufferedImage(source.getWidth(), source.getHeight(), BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = out.createGraphics();
		g.drawImage(source, 0, 0, null);
		g.setComposite(AlphaComposite.SrcIn);
		g.setColor(Color.WHITE);
		g.fillRect(0, 0, out.getWidth(), out.getHeight());
		g.dispose();
		return out;
	}
}