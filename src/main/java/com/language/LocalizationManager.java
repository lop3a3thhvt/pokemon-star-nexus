package com.language;

import java.text.MessageFormat;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;

public class LocalizationManager {
	@FunctionalInterface
	public interface LanguageChangeListener {
		void onLanguageChanged(Language newLanguage);
	}

	private static final String[] MODULE_FILES = {
			"pokemon.properties.pokemon",

			"attribute.type.type",

			"move.properties.move",
			"move.movepool.pokemon.pokemon_move",
			"move.movepool.trainer.trainer_move",

			"trainer.trainer",

			"star_partner.star_partner",

			"stage.enemy.enemy",

			"ui.save.save"
	};

	private static final String BASE_PATH = "language.";

	private static final Map<String, String> TRANSLATION = new HashMap<>();

	private static final List<LanguageChangeListener> LISTENERS = new CopyOnWriteArrayList<>();

	private static Language currentLanguage = Language.ENG;

	static {
		loadTranslation();
	}

	private LocalizationManager() {}

	public static synchronized void setLanguage(Language language) {
		Language temp = (language == null) ? Language.ENG : language;
		if (currentLanguage == temp && !TRANSLATION.isEmpty()) {
			return;
		}

		currentLanguage = temp;
		loadTranslation();
		notifyListeners();
	}

	private static void loadLanguageBundle(Language language) {
		for (String moduleFile : MODULE_FILES) {
			String resourcePath = BASE_PATH + moduleFile + "_" + language.getFolder();

			try {
				ResourceBundle resourceBundle = ResourceBundle.getBundle(resourcePath, language.getLocale());

				Enumeration<String> keys = resourceBundle.getKeys();
				while (keys.hasMoreElements()) {
					String key = keys.nextElement();
					String value = resourceBundle.getString(key);

					TRANSLATION.put(key, value);
				}
			} catch (MissingResourceException e) {
				System.err.println("No file found : " + resourcePath + "_" + language.getFolder() + ".properties");
			}
		}
	}

	private static void loadTranslation() {
		TRANSLATION.clear();

		if (currentLanguage != Language.ENG) {
			loadLanguageBundle(Language.ENG);
		}

		loadLanguageBundle(currentLanguage);
	}

	public static String get(String key) {
		if (key == null) return "!" + key + "!";
		String value = TRANSLATION.get(key);
		return (value != null) ? value : "!" + key + "!";
	}

	public static String get(String key, Object... args) {
		String pattern = get(key);
		try {
			return MessageFormat.format(pattern, args);
		} catch (Exception e) {
			return pattern;
		}
	}

	public static Language getCurrentLanguage() {
		return currentLanguage;
	}

	public static void addListener(LanguageChangeListener listener) {
		if (listener != null && !LISTENERS.contains(listener)) {
			LISTENERS.add(listener);
		}
	}

	public static void removeListener(LanguageChangeListener listener) {
		LISTENERS.remove(listener);
	}

	private static void notifyListeners() {
		for (LanguageChangeListener listener : LISTENERS) {
			try {
				listener.onLanguageChanged(currentLanguage);
			} catch (Exception e) {
				e.printStackTrace();
			}
		}
	}
}
