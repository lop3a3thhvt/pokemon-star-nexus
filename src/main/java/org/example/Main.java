package org.example;

import com.gameplay.data.masterdata.data.config.LevelConfig;
import com.gameplay.data.masterdata.data.master.GameMasterDataBootstrap;
import com.gameplay.data.masterdata.data.master.registry.move.combat.PokemonMoveRegistry;
import com.gameplay.data.masterdata.data.master.registry.move.tactic.TrainerMoveRegistry;
import com.gameplay.data.masterdata.data.master.registry.unit.enemy.StarEnemyRegistry;
import com.gameplay.data.masterdata.data.master.registry.unit.starpartner.StandbyStarPartnerRegistry;
import com.gameplay.data.masterdata.template.move.combat.pokemon.PokemonMove;
import com.gameplay.data.masterdata.template.move.tactic.trainer.TrainerMove;
import com.gameplay.data.masterdata.template.unit.type.enemy.StarEnemy;
import com.gameplay.data.masterdata.template.unit.type.playable.standby.StandbyStarPartner;
import com.gameplay.data.play.PlayProfile;

public class Main {
	static void main() {
		GameMasterDataBootstrap.reload();

		PlayProfile playProfile = new PlayProfile("Ryuusei");

		playProfile.getOwnedStarPartnerCollection().uniteStandbyStarPartner(StandbyStarPartnerRegistry.getStarPartnerByCode("Ethan and Typhlosion"));

		playProfile.getTeamPresetStorage().createNewTeamPreset();

		playProfile.getTeamPresetStorage().getActiveTeamPreset().joinTeam(playProfile.getOwnedStarPartnerCollection().getStarPartner(StandbyStarPartnerRegistry.getStarPartnerByCode("Ethan and Typhlosion")));

		System.out.println(StandbyStarPartnerRegistry.getStarPartnerByCode("Ethan and Typhlosion").getPhase().getDefaultMode().getUnitBaseStat()
				.getBaseSpeed(200, 55));

		double i = (double) 5 / 3;
		System.out.println((double) ((int) (i * 100)) / 100);

		for (StandbyStarPartner standbyStarPartner : StandbyStarPartnerRegistry.getAllStandbyStarPartners()) {
			System.out.println(standbyStarPartner.getStarUnitId());
		}

		for (StarEnemy starEnemy : StarEnemyRegistry.getAllStarEnemies()) {
			System.out.println(starEnemy.getStarUnitId() + " " + starEnemy.getStarUnitCode());
		}

		StarEnemy starEnemy = StarEnemyRegistry.getStarEnemyByCode("LATIAS_LEGENDARY_CHALLENGE_RED_WINGS_OF_EON");
		System.out.println(starEnemy.getPhase().getDefaultMode().getUnitBaseStat().getBaseHP(100, 0));

		for (TrainerMove trainerMove : TrainerMoveRegistry.getAllTrainerMoves()) {
			System.out.println(trainerMove.getMoveId() + " " + trainerMove.getMoveCode());
		}
	}
}
