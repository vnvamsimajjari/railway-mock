package com.rrb.practice;

import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.databind.node.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.net.URI;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.*;

/** Server-side API integration. Generated questions are practice, never official RRB questions. */
@Service
public class GeneratedQuestionService {
    private final ObjectMapper mapper;
    private final String apiKey, model;
    private final URI endpoint;
    private final HttpClient client;
    private final Set<String> seen = new HashSet<>();
    private final Map<String,List<String>> prior = new HashMap<>();
    private long lastStarted;
    private final java.util.concurrent.locks.ReentrantLock generationLock=new java.util.concurrent.locks.ReentrantLock();
    private long deadlineNanos;
    private String workingModel;
    static final int PAPER_TIMEOUT_SECONDS=180;
    private java.time.LocalDate quotaDay;
    private int dailyPapers, dailyCalls;
    private final Map<String,Integer> dailyNumbers=new HashMap<>();
    private static final int MAX_PAPERS=4, MAX_CALLS=45, MAX_PER_NUMBER=2;
    private static final org.slf4j.Logger LOG=org.slf4j.LoggerFactory.getLogger(GeneratedQuestionService.class);
    private final List<Question> starter,previous;
    private final Set<String> archiveHashes;
    @Autowired
    public GeneratedQuestionService(ObjectMapper mapper, QuestionBank bank, PreviousQuestionBank previous,
        @Value("${mock.gemini.key:}") String apiKey,
        @Value("${mock.gemini.model:}") String model,
        @Value("${mock.generation.password:}") String password) {
        this(mapper,bank,previous.questions(),apiKey,model,URI.create("https://generativelanguage.googleapis.com/v1beta/models/"));
    }
    GeneratedQuestionService(ObjectMapper mapper,QuestionBank bank,String key,String model,String password,URI endpoint){this(mapper,bank,List.of(),key,model,endpoint);}
    GeneratedQuestionService(ObjectMapper mapper,QuestionBank bank,List<Question> previous,String key,String model,URI endpoint){
        this.previous=List.copyOf(previous);this.archiveHashes=loadArchiveHashes();this.mapper=mapper;this.apiKey=key;this.model=model;this.endpoint=endpoint;
        client=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15)).build();
        for(Question q:bank.questions()) remember(q);
        starter=bank.questions();
    }
    public boolean enabled(){return !apiKey.isBlank()&&model.matches("[a-zA-Z0-9._-]+");}
    private void resetDay(){var day=java.time.LocalDate.now(java.time.ZoneId.of("Asia/Kolkata"));if(!day.equals(quotaDay)){quotaDay=day;dailyPapers=0;dailyCalls=0;dailyNumbers.clear();}}
    private String numberHash(String mobile) throws Exception{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(mobile.getBytes(StandardCharsets.UTF_8)));}
    private void reservePaper(String mobile) throws Exception {
        if(!enabled()||mobile==null||!mobile.matches("[6-9][0-9]{9}"))throw new IllegalArgumentException("Generation unavailable or invalid number.");resetDay();String number=numberHash(mobile);
        if(dailyPapers>=MAX_PAPERS||dailyNumbers.getOrDefault(number,0)>=MAX_PER_NUMBER)throw new IllegalStateException("Free generation quota reached.");
        long now=System.currentTimeMillis();if(now-lastStarted<120000)throw new IllegalStateException("Please wait two minutes before requesting another generated paper.");lastStarted=now;dailyPapers++;dailyNumbers.merge(number,1,Integer::sum);
    }
    static String normalized(String q){return java.text.Normalizer.normalize(q,java.text.Normalizer.Form.NFKC).toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]","");}
    private static Set<String> loadArchiveHashes(){try(var in=GeneratedQuestionService.class.getResourceAsStream("/archive-stem-hashes.txt")){if(in==null)return Set.of();return Set.copyOf(new String(in.readAllBytes(),StandardCharsets.UTF_8).lines().filter(x->x.matches("[a-f0-9]{64}")).toList());}catch(Exception ex){throw new IllegalStateException("Archive index unavailable",ex);}}
    private static String stemHash(String stem){try{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(normalized(stem).getBytes(StandardCharsets.UTF_8)));}catch(Exception ex){throw new IllegalStateException(ex);}}
    // Same numbers and substantially same wording must not become a new question.
    static String signature(String q){
        return q.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}. ]"," ").replaceAll("\\s+"," ").strip();
    }
    static boolean nearDuplicate(String a,String b){
        if(normalized(a).equals(normalized(b)))return true;
        var nums=java.util.regex.Pattern.compile("\\d+(?:\\.\\d+)?");
        var na=nums.matcher(a).results().map(java.util.regex.MatchResult::group).sorted().toList();
        var nb=nums.matcher(b).results().map(java.util.regex.MatchResult::group).sorted().toList();
        if(!na.equals(nb))return false;
        Set<String> x=new HashSet<>(Arrays.asList(signature(a).split(" "))),y=new HashSet<>(Arrays.asList(signature(b).split(" ")));
        if(x.size()<4||y.size()<4)return false;
        var union=new HashSet<>(x);union.addAll(y);x.retainAll(y);
        return (double)x.size()/union.size()>=0.78;
    }
    private void remember(Question q){seen.add(normalized(q.q()));prior.computeIfAbsent(q.section(),k->new ArrayList<>()).add(q.q());}
    public boolean starterAvailable(List<LocalResults.SeenQuestion> history){
        Set<String> old=new HashSet<>();for(var q:history)old.add(normalized(q.stem()));
        return starter.stream().noneMatch(q->old.contains(normalized(q.q())));
    }
    public List<Question> archivedPaper(List<LocalResults.SeenQuestion> history) {
        Set<String> used=new HashSet<>();for(var q:history)used.add(normalized(q.stem()));
        List<Question> result=new ArrayList<>();
        for(var e:List.of(Map.entry("Mathematics",30),Map.entry("Reasoning",30),Map.entry("General Awareness",40))){
            List<Question> candidates=new ArrayList<>(previous.stream().filter(q->e.getKey().equals(q.section())).toList());
            Collections.shuffle(candidates);int added=0;
            for(Question q:candidates){if(added==e.getValue())break;
                if(used.contains(normalized(q.q()))||history.stream().anyMatch(h->h.section().equals(q.section())&&nearDuplicate(h.stem(),q.q()))||result.stream().anyMatch(x->x.section().equals(q.section())&&nearDuplicate(x.q(),q.q())))continue;
                used.add(normalized(q.q()));result.add(q.renumber(result.size()+1));added++;}
            if(added!=e.getValue())throw new IllegalStateException("Not enough unseen previous-paper questions in "+e.getKey()+".");
        }
        return List.copyOf(result);
    }
    public List<Question> localPaper(int level,List<LocalResults.SeenQuestion> history){
        if(level<1||level>3)throw new IllegalArgumentException("Invalid difficulty.");
        Set<String> used=new HashSet<>();for(var x:history)used.add(normalized(x.stem()));
        List<Question> out=new ArrayList<>();LocalQuestionFactory factory=new LocalQuestionFactory(new Random());
        for(var e:List.of(Map.entry("Mathematics",30),Map.entry("Reasoning",30),Map.entry("General Awareness",40))){
            String section=e.getKey();int half=e.getValue()/2;
            List<Question> rows=new ArrayList<>();List<Question> priorCandidates=new ArrayList<>(previous.stream().filter(q->section.equals(q.section())).toList());Collections.shuffle(priorCandidates);
            for(Question q:priorCandidates){if(rows.size()==half)break;if(used.contains(normalized(q.q()))||history.stream().anyMatch(h->section.equals(h.section())&&nearDuplicate(h.stem(),q.q())))continue;
                used.add(normalized(q.q()));rows.add(q);}
            if(rows.size()!=half)throw new IllegalStateException("Not enough unseen previous-paper questions for "+section+".");
            var fresh=new ArrayList<Question>();var awareness=section.equals("General Awareness")?factory.awareness():List.<Question>of();
            int models=section.equals("Mathematics")?15:12;
            List<Integer> order=new ArrayList<>();for(int k=0;k<models;k++)order.add(k);Collections.shuffle(order);
            for(int i=0;i<1000&&fresh.size()<half;i++){
                Question q;if(section.equals("General Awareness")){if(i>=awareness.size())break;q=awareness.get(i);}
                else if(section.equals("Mathematics"))q=factory.math(order.get(i%models),level);
                else q=factory.reasoning(order.get(i%models),level);
                if(used.contains(normalized(q.q()))||archiveHashes.contains(stemHash(q.q()))||history.stream().anyMatch(h->section.equals(h.section())&&nearDuplicate(h.stem(),q.q())))continue;
                used.add(normalized(q.q()));fresh.add(q);
            }
            if(fresh.size()!=half)throw new IllegalStateException("Not enough unseen new practice questions for "+section+".");
            rows.addAll(fresh);Collections.shuffle(rows);for(Question q:rows)out.add(q.renumber(out.size()+1));
        }
        return List.copyOf(out);
    }
    public List<Question> paper(int level,String mobile,List<LocalResults.SeenQuestion> history) throws Exception {
        return paper(level,mobile,history,n->{});
    }
    public List<Question> paper(int level,String mobile,List<LocalResults.SeenQuestion> history,java.util.function.IntConsumer progress) throws Exception {
        if(!generationLock.tryLock())throw new IllegalStateException("Another paper is currently generating.");
        try{deadlineNanos=System.nanoTime()+Duration.ofSeconds(PAPER_TIMEOUT_SECONDS).toNanos();workingModel=model;
            return generate(level,mobile,history,progress);
        }finally{generationLock.unlock();}
    }
    private List<Question> generate(int level,String mobile,List<LocalResults.SeenQuestion> history,java.util.function.IntConsumer progress) throws Exception {
        if(level<1||level>3)throw new IllegalArgumentException("Invalid difficulty.");
        
        reservePaper(mobile);
        List<Question> result=new ArrayList<>();Set<String> used=new HashSet<>(seen);
        for(var q:history)used.add(normalized(q.stem()));
        for(var entry:List.of(Map.entry("Mathematics",30),Map.entry("Reasoning",30),Map.entry("General Awareness",40))){
            var section=entry.getKey(); int count=entry.getValue();
            List<String> old=new ArrayList<>(prior.getOrDefault(section,List.of()));
            for(var q:history)if(section.equals(q.section())&&!old.contains(q.stem()))old.add(q.stem());
            List<Question> sectionQuestions=new ArrayList<>();List<Question> candidates=new ArrayList<>(previous.stream().filter(q->q.section().equals(section)).toList());Collections.shuffle(candidates);
            // Draw disjoint prior questions, balancing actual-paper material with fresh API generation.
            // Difficulty is applied by the AI for the new part; archived items preserve original wording.
            for(Question q:candidates){if(sectionQuestions.size()>=count/2)break;if(used.contains(normalized(q.q()))||old.stream().anyMatch(stem->nearDuplicate(stem,q.q())))continue;used.add(normalized(q.q()));old.add(q.q());sectionQuestions.add(q);}
            progress.accept(result.size()+sectionQuestions.size());
            if(!sectionQuestions.isEmpty()){
                try{sectionQuestions=enrichPrevious(section,sectionQuestions);}catch(Exception ex){LOG.warn("Previous-paper explanations unavailable for section={}; falling back to verified source key and formula hints.",section);}
            }
            int previousCount=sectionQuestions.size(),accepted=0,newCount=count-previousCount;
            for(int round=0;round<5&&accepted<newCount;round++){
                int needed=Math.min(20,newCount-accepted);List<Question> batch;
                try{batch=fetch(section,needed,old,level);}catch(com.fasterxml.jackson.core.JsonProcessingException|IllegalArgumentException ex){LOG.warn("Practice generation returned invalid JSON: section={}, requested={}",section,needed);continue;}
                int added=0;
                for(Question q:batch){if(accepted>=newCount||added>=needed)break;
                    if(q==null||!section.equals(q.section())||q.topic()==null||q.topic().isBlank()||q.q()==null||q.q().isBlank()||
                        q.options()==null||q.options().size()!=4||q.options().stream().anyMatch(o->o==null||o.isBlank())||
                        q.options().stream().map(String::strip).map(x->x.toLowerCase(Locale.ROOT)).distinct().count()!=4||
                        q.answer()<0||q.answer()>3||q.hint()==null||q.hint().isBlank()||q.explanation()==null||q.explanation().isBlank())continue;
                    if(used.contains(normalized(q.q()))||archiveHashes.contains(stemHash(q.q()))||old.stream().anyMatch(stem->nearDuplicate(stem,q.q())))continue;
                    used.add(normalized(q.q()));old.add(q.q());sectionQuestions.add(new Question(0,section,q.topic(),q.q(),List.copyOf(q.options()),q.answer(),q.hint(),q.explanation()));accepted++;added++;
                }
                progress.accept(result.size()+sectionQuestions.size());
                LOG.info("Practice generation section={} requested={} received={} accepted={} total={}",section,needed,batch.size(),added,accepted);
            }
            if(accepted!=newCount)throw new IllegalStateException("API returned incomplete section: "+section);Collections.shuffle(sectionQuestions);for(var q:sectionQuestions)result.add(q.renumber(result.size()+1));LOG.info("Mixed section={} previous={} fresh={}",section,previousCount,accepted);
        }
        result.forEach(this::remember);
        return List.copyOf(result);
    }
    private List<Question> fetch(String section,int count,List<String> old,int level) throws Exception {
        var topics=switch(section){
            case "Mathematics" -> "Number system, fractions, decimals, HCF/LCM, ratio and proportion, percentage, profit/loss, simple and compound interest, average, time and work, time and distance, mensuration, elementary algebra, geometry and statistics.";
            case "Reasoning" -> "Analogies, classification, directions, blood relations, syllogism, Venn diagrams, ordering and ranking, puzzles, data sufficiency, statements and conclusions, calendar, clock. Omit number-series, number-pattern and coding-decoding.";
            default -> "Indian history, freedom struggle, geography, polity, economics, general science through Class 10, environment, computer basics, transport, arts and culture, sports, government institutions. Use stable verifiable facts; do not invent current events or sources.";
        };
        String prompt="Produce "+count+" original RRB NTPC UNDERGRADUATE CBT-1 practice MCQs in English for section "+section+
            ". This is a syllabus-based practice generator, not official or leaked questions. Topics: "+topics+
            " Difficulty must be "+Registration.level(level)+": "+switch(level){case 1 -> "basic direct recall, easy single-step calculations;";case 2 -> "moderate multi-step calculations and applied reasoning;";default -> "challenging but UG syllabus appropriate multi-step problems and less obvious facts;";}+" four distinct options, exactly one correct answer, zero-based answer index. Verify every calculation and answer. "+
            "Hint must explain approach or formula and variable meanings but not reveal final answer. Explanation must be a worked solution or accurate brief rationale. "+
            "Do not reproduce old wording or repeat the same question, including rephrased scenarios with identical values. Use different data, people and situations; reuse concepts only. Use only the requested section. Generate exactly "+count+
            " JSON objects in one array with id,section,topic,q,options,answer,hint,explanation. Prior stems to exclude: "+
            mapper.writeValueAsString(old.subList(Math.max(0,old.size()-240),old.size()));
        ObjectNode req=mapper.createObjectNode();
        req.putArray("contents").addObject().putArray("parts").addObject().put("text",prompt);
        ObjectNode cfg=req.putObject("generationConfig");cfg.put("responseMimeType","application/json");cfg.put("maxOutputTokens",12288);
        ObjectNode schema=cfg.putObject("responseJsonSchema");schema.put("type","array");schema.put("minItems",count);schema.put("maxItems",count);ObjectNode item=schema.putObject("items");item.put("type","object");ObjectNode props=item.putObject("properties");for(String f:List.of("section","topic","q","hint","explanation"))props.putObject(f).put("type","string");props.putObject("id").put("type","integer");ObjectNode ans=props.putObject("answer");ans.put("type","integer");ans.put("minimum",0);ans.put("maximum",3);ObjectNode opts=props.putObject("options");opts.put("type","array");opts.put("minItems",4);opts.put("maxItems",4);opts.putObject("items").put("type","string");var required=item.putArray("required");for(String f:List.of("id","section","topic","q","options","answer","hint","explanation"))required.add(f);
        JsonNode parsed=invoke(req,section,count);
        return mapper.convertValue(parsed,mapper.getTypeFactory().constructCollectionType(List.class,Question.class));
    }
    private List<Question> enrichPrevious(String section,List<Question> source) throws Exception{
        List<Map<String,Object>> inputs=new ArrayList<>();for(int i=0;i<source.size();i++){Question q=source.get(i);inputs.add(Map.of("index",i,"question",q.q(),"options",q.options(),"verifiedAnswerIndex",q.answer()));}
        String instructions="For these actual archived RRB NTPC UG CBT-1 questions, provide a short non-answer hint (include formula and variable meanings where relevant) and a worked explanation or accurate rationale. Never alter the supplied correct answer index. Do not invent facts, and if the key appears questionable, leave explanation empty so the verified source key is displayed. Return index, answer (same zero-based key), hint and explanation. Inputs: "+mapper.writeValueAsString(inputs);
        ObjectNode req=mapper.createObjectNode();req.putArray("contents").addObject().putArray("parts").addObject().put("text",instructions);ObjectNode cfg=req.putObject("generationConfig");cfg.put("responseMimeType","application/json");cfg.put("maxOutputTokens",8192);
        ObjectNode schema=cfg.putObject("responseJsonSchema");schema.put("type","array");schema.put("minItems",source.size());schema.put("maxItems",source.size());ObjectNode item=schema.putObject("items");item.put("type","object");ObjectNode props=item.putObject("properties");props.putObject("index").put("type","integer");props.putObject("answer").put("type","integer");props.putObject("hint").put("type","string");props.putObject("explanation").put("type","string");for(String key:List.of("index","answer","hint","explanation")){if(!item.has("required"))item.putArray("required");((ArrayNode)item.get("required")).add(key);}
        JsonNode rows=invoke(req,section+" PYQ explanations",source.size());List<Question> out=new ArrayList<>(source);Set<Integer> visited=new HashSet<>();for(JsonNode row:rows){int i=row.path("index").asInt(-1);if(i<0||i>=source.size()||!visited.add(i)||row.path("answer").asInt(-1)!=source.get(i).answer())continue;String hint=row.path("hint").asText(),explanation=row.path("explanation").asText();if(hint.isBlank()||explanation.isBlank()||hint.length()>1200||explanation.length()>2400)continue;out.set(i,source.get(i).withRationale(hint,"Model-generated solution; answer checked against archived key. "+explanation));}return out;
    }
    private JsonNode invoke(ObjectNode req,String section,int count)throws Exception{
        String payload=mapper.writeValueAsString(req);
        HttpResponse<String> response=null;
        String activeModel=workingModel;
        for(int attempt=0;attempt<3;attempt++){
            long left=deadlineNanos-System.nanoTime();if(left<=0)throw new java.util.concurrent.TimeoutException("Paper preparation timed out.");
            HttpRequest request=HttpRequest.newBuilder(URI.create(endpoint.toString()+activeModel+":generateContent"))
                .timeout(Duration.ofNanos(Math.min(left,Duration.ofSeconds(50).toNanos()))).header("Content-Type","application/json").header("x-goog-api-key",apiKey)
                .POST(HttpRequest.BodyPublishers.ofString(payload)).build();
            if(dailyCalls>=MAX_CALLS)throw new IllegalStateException("Free generation quota reached.");dailyCalls++;response=client.send(request,HttpResponse.BodyHandlers.ofString());LOG.info("Practice provider response status={} section={} requested={}",response.statusCode(),section,count);
            int status=response.statusCode();
            if(status!=429&&status!=503)break;
            if(attempt==2)break;
            long delay=2L<<attempt;
            var retry=response.headers().firstValue("Retry-After");
            if(retry.isPresent()){
                try{delay=Math.max(delay,Long.parseLong(retry.get()));}catch(NumberFormatException ignored){
                    try{delay=Math.max(delay,java.time.Duration.between(java.time.ZonedDateTime.now(),java.time.ZonedDateTime.parse(retry.get(),java.time.format.DateTimeFormatter.RFC_1123_DATE_TIME)).toSeconds());}catch(Exception ignoredDate){}
                }
            }
            if(delay>30)break;
            if(status==503&&activeModel.equals("gemini-3.5-flash-lite"))activeModel="gemini-3.1-flash-lite";
            if(deadlineNanos-System.nanoTime()<=Duration.ofSeconds(delay).toNanos())throw new java.util.concurrent.TimeoutException("Paper preparation timed out.");
            Thread.sleep(delay*1000);
        }
        if(response.statusCode()!=200)throw new IllegalStateException("Question API unavailable (HTTP "+response.statusCode()+").");
        workingModel=activeModel;
        JsonNode tree=mapper.readTree(response.body());JsonNode candidate=tree.path("candidates").path(0);
        if(!"STOP".equals(candidate.path("finishReason").asText()))throw new IllegalStateException("Question API did not finish.");
        StringBuilder json=new StringBuilder();for(JsonNode part:candidate.path("content").path("parts"))if(!part.path("thought").asBoolean(false))json.append(part.path("text").asText(""));
        return mapper.readTree(json.toString());
    }
}
