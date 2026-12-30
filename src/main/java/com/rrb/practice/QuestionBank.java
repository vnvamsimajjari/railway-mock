package com.rrb.practice;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import java.io.InputStream;
import java.util.*;
@Service
public class QuestionBank {
    private final List<Question> questions;
    public QuestionBank(ObjectMapper mapper) throws Exception {
        try(InputStream in=getClass().getResourceAsStream("/questions.json")){
            if(in==null) throw new IllegalStateException("Question bank missing");
            questions=List.copyOf(mapper.readValue(in,new TypeReference<List<Question>>(){}));
        }
        if(questions.size()!=100) throw new IllegalStateException("Expected 100 questions");
        for(int i=0;i<questions.size();i++){
            Question q=questions.get(i);
            if(q.id()!=i+1 || q.options().size()!=4 || new HashSet<>(q.options()).size()!=4 || q.answer()<0 || q.answer()>3 || q.hint().isBlank() || q.explanation().isBlank()) throw new IllegalStateException("Bad question "+q.id());
        }
    }
    public List<Question> questions(){ return questions; }
}
