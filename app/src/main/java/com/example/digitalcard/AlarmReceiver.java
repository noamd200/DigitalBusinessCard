package com.example.digitalcard;

import android.Manifest;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

public class AlarmReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        // Extract the card details passed through the alarm intent
        String key = intent.getStringExtra("KEY");
        String name = intent.getStringExtra("NAME");
        String job = intent.getStringExtra("PROF");
        String phone = intent.getStringExtra("PHONE");
        String website = intent.getStringExtra("WEBSITE");

        // Use a distinct ID so it doesn't overwrite the "Card saved" notification
        int uniqueId = (key != null) ? (key + "_reminder").hashCode() : (int) System.currentTimeMillis();

        // Intent to open ThirdActivity when notification is tapped
        Intent openIntent = new Intent(context, ThirdActivity.class);
        openIntent.putExtra("KEY", key);
        openIntent.putExtra("NAME", name);
        openIntent.putExtra("PROF", job);
        openIntent.putExtra("PHONE", phone);
        openIntent.putExtra("WEBSITE", website);
        openIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);

        PendingIntent contentIntent = PendingIntent.getActivity(
                context,
                uniqueId,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, MainActivity.CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle("Reminder: Added " + name + "'s Card")
                .setContentText(name + "'s Card | " + job)
                .setContentIntent(contentIntent)
                .setAutoCancel(true);

        if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                == PackageManager.PERMISSION_GRANTED) {
            NotificationManagerCompat.from(context).notify(uniqueId, builder.build());
        }
    }
}
