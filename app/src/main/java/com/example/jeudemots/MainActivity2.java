package com.example.jeudemots;

import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class MainActivity2 extends AppCompatActivity {

    private EditText lettre1, lettre2, lettre3, lettre4, lettre5, lettre6, lettre7, lettre8, lettre9;
    private EditText[] allLetters;
    private boolean[] correctLetters;
    private String secretWord;
    private TextView textResult, T, V, timerText;
    private Button valider;
    private ImageView erreur1, erreur2, erreur3, cow, bulls, timer, retour;
    private int attempts = 3;
    private int attemptsVT = 3;
    private EditText score;
    private int totalScore = 0;
    private boolean isVacheTaureauMode = false;

    private CountDownTimer countDownTimer;
    private SharedPreferences sharedPreferences;
    private static final String URL_SAVE_SCORE = "http://10.0.2.2/jeu_du_mots/save_score.php";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main2);

        // SharedPreferences
        sharedPreferences = getSharedPreferences("UserPrefs", MODE_PRIVATE);

        // Liaison layout
        lettre1 = findViewById(R.id.editTextText2);
        lettre2 = findViewById(R.id.editTextText3);
        lettre3 = findViewById(R.id.editTextText4);
        lettre4 = findViewById(R.id.editTextText5);
        lettre5 = findViewById(R.id.editTextText6);
        lettre6 = findViewById(R.id.editTextText7);
        lettre7 = findViewById(R.id.editTextText8);
        lettre8 = findViewById(R.id.editTextText9);
        lettre9 = findViewById(R.id.editTextText10);
        retour = findViewById(R.id.imageButton7);
        textResult = findViewById(R.id.editTextText);
        valider = findViewById(R.id.Valider);
        score = findViewById(R.id.editTextNumber);
        erreur1 = findViewById(R.id.imageButton4);
        erreur2 = findViewById(R.id.imageButton3);
        erreur3 = findViewById(R.id.imageButton6);
        cow = findViewById(R.id.imageButton);
        bulls = findViewById(R.id.imageButton2);
        V = findViewById(R.id.editTextNumber3);
        T = findViewById(R.id.editTextNumber2);
        timerText = findViewById(R.id.editTextTime);
        timer = findViewById(R.id.imageView2);

        allLetters = new EditText[]{lettre1, lettre2, lettre3, lettre4, lettre5, lettre6, lettre7, lettre8, lettre9};

        // Initialisation
        score.setText("0");
        erreur1.setVisibility(View.GONE);
        erreur2.setVisibility(View.GONE);
        erreur3.setVisibility(View.GONE);
        cow.setVisibility(View.GONE);
        bulls.setVisibility(View.GONE);
        timer.setVisibility(View.GONE);

        retour.setOnClickListener(v -> finish());

        // Choisir le mot secret
        secretWord = ChooseRandomWord();
        if (secretWord == null) {
            textResult.setText("Erreur de chargement du fichier de mots !");
            return;
        }

        correctLetters = new boolean[secretWord.length()];
        showRequiredFields(secretWord.length());
        afficherMessageJeu();

        valider.setOnClickListener(v -> verifierMotNormal());
    }

    private void showRequiredFields(int wordLength) {
        for (int i = 0; i < allLetters.length; i++) {
            allLetters[i].setVisibility(i < wordLength ? View.VISIBLE : View.GONE);
        }
    }

    private String getGuessedWord() {
        StringBuilder guess = new StringBuilder();
        for (int i = 0; i < secretWord.length(); i++) {
            guess.append(allLetters[i].getText().toString().trim());
        }
        return guess.toString();
    }

    private void checkCorrectLetters() {
        String guess = getGuessedWord().toUpperCase();
        String secret = secretWord.toUpperCase();
        boolean hasNewCorrectLetter = false;

        for (int i = 0; i < secret.length(); i++) {
            if (i < guess.length() && guess.charAt(i) == secret.charAt(i)) {
                if (!correctLetters[i]) {
                    // Nouvelle lettre correcte trouvée
                    correctLetters[i] = true;
                    hasNewCorrectLetter = true;
                    // Vert plus foncé et visible
                    allLetters[i].setTextColor(Color.rgb(0, 128, 0));
                    allLetters[i].setEnabled(false);

                    // Calculer le score uniquement en mode normal
                    if (!isVacheTaureauMode) {
                        totalScore += 10;
                        score.setText(String.valueOf(totalScore));
                    }
                }
            }
        }
    }

    private boolean isWordComplete() {
        for (boolean b : correctLetters) if (!b) return false;
        return true;
    }

    private void clearIncorrectFields() {
        for (int i = 0; i < secretWord.length(); i++) {
            if (!correctLetters[i]) {
                allLetters[i].setText("");
                allLetters[i].setTextColor(Color.BLACK);
            }
        }
    }

    private void updateErrorImages(int remainingAttempts) {
        erreur1.setVisibility(View.GONE);
        erreur2.setVisibility(View.GONE);
        erreur3.setVisibility(View.GONE);

        if (remainingAttempts == 2) {
            erreur1.setVisibility(View.VISIBLE);
        } else if (remainingAttempts == 1) {
            erreur1.setVisibility(View.VISIBLE);
            erreur2.setVisibility(View.VISIBLE);
        } else if (remainingAttempts == 0) {
            erreur1.setVisibility(View.VISIBLE);
            erreur2.setVisibility(View.VISIBLE);
            erreur3.setVisibility(View.VISIBLE);
        }
    }

    private void verifierMotNormal() {
        String guess = getGuessedWord().trim();
        if (guess.length() != secretWord.length()) {
            Toast.makeText(this, "Entrez exactement " + secretWord.length() + " lettres.", Toast.LENGTH_SHORT).show();
            return;
        }

        stopTimer();
        checkCorrectLetters();

        if (isWordComplete() || guess.equalsIgnoreCase(secretWord)) {
            // Le joueur a gagné
            afficherMessageVictoire();
            return;
        }

        clearIncorrectFields();
        attempts--;
        updateErrorImages(attempts);

        if (attempts > 0) {
            textResult.setText("Mot incorrect. Il vous reste " + attempts + " tentative(s).");
            startNewAttemptTimer();
        } else {
            passerModeVacheTaureau();
        }
    }

    private void passerModeVacheTaureau() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Advanced mode ");
        builder.setMessage("Vous avez épuisé vos 3 tentatives.\nMode Advanced mode activé !");
        builder.setPositiveButton("OK", (dialog, which) -> {
            dialog.dismiss();
            isVacheTaureauMode = true;
            cow.setVisibility(View.VISIBLE);
            bulls.setVisibility(View.VISIBLE);
            attemptsVT = 3;
            T.setText("0");
            V.setText("0");
            valider.setOnClickListener(btn -> jouerVacheTaureau());
            startNewAttemptTimer();
        });
        builder.setCancelable(false);
        builder.show();
    }

    private void VacheTaureau() {
        int taureau = 0, vachePoints = 0;
        String guess = getGuessedWord().trim().toUpperCase();
        String secret = secretWord.toUpperCase();

        if (guess.length() != secret.length()) return;

        ArrayList<Character> secretRemaining = new ArrayList<>();
        ArrayList<Character> guessRemaining = new ArrayList<>();

        for (int i = 0; i < secret.length(); i++) {
            if (guess.charAt(i) == secret.charAt(i)) {
                // Seulement ajouter des points si ce n'est pas déjà correct
                if (!correctLetters[i]) {
                    taureau += 10;
                }
            } else {
                secretRemaining.add(secret.charAt(i));
                guessRemaining.add(guess.charAt(i));
            }
        }

        for (char g : guessRemaining) {
            if (secretRemaining.contains(g)) {
                vachePoints += 10;
                secretRemaining.remove((Character) g);
            }
        }

        // Ajouter seulement les nouveaux points au score
        int nouveauxPoints = taureau + vachePoints;
        totalScore += nouveauxPoints;

        T.setText(String.valueOf(taureau));
        V.setText(String.valueOf(vachePoints));
        score.setText(String.valueOf(totalScore));
    }

    private void jouerVacheTaureau() {
        String guess = getGuessedWord().trim();
        if (guess.length() != secretWord.length()) {
            Toast.makeText(this, "Entrez exactement " + secretWord.length() + " lettres.", Toast.LENGTH_SHORT).show();
            return;
        }

        stopTimer();
        checkCorrectLetters();

        if (isWordComplete() || guess.equalsIgnoreCase(secretWord)) {
            VacheTaureau();
            afficherMessageVictoire();
            return;
        }

        VacheTaureau();
        attemptsVT--;
        updateErrorImages(attemptsVT);
        clearIncorrectFields();

        if (attemptsVT > 0) {
            textResult.setText("Mot incorrect. Il vous reste " + attemptsVT + " tentative(s).");
            startNewAttemptTimer();
        } else {
            textResult.setText("Vous n'avez plus de tentatives.");
            afficherFinJeu();
        }
    }

    private void afficherMessageVictoire() {
        stopTimer();

        String modeJeu = isVacheTaureauMode ? "advanced mode" : "Normal";
        String message = "🎉 Bravo ! Vous avez trouvé le mot ! 🎉\n\n" +
                "✨ Mot trouvé : " + secretWord.toUpperCase() + "\n" +
                "🎮 Mode : " + modeJeu + "\n" +
                "⭐ Score final : " + totalScore + " points\n\n" +
                "🏆 Excellent travail ! 🏆";

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("🎊 FÉLICITATIONS ! 🎊");
        builder.setMessage(message);
        builder.setPositiveButton("Terminer", (dialog, which) -> {
            dialog.dismiss();
            envoyerScoreAuServeur(totalScore, true);
            valider.setEnabled(false);
        });
        builder.setCancelable(false);
        builder.show();
    }

    private void afficherFinJeu() {
        envoyerScoreAuServeur(totalScore, isWordComplete());
        AlertDialog.Builder b = new AlertDialog.Builder(this);
        b.setTitle("❌ Fin du jeu");
        b.setMessage("Le mot secret était : " + secretWord.toUpperCase() + "\n\n" +
                "Score final : " + totalScore + " points\n\n" +
                "Réessayez pour faire mieux ! 💪");
        b.setPositiveButton("OK", (d, w) -> valider.setEnabled(false));
        b.setCancelable(false);
        b.show();
    }

    private void envoyerScoreAuServeur(int score, boolean partieGagnee) {
        int joueurId = sharedPreferences.getInt("joueur_id", 0);
        if (joueurId == 0) return;

        new Thread(() -> {
            try {
                JSONObject jsonData = new JSONObject();
                jsonData.put("joueur_id", joueurId);
                jsonData.put("score", score);
                jsonData.put("partie_gagnee", partieGagnee);
                jsonData.put("mot_trouve", secretWord);
                jsonData.put("tentatives", isVacheTaureauMode ? attemptsVT : attempts);
                jsonData.put("mode_jeu", isVacheTaureauMode ? "vache-taureau" : "normal");

                URL url = new URL(URL_SAVE_SCORE);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setRequestProperty("Content-Type", "application/json");
                conn.setDoOutput(true);

                OutputStream os = conn.getOutputStream();
                os.write(jsonData.toString().getBytes());
                os.close();

                BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                StringBuilder response = new StringBuilder();
                String line;
                while ((line = br.readLine()) != null) response.append(line);
                br.close();
                conn.disconnect();

                JSONObject jsonResponse = new JSONObject(response.toString());
                boolean success = jsonResponse.getBoolean("success");

                runOnUiThread(() -> {
                    if (success) Toast.makeText(MainActivity2.this, "Score enregistré : " + score, Toast.LENGTH_SHORT).show();
                    else Toast.makeText(MainActivity2.this, "Erreur lors de l'enregistrement", Toast.LENGTH_SHORT).show();
                });

            } catch (Exception e) {
                e.printStackTrace();
                runOnUiThread(() -> Toast.makeText(MainActivity2.this, "Erreur serveur", Toast.LENGTH_SHORT).show());
            }
        }).start();
    }

    private void startNewAttemptTimer() {
        stopTimer();
        timer.setVisibility(View.VISIBLE);

        countDownTimer = new CountDownTimer(30000, 1000) {
            public void onTick(long millisUntilFinished) {
                timerText.setText((millisUntilFinished / 1000) + "s");
            }

            public void onFinish() {
                timerText.setText("0s");
                if (!isVacheTaureauMode) {
                    attempts--;
                    updateErrorImages(attempts);
                    if (attempts > 0) startNewAttemptTimer();
                    else passerModeVacheTaureau();
                } else {
                    attemptsVT--;
                    updateErrorImages(attemptsVT);
                    if (attemptsVT > 0) startNewAttemptTimer();
                    else afficherFinJeu();
                }
            }
        }.start();
    }

    private void stopTimer() {
        if (countDownTimer != null) {
            countDownTimer.cancel();
            countDownTimer = null;
        }
    }

    private String ChooseRandomWord() {
        List<String> words = new ArrayList<>();
        try {
            InputStream inputstream = getResources().openRawResource(R.raw.mots);
            BufferedReader reader = new BufferedReader(new InputStreamReader(inputstream));
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (!line.isEmpty()) words.add(line);
            }
            reader.close();
            if (words.isEmpty()) return null;
            return words.get(new Random().nextInt(words.size()));
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    private void afficherMessageJeu() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("🎮 Bienvenue dans le jeu !");
        builder.setMessage("Le but du jeu est de deviner le mot caché.\n\n" +
                "📝 Ce mot contient : " + secretWord.length() + " lettres\n" +
                "🎯 Vous avez 3 tentatives\n" +
                "⏱️ Chaque tentative dure 30 secondes\n" +
                "⭐ Chaque lettre correcte = 10 points\n\n" +
                "Bonne chance ! 🍀");
        builder.setPositiveButton("Commencer", (dialog, which) -> {
            dialog.dismiss();
            startNewAttemptTimer();
        });
        builder.setCancelable(false);
        builder.show();
    }
}