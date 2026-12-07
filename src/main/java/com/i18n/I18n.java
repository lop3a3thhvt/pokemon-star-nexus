package com.i18n;

import com.language.Language;
import com.language.LocalizationManager;

public final class I18n {
	private I18n() {
		throw new UnsupportedOperationException("Cannot Instantiated!");
	}

	public static String get(String key) {
		return LocalizationManager.get(key);
	}

	public static String get(String key, Object... args) {
		return LocalizationManager.get(key, args);
	}

	public static Language getLanguage() {
		return LocalizationManager.getCurrentLanguage();
	}

	public static void setLanguage(Language language) {
		LocalizationManager.setLanguage(language);
	}
}
