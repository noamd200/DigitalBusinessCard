package com.example.digitalcard;

import android.content.Context;

import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

public class CardsDb {

    // Returns a pointer to the "cards" node in the database.
    public static DatabaseReference cards(Context context) {
        FirebaseConfig.ensureInitialized(context);       // Connect to Firebase (if not already)
        return FirebaseDatabase.getInstance(FirebaseConfig.DATABASE_URL)
                .getReference("cards");
    }
}