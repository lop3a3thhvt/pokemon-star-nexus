package com.gameplay.data.play.save.data.repository;

import com.gameplay.data.play.PlayProfile;
import com.gameplay.data.play.save.data.SaveData;

import java.util.List;

public interface SaveRepository {
	List<SaveData> saveDataList();

	PlayProfile load(SaveData saveData);

	SaveData save(PlayProfile playProfile);

	void delete(SaveData saveData);
}
