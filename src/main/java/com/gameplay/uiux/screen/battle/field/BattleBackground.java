package com.gameplay.uiux.screen.battle.field;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

public interface BattleBackground {

	void paint(Graphics2D g, int width, int height);

	/*------------------------------------------------------------------------------------------------------------------
	.	Factory																											*/

	//	Theme có ảnh assets/battle/background/<theme>.png thì dùng ảnh; thiếu ảnh hoặc theme null thì nền màu mặc định
	static BattleBackground of(String theme) {
		BufferedImage image = (theme == null || theme.isBlank()) ? null : Image.load(theme.trim());
		return (image == null) ? new Image(Image.load("grassfield")) : new Image(image);
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Gradient																										*/

	final class Gradient implements BattleBackground {

		@Override
		public void paint(Graphics2D g, int width, int height) {
			g.setPaint(new GradientPaint(0, 0, new Color(10, 14, 34), 0, height, new Color(34, 26, 70)));
			g.fillRect(0, 0, width, height);
		}
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Image																											*/

	final class Image implements BattleBackground {

		private final BufferedImage image;

		private Image(BufferedImage image) {
			this.image = image;
		}

		@Override
		public void paint(Graphics2D g, int width, int height) {
			g.drawImage(image, 0, 0, width, height, null);
			g.setColor(new Color(0, 0, 0, 70));						//	Phủ tối nhẹ để panel và chữ vẫn dễ đọc
			g.fillRect(0, 0, width, height);
		}

		//	classpath /assets/... trước, rồi thư mục resources/assets (giống UnitIconCache); không có thì null
		private static BufferedImage load(String theme) {
			String path = "battle/field/" + theme + ".png";
			try (InputStream in = BattleBackground.class.getResourceAsStream("/assets/" + path)) {
				if (in != null) {
					return ImageIO.read(in);
				}
				Path file = Path.of("resources", "assets", path);
				return Files.exists(file) ? ImageIO.read(file.toFile()) : null;
			} catch (IOException e) {
				return null;
			}
		}
	}
}