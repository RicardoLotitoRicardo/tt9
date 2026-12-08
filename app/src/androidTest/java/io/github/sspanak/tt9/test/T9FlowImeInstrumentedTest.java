package io.github.sspanak.tt9.test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.ServiceInfo;
import android.os.SystemClock;
import android.widget.TextView;

import androidx.preference.PreferenceManager;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.uiautomator.By;
import androidx.test.uiautomator.StaleObjectException;
import androidx.test.uiautomator.UiDevice;
import androidx.test.uiautomator.UiObject2;
import androidx.test.uiautomator.Until;

import io.github.sspanak.tt9.ime.modes.InputMode;
import io.github.sspanak.tt9.languages.LanguageCollection;
import io.github.sspanak.tt9.languages.NaturalLanguage;
import io.github.sspanak.tt9.preferences.screens.debug.TestInputActivity;
import io.github.sspanak.tt9.preferences.settings.SettingsUI;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

@RunWith(AndroidJUnit4.class)
public class T9FlowImeInstrumentedTest {
	private static final String APP_ID = "io.github.ricardolotitoricardo.t9flow";
	private static final String IME_SERVICE = "io.github.sspanak.tt9.ime.TraditionalT9";
	private static final String TEXT_FIELD_DESCRIPTION = "Text (unspecified)";
	private static final long UI_TIMEOUT_MS = 10_000;
	// A clean installation may import a large dictionary before the IME is ready.
	private static final long KEYPAD_READY_TIMEOUT_MS = 45_000;

	private static final String[] BUNDLED_ZIPS = {
		"languages/dictionaries/pt-BR-utf8.zip",
		"languages/dictionaries/pt-PT-utf8.zip",
		"languages/dictionaries/es-utf8.zip",
		"languages/ngrams/pt-BR-ngrams.zip",
		"languages/ngrams/pt-PT-ngrams.zip",
		"languages/ngrams/es-ngrams.zip"
	};

	private static final List<String> TEST_OVERRIDDEN_PREFERENCES = Arrays.asList(
		"pref_languages",
		"pref_input_language",
		"pref_input_mode",
		"pref_text_case",
		"pref_hold_to_type",
		"auto_text_case_abc_v2",
		"auto_space_abc_v2",
		"pref_layout_type"
	);

	private static final List<String> CUSTOMIZATION_PREFIXES = Arrays.asList(
		"pref_t9flow_",
		"pref_numpad_",
		"pref_bottom_padding_",
		"extra_chars_",
		"punctuation_order_"
	);

	private Context targetContext;
	private UiDevice device;
	private SharedPreferences preferences;
	private Map<String, Object> originalPreferences;
	private Map<String, Object> originalCustomizations;
	private String previousIme;
	private String previousEnabledImes;
	private NaturalLanguage portuguese;
	private int ptBrId;

	@Before
	public void setUp() throws Exception {
		device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation());
		targetContext = InstrumentationRegistry.getInstrumentation().getTargetContext();
		assertEquals("The Lite test must target the T9 Flow application ID", APP_ID, targetContext.getPackageName());

		preferences = PreferenceManager.getDefaultSharedPreferences(targetContext);
		originalPreferences = copyPreferences(preferences.getAll());
		previousIme = shellSetting("default_input_method");
		previousEnabledImes = shellSetting("enabled_input_methods");

		LanguageCollection.init(targetContext);
		portuguese = LanguageCollection.getByLocale("pt_BR");
		assertNotNull("The Brazilian Portuguese language definition must be bundled", portuguese);
		ptBrId = portuguese.getId();

		// Use small, non-default offsets so this test actively verifies that T9 Flow
		// position preferences survive an IME session. The original values are restored
		// in tearDown(), including when the test fails.
		boolean configured = preferences.edit()
			.putInt("pref_t9flow_horizontal_offset", 57)
			.putInt("pref_t9flow_vertical_offset", 47)
			.putStringSet("pref_languages", new HashSet<>(java.util.Collections.singleton(String.valueOf(ptBrId))))
			.putInt("pref_input_language", ptBrId)
			.putInt("pref_input_mode", InputMode.MODE_ABC)
			.putInt("pref_text_case", InputMode.CASE_LOWER)
			.putBoolean("pref_hold_to_type", true)
			.putBoolean("auto_text_case_abc_v2", false)
			.putBoolean("auto_space_abc_v2", false)
			.putString("pref_layout_type", String.valueOf(SettingsUI.LAYOUT_NUMPAD))
			.commit();
		assertTrue("Could not configure the isolated test preferences", configured);
		originalCustomizations = snapshotCustomizations(preferences.getAll());

		String component = imeComponent();
		String installedImes = device.executeShellCommand("ime list -a");
		assertTrue("The T9 Flow IME service is missing from the installed package list", installedImes.contains(component));
		device.executeShellCommand("ime enable " + component);
		device.executeShellCommand("ime set " + component);
		assertEquals("The operating system did not activate T9 Flow", component, shellSetting("default_input_method"));
	}

	@After
	public void tearDown() throws Exception {
		if (device != null) {
			try {
				device.pressBack();
			} catch (Exception ignored) {
				// The test may have failed before opening an input field.
			}

			if (previousIme != null && !previousIme.isEmpty() && !"null".equals(previousIme)) {
				device.executeShellCommand("ime set " + previousIme);
			}
			if (previousEnabledImes != null && !previousEnabledImes.contains(imeComponent())) {
				device.executeShellCommand("ime disable " + imeComponent());
			}
		}

		restorePreferences();
	}

	@Test
	public void installedInputMethodCanBeEnabledAndSelected() throws Exception {
		PackageManager packageManager = targetContext.getPackageManager();
		PackageInfo app = packageManager.getPackageInfo(APP_ID, 0);
		assertNotNull("The T9 Flow package must be installed before instrumentation starts", app.applicationInfo);

		ServiceInfo service = packageManager.getServiceInfo(
			new ComponentName(APP_ID, IME_SERVICE),
			PackageManager.GET_META_DATA
		);
		assertEquals("The IME service must be protected by BIND_INPUT_METHOD",
			"android.permission.BIND_INPUT_METHOD", service.permission);
		assertTrue("The IME service must be exported for Android's input method manager", service.exported);
		assertEquals("T9 Flow must be the active input method", imeComponent(), shellSetting("default_input_method"));
	}

	@Test
	public void litePackageContainsDictionariesAndNgrams() throws Exception {
		for (String asset : BUNDLED_ZIPS) {
			try (ZipInputStream zip = new ZipInputStream(targetContext.getAssets().open(asset))) {
				ZipEntry firstEntry = zip.getNextEntry();
				assertNotNull("Missing or empty bundled language resource: " + asset, firstEntry);
			}
		}
	}

	@Test
	public void longPressOnKeysTwoThroughNineOpensPickerAndInsertsLetter() throws Exception {
		openTextInput();

		for (int number = 2; number <= 9; number++) {
			ArrayList<String> letters = portuguese.getKeyCharacters(number);
			assertFalse("Brazilian Portuguese key " + number + " must have letters", letters.isEmpty());

			// Select the second entry when available so the test verifies choosing a
			// non-default character, not merely tapping the first item in the picker.
			String expected = letters.get(letters.size() > 1 ? 1 : 0);
			String visibleLabel = getVisibleKeyLabel(letters);
			assertFalse("Key " + number + " must have a visible alphabetic label", visibleLabel.isEmpty());

			// Reacquire the accessibility node for every interaction. IME transitions and
			// PopupWindow updates can invalidate UiObject2 instances between actions.
			UiObject2 input = findTextInput();
			input.setText("");
			input.click();

			UiObject2 key = findNumberKey(number, visibleLabel, UI_TIMEOUT_MS);
			assertNotNull("Could not locate T9 key " + number + " (" + visibleLabel + ")", key);
			key.longClick();

			UiObject2 choice = findPickerChoice(expected);
			assertNotNull("Long-pressing key " + number + " did not expose letter " + expected, choice);
			choice.click();
			waitForFieldText(expected);
			assertCustomizationsUnchanged();
		}
	}

	private void openTextInput() {
		Intent intent = new Intent(targetContext, TestInputActivity.class);
		intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
		targetContext.startActivity(intent);

		assertTrue("The test input screen did not expose its text field",
			device.wait(Until.hasObject(By.desc(TEXT_FIELD_DESCRIPTION)), UI_TIMEOUT_MS));

		// Swipe the device rather than retaining a ScrollView UiObject2. The accessibility
		// tree is rebuilt when the activity and IME windows appear, making old nodes stale.
		int centerX = device.getDisplayWidth() / 2;
		int startY = device.getDisplayHeight() * 3 / 4;
		int endY = device.getDisplayHeight() / 3;
		UiObject2 input = null;
		for (int attempt = 0; attempt < 10; attempt++) {
			input = findVisibleTextInput();
			if (input != null) {
				break;
			}
			device.swipe(centerX, startY, centerX, endY, 12);
			SystemClock.sleep(150);
		}

		assertNotNull("Could not bring the plain-text test field into view", input);
		input.click();
		UiObject2 firstKey = findNumberKey(2, getVisibleKeyLabel(portuguese.getKeyCharacters(2)), KEYPAD_READY_TIMEOUT_MS);
		assertNotNull("The 3x4 T9 keypad did not appear after focusing a text field", firstKey);
	}

	private UiObject2 findTextInput() {
		UiObject2 input = device.wait(Until.findObject(By.desc(TEXT_FIELD_DESCRIPTION)), UI_TIMEOUT_MS);
		assertNotNull("Could not find the plain-text test field", input);
		return input;
	}

	private UiObject2 findVisibleTextInput() {
		UiObject2 input = device.findObject(By.desc(TEXT_FIELD_DESCRIPTION));
		if (input == null) {
			return null;
		}
		try {
			return input.getVisibleBounds().isEmpty() ? null : input;
		} catch (StaleObjectException ignored) {
			return null;
		}
	}

	private UiObject2 findNumberKey(int number, String visibleLabel, long timeoutMs) {
		// MaterialButton may expose its platform accessibility class rather than its
		// concrete Java subclass. The numeric keys have stable XML resource IDs.
		// Keep the label check case-insensitive, so a numeric-only layout cannot pass.
		Pattern resource = Pattern.compile(".+:id/soft_key_" + number);
		Pattern label = Pattern.compile(Pattern.quote(visibleLabel), Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
		long deadline = SystemClock.uptimeMillis() + timeoutMs;
		while (SystemClock.uptimeMillis() < deadline) {
			UiObject2 key = device.findObject(By.res(resource).pkg(APP_ID).text(label));
			if (key != null) {
				try {
					if (key.isEnabled() && !key.getVisibleBounds().isEmpty()) {
						return key;
					}
				} catch (StaleObjectException ignored) {
					// The IME can recreate its view while initializing the dictionary.
				}
			}
			SystemClock.sleep(150);
		}
		return null;
	}

	private String getVisibleKeyLabel(ArrayList<String> letters) {
		StringBuilder visible = new StringBuilder();
		for (String letter : letters) {
			if (!letter.isEmpty() && letter.codePointAt(0) <= 'z') {
				visible.append(letter);
			}
		}
		if (visible.length() > 5) {
			return visible.substring(0, 1) + "–" + visible.substring(visible.length() - 1);
		}
		return visible.toString();
	}

	private UiObject2 findPickerChoice(String character) {
		String lower = character.toLowerCase(portuguese.getLocale());
		String upper = character.toUpperCase(portuguese.getLocale());
		long deadline = SystemClock.uptimeMillis() + UI_TIMEOUT_MS;

		// The test selects the second character for each key when available. This remains
		// visible without scrolling while exercising a real choice from the picker. Re-query
		// the accessibility tree on every poll instead of holding
		// a PopupWindow/HorizontalScrollView node across redraws.
		while (SystemClock.uptimeMillis() < deadline) {
			UiObject2 choice = findVisibleChoice(lower);
			if (choice != null) {
				return choice;
			}
			if (!upper.equals(lower)) {
				choice = findVisibleChoice(upper);
				if (choice != null) {
					return choice;
				}
			}
			SystemClock.sleep(100);
		}
		return null;
	}

	private UiObject2 findVisibleChoice(String label) {
		UiObject2 choice = device.findObject(By.clazz(TextView.class).desc(label));
		if (choice == null) {
			return null;
		}
		try {
			return choice.getVisibleBounds().isEmpty() ? null : choice;
		} catch (StaleObjectException ignored) {
			return null;
		}
	}

	private void waitForFieldText(String expected) {
		long deadline = SystemClock.uptimeMillis() + UI_TIMEOUT_MS;
		String actual = null;
		while (SystemClock.uptimeMillis() < deadline) {
			actual = null;
			UiObject2 input = device.findObject(By.desc(TEXT_FIELD_DESCRIPTION));
			if (input != null) {
				try {
					actual = input.getText();
				} catch (StaleObjectException ignored) {
					// Retry with a fresh accessibility node on the next poll.
				}
			}
			if (actual != null && actual.equalsIgnoreCase(expected)) {
				return;
			}
			SystemClock.sleep(100);
		}
		assertEquals("The selected letter was not committed to the text field", expected.toLowerCase(portuguese.getLocale()),
			actual == null ? null : actual.toLowerCase(portuguese.getLocale()));
	}

	private void assertCustomizationsUnchanged() {
		Map<String, ?> current = preferences.getAll();
		for (Map.Entry<String, Object> entry : originalCustomizations.entrySet()) {
			assertEquals("The keyboard session changed a saved customization: " + entry.getKey(),
				entry.getValue(), current.get(entry.getKey()));
		}
	}

	private Map<String, Object> snapshotCustomizations(Map<String, ?> allPreferences) {
		Map<String, Object> snapshot = new HashMap<>();
		for (Map.Entry<String, ?> entry : allPreferences.entrySet()) {
			String key = entry.getKey();
			boolean customization = false;
			for (String prefix : CUSTOMIZATION_PREFIXES) {
				if (key.startsWith(prefix)) {
					customization = true;
					break;
				}
			}
			if (customization && !TEST_OVERRIDDEN_PREFERENCES.contains(key)) {
				snapshot.put(key, copyPreferenceValue(entry.getValue()));
			}
		}
		return snapshot;
	}

	private Map<String, Object> copyPreferences(Map<String, ?> values) {
		Map<String, Object> copy = new HashMap<>();
		for (Map.Entry<String, ?> entry : values.entrySet()) {
			copy.put(entry.getKey(), copyPreferenceValue(entry.getValue()));
		}
		return copy;
	}

	private Object copyPreferenceValue(Object value) {
		if (value instanceof Set<?>) {
			Set<String> copy = new HashSet<>();
			for (Object item : (Set<?>) value) {
				copy.add(String.valueOf(item));
			}
			return copy;
		}
		return value;
	}

	@SuppressWarnings("unchecked")
	private void restorePreferences() {
		if (preferences == null || originalPreferences == null) {
			return;
		}

		SharedPreferences.Editor editor = preferences.edit().clear();
		for (Map.Entry<String, Object> entry : originalPreferences.entrySet()) {
			String key = entry.getKey();
			Object value = entry.getValue();
			if (value instanceof Boolean) {
				editor.putBoolean(key, (Boolean) value);
			} else if (value instanceof Integer) {
				editor.putInt(key, (Integer) value);
			} else if (value instanceof Long) {
				editor.putLong(key, (Long) value);
			} else if (value instanceof Float) {
				editor.putFloat(key, (Float) value);
			} else if (value instanceof String) {
				editor.putString(key, (String) value);
			} else if (value instanceof Set<?>) {
				editor.putStringSet(key, (Set<String>) value);
			}
		}
		editor.commit();
	}

	private String shellSetting(String setting) throws Exception {
		return device.executeShellCommand("settings get secure " + setting).trim();
	}

	private String imeComponent() {
		return APP_ID + "/" + IME_SERVICE;
	}
}
