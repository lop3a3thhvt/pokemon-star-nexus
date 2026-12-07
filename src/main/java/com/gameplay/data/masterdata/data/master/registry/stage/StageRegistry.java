package com.gameplay.data.masterdata.data.master.registry.stage;

import com.gameplay.data.masterdata.data.master.registry.Registry;
import com.gameplay.data.masterdata.template.stage.Stage;
import com.gameplay.data.masterdata.template.unit.type.enemy.StarEnemy;
import com.utils.StringUtils;

import java.util.Collection;

public final class StageRegistry {

	/*------------------------------------------------------------------------------------------------------------------
	1.	Data Registry																									*/

	private static final Registry<String, Stage> STAGE_REGISTRY = new Registry<>(
			"StageRegistry", "Stage",
			Stage::getStageId, Stage::getStageId
	);

	/*------------------------------------------------------------------------------------------------------------------
	2.	Constructor																										*/

	private StageRegistry() {}

	/*------------------------------------------------------------------------------------------------------------------
	3.	Data Registry State																								*/

	public static synchronized void freeze() {
		STAGE_REGISTRY.freeze();
	}

	/*------------------------------------------------------------------------------------------------------------------
	4.	Register																										*/

	public static synchronized void register(Stage stage) {
		if (stage == null) {
			return;
		}

		STAGE_REGISTRY.register(stage);
	}

	/*------------------------------------------------------------------------------------------------------------------
	5.	Search and Getters																								*/

	public static Stage getStageById(String id) {
		id = StringUtils.requireUpperSnakeCase(id, "Stage Id");
		return STAGE_REGISTRY.getById(id);
	}

	public static Stage getStageByCode(String code) {
		return STAGE_REGISTRY.getByCode(code);
	}

	public static Collection<Stage> getAllStages() {
		return STAGE_REGISTRY.getAll();
	}

	public static int getNumberOfStages() {
		return STAGE_REGISTRY.size();
	}

	/*------------------------------------------------------------------------------------------------------------------
	6.	Clear and Reset																									*/

	public static synchronized void clear() {
		STAGE_REGISTRY.clear();
	}

	public static synchronized void reset() {
		STAGE_REGISTRY.reset();
	}
}
