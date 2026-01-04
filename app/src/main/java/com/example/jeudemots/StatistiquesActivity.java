package com.example.jeudemots;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedOutputStream;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

public class StatistiquesActivity extends AppCompatActivity {

    LinearLayout container;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_statistiques);

        container = findViewById(R.id.containerStats);

        fetchStats();
        fetchClassement();
    }

    // ===================== STATS JOUEUR =====================
    private void fetchStats() {
        new Thread(() -> {
            try {
                URL url = new URL("http://10.0.2.2/jeu_du_mots/statistiques.php");
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setRequestProperty("Content-Type", "application/json");
                conn.setDoOutput(true);

                int joueurId = getSharedPreferences("UserPrefs", MODE_PRIVATE)
                        .getInt("joueur_id", 1);

                JSONObject json = new JSONObject();
                json.put("joueur_id", joueurId);

                OutputStream os = new BufferedOutputStream(conn.getOutputStream());
                os.write(json.toString().getBytes());
                os.flush();
                os.close();

                BufferedReader reader = new BufferedReader(
                        new InputStreamReader(conn.getInputStream())
                );
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) sb.append(line);
                reader.close();

                JSONObject response = new JSONObject(sb.toString());

                if (!response.optBoolean("success")) {
                    showToast(response.optString("message", "Erreur serveur"));
                    return;
                }

                runOnUiThread(() -> {
                    JSONObject stats = response.optJSONObject("stats");
                    if (stats != null) {
                        addStatCard(stats);
                    } else {
                        showToast("Aucune statistique trouvée");
                    }
                });

            } catch (Exception e) {
                e.printStackTrace();
                showToast("Erreur récupération statistiques");
            }
        }).start();
    }

    // ===================== CLASSEMENT =====================
    private void fetchClassement() {
        new Thread(() -> {
            try {
                URL url = new URL("http://10.0.2.2/jeu_du_mots/classement.php");
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");

                BufferedReader reader = new BufferedReader(
                        new InputStreamReader(conn.getInputStream())
                );
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) sb.append(line);
                reader.close();

                JSONObject response = new JSONObject(sb.toString());
                if (!response.optBoolean("success")) return;

                runOnUiThread(() -> addClassementCard(response));

            } catch (Exception e) {
                e.printStackTrace();
                showToast("Erreur récupération classement");
            }
        }).start();
    }

    // ===================== UI STATS =====================
    private void addStatCard(JSONObject stats) {
        LinearLayout card = createCard("#e4b387");

        TextView title = createTitle("📊 Mes Statistiques");
        card.addView(title);

        // Utiliser pseudo + nom complet
        String pseudo = stats.optString("pseudo", "Joueur inconnu");
        String nomComplet = stats.optString("nom_complet", "");
        TextView joueur = createText(
                pseudo + (nomComplet.isEmpty() ? "" : " (" + nomComplet + ")"),
                "#1E3C72", 18, Gravity.CENTER_HORIZONTAL
        );
        card.addView(joueur);

        String[] labels = {
                "Parties jouées",
                "Parties gagnées",
                "Score total",
                "Meilleur score"
        };

        int[] values = {
                stats.optInt("parties_jouees"),
                stats.optInt("parties_gagnees"),
                stats.optInt("score_total"),
                stats.optInt("meilleur_score")
        };

        for (int i = 0; i < labels.length; i++) {
            card.addView(createRow(labels[i], values[i]));
        }

        container.addView(card);
    }

    // ===================== UI CLASSEMENT =====================
    private void addClassementCard(JSONObject response) {
        LinearLayout card = createCard("#1E3C72");

        TextView title = createTitle("🏆 Classement (Top 5)");
        title.setTextColor(Color.WHITE);
        card.addView(title);

        JSONArray classement = response.optJSONArray("classement");
        if (classement == null) return;

        int joueurId = getSharedPreferences("UserPrefs", MODE_PRIVATE)
                .getInt("joueur_id", 1);

        for (int i = 0; i < Math.min(5, classement.length()); i++) {
            JSONObject j = classement.optJSONObject(i);

            TextView row = new TextView(this);
            // Afficher le pseudo du joueur au lieu de "Joueur #0"
            row.setText(
                    " #" + j.optInt("rang") +
                            "  " + j.optString("nom", "Joueur") +
                            "  •  " + j.optInt("score_total") + " pts"
            );
            row.setTextSize(16);
            row.setPadding(0, 8, 0, 8);
            row.setTextColor(
                    j.optInt("joueur_id") == joueurId
                            ? Color.parseColor("#FFD700")
                            : Color.WHITE
            );

            card.addView(row);
        }

        container.addView(card);
    }

    // ===================== UI HELPERS =====================
    private LinearLayout createCard(String color) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(24, 24, 24, 24);

        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.parseColor(color));
        bg.setCornerRadius(24);
        card.setBackground(bg);

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        params.setMargins(0, 24, 0, 24);
        card.setLayoutParams(params);

        return card;
    }

    private TextView createTitle(String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(22);
        tv.setGravity(Gravity.CENTER_HORIZONTAL);
        tv.setPadding(0, 0, 0, 16);
        return tv;
    }

    private TextView createText(String text, String color, int size, int gravity) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextColor(Color.parseColor(color));
        tv.setTextSize(size);
        tv.setGravity(gravity);
        tv.setPadding(0, 8, 0, 8);
        return tv;
    }

    private LinearLayout createRow(String label, int value) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);

        TextView l = new TextView(this);
        l.setText(label);
        l.setTextColor(Color.WHITE);
        l.setLayoutParams(new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1));

        TextView v = new TextView(this);
        v.setText(String.valueOf(value));
        v.setTextColor(Color.parseColor("#FFD700"));
        v.setGravity(Gravity.END);
        v.setLayoutParams(new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1));

        row.addView(l);
        row.addView(v);
        return row;
    }

    private void showToast(String msg) {
        runOnUiThread(() ->
                Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
        );
    }
}
