package com.windnsoft.smartwalkietalkie.MediaControl;

import android.os.Handler;

import com.windnsoft.smartwalkietalkie.General.WsLog;
import com.windnsoft.smartwalkietalkie.SocketControl.OnOpeaterListener;

import org.xiph.vorbis.player.VorbisPlayer;
import org.xiph.vorbis.recorder.VorbisRecorder;

import java.io.InputStream;
import java.io.OutputStream;

/**
 * Created by Windn(Windnsoft@gmail.com) on 2016.
 */
public class VorbisControl {
    String TAG = "Windn:VorbisControl";

    VorbisPlayer vorbisPlayer;
    VorbisRecorder vorbisRecorder;
    EncodeConfig config;

    public VorbisControl(EncodeConfig config) {
        this.config = config;
    }

    /**
     * Triggered when the startPlay recording button is pressed
     */
    public void startRecording(OutputStream outputStream, Handler handler) {

        //Check if we are already recording
        if (vorbisRecorder == null || vorbisRecorder.isStopped()) {

            try {
                //Create our recorder if necessary
                if (vorbisRecorder == null) {
                    vorbisRecorder = new VorbisRecorder(outputStream, handler);
                }

                //Start recording with selected encoding options
                vorbisRecorder.start(config.sampleRate, config.channels, config.quiality);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    public void prepareRecorder(OutputStream outputStream,Handler handler){
        if (vorbisRecorder == null)
            vorbisRecorder.stop();
        vorbisRecorder = null;
        vorbisRecorder = new VorbisRecorder(outputStream, handler);

    }


    /**
     * Stops recording recording
     */
    public void stopRecording() {
        if (vorbisRecorder != null && vorbisRecorder.isRecording()) {
            vorbisRecorder.stop();
            vorbisRecorder = null;
        }
    }

    /**
     * Starts playing the recorded file
     */
    public void startPlay(InputStream stream, Handler handler, OnOpeaterListener listener) {
        WsLog.w("//Checks whether the vorbis player is playing");
        if (vorbisPlayer == null) {
            vorbisPlayer = new VorbisPlayer(stream, handler, listener);
        }

        if (vorbisPlayer.isStopped()) {
            try {
                vorbisPlayer.start();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    public void resetStat(){
        vorbisPlayer.resetState();
    }

    /**
     * Stop playing the vorbis audio
     */
    public void stopPlay() {
        if (vorbisPlayer != null) {
            vorbisPlayer.stop();
            vorbisPlayer = null;
        }
    }

}
