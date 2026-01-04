package com.example.jeudemots;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

public class RejoindreRoomActivity extends AppCompatActivity {

    private EditText editCode;
    private TextView txtInfo;
    private Button btnValider;

    private int joueurId;
    private int partieId;

    private static final String URL_REJOINDRE_ROOM = "http://10.0.2.2/jeu_du_mots/rejoindre_room.php";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_rejoindre_room);

        editCode = findViewById(R.id.editCode);
        txtInfo = findViewById(R.id.txtInfo);
        btnValider = findViewById(R.id.btnValider);

        SharedPreferences prefs = getSharedPreferences("UserPrefs", MODE_PRIVATE);
        joueurId = prefs.getInt("joueur_id", 1);

        btnValider.setOnClickListener(v -> {
            String code = editCode.getText().toString().trim();
            if(code.isEmpty()){
                Toast.makeText(this,"Entrez le code de la room", Toast.LENGTH_SHORT).show();
                return;
            }
            rejoindreRoom(code);
        });
    }

    private void rejoindreRoom(String code){
        new Thread(() -> {
            try {
                JSONObject data = new JSONObject();
                data.put("joueur_id", joueurId);
                data.put("code_room", code);

                URL url = new URL(URL_REJOINDRE_ROOM);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setRequestProperty("Content-Type","application/json");
                conn.setDoOutput(true);

                OutputStream os = conn.getOutputStream();
                os.write(data.toString().getBytes());
                os.close();

                BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                JSONObject json = new JSONObject(br.readLine());

                if(json.getBoolean("success")){
                    partieId = json.getInt("partie_id");

                    runOnUiThread(() -> {
                        Toast.makeText(this, "Code correct ! Début du jeu...", Toast.LENGTH_SHORT).show();
                        Intent intent = new Intent(RejoindreRoomActivity.this, GameCompetitionActivity.class);
                        intent.putExtra("partie_id", partieId);
                        intent.putExtra("joueur_id", joueurId);
                        startActivity(intent);
                        finish();
                    });

                } else {
                    String msg = json.has("message") ? json.getString("message") : "Code incorrect";
                    runOnUiThread(() -> Toast.makeText(this,msg,Toast.LENGTH_LONG).show());
                }

            } catch(Exception e){
                e.printStackTrace();
                runOnUiThread(() -> Toast.makeText(this,"Erreur serveur",Toast.LENGTH_LONG).show());
            }
        }).start();
    }
}
