package org.xiph.vorbis.player;

import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioTrack;
import android.os.Handler;
import android.os.Process;
import android.util.Log;

import com.windnsoft.smartwalkietalkie.General.WsStringUtil;
import com.windnsoft.smartwalkietalkie.SocketControl.OnOpeaterListener;
import com.windnsoft.smartwalkietalkie.SocketControl.SocketMediaControl;

import org.xiph.vorbis.decoder.DecodeFeed;
import org.xiph.vorbis.decoder.DecodeStreamInfo;
import org.xiph.vorbis.decoder.VorbisDecoder;

import java.io.IOException;
import java.io.InputStream;
import java.util.concurrent.atomic.AtomicReference;

/**
 * The VorbisPlayer is responsible for decoding a vorbis bitsream into raw PCM data to play to an {@link AudioTrack}
 * <p/>
 * <p/>
 * <p/>
 * This class is primarily intended as a demonstration of how to work with the JNI java interface {@link VorbisDecoder}
 * <p/>
 * User: vincent
 * Date: 3/28/13
 * Time: 10:17 AM
 */
public class VorbisPlayer implements Runnable {
    /**
     * Playing State which can either be stopped, playing, or reading the header before playing
     */
    private static enum PlayerState {
        PLAYING, STOPPED, READING_HEADER, BUFFERING
    }

    /**
     * Playing finished handler message
     */
    public static final int PLAYING_FINISHED = 46314;
    public static final int PLAYING_STOPED = 46310;

    /**
     * Playing failed handler message
     */
    public static final int PLAYING_FAILED = 46315;

    /**
     * Playing started handler message
     */
    public static final int PLAYING_STARTED = 46316;

    /**
     * Handler for sending status updates
     */
    private final Handler handler;

    /**
     * Logging tag
     */
    private static final String TAG = "VorbisPlayer";

    /**
     * The decode feed to read and write pcm/vorbis data respectively
     */
    private final DecodeFeed decodeFeed;

    /**
     * Current State of the vorbis player
     */
    private AtomicReference<PlayerState> currentState = new AtomicReference<PlayerState>(PlayerState.STOPPED);


    public void resetState() {
        currentState.set(PlayerState.READING_HEADER);
        decodeFeed.reset();
    }

    /**
     * Custom class to easily buffer and decode from a stream and write to an {@link AudioTrack}
     */
    private class BufferedDecodeFeed implements DecodeFeed {
        /**
         * The audio track to write the raw pcm bytes to
         */
        private AudioTrack audioTrack;

        /**
         * The initial buffer size
         */
        private final long bufferSize;

        /**
         * The input stream to decode from
         */
        private InputStream inputStream;

        /**
         * The amount of written pcm data to the audio track
         */
        private long writtenPCMData = 0;

        /**
         * Creates a decode feed that reads from a file and writes to an {@link AudioTrack}
         *
         * @param streamToDecode the stream to decode
         */
        private BufferedDecodeFeed(InputStream streamToDecode, long bufferSize) {
            if (streamToDecode == null) {
                throw new IllegalArgumentException("Stream to decode must not be null.");
            }
            this.inputStream = streamToDecode;
            this.bufferSize = bufferSize;
        }

        @Override
        public void reset() {
            SocketMediaControl.cleanInputStreamInThread(inputStream);
            currentState.set(PlayerState.READING_HEADER);
        }

        @Override
        public int readVorbisData(byte[] buffer, int amountToWrite) {
            //If the player is not playing or reading the header, return 0 to end the native decode method
            if (currentState.get() == PlayerState.STOPPED) {
                Log.w(TAG,"If the player is not playing or reading the header, return 0 to end the native decode method");
                return 0;
            }

            //Otherwise read from the file
            //todo 여기가 input read
            try {
                int read;
                do {
                    Log.d(TAG, "Reading...");
                    read = inputStream.read(buffer, 0, amountToWrite);
                    String str = new String(buffer, 0, 20);
                    Log.e(TAG,"Reading:"+ buffer+":"+str.replaceAll("\r","")+"\n"+ WsStringUtil.byteArrayToHex(buffer).replaceAll("\r","")+":");
//                    if (str.equals(OperaterCode.OpPrefix)) {
//                        WsLog.e("=== ok ====");
//                        String msg = new String(buffer);
//                        Arrays.fill(buffer,(byte)0);
//                        listener.onOperaterCame(msg.substring(OperaterCode.OpPrefix.length()));
//                        continue;
//                    } else {
//                        break;
//                    }
                } while (false);
                return read == -1 ? 0 : read;
            } catch (IOException e) {
                //There was a problem reading from the file
                Log.e(TAG, "Failed to read vorbis data from file.  Aborting.", e);
                return 0;
            }
        }

        @Override
        public void writePCMData(short[] pcmData, int amountToRead) {
            //If we received data and are playing, write to the audio track
            Log.d(TAG, "Writing data to track");
            if (pcmData != null && amountToRead > 0 && audioTrack != null && (isPlaying() || isBuffering())) {
                audioTrack.write(pcmData, 0, amountToRead);
                writtenPCMData += amountToRead;
                if (writtenPCMData >= bufferSize && isPlaying()) {
                    audioTrack.play();
                    currentState.set(PlayerState.PLAYING);
                }
            }
        }

        @Override
        public void stop() {
            if (!isStopped()) {
                //If we were in a State of buffering before we actually started playing, startPlay playing and write some silence to the track
//                if (currentState.get() == PlayerState.BUFFERING) {
//                    audioTrack.play();
//                    audioTrack.write(new byte[20000], 0, 20000);
//                }
                Log.e(TAG, "==== vorbis player stopped");
                handler.sendEmptyMessage(PLAYING_STOPED);
                //todo Closes the file input stream
                SocketMediaControl.cleanInputStreamInThread(inputStream);
                //Stop the audio track
//                if (audioTrack != null) {
//                    audioTrack.stop();
//                    audioTrack.release();
//                    audioTrack = null;
//                }
            }

            //Set our State to stopped
            currentState.set(PlayerState.STOPPED);
        }

        @Override
        public void start(DecodeStreamInfo decodeStreamInfo) {
            if (currentState.get() != PlayerState.READING_HEADER) {
                throw new IllegalStateException("Must read header first!");
            }
            if (decodeStreamInfo.getChannels() != 1 && decodeStreamInfo.getChannels() != 2) {
                throw new IllegalArgumentException("Channels can only be one or two");
            }
            if (decodeStreamInfo.getSampleRate() <= 0) {
                throw new IllegalArgumentException("Invalid sample rate, must be above 0");
            }

            //Create the audio track
            int channelConfiguration = decodeStreamInfo.getChannels() == 1 ? AudioFormat.CHANNEL_OUT_MONO : AudioFormat.CHANNEL_OUT_STEREO;
            int minSize = AudioTrack.getMinBufferSize((int) decodeStreamInfo.getSampleRate(), channelConfiguration, AudioFormat.ENCODING_PCM_16BIT);
            //todo audio track init
            if (audioTrack == null) {
                audioTrack = new AudioTrack(AudioManager.STREAM_MUSIC, (int) decodeStreamInfo.getSampleRate(), channelConfiguration, AudioFormat.ENCODING_PCM_16BIT, minSize, AudioTrack.MODE_STREAM);
                audioTrack.play();
            }

            //We're starting to read actual content
            currentState.set(PlayerState.BUFFERING);
        }

        @Override
        public void startReadingHeader() {
            if (isStopped()) {
                handler.sendEmptyMessage(PLAYING_STARTED);
                currentState.set(PlayerState.READING_HEADER);
            }
        }

    }

    OnOpeaterListener listener;

    /**
     * Constructs a player that will read from an {@link InputStream} and write to an {@link AudioTrack}
     *
     * @param audioDataStream the audio data stream to read from
     * @param handler         handler to send player status updates to
     */
    public VorbisPlayer(InputStream audioDataStream, Handler handler, OnOpeaterListener listener) {
        if (audioDataStream == null) {
            throw new IllegalArgumentException("Input stream must not be null.");
        }
        if (handler == null) {
            throw new IllegalArgumentException("Handler must not be null.");
        }
        this.decodeFeed = new BufferedDecodeFeed(audioDataStream, 24000);
        this.handler = handler;
        this.listener = listener;
    }

    /**
     * Constructs a player with a custom {@link DecodeFeed}
     *
     * @param decodeFeed the custom decode feed
     * @param handler    handler to send player status updates to
     */
    public VorbisPlayer(DecodeFeed decodeFeed, Handler handler) {
        if (decodeFeed == null) {
            throw new IllegalArgumentException("Decode feed must not be null.");
        }
        if (handler == null) {
            throw new IllegalArgumentException("Handler must not be null.");
        }
        this.decodeFeed = decodeFeed;
        this.handler = handler;
    }

    /**
     * Starts the audio recorder with a given sample rate and channels
     */
    @SuppressWarnings("all")
    public synchronized void start() {
        if (isStopped()) {
            new Thread(this).start();
        }
    }

    /**
     * Stops the player and notifies the decode feed
     */
    public synchronized void stop() {
        decodeFeed.stop();
    }

    @Override
    public void run() {
        //Start the native decoder
        Process.setThreadPriority(Process.THREAD_PRIORITY_URGENT_AUDIO);
        int result = VorbisDecoder.startDecoding(decodeFeed);
        switch (result) {
            case DecodeFeed.SUCCESS:
                Log.d(TAG, "Successfully finished decoding");
                handler.sendEmptyMessage(PLAYING_FINISHED);
                break;
            case DecodeFeed.INVALID_OGG_BITSTREAM:
                handler.sendEmptyMessage(PLAYING_FAILED);
                Log.e(TAG, "Invalid ogg bitstream error received");
                break;
            case DecodeFeed.ERROR_READING_FIRST_PAGE:
                handler.sendEmptyMessage(PLAYING_FAILED);
                Log.e(TAG, "Error reading first page error received");
                break;
            case DecodeFeed.ERROR_READING_INITIAL_HEADER_PACKET:
                handler.sendEmptyMessage(PLAYING_FAILED);
                Log.e(TAG, "Error reading initial header packet error received");
                break;
            case DecodeFeed.NOT_VORBIS_HEADER:
                handler.sendEmptyMessage(PLAYING_FAILED);
                Log.e(TAG, "Not a vorbis header error received");
                break;
            case DecodeFeed.CORRUPT_SECONDARY_HEADER:
                handler.sendEmptyMessage(PLAYING_FAILED);
                Log.e(TAG, "Corrupt secondary header error received");
                break;
            case DecodeFeed.PREMATURE_END_OF_FILE:
                handler.sendEmptyMessage(PLAYING_FAILED);
                Log.e(TAG, "Premature end of file error received");
                break;
        }
    }

    /**
     * Checks whether the player is currently playing
     *
     * @return <code>true</code> if playing, <code>false</code> otherwise
     */
    public synchronized boolean isPlaying() {
        return currentState.get() == PlayerState.PLAYING;
    }

    /**
     * Checks whether the player is currently stopped (not playing)
     *
     * @return <code>true</code> if playing, <code>false</code> otherwise
     */
    public synchronized boolean isStopped() {
        return currentState.get() == PlayerState.STOPPED;
    }

    /**
     * Checks whether the player is currently reading the header
     *
     * @return <code>true</code> if reading the header, <code>false</code> otherwise
     */
    public synchronized boolean isReadingHeader() {
        return currentState.get() == PlayerState.READING_HEADER;
    }

    /**
     * Checks whether the player is currently buffering
     *
     * @return <code>true</code> if buffering, <code>false</code> otherwise
     */
    public synchronized boolean isBuffering() {
        return currentState.get() == PlayerState.BUFFERING;
    }
}
