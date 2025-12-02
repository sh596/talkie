package com.windnsoft.smartwalkietalkie.Fms;

/**
 * Created by Windn(Windnsoft@gmail.com) on 2016.
 */
/*

public class WsFirebaseMessagingService extends FirebaseMessagingService {
    public final static String TAG = "WsFMessagingService";
    public final static String BroadcastFcmIdentifier = "windnsoft.BroadcastFcm";
    public final static String BroadcastFcmMessage = "BroadcastFcmMessage";

    @Override
    public void onMessageReceived(RemoteMessage remoteMessage) {
        super.onMessageReceived(remoteMessage);
*/
/*
        String str = remoteMessage.getData().toString();
        Gson gson = new Gson();
        GcmMessageEntity gcm = gson.fromJson(str, GcmMessageEntity.class);
        WsLog.i("FCM///" + gcm.TYPE_CODE + "///" + gcm.MSG);
//        sendNotification("새로운 음성");

        if (gcm.TYPE_CODE == GlobalVars.GcmChannelPublished && gcm.MSG != null) {
            String body = URLDecoder.decode(gcm.MSG);
            WsLog.i("Fcm msg:" + body);
            FcmMessageEntity fcm = gson.fromJson(body, FcmMessageEntity.class);
            if (fcm.data.username != null && !fcm.data.username.equals("")) {
                Intent intent = new Intent(BroadcastFcmIdentifier);
                intent.putExtra(BroadcastFcmMessage, fcm);
                LocalBroadcastManager.getInstance(this).sendBroadcast(intent);
//                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
//                startActivity(intent);

            }
        }*//*

    }

    @Override
    public void onMessageSent(String s) {
        super.onMessageSent(s);
    }

    private void sendNotification(String messageBody) {
        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pendingIntent = PendingIntent.getActivity(this, 0 */
/* Request code *//*
, intent,
                PendingIntent.FLAG_ONE_SHOT);

        Uri defaultSoundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
        Notification.Builder notificationBuilder = new Notification.Builder(this)
                .setSmallIcon(R.drawable.icon_smartel)
                .setContentTitle(getString(R.string.app_name))
                .setContentText(messageBody)
                .setAutoCancel(true)
                .setSound(defaultSoundUri)
                .setContentIntent(pendingIntent);

        NotificationManager notificationManager =
                (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);

        notificationManager.notify(0 */
/* ID of notification *//*
, notificationBuilder.build());
    }


}
*/
