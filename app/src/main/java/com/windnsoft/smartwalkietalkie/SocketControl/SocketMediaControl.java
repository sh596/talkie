package com.windnsoft.smartwalkietalkie.SocketControl;


import static com.windnsoft.smartwalkietalkie.Units.MicView.StateEnum.WAIT;

import android.content.Context;
import android.media.AudioRecord;
import android.media.AudioTrack;
import android.net.wifi.WifiManager;
import android.os.Handler;
import android.os.Message;
import android.os.PowerManager;
import android.util.Log;
import android.widget.Toast;

import com.google.gson.GsonBuilder;
import com.windnsoft.smartwalkietalkie.Common.BaseApplication;
import com.windnsoft.smartwalkietalkie.Common.GlobalVars;
import com.windnsoft.smartwalkietalkie.Common.SharedPreferencesCache;
import com.windnsoft.smartwalkietalkie.General.WsLog;
import com.windnsoft.smartwalkietalkie.MediaControl.AACPlayer;
import com.windnsoft.smartwalkietalkie.MediaControl.AACRecorder;
import com.windnsoft.smartwalkietalkie.MediaControl.Mp3Player;
import com.windnsoft.smartwalkietalkie.MediaControl.Mp3Recorder;
import com.windnsoft.smartwalkietalkie.Receiver.WtCallReceiver;
import com.windnsoft.smartwalkietalkie.Units.MicView;
import com.windnsoft.smartwalkietalkie.Units.MicViewInFloating;
import com.windnsoft.smartwalkietalkie.Users.UserEntity;

import java.io.BufferedInputStream;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.InterruptedIOException;
import java.io.OutputStreamWriter;
import java.net.Socket;

/**
 * Created by Windn(Windnsoft@gmail.com) on 2016.
 */
public class SocketMediaControl {
    String Tag = "Windn:SocketControl";

    Handler mHandler;
    OnOpeaterListener listener;

    Socket playerSocket;
    Socket recorderSocket; // ex
    Socket chatSocket;
    private BufferedWriter writer;
    public BufferedReader reader;

    AACPlayer audioPlayer = AACPlayer.instence();
    AACRecorder audioRecorder = AACRecorder.instence();
//    Mp3Player audioPlayer = Mp3Player.instence();
//    Mp3Recorder audioRecorder = Mp3Recorder.instence();


    OperatorReader operatorReader;

    private static SocketMediaControl instence = new SocketMediaControl();

    public static SocketMediaControl socketInstence() {
        if (instence == null)
            instence = new SocketMediaControl();
        return instence;
    }


    public void setListener(OnOpeaterListener listener) {
        this.listener = listener;
//        Lame.setOnOperaterListener(listener);

    }

    public void setHandler(Handler handler) {
        mHandler = handler;
        audioRecorder.setHandle(handler);
    }


    public void checkSockets() {
        new Thread(new Runnable() {
            @Override
            public void run() {
                if (chatSocket == null || chatSocket.isClosed() || !chatSocket.isConnected()) {
                    try {
                        startChatSocket();
                    } catch (IOException e) {
                        e.printStackTrace();
                    }
                }

                if (playerSocket == null || playerSocket.isClosed() || !playerSocket.isConnected()) {
                    try {
                        startPlaySocket();
                    } catch (IOException e) {
                        e.printStackTrace();
                    }
                }

//                if (recorderSocket == null || recorderSocket.isClosed() || !recorderSocket.isConnected()) {
//                    try {
//                        startRecordSocket();
//                    } catch (IOException e) {
//                        e.printStackTrace();
//                    }
//                }
            }
        }).start();
    }

    /**
     * ! need thread
     */
    public void startPlaySocket() throws IOException {

        if (playerSocket != null && !playerSocket.isConnected()) {
//            if (playerSocket.isConnected())
            playerSocket.close();
            playerSocket = null;
        }
        String ip = GlobalVars.Domain;
        int port = GlobalVars.SocketRecievePort;

        if (playerSocket == null) {
            playerSocket = new Socket(ip, port);
            playerSocket.setTcpNoDelay(true);
            playerSocket.setReceiveBufferSize(8192);
//            playerSocket.setKeepAlive(true);
        }

        sendRecieverInfo();

    }
/*
    public void startRecordSocket() throws IOException {
        if (recorderSocket != null && !recorderSocket.isConnected()) {
            recorderSocket.close();
            recorderSocket = null;
        }
        recorderSocket = new Socket(GlobalVars.Domain, GlobalVars.SocketTalkPort);
//        recorderSocket.setKeepAlive(true);
        recorderSocket.setTcpNoDelay(true);

        sendTalkerInfo();

    }
*/

    public void startChatSocket() throws IOException {

        if (chatSocket != null && !chatSocket.isConnected()) {
            operatorReader.stopThread();
            operatorReader = null;
            chatSocket.close();
            chatSocket = null;
        }

        if (chatSocket == null) {
            chatSocket = new Socket(GlobalVars.Domain, GlobalVars.SocketChatPort);
//            chatSocket.setKeepAlive(true);
            writer = new BufferedWriter(new OutputStreamWriter(chatSocket.getOutputStream()));
            reader = new BufferedReader(new InputStreamReader(chatSocket.getInputStream()));
            startOpReader();
        }

        sendUserInfo();
    }

    /**
     * need thread
     */
    public void sendOp(String msg) throws IOException {
        WsLog.e(chatSocket+"");
        if (chatSocket == null){
            startChatSocket();
        }
        if (writer == null)
            writer = new BufferedWriter(new OutputStreamWriter(chatSocket.getOutputStream()));
        writer.write(msg);
        writer.flush();
    }

    public void sendOpInThread(final String msg) {
        new Thread() {
            public void run() {
                try {
                    sendOp(msg);
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
        }.start();
    }

    /**
     * need thread
     */
    public void sendOp(Socket socket, String msg) throws IOException {
        BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream()));
        writer.write(msg);
        writer.flush();
    }

    public void sendUserInfo() throws IOException {
        sendOp(buildOpStr(OperaterCode.OpUserInfo, true));
    }

    public void sendRecieverInfo() throws IOException {
        OperatorEntity op = new OperatorEntity();
        op.code = OperaterCode.OpRecieverInfo;
        op.cid = GlobalVars.ChannelId + "";
        op.user = new UserEntity();
        op.user.id = SharedPreferencesCache.getUserIndex();
        sendOp(playerSocket, buildOpStr(op));

    }

    public void sendTalkerInfo() throws IOException {
        OperatorEntity op = new OperatorEntity();
        op.code = OperaterCode.OpTalkerInfo;
        op.cid = GlobalVars.ChannelId + "";
        op.user = new UserEntity();
        op.user.id = SharedPreferencesCache.getUserIndex();
        sendOp(recorderSocket, buildOpStr(op));
    }

//    public void readChat() throws IOException {
//        new Thread() {
//            public void run() {
//                try {
//                    if (reader == null)
//                        reader = new BufferedReader(new InputStreamReader(chatSocket.getInputStream()));
//                    while (true) {
//                        String msg = reader.readLine();
//                        WsLog.w(msg);
//                    }
//
//                } catch (IOException e) {
//                    e.printStackTrace();
//                }
//            }
//        }.startPlay();
//    }

    public boolean isChatAlive() {
        try {
            if (chatSocket == null || chatSocket.isClosed() || !chatSocket.isConnected()) return false;

            chatSocket.getOutputStream().write(0); // 아무 바이트 한 개라도 써보기
            chatSocket.getOutputStream().flush();
            return true;
        } catch (Exception e) {
            Log.e("SocketCheck", "Socket dead: " + e);
            return false;
        }
    }

    public void startOpReader() {
//        if (operatorReader == null) {
            operatorReader = new OperatorReader();
//            operatorReader.setDaemon(true);

            operatorReader.setPriority(Thread.NORM_PRIORITY);
            operatorReader.start();
//        }

    }
    public void refreshOpReader(){
        if(operatorReader != null){
            operatorReader.stopThread();
        }
        operatorReader = new OperatorReader();
        operatorReader.setPriority(Thread.NORM_PRIORITY);
        operatorReader.start();

    }

    public void stopOpReader() {
        if (operatorReader != null) {
            operatorReader.stopThread();
        }
    }


    class OperatorReader extends Thread {
        boolean isRunning;
        boolean isError = false;

        public void run() {
            try {

                Log.w(Tag, "Start Thread");
                isRunning = true;
                byte[] contents = new byte[512];
                while (isRunning) {
                    if (chatSocket == null || !chatSocket.isConnected() || chatSocket.isClosed() || playerSocket == null || !playerSocket.isConnected() || playerSocket.isClosed()) {
                        Log.e(Tag, "socket closed");
                        isRunning = false;
                        isError = true;
                        break;
                    }

                    //byte reader
//                    BufferedInputStream bis = new BufferedInputStream(chatSocket.getInputStream());
//                    int bytesRead = bis.read(contents);
//                    if (bytesRead == -1) {
//                        Log.e(Tag, "bytesRead:-1");
//                        bis.close();
//
//                        break;
//                    }
//                    String str = new String(contents, 0, bytesRead).substring(OperaterCode.OpPrefix.length());

                    //todo readline
                    if (reader == null || !reader.ready()){
                        chatSocket.setKeepAlive(true);      // 커널 TCP keepalive (주기 길어서 보조 수단)
                        chatSocket.setTcpNoDelay(true);     // Nagle 끄기 (지연 줄이기)
                        reader = new BufferedReader(new InputStreamReader(chatSocket.getInputStream()));
                    }
                    String msg = reader.readLine();
                    WsLog.d(chatSocket.getInputStream() + ":" +msg);

                    WsLog.d(msg);
                    if (msg == null) {
                        Log.e(Tag, "readLine:null");
                        reader.close();
                        isRunning = false;
                        isError = true;
                        break;
                    }
                    if (!msg.startsWith(OperaterCode.OpPrefix))
                        continue;
                    String str = msg.substring(OperaterCode.OpPrefix.length());
                    int bytesRead = msg.length();

//                    Log.i(Tag, "Chatting is running(" + bytesRead + "):" + "\n" + str);

                    if (listener != null)
                        listener.onOperaterCame(str);
                }
            } catch (InterruptedIOException e) {
                e.printStackTrace();
                isRunning = false;
            } catch (IOException e) {
                e.printStackTrace();
                isRunning = false;

                isError = true;
            } catch (Exception e) {
                e.printStackTrace();
                isRunning = false;
            } finally {
                Log.e(Tag, "checkChatSocket finished. error:" + isError);
/*
                try {
                    Thread.sleep(3000);
                } catch (InterruptedException e) {
                    e.printStackTrace();
                }
                Log.e(Tag, "reconnect chat socket0");
*/

                isRunning = false;

                if (writer != null) {
                    try {
                        writer.close();
                    } catch (IOException e) {
                        e.printStackTrace();
                    }
                    writer = null;
                }
                if (reader != null) {
                    try {
                        reader.close();
                    } catch (IOException e) {
                        e.printStackTrace();
                    }
                    reader = null;
                }
                if (chatSocket != null) {
                    try {
                        chatSocket.close();
                    } catch (IOException e) {
                        e.printStackTrace();
                    }
                    chatSocket = null;
                }

                if (listener != null && isError) {
                    if (playerSocket != null) {
                        try {
                            playerSocket.close();
                        } catch (IOException e) {
                            e.printStackTrace();
                        }
                        playerSocket = null;
                    }
                    listener.onSocketError(chatSocket);
                }
//                startOpReader();
            }
        }

        public void stopThread() {
            isRunning = false;
            interrupt();
        }
    }

    static public String buildOpStr(int code, boolean includeUser) {
        OperatorEntity op = new OperatorEntity();
        op.code = code;
        op.cid = GlobalVars.ChannelId + "";
        if (includeUser) {
            op.user = SharedPreferencesCache.getCurrentUser();
            op.user.fms_token = null;
            op.user.ifkey = null;
            op.user.user_device = null;
            op.user.user_name = null;
            op.user.user_authority = null;
            op.user.user_join_time = null;
            op.user.user_phone_number = null;
            op.user.user_pw = null;
            String nickname = SharedPreferencesCache.getChannelNickname(GlobalVars.ChannelId);
            if (nickname.isEmpty())
                nickname = SharedPreferencesCache.getCurrentUser().user_nickname;
            op.user.user_nickname = nickname;
        }

        return buildOpStr(op);
    }

    static public String buildOpStr(OperatorEntity op) {
        return OperaterCode.OpPrefix + new GsonBuilder().create().toJson(op) + OperaterCode.Delimiter;
    }

    static public String buildOpStr(OperatorEntity op, boolean includeUser) {
        if (op.cid == null || op.cid.equals(""))
            op.cid = GlobalVars.ChannelId + "";
        if (includeUser) {
            op.user = SharedPreferencesCache.getCurrentUser();
            op.user.fms_token = null;
            op.user.ifkey = null;
            op.user.user_device = null;
            op.user.user_name = null;
            op.user.user_authority = null;
            op.user.user_join_time = null;
            op.user.user_phone_number = null;
            op.user.user_pw = null;
            String nickname = SharedPreferencesCache.getChannelNickname(GlobalVars.ChannelId);
            if (nickname.isEmpty())
                nickname = SharedPreferencesCache.getCurrentUser().user_nickname;
            op.user.user_nickname = nickname;
        }

        return OperaterCode.OpPrefix + new GsonBuilder().create().toJson(op) + OperaterCode.Delimiter;
    }

    /**
     * ! need thread
     */
    public void stopSockets() {
//        Mp3Player.instence().releasePlayer();
//        Mp3Recorder.instence().stopRecord();
        try {
            if (writer != null) {
                writer.close();
                writer = null;
            }
            if (playerSocket != null) {
                playerSocket.close();
                playerSocket = null;
            }
            if (recorderSocket != null) {
                recorderSocket.close();
                recorderSocket = null;
            }
            if (chatSocket != null) {
                chatSocket.close();
                chatSocket = null;
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public void clearPlayerInputStream() {
        try {
            if (playerSocket != null)
                cleanInputStream(playerSocket.getInputStream());
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    static public void cleanInputStreamInThread(final InputStream inputStream) {
        Thread cleanupStream = new Thread() {
            @Override
            public void run() {
                cleanInputStream(inputStream);
            }
        };
        cleanupStream.setPriority(10);
        cleanupStream.start();
    }

    static public void cleanInputStream(final InputStream inputStream) {
        try {
            if (inputStream != null && inputStream.available() > 0) {
                WsLog.e("== inputStream available:" + inputStream.available());
                inputStream.skip(inputStream.available());
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public boolean isRecording() {
        return audioRecorder.isRecording();
    }

    public boolean isPlaying() {
        return audioPlayer.isPlaying();
    }

    public void startRecord() throws IOException {
//        if (recorderSocket == null || !recorderSocket.isConnected() || recorderSocket.isClosed()) startRecordSocket();
//        audioRecorder.startRecord(recorderSocket.getOutputStream());
        if (playerSocket == null || !playerSocket.isConnected() || playerSocket.isClosed()) startPlaySocket();
        audioRecorder.startRecord(playerSocket.getOutputStream());
    }

    public void stopRecord() {
        audioRecorder.stopRecord();
//        if (recorderSocket != null)
//            try {
//                recorderSocket.close();
//            } catch (IOException e) {
//                e.printStackTrace();
//            }
//        recorderSocket = null;

    }

    public void pauseRecord() {
        audioRecorder.pauseRecord();
    }

    /**
     * Thread
     *
     * @throws IOException
     */
    public void startPlay() throws IOException {
        if (WtCallReceiver.isOnCall()) {
            WsLog.w("phone is off-hook");
            return;
        }
        if (playerSocket == null || playerSocket.isClosed())
            startPlaySocket();
        audioPlayer.startPlay(new BufferedInputStream(
                playerSocket.getInputStream(),
                2048  // 작은 버퍼로 지연 감소
        ));
    }

    /**
     * Thread
     */
    public void stopPlay() {
        audioPlayer.stopPlay();
    }

    public void pausePlayer() {
        audioPlayer.pausePlay();
    }

    public AudioTrack getPlayer() {
        return audioPlayer.getPlayer();
    }

    public AudioRecord getRecorder() {
        return audioRecorder.getRecorder();
    }

    public void setVolume(double volume) {
        audioPlayer.setVolume(volume);
    }

    /**
     * on thread
     */
    public void finish() {
        stopSockets();
    }

    public void releasePlayer() {
        audioPlayer.releasePlayer();
    }

    class KeepConnectionTread extends Thread {
        final private int term = 120000;
        private boolean isRun = false;

        @Override
        public void run() {
            isRun = true;
            String op = buildOpStr(new OperatorEntity(OperaterCode.OpDummy));
            while (isRun && !interrupted()) {
                try {
                    Thread.sleep(term);
                    if (chatSocket != null && chatSocket.isConnected()) {
                        sendOp(chatSocket, op);
                    }
                    if (playerSocket != null && playerSocket.isConnected() && !isRecording()) {
                        sendOp(playerSocket, op);
                    }

                    WsLog.d("keep alive op sended");
                } catch (IOException e) {
                    e.printStackTrace();
                    if (listener != null) {
                        listener.onSocketError(chatSocket);
                    }
                } catch (InterruptedException e) {
                    e.printStackTrace();
                }
            }
        }

        public void stopRun() {
            isRun = false;
            interrupt();
        }

    }

    private KeepConnectionTread keepConnection;

    public void startKeepConnection() {
        if (keepConnection != null) {
            keepConnection.stopRun();
            keepConnection = null;
        }
        keepConnection = new KeepConnectionTread();
        keepConnection.setPriority(Thread.MIN_PRIORITY + 2);
        keepConnection.setDaemon(true);
        keepConnection.start();
    }

    public void stopKeepConnection() {
        if (keepConnection != null) {
            keepConnection.stopRun();
            keepConnection = null;
        }
    }

    public Socket getChatSocket() {
        return chatSocket;
    }

    public Socket getMediaSocket() {
        return playerSocket;
    }
}
