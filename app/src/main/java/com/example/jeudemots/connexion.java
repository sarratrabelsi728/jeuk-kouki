package com.example.jeudemots;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Log;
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

public class connexion extends AppCompatActivity {

    private static final String TAG = "ConnexionActivity";
    private EditText editTextPseudo, editTextPassword;
    private Button buttonConnexion;
    private TextView textViewInscription;
    private ImageButton imageButtonRetour;
    private SharedPreferences sharedPreferences;

    private static final String URL_CONNEXION = "http://10.0.2.2/jeu_du_mots/connexion.php";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_connexion);

        Log.d(TAG, "URL de connexion: " + URL_CONNEXION);

        // Initialisation des vues
        editTextPseudo = findViewById(R.id.editTextPseudo);
        editTextPassword = findViewById(R.id.editTextPassword);
        buttonConnexion = findViewById(R.id.buttonConnexion);
        textViewInscription = findViewById(R.id.textViewInscription);
        imageButtonRetour = findViewById(R.id.imageButtonRetour);

        // SharedPreferences
        sharedPreferences = getSharedPreferences("UserPrefs", MODE_PRIVATE);

        // Bouton Se connecter
        buttonConnexion.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                connecterJoueur();
            }
        });

        // Lien vers la page d'inscription
        textViewInscription.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(connexion.this, inscription.class);
                startActivity(intent);
                finish();
            }
        });

        // Bouton retour
        imageButtonRetour.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
    }

    private void connecterJoueur() {
        String pseudo = editTextPseudo.getText().toString().trim();
        String password = editTextPassword.getText().toString().trim();

        Log.d(TAG, "Tentative de connexion pour: " + pseudo);

        // Validation des champs
        if (pseudo.isEmpty()) {
            editTextPseudo.setError("Le pseudo est requis");
            editTextPseudo.requestFocus();
            return;
        }

        if (password.isEmpty()) {
            editTextPassword.setError("Le mot de passe est requis");
            editTextPassword.requestFocus();
            return;
        }

        // Désactiver le bouton pendant le traitement
        buttonConnexion.setEnabled(false);
        buttonConnexion.setText("Connexion en cours...");

        // Envoyer les données au serveur dans un thread séparé
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    Log.d(TAG, "Début de la connexion HTTP...");

                    // Créer l'objet JSON
                    JSONObject jsonData = new JSONObject();
                    jsonData.put("pseudo", pseudo);
                    jsonData.put("mot_de_passe", password);

                    Log.d(TAG, "Données JSON: " + jsonData.toString());

                    // Créer la connexion
                    URL url = new URL(URL_CONNEXION);
                    Log.d(TAG, "Connexion à: " + url.toString());

                    HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                    conn.setRequestMethod("POST");
                    conn.setRequestProperty("Content-Type", "application/json");
                    conn.setConnectTimeout(10000); // 10 secondes timeout
                    conn.setReadTimeout(10000);
                    conn.setDoOutput(true);
                    conn.setDoInput(true);

                    Log.d(TAG, "Envoi des données...");

                    // Envoyer les données
                    OutputStream os = conn.getOutputStream();
                    os.write(jsonData.toString().getBytes(StandardCharsets.UTF_8));
                    os.flush();
                    os.close();

                    // Lire la réponse
                    int responseCode = conn.getResponseCode();
                    Log.d(TAG, "Code de réponse: " + responseCode);

                    BufferedReader br;
                    if (responseCode == HttpURLConnection.HTTP_OK) {
                        br = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                    } else {
                        br = new BufferedReader(new InputStreamReader(conn.getErrorStream()));
                    }

                    StringBuilder response = new StringBuilder();
                    String line;
                    while ((line = br.readLine()) != null) {
                        response.append(line);
                    }
                    br.close();
                    conn.disconnect();

                    Log.d(TAG, "Réponse du serveur: " + response.toString());

                    // Parser la réponse JSON
                    JSONObject jsonResponse = new JSONObject(response.toString());
                    boolean success = jsonResponse.getBoolean("success");
                    String message = jsonResponse.getString("message");

                    Log.d(TAG, "Success: " + success + ", Message: " + message);

                    // Mettre à jour l'UI sur le thread principal
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            buttonConnexion.setEnabled(true);
                            buttonConnexion.setText("SE CONNECTER");

                            if (success) {
                                try {
                                    // Sauvegarder les informations localement
                                    JSONObject joueur = jsonResponse.getJSONObject("joueur");
                                    SharedPreferences.Editor editor = sharedPreferences.edit();
                                    editor.putInt("joueur_id", joueur.getInt("id"));
                                    editor.putString("pseudo", joueur.getString("pseudo"));
                                    editor.putString("nom_complet", joueur.getString("nom_complet"));
                                    editor.putString("email", joueur.getString("email"));

                                    // Sauvegarder les statistiques si disponibles
                                    if (joueur.has("parties_jouees")) {
                                        editor.putInt("parties_jouees", joueur.getInt("parties_jouees"));
                                        editor.putInt("parties_gagnees", joueur.getInt("parties_gagnees"));
                                        editor.putInt("score_total", joueur.getInt("score_total"));
                                        editor.putInt("meilleur_score", joueur.getInt("meilleur_score"));
                                    }

                                    editor.putBoolean("is_logged_in", true);
                                    editor.apply();

                                    Toast.makeText(connexion.this,
                                            "✅ Bienvenue " + joueur.getString("nom_complet") + " !",
                                            Toast.LENGTH_LONG).show();

                                    Log.d(TAG, "Connexion réussie, redirection vers MainActivity");

                                    // Rediriger vers MainActivity
                                    Intent intent = new Intent(connexion.this, MainActivity2.class);
                                    startActivity(intent);
                                    finish();
                                } catch (Exception e) {
                                    Log.e(TAG, "Erreur lors de la sauvegarde: " + e.getMessage());
                                    Toast.makeText(connexion.this,
                                            "Erreur lors de la sauvegarde des données",
                                            Toast.LENGTH_SHORT).show();
                                }
                            } else {
                                Toast.makeText(connexion.this,
                                        "❌ " + message, Toast.LENGTH_SHORT).show();
                            }
                        }
                    });

                } catch (Exception e) {
                    Log.e(TAG, "Erreur de connexion: " + e.getClass().getName());
                    Log.e(TAG, "Message d'erreur: " + e.getMessage());
                    e.printStackTrace();

                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            buttonConnexion.setEnabled(true);
                            buttonConnexion.setText("SE CONNECTER");

                            String errorMsg = "❌ Erreur: ";
                            if (e instanceof java.net.UnknownHostException) {
                                errorMsg += "Serveur introuvable. Vérifiez l'URL.";
                            } else if (e instanceof java.net.ConnectException) {
                                errorMsg += "Impossible de se connecter. Vérifiez que le serveur est démarré.";
                            } else if (e instanceof java.net.SocketTimeoutException) {
                                errorMsg += "Timeout. Le serveur ne répond pas.";
                            } else {
                                errorMsg += e.getMessage();
                            }

                            Toast.makeText(connexion.this, errorMsg, Toast.LENGTH_LONG).show();
                            Log.e(TAG, errorMsg);
                        }
                    });
                }
            }
        }).start();
    }
}