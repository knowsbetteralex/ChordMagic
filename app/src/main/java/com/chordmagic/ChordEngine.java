package com.chordmagic;
import java.util.*;

public final class ChordEngine {
 public static final int UNKNOWN=-2, MUTED=-1;
 public static final int[] TUNING={40,45,50,55,59,64};
 public static final String[] NOTES={"C","C#","D","Eb","E","F","F#","G","Ab","A","Bb","B"};
 private static final String[] SUFFIX={"","m","dim","aug","sus2","sus4","5","6","m6","7","maj7","m7","m7b5","dim7","mMaj7","add9","madd9","9","maj9","m9","11","m11","13","7b9","7#9","7#5","7b5","maj7#11","6/9"};
 private static final int[][] SHAPES={{0,4,7},{0,3,7},{0,3,6},{0,4,8},{0,2,7},{0,5,7},{0,7},{0,4,7,9},{0,3,7,9},{0,4,7,10},{0,4,7,11},{0,3,7,10},{0,3,6,10},{0,3,6,9},{0,3,7,11},{0,2,4,7},{0,2,3,7},{0,2,4,7,10},{0,2,4,7,11},{0,2,3,7,10},{0,2,4,5,7,10},{0,2,3,5,7,10},{0,2,4,5,7,9,10},{0,1,4,7,10},{0,3,4,7,10},{0,4,8,10},{0,4,6,10},{0,4,6,7,11},{0,2,4,7,9}};
 public static final class Candidate {
  public final String name; public final int[] frets; public final int score;
  Candidate(String n,int[] f,int s){name=n;frets=f.clone();score=s;}
 }
 public static String format(int[] f){StringJoiner j=new StringJoiner(" ");for(int v:f)j.add(v==UNKNOWN?"?":v==MUTED?"x":Integer.toString(v));return j.toString();}
 public static String notes(int[] f){StringJoiner j=new StringJoiner(" ");for(int i=0;i<6;i++)if(f[i]>=0){int n=TUNING[i]+f[i];j.add(NOTES[n%12]+(n/12-1));}return j.toString();}
 public static List<Candidate> find(int[] f){
  ArrayList<Candidate> all=new ArrayList<>(); int known=0;
  for(int n:f)if(n>=0)known++;
  if(known<2)return all;
  expand(f.clone(),0,0,all);
  all.sort(Comparator.comparingInt((Candidate c)->c.score).reversed().thenComparing(c->c.name).thenComparing(c->format(c.frets)));
  LinkedHashMap<String,Candidate> best=new LinkedHashMap<>();
  for(Candidate c:all)best.putIfAbsent(c.name+" "+format(c.frets),c);
  ArrayList<Candidate> result=new ArrayList<>(best.values());
  return result.subList(0,Math.min(10,result.size()));
 }
 private static void expand(int[] f,int i,int assumed,List<Candidate> out){
  if(i==6){match(f,assumed,out);return;}
  if(f[i]!=UNKNOWN){expand(f,i+1,assumed,out);return;}
  f[i]=MUTED;expand(f,i+1,assumed,out);f[i]=0;expand(f,i+1,assumed+1,out);f[i]=UNKNOWN;
 }
 private static void match(int[] f,int assumed,List<Candidate> out){
  int mask=0,bass=1000;
  for(int i=0;i<6;i++)if(f[i]>=0){int p=TUNING[i]+f[i];mask|=1<<(p%12);bass=Math.min(bass,p);}
  if(Integer.bitCount(mask)<2)return;
  for(int root=0;root<12;root++)for(int k=0;k<SHAPES.length;k++){
   int target=0;for(int p:SHAPES[k])target|=1<<((p+root)%12);
   if((mask&~target)!=0)continue;
   int missing=target&~mask;
   // Only allow omitted perfect fifths on extended chords, and omitted ninth/eleventh on 13ths.
   int allowed=0; if(SHAPES[k].length>=4)allowed|=1<<((root+7)%12);
   if(SUFFIX[k].equals("13"))allowed|=(1<<((root+2)%12))|(1<<((root+5)%12));
   if((missing&~allowed)!=0)continue;
   int s=100-7*Integer.bitCount(missing)-3*assumed-(bass%12==root?0:4);
   String name=NOTES[root]+SUFFIX[k]+(bass%12==root?"":"/"+NOTES[bass%12]);
   out.add(new Candidate(name,f,s));
  }
 }
}
