package com.example.jeudemots;

import android.graphics.Color;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import android.content.SharedPreferences;

public class GameCompetitionActivity extends AppCompatActivity {

    // 9 letter fields
    private EditText[] lettres;

    private boolean[] correctLetters;
    private String secretWord;
    private EditText editTextNumber;  // Score
    private EditText editTextTime;    // Timer
    private Button valider;
    private CountDownTimer countDownTimer;

    private int attempts = 3;
    private int totalScore = 0;
    private int joueurId, partieId;
    private SharedPreferences prefs;

    private static final String URL_GET_WORD = "http://10.0.2.2/jeu_du_mots/get_word_room.php";
    private static final String URL_SAVE_SCORE = "http://10.0.2.2/jeu_du_mots/save_score.php";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_game_competition);

        prefs = getSharedPreferences("UserPrefs", MODE_PRIVATE);
        joueurId = prefs.getInt("joueur_id", 1);
        partieId = getIntent().getIntExtra("partie_id", 0);

        // Map EditTexts from XML
        lettres = new EditText[]{
                findViewById(R.id.editTextText2),
                findViewById(R.id.editTextText3),
                findViewById(R.id.editTextText4),
                findViewById(R.id.editTextText5),
                findViewById(R.id.editTextText6),
                findViewById(R.id.editTextText7),
                findViewById(R.id.editTextText8),
                findViewById(R.id.editTextText9),
                findViewById(R.id.editTextText10)
        };

        editTextNumber = findViewById(R.id.editTextNumber); // Score
        editTextTime = findViewById(R.id.editTextTime);     // Timer
        valider = findViewById(R.id.Valider);

        valider.setOnClickListener(v -> verifierMot());

        fetchSecretWord();
    }

    private void fetchSecretWord() {
        new Thread(() -> {
            try {
                URL url = new URL(URL_GET_WORD + "?partie_id=" + partieId);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");

                BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                JSONObject json = new JSONObject(br.readLine());

                if (json.getBoolean("success")) {
                    secretWord = json.getString("mot_secret").toUpperCase();
                    correctLetters = new boolean[secretWord.length()];

                    runOnUiThread(() -> showRequiredFields());
                    startTimer();
                } else {
                    runOnUiThread(() -> Toast.makeText(this, "Erreur récupération mot secret", Toast.LENGTH_LONG).show());
                }

            } catch (Exception e) {
                e.printStackTrace();
                runOnUiThread(() -> Toast.makeText(this, "Erreur serveur", Toast.LENGTH_LONG).show());
            }
        }).start();
    }

    private void showRequiredFields() {
        // Only show EditTexts for the length of the secret word
        for (int i = 0; i < lettres.length; i++) {
            lettres[i].setVisibility(i < secretWord.length() ? EditText.VISIBLE : EditText.GONE);
        }
    }

    private String getGuessedWord() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < secretWord.length(); i++) {
            sb.append(lettres[i].getText().toString().trim().toUpperCase());
        }
        return sb.toString();
    }

    private void checkCorrectLetters() {
        String guess = getGuessedWord();
        for (int i = 0; i < secretWord.length(); i++) {
            if (guess.charAt(i) == secretWord.charAt(i)) {
                correctLetters[i] = true;
                lettres[i].setTextColor(Color.GREEN);
                lettres[i].setEnabled(false);
            }
        }
    }

    private boolean isWordComplete() {
        for (boolean b : correctLetters) if (!b) return false;
        return true;
    }

    private void verifierMot() {
        String guess = getGuessedWord();

        if (guess.length() != secretWord.length()) {
            Toast.makeText(this, "Entrez exactement " + secretWord.length() + " lettres.", Toast.LENGTH_SHORT).show();
            return;
        }

        checkCorrectLetters();

        if (isWordComplete() || guess.equalsIgnoreCase(secretWord)) {
            totalScore += secretWord.length() * 10;
            editTextNumber.setText(String.valueOf(totalScore));
            stopTimer();
            afficherVictoire();
        } else {
            attempts--;
            if (attempts > 0) {
                Toast.makeText(this, "Mot incorrect. Il vous reste " + attempts + " tentative(s).", Toast.LENGTH_SHORT).show();
                clearIncorrectFields();
            } else {
                Toast.makeText(this, "Vous n'avez plus de tentatives.", Toast.LENGTH_SHORT).show();
                stopTimer();
                afficherFinJeu();
            }
        }
    }

    private void clearIncorrectFields() {
        for (int i = 0; i < secretWord.length(); i++) {
            if (!correctLetters[i]) lettres[i].setText("");
        }
    }

    private void startTimer() {
        countDownTimer = new CountDownTimer(60000, 1000) {
            public void onTick(long millisUntilFinished) {
                editTextTime.setText((millisUntilFinished / 1000) + "s");
            }

            public void onFinish() {
                Toast.makeText(GameCompetitionActivity.this, "Temps écoulé !", Toast.LENGTH_SHORT).show();
                afficherFinJeu();
            }
        }.start();
    }

    private void stopTimer() {
        if (countDownTimer != null) {
            countDownTimer.cancel();
            countDownTimer = null;
        }
    }

    private void afficherVictoire() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("🎉 BRAVO ! 🎉");
        builder.setMessage("Vous avez trouvé le mot !\nScore : " + totalScore);
        builder.setPositiveButton("OK", (dialog, which) -> envoyerScoreAuServeur());
        builder.setCancelable(false);
        builder.show();
    }

    private void afficherFinJeu() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Fin du jeu");
        builder.setMessage("Le mot secret était : " + secretWord + "\nScore : " + totalScore);
        builder.setPositiveButton("OK", (dialog, which) -> envoyerScoreAuServeur());
        builder.setCancelable(false);
        builder.show();
    }

    private void envoyerScoreAuServeur() {
        new Thread(() -> {
            try {
                JSONObject json = new JSONObject();
                json.put("joueur_id", joueurId);
                json.put("score", totalScore);
                json.put("partie_id", partieId);
                json.put("mot_trouve", secretWord);

                URL url = new URL(URL_SAVE_SCORE);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setRequestProperty("Content-Type","application/json");
                conn.setDoOutput(true);

                OutputStream os = conn.getOutputStream();
                os.write(json.toString().getBytes());
                os.close();

                BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                JSONObject response = new JSONObject(br.readLine());
                br.close();
                conn.disconnect();

                boolean success = response.getBoolean("success");
                runOnUiThread(() -> {
                    if(success) Toast.makeText(GameCompetitionActivity.this,"Score enregistré", Toast.LENGTH_SHORT).show();
                    else Toast.makeText(GameCompetitionActivity.this,"Erreur serveur", Toast.LENGTH_SHORT).show();
                });

            } catch(Exception e){
                e.printStackTrace();
                runOnUiThread(() -> Toast.makeText(GameCompetitionActivity.this,"Erreur serveur", Toast.LENGTH_SHORT).show());
            }
        }).start();
    }

    // Retour button
    public void retour(View view){
        finish(); // Retour à l'activité précédente
    }
}
