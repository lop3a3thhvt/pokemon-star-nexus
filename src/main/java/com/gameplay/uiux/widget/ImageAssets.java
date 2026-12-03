package com.gameplay.uiux.widget;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public final class ImageAssets {

	private static final String FOLDER = "assets";
	private static final Map<String, Optional<BufferedImage>> CACHE = new HashMap<>();

	private ImageAssets() {
	}

	//	vd. load("ui/logo.png")
	public static Optional<BufferedImage> load(String path) {
		return CACHE.computeIfAbsent(path, ImageAssets::find);
	}

	private static Optional<BufferedImage> find(String path) {
		String resource = "/" + FOLDER + "/" + path;
		File file = new File(FOLDER, path);

		try (InputStream in = ImageAssets.class.getResourceAsStream(resource)) {
			if (in != null) {
				return Optional.ofNullable(ImageIO.read(in));
			}
			if (file.isFile()) {
				return Optional.ofNullable(ImageIO.read(file));
			}
		} catch (Exception e) {
			System.err.println("[ImageAssets] Lỗi đọc ảnh " + path + ": " + e.getMessage());
			return Optional.empty();
		}

		System.err.println("[ImageAssets] Không thấy " + path + ". Đã tìm:\n  classpath:" + resource
				+ "\n  " + file.getAbsolutePath());
		return Optional.empty();
	}
}
