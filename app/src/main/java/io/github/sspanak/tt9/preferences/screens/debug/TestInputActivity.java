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
			EditText field = new EditText(this);
			field.setInputType(InputType.TYPE_CLASS_TEXT);
			field.setSingleLine(true);
			field.setPrivateImeOptions(io.github.sspanak.tt9.hacks.InputType.OWN_TEST_FIELD_TAG);
			field.setContentDescription("T9 Flow test input");
			field.setHint("T9 Flow test input");
			field.setId(android.R.id.edit);
			setContentView(field, new ViewGroup.LayoutParams(
				ViewGroup.LayoutParams.MATCH_PARENT,
				ViewGroup.LayoutParams.WRAP_CONTENT
			));
			return;
		}
		root = new LinearLayout(this);
		setContentView(new TestInputBuilder(root).create(this));
	}
}
