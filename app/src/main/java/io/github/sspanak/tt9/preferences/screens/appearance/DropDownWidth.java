package io.github.sspanak.tt9.preferences.screens.appearance;

import android.content.Context;
import android.util.AttributeSet;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import io.github.sspanak.tt9.preferences.custom.EnhancedDropDownPreference;
import io.github.sspanak.tt9.preferences.settings.SettingsStore;
import io.github.sspanak.tt9.util.sys.DeviceInfo;

public class DropDownWidth extends EnhancedDropDownPreference {
	public static final String NAME = "pref_numpad_width";

	public DropDownWidth(@NonNull Context context) { super(context); }
	public DropDownWidth(@NonNull Context context, @Nullable AttributeSet attrs) { super(context, attrs); }
	public DropDownWidth(@NonNull Context context, @Nullable AttributeSet attrs, int defStyle) { super(context, attrs, defStyle); }
	public DropDownWidth(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr, int defStyleRes) { super(context, attrs, defStyleAttr, defStyleRes); }

	@Override
	public DropDownWidth populate(@NonNull SettingsStore settings) {
		// One-percent increments give the RL slider a precise one-handed fit.
		commitPercentRange(SettingsStore.MIN_WIDTH_PERCENT, 100, 1);

		int currentValue = Math.round(getSettingsValue(settings));
		currentValue = Math.max(SettingsStore.MIN_WIDTH_PERCENT, Math.min(currentValue, 100));

		setValue(String.valueOf(currentValue));

		return this;
	}

	@Override
	protected String getName() {
		return NAME;
	}

	protected float getSettingsValue(@NonNull SettingsStore settings) {
		return settings.getWidthPercent(!DeviceInfo.isLandscapeOrientation(getContext()), true);
	}
}
