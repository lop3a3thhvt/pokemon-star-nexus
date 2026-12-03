package com.gameplay.uiux;

import com.gameplay.uiux.audio.MusicPlayer;
import com.gameplay.uiux.core.GamePanel;
import com.gameplay.uiux.core.ScreenManager;
import com.gameplay.uiux.screen.title.TitleScreen;

import javax.swing.*;
import java.awt.*;

public final class GameApp {

	/*------------------------------------------------------------------------------------------------------------------
	.	Constants																										*/

	public static final String TITLE = "Pokémon Star Nexus";
	public static final int WIDTH = 1100;
	public static final int HEIGHT = 700;

	/*------------------------------------------------------------------------------------------------------------------
	.	Constructor																										*/

	private GameApp() {}

	/*------------------------------------------------------------------------------------------------------------------
	.	Entry Point																										*/

	public static void main(String[] args) {
		SwingUtilities.invokeLater(GameApp::start);
	}

	//	Chạy trên luồng giao diện (EDT)
	private static void start() {
		JFrame frame = new JFrame(TITLE);
		frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
		frame.setResizable(false);

		frame.setContentPane(createContent());
		frame.pack();										//	Cửa sổ vừa khít nội dung
		frame.setLocationRelativeTo(null);					//	Giữa màn hình
		frame.setVisible(true);
	}

	//	Tạm thời: tấm nền trống. Bước sau thay bằng GamePanel (vẽ màn hình hiện tại của ScreenManager)
	private static JPanel createContent() {
		ScreenManager screens = new ScreenManager();
		GamePanel panel = new GamePanel(screens, WIDTH, HEIGHT);

		MusicPlayer music = new MusicPlayer();

		//	Tạm: bấm bắt đầu thì sang một màn chữ; bước sau thay bằng MainMenuScreen
		Runnable openMenu = () -> screens.show((g, width, height) -> {
			g.setColor(Color.WHITE);
			g.setFont(new Font("SansSerif", Font.BOLD, 28));
			g.drawString("Menu chính (sắp làm)", width / 2 - 140, height / 2);
		});

		screens.show(new TitleScreen(screens, music, "Star Nexus", openMenu));
		return panel;
	}
}
