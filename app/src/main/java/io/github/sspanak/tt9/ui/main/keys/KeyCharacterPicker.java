package io.github.sspanak.tt9.ui.main.keys;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.util.DisplayMetrics;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.PopupWindow;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.ArrayList;

import io.github.sspanak.tt9.ime.TraditionalT9;
import io.github.sspanak.tt9.ime.modes.InputMode;
import io.github.sspanak.tt9.languages.Language;
import io.github.sspanak.tt9.languages.LanguageKind;
import io.github.sspanak.tt9.preferences.settings.SettingsStore;
import io.github.sspanak.tt9.util.Text;

/**
 * Displays the characters assigned to a T9 number key and inserts the selected character.
 */
public final class KeyCharacterPicker {
	private static final int ITEM_WIDTH_DP = 48;
	private static final int POPUP_HEIGHT_DP = 60;
	private static final int OUTER_MARGIN_DP = 12;

	private KeyCharacterPicker() {}


	@Nullable
	public static PopupWindow show(@NonNull View anchor, @NonNull TraditionalT9 tt9, int number) {
		Language language = tt9.getLanguage();
		if (language == null) {
			return null;
		}

		ArrayList<String> characters = new ArrayList<>();
		for (String character : language.getKeyCharacters(number)) {
			if (character != null && !character.isEmpty() && !characters.contains(character)) {
				characters.add(character);
			}
		}
		if (characters.isEmpty()) {
			return null;
		}

		Context context = anchor.getContext();
		SettingsStore settings = tt9.getSettings();
		int popupHeight = dp(context, POPUP_HEIGHT_DP);
		DisplayMetrics metrics = context.getResources().getDisplayMetrics();
		int maxWidth = Math.max(dp(context, ITEM_WIDTH_DP + 16), metrics.widthPixels - dp(context, OUTER_MARGIN_DP * 2));
		int desiredWidth = characters.size() * dp(context, ITEM_WIDTH_DP) + dp(context, 16);
		int popupWidth = Math.min(desiredWidth, maxWidth);

		HorizontalScrollView scroll = new HorizontalScrollView(context);
		scroll.setHorizontalScrollBarEnabled(false);
		scroll.setFillViewport(true);
		scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);

		GradientDrawable popupBackground = new GradientDrawable();
		popupBackground.setColor(settings.getKeyboardBackground() | 0xFF000000);
		popupBackground.setCornerRadius(dp(context, 12));
		popupBackground.setStroke(dp(context, 1), settings.getKeyBorderColor().getDefaultColor());
		scroll.setBackground(popupBackground);

		PopupWindow popup = new PopupWindow(scroll, popupWidth, popupHeight, true);

		LinearLayout row = new LinearLayout(context);
		row.setOrientation(LinearLayout.HORIZONTAL);
		row.setGravity(Gravity.CENTER_VERTICAL);
		row.setPadding(dp(context, 6), dp(context, 6), dp(context, 6), dp(context, 6));

		boolean isRtl = LanguageKind.isRTL(language);
		int layoutDirection = isRtl ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR;
		scroll.setLayoutDirection(layoutDirection);
		row.setLayoutDirection(layoutDirection);

		for (String character : characters) {
			String label = adjustCase(tt9, language, character);
			TextView item = createCharacterItem(context, settings, label, character, tt9, popup);
			LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
				dp(context, ITEM_WIDTH_DP),
				ViewGroup.LayoutParams.MATCH_PARENT
			);
			params.setMargins(dp(context, 2), 0, dp(context, 2), 0);
			row.addView(item, params);
		}

		scroll.addView(row, new HorizontalScrollView.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT,
			ViewGroup.LayoutParams.MATCH_PARENT
		));

		popup.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
		popup.setOutsideTouchable(true);
		popup.setInputMethodMode(PopupWindow.INPUT_METHOD_NOT_NEEDED);
		// Keep the picker inside the display bounds, especially for the leftmost and rightmost keys.
		popup.setClippingEnabled(true);
		popup.setElevation(dp(context, 10));

		if (anchor.isAttachedToWindow()) {
			popup.showAsDropDown(anchor, 0, -anchor.getHeight() - popupHeight - dp(context, 8), Gravity.CENTER_HORIZONTAL);
		} else {
			return null;
		}

		return popup;
	}


	@NonNull
	private static TextView createCharacterItem(
		@NonNull Context context,
		@NonNull SettingsStore settings,
		@NonNull String label,
		@NonNull String character,
		@NonNull TraditionalT9 tt9,
		@NonNull PopupWindow popup
	) {
		TextView item = new TextView(context);
		item.setGravity(Gravity.CENTER);
		item.setText(label);
		item.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
		item.setTextColor(settings.getKeyTextColor());
		item.setContentDescription(label);
		item.setSingleLine(true);
		item.setMinWidth(dp(context, ITEM_WIDTH_DP));
		item.setPadding(dp(context, 4), 0, dp(context, 4), 0);
		item.setFocusable(true);
		item.setClickable(true);

		GradientDrawable shape = new GradientDrawable();
		shape.setColor(settings.getKeyBackgroundColor().getDefaultColor());
		shape.setCornerRadius(dp(context, 8));
		shape.setStroke(dp(context, 1), settings.getKeyBorderColor().getDefaultColor());
		RippleDrawable ripple = new RippleDrawable(
			ColorStateList.valueOf(settings.getKeyRippleColor().getDefaultColor()),
			shape,
			null
		);
		item.setBackground(ripple);
		item.setOnClickListener(view -> {
			tt9.onText(character, false);
			popup.dismiss();
		});
		return item;
	}


	@NonNull
	private static String adjustCase(@NonNull TraditionalT9 tt9, @NonNull Language language, @NonNull String character) {
		int textCase = tt9.getTextCase();
		if (textCase == InputMode.CASE_UPPER || textCase == InputMode.CASE_CAPITALIZE) {
			return new Text(language, character).toUpperCase();
		}
		return character;
	}


	private static int dp(@NonNull Context context, int value) {
		return Math.round(TypedValue.applyDimension(
			TypedValue.COMPLEX_UNIT_DIP,
			value,
			context.getResources().getDisplayMetrics()
		));
	}
}