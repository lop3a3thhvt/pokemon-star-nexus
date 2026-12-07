package com.gameplay.data.masterdata.data.master.loader.stage;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.gameplay.data.masterdata.data.master.dto.stage.StageDTO;
import com.gameplay.data.masterdata.data.master.dto.unit.type.StarEnemyDTO;
import com.gameplay.data.masterdata.data.master.loader.unit.enemy.StarEnemyLoader;
import com.gameplay.data.masterdata.data.master.registry.stage.StageRegistry;
import com.gameplay.data.masterdata.data.master.registry.unit.enemy.StarEnemyRegistry;
import com.gameplay.data.masterdata.template.stage.Stage;
import com.gameplay.data.masterdata.template.unit.type.enemy.StarEnemy;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.Map;

public final class StageLoader {
	private static final ObjectMapper MAPPER = new ObjectMapper();
	private static final String PATH = "data/stage/";
	private static final String DEX = PATH + "stage-gallery.json";

	private static void loadStage(String stagePath) {
		try (InputStream inputStream = StageLoader.class.getClassLoader().getResourceAsStream(stagePath)) {
			if (inputStream == null) {
				return;
			}

			StageDTO stageDTO = MAPPER.readValue(inputStream, StageDTO.class);
			Stage stage = stageDTO.create();
			StageRegistry.register(stage);
		} catch (IOException e) {
			throw new UncheckedIOException("Error : " + stagePath, e);
		}
	}

	private static Map<String, List<String>> loadGallery() {
		try (InputStream inputStream = StageLoader.class.getClassLoader().getResourceAsStream(DEX)) {
			if (inputStream == null) {
				return Map.of();
			}

			Map<String, List<String>> gallery = MAPPER.readValue(inputStream, new TypeReference<Map<String, List<String>>>() {});
			return gallery;
		} catch (IOException e) {
			throw new UncheckedIOException("Error Stage Gallery : " + DEX, e);
		}
	}

	public static void loadAll() {
		Map<String, List<String>> gallery = loadGallery();
		for (String key : gallery.keySet()) {
			String path = PATH + key + "/";
			for (String stage : gallery.get(key)) {
				loadStage(path + stage + ".json");
			}
		}
	}
}
