package com.example.mcfetchrest;

import android.os.AsyncTask;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.mcfetchrest.databinding.ActivityMainBinding;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;
    private FetchJsonTask fetchTask;

    // Default mock API URL
    private static final String DEFAULT_API_URL = "https://mocki.io/v1/d4b7e56d-8ed7-43f5-9598-b00f2700581e";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Initialize View Binding
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        View view = binding.getRoot();
        setContentView(view);

        // Pre-fill with default URL
        binding.urlEditText.setText(DEFAULT_API_URL);

        // Set click listener for parse button
        binding.btnParse.setOnClickListener(v -> fetchAndParseJSON());
    }


    private void fetchAndParseJSON() {
        String url = binding.urlEditText.getText().toString().trim();

        if (url.isEmpty()) {
            Toast.makeText(this, "Please enter a URL",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        // Add https:// if not present
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            url = "https://" + url;
        }

        // Cancel any previous task
        if (fetchTask != null) {
            fetchTask.cancel(true);
        }

        // Start new fetch task
        fetchTask = new FetchJsonTask();
        fetchTask.execute(url);
    }

    private class FetchJsonTask extends AsyncTask<String, Void, String> {

        @Override
        protected void onPreExecute() {
            super.onPreExecute();
            binding.dataContainer.removeAllViews();

            TextView loadingText = new TextView(MainActivity.this);
            loadingText.setText("Fetching data...");
            loadingText.setTextSize(16);
            binding.dataContainer.addView(loadingText);

            binding.btnParse.setEnabled(false);
        }

        @Override
        protected String doInBackground(String... urls) {
            try {
                URL url = new URL(urls[0]);
                HttpURLConnection connection = (HttpURLConnection)
                        url.openConnection();
                connection.setRequestMethod("GET");
                connection.setConnectTimeout(5000);
                connection.setReadTimeout(5000);
                connection.setRequestProperty("User-Agent", "Mozilla/5.0");


                int responseCode = connection.getResponseCode();
                if (responseCode == HttpURLConnection.HTTP_OK) {
                    BufferedReader reader = new BufferedReader(
                            new InputStreamReader(connection.getInputStream())
                    );
                    StringBuilder jsonContent = new StringBuilder();
                    String line;

                    while ((line = reader.readLine()) != null) {
                        if (isCancelled()) {
                            break;
                        }
                        jsonContent.append(line);
                    }

                    reader.close();
                    connection.disconnect();
                    return jsonContent.toString();
                } else {
                    connection.disconnect();
                    return "Error: HTTP " + responseCode;
                }

            } catch (Exception e) {
                return "Error: " + e.getMessage();
            }
        }

        @Override
        protected void onPostExecute(String result) {
            super.onPostExecute(result);
            binding.btnParse.setEnabled(true);

            if (result != null && !result.isEmpty() &&
                    !result.startsWith("Error")) {
                parseJSON(result);
            } else {
                binding.dataContainer.removeAllViews();
                TextView errorText = new TextView(MainActivity.this);
                errorText.setText("Failed to fetch data: " + result);
                errorText.setTextSize(14);
                errorText.setTextColor(getResources().getColor(android.R.color.holo_red_dark));
                binding.dataContainer.addView(errorText);
                Toast.makeText(MainActivity.this, "Fetch failed", Toast.LENGTH_SHORT).show();
            }
        }


        @Override
        protected void onCancelled() {
            super.onCancelled();
            binding.btnParse.setEnabled(true);
        }
    }

    private void parseJSON(String jsonString) {
        try {
            binding.dataContainer.removeAllViews();
            JSONArray jsonArray = new JSONArray(jsonString);

            for (int i = 0; i < jsonArray.length(); i++) {
                JSONObject employee = jsonArray.getJSONObject(i);

                // Extract employee data
                int employeeId = employee.getInt("employeeId");
                String firstName = employee.getString("firstName");
                String lastName = employee.getString("lastName");
                String email = employee.getString("email");
                String hireDate = employee.getString("hireDate");

                // Create container for each employee
                LinearLayout employeeContainer = new LinearLayout(this);
                employeeContainer.setOrientation(LinearLayout.VERTICAL);
                employeeContainer.setPadding(10, 10, 10, 10);

                // Employee ID
                TextView idText = new TextView(this);
                idText.setText("Employee ID: " + employeeId);
                idText.setTextSize(16);
                idText.setTypeface(null, android.graphics.Typeface.BOLD);
                employeeContainer.addView(idText);

                // Name
                TextView nameText = new TextView(this);
                nameText.setText("Name: " + firstName + " " + lastName);
                nameText.setTextSize(14);
                nameText.setPadding(0, 8, 0, 0);
                employeeContainer.addView(nameText);

                // Email
                TextView emailText = new TextView(this);
                emailText.setText("Email: " + email);
                emailText.setTextSize(14);
                emailText.setPadding(0, 8, 0, 0);
                employeeContainer.addView(emailText);


                // Hire Date
                TextView dateText = new TextView(this);
                dateText.setText("Hire Date: " + hireDate);
                dateText.setTextSize(14);
                dateText.setPadding(0, 8, 0, 0);
                employeeContainer.addView(dateText);

                // Add separator
                TextView separator = new TextView(this);
                separator.setText("─────────────────────────");
                separator.setTextSize(12);
                separator.setPadding(0, 12, 0, 0);
                employeeContainer.addView(separator);

                binding.dataContainer.addView(employeeContainer);
            }

            Toast.makeText(this, "Parsed " + jsonArray.length() + " employees",
                    Toast.LENGTH_SHORT).show();

        } catch (JSONException e) {
            e.printStackTrace();
            binding.dataContainer.removeAllViews();

            TextView errorText = new TextView(this);
            errorText.setText("JSON Parse Error: " + e.getMessage());
            errorText.setTextSize(14);
            errorText.setTextColor(getResources().getColor(android.R.color.holo_red_dark));
            binding.dataContainer.addView(errorText);

            Toast.makeText(this, "Parse error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (fetchTask != null && !fetchTask.isCancelled()) {
            fetchTask.cancel(true);
        }
    }
}