package com.gameplay.uiux.widget.collection.unit;

import com.utils.StringUtils;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

public final class UnitIconCache {

	/*------------------------------------------------------------------------------------------------------------------
	.	Constants																										*/

	private static final String FOLDER = "unit/icon/";

	/*------------------------------------------------------------------------------------------------------------------
	.	Fields																											*/

	private static final Map<String, BufferedImage> CACHE = new HashMap<>();

	/*------------------------------------------------------------------------------------------------------------------
	.	Constructor																										*/

	private UnitIconCache() {}

	/*------------------------------------------------------------------------------------------------------------------
	.	Draw																											*/

	//	Vẽ icon của unit vào ô (x, y, size x size); không có file thì vẽ ô xám kèm id
	public static void draw(Graphics2D g, String starUnitId, int x, int y, int size) {
		BufferedImage icon = CACHE.computeIfAbsent(starUnitId, UnitIconCache::load);
		if (icon != null && icon != MISSING) {
			Object old = g.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
			g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
			g.drawImage(icon, x, y, size, size, null);
			if (old != null) {
				g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, old);
			}
			return;
		}

		g.setColor(new Color(255, 255, 255, 40));
		g.fillRoundRect(x, y, size, size, 16, 16);
		g.setColor(new Color(255, 255, 255, 150));
		g.setFont(g.getFont().deriveFont(Font.BOLD, Math.max(12f, size / 5f)));
		FontMetrics fm = g.getFontMetrics();
		g.drawString(starUnitId, x + (size - fm.stringWidth(starUnitId)) / 2, y + (size + fm.getAscent()) / 2 - 4);
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Loading																											*/

	private static final BufferedImage MISSING = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);

	private static BufferedImage load(String starUnitId) {
		String path = FOLDER + "icon" + StringUtils.lowerSnakeCase(starUnitId) + ".png";
		try (InputStream in = UnitIconCache.class.getResourceAsStream("/assets/" + path)) {
			if (in != null) {
				return ImageIO.read(in);
			}
			Path file = Path.of("resources", "assets", path);
			return Files.exists(file) ? ImageIO.read(file.toFile()) : MISSING;
		} catch (IOException e) {
			return MISSING;
		}
	}
}