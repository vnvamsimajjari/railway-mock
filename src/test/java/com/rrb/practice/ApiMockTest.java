package com.rrb.practice;
import org.junit.jupiter.api.Test;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import static org.junit.jupiter.api.Assertions.*;
class ApiMockTest {
 @Test void registrationAndQuestionLists() throws Exception {
  var qs=new QuestionBank(new ObjectMapper()).questions();
  var r=Registration.create("Test User","9876543210",2,qs);
  assertEquals("Medium",r.label());
  assertNotEquals(r.id(),Registration.create("Test User","9876543210",2,qs).id());
  assertThrows(IllegalArgumentException.class,()->Registration.create("Test","1234",2,qs));
  var a=new Attempt(3,0);a.choose(0,1);a.choose(2,0);
  assertEquals("1, 3",LocalResults.numbers(a,true));assertEquals("2",LocalResults.numbers(a,false));
 }
 @Test void duplicatesAndBrowserHistory() throws Exception {
  var mapper=new ObjectMapper();var bank=new QuestionBank(mapper);var service=new GeneratedQuestionService(mapper,bank,"test-key","test","code",URI.create("http://127.0.0.1:1/models/"));
  assertTrue(service.starterAvailable(List.of()));var store=new LocalResults(mapper);var prior=store.seen(store.recordQuestions(List.of(),bank.questions()));
  assertEquals(100,prior.size());assertFalse(service.starterAvailable(prior));
  assertTrue(GeneratedQuestionService.nearDuplicate("A shopkeeper bought a book for 250 rupees and sold it for 300 rupees.","A shopkeeper bought a book for 250 rupees and sold it for 300 rupees!"));
  assertFalse(GeneratedQuestionService.nearDuplicate("A shopkeeper bought a book for 250 rupees and sold it for 300 rupees.","A shopkeeper bought a book for 350 rupees and sold it for 500 rupees."));
 }
 @Test void generatedPaperViaHttp() throws Exception {
  ObjectMapper mapper=new ObjectMapper();QuestionBank bank=new QuestionBank(mapper);
  AtomicInteger calls=new AtomicInteger();AtomicInteger retries=new AtomicInteger();
  HttpServer server=HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);
  server.createContext("/models/test:generateContent",exchange->{
   try{
    assertEquals("test-key",exchange.getRequestHeaders().getFirst("x-goog-api-key"));
    String body=new String(exchange.getRequestBody().readAllBytes(),StandardCharsets.UTF_8);
    assertFalse(body.contains("9876543210"));
    if(retries.getAndIncrement()==0){exchange.sendResponseHeaders(503,-1);return;}
    int idx=calls.getAndIncrement();
    var schema=mapper.readTree(body).path("generationConfig").path("responseJsonSchema");assertEquals("array",schema.path("type").asText());int wanted=schema.path("maxItems").asInt();
    String section=idx<3?"Mathematics":idx<5?"Reasoning":"General Awareness";
    List<Question> qs=new ArrayList<>();
    for(int i=1;i<=wanted;i++)qs.add(new Question(i,section,"Synthetic fixture","Fixture "+section+" "+(idx*100+i),List.of("A","B","C","D"),0,"A method","An explanation"));
    if(idx==1)qs.set(0,new Question(1,section,"Synthetic fixture","Fixture "+section+" 1",List.of("A","B","C","D"),0,"A method","An explanation"));
    var output=mapper.writeValueAsString(Map.of("candidates",List.of(Map.of("finishReason","STOP","content",Map.of("parts",List.of(Map.of("text",mapper.writeValueAsString(qs))))))));
    byte[] bytes=output.getBytes(StandardCharsets.UTF_8);exchange.sendResponseHeaders(200,bytes.length);exchange.getResponseBody().write(bytes);
   }catch(Throwable ex){exchange.sendResponseHeaders(500,-1);}finally{exchange.close();}
  });server.start();
  try{
   var service=new GeneratedQuestionService(mapper,bank,"test-key","test","code",URI.create("http://127.0.0.1:"+server.getAddress().getPort()+"/models/"));
   assertThrows(IllegalArgumentException.class,()->service.paper(2,"incorrect",List.of()));
   var generated=service.paper(2,"9876543210",List.of());
   assertEquals(8,retries.get());assertEquals(100,generated.size());assertEquals(100,generated.get(99).id());assertEquals(7,calls.get());
   assertThrows(IllegalStateException.class,()->service.paper(3,"9876543210",List.of()));assertEquals(7,calls.get());
  }finally{server.stop(0);}
 }
}
