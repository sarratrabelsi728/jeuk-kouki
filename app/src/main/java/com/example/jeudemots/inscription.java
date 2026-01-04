package com.example.jeudemots;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

public class inscription extends AppCompatActivity {

    private EditText editTextNom, editTextPseudo, editTextEmail, editTextPassword;
    private Button buttonInscrire;
    private TextView textViewConnexion;
    private ImageButton imageButtonRetour;
    private SharedPreferences sharedPreferences;
    private static final String URL_INSCRIPTION = "http://10.0.2.2/jeu_du_mots/inscription.php";
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_inscription);

        // Initialisation des vues
        editTextNom = findViewById(R.id.editTextNom);
        editTextPseudo = findViewById(R.id.editTextPseudo);
        editTextEmail = findViewById(R.id.editTextEmail);
        editTextPassword = findViewById(R.id.editTextPassword);
        buttonInscrire = findViewById(R.id.buttonInscrire);
        textViewConnexion = findViewById(R.id.textViewConnexion);
        imageButtonRetour = findViewById(R.id.imageButtonRetour);

        // SharedPreferences pour stocker les infos localement
        sharedPreferences = getSharedPreferences("UserPrefs", MODE_PRIVATE);

        // Bouton S'inscrire
        buttonInscrire.setOnClickListener(v -> inscrireJoueur());

        // Lien vers la page de connexion
        textViewConnexion.setOnClickListener(v -> {
            Intent intent = new Intent(inscription.this, connexion.class);
            startActivity(intent);
            finish();
        });

        // Bouton retour
        imageButtonRetour.setOnClickListener(v -> finish());
    }

    private void inscrireJoueur() {
        String nom = editTextNom.getText().toString().trim();
        String pseudo = editTextPseudo.getText().toString().trim();
        String email = editTextEmail.getText().toString().trim();
        String password = editTextPassword.getText().toString().trim();

        // Validation des champs
        if (nom.isEmpty()) { editTextNom.setError("Le nom est requis"); editTextNom.requestFocus(); return; }
        if (pseudo.isEmpty()) { editTextPseudo.setError("Le pseudo est requis"); editTextPseudo.requestFocus(); return; }
        if (email.isEmpty()) { editTextEmail.setError("L'email est requis"); editTextEmail.requestFocus(); return; }
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) { editTextEmail.setError("Email invalide"); editTextEmail.requestFocus(); return; }
        if (password.isEmpty()) { editTextPassword.setError("Le mot de passe est requis"); editTextPassword.requestFocus(); return; }
        if (password.length() < 6) { editTextPassword.setError("Le mot de passe doit contenir au moins 6 caractères"); editTextPassword.requestFocus(); return; }

        buttonInscrire.setEnabled(false);
        buttonInscrire.setText("Inscription en cours...");

        // Thread pour la connexion serveur
        new Thread(() -> {
            try {
                JSONObject jsonData = new JSONObject();
                jsonData.put("nom_complet", nom);
                jsonData.put("pseudo", pseudo);
                jsonData.put("email", email);
                jsonData.put("mot_de_passe", password);

                URL url = new URL(URL_INSCRIPTION);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setRequestProperty("Content-Type", "application/json");
                conn.setDoOutput(true);
                OutputStream os = conn.getOutputStream();
                os.write(jsonData.toString().getBytes(StandardCharsets.UTF_8));
                os.close();
                BufferedReader br;
                int responseCode = conn.getResponseCode();
                if (responseCode == HttpURLConnection.HTTP_CREATED || responseCode == HttpURLConnection.HTTP_OK) {
                    br = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                } else {
                    br = new BufferedReader(new InputStreamReader(conn.getErrorStream()));
                }

                StringBuilder response = new StringBuilder();
                String line;
                while ((line = br.readLine()) != null) response.append(line);
                br.close();

                JSONObject jsonResponse = new JSONObject(response.toString());
                boolean success = jsonResponse.getBoolean("success");
                String message = jsonResponse.getString("message");

                runOnUiThread(() -> {
                    buttonInscrire.setEnabled(true);
                    buttonInscrire.setText("S'INSCRIRE");

                    if (success) {
                        try {
                            JSONObject joueur = jsonResponse.getJSONObject("joueur");
                            SharedPreferences.Editor editor = sharedPreferences.edit();
                            editor.putInt("joueur_id", joueur.getInt("id"));
                            editor.putString("pseudo", joueur.getString("pseudo"));
                            editor.putString("nom_complet", joueur.getString("nom_complet"));
                            editor.putString("email", joueur.getString("email"));
                            editor.putBoolean("is_logged_in", true);
                            editor.apply();

                            Toast.makeText(inscription.this, "✅ " + message, Toast.LENGTH_LONG).show();

                            // Rediriger vers MainActivity
                            Intent intent = new Intent(inscription.this, MainActivity2.class);
                            startActivity(intent);
                            finish();
                        } catch (Exception e) {
                            Toast.makeText(inscription.this, "Erreur lors de la sauvegarde des données", Toast.LENGTH_SHORT).show();
                        }
                    } else {
                        Toast.makeText(inscription.this, "❌ " + message, Toast.LENGTH_SHORT).show();
                    }
                });

            } catch (Exception e) {
                e.printStackTrace();
                runOnUiThread(() -> {
                    buttonInscrire.setEnabled(true);
                    buttonInscrire.setText("S'INSCRIRE");
                    Toast.makeText(inscription.this, "❌ Erreur de connexion au serveur", Toast.LENGTH_SHORT).show();
                });
            }
        }).start();
    }
}
