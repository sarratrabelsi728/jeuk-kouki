package com.example.jeudemots;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

public class score extends AppCompatActivity {

    private TextView textScores;
    private SharedPreferences sharedPreferences;
    private Button btnStatistiques;

    private static final String URL_GET_SCORES =
            "http://10.0.2.2/jeu_du_mots/get_scores.php";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_score);

        textScores = findViewById(R.id.textScores);
        sharedPreferences = getSharedPreferences("UserPrefs", MODE_PRIVATE);

        // Bouton pour aller à StatistiqueActivity
        btnStatistiques.setOnClickListener(v -> {
            Intent intent = new Intent(score.this, StatistiquesActivity.class);
            startActivity(intent);
        });

        int joueurId = sharedPreferences.getInt("joueur_id", 0);

        if (joueurId == 0) {
            Toast.makeText(this, "Utilisateur non connecté", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        chargerScores(joueurId);
    }

    private void chargerScores(int joueurId) {
        new Thread(() -> {
            try {
                JSONObject json = new JSONObject();
                json.put("joueur_id", joueurId);

                URL url = new URL(URL_GET_SCORES);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setRequestProperty("Content-Type", "application/json");
                conn.setDoOutput(true);

                OutputStream os = conn.getOutputStream();
                os.write(json.toString().getBytes());
                os.close();

                BufferedReader br = new BufferedReader(
                        new InputStreamReader(conn.getInputStream())
                );

                StringBuilder response = new StringBuilder();
                String line;
                while ((line = br.readLine()) != null) {
                    response.append(line);
                }

                br.close();
                conn.disconnect();

                JSONObject jsonResponse = new JSONObject(response.toString());

                if (!jsonResponse.getBoolean("success")) {
                    runOnUiThread(() ->
                            Toast.makeText(this, "Erreur serveur", Toast.LENGTH_SHORT).show());
                    return;
                }

                JSONArray scores = jsonResponse.getJSONArray("scores");
                StringBuilder affichage = new StringBuilder();

                for (int i = 0; i < scores.length(); i++) {
                    JSONObject s = scores.getJSONObject(i);

                    affichage.append("🏆 Score : ").append(s.getInt("score")).append("\n")
                            .append("🧩 Mot : ").append(s.getString("mot_trouve")).append("\n")
                            .append("📅 Date : ").append(s.getString("date_partie")).append("\n")
                            .append("--------------------------------\n\n");
                }

                runOnUiThread(() -> textScores.setText(affichage.toString()));

            } catch (Exception e) {
                e.printStackTrace();
                runOnUiThread(() ->
                        Toast.makeText(this, "Erreur de connexion", Toast.LENGTH_SHORT).show());
            }
        }).start();
    }
}
