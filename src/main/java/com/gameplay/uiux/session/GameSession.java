package com.gameplay.uiux.session;

import com.gameplay.data.play.PlayProfile;
import com.gameplay.data.play.save.data.SaveData;
import com.gameplay.data.play.save.data.repository.SaveRepository;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;

public final class GameSession {

	private final SaveRepository saveRepository;
	private PlayProfile playProfile;

	public GameSession(SaveRepository saveRepository) {
		this.saveRepository = saveRepository;
	}

	public PlayProfile getPlayProfile() {
		return playProfile;
	}

	public List<SaveData> saveDataList() {
		try {
			return saveRepository.saveDataList();
		} catch (UncheckedIOException e) {
			e.printStackTrace();
			return List.of();
		}
	}

	public void continueJourneyWith(SaveData saveData) {
		this.playProfile = saveRepository.load(saveData);
	}

	public void startNewJourney(String profileName) {
		this.playProfile = new PlayProfile(profileName);
		save();
	}

	public void save() {
		if (playProfile == null) {
			return;
		}
		try {
			saveRepository.save(playProfile);
		} catch (UncheckedIOException e) {
			e.printStackTrace();
		}
	}

	public void delete(SaveData slot) {
		try {
			saveRepository.delete(slot);
		} catch (UncheckedIOException e) {
			e.printStackTrace();
		}
	}
}
