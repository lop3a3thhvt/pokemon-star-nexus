package com.gameplay.uiux;

import com.gameplay.battle.engine.entity.battlefield.BattleField;
import com.gameplay.battle.engine.entity.unit.BattleUnit;
import com.gameplay.data.masterdata.attribute.region.WorldRegion;
import com.gameplay.data.masterdata.attribute.trainer.TrainerClass;
import com.gameplay.data.masterdata.attribute.type.PokemonType;
import com.gameplay.data.masterdata.content.EnemyProfile;
import com.gameplay.data.masterdata.data.master.GameMasterDataBootstrap;
import com.gameplay.data.masterdata.data.master.registry.stage.StageRegistry;
import com.gameplay.data.masterdata.data.master.registry.unit.starpartner.StandbyStarPartnerRegistry;
import com.gameplay.data.masterdata.template.move.Move;
import com.gameplay.data.masterdata.template.move.combat.pokemon.PokemonMove;
import com.gameplay.data.masterdata.template.move.tactic.trainer.TrainerMove;
import com.gameplay.data.masterdata.template.stage.Stage;
import com.gameplay.data.masterdata.template.unit.type.enemy.StarEnemy;
import com.gameplay.data.masterdata.template.unit.type.playable.PlayableStarPartner;
import com.gameplay.data.masterdata.template.unit.type.playable.standby.StandbyStarPartner;
import com.gameplay.data.play.collection.ownedstarpartner.standby.OwnedStandbyStarPartner;
import com.gameplay.data.play.save.data.SaveData;
import com.gameplay.data.play.save.data.codec.full.FullPlayProfileCodec;
import com.gameplay.data.play.save.data.codec.full.detail.MoveQuery;
import com.gameplay.data.play.save.data.codec.full.detail.StarUnitQuery;
import com.gameplay.data.play.save.data.repository.SaveFileRepository;
import com.gameplay.uiux.audio.MusicPlayer;
import com.gameplay.uiux.core.GamePanel;
import com.gameplay.uiux.core.Screen;
import com.gameplay.uiux.core.ScreenManager;
import com.gameplay.uiux.screen.battle.BattleScreen;
import com.gameplay.uiux.screen.loading.LoadingScreen;
import com.gameplay.uiux.screen.menu.MainMenuScreen;
import com.gameplay.uiux.screen.save.NameSettingScreen;
import com.gameplay.uiux.screen.save.SaveStorageScreen;
import com.gameplay.uiux.screen.starpartner.StarPartnerCollectionScreen;
import com.gameplay.uiux.screen.starpartner.training.TrainingScreen;
import com.gameplay.uiux.screen.title.TitleScreen;
import com.gameplay.uiux.session.GameSession;
import com.i18n.I18n;
import com.language.Language;
import com.language.LocalizationManager;
import com.utils.StringUtils;

import javax.swing.*;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

public final class GameApp {

	/*------------------------------------------------------------------------------------------------------------------
	.	Constants																										*/

	public static final String TITLE = "Pokémon Star Nexus";
	public static final int WIDTH = 1200;
	public static final int HEIGHT = 700;

	/*------------------------------------------------------------------------------------------------------------------
	.	Constructor																										*/

	private GameApp() {
	}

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
		frame.pack();                                        //	Cửa sổ vừa khít nội dung
		frame.setLocationRelativeTo(null);                    //	Giữa màn hình
		frame.setVisible(true);
	}

	private static JPanel createContent() {
		ScreenManager screens = new ScreenManager();
		GamePanel panel = new GamePanel(screens, WIDTH, HEIGHT);
		MusicPlayer music = new MusicPlayer();

		LocalizationManager.setLanguage(Language.ENG);
		LocalizationManager.addListener(listener -> screens.requestRepaint());

		//	Save
		StarUnitQuery starUnits = id -> {
			for (StandbyStarPartner partner : StandbyStarPartnerRegistry.getAllStandbyStarPartners()) {
				if (String.valueOf(partner.getStarUnitId()).equals(id)) {
					return partner;
				}
			}
			return null;
		};
		MoveQuery moves = MoveQuery.of(List.of(), Move::getMoveId);
		GameSession gameSession = new GameSession(SaveFileRepository.atDefaultLocation(new FullPlayProfileCodec(starUnits, moves)));
		Runnable[] openSaveSelect = new Runnable[1];
		Runnable[] openCollection = new Runnable[1];

		//  menu cần tự nhắc tới mình (trận xong thì quay về menu): dùng mảng một phần tử
		MainMenuScreen[] menu = new MainMenuScreen[1];

		//	Loading Menu
		Function<Runnable, Runnable> loading = onDone -> () ->
				screens.fadeTo(new LoadingScreen(screens, "Loading...", music, p -> {
					p.report(0.1f, "");
					//  tải sprite thật ở đây
					p.report(0.6f, "");
					//  tải nhạc thật ở đây
					p.report(0.9f, "");
					p.report(1.0f, "");
				}, onDone));

		Function<Runnable, Runnable> beginLoading = onDone -> () ->
				screens.fadeTo(new LoadingScreen(screens, "Begin Loading", music, p -> {
					GameMasterDataBootstrap.reload();
					p.report(0.1f, "");
					//  tải sprite thật ở đây
					p.report(0.6f, "");
					//  tải nhạc thật ở đây
					p.report(0.9f, "");
					p.report(1.0f, "");
				}, onDone));

		//	Battle Menu

		Runnable startBattle = loading.apply(() ->
				screens.fadeTo(new BattleScreen(
						screens, music, createBattleField(gameSession),
						unit -> getUnitName(unit, gameSession),
						GameApp::getMoveName,
						() -> screens.fadeTo(menu[0])
				)));

		Runnable startGame = loading.apply(() ->
				screens.fadeTo(menu[0]));

		//	Save Menu
		Supplier<Screen> newProfile = () -> new NameSettingScreen("A Name Blessed By Stars", StringUtils.MAX_NAME_LENGTH,
				name -> {
					gameSession.startNewJourney(name);
					startGame.run();
				},
				gameSession.saveDataList().isEmpty() ? null : () -> openSaveSelect[0].run());

		openSaveSelect[0] = beginLoading.apply(() -> {
			List<SaveData> saveDataList = gameSession.saveDataList();
			if (saveDataList.isEmpty()) {
				screens.fadeTo(newProfile.get());
			} else {
				screens.fadeTo(new SaveStorageScreen(saveDataList,
						data -> {
							gameSession.continueJourneyWith(data);
							music.stop();
							startGame.run();
						},
						() -> screens.fadeTo(newProfile.get()),
						gameSession::delete));
			}
		});

		screens.show(new TitleScreen(screens, music, "Star Nexus", openSaveSelect[0]));

		menu[0] = new MainMenuScreen(
				new MainMenuScreen.Entry("Battle", startBattle),
				new MainMenuScreen.Entry("Star Partner Collection", () -> openCollection[0].run()),
				new MainMenuScreen.Entry("Team Preset", () -> System.out.println("Team Preset")),
				new MainMenuScreen.Entry("Settings", () -> System.out.println("Settings")),
				new MainMenuScreen.Entry("Return", openSaveSelect[0]),
				new MainMenuScreen.Entry("All Star Partners", () ->
				{
					for (StandbyStarPartner standbyStarPartner : StandbyStarPartnerRegistry.getAllStandbyStarPartners()) {
						gameSession.getPlayProfile().getOwnedStarPartnerCollection().uniteStandbyStarPartner(standbyStarPartner);
						gameSession.save();
					}
				}),
				new MainMenuScreen.Entry("Quit", () -> System.exit(0)));

		openCollection[0] = () -> screens.fadeTo(new StarPartnerCollectionScreen(
				new ArrayList<>(gameSession.getPlayProfile().getOwnedStarPartnerCollection().getAllOwnedStandbyStarPartner()),
				partner -> screens.fadeTo(new TrainingScreen(partner, gameSession::save, openCollection[0],
						() -> gameSession.getPlayProfile().getProfileName())),
				() -> screens.fadeTo(menu[0]),
				List.of(
					StarPartnerCollectionScreen.FilterGroup.single("Type", PokemonType.class,
							p -> p.getStarUnit().getStarJewel().getStarType()),
					StarPartnerCollectionScreen.FilterGroup.single("Region", WorldRegion.class,
							p -> p.getStarUnit().getPartnerTrainer().getAffiliatedRegion()),
					StarPartnerCollectionScreen.FilterGroup.multi("Trainer Class", TrainerClass.class,
							p -> p.getStarUnit().getPartnerTrainer().getTrainerClassList())
				)));

		return panel;
	}

	//  Tạo trận mới: bạn nối với dữ liệu thật (đội hình đã chọn, đối thủ) ở đây
	private static BattleField createBattleField(GameSession gameSession) {
		List<OwnedStandbyStarPartner> owned = new ArrayList<>(
				gameSession.getPlayProfile().getOwnedStarPartnerCollection().getAllOwnedStandbyStarPartner());

		Stage stage = StageRegistry.getStageByCode("LEGENDARY_CHALLENEGE_RED_WINGS_TO_HIGH_SKY_LATIAS");
		List<EnemyProfile> enemyProfiles = stage.getStageRoundList().getFirst().getEnemyProfileList();

		BattleField field = new BattleField();
		for (int i = 0; i < Math.min(3, owned.size()); i++) {
			field.enterBattleField(new BattleUnit(i + 1, owned.get(i)));
		}
		for (int i = 0; i < enemyProfiles.size(); i++) {
			field.enterBattleField(new BattleUnit(i + 1, enemyProfiles.get(i)));
		}

		return field;
	}

	private static String getUnitName(BattleUnit unit, GameSession gameSession) {
		String id = String.valueOf(unit.getUnitProfile().getStarUnit().getStarUnitId());
		id = StringUtils.lowerSnakeCase(id);

		return unit.getUnitProfile().getStarUnit() instanceof StarEnemy ?
				I18n.get("star_enemy." + id) : I18n.get("star_partner." + id, gameSession.getPlayProfile().getProfileName());
	}

	private static String getMoveName(Move move) {
		return switch (move) {
			case PokemonMove pokemonMove -> I18n.get("move.pokemon." + pokemonMove.getMoveId().substring(3));
			case TrainerMove trainerMove -> I18n.get("move.trainer." + trainerMove.getMoveId().substring(3));
			default -> "Here";
		};
	}
}
