package com.example.jeudemots;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;

import androidx.appcompat.app.AppCompatActivity;

public class MainActivity3 extends AppCompatActivity {

    private Button btnCreer, btnRejoindre;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main3);

        btnCreer = findViewById(R.id.creerroom);
        btnRejoindre = findViewById(R.id.rejoindreroom);

        // Quand on clique sur "Créer"
        btnCreer.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity3.this, CreerRoomActivity.class);
            startActivity(intent);
        });

        // Quand on clique sur "Rejoindre"
        btnRejoindre.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity3.this, RejoindreRoomActivity.class);
            startActivity(intent);
        });
    }
}
