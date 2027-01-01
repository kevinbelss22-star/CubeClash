package com.cubeclash.game;

import android.content.Context;
import android.content.SharedPreferences;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.media.SoundPool;
import android.util.Log;

/** All audio is bundled offline; music and effects are independently switchable. */
final class GameAudio {
    private final SharedPreferences prefs;
    private MediaPlayer music;
    private SoundPool effects;
    private final int[] ids=new int[4];
    private boolean foreground;
    GameAudio(Context context){
        prefs=context.getSharedPreferences("cubeclash_audio",Context.MODE_PRIVATE);
        try{
            AudioAttributes attrs=new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build();
            music=MediaPlayer.create(context,R.raw.menu_music,attrs,0);
            if(music!=null){music.setLooping(true);music.setVolume(.32f,.32f);}
        }catch(RuntimeException e){Log.w("CubeClash","Music unavailable",e);}
        try{
            effects=new SoundPool.Builder().setMaxStreams(4).setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()).build();
            int[] resources={R.raw.ui_click,R.raw.ui_swish,R.raw.chest_open,R.raw.chest_reward};
            for(int i=0;i<ids.length;i++)ids[i]=effects.load(context,resources[i],1);
        }catch(RuntimeException e){Log.w("CubeClash","Effects unavailable",e);}
    }
    boolean musicOn(){return prefs.getInt("music",1)==1;}
    boolean effectsOn(){return prefs.getInt("effects",1)==1;}
    void toggleMusic(){prefs.edit().putInt("music",musicOn()?0:1).commit();update();}
    void toggleEffects(){prefs.edit().putInt("effects",effectsOn()?0:1).commit();if(effects!=null&&!effectsOn())try{effects.autoPause();}catch(RuntimeException ignored){}}
    void play(int index){if(foreground&&effectsOn()&&effects!=null&&index>=0&&index<ids.length)try{effects.play(ids[index],.58f,.58f,1,0,1f);}catch(RuntimeException ignored){}}
    void resume(){foreground=true;update();}
    void pause(){foreground=false;update();if(effects!=null)try{effects.autoPause();}catch(RuntimeException ignored){}}
    private void update(){if(music!=null)try{if(foreground&&musicOn())music.start();else if(music.isPlaying())music.pause();}catch(RuntimeException ignored){}}
    void release(){pause();if(music!=null){music.release();music=null;}if(effects!=null){effects.release();effects=null;}}
}
