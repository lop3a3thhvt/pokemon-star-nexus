package com.gameplay.uiux.screen.battle.sprite;

import java.awt.image.BufferedImage;

//	Một anim: ảnh sheet (cột = khung, hàng = 8 hướng) và ảnh Offsets. Mỗi khung có một điểm đen trong Offsets là mốc neo (thân/chân)
//	để các anim khác kích thước vẫn đứng đúng một chỗ
public final class SpriteSheet {

	/*------------------------------------------------------------------------------------------------------------------
	.	Constants																										*/

	public static final int DIRECTIONS = 8;							//	Xuống, xuống-phải, phải, lên-phải, lên, lên-trái, trái, xuống-trái
	public static final int DOWN = 0;
	public static final int UP = 4;

	private static final int ANCHOR_RGB = 0xFF000000;					//	Điểm đen đặc trong ảnh Offsets

	/*------------------------------------------------------------------------------------------------------------------
	.	Frame																											*/

	public record Frame(BufferedImage image, int anchorX, int anchorY) {
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Fields																											*/

	private final SpriteAnimData.Anim anim;
	private final BufferedImage sheet;
	private final BufferedImage offsets;								//	null thì neo ở giữa khung
	private final Frame[][] cache;

	public SpriteSheet(SpriteAnimData.Anim anim, BufferedImage sheet, BufferedImage offsets) {
		this.anim = anim;
		this.sheet = sheet;
		this.offsets = offsets;
		this.cache = new Frame[DIRECTIONS][anim.frameCount()];
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Frame lookup																									*/

	public synchronized Frame frame(int direction, int index) {
		int dir = Math.floorMod(direction, DIRECTIONS);
		int i = Math.max(0, Math.min(index, anim.frameCount() - 1));

		Frame frame = cache[dir][i];
		if (frame == null) {
			frame = build(dir, i);
			cache[dir][i] = frame;
		}
		return frame;
	}

	private Frame build(int dir, int index) {
		int w = anim.frameWidth();
		int h = anim.frameHeight();
		int x = index * w;
		int y = dir * h;

		BufferedImage image = (x + w <= sheet.getWidth() && y + h <= sheet.getHeight())
				? sheet.getSubimage(x, y, w, h)
				: new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);			//	Sheet thiếu khung: khung trống

		int anchorX = w / 2;
		int anchorY = h / 2;
		if (offsets != null && x + w <= offsets.getWidth() && y + h <= offsets.getHeight()) {
			for (int py = 0; py < h; py++) {
				for (int px = 0; px < w; px++) {
					if (offsets.getRGB(x + px, y + py) == ANCHOR_RGB) {
						return new Frame(image, px, py);
					}
				}
			}
		}
		return new Frame(image, anchorX, anchorY);
	}
}
