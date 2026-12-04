package com.gameplay.uiux.widget;

import javax.swing.*;
import java.awt.*;
import java.awt.image.ImageObserver;
import java.net.MalformedURLException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

public class AnimatedGif {

	/*------------------------------------------------------------------------------------------------------------------
	.  Constants                                                                            							*/

	//  Trả true = "tiếp tục báo khung mới": thiếu cái này thì GIF đứng ở khung đầu
	private static final ImageObserver KEEP_ANIMATING = (img, flags, x, y, w, h) -> true;

	/*------------------------------------------------------------------------------------------------------------------
	.  Fields                                                                               							*/

	private final Image image;
	private final int width;
	private final int height;

	/*------------------------------------------------------------------------------------------------------------------
	.  Constructor                                                                          							*/

	private AnimatedGif(URL url) {
		ImageIcon icon = new ImageIcon(url);                //  Tải xong mới trả về, nên biết ngay kích thước
		this.image = icon.getImage();
		this.width = icon.getIconWidth();
		this.height = icon.getIconHeight();
	}

	/*------------------------------------------------------------------------------------------------------------------
	.  Load                                                                                 							*/

	//  path tính từ thư mục assets (vd. "ui/loading.gif"): tìm trong classpath trước, rồi tới thư mục resources/assets
	public static Optional<AnimatedGif> load(String path) {
		URL url = AnimatedGif.class.getResource("/assets/" + path);
		if (url == null) {
			Path file = Path.of("resources", "assets", path);
			if (Files.exists(file)) {
				try {
					url = file.toUri().toURL();
				} catch (MalformedURLException e) {
					return Optional.empty();
				}
			}
		}
		return (url == null) ? Optional.empty() : Optional.of(new AnimatedGif(url));
	}

	/*------------------------------------------------------------------------------------------------------------------
	.  Accessors                                                                            */

	public int getWidth() {
		return width;
	}

	public int getHeight() {
		return height;
	}

	//  Chiều cao khi vẽ ở chiều rộng cho trước (giữ tỉ lệ)
	public int heightForWidth(int drawWidth) {
		return (width <= 0) ? drawWidth : Math.round(drawWidth * (height / (float) width));
	}

	/*------------------------------------------------------------------------------------------------------------------
	.  Rendering                                                                            */

	public void draw(Graphics2D g, int x, int y, int drawWidth, int drawHeight) {
		g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
		g.drawImage(image, x, y, drawWidth, drawHeight, KEEP_ANIMATING);
	}
}
