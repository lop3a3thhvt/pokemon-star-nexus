package com.gameplay.uiux.screen.battle.sprite;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

//	Bộ sprite của một pokemon / form: AnimData.xml + các sheet <Anim>-Anim.png và <Anim>-Offsets.png, nạp lười từng anim
public final class SpriteSet {

	/*------------------------------------------------------------------------------------------------------------------
	.	Fields																											*/

	private final SpriteAnimData data;
	private final Function<String, InputStream> opener;					//	Tên file -> luồng đọc (null nếu không có)
	private final Map<String, SpriteSheet> sheets = new HashMap<>();

	private SpriteSet(SpriteAnimData data, Function<String, InputStream> opener) {
		this.data = data;
		this.opener = opener;
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Load																											*/

	//	null nếu không có AnimData.xml hoặc đọc lỗi
	public static SpriteSet load(Function<String, InputStream> opener) {
		try (InputStream in = opener.apply("AnimData.xml")) {
			return (in == null) ? null : new SpriteSet(SpriteAnimData.parse(in), opener);
		} catch (Exception e) {
			return null;
		}
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Lookup																											*/

	public SpriteAnimData.Anim anim(String name) {
		return data.get(name);
	}

	//	null nếu bộ sprite không có anim hoặc thiếu ảnh
	public synchronized SpriteSheet sheet(String name) {
		if (sheets.containsKey(name)) {
			return sheets.get(name);
		}

		SpriteSheet sheet = null;
		SpriteAnimData.Anim anim = data.get(name);
		if (anim != null && anim.frameCount() > 0) {
			BufferedImage image = read(anim.sheet() + "-Anim.png");
			if (image != null) {
				sheet = new SpriteSheet(anim, image, read(anim.sheet() + "-Offsets.png"));
			}
		}
		sheets.put(name, sheet);
		return sheet;
	}

	private BufferedImage read(String file) {
		try (InputStream in = opener.apply(file)) {
			return (in == null) ? null : ImageIO.read(in);
		} catch (Exception e) {
			return null;
		}
	}
}
