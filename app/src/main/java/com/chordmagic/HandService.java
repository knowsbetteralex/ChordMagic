package com.chordmagic;

import android.app.Service;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.*;
import com.google.mediapipe.framework.image.BitmapImageBuilder;
import com.google.mediapipe.framework.image.MPImage;
import com.google.mediapipe.tasks.core.BaseOptions;
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarker;
import com.google.mediapipe.tasks.vision.core.RunningMode;

// Native MediaPipe is intentionally isolated from the activity and camera.
public final class HandService extends Service {
 private HandlerThread thread;
 private Messenger messenger;
 private HandLandmarker detector;
 @Override public void onCreate(){super.onCreate();thread=new HandlerThread("HandInference");thread.start();messenger=new Messenger(new Handler(thread.getLooper(),this::handle));}
 @Override public IBinder onBind(Intent intent){return messenger.getBinder();}
 private boolean handle(Message msg){
  if(msg.what!=1||msg.replyTo==null)return true;
  Bundle in=msg.getData(),out=new Bundle();out.putInt("gen",in.getInt("gen"));out.putInt("id",in.getInt("id"));
  Bitmap bmp=null;MPImage image=null;
  try{
   byte[] jpeg=in.getByteArray("jpeg");if(jpeg==null||jpeg.length==0)throw new IllegalArgumentException("Empty frame");
   BitmapFactory.Options opts=new BitmapFactory.Options();opts.inPreferredConfig=Bitmap.Config.ARGB_8888;
   bmp=BitmapFactory.decodeByteArray(jpeg,0,jpeg.length,opts);if(bmp==null)throw new IllegalArgumentException("Cannot decode frame");
   if(detector==null)detector=HandLandmarker.createFromOptions(this,HandLandmarker.HandLandmarkerOptions.builder().setBaseOptions(BaseOptions.builder().setModelAssetPath("hand_landmarker.task").build()).setRunningMode(RunningMode.IMAGE).setNumHands(1).build());
   image=new BitmapImageBuilder(bmp).build();
   var result=detector.detect(image);if(!result.landmarks().isEmpty()){var hand=result.landmarks().get(0);float[] pts=new float[42];for(int i=0;i<21;i++){pts[i*2]=hand.get(i).x();pts[i*2+1]=hand.get(i).y();}out.putFloatArray("points",pts);}
  }catch(Throwable e){out.putString("error","ML: "+e.getClass().getSimpleName()+": "+String.valueOf(e.getMessage()));android.util.Log.e("ChordMagicML","Inference",e);}
  finally{if(image!=null){try{image.close();}catch(Throwable ignored){}}else if(bmp!=null&&!bmp.isRecycled())bmp.recycle();}
  Message reply=Message.obtain(null,2);reply.setData(out);try{msg.replyTo.send(reply);}catch(RemoteException ignored){}return true;
 }
 @Override public void onDestroy(){if(thread!=null){new Handler(thread.getLooper()).post(()->{if(detector!=null)try{detector.close();}catch(Throwable ignored){}thread.quitSafely();});}super.onDestroy();}
}
