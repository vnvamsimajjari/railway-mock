package com.rrb.practice;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import java.io.InputStream;
import java.util.*;
/** Selected text-readable archived CBT-1 UG response-sheet questions; no candidate information. */
@Service
public final class PreviousQuestionBank {
    private final List<Question> questions;
    public PreviousQuestionBank(ObjectMapper mapper)throws Exception{
        try(InputStream in=getClass().getResourceAsStream("/previous-questions.json")){
            if(in==null)throw new IllegalStateException("Previous question data missing");var worked = WorkedSolutions.load(mapper);
            List<Question> archived=mapper.readValue(in,new TypeReference<List<Question>>(){});
            questions=archived.stream().map(q -> WorkedSolutions.apply(q,worked)).toList();
        }
        Set<String> seen=new HashSet<>();for(Question q:questions){if(q.history().isEmpty()||q.options().size()!=4||q.answer()<0||q.answer()>3||!seen.add(q.section()+GeneratedQuestionService.normalized(q.q())))throw new IllegalStateException("Invalid previous-paper row "+q.id());for(var h:q.history())if(h.shift()<1||h.shift()>3||h.questionNumber()<1||!h.section().equals(q.section())||!h.date().matches("202[56]-[0-9]{2}-[0-9]{2}"))throw new IllegalStateException("Invalid paper history "+q.id());}
    }
    public List<Question> questions(){return questions;}
}
