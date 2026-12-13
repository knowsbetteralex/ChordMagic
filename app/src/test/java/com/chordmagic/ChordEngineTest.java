package com.chordmagic;
import org.junit.Test;
import static org.junit.Assert.*;
public class ChordEngineTest {
 @Test public void openC(){assertEquals("C",ChordEngine.find(new int[]{-1,3,2,0,1,0}).get(0).name);}
 @Test public void dm9(){assertTrue(ChordEngine.find(new int[]{-1,5,3,5,5,-1}).stream().anyMatch(c->c.name.equals("Dm9")));}
 @Test public void unknownDoesNotInventFromNothing(){assertTrue(ChordEngine.find(new int[]{-2,-2,-2,-2,-2,-2}).isEmpty());}
 @Test public void inversion(){assertTrue(ChordEngine.find(new int[]{0,3,2,0,1,0}).stream().anyMatch(c->c.name.equals("C/E")));}
 @Test public void unknownResolved(){assertTrue(ChordEngine.find(new int[]{-2,3,2,0,1,-2}).stream().anyMatch(c->c.name.equals("C")));}
}
