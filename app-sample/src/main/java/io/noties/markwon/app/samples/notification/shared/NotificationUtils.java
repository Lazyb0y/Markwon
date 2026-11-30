package io.noties.markwon.app.samples.notification.shared;

import android.Manifest;
import android.app.Activity;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.pm.PackageManager;
import android.os.Build;
import android.widget.RemoteViews;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import io.noties.markwon.app.R;

public abstract class NotificationUtils {

  private static final int ID = 2;
  private static final String CHANNEL_ID = "2";
  private static final int PERMISSION_REQUEST_CODE = 2;

  // a notification that waits for the user to allow notifications
  @Nullable
  private static Notification pending;

  public static void display(@NonNull Context context, @NonNull CharSequence cs) {
    final NotificationManager manager = context.getSystemService(NotificationManager.class);
    if (manager == null) {
      return;
    }

    ensureChannel(manager, CHANNEL_ID);

    final Notification.Builder builder = new Notification.Builder(context)
      .setSmallIcon(R.drawable.ic_stat_name)
      .setContentTitle(context.getString(R.string.app_name))
      .setContentText(cs)
      .setStyle(new Notification.BigTextStyle().bigText(cs));

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      builder.setChannelId(CHANNEL_ID);
    }

    post(context, manager, builder.build());
  }

  public static void display(@NonNull Context context, @NonNull RemoteViews remoteViews) {
    final NotificationManager manager = context.getSystemService(NotificationManager.class);
    if (manager == null) {
      return;
    }

    ensureChannel(manager, CHANNEL_ID);

    final Notification.Builder builder = new Notification.Builder(context)
      .setSmallIcon(R.drawable.ic_stat_name)
      .setContentTitle(context.getString(R.string.app_name))
      .setCustomContentView(remoteViews)
      .setCustomBigContentView(remoteViews);

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      builder.setChannelId(CHANNEL_ID);
    }

    post(context, manager, builder.build());
  }

  /**
   * To be called from the activity's {@code onRequestPermissionsResult}. Posts the notification that
   * waited for the notification permission, if the user allowed it.
   */
  public static void onRequestPermissionsResult(
    @NonNull Context context,
    int requestCode,
    @NonNull int[] grantResults) {

    if (requestCode != PERMISSION_REQUEST_CODE) {
      return;
    }

    final Notification notification = pending;
    pending = null;

    if (notification == null
      || grantResults.length == 0
      || grantResults[0] != PackageManager.PERMISSION_GRANTED) {
      return;
    }

    final NotificationManager manager = context.getSystemService(NotificationManager.class);
    if (manager != null) {
      manager.notify(ID, notification);
    }
  }

  private static void post(
    @NonNull Context context,
    @NonNull NotificationManager manager,
    @NonNull Notification notification) {

    // from Android 13 the user has to allow notifications first: ask, and post once they do
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
      && context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
      final Activity activity = findActivity(context);
      if (activity != null) {
        pending = notification;
        activity.requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, PERMISSION_REQUEST_CODE);
      }
      return;
    }

    manager.notify(ID, notification);
  }

  @Nullable
  private static Activity findActivity(@NonNull Context context) {
    Context current = context;
    while (current instanceof ContextWrapper) {
      if (current instanceof Activity) {
        return (Activity) current;
      }
      current = ((ContextWrapper) current).getBaseContext();
    }
    return null;
  }

  @SuppressWarnings("SameParameterValue")
  private static void ensureChannel(@NonNull NotificationManager manager, @NonNull String channelId) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
      return;
    }

    final NotificationChannel channel = manager.getNotificationChannel(channelId);
    if (channel == null) {
      manager.createNotificationChannel(new NotificationChannel(
        channelId,
        channelId,
        NotificationManager.IMPORTANCE_DEFAULT
      ));
    }
  }

  private NotificationUtils() {
  }
}
