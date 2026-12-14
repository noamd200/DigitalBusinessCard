package com.example.digitalcard;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;
import androidx.appcompat.widget.Toolbar;


import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import androidx.annotation.NonNull;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.firebase.database.DatabaseReference;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import android.app.AlarmManager;

public class MainActivity extends AppCompatActivity {

    EditText etFullName;
    EditText etJobTitle;
    EditText etPhone;
    EditText etWebsite;
    Button btnCreateCard;
    Button btnFillSample;
    Button btnAbout;

    Toolbar toolbar;

    private String editKey = null;

    public  static final String CHANNEL_ID   = "cards_channel";
    private static final int    PERM_REQUEST = 1001;

    private double notifDelay = 10; // Seconds


    @SuppressLint("SetTextI18n")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

        etFullName = findViewById(R.id.etFullName);
        etJobTitle = findViewById(R.id.etJobTitle);
        etPhone = findViewById(R.id.etPhone);
        etWebsite = findViewById(R.id.etWebsite);
        btnCreateCard = findViewById(R.id.btnCreateCard);
        btnFillSample = findViewById(R.id.btnFillSample);
        btnAbout = findViewById(R.id.btnAbout);

        btnCreateCard.setOnClickListener(v -> saveCard());
        btnFillSample.setOnClickListener(v -> fillSample());
        btnAbout.setOnClickListener(v -> showAboutScreen());

        editKey = getIntent().getStringExtra("KEY");
        if (editKey != null) {  // DETECT EDIT MODE
            Intent intent = getIntent();
            if (intent != null) {
                String name = intent.getStringExtra("NAME");
                String title = intent.getStringExtra("PROF");
                String phone = intent.getStringExtra("PHONE");
                String website = intent.getStringExtra("WEBSITE");

                // Fill the 4 fields
                etFullName.setText(name);
                etJobTitle.setText(title);
                etPhone.setText(phone);
                etWebsite.setText(website);

                // Update button and toolbar title
                btnCreateCard.setText("Save Changes");
                if (getSupportActionBar() != null) {
                    getSupportActionBar().setTitle("Edit Card");
                }
            }
        }

        // NOTIFICATIONS
        createNotificationChannel();
        askNotificationPermission();

    }

    // TOOLBAR SETUP -----------------------------
    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.main_menu, menu);
        menu.findItem(R.id.action_return).setVisible(false);
        menu.findItem(R.id.action_edit).setVisible(false);

        menu.findItem(R.id.action_share).setVisible(false);
        menu.findItem(R.id.action_call).setVisible(false);
        menu.findItem(R.id.action_site).setVisible(false);
        return true;
    }
    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        if (item.getItemId() == R.id.action_list) {
            startActivity(new Intent(this, CardsListActivity.class));
            return true;
        }

        return super.onOptionsItemSelected(item);
    }

    // BTN FUNCS -----------------------------------

    public void fillSample() {
        etFullName.setText("Noam Druskin");
        etJobTitle.setText("Android Developer");
        etPhone.setText("050-1234567");
        etWebsite.setText("example.com");
    }

    public void showAboutScreen(){
        Intent intent = new Intent(MainActivity.this, SecondActivity.class);
        startActivity(intent);
    }


    private void saveCard() {
        String name  = etFullName.getText().toString().trim();
        String job   = etJobTitle.getText().toString().trim();
        String phone = etPhone.getText().toString().trim();
        String site  = etWebsite.getText().toString().trim();

        if (name.isEmpty()) {
            Toast.makeText(this, "Name cannot be empty!", Toast.LENGTH_SHORT).show();
            return;
        }
        if (!FirebaseConfig.isConfigured()) {
            Toast.makeText(this, "Missing values in FirebaseConfig.java", Toast.LENGTH_LONG).show();
            return;
        }

        final Card card = new Card(name, job, phone, site);
        DatabaseReference ref = CardsDb.cards(this);

        if (editKey == null) {  // SAVE NEW CARD
            DatabaseReference newCardRef = ref.push();  // Creates a new node in the database under "cards"
            card.setKey(newCardRef.getKey());   // Set the key of the new card

            newCardRef.setValue(card)   // Write the new card object to the newly created node
                    .addOnSuccessListener(unused -> {
                        Toast.makeText(MainActivity.this, "Card saved successfully", Toast.LENGTH_SHORT).show();
                        notifyCardSaved(card);
                        scheduleCardReminder(card);
                        clearForm();
                        openCard(card);
                    })
                    .addOnFailureListener(e ->
                            Toast.makeText(MainActivity.this, "Save failed: " + e.getMessage(), Toast.LENGTH_LONG).show()
                    );

        } else {    // SAVE EDITS TO CARD
            card.setKey(editKey);   // Assign the existing edit key to the updated card
            ref.child(editKey).setValue(card)   // Write the updated card object to the existing created node
                    .addOnSuccessListener(unused -> {
                        Toast.makeText(MainActivity.this, "Card updated", Toast.LENGTH_SHORT).show();
                        notifyCardSaved(card);
                        scheduleCardReminder(card);
                        openCard(card); // Open ThirdActivity with the new values
                        finish();       // Close edit mode so Back goes to the list
                    })
                    .addOnFailureListener(e ->
                            Toast.makeText(MainActivity.this, "Update failed: " + e.getMessage(), Toast.LENGTH_LONG).show()
                    );
        }
    }

    private void openCard(Card c) {
        Intent intent = new Intent(this, ThirdActivity.class);
        intent.putExtra("KEY", c.getKey());
        intent.putExtra("NAME", c.getName());
        intent.putExtra("PROF", c.getJob());
        intent.putExtra("PHONE", c.getPhone());
        intent.putExtra("WEBSITE", c.getSite());
        startActivity(intent);
    }


    private void clearForm() {
        etFullName.setText("");
        etJobTitle.setText("");
        etPhone.setText("");
        etWebsite.setText("");
        etFullName.requestFocus();
    }


    // NOTIFICATIONS ------------------

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {   // Older versions don't require a channel for notifications
            NotificationChannel channel = new NotificationChannel(CHANNEL_ID, "New Cards", NotificationManager.IMPORTANCE_DEFAULT);
            NotificationManager manager = getSystemService(NotificationManager.class);
            manager.createNotificationChannel(channel);
        }
    }

    private void askNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) { // Older devices don't need to ask permission.
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.POST_NOTIFICATIONS}, PERM_REQUEST);
            }
        }
    }

    private void scheduleCardReminder(Card c) {
        int uniqueId = (c.getKey() != null) ? c.getKey().hashCode() : (int) System.currentTimeMillis();

        // Create intent pointing to the BroadcastReceiver
        Intent intent = new Intent(this, AlarmReceiver.class);
        intent.putExtra("KEY", c.getKey());
        intent.putExtra("NAME", c.getName());
        intent.putExtra("PROF", c.getJob());
        intent.putExtra("PHONE", c.getPhone());
        intent.putExtra("WEBSITE", c.getSite());

        // Note: Use getBroadcast() instead of getActivity()
        PendingIntent alarmIntent = PendingIntent.getBroadcast(
                this,
                uniqueId,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        AlarmManager alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);

        // Set trigger time
        long delayMillis = (long) (notifDelay * 1000L);
        long triggerAtMillis = System.currentTimeMillis() + delayMillis;

        if (alarmManager != null) {
            // Fires even in Doze mode without requiring special exact-alarm permissions
            alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    alarmIntent
            );
        }
    }


    private void notifyCardSaved(Card c) {

        // Generate a unique ID for this card (falls back to current time if key is null)
        int uniqueId = (c.getKey() != null) ? c.getKey().hashCode() : (int) System.currentTimeMillis();

        // Create intent that opens ThirdActivity when the notification is clicked
        Intent intent = new Intent(this, ThirdActivity.class);

        intent.putExtra("KEY", c.getKey());
        intent.putExtra("NAME", c.getName());
        intent.putExtra("PROF", c.getJob());
        intent.putExtra("PHONE", c.getPhone());
        intent.putExtra("WEBSITE", c.getSite());

        // The card screen opens on its own, clearing old screens beneath it
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);

        // Pass uniqueId as the requestCode so each notification keeps its own card data
        PendingIntent pi = PendingIntent.getActivity(
                this,
                uniqueId,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        NotificationCompat.Builder builder =
                new NotificationCompat.Builder(this, CHANNEL_ID)
                        .setSmallIcon(android.R.drawable.ic_dialog_info)
                        .setContentTitle("Card saved successfully")
                        .setContentText(c.getName() + "'s Card")
                        .setContentIntent(pi)
                        .setAutoCancel(true);

        // If permission is missing, notify the user with a Toast and stop
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(this, "Missing permission to send notifications", Toast.LENGTH_LONG).show();
            return;
        }

        // Pass uniqueId here so Android displays a separate notification instead of replacing the old one
        NotificationManagerCompat.from(this).notify(uniqueId, builder.build());
    }


}