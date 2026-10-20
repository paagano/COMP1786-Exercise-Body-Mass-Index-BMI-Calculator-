package com.example.bmicalculator;

import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.AdapterView;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.util.Locale;

/**
 * Main screen of the BMI Calculator app.
 *
 * <p>Accepts weight and height in multiple units, converts them to metric,
 * calculates the Body Mass Index (BMI), and displays the corresponding
 * adult classification.</p>
 */
public class MainActivity extends AppCompatActivity {

    private EditText weightEditText;
    private EditText heightEditText;

    private Spinner weightUnitSpinner;
    private Spinner heightUnitSpinner;

    private TextView errorTextView;
    private TextView bmiValueTextView;
    private TextView bmiCategoryTextView;
    private TextView bmiAdviceTextView;

    private LinearLayout resultCard;

    private Button calculateButton;
    private Button resetButton;

    // ------------------------------------------------------------------
    // Lifecycle
    // ------------------------------------------------------------------

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        applyWindowInsets();

        initialiseViews();
        configureHeightInput();
        configureListeners();
    }

    /**
     * Applies system bar insets so content does not render behind
     * the status and navigation bars when edge-to-edge is enabled.
     */
    private void applyWindowInsets() {

        View root = findViewById(R.id.main);

        ViewCompat.setOnApplyWindowInsetsListener(root, (view, insets) -> {

            Insets systemBars = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars()
            );

            view.setPadding(
                    systemBars.left,
                    systemBars.top,
                    systemBars.right,
                    systemBars.bottom
            );

            return insets;
        });
    }

    // ------------------------------------------------------------------
    // View initialisation
    // ------------------------------------------------------------------

    /**
     * Connects Java fields to the views defined in {@code activity_main.xml}.
     */
    private void initialiseViews() {

        weightEditText = findViewById(R.id.weightEditText);
        heightEditText = findViewById(R.id.heightEditText);

        weightUnitSpinner = findViewById(R.id.weightUnitSpinner);
        heightUnitSpinner = findViewById(R.id.heightUnitSpinner);

        errorTextView = findViewById(R.id.errorTextView);

        bmiValueTextView    = findViewById(R.id.bmiValueTextView);
        bmiCategoryTextView = findViewById(R.id.bmiCategoryTextView);
        bmiAdviceTextView   = findViewById(R.id.bmiAdviceTextView);

        resultCard = findViewById(R.id.resultCard);

        calculateButton = findViewById(R.id.calculateButton);
        resetButton     = findViewById(R.id.resetButton);
    }

    /**
     * Adjusts the height field's hint and input type according to
     * the currently selected height unit.
     */
    private void configureHeightInput() {

        heightUnitSpinner.setOnItemSelectedListener(
                new AdapterView.OnItemSelectedListener() {

                    @Override
                    public void onItemSelected(
                            AdapterView<?> parent,
                            View view,
                            int position,
                            long id
                    ) {
                        String unit = parent.getItemAtPosition(position)
                                .toString();

                        if ("ft/in".equals(unit)) {
                            heightEditText.setHint("e.g. 5'9 or 5.75");
                            heightEditText.setInputType(
                                    InputType.TYPE_CLASS_TEXT
                                            | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
                            );
                        } else {
                            heightEditText.setHint(
                                    "cm".equals(unit) ? "e.g. 175" : "e.g. 1.75"
                            );

                            heightEditText.setInputType(
                                    InputType.TYPE_CLASS_NUMBER
                                            | InputType.TYPE_NUMBER_FLAG_DECIMAL
                                            | InputType.TYPE_NUMBER_FLAG_SIGNED
                            );
                        }
                    }

                    @Override
                    public void onNothingSelected(AdapterView<?> parent) {
                        // No action required.
                    }
                }
        );
    }

    /**
     * Registers click handlers for the action buttons.
     */
    private void configureListeners() {

        calculateButton.setOnClickListener(v -> calculateBMI());

        resetButton.setOnClickListener(v -> resetCalculator());
    }

    // ------------------------------------------------------------------
    // Calculation logic
    // ------------------------------------------------------------------

    /**
     * Validates the user input, converts the measurements to metric
     * units, calculates BMI, and displays the appropriate category.
     */
    private void calculateBMI() {

        clearErrors();

        String weightInput = weightEditText.getText().toString().trim();
        String heightInput = heightEditText.getText().toString().trim();

        if (weightInput.isEmpty()) {
            showError("Please enter your weight.", weightEditText);
            return;
        }

        if (heightInput.isEmpty()) {
            showError("Please enter your height.", heightEditText);
            return;
        }

        try {

            double weight = Double.parseDouble(weightInput);

            if (!Double.isFinite(weight) || weight <= 0) {
                showError(
                        "Weight must be a positive number.",
                        weightEditText
                );
                return;
            }

            String weightUnit = weightUnitSpinner.getSelectedItem().toString();

            double weightKg = "lb".equals(weightUnit)
                    ? weight * 0.45359237
                    : weight;

            if (weightKg < 1 || weightKg > 500) {
                showError(
                        "Weight must be between 1 and 500 kg, "
                                + "or the equivalent in pounds.",
                        weightEditText
                );
                return;
            }

            double heightMetres = convertHeightToMetres(
                    heightInput,
                    heightUnitSpinner.getSelectedItem().toString()
            );

            if (!Double.isFinite(heightMetres)
                    || heightMetres < 0.5
                    || heightMetres > 2.8) {

                showError(
                        "Height must be between 0.5 and 2.8 metres.",
                        heightEditText
                );
                return;
            }

            double bmi = weightKg / (heightMetres * heightMetres);

            if (!Double.isFinite(bmi) || bmi <= 0) {
                showError(
                        "Unable to calculate BMI. Check your measurements.",
                        null
                );
                return;
            }

            displayResult(bmi);

        } catch (NumberFormatException exception) {

            showError("Please enter valid numeric measurements.", null);

        } catch (IllegalArgumentException exception) {

            showError(exception.getMessage(), heightEditText);
        }
    }

    /**
     * Converts the selected height format into metres.
     *
     * <p>Supported formats:</p>
     * <ul>
     *     <li>{@code cm}: 175</li>
     *     <li>{@code m}: 1.75</li>
     *     <li>{@code ft/in}: 5'9, 5 ft 9 in, or decimal feet such as 5.75</li>
     * </ul>
     *
     * @param input the raw user input
     * @param unit  the selected height unit
     * @return the height expressed in metres
     * @throws IllegalArgumentException if the input is malformed
     */
    private double convertHeightToMetres(String input, String unit) {

        if ("cm".equals(unit)) {

            return Double.parseDouble(input) / 100.0;

        } else if ("m".equals(unit)) {

            return Double.parseDouble(input);

        } else if ("ft/in".equals(unit)) {

            String normalised = input.trim()
                    .toLowerCase(Locale.ROOT)
                    .replace("feet", "'")
                    .replace("foot", "'")
                    .replace("ft", "'")
                    .replace("inches", "")
                    .replace("inch", "")
                    .replace("in", "")
                    .replace("\"", "")
                    .replace(" ", "");

            if (normalised.contains("'")) {

                String[] parts = normalised.split("'", -1);

                if (parts.length != 2
                        || parts[0].isEmpty()
                        || parts[1].isEmpty()) {

                    throw new IllegalArgumentException(
                            "Enter height as feet and inches, e.g. 5'9."
                    );
                }

                double feet  = Double.parseDouble(parts[0]);
                double inches = Double.parseDouble(parts[1]);

                if (feet < 0 || inches < 0 || inches >= 12) {
                    throw new IllegalArgumentException(
                            "Enter valid feet and inches. "
                                    + "Inches must be below 12."
                    );
                }

                return (feet * 12.0 + inches) * 0.0254;
            }

            // A bare number without a feet separator is interpreted
            // as decimal feet, e.g. 5.75 feet.
            return Double.parseDouble(normalised) * 0.3048;

        } else {

            throw new IllegalArgumentException(
                    "Please select a valid height unit."
            );
        }
    }

    // ------------------------------------------------------------------
    // Result rendering
    // ------------------------------------------------------------------

    /**
     * Determines the adult BMI category and updates the result UI.
     * Classification uses the unrounded BMI value.
     */
    private void displayResult(double bmi) {

        String category;
        String advice;
        int backgroundColor;
        int textColor;

        if (bmi < 18.5) {

            category        = "Underweight";
            advice          = "Your BMI is below the standard adult reference range.";
            backgroundColor = 0xFFDBEAFE;
            textColor       = 0xFF1D4ED8;

        } else if (bmi < 25.0) {

            category        = "Normal weight";
            advice          = "Your BMI is within the standard adult reference range.";
            backgroundColor = 0xFFDCFCE7;
            textColor       = 0xFF166534;

        } else if (bmi < 30.0) {

            category        = "Overweight";
            advice          = "Your BMI is above the standard adult reference range.";
            backgroundColor = 0xFFFEF3C7;
            textColor       = 0xFF92400E;

        } else {

            category        = "Obesity";
            advice          = "Your BMI is in the obesity screening category.";
            backgroundColor = 0xFFFEE2E2;
            textColor       = 0xFF991B1B;
        }

        bmiValueTextView.setText(
                String.format(Locale.getDefault(), "%.2f", bmi)
        );

        bmiCategoryTextView.setText(category);
        bmiCategoryTextView.setTextColor(textColor);
        bmiCategoryTextView.setBackgroundColor(backgroundColor);

        bmiAdviceTextView.setText(advice);

        resultCard.setVisibility(View.VISIBLE);
        resultCard.setBackgroundColor(0xFFFFFFFF);

        errorTextView.setVisibility(View.GONE);

        // Bring the result into view after a successful calculation.
        resultCard.requestFocus();
    }

    // ------------------------------------------------------------------
    // Error handling
    // ------------------------------------------------------------------

    /**
     * Displays a validation message and optionally marks the offending field.
     *
     * @param message the message to display
     * @param field   the field to highlight, or {@code null} for a general error
     */
    private void showError(String message, EditText field) {

        if (field != null) {
            field.setError(message);
            field.requestFocus();
        }

        errorTextView.setText(message);
        errorTextView.setVisibility(View.VISIBLE);

        resultCard.setVisibility(View.GONE);
    }

    /**
     * Clears any existing validation messages before a new calculation.
     */
    private void clearErrors() {

        weightEditText.setError(null);
        heightEditText.setError(null);

        errorTextView.setText("");
        errorTextView.setVisibility(View.GONE);

        resultCard.setVisibility(View.GONE);
    }

    // ------------------------------------------------------------------
    // Reset
    // ------------------------------------------------------------------

    /**
     * Restores the calculator to its initial state.
     */
    private void resetCalculator() {

        weightEditText.setText("");
        heightEditText.setText("");

        weightUnitSpinner.setSelection(0);
        heightUnitSpinner.setSelection(0);

        clearErrors();

        bmiValueTextView.setText("0.00");
        bmiCategoryTextView.setText("");
        bmiAdviceTextView.setText("");

        weightEditText.requestFocus();
    }
}