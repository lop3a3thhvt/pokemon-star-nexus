package com.gameplay.uiux;

import com.gameplay.battle.engine.entity.battlefield.BattleField;
import com.gameplay.battle.engine.entity.unit.BattleUnit;
import com.gameplay.uiux.audio.MusicPlayer;
import com.gameplay.uiux.core.GamePanel;
import com.gameplay.uiux.core.ScreenManager;
import com.gameplay.uiux.screen.battle.BattleScreen;
import com.gameplay.uiux.screen.loading.LoadingScreen;
import com.gameplay.uiux.screen.menu.MainMenuScreen;
import com.gameplay.uiux.screen.title.TitleScreen;

import javax.swing.*;
import java.util.Objects;
import java.util.function.Function;

public final class GameApp {

	/*------------------------------------------------------------------------------------------------------------------
	.	Constants																										*/

	public static final String TITLE = "Pokémon Star Nexus";
	public static final int WIDTH = 1200;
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

	private static JPanel createContent() {
		ScreenManager screens = new ScreenManager();
		GamePanel panel = new GamePanel(screens, WIDTH, HEIGHT);
		MusicPlayer music = new MusicPlayer();

		//  menu cần tự nhắc tới mình (trận xong thì quay về menu): dùng mảng một phần tử
		MainMenuScreen[] menu = new MainMenuScreen[1];

		//	Loading Menu
		Function<Runnable, Runnable> loading = onDone -> () ->
		screens.fadeTo(new LoadingScreen(screens, "Loading...", p -> {
			p.report(0.1f, "");
			//  tải sprite thật ở đây
			p.report(0.6f, "");
			//  tải nhạc thật ở đây
			p.report(0.9f, "");
			p.report(1.0f, "");
		}, onDone));

		Runnable startBattle = loading.apply(() ->
				screens.fadeTo(new BattleScreen(
						screens, music, createBattleField(),
						BattleUnit::getBattleId, Object::toString,
						() -> screens.fadeTo(menu[0])
				)));

		Runnable startGame = loading.apply(() ->
				screens.fadeTo(menu[0]));

		menu[0] = new MainMenuScreen(
				new MainMenuScreen.Entry("Battle", startBattle),
				new MainMenuScreen.Entry("Star Partner Collection", () -> System.out.println("Star Partner Collection")),
				new MainMenuScreen.Entry("Team Preset", () -> System.out.println("Team Preset")),
				new MainMenuScreen.Entry("Settings", () -> System.out.println("Settings")),
				new MainMenuScreen.Entry("Quit", () -> System.exit(0)));

		screens.show(new TitleScreen(screens, music, "Star Nexus", startGame));

		return panel;
	}

	//  Tạo trận mới: bạn nối với dữ liệu thật (đội hình đã chọn, đối thủ) ở đây
	private static BattleField createBattleField() {
		BattleField field = new BattleField();
		//  field.enterBattleField(new BattleUnit(slot, ally, new UnitProfile(starUnit, level), moves));  ...
		return field;
	}
}
