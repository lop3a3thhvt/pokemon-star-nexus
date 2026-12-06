package com.gameplay.data.play.save.data.codec.full;

import com.gameplay.data.masterdata.template.move.Move;
import com.gameplay.data.masterdata.template.unit.type.playable.PlayableStarPartner;
import com.gameplay.data.masterdata.template.unit.type.playable.standby.StandbyStarPartner;
import com.gameplay.data.play.PlayProfile;
import com.gameplay.data.play.collection.ownedstarpartner.OwnedStarPartner;
import com.gameplay.data.play.collection.ownedstarpartner.OwnedStarPartnerCollection;
import com.gameplay.data.play.collection.ownedstarpartner.standby.OwnedStandbyStarPartner;
import com.gameplay.data.play.collection.teampreset.TeamPreset;
import com.gameplay.data.play.collection.teampreset.TeamPresetStorage;
import com.gameplay.data.play.save.data.codec.PlayProfileCodec;
import com.gameplay.data.play.save.data.codec.full.detail.MoveQuery;
import com.gameplay.data.play.save.data.codec.full.detail.StarUnitQuery;
import com.gameplay.data.play.save.data.codec.full.detail.StatModifierCodec;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.UUID;

public class FullPlayProfileCodec implements PlayProfileCodec {

	/*------------------------------------------------------------------------------------------------------------------
	.  Constants																										*/

	private static final String VERSION = "2";

	/*------------------------------------------------------------------------------------------------------------------
	.  Fields																											*/

	private final StarUnitQuery starUnitQuery;
	private final MoveQuery moveQuery;
	private final StatModifierCodec statModifierCodec;

	/*------------------------------------------------------------------------------------------------------------------
	.  Constructor																										*/

	public FullPlayProfileCodec(StarUnitQuery starUnitQuery, MoveQuery moveQuery, StatModifierCodec statModifierCodec) {
		this.starUnitQuery = starUnitQuery;
		this.moveQuery = moveQuery;
		this.statModifierCodec = (statModifierCodec == null) ? StatModifierCodec.NONE : statModifierCodec;
	}

	public FullPlayProfileCodec(StarUnitQuery starUnitQuery, MoveQuery moveQuery) {
		this(starUnitQuery, moveQuery, StatModifierCodec.NONE);
	}

	/*------------------------------------------------------------------------------------------------------------------
	.  Write																											*/

	@Override
	public void write(PlayProfile profile, OutputStream out) throws IOException {
		Properties props = new Properties();
		props.setProperty("version", VERSION);
		props.setProperty("trainer_id", profile.getTrainerId().toString());
		props.setProperty("profile_name", profile.getProfileName());
		props.setProperty("create_time", profile.getCreateTime().toString());

		List<OwnedStandbyStarPartner> partners = new ArrayList<>(profile.getOwnedStarPartnerCollection().getAllOwnedStandbyStarPartner());

		writePartners(props, partners);
		writeTeams(props, profile.getTeamPresetStorage(), partners);

		props.store(new OutputStreamWriter(out, StandardCharsets.UTF_8), null);
	}

	private void writePartners(Properties props, List<OwnedStandbyStarPartner> partners) {
		props.setProperty("partner.count", String.valueOf(partners.size()));
		for (int i = 0; i < partners.size(); i++) {
			OwnedStandbyStarPartner partner = partners.get(i);
			String key = "partner." + i;
			props.setProperty(key + ".id", String.valueOf(partner.getStarUnit().getStarUnitId()));
			props.setProperty(key + ".rank", String.valueOf(partner.getNexusEvolutionRank()));
			props.setProperty(key + ".level", String.valueOf(partner.getLevel()));
			props.setProperty(key + ".exp", String.valueOf(partner.getCurrentEXP()));
			props.setProperty(key + ".unite_time", partner.getUniteTime().toString());
			statModifierCodec.write(partner.getStatModifier(), props, key + ".stat.");

			List<String> moveIds = new ArrayList<>();
			for (Move move : partner.getMoveset()) {
				String moveId = moveQuery.idOf(move);
				if (moveId != null) {
					moveIds.add(moveId);
				}
			}
			props.setProperty(key + ".move.count", String.valueOf(moveIds.size()));
			for (int m = 0; m < moveIds.size(); m++) {
				props.setProperty(key + ".move." + m, moveIds.get(m));
			}
		}
	}

	private void writeTeams(Properties props, TeamPresetStorage storage, List<OwnedStandbyStarPartner> partners) {
		List<TeamPreset> teams = storage.getTeamPresetList();
		props.setProperty("team.count", String.valueOf(teams.size()));
		props.setProperty("team.active", String.valueOf(teams.indexOf(storage.getActiveTeamPreset()) + 1));

		for (int t = 0; t < teams.size(); t++) {
			TeamPreset team = teams.get(t);
			String key = "team." + t;
			props.setProperty(key + ".name", team.getTeamName());

			List<Integer> members = new ArrayList<>();
			for (OwnedStarPartner<?> member : team.getStarPartners()) {
				int index = partners.indexOf(member);
				if (index >= 0) {
					members.add(index);
				}
			}
			props.setProperty(key + ".size", String.valueOf(members.size()));
			for (int s = 0; s < members.size(); s++) {
				props.setProperty(key + "." + s, String.valueOf(members.get(s)));
			}
		}
	}

	/*------------------------------------------------------------------------------------------------------------------
	.  Read																											*/

	@Override
	public PlayProfile read(InputStream in) throws IOException {
		Properties props = new Properties();
		props.load(new InputStreamReader(in, StandardCharsets.UTF_8));

		try {
			PlayProfile profile = new PlayProfile(UUID.fromString(props.getProperty("trainer_id")),
					props.getProperty("profile_name"), Instant.parse(props.getProperty("create_time")));

			List<OwnedStarPartner<?>> partners = readPartners(props, profile.getOwnedStarPartnerCollection());
			readTeams(props, profile.getTeamPresetStorage(), partners);

			return profile;
		} catch (RuntimeException e) {
			throw new IOException("Broken Save File.", e);
		}
	}

	private List<OwnedStarPartner<?>> readPartners(Properties props, OwnedStarPartnerCollection collection) {
		int count = readInt(props, "partner.count", 0);
		List<OwnedStarPartner<?>> restored = new ArrayList<>();

		for (int i = 0; i < count; i++) {
			String key = "partner." + i;
			PlayableStarPartner starUnit = starUnitQuery.find(props.getProperty(key + ".id"));
			if (!(starUnit instanceof StandbyStarPartner standby)) {
				restored.add(null);
				continue;
			}

			collection.uniteStandbyStarPartner(standby);
			OwnedStandbyStarPartner partner = collection.getStandbyStarPartner(standby);
			partner.restoreProgress(readInt(props, key + ".rank", 0), readInt(props, key + ".level", 1),
					readLong(props, key + ".exp", 0L));
			readUniteTime(props, key + ".unite_time", partner);
			statModifierCodec.read(partner.getStatModifier(), props, key + ".stat.");

			int moveCount = readInt(props, key + ".move.count", 0);
			for (int m = 0; m < moveCount; m++) {
				Move move = moveQuery.find(props.getProperty(key + ".move." + m));
				if (move != null) {
					partner.addMove(move);
				}
			}
			restored.add(partner);
		}
		return restored;
	}

	private void readTeams(Properties props, TeamPresetStorage storage, List<OwnedStarPartner<?>> partners) {
		int teamCount = readInt(props, "team.count", 0);
		if (teamCount <= 0) {
			return;
		}

		for (int t = 1; t < teamCount; t++) {
			storage.createNewTeamPreset();
		}

		for (int t = 0; t < teamCount; t++) {
			TeamPreset team = storage.getTeamPreset(t + 1);
			if (team == null) {
				break;
			}

			String key = "team." + t;
			String name = props.getProperty(key + ".name");
			if (name != null) {
				team.changeName(name);
			}

			int size = readInt(props, key + ".size", 0);
			for (int s = 0; s < size; s++) {
				int index = readInt(props, key + "." + s, -1);
				if (index >= 0 && index < partners.size() && partners.get(index) != null) {
					team.joinTeam(partners.get(index));
				}
			}
		}
		storage.setActiveTeamPreset(readInt(props, "team.active", 1));
	}

	private static void readUniteTime(Properties props, String key, OwnedStandbyStarPartner partner) {
		try {
			partner.restoreUniteTime(Instant.parse(props.getProperty(key)));
		} catch (RuntimeException e) {
		}
	}

	private static int readInt(Properties props, String key, int fallback) {
		try {
			return Integer.parseInt(props.getProperty(key));
		} catch (NumberFormatException e) {
			return fallback;
		}
	}

	private static long readLong(Properties props, String key, long fallback) {
		try {
			return Long.parseLong(props.getProperty(key));
		} catch (NumberFormatException e) {
			return fallback;
		}
	}
}
