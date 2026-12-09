package io.github.sspanak.tt9.preferences.screens.debug;

import android.os.Bundle;
import android.text.InputType;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;

import io.github.sspanak.tt9.ui.EdgeToEdgeActivity;

public class TestInputActivity extends EdgeToEdgeActivity {
	public static final String EXTRA_SINGLE_TEXT_FIELD = "io.github.sspanak.tt9.EXTRA_SINGLE_TEXT_FIELD";
	private LinearLayout root;

	@Override
	public void onAttachedToWindow() {
		super.onAttachedToWindow();
		preventEdgeToEdge(root);
	}

	@Override
	protected void onCreate(Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);
		if (getIntent().getBooleanExtra(EXTRA_SINGLE_TEXT_FIELD, false)) {
			// Keep the single-field test screen inside the same inset-aware root used by
			// the multi-field screen. On Android 15+, edge-to-edge is enforced for apps
			// targeting API 35+, so a bare EditText can otherwise sit underneath the
			// status bar. UiAutomator then clicks the system bar instead of the editor.
			root = new LinearLayout(this);
			root.setOrientation(LinearLayout.VERTICAL);
			root.setFitsSystemWindows(true);
			root.setLayoutParams(new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT,
				ViewGroup.LayoutParams.MATCH_PARENT
			));

			EditText field = new EditText(this);
			field.setInputType(InputType.TYPE_CLASS_TEXT);
			field.setSingleLine(true);
			field.setFocusableInTouchMode(true);
			field.setPrivateImeOptions(io.github.sspanak.tt9.hacks.InputType.OWN_TEST_FIELD_TAG);
			field.setContentDescription("T9 Flow test input");
			field.setHint("T9 Flow test input");
			field.setId(android.R.id.edit);
			root.addView(field, new LinearLayout.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT,
				ViewGroup.LayoutParams.WRAP_CONTENT
			));
			setContentView(root);
			return;
		}
		root = new LinearLayout(this);
		setContentView(new TestInputBuilder(root).create(this));
	}
}
