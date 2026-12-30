package com.rrb.practice;
import org.junit.jupiter.api.Test;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import java.net.*;import java.nio.charset.StandardCharsets;import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
class PreviousQuestionTest{
@Test void archivedSourceMetadata()throws Exception{var bank=new PreviousQuestionBank(new ObjectMapper());assertEquals(900,bank.questions().size());assertEquals(270,bank.questions().stream().filter(x->x.section().equals("Mathematics")).count());assertEquals(10,bank.questions().stream().filter(x->x.history().size()>1).count());var h=bank.questions().stream().filter(x->x.q().contains("leading Indian political leaders")).findFirst().orElseThrow().history();assertEquals(2,h.size());assertEquals("2025-08-13",h.get(0).date());assertEquals(2,h.get(0).shift());assertEquals(20,h.get(0).questionNumber());assertEquals(35,h.get(1).questionNumber());}
@Test void instantArchivedPaperDoesNotRequireApiAndDoesNotRepeat()throws Exception{
var mapper=new ObjectMapper();var bank=new QuestionBank(mapper);var previous=new PreviousQuestionBank(mapper);
var svc=new GeneratedQuestionService(mapper,bank,previous.questions(),"","",URI.create("http://127.0.0.1:1/models/"));
assertFalse(svc.enabled());var first=svc.archivedPaper(List.of());assertEquals(100,first.size());
assertEquals(30,first.stream().filter(q->q.section().equals("Mathematics")).count());assertEquals(30,first.stream().filter(q->q.section().equals("Reasoning")).count());assertEquals(40,first.stream().filter(q->q.section().equals("General Awareness")).count());
assertTrue(first.stream().allMatch(q->!q.history().isEmpty()));
var history=first.stream().map(q->new LocalResults.SeenQuestion(q.section(),q.q())).toList();
var second=svc.archivedPaper(history);assertEquals(100,second.size());assertEquals(200,java.util.stream.Stream.concat(first.stream(),second.stream()).map(q->GeneratedQuestionService.normalized(q.q())).distinct().count());assertEquals("Previous papers (mixed difficulty)",Registration.level(4));
}
@Test void locallyGeneratedMixedWithoutApi()throws Exception{
var mapper=new ObjectMapper();var bank=new QuestionBank(mapper);var previous=new PreviousQuestionBank(mapper);
var svc=new GeneratedQuestionService(mapper,bank,previous.questions(),"","",URI.create("http://127.0.0.1:1/models/"));
var first=svc.localPaper(1,List.of());var history=first.stream().map(q->new LocalResults.SeenQuestion(q.section(),q.q())).toList();var second=svc.localPaper(3,history);
for(var paper:List.of(first,second)){assertEquals(100,paper.size());assertEquals(50,paper.stream().filter(q->!q.history().isEmpty()).count());assertEquals(30,paper.stream().filter(q->q.section().equals("Mathematics")).count());assertEquals(30,paper.stream().filter(q->q.section().equals("Reasoning")).count());assertEquals(40,paper.stream().filter(q->q.section().equals("General Awareness")).count());assertTrue(paper.stream().allMatch(q->q.options().stream().distinct().count()==4&&q.answer()>=0&&q.answer()<4));}
assertEquals(200,java.util.stream.Stream.concat(first.stream(),second.stream()).map(q->GeneratedQuestionService.normalized(q.q())).distinct().count());
}
@Test void localTemplateOptionsAndMediumPaper()throws Exception{
var factory=new LocalQuestionFactory(new Random(729));
for(int difficulty=1;difficulty<=3;difficulty++)for(int j=0;j<600;j++){
for(var q:List.of(factory.math(j,difficulty),factory.reasoning(j,difficulty))){assertEquals(4,q.options().stream().distinct().count());assertTrue(q.answer()>=0&&q.answer()<4);assertFalse(q.explanation().isBlank());}}
var mapper=new ObjectMapper();var bank=new QuestionBank(mapper);var previous=new PreviousQuestionBank(mapper);
var svc=new GeneratedQuestionService(mapper,bank,previous.questions(),"","",URI.create("http://127.0.0.1:1/models/"));
var paper=svc.localPaper(2,List.of());assertEquals(100,paper.size());assertEquals(50,paper.stream().filter(q->q.history().isEmpty()).count());
}
@Test void halfPriorHalfNew()throws Exception{var mapper=new ObjectMapper();var bank=new QuestionBank(mapper);var previous=new PreviousQuestionBank(mapper);HttpServer server=HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);server.createContext("/models/test:generateContent",exchange->{try{var req=mapper.readTree(exchange.getRequestBody());var schema=req.path("generationConfig").path("responseJsonSchema");int n=schema.path("maxItems").asInt();var prompt=req.path("contents").path(0).path("parts").path(0).path("text").asText();List<Object> rows=new ArrayList<>();if(schema.path("items").path("properties").has("index")){var input=mapper.readTree(prompt.substring(prompt.indexOf("Inputs: ")+8));for(var e:input)rows.add(Map.of("index",e.path("index").asInt(),"answer",e.path("verifiedAnswerIndex").asInt(),"hint","Consider each condition.","explanation","Verified key explanation."));}else{String section=prompt.contains("section Mathematics")?"Mathematics":prompt.contains("section Reasoning")?"Reasoning":"General Awareness";for(int i=0;i<n;i++)rows.add(new Question(i+1,section,"Synthetic","A new unique fixture "+section+" "+i,List.of("one","two","three","four"),0,"Method","Reason"));}String output=mapper.writeValueAsString(Map.of("candidates",List.of(Map.of("finishReason","STOP","content",Map.of("parts",List.of(Map.of("text",mapper.writeValueAsString(rows))))))));byte[] bytes=output.getBytes(StandardCharsets.UTF_8);exchange.sendResponseHeaders(200,bytes.length);exchange.getResponseBody().write(bytes);}catch(Exception ex){exchange.sendResponseHeaders(500,-1);}finally{exchange.close();}});server.start();try{var svc=new GeneratedQuestionService(mapper,bank,previous.questions(),"key","test",URI.create("http://127.0.0.1:"+server.getAddress().getPort()+"/models/"));var paper=svc.paper(1,"6000000000",List.of());assertEquals(100,paper.size());assertEquals(50,paper.stream().filter(q->!q.history().isEmpty()).count());assertEquals(50,paper.stream().filter(q->q.history().isEmpty()).count());assertEquals(100,paper.stream().map(q->GeneratedQuestionService.normalized(q.q())).distinct().count());assertEquals(30,paper.stream().filter(q->q.section().equals("Mathematics")).count());assertEquals(30,paper.stream().filter(q->q.section().equals("Reasoning")).count());assertEquals(40,paper.stream().filter(q->q.section().equals("General Awareness")).count());for(var q:paper)if(!q.history().isEmpty())assertTrue(q.explanation().contains("archived key"));}finally{server.stop(0);}}
}
