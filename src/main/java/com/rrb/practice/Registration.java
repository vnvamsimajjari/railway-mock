package com.rrb.practice;
import java.io.Serializable;
import java.util.*;
public record Registration(String id,String name,String mobile,int paper,List<Question> questions) implements Serializable {
    static Registration create(String name,String mobile,int paper,List<Question> questions){
        if(name==null||name.strip().isEmpty()||name.length()>80||mobile==null||!mobile.matches("[6-9][0-9]{9}"))throw new IllegalArgumentException("Enter a name and valid 10-digit Indian mobile number.");
        return new Registration(UUID.randomUUID().toString(),name.strip(),mobile,paper,List.copyOf(questions));
    }
    static String level(int paper){return switch(paper){case 1 -> "Simple"; case 2 -> "Medium"; case 3 -> "Hard"; case 4 -> "Previous papers (mixed difficulty)"; default -> throw new IllegalArgumentException("Unknown level");};}
    String label(){return level(paper);}
}
