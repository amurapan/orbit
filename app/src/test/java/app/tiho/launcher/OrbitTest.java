package app.tiho.launcher;

import static org.junit.Assert.*;

import java.util.*;
import org.junit.Test;

public class OrbitTest {
  @Test public void eachRayLaunchesWithAShortStroke(){
    for(int i=0;i<Orbit.SIZE;i++) {
      for (int length:new int[]{50,120,350}){
        assertEquals(i,Orbit.direction(length*Orbit.x(i),length*Orbit.y(i),40,-1));
      }
      assertEquals(-1,Orbit.direction(25*Orbit.x(i),25*Orbit.y(i),40,i));
    }
  }

  @Test public void centerCancelsAndNeverSelectsTheTopApp(){
    for(int previous=-1;previous<6;previous++){
      assertEquals(-1,Orbit.direction(0,0,0,previous));
      assertEquals(-1,Orbit.direction(-12,4,42,previous));
    }
  }

  @Test public void changingAngleUsesDeadband(){
    // At 32 degrees the top-right app is closest, but keep the existing top selection.
    assertEquals(1,select(32,-1));
    assertEquals(0,select(32,0));
    assertEquals(1,select(37,0));
    assertEquals(1,select(27,1));
    assertEquals(0,select(22,1));
    assertEquals(5,select(327,-1));
    assertEquals(0,select(327,0));
  }
  private static int select(double degrees,int previous){
    float x=(float)Math.sin(Math.toRadians(degrees));
    float y=-(float)Math.cos(Math.toRadians(degrees));
    return Orbit.direction(x*100,y*100,40,previous);
  }

  @Test public void oldListMigratesAndKeepsPositionsAfterRemoval(){
    List<String> old=Arrays.asList("a","b","c","d","e","f","g");
    List<String> seats=Orbit.arrange(Collections.emptyList(),old);
    assertEquals(old,seats);
    assertEquals(2,Orbit.count(seats));
    List<String> left=new ArrayList<>(old);
    left.remove("b");
    seats=Orbit.arrange(seats,left);
    assertEquals(Arrays.asList("a","","c","d","e","f","g"),seats);
    left.add("h");
    seats=Orbit.arrange(seats,left);
    assertEquals(Arrays.asList("a","h","c","d","e","f","g"),seats);
    assertEquals(seats,Orbit.arrange(seats,left));
  }
  @Test public void vacantPagesCollapseWithoutTurningRemainingDirections(){
    List<String> sparse=Arrays.asList("","","a","","","","","","","","","","","b","","","c");
    assertEquals(Arrays.asList("","","a","","","","","b","","","c"),Orbit.compact(sparse));
    assertEquals(1,Orbit.count(Collections.emptyList()));
    assertEquals("",Orbit.at(sparse,2000));
    assertEquals("c",Orbit.at(sparse,16));
  }
  @Test public void swapWithAnotherAppOrEmptySeat(){
    List<String> seats=Arrays.asList("a","b","c");
    assertEquals(Arrays.asList("c","b","a"),Orbit.swap(seats,2,0));
    assertEquals(Arrays.asList("a","","c","","","b"),Orbit.swap(seats,1,5));
    assertEquals(seats,Orbit.swap(seats,1,1250));
    assertEquals(Arrays.asList("a","b","c"),seats);
  }
  @Test public void randomizedEditsDoNotDuplicateOrDropFavorites(){
    Random rng=new Random(347);
    List<String> ids=new ArrayList<>();
    List<String> seats=new ArrayList<>();
    for(int i=0;i<1500;i++){
      if(ids.isEmpty()||rng.nextBoolean())ids.add("app "+i);
      else ids.remove(rng.nextInt(ids.size()));
      seats=Orbit.arrange(seats,ids);
      if(!seats.isEmpty() && rng.nextBoolean()){
        int j=seats.indexOf(ids.get(rng.nextInt(ids.size())));
        seats=Orbit.swap(seats,j,rng.nextInt(Orbit.count(seats)*6));
      }
      assertEquals(ids.size(),Orbit.occupied(seats).size());
      assertEquals(new HashSet<>(ids),new HashSet<>(Orbit.occupied(seats)));
      assertEquals(seats,Orbit.arrange(seats,Orbit.occupied(seats)));
    }
  }
}
