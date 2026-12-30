package com.rrb.practice;
import org.junit.jupiter.api.Test;
import com.fasterxml.jackson.databind.ObjectMapper;
import static org.junit.jupiter.api.Assertions.*;
class AttemptTest {
 @Test void checksBankAndScore() throws Exception {
  var qs=new QuestionBank(new ObjectMapper()).questions();
  assertEquals(100,qs.size());
  assertEquals(30,qs.stream().filter(q->q.section().equals("Mathematics")).count());
  assertEquals(30,qs.stream().filter(q->q.section().equals("Reasoning")).count());
  assertEquals(40,qs.stream().filter(q->q.section().equals("General Awareness")).count());
  var a=new Attempt(100,0);
  a.choose(0,qs.get(0).answer()); a.choose(1,(qs.get(1).answer()+1)%4);
  a.mark(1);a.hint(0);a.go(50);
  assertEquals(1,a.result(qs,null).correct());assertEquals(1,a.result(qs,null).wrong());
  assertEquals(98,a.result(qs,null).skipped());assertEquals(2.0/3,a.result(qs,null).score(),0.0001);
  assertEquals(5400,a.remaining(0));assertEquals(0,a.remaining(5400000));
  assertTrue(a.marked(1));assertTrue(a.hintSeen(0));assertEquals(50,a.current());
  a.submit();a.choose(1,null);assertEquals(2,a.answered());
 }
 @Test void breakWindowAndTimer(){
  var a=new Attempt(100,0);assertEquals(2,a.breaksRemaining(0));assertTrue(a.requestBreak(1000));assertTrue(a.breakActive());a.choose(0,1);assertNull(a.answer(0));assertFalse(a.requestBreak(2000));assertEquals(5398,a.remaining(2000));a.resume();assertTrue(a.requestBreak(3000));a.resume();assertFalse(a.requestBreak(4000));assertEquals(1,a.breaksRemaining(3601000));assertTrue(a.requestBreak(3601000));a.resume();assertFalse(a.requestBreak(5400000));
 }
}
