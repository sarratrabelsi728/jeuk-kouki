package com.example.jeudemots;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

public class CreerRoomActivity extends AppCompatActivity {

    private TextView txtCode, txtInfo;
    private Button btnCommencer;
    private Handler handler = new Handler();

    private int joueurId;
    private int partieId;
    private String codeRoom;
    private boolean gameStarted = false;

    private static final String URL_CREER_ROOM = "http://10.0.2.2/jeu_du_mots/creer_room.php";
    private static final String URL_VERIFIER_ROOM = "http://10.0.2.2/jeu_du_mots/verifier_room.php";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_creer_room);

        txtCode = findViewById(R.id.txtCode);
        txtInfo = findViewById(R.id.txtInfo);
        btnCommencer = findViewById(R.id.btnCommencer);

        SharedPreferences prefs = getSharedPreferences("UserPrefs", MODE_PRIVATE);
        joueurId = prefs.getInt("joueur_id", 1);

        btnCommencer.setEnabled(false); // désactivé tant que room pas complète
        btnCommencer.setOnClickListener(v -> lancerJeu());

        creerRoom();
    }

    @SuppressLint("SetTextI18n")
    private void creerRoom() {
        new Thread(() -> {
            try {
                // Générer un code aléatoire à 6 chiffres
                codeRoom = String.format("%06d", (int) (Math.random() * 1000000));

                JSONObject data = new JSONObject();
                data.put("joueur_id", joueurId);
                data.put("code_room", codeRoom); // peut être optionnel côté serveur

                URL url = new URL(URL_CREER_ROOM);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
                conn.setDoOutput(true);
                conn.setDoInput(true);

                // Envoyer les données JSON
                OutputStream os = conn.getOutputStream();
                os.write(data.toString().getBytes("UTF-8"));
                os.flush();
                os.close();

                int responseCode = conn.getResponseCode();
                System.out.println("Response Code: " + responseCode);

                BufferedReader br;
                if (responseCode == HttpURLConnection.HTTP_OK) {
                    br = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                } else {
                    br = new BufferedReader(new InputStreamReader(conn.getErrorStream()));
                }

                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = br.readLine()) != null) {
                    sb.append(line);
                }
                br.close();

                System.out.println("Server response: " + sb.toString());

                JSONObject json = new JSONObject(sb.toString());

                if (json.getBoolean("success")) {
                    partieId = json.getInt("room_id"); // le PHP renvoie "room_id"

                    runOnUiThread(() -> {
                        try {
                            txtCode.setText("Code room : " + json.getString("code_room"));
                        } catch (JSONException e) {
                            throw new RuntimeException(e);
                        }
                        Toast.makeText(this, "Partagez ce code pour que les autres rejoignent", Toast.LENGTH_LONG).show();
                        startPolling(); // Vérifie le nombre de joueurs
                    });
                } else {
                    String msg = json.has("message") ? json.getString("message") : "Erreur création room";
                    runOnUiThread(() ->
                            Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
                    );
                }

            } catch (Exception e) {
                e.printStackTrace();
                runOnUiThread(() ->
                        Toast.makeText(this, "Erreur serveur : " + e.getMessage(), Toast.LENGTH_LONG).show()
                );
            }
        }).start();
    }



    private void startPolling() {
        handler.postDelayed(new Runnable() {
            @Override
            public void run() {
                if (gameStarted) return;
                verifierRoom();
                handler.postDelayed(this, 2000);
            }
        }, 2000);
    }

    private void verifierRoom() {
        new Thread(() -> {
            try {
                URL url = new URL(URL_VERIFIER_ROOM + "?partie_id=" + partieId);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");

                BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                JSONObject json = new JSONObject(br.readLine());

                if (json.getBoolean("success") && json.getInt("nb_participants") >= 2) { // 2 joueurs minimum
                    gameStarted = true;
                    runOnUiThread(() -> {
                        txtInfo.setText("La room est complète ! Vous pouvez commencer.");
                        btnCommencer.setEnabled(true);
                    });
                }

            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }

    private void lancerJeu() {
        Intent intent = new Intent(CreerRoomActivity.this, GameCompetitionActivity.class);
        intent.putExtra("partie_id", partieId);
        intent.putExtra("joueur_id", joueurId);
        startActivity(intent);
        finish();
    }
}
