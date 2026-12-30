package com.rrb.practice;
import java.io.Serializable;
import java.util.List;
public record Question(int id,String section,String topic,String q,List<String> options,int answer,String hint,String explanation,List<Occurrence> history) implements Serializable {
    public record Occurrence(String date,int shift,int questionNumber,String section,int page,String paper) implements Serializable {}
    public Question { history=history==null?List.of():List.copyOf(history); }
    public Question(int id,String section,String topic,String q,List<String> options,int answer,String hint,String explanation){this(id,section,topic,q,options,answer,hint,explanation,List.of());}
    public Question renumber(int newId){return new Question(newId,section,topic,q,options,answer,hint,explanation,history);}
    public Question withRationale(String newHint,String newExplanation){return new Question(id,section,topic,q,options,answer,newHint,newExplanation,history);}
}
