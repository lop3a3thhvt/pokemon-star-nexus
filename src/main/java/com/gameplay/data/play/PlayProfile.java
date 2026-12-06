package com.gameplay.data.play;

import com.gameplay.data.masterdata.data.master.registry.unit.starpartner.StandbyStarPartnerRegistry;
import com.gameplay.data.masterdata.template.unit.type.playable.standby.StandbyStarPartner;
import com.gameplay.data.play.collection.ownedstarpartner.OwnedStarPartnerCollection;
import com.gameplay.data.play.collection.teampreset.TeamPresetStorage;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

public class PlayProfile {

	private final UUID trainerId;
	private String profileName;
	private final Instant createTime;

	private final OwnedStarPartnerCollection ownedStarPartnerCollection;
	private final TeamPresetStorage teamPresetStorage;

	public PlayProfile(UUID trainerId, String profileName, Instant createTime) {
		this.trainerId = trainerId;
		this.profileName = profileName;
		this.createTime = createTime;
		StandbyStarPartner standbyStarPartner = StandbyStarPartnerRegistry.getStarPartnerByCode("Ryuusei and Pikachu");
		this.ownedStarPartnerCollection = new OwnedStarPartnerCollection();
		this.ownedStarPartnerCollection.uniteStandbyStarPartner(standbyStarPartner);
		this.teamPresetStorage = new TeamPresetStorage();
		this.teamPresetStorage.getActiveTeamPreset().joinTeam(this.ownedStarPartnerCollection.getStarPartner(standbyStarPartner));
	}

	public PlayProfile(String profileName) {
		this(UUID.randomUUID(), profileName, Instant.now());
	}

	public UUID getTrainerId() {
		return trainerId;
	}

	public Instant getCreateTime() {
		return createTime;
	}

	public String getCreateDate() {
		DateTimeFormatter dateTimeFormatter = DateTimeFormatter.ofPattern("dd-MM-yyyy").withZone(ZoneId.systemDefault());
		return dateTimeFormatter.format(createTime);
	}

	public String getCreateDateAndTime() {
		DateTimeFormatter dateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm dd-MM-yyyy").withZone(ZoneId.systemDefault());
		return dateTimeFormatter.format(createTime);
	}

	public String getProfileName() {
		return profileName;
	}

	public boolean changeProfileName(String newProfileName) {
		if (profileName.equals(newProfileName)) {
			return false;
		}

		this.profileName = newProfileName;

		return true;
	}

	public OwnedStarPartnerCollection getOwnedStarPartnerCollection() {
		return ownedStarPartnerCollection;
	}

	public TeamPresetStorage getTeamPresetStorage() {
		return teamPresetStorage;
	}
}
