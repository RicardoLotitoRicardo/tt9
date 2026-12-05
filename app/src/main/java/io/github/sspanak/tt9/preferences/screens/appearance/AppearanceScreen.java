package io.github.sspanak.tt9.preferences.screens.appearance;

import androidx.annotation.Nullable;

import android.view.ContextThemeWrapper;
import androidx.preference.Preference;
import androidx.preference.PreferenceCategory;
import androidx.preference.SeekBarPreference;
import androidx.preference.SwitchPreferenceCompat;

import io.github.sspanak.tt9.R;
import io.github.sspanak.tt9.preferences.PreferencesActivity;
import io.github.sspanak.tt9.preferences.custom.EnhancedDropDownPreference;
import io.github.sspanak.tt9.preferences.items.ItemSwitch;
import io.github.sspanak.tt9.preferences.screens.ScreenWithPreviewKeyboardHeaderFragment;
import io.github.sspanak.tt9.preferences.settings.SettingsStore;

public class AppearanceScreen extends ScreenWithPreviewKeyboardHeaderFragment {
	final public static String NAME = "Appearance";

	public AppearanceScreen() { super(); }
	public AppearanceScreen(@Nullable PreferencesActivity activity) { super(activity); }

	@Override public String getName() { return NAME; }
	@Override protected int getTitle() { return R.string.pref_category_appearance; }
	@Override protected int getXml() { return R.xml.prefs_screen_appearance; }

	@Override
	protected void onCreate() {
		super.onCreate();
		createMainSection();
		createUnfoldedAppearanceSection();
		createHacksSection();
		enablePreviewOnChange();
		resetFontSize(true);
	}


	@Override
	public void onResume() {
		super.onResume();
		DropDownColorScheme colorScheme = findPreference(DropDownColorScheme.NAME);
		if (colorScheme != null && activity != null) {
			colorScheme.populate(activity.getSettings());
		}
	}


	protected void createMainSection() {
		if (activity == null) {
			return;
		}

		(new ItemStatusIcon(findPreference(ItemStatusIcon.NAME), activity.getSettings())).populate();
		(new ItemSuggestionSmoothScroll(findPreference(ItemSuggestionSmoothScroll.NAME), activity.getSettings())).populate();

		ItemCategory categoryColors = new ItemCategory(findPreference("category_keyboard_color_scheme"));
		ItemCategory categoryGeometry = new ItemCategory(findPreference("category_keyboard_geometry"));
		ItemCategory categoryKeys = new ItemCategory(findPreference("category_keyboard_keys"));

		categoryColors.onLayoutChange(activity.getSettings().getMainViewLayout());
		categoryGeometry.onLayoutChange(activity.getSettings().getMainViewLayout());
		categoryKeys.onLayoutChange(activity.getSettings().getMainViewLayout());

		DropDownAlignment alignment = findPreference(DropDownAlignment.NAME);
		DropDownKeyHeight numpadKeyHeight = findPreference(DropDownKeyHeight.NAME);
		DropDownWidth keyboardWidth = findPreference(DropDownWidth.NAME);
		DropDownNumpadShape numpadShape = findPreference(DropDownNumpadShape.NAME);
		DropDownNumpadFnKeyScale fnKeyWidth = findPreference(DropDownNumpadFnKeyScale.NAME);
		DropDownNumpadKeyFontSize numpadKeyFontSize = findPreference(DropDownNumpadKeyFontSize.NAME);
		DropDownSuggestionFontSize suggestionFontSize = findPreference(DropDownSuggestionFontSize.NAME);
		ItemFnKeyOrder fnKeyOrder = new ItemFnKeyOrder(activity.getSettings(), findPreference(ItemFnKeyOrder.NAME));
		DropDownBottomPaddingPortrait bottomPadding = findPreference(DropDownBottomPaddingPortrait.NAME);
		SwitchLeftRightArrows leftRightArrows = findPreference(SwitchLeftRightArrows.NAME);
		SwitchDoubleTapResize doubleTapResize = findPreference(SwitchDoubleTapResize.NAME);
		SwitchDragResize dragResize = findPreference(SwitchDragResize.NAME);

		DropDownLayoutType selectLayout = findPreference(DropDownLayoutType.NAME);
		if (selectLayout != null) {
			selectLayout
				.addOnChangeItem(new ItemCategory(findPreference("category_keyboard_color_scheme")))
				.addOnChangeItem(new ItemCategory(findPreference("category_keyboard_geometry")))
				.addOnChangeItem(new ItemCategory(findPreference("category_keyboard_keys")))
				.addOnChangeItem(fnKeyOrder)
				.addOnChangeItem(fnKeyWidth)
				.addOnChangeItem(numpadKeyFontSize)
				.addOnChangeItem(numpadShape)
				.addOnChangeItem(suggestionFontSize)
				.addOnChangePreference(findPreference("pref_alternative_suggestion_scrolling"))
				.addOnChangePreference(findPreference(SwitchShowArrowsUpDown.NAME))
				.addOnChangePreference(leftRightArrows)
				.addOnChangePreference(findPreference("pref_clear_insets"))
				.addOnChangePreference(doubleTapResize)
				.addOnChangePreference(dragResize)
				.addOnChangePreference(findPreference("pref_suggestion_smooth_scroll"));
		}

		EnhancedDropDownPreference[] dropdowns = {
			findPreference(DropDownSettingsFontSize.NAME),
			selectLayout,
			numpadKeyHeight,
			alignment,
			keyboardWidth,
			numpadShape,
			fnKeyWidth,
			numpadKeyFontSize,
			suggestionFontSize,
			bottomPadding
		};

		for (EnhancedDropDownPreference item : dropdowns) {
			if (item instanceof DropDownSettingsFontSize) {
				((DropDownSettingsFontSize) item).setScreen(this);
			} // not else-if, we want both!
			if (item != null) {
				item.populate(activity.getSettings()).preview();
			}
		}

		// Use the original preferences for persistence, validation and the real IME preview.
		// Only their presentation changes; the existing settings keys remain compatible.
		replaceGeometryWithSlider(alignment, selectLayout, false);
		replaceGeometryWithSlider(keyboardWidth, selectLayout, false);
		replaceGeometryWithSlider(numpadKeyHeight, selectLayout, true);
		replaceGeometryWithSlider(bottomPadding, selectLayout, false);

		if (leftRightArrows != null) {
			leftRightArrows.populate(activity.getSettings());
		}
	}



	private void replaceGeometryWithSlider(@Nullable EnhancedDropDownPreference original,
			@Nullable DropDownLayoutType layout, boolean largeOnly) {
		if (original == null || activity == null) {
			return;
		}
		PreferenceCategory category = findPreference("category_keyboard_geometry");
		CharSequence[] options = original.getEntryValues();
		if (category == null || options == null || options.length < 2) {
			return;
		}

		// Programmatic preferences do not inherit PreferenceFragment's theme wrapper.
// Apply the AndroidX preference overlay so SeekBarPreference resolves its full
// Material layout (including R.id.seekbar_value) instead of the bare Preference layout.
Context preferenceContext = new ContextThemeWrapper(category.getContext(), androidx.preference.R.style.PreferenceThemeOverlay);
SeekBarPreference slider = new SeekBarPreference(preferenceContext);
		slider.setKey(original.getKey() + "_rl_slider");
		slider.setTitle(original.getTitle());
		slider.setOrder(original.getOrder());
		slider.setPersistent(false);
		slider.setIconSpaceReserved(false);
		slider.setMin(0);
		slider.setMax(options.length - 1);
		slider.setSeekBarIncrement(1);
		slider.setShowSeekBarValue(false);
		slider.setUpdatesContinuously(true);

		int current = original.findIndexOfValue(original.getValue());
		if (current < 0) {
			// Existing custom values can fall between two options. Use the nearest value
			// without changing stored settings until the user actually moves the slider.
			try {
				int target = Integer.parseInt(original.getValue());
				long bestDistance = Long.MAX_VALUE;
				for (int i = 0; i < options.length; i++) {
					long distance = Math.abs((long) Integer.parseInt(options[i].toString()) - target);
					if (distance < bestDistance) {
						bestDistance = distance;
						current = i;
					}
				}
			} catch (NumberFormatException ignored) {
				current = 0;
			}
		}
		slider.setValue(Math.max(0, current));
		slider.setOnPreferenceChangeListener((preference, value) -> {
			int index = (Integer) value;
			return index >= 0 && index < options.length
					&& original.callChangeListener(options[index].toString());
		});
		slider.setVisible(original.isVisible());
		original.setVisible(false);
		original.setOnChangeListener(this::refreshGeometryPreview);
		category.addPreference(slider);
		if (layout != null) {
			layout.addOnChangeItem(newLayout -> {
				boolean visible = largeOnly
						? newLayout == SettingsStore.LAYOUT_CLASSIC || newLayout == SettingsStore.LAYOUT_NUMPAD
						: newLayout != SettingsStore.LAYOUT_STEALTH;
				slider.setVisible(visible);
			});
		}
	}


	private void createUnfoldedAppearanceSection() {
		if (activity == null) {
			return;
		}


		UnfoldedAppearanceLink unfoldedLink = findPreference(UnfoldedAppearanceLink.NAME);
		if (unfoldedLink != null) {
			unfoldedLink.populate(activity);
		}

		PreferenceCategory category = findPreference("category_unfolded_appearance");
		if (category != null) {
			category.setVisible(unfoldedLink != null && unfoldedLink.isVisible());
		}
	}


	private void createHacksSection() {
		if (activity == null) {
			return;
		}

		ItemSwitch[] items = {
			new ItemAlternativeSuggestionScrolling(findPreference(ItemAlternativeSuggestionScrolling.NAME), activity.getSettings()),
			new ItemClearInsets(findPreference(ItemClearInsets.NAME), activity.getSettings())
		};

		for (ItemSwitch item : items) {
			item.populate().enableClickHandler();
		}
	}


	private void enablePreviewOnChange() {
		DropDownColorScheme colorScheme = findPreference(DropDownColorScheme.NAME);
		if (colorScheme != null) {
			colorScheme.setOnChangeListener(this::onThemeChange);
		}

		EnhancedDropDownPreference[] items = {
			findPreference(DropDownLayoutType.NAME),
			findPreference(DropDownNumpadShape.NAME),
			findPreference(DropDownNumpadFnKeyScale.NAME),
			findPreference(DropDownNumpadKeyFontSize.NAME),
			findPreference(DropDownSuggestionFontSize.NAME),
		};

		for (EnhancedDropDownPreference item : items) {
			if (item != null) {
				item.setOnChangeListener(this::previewDropDownChange);
			}
		}

		SwitchPreferenceCompat[] switches = {
			findPreference(SwitchDragResize.NAME),
			findPreference(SwitchDoubleTapResize.NAME),
			findPreference(SwitchKeyShadows.NAME),
			findPreference(SwitchLeftRightArrows.NAME),
			findPreference(SwitchShowArrowsUpDown.NAME),
			findPreference("pref_status_icon"),
		};

		for (SwitchPreferenceCompat sw : switches) {
			if (sw != null) {
				sw.setOnPreferenceChangeListener(this::previewSwitchChange);
			}
		}
	}


	protected void onThemeChange(String s) {
		previewDropDownChange(null);
	}


	private void previewDropDownChange(String s) {
		previewKeyboard();
	}


	private boolean previewSwitchChange(Preference p, Object o) {
		previewDropDownChange(null);
		return true;
	}


	@Override
	protected void onBeforePreview() {
		if (activity != null) {
			SettingsStore.isFoldedPreview = true;
		}

		super.onBeforePreview();
	}
}
