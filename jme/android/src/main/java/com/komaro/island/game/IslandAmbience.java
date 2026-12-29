package com.komaro.island.game;

import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioTrack;
import java.util.Random;

/** Lightweight generated wind and distant surf ambience; no external audio files required. */
public final class IslandAmbience {
    private static final int RATE=22050;
    private volatile boolean running;
    private Thread worker;
    private AudioTrack track;

    public synchronized void start(){
        if(running)return;
        int min=AudioTrack.getMinBufferSize(RATE,AudioFormat.CHANNEL_OUT_MONO,AudioFormat.ENCODING_PCM_16BIT);
        if(min<=0)return;
        track=new AudioTrack(AudioManager.STREAM_MUSIC,RATE,AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT,Math.max(min,8192),AudioTrack.MODE_STREAM);
        if(track.getState()!=AudioTrack.STATE_INITIALIZED){track.release();track=null;return;}
        track.setStereoVolume(.32f,.32f);
        running=true;
        worker=new Thread(this::render,"komaro-ambience");
        worker.setDaemon(true);
        worker.start();
    }

    private void render(){
        short[] samples=new short[2048];
        Random random=new Random(49281);
        double phase=0,slow=0,filtered=0;
        try{
            track.play();
            while(running){
                for(int i=0;i<samples.length;i++){
                    phase+=2.0*Math.PI*73.0/RATE;
                    slow+=2.0*Math.PI*.075/RATE;
                    double noise=random.nextDouble()*2.0-1.0;
                    filtered=filtered*.965+noise*.035;
                    double gust=.45+.55*(.5+.5*Math.sin(slow));
                    double surf=Math.sin(phase)*.012;
                    double wind=filtered*.075*gust;
                    double low= Math.sin(phase*.17)*.009;
                    double value=Math.max(-1,Math.min(1,wind+surf+low));
                    samples[i]=(short)(value*32767);
                }
                if(running)track.write(samples,0,samples.length);
            }
        }catch(IllegalStateException ignored){}finally{
            try{track.pause();track.flush();}catch(Exception ignored){}
        }
    }

    public synchronized void stop(){
        running=false;
        if(worker!=null){try{worker.join(250);}catch(InterruptedException e){Thread.currentThread().interrupt();}worker=null;}
        if(track!=null){try{track.stop();}catch(Exception ignored){}track.release();track=null;}
    }
}
