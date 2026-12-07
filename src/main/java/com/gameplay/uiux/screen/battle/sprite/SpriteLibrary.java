package com.gameplay.uiux.screen.battle.sprite;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

//	Cache bộ sprite theo thư mục. Đọc ở classpath /assets/<thư mục>/ rồi tới resources/assets/<thư mục>/
public final class SpriteLibrary {

	/*------------------------------------------------------------------------------------------------------------------
	.	Fields																											*/

	private static final Map<String, Optional<SpriteSet>> CACHE = new HashMap<>();

	private SpriteLibrary() {
	}

	/*------------------------------------------------------------------------------------------------------------------
	.	Lookup																											*/

	//	folder tính từ assets/, vd. "pokemon/sprite/0065_f00"; null nếu không có bộ sprite
	public static synchronized SpriteSet get(String folder) {
		return CACHE.computeIfAbsent(folder, SpriteLibrary::load).orElse(null);
	}

	private static Optional<SpriteSet> load(String folder) {
		return Optional.ofNullable(SpriteSet.load(file -> open(folder, file)));
	}

	private static InputStream open(String folder, String file) {
		String path = "assets/" + folder + "/" + file;
		try {
			InputStream in = SpriteLibrary.class.getResourceAsStream("/" + path);
			if (in != null) {
				return in;
			}
			Path disk = Path.of("resources", path);
			return Files.exists(disk) ? Files.newInputStream(disk) : null;
		} catch (Exception e) {
			return null;
		}
	}
}
