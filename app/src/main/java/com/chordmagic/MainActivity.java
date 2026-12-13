package com.chordmagic;

import android.Manifest;
import android.content.pm.PackageManager;
import android.graphics.*;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import android.app.AlertDialog;
import androidx.activity.ComponentActivity;
import androidx.camera.core.*;
import androidx.camera.lifecycle.ProcessCameraProvider;
import com.google.mediapipe.framework.image.BitmapImageBuilder;
import com.google.mediapipe.framework.image.MPImage;
import com.google.mediapipe.tasks.core.BaseOptions;
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarker;
import com.google.mediapipe.tasks.vision.core.RunningMode;
import java.nio.ByteBuffer;
import java.util.*;
import java.util.concurrent.*;
import org.json.*;

public class MainActivity extends ComponentActivity {
 final ExecutorService worker=Executors.newSingleThreadExecutor();
 final int GREEN=0xff83dab8, BG=0xff142522;
 volatile boolean frozen=false, stopped=false;
 ProcessCameraProvider provider; HandLandmarker detector;
 long lastFrame; boolean ru; Board board; TextView status,fretsLabel,notes,sequence;
 LinearLayout candidates; Button freeze; Button[] stringButtons=new Button[6];
 int start=1; int[] frets={-2,-2,-2,-2,-2,-2};
 List<ChordEngine.Candidate> choices=Collections.emptyList(); ChordEngine.Candidate selected;
 JSONArray history=new JSONArray();
 String t(String a,String b){return ru?a:b;}
 int dp(float x){return (int)(x*getResources().getDisplayMetrics().density+.5f);}
 @Override public void onCreate(Bundle b){
  super.onCreate(b); ru=Locale.getDefault().getLanguage().equals("ru");
  getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
  try{history=new JSONArray(getPreferences(0).getString("sequence","[]"));}catch(Exception ignored){}
  LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setBackgroundColor(BG);root.setPadding(dp(8),dp(5),dp(8),dp(5));setContentView(root);
  TextView title=label("ChordMagic · 0.1",22);root.addView(title);
  board=new Board();root.addView(board,new LinearLayout.LayoutParams(-1,0,1.15f));
  status=label(t("Камера • калибровка 4 точками","Camera • 4-point calibration"),13);root.addView(status);
  LinearLayout bar=row();root.addView(bar);
  freeze=button(t("Стоп-кадр","Freeze"),()->{frozen=!frozen;freeze.setText(frozen?t("Продолжить","Resume"):t("Стоп-кадр","Freeze"));});
  equal(bar,freeze);equal(bar,button(t("Сетка","Grid"),()->{board.points.clear();board.calibrating=true;board.invalidate();status.setText(t("4 точки: 6-я у начала, 6-я у конца, 1-я у конца, 1-я у начала","4 points: low E near start, low E far end, high E far end, high E near start"));}));
  equal(bar,button(t("Пальцы","Use tips"),()->{int[] proposed=board.propose();if(proposed==null){toast(t("Нужна сетка и видимая кисть","Calibrate grid and show hand"));return;}frets=proposed;refresh();}));
  ScrollView scroll=new ScrollView(this);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1f));
  LinearLayout panel=new LinearLayout(this);panel.setOrientation(1);scroll.addView(panel);
  LinearLayout shift=row();panel.addView(shift);equal(shift,button("−",()->move(-1)));fretsLabel=label("",15);fretsLabel.setGravity(Gravity.CENTER);equal(shift,fretsLabel);equal(shift,button("+",()->move(1)));
  LinearLayout strings=row();panel.addView(strings);
  for(int i=0;i<6;i++){final int index=i;stringButtons[i]=button("",()->edit(index));equal(strings,stringButtons[i]);}
  notes=label("",14);panel.addView(notes);
  candidates=new LinearLayout(this);candidates.setOrientation(1);panel.addView(candidates);
  LinearLayout save=row();panel.addView(save);equal(save,button(t("Добавить","Add"),()->add()));equal(save,button(t("Отменить","Undo"),()->{if(history.length()>0)history.remove(history.length()-1);persist();}));equal(save,button(t("Копировать","Copy"),()->{android.content.ClipboardManager c=(android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE);c.setPrimaryClip(android.content.ClipData.newPlainText("ChordMagic",sequence.getText()));}));
  sequence=label("",15);panel.addView(sequence);
  root.addView(label(t("Зелёный: суставы • жёлтый: предполагаемые точки. ? — неизвестно.","Green: joints • yellow: proposed contacts. ? — unknown."),11));
  refresh();persist();
  if(checkSelfPermission(Manifest.permission.CAMERA)==PackageManager.PERMISSION_GRANTED)startCamera();else requestPermissions(new String[]{Manifest.permission.CAMERA},7);
 }
 TextView label(String s,int size){TextView v=new TextView(this);v.setText(s);v.setTextColor(0xffe6f4ee);v.setTextSize(size);v.setPadding(dp(3),dp(2),dp(3),dp(2));return v;}
 LinearLayout row(){LinearLayout r=new LinearLayout(this);r.setGravity(Gravity.CENTER_VERTICAL);return r;}
 Button button(String text,Runnable action){Button b=new Button(this);b.setText(text);b.setTextSize(12);b.setAllCaps(false);b.setMinWidth(0);b.setMinimumWidth(0);b.setPadding(dp(2),0,dp(2),0);b.setOnClickListener(v->action.run());return b;}
 void equal(LinearLayout r,View v){r.addView(v,new LinearLayout.LayoutParams(0,-2,1));}
 void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
 void move(int delta){int next=Math.max(1,Math.min(21,start+delta));if(next==start)return;for(int i=0;i<6;i++)if(frets[i]>0)frets[i]=Math.max(1,Math.min(24,frets[i]+next-start));start=next;board.invalidate();refresh();}
 void edit(int i){String[] values=new String[27];values[0]="?";values[1]="x";for(int j=0;j<=24;j++)values[j+2]=""+j;new AlertDialog.Builder(this).setTitle(t("Струна ","String ")+(6-i)).setSingleChoiceItems(values,frets[i]+2,(d,w)->{frets[i]=w-2;d.dismiss();refresh();}).setNegativeButton(android.R.string.cancel,null).show();}
 void refresh(){
  fretsLabel.setText(t("Лады ","Frets ")+start+"–"+(start+3));
  String[] names={"E","A","D","G","B","e"};for(int i=0;i<6;i++){int f=frets[i];stringButtons[i].setText(names[i]+"\n"+(f==-2?"?":f==-1?"x":""+f));}
  notes.setText(t("Ноты: ","Notes: ")+ChordEngine.notes(frets));
  choices=ChordEngine.find(frets);selected=choices.isEmpty()?null:choices.get(0);showChoices();board.invalidate();
 }
 void showChoices(){candidates.removeAllViews();if(choices.isEmpty()){candidates.addView(label(t("Нет точного совпадения. Уточни струны.","No exact match. Adjust strings."),13));return;}
  for(ChordEngine.Candidate c:choices){Button b=button((selected==c?"✓ ":"")+c.name+"    "+ChordEngine.format(c.frets)+"    ["+c.score+"]",()->{selected=c;showChoices();});b.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);candidates.addView(b);}}
 void add(){if(selected==null){toast(t("Выбери аккорд","Choose a chord"));return;}try{JSONObject o=new JSONObject();o.put("name",selected.name);o.put("frets",new JSONArray(selected.frets));o.put("timeMs",System.currentTimeMillis());history.put(o);persist();}catch(Exception e){toast(e.toString());}}
 void persist(){getPreferences(0).edit().putString("sequence",history.toString()).apply();StringJoiner j=new StringJoiner("  |  ");for(int i=0;i<history.length();i++){JSONObject o=history.optJSONObject(i);if(o!=null)j.add(o.optString("name"));}sequence.setText(j.toString());}
 @Override public void onRequestPermissionsResult(int r,String[] p,int[] g){super.onRequestPermissionsResult(r,p,g);if(r==7&&g.length>0&&g[0]==PackageManager.PERMISSION_GRANTED)startCamera();else status.setText(t("Нет разрешения камеры; ручной режим доступен","Camera permission denied; manual mode available"));}
 void startCamera(){
  var future=ProcessCameraProvider.getInstance(this);
  future.addListener(()->{try{
   if(stopped)return;provider=future.get();ImageAnalysis analysis=new ImageAnalysis.Builder().setTargetResolution(new android.util.Size(640,480)).setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888).setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST).build();
   analysis.setAnalyzer(worker,this::analyze);provider.unbindAll();provider.bindToLifecycle(this,CameraSelector.DEFAULT_BACK_CAMERA,analysis);
  }catch(Exception e){status.setText("Camera: "+e.getMessage());}},androidx.core.content.ContextCompat.getMainExecutor(this));
 }
 void analyze(ImageProxy image){
  try{
   if(frozen||stopped||android.os.SystemClock.elapsedRealtime()-lastFrame<100)return;
   lastFrame=android.os.SystemClock.elapsedRealtime();
   int w=image.getWidth(),h=image.getHeight();ImageProxy.PlaneProxy plane=image.getPlanes()[0];ByteBuffer bytes=plane.getBuffer();int stride=plane.getRowStride(),pixel=plane.getPixelStride();
   int[] argb=new int[w*h];
   for(int y=0;y<h;y++)for(int x=0;x<w;x++){int a=y*stride+x*pixel;argb[y*w+x]=0xff000000|((bytes.get(a)&255)<<16)|((bytes.get(a+1)&255)<<8)|(bytes.get(a+2)&255);}
   Bitmap raw=Bitmap.createBitmap(argb,w,h,Bitmap.Config.ARGB_8888);
   Matrix rotation=new Matrix();rotation.postRotate(image.getImageInfo().getRotationDegrees());Bitmap frame=Bitmap.createBitmap(raw,0,0,w,h,rotation,true);
   if(raw!=frame)raw.recycle();
   ArrayList<float[]> hands=new ArrayList<>();String err="";
   try{
    if(detector==null)detector=HandLandmarker.createFromOptions(this,HandLandmarker.HandLandmarkerOptions.builder().setBaseOptions(BaseOptions.builder().setModelAssetPath("hand_landmarker.task").build()).setRunningMode(RunningMode.IMAGE).setNumHands(1).build());
    MPImage input=new BitmapImageBuilder(frame).build();
    try{var result=detector.detect(input);for(var hand:result.landmarks()){float[] pts=new float[42];for(int i=0;i<21;i++){pts[i*2]=hand.get(i).x();pts[i*2+1]=hand.get(i).y();}hands.add(pts);}}finally{input.close();}
   }catch(Exception e){err="ML: "+e.getMessage();}
   final String error=err;runOnUiThread(()->{if(stopped||frozen)return;board.frame=frame;board.hands=hands;board.invalidate();if(!board.calibrating)status.setText(error.isEmpty()?t("Кистей: ","Hands: ")+hands.size():error);});
  }catch(Exception e){runOnUiThread(()->status.setText("Frame: "+e.getMessage()));}finally{image.close();}
 }
 @Override protected void onDestroy(){stopped=true;if(provider!=null)provider.unbindAll();worker.execute(()->{if(detector!=null)detector.close();});worker.shutdown();super.onDestroy();}
 class Board extends View {
  Bitmap frame; List<float[]> hands=new ArrayList<>(); ArrayList<PointF> points=new ArrayList<>();boolean calibrating=false;
  Paint p=new Paint(3);RectF dst=new RectF();Matrix grid=new Matrix();
  int[][] edges={{0,1},{1,2},{2,3},{3,4},{0,5},{5,6},{6,7},{7,8},{5,9},{9,10},{10,11},{11,12},{9,13},{13,14},{14,15},{15,16},{13,17},{0,17},{17,18},{18,19},{19,20}};
  Board(){super(MainActivity.this);}
  float boundary(int j){return (float)((1-Math.pow(2,-j/12.0))/(1-Math.pow(2,-4/12.0)));}
  boolean matrix(){if(points.size()!=4)return false;float[] dstPts=new float[8];for(int i=0;i<4;i++){dstPts[2*i]=points.get(i).x;dstPts[2*i+1]=points.get(i).y;}return grid.setPolyToPoly(new float[]{0,0,1,0,1,1,0,1},0,dstPts,0,4);}
  float x(float norm){return dst.left+norm*dst.width();}float y(float norm){return dst.top+norm*dst.height();}
  void line(Canvas c,float a,float b,float d,float e,int color,float width){p.setColor(color);p.setStrokeWidth(dp(width));c.drawLine(x(a),y(b),x(d),y(e),p);}
  void gridLine(Canvas c,float a,float b,float d,float e,int color){float[] v={a,b,d,e};grid.mapPoints(v);line(c,v[0],v[1],v[2],v[3],color,1.4f);}
  @Override protected void onDraw(Canvas c){
   super.onDraw(c);c.drawColor(0xff081311);
   if(frame==null)return;
   float scale=Math.min(getWidth()/(float)frame.getWidth(),getHeight()/(float)frame.getHeight());float w=frame.getWidth()*scale,h=frame.getHeight()*scale;dst.set((getWidth()-w)/2,(getHeight()-h)/2,(getWidth()+w)/2,(getHeight()+h)/2);p.setColor(-1);c.drawBitmap(frame,null,dst,p);
   if(matrix()){
    for(int s=0;s<6;s++)gridLine(c,0,s/5f,1,s/5f,0xff6ed6ff);
    for(int f=0;f<=4;f++){float k=boundary(f);gridLine(c,k,0,k,1,0xff6ed6ff);if(f<4){float[] q={(k+boundary(f+1))/2,0};grid.mapPoints(q);p.setColor(-1);p.setTextSize(dp(12));c.drawText(""+(start+f),x(q[0]),y(q[1])-dp(5),p);}}
   }
   for(float[] hand:hands){for(int[] e:edges)line(c,hand[2*e[0]],hand[2*e[0]+1],hand[2*e[1]],hand[2*e[1]+1],GREEN,2);
    for(int i=0;i<21;i++){p.setColor(i%4==0&&i>0?0xffffd66b:GREEN);c.drawCircle(x(hand[i*2]),y(hand[i*2+1]),dp(i%4==0&&i>0?5:3),p);}}
   p.setTextSize(dp(13));for(int i=0;i<points.size();i++){PointF q=points.get(i);p.setColor(0xffffd66b);c.drawCircle(x(q.x),y(q.y),dp(5),p);c.drawText(""+(i+1),x(q.x)+dp(7),y(q.y),p);}
   int[] proposal=propose();if(proposal!=null){for(int i=0;i<6;i++)if(proposal[i]>0){int j=proposal[i]-start;float[] q={(boundary(j)+boundary(j+1))/2,i/5f};grid.mapPoints(q);p.setColor(0xffffd66b);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(dp(2));c.drawCircle(x(q[0]),y(q[1]),dp(9),p);p.setStyle(Paint.Style.FILL);}}
  }
  int[] propose(){if(!matrix()||hands.isEmpty())return null;Matrix inv=new Matrix();if(!grid.invert(inv))return null;int[] f={-2,-2,-2,-2,-2,-2};float[] hand=hands.get(0);
   for(int tip:new int[]{4,8,12,16,20}){float[] q={hand[tip*2],hand[tip*2+1]};inv.mapPoints(q);if(q[0]<0||q[0]>1||q[1]<-.075||q[1]>1.075)continue;int s=Math.round(q[1]*5);if(s<0||s>5||Math.abs(q[1]*5-s)>.43)continue;
    int j=0;while(j<3&&q[0]>boundary(j+1))j++;f[s]=Math.max(f[s],start+j);
   }return f;}
  @Override public boolean onTouchEvent(android.view.MotionEvent e){if(e.getAction()!=MotionEvent.ACTION_UP)return true;if(!calibrating||dst.isEmpty())return true;float a=(e.getX()-dst.left)/dst.width(),b=(e.getY()-dst.top)/dst.height();if(a<0||a>1||b<0||b>1)return true;points.add(new PointF(a,b));if(points.size()==4){calibrating=false;status.setText(t("Сетка готова. Проверь совпадение.","Grid ready. Check alignment."));}else status.setText(t("Точка ","Point ")+(points.size()+1)+"/4");invalidate();return true;}
 }
}
